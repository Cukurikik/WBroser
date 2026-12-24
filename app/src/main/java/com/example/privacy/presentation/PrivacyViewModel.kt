package com.example.privacy.presentation

import android.app.Application
import android.webkit.CookieManager
import android.webkit.WebStorage
import androidx.lifecycle.AndroidViewModel
import com.example.privacy.data.PrivacyRepository
import com.example.privacy.domain.AdBlockEngine
import com.example.privacy.domain.BlockCategory
import com.example.privacy.domain.BlockDecision
import com.example.privacy.domain.CertificateInfo
import com.example.privacy.domain.CreditCardEntry
import com.example.privacy.domain.DownloadSafetyResult
import com.example.privacy.domain.NetworkRequestLog
import com.example.privacy.domain.PasswordEntry
import com.example.privacy.domain.PermissionAuditEntry
import com.example.privacy.domain.PrivacySettings
import com.example.privacy.domain.SecurityReport
import com.example.privacy.domain.ShieldStats
import com.example.privacy.domain.SiteSecurityRule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

data class PrivacyUiState(
    val settings: PrivacySettings = PrivacySettings(),
    val stats: ShieldStats = ShieldStats(),
    val requestLogs: List<NetworkRequestLog> = emptyList(),
    val passwords: List<PasswordEntry> = emptyList(),
    val cards: List<CreditCardEntry> = emptyList(),
    val siteRules: Map<String, SiteSecurityRule> = emptyMap(),
    val auditLog: List<PermissionAuditEntry> = emptyList(),
    val isProfileLocked: Boolean = false,
    val isVaultUnlocked: Boolean = true,
    val activeCertificate: CertificateInfo? = null,
    val downloadWarning: DownloadSafetyResult? = null,
    val lastGeneratedAlias: String? = null,
    val securityReport: SecurityReport = SecurityReport(100, "A+", 14, 14, emptyList()),
    val showAntiKeylogger: Boolean = false,
    val antiKeyloggerBuffer: String = "",
    val privacyNotice: String? = null
)

class PrivacyViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = PrivacyRepository(application)
    private val _state = MutableStateFlow(PrivacyUiState())
    val state: StateFlow<PrivacyUiState> = _state.asStateFlow()

    init {
        val settings = repo.loadSettings()
        val stats = repo.loadStats()
        val auditedPasswords = AdBlockEngine.auditPasswords(repo.loadPasswords())
        val cards = repo.loadCards()
        val siteRules = repo.loadSiteRules()
        val audit = repo.loadAuditLog()
        val report = AdBlockEngine.computeSecurityReport(settings, auditedPasswords)

        _state.value = PrivacyUiState(
            settings = settings,
            stats = stats,
            passwords = auditedPasswords,
            cards = cards,
            siteRules = siteRules,
            auditLog = audit,
            isProfileLocked = !settings.profilePinHash.isNullOrBlank(),
            isVaultUnlocked = settings.masterPasswordHash.isNullOrBlank(),
            securityReport = report
        )
    }

    fun updateSettings(transform: (PrivacySettings) -> PrivacySettings) {
        _state.update { cur ->
            val next = transform(cur.settings)
            repo.saveSettings(next)
            cur.copy(
                settings = next,
                securityReport = AdBlockEngine.computeSecurityReport(next, cur.passwords)
            )
        }
    }

    fun evaluateRequest(tabId: String, requestUrl: String, pageUrl: String): BlockDecision {
        val cur = _state.value
        val pageHost = runCatching { android.net.Uri.parse(pageUrl).host.orEmpty().lowercase() }.getOrDefault("")
        val fw = cur.siteRules[pageHost]?.firewallBlockedDomains.orEmpty()
        val decision = AdBlockEngine.evaluateRequest(
            requestUrl = requestUrl,
            pageUrl = pageUrl,
            settings = cur.settings,
            firewallBlocked = fw,
            customPatterns = cur.settings.customFilterLists
        )
        val reqHost = runCatching { android.net.Uri.parse(requestUrl).host.orEmpty().lowercase() }.getOrDefault("")
        if (reqHost.isNotBlank()) {
            val logEntry = NetworkRequestLog(
                tabId = tabId,
                url = requestUrl,
                host = reqHost,
                blocked = decision.blocked,
                reason = decision.reason
            )
            _state.update { s ->
                val updatedStats = if (decision.blocked) {
                    val siteCount = (s.stats.perSiteBlocked[pageHost] ?: 0) + 1
                    val nextMap = if (pageHost.isNotBlank()) s.stats.perSiteBlocked + (pageHost to siteCount) else s.stats.perSiteBlocked
                    s.stats.copy(
                        adsBlocked = s.stats.adsBlocked + if (decision.category == BlockCategory.AD) 1 else 0,
                        trackersBlocked = s.stats.trackersBlocked + if (decision.category == BlockCategory.TRACKER) 1 else 0,
                        cryptoBlocked = s.stats.cryptoBlocked + if (decision.category == BlockCategory.CRYPTO) 1 else 0,
                        socialBlocked = s.stats.socialBlocked + if (decision.category == BlockCategory.SOCIAL) 1 else 0,
                        phishingBlocked = s.stats.phishingBlocked + if (decision.category == BlockCategory.PHISHING) 1 else 0,
                        perSiteBlocked = nextMap
                    ).also { repo.saveStats(it) }
                } else s.stats

                s.copy(
                    stats = updatedStats,
                    requestLogs = (listOf(logEntry) + s.requestLogs).take(120)
                )
            }
        }
        return decision
    }

    fun recordHttpsUpgrade() {
        _state.update {
            val next = it.stats.copy(httpsUpgrades = it.stats.httpsUpgrades + 1)
            repo.saveStats(next)
            it.copy(stats = next)
        }
    }

    fun toggleSiteJs(host: String) {
        if (host.isBlank()) return
        val cur = _state.value.siteRules[host] ?: SiteSecurityRule(host = host)
        val next = cur.copy(jsEnabled = !cur.jsEnabled, lastUsedAt = System.currentTimeMillis())
        saveSiteRule(next)
        logPermission(host, "JavaScript", if (next.jsEnabled) "Diizinkan" else "Diblokir")
    }

    fun toggleFirewallDomain(pageHost: String, targetDomain: String) {
        if (pageHost.isBlank() || targetDomain.isBlank()) return
        val cleanTarget = targetDomain.trim().lowercase()
        val cur = _state.value.siteRules[pageHost] ?: SiteSecurityRule(host = pageHost)
        val nextSet = if (cleanTarget in cur.firewallBlockedDomains) {
            cur.firewallBlockedDomains - cleanTarget
        } else {
            cur.firewallBlockedDomains + cleanTarget
        }
        saveSiteRule(cur.copy(firewallBlockedDomains = nextSet, lastUsedAt = System.currentTimeMillis()))
        showNotice(if (cleanTarget in nextSet) "Firewall memblokir $cleanTarget" else "Firewall membuka $cleanTarget")
    }

    fun toggleCookieWhitelist(host: String) {
        val clean = host.trim().lowercase()
        if (clean.isBlank()) return
        updateSettings { s ->
            val next = if (clean in s.cookieWhitelist) s.cookieWhitelist - clean else s.cookieWhitelist + clean
            s.copy(cookieWhitelist = next)
        }
    }

    fun addCustomFilterRule(rule: String) {
        val r = rule.trim()
        if (r.isBlank()) return
        updateSettings { s -> s.copy(customFilterLists = (s.customFilterLists + r).distinct()) }
        showNotice("Aturan filter ditambahkan")
    }

    fun removeCustomFilterRule(rule: String) {
        updateSettings { s -> s.copy(customFilterLists = s.customFilterLists - rule) }
    }

    fun logPermission(host: String, type: String, decision: String) {
        val entry = PermissionAuditEntry(host = host, permissionType = type, decision = decision)
        _state.update { s ->
            val next = (listOf(entry) + s.auditLog).take(80)
            repo.saveAuditLog(next)
            s.copy(auditLog = next)
        }
    }

    fun revokeUnusedPermissions() {
        val cutoff = System.currentTimeMillis() - 7L * 86_400_000L
        val updated = _state.value.siteRules.mapValues { (_, rule) ->
            if (rule.lastUsedAt < cutoff) {
                rule.copy(micAllowed = false, cameraAllowed = false, locationAllowed = false)
            } else rule
        }
        repo.saveSiteRules(updated)
        _state.update { it.copy(siteRules = updated) }
        showNotice("Izin situs yang lama tidak digunakan telah dicabut")
    }

    fun resetSitePermissions(host: String) {
        val clean = host.trim().lowercase()
        if (clean.isBlank()) return
        val cur = _state.value.siteRules[clean] ?: SiteSecurityRule(host = clean)
        saveSiteRule(cur.copy(micAllowed = false, cameraAllowed = false, locationAllowed = false, cookiesAllowed = false, lastUsedAt = System.currentTimeMillis()))
        logPermission(clean, "Semua Izin", "Reset ke Tanya Setiap Kali")
        showNotice("Seluruh izin untuk '$clean' dikembalikan ke Tanya Setiap Kali")
    }

    private fun saveSiteRule(rule: SiteSecurityRule) {
        _state.update { s ->
            val next = s.siteRules + (rule.host to rule)
            repo.saveSiteRules(next)
            s.copy(siteRules = next)
        }
    }

    // ---- Vault: Passwords & Cards (AES-256-GCM Encrypted) ----

    fun addPassword(site: String, username: String, passwordPlain: String) {
        val entry = PasswordEntry(site = site.trim(), username = username.trim(), passwordPlain = passwordPlain)
        val audited = AdBlockEngine.auditPasswords(listOf(entry) + _state.value.passwords)
        repo.savePasswords(audited)
        _state.update {
            it.copy(
                passwords = audited,
                securityReport = AdBlockEngine.computeSecurityReport(it.settings, audited)
            )
        }
        showNotice("Kata sandi dienkripsi AES-256-GCM & disimpan")
    }

    fun deletePassword(id: String) {
        val audited = AdBlockEngine.auditPasswords(_state.value.passwords.filterNot { it.id == id })
        repo.savePasswords(audited)
        _state.update {
            it.copy(
                passwords = audited,
                securityReport = AdBlockEngine.computeSecurityReport(it.settings, audited)
            )
        }
    }

    fun addCard(label: String, holder: String, number: String, expiry: String) {
        val digits = number.filter { it.isDigit() }
        if (digits.length < 4) return
        val entry = CreditCardEntry(
            id = UUID.randomUUID().toString(),
            label = label.ifBlank { "Kartu" },
            holderName = holder.trim(),
            last4 = digits.takeLast(4),
            expiry = expiry.trim(),
            numberPlain = digits
        )
        val next = listOf(entry) + _state.value.cards
        repo.saveCards(next)
        _state.update { it.copy(cards = next) }
        showNotice("Kartu disimpan terenkripsi lokal")
    }

    fun deleteCard(id: String) {
        val next = _state.value.cards.filterNot { it.id == id }
        repo.saveCards(next)
        _state.update { it.copy(cards = next) }
    }

    fun setMasterPassword(password: String) {
        val hash = if (password.isBlank()) null else AdBlockEngine.hashSecret(password)
        updateSettings { it.copy(masterPasswordHash = hash) }
        _state.update { it.copy(isVaultUnlocked = true) }
        showNotice(if (hash != null) "Master Password aktif" else "Master Password dimatikan")
    }

    fun unlockVault(password: String): Boolean {
        val expected = _state.value.settings.masterPasswordHash ?: return true
        val ok = AdBlockEngine.hashSecret(password) == expected
        if (ok) _state.update { it.copy(isVaultUnlocked = true) }
        return ok
    }

    fun lockVault() {
        if (!_state.value.settings.masterPasswordHash.isNullOrBlank()) {
            _state.update { it.copy(isVaultUnlocked = false) }
        }
    }

    // ---- Profile PIN Lock ----

    fun setProfilePin(pin: String) {
        val hash = if (pin.isBlank()) null else AdBlockEngine.hashSecret(pin)
        updateSettings { it.copy(profilePinHash = hash) }
        showNotice(if (hash != null) "Kunci Profil PIN aktif" else "Kunci Profil dinonaktifkan")
    }

    fun unlockProfile(pin: String): Boolean {
        val expected = _state.value.settings.profilePinHash ?: return true
        val ok = AdBlockEngine.hashSecret(pin) == expected
        if (ok) _state.update { it.copy(isProfileLocked = false) }
        return ok
    }

    // ---- Email Alias, Anti-Keylogger, Certificate, Download, Data Eraser ----

    fun generateEmailAlias(domainHint: String) {
        val alias = AdBlockEngine.generateEmailAlias(domainHint)
        _state.update { it.copy(lastGeneratedAlias = alias) }
    }

    fun showAntiKeyloggerKeyboard(show: Boolean) {
        _state.update { it.copy(showAntiKeylogger = show, antiKeyloggerBuffer = if (!show) "" else it.antiKeyloggerBuffer) }
    }

    fun updateAntiKeyloggerBuffer(value: String) {
        _state.update { it.copy(antiKeyloggerBuffer = value) }
    }

    fun setCertificateInfo(info: CertificateInfo?) {
        _state.update { it.copy(activeCertificate = info) }
    }

    fun inspectDownload(filename: String) {
        val res = AdBlockEngine.inspectDownload(filename)
        _state.update { it.copy(downloadWarning = res) }
    }

    fun dismissDownloadWarning() {
        _state.update { it.copy(downloadWarning = null) }
    }

    fun clearAllCookiesAndStorage() {
        runCatching {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
            WebStorage.getInstance().deleteAllData()
        }
        showNotice("Cookie & penyimpanan situs telah dibersihkan")
    }

    fun clearDomainData(host: String) {
        if (host.isBlank()) return
        runCatching {
            WebStorage.getInstance().deleteOrigin("https://$host")
            WebStorage.getInstance().deleteOrigin("http://$host")
            CookieManager.getInstance().setCookie("https://$host", "wbroser_clear=; Max-Age=0")
            CookieManager.getInstance().flush()
        }
        showNotice("Data lokal untuk $host dihapus")
    }

    fun exportConfigJson(): String = repo.exportConfigJson()

    fun showNotice(msg: String) {
        _state.update { it.copy(privacyNotice = msg) }
    }

    fun consumeNotice() {
        _state.update { it.copy(privacyNotice = null) }
    }
}
