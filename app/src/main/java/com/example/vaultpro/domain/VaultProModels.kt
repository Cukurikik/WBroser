package com.example.vaultpro.domain

import java.util.UUID

enum class VaultCategory(val label: String) {
    LOGIN("Login Web"),
    WORK("Kerja"),
    FINANCE("Keuangan"),
    SOCIAL("Media Sosial"),
    SHOPPING("Belanja"),
    HTTP_AUTH("HTTP Basic Auth"),
    FTP_SFTP("FTP / SFTP"),
    CARD("Kartu Virtual"),
    IDENTITY("Identitas"),
    BANK_IBAN("Rekening / IBAN"),
    WIFI("Wi-Fi"),
    LICENSE("Lisensi Software"),
    SERVER_DB("Server & DB")
}

enum class UrlMatchMode(val label: String) {
    DOMAIN("Domain"),
    EXACT_URL("URL Persis"),
    ETLD_PLUS_ONE("eTLD+1"),
    REGEX("Regex")
}

enum class TotpAlgorithm(val label: String, val jcaName: String) {
    SHA1("SHA-1", "HmacSHA1"),
    SHA256("SHA-256", "HmacSHA256"),
    SHA512("SHA-512", "HmacSHA512")
}

enum class PasswordGenMode(val label: String) {
    RANDOM("Acak"),
    DICEWARE("Diceware"),
    PRONOUNCEABLE("Mudah Dieja")
}

enum class WordlistLang(val label: String) {
    INDONESIAN("Indonesia"),
    ENGLISH("Inggris"),
    CUSTOM("Kustom")
}

enum class VaultFilterMode(val label: String) {
    ALL("Semua"),
    FAVORITES("Favorit"),
    MISSING_2FA("Tanpa 2FA"),
    REUSED("Ganda"),
    WEAK("Lemah"),
    EXPIRING("Kedaluwarsa"),
    TRASH("Sampah")
}

enum class VaultSortMode(val label: String) {
    MODIFIED("Diubah"),
    CREATED("Dibuat"),
    LAST_USED("Terakhir Dipakai"),
    TITLE("Nama")
}

data class VaultCustomField(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val value: String,
    val isSecret: Boolean = true
)

data class VaultHistoryItem(
    val password: String,
    val changedAtMs: Long = System.currentTimeMillis()
)

data class VaultRecoveryCode(
    val id: String = UUID.randomUUID().toString(),
    val code: String,
    val used: Boolean = false
)

data class VaultEntry(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val category: VaultCategory = VaultCategory.LOGIN,
    val folder: String = "Umum",
    val tags: String = "",
    val url: String = "",
    val aliasDomains: String = "",
    val neverMatchUrls: String = "",
    val urlMatchMode: UrlMatchMode = UrlMatchMode.DOMAIN,
    val urlRegex: String = "",
    val changePasswordUrl: String = "",
    val passwordRuleNotes: String = "",
    val username: String = "",
    val password: String = "",
    val usernameOnly: Boolean = false,
    val totpSecret: String = "",
    val totpAlgorithm: TotpAlgorithm = TotpAlgorithm.SHA1,
    val totpDigits: Int = 6,
    val totpPeriodSec: Int = 30,
    val recoveryCodes: List<VaultRecoveryCode> = emptyList(),
    val customFields: List<VaultCustomField> = emptyList(),
    val passwordHistory: List<VaultHistoryItem> = emptyList(),
    val notes: String = "",
    val pinned: Boolean = false,
    val cardNumber: String = "",
    val cardHolder: String = "",
    val cardExpiryMonth: Int = 0,
    val cardExpiryYear: Int = 0,
    val docNumber: String = "",
    val docType: String = "",
    val ibanNumber: String = "",
    val swiftCode: String = "",
    val bankName: String = "",
    val wifiSsid: String = "",
    val licenseKey: String = "",
    val serverHost: String = "",
    val serverPort: String = "",
    val databaseName: String = "",
    val ignoreFormAutofill: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis(),
    val lastUsedAtMs: Long = 0L,
    val deletedAtMs: Long = 0L
) {
    val isInTrash: Boolean get() = deletedAtMs > 0L
}

