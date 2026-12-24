package com.example.extensions.domain

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private const val TAG = "BrowserAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class BrowserAiService {

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema? = null,
        maxTokens: Int = 4096
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            maxOutputTokens = maxTokens
            if (schema != null) {
                responseMimeType = "application/json"
                responseSchema = schema
            }
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content {
            text(
                "Kamu adalah WBroser AI Studio, asisten cerdas terintegrasi di dalam browser WBroser. " +
                    "Jawab dengan akurat, jelas, ringkas, dan terstruktur dalam Bahasa Indonesia (kecuali diminta bahasa lain)."
            )
        }
    )

    private val primaryTextModel by lazy {
        createModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackTextModel by lazy {
        createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val tabOrganizerSchema = Schema.obj(
        properties = mapOf(
            "groups" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "groupName" to Schema.string("Nama kategori grup tab singkat (1-3 kata)"),
                        "tabIds" to Schema.array(Schema.string(), "Daftar ID tab yang termasuk grup ini")
                    )
                )
            )
        )
    )

    private val primaryTabOrganizerModel by lazy {
        createModel("gemini-4-hydrogen", ThinkingLevel.LOW, schema = tabOrganizerSchema)
    }

    private val fallbackTabOrganizerModel by lazy {
        createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, schema = tabOrganizerSchema)
    }

    private val flashcardSchema = Schema.obj(
        properties = mapOf(
            "cards" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "question" to Schema.string("Pertanyaan flashcard singkat"),
                        "answer" to Schema.string("Jawaban ringkas dan tepat")
                    )
                )
            )
        )
    )

    private val primaryFlashcardModel by lazy {
        createModel("gemini-4-hydrogen", ThinkingLevel.LOW, schema = flashcardSchema)
    }

    private val fallbackFlashcardModel by lazy {
        createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, schema = flashcardSchema)
    }

    private val shortTitlesSchema = Schema.obj(
        properties = mapOf(
            "items" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "tabId" to Schema.string(),
                        "shortTitle" to Schema.string("Judul tab singkat 2-3 kata")
                    )
                )
            )
        )
    )

    private val primaryShortTitlesModel by lazy {
        createModel("gemini-4-hydrogen", ThinkingLevel.LOW, schema = shortTitlesSchema)
    }

    private val fallbackShortTitlesModel by lazy {
        createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, schema = shortTitlesSchema)
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamPrompt(
        prompt: String,
        settings: AiSettings,
        onChunk: (String) -> Unit
    ): String {
        val effectivePrompt = if (settings.piiRedactorEnabled) {
            ExtensionsEngine.redactPii(prompt).first
        } else prompt

        // 526 / 525: Optional Custom BYOK or Local Ollama endpoint when explicitly selected
        if (settings.modelTier == AiModelTier.CUSTOM_BYOK || settings.modelTier == AiModelTier.LOCAL_OLLAMA) {
            val text = callCustomByokOrOllama(effectivePrompt, settings)
            onChunk(text)
            return text
        }

        val preferFast = settings.modelTier == AiModelTier.FLASH_LITE_FAST
        return if (preferFast) {
            withTimeout(FALLBACK_TIMEOUT_MS) {
                val sb = StringBuilder()
                fallbackTextModel.generateContentStream(effectivePrompt).collect { chunk ->
                    val d = chunk.text
                    if (!d.isNullOrEmpty()) {
                        sb.append(d)
                        onChunk(sb.toString())
                    }
                }
                sb.toString()
            }
        } else {
            runWithFallback(primaryTextModel, fallbackTextModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(effectivePrompt).collect { chunk ->
                    val d = chunk.text
                    if (!d.isNullOrEmpty()) {
                        sb.append(d)
                        onChunk(sb.toString())
                    }
                }
                sb.toString()
            }
        }
    }

    // 537, 538, 592: Multimodal Image Analysis (Alt-Text / OCR / Visual Search Lens)
    suspend fun analyzeBitmap(
        bitmap: Bitmap,
        instruction: String,
        settings: AiSettings
    ): String {
        val scaled = scaleBitmapForPayload(bitmap)
        val safeInstruction = if (settings.piiRedactorEnabled) {
            ExtensionsEngine.redactPii(instruction).first
        } else instruction
        val promptContent = content {
            image(scaled)
            text(safeInstruction)
        }
        return runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                val d = chunk.text
                if (!d.isNullOrEmpty()) sb.append(d)
            }
            sb.toString()
        }
    }

    // 521: Structured AI Tab Organizer
    suspend fun organizeTabs(tabsSummary: List<Triple<String, String, String>>): Map<String, List<String>> {
        val input = tabsSummary.joinToString("\n") { (id, title, url) -> "id=$id | title=$title | url=$url" }
        val jsonStr = runWithFallback(primaryTabOrganizerModel, fallbackTabOrganizerModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream("Kelompokkan tab browser berikut ke dalam kategori topik yang rapi:\n$input").collect { c ->
                sb.append(c.text.orEmpty())
            }
            sb.toString()
        }
        val obj = JSONObject(jsonStr)
        val groups = obj.optJSONArray("groups") ?: return emptyMap()
        val out = linkedMapOf<String, List<String>>()
        for (i in 0 until groups.length()) {
            val g = groups.getJSONObject(i)
            val name = g.optString("groupName").takeIf { it.isNotBlank() } ?: continue
            val idsArr = g.optJSONArray("tabIds") ?: continue
            val ids = (0 until idsArr.length()).mapNotNull { idsArr.optString(it).takeIf { s -> s.isNotBlank() } }
            if (ids.isNotEmpty()) out[name] = ids
        }
        return out
    }

    // 546: Structured Flashcard & Quiz Generator
    suspend fun generateFlashcards(pageText: String, title: String): List<AiFlashcard> {
        val prompt = "Buat 5 kartu belajar (flashcards) tanya-jawab ringkas dari halaman \"$title\":\n${pageText.take(5500)}"
        val jsonStr = runWithFallback(primaryFlashcardModel, fallbackFlashcardModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { c -> sb.append(c.text.orEmpty()) }
            sb.toString()
        }
        val arr = JSONObject(jsonStr).optJSONArray("cards") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val q = o.optString("question").trim()
            val a = o.optString("answer").trim()
            if (q.isNotBlank() && a.isNotBlank()) AiFlashcard(q, a) else null
        }
    }

    // 589: Smart Tab Title Shortener
    suspend fun shortenTabTitles(tabs: List<Pair<String, String>>): Map<String, String> {
        val lines = tabs.joinToString("\n") { (id, title) -> "tabId=$id | title=$title" }
        val jsonStr = runWithFallback(primaryShortTitlesModel, fallbackShortTitlesModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream("Pendekkan setiap judul tab menjadi 2-3 kata paling jelas:\n$lines").collect { c ->
                sb.append(c.text.orEmpty())
            }
            sb.toString()
        }
        val arr = JSONObject(jsonStr).optJSONArray("items") ?: return emptyMap()
        val out = linkedMapOf<String, String>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val id = o.optString("tabId")
            val short = o.optString("shortTitle")
            if (id.isNotBlank() && short.isNotBlank()) out[id] = short
        }
        return out
    }

    private suspend fun callCustomByokOrOllama(prompt: String, settings: AiSettings): String =
        withContext(Dispatchers.IO) {
            val endpoint = settings.customApiEndpoint.trim()
            require(endpoint.startsWith("http")) { "URL endpoint Custom API/Ollama tidak valid." }
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("Content-Type", "application/json")
                if (settings.customApiKey.isNotBlank()) {
                    when (settings.providerType) {
                        AiProviderType.ANTHROPIC_COMPAT -> setRequestProperty("x-api-key", settings.customApiKey)
                        else -> setRequestProperty("Authorization", "Bearer ${settings.customApiKey}")
                    }
                }
            }
            val payload = when (settings.providerType) {
                AiProviderType.LOCAL_OLLAMA -> JSONObject().apply {
                    put("model", settings.customModelName.ifBlank { "llama3.2" })
                    put("prompt", prompt)
                    put("stream", false)
                }
                AiProviderType.ANTHROPIC_COMPAT -> JSONObject().apply {
                    put("model", settings.customModelName.ifBlank { "claude-3-5-sonnet-latest" })
                    put("max_tokens", 1024)
                    put("messages", JSONArray().put(JSONObject().apply {
                        put("role", "user")
                        put("content", prompt)
                    }))
                }
                else -> JSONObject().apply {
                    put("model", settings.customModelName.ifBlank { "gpt-4o-mini" })
                    put("messages", JSONArray().put(JSONObject().apply {
                        put("role", "user")
                        put("content", prompt)
                    }))
                }
            }
            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val raw = stream?.bufferedReader()?.readText().orEmpty()
            conn.disconnect()
            if (code !in 200..299) error("HTTP $code dari penyedia AI: ${raw.take(220)}")

            val obj = JSONObject(raw)
            when {
                obj.has("response") -> obj.optString("response")
                obj.has("choices") -> obj.getJSONArray("choices").getJSONObject(0).getJSONObject("message").optString("content")
                obj.has("content") -> obj.getJSONArray("content").getJSONObject(0).optString("text")
                else -> raw
            }
        }

    private fun scaleBitmapForPayload(bmp: Bitmap): Bitmap {
        val maxDim = 1024
        if (bmp.width <= maxDim && bmp.height <= maxDim) return bmp
        val ratio = minOf(maxDim.toFloat() / bmp.width, maxDim.toFloat() / bmp.height)
        return Bitmap.createScaledBitmap(
            bmp,
            (bmp.width * ratio).toInt().coerceAtLeast(1),
            (bmp.height * ratio).toInt().coerceAtLeast(1),
            true
        )
    }
}
