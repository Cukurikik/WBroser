package com.example.enterprise.data

import android.content.Context
import com.example.enterprise.domain.ClientCertRule
import com.example.enterprise.domain.DownloadRestrictionLevel
import com.example.enterprise.domain.EnterprisePolicyConfig
import com.example.enterprise.domain.ManagedBookmarkItem
import com.example.enterprise.domain.PolicyAuditEntry
import com.example.enterprise.domain.PolicyPrecedence
import com.example.enterprise.domain.SafeBrowsingLockLevel
import com.example.enterprise.domain.UpdateChannel
import org.json.JSONArray
import org.json.JSONObject

class EnterpriseRepository(context: Context) {
    private val prefs = context.getSharedPreferences("wbroser_enterprise_policy", Context.MODE_PRIVATE)

    fun loadConfig(): EnterprisePolicyConfig {
        val raw = prefs.getString("policy_config", null) ?: return EnterprisePolicyConfig()
        return runCatching {
            val o = JSONObject(raw)
            EnterprisePolicyConfig(
                organizationName = o.optString("orgName", "Organisasi Anda"),
                managedBannerEnabled = o.optBoolean("managedBanner", false),
                itHelpdeskUrl = o.optString("helpdeskUrl", "https://helpdesk.internal"),
                managedContactEmail = o.optString("contactEmail", "it-security@perusahaan.com"),
                customBlockedMessage = o.optString("blockedMsg", "Akses ke halaman ini dibatasi oleh kebijakan keamanan organisasi."),
                emergencyBroadcast = o.optString("broadcast", ""),
                precedenceRule = PolicyPrecedence.entries.firstOrNull { it.name == o.optString("precedence") } ?: PolicyPrecedence.MACHINE_FIRST,
                cloudPolicyAutoSync = o.optBoolean("cloudSync", true),
                cloudSyncEndpoint = o.optString("cloudEndpoint", "https://mdm.internal/policies"),
                workProfileBadgeEnabled = o.optBoolean("workBadge", false),
                profileSeparationEnforced = o.optBoolean("profSep", false),
                signInDomainRestriction = o.optString("signInDomain", ""),
                disableAddNewProfile = o.optBoolean("noAddProf", false),
                mandatoryStartupUrls = o.optString("startupUrls", ""),
                customHomepageUrl = o.optString("homepageUrl", ""),
                customNewTabUrl = o.optString("ntpUrl", ""),
                disableNewTabNewsWidgets = o.optBoolean("noNtpNews", false),
                defaultSearchProviderLock = o.optString("searchLock", ""),
                enforcedProxyServer = o.optString("proxy", ""),
                kerberosNegotiateEnabled = o.optBoolean("kerberos", true),
                ntlmFallbackEnabled = o.optBoolean("ntlm", false),
                authServerAllowlist = o.optString("authAllow", "*.internal, *.perusahaan.com"),
                urlBlocklist = o.optString("urlBlock", ""),
                urlAllowlistExceptions = o.optString("urlAllow", ""),
                forceInstalledExtensions = o.optString("forceExt", ""),
                extensionAllowlist = o.optString("extAllow", ""),
                extensionBlocklist = o.optString("extBlock", ""),
                restrictExternalExtensionSource = o.optBoolean("extSourceLock", true),
                disableIncognito = o.optBoolean("noIncog", false),
                forceIncognitoEphemeral = o.optBoolean("forceEphemeral", false),
                disableGuestMode = o.optBoolean("noGuest", false),
                disableDevTools = o.optBoolean("noDevTools", false),
                disablePasswordManager = o.optBoolean("noPwMgr", false),
                forceExternalPasswordManagerId = o.optString("extPwMgr", ""),
                disableBrowserSync = o.optBoolean("noSync", false),
                localOnlySyncServer = o.optString("localSync", ""),
                downloadDirectoryLock = o.optString("dlDirLock", ""),
                downloadRestriction = DownloadRestrictionLevel.entries.firstOrNull { it.name == o.optString("dlRestr") } ?: DownloadRestrictionLevel.DANGEROUS_FILES,
                disableSavingWebpages = o.optBoolean("noSavePage", false),
                disablePrinting = o.optBoolean("noPrint", false),
                printWatermarkEnabled = o.optBoolean("printWm", false),
                printWatermarkTemplate = o.optString("printWmTpl", "{USER} • {IP} • {DATE}"),
                disableScreenCapture = o.optBoolean("noCapture", false),
                restrictClipboardCopyInternal = o.optBoolean("noCopyInt", false),
                restrictClipboardPasteExternal = o.optBoolean("noPasteExt", false),
                uploadDomainAllowlist = o.optString("upAllow", ""),
                downloadDomainAllowlist = o.optString("dlAllow", ""),
                dlpRegexPatterns = o.optString("dlpRegex", "\\b(?:\\d[ -]*?){13,16}\\b\nAKIA[0-9A-Z]{16}"),
                autoLaunchWebApps = o.optString("autoLaunch", ""),
                kioskAutoRestart = o.optBoolean("kioskRestart", false),
                kioskIdleTimeoutMinutes = o.optInt("kioskIdle", 0),
                kioskVirtualKeyboardTrigger = o.optBoolean("kioskKb", false),
                updateChannel = UpdateChannel.entries.firstOrNull { it.name == o.optString("updChan") } ?: UpdateChannel.EXTENDED_STABLE,
                targetVersionPrefixLock = o.optString("verLock", "131."),
                updateTimeWindow = o.optString("updWin", "22:00-04:00"),
                updateBandwidthCapKbps = o.optInt("updCap", 2048),
                p2pLanUpdateCaching = o.optBoolean("p2pUpd", false),
                rollbackTargetVersion = o.optString("rollback", ""),
                disableAutomaticUpdatesOffline = o.optBoolean("noAutoUpd", false),
                offlineLocalUpdateRepo = o.optString("updRepo", "http://updates.internal"),
                disableTelemetryAndCrash = o.optBoolean("noTelemetry", true),
                customCrashReportServer = o.optString("crashSrv", ""),
                enterpriseRootCaNames = o.optString("rootCa", ""),
                disableCertErrorBypass = o.optBoolean("noCertBypass", false),
                smartCardPkcs11Enabled = o.optBoolean("pkcs11", false),
                safeBrowsingLevel = SafeBrowsingLockLevel.entries.firstOrNull { it.name == o.optString("safeB") } ?: SafeBrowsingLockLevel.ENHANCED,
                requireHardwareSecurityKey = o.optBoolean("fido2", false),
                disableRemoteDebuggingPort = o.optBoolean("noRemoteDbg", true),
                disableCommandLineOverrides = o.optBoolean("noCliFlags", true),
                clearBrowsingDataOnExit = o.optBoolean("clearOnExit", false),
                idleSessionLockMinutes = o.optInt("idleLock", 0),
                disableAutofillCreditCard = o.optBoolean("noAfCc", false),
                disableAutofillAddress = o.optBoolean("noAfAddr", false),
                defaultAllowJs = o.optBoolean("defJs", true),
                defaultAllowImages = o.optBoolean("defImg", true),
                defaultAllowCookies = o.optBoolean("defCk", true),
                defaultAllowNotifications = o.optBoolean("defNotif", false),
                defaultAllowLocation = o.optBoolean("defLoc", false),
                autoplayAllowedUrls = o.optString("autoplay", ""),
                mediaStreamAllowedUrls = o.optString("mediaAllow", ""),
                screenShareAllowedUrls = o.optString("screenAllow", ""),
                legacyBrowserRedirectUrls = o.optString("lbsUrls", ""),
                dualBrowserMainList = o.optString("dualMain", ""),
                disableExperimentalFlags = o.optBoolean("noFlags", false),
                disableBackgroundMode = o.optBoolean("noBg", false),
                vdiOptimizationEnabled = o.optBoolean("vdi", false),
                roamingProfileExclusions = o.optString("roamingExcl", "Cache, Code Cache, GPUCache, Service Worker"),
                networkDiskQuotaMb = o.optInt("quotaMb", 512),
                syslogForwardingEnabled = o.optBoolean("syslog", false),
                examLockdownMode = o.optBoolean("examMode", false),
                examWhitelistDomains = o.optString("examAllow", ""),
                disableTranslate = o.optBoolean("noTranslate", false),
                disableCloudSpellcheck = o.optBoolean("noCloudSpell", false),
                defaultZoomPercent = o.optInt("defZoom", 100),
                enforcedLanguageTag = o.optString("lang", "id-ID"),
                gdprAutoAcceptInternalDomains = o.optString("gdprInt", "*.internal")
            )
        }.getOrDefault(EnterprisePolicyConfig())
    }