data class PasskeyRecord(
    val id: String = UUID.randomUUID().toString(),
    val rpId: String,
    val rpName: String,
    val username: String,
    val credentialIdHex: String,
    val publicKeyPreview: String,
    val userVerificationRequired: Boolean = true,
    val createdAtMs: Long = System.currentTimeMillis(),
    val lastUsedAtMs: Long = 0L
)

data class ClientCertRecord(
    val id: String = UUID.randomUUID().toString(),
    val alias: String,
    val filename: String,
    val issuer: String,
    val subject: String,
    val sha256Fingerprint: String,
    val expiresAtMs: Long,
    val createdAtMs: Long = System.currentTimeMillis()
)

data class SshKeyRecord(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val algorithm: String,
    val publicKey: String,
    val fingerprintSha256: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

data class VaultConflict(
    val entryId: String,
    val title: String,
    val localPassword: String,
    val incomingPassword: String,
    val localUpdatedAtMs: Long,
    val incomingUpdatedAtMs: Long
)

data class VaultProSettings(
    val autoLockOnMinimize: Boolean = true,
    val autoLockOnScreenLock: Boolean = true,
    val autoLockTimeoutMinutes: Int = 5,
    val reAuthTimeoutMinutes: Int = 5,
    val clipboardClearSeconds: Int = 30,
    val expiryReminderDays: Int = 180,
    val showPasswordEyeIcon: Boolean = true,
    val disablePasswordPeek: Boolean = false,
    val disableAutofillOnHttp: Boolean = true,
    val showHttpInsecureWarning: Boolean = true,
    val blockCrossOriginFill: Boolean = true,
    val autoCopyTotpOnFill: Boolean = true,
    val autoSubmitLoginForm: Boolean = false,
    val zeroDiskIncognitoFill: Boolean = true,
    val disableNewCaptureIncognito: Boolean = true,
    val autofillDelayMs: Int = 150,
    val disablePasswordSync: Boolean = true,
    val separateSyncMasterKey: Boolean = true,
    val readOnlyEmergencyMode: Boolean = false,
    val disableRamPasswordCache: Boolean = false,
    val maskInScreenshots: Boolean = true,
    val extensionBridgeEnabled: Boolean = false,
    val passkeyUvEnforced: Boolean = true,
    val compactView: Boolean = false,
    val disableFormHistoryOnPassword: Boolean = true,
    val neverSaveDomains: String = "",
    val fallbackPinHash: String = "",
    val fallbackPinSalt: String = "",
    val kdfIterations: Int = 120_000,
    val yubiKeyPinNote: String = ""
)

data class VaultAuditSummary(
    val totalEntries: Int = 0,
    val weakCount: Int = 0,
    val reusedCount: Int = 0,
    val missing2faCount: Int = 0,
    val expiringPasswordCount: Int = 0,
    val expiringCardCount: Int = 0,
    val expiringCertCount: Int = 0,
    val trashCount: Int = 0
)

data class VaultHealthCheckItem(
    val name: String,
    val passed: Boolean,
    val detail: String
)

data class VaultProUiState(
    val isInitialized: Boolean = false,
    val isUnlocked: Boolean = false,
    val settings: VaultProSettings = VaultProSettings(),
    val entries: List<VaultEntry> = emptyList(),
    val passkeys: List<PasskeyRecord> = emptyList(),
    val clientCerts: List<ClientCertRecord> = emptyList(),
    val sshKeys: List<SshKeyRecord> = emptyList(),
    val conflicts: List<VaultConflict> = emptyList(),
    val filterMode: VaultFilterMode = VaultFilterMode.ALL,
    val sortMode: VaultSortMode = VaultSortMode.MODIFIED,
    val selectedFolder: String = "Semua",
    val searchQuery: String = "",
    val selectedEntryIds: Set<String> = emptySet(),
    val failedAttempts: Int = 0,
    val lockoutUntilMs: Long = 0L,
    val integrityOk: Boolean = true,
    val integrityChecksum: String = "",
    val lastClipboardClearAtMs: Long = 0L,
    val totpTickEpochSec: Long = System.currentTimeMillis() / 1000L,
    val healthChecks: List<VaultHealthCheckItem> = emptyList(),
    val statusBanner: String? = null,
    val errorMessage: String? = null
)
