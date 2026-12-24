package com.example.devtools.domain

import android.graphics.Bitmap
import java.util.UUID

enum class DevToolsDockMode(val label: String) {
    BOTTOM("Panel Bawah"),
    LEFT("Dok Kiri"),
    RIGHT("Dok Kanan"),
    FLOATING("Jendela Melayang")
}

enum class DevToolsThemeMode(val label: String) {
    MONOKAI_DARK("Gelap Kode"),
    LIGHT_CLEAN("Terang"),
    HIGH_CONTRAST("Kontras Tinggi")
}

enum class ConsoleSeverity(val label: String) {
    ALL("Semua"),
    ERROR("Error"),
    WARN("Peringatan"),
    INFO("Info"),
    LOG("Log")
}

enum class NetworkThrottleProfile(val label: String, val addedDelayMs: Int, val offline: Boolean) {
    ONLINE("Tanpa Batas", 0, false),
    FAST_4G("Fast 4G", 120, false),
    SLOW_3G("Slow 3G", 950, false),
    OFFLINE("Offline", 0, true)
}

enum class CvdSimulationMode(val label: String) {
    NONE("Normal"),
    PROTANOPIA("Protanopia (Merah)"),
    DEUTERANOPIA("Deuteranopia (Hijau)"),
    TRITANOPIA("Tritanopia (Biru)"),
    ACHROMATOPSIA("Monokrom Total"),
    BLURRED("Penglihatan Kabur")
}

enum class CssMediaEmulation(val label: String) {
    NONE("Bawaan"),
    PREFERS_DARK("prefers-color-scheme: dark"),
    PREFERS_LIGHT("prefers-color-scheme: light"),
    REDUCED_MOTION("prefers-reduced-motion"),
    PRINT_PREVIEW("@media print Preview")
}

enum class UserAgentPreset(val label: String, val uaString: String) {
    DEFAULT("Bawaan Android WBroser", ""),
    CHROME_DESKTOP("Chrome Desktop (Windows)", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"),
    SAFARI_IPHONE("Safari iPhone (iOS)", "Mozilla/5.0 (iPhone; CPU iPhone OS 17_5 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.5 Mobile/15E148 Safari/604.1"),
    FIREFOX_LINUX("Firefox Desktop (Linux)", "Mozilla/5.0 (X11; Ubuntu; Linux x86_64; rv:127.0) Gecko/20100101 Firefox/127.0"),
    GOOGLEBOT("Googlebot Crawler", "Mozilla/5.0 (compatible; Googlebot/2.1; +http://www.google.com/bot.html)")
}

enum class ExecutionContextTarget(val label: String) {
    TOP_WINDOW("top (Jendela Utama)"),
    IFRAME_0("iframe[0]"),
    SERVICE_WORKER("Service Worker")
}

data class DevToolsSettings(
    val dockMode: DevToolsDockMode = DevToolsDockMode.BOTTOM,
    val themeMode: DevToolsThemeMode = DevToolsThemeMode.MONOKAI_DARK,
    val codeFontSizeSp: Int = 12,
    val disableCacheWhileOpen: Boolean = true,
    val preserveLogOnNav: Boolean = false,
    val userAgentPreset: UserAgentPreset = UserAgentPreset.DEFAULT,
    val customUserAgent: String = "",
    val cssMediaEmulation: CssMediaEmulation = CssMediaEmulation.NONE,
    val cvdSimulation: CvdSimulationMode = CvdSimulationMode.NONE,
    val animationSpeedPercent: Int = 100,
    val animationsPaused: Boolean = false,
    val gridFlexOverlay: Boolean = false,
    val paintFlashing: Boolean = false,
    val layoutShiftHighlight: Boolean = false,
    val layer3dView: Boolean = false,
    val elementRulerActive: Boolean = false,
    val imageIntrinsicTooltip: Boolean = false,
    val coreWebVitalsOverlay: Boolean = false,
    val webVitalsConsoleLogging: Boolean = false,
    val fpsMeterOverlay: Boolean = false,
    val cdpRemoteBridgeEnabled: Boolean = false,
    val cdpPort: Int = 9222
)

data class DomNodeSnapshot(
    val selector: String = "body",
    val xpath: String = "/html/body",
    val jsPath: String = "document.body",
    val tagName: String = "BODY",
    val idAttr: String = "",
    val classAttr: String = "",
    val textPreview: String = "",
    val outerHtml: String = "",
    val inlineStyle: String = "",
    val computedStyles: Map<String, String> = emptyMap(),
    val cssVariables: Map<String, String> = emptyMap(),
    val widthPx: Int = 0,
    val heightPx: Int = 0,
    val marginSummary: String = "0 0 0 0",
    val borderSummary: String = "0 0 0 0",
    val paddingSummary: String = "0 0 0 0",
    val contrastRatio: Float = 21.0f,
    val wcagAA: Boolean = true,
    val wcagAAA: Boolean = true,
    val renderedFont: String = "System Sans",
    val eventListeners: List<String> = emptyList(),
    val lockedPseudoStates: Set<String> = emptySet(),
    val svgSnippet: String = "",
    val a11yRole: String = "document",
    val a11yName: String = "",
    val specificityScore: String = "(0, 0, 1)"
)

data class ConsoleLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val severity: ConsoleSeverity = ConsoleSeverity.LOG,
    val message: String,
    val source: String = "console",
    val timestampMs: Long = System.currentTimeMillis()
)

