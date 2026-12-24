package com.example.webstd.domain

enum class WebStdCategory(val label: String) {
    ECMASCRIPT_MODULES("ECMAScript & Modul"),
    WORKERS_STREAMS_STORAGE("Workers, Streams & Storage"),
    WASM_OBSERVERS_DOM("Wasm, Observers & DOM"),
    DEVICE_MEDIA_REALTIME("Perangkat, Media & Transport"),
    SECURITY_POLICIES("Keamanan & Kebijakan Web")
}

enum class ReferrerPolicyGranular(val label: String, val headerValue: String) {
    STRICT_ORIGIN_CROSS("Strict-Origin Cross", "strict-origin-when-cross-origin"),
    NO_REFERRER("Tanpa Referrer", "no-referrer"),
    SAME_ORIGIN("Hanya Same-Origin", "same-origin"),
    ORIGIN_ONLY("Hanya Origin", "origin")
}

enum class SchedulerPriorityMode(val label: String) {
    AUTO("Otomatis Browser"),
    USER_BLOCKING_PREF("Prioritas Interaksi"),
    LOW_POWER_BACKGROUND("Hemat Daya Latar")
}

data class WebApiProbeItem(
    val id: String,
    val name: String,
    val category: WebStdCategory,
    val supported: Boolean,
    val detail: String = ""
)

data class CspViolationReport(
    val blockedUri: String,
    val violatedDirective: String,
    val sourceHost: String,
    val timestampMs: Long
)

data class WebStandardsSettings(
    // ECMAScript, Modules & Wasm
    val esLatestStrict: Boolean = true,
    val esModulesNative: Boolean = true,
    val importMapsEnabled: Boolean = true,
    val topLevelAwait: Boolean = true,
    val wasmCoreEnabled: Boolean = true,
    val wasmSimdMultiThread: Boolean = true,
    val wasmGcExceptions: Boolean = true,

    // Workers, Streams & Storage
    val webWorkersDedicatedShared: Boolean = true,
    val serviceWorkerOfflineProxy: Boolean = true,
    val broadcastMessageChannel: Boolean = true,
    val fetchStreamsAbort: Boolean = true,
    val compressionStreamsApi: Boolean = true,
    val webCryptoSubtleHardware: Boolean = true,
    val indexedDbOpfsAccess: Boolean = true,
    val webLocksCacheApi: Boolean = true,

    // Observers, Components & Native Web UI
    val webAnimationsApi: Boolean = true,
    val observersSuiteEnabled: Boolean = true,
    val webComponentsShadowDom: Boolean = true,
    val dialogPopoverAccordion: Boolean = true,
    val intlTemporalUrlPattern: Boolean = true,
    val navigationHistoryApi: Boolean = true,

    // Device, Media, Auth & Real-time Transport
    val clipboardAsyncApi: Boolean = true,
    val screenWakeLockAllowed: Boolean = true,
    val fullscreenOrientationApi: Boolean = true,
    val deviceMemoryNetworkHints: Boolean = false,
    val pageLifecycleSendBeacon: Boolean = true,
    val webShareAndBadging: Boolean = true,
    val eyeDropperVibrationApi: Boolean = true,
    val credentialPaymentWebOtp: Boolean = true,
    val geolocationMediaDevices: Boolean = true,
    val getDisplayMediaCapture: Boolean = true,
    val audioWorkletMediaRecorder: Boolean = true,
    val mseEmeWebCodecs: Boolean = true,
    val webTransportPushBgFetch: Boolean = true,
    val schedulerPriorityMode: SchedulerPriorityMode = SchedulerPriorityMode.AUTO,

    // Security Policies & Headers
    val sanitizerApiGuard: Boolean = true,
    val trustedTypesEnforcement: Boolean = false,
    val cspLevel3Reporting: Boolean = true,
    val coopCoepIsolation: Boolean = true,
    val corpStrictResourcePolicy: Boolean = true,
    val permissionsPolicyIframeLock: Boolean = true,
    val referrerPolicy: ReferrerPolicyGranular = ReferrerPolicyGranular.STRICT_ORIGIN_CROSS,
    val fetchMetadataSecHeaders: Boolean = true
)

data class WebStandardsUiState(
    val settings: WebStandardsSettings = WebStandardsSettings(),
    val probeResults: List<WebApiProbeItem> = emptyList(),
    val selectedCategoryFilter: WebStdCategory? = null,
    val complianceScorePct: Int = 0,
    val lastProbeTimestampMs: Long = 0L,
    val jsBenchmarkSummary: String = "",
    val cspViolations: List<CspViolationReport> = emptyList(),
    val statusBanner: String? = null
)
