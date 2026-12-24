package com.example.network.domain

import java.util.UUID

enum class ProxyType(val label: String) {
    DIRECT("Langsung (Direct)"),
    HTTP("HTTP Proxy"),
    HTTPS("HTTPS Proxy"),
    SOCKS5("SOCKS5 Proxy")
}

enum class HttpProtocolMode(val label: String) {
    AUTO_H3("Otomatis (HTTP/3 & H2)"),
    FORCE_HTTP2("Paksa HTTP/2"),
    FORCE_HTTP1("Paksa HTTP/1.1")
}

enum class IpStackPriority(val label: String) {
    AUTO("Otomatis Sistem"),
    IPV6_FIRST("Prioritas IPv6"),
    IPV4_FIRST("Prioritas IPv4")
}

enum class CompressionFallback(val label: String) {
    ALL_BROTLI_GZIP("Brotli + Gzip + Deflate"),
    GZIP_DEFLATE("Gzip + Deflate Saja"),
    NONE_RAW("Tanpa Kompresi (Raw)")
}

enum class StrictReferrerMode(val label: String) {
    DEFAULT("Bawaan Situs"),
    SAME_ORIGIN("Same-Origin Saja"),
    NO_REFERRER("Sembunyikan Referrer")
}

data class DomainProxyRule(
    val id: String = UUID.randomUUID().toString(),
    val domainPattern: String,
    val proxyType: ProxyType = ProxyType.SOCKS5,
    val host: String,
    val port: Int = 1080,
    val username: String = "",
    val remoteDns: Boolean = true,
    val isFailover: Boolean = false,
    val lastLatencyMs: Int = -1,
    val enabled: Boolean = true
)

data class HostOverrideRule(
    val id: String = UUID.randomUUID().toString(),
    val domain: String,
    val ipAddress: String,
    val enabled: Boolean = true
)

data class SplitHorizonDnsRule(
    val id: String = UUID.randomUUID().toString(),
    val domainSuffix: String,
    val resolverIp: String,
    val useDoH: Boolean = false
)

data class CustomHeaderRule(
    val id: String = UUID.randomUUID().toString(),
    val domainPattern: String,
    val headerName: String,
    val headerValue: String,
    val enabled: Boolean = true
)

data class CertPinEntry(
    val id: String = UUID.randomUUID().toString(),
    val host: String,
    val sha256Fingerprint: String,
    val pinnedAtMs: Long = System.currentTimeMillis()
)

data class ClientCertProfile(
    val id: String = UUID.randomUUID().toString(),
    val alias: String,
    val hostPattern: String,
    val subjectCn: String,
    val issuer: String = "Internal CA"
)

data class DnsQueryLog(
    val id: String = UUID.randomUUID().toString(),
    val domain: String,
    val resolver: String,
    val resolvedIps: String,
    val rttMs: Long,
    val dnssecValid: Boolean,
    val blockedRebinding: Boolean = false,
    val timestampMs: Long = System.currentTimeMillis()
)

data class RedirectHopEntry(
    val id: String = UUID.randomUUID().toString(),
    val fromUrl: String,
    val toUrl: String,
    val statusCode: Int,
    val timestampMs: Long = System.currentTimeMillis()
)

data class NetworkEventLog(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val detail: String,
    val timestampMs: Long = System.currentTimeMillis()
)

data class TabNetworkStats(
    val tabId: String,
    val title: String,
    val rxBytes: Long = 0L,
    val txBytes: Long = 0L,
    val lastStatusCode: Int = 200
)

data class SimulationPreset(
    val name: String = "Normal (Tanpa Batas)",
    val latencyMs: Int = 0,
    val packetLossPct: Int = 0,
    val downloadKbps: Int = 0,
    val uploadKbps: Int = 0
)

