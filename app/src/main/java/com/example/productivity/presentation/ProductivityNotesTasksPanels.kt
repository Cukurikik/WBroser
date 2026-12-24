package com.example.productivity.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material3.Button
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.HOME_URL
import com.example.data.TabItem
import com.example.productivity.domain.CitationStyle
import com.example.productivity.domain.KanbanColumn
import com.example.productivity.domain.ProductivityEngine
import com.example.productivity.domain.ProductivityState

@Composable
fun ProductivityNotesTasksPanel(
    prodState: ProductivityState,
    activeTab: TabItem?,
    viewModel: ProductivityViewModel,
    onClipActivePageToNote: () -> Unit,
    onToggleVoiceMemoWithPermission: () -> Unit,
    onInjectAnnotations: () -> Unit,
    onCopyText: (String) -> Unit
) {
    val activeUrl = activeTab?.url?.takeIf { it != HOME_URL }.orEmpty()
    var noteTitle by remember { mutableStateOf("") }
    var noteBody by remember { mutableStateOf("") }
    var linkToActivePage by remember { mutableStateOf(true) }

    var stickyText by remember { mutableStateOf("") }
    var stickyColor by remember { mutableStateOf("#FDE047") }

    var taskTitle by remember { mutableStateOf("") }
    var selectedKanban by remember { mutableStateOf(KanbanColumn.TODO) }

    var citationAuthor by remember { mutableStateOf("") }
    var citationStyle by remember { mutableStateOf(CitationStyle.APA) }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // 1. Page-Linked Notes + Sidebar Markdown + Web Clipping (805-808, 879)
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("Catatan Samping & Kliping Web", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            OutlinedButton(onClick = onClipActivePageToNote) {
                Icon(Icons.Filled.ContentCut, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Klip Halaman")
            }
        }

        // Page-linked badge alert if notes exist for active URL
        val linkedNotes = remember(prodState.notes, activeUrl) {
            if (activeUrl.isBlank()) emptyList() else prodState.notes.filter { it.linkedUrl == activeUrl }
        }
        if (linkedNotes.isNotEmpty()) {
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)) {
                Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                    Text("Terhubung ke Halaman Ini (${linkedNotes.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    linkedNotes.forEach { n ->
                        Text("• ${n.title}: ${n.bodyMarkdown.lineSequence().firstOrNull().orEmpty()}", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        OutlinedTextField(
            value = noteTitle,
            onValueChange = { noteTitle = it },
            label = { Text("Judul Catatan") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = noteBody,
            onValueChange = { noteBody = it },
            label = { Text("Isi Markdown (gunakan '- [ ]' untuk checklist)") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            FilterChip(
                selected = linkToActivePage && activeUrl.isNotBlank(),
                onClick = { linkToActivePage = !linkToActivePage },
                label = { Text("Tautkan ke URL Aktif") }
            )
            Spacer(Modifier.weight(1f))
            Button(
                onClick = {
                    viewModel.saveNote(
                        title = noteTitle.ifBlank { activeTab?.displayTitle ?: "Catatan Cepat" },
                        body = noteBody,
                        linkedUrl = if (linkToActivePage) activeUrl else null
                    )
                    noteTitle = ""; noteBody = ""
                },
                modifier = Modifier.testTag("save_note_button")
            ) {
                Icon(Icons.Filled.NoteAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Simpan Catatan")
            }
        }

        prodState.notes.take(8).forEach { note ->
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (note.pinned) {
                            Icon(Icons.Filled.PushPin, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(4.dp))
                        }
                        Text(note.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onCopyText("${note.title}\n${note.bodyMarkdown}") }) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Salin catatan", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { viewModel.deleteNote(note.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Hapus catatan", modifier = Modifier.size(18.dp))
                        }
                    }
                    note.linkedUrl?.let { u ->
                        Text(u, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    note.clipQuote?.let { q ->
                        Text("“$q”", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    note.bodyMarkdown.lines().take(6).forEachIndexed { idx, line ->
                        val isUnchecked = line.contains("- [ ]")
                        val isChecked = line.contains("- [x]")
                        if (isUnchecked || isChecked) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().clickable { viewModel.toggleMarkdownCheckboxInNote(note.id, idx) }.padding(vertical = 2.dp)
                            ) {
                                Icon(
                                    if (isChecked) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                                    contentDescription = "Checklist",
                                    modifier = Modifier.size(18.dp),
                                    tint = if (isChecked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    line.replace("- [ ]", "").replace("- [x]", "").trim(),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        textDecoration = if (isChecked) TextDecoration.LineThrough else TextDecoration.None
                                    )
                                )
                            }
                        } else if (line.isNotBlank()) {
                            Text(line, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        HorizontalDivider()

        // 2. Web Sticky Notes & Highlight Annotations (827, 856)
        Text("Catatan Tempel Halaman Web (Sticky Notes)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = stickyText,
                onValueChange = { stickyText = it },
                label = { Text("Isi catatan tempel di situs aktif") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(onClick = {
                if (activeUrl.isNotBlank() && stickyText.isNotBlank()) {
                    viewModel.addWebAnnotation(activeUrl, stickyText, stickyText, stickyColor)
                    stickyText = ""
                    onInjectAnnotations()
                } else {
                    viewModel.showBanner("Buka halaman web & isi teks tempelan dahulu")
                }
            }) {
                Icon(Icons.Filled.StickyNote2, contentDescription = null, modifier = Modifier.size(16.dp))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("#FDE047" to "Kuning", "#86EFAC" to "Hijau", "#93C5FD" to "Biru", "#FDA4AF" to "Merah Muda").forEach { (hex, label) ->
                FilterChip(selected = stickyColor == hex, onClick = { stickyColor = hex }, label = { Text(label) })
            }
        }

        HorizontalDivider()

        // 3. To-Do List & Kanban Board (809, 843, 880)
        Text("Papan Kanban & Daftar Tugas (To-Do)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = taskTitle,
                onValueChange = { taskTitle = it },
                label = { Text("Tugas baru...") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    viewModel.addTask(taskTitle, column = selectedKanban, linkedUrl = activeUrl)
                    taskTitle = ""
                },
                modifier = Modifier.testTag("add_task_button")
            ) {
                Icon(Icons.Filled.AddTask, contentDescription = "Tambah tugas", modifier = Modifier.size(16.dp))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            KanbanColumn.entries.forEach { col ->
                val count = prodState.tasks.count { it.column == col }
                FilterChip(
                    selected = selectedKanban == col,
                    onClick = { selectedKanban = col },
                    label = { Text("${col.label} ($count)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        prodState.tasks.filter { it.column == selectedKanban }.forEach { task ->
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp)) {
                    IconButton(onClick = { viewModel.toggleTaskCompleted(task.id) }) {
                        Icon(
                            if (task.completed) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                            contentDescription = "Status tugas",
                            tint = if (task.completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            task.title,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            fontWeight = FontWeight.Medium
                        )
                        if (task.details.isNotBlank()) Text(task.details, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    val nextCol = when (task.column) {
                        KanbanColumn.TODO -> KanbanColumn.DOING
                        KanbanColumn.DOING -> KanbanColumn.DONE
                        KanbanColumn.DONE -> KanbanColumn.TODO
                    }
                    TextButton(onClick = { viewModel.moveTaskColumn(task.id, nextCol) }) {
                        Text("→ ${nextCol.code}")
                    }
                    IconButton(onClick = { viewModel.deleteTask(task.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Hapus tugas", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        HorizontalDivider()

        // 4. Voice Memos (845)
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("Memo Suara Kontekstual", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Button(onClick = onToggleVoiceMemoWithPermission) {
                Icon(if (prodState.isRecordingVoiceMemo) Icons.Filled.Stop else Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (prodState.isRecordingVoiceMemo) "Stop Rekam" else "Rekam Suara")
            }
        }
        prodState.voiceMemos.take(4).forEach { memo ->
            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp)) {
                    IconButton(onClick = { viewModel.playVoiceMemo(memo) }) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = "Putar memo")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(memo.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        memo.linkedUrl?.let { Text(it, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    }
                    IconButton(onClick = { viewModel.deleteVoiceMemo(memo.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Hapus memo", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        HorizontalDivider()

        // 5. Academic Citations, Text Fragment, Markdown Link, URL Shortener (829-830, 857-861)
        Text("Sitasi Akademik, Tautan Fragment & Pemendek URL", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            CitationStyle.entries.forEach { st ->
                FilterChip(selected = citationStyle == st, onClick = { citationStyle = st }, label = { Text(st.label) })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = citationAuthor,
                onValueChange = { citationAuthor = it },
                label = { Text("Nama Penulis (opsional)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(onClick = {
                viewModel.generateCitation(
                    citationStyle,
                    activeTab?.displayTitle ?: "Halaman Web",
                    activeUrl.ifBlank { "https://example.org" },
                    citationAuthor
                )
            }) {
                Icon(Icons.Filled.FormatQuote, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Sitasi")
            }
        }
        if (prodState.citationOutput.isNotBlank()) {
            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                    Text(prodState.citationOutput, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    IconButton(onClick = { onCopyText(prodState.citationOutput) }) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Salin sitasi")
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = {
                    val md = ProductivityEngine.formatMarkdownLink(activeTab?.displayTitle ?: "Tautan", activeUrl.ifBlank { "https://example.org" })
                    onCopyText(md)
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Salin Markdown", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = { viewModel.shortenCurrentUrl(activeUrl) },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Perpendek URL", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        prodState.shortenedUrlResult?.let { s ->
            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp)) {
                    Text("URL Pendek: $s", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    IconButton(onClick = { onCopyText(s) }) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Salin URL pendek")
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