data class LiveExpressionItem(
    val id: String = UUID.randomUUID().toString(),
    val expression: String,
    val lastValue: String = "Menunggu evaluasi..."
)

data class CodeSnippetItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val code: String
)

enum class BreakpointKind(val label: String) {
    CONDITIONAL("Kondisional JS"),
    LOGPOINT("Logpoint"),
    DOM_MUTATION("Mutasi DOM")
}

data class DebuggerBreakpoint(
    val id: String = UUID.randomUUID().toString(),
    val target: String,
    val kind: BreakpointKind,
    val condition: String = "",
    val enabled: Boolean = true,
    val hitCount: Int = 0
)

data class NetworkLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val method: String = "GET",
    val url: String,
    val resourceType: String = "fetch",
    val statusCode: Int = 200,
    val protocol: String = "h2",
    val sizeBytes: Long = 0L,
    val durationMs: Int = 0,
    val dnsMs: Int = 8,
    val sslMs: Int = 14,
    val ttfbMs: Int = 45,
    val downloadMs: Int = 20,
    val requestHeaders: String = "",
    val responseHeaders: String = "",
    val payloadPreview: String = "",
    val initiatorStack: String = "document",
    val isGraphQl: Boolean = false,
    val timestampMs: Long = System.currentTimeMillis()
)

data class WebSocketFrameEntry(
    val id: String = UUID.randomUUID().toString(),
    val url: String,
    val direction: String,
    val payload: String,
    val timestampMs: Long = System.currentTimeMillis()
)

data class MockApiRule(
    val id: String = UUID.randomUUID().toString(),
    val urlPattern: String,
    val statusCode: Int = 200,
    val mockBodyJson: String,
    val enabled: Boolean = true
)

data class HttpHeaderOverrideRule(
    val id: String = UUID.randomUUID().toString(),
    val headerName: String,
    val headerValue: String,
    val enabled: Boolean = true
)

data class LocalOverrideRule(
    val id: String = UUID.randomUUID().toString(),
    val urlMatch: String,
    val overrideCode: String,
    val isCss: Boolean = true,
    val enabled: Boolean = true
)

data class DiffChangeItem(
    val id: String = UUID.randomUUID().toString(),
    val target: String,
    val beforeSummary: String,
    val afterSummary: String,
    val timestampMs: Long = System.currentTimeMillis()
)

data class DevicePreset(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val widthDp: Int,
    val heightDp: Int,
    val dpr: Float = 2.0f,
    val userAgent: String = ""
)

data class SensorEmulationState(
    val touchEmulation: Boolean = true,
    val mockGpsEnabled: Boolean = false,
    val latitude: Double = -6.2088,
    val longitude: Double = 106.8456,
    val gyroTiltDeg: Int = 0,
    val timezoneOverride: String = "",
    val cpuThrottleRate: Int = 1
)

data class AuditFinding(
    val category: String,
    val title: String,
    val passed: Boolean,
    val detail: String
)

data class WebVitalsReport(
    val lcpMs: Int = 0,
    val inpMs: Int = 0,
    val clsScore: Float = 0f,
    val ttfbMs: Int = 0,
    val domNodesCount: Int = 0,
    val jsHeapUsedMb: Float = 0f,
    val jsHeapTotalMb: Float = 0f,
    val cssUsedPercent: Int = 100,
    val jsUsedPercent: Int = 100,
    val perfScore: Int = 92,
    val a11yScore: Int = 88,
    val bestPracticesScore: Int = 94,
    val seoScore: Int = 90,
    val findings: List<AuditFinding> = emptyList(),
    val fontTimings: List<String> = emptyList(),
    val memorySnapshots: List<Pair<String, Float>> = emptyList()
)

