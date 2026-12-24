package com.example.docstudio.presentation

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.docstudio.domain.DocFormatKind
import com.example.docstudio.domain.DocStudioDocumentParser
import com.example.docstudio.domain.DocStudioUiState
import com.example.docstudio.domain.PlainTextMonoFont

@Composable
fun DocumentInspectorsPanel(
    docState: DocStudioUiState,
    comicBitmap: Bitmap?,
    viewModel: DocStudioViewModel,
    onPickAnyDocument: () -> Unit,
    onCopyText: (String, String) -> Unit,
    onExportTextFile: (String, String) -> Unit,
    onExportMarkdownPdf: (title: String, html: String) -> Unit
) {
    val dr = docState.docReader
    val pts = dr.plainTextSettings
    val activeFontFamily = when (pts.fontChoice) {
        PlainTextMonoFont.SYSTEM_MONO,
        PlainTextMonoFont.JETBRAINS_STYLE,
        PlainTextMonoFont.CONSOLAS_STYLE,
        PlainTextMonoFont.COURIER_STYLE -> FontFamily.Monospace
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 590.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(onClick = onPickAnyDocument, modifier = Modifier.testTag("doc_open_any_btn")) {
                Icon(Icons.Filled.FolderOpen, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Buka File Lokal")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(dr.filename, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("${dr.format.label} • Encoding: ${dr.detectedEncoding}", style = MaterialTheme.typography.labelSmall)
            }
        }

        // Format Switcher (sample & quick inspect)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            DocFormatKind.entries.forEach { fmt ->
                FilterChip(
                    selected = dr.format == fmt,
                    onClick = { viewModel.switchSampleFormat(fmt) },
                    label = { Text(fmt.label) }
                )
            }
        }

        when (dr.format) {
            DocFormatKind.MARKDOWN -> {
                val toc = remember(dr.rawContent) { DocStudioDocumentParser.extractMarkdownToc(dr.rawContent) }
                if (toc.isNotEmpty()) {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Daftar Isi Markdown Otomatis", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                            toc.forEach { (level, title) ->
                                Text(
                                    "• $title",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(start = ((level - 1) * 12).dp)
                                )
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        val html = DocStudioDocumentParser.markdownToStandaloneHtml(dr.filename, dr.rawContent)
                        onExportTextFile("${dr.filename.substringBeforeLast('.')}.html", html)
                    }) { Text("Ekspor HTML") }
                    Button(onClick = {
                        val html = DocStudioDocumentParser.markdownToStandaloneHtml(dr.filename, dr.rawContent)
                        onExportMarkdownPdf(dr.filename.substringBeforeLast('.'), html)
                    }) { Text("Konversi ke PDF") }
                }
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        dr.rawContent.lines().forEach { line ->
                            val t = line.trim()
                            when {
                                t.startsWith("# ") -> Text(t.drop(2), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                t.startsWith("## ") -> Text(t.drop(3), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                t.startsWith("### ") -> Text(t.drop(4), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                t.startsWith("- [x] ") -> Text("☑ ${t.drop(6)}", color = MaterialTheme.colorScheme.primary)
                                t.startsWith("- [ ] ") -> Text("☐ ${t.drop(6)}")
                                else -> Text(line.replace("**", ""), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }

            DocFormatKind.RTF, DocFormatKind.XPS_PS, DocFormatKind.PLAIN_TEXT -> {
                val displayBody = if (dr.format == DocFormatKind.RTF) {
                    DocStudioDocumentParser.rtfToReadableText(dr.rawContent)
                } else dr.rawContent

                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text("Bungkus Baris (Word Wrap)", modifier = Modifier.weight(1f))
                            Switch(checked = pts.wordWrap, onCheckedChange = { c -> viewModel.updatePlainTextSettings { it.copy(wordWrap = c) } })
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text("Nomor Baris", modifier = Modifier.weight(1f))
                            Switch(checked = pts.showLineNumbers, onCheckedChange = { c -> viewModel.updatePlainTextSettings { it.copy(showLineNumbers = c) } })
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text("Tampilkan Simbol Spasi & Tab", modifier = Modifier.weight(1f))
                            Switch(checked = pts.showWhitespaceSymbols, onCheckedChange = { c -> viewModel.updatePlainTextSettings { it.copy(showWhitespaceSymbols = c) } })
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            listOf(2, 4, 8).forEach { w ->
                                FilterChip(
                                    selected = pts.tabWidth == w,
                                    onClick = { viewModel.updatePlainTextSettings { it.copy(tabWidth = w) } },
                                    label = { Text("Tab $w") }
                                )
                            }
                            PlainTextMonoFont.entries.forEach { f ->
                                FilterChip(
                                    selected = pts.fontChoice == f,
                                    onClick = { viewModel.updatePlainTextSettings { it.copy(fontChoice = f) } },
                                    label = { Text(f.label) }
                                )
                            }
                        }
                    }
                }
                val tabSpaces = " ".repeat(pts.tabWidth)
                val scrollMod = if (pts.wordWrap) Modifier.fillMaxWidth() else Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                Column(
                    modifier = scrollMod
                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(10.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    displayBody.lines().forEachIndexed { idx, rawLine ->
                        var formatted = rawLine.replace("\t", if (pts.showWhitespaceSymbols) "→${" ".repeat((pts.tabWidth - 1).coerceAtLeast(1))}" else tabSpaces)
                        if (pts.showWhitespaceSymbols) formatted = formatted.replace(" ", "·")
                        val prefix = if (pts.showLineNumbers) "${(idx + 1).toString().padStart(3, ' ')} │ " else ""
                        Text("$prefix$formatted", fontFamily = activeFontFamily, fontSize = 12.sp)
                    }
                }
            }

            DocFormatKind.JSON -> {
                val tree = remember(dr.rawContent, dr.collapsedJsonPaths) {
                    DocStudioDocumentParser.buildJsonTree(dr.rawContent, dr.collapsedJsonPaths)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = dr.jsonPretty,
                        onClick = { viewModel.updateDocReader { it.copy(jsonPretty = !it.jsonPretty) } },
                        label = { Text(if (dr.jsonPretty) "Beautify (Rapikan)" else "Minify (Ringkas)") }
                    )
                    OutlinedButton(onClick = {
                        val out = DocStudioDocumentParser.formatJson(dr.rawContent, !dr.jsonPretty)
                        onCopyText(out, "JSON terformat disalin")
                    }) { Text("Salin Hasil Format") }
                }
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Pohon JSON Interaktif (Ketuk kunci untuk salin JSONPath)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                        tree.forEach { node ->
                            val isCollapsed = node.path in dr.collapsedJsonPaths
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (node.isContainer) {
                                            viewModel.updateDocReader {
                                                val next = if (isCollapsed) it.collapsedJsonPaths - node.path else it.collapsedJsonPaths + node.path
                                                it.copy(collapsedJsonPaths = next)
                                            }
                                        } else {
                                            onCopyText(node.path, "JSONPath disalin: ${node.path}")
                                        }
                                    }
                                    .padding(start = (node.depth * 14).dp, top = 3.dp, bottom = 3.dp)
                            ) {
                                val badge = if (node.isContainer) (if (isCollapsed) "▶ " else "▼ ") else "• "
                                Text("$badge${node.key}: ", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text(
                                    if (node.isContainer) "${node.previewValue} (${node.childCount})" else node.previewValue,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { onCopyText(node.path, "Path disalin: ${node.path}") }) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Salin JSONPath", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }

            DocFormatKind.XML_RSS -> {
                val formattedLines = remember(dr.rawContent) {
                    dr.rawContent.replace("><", ">\n<").lines()
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    Text("Penampil Pohon XML & RSS", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    formattedLines.forEach { line ->
                        val isTag = line.trim().startsWith("<")
                        Text(
                            line,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = if (isTag) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            DocFormatKind.CSV -> {
                val allRows = remember(dr.rawContent, dr.csvDelimiter) {
                    DocStudioDocumentParser.parseCsv(dr.rawContent, dr.csvDelimiter)
                }
                val header = allRows.firstOrNull().orEmpty()
                val body = remember(allRows, dr.csvFilterQuery, dr.csvSortColumn, dr.csvSortAscending) {
                    var rows = allRows.drop(1)
                    if (dr.csvFilterQuery.isNotBlank()) {
                        rows = rows.filter { r -> r.any { it.contains(dr.csvFilterQuery, true) } }
                    }
                    if (dr.csvSortColumn >= 0) {
                        rows = if (dr.csvSortAscending) {
                            rows.sortedBy { it.getOrNull(dr.csvSortColumn).orEmpty() }
                        } else {
                            rows.sortedByDescending { it.getOrNull(dr.csvSortColumn).orEmpty() }
                        }
                    }
                    rows
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    listOf(',' to "Koma (,)", ';' to "Titik Koma (;)", '\t' to "Tab", '|' to "Pipa (|)").forEach { (ch, lbl) ->
                        FilterChip(
                            selected = dr.csvDelimiter == ch,
                            onClick = { viewModel.updateDocReader { it.copy(csvDelimiter = ch) } },
                            label = { Text(lbl) }
                        )
                    }
                }
                OutlinedTextField(
                    value = dr.csvFilterQuery,
                    onValueChange = { q -> viewModel.updateDocReader { it.copy(csvFilterQuery = q) } },
                    label = { Text("Saring Baris CSV") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Column(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    Row(modifier = Modifier.background(MaterialTheme.colorScheme.primaryContainer).padding(6.dp)) {
                        header.forEachIndexed { idx, col ->
                            Text(
                                col + if (dr.csvSortColumn == idx) (if (dr.csvSortAscending) " ↑" else " ↓") else "",
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .width(105.dp)
                                    .clickable {
                                        viewModel.updateDocReader {
                                            val asc = if (it.csvSortColumn == idx) !it.csvSortAscending else true
                                            it.copy(csvSortColumn = idx, csvSortAscending = asc)
                                        }
                                    }
                                    .padding(4.dp)
                            )
                        }
                    }
                    body.forEach { row ->
                        Row(modifier = Modifier.padding(6.dp)) {
                            row.forEach { cell ->
                                Text(cell, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(105.dp).padding(4.dp))
                            }
                        }
                        HorizontalDivider()
                    }
                }
            }

            DocFormatKind.SVG -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !dr.svgShowSource,
                        onClick = { viewModel.updateDocReader { it.copy(svgShowSource = false) } },
                        label = { Text("Pratinjau Vektor") }
                    )
                    FilterChip(
                        selected = dr.svgShowSource,
                        onClick = { viewModel.updateDocReader { it.copy(svgShowSource = true) } },
                        label = { Text("Kode Sumber XML") }
                    )
                    FilterChip(
                        selected = dr.svgCheckerboard,
                        onClick = { viewModel.updateDocReader { it.copy(svgCheckerboard = !it.svgCheckerboard) } },
                        label = { Text("Kotak Transparan") }
                    )
                }
                if (dr.svgShowSource) {
                    Text(
                        dr.rawContent,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)).padding(10.dp)
                    )
                } else {
                    Box(modifier = Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            if (dr.svgCheckerboard) {
                                val tile = 20f
                                val cols = (size.width / tile).toInt() + 1
                                val rows = (size.height / tile).toInt() + 1
                                for (r in 0..rows) {
                                    for (c in 0..cols) {
                                        val col = if ((r + c) % 2 == 0) Color(0xFFE0E0E0) else Color.White
                                        drawRect(col, Offset(c * tile, r * tile), Size(tile, tile))
                                    }
                                }
                            }
                            drawCircle(Color(0xFF1E88E5), radius = size.minDimension * 0.25f, center = Offset(size.width * 0.35f, size.height * 0.5f))
                            drawRect(Color(0xFF43A047), topLeft = Offset(size.width * 0.52f, size.height * 0.22f), size = Size(size.minDimension * 0.45f, size.minDimension * 0.55f))
                        }
                    }
                }
            }

            DocFormatKind.EPUB -> {
                val chapters = dr.epubChapters
                val curIdx = dr.epubCurrentChapter.coerceIn(0, (chapters.size - 1).coerceAtLeast(0))
                val pct = if (chapters.isEmpty()) 0 else (((curIdx + 1) * 100f) / chapters.size).toInt()
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Bab ${curIdx + 1}/${chapters.size} • Progres $pct%", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    IconButton(onClick = {
                        viewModel.updateDocReader {
                            val next = if (curIdx in it.epubBookmarkedChapters) it.epubBookmarkedChapters - curIdx else it.epubBookmarkedChapters + curIdx
                            it.copy(epubBookmarkedChapters = next)
                        }
                    }) {
                        Icon(
                            if (curIdx in dr.epubBookmarkedChapters) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = "Tandai Bab EPUB"
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    chapters.forEachIndexed { idx, ch ->
                        FilterChip(
                            selected = idx == curIdx,
                            onClick = { viewModel.updateDocReader { it.copy(epubCurrentChapter = idx) } },
                            label = { Text(ch.title.take(18)) }
                        )
                    }
                }
                Text("Ukuran Teks: ${dr.epubFontSizeSp}sp • Margin: ${dr.epubMarginDp}dp", style = MaterialTheme.typography.labelSmall)
                Slider(value = dr.epubFontSizeSp.toFloat(), onValueChange = { v -> viewModel.updateDocReader { it.copy(epubFontSizeSp = v.toInt()) } }, valueRange = 12f..26f)
                Slider(value = dr.epubMarginDp.toFloat(), onValueChange = { v -> viewModel.updateDocReader { it.copy(epubMarginDp = v.toInt()) } }, valueRange = 8f..36f)
                chapters.getOrNull(curIdx)?.let { ch ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(dr.epubMarginDp.dp)) {
                            Text(ch.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Text(ch.bodyText, fontSize = dr.epubFontSizeSp.sp, lineHeight = (dr.epubFontSizeSp + 7).sp)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { viewModel.updateDocReader { it.copy(epubCurrentChapter = (curIdx - 1).coerceAtLeast(0)) } }, enabled = curIdx > 0) { Text("Bab Sebelumnya") }
                    OutlinedButton(onClick = { viewModel.updateDocReader { it.copy(epubCurrentChapter = (curIdx + 1).coerceAtMost(chapters.lastIndex)) } }, enabled = curIdx < chapters.lastIndex) { Text("Bab Berikutnya") }
                }
            }

            DocFormatKind.COMIC -> {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    FilterChip(
                        selected = dr.comicRtlMangaMode,
                        onClick = { viewModel.updateDocReader { it.copy(comicRtlMangaMode = !it.comicRtlMangaMode) } },
                        label = { Text("Mode Manga RTL") }
                    )
                    FilterChip(
                        selected = dr.comicWebtoonVertical,
                        onClick = { viewModel.updateDocReader { it.copy(comicWebtoonVertical = !it.comicWebtoonVertical) } },
                        label = { Text("Webtoon Vertikal") }
                    )
                    FilterChip(
                        selected = dr.comicDoublePageFit,
                        onClick = { viewModel.updateDocReader { it.copy(comicDoublePageFit = !it.comicDoublePageFit) } },
                        label = { Text("Pas Dua Halaman") }
                    )
                }
                if (comicBitmap != null) {
                    Image(
                        bitmap = comicBitmap.asImageBitmap(),
                        contentDescription = "Halaman komik",
                        modifier = Modifier.fillMaxWidth().height(220.dp),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Text(
                        if (dr.comicPageNames.isEmpty()) "Buka arsip .cbz untuk melihat halaman komik lokal." else "Memuat halaman ${dr.comicCurrentPage + 1}/${dr.comicPageNames.size}...",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (dr.comicPageNames.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                val next = if (dr.comicRtlMangaMode) dr.comicCurrentPage + 1 else dr.comicCurrentPage - 1
                                viewModel.loadComicPageAt(next.coerceIn(0, dr.comicPageNames.lastIndex))
                            }
                        ) { Text(if (dr.comicRtlMangaMode) "Berikutnya (RTL)" else "Sebelumnya") }
                        Text("Hal ${dr.comicCurrentPage + 1}/${dr.comicPageNames.size}", modifier = Modifier.align(Alignment.CenterVertically))
                        OutlinedButton(
                            onClick = {
                                val next = if (dr.comicRtlMangaMode) dr.comicCurrentPage - 1 else dr.comicCurrentPage + 1
                                viewModel.loadComicPageAt(next.coerceIn(0, dr.comicPageNames.lastIndex))
                            }
                        ) { Text(if (dr.comicRtlMangaMode) "Sebelumnya (RTL)" else "Berikutnya") }
                    }
                }
            }

            DocFormatKind.SUBTITLE -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Geser Waktu: ${dr.subtitleShiftMs} ms", modifier = Modifier.weight(1f))
                    OutlinedButton(onClick = { viewModel.updateDocReader { it.copy(subtitleShiftMs = it.subtitleShiftMs - 500L) } }) { Text("-0.5s") }
                    OutlinedButton(onClick = { viewModel.updateDocReader { it.copy(subtitleShiftMs = it.subtitleShiftMs + 500L) } }) { Text("+0.5s") }
                    Button(onClick = {
                        val exported = DocStudioDocumentParser.exportShiftedSrt(dr.subtitleCues, dr.subtitleShiftMs)
                        onExportTextFile("shifted_${dr.filename.substringBeforeLast('.')}.srt", exported)
                    }) { Text("Simpan SRT") }
                }
                LazyColumn(modifier = Modifier.fillMaxWidth().height(210.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    itemsIndexed(dr.subtitleCues) { _, cue ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
                                val s = DocStudioDocumentParser.formatSrtTimestamp((cue.startMs + dr.subtitleShiftMs).coerceAtLeast(0))
                                val e = DocStudioDocumentParser.formatSrtTimestamp((cue.endMs + dr.subtitleShiftMs).coerceAtLeast(0))
                                Text("#${cue.index} • $s --> $e", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                Text(cue.text, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
