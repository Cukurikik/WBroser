package com.example.experimental.domain

import java.util.UUID

enum class ColorBlindMode(val label: String, val filterCss: String) {
    NONE("Normal", ""),
    DEUTERANOPIA("Deuteranopia (Hijau-Merah)", "sepia(0.25) saturate(1.4) hue-rotate(-14deg)"),
    PROTANOPIA("Protanopia (Merah)", "sepia(0.2) contrast(1.12) hue-rotate(12deg)"),
    TRITANOPIA("Tritanopia (Biru-Kuning)", "sepia(0.3) hue-rotate(140deg) saturate(1.15)")
}

enum class RubyPhoneticsMode(val label: String) {
    OFF("Mati"),
    ROMAJI("Romaji (Jepang)"),
    PINYIN("Pinyin (Mandarin)")
}

enum class UpdateChannel(val label: String) {
    STABLE("Stabil (v1.0)"),
    BETA("Beta (v1.1-rc)"),
    NIGHTLY("Canary / Nightly")
}

data class AccessibilityL10nSettings(
    val ttsSpeed: Float = 1.0f,
    val ttsPitch: Float = 1.0f,
    val ttsLanguageTag: String = "id-ID",
    val wordHighlightSync: Boolean = true,
    val dyslexiaFontEnabled: Boolean = false,
    val readingRulerEnabled: Boolean = false,
    val readingRulerYRatio: Float = 0.45f,
    val bionicReadingEnabled: Boolean = false,
    val screenReaderAriaBoost: Boolean = true,
    val liveCaptionEnabled: Boolean = false,
    val liveCaptionFontSp: Int = 15,
    val liveCaptionTopPosition: Boolean = false,
    val liveCaptionDarkBg: Boolean = true,
    val highContrastWeb: Boolean = false,
    val colorBlindMode: ColorBlindMode = ColorBlindMode.NONE,
    val reduceMotion: Boolean = false,
    val stopBlinkingContent: Boolean = false,
    val minFontSizePx: Int = 0,
    val lineHeightMultiplier: Float = 1.0f,
    val letterSpacingEm: Float = 0f,
    val largeCursorFocusRing: Boolean = false,
    val vimiumLinkHintsEnabled: Boolean = false,
    val voiceControlEnabled: Boolean = false,
    val eyeTrackingAssist: Boolean = false,
    val headGestureScroll: Boolean = false,
    val switchControlMode: Boolean = false,
    val hapticFeedbackEnabled: Boolean = true,
    val visualBellFlash: Boolean = false,
    val simplifiedAccessibilityView: Boolean = false,
    // Localization (925-940)
    val targetTranslateLang: String = "id",
    val offlinePacks: List<String> = listOf("id-en", "en-ja"),
    val selectionInlineTranslate: Boolean = true,
    val bilingualSideBySide: Boolean = false,
    val alwaysTranslateLangs: List<String> = emptyList(),
    val neverTranslateDomains: List<String> = emptyList(),
    val uiLocaleTag: String = "id",
    val rtlLayoutOverride: Boolean = false,
    val multiLangSpellCheck: Boolean = true,
    val rubyMode: RubyPhoneticsMode = RubyPhoneticsMode.OFF,
    val regionalLocaleCode: String = "id-ID",
    val regionalSearchCountry: String = "ID",
    val idnPunycodeAudit: Boolean = true,
    val imeComposeAssist: Boolean = true,
    val fontFallbackPackEnabled: Boolean = true
)

data class TimeTravelSnapshot(
    val id: String = UUID.randomUUID().toString(),
    val url: String,
    val title: String,
    val excerpt: String,
    val timestampMs: Long = System.currentTimeMillis()
)

data class SpatialCanvasNode(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val bodyOrUrl: String,
    val xDp: Float,
    val yDp: Float,
    val isUrl: Boolean = false
)

data class WebpageDiffMonitor(
    val id: String = UUID.randomUUID().toString(),
    val url: String,
    val title: String,
    val lastHash: Int,
    val lastLength: Int,
    val lastCheckedMs: Long = System.currentTimeMillis(),
    val hasChanged: Boolean = false
)

data class WarcRecordSummary(
    val warcType: String,
    val targetUri: String,
    val contentLength: String,
    val preview: String
)

data class UserStylePreset(
    val id: String,
    val name: String,
    val hostPattern: String,
    val css: String,
    val enabled: Boolean = false
)

data class TelemetryAuditEntry(
    val timestampMs: Long = System.currentTimeMillis(),
    val event: String,
    val destination: String,
    val blockedOrLocal: String = "Lokal Saja"
)

