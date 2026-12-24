package com.example.securityhardening.presentation

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.data.TabItem
import com.example.securityhardening.data.SecurityHardeningRepository
import com.example.securityhardening.domain.CertBypassAuditEntry
import com.example.securityhardening.domain.DownloadOriginAudit
import com.example.securityhardening.domain.ProcessIntegrityLevel
import com.example.securityhardening.domain.ProcessWatchdogStatus
import com.example.securityhardening.domain.SandboxSecurityEvent
import com.example.securityhardening.domain.SecurityHardeningEngine
import com.example.securityhardening.domain.SecurityHardeningSettings
import com.example.securityhardening.domain.SecurityHardeningUiState
import com.example.securityhardening.domain.SecurityProfilePreset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class SecurityHardeningViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = SecurityHardeningRepository(application)
    private val initialLoaded = repo.loadSettingsWithIntegrityCheck()

    private val _state = MutableStateFlow(
        SecurityHardeningUiState(
            settings = initialLoaded.settings,
            deviceArchSummary = SecurityHardeningEngine.detectDeviceArchSummary(),
            downloadAudits = repo.loadDownloadAudits(),
            certBypassLogs = repo.loadCertBypasses(pruneExpired = initialLoaded.settings.tempCertBypass24hExpiry),
            securityEvents = repo.loadSecurityEvents(),
            policyDiffs = SecurityHardeningEngine.computePolicyDiff(initialLoaded.settings),
            settingsTamperDetected = initialLoaded.tamperDetected
        )
    )
    val state: StateFlow<SecurityHardeningUiState> = _state.asStateFlow()

    fun showBanner(msg: String?) {
        _state.update { it.copy(statusBanner = msg) }
    }

    fun updateSettings(transform: (SecurityHardeningSettings) -> SecurityHardeningSettings) {
        if (_state.value.settings.readOnlyPolicyLock) {
            val candidate = transform(_state.value.settings)
            if (candidate.readOnlyPolicyLock) {
                showBanner("Kebijakan keamanan terkunci Read-Only; buka kunci terlebih dahulu untuk mengubah aturan")
                return
            }
        }
        val next = transform(_state.value.settings)
        repo.saveSettings(next)
        _state.update {
            it.copy(
                settings = next,
                policyDiffs = SecurityHardeningEngine.computePolicyDiff(next),
                settingsTamperDetected = false
            )
        }
    }

    fun applyPreset(preset: SecurityProfilePreset) {
        val next = SecurityHardeningEngine.applyPreset(preset, _state.value.settings)
        repo.saveSettings(next)
        _state.update {
            it.copy(
                settings = next,
                policyDiffs = SecurityHardeningEngine.computePolicyDiff(next)
            )
        }
        showBanner("Profil '${preset.label}' diterapkan")
    }

    fun refreshProcessMonitor(tabs: List<TabItem>, liveTabIds: Set<String>) {
        val list = mutableListOf(
            ProcessWatchdogStatus(
                tabId = "ui_broker",
                title = "Antarmuka Utama Browser",
                processType = "Browser UI",
                integrityLevel = ProcessIntegrityLevel.BROKER,
                estimatedRamMb = 42
            ),
            ProcessWatchdogStatus(
                tabId = "net_sandbox",
                title = "Layanan Jaringan & TLS",
                processType = "Network Sandbox",
                integrityLevel = ProcessIntegrityLevel.ISOLATED_RENDERER,
                estimatedRamMb = 18
            )
        )
        tabs.filter { it.id in liveTabIds }.forEach { tab ->
            list.add(
                ProcessWatchdogStatus(
                    tabId = tab.id,
                    title = tab.displayTitle,
                    processType = "WebView Renderer",
                    integrityLevel = if (tab.isIncognito) ProcessIntegrityLevel.UNTRUSTED else ProcessIntegrityLevel.LOW,
                    estimatedRamMb = 28 + (tab.url.length.coerceAtMost(40))
                )
            )
        }
        _state.update { it.copy(processStatuses = list) }
    }

    fun recordSecurityEvent(category: String, host: String, detail: String, severity: String = "Tinggi") {
        val s = _state.value.settings
        val safeDetail = if (s.telemetryLogRedaction) SecurityHardeningEngine.redactSensitiveMemoryLog(detail) else detail
        val event = SandboxSecurityEvent(
            category = category,
            host = host.ifBlank { "sistem" },
            detail = safeDetail,
            severity = severity
        )
        val next = (listOf(event) + _state.value.securityEvents).take(50)
        repo.saveSecurityEvents(next)
        _state.update { it.copy(securityEvents = next) }
    }

    fun recordDownloadAudit(filename: String, originUrl: String, referrerUrl: String): SecurityHardeningEngine.SanitizedDownloadResult {
        val res = SecurityHardeningEngine.sanitizeAndAuditFilename(filename)
        if (_state.value.settings.downloadOriginTagging) {
            val audit = DownloadOriginAudit(
                filename = res.cleanFilename,
                originUrl = originUrl,
                referrerUrl = referrerUrl,
                hadDoubleExtension = res.hadDoubleExtension,
                hadRtloStripped = res.hadRtlo
            )
            val next = (listOf(audit) + _state.value.downloadAudits).take(40)
            repo.saveDownloadAudits(next)
            _state.update { it.copy(downloadAudits = next) }
        }
        if (res.hadRtlo && _state.value.settings.rtloFilenameFilter) {
            recordSecurityEvent("RTLO Nama File", originUrl, "Karakter Unicode RTLO berbahaya dibersihkan dari '${res.cleanFilename}'")
        }
        if (res.hadDoubleExtension && _state.value.settings.doubleExtensionWarning) {
            recordSecurityEvent("Ekstensi Ganda", originUrl, "File berpotensi menipu terdeteksi: '${res.cleanFilename}'")
        }
        return res
    }

    fun logCertBypassOverride(host: String, reason: String) {
        if (host.isBlank()) return
        val entry = CertBypassAuditEntry(host = host, reason = reason)
        val next = (listOf(entry) + _state.value.certBypassLogs).take(30)
        repo.saveCertBypasses(next)
        _state.update { it.copy(certBypassLogs = next) }
        recordSecurityEvent("Pengecualian SSL", host, "Izin sementara 24 jam diberikan: $reason", "Sedang")
    }

    fun clearExpiredOrAllCertBypasses() {
        repo.saveCertBypasses(emptyList())
        _state.update { it.copy(certBypassLogs = emptyList()) }
        showBanner("Daftar pengecualian SSL sementara dihapus")
    }

    fun importDnsSinkholeRules(rawHosts: String) {
        val parsed = SecurityHardeningEngine.parseHostsFileRules(rawHosts)
        if (parsed.isEmpty()) {
            showBanner("Tidak ditemukan entri domain hosts yang valid")
            return
        }
        updateSettings { s ->
            s.copy(dnsSinkholeHosts = (s.dnsSinkholeHosts + parsed).distinct())
        }
        showBanner("${parsed.size} domain ditambahkan ke DNS Sinkhole lokal")
    }

    fun inspectUrlWarnings(url: String): String? {
        val s = _state.value.settings
        val warnings = mutableListOf<String>()
        if (s.idnHomographVisualWarn || s.brandImpersonationCheck || s.suspiciousTldWarning) {
            warnings.addAll(SecurityHardeningEngine.inspectUrlPhishingAndIdn(url))
        }
        if (s.urlShortenerExpander) {
            SecurityHardeningEngine.expandShortenerHint(url)?.let { hint ->
                _state.update { it.copy(lastExpandedShortUrl = hint) }
                warnings.add(hint)
            }
        }
        return warnings.firstOrNull()
    }

    fun updateSriStatus(failed: Boolean) {
        _state.update { it.copy(sriFailureActiveOnPage = failed) }
        if (failed) {
            recordSecurityEvent("Subresource Integrity", "Halaman Aktif", "Skrip eksternal gagal lolos verifikasi hash SRI")
        }
    }

    fun recordGpuCrashSimulationReset() {
        val count = _state.value.gpuCrashCount + 1
        val fallback = _state.value.settings.gpuCrashAutoSoftwareFallback && count >= 2
        _state.update { it.copy(gpuCrashCount = count, gpuSoftwareFallbackActive = fallback) }
        if (fallback) {
            showBanner("Batas crash GPU tercapai — dialihkan ke mode rendering CPU yang aman")
        }
    }

    fun runAutomatedSelfTest(httpsOnly: Boolean, dohEnabled: Boolean) {
        val res = SecurityHardeningEngine.runSecuritySelfTest(_state.value.settings, httpsOnly, dohEnabled)
        _state.update { it.copy(selfTests = res) }
        val passed = res.count { it.passed }
        showBanner("Diagnostik keamanan selesai: $passed/${res.size} pengujian lolos")
    }

    fun toggleStringList(
        current: List<String>,
        value: String,
        add: Boolean,
        updater: (SecurityHardeningSettings, List<String>) -> SecurityHardeningSettings
    ) {
        val clean = value.trim().lowercase()
        if (clean.isBlank()) return
        val next = if (add) (current + clean).distinct() else current.filterNot { it.equals(clean, true) }
        updateSettings { updater(it, next) }
    }

    fun restoreFactorySettings() {
        val clean = SecurityHardeningSettings()
        repo.saveSettings(clean)
        _state.update {
            it.copy(
                settings = clean,
                policyDiffs = emptyList(),
                settingsTamperDetected = false
            )
        }
        showBanner("Kebijakan keamanan dikembalikan ke standar pabrik")
    }
}
