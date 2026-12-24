package com.example.tabs.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BrowserWindow
import com.example.data.SavedSession
import com.example.data.TabGroup
import com.example.data.TabItem
import com.example.data.TileLayout
import com.example.data.Workspace
import com.example.tabs.domain.PowerTabEngine
import com.example.tabs.domain.PowerTabUiState
import com.example.tabs.domain.SessionDiffSummary
import com.example.tabs.domain.SplitDirection

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SessionWindowSplitPanel(
    powerState: PowerTabUiState,
    allTabs: List<TabItem>,
    windowTabs: List<TabItem>,
    windows: List<BrowserWindow>,
    activeWindowId: String,
    workspaces: List<Workspace>,
    activeWorkspaceId: String,
    groups: List<TabGroup>,
    savedSessions: List<SavedSession>,
    tileLayout: TileLayout,
    activeTab: TabItem?,
    viewModel: PowerTabViewModel,
    onSetTileLayout: (TileLayout) -> Unit,
    onSwapSplitPanes: () -> Unit,
    onDetachSplitPane: (String) -> Unit,
    onTileActiveStack: () -> Unit,
    onMergeAllWindows: () -> Unit,
    onMoveActiveTabToWindow: (String) -> Unit,
    onRestoreTabsJson: (String, Boolean) -> Unit,
    onLaunchTemplateUrls: (List<String>, String) -> Unit,
    onImportUrlTextList: (String) -> Unit,
    onExportSessionText: (String, String) -> Unit
) {
    var diffTarget by remember { mutableStateOf<Pair<String, SessionDiffSummary>?>(null) }
    var templateName by remember { mutableStateOf("") }
    var importUrlsText by remember { mutableStateOf("") }
    var prefixText by remember(powerState.settings.windowTitlePrefix) { mutableStateOf(powerState.settings.windowTitlePrefix) }
    var suffixText by remember(powerState.settings.windowTitleSuffix) { mutableStateOf(powerState.settings.windowTitleSuffix) }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // 1. Split Screen Studio
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(12.dp)) {
                Text("Split Screen & Tata Panel Jendela", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = tileLayout == TileLayout.SINGLE,
                        onClick = { onSetTileLayout(TileLayout.SINGLE) },
                        label = { Text("Tunggal") }
                    )
                    FilterChip(
                        selected = tileLayout == TileLayout.SPLIT_2 && powerState.settings.splitDirection == SplitDirection.VERTICAL_COLUMNS,
                        onClick = {
                            viewModel.updateSettings { it.copy(splitDirection = SplitDirection.VERTICAL_COLUMNS) }
                            onSetTileLayout(TileLayout.SPLIT_2)
                        },
                        label = { Text("Split 2 Kiri–Kanan") }
                    )
                    FilterChip(
                        selected = tileLayout == TileLayout.SPLIT_2 && powerState.settings.splitDirection == SplitDirection.HORIZONTAL_ROWS,
                        onClick = {
                            viewModel.updateSettings { it.copy(splitDirection = SplitDirection.HORIZONTAL_ROWS) }
                            onSetTileLayout(TileLayout.SPLIT_2)
                        },
                        label = { Text("Split Atas–Bawah") },
                        modifier = Modifier.testTag("btn_split_horizontal")
                    )
                    FilterChip(
                        selected = tileLayout == TileLayout.SPLIT_4,
                        onClick = {
                            viewModel.updateSettings { it.copy(splitDirection = SplitDirection.GRID_2X2) }
                            onSetTileLayout(TileLayout.SPLIT_4)
                        },
                        label = { Text("Kisi 2×2 (4 Layar)") },
                        modifier = Modifier.testTag("btn_split_grid_2x2")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilledTonalButton(
                        onClick = onSwapSplitPanes,
                        enabled = tileLayout != TileLayout.SINGLE,
                        modifier = Modifier.weight(1f).testTag("btn_swap_split")
                    ) {
                        Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Tukar Panel", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { activeTab?.let { onDetachSplitPane(it.id) } },
                        enabled = tileLayout != TileLayout.SINGLE && activeTab != null,
                        modifier = Modifier.weight(1f).testTag("btn_detach_split")
                    ) {
                        Icon(Icons.Filled.CallSplit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Lepas ke Tab", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                OutlinedButton(onClick = onTileActiveStack, modifier = Modifier.fillMaxWidth()) {
                    Text("Split Semua Tab dalam Tumpukan Aktif")
                }
            }
        }

        // 2. Window Management, Pop-out Minimal, Merge, Title Prefix/Suffix & Z-Order
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(12.dp)) {
                Text("Jendela, Pop-Out Minimal & Urutan Z-Order", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("${windows.size} jendela terbuka • Z-Order aktif: ${powerState.windowZOrder.size} riwayat fokus", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilledTonalButton(
                        onClick = onMergeAllWindows,
                        enabled = windows.size > 1,
                        modifier = Modifier.weight(1f).testTag("btn_merge_windows")
                    ) {
                        Icon(Icons.Filled.MergeType, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Gabung Semua Jendela", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Mode Jendela Minimalis (Pop-Out)", style = MaterialTheme.typography.bodyMedium)
                        Text("Sembunyikan bilah tab & toolbar agar fokus seperti aplikasi mandiri", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = powerState.settings.popOutMinimalMode,
                        onCheckedChange = { v -> viewModel.updateSettings { it.copy(popOutMinimalMode = v) } },
                        modifier = Modifier.testTag("switch_popout_minimal")
                    )
                }
                if (windows.size > 1) {
                    Text("Pindahkan Tab Aktif ke Jendela:", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        windows.filter { it.id != activeWindowId }.forEach { w ->
                            OutlinedButton(onClick = { onMoveActiveTabToWindow(w.id) }) {
                                Text(w.name)
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = prefixText,
                        onValueChange = {
                            prefixText = it
                            viewModel.updateSettings { s -> s.copy(windowTitlePrefix = it) }
                        },
                        label = { Text("Awalan Judul Jendela") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = suffixText,
                        onValueChange = {
                            suffixText = it
                            viewModel.updateSettings { s -> s.copy(windowTitleSuffix = it) }
                        },
                        label = { Text("Akhiran Judul") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 3. Session Snapshot History (10), Diff Viewer, Merge & Health Check
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(12.dp)) {
                Text("Snapshot Sesi & Pemeriksa Integritas", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { viewModel.captureSessionSnapshot(allTabs, "Snapshot Manual") },
                        modifier = Modifier.weight(1f).testTag("btn_capture_snapshot")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Ambil Snapshot")
                    }
                    FilledTonalButton(
                        onClick = {
                            viewModel.runSessionHealthCheck(
                                tabs = allTabs,
                                windowIds = windows.map { it.id }.toSet(),
                                workspaces = workspaces,
                                groups = groups,
                                sessionsJson = savedSessions.map { it.tabsJson }
                            )
                        },
                        modifier = Modifier.weight(1f).testTag("btn_health_check")
                    ) {
                        Icon(Icons.Filled.HealthAndSafety, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Cek Integritas")
                    }
                }
                powerState.lastHealthReport?.let { rep ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (rep.isHealthy) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(rep.summaryMessage, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Gabungkan Sesi saat Memulihkan", style = MaterialTheme.typography.bodyMedium)
                        Text("Tambahkan ke tab terbuka alih-alih mengganti tab aktif", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = powerState.settings.mergeSessionOnOpen,
                        onCheckedChange = { v -> viewModel.updateSettings { it.copy(mergeSessionOnOpen = v) } }
                    )
                }

                HorizontalDivider()
                Text("10 Riwayat Snapshot Otomatis:", style = MaterialTheme.typography.labelMedium)
                if (powerState.snapshots.isEmpty()) {
                    Text("Belum ada snapshot sesi. Ketuk Ambil Snapshot untuk menyimpan.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    powerState.snapshots.forEach { snap ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(snap.label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Text("${snap.tabCount} tab tersimpan", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = {
                                diffTarget = snap.label to PowerTabEngine.computeSessionDiff(allTabs, snap.tabsJson)
                            }) { Text("Diff") }
                            TextButton(onClick = {
                                onRestoreTabsJson(snap.tabsJson, powerState.settings.mergeSessionOnOpen)
                            }) { Text("Pulihkan") }
                        }
                    }
                }

                if (savedSessions.isNotEmpty()) {
                    HorizontalDivider()
                    Text("Bandingkan Diff dengan Sesi Tersimpan:", style = MaterialTheme.typography.labelMedium)
                    savedSessions.take(5).forEach { sess ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text("${sess.name} (${sess.tabCount} tab)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            TextButton(onClick = {
                                diffTarget = sess.name to PowerTabEngine.computeSessionDiff(allTabs, sess.tabsJson)
                            }) { Text("Lihat Diff") }
                            TextButton(onClick = {
                                onRestoreTabsJson(sess.tabsJson, powerState.settings.mergeSessionOnOpen)
                            }) { Text("Buka") }
                        }
                    }
                }
            }
        }

        // 4. Named Session Templates & Text Import / HTML-Markdown-JSON Export
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(12.dp)) {
                Text("Templat Sesi, Impor Daftar URL & Ekspor", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = templateName,
                        onValueChange = { templateName = it },
                        label = { Text("Nama Templat Baru (mis. Rapat Senin)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = {
                        viewModel.saveNamedTemplate(templateName, windowTabs, activeWorkspaceId)
                        templateName = ""
                    }) { Text("Simpan") }
                }
                powerState.templates.forEach { tpl ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tpl.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("${tpl.urls.size} tautan siap buka", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onLaunchTemplateUrls(tpl.urls, tpl.workspaceId) }) {
                            Icon(Icons.Filled.OpenInNew, contentDescription = "Buka templat ${tpl.name}")
                        }
                        IconButton(onClick = { viewModel.deleteTemplate(tpl.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Hapus templat ${tpl.name}")
                        }
                    }
                }

                HorizontalDivider()
                OutlinedTextField(
                    value = importUrlsText,
                    onValueChange = { importUrlsText = it },
                    label = { Text("Tempel Daftar URL atau Teks Berisi Banyak Tautan") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onImportUrlTextList(importUrlsText)
                        importUrlsText = ""
                    },
                    enabled = importUrlsText.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Buka Semua Tautan dari Teks")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { onExportSessionText("HTML", "wbroser_session.html") }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Ekspor HTML")
                    }
                    OutlinedButton(onClick = { onExportSessionText("MD", "wbroser_session.md") }, modifier = Modifier.weight(1f)) {
                        Text("Markdown")
                    }
                    OutlinedButton(onClick = { onExportSessionText("JSON", "wbroser_session.json") }, modifier = Modifier.weight(1f)) {
                        Text("JSON")
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    diffTarget?.let { (label, diff) ->
        AlertDialog(
            onDismissRequest = { diffTarget = null },
            title = { Text("Perbandingan Sesi: $label") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Tidak berubah: ${diff.unchangedCount} tab", style = MaterialTheme.typography.bodySmall)
                    Text("Ditambahkan (${diff.addedUrls.size}):", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                    diff.addedUrls.take(5).forEach { (t, _) ->
                        Text("+ $t", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text("Tidak ada di cadangan (${diff.removedUrls.size}):", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                    diff.removedUrls.take(5).forEach { (t, _) ->
                        Text("- $t", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { diffTarget = null }) { Text("Tutup") } }
        )
    }
}