    fun saveConfig(c: EnterprisePolicyConfig) {
        val o = JSONObject().apply {
            put("orgName", c.organizationName)
            put("managedBanner", c.managedBannerEnabled)
            put("helpdeskUrl", c.itHelpdeskUrl)
            put("contactEmail", c.managedContactEmail)
            put("blockedMsg", c.customBlockedMessage)
            put("broadcast", c.emergencyBroadcast)
            put("precedence", c.precedenceRule.name)
            put("cloudSync", c.cloudPolicyAutoSync)
            put("cloudEndpoint", c.cloudSyncEndpoint)
            put("workBadge", c.workProfileBadgeEnabled)
            put("profSep", c.profileSeparationEnforced)
            put("signInDomain", c.signInDomainRestriction)
            put("noAddProf", c.disableAddNewProfile)
            put("startupUrls", c.mandatoryStartupUrls)
            put("homepageUrl", c.customHomepageUrl)
            put("ntpUrl", c.customNewTabUrl)
            put("noNtpNews", c.disableNewTabNewsWidgets)
            put("searchLock", c.defaultSearchProviderLock)
            put("proxy", c.enforcedProxyServer)
            put("kerberos", c.kerberosNegotiateEnabled)
            put("ntlm", c.ntlmFallbackEnabled)
            put("authAllow", c.authServerAllowlist)
            put("urlBlock", c.urlBlocklist)
            put("urlAllow", c.urlAllowlistExceptions)
            put("forceExt", c.forceInstalledExtensions)
            put("extAllow", c.extensionAllowlist)
            put("extBlock", c.extensionBlocklist)
            put("extSourceLock", c.restrictExternalExtensionSource)
            put("noIncog", c.disableIncognito)
            put("forceEphemeral", c.forceIncognitoEphemeral)
            put("noGuest", c.disableGuestMode)
            put("noDevTools", c.disableDevTools)
            put("noPwMgr", c.disablePasswordManager)
            put("extPwMgr", c.forceExternalPasswordManagerId)
            put("noSync", c.disableBrowserSync)
            put("localSync", c.localOnlySyncServer)
            put("dlDirLock", c.downloadDirectoryLock)
            put("dlRestr", c.downloadRestriction.name)
            put("noSavePage", c.disableSavingWebpages)
            put("noPrint", c.disablePrinting)
            put("printWm", c.printWatermarkEnabled)
            put("printWmTpl", c.printWatermarkTemplate)
            put("noCapture", c.disableScreenCapture)
            put("noCopyInt", c.restrictClipboardCopyInternal)
            put("noPasteExt", c.restrictClipboardPasteExternal)
            put("upAllow", c.uploadDomainAllowlist)
            put("dlAllow", c.downloadDomainAllowlist)
            put("dlpRegex", c.dlpRegexPatterns)
            put("autoLaunch", c.autoLaunchWebApps)
            put("kioskRestart", c.kioskAutoRestart)
            put("kioskIdle", c.kioskIdleTimeoutMinutes)
            put("kioskKb", c.kioskVirtualKeyboardTrigger)
            put("updChan", c.updateChannel.name)
            put("verLock", c.targetVersionPrefixLock)
            put("updWin", c.updateTimeWindow)
            put("updCap", c.updateBandwidthCapKbps)
            put("p2pUpd", c.p2pLanUpdateCaching)
            put("rollback", c.rollbackTargetVersion)
            put("noAutoUpd", c.disableAutomaticUpdatesOffline)
            put("updRepo", c.offlineLocalUpdateRepo)
            put("noTelemetry", c.disableTelemetryAndCrash)
            put("crashSrv", c.customCrashReportServer)
            put("rootCa", c.enterpriseRootCaNames)
            put("noCertBypass", c.disableCertErrorBypass)
            put("pkcs11", c.smartCardPkcs11Enabled)
            put("safeB", c.safeBrowsingLevel.name)
            put("fido2", c.requireHardwareSecurityKey)
            put("noRemoteDbg", c.disableRemoteDebuggingPort)
            put("noCliFlags", c.disableCommandLineOverrides)
            put("clearOnExit", c.clearBrowsingDataOnExit)
            put("idleLock", c.idleSessionLockMinutes)
            put("noAfCc", c.disableAutofillCreditCard)
            put("noAfAddr", c.disableAutofillAddress)
            put("defJs", c.defaultAllowJs)
            put("defImg", c.defaultAllowImages)
            put("defCk", c.defaultAllowCookies)
            put("defNotif", c.defaultAllowNotifications)
            put("defLoc", c.defaultAllowLocation)
            put("autoplay", c.autoplayAllowedUrls)
            put("mediaAllow", c.mediaStreamAllowedUrls)
            put("screenAllow", c.screenShareAllowedUrls)
            put("lbsUrls", c.legacyBrowserRedirectUrls)
            put("dualMain", c.dualBrowserMainList)
            put("noFlags", c.disableExperimentalFlags)
            put("noBg", c.disableBackgroundMode)
            put("vdi", c.vdiOptimizationEnabled)
            put("roamingExcl", c.roamingProfileExclusions)
            put("quotaMb", c.networkDiskQuotaMb)
            put("syslog", c.syslogForwardingEnabled)
            put("examMode", c.examLockdownMode)
            put("examAllow", c.examWhitelistDomains)
            put("noTranslate", c.disableTranslate)
            put("noCloudSpell", c.disableCloudSpellcheck)
            put("defZoom", c.defaultZoomPercent)
            put("lang", c.enforcedLanguageTag)
            put("gdprInt", c.gdprAutoAcceptInternalDomains)
        }
        prefs.edit().putString("policy_config", o.toString()).apply()
    }

