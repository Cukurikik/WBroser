package com.example.filesys.presentation

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.filesys.domain.ExplorerViewMode
import com.example.filesys.domain.FileSortField
import com.example.filesys.domain.FileSystemEngine
import com.example.filesys.domain.FileSystemUiState
import com.example.filesys.domain.LocalFileItem
import com.example.filesys.domain.PreviewKind
import com.example.filesys.domain.QuickPreviewPayload
import com.example.filesys.domain.SyncDiffStatus
import java.io.File

@Composable
fun LocalExplorerPanel(
    state: FileSystemUiState,
    viewModel: FileSystemViewModel,
    onPickSafDirectory: () -> Unit,
    onOpenInBrowserTab: (String) -> Unit,
    onOpenWithExternalApp: (String) -> Unit
) {
    val s = state.settings
    var showNewFileDialog by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var showBatchRenameDialog by remember { mutableStateOf(false) }
    var showZipDialog by remember { mutableStateOf(false) }
    var showSplitDialog by remember { mutableStateOf<String?>(null) }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // Local Bookmarks Strip
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            s.localBookmarks.forEach { bm ->
                FilterChip(
                    selected = state.leftPath == bm.path,
                    onClick = { viewModel.navigateLeft(bm.path) },
                    label = { Text(bm.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("local_bm_${bm.id}")
                )
            }
            OutlinedButton(
                onClick = { viewModel.addLocalBookmark(File(state.leftPath).name, state.leftPath) },
                modifier = Modifier.testTag("pin_local_folder_btn")
            ) {
                Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Sematkan")
            }
            OutlinedButton(
                onClick = onPickSafDirectory,
                modifier = Modifier.testTag("open_saf_folder_btn")
            ) {
                Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Folder Perangkat")
            }
        }

        // Toolbar controls: Back, Dual Pane, View Mode, Hidden Files, Open file:// index
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            IconButton(onClick = { viewModel.goUpLeft() }, modifier = Modifier.testTag("explorer_up_btn")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Naik ke folder induk")
            }
            Text(
                text = File(state.leftPath).name.ifBlank { state.leftPath },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    viewModel.updateSettings {
                        val next = if (it.explorerViewMode == ExplorerViewMode.LIST) ExplorerViewMode.GRID else ExplorerViewMode.LIST
                        it.copy(explorerViewMode = next)
                    }
                },
                modifier = Modifier.testTag("explorer_view_toggle")
            ) {
                Icon(
                    if (s.explorerViewMode == ExplorerViewMode.LIST) Icons.Filled.GridView else Icons.Filled.ViewList,
                    contentDescription = "Ubah tampilan daftar atau kisi"
                )
            }
            IconButton(
                onClick = { viewModel.updateSettings { it.copy(showHiddenFiles = !it.showHiddenFiles) } },
                modifier = Modifier.testTag("explorer_hidden_toggle")
            ) {
                Icon(
                    if (s.showHiddenFiles) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                    contentDescription = "Tampilkan file tersembunyi"
                )
            }
            IconButton(
                onClick = { onOpenInBrowserTab("file://${state.leftPath}") },
                modifier = Modifier.testTag("explorer_open_html_index")
            ) {
                Icon(Icons.Filled.OpenInBrowser, contentDescription = "Buka indeks direktori di tab browser")
            }
        }

        // Search & Filter + Dual Pane / Create actions
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = { viewModel.setSearchAndFilter(it, state.extensionFilter) },
                label = { Text("Cari nama file") },
                singleLine = true,
                modifier = Modifier.weight(1.6f).testTag("explorer_search_input")
            )
            OutlinedTextField(
                value = state.extensionFilter,
                onValueChange = { viewModel.setSearchAndFilter(state.searchQuery, it) },
                label = { Text("Ekstensi") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("explorer_ext_input")
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            FileSortField.entries.forEach { sf ->
                FilterChip(
                    selected = s.sortField == sf,
                    onClick = { viewModel.setSort(sf) },
                    label = {
                        val arrow = if (s.sortField == sf) (if (s.sortAscending) " ↑" else " ↓") else ""
                        Text("${sf.label}$arrow")
                    }
                )
            }
            FilterChip(
                selected = s.dualPaneEnabled,
                onClick = { viewModel.updateSettings { it.copy(dualPaneEnabled = !it.dualPaneEnabled) } },
                label = { Text("Dua Panel") }
            )
            OutlinedButton(onClick = { showNewFileDialog = true }, modifier = Modifier.testTag("explorer_new_file_btn")) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("File Teks")
            }
            OutlinedButton(onClick = { showNewFolderDialog = true }, modifier = Modifier.testTag("explorer_new_folder_btn")) {
                Icon(Icons.Filled.CreateNewFolder, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Folder")
            }
        }

        // Zero-Byte Download Detector Warning
        if (state.zeroByteFiles.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(10.dp)
                ) {
                    Text(
                        "Terdeteksi ${state.zeroByteFiles.size} file kosong (0 byte): ${state.zeroByteFiles.first().name}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { viewModel.deleteFileSafe(state.zeroByteFiles.first().path) }) {
                        Text("Bersihkan")
                    }
                }
            }
        }

        // Selection Batch Toolbar
        if (state.selectedPaths.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${state.selectedPaths.size} item dipilih",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { viewModel.clearSelection() }) { Text("Batal") }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        Button(onClick = { viewModel.copySelectedToRight(move = false) }) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Salin ke Kanan")
                        }
                        OutlinedButton(onClick = { viewModel.copySelectedToRight(move = true) }) {
                            Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Pindah")
                        }
                        OutlinedButton(onClick = { showZipDialog = true }) {
                            Icon(Icons.Filled.Archive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Buat ZIP")
                        }
                        OutlinedButton(onClick = { showBatchRenameDialog = true }) {
                            Icon(Icons.Filled.DriveFileRenameOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Ganti Nama")
                        }
                        if (state.selectedPaths.size == 2) {
                            OutlinedButton(onClick = { viewModel.compareTwoSelectedTextFiles() }) {
                                Icon(Icons.Filled.Compare, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Bandingkan")
                            }
                        }
                        if (state.selectedPaths.size == 1) {
                            val single = state.selectedPaths.first()
                            OutlinedButton(onClick = { showSplitDialog = single }) { Text("Pecah") }
                            if (Regex("\\.\\d{3}$").containsMatchIn(single)) {
                                OutlinedButton(onClick = { viewModel.joinLocalSplit(single) }) { Text("Gabung") }
                            }
                            OutlinedButton(onClick = { viewModel.computeHashesFromLocal(single) }) { Text("Hash") }
                        }
                    }
                }
            }
        }

        // File Explorer Body (Single or Dual-Pane Side-by-Side)
        if (s.dualPaneEnabled) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Panel Kiri: ${File(state.leftPath).name}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    FileItemsList(
                        items = state.leftItems,
                        viewMode = ExplorerViewMode.LIST,
                        selectedPaths = state.selectedPaths,
                        onTapItem = { viewModel.openQuickPreview(it) },
                        onToggleSelect = { viewModel.toggleSelection(it.path) },
                        onOpenExternal = { onOpenWithExternalApp(it.path) },
                        onDelete = { viewModel.deleteFileSafe(it.path) }
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Panel Kanan: ${File(state.rightPath).name}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        IconButton(onClick = { viewModel.runFolderSyncPreview() }) {
                            Icon(Icons.Filled.Sync, contentDescription = "Pratinjau sinkronisasi dua folder")
                        }
                    }
                    FileItemsList(
                        items = state.rightItems,
                        viewMode = ExplorerViewMode.LIST,
                        selectedPaths = emptySet(),
                        onTapItem = { if (it.isDirectory) viewModel.navigateRight(it.path) else viewModel.openQuickPreview(it) },
                        onToggleSelect = {},
                        onOpenExternal = { onOpenWithExternalApp(it.path) },
                        onDelete = { viewModel.deleteFileSafe(it.path) }
                    )
                }
            }
        } else {
            FileItemsList(
                items = state.leftItems,
                viewMode = s.explorerViewMode,
                selectedPaths = state.selectedPaths,
                onTapItem = { viewModel.openQuickPreview(it) },
                onToggleSelect = { viewModel.toggleSelection(it.path) },
                onOpenExternal = { onOpenWithExternalApp(it.path) },
                onDelete = { viewModel.deleteFileSafe(it.path) }
            )
        }

        // Folder Sync Preview Results
        if (state.syncDiffs.isNotEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Pratinjau Sinkronisasi Kiri ↔ Kanan (${state.syncDiffs.size})", style = MaterialTheme.typography.titleSmall)
                    state.syncDiffs.take(20).forEach { diff ->
                        val color = when (diff.status) {
                            SyncDiffStatus.IDENTICAL -> MaterialTheme.colorScheme.onSurfaceVariant
                            SyncDiffStatus.MODIFIED -> MaterialTheme.colorScheme.tertiary
                            else -> MaterialTheme.colorScheme.primary
                        }
                        Text(
                            "[${diff.status.label}] ${diff.relativePath}",
                            style = MaterialTheme.typography.bodySmall,
                            color = color
                        )
                    }
                }
            }
        }

        // Two-File Line Diff Preview
        if (state.fileDiffLines.isNotEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Perbandingan Baris File Lokal", style = MaterialTheme.typography.titleSmall)
                    state.fileDiffLines.take(40).forEach { d ->
                        val c = when (d.tag) {
                            '+' -> MaterialTheme.colorScheme.primary
                            '-' -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Text("${d.tag} ${d.text}", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall, color = c)
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }

    // Quick Preview & Text Scratchpad Editor Dialog
    state.quickPreview?.let { payload ->
        QuickPreviewDialog(
            payload = payload,
            onSaveText = { txt -> viewModel.saveEditedTextFile(payload.path, txt) },
            onConvertEol = { crlf -> viewModel.convertLineEndingsForPreview(payload.path, crlf) },
            onConvertCharset = { cs -> viewModel.convertEncodingToUtf8(payload.path, cs) },
            onOpenInTab = { onOpenInBrowserTab("file://${payload.path}") },
            onOpenExternal = { onOpenWithExternalApp(payload.path) },
            onInspectArchive = { viewModel.inspectArchiveLocal(payload.path) },
            onDismiss = { viewModel.dismissQuickPreview() }
        )
    }

    if (showNewFileDialog) {
        var name by remember { mutableStateOf("catatan.md") }
        var body by remember { mutableStateOf("# Catatan Lokal\n") }
        AlertDialog(
            onDismissRequest = { showNewFileDialog = false },
            title = { Text("Buat Berkas Teks Lokal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama berkas (.txt, .md, .json)") }, singleLine = true)
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Isi berkas") }, minLines = 4)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.createTextFileInLeft(name, body)
                    showNewFileDialog = false
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showNewFileDialog = false }) { Text("Batal") } }
        )
    }

    if (showNewFolderDialog) {
        var fname by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text("Buat Folder Baru") },
            text = {
                OutlinedTextField(value = fname, onValueChange = { fname = it }, label = { Text("Nama folder") }, singleLine = true)
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.createSubfolderInLeft(fname)
                    showNewFolderDialog = false
                }) { Text("Buat") }
            },
            dismissButton = { TextButton(onClick = { showNewFolderDialog = false }) { Text("Batal") } }
        )
    }

    if (showBatchRenameDialog) {
        var prefix by remember { mutableStateOf("") }
        var suffix by remember { mutableStateOf("") }
        var rxFind by remember { mutableStateOf("") }
        var rxRepl by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showBatchRenameDialog = false },
            title = { Text("Ganti Nama Massal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = prefix, onValueChange = { prefix = it }, label = { Text("Awalan (Prefix)") }, singleLine = true)
                    OutlinedTextField(value = suffix, onValueChange = { suffix = it }, label = { Text("Akhiran (Suffix)") }, singleLine = true)
                    OutlinedTextField(value = rxFind, onValueChange = { rxFind = it }, label = { Text("Pola Regex (opsional)") }, singleLine = true)
                    OutlinedTextField(value = rxRepl, onValueChange = { rxRepl = it }, label = { Text("Ganti Regex dengan") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.batchRenameSelected(prefix, suffix, rxFind, rxRepl)
                    showBatchRenameDialog = false
                }) { Text("Terapkan") }
            },
            dismissButton = { TextButton(onClick = { showBatchRenameDialog = false }) { Text("Batal") } }
        )
    }

    if (showZipDialog) {
        var zipName by remember { mutableStateOf("paket_unduhan.zip") }
        AlertDialog(
            onDismissRequest = { showZipDialog = false },
            title = { Text("Buat Arsip ZIP") },
            text = {
                OutlinedTextField(value = zipName, onValueChange = { zipName = it }, label = { Text("Nama arsip ZIP") }, singleLine = true)
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.zipSelectedFiles(zipName)
                    showZipDialog = false
                }) { Text("Kompres") }
            },
            dismissButton = { TextButton(onClick = { showZipDialog = false }) { Text("Batal") } }
        )
    }

    showSplitDialog?.let { pathToSplit ->
        var mbText by remember { mutableStateOf("10") }
        AlertDialog(
            onDismissRequest = { showSplitDialog = null },
            title = { Text("Pecah Berkas Besar") },
            text = {
                OutlinedTextField(
                    value = mbText,
                    onValueChange = { mbText = it.filter(Char::isDigit) },
                    label = { Text("Ukuran per pecahan (MB)") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.splitLocalFile(pathToSplit, mbText.toIntOrNull() ?: 10)
                    showSplitDialog = null
                }) { Text("Pecah") }
            },
            dismissButton = { TextButton(onClick = { showSplitDialog = null }) { Text("Batal") } }
        )
    }
}

