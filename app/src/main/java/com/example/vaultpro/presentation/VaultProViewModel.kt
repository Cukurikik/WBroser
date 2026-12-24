package com.example.vaultpro.presentation

import android.app.Application
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import android.util.Base64
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.vaultpro.data.VaultProRepository
import com.example.vaultpro.domain.ClientCertRecord
import com.example.vaultpro.domain.PasskeyRecord
import com.example.vaultpro.domain.SshKeyRecord
import com.example.vaultpro.domain.TotpAlgorithm
import com.example.vaultpro.domain.VaultConflict
import com.example.vaultpro.domain.VaultEntry
import com.example.vaultpro.domain.VaultFilterMode
import com.example.vaultpro.domain.VaultHistoryItem
import com.example.vaultpro.domain.VaultProEngine
import com.example.vaultpro.domain.VaultProSettings
import com.example.vaultpro.domain.VaultProUiState
import com.example.vaultpro.domain.VaultSortMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class VaultProViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val repo = VaultProRepository(appContext)
    private var derivedKeyBytes: ByteArray? = null
    private var clipboardClearJob: Job? = null
    private var autoLockJob: Job? = null
    private var totpTickerJob: Job? = null
    private var lastActivityMs: Long = System.currentTimeMillis()

    private val _state = MutableStateFlow(loadInitialState())
    val state: StateFlow<VaultProUiState> = _state.asStateFlow()

    init {
        startTotpTicker()
    }

    private fun loadInitialState(): VaultProUiState {
        val blob = repo.loadEncryptedBlob()
        val storedSum = repo.loadBlobChecksum()
        val integrityOk = blob.isEmpty() || storedSum.isEmpty() || VaultProEngine.sha256Hex(blob).equals(storedSum, true)
        return VaultProUiState(
            isInitialized = repo.isInitialized(),
            isUnlocked = false,
            settings = repo.loadSettings(),
            passkeys = repo.loadPasskeys(),
            clientCerts = repo.loadCerts(),
            sshKeys = repo.loadSshKeys(),
            failedAttempts = repo.loadFailedAttempts(),
            lockoutUntilMs = repo.loadLockoutUntilMs(),
            integrityOk = integrityOk,
            integrityChecksum = storedSum
        )
    }

    private fun startTotpTicker() {
        totpTickerJob?.cancel()
        totpTickerJob = viewModelScope.launch {
            while (isActive) {
                _state.update { it.copy(totpTickEpochSec = System.currentTimeMillis() / 1000L) }
                delay(1000L)
            }
        }
    }

    private fun touchActivity() {
        lastActivityMs = System.currentTimeMillis()
        scheduleAutoLock()
    }

    private fun scheduleAutoLock() {
        autoLockJob?.cancel()
        val mins = _state.value.settings.autoLockTimeoutMinutes
        if (mins <= 0 || !_state.value.isUnlocked) return
        autoLockJob = viewModelScope.launch {
            delay(mins * 60_000L)
            if (_state.value.isUnlocked && System.currentTimeMillis() - lastActivityMs >= mins * 60_000L) {
                lockVault("Brankas dikunci otomatis karena tidak aktif.")
            }
        }
    }

    fun initializeVault(masterPassword: String, extraEntropySeed: String = "") {
        if (masterPassword.length < 8) {
            _state.update { it.copy(errorMessage = "Kata sandi utama minimal 8 karakter.") }
            return
        }
        viewModelScope.launch(Dispatchers.Default) {
            val mixed = VaultProEngine.mixEntropySeed(extraEntropySeed)
            val salt = mixed.copyOfRange(0, 16)
            VaultProEngine.zeroFill(mixed)
            val iterations = _state.value.settings.kdfIterations.coerceAtLeast(60_000)
            val chars = masterPassword.toCharArray()
            val key = VaultProEngine.deriveKey(chars, salt, iterations)
            VaultProEngine.zeroFill(chars)
            val verifier = VaultProEngine.sha256Hex(key)
            repo.saveVaultHeader(salt, iterations, verifier)
            derivedKeyBytes = key
            val emptyJson = VaultProEngine.entriesToJson(emptyList())
            val blob = VaultProEngine.encryptAesGcm(emptyJson, key)
            val sum = VaultProEngine.sha256Hex(blob)
            repo.saveEncryptedBlob(blob, sum)
            repo.saveLockoutState(0, 0L)
            lastActivityMs = System.currentTimeMillis()
            _state.update {
                it.copy(
                    isInitialized = true,
                    isUnlocked = true,
                    entries = emptyList(),
                    failedAttempts = 0,
                    lockoutUntilMs = 0L,
                    integrityOk = true,
                    integrityChecksum = sum,
                    errorMessage = null,
                    statusBanner = "Brankas terenkripsi AES-256-GCM berhasil dibuat."
                )
            }
            scheduleAutoLock()
        }
    }

    fun unlockVault(masterPassword: String) {
        val now = System.currentTimeMillis()
        val lockoutUntil = _state.value.lockoutUntilMs
        if (lockoutUntil > now) {
            val sec = ((lockoutUntil - now) / 1000L).coerceAtLeast(1L)
            _state.update { it.copy(errorMessage = "Terlalu banyak percobaan. Tunggu $sec detik.") }
            return
        }
        val salt = repo.loadSalt() ?: return
        val iterations = repo.loadIterations()
        val expectedVerifier = repo.loadVerifier()
        viewModelScope.launch(Dispatchers.Default) {
            val chars = masterPassword.toCharArray()
            val key = VaultProEngine.deriveKey(chars, salt, iterations)
            VaultProEngine.zeroFill(chars)
            val actualVerifier = VaultProEngine.sha256Hex(key)
            if (actualVerifier != expectedVerifier) {
                VaultProEngine.zeroFill(key)
                val nextAttempts = _state.value.failedAttempts + 1
                val delayMs = when {
                    nextAttempts >= 8 -> 300_000L
                    nextAttempts >= 5 -> 60_000L
                    nextAttempts >= 3 -> 15_000L
                    else -> 0L
                }
                val until = if (delayMs > 0L) System.currentTimeMillis() + delayMs else 0L
                repo.saveLockoutState(nextAttempts, until)
                _state.update {
                    it.copy(
                        failedAttempts = nextAttempts,
                        lockoutUntilMs = until,
                        errorMessage = if (delayMs > 0L) {
                            "Kata sandi utama salah. Dikunci ${delayMs / 1000L} detik."
                        } else {
                            "Kata sandi utama salah ($nextAttempts percobaan)."
                        }
                    )
                }
                return@launch
            }
            repo.saveLockoutState(0, 0L)
            derivedKeyBytes = key
            val blob = repo.loadEncryptedBlob()
            val storedSum = repo.loadBlobChecksum()
            val sumOk = blob.isEmpty() || storedSum.isEmpty() || VaultProEngine.sha256Hex(blob).equals(storedSum, true)
            val loadedEntries = if (blob.isNotBlank()) {
                runCatching { VaultProEngine.entriesFromJson(VaultProEngine.decryptAesGcm(blob, key)) }
                    .getOrDefault(emptyList())
            } else emptyList()

            // Purge trash entries older than 30 days
            val cutoff = System.currentTimeMillis() - 30L * 86_400_000L
            val pruned = loadedEntries.filterNot { it.isInTrash && it.deletedAtMs < cutoff }
            if (pruned.size != loadedEntries.size) {
                persistEntriesLocked(pruned, key)
            }
            lastActivityMs = System.currentTimeMillis()
            _state.update {
                it.copy(
                    isUnlocked = true,
                    entries = pruned,
                    failedAttempts = 0,
                    lockoutUntilMs = 0L,
                    integrityOk = sumOk,
                    integrityChecksum = storedSum,
                    errorMessage = null,
                    statusBanner = if (sumOk) "Brankas terbuka & integritas terverifikasi." else "Peringatan: checksum brankas tidak cocok!"
                )
            }
            scheduleAutoLock()
        }
    }

    fun verifyMasterPasswordForAction(masterPassword: String, onResult: (Boolean) -> Unit) {
        val salt = repo.loadSalt() ?: return onResult(false)
        val iterations = repo.loadIterations()
        val expected = repo.loadVerifier()
        viewModelScope.launch(Dispatchers.Default) {
            val chars = masterPassword.toCharArray()
            val key = VaultProEngine.deriveKey(chars, salt, iterations)
            VaultProEngine.zeroFill(chars)
            val match = VaultProEngine.sha256Hex(key) == expected
            VaultProEngine.zeroFill(key)
            launch(Dispatchers.Main) { onResult(match) }
        }
    }

    fun setFallbackPin(pin: String) {
        val clean = pin.filter { it.isDigit() }
        if (clean.length < 4) {
            showBanner("PIN cadangan minimal 4 digit angka.")
            return
        }
        viewModelScope.launch(Dispatchers.Default) {
            val salt = VaultProEngine.generateSalt(16)
            val chars = clean.toCharArray()
            val hash = VaultProEngine.sha256Hex(VaultProEngine.deriveKey(chars, salt, 60_000))
            VaultProEngine.zeroFill(chars)
            updateSettings {
                it.copy(
                    fallbackPinHash = hash,
                    fallbackPinSalt = Base64.encodeToString(salt, Base64.NO_WRAP)
                )
            }
            showBanner("PIN cadangan disimpan.")
        }
    }

    fun checkFallbackPin(pin: String): Boolean {
        val s = _state.value.settings
        if (s.fallbackPinHash.isBlank() || s.fallbackPinSalt.isBlank()) return false
        val salt = runCatching { Base64.decode(s.fallbackPinSalt, Base64.NO_WRAP) }.getOrNull() ?: return false
        val chars = pin.filter { it.isDigit() }.toCharArray()
        val hash = VaultProEngine.sha256Hex(VaultProEngine.deriveKey(chars, salt, 60_000))
        VaultProEngine.zeroFill(chars)
        return hash == s.fallbackPinHash
    }

    fun lockVault(reason: String? = "Brankas dikunci & kunci memori dibersihkan.") {
        autoLockJob?.cancel()
        VaultProEngine.zeroFill(derivedKeyBytes)
        derivedKeyBytes = null
        _state.update {
            it.copy(
                isUnlocked = false,
                entries = emptyList(),
                selectedEntryIds = emptySet(),
                statusBanner = reason,
                errorMessage = null
            )
        }
    }

    fun onAppBackgroundedOrScreenLocked() {
        if (_state.value.isUnlocked && (_state.value.settings.autoLockOnMinimize || _state.value.settings.autoLockOnScreenLock)) {
            lockVault("Brankas terkunci otomatis saat aplikasi ditutup sementara.")
        }
    }

    override fun onCleared() {
        VaultProEngine.zeroFill(derivedKeyBytes)
        derivedKeyBytes = null
        clipboardClearJob?.cancel()
        autoLockJob?.cancel()
        totpTickerJob?.cancel()
        super.onCleared()
    }

    private fun persistEntriesLocked(entries: List<VaultEntry>, key: ByteArray) {
        val json = VaultProEngine.entriesToJson(entries)
        val blob = VaultProEngine.encryptAesGcm(json, key)
        val sum = VaultProEngine.sha256Hex(blob)
        repo.saveEncryptedBlob(blob, sum)
        _state.update { it.copy(integrityChecksum = sum, integrityOk = true) }
    }

    private fun saveEntries(transform: (List<VaultEntry>) -> List<VaultEntry>) {
        if (_state.value.settings.readOnlyEmergencyMode) {
            showBanner("Mode hanya-baca darurat aktif — perubahan diblokir.")
            return
        }
        val key = derivedKeyBytes ?: run {
            showBanner("Buka brankas terlebih dahulu.")
            return
        }
        touchActivity()
        val next = transform(_state.value.entries)
        persistEntriesLocked(next, key)
        _state.update { it.copy(entries = next) }
    }

    fun upsertEntry(entry: VaultEntry) {
        saveEntries { list ->
            val existing = list.firstOrNull { it.id == entry.id }
            val updated = if (existing != null && existing.password.isNotEmpty() && existing.password != entry.password) {
                val hist = (listOf(VaultHistoryItem(existing.password, existing.updatedAtMs)) + existing.passwordHistory).take(10)
                entry.copy(passwordHistory = hist, updatedAtMs = System.currentTimeMillis())
            } else {
                entry.copy(updatedAtMs = System.currentTimeMillis())
            }
            if (existing == null) listOf(updated) + list else list.map { if (it.id == entry.id) updated else it }
        }
        showBanner("Entri \"${entry.title}\" disimpan terenkripsi.")
    }

    fun moveToTrash(entryId: String) {
        saveEntries { list ->
            list.map { if (it.id == entryId) it.copy(deletedAtMs = System.currentTimeMillis()) else it }
        }
        showBanner("Entri dipindahkan ke Sampah (retensi 30 hari).")
    }

    fun restoreFromTrash(entryId: String) {
        saveEntries { list ->
            list.map { if (it.id == entryId) it.copy(deletedAtMs = 0L) else it }
        }
        showBanner("Entri dipulihkan dari Sampah.")
    }

    fun deletePermanently(entryId: String) {
        saveEntries { list -> list.filterNot { it.id == entryId } }
        showBanner("Entri dihapus permanen.")
    }

    fun togglePin(entryId: String) {
        saveEntries { list -> list.map { if (it.id == entryId) it.copy(pinned = !it.pinned) else it } }
    }

    fun markUsed(entryId: String) {
        val key = derivedKeyBytes ?: return
        val next = _state.value.entries.map {
            if (it.id == entryId) it.copy(lastUsedAtMs = System.currentTimeMillis()) else it
        }
        persistEntriesLocked(next, key)
        _state.update { it.copy(entries = next) }
    }

    fun toggleRecoveryCodeUsed(entryId: String, codeId: String) {
        saveEntries { list ->
            list.map { e ->
                if (e.id != entryId) e
                else e.copy(recoveryCodes = e.recoveryCodes.map { rc ->
                    if (rc.id == codeId) rc.copy(used = !rc.used) else rc
                })
            }
        }
    }

    fun addOrUpdateTotp(entryId: String?, label: String, secret: String, alg: TotpAlgorithm, digits: Int, period: Int) {
        if (entryId != null) {
            saveEntries { list ->
                list.map {
                    if (it.id == entryId) it.copy(totpSecret = secret, totpAlgorithm = alg, totpDigits = digits, totpPeriodSec = period)
                    else it
                }
            }
        } else {
            upsertEntry(
                VaultEntry(
                    title = label.ifBlank { "Akun 2FA" },
                    totpSecret = secret,
                    totpAlgorithm = alg,
                    totpDigits = digits,
                    totpPeriodSec = period
                )
            )
        }
    }

    fun toggleSelectEntry(entryId: String) {
        _state.update { cur ->
            val next = if (entryId in cur.selectedEntryIds) cur.selectedEntryIds - entryId else cur.selectedEntryIds + entryId
            cur.copy(selectedEntryIds = next)
        }
    }

    fun clearSelection() = _state.update { it.copy(selectedEntryIds = emptySet()) }

    fun bulkMoveToFolder(folder: String) {
        val ids = _state.value.selectedEntryIds
        if (ids.isEmpty() || folder.isBlank()) return
        saveEntries { list -> list.map { if (it.id in ids) it.copy(folder = folder.trim()) else it } }
        clearSelection()
        showBanner("${ids.size} entri dipindahkan ke folder \"$folder\".")
    }

    fun bulkDeleteToTrash() {
        val ids = _state.value.selectedEntryIds
        if (ids.isEmpty()) return
        saveEntries { list -> list.map { if (it.id in ids) it.copy(deletedAtMs = System.currentTimeMillis()) else it } }
        clearSelection()
        showBanner("${ids.size} entri dipindahkan ke Sampah.")
    }

    fun copySensitive(label: String, text: String, banner: String) {
        val cm = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(label, text)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            clip.description.extras = PersistableBundle().apply {
                putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            }
        }
        cm.setPrimaryClip(clip)
        val clearSec = _state.value.settings.clipboardClearSeconds
        showBanner(if (clearSec > 0) "$banner (dibersihkan otomatis dalam ${clearSec}d)" else banner)
        clipboardClearJob?.cancel()
        if (clearSec > 0) {
            clipboardClearJob = viewModelScope.launch {
                delay(clearSec * 1000L)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    cm.clearPrimaryClip()
                } else {
                    cm.setPrimaryClip(ClipData.newPlainText("", ""))
                }
                _state.update { it.copy(lastClipboardClearAtMs = System.currentTimeMillis()) }
            }
        }
    }

    fun importCsvOrJson(rawText: String) {
        val imported = VaultProEngine.parseCsvOrJsonImport(rawText)
        if (imported.isEmpty()) {
            showBanner("Tidak ditemukan entri valid dalam berkas impor.")
            return
        }
        val curEntries = _state.value.entries
        val newConflicts = mutableListOf<VaultConflict>()
        val toAdd = mutableListOf<VaultEntry>()
        imported.forEach { inc ->
            val match = curEntries.firstOrNull {
                !it.isInTrash && it.title.equals(inc.title, true) && it.username.equals(inc.username, true)
            }
            if (match != null && match.password != inc.password) {
                newConflicts.add(
                    VaultConflict(
                        entryId = match.id,
                        title = match.title,
                        localPassword = match.password,
                        incomingPassword = inc.password,
                        localUpdatedAtMs = match.updatedAtMs,
                        incomingUpdatedAtMs = inc.updatedAtMs
                    )
                )
            } else if (match == null) {
                toAdd.add(inc)
            }
        }
        if (toAdd.isNotEmpty()) {
            saveEntries { list -> toAdd + list }
        }
        _state.update { it.copy(conflicts = it.conflicts + newConflicts) }
        showBanner("Diimpor ${toAdd.size} entri baru${if (newConflicts.isNotEmpty()) ", ${newConflicts.size} konflik perlu ditinjau" else ""}.")
    }

    fun resolveConflict(conflict: VaultConflict, keepIncoming: Boolean) {
        if (keepIncoming) {
            saveEntries { list ->
                list.map {
                    if (it.id == conflict.entryId) it.copy(password = conflict.incomingPassword, updatedAtMs = System.currentTimeMillis())
                    else it
                }
            }
        }
        _state.update { cur -> cur.copy(conflicts = cur.conflicts.filterNot { it.entryId == conflict.entryId }) }
        showBanner(if (keepIncoming) "Konflik diselesaikan: memakai versi baru." else "Konflik diselesaikan: mempertahankan versi lokal.")
    }

    fun buildEncryptedVaultExport(exportPassword: String): String {
        val payload = VaultProEngine.entriesToJson(_state.value.entries)
        return VaultProEngine.encryptWithPassword(payload, exportPassword, _state.value.settings.kdfIterations).toString(2)
    }

    fun buildEncryptedEntrySnippet(entry: VaultEntry, sharePassword: String): String {
        val payload = VaultProEngine.entriesToJson(listOf(entry))
        return VaultProEngine.encryptWithPassword(payload, sharePassword, 100_000).toString(2)
    }

    fun buildPlainCsvExport(selectedOnly: Boolean = false): String {
        val list = if (selectedOnly && _state.value.selectedEntryIds.isNotEmpty()) {
            _state.value.entries.filter { it.id in _state.value.selectedEntryIds }
        } else _state.value.entries
        return VaultProEngine.exportPlainCsv(list)
    }

    fun buildPaperBackupHtml(): String = VaultProEngine.exportPaperBackupHtml(_state.value.entries)

    fun exportPasskeysJson(): String {
        val arr = JSONArray()
        _state.value.passkeys.forEach { p ->
            arr.put(JSONObject().apply {
                put("rpId", p.rpId); put("rpName", p.rpName); put("username", p.username)
                put("credentialIdHex", p.credentialIdHex); put("publicKeyPreview", p.publicKeyPreview)
                put("userVerificationRequired", p.userVerificationRequired)
            })
        }
        return JSONObject().put("passkeys", arr).toString(2)
    }

    fun createLocalPasskey(rpId: String, username: String) {
        val idHex = VaultProEngine.sha256Hex(VaultProEngine.generateSalt(32)).take(32)
        val pubPreview = "pk_" + VaultProEngine.sha256Hex(VaultProEngine.generateSalt(32)).take(16)
        val rec = PasskeyRecord(
            id = UUID.randomUUID().toString(),
            rpId = rpId.trim(),
            rpName = rpId.trim(),
            username = username.trim(),
            credentialIdHex = idHex,
            publicKeyPreview = pubPreview,
            userVerificationRequired = _state.value.settings.passkeyUvEnforced
        )
        _state.update { cur ->
            val next = listOf(rec) + cur.passkeys
            repo.savePasskeys(next)
            cur.copy(passkeys = next, statusBanner = "Passkey lokal dibuat untuk ${rec.rpId}.")
        }
    }

    fun removePasskey(id: String) {
        _state.update { cur ->
            val next = cur.passkeys.filterNot { it.id == id }
            repo.savePasskeys(next)
            cur.copy(passkeys = next)
        }
    }

    fun registerClientCert(alias: String, filename: String, bytes: ByteArray, expiresInDays: Long) {
        val fp = VaultProEngine.sha256Hex(bytes)
        val rec = ClientCertRecord(
            id = UUID.randomUUID().toString(),
            alias = alias.ifBlank { filename },
            filename = filename,
            issuer = "Sertifikat Klien Lokal",
            subject = alias.ifBlank { filename },
            sha256Fingerprint = fp,
            expiresAtMs = System.currentTimeMillis() + expiresInDays * 86_400_000L
        )
        _state.update { cur ->
            val next = listOf(rec) + cur.clientCerts
            repo.saveCerts(next)
            cur.copy(clientCerts = next, statusBanner = "Sertifikat klien \"${rec.alias}\" terdaftar.")
        }
    }

    fun removeClientCert(id: String) {
        _state.update { cur ->
            val next = cur.clientCerts.filterNot { it.id == id }
            repo.saveCerts(next)
            cur.copy(clientCerts = next)
        }
    }

    fun addSshKey(label: String, publicKey: String) {
        val rec = SshKeyRecord(
            id = UUID.randomUUID().toString(),
            label = label.ifBlank { "Kunci SSH" },
            algorithm = VaultProEngine.detectSshAlgorithm(publicKey),
            publicKey = publicKey.trim(),
            fingerprintSha256 = VaultProEngine.computeSshFingerprint(publicKey)
        )
        _state.update { cur ->
            val next = listOf(rec) + cur.sshKeys
            repo.saveSshKeys(next)
            cur.copy(sshKeys = next, statusBanner = "Sidik jari SSH dihitung: ${rec.fingerprintSha256}")
        }
    }

    fun removeSshKey(id: String) {
        _state.update { cur ->
            val next = cur.sshKeys.filterNot { it.id == id }
            repo.saveSshKeys(next)
            cur.copy(sshKeys = next)
        }
    }

    fun runHealthCheck() {
        viewModelScope.launch(Dispatchers.Default) {
            val results = VaultProEngine.runSelfTest()
            _state.update { it.copy(healthChecks = results, statusBanner = "Uji diagnostik brankas selesai.") }
        }
    }

    fun matchingEntriesForUrl(url: String): List<VaultEntry> {
        if (!_state.value.isUnlocked) return emptyList()
        if (_state.value.settings.disableAutofillOnHttp && url.startsWith("http://", true)) return emptyList()
        return _state.value.entries.filter { VaultProEngine.matchesEntryUrl(it, url) }
    }

    fun updateSettings(transform: (VaultProSettings) -> VaultProSettings) {
        _state.update { cur ->
            val next = transform(cur.settings)
            repo.saveSettings(next)
            cur.copy(settings = next)
        }
        scheduleAutoLock()
    }

    fun setFilterMode(mode: VaultFilterMode) = _state.update { it.copy(filterMode = mode) }
    fun setSortMode(mode: VaultSortMode) = _state.update { it.copy(sortMode = mode) }
    fun setSelectedFolder(folder: String) = _state.update { it.copy(selectedFolder = folder) }
    fun setSearchQuery(q: String) = _state.update { it.copy(searchQuery = q) }
    fun showBanner(msg: String?) = _state.update { it.copy(statusBanner = msg) }
    fun clearError() = _state.update { it.copy(errorMessage = null) }
}
