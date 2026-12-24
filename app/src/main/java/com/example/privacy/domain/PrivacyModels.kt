package com.example.privacy.domain

import java.util.UUID

enum class DnsProvider(val label: String, val dohUrl: String, val dotHost: String) {
    SYSTEM("Sistem Bawaan", "", ""),
    CLOUDFLARE("Cloudflare (1.1.1.1)", "https://cloudflare-dns.com/dns-query", "1dot1dot1dot1.cloudflare-dns.com"),
    QUAD9("Quad9 (Keamanan)", "https://dns.quad9.net/dns-query", "dns.quad9.net"),
    NEXTDNS("NextDNS", "https://dns.nextdns.io", "dns.nextdns.io"),
    ADGUARD("AdGuard DNS", "https://dns.adguard-dns.com/dns-query", "dns.adguard-dns.com"),
    CUSTOM("Kustom", "", "")
}

enum class DnsProtocol(val label: String) {
    DOH("DNS-over-HTTPS (DoH)"),
    DOT("DNS-over-TLS (DoT)")
}

enum class ReferrerPolicy(val label: String, val headerValue: String) {
    STRICT("Asal Situs Saja", "strict-origin-when-cross-origin"),
    SAME_ORIGIN("Domain Sama", "same-origin"),
    NONE("Tanpa Referer", "no-referrer")
}

enum class ClearSchedule(val label: String) {
    OFF("Mati"),
    DAILY("Harian"),
    WEEKLY("Mingguan"),
    MONTHLY("Bulanan")
}

data class PrivacySettings(
    val adBlockerEnabled: Boolean = true,
    val cosmeticFilteringEnabled: Boolean = true,
    val antiTrackerEnabled: Boolean = true,
    val socialEmbedBlockerEnabled: Boolean = true,
    val cryptominingBlockerEnabled: Boolean = true,
    val antiFingerprintingEnabled: Boolean = true,
    val canvasFingerprintBlock: Boolean = true,
    val webglFingerprintMask: Boolean = true,
    val audioContextProtection: Boolean = true,
    val webrtcIpLeakProtection: Boolean = true,
    val blockThirdPartyCookies: Boolean = true,
    val autoDeleteCookiesOnExit: Boolean = false,
    val cookieBannerAutoReject: Boolean = true,
    val stripUrlTrackers: Boolean = true,
    val httpsOnlyMode: Boolean = false,
    val mixedContentBlock: Boolean = true,
    val allowExpiredSslBypass: Boolean = false,
    val phishingProtectionEnabled: Boolean = true,
    val xssAuditorEnabled: Boolean = true,
    val clickjackingProtection: Boolean = true,
    val homographProtection: Boolean = true,
    val popupRedirectBlocker: Boolean = true,
    val doNotTrackEnabled: Boolean = true,
    val globalPrivacyControl: Boolean = true,
    val zeroTelemetryMode: Boolean = true,
    val disablePrefetching: Boolean = true,
    val disableWebFonts: Boolean = false,
    val wasmEnabled: Boolean = true,
    val blockScreenshotsInIncognito: Boolean = true,
    val autoBlurSensitiveInfo: Boolean = false,
    val quietNotificationPrompts: Boolean = true,
    val blockNotifications: Boolean = true,
    val clipboardPromptEnabled: Boolean = true,
    val localNetworkBlock: Boolean = true,
    val locationSpoofingEnabled: Boolean = false,
    val spoofLatitude: Double = -6.2088,
    val spoofLongitude: Double = 106.8456,
    val dnsProvider: DnsProvider = DnsProvider.CLOUDFLARE,
    val dnsProtocol: DnsProtocol = DnsProtocol.DOH,
    val customDnsUrl: String = "",
    val referrerPolicy: ReferrerPolicy = ReferrerPolicy.STRICT,
    val clearSchedule: ClearSchedule = ClearSchedule.OFF,
    val safeModeEnabled: Boolean = false,
    val guestModeEnabled: Boolean = false,
    val profilePinHash: String? = null,
    val masterPasswordHash: String? = null,
    val customFilterLists: List<String> = emptyList(),
    val cookieWhitelist: Set<String> = emptySet(),
    val vpnSplitTunnelBypass: Set<String> = emptySet(),
    val builtInProxyHost: String = "",
    val torRoutingNoticeEnabled: Boolean = false,
    val encryptedSyncPassphraseSet: Boolean = false
)

data class ShieldStats(
    val adsBlocked: Int = 0,
    val trackersBlocked: Int = 0,
    val cryptoBlocked: Int = 0,
    val socialBlocked: Int = 0,
    val phishingBlocked: Int = 0,
    val httpsUpgrades: Int = 0,
    val cookiesRejected: Int = 0,
    val perSiteBlocked: Map<String, Int> = emptyMap()
) {
    val totalBlocked: Int
        get() = adsBlocked + trackersBlocked + cryptoBlocked + socialBlocked + phishingBlocked
}

data class NetworkRequestLog(
    val id: String = UUID.randomUUID().toString(),
    val tabId: String,
    val url: String,
    val host: String,
    val blocked: Boolean,
    val reason: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class SiteSecurityRule(
    val host: String,
    val jsEnabled: Boolean = true,
    val cookiesAllowed: Boolean = false,
    val micAllowed: Boolean = false,
    val cameraAllowed: Boolean = false,
    val locationAllowed: Boolean = false,
    val firewallBlockedDomains: Set<String> = emptySet(),
    val lastUsedAt: Long = System.currentTimeMillis()
)

data class PasswordEntry(
    val id: String = UUID.randomUUID().toString(),
    val site: String,
    val username: String,
    val passwordPlain: String,
    val createdAt: Long = System.currentTimeMillis(),
    val isWeak: Boolean = false,
    val isReused: Boolean = false,
    val breachWarning: String? = null
)

data class CreditCardEntry(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val holderName: String,
    val last4: String,
    val expiry: String,
    val numberPlain: String
)

data class PermissionAuditEntry(
    val id: String = UUID.randomUUID().toString(),
    val host: String,
    val permissionType: String,
    val decision: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class CertificateInfo(
    val host: String,
    val issuedTo: String,
    val issuedBy: String,
    val validFrom: String,
    val validTo: String,
    val isEvOrVerified: Boolean,
    val protocol: String
)

data class DownloadSafetyResult(
    val filename: String,
    val isDangerous: Boolean,
    val reason: String
)

data class BlockDecision(
    val blocked: Boolean,
    val category: BlockCategory = BlockCategory.NONE,
    val reason: String = "Diizinkan"
)

enum class BlockCategory {
    NONE, AD, TRACKER, CRYPTO, SOCIAL, PHISHING, FIREWALL, FONT, MIXED_CONTENT, LOCAL_NETWORK
}

data class SecurityReport(
    val score: Int,
    val grade: String,
    val activeProtectionsCount: Int,
    val totalProtectionsCount: Int,
    val recommendations: List<String>
)
