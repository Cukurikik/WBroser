package com.example.enterprise.presentation

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.enterprise.data.EnterpriseRepository
import com.example.enterprise.domain.ClientCertRule
import com.example.enterprise.domain.EnterpriseEngine
import com.example.enterprise.domain.EnterprisePolicyConfig
import com.example.enterprise.domain.EnterpriseUiState
import com.example.enterprise.domain.ManagedBookmarkItem
import com.example.enterprise.domain.PolicyAuditEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

class EnterpriseViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = EnterpriseRepository(application.applicationContext)

    private val _state = MutableStateFlow(
        EnterpriseUiState(
            config = repo.loadConfig(),
            managedBookmarks = repo.loadManagedBookmarks(),
            clientCertRules = repo.loadClientCertRules(),
            auditLogs = repo.loadAuditLogs(),
            lastSyncedAtMs = System.currentTimeMillis()
        )
    )
    val state: StateFlow<EnterpriseUiState> = _state.asStateFlow()

    fun updateConfig(transform: (EnterprisePolicyConfig) -> EnterprisePolicyConfig) {
        _state.update { cur ->
            val updated = transform(cur.config).copy(
                defaultZoomPercent = transform(cur.config).defaultZoomPercent.coerceIn(50, 250),
                networkDiskQuotaMb = transform(cur.config).networkDiskQuotaMb.coerceAtLeast(64),
                updateBandwidthCapKbps = transform(cur.config).updateBandwidthCapKbps.coerceAtLeast(64)
            )
            repo.saveConfig(updated)
            cur.copy(config = updated)
        }
    }

    fun reloadPolicies() {
        val loaded = repo.loadConfig()
        val now = System.currentTimeMillis()
        logAudit("POLICY", "RELOAD", loaded.organizationName, "Sukses")
        _state.update {
            it.copy(
                config = loaded,
                managedBookmarks = repo.loadManagedBookmarks(),
                clientCertRules = repo.loadClientCertRules(),
                lastSyncedAtMs = now,
                statusBanner = "Kebijakan perusahaan dimuat ulang."
            )
        }
    }

    fun addManagedBookmark(title: String, url: String) {
        val cleanUrl = url.trim().let {
            if (it.startsWith("http://", true) || it.startsWith("https://", true)) it else "https://$it"
        }
        if (title.isBlank() || cleanUrl.isBlank()) return
        val item = ManagedBookmarkItem(id = UUID.randomUUID().toString(), title = title.trim(), url = cleanUrl)
        _state.update { cur ->
            val next = cur.managedBookmarks + item
            repo.saveManagedBookmarks(next)
            cur.copy(managedBookmarks = next, statusBanner = "Bookmark terkelola ditambahkan.")
        }
    }

    fun removeManagedBookmark(id: String) {
        _state.update { cur ->
            val next = cur.managedBookmarks.filterNot { it.id == id }
            repo.saveManagedBookmarks(next)
            cur.copy(managedBookmarks = next)
        }
    }

    fun addClientCertRule(domainPattern: String, issuerCn: String) {
        if (domainPattern.isBlank() || issuerCn.isBlank()) return
        val rule = ClientCertRule(UUID.randomUUID().toString(), domainPattern.trim(), issuerCn.trim())
        _state.update { cur ->
            val next = cur.clientCertRules + rule
            repo.saveClientCertRules(next)
            cur.copy(clientCertRules = next, statusBanner = "Aturan sertifikat klien disimpan.")
        }
    }

    fun removeClientCertRule(id: String) {
        _state.update { cur ->
            val next = cur.clientCertRules.filterNot { it.id == id }
            repo.saveClientCertRules(next)
            cur.copy(clientCertRules = next)
        }
    }

    fun logAudit(category: String, action: String, target: String, outcome: String) {
        val entry = PolicyAuditEntry(
            category = category,
            action = action,
            target = target,
            outcome = outcome
        )
        _state.update { cur ->
            val next = (listOf(entry) + cur.auditLogs).take(200)
            repo.saveAuditLogs(next)
            cur.copy(auditLogs = next)
        }
    }

    fun clearAuditLogs() {
        repo.saveAuditLogs(emptyList())
        _state.update { it.copy(auditLogs = emptyList(), statusBanner = "Log audit lokal dibersihkan.") }
    }

    fun setSessionLocked(locked: Boolean) {
        if (locked) logAudit("SESSION", "IDLE_LOCK", "Layar", "Terkunci")
        _state.update { it.copy(isSessionLocked = locked) }
    }

    fun validatePolicyJson(rawJson: String) {
        val (issues, summary) = EnterpriseEngine.validatePolicyJson(rawJson)
        _state.update {
            it.copy(
                validatorIssues = issues,
                validatorSummary = summary,
                statusBanner = summary
            )
        }
    }

    fun testUrlPolicy(url: String): String {
        val res = EnterpriseEngine.evaluateUrlAccess(url, _state.value.config)
        logAudit("URL", if (res.allowed) "ALLOW" else "BLOCK", url, if (res.allowed) "Diizinkan" else "Diblokir")
        return if (res.allowed) "Diizinkan: $url" else "Diblokir: ${res.reason}"
    }

    fun scanDlpSample(sample: String): String {
        val res = EnterpriseEngine.evaluateDlpContent(sample, _state.value.config)
        if (res.blocked) {
            logAudit("DLP", "BLOCK_MATCH", "${res.matchedRules.size} pola", "Terdeteksi Data Sensitif")
            return "Terdeteksi ${res.matchedRules.size} pola data sensitif."
        }
        return "Aman: tidak ditemukan pola data rahasia."
    }

    fun exportAdmx(): String = EnterpriseEngine.generateAdmxTemplate(_state.value.config)
    fun exportAdml(): String = EnterpriseEngine.generateAdmlTemplate(_state.value.config)
    fun exportMacPlist(): String = EnterpriseEngine.generateMacOsPlist(_state.value.config)
    fun exportLinuxJson(): String = EnterpriseEngine.generateLinuxManagedJson(_state.value.config)
    fun exportDualBrowserXml(): String = EnterpriseEngine.generateDualBrowserXml(_state.value.config)
    fun exportAuditJson(): String = EnterpriseEngine.exportAuditLogsJson(_state.value.auditLogs)
    fun exportComplianceReport(): String = EnterpriseEngine.exportComplianceReport(_state.value.config, _state.value.auditLogs)

    fun showBanner(message: String?) {
        _state.update { it.copy(statusBanner = message) }
    }
}
