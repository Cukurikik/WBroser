package com.example.webstd.presentation

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.webstd.domain.WebStandardsUiState
import com.example.webstd.domain.WebStdCategory

@Composable
fun WebStandardsCompliancePanel(
    state: WebStandardsUiState,
    viewModel: WebStandardsViewModel,
    onRunComplianceSuite: () -> Unit,
    onRunJsBenchmark: () -> Unit,
    onPollCspViolations: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // Runner & Compliance Score Card
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Penguji Kepatuhan Standar Web & Mesin JS", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                if (state.probeResults.isNotEmpty()) {
                    val supported = state.probeResults.count { it.supported }
                    Text(
                        "Skor Kompatibilitas Langsung: ${state.complianceScorePct}% ($supported/${state.probeResults.size} API didukung)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    LinearProgressIndicator(
                        progress = { state.complianceScorePct / 100f },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text(
                        "Jalankan pengujian langsung terhadap mesin JavaScript dan API WebView yang aktif saat ini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = onRunComplianceSuite, modifier = Modifier.weight(1f).testTag("run_webstd_test_btn")) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Uji Standar Web")
                    }
                    OutlinedButton(onClick = onRunJsBenchmark, modifier = Modifier.weight(1f).testTag("run_js_bench_btn")) {
                        Icon(Icons.Filled.Speed, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Benchmark JS")
                    }
                }
                if (state.jsBenchmarkSummary.isNotBlank()) {
                    Text(
                        state.jsBenchmarkSummary,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // Category Filter Chips
        if (state.probeResults.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                FilterChip(
                    selected = state.selectedCategoryFilter == null,
                    onClick = { viewModel.selectCategoryFilter(null) },
                    label = { Text("Semua (${state.probeResults.size})") }
                )
                WebStdCategory.entries.forEach { cat ->
                    val cnt = state.probeResults.count { it.category == cat }
                    FilterChip(
                        selected = state.selectedCategoryFilter == cat,
                        onClick = { viewModel.selectCategoryFilter(cat) },
                        label = { Text("${cat.label} ($cnt)") }
                    )
                }
            }

            val filtered = state.probeResults.filter {
                state.selectedCategoryFilter == null || it.category == state.selectedCategoryFilter
            }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    filtered.forEach { item ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Icon(
                                if (item.supported) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = if (item.supported) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                if (item.detail.isNotBlank()) {
                                    Text(item.detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Text(
                                if (item.supported) "Didukung" else "Terbatas",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (item.supported) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        // Reporting API & CSP Violation Inspector
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Log Pelanggaran CSP & Reporting API (${state.cspViolations.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    OutlinedButton(onClick = onPollCspViolations) { Text("Periksa") }
                }
                if (state.cspViolations.isEmpty()) {
                    Text("Belum ada pelanggaran kebijakan CSP yang tercatat pada tab aktif.", style = MaterialTheme.typography.bodySmall)
                } else {
                    state.cspViolations.take(12).forEach { v ->
                        Text("${v.violatedDirective}: ${v.blockedUri}", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}
