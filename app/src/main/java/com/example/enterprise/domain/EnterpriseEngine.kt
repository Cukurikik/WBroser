package com.example.enterprise.domain

import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object EnterpriseEngine {

    private fun csvList(raw: String): List<String> =
        raw.split(',', '\n', ';')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    private fun hostMatchesPattern(host: String, pattern: String): Boolean {
        val h = host.lowercase()
        val p = pattern.lowercase().removePrefix("https://").removePrefix("http://").substringBefore('/')
        return when {
            p == "*" -> true
            p.startsWith("*.") -> h.endsWith(p.drop(1)) || h == p.drop(2)
            else -> h == p || h.endsWith(".$p")
        }
    }

    fun isUrlInPatternList(url: String, rawPatterns: String): Boolean {
        val list = csvList(rawPatterns)
        if (list.isEmpty()) return false
        val uLower = url.lowercase()
        val host = runCatching { Uri.parse(url).host.orEmpty() }.getOrDefault("").lowercase()
        return list.any { pat ->
            val pLower = pat.lowercase()
            if (pLower.contains('/')) uLower.contains(pLower.removePrefix("*"))
            else host.isNotBlank() && hostMatchesPattern(host, pLower)
        }
    }

    fun evaluateUrlAccess(url: String, config: EnterprisePolicyConfig): UrlAccessDecision {
        val lower = url.lowercase()
        if (lower.isBlank() || lower.startsWith("wbroser://") || lower.startsWith("about:")) {
            return UrlAccessDecision(allowed = true)
        }

        // Exam / Lockdown URL whitelist takes strict precedence
        if (config.examLockdownMode) {
            val allowedList = csvList(config.examWhitelistDomains)
            if (allowedList.isNotEmpty() && !isUrlInPatternList(url, config.examWhitelistDomains)) {
                return UrlAccessDecision(
                    allowed = false,
                    reason = "Mode Ujian aktif: hanya domain pembelajaran resmi yang diizinkan.",
                    contactEmail = config.managedContactEmail
                )
            }
        }

        // Allowlist exception overrides blocklist
        if (isUrlInPatternList(url, config.urlAllowlistExceptions)) {
            return UrlAccessDecision(allowed = true)
        }

        if (isUrlInPatternList(url, config.urlBlocklist)) {
            return UrlAccessDecision(
                allowed = false,
                reason = config.customBlockedMessage,
                contactEmail = config.managedContactEmail
            )
        }

        return UrlAccessDecision(allowed = true)
    }

    fun isExtensionAllowed(extensionId: String, fromExternalSource: Boolean, config: EnterprisePolicyConfig): Pair<Boolean, String> {
        if (fromExternalSource && config.restrictExternalExtensionSource) {
            return false to "Pemasangan ekstensi dari luar toko resmi diblokir kebijakan."
        }
        val block = csvList(config.extensionBlocklist)
        if (block.any { it.equals(extensionId, true) || it == "*" }) {
            return false to "Ekstensi masuk dalam daftar blokir organisasi."
        }
        val allow = csvList(config.extensionAllowlist)
        if (allow.isNotEmpty() && allow.none { it.equals(extensionId, true) }) {
            return false to "Ekstensi belum disetujui pada daftar izin tim keamanan."
        }
        return true to "Diizinkan"
    }

    fun evaluateDlpContent(content: String, config: EnterprisePolicyConfig): DlpScanResult {
        if (content.isBlank()) return DlpScanResult(false, emptyList())
        val patterns = config.dlpRegexPatterns.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        val matched = mutableListOf<String>()
        patterns.forEach { pat ->
            val rx = runCatching { Regex(pat) }.getOrNull()
            if (rx != null && rx.containsMatchIn(content)) {
                matched.add(pat)
            }
        }
        return DlpScanResult(blocked = matched.isNotEmpty(), matchedRules = matched)
    }

    fun resolvePolicyRows(config: EnterprisePolicyConfig): List<ResolvedPolicyRow> {
        val src = when (config.precedenceRule) {
            PolicyPrecedence.MACHINE_FIRST -> PolicySource.MACHINE_GPO
            PolicyPrecedence.USER_FIRST -> PolicySource.USER_MDM
            PolicyPrecedence.LOCAL_PREF -> PolicySource.LOCAL_ADMIN
        }
        return listOf(
            ResolvedPolicyRow("OrganizationName", "Nama Organisasi", config.organizationName, src, true),
            ResolvedPolicyRow("PolicyPrecedence", "Prioritas Kebijakan", config.precedenceRule.label, src, true),
            ResolvedPolicyRow("CloudPolicyAutoSync", "Sinkronisasi Kebijakan Cloud", boolLabel(config.cloudPolicyAutoSync), PolicySource.CLOUD_SYNC, config.cloudPolicyAutoSync),
            ResolvedPolicyRow("URLBlocklist", "Daftar Blokir URL", config.urlBlocklist.ifBlank { "(kosong)" }, src, config.urlBlocklist.isNotBlank()),
            ResolvedPolicyRow("URLAllowlist", "Pengecualian URL", config.urlAllowlistExceptions.ifBlank { "(kosong)" }, src, config.urlAllowlistExceptions.isNotBlank()),
            ResolvedPolicyRow("ProxyServer", "Proxy Terkunci", config.enforcedProxyServer.ifBlank { "Tidak dikunci" }, src, config.enforcedProxyServer.isNotBlank()),
            ResolvedPolicyRow("AuthNegotiate", "Kerberos / Negotiate SSO", boolLabel(config.kerberosNegotiateEnabled), src, true),
            ResolvedPolicyRow("AuthNTLM", "Fallback NTLM", boolLabel(config.ntlmFallbackEnabled), src, false),
            ResolvedPolicyRow("AuthServerAllowlist", "Daftar Izin Server SSO", config.authServerAllowlist.ifBlank { "(kosong)" }, src, config.authServerAllowlist.isNotBlank()),
            ResolvedPolicyRow("IncognitoModeDisabled", "Matikan Mode Penyamaran", boolLabel(config.disableIncognito), src, config.disableIncognito),
            ResolvedPolicyRow("ForceEphemeralProfile", "Paksa Profil Sementara", boolLabel(config.forceIncognitoEphemeral), src, config.forceIncognitoEphemeral),
            ResolvedPolicyRow("GuestModeDisabled", "Matikan Mode Tamu", boolLabel(config.disableGuestMode), src, config.disableGuestMode),
            ResolvedPolicyRow("DeveloperToolsDisabled", "Kunci Alat Pengembang", boolLabel(config.disableDevTools), src, config.disableDevTools),
            ResolvedPolicyRow("PasswordManagerEnabled", "Pengelola Sandi Internal", boolLabel(!config.disablePasswordManager), src, config.disablePasswordManager),
            ResolvedPolicyRow("SyncDisabled", "Matikan Sinkronisasi Cloud", boolLabel(config.disableBrowserSync), src, config.disableBrowserSync),
            ResolvedPolicyRow("DownloadRestrictions", "Batas Unduhan", config.downloadRestriction.label, src, config.downloadRestriction != DownloadRestrictionLevel.NONE),
            ResolvedPolicyRow("SavingWebpagesDisabled", "Blokir Simpan Halaman", boolLabel(config.disableSavingWebpages), src, config.disableSavingWebpages),
            ResolvedPolicyRow("PrintingEnabled", "Cetak & Simpan PDF", boolLabel(!config.disablePrinting), src, config.disablePrinting),
            ResolvedPolicyRow("PrintWatermark", "Watermark Cetak Otomatis", boolLabel(config.printWatermarkEnabled), src, config.printWatermarkEnabled),
            ResolvedPolicyRow("ScreenCaptureDisabled", "Blokir Tangkapan Layar", boolLabel(config.disableScreenCapture), src, config.disableScreenCapture),
            ResolvedPolicyRow("ClipboardCopyRestricted", "Batasi Salin Internal", boolLabel(config.restrictClipboardCopyInternal), src, config.restrictClipboardCopyInternal),
            ResolvedPolicyRow("ClipboardPasteRestricted", "Batasi Tempel Eksternal", boolLabel(config.restrictClipboardPasteExternal), src, config.restrictClipboardPasteExternal),
            ResolvedPolicyRow("UpdateChannel", "Saluran Pembaruan", config.updateChannel.label, src, true),
            ResolvedPolicyRow("TargetVersionPrefix", "Kunci Awalan Versi", config.targetVersionPrefixLock.ifBlank { "Otomatis" }, src, config.targetVersionPrefixLock.isNotBlank()),
            ResolvedPolicyRow("UpdateTimeWindow", "Jendela Waktu Update", config.updateTimeWindow, src, true),
            ResolvedPolicyRow("DisableCertBypass", "Blokir Lewati Galat SSL", boolLabel(config.disableCertErrorBypass), src, config.disableCertErrorBypass),
            ResolvedPolicyRow("SmartCardPKCS11", "Modul Kartu Pintar PKCS#11", boolLabel(config.smartCardPkcs11Enabled), src, config.smartCardPkcs11Enabled),
            ResolvedPolicyRow("SafeBrowsingLevel", "Tingkat Safe Browsing", config.safeBrowsingLevel.label, src, true),
            ResolvedPolicyRow("HardwareSecurityKey", "Wajib Kunci Fisik FIDO2", boolLabel(config.requireHardwareSecurityKey), src, config.requireHardwareSecurityKey),
            ResolvedPolicyRow("RemoteDebuggingDisabled", "Blokir Remote Debugging", boolLabel(config.disableRemoteDebuggingPort), src, config.disableRemoteDebuggingPort),
            ResolvedPolicyRow("ClearDataOnExit", "Hapus Data Saat Keluar", boolLabel(config.clearBrowsingDataOnExit), src, config.clearBrowsingDataOnExit),
            ResolvedPolicyRow("IdleSessionLockMinutes", "Kunci Sesi Tidak Aktif", if (config.idleSessionLockMinutes > 0) "${config.idleSessionLockMinutes} menit" else "Nonaktif", src, config.idleSessionLockMinutes > 0),
            ResolvedPolicyRow("WorkProfileBadge", "Lencana Visual Profil Kerja", boolLabel(config.workProfileBadgeEnabled), src, config.workProfileBadgeEnabled),
            ResolvedPolicyRow("SignInDomainRestriction", "Batas Domain Login", config.signInDomainRestriction.ifBlank { "Semua domain" }, src, config.signInDomainRestriction.isNotBlank()),
            ResolvedPolicyRow("ExperimentalFlagsDisabled", "Kunci Halaman Flags", boolLabel(config.disableExperimentalFlags), src, config.disableExperimentalFlags),
            ResolvedPolicyRow("VdiOptimization", "Optimasi Sesi VDI/Citrix", boolLabel(config.vdiOptimizationEnabled), src, config.vdiOptimizationEnabled),
            ResolvedPolicyRow("ExamLockdownMode", "Mode Ujian / Lockdown", boolLabel(config.examLockdownMode), src, config.examLockdownMode),
            ResolvedPolicyRow("DisableTranslate", "Matikan Terjemahan", boolLabel(config.disableTranslate), src, config.disableTranslate),
            ResolvedPolicyRow("DisableCloudSpellcheck", "Matikan Ejaan Cloud", boolLabel(config.disableCloudSpellcheck), src, config.disableCloudSpellcheck),
            ResolvedPolicyRow("DefaultZoomLevel", "Zoom Bawaan", "${config.defaultZoomPercent}%", src, config.defaultZoomPercent != 100),
            ResolvedPolicyRow("EnforcedLanguage", "Bahasa Antarmuka Terkunci", config.enforcedLanguageTag, src, true),
            ResolvedPolicyRow("TelemetryDisabled", "Matikan Telemetri", boolLabel(config.disableTelemetryAndCrash), src, config.disableTelemetryAndCrash)
        )
    }

    private fun boolLabel(v: Boolean): String = if (v) "Aktif" else "Nonaktif"

    fun generateAdmxTemplate(config: EnterprisePolicyConfig): String = """
        <?xml version="1.0" encoding="utf-8"?>
        <policyDefinitions revision="1.0" schemaVersion="1.0">
          <policyNamespaces>
            <target prefix="wbroser" namespace="WBroser.Policies"/>
          </policyNamespaces>
          <resources minRequiredRevision="1.0"/>
          <categories>
            <category name="WBroserEnterprise" displayName="${'$'}(string.WBroserEnterprise)"/>
          </categories>
          <policies>
            <policy name="DisableIncognito" class="Machine" displayName="${'$'}(string.DisableIncognito)" explainText="${'$'}(string.DisableIncognito_Help)" key="Software\Policies\WBroser" valueName="IncognitoModeDisabled">
              <parentCategory ref="WBroserEnterprise"/>
              <supportedOn ref="windows:SUPPORTED_Windows10"/>
              <enabledValue><decimal value="${if (config.disableIncognito) 1 else 0}"/></enabledValue>
              <disabledValue><decimal value="0"/></disabledValue>
            </policy>
            <policy name="DisableDevTools" class="Machine" displayName="${'$'}(string.DisableDevTools)" explainText="${'$'}(string.DisableDevTools_Help)" key="Software\Policies\WBroser" valueName="DeveloperToolsDisabled">
              <parentCategory ref="WBroserEnterprise"/>
              <enabledValue><decimal value="${if (config.disableDevTools) 1 else 0}"/></enabledValue>
              <disabledValue><decimal value="0"/></disabledValue>
            </policy>
            <policy name="DownloadRestrictions" class="Machine" displayName="${'$'}(string.DownloadRestrictions)" explainText="${'$'}(string.DownloadRestrictions_Help)" key="Software\Policies\WBroser" valueName="DownloadRestrictions">
              <parentCategory ref="WBroserEnterprise"/>
              <enabledValue><decimal value="${config.downloadRestriction.ordinal}"/></enabledValue>
            </policy>
            <policy name="UpdateChannel" class="Machine" displayName="${'$'}(string.UpdateChannel)" explainText="${'$'}(string.UpdateChannel_Help)" key="Software\Policies\WBroser" valueName="UpdateChannel">
              <parentCategory ref="WBroserEnterprise"/>
              <enabledValue><string>${config.updateChannel.name}</string></enabledValue>
            </policy>
          </policies>
        </policyDefinitions>
    """.trimIndent()

    fun generateAdmlTemplate(config: EnterprisePolicyConfig): String = """
        <?xml version="1.0" encoding="utf-8"?>
        <policyDefinitionResources revision="1.0" schemaVersion="1.0">
          <displayName>WBroser Enterprise Policy (${config.organizationName})</displayName>
          <description>Templat bahasa Indonesia untuk kebijakan grup WBroser</description>
          <resources>
            <stringTable>
              <string id="WBroserEnterprise">Kebijakan Perusahaan WBroser</string>
              <string id="DisableIncognito">Nonaktifkan Mode Penyamaran</string>
              <string id="DisableIncognito_Help">Mencegah pembukaan jendela penyamaran pada perangkat terkelola.</string>
              <string id="DisableDevTools">Kunci Alat Pengembang</string>
              <string id="DisableDevTools_Help">Menonaktifkan inspeksi elemen dan konsol pengembang.</string>
              <string id="DownloadRestrictions">Tingkat Pembatasan Unduhan</string>
              <string id="DownloadRestrictions_Help">Membatasi unduhan file berisiko atau seluruh unduhan.</string>
              <string id="UpdateChannel">Saluran Pembaruan</string>
              <string id="UpdateChannel_Help">Mengunci pembaruan pada saluran Extended Stable, Stable, atau Beta.</string>
            </stringTable>
          </resources>
        </policyDefinitionResources>
    """.trimIndent()

    fun generateMacOsPlist(config: EnterprisePolicyConfig): String = """
        <?xml version="1.0" encoding="UTF-8"?>
        <!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
        <plist version="1.0">
        <dict>
          <key>OrganizationName</key><string>${escapeXml(config.organizationName)}</string>
          <key>PolicyPrecedence</key><string>${config.precedenceRule.name}</string>
          <key>IncognitoModeDisabled</key><${config.disableIncognito}/>
          <key>GuestModeDisabled</key><${config.disableGuestMode}/>
          <key>DeveloperToolsDisabled</key><${config.disableDevTools}/>
          <key>PasswordManagerEnabled</key><${!config.disablePasswordManager}/>
          <key>SyncDisabled</key><${config.disableBrowserSync}/>
          <key>PrintingEnabled</key><${!config.disablePrinting}/>
          <key>PrintWatermarkEnabled</key><${config.printWatermarkEnabled}/>
          <key>ScreenCaptureDisabled</key><${config.disableScreenCapture}/>
          <key>AuthServerAllowlist</key><string>${escapeXml(config.authServerAllowlist)}</string>
          <key>ProxyServer</key><string>${escapeXml(config.enforcedProxyServer)}</string>
          <key>UpdateChannel</key><string>${config.updateChannel.name}</string>
          <key>TargetVersionPrefix</key><string>${escapeXml(config.targetVersionPrefixLock)}</string>
          <key>DefaultZoomPercent</key><integer>${config.defaultZoomPercent}</integer>
          <key>ExamLockdownMode</key><${config.examLockdownMode}/>
        </dict>
        </plist>
    """.trimIndent()

    fun generateLinuxManagedJson(config: EnterprisePolicyConfig): String {
        val o = JSONObject().apply {
            put("OrganizationName", config.organizationName)
            put("PolicyPrecedence", config.precedenceRule.name)
            put("ManagedBannerEnabled", config.managedBannerEnabled)
            put("ITHelpdeskUrl", config.itHelpdeskUrl)
            put("ContactEmail", config.managedContactEmail)
            put("CloudPolicyAutoSync", config.cloudPolicyAutoSync)
            put("CloudSyncEndpoint", config.cloudSyncEndpoint)
            put("URLBlocklist", JSONArray(csvList(config.urlBlocklist)))
            put("URLAllowlistExceptions", JSONArray(csvList(config.urlAllowlistExceptions)))
            put("AuthServerAllowlist", config.authServerAllowlist)
            put("KerberosNegotiateEnabled", config.kerberosNegotiateEnabled)
            put("NtlmFallbackEnabled", config.ntlmFallbackEnabled)
            put("ProxyServer", config.enforcedProxyServer)
            put("IncognitoModeDisabled", config.disableIncognito)
            put("ForceEphemeralProfile", config.forceIncognitoEphemeral)
            put("GuestModeDisabled", config.disableGuestMode)
            put("DeveloperToolsDisabled", config.disableDevTools)
            put("PasswordManagerDisabled", config.disablePasswordManager)
            put("SyncDisabled", config.disableBrowserSync)
            put("LocalOnlySyncServer", config.localOnlySyncServer)
            put("DownloadDirectoryLock", config.downloadDirectoryLock)
            put("DownloadRestrictions", config.downloadRestriction.name)
            put("DisableSavingWebpages", config.disableSavingWebpages)
            put("DisablePrinting", config.disablePrinting)
            put("PrintWatermarkEnabled", config.printWatermarkEnabled)
            put("DisableScreenCapture", config.disableScreenCapture)
            put("RestrictClipboardCopyInternal", config.restrictClipboardCopyInternal)
            put("RestrictClipboardPasteExternal", config.restrictClipboardPasteExternal)
            put("UploadDomainAllowlist", JSONArray(csvList(config.uploadDomainAllowlist)))
            put("DownloadDomainAllowlist", JSONArray(csvList(config.downloadDomainAllowlist)))
            put("UpdateChannel", config.updateChannel.name)
            put("TargetVersionPrefix", config.targetVersionPrefixLock)
            put("UpdateTimeWindow", config.updateTimeWindow)
            put("UpdateBandwidthCapKbps", config.updateBandwidthCapKbps)
            put("P2PLanUpdateCaching", config.p2pLanUpdateCaching)
            put("DisableAutomaticUpdatesOffline", config.disableAutomaticUpdatesOffline)
            put("OfflineLocalUpdateRepo", config.offlineLocalUpdateRepo)
            put("TelemetryDisabled", config.disableTelemetryAndCrash)
            put("DisableCertErrorBypass", config.disableCertErrorBypass)
            put("SmartCardPKCS11Enabled", config.smartCardPkcs11Enabled)
            put("SafeBrowsingLevel", config.safeBrowsingLevel.name)
            put("RequireHardwareSecurityKey", config.requireHardwareSecurityKey)
            put("DisableRemoteDebuggingPort", config.disableRemoteDebuggingPort)
            put("DisableCommandLineOverrides", config.disableCommandLineOverrides)
            put("ClearBrowsingDataOnExit", config.clearBrowsingDataOnExit)
            put("IdleSessionLockMinutes", config.idleSessionLockMinutes)
            put("ExamLockdownMode", config.examLockdownMode)
            put("ExamWhitelistDomains", JSONArray(csvList(config.examWhitelistDomains)))
            put("DisableTranslate", config.disableTranslate)
            put("DisableCloudSpellcheck", config.disableCloudSpellcheck)
            put("DefaultZoomPercent", config.defaultZoomPercent)
            put("EnforcedLanguage", config.enforcedLanguageTag)
            put("VdiOptimizationEnabled", config.vdiOptimizationEnabled)
            put("NetworkDiskQuotaMb", config.networkDiskQuotaMb)
            put("SyslogForwardingEnabled", config.syslogForwardingEnabled)
        }
        return o.toString(2)
    }

    fun generateDualBrowserXml(config: EnterprisePolicyConfig): String {
        val legacySites = csvList(config.legacyBrowserRedirectUrls).joinToString("\n") {
            "    <site url=\"${escapeXml(it)}\"><compat-mode>IE11</compat-mode><open-in>Legacy</open-in></site>"
        }
        val mainSites = csvList(config.dualBrowserMainList).joinToString("\n") {
            "    <site url=\"${escapeXml(it)}\"><compat-mode>Default</compat-mode><open-in>WBroser</open-in></site>"
        }
        return """
            <site-list version="1">
              <created-by>
                <tool>WBroser Enterprise Manager</tool>
                <version>1.0</version>
              </created-by>
              <site-list-entries>
            $legacySites
            $mainSites
              </site-list-entries>
            </site-list>
        """.trimIndent()
    }

    fun validatePolicyJson(rawJson: String): Pair<List<PolicyValidationIssue>, String> {
        val issues = mutableListOf<PolicyValidationIssue>()
        val root = try {
            JSONObject(rawJson)
        } catch (e: Exception) {
            issues.add(PolicyValidationIssue(ValidationSeverity.ERROR, "$", "Sintaks JSON tidak valid: ${e.message}"))
            return issues to "Gagal: ditemukan galat sintaks JSON."
        }

        if (root.optString("OrganizationName").isBlank()) {
            issues.add(PolicyValidationIssue(ValidationSeverity.WARN, "OrganizationName", "Nama organisasi kosong; nilai bawaan akan dipakai."))
        }
        val syncUrl = root.optString("CloudSyncEndpoint")
        if (syncUrl.isNotBlank() && !syncUrl.startsWith("https://", true)) {
            issues.add(PolicyValidationIssue(ValidationSeverity.ERROR, "CloudSyncEndpoint", "Endpoint sinkronisasi kebijakan wajib memakai HTTPS."))
        }
        val block = root.optJSONArray("URLBlocklist")
        val allow = root.optJSONArray("URLAllowlistExceptions")
        if (block != null && allow != null) {
            val blockSet = (0 until block.length()).map { block.optString(it).lowercase() }.toSet()
            val overlap = (0 until allow.length()).map { allow.optString(it).lowercase() }.filter { it in blockSet }
            if (overlap.isNotEmpty()) {
                issues.add(PolicyValidationIssue(ValidationSeverity.WARN, "URLAllowlistExceptions", "Ada domain yang bertabrakan dengan daftar blokir: ${overlap.joinToString(", ")}"))
            }
        }
        val zoom = root.optInt("DefaultZoomPercent", 100)
        if (zoom !in 50..250) {
            issues.add(PolicyValidationIssue(ValidationSeverity.ERROR, "DefaultZoomPercent", "Nilai zoom ($zoom%) di luar rentang aman 50–250%."))
        }
        val quota = root.optInt("NetworkDiskQuotaMb", 512)
        if (quota < 64) {
            issues.add(PolicyValidationIssue(ValidationSeverity.WARN, "NetworkDiskQuotaMb", "Kuota profil ($quota MB) terlalu kecil untuk penggunaan normal."))
        }
        if (root.optBoolean("ExamLockdownMode", false)) {
            val wl = root.optJSONArray("ExamWhitelistDomains")
            if (wl == null || wl.length() == 0) {
                issues.add(PolicyValidationIssue(ValidationSeverity.WARN, "ExamWhitelistDomains", "Mode Ujian aktif tetapi daftar domain LMS masih kosong."))
            }
        }
        if (issues.isEmpty()) {
            issues.add(PolicyValidationIssue(ValidationSeverity.OK, "$", "Seluruh struktur dan aturan kebijakan valid tanpa konflik."))
        }
        val errors = issues.count { it.severity == ValidationSeverity.ERROR }
        val warns = issues.count { it.severity == ValidationSeverity.WARN }
        val summary = if (errors == 0) "Validasi lolos ($warns peringatan)." else "Ditemukan $errors galat dan $warns peringatan."
        return issues to summary
    }

    fun exportAuditLogsJson(logs: List<PolicyAuditEntry>): String {
        val arr = JSONArray()
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        logs.forEach { e ->
            arr.put(JSONObject().apply {
                put("id", e.id)
                put("timestamp", sdf.format(Date(e.timestampMs)))
                put("category", e.category)
                put("action", e.action)
                put("target", e.target)
                put("outcome", e.outcome)
            })
        }
        return JSONObject().put("auditEvents", arr).toString(2)
    }

    fun formatSyslogLine(entry: PolicyAuditEntry): String {
        val sdf = SimpleDateFormat("MMM dd HH:mm:ss", Locale.US)
        return "<134>${sdf.format(Date(entry.timestampMs))} WBroserEnterprise ${entry.category}: action=${entry.action} target=${entry.target} outcome=${entry.outcome}"
    }

    fun exportComplianceReport(config: EnterprisePolicyConfig, logs: List<PolicyAuditEntry>): String {
        val rows = resolvePolicyRows(config)
        val lockedCount = rows.count { it.locked }
        val sdf = SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault())
        return buildString {
            appendLine("=== LAPORAN KEPATUHAN PERUSAHAAN WBROSER ===")
            appendLine("Organisasi     : ${config.organizationName}")
            appendLine("Tanggal Ekspor : ${sdf.format(Date())}")
            appendLine("Prioritas      : ${config.precedenceRule.label}")
            appendLine("Aturan Terkunci: $lockedCount dari ${rows.size}")
            appendLine("Total Kejadian : ${logs.size}")
            appendLine()
            appendLine("--- RINGKASAN ATURAN UTAMA ---")
            rows.forEach { r ->
                appendLine("[${if (r.locked) "TERKUNCI" else "BEBAS"}] ${r.title}: ${r.value} (${r.source.label})")
            }
            if (logs.isNotEmpty()) {
                appendLine()
                appendLine("--- 10 KEJADIAN AUDIT TERBARU ---")
                logs.take(10).forEach { appendLine(formatSyslogLine(it)) }
            }
        }
    }

    fun buildEnterpriseEnforcementJs(config: EnterprisePolicyConfig, pageUrl: String): String {
        val nowStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
        val wmText = config.printWatermarkTemplate
            .replace("{USER}", config.organizationName)
            .replace("{IP}", "10.0.0.x")
            .replace("{DATE}", nowStr)
            .replace("'", "")
        val hideGdpr = isUrlInPatternList(pageUrl, config.gdprAutoAcceptInternalDomains)
        return """
            (function(){
              if(window.__wbEnterpriseReady) return;
              window.__wbEnterpriseReady=true;
              if(${config.printWatermarkEnabled}){
                var st=document.createElement('style');
                st.textContent='@media print{body::after{content:"$wmText";position:fixed;bottom:16px;right:16px;font:bold 14px sans-serif;color:rgba(120,120,120,0.45);z-index:2147483647;}}';
                document.head && document.head.appendChild(st);
              }
              if(${config.restrictClipboardCopyInternal || config.examLockdownMode}){
                document.addEventListener('copy',function(e){e.preventDefault();},true);
              }
              if(${config.restrictClipboardPasteExternal || config.examLockdownMode}){
                document.addEventListener('paste',function(e){e.preventDefault();},true);
              }
              if(${config.disableSavingWebpages}){
                document.addEventListener('keydown',function(e){if((e.ctrlKey||e.metaKey)&&e.key.toLowerCase()==='s'){e.preventDefault();}},true);
              }
              if(${hideGdpr}){
                var banners=document.querySelectorAll('[id*="cookie"],[class*="cookie-banner"],[class*="gdpr"]');
                banners.forEach(function(b){b.style.display='none';});
              }
            })();
        """.trimIndent()
    }

    private fun escapeXml(s: String): String =
        s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
}