data class ExperimentalState(
    val a11y: AccessibilityL10nSettings = AccessibilityL10nSettings(),
    val isReadAloudSpeaking: Boolean = false,
    val readAloudSpokenText: String = "",
    val readAloudCurrentWordIndex: Int = 0,
    val liveCaptionText: String = "",
    val translatedResultTitle: String = "",
    val translatedResultBody: String = "",
    val isTranslating: Boolean = false,
    val emojiPickerVisible: Boolean = false,
    // Experimental Labs (941-975)
    val webMcpEnabled: Boolean = false,
    val localSlmReply: String = "",
    val spatial3dGalleryOpen: Boolean = false,
    val webGpuRayTracing: Boolean = false,
    val p2pMeshRunning: Boolean = false,
    val p2pMeshAddress: String = "",
    val tabSnapshots: List<TimeTravelSnapshot> = emptyList(),
    val contextProfileMode: String = "Otomatis",
    val ambientLightLux: Float = -1f,
    val ambientTrueToneEnabled: Boolean = false,
    val trackpadGestureTabClose: Boolean = true,
    val protocolHandlers: Map<String, String> = mapOf(
        "mailto:" to "Klien Email Bawaan",
        "tel:" to "Aplikasi Telepon",
        "magnet:" to "Pengelola Unduhan WBroser",
        "vscode://" to "Editor Kode Lokal"
    ),
    val zeroUiGestureMode: Boolean = false,
    val floatingCanvasVisible: Boolean = false,
    val canvasNodes: List<SpatialCanvasNode> = listOf(
        SpatialCanvasNode("cn_1", "Papan Riset", "https://id.wikipedia.org", 24f, 40f, isUrl = true),
        SpatialCanvasNode("cn_2", "Catatan Proyek", "Seret kartu bebas di kanvas spasial tak terbatas.", 180f, 150f, isUrl = false)
    ),
    val diffMonitors: List<WebpageDiffMonitor> = emptyList(),
    val warcRecords: List<WarcRecordSummary> = emptyList(),
    val waybackFallbackEnabled: Boolean = true,
    val terminalLines: List<String> = listOf("WBroser Terminal v1.0 — ketik 'help' untuk daftar perintah."),
    val sqliteSummary: String = "",
    val sandboxHtml: String = "<h2 style='font-family:sans-serif;color:#2563eb'>WBroser Sandbox</h2><p id='msg'>Ubah HTML, CSS & JS langsung secara offline.</p><button onclick=\"document.getElementById('msg').innerText='Skrip berjalan lancar!'\">Uji Klik</button>",
    val sandboxCss: String = "body { padding: 16px; background: #f8fafc; }",
    val nfcSupported: Boolean = false,
    val nfcEnabled: Boolean = false,
    val usbHardwareList: List<String> = emptyList(),
    val biometricLockedTabIds: Set<String> = emptySet(),
    val biometricUnlockedTabIds: Set<String> = emptySet(),
    val bandwidthSmartPreCheck: Boolean = true,
    val savedScrollPositions: Map<String, Float> = emptyMap(),
    val dynamicFaviconBadges: Boolean = true,
    val qrStudioText: String = "https://wbroser.app",
    val qrStudioFgHex: Long = 0xFF0F172AL,
    val qrStudioBgHex: Long = 0xFFFFFFFFL,
    val quirksCompatHosts: List<String> = emptyList(),
    val autoArchive30Days: Boolean = false,
    val sentimentTagEnabled: Boolean = true,
    val ambientWeatherRainOnNewTab: Boolean = false,
    val remoteVncEndpoint: String = "",
    val encryptedDropPin: String = "4829",
    // System, Telemetry, Safety, Docs & Migration (976-1000)
    val telemetryLogs: List<TelemetryAuditEntry> = listOf(
        TelemetryAuditEntry(event = "Inisialisasi Mesin Privasi", destination = "127.0.0.1", blockedOrLocal = "0 byte dikirim")
    ),
    val appSha256Checksum: String = "",
    val safeKioskMode: Boolean = false,
    val kioskLockedUrl: String = "",
    val childSafeFamilyMode: Boolean = false,
    val familyDailyLimitMin: Int = 120,
    val readingPoints: Int = 120,
    val readingBadges: List<String> = listOf("Pembaca Fokus", "Penjelajah Awal"),
    val bootScreenStyle: String = "Minimalis Cepat",
    val selfRepairReport: String = "",
    val cacheCookieSnapshotLabel: String = "",
    val memoryDumpReport: String = "",
    val experimentalUiSandbox: Boolean = false,
    val updateChannel: UpdateChannel = UpdateChannel.STABLE,
    val bugReportsCount: Int = 0,
    val onboardingTourVisible: Boolean = false,
    val onboardingStep: Int = 0,
    val cheatsheetVisible: Boolean = false,
    val customSearchSuggestionsEnabled: Boolean = true,
    val adaptiveBatteryAwareRefresh: Boolean = true,
    val batteryLevelPct: Int = 100,
    val highDpiScaleFactor: Float = 1.0f,
    val userStylePresets: List<UserStylePreset> = listOf(
        UserStylePreset("us_wiki", "Wikipedia Bersih", "wikipedia.org", "#mw-panel, #mw-head { opacity: 0.35; } #content { max-width: 780px !important; margin: auto !important; font-size: 18px !important; }"),
        UserStylePreset("us_gh", "GitHub Kontras Tinggi", "github.com", "body { filter: contrast(1.06); } .markdown-body { line-height: 1.75 !important; }"),
        UserStylePreset("us_hn", "HackerNews Modern", "news.ycombinator.com", "body { font-family: system-ui, sans-serif !important; max-width: 900px; margin: auto !important; }")
    ),
    val modularFeatureToggles: Map<String, Boolean> = mapOf(
        "Privasi & Shield" to true,
        "AI Assistant" to true,
        "Media & Gaming" to true,
        "DevTools" to true,
        "Produktivitas & Sync" to true,
        "Aksesibilitas & Lab" to true
    ),
    val visualBellFlashActive: Boolean = false,
    val statusBanner: String? = null
)
