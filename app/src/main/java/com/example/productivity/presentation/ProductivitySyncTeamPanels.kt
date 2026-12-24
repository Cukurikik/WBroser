package com.example.productivity.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.data.BookmarkItem
import com.example.data.TabItem
import com.example.productivity.data.launchInteractiveGoogleSignIn
import com.example.productivity.data.signOutGoogleAccount
import com.example.productivity.domain.EnterprisePolicyState
import com.example.productivity.domain.ProductivityState
import com.example.productivity.domain.SyncMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProductivitySyncTeamPanel(
    prodState: ProductivityState,
    tabs: List<TabItem>,
    bookmarks: List<BookmarkItem>,
    activeTab: TabItem?,
    viewModel: ProductivityViewModel,
    onOpenUrl: (String) -> Unit,
    onCopyText: (String) -> Unit,
    onExportEncryptedBackup: (passphrase: String) -> Unit,
    onImportEncryptedBackup: (passphrase: String) -> Unit,
    onImportBrowserBookmarks: () -> Unit,
    onOpenQrPairing: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var authBusy by remember { mutableStateOf(false) }

    var lanPeerInput by remember(prodState.lanPeerAddress) { mutableStateOf(prodState.lanPeerAddress) }
    var selfEndpointInput by remember(prodState.selfHostedEndpoint) { mutableStateOf(prodState.selfHostedEndpoint) }
    var selfTokenInput by remember(prodState.selfHostedToken) { mutableStateOf(prodState.selfHostedToken) }
    var dropText by remember { mutableStateOf("") }
    var wsName by remember { mutableStateOf("") }
    var wsDesc by remember { mutableStateOf("") }
    var inviteUidInput by remember { mutableStateOf("") }
    var backupPassphrase by remember { mutableStateOf("") }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // 1. Account Sync Gate (801) - Google Sign-In via CredentialManager
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CloudDone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Akun Sinkronisasi Lintas Perangkat", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                }
                if (prodState.signedInUid.isNullOrBlank()) {
                    Text(
                        "Masuk dengan akun Google untuk menyinkronkan bookmark, catatan, tugas, papan klip cloud, dan Workspace Tim secara terenkripsi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            authBusy = true
                            launchInteractiveGoogleSignIn(
                                context = context,
                                credentialManager = credentialManager,
                                scope = scope,
                                onSuccess = {
                                    authBusy = false
                                    viewModel.showBanner("Berhasil masuk sebagai ${it?.email ?: "Pengguna"}")
                                },
                                onCancelled = { authBusy = false },
                                onError = { msg ->
                                    authBusy = false
                                    viewModel.showBanner(msg)
                                }
                            )
                        },
                        enabled = !authBusy,
                        modifier = Modifier.fillMaxWidth().testTag("google_signin_sync_button")
                    ) {
                        if (authBusy) {
                            CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Masuk dengan Google (Cloud Sync)")
                        }
                    }
                } else {
                    Text(
                        "${prodState.signedInName ?: "Pengguna"} • ${prodState.signedInEmail.orEmpty()}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        "UID: ${prodState.signedInUid.take(12)}... • Terakhir sinkron: ${
                            if (prodState.lastSyncTimestamp > 0L) SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(prodState.lastSyncTimestamp)) else "Belum pernah"
                        }",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.runSyncNow(tabs, bookmarks) },
                            enabled = !prodState.isSyncing,
                            modifier = Modifier.weight(1f).testTag("sync_now_button")
                        ) {
                            Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (prodState.isSyncing) "Menyinkronkan..." else "Sinkron Sekarang")
                        }
                        OutlinedButton(
                            onClick = {
                                signOutGoogleAccount(credentialManager, scope) {
                                    viewModel.showBanner("Keluar dari akun Cloud Sync")
                                }
                            }
                        ) {
                            Icon(Icons.Filled.Logout, contentDescription = "Keluar akun", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Keluar")
                        }
                    }
                }
            }
        }

        // 2. Sync Mode (801 Cloud / 803 P2P LAN / 804 Self-Hosted) & Selective Categories (802)
        Text("Mode & Kategori Sinkronisasi Selektif", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            SyncMode.entries.forEach { m ->
                FilterChip(
                    selected = prodState.syncMode == m,
                    onClick = { viewModel.setSyncMode(m) },
                    label = { Text(m.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        val sel = prodState.selectiveSync
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            FilterChip(selected = sel.bookmarks, onClick = { viewModel.updateSelectiveSync(sel.copy(bookmarks = !sel.bookmarks)) }, label = { Text("Bookmark") })
            FilterChip(selected = sel.openTabs, onClick = { viewModel.updateSelectiveSync(sel.copy(openTabs = !sel.openTabs)) }, label = { Text("Tab") })
            FilterChip(selected = sel.passwords, onClick = { viewModel.updateSelectiveSync(sel.copy(passwords = !sel.passwords)) }, label = { Text("Sandi") })
            FilterChip(selected = sel.notesAndTasks, onClick = { viewModel.updateSelectiveSync(sel.copy(notesAndTasks = !sel.notesAndTasks)) }, label = { Text("Catatan") })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            FilterChip(selected = sel.history, onClick = { viewModel.updateSelectiveSync(sel.copy(history = !sel.history)) }, label = { Text("Riwayat") })
            FilterChip(selected = sel.extensions, onClick = { viewModel.updateSelectiveSync(sel.copy(extensions = !sel.extensions)) }, label = { Text("Ekstensi") })
            FilterChip(selected = sel.settings, onClick = { viewModel.updateSelectiveSync(sel.copy(settings = !sel.settings)) }, label = { Text("Setelan") })
        }

        when (prodState.syncMode) {
            SyncMode.P2P_LAN -> {
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Wifi, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("P2P Wi-Fi LAN Sync Tanpa Akun", style = MaterialTheme.typography.titleSmall)
                        }
                        Text(
                            "Alamat perangkat ini: ${prodState.lanIpAddress}:${prodState.lanPort}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    viewModel.toggleLanSyncServer(tabs, bookmarks) { raw ->
                                        viewModel.importFullStateJson(raw) { _ -> }
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (prodState.lanServerRunning) "Matikan Server LAN" else "Aktifkan Server LAN")
                            }
                            OutlinedButton(onClick = onOpenQrPairing) {
                                Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("QR")
                            }
                        }
                        OutlinedTextField(
                            value = lanPeerInput,
                            onValueChange = {
                                lanPeerInput = it
                                viewModel.updateLanPeerAddress(it)
                            },
                            label = { Text("IP:Port Perangkat Tujuan (contoh 192.168.1.10:8765)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(onClick = { viewModel.runSyncNow(tabs, bookmarks) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Kirim Paket P2P ke Perangkat Tujuan")
                        }
                    }
                }
            }
            SyncMode.SELF_HOSTED -> {
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Dns, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Self-Hosted Sync Server", style = MaterialTheme.typography.titleSmall)
                        }
                        OutlinedTextField(
                            value = selfEndpointInput,
                            onValueChange = { selfEndpointInput = it },
                            label = { Text("Endpoint URL Server (https://sync.domain.anda/api)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = selfTokenInput,
                            onValueChange = { selfTokenInput = it },
                            label = { Text("Bearer Token (opsional)") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { viewModel.updateSelfHostedConfig(selfEndpointInput, selfTokenInput) }, modifier = Modifier.weight(1f)) {
                                Text("Simpan Endpoint")
                            }
                            Button(onClick = {
                                viewModel.updateSelfHostedConfig(selfEndpointInput, selfTokenInput)
                                viewModel.runSyncNow(tabs, bookmarks)
                            }, modifier = Modifier.weight(1f)) {
                                Text("Push ke Server")
                            }
                        }
                    }
                }
            }
            SyncMode.CLOUD_ACCOUNT -> Unit
        }

        HorizontalDivider()

        // 3. Cross-Device Clipboard Sync & Drop Transfer (819, 820)
        Text("Cloud Clipboard & Drop Transfer Lintas Perangkat", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = dropText,
                onValueChange = { dropText = it },
                label = { Text("Teks atau tautan untuk Drop ke perangkat lain") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(onClick = {
                val content = dropText.ifBlank { activeTab?.url.orEmpty() }
                val kind = if (content.startsWith("http")) "DROP_LINK" else "CLIPBOARD"
                viewModel.pushCloudClipboardOrDrop(content, kind, activeTab?.displayTitle)
                dropText = ""
            }) {
                Icon(Icons.Filled.Send, contentDescription = "Kirim", modifier = Modifier.size(16.dp))
            }
        }
        activeTab?.takeIf { it.url.startsWith("http") }?.let { tab ->
            OutlinedButton(
                onClick = { viewModel.pushCloudClipboardOrDrop(tab.url, "DROP_LINK", tab.displayTitle) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Kirim Tab Aktif \"${tab.displayTitle.take(28)}\" ke Perangkat Lain")
            }
        }
        prodState.clipboardHistory.take(5).forEach { clip ->
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(clip.title ?: clip.kind, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(clip.content, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                    }
                    if (clip.content.startsWith("http")) {
                        IconButton(onClick = { onOpenUrl(clip.content) }) {
                            Icon(Icons.Filled.OpenInBrowser, contentDescription = "Buka tautan")
                        }
                    }
                    IconButton(onClick = { onCopyText(clip.content) }) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Salin")
                    }
                    IconButton(onClick = { viewModel.deleteCloudClipboardItem(clip.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Hapus")
                    }
                }
            }
        }

        HorizontalDivider()

        // 4. Shared Workspaces for Teams (825, 864)
        Text("Shared Workspaces & Bookmark Tim Kolaboratif", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = wsName, onValueChange = { wsName = it }, label = { Text("Nama Workspace Tim") }, modifier = Modifier.weight(1f), singleLine = true)
            OutlinedTextField(value = wsDesc, onValueChange = { wsDesc = it }, label = { Text("Deskripsi") }, modifier = Modifier.weight(1f), singleLine = true)
        }
        Button(
            onClick = {
                viewModel.createSharedWorkspace(wsName.ifBlank { "Workspace Tim" }, wsDesc, tabs, bookmarks)
                wsName = ""; wsDesc = ""
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.GroupAdd, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Bagikan Tab & Bookmark ke Cloud Team Workspace")
        }
        prodState.sharedWorkspaces.forEach { ws ->
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ws.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("${ws.memberUids.size} anggota • ${ws.description.ifBlank { "Workspace kolaboratif" }}", style = MaterialTheme.typography.labelSmall)
                        }
                        IconButton(onClick = { viewModel.deleteSharedWorkspace(ws.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Hapus workspace")
                        }
                    }
                    ws.tabsSummary.lines().filter { it.contains("|") }.take(3).forEach { row ->
                        val parts = row.split("|", limit = 2)
                        Text(
                            "• ${parts[0]}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { onOpenUrl(parts[1]) }.padding(vertical = 4.dp)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = inviteUidInput,
                            onValueChange = { inviteUidInput = it },
                            label = { Text("UID anggota baru") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = {
                            viewModel.inviteMemberToSharedWorkspace(ws, inviteUidInput)
                            inviteUidInput = ""
                        }) { Text("Undang") }
                    }
                }
            }
        }

        HorizontalDivider()

        // 5. Encrypted Profile Backup (.wbprofile), Migration & Sync Diagnostics (881-884)
        Text("Cadangan Terenkripsi (.wbprofile) & Migrasi Browser", style = MaterialTheme.typography.labelLarge)
        OutlinedTextField(
            value = backupPassphrase,
            onValueChange = { backupPassphrase = it },
            label = { Text("Kata Sandi Enkripsi AES-256 (untuk ekspor/impor)") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { onExportEncryptedBackup(backupPassphrase.ifBlank { "wbroser-sync" }) },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Ekspor Profil")
            }
            OutlinedButton(
                onClick = { onImportEncryptedBackup(backupPassphrase.ifBlank { "wbroser-sync" }) },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Pulihkan Profil")
            }
        }
        OutlinedButton(onClick = onImportBrowserBookmarks, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Impor Bookmark Chrome / Firefox / Edge (JSON / HTML)")
        }

        // Enterprise Policies (864-865)
        Text("Kebijakan Organisasi & Tim (${prodState.enterprisePolicy.organizationName})", style = MaterialTheme.typography.labelLarge)
        val ep = prodState.enterprisePolicy
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("Wajibkan HTTPS-Only Tim", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
            Switch(checked = ep.enforceHttpsOnly, onCheckedChange = { viewModel.updateEnterprisePolicy(ep.copy(enforceHttpsOnly = it)) })
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("Nonaktifkan Mode Penyamaran", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
            Switch(checked = ep.disableIncognito, onCheckedChange = { viewModel.updateEnterprisePolicy(ep.copy(disableIncognito = it)) })
        }

        // Offline Queue & Sync Logs (881-882)
        if (prodState.offlineQueue.isNotEmpty() || prodState.syncLogs.isNotEmpty()) {
            Text(
                "Diagnostik Sinkronisasi (${prodState.offlineQueue.size} antrean offline)",
                style = MaterialTheme.typography.labelLarge
            )
            prodState.syncLogs.take(4).forEach { log ->
                Text(
                    "[${log.channel}] ${log.message}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (log.success) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                )
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
