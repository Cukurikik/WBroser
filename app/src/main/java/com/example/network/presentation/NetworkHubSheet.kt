package com.example.network.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Hub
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
import com.example.network.domain.NetworkUiState

@Composable
fun NetworkHubSheetContent(
    initialTab: Int = 0,
    netState: NetworkUiState,
    activeTab: TabItem?,
    currentHost: String,
    viewModel: NetworkViewModel,
    onExportDiagnosticReport: () -> Unit,
    onExportOfflineCache: () -> Unit,
    onImportOfflineCache: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    val titles = listOf("Routing & DNS", "Kuota & Header", "TLS, Alat & Explorer")

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Icon(Icons.Filled.Hub, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Protokol Jaringan, DNS & Routing",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "SOCKS5/PAC • DNSSEC/DoQ • Bandwidth • TLS/mTLS • FTP/SFTP/WebDAV/Gemini",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Filled.Close, contentDescription = "Tutup pusat jaringan")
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
            0 -> NetworkRoutingDnsPanel(
                state = netState,
                currentUrl = activeTab?.url.orEmpty(),
                viewModel = viewModel
            )
            1 -> NetworkHeadersQuotaPanel(
                state = netState,
                currentHost = currentHost,
                activeTabId = activeTab?.id.orEmpty(),
                viewModel = viewModel
            )
            else -> NetworkSecurityToolsPanel(
                state = netState,
                currentHost = currentHost,
                viewModel = viewModel,
                onExportDiagnosticReport = onExportDiagnosticReport,
                onExportOfflineCache = onExportOfflineCache,
                onImportOfflineCache = onImportOfflineCache,
                onOpenUrl = onOpenUrl
            )
        }
    }
}
