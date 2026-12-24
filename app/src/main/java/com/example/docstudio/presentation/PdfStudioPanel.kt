package com.example.docstudio.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.docstudio.domain.DocStudioUiState
import com.example.docstudio.domain.NormalizedPoint
import com.example.docstudio.domain.PdfAnnotationItem
import com.example.docstudio.domain.PdfAnnotationTool
import com.example.docstudio.domain.PdfColorFilter
import com.example.docstudio.domain.PdfFormFieldType
import com.example.docstudio.domain.PdfHighlightColor
import com.example.docstudio.domain.PdfViewLayout
import com.example.docstudio.domain.PdfZoomFitMode
import com.example.docstudio.domain.RenderedPdfPageCacheKey
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min

@Composable
fun PdfStudioPanel(
    docState: DocStudioUiState,
    renderedBitmaps: Map<RenderedPdfPageCacheKey, android.graphics.Bitmap>,
    viewModel: DocStudioViewModel,
    onPickPdfFile: () -> Unit,
    onExportPdfBytes: (suggestedName: String, bytes: ByteArray) -> Unit
) {
    val scope = rememberCoroutineScope()
    val activePages = remember(docState.pdfPagesMeta) {
        docState.pdfPagesMeta.filter { !it.deleted }
    }
    var jumpInput by remember(docState.pdfCurrentPage) { mutableStateOf("${docState.pdfCurrentPage + 1}") }
    var showSignatureDialog by remember { mutableStateOf(false) }
    var showNoteTextDialog by remember { mutableStateOf<Pair<Int, NormalizedPoint>?>(null) }
    var noteDraftText by remember { mutableStateOf("") }
    var showFormsSection by remember { mutableStateOf(false) }
    var showMetadataExportSection by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 590.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top Toolbar: Open PDF, Jump Page, Presentation, Outline, Thumbnails
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        ) {
            Button(onClick = onPickPdfFile, modifier = Modifier.testTag("pdf_open_btn")) {
                Icon(Icons.Filled.FolderOpen, contentDescription = "Buka berkas PDF")
                Spacer(Modifier.width(4.dp))
                Text("Buka PDF")
            }
            OutlinedButton(
                onClick = { viewModel.toggleOutlineSidebar() },
                modifier = Modifier.testTag("pdf_outline_btn")
            ) {
                Icon(Icons.Filled.List, contentDescription = "Daftar isi PDF")
                Spacer(Modifier.width(4.dp))
                Text("Daftar Isi")
            }
            OutlinedButton(
                onClick = { viewModel.toggleThumbnailSidebar() },
                modifier = Modifier.testTag("pdf_thumbs_btn")
            ) {
                Icon(Icons.Filled.GridView, contentDescription = "Miniatur halaman PDF")
                Spacer(Modifier.width(4.dp))
                Text("Miniatur")
            }
            IconButton(
                onClick = { viewModel.togglePdfPresentation(!docState.pdfPresentationFullscreen) },
                modifier = Modifier.testTag("pdf_present_btn")
            ) {
                Icon(
                    if (docState.pdfPresentationFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                    contentDescription = "Mode Presentasi Layar Penuh"
                )
            }
            IconButton(onClick = { viewModel.rotateCurrentPdfPage(-90) }, modifier = Modifier.testTag("pdf_rot_ccw_btn")) {
                Icon(Icons.AutoMirrored.Filled.RotateLeft, contentDescription = "Putar 90 derajat kiri")
            }
            IconButton(onClick = { viewModel.rotateCurrentPdfPage(90) }, modifier = Modifier.testTag("pdf_rot_cw_btn")) {
                Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = "Putar 90 derajat kanan")
            }
        }

        // Jump-to-page + Search Match All bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = jumpInput,
                onValueChange = { jumpInput = it.filter { ch -> ch.isDigit() } },
                label = { Text("Hal / ${activePages.size}") },
                singleLine = true,
                modifier = Modifier.width(104.dp)
            )
            OutlinedButton(
                onClick = {
                    val p = (jumpInput.toIntOrNull() ?: 1) - 1
                    viewModel.selectPdfPage(p)
                },
                modifier = Modifier.testTag("pdf_jump_btn")
            ) {
                Text("Lompat")
            }
            OutlinedTextField(
                value = docState.pdfSearchQuery,
                onValueChange = { viewModel.setPdfSearchQuery(it) },
                label = { Text("Cari Teks PDF") },
                trailingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        if (docState.pdfMatchedPages.isNotEmpty()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            ) {
                Text(
                    "Hasil cocok (${docState.pdfMatchedPages.size}):",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
                docState.pdfMatchedPages.forEach { hit ->
                    FilterChip(
                        selected = hit == docState.pdfCurrentPage,
                        onClick = { viewModel.selectPdfPage(hit) },
                        label = { Text("Hal ${hit + 1}") }
                    )
                }
            }
        }

        // Layout Mode, Cover Offset, Zoom Fit, & Color Filters
        if (!docState.pdfPresentationFullscreen) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            ) {
                PdfViewLayout.entries.forEach { layout ->
                    FilterChip(
                        selected = docState.pdfLayout == layout,
                        onClick = { viewModel.setPdfLayout(layout) },
                        label = { Text(layout.label) }
                    )
                }
                if (docState.pdfLayout == PdfViewLayout.TWO_PAGE_SPREAD) {
                    FilterChip(
                        selected = docState.pdfCoverOffset,
                        onClick = { viewModel.togglePdfCoverOffset() },
                        label = { Text("Sampul Terpisah") }
                    )
                }
                FilterChip(
                    selected = docState.pdfZoomMode == PdfZoomFitMode.FIT_WIDTH,
                    onClick = { viewModel.setPdfZoom(PdfZoomFitMode.FIT_WIDTH, 1f) },
                    label = { Text("Pas Lebar") }
                )
                FilterChip(
                    selected = docState.pdfZoomMode == PdfZoomFitMode.FIT_PAGE,
                    onClick = { viewModel.setPdfZoom(PdfZoomFitMode.FIT_PAGE, 0.88f) },
                    label = { Text("Pas Halaman") }
                )
                PdfColorFilter.entries.forEach { f ->
                    FilterChip(
                        selected = docState.pdfColorFilter == f,
                        onClick = { viewModel.setPdfColorFilter(f) },
                        label = { Text(f.label) }
                    )
                }
            }
        }

        // Outline / Table of Contents Drawer
        if (docState.pdfShowOutlineSidebar) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Daftar Isi & Tautan Internal", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    docState.pdfOutline.forEach { node ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.selectPdfPage(node.pageIndex) }
                                .padding(start = (node.depth * 14).dp, top = 6.dp, bottom = 6.dp)
                        ) {
                            Text(node.title, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            Text("Hal ${node.pageIndex + 1}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        // Thumbnail Grid / Reorder / Delete Sidebar
        if (docState.pdfShowThumbnailSidebar) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Miniatur & Susun Ulang Halaman", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(activePages) { visIdx, meta ->
                            LaunchedEffect(meta.originalIndex, meta.rotationDegrees, docState.pdfColorFilter) {
                                viewModel.requestRenderPage(meta.originalIndex, meta.rotationDegrees, docState.pdfColorFilter, 260)
                            }
                            val key = RenderedPdfPageCacheKey(docState.pdfUriKey, meta.originalIndex, meta.rotationDegrees, docState.pdfColorFilter)
                            val thumb = renderedBitmaps[key]
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(88.dp)
                                    .border(
                                        width = if (visIdx == docState.pdfCurrentPage) 2.dp else 1.dp,
                                        color = if (visIdx == docState.pdfCurrentPage) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable { viewModel.selectPdfPage(visIdx) }
                                    .padding(4.dp)
                            ) {
                                if (thumb != null) {
                                    Image(
                                        bitmap = thumb.asImageBitmap(),
                                        contentDescription = "Miniatur halaman ${visIdx + 1}",
                                        modifier = Modifier.height(92.dp).fillMaxWidth(),
                                        contentScale = ContentScale.Fit
                                    )
                                } else {
                                    Box(Modifier.height(92.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                        Text("${visIdx + 1}")
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    TextButton(onClick = { viewModel.moveActivePdfPage(visIdx, -1) }) { Text("<") }
                                    Text("${visIdx + 1}", style = MaterialTheme.typography.labelSmall, modifier = Modifier.align(Alignment.CenterVertically))
                                    TextButton(onClick = { viewModel.moveActivePdfPage(visIdx, 1) }) { Text(">") }
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.deleteCurrentPdfPage() }) {
                            Icon(Icons.Filled.Delete, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Hapus Halaman Aktif")
                        }
                    }
                }
            }
        }

        // Annotation & Redaction Tool Selector
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        ) {
            PdfAnnotationTool.entries.forEach { tool ->
                FilterChip(
                    selected = docState.pdfActiveTool == tool,
                    onClick = { viewModel.setPdfActiveTool(tool) },
                    label = { Text(tool.label) }
                )
            }
        }

        if (docState.pdfActiveTool == PdfAnnotationTool.HIGHLIGHT) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            ) {
                PdfHighlightColor.entries.forEach { c ->
                    FilterChip(
                        selected = docState.pdfHighlightColor == c,
                        onClick = { viewModel.setHighlightColor(c) },
                        label = { Text(c.label) }
                    )
                }
                Text("Opasitas ${(docState.pdfHighlightAlpha * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = docState.pdfHighlightAlpha,
                    onValueChange = { viewModel.setHighlightAlpha(it) },
                    valueRange = 0.2f..0.85f,
                    modifier = Modifier.width(120.dp)
                )
            }
        }

        if (docState.pdfActiveTool == PdfAnnotationTool.SIGNATURE) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { showSignatureDialog = true }) {
                    Icon(Icons.Filled.Draw, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Gambar Tanda Tangan")
                }
                Button(onClick = { viewModel.stampSavedSignatureOnCurrentPage() }) {
                    Text("Tempel ke Halaman")
                }
            }
        }

        // Main PDF Viewport
        if (activePages.isEmpty()) {
            Text("Tidak ada halaman PDF tersedia.", style = MaterialTheme.typography.bodyMedium)
        } else {
            when (docState.pdfLayout) {
                PdfViewLayout.CONTINUOUS -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(330.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                            .padding(8.dp)
                    ) {
                        itemsIndexed(activePages) { visIdx, meta ->
                            val key = RenderedPdfPageCacheKey(docState.pdfUriKey, meta.originalIndex, meta.rotationDegrees, docState.pdfColorFilter)
                            LaunchedEffect(key) {
                                viewModel.requestRenderPage(meta.originalIndex, meta.rotationDegrees, docState.pdfColorFilter, 920)
                            }
                            InteractivePdfPageCanvas(
                                bitmap = renderedBitmaps[key],
                                pageNumberLabel = "Halaman ${visIdx + 1}",
                                originalIndex = meta.originalIndex,
                                activeTool = docState.pdfActiveTool,
                                highlightColor = docState.pdfHighlightColor,
                                highlightAlpha = docState.pdfHighlightAlpha,
                                annotations = docState.pdfAnnotations.filter { it.pageIndex == meta.originalIndex },
                                searchMatched = visIdx in docState.pdfMatchedPages,
                                zoomFactor = docState.pdfZoomFactor,
                                onAddAnnotation = { viewModel.addPdfAnnotation(it) },
                                onRequestTextDialog = { origIdx, pt ->
                                    noteDraftText = ""
                                    showNoteTextDialog = origIdx to pt
                                }
                            )
                        }
                    }
                }
                PdfViewLayout.SINGLE_PAGE -> {
                    val visIdx = docState.pdfCurrentPage.coerceIn(0, activePages.lastIndex)
                    val meta = activePages[visIdx]
                    val key = RenderedPdfPageCacheKey(docState.pdfUriKey, meta.originalIndex, meta.rotationDegrees, docState.pdfColorFilter)
                    LaunchedEffect(key) {
                        viewModel.requestRenderPage(meta.originalIndex, meta.rotationDegrees, docState.pdfColorFilter, 960)
                    }
                    InteractivePdfPageCanvas(
                        bitmap = renderedBitmaps[key],
                        pageNumberLabel = "Halaman ${visIdx + 1} dari ${activePages.size}",
                        originalIndex = meta.originalIndex,
                        activeTool = docState.pdfActiveTool,
                        highlightColor = docState.pdfHighlightColor,
                        highlightAlpha = docState.pdfHighlightAlpha,
                        annotations = docState.pdfAnnotations.filter { it.pageIndex == meta.originalIndex },
                        searchMatched = visIdx in docState.pdfMatchedPages,
                        zoomFactor = docState.pdfZoomFactor,
                        onAddAnnotation = { viewModel.addPdfAnnotation(it) },
                        onRequestTextDialog = { origIdx, pt ->
                            noteDraftText = ""
                            showNoteTextDialog = origIdx to pt
                        }
                    )
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.selectPdfPage(visIdx - 1) },
                            enabled = visIdx > 0
                        ) { Text("Sebelumnya") }
                        OutlinedButton(
                            onClick = { viewModel.clearPageAnnotations(meta.originalIndex) }
                        ) { Text("Hapus Anotasi Hal") }
                        OutlinedButton(
                            onClick = { viewModel.selectPdfPage(visIdx + 1) },
                            enabled = visIdx < activePages.lastIndex
                        ) { Text("Berikutnya") }
                    }
                }
                PdfViewLayout.TWO_PAGE_SPREAD -> {
                    val cur = docState.pdfCurrentPage.coerceIn(0, activePages.lastIndex)
                    val leftIdx: Int
                    val rightIdx: Int?
                    if (docState.pdfCoverOffset && cur == 0) {
                        leftIdx = 0; rightIdx = null
                    } else if (docState.pdfCoverOffset) {
                        val adjusted = if (cur % 2 == 1) cur else (cur - 1).coerceAtLeast(1)
                        leftIdx = adjusted
                        rightIdx = (adjusted + 1).takeIf { it <= activePages.lastIndex }
                    } else {
                        val even = (cur / 2) * 2
                        leftIdx = even
                        rightIdx = (even + 1).takeIf { it <= activePages.lastIndex }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOfNotNull(leftIdx, rightIdx).forEach { idx ->
                            val meta = activePages[idx]
                            val key = RenderedPdfPageCacheKey(docState.pdfUriKey, meta.originalIndex, meta.rotationDegrees, docState.pdfColorFilter)
                            LaunchedEffect(key) {
                                viewModel.requestRenderPage(meta.originalIndex, meta.rotationDegrees, docState.pdfColorFilter, 680)
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                InteractivePdfPageCanvas(
                                    bitmap = renderedBitmaps[key],
                                    pageNumberLabel = "Hal ${idx + 1}",
                                    originalIndex = meta.originalIndex,
                                    activeTool = docState.pdfActiveTool,
                                    highlightColor = docState.pdfHighlightColor,
                                    highlightAlpha = docState.pdfHighlightAlpha,
                                    annotations = docState.pdfAnnotations.filter { it.pageIndex == meta.originalIndex },
                                    searchMatched = idx in docState.pdfMatchedPages,
                                    zoomFactor = 1f,
                                    onAddAnnotation = { viewModel.addPdfAnnotation(it) },
                                    onRequestTextDialog = { origIdx, pt ->
                                        noteDraftText = ""
                                        showNoteTextDialog = origIdx to pt
                                    }
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { viewModel.selectPdfPage(cur - 2) }, enabled = cur > 0) { Text("Sebaran Sebelumnya") }
                        OutlinedButton(onClick = { viewModel.selectPdfPage(cur + 2) }, enabled = (rightIdx ?: leftIdx) < activePages.lastIndex) { Text("Sebaran Berikutnya") }
                    }
                }
            }
        }

        // Toggleable Interactive AcroForms & Attachments
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            FilterChip(
                selected = showFormsSection,
                onClick = { showFormsSection = !showFormsSection },
                label = { Text("Formulir AcroForm & Lampiran") }
            )
            FilterChip(
                selected = showMetadataExportSection,
                onClick = { showMetadataExportSection = !showMetadataExportSection },
                label = { Text("Ekspor, Watermark & Metadata") }
            )
        }

        if (showFormsSection) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Formulir Interaktif PDF", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        TextButton(onClick = { viewModel.resetAllFormFields() }) { Text("Reset Formulir") }
                    }
                    docState.pdfFormFields.forEach { field ->
                        when (field.type) {
                            PdfFormFieldType.TEXT -> OutlinedTextField(
                                value = field.value,
                                onValueChange = { viewModel.updateFormField(field.id, value = it) },
                                label = { Text(field.label) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            PdfFormFieldType.CHECKBOX -> Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().clickable {
                                    viewModel.updateFormField(field.id, checked = !field.checked)
                                }
                            ) {
                                Checkbox(checked = field.checked, onCheckedChange = { viewModel.updateFormField(field.id, checked = it) })
                                Text(field.label)
                            }
                            PdfFormFieldType.RADIO -> Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().clickable {
                                    viewModel.updateFormField(field.id, checked = !field.checked)
                                }
                            ) {
                                RadioButton(selected = field.checked, onClick = { viewModel.updateFormField(field.id, checked = !field.checked) })
                                Text(field.label)
                            }
                            PdfFormFieldType.DROPDOWN -> {
                                var expanded by remember { mutableStateOf(false) }
                                Box {
                                    OutlinedButton(onClick = { expanded = true }) {
                                        Text("${field.label}: ${field.value}")
                                    }
                                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                        field.options.forEach { opt ->
                                            DropdownMenuItem(text = { Text(opt) }, onClick = {
                                                viewModel.updateFormField(field.id, value = opt)
                                                expanded = false
                                            })
                                        }
                                    }
                                }
                            }
                        }
                    }
                    HorizontalDivider()
                    Text("Lampiran Tertanam (Attachments)", fontWeight = FontWeight.Bold)
                    docState.pdfAttachments.forEach { att ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Filled.AttachFile, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(att.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                Text("${att.mimeType} • ${att.sizeBytes} byte", style = MaterialTheme.typography.labelSmall)
                            }
                            TextButton(onClick = {
                                viewModel.showBanner("Lampiran '${att.name}' siap ditinjau (${att.previewContent.take(36)}...)")
                            }) { Text("Buka") }
                        }
                    }
                }
            }
        }

        if (showMetadataExportSection) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Properti, Watermark, Enkripsi & Ekspor PDF", fontWeight = FontWeight.Bold)
                    val m = docState.pdfMetadata
                    OutlinedTextField(
                        value = m.title,
                        onValueChange = { v -> viewModel.updatePdfMetadata { it.copy(title = v) } },
                        label = { Text("Judul Dokumen") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = m.author,
                            onValueChange = { v -> viewModel.updatePdfMetadata { it.copy(author = v) } },
                            label = { Text("Penulis") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = m.keywords,
                            onValueChange = { v -> viewModel.updatePdfMetadata { it.copy(keywords = v) } },
                            label = { Text("Kata Kunci") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = m.watermarkText,
                        onValueChange = { v -> viewModel.updatePdfMetadata { it.copy(watermarkText = v) } },
                        label = { Text("Teks Watermark (misal: RAHASIA / DRAF)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = m.aes256Password,
                        onValueChange = { v -> viewModel.updatePdfMetadata { it.copy(aes256Password = v) } },
                        label = { Text("Kunci Sandi AES-256 Opsional") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Sisipkan Nomor Halaman & Tanggal", modifier = Modifier.weight(1f))
                        Switch(checked = m.addHeaderFooterNumbers, onCheckedChange = { c ->
                            viewModel.updatePdfMetadata { it.copy(addHeaderFooterNumbers = c) }
                        })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Status Izin Cetak & Salin Teks", modifier = Modifier.weight(1f))
                        Switch(checked = m.printAllowed && m.copyAllowed, onCheckedChange = { c ->
                            viewModel.updatePdfMetadata { it.copy(printAllowed = c, copyAllowed = c) }
                        })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = "${docState.pdfExtractStart}",
                            onValueChange = { v -> viewModel.setExtractRange(v.toIntOrNull() ?: 1, docState.pdfExtractEnd) },
                            label = { Text("Dari Hal") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = "${docState.pdfExtractEnd}",
                            onValueChange = { v -> viewModel.setExtractRange(docState.pdfExtractStart, v.toIntOrNull() ?: activePages.size) },
                            label = { Text("Sampai") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(onClick = {
                            scope.launch {
                                val bytes = viewModel.buildExportPdfBytes(extractOnlyRange = true)
                                if (bytes != null) onExportPdfBytes("ekstrak_${docState.pdfName}", bytes)
                                else viewModel.showBanner("Rentang halaman tidak valid")
                            }
                        }) { Text("Ekstrak") }
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                val bytes = viewModel.buildExportPdfBytes(extractOnlyRange = false)
                                if (bytes != null) onExportPdfBytes("revisi_${docState.pdfName}", bytes)
                                else viewModel.showBanner("Gagal menyimpan berkas PDF")
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("pdf_save_new_btn")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Simpan PDF Baru (Rotasi, Anotasi & Watermark)")
                    }
                }
            }
        }
    }

    if (showSignatureDialog) {
        val tempStrokes = remember { mutableStateListOf<List<NormalizedPoint>>() }
        val activeStroke = remember { mutableStateListOf<NormalizedPoint>() }
        AlertDialog(
            onDismissRequest = { showSignatureDialog = false },
            title = { Text("Gambar Tanda Tangan Digital") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Goreskan tanda tangan di kotak berikut untuk disimpan secara lokal.", style = MaterialTheme.typography.bodySmall)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .background(Color.White, RoundedCornerShape(10.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = { off ->
                                        activeStroke.clear()
                                        activeStroke.add(NormalizedPoint((off.x / size.width).coerceIn(0f, 1f), (off.y / size.height).coerceIn(0f, 1f)))
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val off = change.position
                                        activeStroke.add(NormalizedPoint((off.x / size.width).coerceIn(0f, 1f), (off.y / size.height).coerceIn(0f, 1f)))
                                    },
                                    onDragEnd = {
                                        if (activeStroke.size >= 2) tempStrokes.add(activeStroke.toList())
                                        activeStroke.clear()
                                    }
                                )
                            }
                    ) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            fun drawStroke(pts: List<NormalizedPoint>) {
                                if (pts.size < 2) return
                                val path = Path()
                                path.moveTo(pts[0].x * size.width, pts[0].y * size.height)
                                for (i in 1 until pts.size) path.lineTo(pts[i].x * size.width, pts[i].y * size.height)
                                drawPath(path, Color(0xFF0D47A1), style = Stroke(width = 5f))
                            }
                            tempStrokes.forEach { drawStroke(it) }
                            drawStroke(activeStroke)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (tempStrokes.isNotEmpty()) viewModel.saveSignatureStrokes(tempStrokes.toList())
                    showSignatureDialog = false
                }) { Text("Simpan Lokal") }
            },
            dismissButton = {
                TextButton(onClick = { showSignatureDialog = false }) { Text("Batal") }
            }
        )
    }

    showNoteTextDialog?.let { (origPageIdx, pt) ->
        AlertDialog(
            onDismissRequest = { showNoteTextDialog = null },
            title = { Text(if (docState.pdfActiveTool == PdfAnnotationTool.STICKY_NOTE) "Catatan Tempel" else "Kotak Teks Bebas") },
            text = {
                OutlinedTextField(
                    value = noteDraftText,
                    onValueChange = { noteDraftText = it },
                    label = { Text("Isi Teks Anotasi") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (noteDraftText.isNotBlank()) {
                        viewModel.addPdfAnnotation(
                            PdfAnnotationItem(
                                pageIndex = origPageIdx,
                                tool = docState.pdfActiveTool,
                                start = pt,
                                text = noteDraftText.trim()
                            )
                        )
                    }
                    showNoteTextDialog = null
                }) { Text("Tempel") }
            },
            dismissButton = { TextButton(onClick = { showNoteTextDialog = null }) { Text("Batal") } }
        )
    }
}

