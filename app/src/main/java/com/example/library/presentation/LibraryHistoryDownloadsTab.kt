package com.example.library.presentation

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.HistoryEntry
import com.example.library.domain.DownloadCategory
import com.example.library.domain.DownloadSettings
import com.example.library.domain.DownloadStatus
import com.example.library.domain.DownloadTask
import com.example.library.domain.HistoryTimeRange
import com.example.library.domain.HistoryViewMode
import com.example.library.domain.ImageConvertFormat
import com.example.library.domain.LibraryEngine
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WbDanger
import com.example.ui.theme.WbSuccess
import com.example.ui.theme.WbWarning
import com.example.util.SmartOmniboxEngine
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LibraryHistoryTab(
    state: LibraryUiState,
    history: List<HistoryEntry>,
    currentHost: String,
    onSetViewMode: (HistoryViewMode) -> Unit,
    onDeleteRange: (HistoryTimeRange) -> Unit,
    onDeleteDomain: (String) -> Unit,
    onToggleExcludeDomain: (String) -> Unit,
    onExportCsv: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val q = query.trim().lowercase()
    val filtered = remember(history, q) {
        if (q.isEmpty()) history else history.filter {
            it.title.lowercase().contains(q) || it.url.lowercase().contains(q)
        }
    }
    val fmt = remember { SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Cari riwayat berdasarkan judul, URL, atau domain...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            HistoryViewMode.entries.forEach { m ->
                val sel = state.historyViewMode == m
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.minimumInteractiveComponentSize().clickable { onSetViewMode(m) }
                ) {
                    Text(m.label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp))
                }
            }
        }

        // Delete by Time Range + Domain exclusion + CSV export
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            HistoryTimeRange.entries.forEach { r ->
                OutlinedButton(onClick = { onDeleteRange(r) }) { Text("Hapus ${r.label}") }
            }
            OutlinedButton(onClick = onExportCsv) { Text("Ekspor CSV") }
        }

        if (currentHost.isNotBlank()) {
            val excluded = currentHost in state.historySettings.excludedDomains
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { onDeleteDomain(currentHost) }, modifier = Modifier.weight(1f)) {
                    Text("Hapus $currentHost")
                }
                OutlinedButton(onClick = { onToggleExcludeDomain(currentHost) }, modifier = Modifier.weight(1f)) {
                    Text(if (excluded) "Catat $currentHost" else "Kecualikan $currentHost")
                }
            }
        }

        when (state.historyViewMode) {
            HistoryViewMode.TIMELINE -> {
                val grouped = remember(filtered) { LibraryEngine.groupHistoryTimeline(filtered) }
                grouped.forEach { (bucket, items) ->
                    Text(bucket, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    items.take(25).forEach { h ->
                        HistoryRowCard(h, fmt, onOpen = { onOpenUrl(h.url) })
                    }
                }
            }
            HistoryViewMode.BY_DOMAIN -> {
                val byDomain = remember(filtered) {
                    filtered.groupBy { SmartOmniboxEngine.extractHost(it.url).ifBlank { "lainnya" } }
                        .entries.sortedByDescending { it.value.size }
                }
                byDomain.take(20).forEach { (domain, items) ->
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(10.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("$domain (${items.size}x)", style = MaterialTheme.typography.titleSmall)
                                Text(items.first().title, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(onClick = { onDeleteDomain(domain) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Hapus domain")
                            }
                        }
                    }
                }
            }
            HistoryViewMode.JOURNEY -> {
                val topics = remember(filtered) { filtered.groupBy { LibraryEngine.inferTopic(it) } }
                topics.forEach { (topic, items) ->
                    Text("$topic (${items.size})", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                    items.take(8).forEach { h ->
                        HistoryRowCard(h, fmt, onOpen = { onOpenUrl(h.url) })
                    }
                }
            }
            HistoryViewMode.HEATMAP -> {
                val buckets = remember(history) { LibraryEngine.buildHourlyHeatmap(history) }
                val maxHit = (buckets.maxOrNull() ?: 1).coerceAtLeast(1)
                val topDomains = remember(history) {
                    history.groupingBy { SmartOmniboxEngine.extractHost(it.url) }.eachCount()
                        .entries.sortedByDescending { it.value }.take(5)
                }
                Text("Heatmap Aktivitas 24 Jam (${history.size} kunjungan)", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.fillMaxWidth().height(54.dp), verticalAlignment = Alignment.Bottom) {
                    buckets.forEach { count ->
                        val ratio = count.toFloat() / maxHit.toFloat()
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height((8f + ratio * 42f).dp)
                                .background(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.2f + ratio * 0.8f),
                                    RoundedCornerShape(3.dp)
                                )
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("00:00", style = MaterialTheme.typography.labelSmall)
                    Text("12:00", style = MaterialTheme.typography.labelSmall)
                    Text("23:00", style = MaterialTheme.typography.labelSmall)
                }
                HorizontalDivider()
                Text("Situs Teratas", style = MaterialTheme.typography.labelLarge)
                topDomains.forEach { (host, count) ->
                    Text("• $host — $count kunjungan", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun HistoryRowCard(entry: HistoryEntry, fmt: SimpleDateFormat, onOpen: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(entry.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "${fmt.format(Date(entry.visitedAt))} • ${entry.url}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun LibraryDownloadsTab(
    state: LibraryUiState,
    onEnqueueDownload: (String, String, Int?) -> Unit,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onRefreshUrl: (String, String) -> Unit,
    onDeleteTask: (String, Boolean) -> Unit,
    onToggleSelect: (String) -> Unit,
    onPauseSelected: () -> Unit,
    onCleanCompleted: () -> Unit,
    onPreviewArchive: (DownloadTask) -> Unit,
    onCopyUrl: (String) -> Unit,
    onScanPageBatchMedia: () -> Unit,
    onUpdateSettings: ((DownloadSettings) -> DownloadSettings) -> Unit
) {
    var catFilter by remember { mutableStateOf(DownloadCategory.ALL) }
    var dlQuery by remember { mutableStateOf("") }
    var manualUrl by remember { mutableStateOf("") }
    var showSettings by remember { mutableStateOf(false) }

    val filtered = remember(state.downloads, catFilter, dlQuery) {
        state.downloads.filter { d ->
            (catFilter == DownloadCategory.ALL || d.category == catFilter) &&
                (dlQuery.isBlank() || d.filename.contains(dlQuery, true) || d.sourceDomain.contains(dlQuery, true))
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        // Real-time Speed Graph (494)
        DownloadSpeedGraphCard(samples = state.speedGraphSamples)

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = onScanPageBatchMedia, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.Download, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Grabber Halaman")
            }
            OutlinedButton(onClick = { showSettings = !showSettings }, modifier = Modifier.weight(1f)) {
                Text(if (showSettings) "Tutup Setelan" else "Setelan Unduh")
            }
        }

        // Manual URL / Magnet / Scheduled Download quick box
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = manualUrl,
                onValueChange = { manualUrl = it },
                placeholder = { Text("URL file atau tautan magnet...") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(onClick = {
                if (manualUrl.isNotBlank()) {
                    val name = manualUrl.substringAfterLast('/').substringBefore('?').ifBlank { "berkas_wbroser" }
                    onEnqueueDownload(manualUrl.trim(), name, null)
                    manualUrl = ""
                }
            }) { Text("Unduh") }
        }

        if (showSettings) {
            val ds = state.downloadSettings
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Koneksi Multi-Thread: ${ds.multiThreadedConnections}x", style = MaterialTheme.typography.labelSmall)
                    Slider(value = ds.multiThreadedConnections.toFloat(), onValueChange = { v -> onUpdateSettings { it.copy(multiThreadedConnections = v.toInt()) } }, valueRange = 1f..8f)
                    Text("Batas Kecepatan per File: ${if (ds.perDownloadSpeedLimitKbps == 0) "Tanpa Batas" else "${ds.perDownloadSpeedLimitKbps} KB/s"}", style = MaterialTheme.typography.labelSmall)
                    Slider(value = ds.perDownloadSpeedLimitKbps.toFloat(), onValueChange = { v -> onUpdateSettings { it.copy(perDownloadSpeedLimitKbps = v.toInt()) } }, valueRange = 0f..5000f)

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        ImageConvertFormat.entries.forEach { fmt ->
                            val sel = ds.saveImageFormat == fmt
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                modifier = Modifier.minimumInteractiveComponentSize().clickable { onUpdateSettings { it.copy(saveImageFormat = fmt) } }
                            ) {
                                Text(fmt.label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp))
                            }
                        }
                    }
                    DlToggle("Auto-Kategori Folder (Dokumen/Gambar/Video)", ds.autoCategorize) { v -> onUpdateSettings { it.copy(autoCategorize = v) } }
                    DlToggle("Verifikasi Checksum SHA-256 Otomatis", ds.autoVerifyChecksum) { v -> onUpdateSettings { it.copy(autoVerifyChecksum = v) } }
                    DlToggle("Coba Ulang Otomatis Saat Terputus", ds.autoRetryFailed) { v -> onUpdateSettings { it.copy(autoRetryFailed = v) } }
                    DlToggle("Ganti Nama Otomatis File Duplikat", ds.autoRenameDuplicates) { v -> onUpdateSettings { it.copy(autoRenameDuplicates = v) } }
                    DlToggle("Sembunyikan Unduhan Penyamaran", ds.hideIncognitoDownloads) { v -> onUpdateSettings { it.copy(hideIncognitoDownloads = v) } }
                }
            }
        }

        // Category Filter + Search
        OutlinedTextField(value = dlQuery, onValueChange = { dlQuery = it }, placeholder = { Text("Cari riwayat unduhan...") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            DownloadCategory.entries.forEach { cat ->
                val sel = catFilter == cat
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.minimumInteractiveComponentSize().clickable { catFilter = cat }
                ) {
                    Text(cat.label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp))
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (state.selectedDownloadIds.isNotEmpty()) {
                Button(onClick = onPauseSelected) { Text("Jeda Terpilih (${state.selectedDownloadIds.size})") }
            }
            OutlinedButton(onClick = onCleanCompleted) { Text("Bersihkan Daftar Selesai") }
        }

        if (filtered.isEmpty()) {
            Text("Belum ada tugas unduhan.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            filtered.forEach { d ->
                DownloadTaskCard(
                    task = d,
                    selected = d.id in state.selectedDownloadIds,
                    onToggleSelect = { onToggleSelect(d.id) },
                    onPause = { onPause(d.id) },
                    onResume = { onResume(d.id) },
                    onRefreshLink = { url -> onRefreshUrl(d.id, url) },
                    onPreviewZip = { onPreviewArchive(d) },
                    onCopyUrl = { onCopyUrl(d.url) },
                    onDelete = { deleteFile -> onDeleteTask(d.id, deleteFile) }
                )
            }
        }
    }
}

@Composable
private fun DownloadSpeedGraphCard(samples: List<Long>) {
    val maxVal = (samples.maxOrNull() ?: 1L).coerceAtLeast(1024L)
    val latestKb = (samples.lastOrNull() ?: 0L) / 1024L
    val lineColor = MaterialTheme.colorScheme.primary
    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Grafik Kecepatan Unduh", style = MaterialTheme.typography.labelMedium)
                Text("${latestKb} KB/s", style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily), color = lineColor)
            }
            Spacer(Modifier.height(6.dp))
            Canvas(modifier = Modifier.fillMaxWidth().height(36.dp)) {
                if (samples.size < 2) return@Canvas
                val stepX = size.width / (samples.size - 1).toFloat()
                val path = Path()
                samples.forEachIndexed { i, v ->
                    val x = i * stepX
                    val y = size.height - ((v.toFloat() / maxVal.toFloat()) * (size.height - 4f)) - 2f
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, color = lineColor, style = Stroke(width = 3f, cap = StrokeCap.Round))
            }
        }
    }
}