data class StorageEntry(
    val storeKind: String,
    val key: String,
    val value: String
)

data class CookieDetail(
    val name: String,
    val value: String,
    val domain: String,
    val httpOnly: Boolean,
    val secure: Boolean,
    val sameSite: String,
    val sizeBytes: Int
)

data class SeoSecurityReport(
    val pageTitle: String = "",
    val metaDescription: String = "",
    val ogTitle: String = "",
    val ogImage: String = "",
    val twitterCard: String = "",
    val jsonLdCount: Int = 0,
    val jsonLdPreview: String = "",
    val manifestUrl: String = "",
    val manifestStatus: String = "Belum dipindai",
    val robotsUrl: String = "",
    val sitemapUrl: String = "",
    val iframeCount: Int = 0,
    val swStatus: String = "Tidak ada Service Worker aktif",
    val cspSummary: String = "Tidak ada header meta CSP",
    val corsWarnings: List<String> = emptyList(),
    val backgroundEvents: List<String> = emptyList(),
    val webRtcStats: String = "Belum ada sesi RTCPeerConnection aktif"
)

data class BrowserFlagItem(
    val key: String,
    val title: String,
    val description: String,
    val category: String,
    val enabled: Boolean
)

data class DevToolsExtensionPlugin(
    val id: String,
    val name: String,
    val description: String,
    val enabled: Boolean
)

data class DevToolsUiState(
    val isPanelDockedOpen: Boolean = false,
    val inspectPickerActive: Boolean = false,
    val settings: DevToolsSettings = DevToolsSettings(),
    val selectedDomNode: DomNodeSnapshot = DomNodeSnapshot(),
    val domTreeNodes: List<DomNodeSnapshot> = emptyList(),
    val disabledCssRules: Set<String> = emptySet(),
    val consoleLogs: List<ConsoleLogEntry> = emptyList(),
    val consoleFilter: ConsoleSeverity = ConsoleSeverity.ALL,
    val consoleRegexFilter: String = "",
    val consoleContext: ExecutionContextTarget = ExecutionContextTarget.TOP_WINDOW,
    val liveExpressions: List<LiveExpressionItem> = emptyList(),
    val snippets: List<CodeSnippetItem> = emptyList(),
    val breakpoints: List<DebuggerBreakpoint> = emptyList(),
    val debuggerPausedLine: String? = null,
    val wasmWatPreview: String = "(module\n  (func \$add (param \$a i32) (param \$b i32) (result i32)\n    local.get \$a\n    local.get \$b\n    i32.add)\n  (export \"add\" (func \$add)))",
    val networkLogs: List<NetworkLogEntry> = emptyList(),
    val networkThrottle: NetworkThrottleProfile = NetworkThrottleProfile.ONLINE,
    val blockedUrlPatterns: List<String> = emptyList(),
    val webSocketFrames: List<WebSocketFrameEntry> = emptyList(),
    val mockRules: List<MockApiRule> = emptyList(),
    val headerOverrides: List<HttpHeaderOverrideRule> = emptyList(),
    val localOverrides: List<LocalOverrideRule> = emptyList(),
    val diffChanges: List<DiffChangeItem> = emptyList(),
    val devicePresets: List<DevicePreset> = emptyList(),
    val activeDevicePresetId: String? = null,
    val multiDevicePreviewEnabled: Boolean = false,
    val sensorState: SensorEmulationState = SensorEmulationState(),
    val vitalsReport: WebVitalsReport = WebVitalsReport(),
    val storageEntries: List<StorageEntry> = emptyList(),
    val cookies: List<CookieDetail> = emptyList(),
    val seoSecurity: SeoSecurityReport = SeoSecurityReport(),
    val sourceSearchQuery: String = "",
    val sourceSearchResults: List<String> = emptyList(),
    val browserFlags: List<BrowserFlagItem> = emptyList(),
    val devToolsExtensions: List<DevToolsExtensionPlugin> = emptyList(),
    val capturedScreenshot: Bitmap? = null,
    val capturedScreenshotTitle: String = "",
    val statusBanner: String? = null
)
