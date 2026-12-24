package com.example.render.presentation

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
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.render.domain.PrintOrientation
import com.example.render.domain.PrintPaperSize
import com.example.render.domain.RenderUiState
import java.util.Locale

@Composable
fun PrintDiagnosticsPanel(
    state: RenderUiState,
    viewModel: RenderViewModel,
    onPollActiveTabMetrics: () -> Unit,
    onTriggerPrintOrVectorPdf: () -> Unit
) {
    val s = state.settings
    val d = state.diagnostics

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // Print Pagination & CSS @page Rules
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Mesin Paginasi Cetak, Aturan @page & PDF Vektor", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("Ukuran Kertas (@page size):", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    PrintPaperSize.entries.forEach { ps ->
                        FilterChip(
                            selected = s.printPaperSize == ps,
                            onClick = { viewModel.updateSettings { it.copy(printPaperSize = ps) } },
                            label = { Text(ps.label) }
                        )
                    }
                }
                Text("Orientasi Halaman:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PrintOrientation.entries.forEach { po ->
                        FilterChip(
                            selected = s.printOrientation == po,
                            onClick = { viewModel.updateSettings { it.copy(printOrientation = po) } },
                            label = { Text(po.label) }
                        )
                    }
                }
                RenderToggle("Sertakan Grafik & Warna Latar Belakang Saat Cetak", s.printBackgroundGraphics) { v ->
                    viewModel.updateSettings { it.copy(printBackgroundGraphics = v) }
                }
                RenderToggle("Prioritaskan Keluaran PDF Vektor Asli", s.vectorPdfExportPreferred) { v ->
                    viewModel.updateSettings { it.copy(vectorPdfExportPreferred = v) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onTriggerPrintOrVectorPdf,
                        modifier = Modifier.weight(1f).testTag("render_print_pdf_btn")
                    ) {
                        Icon(
                            if (s.vectorPdfExportPreferred) Icons.Filled.PictureAsPdf else Icons.Filled.Print,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Cetak / Ekspor PDF Vektor")
                    }
                }
            }
        }

        // Layout, Tile Raster & Paint Diagnostics
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Diagnostik Tata Letak, Tile Raster & GPU", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    IconButton(onClick = onPollActiveTabMetrics) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Ambil metrik render tab aktif")
                    }
                }
                RenderToggle("Tampilkan Overlay Diagnostik Layout & Paint di Halaman", s.diagnosticsOverlayEnabled) { v ->
                    viewModel.updateSettings { it.copy(diagnosticsOverlayEnabled = v) }
                }
                DiagMetricRow("Versi OpenGL ES / WebGL", "GLES ${d.glEsVersion}")
                DiagMetricRow("Refresh Rate Layar Aktif", String.format(Locale.US, "%.0f Hz", d.refreshRateHz))
                DiagMetricRow("Gamut Lebar / HDR", "${if (d.isWideColorGamut) "Wide Gamut" else "sRGB"} • ${if (d.isHdrCapable) "HDR" else "SDR"}")
                DiagMetricRow("Skala DPI Layar (Fractional)", "${d.densityDpi} dpi (${String.format(Locale.US, "%.2fx", d.scaledDensity)})")
                DiagMetricRow("Simpul DOM / Lapisan GPU Aktif", "${d.activeDomNodes} DOM • ${d.compositedLayers} Layers")
                DiagMetricRow("Waktu Tata Letak / Gambar", "${d.layoutTimeMs} ms / ${d.paintTimeMs} ms")
                DiagMetricRow("Petak Raster Aktif / Atlas Huruf", "${d.activeTileCount} tile • ${d.glyphAtlasKb} KB")
                DiagMetricRow("Perkiraan VRAM Lapisan", "~${d.vramEstimateMb} MB")
                OutlinedButton(
                    onClick = onPollActiveTabMetrics,
                    modifier = Modifier.fillMaxWidth().testTag("poll_render_metrics_btn")
                ) {
                    Text("Ukur Ulang Metrik Tab Aktif")
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun DiagMetricRow(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
    }
}
