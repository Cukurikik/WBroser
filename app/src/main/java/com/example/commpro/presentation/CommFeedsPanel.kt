package com.example.commpro.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.commpro.domain.CommProUiState
import com.example.commpro.domain.FeedArticle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CommFeedsPanel(
    state: CommProUiState,
    vm: CommProViewModel,
    onAutoDiscoverFromPage: () -> Unit,
    onImportOpml: () -> Unit,
    onExportOpml: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    var showAddFeed by remember { mutableStateOf(false) }
    var showManageSources by remember { mutableStateOf(false) }
    var showMuteDialog by remember { mutableStateOf(false) }
    var activeArticle by remember { mutableStateOf<FeedArticle?>(null) }

    val dateFmt = remember { SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()) }
    val folders = remember(state.feedSources, state.feedArticles) {
        (state.feedSources.map { it.folder } + state.feedArticles.map { it.folder })
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
    }
    val brokenSources = remember(state.feedSources) { state.feedSources.filter { it.failureCount > 5 } }

    val filteredArticles = remember(
        state.feedArticles,
        state.selectedFeedFolder,
        state.feedSearchQuery,
        state.feedUnreadOnly,
        state.feedStarredOnly,
        state.settings.rssMutedKeywords
    ) {
        val q = state.feedSearchQuery.trim().lowercase(Locale.ROOT)
        val muted = state.settings.rssMutedKeywords.map { it.lowercase(Locale.ROOT) }
        state.feedArticles.filter { a ->
            val folderOk = state.selectedFeedFolder == null || a.folder == state.selectedFeedFolder
            val unreadOk = !state.feedUnreadOnly || !a.isRead
            val starOk = !state.feedStarredOnly || a.isStarred
            val qOk = q.isBlank() ||
                a.title.lowercase(Locale.ROOT).contains(q) ||
                a.summary.lowercase(Locale.ROOT).contains(q) ||
                a.sourceTitle.lowercase(Locale.ROOT).contains(q)
            val notMuted = muted.none { kw ->
                a.title.lowercase(Locale.ROOT).contains(kw) || a.summary.lowercase(Locale.ROOT).contains(kw)
            }
            folderOk && unreadOk && starOk && qOk && notMuted
        }.sortedByDescending { it.publishedAtMs }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (state.isRefreshingFeeds) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        // Top actions row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { showAddFeed = true },
                modifier = Modifier.weight(1f).testTag("comm_add_feed_btn")
            ) {
                Icon(Icons.Filled.Add, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Tambah Feed")
            }
            OutlinedButton(
                onClick = { vm.refreshAllFeeds() },
                enabled = !state.isRefreshingFeeds,
                modifier = Modifier.testTag("comm_refresh_feeds_btn")
            ) {
                Icon(Icons.Filled.Refresh, null, Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Muat")
            }
            IconButton(
                onClick = onAutoDiscoverFromPage,
                modifier = Modifier.testTag("comm_autodiscover_feed_btn")
            ) {
                Icon(Icons.Filled.TravelExplore, contentDescription = "Deteksi Feed dari Halaman")
            }
        }

        // Broken feed alert (>5 fails)
        if (brokenSources.isNotEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Warning, null, tint = MaterialTheme.colorScheme.error)
                    Text(
                        "${brokenSources.size} sumber feed gagal berulang kali (>5 kali). Periksa URL di Kelola Sumber.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Utility Chips
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AssistChip(onClick = { showManageSources = true }, label = { Text("Sumber (${state.feedSources.size})") })
            AssistChip(onClick = { vm.markFolderRead(state.selectedFeedFolder) }, label = { Text("Tandai Dibaca") }, leadingIcon = { Icon(Icons.Filled.DoneAll, null, Modifier.size(16.dp)) })
            AssistChip(onClick = { showMuteDialog = true }, label = { Text("Bisu (${state.settings.rssMutedKeywords.size})") })
            AssistChip(onClick = onImportOpml, label = { Text("Impor OPML") }, leadingIcon = { Icon(Icons.Filled.Upload, null, Modifier.size(16.dp)) })
            AssistChip(onClick = onExportOpml, label = { Text("Ekspor OPML") }, leadingIcon = { Icon(Icons.Filled.Download, null, Modifier.size(16.dp)) })
        }

        // Folder filter chips
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = state.selectedFeedFolder == null, onClick = { vm.selectFeedFolder(null) }, label = { Text("Semua Folder") })
            folders.forEach { folder ->
                FilterChip(selected = state.selectedFeedFolder == folder, onClick = { vm.selectFeedFolder(folder) }, label = { Text(folder) })
            }
        }

        // Search & unread/starred filters
        OutlinedTextField(
            value = state.feedSearchQuery,
            onValueChange = { vm.setFeedSearch(it) },
            placeholder = { Text("Cari artikel di seluruh langganan...") },
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("comm_feed_search_input")
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            FilterChip(selected = state.feedUnreadOnly, onClick = { vm.toggleFeedUnreadOnly() }, label = { Text("Belum Dibaca") })
            FilterChip(selected = state.feedStarredOnly, onClick = { vm.toggleFeedStarredOnly() }, label = { Text("Berbintang") })
            FilterChip(selected = state.feedZenMode, onClick = { vm.toggleFeedZenMode() }, label = { Text("Mode Zen") }, leadingIcon = { Icon(Icons.Filled.Fullscreen, null, Modifier.size(16.dp)) })
        }

        if (state.settings.rssKeyboardHintsEnabled && !state.feedZenMode) {
            Text(
                "Pintasan keyboard desktop: j/k pindah artikel • m tandai dibaca/belum.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Article list
        if (filteredArticles.isEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Belum ada artikel RSS/Atom/JSON", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Tambahkan URL feed (termasuk umpan YouTube/Reddit RSS atau podcast), impor berkas OPML, atau tekan ikon deteksi feed pada halaman web aktif.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            filteredArticles.forEach { article ->
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (article.isRead) MaterialTheme.colorScheme.surfaceContainerLow
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                    modifier = Modifier.fillMaxWidth().clickable {
                        vm.markArticleRead(article.id)
                        activeArticle = article
                    }
                ) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "${article.sourceTitle} • ${dateFmt.format(Date(article.publishedAtMs))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = article.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (article.isRead) FontWeight.Normal else FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!state.feedZenMode && article.summary.isNotBlank()) {
                                Text(
                                    text = article.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (article.enclosureUrl.isNotBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Filled.Headphones, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.tertiary)
                                    Text("Audio / Podcast tersedia", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                                }
                            }
                        }
                        IconButton(onClick = { vm.toggleArticleStar(article.id) }) {
                            Icon(
                                if (article.isStarred) Icons.Filled.Star else Icons.Filled.StarBorder,
                                contentDescription = "Simpan Artikel",
                                tint = if (article.isStarred) Color(0xFFFFB300) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    // Article Reader Modal (Clean CSS View + Zen Mode + Podcast Enclosure)
    activeArticle?.let { article ->
        AlertDialog(
            onDismissRequest = { activeArticle = null },
            title = { Text(article.title, style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "${article.sourceTitle}${if (article.author.isNotBlank()) " • ${article.author}" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = article.content.ifBlank { article.summary.ifBlank { "Ringkasan tidak tersedia. Buka tautan asli untuk membaca penuh." } },
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    if (article.enclosureUrl.isNotBlank()) {
                        AssistChip(
                            onClick = { onOpenUrl(article.enclosureUrl) },
                            label = { Text("Putar Audio / Podcast") },
                            leadingIcon = { Icon(Icons.Filled.Headphones, null, Modifier.size(16.dp)) }
                        )
                    }
                }
            },
            confirmButton = {
                if (article.link.isNotBlank()) {
                    Button(onClick = {
                        onOpenUrl(article.link)
                        activeArticle = null
                    }) {
                        Icon(Icons.Filled.OpenInBrowser, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Buka Sumber")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    vm.toggleArticleRead(article.id)
                    activeArticle = null
                }) { Text("Tandai Belum Dibaca") }
            }
        )
    }

    if (showAddFeed) {
        var title by remember { mutableStateOf("") }
        var url by remember { mutableStateOf("") }
        var folder by remember { mutableStateOf("Berita") }
        var interval by remember { mutableStateOf("60") }
        var isPodcast by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAddFeed = false },
            title = { Text("Tambah Langganan RSS / Atom / JSON") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("URL Feed (https://...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Judul (opsional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = folder, onValueChange = { folder = it }, label = { Text("Folder") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = interval, onValueChange = { interval = it.filter(Char::isDigit) }, label = { Text("Menit") }, singleLine = true, modifier = Modifier.width(88.dp))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Feed Podcast / Audio", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = isPodcast, onCheckedChange = { isPodcast = it })
                    }
                    Text(
                        "Mendukung RSS 2.0, Atom, JSON Feed, umpan YouTube, dan Reddit (.rss).",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.addFeedSource(title, url, folder, interval.toIntOrNull() ?: 60, isPodcast)
                    showAddFeed = false
                }) { Text("Tambahkan") }
            },
            dismissButton = { TextButton(onClick = { showAddFeed = false }) { Text("Batal") } }
        )
    }

    if (showManageSources) {
        AlertDialog(
            onDismissRequest = { showManageSources = false },
            title = { Text("Kelola Sumber Feed") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.feedSources.isEmpty()) {
                        Text("Belum ada sumber feed terdaftar.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        state.feedSources.forEach { src ->
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${src.title} (${src.feedType.label})", style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${src.folder} • tiap ${src.refreshIntervalMinutes}m" +
                                            if (src.failureCount > 0) " • gagal ${src.failureCount}x" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (src.failureCount > 5) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { vm.refreshFeedSource(src.id) }) {
                                    Icon(Icons.Filled.Refresh, contentDescription = "Segarkan")
                                }
                                IconButton(onClick = { vm.removeFeedSource(src.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Hapus", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                            HorizontalDivider()
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showManageSources = false }) { Text("Tutup") } }
        )
    }

    if (showMuteDialog) {
        var kw by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showMuteDialog = false },
            title = { Text("Filter Kata Kunci Bisu") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = kw, onValueChange = { kw = it }, placeholder = { Text("Kata kunci (mis: spoiler)") }, singleLine = true, modifier = Modifier.weight(1f))
                        Button(onClick = {
                            vm.addMutedKeyword(kw)
                            kw = ""
                        }) { Text("Tambah") }
                    }
                    state.settings.rssMutedKeywords.forEach { item ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(item, style = MaterialTheme.typography.bodyMedium)
                            IconButton(onClick = { vm.removeMutedKeyword(item) }) {
                                Icon(Icons.Filled.Close, contentDescription = "Hapus Kata Kunci")
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showMuteDialog = false }) { Text("Selesai") } }
        )
    }
}
