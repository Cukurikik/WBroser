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
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.kernelpro.domain.KernelProUiState
import com.example.kernelpro.domain.MemoryPressureLevel
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WbSuccess

@Composable
fun KernelInternalsDashboardPanel(
    state: KernelProUiState,
    openTabCount: Int,
    onRefresh: () -> Unit,
    onTrimGc: (MemoryPressureLevel) -> Unit,
    onClearWebViewCache: () -> Unit
) {
    val m = state.memory
    val ramUsedRatio = if (m.totalRamBytes > 0L) {
        ((m.totalRamBytes - m.availableRamBytes).toFloat() / m.totalRamBytes).coerceIn(0f, 1f)
    } else 0f
    val jvmRatio = if (m.jvmMaxBytes > 0L) (m.jvmUsedBytes.toFloat() / m.jvmMaxBytes).coerceIn(0f, 1f) else 0f
    val nativeRatio = if (m.nativeHeapSizeBytes > 0L) (m.nativeHeapAllocatedBytes.toFloat() / m.nativeHeapSizeBytes).coerceIn(0f, 1f) else 0f

    val pressureColor = when (state.pressureLevel) {
        MemoryPressureLevel.NORMAL -> WbSuccess
        MemoryPressureLevel.MODERATE -> Color(0xFFF59E0B)
        MemoryPressureLevel.CRITICAL -> MaterialTheme.colorScheme.error
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Quick Action Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onRefresh,
                modifier = Modifier.weight(1f).testTag("kernel_refresh_btn")
            ) {
                Icon(Icons.Filled.Refresh, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Segarkan Metrik")
            }
            OutlinedButton(
                onClick = { onTrimGc(MemoryPressureLevel.MODERATE) },
                modifier = Modifier.weight(1f).testTag("kernel_trim_gc_btn")
            ) {
                Icon(Icons.Filled.CleaningServices, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Trim & GC")
            }
        }

        // Memory Pressure Notification Bus Card
        Surface(
            color = pressureColor.copy(alpha = 0.12f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Memory, null, tint = pressureColor)
                        Text(
                            "Bus Tekanan Memori: ${state.pressureLevel.label}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = pressureColor
                        )
                    }
                    Text(
                        "Tab: $openTabCount",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = MonoFontFamily
                    )
                }
                Text(
                    "Menerima sinyal sistem Android secara langsung dan melepaskan cache internal saat memori menipis.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AssistChip(onClick = { onTrimGc(MemoryPressureLevel.NORMAL) }, label = { Text("Normal") })
                    AssistChip(onClick = { onTrimGc(MemoryPressureLevel.MODERATE) }, label = { Text("Trim Moderat") })
                    AssistChip(onClick = { onTrimGc(MemoryPressureLevel.CRITICAL) }, label = { Text("Trim Kritis") })
                    AssistChip(onClick = onClearWebViewCache, label = { Text("Cache Web") })
                }
            }
        }

        // Live OS / ART Memory Telemetry Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Telemetri Memori Waktu-Nyata", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)

                MetricBar(
                    label = "RAM Perangkat Terpakai",
                    value = "${(m.totalRamBytes - m.availableRamBytes) / (1024 * 1024)} MB / ${m.totalRamBytes / (1024 * 1024)} MB",
                    progress = ramUsedRatio
                )
                MetricBar(
                    label = "Heap JVM / ART",
                    value = "${m.jvmUsedBytes / (1024 * 1024)} MB / ${m.jvmMaxBytes / (1024 * 1024)} MB",
                    progress = jvmRatio
                )
                MetricBar(
                    label = "Heap Native",
                    value = "${m.nativeHeapAllocatedBytes / (1024 * 1024)} MB / ${m.nativeHeapSizeBytes / (1024 * 1024)} MB",
                    progress = nativeRatio
                )

                HorizontalDivider()
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MiniStat("PSS Total", "${m.totalPssKb / 1024} MB")
                    MiniStat("Grafis GPU", "${m.graphicsPssKb / 1024} MB")
                    MiniStat("Stack", "${m.stackPssKb / 1024} MB")
                    MiniStat("Batas Cache", "${m.adaptiveCacheBudgetMb} MB")
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MiniStat("Private Dirty", "${m.privateDirtyKb / 1024} MB")
                    MiniStat("Pool Intern", "${state.internPoolCount} token")
                    MiniStat("Hemat Intern", "${state.internPoolSavedBytes / 1024} KB")
                    MiniStat(
                        "Delta GC",
                        state.lastLeakDeltaMb?.let { String.format("%+.1f MB", it) } ?: "-"
                    )
                }
            }
        }

        // Logical Browser Processes & QoS Tagging
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Peran Proses & Label QoS", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                state.logicalProcesses.forEach { proc ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${proc.role.label} (${proc.activeCount})", style = MaterialTheme.typography.labelLarge)
                            Text(
                                "${proc.role.flag} • ${proc.pidLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonoFontFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("~${proc.estMemoryMb} MB", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            Text(proc.qosLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    HorizontalDivider()
                }
                Text(
                    "Catatan: Pada Android, isolasi proses penuh, halaman memori, dan penjadwalan inti dikelola oleh OS Android dan Chromium WebView.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Active OS Thread Inspector
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Utas Aktif Terdaftar (${state.threads.size} ditampilkan)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                state.threads.take(12).forEach { t ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            t.name,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = MonoFontFamily,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "${t.state} • P${t.priority}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricBar(label: String, value: String, progress: Float) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.labelSmall, fontFamily = MonoFontFamily, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun MiniStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
