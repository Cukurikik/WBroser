package com.example.library.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material.icons.filled.Stop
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.library.domain.ReadingFilter
import com.example.library.domain.ReadingListItem

@Composable
fun LibraryReadingRssTab(
    state: LibraryUiState,
    onSaveCurrentToReadingList: () -> Unit,
    onSetReadingFilter: (ReadingFilter) -> Unit,
    onToggleReadingDone: (String) -> Unit,
    onAddHighlight: (String, String) -> Unit,
    onSpeakItem: (ReadingListItem) -> Unit,
    onDeleteReadingItem: (String) -> Unit,
    onAddCurrentToCollection: (String, String, String) -> Unit,
    onDeleteCollectionItem: (String) -> Unit,
    onRefreshRss: () -> Unit,
    onAddRssFeed: (String, String) -> Unit,
    onExportOpml: () -> Unit,
    onImportOpml: (String) -> Unit,
    onOpenUrl: (String) -> Unit
) {
    var highlightText by remember { mutableStateOf("") }
    var activeHighlightTarget by remember { mutableStateOf<String?>(null) }
    var boardInput by remember { mutableStateOf("Riset Utama") }
    var quoteInput by remember { mutableStateOf("") }
    var rssTitle by remember { mutableStateOf("") }
    var rssUrl by remember { mutableStateOf("") }
    var showOpmlImport by remember { mutableStateOf(false) }
    var opmlRaw by remember { mutableStateOf("") }

    val filteredReading = remember(state.readingList, state.readingFilter) {
        when (state.readingFilter) {
            ReadingFilter.ALL -> state.readingList
            ReadingFilter.UNREAD -> state.readingList.filter { !it.isRead }
            ReadingFilter.READ -> state.readingList.filter { it.isRead }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        // 412–414, 497–498: Reading List + Offline Archive + Audio Sync
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Daftar Baca (Reading List)", style = MaterialTheme.typography.titleSmall)
            Button(onClick = onSaveCurrentToReadingList) { Text("+ Simpan Halaman") }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReadingFilter.entries.forEach { f ->
                val sel = state.readingFilter == f
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.minimumInteractiveComponentSize().clickable { onSetReadingFilter(f) }
                ) {
                    Text(f.label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp))
                }
            }
        }

        if (filteredReading.isEmpty()) {
            Text("Daftar bacaan masih kosong.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            filteredReading.forEach { item ->
                val speaking = state.isSpeakingReadingItemId == item.id
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth().clickable { onOpenUrl(item.url) }
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "~${item.estimatedMinutes} mnt • ${if (item.isRead) "Sudah Dibaca" else "Belum Dibaca"} • Arsip Offline Tersedia",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onSpeakItem(item) }) {
                                Icon(if (speaking) Icons.Filled.Stop else Icons.Filled.Headphones, contentDescription = "Dengarkan artikel")
                            }
                            IconButton(onClick = { onToggleReadingDone(item.id) }) {
                                Icon(
                                    Icons.Filled.CheckCircle,
                                    contentDescription = "Tandai selesai",
                                    tint = if (item.isRead) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeleteReadingItem(item.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Hapus")
                            }
                        }
                        if (item.highlights.isNotEmpty()) {
                            item.highlights.forEach { h ->
                                Text("“$h”", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = {
                                activeHighlightTarget = if (activeHighlightTarget == item.id) null else item.id
                            }) { Text("+ Sorotan Kalimat") }
                        }
                        if (activeHighlightTarget == item.id) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = highlightText,
                                    onValueChange = { highlightText = it },
                                    placeholder = { Text("Tulis kutipan penting...") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(onClick = {
                                    onAddHighlight(item.id, highlightText)
                                    highlightText = ""
                                    activeHighlightTarget = null
                                }) { Text("Simpan") }
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider()

        // 415: Web Collections (Visual Research Boards)
        Text("Web Collections (Papan Riset)", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(value = boardInput, onValueChange = { boardInput = it }, label = { Text("Papan") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = quoteInput, onValueChange = { quoteInput = it }, label = { Text("Kutipan / Catatan") }, singleLine = true, modifier = Modifier.weight(1.3f))
        }
        Button(onClick = {
            onAddCurrentToCollection(boardInput, quoteInput, "")
            quoteInput = ""
        }, modifier = Modifier.fillMaxWidth()) { Text("Pin Halaman Aktif ke Koleksi") }

        state.collections.forEach { col ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth().clickable { onOpenUrl(col.url) }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(10.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("[${col.boardName}] ${col.title}", style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (col.highlightedQuote.isNotBlank()) {
                            Text("“${col.highlightedQuote}”", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                    IconButton(onClick = { onDeleteCollectionItem(col.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Hapus koleksi", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        HorizontalDivider()

        // 418–419: RSS & Atom Reader + OPML
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.RssFeed, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.width(6.dp))
                Text("Pembaca RSS & Atom", style = MaterialTheme.typography.titleSmall)
            }
            OutlinedButton(onClick = onRefreshRss) {
                Icon(Icons.Filled.Refresh, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (state.isLoadingRss) "Memuat..." else "Muat Feed")
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = rssTitle, onValueChange = { rssTitle = it }, label = { Text("Nama") }, singleLine = true, modifier = Modifier.weight(0.8f))
            OutlinedTextField(value = rssUrl, onValueChange = { rssUrl = it }, label = { Text("URL RSS/Atom") }, singleLine = true, modifier = Modifier.weight(1.3f))
            Button(onClick = {
                if (rssUrl.isNotBlank()) {
                    onAddRssFeed(rssTitle, rssUrl)
                    rssTitle = ""
                    rssUrl = ""
                }
            }) { Text("+") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onExportOpml, modifier = Modifier.weight(1f)) { Text("Ekspor OPML") }
            OutlinedButton(onClick = { showOpmlImport = !showOpmlImport }, modifier = Modifier.weight(1f)) { Text("Impor OPML") }
        }
        if (showOpmlImport) {
            OutlinedTextField(value = opmlRaw, onValueChange = { opmlRaw = it }, placeholder = { Text("Tempel XML OPML di sini...") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            Button(onClick = { onImportOpml(opmlRaw); opmlRaw = ""; showOpmlImport = false }, modifier = Modifier.fillMaxWidth()) { Text("Impor OPML") }
        }

        state.rssArticles.take(12).forEach { art ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth().clickable { onOpenUrl(art.link) }
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(art.feedTitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text(art.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (art.summary.isNotBlank()) {
                        Text(art.summary, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
