package com.example.extensions.presentation

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.extensions.domain.ExtensionsEngine
import com.example.extensions.domain.NativePluginTool
import com.example.extensions.domain.PodcastEpisode
import com.example.privacy.domain.PasswordEntry
import com.example.ui.theme.WbDanger
import com.example.ui.theme.WbSuccess
import com.example.ui.theme.WbWarning
import com.example.util.SmartOmniboxEngine
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.zip.ZipInputStream

@Composable
fun NativePluginWidgetDialog(
    tool: NativePluginTool,
    state: ExtensionsUiState,
    activeTabBitmap: Bitmap?,
    vaultPasswords: List<PasswordEntry>,
    pickedQrBitmap: Bitmap?,
    pickedZipUri: Uri?,
    onPickQrImage: () -> Unit,
    onPickZipArchive: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onCopyText: (String) -> Unit,
    onRunSpeedTest: () -> Unit,
    onLookupDictionary: (String) -> Unit,
    onTogglePodcast: (PodcastEpisode) -> Unit,
    onAddPodcast: (String, String, String) -> Unit,
    onTogglePomodoro: () -> Unit,
    onResetPomodoro: (Int) -> Unit,
    onRefreshWeather: (String, Double, Double) -> Unit,
    onCreateWeb3Wallet: (String) -> Unit,
    onUpdateWeb3: (Boolean, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    when (tool) {
        NativePluginTool.COLOR_PICKER -> {
            var sampled by remember { mutableStateOf(ExtensionsEngine.sampleColorFromBitmap(activeTabBitmap, 0.5f, 0.5f)) }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Pemilih Warna Eyedropper") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Ketuk area cuplikan tab aktif di bawah untuk mengambil warna:", style = MaterialTheme.typography.bodySmall)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp))
                                .pointerInput(activeTabBitmap) {
                                    detectTapGestures { pos ->
                                        sampled = ExtensionsEngine.sampleColorFromBitmap(
                                            activeTabBitmap,
                                            pos.x / size.width.toFloat(),
                                            pos.y / size.height.toFloat()
                                        )
                                    }
                                }
                        ) {
                            if (activeTabBitmap != null) {
                                Image(bitmap = activeTabBitmap.asImageBitmap(), contentDescription = "Cuplikan Tab", modifier = Modifier.fillMaxSize())
                            } else {
                                Text("Buka halaman web terlebih dahulu untuk cuplikan penuh", modifier = Modifier.align(Alignment.Center).padding(12.dp), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Text("${sampled.first} • ${sampled.second} • ${sampled.third}", style = MaterialTheme.typography.labelMedium, fontFamily = FontFamily.Monospace)
                    }
                },
                confirmButton = { Button(onClick = { onCopyText(sampled.first) }) { Text("Salin HEX") } },
                dismissButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
            )
        }

        NativePluginTool.UNIT_CALC_SCRATCHPAD -> {
            var expr by remember { mutableStateOf("100 USD to IDR") }
            var scratch by remember { mutableStateOf("") }
            val result = remember(expr) {
                SmartOmniboxEngine.evaluateMath(expr) ?: SmartOmniboxEngine.evaluateUnitConversion(expr) ?: "Masukkan ekspresi (mis. 25*4+10 atau 5 km to mile)"
            }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Kalkulator, Konverter & Scratchpad") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = expr, onValueChange = { expr = it }, label = { Text("Hitung / Konversi Satuan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Text("Hasil: $result", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        OutlinedTextField(value = scratch, onValueChange = { scratch = it }, label = { Text("Catatan Cepat (Scratchpad)") }, minLines = 3, maxLines = 5, modifier = Modifier.fillMaxWidth())
                    }
                },
                confirmButton = { Button(onClick = { onCopyText(result) }) { Text("Salin Hasil") } },
                dismissButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
            )
        }

        NativePluginTool.DICTIONARY_THESAURUS -> {
            var word by remember { mutableStateOf("resilient") }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Kamus & Tesaurus") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = word, onValueChange = { word = it }, label = { Text("Kata") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Button(onClick = { onLookupDictionary(word) }) { Text("Cari Definisi & Sinonim") }
                        if (state.dictionaryResult.isNotBlank()) {
                            Text(state.dictionaryResult, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                },
                confirmButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
            )
        }

        NativePluginTool.SCREENSHOT_ANNOTATION, NativePluginTool.SCREEN_RECORDER -> {
            val strokes = remember { mutableStateListOf<List<Offset>>() }
            val activeStroke = remember { mutableStateListOf<Offset>() }
            var savedNotice by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text(if (tool == NativePluginTool.SCREENSHOT_ANNOTATION) "Tangkapan Layar & Anotasi" else "Perekam Bingkai Tab") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp))
                                .pointerInput(Unit) {
                                    detectDragGestures(
                                        onDragStart = { activeStroke.clear(); activeStroke.add(it) },
                                        onDrag = { change, _ -> activeStroke.add(change.position) },
                                        onDragEnd = { strokes.add(activeStroke.toList()); activeStroke.clear() }
                                    )
                                }
                        ) {
                            activeTabBitmap?.let { Image(bitmap = it.asImageBitmap(), contentDescription = "Screenshot Tab", modifier = Modifier.fillMaxSize()) }
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                (strokes + listOf(activeStroke)).forEach { pts ->
                                    if (pts.size > 1) {
                                        val p = Path().apply {
                                            moveTo(pts.first().x, pts.first().y)
                                            pts.drop(1).forEach { lineTo(it.x, it.y) }
                                        }
                                        drawPath(p, Color(0xFF22D3EE), style = Stroke(width = 6f))
                                    }
                                }
                            }
                        }
                        if (savedNotice.isNotBlank()) Text(savedNotice, style = MaterialTheme.typography.labelSmall, color = WbSuccess)
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        val bmp = activeTabBitmap
                        if (bmp != null) {
                            val dir = File(context.getExternalFilesDir(android.os.Environment.DIRECTORY_PICTURES), "WBroser")
                            dir.mkdirs()
                            val f = File(dir, "wbroser_${System.currentTimeMillis()}.png")
                            FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
                            savedNotice = "Tersimpan di ${f.name}"
                        } else {
                            savedNotice = "Buka halaman web terlebih dahulu untuk menangkap gambar tab."
                        }
                    }) { Text("Simpan PNG") }
                },
                dismissButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
            )
        }

        NativePluginTool.SPEED_TEST -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Tes Kecepatan Jaringan") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (state.isRunningSpeedTest) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp))
                                Text("Mengukur latensi & unduhan...", style = MaterialTheme.typography.bodySmall)
                            }
                        } else {
                            state.speedTest?.let { r ->
                                Text("Ping / Latensi: ${r.pingMs} ms", style = MaterialTheme.typography.titleSmall)
                                Text("Kecepatan Unduh: ${r.downloadMbps} Mbps", style = MaterialTheme.typography.bodyMedium, color = WbSuccess)
                                Text("Estimasi Unggah: ${r.uploadMbpsEstimate} Mbps", style = MaterialTheme.typography.bodySmall)
                            } ?: Text("Tekan Mulai untuk mengukur kecepatan koneksi jaringan saat ini.", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                },
                confirmButton = { Button(onClick = onRunSpeedTest) { Text("Mulai Tes") } },
                dismissButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
            )
        }

        NativePluginTool.QR_SCANNER -> {
            val decoded = remember(pickedQrBitmap) { pickedQrBitmap?.let { ExtensionsEngine.decodeQrFromBitmap(it) } }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Pemindai Kode QR") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onPickQrImage) { Text("Pilih Gambar Kode QR") }
                        if (decoded != null) {
                            Text("Hasil QR: $decoded", style = MaterialTheme.typography.bodyMedium, color = WbSuccess)
                            if (decoded.startsWith("http")) {
                                Button(onClick = { onOpenUrl(decoded); onDismiss() }) { Text("Buka Tautan QR") }
                            }
                        } else if (pickedQrBitmap != null) {
                            Text("Kode QR tidak terdeteksi pada gambar tersebut.", style = MaterialTheme.typography.bodySmall, color = WbWarning)
                        }
                    }
                },
                confirmButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
            )
        }

        NativePluginTool.PASSWORD_HEALTH -> {
            val scored = remember(vaultPasswords) {
                val freq = vaultPasswords.groupingBy { it.passwordPlain }.eachCount()
                vaultPasswords.map { p ->
                    var score = (p.passwordPlain.length * 6).coerceAtMost(48)
                    if (p.passwordPlain.any { it.isUpperCase() }) score += 13
                    if (p.passwordPlain.any { it.isLowerCase() }) score += 13
                    if (p.passwordPlain.any { it.isDigit() }) score += 13
                    if (p.passwordPlain.any { !it.isLetterOrDigit() }) score += 13
                    if ((freq[p.passwordPlain] ?: 0) > 1 || p.isReused) score = (score - 25).coerceAtLeast(10)
                    if (p.isWeak) score = score.coerceAtMost(45)
                    if (p.breachWarning != null) score = score.coerceAtMost(25)
                    p to score.coerceIn(0, 100)
                }
            }
            val reused = scored.count { (p, _) -> p.isReused || vaultPasswords.count { it.passwordPlain == p.passwordPlain } > 1 }
            val weak = scored.count { (_, s) -> s < 60 }
            val avg = if (scored.isEmpty()) 100 else scored.map { it.second }.average().toInt()
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Audit Kesehatan Sandi Vault") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Skor Rata-rata: $avg/100 • Total Sandi: ${vaultPasswords.size}", style = MaterialTheme.typography.titleSmall)
                        Text("Sandi Lemah (<60): $weak", color = if (weak > 0) WbDanger else WbSuccess, style = MaterialTheme.typography.bodySmall)
                        Text("Sandi Dipakai Ulang (Duplikat): $reused", color = if (reused > 0) WbWarning else WbSuccess, style = MaterialTheme.typography.bodySmall)
                        if (vaultPasswords.isEmpty()) Text("Belum ada sandi di Vault Privasi.", style = MaterialTheme.typography.bodySmall)
                        scored.take(6).forEach { (p, s) ->
                            Text("• ${p.site} (${p.username}): Skor $s/100", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                },
                confirmButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
            )
        }

        NativePluginTool.ARCHIVE_EXTRACTOR -> {
            var extractStatus by remember { mutableStateOf("") }
            LaunchedEffect(pickedZipUri) {
                if (pickedZipUri != null) {
                    runCatching {
                        val outDir = File(context.getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS), "Extracted_${System.currentTimeMillis()}")
                        outDir.mkdirs()
                        var count = 0
                        context.contentResolver.openInputStream(pickedZipUri)?.use { inp ->
                            ZipInputStream(inp).use { zis ->
                                var entry = zis.nextEntry
                                while (entry != null && count < 40) {
                                    if (!entry.isDirectory) {
                                        val cleanName = File(entry.name).name
                                        File(outDir, cleanName).writeBytes(zis.readBytes())
                                        count++
                                    }
                                    entry = zis.nextEntry
                                }
                            }
                        }
                        extractStatus = "$count file diekstrak ke ${outDir.name}"
                    }.onFailure { extractStatus = "Gagal mengekstrak arsip .zip" }
                }
            }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Ekstraktor Arsip (.zip)") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onPickZipArchive) { Text("Pilih & Ekstrak File .zip") }
                        if (extractStatus.isNotBlank()) Text(extractStatus, style = MaterialTheme.typography.bodySmall, color = WbSuccess)
                    }
                },
                confirmButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
            )
        }

        NativePluginTool.PODCAST_PLAYER -> {
            var title by remember { mutableStateOf("") }
            var audioUrl by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Pemutar Podcast Latar") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                        state.podcasts.forEach { ep ->
                            val playing = state.playingPodcastId == ep.id
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ep.title, style = MaterialTheme.typography.labelLarge)
                                    Text(ep.showName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Button(onClick = { onTogglePodcast(ep) }) { Text(if (playing) "Stop" else "Putar") }
                            }
                        }
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Judul Episode") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = audioUrl, onValueChange = { audioUrl = it }, label = { Text("URL Audio MP3") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedButton(onClick = { onAddPodcast(title, "Langganan Saya", audioUrl); title = ""; audioUrl = "" }) { Text("+ Tambah Podcast") }
                    }
                },
                confirmButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
            )
        }

        NativePluginTool.WORLD_CLOCK_POMODORO -> {
            val zones = listOf("Asia/Jakarta" to "WIB (Jakarta)", "Asia/Tokyo" to "JST (Tokyo)", "Europe/London" to "GMT (London)", "America/New_York" to "EST (New York)")
            val mins = state.pomodoroSecondsLeft / 60
            val secs = state.pomodoroSecondsLeft % 60
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Jam Dunia & Timer Pomodoro") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Timer Fokus: %02d:%02d".format(mins, secs), style = MaterialTheme.typography.headlineSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = onTogglePomodoro) { Text(if (state.pomodoroRunning) "Jeda" else "Mulai 25m") }
                            OutlinedButton(onClick = { onResetPomodoro(25) }) { Text("Reset") }
                        }
                        zones.forEach { (id, label) ->
                            val fmt = SimpleDateFormat("HH:mm", Locale.getDefault()).apply { timeZone = TimeZone.getTimeZone(id) }
                            Text("• $label: ${fmt.format(Date())}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                },
                confirmButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
            )
        }

        NativePluginTool.WEATHER_WIDGET -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Widget Cuaca Lokal") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.weather?.let { w ->
                            Text("${w.location}: ${w.tempC}°C — ${w.conditionLabel}", style = MaterialTheme.typography.titleMedium)
                            Text("Kecepatan Angin: ${w.windKmh} km/j", style = MaterialTheme.typography.bodySmall)
                        } ?: Text("Tekan Muat Ulang untuk mengambil data prakiraan cuaca langsung.", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            OutlinedButton(onClick = { onRefreshWeather("Jakarta", -6.2088, 106.8456) }) { Text("Jakarta") }
                            OutlinedButton(onClick = { onRefreshWeather("Bandung", -6.9175, 107.6191) }) { Text("Bandung") }
                            OutlinedButton(onClick = { onRefreshWeather("Surabaya", -7.2575, 112.7521) }) { Text("Surabaya") }
                            OutlinedButton(onClick = { onRefreshWeather("Tokyo", 35.6762, 139.6503) }) { Text("Tokyo") }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
            )
        }

        NativePluginTool.WEB3_WALLET_IPFS -> {
            var seed by remember { mutableStateOf("") }
            var ipfs by remember(state.web3Wallet) { mutableStateOf(state.web3Wallet.ipfsGatewayEnabled) }
            var eth by remember(state.web3Wallet) { mutableStateOf(state.web3Wallet.ensDotEthEnabled) }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Dompet Web3 & IPFS/.eth") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (state.web3Wallet.address.isNotBlank()) {
                            Text("Alamat Non-Kustodial Sandbox:", style = MaterialTheme.typography.labelSmall)
                            Text(state.web3Wallet.address, style = MaterialTheme.typography.labelMedium, fontFamily = FontFamily.Monospace)
                            OutlinedButton(onClick = { onCopyText(state.web3Wallet.address) }) { Text("Salin Alamat EVM") }
                        }
                        OutlinedTextField(value = seed, onValueChange = { seed = it }, label = { Text("Frasa Benih / Seed Sandbox") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Button(onClick = { onCreateWeb3Wallet(seed) }) { Text("Buat / Pulihkan Dompet Terisolasi") }
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text("Gerbang ipfs:// & ipns://", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                            Switch(checked = ipfs, onCheckedChange = { ipfs = it; onUpdateWeb3(it, eth) })
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text("Resolusi Domain .eth (ENS)", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                            Switch(checked = eth, onCheckedChange = { eth = it; onUpdateWeb3(ipfs, it) })
                        }
                    }
                },
                confirmButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
            )
        }

        else -> Unit
    }
}
