package com.example.privacy.data

import android.content.Context
import com.example.privacy.domain.ClearSchedule
import com.example.privacy.domain.CreditCardEntry
import com.example.privacy.domain.DnsProtocol
import com.example.privacy.domain.DnsProvider
import com.example.privacy.domain.PasswordEntry
import com.example.privacy.domain.PermissionAuditEntry
import com.example.privacy.domain.PrivacySettings
import com.example.privacy.domain.ReferrerPolicy
import com.example.privacy.domain.ShieldStats
import com.example.privacy.domain.SiteSecurityRule
import org.json.JSONArray
import org.json.JSONObject

class PrivacyRepository(context: Context) {
    private val prefs = context.getSharedPreferences("wbroser_privacy_prefs", Context.MODE_PRIVATE)

    fun loadSettings(): PrivacySettings {
        val raw = prefs.getString("settings_json", null) ?: return PrivacySettings()
        return runCatching {
            val j = JSONObject(raw)
            val customFilters = j.optJSONArray("customFilterLists")?.toStringList().orEmpty()
            val whitelist = j.optJSONArray("cookieWhitelist")?.toStringList()?.toSet().orEmpty()
            val splitBypass = j.optJSONArray("vpnSplitTunnelBypass")?.toStringList()?.toSet().orEmpty()
            PrivacySettings(
                adBlockerEnabled = j.optBoolean("adBlockerEnabled", true),
                cosmeticFilteringEnabled = j.optBoolean("cosmeticFilteringEnabled", true),
                antiTrackerEnabled = j.optBoolean("antiTrackerEnabled", true),
                socialEmbedBlockerEnabled = j.optBoolean("socialEmbedBlockerEnabled", true),
                cryptominingBlockerEnabled = j.optBoolean("cryptominingBlockerEnabled", true),
                antiFingerprintingEnabled = j.optBoolean("antiFingerprintingEnabled", true),
                canvasFingerprintBlock = j.optBoolean("canvasFingerprintBlock", true),
                webglFingerprintMask = j.optBoolean("webglFingerprintMask", true),
                audioContextProtection = j.optBoolean("audioContextProtection", true),
                webrtcIpLeakProtection = j.optBoolean("webrtcIpLeakProtection", true),
                blockThirdPartyCookies = j.optBoolean("blockThirdPartyCookies", true),
                autoDeleteCookiesOnExit = j.optBoolean("autoDeleteCookiesOnExit", false),
                cookieBannerAutoReject = j.optBoolean("cookieBannerAutoReject", true),
                stripUrlTrackers = j.optBoolean("stripUrlTrackers", true),
                httpsOnlyMode = j.optBoolean("httpsOnlyMode", false),
                mixedContentBlock = j.optBoolean("mixedContentBlock", true),
                allowExpiredSslBypass = j.optBoolean("allowExpiredSslBypass", false),
                phishingProtectionEnabled = j.optBoolean("phishingProtectionEnabled", true),
                xssAuditorEnabled = j.optBoolean("xssAuditorEnabled", true),
                clickjackingProtection = j.optBoolean("clickjackingProtection", true),
                homographProtection = j.optBoolean("homographProtection", true),
                popupRedirectBlocker = j.optBoolean("popupRedirectBlocker", true),
                doNotTrackEnabled = j.optBoolean("doNotTrackEnabled", true),
                globalPrivacyControl = j.optBoolean("globalPrivacyControl", true),
                zeroTelemetryMode = j.optBoolean("zeroTelemetryMode", true),
                disablePrefetching = j.optBoolean("disablePrefetching", true),
                disableWebFonts = j.optBoolean("disableWebFonts", false),
                wasmEnabled = j.optBoolean("wasmEnabled", true),
                blockScreenshotsInIncognito = j.optBoolean("blockScreenshotsInIncognito", true),
                autoBlurSensitiveInfo = j.optBoolean("autoBlurSensitiveInfo", false),
                quietNotificationPrompts = j.optBoolean("quietNotificationPrompts", true),
                blockNotifications = j.optBoolean("blockNotifications", true),
                clipboardPromptEnabled = j.optBoolean("clipboardPromptEnabled", true),
                localNetworkBlock = j.optBoolean("localNetworkBlock", true),
                locationSpoofingEnabled = j.optBoolean("locationSpoofingEnabled", false),
                spoofLatitude = j.optDouble("spoofLatitude", -6.2088),
                spoofLongitude = j.optDouble("spoofLongitude", 106.8456),
                dnsProvider = runCatching { DnsProvider.valueOf(j.optString("dnsProvider")) }.getOrDefault(DnsProvider.CLOUDFLARE),
                dnsProtocol = runCatching { DnsProtocol.valueOf(j.optString("dnsProtocol")) }.getOrDefault(DnsProtocol.DOH),
                customDnsUrl = j.optString("customDnsUrl", ""),
                referrerPolicy = runCatching { ReferrerPolicy.valueOf(j.optString("referrerPolicy")) }.getOrDefault(ReferrerPolicy.STRICT),
                clearSchedule = runCatching { ClearSchedule.valueOf(j.optString("clearSchedule")) }.getOrDefault(ClearSchedule.OFF),
                safeModeEnabled = j.optBoolean("safeModeEnabled", false),
                guestModeEnabled = j.optBoolean("guestModeEnabled", false),
                profilePinHash = j.optString("profilePinHash").takeIf { it.isNotBlank() },
                masterPasswordHash = j.optString("masterPasswordHash").takeIf { it.isNotBlank() },
                customFilterLists = customFilters,
                cookieWhitelist = whitelist,
                vpnSplitTunnelBypass = splitBypass,
                builtInProxyHost = j.optString("builtInProxyHost", ""),
                torRoutingNoticeEnabled = j.optBoolean("torRoutingNoticeEnabled", false),
                encryptedSyncPassphraseSet = j.optBoolean("encryptedSyncPassphraseSet", false)
            )
        }.getOrDefault(PrivacySettings())
    }

