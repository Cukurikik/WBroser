package com.example.vaultpro.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.vaultpro.domain.TotpAlgorithm
import com.example.vaultpro.domain.VaultConflict
import com.example.vaultpro.domain.VaultEntry
import com.example.vaultpro.domain.VaultFilterMode
import com.example.vaultpro.domain.VaultProSettings
import com.example.vaultpro.domain.VaultProUiState
import com.example.vaultpro.domain.VaultSortMode

@Composable
fun VaultProHubSheetContent(
    state: VaultProUiState,
    initialTab: Int = 0,
    activeUrl: String,
    onInitializeVault: (masterPassword: String, entropySeed: String) -> Unit,
    onUnlockVault: (masterPassword: String) -> Unit,
    onLockVault: () -> Unit,
    onSetSearch: (String) -> Unit,
    onSetFilter: (VaultFilterMode) -> Unit,
    onSetSort: (VaultSortMode) -> Unit,
    onSetFolder: (String) -> Unit,
    onToggleCompact: () -> Unit,
    onUpsertEntry: (VaultEntry) -> Unit,
    onMoveToTrash: (String) -> Unit,
    onRestoreFromTrash: (String) -> Unit,
    onDeletePermanently: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onToggleSelect: (String) -> Unit,
    onClearSelection: () -> Unit,
    onBulkMove: (String) -> Unit,
    onBulkDelete: () -> Unit,
    onBulkExportSelected: () -> Unit,
    onCopySensitive: (label: String, value: String, banner: String) -> Unit,
    onAutofillEntry: (VaultEntry) -> Unit,
    onOpenUrl: (String) -> Unit,
    onToggleRecoveryUsed: (String, String) -> Unit,
    onAddTotp: (label: String, secret: String, alg: TotpAlgorithm, digits: Int, period: Int) -> Unit,
    onRequestQrScan: () -> Unit,
    onCreatePasskey: (rpId: String, username: String) -> Unit,
    onRemovePasskey: (String) -> Unit,
    onExportPasskeys: () -> Unit,
    onPickClientCert: () -> Unit,
    onRemoveClientCert: (String) -> Unit,
    onAddSshKey: (label: String, publicKey: String) -> Unit,
    onRemoveSshKey: (String) -> Unit,
    onImportCsvOrJson: () -> Unit,
    onInspectKdbx: () -> Unit,
    onExportEncryptedVault: (password: String) -> Unit,
    onExportPaperBackup: () -> Unit,
    onExportPlainCsvConfirmed: (masterPassword: String, onDone: (Boolean) -> Unit) -> Unit,
    onResolveConflict: (VaultConflict, Boolean) -> Unit,
    onRunHealthCheck: () -> Unit,
    onUpdateSettings: ((VaultProSettings) -> VaultProSettings) -> Unit,
    onSetFallbackPin: (String) -> Unit,
    onDismissBanner: () -> Unit,
    onClose: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 3)) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.92f)
            .testTag("vault_pro_hub_sheet")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Brankas Sandi & Kunci", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    "Enkripsi lokal AES-256-GCM, 2FA TOTP, Passkey & sertifikat",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (state.isUnlocked) {
                IconButton(onClick = onLockVault, modifier = Modifier.testTag("vault_header_lock_btn")) {
                    Icon(Icons.Filled.Lock, contentDescription = "Kunci brankas")
                }
            }
            IconButton(onClick = onClose, modifier = Modifier.testTag("close_vault_hub_btn")) {
                Icon(Icons.Filled.Close, contentDescription = "Tutup panel")
            }
        }

        state.statusBanner?.let { msg ->
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.weight(1f))
                    TextButton(onClick = onDismissBanner) { Text("Tutup") }
                }
            }
        }

        if (!state.isInitialized) {
            VaultSetupGate(error = state.errorMessage, onCreate = onInitializeVault)
        } else if (!state.isUnlocked) {
            VaultUnlockGate(error = state.errorMessage, failedAttempts = state.failedAttempts, onUnlock = onUnlockVault)
        } else {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Brankas", maxLines = 1) }, icon = { Icon(Icons.Filled.Key, contentDescription = null) }, modifier = Modifier.testTag("vault_tab_entries"))
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Generator", maxLines = 1) }, icon = { Icon(Icons.Filled.Password, contentDescription = null) }, modifier = Modifier.testTag("vault_tab_gen"))
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Audit", maxLines = 1) }, icon = { Icon(Icons.Filled.Shield, contentDescription = null) }, modifier = Modifier.testTag("vault_tab_audit"))
                Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("Keamanan", maxLines = 1) }, icon = { Icon(Icons.Filled.Settings, contentDescription = null) }, modifier = Modifier.testTag("vault_tab_settings"))
            }

            Column(modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 12.dp)) {
                when (selectedTab) {
                    0 -> VaultEntriesPanel(
                        state = state,
                        activeUrl = activeUrl,
                        onSetSearch = onSetSearch,
                        onSetFilter = onSetFilter,
                        onSetSort = onSetSort,
                        onSetFolder = onSetFolder,
                        onToggleCompact = onToggleCompact,
                        onUpsertEntry = onUpsertEntry,
                        onMoveToTrash = onMoveToTrash,
                        onRestoreFromTrash = onRestoreFromTrash,
                        onDeletePermanently = onDeletePermanently,
                        onTogglePin = onTogglePin,
                        onToggleSelect = onToggleSelect,
                        onClearSelection = onClearSelection,
                        onBulkMove = onBulkMove,
                        onBulkDelete = onBulkDelete,
                        onBulkExportSelected = onBulkExportSelected,
                        onCopySensitive = onCopySensitive,
                        onAutofillEntry = onAutofillEntry,
                        onOpenUrl = onOpenUrl,
                        onToggleRecoveryUsed = onToggleRecoveryUsed
                    )
                    1 -> VaultGeneratorTotpPanel(
                        state = state,
                        onCopySensitive = onCopySensitive,
                        onAddTotp = onAddTotp,
                        onRequestQrScan = onRequestQrScan
                    )
                    2 -> VaultKeysAndToolsPanel(
                        state = state,
                        onCreatePasskey = onCreatePasskey,
                        onRemovePasskey = onRemovePasskey,
                        onExportPasskeys = onExportPasskeys,
                        onPickClientCert = onPickClientCert,
                        onRemoveClientCert = onRemoveClientCert,
                        onAddSshKey = onAddSshKey,
                        onRemoveSshKey = onRemoveSshKey,
                        onImportCsvOrJson = onImportCsvOrJson,
                        onInspectKdbx = onInspectKdbx,
                        onExportEncryptedVault = onExportEncryptedVault,
                        onExportPaperBackup = onExportPaperBackup,
                        onExportPlainCsvConfirmed = onExportPlainCsvConfirmed,
                        onResolveConflict = onResolveConflict,
                        onRunHealthCheck = onRunHealthCheck
                    )
                    else -> VaultSettingsPanel(
                        settings = state.settings,
                        onUpdateSettings = onUpdateSettings,
                        onSetFallbackPin = onSetFallbackPin,
                        onLockNow = onLockVault
                    )
                }
            }
        }
    }
}

