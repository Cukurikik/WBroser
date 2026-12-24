package com.example.downloadpro.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.downloadpro.domain.DownloadFilterStatus
import com.example.downloadpro.domain.DownloadGroupMode
import com.example.downloadpro.domain.DownloadPriority
import com.example.downloadpro.domain.DownloadProSettings
import com.example.downloadpro.domain.DownloadProUiState
import com.example.downloadpro.domain.SizeFilterRange

@Composable
fun DownloadProHubSheetContent(
    state: DownloadProUiState,
    initialTab: Int = 0,
    onEnqueueUrl: (String, DownloadPriority, String) -> Unit,
    onEnqueueBatch: (List<String>) -> Unit,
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
    onImportBatchFile: () -> Unit,
    onExtractLinksFromActiveTab: (String) -> Unit,
    onExportFile: (filename: String, content: String) -> Unit,
    onGetHistoryCsv: () -> String,
    onGetHistoryHtml: () -> String,
    onGetHistoryJson: () -> String,
    onGetFailedUrls: () -> String,
    onUpdateSettings: ((DownloadProSettings) -> DownloadProSettings) -> Unit,
    onAddDomainRule: (String, String) -> Unit,
    onRemoveDomainRule: (String) -> Unit,
    onClearLogs: () -> Unit,
    onDismissBanner: () -> Unit,
    onClose: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 3)) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.92f)
            .testTag("download_pro_hub_sheet")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Manajer Unduhan & Transfer",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Multi-segmen, antrean prioritas, batch URL, dan verifikasi",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onClose, modifier = Modifier.testTag("close_download_hub_button")) {
                Icon(Icons.Filled.Close, contentDescription = "Tutup panel")
            }
        }

        state.statusBanner?.let { msg ->
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.weight(1f))
                    TextButton(onClick = onDismissBanner) { Text("Tutup") }
                }
            }
        }

        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Antrean", maxLines = 1) }, icon = { Icon(Icons.Filled.CloudDownload, contentDescription = null) }, modifier = Modifier.testTag("dl_tab_queue"))
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Batch", maxLines = 1) }, icon = { Icon(Icons.Filled.Build, contentDescription = null) }, modifier = Modifier.testTag("dl_tab_batch"))
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Aturan", maxLines = 1) }, icon = { Icon(Icons.Filled.Tune, contentDescription = null) }, modifier = Modifier.testTag("dl_tab_settings"))
            Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("Konsol", maxLines = 1) }, icon = { Icon(Icons.Filled.Terminal, contentDescription = null) }, modifier = Modifier.testTag("dl_tab_console"))
        }

        Column(modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 12.dp)) {
            when (selectedTab) {
                0 -> DownloadQueuePanel(
                    state = state,
                    onEnqueueUrl = onEnqueueUrl,
                    onStart = onStart,
                    onPause = onPause,
                    onPauseAll = onPauseAll,
                    onResumeAll = onResumeAll,
                    onRetryAllFailed = onRetryAllFailed,
                    onCancel = onCancel,
                    onTogglePin = onTogglePin,
                    onSetPriority = onSetPriority,
                    onUpdateNotes = onUpdateNotes,
                    onVerifyChecksum = onVerifyChecksum,
                    onCopyText = onCopyText,
                    onSetFilterStatus = onSetFilterStatus,
                    onSetSizeFilter = onSetSizeFilter,
                    onSetGroupMode = onSetGroupMode,
                    onSetSearchQuery = onSetSearchQuery,
                    onSendToAria2 = onSendToAria2
                )
                1 -> DownloadBatchToolsPanel(
                    state = state,
                    onEnqueueBatch = onEnqueueBatch,
                    onImportBatchFile = onImportBatchFile,
                    onExtractLinksFromActiveTab = onExtractLinksFromActiveTab,
                    onExportFile = onExportFile,
                    onGetHistoryCsv = onGetHistoryCsv,
                    onGetHistoryHtml = onGetHistoryHtml,
                    onGetHistoryJson = onGetHistoryJson,
                    onGetFailedUrls = onGetFailedUrls,
                    onSendToAria2 = onSendToAria2
                )
                2 -> DownloadEngineSettingsPanel(
                    state = state,
                    onUpdateSettings = onUpdateSettings,
                    onAddDomainRule = onAddDomainRule,
                    onRemoveDomainRule = onRemoveDomainRule
                )
                else -> DownloadLogConsolePanel(
                    state = state,
                    onClearLogs = onClearLogs
                )
            }
        }
    }
}