    fun saveSettings(s: PrivacySettings) {
        val j = JSONObject().apply {
            put("adBlockerEnabled", s.adBlockerEnabled)
            put("cosmeticFilteringEnabled", s.cosmeticFilteringEnabled)
            put("antiTrackerEnabled", s.antiTrackerEnabled)
            put("socialEmbedBlockerEnabled", s.socialEmbedBlockerEnabled)
            put("cryptominingBlockerEnabled", s.cryptominingBlockerEnabled)
            put("antiFingerprintingEnabled", s.antiFingerprintingEnabled)
            put("canvasFingerprintBlock", s.canvasFingerprintBlock)
            put("webglFingerprintMask", s.webglFingerprintMask)
            put("audioContextProtection", s.audioContextProtection)
            put("webrtcIpLeakProtection", s.webrtcIpLeakProtection)
            put("blockThirdPartyCookies", s.blockThirdPartyCookies)
            put("autoDeleteCookiesOnExit", s.autoDeleteCookiesOnExit)
            put("cookieBannerAutoReject", s.cookieBannerAutoReject)
            put("stripUrlTrackers", s.stripUrlTrackers)
            put("httpsOnlyMode", s.httpsOnlyMode)
            put("mixedContentBlock", s.mixedContentBlock)
            put("allowExpiredSslBypass", s.allowExpiredSslBypass)
            put("phishingProtectionEnabled", s.phishingProtectionEnabled)
            put("xssAuditorEnabled", s.xssAuditorEnabled)
            put("clickjackingProtection", s.clickjackingProtection)
            put("homographProtection", s.homographProtection)
            put("popupRedirectBlocker", s.popupRedirectBlocker)
            put("doNotTrackEnabled", s.doNotTrackEnabled)
            put("globalPrivacyControl", s.globalPrivacyControl)
            put("zeroTelemetryMode", s.zeroTelemetryMode)
            put("disablePrefetching", s.disablePrefetching)
            put("disableWebFonts", s.disableWebFonts)
            put("wasmEnabled", s.wasmEnabled)
            put("blockScreenshotsInIncognito", s.blockScreenshotsInIncognito)
            put("autoBlurSensitiveInfo", s.autoBlurSensitiveInfo)
            put("quietNotificationPrompts", s.quietNotificationPrompts)
            put("blockNotifications", s.blockNotifications)
            put("clipboardPromptEnabled", s.clipboardPromptEnabled)
            put("localNetworkBlock", s.localNetworkBlock)
            put("locationSpoofingEnabled", s.locationSpoofingEnabled)
            put("spoofLatitude", s.spoofLatitude)
            put("spoofLongitude", s.spoofLongitude)
            put("dnsProvider", s.dnsProvider.name)
            put("dnsProtocol", s.dnsProtocol.name)
            put("customDnsUrl", s.customDnsUrl)
            put("referrerPolicy", s.referrerPolicy.name)
            put("clearSchedule", s.clearSchedule.name)
            put("safeModeEnabled", s.safeModeEnabled)
            put("guestModeEnabled", s.guestModeEnabled)
            put("profilePinHash", s.profilePinHash.orEmpty())
            put("masterPasswordHash", s.masterPasswordHash.orEmpty())
            put("customFilterLists", JSONArray(s.customFilterLists))
            put("cookieWhitelist", JSONArray(s.cookieWhitelist.toList()))
            put("vpnSplitTunnelBypass", JSONArray(s.vpnSplitTunnelBypass.toList()))
            put("builtInProxyHost", s.builtInProxyHost)
            put("torRoutingNoticeEnabled", s.torRoutingNoticeEnabled)
            put("encryptedSyncPassphraseSet", s.encryptedSyncPassphraseSet)
        }
        prefs.edit().putString("settings_json", j.toString()).apply()
    }

    fun loadStats(): ShieldStats {
        val raw = prefs.getString("shield_stats", null) ?: return ShieldStats()
        return runCatching {
            val j = JSONObject(raw)
            val perSite = mutableMapOf<String, Int>()
            j.optJSONObject("perSite")?.let { obj ->
                obj.keys().forEach { k -> perSite[k] = obj.optInt(k, 0) }
            }
            ShieldStats(
                adsBlocked = j.optInt("ads", 0),
                trackersBlocked = j.optInt("trackers", 0),
                cryptoBlocked = j.optInt("crypto", 0),
                socialBlocked = j.optInt("social", 0),
                phishingBlocked = j.optInt("phishing", 0),
                httpsUpgrades = j.optInt("https", 0),
                cookiesRejected = j.optInt("cookies", 0),
                perSiteBlocked = perSite
            )
        }.getOrDefault(ShieldStats())
    }

