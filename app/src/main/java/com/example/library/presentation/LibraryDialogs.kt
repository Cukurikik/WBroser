package com.example.library.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.library.domain.BookmarkFolderNode
import com.example.library.domain.DetectedPageMedia
import com.example.library.domain.RichBookmark
import com.example.ui.theme.WbDanger

@Composable
fun QuickBookmarkEditorDialog(
    initialTitle: String,
    initialUrl: String,
    existing: RichBookmark?,
    folders: List<BookmarkFolderNode>,
    onSave: (title: String, folderId: String, tags: String, notes: String, nickname: String, faviconSymbol: String) -> Unit,
    onRemove: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(existing?.title ?: initialTitle) }
    var folderId by remember { mutableStateOf(existing?.folderId ?: folders.firstOrNull()?.id ?: "root_general") }
    var tags by remember { mutableStateOf(existing?.tags?.joinToString(", ") ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var nickname by remember { mutableStateOf(existing?.nickname ?: "") }
    var favicon by remember { mutableStateOf(existing?.faviconSymbol ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing != null) "Edit Bookmark (Ctrl+D)" else "Simpan Bookmark Cepat") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Judul") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text("Tag (pisahkan koma)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = nickname, onValueChange = { nickname = it }, label = { Text("Kata kunci Omnibox (mis. gh)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Catatan") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = favicon, onValueChange = { favicon = it.take(2) }, label = { Text("Ikon/Emoji kustom (opsional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Folder Tujuan", style = MaterialTheme.typography.labelSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    folders.forEach { f ->
                        val sel = f.id == folderId
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.minimumInteractiveComponentSize().clickable { folderId = f.id }
                        ) {
                            Text("${f.iconEmoji} ${f.name}", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(title, folderId, tags, notes, nickname, favicon) }) { Text("Simpan") }
        },
        dismissButton = {
            Row {
                if (onRemove != null) {
                    TextButton(onClick = onRemove) { Text("Hapus", color = WbDanger) }
                }
                TextButton(onClick = onDismiss) { Text("Tutup") }
            }
        }
    )
}

@Composable
fun BatchDownloadGrabberDialog(
    items: List<DetectedPageMedia>,
    onDownloadSelected: (List<DetectedPageMedia>) -> Unit,
    onDismiss: () -> Unit
) {
    var extFilter by remember { mutableStateOf("Semua") }
    val filters = listOf("Semua", "Gambar", "Dokumen/Arsip", "Video/Audio")
    val visible = remember(items, extFilter) {
        if (extFilter == "Semua") items else items.filter { it.kindLabel == extFilter }
    }
    var selected by remember(items) { mutableStateOf(items.map { it.url }.toSet()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Batch Download Grabber (${visible.size})") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    filters.forEach { f ->
                        val sel = extFilter == f
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.minimumInteractiveComponentSize().clickable { extFilter = f }
                        ) {
                            Text(f, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp))
                        }
                    }
                }
                Column(modifier = Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState())) {
                    if (visible.isEmpty()) {
                        Text("Tidak ada file atau media terdeteksi di halaman ini.", style = MaterialTheme.typography.bodySmall)
                    }
                    visible.forEach { media ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clickable {
                                selected = if (media.url in selected) selected - media.url else selected + media.url
                            }
                        ) {
                            Checkbox(
                                checked = media.url in selected,
                                onCheckedChange = {
                                    selected = if (media.url in selected) selected - media.url else selected + media.url
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(media.filename, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${media.kindLabel} • .${media.extension}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val chosen = visible.filter { it.url in selected }
                    onDownloadSelected(chosen)
                }
            ) { Text("Unduh Terpilih") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
    )
}

@Composable
fun ZipArchivePreviewDialog(
    title: String,
    entries: List<String>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Isi Arsip: $title") },
        text = {
            Column(modifier = Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                entries.forEach { e -> Text("• $e", style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
    )
}
