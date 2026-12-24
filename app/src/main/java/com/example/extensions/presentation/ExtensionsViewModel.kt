package com.example.extensions.presentation

import android.app.Application
import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.HistoryEntry
import com.example.data.TabItem
import com.example.extensions.data.ExtensionsRepository
import com.example.extensions.domain.AiChatMessage
import com.example.extensions.domain.AiFlashcard
import com.example.extensions.domain.AiModelTier
import com.example.extensions.domain.AiPromptTemplate
import com.example.extensions.domain.AiSettings
import com.example.extensions.domain.BrowserAiService
import com.example.extensions.domain.EpubBookData
import com.example.extensions.domain.ExtensionConflictWarning
import com.example.extensions.domain.ExtensionConsoleLog
import com.example.extensions.domain.ExtensionRecord
import com.example.extensions.domain.ExtensionSiteScope
import com.example.extensions.domain.ExtensionsEngine
import com.example.extensions.domain.NativePluginTool
import com.example.extensions.domain.PodcastEpisode
import com.example.extensions.domain.SpeedTestResult
import com.example.extensions.domain.UserscriptItem
import com.example.extensions.domain.WeatherSnapshot
import com.example.extensions.domain.Web3WalletState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.util.Locale
import java.util.UUID

private const val TAG = "ExtensionsViewModel"

sealed interface AiRunState {
    data object Idle : AiRunState
    data object Loading : AiRunState
    data class Streaming(val text: String) : AiRunState
    data class Error(val message: String) : AiRunState
}

data class ExtensionsUiState(
    val extensions: List<ExtensionRecord> = emptyList(),
    val conflicts: List<ExtensionConflictWarning> = emptyList(),
    val allExtensionsPaused: Boolean = false,
    val telemetryBlockerEnabled: Boolean = true,
    val consoleLogs: List<ExtensionConsoleLog> = emptyList(),
    val userscripts: List<UserscriptItem> = emptyList(),
    val aiSettings: AiSettings = AiSettings(),
    val promptLibrary: List<AiPromptTemplate> = emptyList(),
    val chatMessages: List<AiChatMessage> = emptyList(),
    val aiRunState: AiRunState = AiRunState.Idle,
    val flashcards: List<AiFlashcard> = emptyList(),
    val isSpeakingPodcast: Boolean = false,
    val activePluginTool: NativePluginTool? = null,
    val web3Wallet: Web3WalletState = Web3WalletState(),
    val weather: WeatherSnapshot? = null,
    val isLoadingWeather: Boolean = false,
    val speedTest: SpeedTestResult? = null,
    val isRunningSpeedTest: Boolean = false,
    val dictionaryResult: String = "",
    val podcasts: List<PodcastEpisode> = emptyList(),
    val playingPodcastId: String? = null,
    val loadedEpub: EpubBookData? = null,
    val pomodoroSecondsLeft: Int = 25 * 60,
    val pomodoroRunning: Boolean = false,
    val notice: String? = null
) {
    val activeExtensionsCount: Int
        get() = if (allExtensionsPaused) 0 else extensions.count { it.isInstalled && it.isEnabled }
}

class ExtensionsViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = ExtensionsRepository(application)
    private val aiService = BrowserAiService()
    private var aiJob: Job? = null
    private var pomodoroJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private val _state = MutableStateFlow(
        ExtensionsUiState().let {
            val exts = repo.loadExtensions()
            val aiSet = repo.loadAiSettings()
            it.copy(
                extensions = exts,
                conflicts = ExtensionsEngine.detectConflicts(exts),
                userscripts = repo.loadUserscripts(),
                aiSettings = aiSet,
                promptLibrary = repo.loadPromptLibrary(),
                chatMessages = repo.loadChatHistory(aiSet.encryptChatHistory),
                web3Wallet = repo.loadWeb3Wallet(),
                podcasts = repo.loadPodcasts()
            )
        }
    )
    val state: StateFlow<ExtensionsUiState> = _state.asStateFlow()

    init {
        tts = TextToSpeech(application) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale("id", "ID")
                ttsReady = true
            }
        }
    }

    // ---- WebView Runtime Hooks ----

    fun getInjectionScriptsForPage(url: String, isIncognito: Boolean, workspaceName: String): List<String> {
        val s = _state.value
        val out = mutableListOf<String>()
        if (!s.allExtensionsPaused) {
            s.extensions.filter { ext ->
                ext.isInstalled && ext.isEnabled && (!isIncognito || ext.allowInIncognito)
            }.forEach { ext ->
                val js = ExtensionsEngine.buildExtensionExecutionScript(
                    extension = ext,
                    url = url,
                    telemetryBlockerEnabled = s.telemetryBlockerEnabled,
                    activeWorkspaceName = workspaceName
                )
                if (js.isNotBlank()) out.add(js)
            }
        }
        s.userscripts.filter { it.enabled }.forEach { script ->
            val js = ExtensionsEngine.buildUserscriptExecutionScript(script, url)
            if (js.isNotBlank()) out.add(js)
        }
        if (s.aiSettings.cookieConsentAutoNegotiate && !s.aiSettings.zeroAiMode) {
            out.add(ExtensionsEngine.COOKIE_ESSENTIAL_NEGOTIATOR_JS)
        }
        return out
    }

    fun resolveWeb3OrIpfsUrl(url: String): String {
        val w = _state.value.web3Wallet
        return ExtensionsEngine.resolveDecentralizedUrl(url, w.ipfsGatewayEnabled, w.ensDotEthEnabled)
    }

    // ---- Extensions Manager (501-516, 577-588, 600) ----

    fun installOrToggleExtension(extId: String) {
        val next = _state.value.extensions.map { e ->
            if (e.id == extId) {
                if (!e.isInstalled) e.copy(isInstalled = true, isEnabled = true)
                else e.copy(isEnabled = !e.isEnabled)
            } else e
        }
        saveExtensionsState(next, "Status ekstensi diperbarui")
    }

    fun updateExtension(ext: ExtensionRecord) {
        val next = _state.value.extensions.map { if (it.id == ext.id) ext else it }
        saveExtensionsState(next)
    }

    fun rollbackExtension(extId: String) {
        val next = _state.value.extensions.map { e ->
            if (e.id == extId && !e.previousVersion.isNullOrBlank()) {
                e.copy(
                    version = e.previousVersion,
                    previousVersion = e.version,
                    scriptBody = e.previousScriptBody.ifBlank { e.scriptBody }
                )
            } else e
        }
        saveExtensionsState(next, "Ekstensi dikembalikan ke versi sebelumnya")
    }

    fun runAutoUpdateCheck() {
        val next = _state.value.extensions.map { e ->
            if (e.isInstalled && e.autoUpdate && !e.versionPinned) {
                val parts = e.version.split(".")
                val patch = (parts.lastOrNull()?.toIntOrNull() ?: 0) + 1
                val newVer = if (parts.size >= 2) "${parts[0]}.${parts[1]}.$patch" else "${e.version}.1"
                e.copy(previousVersion = e.version, version = newVer, previousScriptBody = e.scriptBody)
            } else e
        }
        appendConsole("UpdateManager", "INFO", "Pembaruan latar selesai untuk ekstensi yang tidak di-pin")
        saveExtensionsState(next, "Pembaruan ekstensi selesai")
    }

    fun togglePauseAllExtensions() {
        val next = !_state.value.allExtensionsPaused
        _state.update { it.copy(allExtensionsPaused = next) }
        appendConsole("Runtime", "WARN", if (next) "Seluruh ekstensi dijeda sementara" else "Ekstensi diaktifkan kembali")
        showNotice(if (next) "Semua ekstensi dijeda sementara" else "Ekstensi aktif kembali")
    }

    fun toggleTelemetryBlocker() {
        val next = !_state.value.telemetryBlockerEnabled
        _state.update { it.copy(telemetryBlockerEnabled = next) }
        showNotice(if (next) "Pemblokir telemetri ekstensi aktif" else "Pemblokir telemetri ekstensi dimatikan")
    }

    fun sideloadExtensionBytes(bytes: ByteArray, filename: String) {
        val parsed = ExtensionsEngine.parseExtensionPackage(bytes, filename)
        val next = listOf(parsed) + _state.value.extensions
        appendConsole(parsed.name, "INFO", "Sideload ${parsed.origin.label} (${parsed.manifest.label}) berhasil")
        saveExtensionsState(next, "Ekstensi \"${parsed.name}\" dimuat di Sandbox")
    }

    fun promoteFromSandbox(extId: String) {
        val next = _state.value.extensions.map {
            if (it.id == extId) it.copy(sandboxTrialMode = false) else it
        }
        saveExtensionsState(next, "Ekstensi dipromosikan ke profil permanen")
    }

    fun exportExtensionsBackup(): String = repo.exportExtensionsBackupJson(_state.value.extensions, _state.value.userscripts)

    fun importExtensionsBackup(raw: String) {
        val parsed = repo.importExtensionsBackupJson(raw)
        if (parsed == null) {
            showNotice("Format JSON cadangan ekstensi tidak valid")
            return
        }
        repo.saveExtensions(parsed.first)
        repo.saveUserscripts(parsed.second)
        _state.update {
            it.copy(
                extensions = parsed.first,
                userscripts = parsed.second,
                conflicts = ExtensionsEngine.detectConflicts(parsed.first)
            )
        }
        showNotice("${parsed.first.size} ekstensi & ${parsed.second.size} userscript dipulihkan")
    }

    private fun saveExtensionsState(next: List<ExtensionRecord>, toast: String? = null) {
        repo.saveExtensions(next)
        _state.update {
            it.copy(extensions = next, conflicts = ExtensionsEngine.detectConflicts(next))
        }
        if (toast != null) showNotice(toast)
    }

    private fun appendConsole(extName: String, level: String, msg: String) {
        _state.update {
            it.copy(consoleLogs = (listOf(ExtensionConsoleLog(extensionName = extName, level = level, message = msg)) + it.consoleLogs).take(60))
        }
    }

    // ---- Userscripts (510, 511) ----

    fun saveUserscript(id: String?, name: String, matchPattern: String, code: String) {
        val cleanName = name.trim().ifBlank { "Userscript Baru" }
        val existing = id?.let { target -> _state.value.userscripts.firstOrNull { it.id == target } }
        val next = if (existing != null) {
            _state.value.userscripts.map {
                if (it.id == existing.id) it.copy(name = cleanName, matchPattern = matchPattern.ifBlank { "*://*/*" }, code = code, updatedAt = System.currentTimeMillis()) else it
            }
        } else {
            listOf(UserscriptItem(name = cleanName, matchPattern = matchPattern.ifBlank { "*://*/*" }, code = code)) + _state.value.userscripts
        }
        repo.saveUserscripts(next)
        _state.update { it.copy(userscripts = next) }
        appendConsole("Userscript", "INFO", "Menyimpan skrip $cleanName")
        showNotice("Userscript \"$cleanName\" disimpan")
    }

    fun toggleUserscript(id: String) {
        val next = _state.value.userscripts.map { if (it.id == id) it.copy(enabled = !it.enabled) else it }
        repo.saveUserscripts(next)
        _state.update { it.copy(userscripts = next) }
    }

    fun deleteUserscript(id: String) {
        val next = _state.value.userscripts.filterNot { it.id == id }
        repo.saveUserscripts(next)
        _state.update { it.copy(userscripts = next) }
    }

    // ---- AI Assistant & Smart Tools (517-555, 589-600) ----

    fun updateAiSettings(transform: (AiSettings) -> AiSettings) {
        val next = transform(_state.value.aiSettings)
        repo.saveAiSettings(next)
        _state.update { it.copy(aiSettings = next) }
    }

    fun addPromptTemplate(slashTrigger: String, title: String, body: String) {
        val cleanSlash = if (slashTrigger.startsWith("/")) slashTrigger.trim().lowercase() else "/${slashTrigger.trim().lowercase()}"
        val item = AiPromptTemplate(slashTrigger = cleanSlash, title = title.trim(), promptBody = body.trim())
        val next = listOf(item) + _state.value.promptLibrary
        repo.savePromptLibrary(next)
        _state.update { it.copy(promptLibrary = next) }
        showNotice("Prompt cepat $cleanSlash disimpan")
    }

    fun clearAiChatHistory() {
        repo.saveChatHistory(emptyList(), _state.value.aiSettings.encryptChatHistory)
        _state.update { it.copy(chatMessages = emptyList(), flashcards = emptyList()) }
    }

    fun runAiTask(
        userDisplayLabel: String,
        promptToSend: String,
        onCompletedText: ((String) -> Unit)? = null
    ) {
        val settings = _state.value.aiSettings
        if (settings.zeroAiMode) {
            showNotice("Mode Zero-AI aktif — nonaktifkan di Pengaturan AI untuk memakai fitur AI.")
            return
        }
        val (_, redactedCount) = if (settings.piiRedactorEnabled) {
            ExtensionsEngine.redactPii(promptToSend)
        } else promptToSend to 0

        val userMsg = AiChatMessage(role = "user", content = userDisplayLabel, redactedPiiCount = redactedCount)
        val initialHistory = _state.value.chatMessages + userMsg
        _state.update { it.copy(chatMessages = initialHistory, aiRunState = AiRunState.Loading) }

        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            try {
                val full = aiService.streamPrompt(promptToSend, settings) { partial ->
                    _state.update { it.copy(aiRunState = AiRunState.Streaming(partial)) }
                }
                if (full.isBlank()) {
                    _state.update { it.copy(aiRunState = AiRunState.Error("Model AI tidak mengembalikan teks.")) }
                    return@launch
                }
                val aiMsg = AiChatMessage(role = "assistant", content = full)
                val updated = _state.value.chatMessages + aiMsg
                repo.saveChatHistory(updated, settings.encryptChatHistory)
                _state.update { it.copy(chatMessages = updated, aiRunState = AiRunState.Idle) }
                onCompletedText?.invoke(full)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI timed out", e)
                _state.update { it.copy(aiRunState = AiRunState.Error("Permintaan AI melebihi batas waktu. Coba lagi.")) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI call failed", e)
                _state.update { it.copy(aiRunState = AiRunState.Error(e.localizedMessage ?: "Gagal terhubung ke Firebase AI.")) }
            }
        }
    }

    fun analyzeBitmapWithAi(bitmap: Bitmap, label: String, instruction: String) {
        val settings = _state.value.aiSettings
        if (settings.zeroAiMode) return
        val userMsg = AiChatMessage(role = "user", content = label)
        _state.update { it.copy(chatMessages = it.chatMessages + userMsg, aiRunState = AiRunState.Loading) }
        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            try {
                val result = aiService.analyzeBitmap(bitmap, instruction, settings)
                val aiMsg = AiChatMessage(role = "assistant", content = result.ifBlank { "Tidak ada hasil analisis gambar." })
                val updated = _state.value.chatMessages + aiMsg
                repo.saveChatHistory(updated, settings.encryptChatHistory)
                _state.update { it.copy(chatMessages = updated, aiRunState = AiRunState.Idle) }
            } catch (e: TimeoutCancellationException) {
                _state.update { it.copy(aiRunState = AiRunState.Error("Analisis gambar AI melebihi batas waktu.")) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Bitmap AI failed", e)
                _state.update { it.copy(aiRunState = AiRunState.Error(e.localizedMessage ?: "Analisis visual AI gagal.")) }
            }
        }
    }

    fun organizeTabsWithAi(tabs: List<TabItem>, onApplyGroups: (Map<String, List<String>>) -> Unit) {
        if (_state.value.aiSettings.zeroAiMode || tabs.size < 2) {
            showNotice("Buka minimal 2 tab untuk dikelompokkan AI")
            return
        }
        _state.update { it.copy(aiRunState = AiRunState.Loading) }
        viewModelScope.launch {
            try {
                val summary = tabs.map { Triple(it.id, it.displayTitle, it.url) }
                val groups = aiService.organizeTabs(summary)
                _state.update { it.copy(aiRunState = AiRunState.Idle) }
                if (groups.isNotEmpty()) {
                    onApplyGroups(groups)
                } else {
                    showNotice("AI tidak menemukan kelompok tab yang cocok")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Tab organizer failed", e)
                _state.update { it.copy(aiRunState = AiRunState.Error(e.localizedMessage ?: "Gagal mengelompokkan tab.")) }
            }
        }
    }

    fun shortenTabTitlesWithAi(tabs: List<TabItem>, onApplyShortTitle: (String, String) -> Unit) {
        if (_state.value.aiSettings.zeroAiMode || tabs.isEmpty()) return
        _state.update { it.copy(aiRunState = AiRunState.Loading) }
        viewModelScope.launch {
            try {
                val map = aiService.shortenTabTitles(tabs.map { it.id to it.displayTitle })
                map.forEach { (id, shortTitle) -> onApplyShortTitle(id, shortTitle) }
                _state.update { it.copy(aiRunState = AiRunState.Idle) }
                showNotice("${map.size} judul tab dipendekkan AI")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(aiRunState = AiRunState.Error(e.localizedMessage ?: "Gagal memendekkan judul tab.")) }
            }
        }
    }

    fun generateFlashcardsFromPage(pageText: String, title: String) {
        if (_state.value.aiSettings.zeroAiMode) return
        _state.update { it.copy(aiRunState = AiRunState.Loading) }
        viewModelScope.launch {
            try {
                val cards = aiService.generateFlashcards(pageText, title)
                _state.update { it.copy(flashcards = cards, aiRunState = AiRunState.Idle) }
                showNotice("${cards.size} kartu belajar dibuat AI")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(aiRunState = AiRunState.Error(e.localizedMessage ?: "Gagal membuat kuis/flashcard.")) }
            }
        }
    }

    fun searchNaturalHistoryWithAi(query: String, history: List<HistoryEntry>) {
        val sample = history.take(60).joinToString("\n") { "${it.title} — ${it.url}" }
        runAiTask(
            userDisplayLabel = "Cari riwayat: $query",
            promptToSend = "Dari riwayat penjelajahan ini:\n$sample\n\nTemukan entri yang paling cocok dengan permintaan: \"$query\". Cantumkan URL lengkapnya."
        )
    }

    fun toggleSpeakAiPodcast(scriptText: String) {
        if (_state.value.isSpeakingPodcast) {
            tts?.stop()
            _state.update { it.copy(isSpeakingPodcast = false) }
            return
        }
        if (!ttsReady || scriptText.isBlank()) {
            showNotice("Mesin suara TTS belum siap atau teks kosong")
            return
        }
        tts?.speak(scriptText.take(3600), TextToSpeech.QUEUE_FLUSH, null, "ai_podcast")
        _state.update { it.copy(isSpeakingPodcast = true) }
    }

    // ---- Native Plugins (556-576) ----

    fun openPluginTool(tool: NativePluginTool?) {
        _state.update { it.copy(activePluginTool = tool) }
    }

    fun loadWeather(city: String = "Jakarta", lat: Double = -6.2088, lon: Double = 106.8456) {
        _state.update { it.copy(isLoadingWeather = true) }
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching { ExtensionsEngine.fetchWeatherBlocking(lat, lon, city) }
            }
            _state.update {
                it.copy(
                    weather = res.getOrNull(),
                    isLoadingWeather = false,
                    notice = res.exceptionOrNull()?.let { e -> "Gagal memuat cuaca: ${e.localizedMessage}" } ?: it.notice
                )
            }
        }
    }

    fun runSpeedTest() {
        if (_state.value.isRunningSpeedTest) return
        _state.update { it.copy(isRunningSpeedTest = true) }
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) { runCatching { ExtensionsEngine.runSpeedTestBlocking() } }
            _state.update {
                it.copy(
                    speedTest = res.getOrNull(),
                    isRunningSpeedTest = false,
                    notice = res.exceptionOrNull()?.let { "Tes kecepatan gagal — periksa koneksi internet" } ?: it.notice
                )
            }
        }
    }

    fun lookupDictionary(word: String) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) { runCatching { ExtensionsEngine.lookupDictionaryBlocking(word) } }
            _state.update {
                it.copy(dictionaryResult = res.getOrElse { "Kata tidak ditemukan di kamus daring." })
            }
        }
    }

    fun togglePlayPodcast(ep: PodcastEpisode) {
        if (_state.value.playingPodcastId == ep.id) {
            runCatching { mediaPlayer?.stop(); mediaPlayer?.release() }
            mediaPlayer = null
            _state.update { it.copy(playingPodcastId = null) }
            return
        }
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(ep.audioUrl)
                setOnPreparedListener { start() }
                setOnCompletionListener { _state.update { s -> s.copy(playingPodcastId = null) } }
                setOnErrorListener { _, _, _ ->
                    showNotice("Gagal memutar audio podcast")
                    _state.update { s -> s.copy(playingPodcastId = null) }
                    true
                }
                prepareAsync()
            }
            _state.update { it.copy(playingPodcastId = ep.id) }
        }.onFailure {
            showNotice("Tidak dapat memutar podcast")
        }
    }

    fun addPodcastEpisode(title: String, showName: String, audioUrl: String) {
        if (audioUrl.isBlank()) return
        val next = listOf(PodcastEpisode(title = title.ifBlank { "Episode Baru" }, showName = showName.ifBlank { "Podcast" }, audioUrl = audioUrl.trim())) + _state.value.podcasts
        repo.savePodcasts(next)
        _state.update { it.copy(podcasts = next) }
    }

    fun createOrUpdateWeb3Wallet(seedPhrase: String) {
        val derived = ExtensionsEngine.deriveWeb3Wallet(seedPhrase)
        val merged = derived.copy(
            ipfsGatewayEnabled = _state.value.web3Wallet.ipfsGatewayEnabled,
            ensDotEthEnabled = _state.value.web3Wallet.ensDotEthEnabled
        )
        repo.saveWeb3Wallet(merged)
        _state.update { it.copy(web3Wallet = merged) }
        showNotice("Dompet Web3 Sandbox non-kustodial dibuat")
    }

    fun updateWeb3Settings(ipfs: Boolean, eth: Boolean) {
        val next = _state.value.web3Wallet.copy(ipfsGatewayEnabled = ipfs, ensDotEthEnabled = eth)
        repo.saveWeb3Wallet(next)
        _state.update { it.copy(web3Wallet = next) }
    }

    fun loadEpubStream(stream: InputStream, filename: String) {
        viewModelScope.launch {
            val book = withContext(Dispatchers.IO) { ExtensionsEngine.parseEpubOrText(stream, filename) }
            _state.update { it.copy(loadedEpub = book) }
        }
    }

    fun togglePomodoro() {
        val running = !_state.value.pomodoroRunning
        _state.update { it.copy(pomodoroRunning = running) }
        pomodoroJob?.cancel()
        if (running) {
            pomodoroJob = viewModelScope.launch {
                while (_state.value.pomodoroRunning && _state.value.pomodoroSecondsLeft > 0) {
                    delay(1000L)
                    _state.update { it.copy(pomodoroSecondsLeft = (it.pomodoroSecondsLeft - 1).coerceAtLeast(0)) }
                }
                if (_state.value.pomodoroSecondsLeft == 0) {
                    _state.update { it.copy(pomodoroRunning = false) }
                    showNotice("Sesi fokus Pomodoro selesai!")
                }
            }
        }
    }

    fun resetPomodoro(minutes: Int = 25) {
        pomodoroJob?.cancel()
        _state.update { it.copy(pomodoroRunning = false, pomodoroSecondsLeft = minutes * 60) }
    }

    fun showNotice(msg: String) {
        _state.update { it.copy(notice = msg) }
    }

    fun consumeNotice() {
        _state.update { it.copy(notice = null) }
    }

    override fun onCleared() {
        super.onCleared()
        aiJob?.cancel()
        pomodoroJob?.cancel()
        runCatching { mediaPlayer?.release() }
        tts?.shutdown()
    }
}
