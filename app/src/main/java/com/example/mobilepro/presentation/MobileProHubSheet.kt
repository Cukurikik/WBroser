package com.example.mobilepro.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Gesture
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
import com.example.mobilepro.domain.BottomToolbarItem
import com.example.mobilepro.domain.MobileProSettings
import com.example.mobilepro.domain.MobileProUiState
import com.example.mobilepro.domain.MobileProfileMode

@Composable
fun MobileProHubSheetContent(
    state: MobileProUiState,
    initialTab: Int = 0,
    currentHost: String,
    onUpdateSettings: ((MobileProSettings) -> MobileProSettings) -> Unit,
    onToggleBottomItem: (BottomToolbarItem) -> Unit,
    onSetSiteDesktop: (String, Boolean) -> Unit,
    onResetSiteDesktop: (String) -> Unit,
    onApplyMobileJs: () -> Unit,
    onSwitchProfile: (MobileProfileMode) -> Unit,
    onRefreshDiag: () -> Unit,
    onExportPortableZip: () -> Unit,
    onDismissBanner: () -> Unit,
    onClose: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.92f)
            .testTag("mobile_pro_hub_sheet")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Utilitas Seluler & Sentuh", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    "Gestur satu tangan, hemat kuota, baterai & cadangan portabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onClose, modifier = Modifier.testTag("close_mobile_hub_btn")) {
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
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Gestur & Layar", maxLines = 1) }, icon = { Icon(Icons.Filled.Gesture, contentDescription = null) }, modifier = Modifier.testTag("mobile_tab_gestures"))
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Efisiensi & Jaringan", maxLines = 1) }, icon = { Icon(Icons.Filled.BatterySaver, contentDescription = null) }, modifier = Modifier.testTag("mobile_tab_efficiency"))
        }

        Column(modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 12.dp)) {
            when (selectedTab) {
                0 -> MobileGesturesDisplayPanel(
                    settings = state.settings,
                    currentHost = currentHost,
                    siteDesktopOverrides = state.siteDesktopOverrides,
                    onUpdateSettings = onUpdateSettings,
                    onToggleBottomItem = onToggleBottomItem,
                    onSetSiteDesktop = onSetSiteDesktop,
                    onResetSiteDesktop = onResetSiteDesktop,
                    onApplyMobileJs = onApplyMobileJs
                )
                else -> MobileEfficiencyDiagPanel(
                    settings = state.settings,
                    diagnostics = state.diagnostics,
                    onUpdateSettings = onUpdateSettings,
                    onSwitchProfile = onSwitchProfile,
                    onRefreshDiag = onRefreshDiag,
                    onExportPortableZip = onExportPortableZip
                )
            }
        }
    }
}