@Composable
private fun FileItemsList(
    items: List<LocalFileItem>,
    viewMode: ExplorerViewMode,
    selectedPaths: Set<String>,
    onTapItem: (LocalFileItem) -> Unit,
    onToggleSelect: (LocalFileItem) -> Unit,
    onOpenExternal: (LocalFileItem) -> Unit,
    onDelete: (LocalFileItem) -> Unit
) {
    if (items.isEmpty()) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(20.dp)
            ) {
                Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(32.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Text("Folder kosong atau tidak ada kecocokan", style = MaterialTheme.typography.bodySmall)
            }
        }
        return
    }

    if (viewMode == ExplorerViewMode.GRID) {
        val rows = items.chunked(2)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    pair.forEach { item ->
                        val selected = item.path in selectedPaths
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clickable { onTapItem(item) }
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        if (item.isDirectory) Icons.Filled.Folder else Icons.Filled.Description,
                                        contentDescription = null,
                                        tint = if (item.isDirectory) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.weight(1f))
                                    IconButton(onClick = { onToggleSelect(item) }) {
                                        Icon(
                                            if (selected) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                                            contentDescription = "Pilih item"
                                        )
                                    }
                                }
                                Text(item.name, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    if (item.isDirectory) "${item.sizeBytes} item" else FileSystemEngine.formatBytes(item.sizeBytes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items.forEach { item ->
                val selected = item.path in selectedPaths
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clickable { onTapItem(item) }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        IconButton(onClick = { onToggleSelect(item) }) {
                            Icon(
                                if (selected) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                                contentDescription = "Pilih ${item.name}"
                            )
                        }
                        Icon(
                            if (item.isDirectory) Icons.Filled.Folder else Icons.Filled.Description,
                            contentDescription = null,
                            tint = if (item.isDirectory) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val sub = buildString {
                                append(if (item.isDirectory) "${item.sizeBytes} item" else FileSystemEngine.formatBytes(item.sizeBytes))
                                if (item.isSymlink) append(" • Symlink")
                                if (item.isHidden) append(" • Tersembunyi")
                            }
                            Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (!item.isDirectory) {
                            IconButton(onClick = { onOpenExternal(item) }) {
                                Icon(Icons.Filled.OpenInNew, contentDescription = "Buka dengan aplikasi luar", modifier = Modifier.size(18.dp))
                            }
                        }
                        IconButton(onClick = { onDelete(item) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Hapus ${item.name}", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickPreviewDialog(
    payload: QuickPreviewPayload,
    onSaveText: (String) -> Unit,
    onConvertEol: (Boolean) -> Unit,
    onConvertCharset: (String) -> Unit,
    onOpenInTab: () -> Unit,
    onOpenExternal: () -> Unit,
    onInspectArchive: () -> Unit,
    onDismiss: () -> Unit
) {
    var showHex by remember { mutableStateOf(payload.kind == PreviewKind.HEX_BINARY) }
    var editing by remember { mutableStateOf(false) }
    var editableText by remember(payload.path) {
        mutableStateOf(runCatching { File(payload.path).readText(Charsets.UTF_8) }.getOrDefault(payload.textContent))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(payload.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    if (payload.kind == PreviewKind.TEXT_CODE) {
                        FilterChip(selected = !showHex && !editing, onClick = { showHex = false; editing = false }, label = { Text("Kode") })
                        FilterChip(selected = editing, onClick = { editing = true; showHex = false }, label = { Text("Edit") })
                    }
                    if (payload.hexContent.isNotBlank()) {
                        FilterChip(selected = showHex, onClick = { showHex = true; editing = false }, label = { Text("Hex") })
                    }
                    OutlinedButton(onClick = onOpenInTab) { Text("Buka di Tab") }
                    OutlinedButton(onClick = onOpenExternal) { Text("Aplikasi Luar") }
                    val ext = File(payload.path).extension.lowercase()
                    if (ext in setOf("zip", "gz", "tar", "tgz", "bz2", "iso")) {
                        OutlinedButton(onClick = onInspectArchive) { Text("Isi Arsip") }
                    }
                }

                when {
                    editing -> {
                        OutlinedTextField(
                            value = editableText,
                            onValueChange = { editableText = it },
                            minLines = 8,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            Button(onClick = { onSaveText(editableText); editing = false }) { Text("Simpan") }
                            OutlinedButton(onClick = { onConvertEol(false) }) { Text("Ke LF") }
                            OutlinedButton(onClick = { onConvertEol(true) }) { Text("Ke CRLF") }
                            OutlinedButton(onClick = { onConvertCharset("ISO-8859-1") }) { Text("ISO-8859-1→UTF8") }
                            OutlinedButton(onClick = { onConvertCharset("Shift_JIS") }) { Text("Shift-JIS→UTF8") }
                        }
                    }
                    showHex -> {
                        Text(payload.hexContent, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                    }
                    payload.kind == PreviewKind.IMAGE && payload.imagePath != null -> {
                        val bmp = remember(payload.imagePath) { BitmapFactory.decodeFile(payload.imagePath) }
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = payload.title,
                                modifier = Modifier.fillMaxWidth().height(180.dp)
                            )
                        }
                        payload.exif?.let { ex ->
                            Text(
                                "Dimensi: ${ex.width}x${ex.height} • Kamera: ${ex.cameraMake} ${ex.cameraModel}\nGPS: ${ex.gpsLatLon.ifBlank { "Tidak ada" }}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    else -> {
                        Text(
                            "Encoding: ${payload.encodingName} • Akhiran Baris: ${payload.lineEndingLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(payload.textContent, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
    )
}
