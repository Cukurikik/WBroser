package com.example.securityhardening.data

import android.content.Context
import com.example.securityhardening.domain.CertBypassAuditEntry
import com.example.securityhardening.domain.DownloadOriginAudit
import com.example.securityhardening.domain.SandboxSecurityEvent
import com.example.securityhardening.domain.SecurityHardeningEngine
import com.example.securityhardening.domain.SecurityHardeningSettings
import com.example.securityhardening.domain.SecurityProfilePreset
import org.json.JSONArray
import org.json.JSONObject

class SecurityHardeningRepository(context: Context) {

    private val prefs = context.getSharedPreferences("wbroser_security_hardening_v1", Context.MODE_PRIVATE)

    data class LoadedSettingsResult(
        val settings: SecurityHardeningSettings,
        val tamperDetected: Boolean
    )

    fun loadSettingsWithIntegrityCheck(): LoadedSettingsResult {
        val raw = prefs.getString("settings_json", null) ?: return LoadedSettingsResult(SecurityHardeningSettings(), false)
        val savedHash = prefs.getString("settings_sha256", null)
        val actualHash = SecurityHardeningEngine.computeIntegrityChecksum(raw)
        val tamper = savedHash != null && savedHash != actualHash
        val o = runCatching { JSONObject(raw) }.getOrNull() ?: return LoadedSettingsResult(SecurityHardeningSettings(), tamper)

        val settings = SecurityHardeningSettings(
            activePreset = SecurityProfilePreset.entries.firstOrNull { it.name == o.optString("activePreset") }
                ?: SecurityProfilePreset.STANDARD,
            cfiEnabled = o.optBoolean("cfiEnabled", true),
            aslrActive = o.optBoolean("aslrActive", true),
            depNxEnabled = o.optBoolean("depNxEnabled", true),
            pacArm64Enabled = o.optBoolean("pacArm64Enabled", true),
            mteMemoryTagging = o.optBoolean("mteMemoryTagging", true),
            siteIsolationStrict = o.optBoolean("siteIsolationStrict", true),
            spectreTimerJitter = o.optBoolean("spectreTimerJitter", true),
            crossOriginIsolationCoopCoep = o.optBoolean("crossOriginIsolationCoopCoep", true),
            seccompBpfFilter = o.optBoolean("seccompBpfFilter", true),
            appContainerSeatbeltSandbox = o.optBoolean("appContainerSeatbeltSandbox", true),
            networkServiceSandbox = o.optBoolean("networkServiceSandbox", true),
            mediaDecoderSandbox = o.optBoolean("mediaDecoderSandbox", true),
            imageDecoderIsolation = o.optBoolean("imageDecoderIsolation", true),
            pdfViewerIsolation = o.optBoolean("pdfViewerIsolation", true),
            utilityProcessWatchdog = o.optBoolean("utilityProcessWatchdog", true),
            hardwareStackProtection = o.optBoolean("hardwareStackProtection", true),
            arbitraryCodeGuard = o.optBoolean("arbitraryCodeGuard", true),
            blockChildProcessSpawning = o.optBoolean("blockChildProcessSpawning", true),
            blockDynamicLibraryInjection = o.optBoolean("blockDynamicLibraryInjection", true),
            safeFontParserSandbox = o.optBoolean("safeFontParserSandbox", true),
            compilerStackCanaries = o.optBoolean("compilerStackCanaries", true),
            heapPartitioningEnabled = o.optBoolean("heapPartitioningEnabled", true),
            miraclePtrProtection = o.optBoolean("miraclePtrProtection", true),
            ipcChannelEncryption = o.optBoolean("ipcChannelEncryption", true),
            gpuCrashAutoSoftwareFallback = o.optBoolean("gpuCrashAutoSoftwareFallback", true),
            strictMimeNosniff = o.optBoolean("strictMimeNosniff", true),
            enforceXFrameOptions = o.optBoolean("enforceXFrameOptions", true),
            enforceFrameAncestorsCsp = o.optBoolean("enforceFrameAncestorsCsp", true),
            enforceFormActionCsp = o.optBoolean("enforceFormActionCsp", true),
            baseUriHijackGuard = o.optBoolean("baseUriHijackGuard", true),
            blockLegacyObjectEmbed = o.optBoolean("blockLegacyObjectEmbed", true),
            scriptNonceHashVerify = o.optBoolean("scriptNonceHashVerify", true),
            trustedTypesSinkAudit = o.optBoolean("trustedTypesSinkAudit", true),
            domClobberingMitigation = o.optBoolean("domClobberingMitigation", true),
            prototypePollutionGuard = o.optBoolean("prototypePollutionGuard", true),
            disableGlobalEval = o.optBoolean("disableGlobalEval", false),
            wasmUntrustedDisable = o.optBoolean("wasmUntrustedDisable", false),
            wasmTrustedDomains = jsonToList(o.optJSONArray("wasmTrustedDomains"), listOf("figma.com", "photopea.com")),
            webglSecurityContextReset = o.optBoolean("webglSecurityContextReset", true),
            autoNoopenerTargetBlank = o.optBoolean("autoNoopenerTargetBlank", true),
            reverseTabnabbingAlert = o.optBoolean("reverseTabnabbingAlert", true),
            idnHomographVisualWarn = o.optBoolean("idnHomographVisualWarn", true),
            brandImpersonationCheck = o.optBoolean("brandImpersonationCheck", true),
            suspiciousTldWarning = o.optBoolean("suspiciousTldWarning", true),
            urlShortenerExpander = o.optBoolean("urlShortenerExpander", true),
            pastedUrlPhishingCheck = o.optBoolean("pastedUrlPhishingCheck", true),
            dragAndDropNavLock = o.optBoolean("dragAndDropNavLock", true),
            fullscreenExitInstructionBanner = o.optBoolean("fullscreenExitInstructionBanner", true),
            fakeAddressBarSpoofGuard = o.optBoolean("fakeAddressBarSpoofGuard", true),
            permissionPromptAntiClickjack = o.optBoolean("permissionPromptAntiClickjack", true),
            permissionPromptFocusLock = o.optBoolean("permissionPromptFocusLock", true),
            antiAlertConfirmLoopBlock = o.optBoolean("antiAlertConfirmLoopBlock", true),
            historyApiSpamTrapGuard = o.optBoolean("historyApiSpamTrapGuard", true),
            beforeUnloadAbuseBlock = o.optBoolean("beforeUnloadAbuseBlock", true),
            downloadOriginTagging = o.optBoolean("downloadOriginTagging", true),
            doubleExtensionWarning = o.optBoolean("doubleExtensionWarning", true),
            rtloFilenameFilter = o.optBoolean("rtloFilenameFilter", true),
            archiveZipSlipProtection = o.optBoolean("archiveZipSlipProtection", true),
            archiveZipBombDetection = o.optBoolean("archiveZipBombDetection", true),
            svgScriptableWarning = o.optBoolean("svgScriptableWarning", true),
            clipboardImageSanitizer = o.optBoolean("clipboardImageSanitizer", true),
            clipboardBombProtection = o.optBoolean("clipboardBombProtection", true),
            autofillDomainStrictMatch = o.optBoolean("autofillDomainStrictMatch", true),
            subdomainPasswordFillWarn = o.optBoolean("subdomainPasswordFillWarn", true),
            passwordInputPasteUnblock = o.optBoolean("passwordInputPasteUnblock", true),
            driveByDownloadBlocker = o.optBoolean("driveByDownloadBlocker", true),
            multipleDownloadsLimitPrompt = o.optBoolean("multipleDownloadsLimitPrompt", true),
            encryptedArchiveScanWarn = o.optBoolean("encryptedArchiveScanWarn", true),
            preventSilentFileExecution = o.optBoolean("preventSilentFileExecution", true),
            masterKeyMemoryEncryption = o.optBoolean("masterKeyMemoryEncryption", true),
            zeroKnowledgeExtStorage = o.optBoolean("zeroKnowledgeExtStorage", true),
            signedExtensionVerify = o.optBoolean("signedExtensionVerify", true),
            extensionIntegritySelfCheck = o.optBoolean("extensionIntegritySelfCheck", true),
            disableExtensionsOnLoginPages = o.optBoolean("disableExtensionsOnLoginPages", true),
            localhostPortScanBlocker = o.optBoolean("localhostPortScanBlocker", true),
            wsMixedContentBlock = o.optBoolean("wsMixedContentBlock", true),
            sriFailureIndicator = o.optBoolean("sriFailureIndicator", true),
            crlSetLocalCheck = o.optBoolean("crlSetLocalCheck", true),
            weakSignatureBlockSha1Md5 = o.optBoolean("weakSignatureBlockSha1Md5", true),
            shortRsaKeyReject2048 = o.optBoolean("shortRsaKeyReject2048", true),
            dnsSinkholeHosts = jsonToList(
                o.optJSONArray("dnsSinkholeHosts"),
                SecurityHardeningSettings().dnsSinkholeHosts
            ),
            maliciousRedirectChainInterrupt = o.optBoolean("maliciousRedirectChainInterrupt", true),
            readOnlyPolicyLock = o.optBoolean("readOnlyPolicyLock", false),
            rogueProxyChangeDetect = o.optBoolean("rogueProxyChangeDetect", true),
            rogueHomepageSearchGuard = o.optBoolean("rogueHomepageSearchGuard", true),
            enterpriseRootCaTrust = o.optBoolean("enterpriseRootCaTrust", false),
            tempCertBypass24hExpiry = o.optBoolean("tempCertBypass24hExpiry", true),
            safeUriSchemeConfirm = o.optBoolean("safeUriSchemeConfirm", true),
            externalProtocolWhitelist = jsonToList(o.optJSONArray("externalProtocolWhitelist"), listOf("mailto", "tel")),
            telemetryLogRedaction = o.optBoolean("telemetryLogRedaction", true)
        )
        return LoadedSettingsResult(settings, tamper)
    }

