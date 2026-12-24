package com.example.network.data

import android.content.Context
import com.example.network.domain.CertPinEntry
import com.example.network.domain.ClientCertProfile
import com.example.network.domain.CompressionFallback
import com.example.network.domain.CustomHeaderRule
import com.example.network.domain.DomainProxyRule
import com.example.network.domain.HostOverrideRule
import com.example.network.domain.HttpProtocolMode
import com.example.network.domain.IpStackPriority
import com.example.network.domain.NetworkProtocolSettings
import com.example.network.domain.ProxyType
import com.example.network.domain.SplitHorizonDnsRule
import com.example.network.domain.StrictReferrerMode
import org.json.JSONArray
import org.json.JSONObject

class NetworkRepository(context: Context) {

    private val prefs = context.getSharedPreferences("wbroser_network_v1", Context.MODE_PRIVATE)

    fun loadSettings(): NetworkProtocolSettings {
        val raw = prefs.getString("settings_json", null) ?: return NetworkProtocolSettings()
        return runCatching {
            val o = JSONObject(raw)
            val proxies = mutableListOf<DomainProxyRule>()
            o.optJSONArray("proxyRules")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val p = arr.getJSONObject(i)
                    proxies.add(
                        DomainProxyRule(
                            id = p.optString("id"),
                            domainPattern = p.optString("domain"),
                            proxyType = runCatching { ProxyType.valueOf(p.optString("type")) }.getOrDefault(ProxyType.SOCKS5),
                            host = p.optString("host"),
                            port = p.optInt("port", 1080),
                            username = p.optString("user"),
                            remoteDns = p.optBoolean("rdns", true),
                            isFailover = p.optBoolean("failover", false),
                            lastLatencyMs = p.optInt("lat", -1),
                            enabled = p.optBoolean("en", true)
                        )
                    )
                }
            }
            val hosts = mutableListOf<HostOverrideRule>()
            o.optJSONArray("hostOverrides")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val h = arr.getJSONObject(i)
                    hosts.add(HostOverrideRule(h.optString("id"), h.optString("dom"), h.optString("ip"), h.optBoolean("en", true)))
                }
            }
            val splits = mutableListOf<SplitHorizonDnsRule>()
            o.optJSONArray("splitDns")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val s = arr.getJSONObject(i)
                    splits.add(SplitHorizonDnsRule(s.optString("id"), s.optString("suf"), s.optString("ip"), s.optBoolean("doh", false)))
                }
            }
            val hdrs = mutableListOf<CustomHeaderRule>()
            o.optJSONArray("customHeaders")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val r = arr.getJSONObject(i)
                    hdrs.add(CustomHeaderRule(r.optString("id"), r.optString("dom"), r.optString("name"), r.optString("val"), r.optBoolean("en", true)))
                }
            }
            val pins = mutableListOf<CertPinEntry>()
            o.optJSONArray("certPins")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val c = arr.getJSONObject(i)
                    pins.add(CertPinEntry(c.optString("id"), c.optString("host"), c.optString("sha"), c.optLong("ts")))
                }
            }
            val certs = mutableListOf<ClientCertProfile>()
            o.optJSONArray("clientCerts")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val c = arr.getJSONObject(i)
                    certs.add(ClientCertProfile(c.optString("id"), c.optString("alias"), c.optString("host"), c.optString("cn"), c.optString("iss")))
                }
            }
            val uaMap = linkedMapOf<String, String>()
            o.optJSONObject("uaMap")?.let { u -> u.keys().forEach { k -> uaMap[k] = u.optString(k) } }

            NetworkProtocolSettings(
                proxyRules = proxies,
                pacEnabled = o.optBoolean("pacEn", false),
                pacScriptContent = o.optString("pacScript", NetworkProtocolSettings().pacScriptContent),
                failoverProxyEnabled = o.optBoolean("failover", true),
                subnetWhitelist = jsonArrToList(o.optJSONArray("subnets")).ifEmpty { NetworkProtocolSettings().subnetWhitelist },
                bypassIntranetNames = o.optBoolean("bypassIntranet", true),
                boundInterfaceName = o.optString("boundIface", "Otomatis (Semua Antarmuka)"),
                hostOverrides = hosts,
                keepAliveTimeoutSec = o.optInt("keepAlive", 60),
                httpProtocolMode = runCatching { HttpProtocolMode.valueOf(o.optString("httpMode")) }.getOrDefault(HttpProtocolMode.AUTO_H3),
                tcpFastOpenEnabled = o.optBoolean("tfo", true),
                customMtuBytes = o.optInt("mtu", 1500),
                retryBackoffMs = o.optInt("backoff", 1200),
                ipStackPriority = runCatching { IpStackPriority.valueOf(o.optString("ipPrio")) }.getOrDefault(IpStackPriority.AUTO),
                wsKeepAliveSec = o.optInt("wsPing", 30),
                maxConnectionsPerServer = o.optInt("maxConnSrv", 6),
                maxTotalConnections = o.optInt("maxConnTot", 64),
                flakinessToleranceEnabled = o.optBoolean("flakyTol", true),
                httpRangeEnforcerEnabled = o.optBoolean("rangeEnf", true),
                zeroRttReplayProtection = o.optBoolean("zeroRtt", true),
                priorityQueuingEnabled = o.optBoolean("prioQ", true),
                streamPrioritizationEnabled = o.optBoolean("streamPrio", true),
                uploadSpeedLimitKbps = o.optInt("ulLimit", 0),
                chunkedTransferEnabled = o.optBoolean("chunked", true),
                compressionFallback = runCatching { CompressionFallback.valueOf(o.optString("comp")) }.getOrDefault(CompressionFallback.ALL_BROTLI_GZIP),
                httpErrorAutoReload = o.optBoolean("errReload", false),
                dnssecValidationEnforced = o.optBoolean("dnssec", true),
                customLocalDnsIp = o.optString("customDns", ""),
                dnsCacheTtlSec = o.optInt("dnsTtl", 300),
                splitHorizonRules = splits.ifEmpty { NetworkProtocolSettings().splitHorizonRules },
                mdnsDiscoveryEnabled = o.optBoolean("mdns", true),
                prefetchDnsOnHover = o.optBoolean("hoverDns", true),
                preconnectDisabled = o.optBoolean("noPreconn", false),
                dnsRebindingProtection = o.optBoolean("rebind", true),
                doqEnabled = o.optBoolean("doqEn", false),
                doqServerHost = o.optString("doqHost", "dns.adguard-dns.com"),
                echEnabled = o.optBoolean("ech", true),
                ohttpRelayEnabled = o.optBoolean("ohttpEn", false),
                ohttpRelayUrl = o.optString("ohttpUrl", "https://ohttp-relay.example.net/gateway"),
                customUaByDomain = uaMap,
                acceptLanguageHeader = o.optString("accLang", "id-ID,id;q=0.9,en-US;q=0.8"),
                stripClientHints = o.optBoolean("stripCh", true),
                enforceDntGpcHeaders = o.optBoolean("dntGpc", true),
                customRequestHeaders = hdrs,
                stripResponseRefreshHeaders = o.optBoolean("stripRef", true),
                strictReferrerMode = runCatching { StrictReferrerMode.valueOf(o.optString("refMode")) }.getOrDefault(StrictReferrerMode.SAME_ORIGIN),
                originPathProtection = o.optBoolean("origProt", true),
                subdomainCookieIsolation = o.optBoolean("subCookie", false),
                corsPreflightCacheSec = o.optInt("corsTtl", 600),
                stripEtagTracking = o.optBoolean("stripEtag", false),
                lastModifiedVerify = o.optBoolean("lastMod", true),
                blockedSchemes = jsonArrToList(o.optJSONArray("blkSchemes")).ifEmpty { NetworkProtocolSettings().blockedSchemes },
                offlineModeGlobal = o.optBoolean("offline", false),
                offlineAutoRetry = o.optBoolean("autoRetry", true),
                meteredAutoDetection = o.optBoolean("meteredAuto", true),
                suspendBgOnMetered = o.optBoolean("bgSusp", true),
                bgTabSocketLimiter = o.optBoolean("bgSock", true),
                slowNetLowResImages = o.optBoolean("lowRes", true),
                cookieFreeCdnLocal = o.optBoolean("cdnLocal", true),
                localFontReplacement = o.optBoolean("localFont", false),
                dailyQuotaAlertMb = o.optInt("dailyMb", 500),
                monthlyQuotaLimitMb = o.optInt("monthlyMb", 5000),
                tlsSessionTicketsEnabled = o.optBoolean("tlsTickets", false),
                tlsCipherPreset = o.optString("cipher", "TLS 1.3 AEAD + ECDHE-RSA"),
                ocspStaplingVerify = o.optBoolean("ocsp", true),
                certPins = pins,
                selfSignedWhitelist = jsonArrToList(o.optJSONArray("selfSigned")).ifEmpty { NetworkProtocolSettings().selfSignedWhitelist },
                clientCerts = certs,
                maxRedirectLimit = o.optInt("maxRedir", 10),
                blockMetaRefresh = o.optBoolean("metaRef", true),
                webrtcRelayOnlyTurn = o.optBoolean("rtcTurn", true),
                webrtcLocalIpMdnsMasking = o.optBoolean("rtcMdns", true),
                blockMixedPassiveContent = o.optBoolean("mixPassive", true),
                warnInsecureFormSubmission = o.optBoolean("insecForm", true),
                hstsPinnedHosts = jsonArrToList(o.optJSONArray("hsts")).ifEmpty { NetworkProtocolSettings().hstsPinnedHosts },
                sameSiteConnectionIsolation = o.optBoolean("sameSiteIso", true),
                tlsDowngradeBlock = o.optBoolean("tlsDownBlk", true),
                ipLiteralHttpsWarn = o.optBoolean("ipLitWarn", true),
                persistentCachePartitioning = o.optBoolean("cachePart", true)
            )
        }.getOrDefault(NetworkProtocolSettings())
    }

    fun saveSettings(s: NetworkProtocolSettings) {
        val o = JSONObject()
        o.put("proxyRules", JSONArray().apply {
            s.proxyRules.forEach {
                put(JSONObject().put("id", it.id).put("domain", it.domainPattern).put("type", it.proxyType.name)
                    .put("host", it.host).put("port", it.port).put("user", it.username).put("rdns", it.remoteDns)
                    .put("failover", it.isFailover).put("lat", it.lastLatencyMs).put("en", it.enabled))
            }
        })
        o.put("pacEn", s.pacEnabled)
        o.put("pacScript", s.pacScriptContent)
        o.put("failover", s.failoverProxyEnabled)
        o.put("subnets", JSONArray(s.subnetWhitelist))
        o.put("bypassIntranet", s.bypassIntranetNames)
        o.put("boundIface", s.boundInterfaceName)
        o.put("hostOverrides", JSONArray().apply {
            s.hostOverrides.forEach { put(JSONObject().put("id", it.id).put("dom", it.domain).put("ip", it.ipAddress).put("en", it.enabled)) }
        })
        o.put("keepAlive", s.keepAliveTimeoutSec)
        o.put("httpMode", s.httpProtocolMode.name)
        o.put("tfo", s.tcpFastOpenEnabled)
        o.put("mtu", s.customMtuBytes)
        o.put("backoff", s.retryBackoffMs)
        o.put("ipPrio", s.ipStackPriority.name)
        o.put("wsPing", s.wsKeepAliveSec)
        o.put("maxConnSrv", s.maxConnectionsPerServer)
        o.put("maxConnTot", s.maxTotalConnections)
        o.put("flakyTol", s.flakinessToleranceEnabled)
        o.put("rangeEnf", s.httpRangeEnforcerEnabled)
        o.put("zeroRtt", s.zeroRttReplayProtection)
        o.put("prioQ", s.priorityQueuingEnabled)
        o.put("streamPrio", s.streamPrioritizationEnabled)
        o.put("ulLimit", s.uploadSpeedLimitKbps)
        o.put("chunked", s.chunkedTransferEnabled)
        o.put("comp", s.compressionFallback.name)
        o.put("errReload", s.httpErrorAutoReload)
        o.put("dnssec", s.dnssecValidationEnforced)
        o.put("customDns", s.customLocalDnsIp)
        o.put("dnsTtl", s.dnsCacheTtlSec)
        o.put("splitDns", JSONArray().apply {
            s.splitHorizonRules.forEach { put(JSONObject().put("id", it.id).put("suf", it.domainSuffix).put("ip", it.resolverIp).put("doh", it.useDoH)) }
        })
        o.put("mdns", s.mdnsDiscoveryEnabled)
        o.put("hoverDns", s.prefetchDnsOnHover)
        o.put("noPreconn", s.preconnectDisabled)
        o.put("rebind", s.dnsRebindingProtection)
        o.put("doqEn", s.doqEnabled)
        o.put("doqHost", s.doqServerHost)
        o.put("ech", s.echEnabled)
        o.put("ohttpEn", s.ohttpRelayEnabled)
        o.put("ohttpUrl", s.ohttpRelayUrl)
        o.put("uaMap", JSONObject(s.customUaByDomain))
        o.put("accLang", s.acceptLanguageHeader)
        o.put("stripCh", s.stripClientHints)
        o.put("dntGpc", s.enforceDntGpcHeaders)
        o.put("customHeaders", JSONArray().apply {
            s.customRequestHeaders.forEach { put(JSONObject().put("id", it.id).put("dom", it.domainPattern).put("name", it.headerName).put("val", it.headerValue).put("en", it.enabled)) }
        })
        o.put("stripRef", s.stripResponseRefreshHeaders)
        o.put("refMode", s.strictReferrerMode.name)
        o.put("origProt", s.originPathProtection)
        o.put("subCookie", s.subdomainCookieIsolation)
        o.put("corsTtl", s.corsPreflightCacheSec)
        o.put("stripEtag", s.stripEtagTracking)
        o.put("lastMod", s.lastModifiedVerify)
        o.put("blkSchemes", JSONArray(s.blockedSchemes))
        o.put("offline", s.offlineModeGlobal)
        o.put("autoRetry", s.offlineAutoRetry)
        o.put("meteredAuto", s.meteredAutoDetection)
        o.put("bgSusp", s.suspendBgOnMetered)
        o.put("bgSock", s.bgTabSocketLimiter)
        o.put("lowRes", s.slowNetLowResImages)
        o.put("cdnLocal", s.cookieFreeCdnLocal)
        o.put("localFont", s.localFontReplacement)
        o.put("dailyMb", s.dailyQuotaAlertMb)
        o.put("monthlyMb", s.monthlyQuotaLimitMb)
        o.put("tlsTickets", s.tlsSessionTicketsEnabled)
        o.put("cipher", s.tlsCipherPreset)
        o.put("ocsp", s.ocspStaplingVerify)
        o.put("certPins", JSONArray().apply {
            s.certPins.forEach { put(JSONObject().put("id", it.id).put("host", it.host).put("sha", it.sha256Fingerprint).put("ts", it.pinnedAtMs)) }
        })
        o.put("selfSigned", JSONArray(s.selfSignedWhitelist))
        o.put("clientCerts", JSONArray().apply {
            s.clientCerts.forEach { put(JSONObject().put("id", it.id).put("alias", it.alias).put("host", it.hostPattern).put("cn", it.subjectCn).put("iss", it.issuer)) }
        })
        o.put("maxRedir", s.maxRedirectLimit)
        o.put("metaRef", s.blockMetaRefresh)
        o.put("rtcTurn", s.webrtcRelayOnlyTurn)
        o.put("rtcMdns", s.webrtcLocalIpMdnsMasking)
        o.put("mixPassive", s.blockMixedPassiveContent)
        o.put("insecForm", s.warnInsecureFormSubmission)
        o.put("hsts", JSONArray(s.hstsPinnedHosts))
        o.put("sameSiteIso", s.sameSiteConnectionIsolation)
        o.put("tlsDownBlk", s.tlsDowngradeBlock)
        o.put("ipLitWarn", s.ipLiteralHttpsWarn)
        o.put("cachePart", s.persistentCachePartitioning)
        prefs.edit().putString("settings_json", o.toString()).apply()
    }

    fun loadMonthlyBytes(): Long = prefs.getLong("monthly_bytes", 0L)
    fun saveMonthlyBytes(bytes: Long) = prefs.edit().putLong("monthly_bytes", bytes).apply()

    fun loadDomainUsage(): Map<String, Long> {
        val raw = prefs.getString("domain_usage_json", null) ?: return emptyMap()
        return runCatching {
            val jo = JSONObject(raw)
            val m = linkedMapOf<String, Long>()
            jo.keys().forEach { k -> m[k] = jo.optLong(k, 0L) }
            m
        }.getOrDefault(emptyMap())
    }

    fun saveDomainUsage(map: Map<String, Long>) {
        prefs.edit().putString("domain_usage_json", JSONObject(map).toString()).apply()
    }

    fun loadEncryptedProxyVault(): String? = prefs.getString("proxy_vault_blob", null)
    fun saveEncryptedProxyVault(blob: String) = prefs.edit().putString("proxy_vault_blob", blob).apply()

    private fun jsonArrToList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
    }
}
