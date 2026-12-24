package com.example.downloadpro.presentation

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.downloadpro.domain.DownloadFilterStatus
import com.example.downloadpro.domain.DownloadGroupMode
import com.example.downloadpro.domain.DownloadPriority
import com.example.downloadpro.domain.DownloadProEngine
import com.example.downloadpro.domain.DownloadProItem
import com.example.downloadpro.domain.DownloadProUiState
import com.example.downloadpro.domain.SizeFilterRange
import com.example.downloadpro.domain.TaskStatusPro
import com.example.ui.theme.MonoFontFamily

@Composable
fun DownloadQueuePanel(
    state: DownloadProUiState,
    onEnqueueUrl: (String, DownloadPriority, String) -> Unit,
    onStart: (String) -> Unit,
    onPause: (String) -> Unit,
    onPauseAll: () -> Unit,
    onResumeAll: () -> Unit,
    onRetryAllFailed: () -> Unit,
    onCancel: (String, Boolean) -> Unit,
    onTogglePin: (String) -> Unit,
    onSetPriority: (String, DownloadPriority) -> Unit,
    onUpdateNotes: (String, String, String) -> Unit,
    onVerifyChecksum: (String, String) -> Unit,
    onCopyText: (String, String) -> Unit,
    onSetFilterStatus: (DownloadFilterStatus) -> Unit,
    onSetSizeFilter: (SizeFilterRange) -> Unit,
    onSetGroupMode: (DownloadGroupMode) -> Unit,
    onSetSearchQuery: (String) -> Unit,
    onSendToAria2: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var inspectItem by remember { mutableStateOf<DownloadProItem?>(null) }

    val filtered = remember(state.items, state.filterStatus, state.sizeFilter, state.searchQuery) {
        state.items.filter { item ->
            val stOk = when (state.filterStatus) {
                DownloadFilterStatus.ALL -> true
                DownloadFilterStatus.RUNNING -> item.status == TaskStatusPro.RUNNING || item.status == TaskStatusPro.QUEUED
                DownloadFilterStatus.PAUSED -> item.status == TaskStatusPro.PAUSED
                DownloadFilterStatus.COMPLETED -> item.status == TaskStatusPro.COMPLETED
                DownloadFilterStatus.FAILED -> item.status == TaskStatusPro.FAILED
                DownloadFilterStatus.CANCELLED -> item.status == TaskStatusPro.CANCELLED
            }
            val sizeOk = item.totalBytes >= state.sizeFilter.minBytes || state.sizeFilter == SizeFilterRange.ALL
            val qOk = state.searchQuery.isBlank() ||
                item.filename.contains(state.searchQuery, true) ||
                item.sourceDomain.contains(state.searchQuery, true) ||
                item.tags.contains(state.searchQuery, true)
            stOk && sizeOk && qOk
        }.sortedWith(compareByDescending<DownloadProItem> { it.pinned }.thenBy { it.priority.sortOrder })
    }

    val grouped = remember(filtered, state.groupMode) {
        filtered.groupBy { DownloadProEngine.groupLabelForItem(it, state.groupMode) }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Stats & Global Actions Bar
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Total Diunduh: ${DownloadProEngine.formatBytes(state.settings.totalAllTimeBytes)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Segmen: ${state.settings.maxSegments} • Batas per host: ${state.settings.perHostConnectionLimit}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { showAddDialog = true },
                            modifier = Modifier.testTag("add_download_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Baru")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        OutlinedButton(onClick = onPauseAll, modifier = Modifier.testTag("pause_all_downloads_button")) {
                            Icon(Icons.Filled.Pause, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Jeda Semua")
                        }
                        OutlinedButton(onClick = onResumeAll, modifier = Modifier.testTag("resume_all_downloads_button")) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Lanjutkan")
                        }
                        OutlinedButton(onClick = onRetryAllFailed, modifier = Modifier.testTag("retry_failed_downloads_button")) {
                            Icon(Icons.Filled.Refresh, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Ulangi Gagal")
                        }
                    }
                }
            }
        }

        // Search & Filters
        item {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSetSearchQuery,
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text("Cari nama file, domain, atau tag...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("download_search_input")
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                DownloadFilterStatus.entries.forEach { st ->
                    FilterChip(
                        selected = state.filterStatus == st,
                        onClick = { onSetFilterStatus(st) },
                        label = { Text(st.label) }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                SizeFilterRange.entries.forEach { sz ->
                    FilterChip(
                        selected = state.sizeFilter == sz,
                        onClick = { onSetSizeFilter(sz) },
                        label = { Text(sz.label) }
                    )
                }
                DownloadGroupMode.entries.forEach { gm ->
                    FilterChip(
                        selected = state.groupMode == gm,
                        onClick = { onSetGroupMode(gm) },
                        label = { Text("Grup: ${gm.label}") }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Text(
                    "Antrean unduhan masih kosong. Ketuk tombol Baru atau gunakan alat Batch.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 28.dp)
                )
            }
        } else {
            grouped.forEach { (groupHeader, groupItems) ->
                item(key = "hdr_$groupHeader") {
                    Text(
                        groupHeader,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                items(groupItems, key = { it.id }) { item ->
                    DownloadItemCard(
                        item = item,
                        onStart = { onStart(item.id) },
                        onPause = { onPause(item.id) },
                        onTogglePin = { onTogglePin(item.id) },
                        onInspect = { inspectItem = item },
                        onCopyHash = {
                            if (item.sha256.isNotBlank()) onCopyText(item.sha256, "SHA-256 disalin.")
                            else onVerifyChecksum(item.id, item.expectedChecksum)
                        }
                    )
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    if (showAddDialog) {
        var url by remember { mutableStateOf("") }
        var expectedCk by remember { mutableStateOf("") }
        var prio by remember { mutableStateOf(DownloadPriority.NORMAL) }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Tambah Unduhan Baru") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        label = { Text("URL File (http/https)") },
                        singleLine = true,
                        modifier = Modifier.testTag("new_download_url_input")
                    )
                    OutlinedTextField(
                        value = expectedCk,
                        onValueChange = { expectedCk = it },
                        label = { Text("Checksum SHA-256/MD5 (opsional)") },
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DownloadPriority.entries.forEach { p ->
                            FilterChip(selected = prio == p, onClick = { prio = p }, label = { Text(p.label) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEnqueueUrl(url, prio, expectedCk)
                        showAddDialog = false
                    },
                    enabled = url.isNotBlank(),
                    modifier = Modifier.testTag("confirm_new_download_button")
                ) { Text("Unduh") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Batal") }
            }
        )
    }

    inspectItem?.let { target ->
        var notes by remember(target.id) { mutableStateOf(target.notes) }
        var tags by remember(target.id) { mutableStateOf(target.tags) }
        var ck by remember(target.id) { mutableStateOf(target.expectedChecksum) }
        AlertDialog(
            onDismissRequest = { inspectItem = null },
            title = { Text(target.filename, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Status: ${target.status.label} • ${DownloadProEngine.formatBytes(target.bytesDownloaded)} / ${DownloadProEngine.formatBytes(target.totalBytes)}", style = MaterialTheme.typography.bodySmall)
                    if (target.localPath.isNotBlank()) {
                        OutlinedButton(onClick = { onCopyText(target.localPath, "Jalur berkas disalin.") }) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Salin Jalur Lokal")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DownloadPriority.entries.forEach { p ->
                            FilterChip(selected = target.priority == p, onClick = { onSetPriority(target.id, p) }, label = { Text(p.label) })
                        }
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Catatan") }, singleLine = true)
                    OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text("Tag") }, singleLine = true)
                    OutlinedTextField(value = ck, onValueChange = { ck = it }, label = { Text("Verifikasi Checksum") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { onVerifyChecksum(target.id, ck) }, modifier = Modifier.weight(1f)) {
                            Text("Cek Hash", maxLines = 1)
                        }
                        OutlinedButton(onClick = { onSendToAria2(target.url, target.filename) }, modifier = Modifier.weight(1f)) {
                            Text("Kirim aria2", maxLines = 1)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { onCancel(target.id, false); inspectItem = null }, modifier = Modifier.weight(1f)) {
                            Text("Batal (Simpan)", maxLines = 1)
                        }
                        OutlinedButton(onClick = { onCancel(target.id, true); inspectItem = null }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.Cancel, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Hapus .part", maxLines = 1)
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateNotes(target.id, notes, tags)
                    inspectItem = null
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { inspectItem = null }) { Text("Tutup") }
            }
        )
    }
}

@Composable
private fun DownloadItemCard(
    item: DownloadProItem,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onTogglePin: () -> Unit,
    onInspect: () -> Unit,
    onCopyHash: () -> Unit
) {
    val progress = if (item.totalBytes > 0) (item.bytesDownloaded.toFloat() / item.totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
    Surface(
        shape = MaterialTheme.shapes.medium,
        tonalElevation = if (item.pinned) 3.dp else 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(item.filename, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${item.sourceDomain} • ${item.priority.label} • ${item.status.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onTogglePin) {
                    Icon(if (item.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin, contentDescription = "Sematkan unduhan")
                }
                if (item.status == TaskStatusPro.RUNNING) {
                    IconButton(onClick = onPause) { Icon(Icons.Filled.Pause, contentDescription = "Jeda") }
                } else if (item.status != TaskStatusPro.COMPLETED) {
                    IconButton(onClick = onStart) { Icon(Icons.Filled.PlayArrow, contentDescription = "Mulai / Lanjutkan") }
                }
            }
            if (item.status == TaskStatusPro.RUNNING || item.totalBytes > 0) {
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${DownloadProEngine.formatBytes(item.bytesDownloaded)} / ${DownloadProEngine.formatBytes(item.totalBytes)}" +
                        if (item.smoothedSpeedBps > 0) " • ${DownloadProEngine.formatSpeed(item.smoothedSpeedBps)}" else "",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = MonoFontFamily
                )
                Row {
                    TextButton(onClick = onCopyHash) { Text("SHA-256") }
                    TextButton(onClick = onInspect) { Text("Detail") }
                }
            }
            if (item.errorMessage.isNotBlank()) {
                Text(item.errorMessage, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