    fun saveSettings(s: SecurityHardeningSettings) {
        val raw = JSONObject().apply {
            put("activePreset", s.activePreset.name)
            put("cfiEnabled", s.cfiEnabled)
            put("aslrActive", s.aslrActive)
            put("depNxEnabled", s.depNxEnabled)
            put("pacArm64Enabled", s.pacArm64Enabled)
            put("mteMemoryTagging", s.mteMemoryTagging)
            put("siteIsolationStrict", s.siteIsolationStrict)
            put("spectreTimerJitter", s.spectreTimerJitter)
            put("crossOriginIsolationCoopCoep", s.crossOriginIsolationCoopCoep)
            put("seccompBpfFilter", s.seccompBpfFilter)
            put("appContainerSeatbeltSandbox", s.appContainerSeatbeltSandbox)
            put("networkServiceSandbox", s.networkServiceSandbox)
            put("mediaDecoderSandbox", s.mediaDecoderSandbox)
            put("imageDecoderIsolation", s.imageDecoderIsolation)
            put("pdfViewerIsolation", s.pdfViewerIsolation)
            put("utilityProcessWatchdog", s.utilityProcessWatchdog)
            put("hardwareStackProtection", s.hardwareStackProtection)
            put("arbitraryCodeGuard", s.arbitraryCodeGuard)
            put("blockChildProcessSpawning", s.blockChildProcessSpawning)
            put("blockDynamicLibraryInjection", s.blockDynamicLibraryInjection)
            put("safeFontParserSandbox", s.safeFontParserSandbox)
            put("compilerStackCanaries", s.compilerStackCanaries)
            put("heapPartitioningEnabled", s.heapPartitioningEnabled)
            put("miraclePtrProtection", s.miraclePtrProtection)
            put("ipcChannelEncryption", s.ipcChannelEncryption)
            put("gpuCrashAutoSoftwareFallback", s.gpuCrashAutoSoftwareFallback)
            put("strictMimeNosniff", s.strictMimeNosniff)
            put("enforceXFrameOptions", s.enforceXFrameOptions)
            put("enforceFrameAncestorsCsp", s.enforceFrameAncestorsCsp)
            put("enforceFormActionCsp", s.enforceFormActionCsp)
            put("baseUriHijackGuard", s.baseUriHijackGuard)
            put("blockLegacyObjectEmbed", s.blockLegacyObjectEmbed)
            put("scriptNonceHashVerify", s.scriptNonceHashVerify)
            put("trustedTypesSinkAudit", s.trustedTypesSinkAudit)
            put("domClobberingMitigation", s.domClobberingMitigation)
            put("prototypePollutionGuard", s.prototypePollutionGuard)
            put("disableGlobalEval", s.disableGlobalEval)
            put("wasmUntrustedDisable", s.wasmUntrustedDisable)
            put("wasmTrustedDomains", JSONArray(s.wasmTrustedDomains))
            put("webglSecurityContextReset", s.webglSecurityContextReset)
            put("autoNoopenerTargetBlank", s.autoNoopenerTargetBlank)
            put("reverseTabnabbingAlert", s.reverseTabnabbingAlert)
            put("idnHomographVisualWarn", s.idnHomographVisualWarn)
            put("brandImpersonationCheck", s.brandImpersonationCheck)
            put("suspiciousTldWarning", s.suspiciousTldWarning)
            put("urlShortenerExpander", s.urlShortenerExpander)
            put("pastedUrlPhishingCheck", s.pastedUrlPhishingCheck)
            put("dragAndDropNavLock", s.dragAndDropNavLock)
            put("fullscreenExitInstructionBanner", s.fullscreenExitInstructionBanner)
            put("fakeAddressBarSpoofGuard", s.fakeAddressBarSpoofGuard)
            put("permissionPromptAntiClickjack", s.permissionPromptAntiClickjack)
            put("permissionPromptFocusLock", s.permissionPromptFocusLock)
            put("antiAlertConfirmLoopBlock", s.antiAlertConfirmLoopBlock)
            put("historyApiSpamTrapGuard", s.historyApiSpamTrapGuard)
            put("beforeUnloadAbuseBlock", s.beforeUnloadAbuseBlock)
            put("downloadOriginTagging", s.downloadOriginTagging)
            put("doubleExtensionWarning", s.doubleExtensionWarning)
            put("rtloFilenameFilter", s.rtloFilenameFilter)
            put("archiveZipSlipProtection", s.archiveZipSlipProtection)
            put("archiveZipBombDetection", s.archiveZipBombDetection)
            put("svgScriptableWarning", s.svgScriptableWarning)
            put("clipboardImageSanitizer", s.clipboardImageSanitizer)
            put("clipboardBombProtection", s.clipboardBombProtection)
            put("autofillDomainStrictMatch", s.autofillDomainStrictMatch)
            put("subdomainPasswordFillWarn", s.subdomainPasswordFillWarn)
            put("passwordInputPasteUnblock", s.passwordInputPasteUnblock)
            put("driveByDownloadBlocker", s.driveByDownloadBlocker)
            put("multipleDownloadsLimitPrompt", s.multipleDownloadsLimitPrompt)
            put("encryptedArchiveScanWarn", s.encryptedArchiveScanWarn)
            put("preventSilentFileExecution", s.preventSilentFileExecution)
            put("masterKeyMemoryEncryption", s.masterKeyMemoryEncryption)
            put("zeroKnowledgeExtStorage", s.zeroKnowledgeExtStorage)
            put("signedExtensionVerify", s.signedExtensionVerify)
            put("extensionIntegritySelfCheck", s.extensionIntegritySelfCheck)
            put("disableExtensionsOnLoginPages", s.disableExtensionsOnLoginPages)
            put("localhostPortScanBlocker", s.localhostPortScanBlocker)
            put("wsMixedContentBlock", s.wsMixedContentBlock)
            put("sriFailureIndicator", s.sriFailureIndicator)
            put("crlSetLocalCheck", s.crlSetLocalCheck)
            put("weakSignatureBlockSha1Md5", s.weakSignatureBlockSha1Md5)
            put("shortRsaKeyReject2048", s.shortRsaKeyReject2048)
            put("dnsSinkholeHosts", JSONArray(s.dnsSinkholeHosts))
            put("maliciousRedirectChainInterrupt", s.maliciousRedirectChainInterrupt)
            put("readOnlyPolicyLock", s.readOnlyPolicyLock)
            put("rogueProxyChangeDetect", s.rogueProxyChangeDetect)
            put("rogueHomepageSearchGuard", s.rogueHomepageSearchGuard)
            put("enterpriseRootCaTrust", s.enterpriseRootCaTrust)
            put("tempCertBypass24hExpiry", s.tempCertBypass24hExpiry)
            put("safeUriSchemeConfirm", s.safeUriSchemeConfirm)
            put("externalProtocolWhitelist", JSONArray(s.externalProtocolWhitelist))
            put("telemetryLogRedaction", s.telemetryLogRedaction)
        }.toString()
        val checksum = SecurityHardeningEngine.computeIntegrityChecksum(raw)
        prefs.edit()
            .putString("settings_json", raw)
            .putString("settings_sha256", checksum)
            .apply()
    }

