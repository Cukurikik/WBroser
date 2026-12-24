package com.example.a11ypro.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Explore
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
import com.example.a11ypro.domain.A11yProSettings
import com.example.a11ypro.domain.A11yProUiState

@Composable
fun A11yProHubSheetContent(
    state: A11yProUiState,
    initialTab: Int = 0,
    currentHost: String,
    onUpdateSettings: ((A11yProSettings) -> A11yProSettings) -> Unit,
    onApplyToActiveTab: () -> Unit,
    onScanHeadings: () -> Unit,
    onJumpToHeading: (Int) -> Unit,
    onScanLandmarks: () -> Unit,
    onJumpToLandmark: (Int) -> Unit,
    onRunAudit: () -> Unit,
    onSetSiteFontScale: (String, Int) -> Unit,
    onTranscriptSearch: (String) -> Unit,
    onExportTranscript: () -> Unit,
    onPlayTestCue: (String) -> Unit,
    onExportProfile: () -> Unit,
    onImportProfile: () -> Unit,
    onRunDiagnostics: () -> Unit,
    onDismissBanner: () -> Unit,
    onClose: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.92f)
            .testTag("a11y_pro_hub_sheet")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Aksesibilitas & Ergonomi", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    "Kontras tinggi, alat bantu baca, navigasi keyboard & audio",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onClose, modifier = Modifier.testTag("close_a11y_hub_btn")) {
                Icon(Icons.Filled.Close, contentDescription = "Tutup panel")
            }
        }

        state.statusBanner?.let { msg ->
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.weight(1f))
                    TextButton(onClick = onDismissBanner) { Text("Tutup") }
                }
            }
        }

        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Visual", maxLines = 1) }, icon = { Icon(Icons.Filled.Contrast, contentDescription = null) }, modifier = Modifier.testTag("a11y_tab_visual"))
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Motor & Audio", maxLines = 1) }, icon = { Icon(Icons.Filled.AccessibilityNew, contentDescription = null) }, modifier = Modifier.testTag("a11y_tab_motor"))
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Navigasi", maxLines = 1) }, icon = { Icon(Icons.Filled.Explore, contentDescription = null) }, modifier = Modifier.testTag("a11y_tab_nav"))
        }

        Column(modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 12.dp)) {
            when (selectedTab) {
                0 -> A11yVisualMotionPanel(
                    settings = state.settings,
                    onUpdateSettings = onUpdateSettings
                )
                1 -> A11yMotorAudioPanel(
                    settings = state.settings,
                    onUpdateSettings = onUpdateSettings,
                    onPlayTestCue = onPlayTestCue,
                    onExportProfile = onExportProfile,
                    onImportProfile = onImportProfile
                )
                else -> A11yNavigationAuditPanel(
                    state = state,
                    currentHost = currentHost,
                    onApplyToActiveTab = onApplyToActiveTab,
                    onScanHeadings = onScanHeadings,
                    onJumpToHeading = onJumpToHeading,
                    onScanLandmarks = onScanLandmarks,
                    onJumpToLandmark = onJumpToLandmark,
                    onRunAudit = onRunAudit,
                    onSetSiteFontScale = onSetSiteFontScale,
                    onTranscriptSearch = onTranscriptSearch,
                    onExportTranscript = onExportTranscript,
                    onRunDiagnostics = onRunDiagnostics
                )
            }
        }
    }
}
