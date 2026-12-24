package com.example.media.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Comment
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Dock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.TabItem
import com.example.media.domain.AutoplayPolicy
import com.example.media.domain.LocalMediaEntry
import com.example.media.domain.MediaUiState

@Composable
fun MediaHubSheetContent(
    initialTab: Int = 0,
    mediaState: MediaUiState,
    tabs: List<TabItem>,
    activeTab: TabItem?,
    viewModel: MediaViewModel,
    onMediaPlayPauseTab: (String) -> Unit,
    onMediaNextTab: (String) -> Unit,
    onSeekTabSec: (String, Double) -> Unit,
    onStepFrameTab: (String, Boolean) -> Unit,
    onCaptureVideoSnapshot: (String) -> Unit,
    onStartSlideshow: (String) -> Unit,
    onReinjectTab: (String) -> Unit,
    onPickSubtitleFile: () -> Unit,
    onPickLocalMedia: () -> Unit,
    onToggleLiveCaptionWithPermission: () -> Unit,
    onToggleTabAudioRecordWithPermission: () -> Unit,
    onOpenCastDialog: () -> Unit,
    onEditLocalMetadata: (LocalMediaEntry) -> Unit,
    onOpenUrl: (String) -> Unit,
    onExportReplayMarker: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 4)) }
    val activeTabId = activeTab?.id.orEmpty()
    val tabTitles = listOf("Kontrol & PiP", "Video & Sub", "Audio & EQ", "Gaming & RTC", "Diagnostik")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Text(
                "Studio Media, Audio & Gaming",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }

        if (!mediaState.statusBanner.isNullOrBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(10.dp)) {
                    Text(mediaState.statusBanner, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { viewModel.showBanner(null) }) { Text("OK") }
                }
            }
        }

        PrimaryScrollableTabRow(selectedTabIndex = selectedTab) {
            tabTitles.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(label) }
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> MediaGlobalControlAndPipPanel(
                    state = mediaState,
                    tabs = tabs,
                    activeTab = activeTab,
                    viewModel = viewModel,
                    onMediaPlayPauseTab = onMediaPlayPauseTab,
                    onMediaNextTab = onMediaNextTab,
                    onToggleLiveCaptionWithPermission = onToggleLiveCaptionWithPermission,
                    onOpenCastDialog = onOpenCastDialog,
                    onOpenUrl = onOpenUrl,
                    onReinjectTab = onReinjectTab
                )
                1 -> MediaVideoAndSubtitlesPanel(
                    state = mediaState,
                    activeTabId = activeTabId,
                    viewModel = viewModel,
                    onStepFrame = { fwd -> onStepFrameTab(activeTabId, fwd) },
                    onCaptureSnapshot = { onCaptureVideoSnapshot(activeTabId) },
                    onPickSubtitleFile = onPickSubtitleFile,
                    onStartSlideshow = { onStartSlideshow(activeTabId) },
                    onSeekToSec = { sec -> onSeekTabSec(activeTabId, sec) },
                    onReinjectActiveTab = { onReinjectTab(activeTabId) }
                )
                2 -> MediaAudioAndAmbientPanel(
                    state = mediaState,
                    viewModel = viewModel,
                    onPickLocalMedia = onPickLocalMedia,
                    onToggleTabAudioRecord = onToggleTabAudioRecordWithPermission,
                    onEditLocalMetadata = onEditLocalMetadata,
                    onReinjectActiveTab = { onReinjectTab(activeTabId) }
                )
                3 -> MediaGamingAndWebRtcPanel(
                    state = mediaState,
                    viewModel = viewModel,
                    onOpenUrl = { url -> onOpenUrl(url); onDismiss() },
                    onExportReplayMarker = onExportReplayMarker
                )
                else -> MediaDiagnosticsPanel(
                    state = mediaState,
                    activeTabId = activeTabId,
                    viewModel = viewModel
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun MediaGlobalControlAndPipPanel(
    state: MediaUiState,
    tabs: List<TabItem>,
    activeTab: TabItem?,
    viewModel: MediaViewModel,
    onMediaPlayPauseTab: (String) -> Unit,
    onMediaNextTab: (String) -> Unit,
    onToggleLiveCaptionWithPermission: () -> Unit,
    onOpenCastDialog: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onReinjectTab: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Global Media Control Hub & Per-Tab Volume Mixer (601, 617, 697)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Pusat Kontrol Media Global & Mixer Tab", style = MaterialTheme.typography.titleSmall)
                if (state.activeMediaTracks.isEmpty() && activeTab != null) {
                    Text(
                        "Belum ada pemutar terdeteksi. Putar video/audio di tab, atau buka PiP mengambang untuk tab aktif.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                val relevantTabs = if (state.activeMediaTracks.isNotEmpty()) {
                    state.activeMediaTracks.values.toList()
                } else emptyList()

                relevantTabs.forEach { track ->
                    val tabVol = state.audioSettings.perTabVolumePercent[track.tabId] ?: 100
                    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(track.mediaTitle.ifBlank { track.tabTitle }, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${track.currentTimeSec.toInt()}d / ${track.durationSec.toInt()}d • Anti-Sleep Aktif", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(onClick = { onMediaPlayPauseTab(track.tabId) }) {
                                    Icon(if (track.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = "Putar/Jeda")
                                }
                                IconButton(onClick = { onMediaNextTab(track.tabId) }) {
                                    Icon(Icons.Filled.SkipNext, contentDescription = "Berikutnya")
                                }
                                IconButton(onClick = { viewModel.openFloatingPip(track.tabId, track.mediaTitle.ifBlank { track.tabTitle }, track.url) }) {
                                    Icon(Icons.Filled.PictureInPictureAlt, contentDescription = "Buka PiP")
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Vol Tab: $tabVol%", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(86.dp))
                                Slider(
                                    value = tabVol.toFloat(),
                                    onValueChange = { v ->
                                        viewModel.setTabVolume(track.tabId, v.toInt())
                                        onReinjectTab(track.tabId)
                                    },
                                    valueRange = 0f..300f,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Multi-Window PiP, Auto-PiP, Docked Sidebar Mini-Player & Live Chat Pop-out (602-606, 664, 694)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Picture-in-Picture (PiP) Multi-Jendela & Mini-Player", style = MaterialTheme.typography.titleSmall)
                MediaToggleRow("Auto-PiP Otomatis Saat Pindah Tab", state.autoPipOnTabSwitch) {
                    viewModel.setAutoPipOnTabSwitch(it)
                }
                if (activeTab != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { viewModel.openFloatingPip(activeTab.id, activeTab.displayTitle, activeTab.url, isChatPopout = false) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.PictureInPictureAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Tambah PiP")
                        }
                        OutlinedButton(
                            onClick = { viewModel.openFloatingPip(activeTab.id, activeTab.displayTitle, activeTab.url, isChatPopout = true) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Comment, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Popout Chat")
                        }
                    }
                }
                state.pipWindows.forEach { pip ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(pip.title, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        IconButton(onClick = { viewModel.updatePipWindow(pip.id) { it.copy(dockedToSidebar = !it.dockedToSidebar) } }) {
                            Icon(Icons.Filled.Dock, contentDescription = "Dock ke Sidebar")
                        }
                        IconButton(onClick = { viewModel.closePipWindow(pip.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Tutup PiP")
                        }
                    }
                }
            }
        }

        // Autoplay Blocker (627, 628), Live Caption (638), Cast/DLNA (632, 633)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Kebijakan Autoplay & Transkrip Langsung", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    AutoplayPolicy.entries.forEach { pol ->
                        FilterChip(
                            selected = state.audioSettings.autoplayPolicy == pol,
                            onClick = {
                                viewModel.updateAudioSettings { it.copy(autoplayPolicy = pol) }
                                activeTab?.id?.let { onReinjectTab(it) }
                            },
                            label = { Text(pol.label) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onToggleLiveCaptionWithPermission, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.ClosedCaption, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (state.subtitleSettings.liveCaptionEnabled) "Live Caption: ON" else "Live Caption")
                    }
                    OutlinedButton(onClick = onOpenCastDialog, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Cast, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Cast / TV")
                    }
                }
            }
        }

        // Sidebar Music Players (630) & Crossfade Playlist (685, 686)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Pemutar Musik & Antrean Putar Lintas Tab", style = MaterialTheme.typography.titleSmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    listOf(
                        "YouTube Music" to "https://music.youtube.com",
                        "Spotify Web" to "https://open.spotify.com",
                        "Apple Music" to "https://music.apple.com",
                        "SoundCloud" to "https://soundcloud.com"
                    ).forEach { (name, url) ->
                        FilterChip(selected = false, onClick = { onOpenUrl(url) }, label = { Text(name) })
                    }
                }
                if (activeTab != null && activeTab.url.startsWith("http")) {
                    OutlinedButton(
                        onClick = { viewModel.addToPlaylist(activeTab.displayTitle, activeTab.url, activeTab.id) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Tambahkan Tab Ini ke Daftar Putar")
                    }
                }
                Text("Transisi Crossfade Antartrek: ${state.crossfadeSeconds} detik", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = state.crossfadeSeconds.toFloat(),
                    onValueChange = { viewModel.setCrossfadeSeconds(it.toInt()) },
                    valueRange = 0f..12f
                )
                state.playlist.forEach { item ->
                    HorizontalDivider()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable { onOpenUrl(item.url) }
                            .padding(vertical = 4.dp)
                    ) {
                        Text(item.title, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        IconButton(onClick = { viewModel.removeFromPlaylist(item.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Hapus")
                        }
                    }
                }
            }
        }
    }
}