    fun saveStats(stats: ShieldStats) {
        val perSite = JSONObject()
        stats.perSiteBlocked.forEach { (k, v) -> perSite.put(k, v) }
        val j = JSONObject().apply {
            put("ads", stats.adsBlocked)
            put("trackers", stats.trackersBlocked)
            put("crypto", stats.cryptoBlocked)
            put("social", stats.socialBlocked)
            put("phishing", stats.phishingBlocked)
            put("https", stats.httpsUpgrades)
            put("cookies", stats.cookiesRejected)
            put("perSite", perSite)
        }
        prefs.edit().putString("shield_stats", j.toString()).apply()
    }

    fun loadPasswords(): List<PasswordEntry> {
        val raw = prefs.getString("vault_passwords", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                PasswordEntry(
                    id = o.getString("id"),
                    site = o.getString("site"),
                    username = o.getString("username"),
                    passwordPlain = PrivacyCrypto.decrypt(o.getString("enc")),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }
        }.getOrDefault(emptyList())
    }

    fun savePasswords(items: List<PasswordEntry>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("site", item.site)
                    put("username", item.username)
                    put("enc", PrivacyCrypto.encrypt(item.passwordPlain))
                    put("createdAt", item.createdAt)
                }
            )
        }
        prefs.edit().putString("vault_passwords", arr.toString()).apply()
    }

    fun loadCards(): List<CreditCardEntry> {
        val raw = prefs.getString("vault_cards", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                CreditCardEntry(
                    id = o.getString("id"),
                    label = o.getString("label"),
                    holderName = o.getString("holder"),
                    last4 = o.getString("last4"),
                    expiry = o.getString("expiry"),
                    numberPlain = PrivacyCrypto.decrypt(o.getString("enc"))
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveCards(items: List<CreditCardEntry>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("label", item.label)
                    put("holder", item.holderName)
                    put("last4", item.last4)
                    put("expiry", item.expiry)
                    put("enc", PrivacyCrypto.encrypt(item.numberPlain))
                }
            )
        }
        prefs.edit().putString("vault_cards", arr.toString()).apply()
    }

    fun loadSiteRules(): Map<String, SiteSecurityRule> {
        val raw = prefs.getString("site_sec_rules", null) ?: return emptyMap()
        return runCatching {
            val arr = JSONArray(raw)
            val map = mutableMapOf<String, SiteSecurityRule>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val host = o.getString("host")
                map[host] = SiteSecurityRule(
                    host = host,
                    jsEnabled = o.optBoolean("js", true),
                    cookiesAllowed = o.optBoolean("cookies", false),
                    micAllowed = o.optBoolean("mic", false),
                    cameraAllowed = o.optBoolean("cam", false),
                    locationAllowed = o.optBoolean("loc", false),
                    firewallBlockedDomains = o.optJSONArray("fw")?.toStringList()?.toSet().orEmpty(),
                    lastUsedAt = o.optLong("last", System.currentTimeMillis())
                )
            }
            map
        }.getOrDefault(emptyMap())
    }

    fun saveSiteRules(map: Map<String, SiteSecurityRule>) {
        val arr = JSONArray()
        map.values.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("host", r.host)
                    put("js", r.jsEnabled)
                    put("cookies", r.cookiesAllowed)
                    put("mic", r.micAllowed)
                    put("cam", r.cameraAllowed)
                    put("loc", r.locationAllowed)
                    put("fw", JSONArray(r.firewallBlockedDomains.toList()))
                    put("last", r.lastUsedAt)
                }
            )
        }
        prefs.edit().putString("site_sec_rules", arr.toString()).apply()
    }

    fun loadAuditLog(): List<PermissionAuditEntry> {
        val raw = prefs.getString("perm_audit", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                PermissionAuditEntry(
                    id = o.getString("id"),
                    host = o.getString("host"),
                    permissionType = o.getString("type"),
                    decision = o.getString("decision"),
                    timestamp = o.optLong("ts", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveAuditLog(items: List<PermissionAuditEntry>) {
        val arr = JSONArray()
        items.take(80).forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("host", e.host)
                    put("type", e.permissionType)
                    put("decision", e.decision)
                    put("ts", e.timestamp)
                }
            )
        }
        prefs.edit().putString("perm_audit", arr.toString()).apply()
    }

    fun exportConfigJson(): String {
        return JSONObject().apply {
            put("settings", JSONObject(prefs.getString("settings_json", "{}")!!))
            put("stats", JSONObject(prefs.getString("shield_stats", "{}")!!))
            put("exportedAt", System.currentTimeMillis())
        }.toString(2)
    }

    private fun JSONArray.toStringList(): List<String> =
        (0 until length()).map { getString(it) }
}
