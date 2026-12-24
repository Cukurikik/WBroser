package com.example.securityhardening.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Security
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.securityhardening.domain.SecurityHardeningUiState

@Composable
fun SecurityHardeningHubSheetContent(
    initialTab: Int = 0,
    secState: SecurityHardeningUiState,
    activeUrl: String,
    httpsOnlyEnabled: Boolean,
    dohEnabled: Boolean,
    viewModel: SecurityHardeningViewModel,
    onRefreshProcesses: () -> Unit,
    onTriggerEmergencyKillSwitch: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    val titles = listOf("Sandbox & Memori", "DOM, Phishing & File", "Audit & Kebijakan")

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Icon(Icons.Filled.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Keamanan Aplikasi, Exploit & Sandbox",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "Mitigasi Memori • Isolasi Proses • Anti-Phishing • Diagnostik Mandiri",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onDismiss, modifier = Modifier.testTag("sechardening_close_btn")) {
                Icon(Icons.Filled.Close, contentDescription = "Tutup keamanan aplikasi")
            }
        }

        PrimaryTabRow(selectedTabIndex = selectedTab) {
            titles.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("sechardening_tab_$idx")
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        when (selectedTab) {
            0 -> SandboxExploitPanel(
                secState = secState,
                viewModel = viewModel,
                onRefreshProcesses = onRefreshProcesses,
                onTriggerEmergencyKillSwitch = onTriggerEmergencyKillSwitch
            )
            1 -> DomPhishingShieldPanel(
                secState = secState,
                activeUrl = activeUrl,
                viewModel = viewModel
            )
            else -> PolicySelfTestPanel(
                secState = secState,
                httpsOnlyEnabled = httpsOnlyEnabled,
                dohEnabled = dohEnabled,
                viewModel = viewModel
            )
        }
    }
}
