package com.example.enterprise.domain

import java.util.UUID

enum class PolicyPrecedence(val label: String) {
    MACHINE_FIRST("Perangkat → Pengguna → Lokal"),
    USER_FIRST("Pengguna → Perangkat → Lokal"),
    LOCAL_PREF("Lokal → Pengguna → Perangkat")
}

enum class DownloadRestrictionLevel(val label: String) {
    NONE("Izinkan Semua"),
    DANGEROUS_FILES("Blokir File Berbahaya"),
    RISKY_FILES("Blokir File Berisiko"),
    ALL_BLOCKED("Blokir Semua Unduhan")
}

enum class UpdateChannel(val label: String) {
    EXTENDED_STABLE("Extended Stable"),
    STABLE("Stable"),
    BETA("Beta")
}

enum class SafeBrowsingLockLevel(val label: String) {
    STANDARD("Standar"),
    ENHANCED("Ditingkatkan (Terkunci)")
}

enum class PolicySource(val label: String) {
    MACHINE_GPO("GPO Perangkat"),
    USER_MDM("MDM Pengguna"),
    CLOUD_SYNC("Sinkronisasi Cloud"),
    LOCAL_ADMIN("Admin Lokal")
}

enum class ValidationSeverity(val label: String) {
    OK("Valid"),
    WARN("Peringatan"),
    ERROR("Galat")
}

data class ManagedBookmarkItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String
)

data class ClientCertRule(
    val id: String = UUID.randomUUID().toString(),
    val domainPattern: String,
    val issuerCn: String
)

data class PolicyAuditEntry(
    val id: String = UUID.randomUUID().toString(),
    val timestampMs: Long = System.currentTimeMillis(),
    val category: String,
    val action: String,
    val target: String,
    val outcome: String
)

data class PolicyValidationIssue(
    val severity: ValidationSeverity,
    val path: String,
    val message: String
)

data class ResolvedPolicyRow(
    val key: String,
    val title: String,
    val value: String,
    val source: PolicySource,
    val locked: Boolean
)

data class UrlAccessDecision(
    val allowed: Boolean,
    val reason: String = "",
    val contactEmail: String = ""
)

data class DlpScanResult(
    val blocked: Boolean,
    val matchedRules: List<String>
)