@Composable
private fun DownloadTaskCard(
    task: DownloadTask,
    selected: Boolean,
    onToggleSelect: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRefreshLink: (String) -> Unit,
    onPreviewZip: () -> Unit,
    onCopyUrl: () -> Unit,
    onDelete: (Boolean) -> Unit
) {
    var showRefresh by remember { mutableStateOf(false) }
    var newUrl by remember { mutableStateOf(task.url) }

    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = selected, onCheckedChange = { onToggleSelect() })
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(task.filename, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        if (task.isSafeVerified && task.status == DownloadStatus.COMPLETED) {
                            Icon(Icons.Filled.Verified, contentDescription = "Terverifikasi aman", tint = WbSuccess, modifier = Modifier.size(15.dp))
                        }
                    }
                    Text(
                        "${task.category.label} • ${task.status.label} • ${task.bytesDownloaded / 1024} KB" +
                            if (task.speedBytesPerSec > 0) " (${task.speedBytesPerSec / 1024} KB/s • ETA ${task.etaSeconds}d)" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (task.isMissingFile) {
                        Text("File fisik dipindahkan atau dihapus dari penyimpanan", style = MaterialTheme.typography.labelSmall, color = WbWarning)
                    }
                    if (task.sha256Hash.isNotBlank()) {
                        Text("SHA-256: ${task.sha256Hash.take(20)}…", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily))
                    }
                }
                if (task.status == DownloadStatus.DOWNLOADING) {
                    IconButton(onClick = onPause) { Icon(Icons.Filled.Pause, contentDescription = "Jeda") }
                } else if (task.status == DownloadStatus.PAUSED || task.status == DownloadStatus.FAILED || task.status == DownloadStatus.SCHEDULED) {
                    IconButton(onClick = onResume) { Icon(Icons.Filled.PlayArrow, contentDescription = "Lanjutkan") }
                }
                IconButton(onClick = onCopyUrl) { Icon(Icons.Filled.ContentCopy, contentDescription = "Salin URL", modifier = Modifier.size(18.dp)) }
            }
            if (task.status == DownloadStatus.DOWNLOADING || task.status == DownloadStatus.PAUSED) {
                LinearProgressIndicator(progress = { task.progressPercent / 100f }, modifier = Modifier.fillMaxWidth())
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (task.filename.endsWith(".zip", true) && task.status == DownloadStatus.COMPLETED) {
                    OutlinedButton(onClick = onPreviewZip) {
                        Icon(Icons.Filled.Archive, null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Isi ZIP")
                    }
                }
                if (task.status == DownloadStatus.FAILED || task.status == DownloadStatus.PAUSED) {
                    OutlinedButton(onClick = { showRefresh = !showRefresh }) {
                        Icon(Icons.Filled.Refresh, null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Segarkan Link")
                    }
                }
                OutlinedButton(onClick = { onDelete(true) }) {
                    Icon(Icons.Filled.Delete, null, tint = WbDanger, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Hapus File")
                }
            }
            if (showRefresh) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = newUrl, onValueChange = { newUrl = it }, singleLine = true, modifier = Modifier.weight(1f))
                    Button(onClick = { onRefreshLink(newUrl); showRefresh = false }) { Text("OK") }
                }
            }
        }
    }
}

@Composable
private fun DlToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