    fun loadManagedBookmarks(): List<ManagedBookmarkItem> {
        val raw = prefs.getString("managed_bookmarks", null) ?: return listOf(
            ManagedBookmarkItem("mb_intranet", "Portal Intranet", "https://intranet.internal"),
            ManagedBookmarkItem("mb_helpdesk", "Tiket Dukungan IT", "https://helpdesk.internal")
        )
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                ManagedBookmarkItem(o.optString("id"), o.optString("title"), o.optString("url"))
            }
        }.getOrDefault(emptyList())
    }

    fun saveManagedBookmarks(list: List<ManagedBookmarkItem>) {
        val arr = JSONArray()
        list.forEach { b ->
            arr.put(JSONObject().apply { put("id", b.id); put("title", b.title); put("url", b.url) })
        }
        prefs.edit().putString("managed_bookmarks", arr.toString()).apply()
    }

    fun loadClientCertRules(): List<ClientCertRule> {
        val raw = prefs.getString("cert_rules", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                ClientCertRule(o.optString("id"), o.optString("domain"), o.optString("issuer"))
            }
        }.getOrDefault(emptyList())
    }

    fun saveClientCertRules(list: List<ClientCertRule>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(JSONObject().apply { put("id", r.id); put("domain", r.domainPattern); put("issuer", r.issuerCn) })
        }
        prefs.edit().putString("cert_rules", arr.toString()).apply()
    }

    fun loadAuditLogs(): List<PolicyAuditEntry> {
        val raw = prefs.getString("audit_logs", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                PolicyAuditEntry(
                    id = o.optString("id"),
                    timestampMs = o.optLong("ts"),
                    category = o.optString("cat"),
                    action = o.optString("act"),
                    target = o.optString("target"),
                    outcome = o.optString("outcome")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveAuditLogs(list: List<PolicyAuditEntry>) {
        val arr = JSONArray()
        list.take(200).forEach { e ->
            arr.put(JSONObject().apply {
                put("id", e.id); put("ts", e.timestampMs); put("cat", e.category)
                put("act", e.action); put("target", e.target); put("outcome", e.outcome)
            })
        }
        prefs.edit().putString("audit_logs", arr.toString()).apply()
    }
}
