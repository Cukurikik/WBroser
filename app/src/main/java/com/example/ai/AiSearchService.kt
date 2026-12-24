package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "AiSearchService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class GroundingSource(
    val title: String,
    val url: String
)

sealed interface AiSearchState {
    data object Idle : AiSearchState
    data class Loading(val query: String) : AiSearchState
    data class Streaming(
        val query: String,
        val text: String,
        val sources: List<GroundingSource> = emptyList()
    ) : AiSearchState
    data class Success(
        val query: String,
        val text: String,
        val sources: List<GroundingSource> = emptyList()
    ) : AiSearchState
    data class Error(val query: String, val message: String) : AiSearchState
}

/**
 * Provides Google Search-grounded answers inside WBroser's Smart Omnibox
 * using Firebase AI Logic with split-timeout model failover.
 */
class AiSearchService {

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            tools = listOf(Tool.googleSearch()),
            systemInstruction = content {
                text(
                    "Kamu adalah asisten pencarian web ringkas di dalam browser WBroser. " +
                        "Gunakan data pencarian web terkini untuk menjawab pertanyaan pengguna " +
                        "secara akurat, padat, terstruktur dengan poin-poin bila perlu, " +
                        "dan dalam bahasa yang sama dengan pertanyaan pengguna (default Bahasa Indonesia)."
                )
            }
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    suspend fun searchGrounded(
        query: String,
        onUpdate: (AiSearchState) -> Unit
    ) {
        onUpdate(AiSearchState.Loading(query))
        try {
            val (fullText, sources) = runWithFallback { model ->
                val buffer = StringBuilder()
                val foundSources = linkedMapOf<String, GroundingSource>()
                model.generateContentStream(query).collect { chunk ->
                    val delta = chunk.text
                    chunk.candidates.forEach { candidate ->
                        candidate.groundingMetadata?.groundingChunks?.forEach { gChunk ->
                            val web = gChunk.web
                            val uri = web?.uri
                            if (!uri.isNullOrBlank()) {
                                val title = web.title?.takeIf { it.isNotBlank() } ?: uri
                                foundSources.putIfAbsent(uri, GroundingSource(title = title, url = uri))
                            }
                        }
                    }
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        onUpdate(
                            AiSearchState.Streaming(
                                query = query,
                                text = buffer.toString(),
                                sources = foundSources.values.toList()
                            )
                        )
                    }
                }
                buffer.toString() to foundSources.values.toList()
            }

            if (fullText.isNotBlank()) {
                onUpdate(AiSearchState.Success(query = query, text = fullText, sources = sources))
            } else {
                onUpdate(AiSearchState.Error(query = query, message = "Tidak ada jawaban dari pencarian AI."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Grounded search timed out", e)
            onUpdate(AiSearchState.Error(query = query, message = "Pencarian AI melebihi batas waktu. Coba lagi."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Grounded search failed", e)
            onUpdate(
                AiSearchState.Error(
                    query = query,
                    message = e.localizedMessage ?: "Gagal terhubung ke pencarian AI."
                )
            )
        }
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }
}
