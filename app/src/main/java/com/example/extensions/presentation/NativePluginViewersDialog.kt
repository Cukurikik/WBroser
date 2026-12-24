package com.example.extensions.presentation

import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import android.media.ExifInterface
import com.example.extensions.domain.EpubBookData
import com.example.extensions.domain.ExtensionsEngine
import com.example.extensions.domain.NativePluginTool

@Composable
fun NativePluginViewerDialog(
    tool: NativePluginTool,
    epubBook: EpubBookData?,
    pickedPdfUri: Uri?,
    pickedImageUri: Uri?,
    onPickPdf: () -> Unit,
    onPickEpub: () -> Unit,
    onPickImage: () -> Unit,
    onOpenInAi: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    when (tool) {
        NativePluginTool.PDF_EDITOR -> {
            var pageIdx by remember { mutableIntStateOf(0) }
            var pageCount by remember { mutableIntStateOf(0) }
            var pdfBitmap by remember { mutableStateOf<Bitmap?>(null) }
            var noteText by remember { mutableStateOf("") }
            val strokes = remember { mutableStateListOf<List<Offset>>() }
            val activeStroke = remember { mutableStateListOf<Offset>() }

            DisposableEffect(pickedPdfUri, pageIdx) {
                var pfd: ParcelFileDescriptor? = null
                var renderer: PdfRenderer? = null
                if (pickedPdfUri != null) {
                    runCatching {
                        pfd = context.contentResolver.openFileDescriptor(pickedPdfUri, "r")
                        renderer = pfd?.let { PdfRenderer(it) }
                        renderer?.let { r ->
                            pageCount = r.pageCount
                            val safeIdx = pageIdx.coerceIn(0, (r.pageCount - 1).coerceAtLeast(0))
                            if (r.pageCount > 0) {
                                r.openPage(safeIdx).use { p ->
                                    val bmp = Bitmap.createBitmap(p.width.coerceAtMost(900), p.height.coerceAtMost(1200), Bitmap.Config.ARGB_8888)
                                    bmp.eraseColor(android.graphics.Color.WHITE)
                                    p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                    pdfBitmap = bmp
                                }
                            }
                        }
                    }
                }
                onDispose {
                    runCatching { renderer?.close(); pfd?.close() }
                }
            }

            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Editor & Penanda PDF") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(onClick = onPickPdf) { Text("Pilih PDF") }
                            if (pageCount > 1) {
                                OutlinedButton(onClick = { if (pageIdx > 0) pageIdx-- }) { Text("<") }
                                OutlinedButton(onClick = { if (pageIdx < pageCount - 1) pageIdx++ }) { Text(">") }
                            }
                            OutlinedButton(onClick = { strokes.clear() }) { Text("Hapus Coretan") }
                        }
                        if (pdfBitmap != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(260.dp)
                                    .background(Color.White, RoundedCornerShape(8.dp))
                                    .pointerInput(Unit) {
                                        detectDragGestures(
                                            onDragStart = { activeStroke.clear(); activeStroke.add(it) },
                                            onDrag = { change, _ -> activeStroke.add(change.position) },
                                            onDragEnd = { strokes.add(activeStroke.toList()); activeStroke.clear() }
                                        )
                                    }
                            ) {
                                Image(bitmap = pdfBitmap!!.asImageBitmap(), contentDescription = "Halaman PDF", modifier = Modifier.fillMaxSize())
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    (strokes + listOf(activeStroke)).forEach { pts ->
                                        if (pts.size > 1) {
                                            val path = Path().apply {
                                                moveTo(pts.first().x, pts.first().y)
                                                pts.drop(1).forEach { lineTo(it.x, it.y) }
                                            }
                                            drawPath(path, Color(0xFFEF4444), style = Stroke(width = 5f))
                                        }
                                    }
                                }
                            }
                        } else {
                            Text("Pilih file PDF lokal untuk dilihat, ditandatangani, dan dicoret.", style = MaterialTheme.typography.bodySmall)
                        }
                        OutlinedTextField(value = noteText, onValueChange = { noteText = it }, label = { Text("Catatan Halaman PDF") }, modifier = Modifier.fillMaxWidth())
                    }
                },
                confirmButton = {
                    if (noteText.isNotBlank()) {
                        TextButton(onClick = { onOpenInAi("Bahas catatan dokumen PDF ini:\n$noteText"); onDismiss() }) { Text("Tanya AI") }
                    }
                },
                dismissButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
            )
        }

        NativePluginTool.EPUB_READER -> {
            var chapIdx by remember(epubBook) { mutableIntStateOf(0) }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text(epubBook?.title ?: "Pembaca EPUB & E-Book") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onPickEpub) { Text("Buka File .epub / .txt") }
                        if (epubBook != null && epubBook.chapters.isNotEmpty()) {
                            val safe = chapIdx.coerceIn(0, epubBook.chapters.lastIndex)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                epubBook.chapters.forEachIndexed { idx, (chTitle, _) ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (safe == idx) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.clickable { chapIdx = idx }
                                    ) { Text(chTitle.take(18), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(8.dp)) }
                                }
                            }
                            Column(modifier = Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState())) {
                                Text(epubBook.chapters[safe].second, style = MaterialTheme.typography.bodySmall)
                            }
                        } else {
                            Text("Pilih buku digital .epub atau .txt untuk dibaca offline.", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                },
                confirmButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
            )
        }

        NativePluginTool.MARKDOWN_VIEWER -> {
            var md by remember { mutableStateOf("# Catatan WBroser\n\n- **Tebal** dan `kode inline`\n- Tabel & blok kode rapi\n\n```kotlin\nfun hello() = println(\"WBroser\")\n```") }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Penampil Markdown (.md)") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                        OutlinedTextField(value = md, onValueChange = { md = it }, label = { Text("Sumber Markdown") }, minLines = 3, maxLines = 6, modifier = Modifier.fillMaxWidth())
                        Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                md.lines().forEach { line ->
                                    when {
                                        line.startsWith("# ") -> Text(line.removePrefix("# "), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        line.startsWith("## ") -> Text(line.removePrefix("## "), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        line.startsWith("- ") -> Text("• ${line.removePrefix("- ").replace("**", "")}", style = MaterialTheme.typography.bodySmall)
                                        line.startsWith("```") -> Unit
                                        else -> Text(line.replace("**", ""), style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
            )
        }

        NativePluginTool.JSON_XML_TREE -> {
            var raw by remember { mutableStateOf("{\"browser\":\"WBroser\",\"version\":6,\"features\":[\"MV2\",\"MV3\",\"AI\"]}") }
            val lines = remember(raw) { ExtensionsEngine.parseTreeLines(raw) }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Formatter JSON & XML") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = raw, onValueChange = { raw = it }, label = { Text("Tempel JSON atau XML") }, minLines = 3, maxLines = 5, modifier = Modifier.fillMaxWidth())
                        Column(modifier = Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState())) {
                            lines.forEach { (depth, txt) ->
                                Text(txt, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, modifier = Modifier.padding(start = (depth * 12).dp, top = 2.dp))
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
            )
        }

        NativePluginTool.CSV_TABLE_VIEWER -> {
            var csv by remember { mutableStateOf("Nama,Kategori,Skor\nWBroser,Browser,99\nuBlock MV2,Ekstensi,98\nGemini Hydrogen,AI,97") }
            var filter by remember { mutableStateOf("") }
            val rows = remember(csv, filter) {
                val parsed = ExtensionsEngine.parseCsvOrTsv(csv)
                if (filter.isBlank()) parsed else parsed.take(1) + parsed.drop(1).filter { r -> r.any { it.contains(filter, ignoreCase = true) } }
            }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Penampil Tabel CSV/TSV") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = csv, onValueChange = { csv = it }, label = { Text("Data CSV / TSV") }, minLines = 3, maxLines = 4, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = filter, onValueChange = { filter = it }, label = { Text("Cari baris tabel...") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Column(modifier = Modifier.heightIn(max = 200.dp).verticalScroll(rememberScrollState())) {
                            rows.forEachIndexed { rIdx, cols ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (rIdx == 0) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                        .padding(6.dp)
                                ) {
                                    cols.forEach { c ->
                                        Text(c, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
            )
        }

        NativePluginTool.IMAGE_EXIF_TOOLS -> {
            var rotDeg by remember { mutableFloatStateOf(0f) }
            var flipH by remember { mutableStateOf(false) }
            val bitmapAndExif = remember(pickedImageUri, rotDeg, flipH) {
                if (pickedImageUri == null) null to "Pilih foto dari galeri untuk melihat resolusi & metadata EXIF."
                else runCatching {
                    val bmp = context.contentResolver.openInputStream(pickedImageUri)?.use { android.graphics.BitmapFactory.decodeStream(it) }
                    val exifSummary = context.contentResolver.openInputStream(pickedImageUri)?.use { inp ->
                        val exif = ExifInterface(inp)
                        listOfNotNull(
                            exif.getAttribute(ExifInterface.TAG_MODEL)?.let { "Kamera: $it" },
                            exif.getAttribute(ExifInterface.TAG_DATETIME)?.let { "Tanggal: $it" },
                            exif.getAttribute(ExifInterface.TAG_IMAGE_WIDTH)?.let { "Lebar: ${it}px" },
                            exif.getAttribute(ExifInterface.TAG_IMAGE_LENGTH)?.let { "Tinggi: ${it}px" }
                        ).joinToString(" • ").ifBlank { "Tidak ada tag EXIF tambahan" }
                    }.orEmpty()
                    val transformed = if (bmp != null) {
                        val m = Matrix().apply {
                            postRotate(rotDeg)
                            if (flipH) postScale(-1f, 1f)
                        }
                        Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
                    } else null
                    transformed to exifSummary
                }.getOrElse { null to "Gagal membaca gambar" }
            }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Penampil Gambar & EXIF") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(onClick = onPickImage) { Text("Pilih Gambar") }
                            OutlinedButton(onClick = { rotDeg = (rotDeg + 90f) % 360f }) { Text("Putar 90°") }
                            OutlinedButton(onClick = { flipH = !flipH }) { Text("Balik") }
                        }
                        bitmapAndExif.first?.let { bmp ->
                            Image(bitmap = bmp.asImageBitmap(), contentDescription = "Pratinjau gambar", modifier = Modifier.fillMaxWidth().height(180.dp))
                        }
                        Text(bitmapAndExif.second, style = MaterialTheme.typography.bodySmall)
                    }
                },
                confirmButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
            )
        }

        else -> Unit
    }
}
