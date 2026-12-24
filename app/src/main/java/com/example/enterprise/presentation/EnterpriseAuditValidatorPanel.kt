package com.example.enterprise.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.enterprise.domain.EnterpriseEngine
import com.example.enterprise.domain.EnterpriseUiState
import com.example.enterprise.domain.ValidationSeverity
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WbSuccess

@Composable
fun EnterpriseAuditValidatorPanel(
    state: EnterpriseUiState,
    onValidatePolicyJson: (String) -> Unit,
    onExportFile: (filename: String, mimeType: String, content: String) -> Unit,
    onGetAuditJson: () -> String,
    onGetComplianceReport: () -> String,
    onGetCurrentPolicyJson: () -> String,
    onClearAuditLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    var policyJsonDraft by remember { mutableStateOf(onGetCurrentPolicyJson()) }

    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Enterprise Policy Validator Tool
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Validator Kebijakan Perusahaan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Periksa sintaks JSON, konflik daftar blokir/izin, URL HTTPS wajib, dan rentang nilai aman sebelum disebarkan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = policyJsonDraft,
                        onValueChange = { policyJsonDraft = it },
                        label = { Text("Tempel JSON kebijakan") },
                        maxLines = 8,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                        modifier = Modifier.fillMaxWidth().testTag("policy_validator_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onValidatePolicyJson(policyJsonDraft) },
                            modifier = Modifier.weight(1f).testTag("run_policy_validator_button")
                        ) { Text("Validasi Sekarang") }
                        OutlinedButton(
                            onClick = { policyJsonDraft = onGetCurrentPolicyJson() },
                            modifier = Modifier.weight(1f)
                        ) { Text("Muat Aktif") }
                    }
                    if (state.validatorSummary.isNotBlank()) {
                        Text(
                            state.validatorSummary,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        items(state.validatorIssues) { issue ->
            val icon = when (issue.severity) {
                ValidationSeverity.OK -> Icons.Filled.CheckCircle
                ValidationSeverity.WARN -> Icons.Filled.Warning
                ValidationSeverity.ERROR -> Icons.Filled.Error
            }
            val tint = when (issue.severity) {
                ValidationSeverity.OK -> WbSuccess
                ValidationSeverity.WARN -> MaterialTheme.colorScheme.tertiary
                ValidationSeverity.ERROR -> MaterialTheme.colorScheme.error
            }
            Surface(
                shape = MaterialTheme.shapes.small,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(icon, contentDescription = issue.severity.label, tint = tint)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(issue.path, style = MaterialTheme.typography.labelMedium, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold)
                        Text(issue.message, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        // Compliance Export & Audit Logs
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ekspor Audit & Laporan Kepatuhan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onExportFile("wbroser_audit_siem.json", "application/json", onGetAuditJson()) },
                            modifier = Modifier.weight(1f).testTag("export_audit_json_button")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Log SIEM", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onExportFile("laporan_kepatuhan_wbroser.txt", "text/plain", onGetComplianceReport()) },
                            modifier = Modifier.weight(1f).testTag("export_compliance_report_button")
                        ) {
                            Text("Laporan Audit", maxLines = 1)
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Riwayat Kejadian Audit (${state.auditLogs.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                if (state.auditLogs.isNotEmpty()) {
                    IconButton(onClick = onClearAuditLogs) {
                        Icon(Icons.Filled.Delete, contentDescription = "Bersihkan log audit")
                    }
                }
            }
        }

        if (state.auditLogs.isEmpty()) {
            item {
                Text(
                    "Belum ada kejadian keamanan yang tercatat.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            }
        } else {
            items(state.auditLogs.take(40), key = { it.id }) { entry ->
                Surface(
                    shape = MaterialTheme.shapes.small,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(10.dp)) {
                        Text(
                            "${entry.category} • ${entry.action} — ${entry.outcome}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            EnterpriseEngine.formatSyslogLine(entry),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = MonoFontFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}
