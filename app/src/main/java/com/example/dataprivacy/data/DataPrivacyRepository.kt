package com.example.dataprivacy.data

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebStorage
import com.example.dataprivacy.domain.BrowsingDataSizeBreakdown
import com.example.dataprivacy.domain.ClipboardAuditRecord
import com.example.dataprivacy.domain.CookieMaxAgePreset
import com.example.dataprivacy.domain.CookieRecord
import com.example.dataprivacy.domain.CookieSnapshot
import com.example.dataprivacy.domain.CrashLogEntry
import com.example.dataprivacy.domain.DataPrivacyEngine
import com.example.dataprivacy.domain.DataPrivacySettings
import com.example.dataprivacy.domain.GlobalPermissionPolicy
import com.example.dataprivacy.domain.HardwareAuditRecord
import com.example.dataprivacy.domain.PermissionExpiryDuration
import com.example.dataprivacy.domain.PhishingSchedule
import com.example.dataprivacy.domain.TimedPermissionGrant
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class DataPrivacyRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("wbroser_data_privacy_v1", Context.MODE_PRIVATE)

    fun loadSettings(): DataPrivacySettings {
        val raw = prefs.getString("settings_json", null) ?: return DataPrivacySettings()
        val o = runCatching { JSONObject(raw) }.getOrNull() ?: return DataPrivacySettings()
        val tzMap = mutableMapOf<String, String>()
        o.optJSONObject("spoofedTimezoneByDomain")?.let { tzObj ->
            tzObj.keys().forEach { k -> tzMap[k] = tzObj.optString(k) }
        }
        return DataPrivacySettings(
            cookieMaxAgePreset = CookieMaxAgePreset.entries.firstOrNull { it.name == o.optString("cookieMaxAgePreset") }
                ?: CookieMaxAgePreset.DAYS_7,
            sessionOnlyCookiesMode = o.optBoolean("sessionOnlyCookiesMode", false),
            cookieSessionExceptions = jsonToList(o.optJSONArray("cookieSessionExceptions"), listOf("*.google.com", "github.com")),
            cookieContainerIsolation = o.optBoolean("cookieContainerIsolation", true),
            blockFirstPartySets = o.optBoolean("blockFirstPartySets", true),
            storageAccessApiPrompt = o.optBoolean("storageAccessApiPrompt", true),
            enforceSameSiteLaxDefault = o.optBoolean("enforceSameSiteLaxDefault", true),
            enforceSecureFlag = o.optBoolean("enforceSecureFlag", true),
            warnCookieSizeOver4Kb = o.optBoolean("warnCookieSizeOver4Kb", true),
            maxCookiesPerDomain = o.optInt("maxCookiesPerDomain", 50).coerceIn(5, 200),
            clearOnDomainExitDomains = jsonToList(o.optJSONArray("clearOnDomainExitDomains"), emptyList()),
            thirdPartyStoragePartitioning = o.optBoolean("thirdPartyStoragePartitioning", true),
            crossSiteRedirectCookieBlocker = o.optBoolean("crossSiteRedirectCookieBlocker", true),
            blockLegacySharedObjects = o.optBoolean("blockLegacySharedObjects", true),
            indexedDbQuotaMb = o.optInt("indexedDbQuotaMb", 100).coerceIn(10, 1024),
            cookieBannerHideOnly = o.optBoolean("cookieBannerHideOnly", false),
            cookieBannerAutoRejectRules = o.optBoolean("cookieBannerAutoRejectRules", true),
            autofillDisabledDomains = jsonToList(o.optJSONArray("autofillDisabledDomains"), listOf("admin.internal")),
            searchHistoryLocalOnly = o.optBoolean("searchHistoryLocalOnly", true),
            passwordSaveBlockedDomains = jsonToList(o.optJSONArray("passwordSaveBlockedDomains"), emptyList()),
            disableCreditCardAutofillIncognito = o.optBoolean("disableCreditCardAutofillIncognito", true),
            excludeLocalStorageFromSync = o.optBoolean("excludeLocalStorageFromSync", true),
            separateDnsCacheIncognito = o.optBoolean("separateDnsCacheIncognito", true),
            faviconProxyIsolation = o.optBoolean("faviconProxyIsolation", true),
            disableAutomaticLinkPreviews = o.optBoolean("disableAutomaticLinkPreviews", true),
            strictPopupResetPerSession = o.optBoolean("strictPopupResetPerSession", true),
            stripDownloadReferrer = o.optBoolean("stripDownloadReferrer", true),
            safeBrowsingHashPrefixOnly = o.optBoolean("safeBrowsingHashPrefixOnly", true),
            phishingUpdateSchedule = PhishingSchedule.entries.firstOrNull { it.name == o.optString("phishingUpdateSchedule") }
                ?: PhishingSchedule.DAILY,
            disableCrashDumpUploads = o.optBoolean("disableCrashDumpUploads", true),
            disableFirstRunTelemetry = o.optBoolean("disableFirstRunTelemetry", true),
            encryptLocalProfileOnExit = o.optBoolean("encryptLocalProfileOnExit", false),
            inMemoryOnlyIncognito = o.optBoolean("inMemoryOnlyIncognito", true),
            incognitoIdleLockMinutes = o.optInt("incognitoIdleLockMinutes", 5).coerceIn(0, 60),
            externalLinksTempContainer = o.optBoolean("externalLinksTempContainer", false),
            autoCleanTempContainers = o.optBoolean("autoCleanTempContainers", true),
            defaultCameraPolicy = parsePolicy(o.optString("defaultCameraPolicy"), GlobalPermissionPolicy.ASK),
            defaultMicPolicy = parsePolicy(o.optString("defaultMicPolicy"), GlobalPermissionPolicy.ASK),
            defaultLocationPolicy = parsePolicy(o.optString("defaultLocationPolicy"), GlobalPermissionPolicy.ASK),
            defaultNotificationPolicy = parsePolicy(o.optString("defaultNotificationPolicy"), GlobalPermissionPolicy.BLOCK),
            autoBlockNotificationPrompts = o.optBoolean("autoBlockNotificationPrompts", true),
            permissionExpiryDuration = PermissionExpiryDuration.entries.firstOrNull { it.name == o.optString("permissionExpiryDuration") }
                ?: PermissionExpiryDuration.ONE_HOUR,
            restrictClipboardWriteWithoutGesture = o.optBoolean("restrictClipboardWriteWithoutGesture", true),
            usbAutoRevokeOnDetach = o.optBoolean("usbAutoRevokeOnDetach", true),
            hidTrustedDomains = jsonToList(o.optJSONArray("hidTrustedDomains"), emptyList()),
            nfcRequireConfirmation = o.optBoolean("nfcRequireConfirmation", true),
            midiSysExSeparateGate = o.optBoolean("midiSysExSeparateGate", true),
            blockIdleDetectionApi = o.optBoolean("blockIdleDetectionApi", true),
            promptWindowManagementApi = o.optBoolean("promptWindowManagementApi", true),
            warnLocalFileAccessBanner = o.optBoolean("warnLocalFileAccessBanner", true),
            fontFingerprintingDefense = o.optBoolean("fontFingerprintingDefense", true),
            screenResolutionRounding = o.optBoolean("screenResolutionRounding", true),
            spoofedTimezoneByDomain = tzMap,
            normalizeAcceptLanguage = o.optBoolean("normalizeAcceptLanguage", true),
            hardwareConcurrencyMask = o.optInt("hardwareConcurrencyMask", 4),
            deviceMemoryMaskGb = o.optInt("deviceMemoryMaskGb", 4),
            disableBatteryApi = o.optBoolean("disableBatteryApi", true),
            blockSensorApis = o.optBoolean("blockSensorApis", true),
            gamepadPrivacyGate = o.optBoolean("gamepadPrivacyGate", true),
            mediaDevicesEnumLock = o.optBoolean("mediaDevicesEnumLock", true),
            disableWebSpeechApi = o.optBoolean("disableWebSpeechApi", false),
            canvasReadbackRandomize = o.optBoolean("canvasReadbackRandomize", true),
            canvasPromptHiddenExtract = o.optBoolean("canvasPromptHiddenExtract", true),
            clientRectsNoise = o.optBoolean("clientRectsNoise", true),
            webglRendererMaskString = o.optString("webglRendererMaskString", "ANGLE (Generic GPU, Vulkan 1.3)"),
            resetWindowNameCrossSite = o.optBoolean("resetWindowNameCrossSite", true),
            spoofHistoryLength = o.optBoolean("spoofHistoryLength", true),
            protectVisitedLinkCss = o.optBoolean("protectVisitedLinkCss", true),
            blockBeaconApi = o.optBoolean("blockBeaconApi", true),
            blockPingAttribute = o.optBoolean("blockPingAttribute", true),
            ampLinkAutoBypass = o.optBoolean("ampLinkAutoBypass", true),
            crossDomainReferrerStripPath = o.optBoolean("crossDomainReferrerStripPath", true),
            trackingQueryParams = jsonToList(
                o.optJSONArray("trackingQueryParams"),
                DataPrivacySettings().trackingQueryParams
            )
        )
    }

    fun saveSettings(s: DataPrivacySettings) {
        val obj = JSONObject().apply {
            put("cookieMaxAgePreset", s.cookieMaxAgePreset.name)
            put("sessionOnlyCookiesMode", s.sessionOnlyCookiesMode)
            put("cookieSessionExceptions", JSONArray(s.cookieSessionExceptions))
            put("cookieContainerIsolation", s.cookieContainerIsolation)
            put("blockFirstPartySets", s.blockFirstPartySets)
            put("storageAccessApiPrompt", s.storageAccessApiPrompt)
            put("enforceSameSiteLaxDefault", s.enforceSameSiteLaxDefault)
            put("enforceSecureFlag", s.enforceSecureFlag)
            put("warnCookieSizeOver4Kb", s.warnCookieSizeOver4Kb)
            put("maxCookiesPerDomain", s.maxCookiesPerDomain)
            put("clearOnDomainExitDomains", JSONArray(s.clearOnDomainExitDomains))
            put("thirdPartyStoragePartitioning", s.thirdPartyStoragePartitioning)
            put("crossSiteRedirectCookieBlocker", s.crossSiteRedirectCookieBlocker)
            put("blockLegacySharedObjects", s.blockLegacySharedObjects)
            put("indexedDbQuotaMb", s.indexedDbQuotaMb)
            put("cookieBannerHideOnly", s.cookieBannerHideOnly)
            put("cookieBannerAutoRejectRules", s.cookieBannerAutoRejectRules)
            put("autofillDisabledDomains", JSONArray(s.autofillDisabledDomains))
            put("searchHistoryLocalOnly", s.searchHistoryLocalOnly)
            put("passwordSaveBlockedDomains", JSONArray(s.passwordSaveBlockedDomains))
            put("disableCreditCardAutofillIncognito", s.disableCreditCardAutofillIncognito)
            put("excludeLocalStorageFromSync", s.excludeLocalStorageFromSync)
            put("separateDnsCacheIncognito", s.separateDnsCacheIncognito)
            put("faviconProxyIsolation", s.faviconProxyIsolation)
            put("disableAutomaticLinkPreviews", s.disableAutomaticLinkPreviews)
            put("strictPopupResetPerSession", s.strictPopupResetPerSession)
            put("stripDownloadReferrer", s.stripDownloadReferrer)
            put("safeBrowsingHashPrefixOnly", s.safeBrowsingHashPrefixOnly)
            put("phishingUpdateSchedule", s.phishingUpdateSchedule.name)
            put("disableCrashDumpUploads", s.disableCrashDumpUploads)
            put("disableFirstRunTelemetry", s.disableFirstRunTelemetry)
            put("encryptLocalProfileOnExit", s.encryptLocalProfileOnExit)
            put("inMemoryOnlyIncognito", s.inMemoryOnlyIncognito)
            put("incognitoIdleLockMinutes", s.incognitoIdleLockMinutes)
            put("externalLinksTempContainer", s.externalLinksTempContainer)
            put("autoCleanTempContainers", s.autoCleanTempContainers)
            put("defaultCameraPolicy", s.defaultCameraPolicy.name)
            put("defaultMicPolicy", s.defaultMicPolicy.name)
            put("defaultLocationPolicy", s.defaultLocationPolicy.name)
            put("defaultNotificationPolicy", s.defaultNotificationPolicy.name)
            put("autoBlockNotificationPrompts", s.autoBlockNotificationPrompts)
            put("permissionExpiryDuration", s.permissionExpiryDuration.name)
            put("restrictClipboardWriteWithoutGesture", s.restrictClipboardWriteWithoutGesture)
            put("usbAutoRevokeOnDetach", s.usbAutoRevokeOnDetach)
            put("hidTrustedDomains", JSONArray(s.hidTrustedDomains))
            put("nfcRequireConfirmation", s.nfcRequireConfirmation)
            put("midiSysExSeparateGate", s.midiSysExSeparateGate)
            put("blockIdleDetectionApi", s.blockIdleDetectionApi)
            put("promptWindowManagementApi", s.promptWindowManagementApi)
            put("warnLocalFileAccessBanner", s.warnLocalFileAccessBanner)
            put("fontFingerprintingDefense", s.fontFingerprintingDefense)
            put("screenResolutionRounding", s.screenResolutionRounding)
            put("spoofedTimezoneByDomain", JSONObject(s.spoofedTimezoneByDomain))
            put("normalizeAcceptLanguage", s.normalizeAcceptLanguage)
            put("hardwareConcurrencyMask", s.hardwareConcurrencyMask)
            put("deviceMemoryMaskGb", s.deviceMemoryMaskGb)
            put("disableBatteryApi", s.disableBatteryApi)
            put("blockSensorApis", s.blockSensorApis)
            put("gamepadPrivacyGate", s.gamepadPrivacyGate)
            put("mediaDevicesEnumLock", s.mediaDevicesEnumLock)
            put("disableWebSpeechApi", s.disableWebSpeechApi)
            put("canvasReadbackRandomize", s.canvasReadbackRandomize)
            put("canvasPromptHiddenExtract", s.canvasPromptHiddenExtract)
            put("clientRectsNoise", s.clientRectsNoise)
            put("webglRendererMaskString", s.webglRendererMaskString)
            put("resetWindowNameCrossSite", s.resetWindowNameCrossSite)
            put("spoofHistoryLength", s.spoofHistoryLength)
            put("protectVisitedLinkCss", s.protectVisitedLinkCss)
            put("blockBeaconApi", s.blockBeaconApi)
            put("blockPingAttribute", s.blockPingAttribute)
            put("ampLinkAutoBypass", s.ampLinkAutoBypass)
            put("crossDomainReferrerStripPath", s.crossDomainReferrerStripPath)
            put("trackingQueryParams", JSONArray(s.trackingQueryParams))
        }
        prefs.edit().putString("settings_json", obj.toString()).apply()
    }

    fun loadLockedCookies(): Set<String> =
        prefs.getStringSet("locked_cookie_keys", emptySet())?.toSet() ?: emptySet()

    fun saveLockedCookies(keys: Set<String>) {
        prefs.edit().putStringSet("locked_cookie_keys", keys).apply()
    }

    fun loadSnapshots(): List<CookieSnapshot> {
        val raw = prefs.getString("cookie_snapshots", null) ?: return emptyList()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val cookiesArr = o.optJSONArray("cookies") ?: JSONArray()
            val cookies = (0 until cookiesArr.length()).mapNotNull { j ->
                val co = cookiesArr.optJSONObject(j) ?: return@mapNotNull null
                CookieRecord(
                    name = co.optString("name"),
                    value = co.optString("value"),
                    domain = co.optString("domain"),
                    path = co.optString("path", "/"),
                    isHttpOnly = co.optBoolean("httpOnly"),
                    isSecure = co.optBoolean("secure"),
                    sameSite = co.optString("sameSite", "Lax"),
                    isSessionOnly = co.optBoolean("session")
                )
            }
            CookieSnapshot(
                id = o.optString("id"),
                host = o.optString("host"),
                label = o.optString("label"),
                cookies = cookies,
                savedAt = o.optLong("savedAt", System.currentTimeMillis())
            )
        }
    }

    fun saveSnapshots(list: List<CookieSnapshot>) {
        val arr = JSONArray()
        list.take(15).forEach { snap ->
            val cArr = JSONArray()
            snap.cookies.forEach { c ->
                cArr.put(
                    JSONObject().apply {
                        put("name", c.name)
                        put("value", c.value)
                        put("domain", c.domain)
                        put("path", c.path)
                        put("httpOnly", c.isHttpOnly)
                        put("secure", c.isSecure)
                        put("sameSite", c.sameSite)
                        put("session", c.isSessionOnly)
                    }
                )
            }
            arr.put(
                JSONObject().apply {
                    put("id", snap.id)
                    put("host", snap.host)
                    put("label", snap.label)
                    put("savedAt", snap.savedAt)
                    put("cookies", cArr)
                }
            )
        }
        prefs.edit().putString("cookie_snapshots", arr.toString()).apply()
    }

    fun loadCrashLogs(): List<CrashLogEntry> {
        val raw = prefs.getString("crash_logs", null) ?: return defaultSampleCrashFreeLog()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            CrashLogEntry(
                id = o.optString("id"),
                timestamp = o.optLong("timestamp"),
                threadName = o.optString("threadName"),
                message = o.optString("message"),
                stackPreview = o.optString("stackPreview")
            )
        }
    }

    fun appendCrashLog(entry: CrashLogEntry) {
        val current = loadCrashLogs().toMutableList()
        current.add(0, entry)
        val arr = JSONArray()
        current.take(25).forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("timestamp", c.timestamp)
                    put("threadName", c.threadName)
                    put("message", c.message)
                    put("stackPreview", c.stackPreview)
                }
            )
        }
        prefs.edit().putString("crash_logs", arr.toString()).apply()
    }

    fun clearCrashLogs() {
        prefs.edit().putString("crash_logs", "[]").apply()
    }

    fun getCookiesForUrl(url: String, lockedKeys: Set<String>, settings: DataPrivacySettings, containerId: String): List<CookieRecord> {
        val host = android.net.Uri.parse(url).host.orEmpty().ifBlank { "wbroser.local" }
        val raw = runCatching { CookieManager.getInstance().getCookie(url) }.getOrNull()
        return DataPrivacyEngine.parseCookieString(
            host = host,
            rawCookieHeader = raw,
            lockedKeys = lockedKeys,
            containerId = containerId,
            sessionOnlyMode = settings.sessionOnlyCookiesMode && !DataPrivacyEngine.isHostMatchedInList(host, settings.cookieSessionExceptions),
            enforceSameSiteLax = settings.enforceSameSiteLaxDefault,
            isHttps = url.startsWith("https://", true)
        )
    }

    fun upsertCookie(url: String, record: CookieRecord, settings: DataPrivacySettings) {
        val cm = CookieManager.getInstance()
        val sb = StringBuilder("${record.name}=${record.value}; Path=${record.path}")
        val maxSec = settings.cookieMaxAgePreset.maxSeconds
        if (!record.isSessionOnly && maxSec != null && maxSec > 0) {
            sb.append("; Max-Age=$maxSec")
        }
        if (record.isSecure) sb.append("; Secure")
        if (record.isHttpOnly) sb.append("; HttpOnly")
        if (record.sameSite.isNotBlank()) sb.append("; SameSite=${record.sameSite}")
        cm.setCookie(url, sb.toString())
        cm.flush()
    }

    fun deleteCookie(url: String, name: String, path: String = "/") {
        val cm = CookieManager.getInstance()
        cm.setCookie(url, "$name=; Path=$path; Max-Age=0; Expires=Thu, 01 Jan 1970 00:00:00 GMT")
        cm.flush()
    }

    fun clearCookiesForHost(url: String, cookies: List<CookieRecord>, lockedKeys: Set<String>): Int {
        var removed = 0
        cookies.forEach { c ->
            if (c.compositeKey !in lockedKeys) {
                deleteCookie(url, c.name, c.path)
                removed++
            }
        }
        return removed
    }

    fun clearAllWebStorageAndCookies() {
        runCatching {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
            WebStorage.getInstance().deleteAllData()
        }
    }

    fun clearFaviconCacheFiles(): Int {
        var deleted = 0
        listOf(File(context.cacheDir, "favicons"), File(context.filesDir, "favicons")).forEach { dir ->
            if (dir.exists()) {
                dir.listFiles()?.forEach { f -> if (f.delete()) deleted++ }
            }
        }
        return deleted
    }

    fun computeBrowsingDataBreakdown(
        historyCount: Int,
        downloadsCount: Int,
        activeCookiesCount: Int
    ): BrowsingDataSizeBreakdown {
        val cacheBytes = dirSizeBytes(context.cacheDir)
        val appWebViewDir = File(context.applicationInfo.dataDir, "app_webview")
        val webViewBytes = dirSizeBytes(appWebViewDir)
        val cookiesMb = ((activeCookiesCount * 1.8f) / 1024f) + (webViewBytes * 0.08f / (1024f * 1024f))
        val cacheMb = cacheBytes / (1024f * 1024f)
        val storageMb = (webViewBytes * 0.45f) / (1024f * 1024f)
        val historyMb = (historyCount * 0.65f) / 1024f
        val downloadsMb = (downloadsCount * 0.4f) / 1024f
        val faviconMb = (historyCount * 1.4f) / 1024f
        return BrowsingDataSizeBreakdown(
            cookiesMb = cookiesMb.coerceAtLeast(0.01f),
            cacheMb = cacheMb.coerceAtLeast(0.05f),
            storageMb = storageMb.coerceAtLeast(0.02f),
            historyMb = historyMb,
            downloadsMetaMb = downloadsMb,
            faviconCacheMb = faviconMb
        )
    }

    fun writeEncryptedVaultSnapshot(plainSummaryJson: String, passphrase: String): Long {
        val cipherJson = DataPrivacyEngine.encryptLocalProfileSnapshot(plainSummaryJson, passphrase)
        val vaultFile = File(context.filesDir, "wbroser_encrypted_profile_vault.json")
        vaultFile.writeText(cipherJson)
        val now = System.currentTimeMillis()
        prefs.edit().putLong("vault_encrypted_ts", now).apply()
        return now
    }

    fun getLastVaultEncryptedTs(): Long? =
        prefs.getLong("vault_encrypted_ts", -1L).takeIf { it > 0L }

    fun wipeAllAppPrefsForNuclear() {
        clearAllWebStorageAndCookies()
        context.cacheDir.deleteRecursively()
        File(context.filesDir, "wbroser_encrypted_profile_vault.json").delete()
        prefs.edit().clear().apply()
    }

    private fun dirSizeBytes(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        if (dir.isFile) return dir.length()
        return dir.listFiles()?.sumOf { dirSizeBytes(it) } ?: 0L
    }

    private fun defaultSampleCrashFreeLog(): List<CrashLogEntry> = emptyList()

    private fun parsePolicy(raw: String, fallback: GlobalPermissionPolicy): GlobalPermissionPolicy =
        GlobalPermissionPolicy.entries.firstOrNull { it.name == raw } ?: fallback

    private fun jsonToList(arr: JSONArray?, fallback: List<String>): List<String> {
        if (arr == null) return fallback
        val res = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            arr.optString(i)?.takeIf { it.isNotBlank() }?.let { res.add(it) }
        }
        return res
    }
}
