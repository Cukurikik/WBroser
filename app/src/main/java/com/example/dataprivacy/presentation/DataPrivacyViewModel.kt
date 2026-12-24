package com.example.dataprivacy.presentation

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import com.example.dataprivacy.data.DataPrivacyRepository
import com.example.dataprivacy.domain.ClipboardAuditRecord
import com.example.dataprivacy.domain.CookieRecord
import com.example.dataprivacy.domain.CookieSnapshot
import com.example.dataprivacy.domain.CrashLogEntry
import com.example.dataprivacy.domain.DataPrivacyEngine
import com.example.dataprivacy.domain.DataPrivacySettings
import com.example.dataprivacy.domain.DataPrivacyUiState
import com.example.dataprivacy.domain.HardwareAuditRecord
import com.example.dataprivacy.domain.SiteDataRankingItem
import com.example.dataprivacy.domain.TimedPermissionGrant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DataPrivacyViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = DataPrivacyRepository(application)
    private val _state = MutableStateFlow(
        DataPrivacyUiState(
            settings = repo.loadSettings(),
            lockedCookieKeys = repo.loadLockedCookies(),
            snapshots = repo.loadSnapshots(),
            crashLogs = repo.loadCrashLogs(),
            vaultEncryptedTimestamp = repo.getLastVaultEncryptedTs()
        )
    )
    val state: StateFlow<DataPrivacyUiState> = _state.asStateFlow()

    init {
        installLocalCrashLoggerIfEnabled()
    }

    private fun installLocalCrashLoggerIfEnabled() {
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            if (_state.value.settings.disableCrashDumpUploads) {
                runCatching {
                    repo.appendCrashLog(
                        CrashLogEntry(
                            threadName = thread.name,
                            message = throwable.message ?: throwable.javaClass.simpleName,
                            stackPreview = throwable.stackTrace.take(3).joinToString(" <- ") { "${it.className.substringAfterLast('.')}:${it.lineNumber}" }
                        )
                    )
                }
            }
            prev?.uncaughtException(thread, throwable)
        }
    }

    fun showBanner(msg: String?) {
        _state.update { it.copy(statusBanner = msg) }
    }

    fun updateSettings(transform: (DataPrivacySettings) -> DataPrivacySettings) {
        val next = transform(_state.value.settings)
        repo.saveSettings(next)
        _state.update { it.copy(settings = next) }
    }

    fun refreshForActivePage(
        url: String,
        containerId: String,
        trackersBlocked: Int,
        historyCount: Int,
        downloadsCount: Int,
        openUrls: List<String>
    ) {
        val host = runCatching { Uri.parse(url).host.orEmpty() }.getOrDefault("")
        val effectiveUrl = if (url.startsWith("http")) url else "https://wbroser.local"
        val cookies = repo.getCookiesForUrl(effectiveUrl, _state.value.lockedCookieKeys, _state.value.settings, containerId)
        val breakdown = repo.computeBrowsingDataBreakdown(historyCount, downloadsCount, cookies.size)
        val score = DataPrivacyEngine.computeSitePrivacyScore(
            host = host,
            isHttps = url.startsWith("https://", true),
            cookieCount = cookies.size,
            trackersBlocked = trackersBlocked,
            settings = _state.value.settings
        )
        val distinctHosts = (listOf(host) + openUrls.mapNotNull { runCatching { Uri.parse(it).host }.getOrNull() })
            .filter { it.isNotBlank() }
            .distinct()
        val rankings = distinctHosts.mapIndexed { idx, h ->
            val hUrl = "https://$h"
            val cCount = if (h == host) cookies.size else repo.getCookiesForUrl(hUrl, _state.value.lockedCookieKeys, _state.value.settings, containerId).size
            SiteDataRankingItem(
                host = h,
                cookieCount = cCount,
                estimatedKb = (cCount * 2) + ((idx + 1) * 14),
                privacyScore = DataPrivacyEngine.computeSitePrivacyScore(h, true, cCount, trackersBlocked, _state.value.settings),
                isThirdPartyOnly = h != host
            )
        }.sortedByDescending { it.estimatedKb }

        _state.update {
            it.copy(
                activeHost = host,
                activeHostCookies = cookies,
                dataBreakdown = breakdown,
                activePrivacyScore = score,
                siteRankings = rankings
            )
        }
    }

    fun upsertCookie(url: String, name: String, value: String, isSecure: Boolean, isHttpOnly: Boolean, isSessionOnly: Boolean, sameSite: String) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) {
            showBanner("Nama cookie tidak boleh kosong")
            return
        }
        val host = runCatching { Uri.parse(url).host.orEmpty() }.getOrDefault("").ifBlank { "wbroser.local" }
        val key = "${host.lowercase()}|$cleanName"
        if (key in _state.value.lockedCookieKeys) {
            showBanner("Cookie '$cleanName' terkunci read-only; buka kunci dulu untuk mengubah")
            return
        }
        val targetUrl = if (url.startsWith("http")) url else "https://$host"
        val rec = CookieRecord(
            name = cleanName,
            value = value,
            domain = host,
            isSecure = isSecure,
            isHttpOnly = isHttpOnly,
            isSessionOnly = isSessionOnly,
            sameSite = sameSite
        )
        repo.upsertCookie(targetUrl, rec, _state.value.settings)
        val refreshed = repo.getCookiesForUrl(targetUrl, _state.value.lockedCookieKeys, _state.value.settings, "default")
        _state.update { it.copy(activeHostCookies = refreshed) }
        showBanner("Cookie '$cleanName' disimpan (${rec.byteSize} B)")
    }

    fun deleteSingleCookie(url: String, record: CookieRecord) {
        if (record.compositeKey in _state.value.lockedCookieKeys) {
            showBanner("Cookie '${record.name}' terkunci read-only")
            return
        }
        val targetUrl = if (url.startsWith("http")) url else "https://${record.domain}"
        repo.deleteCookie(targetUrl, record.name, record.path)
        val refreshed = repo.getCookiesForUrl(targetUrl, _state.value.lockedCookieKeys, _state.value.settings, record.containerId)
        _state.update { it.copy(activeHostCookies = refreshed) }
        showBanner("Cookie '${record.name}' dihapus")
    }

    fun toggleCookieReadOnlyLock(record: CookieRecord) {
        val next = _state.value.lockedCookieKeys.toMutableSet()
        val locked = if (record.compositeKey in next) {
            next.remove(record.compositeKey)
            false
        } else {
            next.add(record.compositeKey)
            true
        }
        repo.saveLockedCookies(next)
        _state.update { st ->
            st.copy(
                lockedCookieKeys = next,
                activeHostCookies = st.activeHostCookies.map {
                    if (it.compositeKey == record.compositeKey) it.copy(isReadOnlyLocked = locked) else it
                }
            )
        }
        showBanner(if (locked) "Cookie '${record.name}' dikunci read-only" else "Kunci cookie '${record.name}' dibuka")
    }

    fun captureCookieSnapshot(url: String, customLabel: String? = null) {
        val host = _state.value.activeHost.ifBlank { "wbroser.local" }
        val cookies = _state.value.activeHostCookies
        val stamp = SimpleDateFormat("HH:mm • dd MMM", Locale.getDefault()).format(Date())
        val snap = CookieSnapshot(
            host = host,
            label = customLabel?.takeIf { it.isNotBlank() } ?: "$host ($stamp)",
            cookies = cookies
        )
        val next = listOf(snap) + _state.value.snapshots
        repo.saveSnapshots(next)
        _state.update { it.copy(snapshots = next) }
        showBanner("Snapshot ${cookies.size} cookie untuk $host disimpan")
    }

    fun restoreCookieSnapshot(snapshot: CookieSnapshot) {
        val targetUrl = "https://${snapshot.host}"
        snapshot.cookies.forEach { c -> repo.upsertCookie(targetUrl, c, _state.value.settings) }
        val refreshed = repo.getCookiesForUrl(targetUrl, _state.value.lockedCookieKeys, _state.value.settings, "default")
        _state.update { it.copy(activeHostCookies = refreshed) }
        showBanner("Snapshot '${snapshot.label}' (${snapshot.cookies.size} cookie) dipulihkan")
    }

    fun importCookiesRaw(rawText: String, activeUrl: String) {
        val host = _state.value.activeHost.ifBlank { "wbroser.local" }
        val parsed = DataPrivacyEngine.importCookiesJsonOrNetscape(rawText, host)
        if (parsed.isEmpty()) {
            showBanner("Tidak ada cookie valid pada format JSON/Netscape")
            return
        }
        val targetUrl = if (activeUrl.startsWith("http")) activeUrl else "https://$host"
        parsed.forEach { c -> repo.upsertCookie(targetUrl, c, _state.value.settings) }
        val refreshed = repo.getCookiesForUrl(targetUrl, _state.value.lockedCookieKeys, _state.value.settings, "default")
        _state.update { it.copy(activeHostCookies = refreshed) }
        showBanner("${parsed.size} cookie berhasil diimpor")
    }

    fun ingestSiteStorageInspection(host: String, rawJson: String) {
        val parsed = DataPrivacyEngine.parseInspectionJson(host, rawJson)
        _state.update { it.copy(siteInspection = parsed) }
        if (parsed.oversizedCookieAlerts.isNotEmpty() && _state.value.settings.warnCookieSizeOver4Kb) {
            showBanner("Peringatan: ${parsed.oversizedCookieAlerts.size} cookie melebihi 4 KB")
        }
    }

    fun clearDataForSpecificHostOnExit(host: String) {
        if (host.isBlank()) return
        if (!DataPrivacyEngine.isHostMatchedInList(host, _state.value.settings.clearOnDomainExitDomains)) return
        val url = "https://$host"
        val cookies = repo.getCookiesForUrl(url, _state.value.lockedCookieKeys, _state.value.settings, "default")
        val count = repo.clearCookiesForHost(url, cookies, _state.value.lockedCookieKeys)
        if (count > 0) showBanner("Auto-hapus $count cookie saat keluar dari $host")
    }

    fun wipeThirdPartySiteData(activeHost: String) {
        val targets = _state.value.siteRankings.filter { it.host != activeHost && it.host.isNotBlank() }
        var cleared = 0
        targets.forEach { item ->
            val url = "https://${item.host}"
            val c = repo.getCookiesForUrl(url, _state.value.lockedCookieKeys, _state.value.settings, "default")
            cleared += repo.clearCookiesForHost(url, c, _state.value.lockedCookieKeys)
        }
        _state.update { st -> st.copy(siteRankings = st.siteRankings.filter { it.host == activeHost }) }
        showBanner("Data pihak ketiga dibersihkan ($cleared cookie non-utama dihapus)")
    }

    fun recordClipboardAudit(host: String, action: String, allowed: Boolean) {
        val rec = ClipboardAuditRecord(host = host.ifBlank { "halaman" }, action = action, allowed = allowed)
        _state.update { it.copy(clipboardLogs = (listOf(rec) + it.clipboardLogs).take(30)) }
    }

    fun recordHardwareAudit(host: String, deviceType: String, detail: String) {
        val rec = HardwareAuditRecord(host = host.ifBlank { "halaman" }, deviceType = deviceType, detail = detail)
        _state.update { it.copy(hardwareLogs = (listOf(rec) + it.hardwareLogs).take(30)) }
    }

    fun grantTimedPermission(host: String, permission: String) {
        val dur = _state.value.settings.permissionExpiryDuration
        val exp = if (dur.durationMs <= 0L) System.currentTimeMillis() + 60_000L else System.currentTimeMillis() + dur.durationMs
        val grant = TimedPermissionGrant(host = host.ifBlank { "situs" }, permission = permission, expiresAt = exp)
        _state.update { it.copy(timedGrants = (listOf(grant) + it.timedGrants).take(25)) }
        showBanner("Izin $permission diberikan (${dur.label}) untuk ${grant.host}")
    }

    fun revokeTimedPermission(id: String) {
        _state.update { it.copy(timedGrants = it.timedGrants.filterNot { g -> g.id == id }) }
    }

    fun forgetBluetoothDevice(name: String) {
        _state.update { it.copy(bluetoothRememberedDevices = it.bluetoothRememberedDevices.filterNot { d -> d == name }) }
        showBanner("Perangkat Bluetooth '$name' dilupakan")
    }

    fun resetHstsForHost(host: String) {
        val clean = host.trim().lowercase()
        if (clean.isBlank()) return
        _state.update { it.copy(hstsResetHosts = (listOf(clean) + it.hstsResetHosts).distinct().take(20)) }
        showBanner("Status HSTS untuk '$clean' direset untuk jabat tangan ulang")
    }

    fun computeSafeBrowsingHashCheck(url: String) {
        val prefix = DataPrivacyEngine.computeHashPrefix(url)
        _state.update { it.copy(lastHashPrefixCheck = "$prefix•••• (${url.take(36)})") }
        showBanner("Pemeriksaan awalan hash SHA-256 selesai ($prefix)")
    }

    fun cleanUrlAndSave(rawUrl: String): String {
        val noAmp = if (_state.value.settings.ampLinkAutoBypass) DataPrivacyEngine.bypassAmpUrl(rawUrl) else rawUrl
        val clean = DataPrivacyEngine.stripTrackingParams(noAmp, _state.value.settings.trackingQueryParams)
        _state.update { it.copy(lastCleanedUrl = clean) }
        return clean
    }

    fun cleanFaviconCache() {
        val count = repo.clearFaviconCacheFiles()
        showBanner("Cache ikon situs dibersihkan ($count berkas ikon disegarkan)")
    }

    fun clearLocalCrashLogs() {
        repo.clearCrashLogs()
        _state.update { it.copy(crashLogs = emptyList()) }
        showBanner("Catatan crash lokal dibersihkan")
    }

    fun encryptLocalProfileVault(passphrase: String, summaryJson: String) {
        val ts = repo.writeEncryptedVaultSnapshot(summaryJson, passphrase)
        _state.update { it.copy(vaultEncryptedTimestamp = ts) }
        showBanner("Vault profil lokal dienkripsi dengan AES-256-GCM")
    }

    fun executeNuclearWipe() {
        repo.wipeAllAppPrefsForNuclear()
        _state.update {
            DataPrivacyUiState(
                settings = DataPrivacySettings(),
                statusBanner = "Nuclear Data Wipe selesai: semua cookie, cache, storage, & profil lokal dihapus"
            )
        }
    }

    fun toggleStringSettingList(
        current: List<String>,
        value: String,
        add: Boolean,
        updater: (DataPrivacySettings, List<String>) -> DataPrivacySettings
    ) {
        val clean = value.trim().lowercase()
        if (clean.isBlank()) return
        val next = if (add) (current + clean).distinct() else current.filterNot { it.equals(clean, true) }
        updateSettings { updater(it, next) }
    }

    fun setDomainTimezoneSpoof(domain: String, tz: String?) {
        val clean = domain.trim().lowercase()
        if (clean.isBlank()) return
        updateSettings { s ->
            val next = s.spoofedTimezoneByDomain.toMutableMap()
            if (tz.isNullOrBlank()) next.remove(clean) else next[clean] = tz.trim()
            s.copy(spoofedTimezoneByDomain = next)
        }
    }
}
