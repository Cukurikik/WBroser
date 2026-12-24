package com.example.experimental.presentation

import android.app.Application
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.experimental.data.ExperimentalRepository
import com.example.experimental.domain.AccessibilityL10nSettings
import com.example.experimental.domain.ExperimentalEngine
import com.example.experimental.domain.ExperimentalState
import com.example.experimental.domain.SpatialCanvasNode
import com.example.experimental.domain.TelemetryAuditEntry
import com.example.experimental.domain.TimeTravelSnapshot
import com.example.experimental.domain.UpdateChannel
import com.example.experimental.domain.WebpageDiffMonitor
import com.example.productivity.domain.ProductivityEngine
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.ServerSocket
import java.util.Locale

class ExperimentalViewModel @JvmOverloads constructor(
    application: Application
) : AndroidViewModel(application), SensorEventListener {

    private val repo = ExperimentalRepository(application)
    private val _state = MutableStateFlow(repo.loadState())
    val state: StateFlow<ExperimentalState> = _state.asStateFlow()

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var ttsWordJob: Job? = null
    private var meshServerSocket: ServerSocket? = null
    private val sensorManager = application.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val lightSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_LIGHT)

    private val translatorModel by lazy {
        Firebase.ai.generativeModel(modelName = "gemini-3.5-flash-lite")
    }

    init {
        refreshSystemHardwareAndChecksum()
        initTextToSpeech()
    }

    private fun refreshSystemHardwareAndChecksum() {
        viewModelScope.launch(Dispatchers.IO) {
            val ctx = getApplication<Application>()
            val (nfcSupp, nfcEn, usbList) = ExperimentalEngine.detectHardwareCapabilities(ctx)
            val sha = ExperimentalEngine.computeApkSha256(ctx)
            val bat = ExperimentalEngine.getBatteryPercentage(ctx)
            val mem = ExperimentalEngine.buildMemoryCrashReport(ctx)
            _state.update {
                it.copy(
                    nfcSupported = nfcSupp,
                    nfcEnabled = nfcEn,
                    usbHardwareList = usbList,
                    appSha256Checksum = sha,
                    batteryLevelPct = bat,
                    memoryDumpReport = mem
                )
            }
        }
    }

    private fun initTextToSpeech() {
        tts = TextToSpeech(getApplication()) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
            if (ttsReady) {
                val tag = _state.value.a11y.ttsLanguageTag
                tts?.language = Locale.forLanguageTag(tag)
                tts?.setSpeechRate(_state.value.a11y.ttsSpeed)
                tts?.setPitch(_state.value.a11y.ttsPitch)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        _state.update { it.copy(isReadAloudSpeaking = false) }
                        ttsWordJob?.cancel()
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _state.update { it.copy(isReadAloudSpeaking = false) }
                        ttsWordJob?.cancel()
                    }
                    override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                        val txt = _state.value.readAloudSpokenText
                        if (txt.isNotEmpty() && start in txt.indices) {
                            val wordIdx = txt.substring(0, start).trim().split(Regex("\\s+")).size
                            _state.update { it.copy(readAloudCurrentWordIndex = wordIdx) }
                        }
                    }
                })
            }
        }
    }

    private fun updateAndPersist(transform: (ExperimentalState) -> ExperimentalState) {
        val next = transform(_state.value)
        _state.value = next
        repo.saveState(next)
    }

    fun showBanner(msg: String?) {
        _state.update { it.copy(statusBanner = msg) }
        if (msg != null && _state.value.a11y.visualBellFlash) {
            triggerVisualBellFlash()
        }
    }

    fun triggerVisualBellFlash() {
        viewModelScope.launch {
            _state.update { it.copy(visualBellFlashActive = true) }
            delay(360L)
            _state.update { it.copy(visualBellFlashActive = false) }
        }
    }

    fun updateA11y(transform: (AccessibilityL10nSettings) -> AccessibilityL10nSettings) {
        updateAndPersist { it.copy(a11y = transform(it.a11y)) }
        val a = _state.value.a11y
        if (ttsReady) {
            tts?.language = Locale.forLanguageTag(a.ttsLanguageTag)
            tts?.setSpeechRate(a.ttsSpeed)
            tts?.setPitch(a.ttsPitch)
        }
    }

    fun setReadingRulerY(ratio: Float) {
        _state.update { it.copy(a11y = it.a11y.copy(readingRulerYRatio = ratio.coerceIn(0.12f, 0.85f))) }
    }

    fun startOrStopReadAloud(pageText: String, title: String) {
        if (_state.value.isReadAloudSpeaking) {
            tts?.stop()
            ttsWordJob?.cancel()
            _state.update { it.copy(isReadAloudSpeaking = false) }
            return
        }
        val clean = pageText.trim().take(4000).ifBlank { title }
        if (clean.isBlank()) {
            showBanner("Tidak ada teks artikel untuk dibacakan")
            return
        }
        if (!ttsReady) {
            showBanner("Mesin suara TTS sedang diinisialisasi")
            return
        }
        val a = _state.value.a11y
        tts?.language = Locale.forLanguageTag(a.ttsLanguageTag)
        tts?.setSpeechRate(a.ttsSpeed)
        tts?.setPitch(a.ttsPitch)
        val wordCount = clean.split(Regex("\\s+")).size
        val earned = ExperimentalEngine.calculateReadingProgressScore(wordCount)
        _state.update {
            it.copy(
                isReadAloudSpeaking = true,
                readAloudSpokenText = clean,
                readAloudCurrentWordIndex = 0,
                readingPoints = it.readingPoints + earned
            )
        }
        tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "wbroser_tts_${System.currentTimeMillis()}")
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            val totalWords = wordCount
            ttsWordJob?.cancel()
            ttsWordJob = viewModelScope.launch {
                val intervalMs = (320f / a.ttsSpeed.coerceAtLeast(0.5f)).toLong()
                for (i in 0 until totalWords) {
                    if (!_state.value.isReadAloudSpeaking) break
                    _state.update { it.copy(readAloudCurrentWordIndex = i) }
                    delay(intervalMs)
                }
            }
        }
    }

    fun translateContent(title: String, bodyText: String, useOfflineOnly: Boolean = false) {
        val targetCode = _state.value.a11y.targetTranslateLang
        val targetName = ExperimentalEngine.SUPPORTED_TRANSLATE_LANGUAGES.firstOrNull { it.first == targetCode }?.second ?: targetCode
        val snippet = bodyText.trim().take(2800).ifBlank { title }
        if (snippet.isBlank()) {
            showBanner("Buka halaman web terlebih dahulu untuk diterjemahkan")
            return
        }
        if (useOfflineOnly) {
            val offline = ExperimentalEngine.offlineGlossaryTranslate(snippet, targetName)
            _state.update { it.copy(translatedResultTitle = "Terjemahan Offline ($targetName)", translatedResultBody = offline) }
            showBanner("Diterjemahkan memakai paket kamus lokal")
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isTranslating = true) }
            runCatching {
                val prompt = if (_state.value.a11y.bilingualSideBySide) {
                    "Terjemahkan teks berikut ke $targetName secara berdampingan per paragraf (Asli lalu Terjemahan):\n\nJudul: $title\n\n$snippet"
                } else {
                    "Terjemahkan seluruh teks halaman berikut secara akurat ke $targetName:\n\nJudul: $title\n\n$snippet"
                }
                translatorModel.generateContent(prompt).text.orEmpty().trim()
            }.onSuccess { translated ->
                val out = translated.ifBlank { ExperimentalEngine.offlineGlossaryTranslate(snippet, targetName) }
                _state.update {
                    it.copy(
                        isTranslating = false,
                        translatedResultTitle = "$targetName — $title",
                        translatedResultBody = out,
                        readingPoints = it.readingPoints + 10
                    )
                }
            }.onFailure {
                val fallback = ExperimentalEngine.offlineGlossaryTranslate(snippet, targetName)
                _state.update {
                    it.copy(
                        isTranslating = false,
                        translatedResultTitle = "Fallback Offline ($targetName)",
                        translatedResultBody = fallback
                    )
                }
                showBanner("Offline fallback digunakan untuk terjemahan")
            }
        }
    }

    fun runLocalSlmPrompt(prompt: String) {
        if (prompt.isBlank()) return
        viewModelScope.launch {
            _state.update { it.copy(localSlmReply = "Memproses inferensi...") }
            runCatching {
                translatorModel.generateContent("Jawab singkat dan terstruktur di dalam browser:\n$prompt").text.orEmpty().trim()
            }.onSuccess { ans ->
                _state.update { it.copy(localSlmReply = ans.ifBlank { "Selesai." }) }
            }.onFailure {
                val words = prompt.split(Regex("\\s+")).size
                _state.update {
                    it.copy(localSlmReply = "[SLM On-Device Fallback] Ringkasan lokal siap untuk kueri ($words kata): periksa tab Terminal atau Catatan untuk eksekusi offline.")
                }
            }
        }
    }

    fun toggleAmbientTrueTone(enabled: Boolean) {
        updateAndPersist { it.copy(ambientTrueToneEnabled = enabled) }
        if (enabled && lightSensor != null) {
            sensorManager?.registerListener(this, lightSensor, SensorManager.SENSOR_DELAY_NORMAL)
            showBanner("Sensor cahaya aktif untuk adaptasi True Tone")
        } else {
            sensorManager?.unregisterListener(this)
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_LIGHT) {
            val lux = event.values.firstOrNull() ?: return
            _state.update { it.copy(ambientLightLux = lux) }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    fun toggleP2pMeshWebHosting() {
        if (meshServerSocket != null) {
            runCatching { meshServerSocket?.close() }
            meshServerSocket = null
            _state.update { it.copy(p2pMeshRunning = false, p2pMeshAddress = "") }
            showBanner("P2P Web Hosting lokal dimatikan")
            return
        }
        val port = 8899
        val socket = runCatching {
            ServerSocket(port).also { srv ->
                Thread {
                    while (!srv.isClosed) {
                        runCatching {
                            val client = srv.accept()
                            client.use { sock ->
                                val reader = BufferedReader(InputStreamReader(sock.getInputStream()))
                                reader.readLine()
                                val st = _state.value
                                val doc = "<!doctype html><html><head><meta charset='utf-8'><style>${st.sandboxCss}</style></head><body>${st.sandboxHtml}</body></html>"
                                val bytes = doc.toByteArray(Charsets.UTF_8)
                                val hdr = "HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=utf-8\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n"
                                sock.getOutputStream().apply {
                                    write(hdr.toByteArray(Charsets.UTF_8))
                                    write(bytes)
                                    flush()
                                }
                            }
                        }
                    }
                }.start()
            }
        }.getOrNull()
        if (socket != null) {
            meshServerSocket = socket
            val ip = ProductivityEngine.getLocalIpv4Address()
            val url = "http://$ip:$port"
            _state.update { it.copy(p2pMeshRunning = true, p2pMeshAddress = url) }
            showBanner("Web Hosting Mesh aktif di $url")
        } else {
            showBanner("Gagal memulai Web Hosting lokal di port $port")
        }
    }

    fun captureTimeTravelSnapshot(url: String, title: String, excerpt: String) {
        if (!url.startsWith("http")) return
        val snap = TimeTravelSnapshot(url = url, title = title, excerpt = excerpt.take(600))
        updateAndPersist { it.copy(tabSnapshots = listOf(snap) + it.tabSnapshots.take(24)) }
        showBanner("Snapshot halaman \"$title\" tersimpan")
    }

    fun addOrCheckDiffMonitor(url: String, title: String, pageText: String) {
        if (!url.startsWith("http")) return
        val hash = pageText.hashCode()
        val existing = _state.value.diffMonitors.firstOrNull { it.url == url }
        if (existing != null) {
            val changed = existing.lastHash != hash
            val updated = existing.copy(lastHash = hash, lastLength = pageText.length, lastCheckedMs = System.currentTimeMillis(), hasChanged = changed)
            updateAndPersist { cur -> cur.copy(diffMonitors = cur.diffMonitors.map { if (it.url == url) updated else it }) }
            showBanner(if (changed) "Perubahan terdeteksi di $title!" else "Belum ada perubahan pada $title")
        } else {
            val mon = WebpageDiffMonitor(url = url, title = title, lastHash = hash, lastLength = pageText.length)
            updateAndPersist { it.copy(diffMonitors = listOf(mon) + it.diffMonitors) }
            showBanner("Pemantau perubahan aktif untuk $title")
        }
    }

    fun runTerminalCommand(rawCmd: String, onOpenUrl: (String) -> Unit, onRunPageJs: (String) -> Unit) {
        val cmd = rawCmd.trim()
        if (cmd.isBlank()) return
        val parts = cmd.split(Regex("\\s+"), limit = 2)
        val out = when (parts[0].lowercase()) {
            "help" -> "Perintah: help, sys, status, open <url>, js <kode>, locale, clear"
            "clear" -> {
                _state.update { it.copy(terminalLines = listOf("WBroser Terminal dibersihkan.")) }
                return
            }
            "sys" -> ExperimentalEngine.buildMemoryCrashReport(getApplication())
            "status" -> "Channel: ${_state.value.updateChannel.label} | Baterai: ${_state.value.batteryLevelPct}% | Poin Baca: ${_state.value.readingPoints}"
            "locale" -> ExperimentalEngine.formatLocaleNumberDemo(_state.value.a11y.regionalLocaleCode)
            "open" -> {
                val u = parts.getOrNull(1).orEmpty()
                if (u.isNotBlank()) onOpenUrl(if (u.startsWith("http")) u else "https://$u")
                "Membuka $u..."
            }
            "js" -> {
                val expr = parts.getOrNull(1).orEmpty()
                if (expr.isNotBlank()) onRunPageJs(expr)
                "Menjalankan JS di tab aktif..."
            }
            else -> "Perintah tidak dikenal: '${parts[0]}'. Ketik 'help'."
        }
        _state.update { cur ->
            cur.copy(terminalLines = (cur.terminalLines + "$ $cmd" + out).takeLast(30))
        }
    }

    fun updateSandboxCode(html: String, css: String) {
        updateAndPersist { it.copy(sandboxHtml = html, sandboxCss = css) }
    }

    fun toggleSpatial3dGallery(open: Boolean) { _state.update { it.copy(spatial3dGalleryOpen = open) } }
    fun toggleFloatingCanvas(open: Boolean) { _state.update { it.copy(floatingCanvasVisible = open) } }
    fun toggleEmojiPicker(open: Boolean) { _state.update { it.copy(emojiPickerVisible = open) } }
    fun toggleCheatsheet(open: Boolean) { _state.update { it.copy(cheatsheetVisible = open) } }
    fun toggleOnboardingTour(open: Boolean, step: Int = 0) { _state.update { it.copy(onboardingTourVisible = open, onboardingStep = step) } }

    fun addCanvasNode(title: String, bodyOrUrl: String, isUrl: Boolean) {
        val node = SpatialCanvasNode(title = title.ifBlank { "Kartu" }, bodyOrUrl = bodyOrUrl, xDp = 40f, yDp = 60f, isUrl = isUrl)
        _state.update { it.copy(canvasNodes = it.canvasNodes + node) }
    }

    fun moveCanvasNode(id: String, dxDp: Float, dyDp: Float) {
        _state.update { cur ->
            cur.copy(canvasNodes = cur.canvasNodes.map {
                if (it.id == id) it.copy(xDp = (it.xDp + dxDp).coerceIn(0f, 340f), yDp = (it.yDp + dyDp).coerceIn(0f, 440f))
                else it
            })
        }
    }

    fun toggleBiometricLockForTab(tabId: String) {
        _state.update { cur ->
            val next = cur.biometricLockedTabIds.toMutableSet()
            if (tabId in next) next.remove(tabId) else next.add(tabId)
            cur.copy(biometricLockedTabIds = next, biometricUnlockedTabIds = cur.biometricUnlockedTabIds - tabId)
        }
        showBanner("Kunci biometrik tab diperbarui")
    }

    fun markTabBiometricUnlocked(tabId: String) {
        _state.update { it.copy(biometricUnlockedTabIds = it.biometricUnlockedTabIds + tabId) }
    }

    fun saveScrollRatio(url: String, ratio: Float) {
        if (!url.startsWith("http")) return
        val next = _state.value.savedScrollPositions.toMutableMap().apply { put(url, ratio.coerceIn(0f, 1f)) }
        _state.update { it.copy(savedScrollPositions = next) }
        repo.saveState(_state.value)
    }

    fun updateQrStudio(text: String, fgHex: Long, bgHex: Long) {
        _state.update { it.copy(qrStudioText = text, qrStudioFgHex = fgHex, qrStudioBgHex = bgHex) }
    }

    fun toggleUserStyle(id: String) {
        updateAndPersist { cur ->
            cur.copy(userStylePresets = cur.userStylePresets.map { if (it.id == id) it.copy(enabled = !it.enabled) else it })
        }
    }

    fun toggleModularFeature(moduleName: String) {
        updateAndPersist { cur ->
            val next = cur.modularFeatureToggles.toMutableMap()
            next[moduleName] = !(next[moduleName] ?: true)
            cur.copy(modularFeatureToggles = next)
        }
    }

    fun toggleFlagState(
        webMcp: Boolean = _state.value.webMcpEnabled,
        rayTracing: Boolean = _state.value.webGpuRayTracing,
        zeroUi: Boolean = _state.value.zeroUiGestureMode,
        wayback: Boolean = _state.value.waybackFallbackEnabled,
        bandwidthCheck: Boolean = _state.value.bandwidthSmartPreCheck,
        autoArchive: Boolean = _state.value.autoArchive30Days,
        rainBg: Boolean = _state.value.ambientWeatherRainOnNewTab,
        kiosk: Boolean = _state.value.safeKioskMode,
        kioskUrl: String = _state.value.kioskLockedUrl,
        family: Boolean = _state.value.childSafeFamilyMode,
        uiSandbox: Boolean = _state.value.experimentalUiSandbox,
        batteryAware: Boolean = _state.value.adaptiveBatteryAwareRefresh,
        dpiScale: Float = _state.value.highDpiScaleFactor,
        channel: UpdateChannel = _state.value.updateChannel
    ) {
        updateAndPersist {
            it.copy(
                webMcpEnabled = webMcp,
                webGpuRayTracing = rayTracing,
                zeroUiGestureMode = zeroUi,
                waybackFallbackEnabled = wayback,
                bandwidthSmartPreCheck = bandwidthCheck,
                autoArchive30Days = autoArchive,
                ambientWeatherRainOnNewTab = rainBg,
                safeKioskMode = kiosk,
                kioskLockedUrl = kioskUrl,
                childSafeFamilyMode = family,
                experimentalUiSandbox = uiSandbox,
                adaptiveBatteryAwareRefresh = batteryAware,
                highDpiScaleFactor = dpiScale,
                updateChannel = channel
            )
        }
    }

    fun setWarcRecords(records: List<com.example.experimental.domain.WarcRecordSummary>) {
        _state.update { it.copy(warcRecords = records) }
        showBanner("${records.size} rekaman arsip .warc dimuat")
    }

    fun setSqliteSummary(summary: String) {
        _state.update { it.copy(sqliteSummary = summary) }
    }

    fun runSelfRepair() {
        val rep = repo.runSelfRepair()
        val mem = ExperimentalEngine.buildMemoryCrashReport(getApplication())
        _state.update { it.copy(selfRepairReport = rep, memoryDumpReport = mem) }
        showBanner(rep)
    }

    fun recordCookieSnapshot() {
        val label = java.text.SimpleDateFormat("dd MMM HH:mm:ss", Locale.getDefault()).format(java.util.Date())
        _state.update {
            it.copy(
                cacheCookieSnapshotLabel = label,
                telemetryLogs = (listOf(TelemetryAuditEntry(event = "Snapshot Cookie/Cache", destination = "Lokal", blockedOrLocal = "Tersimpan")) + it.telemetryLogs).take(25)
            )
        }
        showBanner("Snapshot sesi & cookie diambil ($label)")
    }

    fun submitPrivacyRedactedBugReport(description: String, currentHost: String) {
        if (description.isBlank()) return
        val redacted = description.replace(Regex("https?://[^\\s]+"), "[URL-DISENSOR]")
            .replace(Regex("[\\w.%+-]+@[\\w.-]+\\.[A-Za-z]{2,}"), "[EMAIL-DISENSOR]")
        _state.update {
            it.copy(
                bugReportsCount = it.bugReportsCount + 1,
                telemetryLogs = (listOf(TelemetryAuditEntry(event = "Laporan Bug ($currentHost): ${redacted.take(40)}", destination = "Log Lokal", blockedOrLocal = "Privasi Terlindungi")) + it.telemetryLogs).take(25)
            )
        }
        showBanner("Laporan situs rusak disimpan lokal tanpa data pribadi")
    }

    fun exportUniversalConfigJson(): String = repo.toJson(_state.value)

    fun importUniversalConfigJson(raw: String) {
        runCatching {
            val loaded = repo.fromJson(raw)
            _state.value = loaded
            repo.saveState(loaded)
            showBanner("Konfigurasi lengkap berhasil dipulihkan!")
        }.onFailure {
            showBanner("Format file .browsercfg tidak valid")
        }
    }

    override fun onCleared() {
        super.onCleared()
        ttsWordJob?.cancel()
        runCatching { tts?.stop(); tts?.shutdown() }
        runCatching { meshServerSocket?.close() }
        sensorManager?.unregisterListener(this)
    }
}
