package com.example.experimental.presentation

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.TabItem
import com.example.experimental.domain.ExperimentalEngine
import com.example.experimental.domain.ExperimentalState

@Composable
fun ExperimentalLabsPanel(
    expState: ExperimentalState,
    activeTab: TabItem?,
    viewModel: ExperimentalViewModel,
    onOpenUrl: (String) -> Unit,
    onRunPageJs: (String) -> Unit,
    onCaptureTimeTravelSnapshot: () -> Unit,
    onCheckDiffMonitor: () -> Unit,
    onPickWarcFile: () -> Unit,
    onPickSqliteFile: (String) -> Unit,
    onPromptBiometricToggle: () -> Unit,
    onOpenWaybackArchive: () -> Unit,
    onCopyText: (String) -> Unit
) {
    var slmPrompt by remember { mutableStateOf("") }
    var termCmd by remember { mutableStateOf("") }
    var sqlQuery by remember { mutableStateOf("") }
    var htmlInput by remember(expState.sandboxHtml) { mutableStateOf(expState.sandboxHtml) }
    var cssInput by remember(expState.sandboxCss) { mutableStateOf(expState.sandboxCss) }
    var qrInput by remember(expState.qrStudioText) { mutableStateOf(expState.qrStudioText) }
    val qrBitmap = remember(qrInput, expState.qrStudioFgHex, expState.qrStudioBgHex) {
        ExperimentalEngine.buildStyledQrBitmap(
            content = qrInput,
            sizePx = 320,
            fgColor = expState.qrStudioFgHex.toInt(),
            bgColor = expState.qrStudioBgHex.toInt()
        )
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 540.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // 1. Spatial 3D Tab Gallery, Infinite Canvas, Weather Rain, Biometric Tab Lock & Zero-UI (943, 951, 952, 962, 973)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Ruang Spasial, Biometrik & Efek Eksperimental", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    Button(onClick = { viewModel.toggleSpatial3dGallery(true) }) {
                        Icon(Icons.Filled.ViewInAr, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Galeri Tab 3D")
                    }
                    OutlinedButton(onClick = { viewModel.toggleFloatingCanvas(true) }) {
                        Text("Kanvas Spasial Bebas")
                    }
                    OutlinedButton(onClick = onPromptBiometricToggle) {
                        Icon(Icons.Filled.Fingerprint, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(if (activeTab?.id in expState.biometricLockedTabIds) "Buka Kunci Tab" else "Kunci Tab Biometrik")
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Adaptasi True Tone Sensor Cahaya (${if (expState.ambientLightLux >= 0f) "${expState.ambientLightLux.toInt()} lux" else "Siap"})", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Switch(checked = expState.ambientTrueToneEnabled, onCheckedChange = { viewModel.toggleAmbientTrueTone(it) })
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Efek Hujan Ambient di Tab Baru", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Switch(checked = expState.ambientWeatherRainOnNewTab, onCheckedChange = { viewModel.toggleFlagState(rainBg = it) })
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Mode Baca Tanpa UI (Zero-UI Gestur)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Switch(checked = expState.zeroUiGestureMode, onCheckedChange = { viewModel.toggleFlagState(zeroUi = it) })
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("WebMCP Agentic API & WebGPU Ray-Tracing", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Switch(checked = expState.webMcpEnabled, onCheckedChange = { viewModel.toggleFlagState(webMcp = it, rayTracing = it) })
                }
                activeTab?.let { t ->
                    val cat = ExperimentalEngine.classifyPageSentimentOrCategory(t.url, t.displayTitle)
                    Text("Klasifikasi Tautan Cerdas: $cat • Tersimpan posisi gulir: ${((expState.savedScrollPositions[t.url] ?: 0f) * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        // 2. Local SLM Inference + P2P Mesh Hosting + Time-Travel + Diff Monitor + Wayback (942, 945, 946, 953, 955)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Web Hosting Mesh, Time-Travel & Pemantau Perubahan", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    Button(onClick = { viewModel.toggleP2pMeshWebHosting() }) {
                        Text(if (expState.p2pMeshRunning) "Matikan Hosting Mesh" else "Mulai P2P Web Hosting")
                    }
                    OutlinedButton(onClick = onCaptureTimeTravelSnapshot) { Text("Ambil Snapshot") }
                    OutlinedButton(onClick = onCheckDiffMonitor) { Text("Pantau Perubahan (Diff)") }
                    OutlinedButton(onClick = onOpenWaybackArchive) { Text("Wayback Arsip") }
                }
                if (expState.p2pMeshRunning) {
                    Text("Situs Sandbox aktif di jaringan Wi-Fi: ${expState.p2pMeshAddress}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
                if (expState.tabSnapshots.isNotEmpty()) {
                    expState.tabSnapshots.take(3).forEach { snap ->
                        Text("Snapshot: ${snap.title} — ${snap.excerpt.take(70)}...", style = MaterialTheme.typography.labelSmall)
                    }
                }
                OutlinedTextField(
                    value = slmPrompt,
                    onValueChange = { slmPrompt = it },
                    label = { Text("Uji Model Bahasa Lokal / SLM di Browser") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Button(onClick = { viewModel.runLocalSlmPrompt(slmPrompt) }) { Text("Jalankan Inferensi SLM") }
                if (expState.localSlmReply.isNotBlank()) {
                    Text(expState.localSlmReply, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // 3. Hardware-Accelerated Terminal, Interactive Web Sandbox & Local Hosting (956, 958)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Terminal, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Terminal Perintah Terintegrasi & Sandbox Web", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
                        expState.terminalLines.takeLast(8).forEach { line ->
                            Text(line, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = termCmd,
                        onValueChange = { termCmd = it },
                        label = { Text("Perintah (help / sys / status / js ...)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    Button(onClick = {
                        viewModel.runTerminalCommand(termCmd, onOpenUrl, onRunPageJs)
                        termCmd = ""
                    }) { Text("Kirim") }
                }
                OutlinedTextField(
                    value = htmlInput,
                    onValueChange = { htmlInput = it },
                    label = { Text("Sandbox HTML/JS") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 4
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        viewModel.updateSandboxCode(htmlInput, cssInput)
                        val dataUrl = "data:text/html;charset=utf-8," + android.net.Uri.encode("<html><style>$cssInput</style><body>$htmlInput</body></html>")
                        onOpenUrl(dataUrl)
                    }) {
                        Icon(Icons.Filled.Code, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Jalankan di Tab")
                    }
                    OutlinedButton(onClick = { viewModel.updateSandboxCode(htmlInput, cssInput) }) {
                        Text("Simpan ke Mesh Host")
                    }
                }
            }
        }

        // 4. SQLite Viewer, .warc Archive Viewer, NFC / USB Serial / HID Hardware, QR Studio (954, 957, 959-961, 968)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Inspektur Basis Data SQLite, Arsip .WARC & Studio QR", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = sqlQuery,
                    onValueChange = { sqlQuery = it },
                    label = { Text("Kueri SQL Opsional (mis. SELECT * FROM ...)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onPickSqliteFile(sqlQuery) }) {
                        Icon(Icons.Filled.Storage, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Buka .sqlite / .db")
                    }
                    OutlinedButton(onClick = onPickWarcFile) { Text("Buka Arsip .warc") }
                }
                if (expState.sqliteSummary.isNotBlank()) {
                    Text(expState.sqliteSummary, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                }
                if (expState.warcRecords.isNotEmpty()) {
                    expState.warcRecords.take(3).forEach { w ->
                        Text("${w.warcType}: ${w.targetUri} (${w.contentLength} B)", style = MaterialTheme.typography.labelSmall)
                    }
                }

                Text(
                    "Hardware Web APIs: NFC=${if (expState.nfcSupported) (if (expState.nfcEnabled) "Aktif" else "Siap") else "Tidak Ada"} • Perangkat USB/Serial/HID=${expState.usbHardwareList.size}",
                    style = MaterialTheme.typography.labelSmall
                )
                if (expState.usbHardwareList.isNotEmpty()) {
                    Text(expState.usbHardwareList.joinToString(", "), style = MaterialTheme.typography.labelSmall)
                }

                OutlinedTextField(
                    value = qrInput,
                    onValueChange = { qrInput = it },
                    label = { Text("Teks/URL untuk Studio Kode QR") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    listOf(
                        AndroidColor.BLACK.toLong() to "Hitam",
                        0xFF1D4ED8L to "Biru",
                        0xFF047857L to "Hijau",
                        0xFF9333EAL to "Ungu"
                    ).forEach { (fg, lbl) ->
                        FilterChip(
                            selected = expState.qrStudioFgHex == fg,
                            onClick = { viewModel.updateQrStudio(qrInput, fg, expState.qrStudioBgHex) },
                            label = { Text(lbl) }
                        )
                    }
                }
                qrBitmap?.let { bmp ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Image(bitmap = bmp.asImageBitmap(), contentDescription = "Pratinjau Studio QR", modifier = Modifier.size(110.dp))
                        OutlinedButton(onClick = { onCopyText(qrInput) }) {
                            Icon(Icons.Filled.QrCode2, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Salin Konten QR")
                        }
                    }
                }
            }
        }
    }
}
