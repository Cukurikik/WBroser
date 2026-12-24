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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.kernelpro.domain.KernelProUiState
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WbSuccess

@Composable
fun KernelStructuresPanel(
    state: KernelProUiState,
    onRunBenchmarks: () -> Unit,
    onUrlInputChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Real Benchmark Runner
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Uji Struktur Data & Alokator Kernel",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    "Menjalankan implementasi nyata Arena, Slab, Pool Intern, Latin-1, Rope, Ring Buffer bebas kunci, Bloom Filter, Aho-Corasick, Pohon Prefiks, Snapshot terkompresi, LRU berpenuaan, dan penjaga luapan integer di CPU perangkat.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Button(
                    onClick = onRunBenchmarks,
                    enabled = !state.isRunningBenchmark,
                    modifier = Modifier.fillMaxWidth().testTag("kernel_run_benchmarks_btn")
                ) {
                    Icon(Icons.Filled.PlayArrow, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (state.isRunningBenchmark) "Menjalankan Uji..." else "Jalankan Rangkaian Uji Langsung")
                }
                if (state.isRunningBenchmark) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        }

        // Benchmark results list
        if (state.benchmarks.isNotEmpty()) {
            state.benchmarks.forEach { b ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            if (b.passed) Icons.Filled.CheckCircle else Icons.Filled.Error,
                            contentDescription = if (b.passed) "Lulus" else "Gagal",
                            tint = if (b.passed) WbSuccess else MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 2.dp).size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(b.name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                Text(
                                    "${b.durationUs} µs",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = MonoFontFamily,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(b.summary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            Text(b.detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Zero-Allocation URL Slice Parser Tester
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Pengurai URL Tanpa Alokasi (Slice Bounds)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    "Mencatat rentang indeks posisi komponen URL secara langsung tanpa memecah string ke array baru.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = state.urlParserInput,
                    onValueChange = onUrlInputChange,
                    label = { Text("Masukkan URL uji") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("kernel_url_parser_input")
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = state.parsedUrlReport,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = MonoFontFamily,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}
