package com.example.vaultpro.data

import android.content.Context
import android.util.Base64
import com.example.vaultpro.domain.ClientCertRecord
import com.example.vaultpro.domain.PasskeyRecord
import com.example.vaultpro.domain.SshKeyRecord
import com.example.vaultpro.domain.VaultProSettings
import org.json.JSONArray
import org.json.JSONObject

class VaultProRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("wbroser_vault_pro", Context.MODE_PRIVATE)

    fun isInitialized(): Boolean = prefs.getString(KEY_SALT, "").orEmpty().isNotBlank() &&
        prefs.getString(KEY_VERIFIER, "").orEmpty().isNotBlank()

    fun saveVaultHeader(salt: ByteArray, iterations: Int, verifierHash: String) {
        prefs.edit()
            .putString(KEY_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putInt(KEY_ITERATIONS, iterations)
            .putString(KEY_VERIFIER, verifierHash)
            .apply()
    }

    fun loadSalt(): ByteArray? = prefs.getString(KEY_SALT, null)?.let {
        runCatching { Base64.decode(it, Base64.NO_WRAP) }.getOrNull()
    }

    fun loadIterations(): Int = prefs.getInt(KEY_ITERATIONS, 120_000)

    fun loadVerifier(): String = prefs.getString(KEY_VERIFIER, "").orEmpty()

    fun saveEncryptedBlob(cipherText: String, checksum: String) {
        prefs.edit()
            .putString(KEY_BLOB, cipherText)
            .putString(KEY_BLOB_CHECKSUM, checksum)
            .apply()
    }

    fun loadEncryptedBlob(): String = prefs.getString(KEY_BLOB, "").orEmpty()

    fun loadBlobChecksum(): String = prefs.getString(KEY_BLOB_CHECKSUM, "").orEmpty()

    fun saveLockoutState(failedAttempts: Int, lockoutUntilMs: Long) {
        prefs.edit()
            .putInt(KEY_FAILED_ATTEMPTS, failedAttempts)
            .putLong(KEY_LOCKOUT_UNTIL, lockoutUntilMs)
            .apply()
    }

    fun loadFailedAttempts(): Int = prefs.getInt(KEY_FAILED_ATTEMPTS, 0)
    fun loadLockoutUntilMs(): Long = prefs.getLong(KEY_LOCKOUT_UNTIL, 0L)

    fun saveSettings(s: VaultProSettings) {
        val o = JSONObject().apply {
            put("autoLockOnMinimize", s.autoLockOnMinimize)
            put("autoLockOnScreenLock", s.autoLockOnScreenLock)
            put("autoLockTimeoutMinutes", s.autoLockTimeoutMinutes)
            put("reAuthTimeoutMinutes", s.reAuthTimeoutMinutes)
            put("clipboardClearSeconds", s.clipboardClearSeconds)
            put("expiryReminderDays", s.expiryReminderDays)
            put("showPasswordEyeIcon", s.showPasswordEyeIcon)
            put("disablePasswordPeek", s.disablePasswordPeek)
            put("disableAutofillOnHttp", s.disableAutofillOnHttp)
            put("showHttpInsecureWarning", s.showHttpInsecureWarning)
            put("blockCrossOriginFill", s.blockCrossOriginFill)
            put("autoCopyTotpOnFill", s.autoCopyTotpOnFill)
            put("autoSubmitLoginForm", s.autoSubmitLoginForm)
            put("zeroDiskIncognitoFill", s.zeroDiskIncognitoFill)
            put("disableNewCaptureIncognito", s.disableNewCaptureIncognito)
            put("autofillDelayMs", s.autofillDelayMs)
            put("disablePasswordSync", s.disablePasswordSync)
            put("separateSyncMasterKey", s.separateSyncMasterKey)
            put("readOnlyEmergencyMode", s.readOnlyEmergencyMode)
            put("disableRamPasswordCache", s.disableRamPasswordCache)
            put("maskInScreenshots", s.maskInScreenshots)
            put("extensionBridgeEnabled", s.extensionBridgeEnabled)
            put("passkeyUvEnforced", s.passkeyUvEnforced)
            put("compactView", s.compactView)
            put("disableFormHistoryOnPassword", s.disableFormHistoryOnPassword)
            put("neverSaveDomains", s.neverSaveDomains)
            put("fallbackPinHash", s.fallbackPinHash)
            put("fallbackPinSalt", s.fallbackPinSalt)
            put("kdfIterations", s.kdfIterations)
            put("yubiKeyPinNote", s.yubiKeyPinNote)
        }
        prefs.edit().putString(KEY_SETTINGS, o.toString()).apply()
    }

    fun loadSettings(): VaultProSettings {
        val raw = prefs.getString(KEY_SETTINGS, null) ?: return VaultProSettings()
        return runCatching {
            val o = JSONObject(raw)
            VaultProSettings(
                autoLockOnMinimize = o.optBoolean("autoLockOnMinimize", true),
                autoLockOnScreenLock = o.optBoolean("autoLockOnScreenLock", true),
                autoLockTimeoutMinutes = o.optInt("autoLockTimeoutMinutes", 5),
                reAuthTimeoutMinutes = o.optInt("reAuthTimeoutMinutes", 5),
                clipboardClearSeconds = o.optInt("clipboardClearSeconds", 30),
                expiryReminderDays = o.optInt("expiryReminderDays", 180),
                showPasswordEyeIcon = o.optBoolean("showPasswordEyeIcon", true),
                disablePasswordPeek = o.optBoolean("disablePasswordPeek", false),
                disableAutofillOnHttp = o.optBoolean("disableAutofillOnHttp", true),
                showHttpInsecureWarning = o.optBoolean("showHttpInsecureWarning", true),
                blockCrossOriginFill = o.optBoolean("blockCrossOriginFill", true),
                autoCopyTotpOnFill = o.optBoolean("autoCopyTotpOnFill", true),
                autoSubmitLoginForm = o.optBoolean("autoSubmitLoginForm", false),
                zeroDiskIncognitoFill = o.optBoolean("zeroDiskIncognitoFill", true),
                disableNewCaptureIncognito = o.optBoolean("disableNewCaptureIncognito", true),
                autofillDelayMs = o.optInt("autofillDelayMs", 150),
                disablePasswordSync = o.optBoolean("disablePasswordSync", true),
                separateSyncMasterKey = o.optBoolean("separateSyncMasterKey", true),
                readOnlyEmergencyMode = o.optBoolean("readOnlyEmergencyMode", false),
                disableRamPasswordCache = o.optBoolean("disableRamPasswordCache", false),
                maskInScreenshots = o.optBoolean("maskInScreenshots", true),
                extensionBridgeEnabled = o.optBoolean("extensionBridgeEnabled", false),
                passkeyUvEnforced = o.optBoolean("passkeyUvEnforced", true),
                compactView = o.optBoolean("compactView", false),
                disableFormHistoryOnPassword = o.optBoolean("disableFormHistoryOnPassword", true),
                neverSaveDomains = o.optString("neverSaveDomains", ""),
                fallbackPinHash = o.optString("fallbackPinHash", ""),
                fallbackPinSalt = o.optString("fallbackPinSalt", ""),
                kdfIterations = o.optInt("kdfIterations", 120_000),
                yubiKeyPinNote = o.optString("yubiKeyPinNote", "")
            )
        }.getOrDefault(VaultProSettings())
    }

    fun savePasskeys(items: List<PasskeyRecord>) {
        val arr = JSONArray()
        items.forEach { p ->
            arr.put(JSONObject().apply {
                put("id", p.id); put("rpId", p.rpId); put("rpName", p.rpName)
                put("username", p.username); put("credentialIdHex", p.credentialIdHex)
                put("publicKeyPreview", p.publicKeyPreview)
                put("userVerificationRequired", p.userVerificationRequired)
                put("createdAtMs", p.createdAtMs); put("lastUsedAtMs", p.lastUsedAtMs)
            })
        }
        prefs.edit().putString(KEY_PASSKEYS, arr.toString()).apply()
    }

    fun loadPasskeys(): List<PasskeyRecord> {
        val raw = prefs.getString(KEY_PASSKEYS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                arr.optJSONObject(i)?.let { o ->
                    PasskeyRecord(
                        id = o.optString("id"),
                        rpId = o.optString("rpId"),
                        rpName = o.optString("rpName"),
                        username = o.optString("username"),
                        credentialIdHex = o.optString("credentialIdHex"),
                        publicKeyPreview = o.optString("publicKeyPreview"),
                        userVerificationRequired = o.optBoolean("userVerificationRequired", true),
                        createdAtMs = o.optLong("createdAtMs", 0L),
                        lastUsedAtMs = o.optLong("lastUsedAtMs", 0L)
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveCerts(items: List<ClientCertRecord>) {
        val arr = JSONArray()
        items.forEach { c ->
            arr.put(JSONObject().apply {
                put("id", c.id); put("alias", c.alias); put("filename", c.filename)
                put("issuer", c.issuer); put("subject", c.subject)
                put("sha256Fingerprint", c.sha256Fingerprint)
                put("expiresAtMs", c.expiresAtMs); put("createdAtMs", c.createdAtMs)
            })
        }
        prefs.edit().putString(KEY_CERTS, arr.toString()).apply()
    }

    fun loadCerts(): List<ClientCertRecord> {
        val raw = prefs.getString(KEY_CERTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                arr.optJSONObject(i)?.let { o ->
                    ClientCertRecord(
                        id = o.optString("id"),
                        alias = o.optString("alias"),
                        filename = o.optString("filename"),
                        issuer = o.optString("issuer"),
                        subject = o.optString("subject"),
                        sha256Fingerprint = o.optString("sha256Fingerprint"),
                        expiresAtMs = o.optLong("expiresAtMs", 0L),
                        createdAtMs = o.optLong("createdAtMs", 0L)
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveSshKeys(items: List<SshKeyRecord>) {
        val arr = JSONArray()
        items.forEach { k ->
            arr.put(JSONObject().apply {
                put("id", k.id); put("label", k.label); put("algorithm", k.algorithm)
                put("publicKey", k.publicKey); put("fingerprintSha256", k.fingerprintSha256)
                put("createdAtMs", k.createdAtMs)
            })
        }
        prefs.edit().putString(KEY_SSH_KEYS, arr.toString()).apply()
    }

    fun loadSshKeys(): List<SshKeyRecord> {
        val raw = prefs.getString(KEY_SSH_KEYS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                arr.optJSONObject(i)?.let { o ->
                    SshKeyRecord(
                        id = o.optString("id"),
                        label = o.optString("label"),
                        algorithm = o.optString("algorithm"),
                        publicKey = o.optString("publicKey"),
                        fingerprintSha256 = o.optString("fingerprintSha256"),
                        createdAtMs = o.optLong("createdAtMs", 0L)
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    companion object {
        private const val KEY_SALT = "vault_salt"
        private const val KEY_ITERATIONS = "vault_iters"
        private const val KEY_VERIFIER = "vault_verifier"
        private const val KEY_BLOB = "vault_blob"
        private const val KEY_BLOB_CHECKSUM = "vault_blob_checksum"
        private const val KEY_FAILED_ATTEMPTS = "vault_failed"
        private const val KEY_LOCKOUT_UNTIL = "vault_lockout_until"
        private const val KEY_SETTINGS = "vault_settings"
        private const val KEY_PASSKEYS = "vault_passkeys"
        private const val KEY_CERTS = "vault_certs"
        private const val KEY_SSH_KEYS = "vault_ssh_keys"
    }
}
