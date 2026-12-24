package com.example.experimental.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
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
import com.example.experimental.domain.ExperimentalState

@Composable
fun ExperimentalHubSheetContent(
    initialTab: Int = 0,
    expState: ExperimentalState,
    activeTab: TabItem?,
    currentHost: String,
    viewModel: ExperimentalViewModel,
    onOpenUrl: (String) -> Unit,
    onRunPageJs: (String) -> Unit,
    onReadAloudPage: () -> Unit,
    onTranslatePage: (Boolean) -> Unit,
    onReinjectA11y: () -> Unit,
    onStartVoiceCommand: () -> Unit,
    onCaptureTimeTravelSnapshot: () -> Unit,
    onCheckDiffMonitor: () -> Unit,
    onPickWarcFile: () -> Unit,
    onPickSqliteFile: (String) -> Unit,
    onPromptBiometricToggle: () -> Unit,
    onOpenWaybackArchive: () -> Unit,
    onCopyText: (String) -> Unit,
    onExportUniversalConfig: () -> Unit,
    onImportUniversalConfig: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    val titles = listOf("Aksesibilitas & Bahasa", "Lab Eksperimen", "Diagnostik & .browsercfg")

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Icon(Icons.Filled.AccessibilityNew, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Aksesibilitas, Bahasa & Lab Eksperimen",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "TTS • Bionic • Terjemahan • Spasial 3D • SQLite/WARC • .browsercfg",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Filled.Close, contentDescription = "Tutup pusat aksesibilitas")
            }
        }

        PrimaryTabRow(selectedTabIndex = selectedTab) {
            titles.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        when (selectedTab) {
            0 -> AccessibilityL10nPanel(
                expState = expState,
                activeTab = activeTab,
                viewModel = viewModel,
                onReadAloudPage = onReadAloudPage,
                onTranslatePage = onTranslatePage,
                onReinjectA11y = onReinjectA11y,
                onStartVoiceCommand = onStartVoiceCommand
            )
            1 -> ExperimentalLabsPanel(
                expState = expState,
                activeTab = activeTab,
                viewModel = viewModel,
                onOpenUrl = onOpenUrl,
                onRunPageJs = onRunPageJs,
                onCaptureTimeTravelSnapshot = onCaptureTimeTravelSnapshot,
                onCheckDiffMonitor = onCheckDiffMonitor,
                onPickWarcFile = onPickWarcFile,
                onPickSqliteFile = onPickSqliteFile,
                onPromptBiometricToggle = onPromptBiometricToggle,
                onOpenWaybackArchive = onOpenWaybackArchive,
                onCopyText = onCopyText
            )
            else -> DiagnosticsConfigPanel(
                expState = expState,
                currentHost = currentHost,
                viewModel = viewModel,
                onExportUniversalConfig = onExportUniversalConfig,
                onImportUniversalConfig = onImportUniversalConfig
            )
        }
    }
}
