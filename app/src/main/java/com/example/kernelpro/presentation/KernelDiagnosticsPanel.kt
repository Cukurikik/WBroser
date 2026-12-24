package com.example.kernelpro.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.kernelpro.domain.KernelProUiState
import com.example.ui.theme.MonoFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun KernelDiagnosticsPanel(
    state: KernelProUiState,
    onRunLeakCheck: () -> Unit,
    onExportJson: () -> Unit,
    onClearTrace: () -> Unit,
    onClearCrashes: () -> Unit
) {
    val timeFmt = remember { SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault()) }
    val cpu = state.cpuInfo

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Export & Leak Check Row
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onExportJson,
                modifier = Modifier.weight(1f).testTag("kernel_export_json_btn")
            ) {
                Icon(Icons.Filled.Download, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Ekspor Trace JSON")
            }
            OutlinedButton(
                onClick = onRunLeakCheck,
                modifier = Modifier.weight(1f).testTag("kernel_leak_check_btn")
            ) {
                Icon(Icons.Filled.Timeline, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Cek Delta Heap")
            }
        }

        // CPU & Runtime ABI Dispatch Summary
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Kapabilitas CPU & Runtime ART", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text("Inti CPU: ${cpu.cores} core • ABI: ${cpu.primaryAbi.ifBlank { "-" }} (${if (cpu.is64Bit) "64-bit" else "32-bit"})", style = MaterialTheme.typography.bodySmall)
                Text("ABI Didukung: ${cpu.supportedAbis.joinToString(", ")}", style = MaterialTheme.typography.labelSmall, fontFamily = MonoFontFamily, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Mesin VM: ${cpu.vmName} ${cpu.vmVersion} • Halaman: ${cpu.pageHintLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Monotonic Clock: ${cpu.monotonicTickNs} ns", style = MaterialTheme.typography.labelSmall, fontFamily = MonoFontFamily, color = MaterialTheme.colorScheme.primary)
            }
        }

        // Heap Sampler History
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Sampel Heap (${state.heapSamples.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    state.lastLeakDeltaMb?.let { delta ->
                        Text(
                            String.format("Delta: %+.2f MB", delta),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (delta > 8f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (state.heapSamples.isEmpty()) {
                    Text("Belum ada sampel heap tercatat.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    state.heapSamples.takeLast(8).reversed().forEach { s ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${timeFmt.format(Date(s.timestampMs))} (${s.label})", style = MaterialTheme.typography.labelSmall, fontFamily = MonoFontFamily)
                            Text(
                                "JVM ${String.format("%.1f", s.jvmUsedMb)}M • Native ${String.format("%.1f", s.nativeUsedMb)}M • PSS ${String.format("%.0f", s.pssMb)}M",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Deterministic Replay Trace Log
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Log Replay Trace (${state.traceEvents.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    TextButton(onClick = onClearTrace) {
                        Icon(Icons.Filled.DeleteSweep, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Bersihkan")
                    }
                }
                if (state.traceEvents.isEmpty()) {
                    Text("Belum ada event trace tercatat.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    state.traceEvents.take(15).forEach { e ->
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                "#${e.seq} [${e.category}] ${e.eventName}",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = MonoFontFamily,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(e.detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        HorizontalDivider()
                    }
                }
            }
        }

        // Crashpad-Style Exception / Crash Ring Log
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.BugReport, null, Modifier.size(18.dp))
                        Text("Catatan Crash Lokal (${state.crashLogs.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    }
                    if (state.crashLogs.isNotEmpty()) {
                        TextButton(onClick = onClearCrashes) { Text("Hapus") }
                    }
                }
                if (state.crashLogs.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Tidak ada galat fatal tercatat. Uncaught exception handler aktif untuk mencatat jejak tumpukan secara lokal jika terjadi kegagalan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                } else {
                    state.crashLogs.forEach { c ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("${c.exceptionType} (${c.threadName})", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
                            if (c.message.isNotBlank()) Text(c.message, style = MaterialTheme.typography.bodySmall)
                            Text(c.stackPreview, style = MaterialTheme.typography.labelSmall, fontFamily = MonoFontFamily, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}
