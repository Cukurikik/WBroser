package com.example.kernelpro.presentation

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
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Speed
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
import com.example.kernelpro.domain.KernelProUiState
import com.example.kernelpro.domain.KernelSectionTab
import com.example.kernelpro.domain.MemoryPressureLevel

@Composable
fun KernelProHubSheetContent(
    state: KernelProUiState,
    initialTab: Int,
    openTabCount: Int,
    vm: KernelProViewModel,
    onClearWebViewCache: () -> Unit,
    onExportJson: () -> Unit,
    onClose: () -> Unit
) {
    LaunchedEffect(initialTab) {
        val target = KernelSectionTab.entries.getOrNull(initialTab) ?: KernelSectionTab.INTERNALS
        vm.selectTab(target)
        vm.refreshTelemetry(openTabCount = openTabCount, reason = "open_dashboard")
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 760.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Kernel, Memori & Diagnostik",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "browser://internals • Telemetri RAM, GC, struktur data, dan trace runtime",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onClose, modifier = Modifier.testTag("kernel_hub_close_btn")) {
                Icon(Icons.Filled.Close, contentDescription = "Tutup")
            }
        }

        // Status banner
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
                    Text(
                        msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { vm.showStatus(null) }) { Text("OK") }
                }
            }
        }

        // Tabs
        ScrollableTabRow(
            selectedTabIndex = state.selectedTab.ordinal,
            edgePadding = 0.dp
        ) {
            KernelSectionTab.entries.forEach { tab ->
                val icon = when (tab) {
                    KernelSectionTab.INTERNALS -> Icons.Filled.Memory
                    KernelSectionTab.STRUCTURES -> Icons.Filled.Speed
                    KernelSectionTab.TUNING -> Icons.Filled.Tune
                    KernelSectionTab.DIAGNOSTICS -> Icons.Filled.Build
                }
                Tab(
                    selected = state.selectedTab == tab,
                    onClick = { vm.selectTab(tab) },
                    text = { Text(tab.label) },
                    icon = { Icon(icon, contentDescription = null) },
                    modifier = Modifier.testTag("kernel_tab_${tab.name.lowercase()}")
                )
            }
        }

        // Content Scroll
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp)
        ) {
            when (state.selectedTab) {
                KernelSectionTab.INTERNALS -> KernelInternalsDashboardPanel(
                    state = state,
                    openTabCount = openTabCount,
                    onRefresh = { vm.refreshTelemetry(openTabCount = openTabCount, reason = "manual") },
                    onTrimGc = { level -> vm.triggerMemoryTrimAndGc(level, openTabCount = openTabCount) },
                    onClearWebViewCache = onClearWebViewCache
                )
                KernelSectionTab.STRUCTURES -> KernelStructuresPanel(
                    state = state,
                    onRunBenchmarks = { vm.runMicroBenchmarks() },
                    onUrlInputChange = { vm.updateUrlParserInput(it) }
                )
                KernelSectionTab.TUNING -> KernelTuningPanel(
                    state = state,
                    onUpdateSettings = { vm.updateSettings(it) }
                )
                KernelSectionTab.DIAGNOSTICS -> KernelDiagnosticsPanel(
                    state = state,
                    onRunLeakCheck = { vm.runLeakDeltaCheck() },
                    onExportJson = onExportJson,
                    onClearTrace = { vm.clearTraceLog() },
                    onClearCrashes = { vm.clearCrashLogs() }
                )
            }
        }
    }
}
