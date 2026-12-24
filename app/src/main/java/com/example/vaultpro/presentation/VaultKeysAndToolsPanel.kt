package com.example.vaultpro.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.ImportExport
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WbSuccess
import com.example.vaultpro.domain.VaultConflict
import com.example.vaultpro.domain.VaultProEngine
import com.example.vaultpro.domain.VaultProUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VaultKeysAndToolsPanel(
    state: VaultProUiState,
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
    onResolveConflict: (VaultConflict, keepIncoming: Boolean) -> Unit,
    onRunHealthCheck: () -> Unit,
    modifier: Modifier = Modifier
) {
    val audit = remember(state.entries, state.clientCerts, state.settings) {
        VaultProEngine.computeAuditSummary(state.entries, state.clientCerts, state.settings)
    }

    var pkDomain by remember { mutableStateOf("") }
    var pkUser by remember { mutableStateOf("") }
    var sshLabel by remember { mutableStateOf("") }
    var sshPub by remember { mutableStateOf("") }
    var showEncryptExportDialog by remember { mutableStateOf(false) }
    var encExportPass by remember { mutableStateOf("") }
    var showPlainExportDialog by remember { mutableStateOf(false) }
    var plainAckChecked by remember { mutableStateOf(false) }
    var plainMasterInput by remember { mutableStateOf("") }
    var plainError by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("vault_keys_tools_list"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Audit Summary
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Assessment, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Ringkasan Audit Brankas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AuditBadge("Total", "${audit.totalEntries}")
                        AuditBadge("Lemah", "${audit.weakCount}", warn = audit.weakCount > 0)
                        AuditBadge("Ganda", "${audit.reusedCount}", warn = audit.reusedCount > 0)
                        AuditBadge("Tanpa 2FA", "${audit.missing2faCount}", warn = audit.missing2faCount > 0)
                        AuditBadge("Sandi Lama", "${audit.expiringPasswordCount}", warn = audit.expiringPasswordCount > 0)
                        AuditBadge("Kartu Hampir Habis", "${audit.expiringCardCount}", warn = audit.expiringCardCount > 0)
                        AuditBadge("Sertifikat <30h", "${audit.expiringCertCount}", warn = audit.expiringCertCount > 0)
                        AuditBadge("Sampah", "${audit.trashCount}")
                    }
                    Text(
                        "Checksum Integritas: ${state.integrityChecksum.take(20).ifBlank { "-" }} (${if (state.integrityOk) "Valid" else "Perlu Diperiksa"})",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = MonoFontFamily,
                        color = if (state.integrityOk) WbSuccess else MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        // Conflicts
        if (state.conflicts.isNotEmpty()) {
            item {
                Text("Konflik Sinkronisasi / Impor (${state.conflicts.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.error)
            }
            items(state.conflicts, key = { it.entryId }) { c ->
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(c.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text("Lokal: ${"•".repeat(c.localPassword.length.coerceIn(4, 12))} vs Baru: ${"•".repeat(c.incomingPassword.length.coerceIn(4, 12))}", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onResolveConflict(c, false) }, modifier = Modifier.weight(1f)) { Text("Simpan Lokal") }
                            Button(onClick = { onResolveConflict(c, true) }, modifier = Modifier.weight(1f)) { Text("Pakai Baru") }
                        }
                    }
                }
            }
        }

        // Import / Export
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.ImportExport, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Impor, Ekspor & Cadangan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onImportCsvOrJson, modifier = Modifier.weight(1f).testTag("vault_import_csv_btn")) {
                            Text("Impor CSV/JSON")
                        }
                        OutlinedButton(onClick = onInspectKdbx, modifier = Modifier.weight(1f).testTag("vault_inspect_kdbx_btn")) {
                            Text("Cek .kdbx")
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { showEncryptExportDialog = true }, modifier = Modifier.weight(1f).testTag("vault_export_enc_btn")) {
                            Text("Ekspor Terenkripsi")
                        }
                        OutlinedButton(onClick = onExportPaperBackup, modifier = Modifier.weight(1f).testTag("vault_export_paper_btn")) {
                            Text("Cadangan Kertas")
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            plainAckChecked = false
                            plainMasterInput = ""
                            plainError = null
                            showPlainExportDialog = true
                        },
                        modifier = Modifier.fillMaxWidth().testTag("vault_export_plain_btn")
                    ) { Text("Ekspor CSV Teks Polos (Perlu Konfirmasi Ganda)") }
                }
            }
        }

        // Passkeys
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Fingerprint, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Passkey Lokal (${state.passkeys.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        }
                        TextButton(onClick = onExportPasskeys) { Text("Ekspor") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(pkDomain, { pkDomain = it }, label = { Text("Domain (RP ID)") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(pkUser, { pkUser = it }, label = { Text("Akun") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Button(
                        onClick = {
                            if (pkDomain.isNotBlank() && pkUser.isNotBlank()) {
                                onCreatePasskey(pkDomain, pkUser)
                                pkDomain = ""; pkUser = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("vault_add_passkey_btn")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Text("  Buat Passkey Lokal")
                    }
                    state.passkeys.forEach { pk ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("${pk.rpId} — ${pk.username}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text("ID: ${pk.credentialIdHex.take(16)}… • UV: ${if (pk.userVerificationRequired) "Wajib" else "Opsional"}", style = MaterialTheme.typography.bodySmall, fontFamily = MonoFontFamily)
                            }
                            IconButton(onClick = { onRemovePasskey(pk.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Hapus passkey")
                            }
                        }
                    }
                }
            }
        }

        // Client Certs
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Badge, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Sertifikat Klien (.p12/.pfx)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(onClick = onPickClientCert, modifier = Modifier.fillMaxWidth().testTag("vault_pick_cert_btn")) {
                        Text("Impor Berkas Sertifikat (.p12 / .pfx)")
                    }
                    val now = System.currentTimeMillis()
                    state.clientCerts.forEach { c ->
                        val daysLeft = ((c.expiresAtMs - now) / 86_400_000L)
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(c.alias, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    "SHA-256: ${c.sha256Fingerprint.take(16)}… • Sisa $daysLeft hari",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (daysLeft <= 30) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onRemoveClientCert(c.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Hapus sertifikat")
                            }
                        }
                    }
                }
            }
        }

        // SSH Keys
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Terminal, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Pemeriksa Kunci Publik SSH", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedTextField(sshLabel, { sshLabel = it }, label = { Text("Label Kunci") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(sshPub, { sshPub = it }, label = { Text("Kunci Publik (ssh-ed25519 / ssh-rsa ...)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedButton(onClick = {
                        if (sshPub.isNotBlank()) {
                            onAddSshKey(sshLabel, sshPub)
                            sshLabel = ""; sshPub = ""
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text("Hitung Sidik Jari SHA-256") }
                    state.sshKeys.forEach { k ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("${k.label} (${k.algorithm})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(k.fingerprintSha256, style = MaterialTheme.typography.bodySmall, fontFamily = MonoFontFamily)
                            }
                            IconButton(onClick = { onRemoveSshKey(k.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Hapus kunci SSH")
                            }
                        }
                    }
                }
            }
        }

        // Self-Test
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.HealthAndSafety, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Uji Mandiri Kesehatan Brankas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                    Button(onClick = onRunHealthCheck, modifier = Modifier.fillMaxWidth().testTag("vault_self_test_btn")) {
                        Text("Jalankan Diagnostik Kriptografi")
                    }
                    state.healthChecks.forEach { hc ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                if (hc.passed) Icons.Filled.CheckCircle else Icons.Filled.Error,
                                contentDescription = null,
                                tint = if (hc.passed) WbSuccess else MaterialTheme.colorScheme.error
                            )
                            Column {
                                Text(hc.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(hc.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }

    if (showEncryptExportDialog) {
        AlertDialog(
            onDismissRequest = { showEncryptExportDialog = false },
            title = { Text("Ekspor Brankas Terenkripsi") },
            text = {
                OutlinedTextField(
                    value = encExportPass,
                    onValueChange = { encExportPass = it },
                    label = { Text("Kata sandi arsip cadangan (min 8 karakter)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = encExportPass.length >= 8,
                    onClick = {
                        onExportEncryptedVault(encExportPass)
                        encExportPass = ""
                        showEncryptExportDialog = false
                    }
                ) { Text("Ekspor") }
            },
            dismissButton = { TextButton(onClick = { showEncryptExportDialog = false }) { Text("Batal") } }
        )
    }

    if (showPlainExportDialog) {
        AlertDialog(
            onDismissRequest = { showPlainExportDialog = false },
            title = { Text("Peringatan Keamanan: Teks Polos") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Berkas CSV teks polos dapat dibaca oleh siapa pun tanpa enkripsi. Hanya lanjutkan jika benar-benar diperlukan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = plainAckChecked, onCheckedChange = { plainAckChecked = it })
                        Text("Saya memahami risiko berkas tidak terenkripsi.", style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedTextField(
                        value = plainMasterInput,
                        onValueChange = { plainMasterInput = it },
                        label = { Text("Verifikasi kata sandi utama") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    plainError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(
                    enabled = plainAckChecked && plainMasterInput.isNotBlank(),
                    onClick = {
                        onExportPlainCsvConfirmed(plainMasterInput) { ok ->
                            if (ok) {
                                plainMasterInput = ""
                                showPlainExportDialog = false
                            } else {
                                plainError = "Kata sandi utama salah."
                            }
                        }
                    }
                ) { Text("Konfirmasi Ekspor") }
            },
            dismissButton = { TextButton(onClick = { showPlainExportDialog = false }) { Text("Batal") } }
        )
    }
}

@Composable
private fun AuditBadge(label: String, value: String, warn: Boolean = false) {
    Surface(
        color = if (warn) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.small
    ) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}