    fun loadDownloadAudits(): List<DownloadOriginAudit> {
        val raw = prefs.getString("download_audits", null) ?: return emptyList()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            DownloadOriginAudit(
                id = o.optString("id"),
                filename = o.optString("filename"),
                originUrl = o.optString("originUrl"),
                referrerUrl = o.optString("referrerUrl"),
                hadDoubleExtension = o.optBoolean("hadDoubleExtension"),
                hadRtloStripped = o.optBoolean("hadRtloStripped"),
                timestamp = o.optLong("timestamp")
            )
        }
    }

    fun saveDownloadAudits(list: List<DownloadOriginAudit>) {
        val arr = JSONArray()
        list.take(40).forEach { a ->
            arr.put(
                JSONObject().apply {
                    put("id", a.id)
                    put("filename", a.filename)
                    put("originUrl", a.originUrl)
                    put("referrerUrl", a.referrerUrl)
                    put("hadDoubleExtension", a.hadDoubleExtension)
                    put("hadRtloStripped", a.hadRtloStripped)
                    put("timestamp", a.timestamp)
                }
            )
        }
        prefs.edit().putString("download_audits", arr.toString()).apply()
    }

    fun loadCertBypasses(pruneExpired: Boolean): List<CertBypassAuditEntry> {
        val raw = prefs.getString("cert_bypasses", null) ?: return emptyList()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        val now = System.currentTimeMillis()
        val list = (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            CertBypassAuditEntry(
                id = o.optString("id"),
                host = o.optString("host"),
                reason = o.optString("reason"),
                grantedAt = o.optLong("grantedAt"),
                expiresAt = o.optLong("expiresAt")
            )
        }.filter { !pruneExpired || it.expiresAt > now }
        if (pruneExpired) saveCertBypasses(list)
        return list
    }

    fun saveCertBypasses(list: List<CertBypassAuditEntry>) {
        val arr = JSONArray()
        list.take(30).forEach { b ->
            arr.put(
                JSONObject().apply {
                    put("id", b.id)
                    put("host", b.host)
                    put("reason", b.reason)
                    put("grantedAt", b.grantedAt)
                    put("expiresAt", b.expiresAt)
                }
            )
        }
        prefs.edit().putString("cert_bypasses", arr.toString()).apply()
    }

    fun loadSecurityEvents(): List<SandboxSecurityEvent> {
        val raw = prefs.getString("security_events", null) ?: return emptyList()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            SandboxSecurityEvent(
                id = o.optString("id"),
                category = o.optString("category"),
                host = o.optString("host"),
                detail = o.optString("detail"),
                severity = o.optString("severity"),
                timestamp = o.optLong("timestamp")
            )
        }
    }

    fun saveSecurityEvents(list: List<SandboxSecurityEvent>) {
        val arr = JSONArray()
        list.take(50).forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("category", e.category)
                    put("host", e.host)
                    put("detail", e.detail)
                    put("severity", e.severity)
                    put("timestamp", e.timestamp)
                }
            )
        }
        prefs.edit().putString("security_events", arr.toString()).apply()
    }

    private fun jsonToList(arr: JSONArray?, fallback: List<String>): List<String> {
        if (arr == null) return fallback
        val list = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            arr.optString(i)?.takeIf { it.isNotBlank() }?.let { list.add(it) }
        }
        return list
    }
}
