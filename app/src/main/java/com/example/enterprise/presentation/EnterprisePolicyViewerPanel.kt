package com.example.enterprise.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.enterprise.domain.EnterpriseEngine
import com.example.enterprise.domain.EnterprisePolicyConfig
import com.example.enterprise.domain.EnterpriseUiState
import com.example.enterprise.domain.PolicyPrecedence
import com.example.ui.theme.MonoFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun EnterprisePolicyViewerPanel(
    state: EnterpriseUiState,
    onUpdateConfig: ((EnterprisePolicyConfig) -> EnterprisePolicyConfig) -> Unit,
    onReloadPolicies: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onAddManagedBookmark: (String, String) -> Unit,
    onRemoveManagedBookmark: (String) -> Unit,
    onLockSessionNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = state.config
    var filterQuery by remember { mutableStateOf("") }
    var showAddBmDialog by remember { mutableStateOf(false) }

    val policyRows = remember(c, filterQuery) {
        val all = EnterpriseEngine.resolvePolicyRows(c)
        if (filterQuery.isBlank()) all
        else all.filter {
            it.title.contains(filterQuery, true) ||
                it.key.contains(filterQuery, true) ||
                it.value.contains(filterQuery, true)
        }
    }
    val lastSyncLabel = remember(state.lastSyncedAtMs) {
        if (state.lastSyncedAtMs <= 0L) "Belum disinkronkan"
        else SimpleDateFormat("dd MMM HH:mm:ss", Locale.getDefault()).format(Date(state.lastSyncedAtMs))
    }

    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Managed Organization Banner Preview & Reload
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ManagedOrganizationBanner(
                        organizationName = c.organizationName,
                        onOpenPolicyViewer = {}
                    )
                    Text(
                        "Sinkronisasi terakhir: $lastSyncLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onReloadPolicies,
                            modifier = Modifier.weight(1f).testTag("reload_policies_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Muat Ulang", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onOpenUrl(c.itHelpdeskUrl) },
                            modifier = Modifier.weight(1f).testTag("open_it_helpdesk_button")
                        ) {
                            Icon(Icons.Filled.OpenInBrowser, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Helpdesk IT", maxLines = 1)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onLockSessionNow,
                            modifier = Modifier.weight(1f).testTag("lock_session_now_button")
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Kunci Sesi", maxLines = 1)
                        }
                    }
                }
            }
        }

        // Organization identity & broadcast controls
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Identitas & Pengumuman Organisasi",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = c.organizationName,
                        onValueChange = { v -> onUpdateConfig { it.copy(organizationName = v) } },
                        label = { Text("Nama Organisasi") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = c.managedContactEmail,
                        onValueChange = { v -> onUpdateConfig { it.copy(managedContactEmail = v) } },
                        label = { Text("Email Kontak Tim IT") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = c.itHelpdeskUrl,
                        onValueChange = { v -> onUpdateConfig { it.copy(itHelpdeskUrl = v) } },
                        label = { Text("Tautan Portal Helpdesk IT") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = c.emergencyBroadcast,
                        onValueChange = { v -> onUpdateConfig { it.copy(emergencyBroadcast = v) } },
                        label = { Text("Pengumuman Darurat Global (opsional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("emergency_broadcast_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Pita Status Terkelola", style = MaterialTheme.typography.bodyMedium)
                            Text("Tampilkan 'Dikelola oleh organisasi Anda'", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = c.managedBannerEnabled,
                            onCheckedChange = { v -> onUpdateConfig { it.copy(managedBannerEnabled = v) } },
                            modifier = Modifier.testTag("toggle_managed_banner")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Lencana Visual Profil Kerja", style = MaterialTheme.typography.bodyMedium)
                            Text("Tampilkan label 'KERJA' di bilah atas", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = c.workProfileBadgeEnabled,
                            onCheckedChange = { v -> onUpdateConfig { it.copy(workProfileBadgeEnabled = v) } },
                            modifier = Modifier.testTag("toggle_work_profile_badge")
                        )
                    }
                    Text("Aturan Prioritas Konflik Kebijakan", style = MaterialTheme.typography.labelLarge)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        PolicyPrecedence.entries.forEach { prec ->
                            FilterChip(
                                selected = c.precedenceRule == prec,
                                onClick = { onUpdateConfig { it.copy(precedenceRule = prec) } },
                                label = { Text(prec.label) }
                            )
                        }
                    }
                }
            }
        }

        // Managed Bookmarks Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Bookmark Terkelola Perusahaan",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Tautan portal internal yang dilindungi admin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = { showAddBmDialog = true },
                    modifier = Modifier.testTag("add_managed_bookmark_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Tambah")
                }
            }
        }

        items(state.managedBookmarks, key = { it.id }) { bm ->
            Surface(
                shape = MaterialTheme.shapes.small,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Bookmark, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(bm.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(bm.url, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { onOpenUrl(bm.url) }) {
                        Icon(Icons.Filled.OpenInBrowser, contentDescription = "Buka portal")
                    }
                    IconButton(onClick = { onRemoveManagedBookmark(bm.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Hapus bookmark terkelola")
                    }
                }
            }
        }

        // Read-Only Policy Viewer Table
        item {
            Text(
                "Penampil Kebijakan Aktif (Hanya-Baca)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = filterQuery,
                onValueChange = { filterQuery = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text("Saring nama atau kunci kebijakan...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("policy_viewer_search")
            )
        }

        items(policyRows, key = { it.key }) { row ->
            Surface(
                shape = MaterialTheme.shapes.small,
                tonalElevation = 1.dp,
                color = if (row.locked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (row.locked) Icons.Filled.Lock else Icons.Filled.LockOpen,
                        contentDescription = if (row.locked) "Terkunci" else "Bebas",
                        tint = if (row.locked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(row.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(
                            "${row.key} • ${row.source.label}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = MonoFontFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Text(
                            row.value,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    if (showAddBmDialog) {
        var title by remember { mutableStateOf("") }
        var url by remember { mutableStateOf("https://") }
        AlertDialog(
            onDismissRequest = { showAddBmDialog = false },
            title = { Text("Tambah Bookmark Terkelola") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Nama portal") }, singleLine = true)
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Alamat URL") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddManagedBookmark(title, url)
                        showAddBmDialog = false
                    },
                    enabled = title.isNotBlank() && url.isNotBlank()
                ) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showAddBmDialog = false }) { Text("Batal") }
            }
        )
    }
}