data class NetworkProtocolSettings(
    // Proxy & Routing (1001-1004, 1044, 1059-1061, 1088)
    val proxyRules: List<DomainProxyRule> = emptyList(),
    val pacEnabled: Boolean = false,
    val pacScriptContent: String = "function FindProxyForURL(url, host) {\n  if (dnsDomainIs(host, \".corp\")) return \"SOCKS5 127.0.0.1:1080\";\n  return \"DIRECT\";\n}",
    val failoverProxyEnabled: Boolean = true,
    val subnetWhitelist: List<String> = listOf("127.0.0.0/8", "192.168.0.0/16", "10.0.0.0/8"),
    val bypassIntranetNames: Boolean = true,
    val boundInterfaceName: String = "Otomatis (Semua Antarmuka)",
    val hostOverrides: List<HostOverrideRule> = emptyList(),

    // Transport & HTTP (1005-1011, 1019, 1033-1034, 1065, 1069-1070, 1082-1086, 1098)
    val keepAliveTimeoutSec: Int = 60,
    val httpProtocolMode: HttpProtocolMode = HttpProtocolMode.AUTO_H3,
    val tcpFastOpenEnabled: Boolean = true,
    val customMtuBytes: Int = 1500,
    val retryBackoffMs: Int = 1200,
    val ipStackPriority: IpStackPriority = IpStackPriority.AUTO,
    val wsKeepAliveSec: Int = 30,
    val maxConnectionsPerServer: Int = 6,
    val maxTotalConnections: Int = 64,
    val flakinessToleranceEnabled: Boolean = true,
    val httpRangeEnforcerEnabled: Boolean = true,
    val zeroRttReplayProtection: Boolean = true,
    val priorityQueuingEnabled: Boolean = true,
    val streamPrioritizationEnabled: Boolean = true,
    val uploadSpeedLimitKbps: Int = 0,
    val chunkedTransferEnabled: Boolean = true,
    val compressionFallback: CompressionFallback = CompressionFallback.ALL_BROTLI_GZIP,
    val httpErrorAutoReload: Boolean = false,

    // DNS & Resolvers (1012-1018, 1036-1037, 1075, 1093-1095)
    val dnssecValidationEnforced: Boolean = true,
    val customLocalDnsIp: String = "",
    val dnsCacheTtlSec: Int = 300,
    val splitHorizonRules: List<SplitHorizonDnsRule> = listOf(
        SplitHorizonDnsRule(domainSuffix = ".local", resolverIp = "224.0.0.251", useDoH = false)
    ),
    val mdnsDiscoveryEnabled: Boolean = true,
    val prefetchDnsOnHover: Boolean = true,
    val preconnectDisabled: Boolean = false,
    val dnsRebindingProtection: Boolean = true,
    val doqEnabled: Boolean = false,
    val doqServerHost: String = "dns.adguard-dns.com",
    val echEnabled: Boolean = true,
    val ohttpRelayEnabled: Boolean = false,
    val ohttpRelayUrl: String = "https://ohttp-relay.example.net/gateway",

    // Headers & Content (1024-1029, 1072-1074, 1079-1081, 1089)
    val customUaByDomain: Map<String, String> = emptyMap(),
    val acceptLanguageHeader: String = "id-ID,id;q=0.9,en-US;q=0.8",
    val stripClientHints: Boolean = true,
    val enforceDntGpcHeaders: Boolean = true,
    val customRequestHeaders: List<CustomHeaderRule> = emptyList(),
    val stripResponseRefreshHeaders: Boolean = true,
    val strictReferrerMode: StrictReferrerMode = StrictReferrerMode.SAME_ORIGIN,
    val originPathProtection: Boolean = true,
    val subdomainCookieIsolation: Boolean = false,
    val corsPreflightCacheSec: Int = 600,
    val stripEtagTracking: Boolean = false,
    val lastModifiedVerify: Boolean = true,
    val blockedSchemes: List<String> = listOf("ms-msdt:", "search-ms:", "javascript:"),

    // Quota & Offline (1030-1032, 1035, 1049-1050, 1062-1064, 1066)
    val offlineModeGlobal: Boolean = false,
    val offlineAutoRetry: Boolean = true,
    val meteredAutoDetection: Boolean = true,
    val suspendBgOnMetered: Boolean = true,
    val bgTabSocketLimiter: Boolean = true,
    val slowNetLowResImages: Boolean = true,
    val cookieFreeCdnLocal: Boolean = true,
    val localFontReplacement: Boolean = false,
    val dailyQuotaAlertMb: Int = 500,
    val monthlyQuotaLimitMb: Int = 5000,

    // TLS, Security & Isolation (1038-1043, 1053-1054, 1067-1068, 1076-1078, 1090-1092, 1097)
    val tlsSessionTicketsEnabled: Boolean = false,
    val tlsCipherPreset: String = "TLS 1.3 AEAD + ECDHE-RSA",
    val ocspStaplingVerify: Boolean = true,
    val certPins: List<CertPinEntry> = emptyList(),
    val selfSignedWhitelist: List<String> = listOf("localhost", "127.0.0.1", "nas.local"),
    val clientCerts: List<ClientCertProfile> = emptyList(),
    val maxRedirectLimit: Int = 10,
    val blockMetaRefresh: Boolean = true,
    val webrtcRelayOnlyTurn: Boolean = true,
    val webrtcLocalIpMdnsMasking: Boolean = true,
    val blockMixedPassiveContent: Boolean = true,
    val warnInsecureFormSubmission: Boolean = true,
    val hstsPinnedHosts: List<String> = listOf("accounts.google.com", "github.com"),
    val sameSiteConnectionIsolation: Boolean = true,
    val tlsDowngradeBlock: Boolean = true,
    val ipLiteralHttpsWarn: Boolean = true,
    val persistentCachePartitioning: Boolean = true,

    // Network Simulation Preset (1096)
    val simPreset: SimulationPreset = SimulationPreset()
)

