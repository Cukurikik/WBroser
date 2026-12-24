package com.example.filesys.presentation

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
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.filesys.domain.FileSystemEngine
import com.example.filesys.domain.FileSystemUiState

@Composable
fun ArchiveCryptoPanel(
    state: FileSystemUiState,
    viewModel: FileSystemViewModel,
    onPickArchiveToInspect: () -> Unit,
    onPickArchiveToExtract: (password: String) -> Unit,
    onPickFileForHash: () -> Unit,
    onPickPhotoForExif: (stripCopy: Boolean) -> Unit,
    onCopyText: (String) -> Unit
) {
    var archivePassword by remember { mutableStateOf("") }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // 1. Archive Browser & Extractor (ZIP, Password ZIP, TAR.GZ, BZIP2, ISO)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Penjelajah Arsip & ISO (ZIP, TAR.GZ, BZIP2, ISO)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = archivePassword,
                    onValueChange = { archivePassword = it },
                    label = { Text("Kata sandi arsip terenkripsi (opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("archive_password_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onPickArchiveToInspect,
                        modifier = Modifier.weight(1f).testTag("inspect_archive_btn")
                    ) {
                        Icon(Icons.Filled.FolderZip, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Tinjau Isi")
                    }
                    OutlinedButton(
                        onClick = { onPickArchiveToExtract(archivePassword) },
                        modifier = Modifier.weight(1f).testTag("extract_archive_btn")
                    ) {
                        Icon(Icons.Filled.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Ekstrak ZIP")
                    }
                }
                state.archiveResult?.let { ar ->
                    Text("${ar.formatLabel}: ${ar.sourceName} • ${ar.note}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    ar.entries.take(25).forEach { ent ->
                        Text(
                            "${if (ent.isDirectory) "📁" else "📄"} ${ent.path} (${FileSystemEngine.formatBytes(ent.sizeBytes)})",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        // 2. Hash Generator & Verifier
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Generator & Verifikator Hash File", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Button(onClick = onPickFileForHash, modifier = Modifier.fillMaxWidth().testTag("hash_pick_file_btn")) {
                    Icon(Icons.Filled.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pilih File & Hitung Checksum")
                }
                OutlinedTextField(
                    value = state.hashCompareTarget,
                    onValueChange = { viewModel.compareHashWith(it) },
                    label = { Text("Tempel nilai hash pembanding (MD5/SHA-1/SHA-256)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("hash_compare_input")
                )
                state.hashCompareMatch?.let { matched ->
                    Text(
                        if (matched) "COCOK: Checksum file valid dan identik." else "TIDAK COCOK: Hash pembanding berbeda!",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (matched) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                }
                state.hashReport?.let { rep ->
                    Text("${rep.fileName} (${FileSystemEngine.formatBytes(rep.sizeBytes)})", style = MaterialTheme.typography.labelMedium)
                    HashRow("MD5", rep.md5, onCopyText)
                    HashRow("SHA-1", rep.sha1, onCopyText)
                    HashRow("SHA-256", rep.sha256, onCopyText)
                    HashRow("SHA-512", rep.sha512.take(48) + "...", onCopyText = { onCopyText(rep.sha512) })
                    HashRow("CRC32", rep.crc32, onCopyText)
                }
            }
        }

        // 3. Base64 Encoder/Decoder
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Encoder / Decoder Base64 Lokal", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = state.base64TextInput,
                    onValueChange = { viewModel.encodeBase64Input(it) },
                    label = { Text("Teks atau String Base64") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("base64_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { viewModel.encodeBase64Input(state.base64TextInput) }, modifier = Modifier.weight(1f)) {
                        Text("Encode")
                    }
                    OutlinedButton(onClick = { viewModel.decodeBase64Input(state.base64TextInput) }, modifier = Modifier.weight(1f)) {
                        Text("Decode")
                    }
                }
                if (state.base64Output.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            state.base64Output.take(180),
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onCopyText(state.base64Output) }) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Salin hasil Base64")
                        }
                    }
                }
            }
        }

        // 4. EXIF Metadata Viewer & Stripper
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Inspektor Metadata EXIF & Pembersih GPS Foto", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { onPickPhotoForExif(false) }, modifier = Modifier.weight(1f).testTag("exif_read_btn")) {
                        Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Baca EXIF")
                    }
                    Button(onClick = { onPickPhotoForExif(true) }, modifier = Modifier.weight(1f).testTag("exif_strip_btn")) {
                        Icon(Icons.Filled.PrivacyTip, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Hapus GPS/EXIF")
                    }
                }
                state.exifReport?.let { ex ->
                    Text(
                        "Berkas: ${ex.fileName} (${ex.width}×${ex.height})\n" +
                            "Kamera: ${(ex.cameraMake + " " + ex.cameraModel).trim().ifBlank { "-" }}\n" +
                            "ISO/Shutter: ${ex.iso.ifBlank { "-" }} / ${ex.shutterSpeed.ifBlank { "-" }}\n" +
                            "Lokasi GPS: ${ex.gpsLatLon.ifBlank { "Aman (Tidak ada GPS)" }}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        // 5. Disk Breakdown, Duplicate Finder, Directory Tree & Cleaner
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Analisis Penyimpanan, Duplikat & Pembersih", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = { viewModel.scanDuplicatesAndStorage() }, modifier = Modifier.weight(1f).testTag("scan_storage_btn")) {
                        Icon(Icons.Filled.Storage, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pindai Disk & Duplikat")
                    }
                    OutlinedButton(onClick = { viewModel.cleanEmptyAndOrphans() }, modifier = Modifier.weight(1f).testTag("clean_orphans_btn")) {
                        Icon(Icons.Filled.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Bersihkan Sisa")
                    }
                }
                state.storageBreakdown.forEach { item ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(item.category, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Text(
                            FileSystemEngine.formatBytes(item.bytes),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (item.isLargeWarning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (state.duplicateGroups.isNotEmpty()) {
                    Text("Duplikat Identik (SHA-256):", style = MaterialTheme.typography.labelLarge)
                    state.duplicateGroups.take(10).forEach { grp ->
                        Text(
                            "${FileSystemEngine.formatBytes(grp.sizeBytes)} • ${grp.paths.size} salinan (${grp.sha256.take(12)}...)",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                if (state.treeAsciiPreview.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Struktur Pohon Direktori ASCII:", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onCopyText(state.treeAsciiPreview) }) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Salin bagan pohon ASCII")
                        }
                    }
                    Text(
                        state.treeAsciiPreview.lines().take(18).joinToString("\n"),
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun HashRow(label: String, value: String, onCopyText: (String) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text("$label: $value", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        IconButton(onClick = { onCopyText(value) }) {
            Icon(Icons.Filled.ContentCopy, contentDescription = "Salin $label", modifier = Modifier.size(16.dp))
        }
    }
}
