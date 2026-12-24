package com.example.library.presentation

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.library.domain.BookmarkSortMode
import com.example.library.domain.LibraryEngine
import com.example.library.domain.RichBookmark
import com.example.library.domain.SmartBookmarkFolder
import com.example.ui.theme.WbDanger
import com.example.ui.theme.WbWarning
import com.example.util.SmartOmniboxEngine

@Composable
fun LibraryBookmarksTab(
    state: LibraryUiState,
    onSelectFolder: (String) -> Unit,
    onCreateFolder: (String, String?) -> Unit,
    onSetSortMode: (BookmarkSortMode) -> Unit,
    onToggleGrid: () -> Unit,
    onToggleTrash: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onOpenAllInFolder: (List<String>) -> Unit,
    onBookmarkAllOpenTabs: () -> Unit,
    onAddCurrentToEditor: () -> Unit,
    onAddSeparator: (String) -> Unit,
    onMoveToTrash: (String) -> Unit,
    onRestoreFromTrash: (String) -> Unit,
    onScanDuplicates: () -> Unit,
    onDeduplicateAll: () -> Unit,
    onCheckDeadLinks: () -> Unit,
    onArchiveDeadLinks: () -> Unit,
    onExportHtml: () -> Unit,
    onImportRaw: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var activeSmart by remember { mutableStateOf<SmartBookmarkFolder?>(null) }
    var newFolderName by remember { mutableStateOf("") }
    var showImportBox by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }

    val q = query.trim().lowercase()
    val displayed: List<RichBookmark> = remember(state, query, activeSmart) {
        val base = when {
            state.showBookmarkTrash -> state.bookmarks.filter { it.isDeletedTrash }
            activeSmart != null -> LibraryEngine.filterSmartFolder(state.bookmarks, activeSmart!!)
            q.isNotEmpty() -> state.bookmarks.filter { !it.isDeletedTrash && !it.isSeparator }
            else -> state.bookmarks.filter { !it.isDeletedTrash && it.folderId == state.activeFolderId }
        }
        val searched = if (q.isEmpty()) base else base.filter { b ->
            b.title.lowercase().contains(q) ||
                b.url.lowercase().contains(q) ||
                b.notes.lowercase().contains(q) ||
                b.nickname.lowercase().contains(q) ||
                b.fullTextSnippet.lowercase().contains(q) ||
                b.tags.any { it.lowercase().contains(q) }
        }
        LibraryEngine.sortBookmarks(searched, state.sortMode)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        // Search (title, URL, tags, notes, nickname, full-text)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Cari judul, tag, catatan, kata kunci...") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onToggleGrid) {
                Icon(
                    if (state.visualBookmarkGrid) Icons.Filled.ViewList else Icons.Filled.GridView,
                    contentDescription = "Ubah tampilan grid/daftar"
                )
            }
            IconButton(onClick = onAddCurrentToEditor) {
                Icon(Icons.Filled.Add, contentDescription = "Tambah bookmark baru")
            }
        }

        // Folder Tree Chips
        Text("Folder & Subfolder", style = MaterialTheme.typography.labelMedium)
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            state.folders.forEach { folder ->
                val selected = activeSmart == null && !state.showBookmarkTrash && state.activeFolderId == folder.id
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable {
                            activeSmart = null
                            onSelectFolder(folder.id)
                        }
                ) {
                    Text(
                        "${folder.iconEmoji} ${folder.name}",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (state.showBookmarkTrash) WbDanger.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable { activeSmart = null; onToggleTrash() }
            ) {
                Text("🗑️ Sampah", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp))
            }
        }

        // Smart Folders (403)
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            state.smartFolders.forEach { smart ->
                val sel = activeSmart?.id == smart.id
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (sel) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { activeSmart = if (sel) null else smart }
                ) {
                    Text("${smart.iconEmoji} ${smart.name}", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                }
            }
        }

        // Quick Actions Row
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            OutlinedButton(onClick = onBookmarkAllOpenTabs) { Text("Simpan Semua Tab") }
            OutlinedButton(onClick = {
                val urls = displayed.filter { !it.isSeparator }.map { it.url }
                if (urls.isNotEmpty()) onOpenAllInFolder(urls)
            }) { Text("Buka Semua (${displayed.count { !it.isSeparator }})") }
            OutlinedButton(onClick = { onAddSeparator(state.activeFolderId) }) { Text("+ Garis Pemisah") }
            BookmarkSortMode.entries.forEach { m ->
                OutlinedButton(onClick = { onSetSortMode(m) }) { Text(m.label) }
            }
        }

        // Create Subfolder inline
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(
                value = newFolderName,
                onValueChange = { newFolderName = it },
                placeholder = { Text("Nama subfolder baru...") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    if (newFolderName.isNotBlank()) {
                        onCreateFolder(newFolderName, state.activeFolderId)
                        newFolderName = ""
                    }
                }
            ) { Text("Buat Folder") }
        }

        // Bookmarks Display (Visual Grid 2-column or List)
        if (displayed.isEmpty()) {
            Text(
                "Tidak ada bookmark di tampilan ini.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        } else if (state.visualBookmarkGrid && !state.showBookmarkTrash) {
            val rows = displayed.filter { !it.isSeparator }.chunked(2)
            rows.forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    pair.forEach { bm ->
                        BookmarkGridCard(
                            item = bm,
                            onOpen = { onOpenUrl(bm.url) },
                            onDelete = { onMoveToTrash(bm.id) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        } else {
            displayed.forEach { bm ->
                if (bm.isSeparator) {
                    HorizontalDivider(thickness = 2.dp, color = MaterialTheme.colorScheme.outlineVariant)
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenUrl(bm.url) }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(10.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    (if (bm.faviconSymbol.isNotBlank()) "${bm.faviconSymbol} " else "") + bm.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    bm.url,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (bm.tags.isNotEmpty() || bm.nickname.isNotBlank()) {
                                    Text(
                                        buildString {
                                            if (bm.nickname.isNotBlank()) append("⌘${bm.nickname}  ")
                                            append(bm.tags.joinToString(" ") { "#$it" })
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (bm.isDeadLink) {
                                    Text("⚠ Tautan tidak merespons (404/Mati)", style = MaterialTheme.typography.labelSmall, color = WbDanger)
                                }
                            }
                            if (state.showBookmarkTrash) {
                                IconButton(onClick = { onRestoreFromTrash(bm.id) }) {
                                    Icon(Icons.Filled.RestoreFromTrash, contentDescription = "Pulihkan")
                                }
                            } else {
                                IconButton(onClick = { onMoveToTrash(bm.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Hapus ke sampah")
                                }
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider()

        // Maintenance: Duplicates, Dead Link Checker, Import/Export HTML/JSON
        Text("Pemeliharaan & Portabilitas", style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onScanDuplicates, modifier = Modifier.weight(1f)) {
                Text("Cari Duplikat")
            }
            OutlinedButton(onClick = onCheckDeadLinks, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.BrokenImage, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (state.isCheckingDeadLinks) "Memeriksa..." else "Cek Link Mati")
            }
        }
        if (state.duplicateClusters.isNotEmpty()) {
            Button(onClick = onDeduplicateAll, modifier = Modifier.fillMaxWidth()) {
                Text("Gabungkan & Hapus ${state.duplicateClusters.size} URL Ganda")
            }
        }
        if (state.bookmarks.any { it.isDeadLink && !it.isArchivedDead }) {
            OutlinedButton(onClick = onArchiveDeadLinks, modifier = Modifier.fillMaxWidth()) {
                Text("Arsipkan Semua Tautan Mati")
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onExportHtml, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.Share, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Ekspor HTML")
            }
            OutlinedButton(onClick = { showImportBox = !showImportBox }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.FolderOpen, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Impor HTML/JSON")
            }
        }
        if (showImportBox) {
            OutlinedTextField(
                value = importText,
                onValueChange = { importText = it },
                placeholder = { Text("Tempel isi bookmarks.html atau JSON di sini...") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    onImportRaw(importText)
                    importText = ""
                    showImportBox = false
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Impor Sekarang") }
        }
    }
}

@Composable
private fun BookmarkGridCard(
    item: RichBookmark,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier.clickable(onClick = onOpen)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(8.dp))
                ) {
                    Text(
                        item.faviconSymbol.ifBlank { item.title.take(1).uppercase() },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row {
                    if (item.isDeadLink) {
                        Text("404", style = MaterialTheme.typography.labelSmall, color = WbWarning, modifier = Modifier.padding(end = 4.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = "Hapus", modifier = Modifier.size(16.dp))
                    }
                }
            }
            Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                SmartOmniboxEngine.extractHost(item.url),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (item.notes.isNotBlank()) {
                Text(item.notes, style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