data class NetworkUiState(
    val settings: NetworkProtocolSettings = NetworkProtocolSettings(),
    val dnsQueryLogs: List<DnsQueryLog> = emptyList(),
    val dnsCacheEntries: Map<String, String> = emptyMap(),
    val redirectChain: List<RedirectHopEntry> = emptyList(),
    val eventTimeline: List<NetworkEventLog> = listOf(
        NetworkEventLog(title = "Subsistem Jaringan Siap", detail = "Pemantau TrafficStats & NetworkCallback aktif.")
    ),
    val tabStats: Map<String, TabNetworkStats> = emptyMap(),
    val domainUsageBytes: Map<String, Long> = emptyMap(),
    val rxBandwidthHistoryKbps: List<Float> = List(24) { 0f },
    val txBandwidthHistoryKbps: List<Float> = List(24) { 0f },
    val currentRxKbps: Float = 0f,
    val currentTxKbps: Float = 0f,
    val totalMonthlyBytes: Long = 0L,
    val isConnectionMetered: Boolean = false,
    val isNetworkOnline: Boolean = true,
    val captivePortalDetected: Boolean = false,
    val captivePortalUrl: String = "http://connectivitycheck.gstatic.com/generate_204",
    val activeInterfaces: List<String> = listOf("Otomatis (Semua Antarmuka)"),
    val ipv6PrivacyReport: String = "Belum diperiksa",
    val tlsAlpnReport: String = "Masukkan host lalu ketuk Uji TLS / ALPN.",
    val utilityToolOutput: String = "Hasil Ping / Traceroute / Whois / Cek Port akan tampil di sini.",
    val remoteExplorerOutput: String = "Pilih protokol (FTP, FTPS, SFTP, WebDAV, Gemini, Gopher) dan ketuk Jelajahi.",
    val remoteExplorerLinks: List<String> = emptyList(),
    val isToolRunning: Boolean = false,
    val proxyVaultUnlocked: Boolean = false,
    val proxyVaultCredentials: Map<String, String> = emptyMap(),
    val quotaAlertTriggered: Boolean = false,
    val statusBanner: String? = null
)
