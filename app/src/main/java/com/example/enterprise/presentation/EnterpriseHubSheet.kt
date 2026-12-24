package com.example.enterprise.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Security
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
import com.example.enterprise.domain.EnterprisePolicyConfig
import com.example.enterprise.domain.EnterpriseUiState

@Composable
fun EnterpriseHubSheetContent(
    state: EnterpriseUiState,
    initialTab: Int = 0,
    onUpdateConfig: ((EnterprisePolicyConfig) -> EnterprisePolicyConfig) -> Unit,
    onReloadPolicies: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onAddManagedBookmark: (String, String) -> Unit,
    onRemoveManagedBookmark: (String) -> Unit,
    onLockSessionNow: () -> Unit,
    onTestUrlPolicy: (String) -> String,
    onScanDlpSample: (String) -> String,
    onAddClientCertRule: (String, String) -> Unit,
    onRemoveClientCertRule: (String) -> Unit,
    onValidatePolicyJson: (String) -> Unit,
    onExportFile: (filename: String, mimeType: String, content: String) -> Unit,
    onGetAdmx: () -> String,
    onGetAdml: () -> String,
    onGetMacPlist: () -> String,
    onGetLinuxJson: () -> String,
    onGetDualBrowserXml: () -> String,
    onGetAuditJson: () -> String,
    onGetComplianceReport: () -> String,
    onClearAuditLogs: () -> Unit,
    onDismissBanner: () -> Unit,
    onClose: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 3)) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.92f)
            .testTag("enterprise_hub_sheet")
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
                    "Pengaturan Perusahaan & Kepatuhan",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Kebijakan grup, MDM, DLP, kiosk, dan audit keamanan",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onClose, modifier = Modifier.testTag("close_enterprise_hub_button")) {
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
                    TextButton(onClick = onDismissBanner) { Text("Tutup") }
                }
            }
        }

        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Kebijakan", maxLines = 1) },
                icon = { Icon(Icons.Filled.AdminPanelSettings, contentDescription = null) },
                modifier = Modifier.testTag("enterprise_tab_policy")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Keamanan", maxLines = 1) },
                icon = { Icon(Icons.Filled.Security, contentDescription = null) },
                modifier = Modifier.testTag("enterprise_tab_controls")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Templat", maxLines = 1) },
                icon = { Icon(Icons.Filled.Description, contentDescription = null) },
                modifier = Modifier.testTag("enterprise_tab_templates")
            )
            Tab(
                selected = selectedTab == 3,
                onClick = { selectedTab = 3 },
                text = { Text("Audit", maxLines = 1) },
                icon = { Icon(Icons.Filled.FactCheck, contentDescription = null) },
                modifier = Modifier.testTag("enterprise_tab_audit")
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(top = 12.dp)
        ) {
            when (selectedTab) {
                0 -> EnterprisePolicyViewerPanel(
                    state = state,
                    onUpdateConfig = onUpdateConfig,
                    onReloadPolicies = onReloadPolicies,
                    onOpenUrl = onOpenUrl,
                    onAddManagedBookmark = onAddManagedBookmark,
                    onRemoveManagedBookmark = onRemoveManagedBookmark,
                    onLockSessionNow = onLockSessionNow
                )
                1 -> EnterpriseControlsPanel(
                    state = state,
                    onUpdateConfig = onUpdateConfig,
                    onTestUrlPolicy = onTestUrlPolicy,
                    onScanDlpSample = onScanDlpSample,
                    onAddClientCertRule = onAddClientCertRule,
                    onRemoveClientCertRule = onRemoveClientCertRule
                )
                2 -> EnterpriseTemplatesPanel(
                    state = state,
                    onUpdateConfig = onUpdateConfig,
                    onExportTemplate = onExportFile,
                    onGetAdmx = onGetAdmx,
                    onGetAdml = onGetAdml,
                    onGetMacPlist = onGetMacPlist,
                    onGetLinuxJson = onGetLinuxJson,
                    onGetDualBrowserXml = onGetDualBrowserXml
                )
                else -> EnterpriseAuditValidatorPanel(
                    state = state,
                    onValidatePolicyJson = onValidatePolicyJson,
                    onExportFile = onExportFile,
                    onGetAuditJson = onGetAuditJson,
                    onGetComplianceReport = onGetComplianceReport,
                    onGetCurrentPolicyJson = onGetLinuxJson,
                    onClearAuditLogs = onClearAuditLogs
                )
            }
        }
    }
}