data class EnterprisePolicyConfig(
    val organizationName: String = "Organisasi Anda",
    val managedBannerEnabled: Boolean = false,
    val itHelpdeskUrl: String = "https://helpdesk.internal",
    val managedContactEmail: String = "it-security@perusahaan.com",
    val customBlockedMessage: String = "Akses ke halaman ini dibatasi oleh kebijakan keamanan organisasi.",
    val emergencyBroadcast: String = "",
    val precedenceRule: PolicyPrecedence = PolicyPrecedence.MACHINE_FIRST,
    val cloudPolicyAutoSync: Boolean = true,
    val cloudSyncEndpoint: String = "https://mdm.internal/policies",
    val workProfileBadgeEnabled: Boolean = false,
    val profileSeparationEnforced: Boolean = false,
    val signInDomainRestriction: String = "",
    val disableAddNewProfile: Boolean = false,
    val mandatoryStartupUrls: String = "",
    val customHomepageUrl: String = "",
    val showHomeButtonLocked: Boolean? = null,
    val customNewTabUrl: String = "",
    val disableNewTabNewsWidgets: Boolean = false,
    val defaultSearchProviderLock: String = "",
    val enforcedProxyServer: String = "",
    val kerberosNegotiateEnabled: Boolean = true,
    val ntlmFallbackEnabled: Boolean = false,
    val authServerAllowlist: String = "*.internal, *.perusahaan.com",
    val urlBlocklist: String = "",
    val urlAllowlistExceptions: String = "",
    val forceInstalledExtensions: String = "",
    val extensionAllowlist: String = "",
    val extensionBlocklist: String = "",
    val restrictExternalExtensionSource: Boolean = true,
    val disableIncognito: Boolean = false,
    val forceIncognitoEphemeral: Boolean = false,
    val disableGuestMode: Boolean = false,
    val disableDevTools: Boolean = false,
    val disablePasswordManager: Boolean = false,
    val forceExternalPasswordManagerId: String = "",
    val disableBrowserSync: Boolean = false,
    val localOnlySyncServer: String = "",
    val downloadDirectoryLock: String = "",
    val downloadRestriction: DownloadRestrictionLevel = DownloadRestrictionLevel.DANGEROUS_FILES,
    val disableSavingWebpages: Boolean = false,
    val disablePrinting: Boolean = false,
    val printWatermarkEnabled: Boolean = false,
    val printWatermarkTemplate: String = "{USER} • {IP} • {DATE}",
    val disableScreenCapture: Boolean = false,
    val restrictClipboardCopyInternal: Boolean = false,
    val restrictClipboardPasteExternal: Boolean = false,
    val uploadDomainAllowlist: String = "",
    val downloadDomainAllowlist: String = "",
    val dlpRegexPatterns: String = "\\b(?:\\d[ -]*?){13,16}\\b\nAKIA[0-9A-Z]{16}",
    val autoLaunchWebApps: String = "",
    val kioskAutoRestart: Boolean = false,
    val kioskIdleTimeoutMinutes: Int = 0,
    val kioskVirtualKeyboardTrigger: Boolean = false,
    val updateChannel: UpdateChannel = UpdateChannel.EXTENDED_STABLE,
    val targetVersionPrefixLock: String = "131.",
    val updateTimeWindow: String = "22:00-04:00",
    val updateBandwidthCapKbps: Int = 2048,
    val p2pLanUpdateCaching: Boolean = false,
    val rollbackTargetVersion: String = "",
    val disableAutomaticUpdatesOffline: Boolean = false,
    val offlineLocalUpdateRepo: String = "http://updates.internal",
    val disableTelemetryAndCrash: Boolean = true,
    val customCrashReportServer: String = "",
    val enterpriseRootCaCount: Int = 0,
    val enterpriseRootCaNames: String = "",
    val disableCertErrorBypass: Boolean = false,
    val smartCardPkcs11Enabled: Boolean = false,
    val safeBrowsingLevel: SafeBrowsingLockLevel = SafeBrowsingLockLevel.ENHANCED,
    val requireHardwareSecurityKey: Boolean = false,
    val disableRemoteDebuggingPort: Boolean = true,
    val disableCommandLineOverrides: Boolean = true,
    val clearBrowsingDataOnExit: Boolean = false,
    val idleSessionLockMinutes: Int = 0,
    val disableAutofillCreditCard: Boolean = false,
    val disableAutofillAddress: Boolean = false,
    val defaultAllowJs: Boolean = true,
    val defaultAllowImages: Boolean = true,
    val defaultAllowCookies: Boolean = true,
    val defaultAllowNotifications: Boolean = false,
    val defaultAllowLocation: Boolean = false,
    val autoplayAllowedUrls: String = "",
    val mediaStreamAllowedUrls: String = "",
    val screenShareAllowedUrls: String = "",
    val legacyBrowserRedirectUrls: String = "",
    val dualBrowserMainList: String = "",
    val disableExperimentalFlags: Boolean = false,
    val disableBackgroundMode: Boolean = false,
    val vdiOptimizationEnabled: Boolean = false,
    val roamingProfileExclusions: String = "Cache, Code Cache, GPUCache, Service Worker",
    val networkDiskQuotaMb: Int = 512,
    val syslogForwardingEnabled: Boolean = false,
    val examLockdownMode: Boolean = false,
    val examWhitelistDomains: String = "",
    val disableTranslate: Boolean = false,
    val disableCloudSpellcheck: Boolean = false,
    val hardwareAccelerationLock: Boolean? = null,
    val defaultZoomPercent: Int = 100,
    val enforcedLanguageTag: String = "id-ID",
    val gdprAutoAcceptInternalDomains: String = "*.internal"
)

data class EnterpriseUiState(
    val config: EnterprisePolicyConfig = EnterprisePolicyConfig(),
    val managedBookmarks: List<ManagedBookmarkItem> = emptyList(),
    val clientCertRules: List<ClientCertRule> = emptyList(),
    val auditLogs: List<PolicyAuditEntry> = emptyList(),
    val lastSyncedAtMs: Long = 0L,
    val isSessionLocked: Boolean = false,
    val validatorIssues: List<PolicyValidationIssue> = emptyList(),
    val validatorSummary: String = "",
    val statusBanner: String? = null
)