@Composable
private fun InteractivePdfPageCanvas(
    bitmap: android.graphics.Bitmap?,
    pageNumberLabel: String,
    originalIndex: Int,
    activeTool: PdfAnnotationTool,
    highlightColor: PdfHighlightColor,
    highlightAlpha: Float,
    annotations: List<PdfAnnotationItem>,
    searchMatched: Boolean,
    zoomFactor: Float,
    onAddAnnotation: (PdfAnnotationItem) -> Unit,
    onRequestTextDialog: (Int, NormalizedPoint) -> Unit
) {
    val liveStroke = remember { mutableStateListOf<NormalizedPoint>() }
    var dragStart by remember { mutableStateOf<NormalizedPoint?>(null) }
    var dragEnd by remember { mutableStateOf<NormalizedPoint?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth(zoomFactor.coerceIn(0.65f, 1f))
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = if (searchMatched) 2.dp else 1.dp,
                color = if (searchMatched) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(8.dp)
            )
    ) {
        val ratio = if (bitmap != null && bitmap.height > 0) bitmap.width.toFloat() / bitmap.height.toFloat() else 0.707f
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(ratio.coerceIn(0.45f, 1.8f))
                .pointerInput(activeTool, originalIndex, highlightColor, highlightAlpha) {
                    if (activeTool == PdfAnnotationTool.STICKY_NOTE || activeTool == PdfAnnotationTool.FREE_TEXT) {
                        detectTapGestures { off ->
                            onRequestTextDialog(
                                originalIndex,
                                NormalizedPoint((off.x / size.width).coerceIn(0.05f, 0.75f), (off.y / size.height).coerceIn(0.05f, 0.9f))
                            )
                        }
                    } else if (activeTool != PdfAnnotationTool.NONE && activeTool != PdfAnnotationTool.SIGNATURE) {
                        detectDragGestures(
                            onDragStart = { off ->
                                val pt = NormalizedPoint((off.x / size.width).coerceIn(0f, 1f), (off.y / size.height).coerceIn(0f, 1f))
                                if (activeTool == PdfAnnotationTool.FREEHAND_INK) {
                                    liveStroke.clear()
                                    liveStroke.add(pt)
                                } else {
                                    dragStart = pt; dragEnd = pt
                                }
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val pt = NormalizedPoint((change.position.x / size.width).coerceIn(0f, 1f), (change.position.y / size.height).coerceIn(0f, 1f))
                                if (activeTool == PdfAnnotationTool.FREEHAND_INK) liveStroke.add(pt)
                                else dragEnd = pt
                            },
                            onDragEnd = {
                                if (activeTool == PdfAnnotationTool.FREEHAND_INK && liveStroke.size >= 2) {
                                    onAddAnnotation(PdfAnnotationItem(pageIndex = originalIndex, tool = activeTool, points = liveStroke.toList()))
                                    liveStroke.clear()
                                } else if (dragStart != null && dragEnd != null) {
                                    val alphaInt = ((highlightAlpha * 255).toInt().coerceIn(30, 220)).toLong() shl 24
                                    val baseRgb = highlightColor.argbHex and 0x00FFFFFFL
                                    onAddAnnotation(
                                        PdfAnnotationItem(
                                            pageIndex = originalIndex,
                                            tool = activeTool,
                                            start = dragStart!!,
                                            end = dragEnd!!,
                                            colorArgb = alphaInt or baseRgb,
                                            alpha = highlightAlpha
                                        )
                                    )
                                }
                                dragStart = null; dragEnd = null
                            }
                        )
                    }
                }
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = pageNumberLabel,
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.FillBounds
                )
            } else {
                Box(Modifier.matchParentSize(), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(40.dp))
                }
            }

            Canvas(modifier = Modifier.matchParentSize()) {
                annotations.forEach { ann ->
                    when (ann.tool) {
                        PdfAnnotationTool.FREEHAND_INK, PdfAnnotationTool.SIGNATURE -> if (ann.points.size >= 2) {
                            val p = Path()
                            p.moveTo(ann.points[0].x * size.width, ann.points[0].y * size.height)
                            for (i in 1 until ann.points.size) p.lineTo(ann.points[i].x * size.width, ann.points[i].y * size.height)
                            val col = if (ann.tool == PdfAnnotationTool.SIGNATURE) Color(0xFF0D47A1) else Color(0xFFD32F2F)
                            drawPath(p, col, style = Stroke(width = 4f))
                        }
                        PdfAnnotationTool.HIGHLIGHT -> {
                            val left = min(ann.start.x, ann.end.x) * size.width
                            val top = min(ann.start.y, ann.end.y) * size.height
                            val right = max(ann.start.x, ann.end.x) * size.width
                            val bottom = max(ann.start.y, ann.end.y) * size.height
                            drawRect(Color(ann.colorArgb), Offset(left, top), Size(max(12f, right - left), max(14f, bottom - top)))
                        }
                        PdfAnnotationTool.UNDERLINE, PdfAnnotationTool.STRIKETHROUGH -> {
                            val y = if (ann.tool == PdfAnnotationTool.UNDERLINE) ann.end.y * size.height else ((ann.start.y + ann.end.y) / 2f) * size.height
                            drawLine(Color(0xFFC62828), Offset(ann.start.x * size.width, y), Offset(ann.end.x * size.width, y), strokeWidth = 4f)
                        }
                        PdfAnnotationTool.REDACTION -> {
                            val left = min(ann.start.x, ann.end.x) * size.width
                            val top = min(ann.start.y, ann.end.y) * size.height
                            val right = max(ann.start.x, ann.end.x) * size.width
                            val bottom = max(ann.start.y, ann.end.y) * size.height
                            drawRect(Color.Black, Offset(left, top), Size(max(20f, right - left), max(18f, bottom - top)))
                        }
                        else -> Unit
                    }
                }
                if (liveStroke.size >= 2) {
                    val p = Path()
                    p.moveTo(liveStroke[0].x * size.width, liveStroke[0].y * size.height)
                    for (i in 1 until liveStroke.size) p.lineTo(liveStroke[i].x * size.width, liveStroke[i].y * size.height)
                    drawPath(p, Color(0xFFD32F2F), style = Stroke(width = 4f))
                }
                if (dragStart != null && dragEnd != null) {
                    val l = min(dragStart!!.x, dragEnd!!.x) * size.width
                    val t = min(dragStart!!.y, dragEnd!!.y) * size.height
                    val r = max(dragStart!!.x, dragEnd!!.x) * size.width
                    val b = max(dragStart!!.y, dragEnd!!.y) * size.height
                    drawRect(Color.Gray.copy(alpha = 0.35f), Offset(l, t), Size(max(10f, r - l), max(10f, b - t)))
                }
            }

            // Render Sticky Notes & Free Text Labels cleanly
            annotations.filter { it.tool == PdfAnnotationTool.STICKY_NOTE || it.tool == PdfAnnotationTool.FREE_TEXT }.forEach { ann ->
                Box(
                    modifier = Modifier
                        .padding(start = (ann.start.x * 220).dp, top = (ann.start.y * 240).dp)
                        .background(
                            if (ann.tool == PdfAnnotationTool.STICKY_NOTE) Color(0xFFFFF59D) else Color.White.copy(alpha = 0.9f),
                            RoundedCornerShape(6.dp)
                        )
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    Text(ann.text, style = MaterialTheme.typography.labelSmall, color = Color.Black, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(pageNumberLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (searchMatched) Text("Cocok Pencarian", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.Bold)
        }
    }
}