@Composable
private fun VaultSetupGate(error: String?, onCreate: (String, String) -> Unit) {
    var master by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var entropy by remember { mutableStateOf("") }
    val mismatch = confirm.isNotEmpty() && master != confirm

    Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Buat Kata Sandi Utama", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Seluruh kredensial disimpan terenkripsi lokal (AES-256-GCM) tanpa pernah diunggah ke server. Kata sandi utama tidak dapat dipulihkan jika lupa.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = master,
                    onValueChange = { master = it },
                    label = { Text("Kata Sandi Utama (min 8 karakter)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("vault_setup_master")
                )
                OutlinedTextField(
                    value = confirm,
                    onValueChange = { confirm = it },
                    label = { Text("Ulangi Kata Sandi Utama") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    isError = mismatch,
                    modifier = Modifier.fillMaxWidth().testTag("vault_setup_confirm")
                )
                OutlinedTextField(
                    value = entropy,
                    onValueChange = { entropy = it },
                    label = { Text("Benih Entropi Tambahan (Opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (mismatch) Text("Konfirmasi tidak sama.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                Button(
                    enabled = master.length >= 8 && master == confirm,
                    onClick = { onCreate(master, entropy) },
                    modifier = Modifier.fillMaxWidth().testTag("vault_create_submit_btn")
                ) { Text("Buat Brankas Terenkripsi") }
            }
        }
    }
}

@Composable
private fun VaultUnlockGate(error: String?, failedAttempts: Int, onUnlock: (String) -> Unit) {
    var master by remember { mutableStateOf("") }
    Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Brankas Terkunci", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Text("Masukkan kata sandi utama untuk membuka brankas di memori lokal.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = master,
                    onValueChange = { master = it },
                    label = { Text("Kata Sandi Utama") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("vault_unlock_master")
                )
                if (failedAttempts > 0) {
                    Text("Percobaan gagal: $failedAttempts", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                Spacer(Modifier.height(4.dp))
                Button(
                    enabled = master.isNotBlank(),
                    onClick = { onUnlock(master); master = "" },
                    modifier = Modifier.fillMaxWidth().testTag("vault_unlock_submit_btn")
                ) { Text("Buka Brankas") }
            }
        }
    }
}
