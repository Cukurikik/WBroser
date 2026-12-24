package com.example.dataprivacy.domain

import java.util.UUID

enum class CookieMaxAgePreset(val label: String, val maxSeconds: Long?) {
    UNLIMITED("Bawaan Situs", null),
    HOURS_24("Maks 24 Jam", 24L * 3600L),
    DAYS_7("Maks 7 Hari", 7L * 24L * 3600L),
    DAYS_30("Maks 30 Hari", 30L * 24L * 3600L)
}

enum class GlobalPermissionPolicy(val label: String) {
    ALLOW("Izinkan"),
    ASK("Tanya"),
    BLOCK("Blokir")
}

enum class PermissionExpiryDuration(val label: String, val durationMs: Long) {
    ONE_TIME("Sekali Ini", 0L),
    ONE_HOUR("1 Jam", 3600_000L),
    ONE_DAY("24 Jam", 86_400_000L),
    PERSISTENT("Permanen", -1L)
}

enum class PhishingSchedule(val label: String) {
    DAILY("Harian"),
    WEEKLY("Mingguan"),
    MANUAL("Manual")
}

data class CookieRecord(
    val name: String,
    val value: String,
    val domain: String,
    val path: String = "/",
    val isHttpOnly: Boolean = false,
    val isSecure: Boolean = false,
    val sameSite: String = "Lax",
    val maxAgeSeconds: Long? = null,
    val isSessionOnly: Boolean = false,
    val isReadOnlyLocked: Boolean = false,
    val containerId: String = "default"
) {
    val compositeKey: String get() = "${domain.lowercase()}|$name"
    val byteSize: Int get() = name.toByteArray().size + value.toByteArray().size
}

data class CookieSnapshot(
    val id: String = UUID.randomUUID().toString(),
    val host: String,
    val label: String,
    val cookies: List<CookieRecord>,
    val savedAt: Long = System.currentTimeMillis()
)

data class StorageKeyValueItem(
    val key: String,
    val value: String,
    val byteSize: Int
)

data class IndexedDbRecord(
    val dbName: String,
    val version: Int,
    val objectStores: List<String> = emptyList(),
    val estimatedBytes: Long = 0L
)

data class SiteStorageInspection(
    val host: String = "",
    val localStorage: List<StorageKeyValueItem> = emptyList(),
    val sessionStorage: List<StorageKeyValueItem> = emptyList(),
    val indexedDbs: List<IndexedDbRecord> = emptyList(),
    val cacheApiNames: List<String> = emptyList(),
    val serviceWorkerCount: Int = 0,
    val estimatedTotalBytes: Long = 0L,
    val oversizedCookieAlerts: List<String> = emptyList()
)

data class ClipboardAuditRecord(
    val id: String = UUID.randomUUID().toString(),
    val host: String,
    val action: String,
    val allowed: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)

data class HardwareAuditRecord(
    val id: String = UUID.randomUUID().toString(),
    val host: String,
    val deviceType: String,
    val detail: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class CrashLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val timestamp: Long = System.currentTimeMillis(),
    val threadName: String,
    val message: String,
    val stackPreview: String
)

data class TimedPermissionGrant(
    val id: String = UUID.randomUUID().toString(),
    val host: String,
    val permission: String,
    val expiresAt: Long
)

data class SiteDataRankingItem(
    val host: String,
    val cookieCount: Int,
    val estimatedKb: Int,
    val privacyScore: Int,
    val isThirdPartyOnly: Boolean
)

data class BrowsingDataSizeBreakdown(
    val cookiesMb: Float = 0f,
    val cacheMb: Float = 0f,
    val storageMb: Float = 0f,
    val historyMb: Float = 0f,
    val downloadsMetaMb: Float = 0f,
    val faviconCacheMb: Float = 0f
) {
    val totalMb: Float
        get() = cookiesMb + cacheMb + storageMb + historyMb + downloadsMetaMb + faviconCacheMb
}

