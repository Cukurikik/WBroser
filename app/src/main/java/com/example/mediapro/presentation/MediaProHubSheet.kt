package com.example.mediapro.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.mediapro.domain.MediaProUiState
import com.example.mediapro.domain.MediaSectionTab

@Composable
fun MediaProHubSheetContent(
    state: MediaProUiState,
    initialTab: Int,
    activeMediaTabs: List<Pair<String, String>>,
    vm: MediaProViewModel,
    onPickLocalMedia: () -> Unit,
    onPickSubtitleFile: () -> Unit,
    onApplyPlayerJs: () -> Unit,
    onExportJson: () -> Unit,
    onResetMediaSubsystem: () -> Unit,
    onClose: () -> Unit
) {
    LaunchedEffect(initialTab) {
        val target = MediaSectionTab.entries.getOrNull(initialTab) ?: MediaSectionTab.DSP
        vm.selectTab(target)
        vm.refreshAudioHardware()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 760.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Audio DSP, Codec & Media Web",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "browser://media-internals • Perangkat output, codec HW/SW, DSP & kontrol pemutar",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onClose, modifier = Modifier.testTag("media_hub_close_btn")) {
                Icon(Icons.Filled.Close, contentDescription = "Tutup")
            }
        }

        state.statusMessage?.let { msg ->
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.weight(1f))
                    TextButton(onClick = { vm.showStatus(null) }) { Text("OK") }
                }
            }
        }

        ScrollableTabRow(selectedTabIndex = state.selectedTab.ordinal, edgePadding = 0.dp) {
            MediaSectionTab.entries.forEach { tab ->
                val icon = when (tab) {
                    MediaSectionTab.DSP -> Icons.Filled.GraphicEq
                    MediaSectionTab.CODECS -> Icons.Filled.Tune
                    MediaSectionTab.PLAYER -> Icons.Filled.PlayCircle
                    MediaSectionTab.DIAGNOSTICS -> Icons.Filled.Build
                }
                Tab(
                    selected = state.selectedTab == tab,
                    onClick = { vm.selectTab(tab) },
                    text = { Text(tab.label) },
                    icon = { Icon(icon, contentDescription = null) },
                    modifier = Modifier.testTag("media_tab_${tab.name.lowercase()}")
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp)
        ) {
            when (state.selectedTab) {
                MediaSectionTab.DSP -> MediaDspPanel(
                    state = state,
                    onUpdateSettings = { vm.updateSettings(it) },
                    onRefreshHardware = { vm.refreshAudioHardware() },
                    onRunDspTest = { vm.runDspTest() }
                )
                MediaSectionTab.CODECS -> MediaCodecPanel(
                    state = state,
                    onToggleHwOnly = { vm.toggleHardwareCodecsOnly() },
                    onCodecFilterChange = { vm.setCodecFilter(it) },
                    onPickLocalMedia = onPickLocalMedia,
                    onPickSubtitleFile = onPickSubtitleFile
                )
                MediaSectionTab.PLAYER -> MediaPlayerWebPanel(
                    state = state,
                    onUpdateSettings = { vm.updateSettings(it) },
                    onApplyToActiveTab = onApplyPlayerJs
                )
                MediaSectionTab.DIAGNOSTICS -> MediaDiagnosticsPanel(
                    state = state,
                    activeMediaTabs = activeMediaTabs,
                    onUpdateSettings = { vm.updateSettings(it) },
                    onAbrSamplesChange = { vm.updateAbrSamples(it) },
                    onExportJson = onExportJson,
                    onResetMediaSubsystem = onResetMediaSubsystem
                )
            }
        }
    }
}
