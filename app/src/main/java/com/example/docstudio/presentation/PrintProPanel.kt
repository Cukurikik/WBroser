package com.example.docstudio.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.docstudio.domain.DocStudioEngine
import com.example.docstudio.domain.DocStudioUiState
import com.example.docstudio.domain.PrintDpiPreset
import com.example.docstudio.domain.PrintDuplexMode
import com.example.docstudio.domain.PrintProPaperSize

@Composable
fun PrintProPanel(
    docState: DocStudioUiState,
    activeTitle: String,
    activeUrl: String,
    viewModel: DocStudioViewModel,
    onDispatchPrintJob: () -> Unit,
    onSaveCleanArticlePdf: () -> Unit,
    onSaveFullSingleLongPdf: () -> Unit
) {
    val ps = docState.printSettings
    val previewRatio = if (ps.landscape) {
        ps.paperSize.heightMm.toFloat() / ps.paperSize.widthMm.toFloat()
    } else {
        ps.paperSize.widthMm.toFloat() / ps.paperSize.heightMm.toFloat()
    }
    val parsedPages = DocStudioEngine.parsePageRangeExpr(ps.pageRangeExpr, maxOf(4, docState.pdfPageCount))

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 590.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Real-Time Reflow Print Preview Paper Box with Visual Margin Lines
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Pratinjau Cetak Reflow (${ps.paperSize.label} • ${if (ps.landscape) "Lanskap" else "Potret"} • ${ps.pagesPerSheetNup}-up)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .width(if (ps.landscape) 230.dp else 175.dp)
                        .aspectRatio(previewRatio)
                        .background(if (ps.grayscale) Color(0xFFF3F3F3) else Color.White, RoundedCornerShape(4.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(4.dp))
                        .padding(
                            top = (ps.marginTopDp / 2).coerceIn(4, 24).dp,
                            bottom = (ps.marginBottomDp / 2).coerceIn(4, 24).dp,
                            start = (ps.marginLeftDp / 2).coerceIn(4, 24).dp,
                            end = (ps.marginRightDp / 2).coerceIn(4, 24).dp
                        )
                ) {
                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .matchParentSize()
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                            .padding(6.dp)
                    ) {
                        if (ps.showBrowserHeaderFooter) {
                            Text(
                                activeTitle.take(28),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (ps.grayscale) Color.DarkGray else Color(0xFF1565C0),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            "Skala ${ps.scalePercent}% • ${parsedPages.size} hal dipilih (${ps.dpiPreset.label})",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.Black
                        )
                        if (ps.showBrowserHeaderFooter) {
                            Text(
                                activeUrl.take(30),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.Gray,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (docState.printSpoolerStatus != null) {
                    Text(
                        docState.printSpoolerStatus,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Paper Size Presets
        Text("Ukuran Kertas & Orientasi", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            PrintProPaperSize.entries.forEach { size ->
                FilterChip(
                    selected = ps.paperSize == size,
                    onClick = { viewModel.updatePrintSettings { it.copy(paperSize = size) } },
                    label = { Text(size.label) }
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !ps.landscape,
                onClick = { viewModel.updatePrintSettings { it.copy(landscape = false) } },
                label = { Text("Potret") }
            )
            FilterChip(
                selected = ps.landscape,
                onClick = { viewModel.updatePrintSettings { it.copy(landscape = true) } },
                label = { Text("Lanskap") }
            )
            FilterChip(
                selected = ps.grayscale,
                onClick = { viewModel.updatePrintSettings { it.copy(grayscale = !it.grayscale) } },
                label = { Text("Hitam Putih (Grayscale)") }
            )
        }

        // Flexible Page Range & N-Up Pages Per Sheet
        OutlinedTextField(
            value = ps.pageRangeExpr,
            onValueChange = { v -> viewModel.updatePrintSettings { it.copy(pageRangeExpr = v) } },
            label = { Text("Rentang Halaman (misal: semua, 1-5, 8, ganjil, genap)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Text("Halaman per Lembar (N-up) & Kualitas DPI", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            listOf(1, 2, 4, 6, 9, 16).forEach { n ->
                FilterChip(
                    selected = ps.pagesPerSheetNup == n,
                    onClick = { viewModel.updatePrintSettings { it.copy(pagesPerSheetNup = n) } },
                    label = { Text("${n} per lembar") }
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            PrintDpiPreset.entries.forEach { d ->
                FilterChip(
                    selected = ps.dpiPreset == d,
                    onClick = { viewModel.updatePrintSettings { it.copy(dpiPreset = d) } },
                    label = { Text(d.label) }
                )
            }
        }

        // Duplex & Scale Slider & Draggable Margins
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            PrintDuplexMode.entries.forEach { d ->
                FilterChip(
                    selected = ps.duplexMode == d,
                    onClick = { viewModel.updatePrintSettings { it.copy(duplexMode = d) } },
                    label = { Text(d.label) }
                )
            }
        }
        Text("Skala Cetak Manual: ${ps.scalePercent}%", style = MaterialTheme.typography.labelMedium)
        Slider(
            value = ps.scalePercent.toFloat(),
            onValueChange = { v -> viewModel.updatePrintSettings { it.copy(scalePercent = v.toInt()) } },
            valueRange = 10f..200f
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Margin Atas/Bawah (${ps.marginTopDp} dp)", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = ps.marginTopDp.toFloat(),
                    onValueChange = { v -> viewModel.updatePrintSettings { it.copy(marginTopDp = v.toInt(), marginBottomDp = v.toInt()) } },
                    valueRange = 4f..48f
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Margin Kiri/Kanan (${ps.marginLeftDp} dp)", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = ps.marginLeftDp.toFloat(),
                    onValueChange = { v -> viewModel.updatePrintSettings { it.copy(marginLeftDp = v.toInt(), marginRightDp = v.toInt()) } },
                    valueRange = 4f..48f
                )
            }
        }

        // Collate, Header/Footer, Selection Only
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("Urutkan Salinan Rangkap (Collate)", modifier = Modifier.weight(1f))
            Switch(checked = ps.collate, onCheckedChange = { c -> viewModel.updatePrintSettings { it.copy(collate = c) } })
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("Tampilkan Header & Footer Browser", modifier = Modifier.weight(1f))
            Switch(checked = ps.showBrowserHeaderFooter, onCheckedChange = { c -> viewModel.updatePrintSettings { it.copy(showBrowserHeaderFooter = c) } })
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("Cetak Bagian Teks Terpilih Saja", modifier = Modifier.weight(1f))
            Switch(checked = ps.selectionOnly, onCheckedChange = { c -> viewModel.updatePrintSettings { it.copy(selectionOnly = c) } })
        }

        // Action Buttons: Dispatch Print Spooler, Clean Article PDF, Single Long PDF
        Button(
            onClick = onDispatchPrintJob,
            modifier = Modifier.fillMaxWidth().testTag("print_pro_dispatch_btn")
        ) {
            Icon(Icons.Filled.Print, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Cetak ke Printer / Simpan PDF Sistem")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = onSaveCleanArticlePdf,
                modifier = Modifier.weight(1f).testTag("print_clean_article_btn")
            ) {
                Icon(Icons.Filled.Article, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("PDF Artikel Bersih")
            }
            OutlinedButton(
                onClick = onSaveFullSingleLongPdf,
                modifier = Modifier.weight(1f).testTag("print_single_long_btn")
            ) {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Satu PDF Panjang")
            }
        }
    }
}