data class DataPrivacySettings(
    // Cookie & Storage Rules
    val cookieMaxAgePreset: CookieMaxAgePreset = CookieMaxAgePreset.DAYS_7,
    val sessionOnlyCookiesMode: Boolean = false,
    val cookieSessionExceptions: List<String> = listOf("*.google.com", "github.com"),
    val cookieContainerIsolation: Boolean = true,
    val blockFirstPartySets: Boolean = true,
    val storageAccessApiPrompt: Boolean = true,
    val enforceSameSiteLaxDefault: Boolean = true,
    val enforceSecureFlag: Boolean = true,
    val warnCookieSizeOver4Kb: Boolean = true,
    val maxCookiesPerDomain: Int = 50,
    val clearOnDomainExitDomains: List<String> = emptyList(),
    val thirdPartyStoragePartitioning: Boolean = true,
    val crossSiteRedirectCookieBlocker: Boolean = true,
    val blockLegacySharedObjects: Boolean = true,
    val indexedDbQuotaMb: Int = 100,
    val cookieBannerHideOnly: Boolean = false,
    val cookieBannerAutoRejectRules: Boolean = true,
    // Autofill, History & Profile Security
    val autofillDisabledDomains: List<String> = listOf("admin.internal"),
    val searchHistoryLocalOnly: Boolean = true,
    val passwordSaveBlockedDomains: List<String> = emptyList(),
    val disableCreditCardAutofillIncognito: Boolean = true,
    val excludeLocalStorageFromSync: Boolean = true,
    val separateDnsCacheIncognito: Boolean = true,
    val faviconProxyIsolation: Boolean = true,
    val disableAutomaticLinkPreviews: Boolean = true,
    val strictPopupResetPerSession: Boolean = true,
    val stripDownloadReferrer: Boolean = true,
    val safeBrowsingHashPrefixOnly: Boolean = true,
    val phishingUpdateSchedule: PhishingSchedule = PhishingSchedule.DAILY,
    val disableCrashDumpUploads: Boolean = true,
    val disableFirstRunTelemetry: Boolean = true,
    val encryptLocalProfileOnExit: Boolean = false,
    val inMemoryOnlyIncognito: Boolean = true,
    val incognitoIdleLockMinutes: Int = 5,
    val externalLinksTempContainer: Boolean = false,
    val autoCleanTempContainers: Boolean = true,
    // Global Permissions & Hardware Access
    val defaultCameraPolicy: GlobalPermissionPolicy = GlobalPermissionPolicy.ASK,
    val defaultMicPolicy: GlobalPermissionPolicy = GlobalPermissionPolicy.ASK,
    val defaultLocationPolicy: GlobalPermissionPolicy = GlobalPermissionPolicy.ASK,
    val defaultNotificationPolicy: GlobalPermissionPolicy = GlobalPermissionPolicy.BLOCK,
    val autoBlockNotificationPrompts: Boolean = true,
    val permissionExpiryDuration: PermissionExpiryDuration = PermissionExpiryDuration.ONE_HOUR,
    val restrictClipboardWriteWithoutGesture: Boolean = true,
    val usbAutoRevokeOnDetach: Boolean = true,
    val hidTrustedDomains: List<String> = emptyList(),
    val nfcRequireConfirmation: Boolean = true,
    val midiSysExSeparateGate: Boolean = true,
    val blockIdleDetectionApi: Boolean = true,
    val promptWindowManagementApi: Boolean = true,
    val warnLocalFileAccessBanner: Boolean = true,
    // Anti-Fingerprinting & Tracking Parameters
    val fontFingerprintingDefense: Boolean = true,
    val screenResolutionRounding: Boolean = true,
    val spoofedTimezoneByDomain: Map<String, String> = emptyMap(),
    val normalizeAcceptLanguage: Boolean = true,
    val hardwareConcurrencyMask: Int = 4,
    val deviceMemoryMaskGb: Int = 4,
    val disableBatteryApi: Boolean = true,
    val blockSensorApis: Boolean = true,
    val gamepadPrivacyGate: Boolean = true,
    val mediaDevicesEnumLock: Boolean = true,
    val disableWebSpeechApi: Boolean = false,
    val canvasReadbackRandomize: Boolean = true,
    val canvasPromptHiddenExtract: Boolean = true,
    val clientRectsNoise: Boolean = true,
    val webglRendererMaskString: String = "ANGLE (Generic GPU, Vulkan 1.3)",
    val resetWindowNameCrossSite: Boolean = true,
    val spoofHistoryLength: Boolean = true,
    val protectVisitedLinkCss: Boolean = true,
    val blockBeaconApi: Boolean = true,
    val blockPingAttribute: Boolean = true,
    val ampLinkAutoBypass: Boolean = true,
    val crossDomainReferrerStripPath: Boolean = true,
    val trackingQueryParams: List<String> = listOf(
        "utm_source", "utm_medium", "utm_campaign", "utm_term", "utm_content",
        "fbclid", "gclid", "mc_eid", "igshid", "ref", "si", "yclid"
    )
)

data class DataPrivacyUiState(
    val settings: DataPrivacySettings = DataPrivacySettings(),
    val activeHost: String = "",
    val activeHostCookies: List<CookieRecord> = emptyList(),
    val lockedCookieKeys: Set<String> = emptySet(),
    val snapshots: List<CookieSnapshot> = emptyList(),
    val siteInspection: SiteStorageInspection = SiteStorageInspection(),
    val clipboardLogs: List<ClipboardAuditRecord> = emptyList(),
    val hardwareLogs: List<HardwareAuditRecord> = emptyList(),
    val crashLogs: List<CrashLogEntry> = emptyList(),
    val timedGrants: List<TimedPermissionGrant> = emptyList(),
    val bluetoothRememberedDevices: List<String> = listOf("Headset Audio BLE", "Keyboard HID-02"),
    val dataBreakdown: BrowsingDataSizeBreakdown = BrowsingDataSizeBreakdown(),
    val siteRankings: List<SiteDataRankingItem> = emptyList(),
    val activePrivacyScore: Int = 92,
    val hstsResetHosts: List<String> = emptyList(),
    val lastHashPrefixCheck: String? = null,
    val lastCleanedUrl: String? = null,
    val vaultEncryptedTimestamp: Long? = null,
    val statusBanner: String? = null
)
