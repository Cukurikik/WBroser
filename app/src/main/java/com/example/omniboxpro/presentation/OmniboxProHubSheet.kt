package com.example.omniboxpro.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Search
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
import com.example.omniboxpro.domain.OmniboxEngineProfile
import com.example.omniboxpro.domain.OmniboxProSettings
import com.example.omniboxpro.domain.OmniboxProUiState

@Composable
fun OmniboxProHubSheetContent(
    state: OmniboxProUiState,
    initialTab: Int = 0,
    onUpdateSettings: ((OmniboxProSettings) -> OmniboxProSettings) -> Unit,
    onAddOrUpdateEngine: (OmniboxEngineProfile) -> Unit,
    onDeleteEngine: (String) -> Unit,
    onSetDefaultEngine: (String) -> Unit,
    onAcceptOpenSearch: () -> Unit,
    onDismissOpenSearch: () -> Unit,
    onAddPinnedDomain: (String, String, String) -> Unit,
    onRemovePinnedDomain: (String) -> Unit,
    onClearSearchHistory: () -> Unit,
    onAddGesture: (String, String, String) -> Unit,
    onDeleteGesture: (String) -> Unit,
    onTriggerGestureAction: (String) -> Unit,
    onUpdateKeybinding: (String, String) -> Unit,
    onResetKeybindings: () -> Unit,
    onExportEnginesJson: () -> Unit,
    onImportEnginesJson: () -> Unit,
    onExportKeybindingsJson: () -> Unit,
    onImportKeybindingsJson: () -> Unit,
    onDismissBanner: () -> Unit,
    onClose: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.9f)
            .testTag("omnibox_pro_hub_sheet")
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
                    "Mesin Pencari, Omnibox & Navigasi",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Atur !bang, saran pintar, gestur, dan pintasan perintah",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onClose, modifier = Modifier.testTag("close_omnibox_hub_button")) {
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
                    Text(
                        msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onDismissBanner) {
                        Text("Tutup")
                    }
                }
            }
        }

        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Mesin & Omnibox", maxLines = 1) },
                icon = { Icon(Icons.Filled.Search, contentDescription = null) },
                modifier = Modifier.testTag("omnibox_tab_engines")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Navigasi & Gestur", maxLines = 1) },
                icon = { Icon(Icons.Filled.Gesture, contentDescription = null) },
                modifier = Modifier.testTag("omnibox_tab_gestures")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Pintasan & Ekspor", maxLines = 1) },
                icon = { Icon(Icons.Filled.Keyboard, contentDescription = null) },
                modifier = Modifier.testTag("omnibox_tab_keybindings")
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(top = 12.dp)
        ) {
            when (selectedTab) {
                0 -> OmniboxSearchSettingsPanel(
                    state = state,
                    onUpdateSettings = onUpdateSettings,
                    onAddOrUpdateEngine = onAddOrUpdateEngine,
                    onDeleteEngine = onDeleteEngine,
                    onSetDefaultEngine = onSetDefaultEngine,
                    onAcceptOpenSearch = onAcceptOpenSearch,
                    onDismissOpenSearch = onDismissOpenSearch,
                    onAddPinnedDomain = onAddPinnedDomain,
                    onRemovePinnedDomain = onRemovePinnedDomain,
                    onClearSearchHistory = onClearSearchHistory
                )
                1 -> NavigationGesturesPanel(
                    state = state,
                    onUpdateSettings = onUpdateSettings,
                    onAddGesture = onAddGesture,
                    onDeleteGesture = onDeleteGesture,
                    onTriggerGestureAction = onTriggerGestureAction
                )
                else -> KeybindingsExportPanel(
                    state = state,
                    onUpdateKeybinding = onUpdateKeybinding,
                    onResetAll = onResetKeybindings,
                    onExportEnginesJson = onExportEnginesJson,
                    onImportEnginesJson = onImportEnginesJson,
                    onExportKeybindingsJson = onExportKeybindingsJson,
                    onImportKeybindingsJson = onImportKeybindingsJson
                )
            }
        }
    }
}
