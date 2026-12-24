package com.example.downloadpro.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.downloadpro.domain.DownloadProEngine
import com.example.downloadpro.domain.DownloadProUiState
import com.example.ui.theme.MonoFontFamily

@Composable
fun DownloadBatchToolsPanel(
    state: DownloadProUiState,
    onEnqueueBatch: (List<String>) -> Unit,
    onImportBatchFile: () -> Unit,
    onExtractLinksFromActiveTab: (String) -> Unit,
    onExportFile: (filename: String, content: String) -> Unit,
    onGetHistoryCsv: () -> String,
    onGetHistoryHtml: () -> String,
    onGetHistoryJson: () -> String,
    onGetFailedUrls: () -> String,
    onSendToAria2: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var sequencePattern by remember { mutableStateOf("https://contoh.id/foto_[001-010].jpg") }
    var batchRawText by remember { mutableStateOf("") }
    var metalinkXml by remember { mutableStateOf("") }
    var regexFilter by remember { mutableStateOf("\\.(pdf|zip|mp4|png|jpg)$") }
    var aria2Url by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // URL Pattern Sequence Generator
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Generator Urutan URL", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = sequencePattern,
                        onValueChange = { sequencePattern = it },
                        label = { Text("Pola [001-050]") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                        modifier = Modifier.fillMaxWidth().testTag("sequence_pattern_input")
                    )
                    Button(
                        onClick = { onEnqueueBatch(DownloadProEngine.expandUrlSequence(sequencePattern)) },
                        modifier = Modifier.fillMaxWidth().testTag("generate_sequence_button")
                    ) { Text("Buat & Antrekan Urutan") }
                }
            }
        }

        // Batch URL Import & TXT/CSV
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Impor Batch URL (TXT / CSV)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = batchRawText,
                        onValueChange = { batchRawText = it },
                        label = { Text("Tempel daftar URL") },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                onEnqueueBatch(DownloadProEngine.parseBatchUrls(batchRawText))
                                batchRawText = ""
                            },
                            enabled = batchRawText.isNotBlank(),
                            modifier = Modifier.weight(1f)
                        ) { Text("Antrekan") }
                        OutlinedButton(onClick = onImportBatchFile, modifier = Modifier.weight(1f)) {
                            Text("Pilih Berkas")
                        }
                    }
                }
            }
        }

        // Regex Link Extractor from Active Page
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ekstraktor Tautan Halaman (Regex)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = regexFilter,
                        onValueChange = { regexFilter = it },
                        label = { Text("Pola ekstensi regex") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onExtractLinksFromActiveTab(regexFilter) },
                        modifier = Modifier.fillMaxWidth().testTag("extract_links_button")
                    ) { Text("Pindai Tab Aktif") }
                    if (state.extractedLinks.isNotEmpty()) {
                        Text("${state.extractedLinks.size} tautan ditemukan.", style = MaterialTheme.typography.bodySmall)
                        OutlinedButton(
                            onClick = { onEnqueueBatch(state.extractedLinks) },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Unduh Semua Tautan Ditemukan") }
                    }
                }
            }
        }

        // Metalink Mirror Parser & aria2 JSON-RPC
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Metalink Mirror & aria2 JSON-RPC", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = metalinkXml,
                        onValueChange = { metalinkXml = it },
                        label = { Text("Tempel XML Metalink (.metalink/.meta4)") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = {
                            val mirrors = DownloadProEngine.parseMetalinkMirrors(metalinkXml)
                            onEnqueueBatch(mirrors)
                        },
                        enabled = metalinkXml.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Urai & Unduh Mirror Metalink") }
                    OutlinedTextField(
                        value = aria2Url,
                        onValueChange = { aria2Url = it },
                        label = { Text("URL untuk dikirim ke aria2 RPC") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onSendToAria2(aria2Url, DownloadProEngine.guessFilenameFromUrl(aria2Url))
                            aria2Url = ""
                        },
                        enabled = aria2Url.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Kirim ke aria2 Daemon") }
                }
            }
        }

        // History & Failed Exports
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ekspor Riwayat & URL Gagal", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { onExportFile("riwayat_unduhan.csv", onGetHistoryCsv()) }, modifier = Modifier.weight(1f)) {
                            Text("CSV", maxLines = 1)
                        }
                        OutlinedButton(onClick = { onExportFile("riwayat_unduhan.html", onGetHistoryHtml()) }, modifier = Modifier.weight(1f)) {
                            Text("HTML", maxLines = 1)
                        }
                        OutlinedButton(onClick = { onExportFile("riwayat_unduhan.json", onGetHistoryJson()) }, modifier = Modifier.weight(1f)) {
                            Text("JSON", maxLines = 1)
                        }
                    }
                    Button(
                        onClick = { onExportFile("url_unduhan_gagal.txt", onGetFailedUrls()) },
                        modifier = Modifier.fillMaxWidth().testTag("export_failed_urls_button")
                    ) { Text("Ekspor Daftar URL Gagal (TXT)") }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
