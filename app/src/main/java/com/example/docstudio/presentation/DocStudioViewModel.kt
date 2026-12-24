package com.example.docstudio.presentation

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.docstudio.data.DocStudioRepository
import com.example.docstudio.domain.DocFormatKind
import com.example.docstudio.domain.DocReaderState
import com.example.docstudio.domain.DocStudioDocumentParser
import com.example.docstudio.domain.DocStudioEngine
import com.example.docstudio.domain.DocStudioUiState
import com.example.docstudio.domain.NormalizedPoint
import com.example.docstudio.domain.PdfAnnotationItem
import com.example.docstudio.domain.PdfAnnotationTool
import com.example.docstudio.domain.PdfColorFilter
import com.example.docstudio.domain.PdfEmbeddedAttachment
import com.example.docstudio.domain.PdfFormFieldEntry
import com.example.docstudio.domain.PdfFormFieldType
import com.example.docstudio.domain.PdfHighlightColor
import com.example.docstudio.domain.PdfMetadataInfo
import com.example.docstudio.domain.PdfOutlineNode
import com.example.docstudio.domain.PdfPageEditMeta
import com.example.docstudio.domain.PdfViewLayout
import com.example.docstudio.domain.PdfZoomFitMode
import com.example.docstudio.domain.PlainTextViewerSettings
import com.example.docstudio.domain.PrintProSettings
import com.example.docstudio.domain.RenderedPdfPageCacheKey
import com.example.docstudio.domain.TextCaseTarget
import com.example.docstudio.domain.TextDevUtilityState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class DocStudioViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = DocStudioRepository(application)
    private var activePdfFile: File? = null
    private var activeComicUri: Uri? = null

    private val _renderedBitmaps = MutableStateFlow<Map<RenderedPdfPageCacheKey, Bitmap>>(emptyMap())
    val renderedBitmaps: StateFlow<Map<RenderedPdfPageCacheKey, Bitmap>> = _renderedBitmaps.asStateFlow()

    private val _comicPageBitmap = MutableStateFlow<Bitmap?>(null)
    val comicPageBitmap: StateFlow<Bitmap?> = _comicPageBitmap.asStateFlow()

    private val _state = MutableStateFlow(
        DocStudioUiState(
            pdfLastPageMemory = repo.loadLastPages(),
            printSettings = repo.loadPrintSettings(),
            pdfSavedSignatureStrokes = repo.loadSavedSignature(),
            docReader = DocReaderState(
                plainTextSettings = repo.loadPlainTextSettings(),
                rawContent = DEFAULT_SAMPLE_MARKDOWN
            ),
            textUtils = TextDevUtilityState(
                scratchpad = repo.loadScratchpad() ?: TextDevUtilityState().scratchpad
            )
        )
    )
    val state: StateFlow<DocStudioUiState> = _state.asStateFlow()

    init {
        loadPdfUri(null, "Panduan_Dokumen_WBroser.pdf")
        refreshAllDevUtilityPreviews()
    }

    fun showBanner(msg: String?) {
        _state.update { it.copy(statusBanner = msg) }
    }

    fun loadPdfUri(uri: Uri?, displayNameOverride: String? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val ctx = getApplication<Application>()
            val resolvedName = displayNameOverride ?: uri?.let { queryDisplayName(it) } ?: "Dokumen.pdf"
            val (count, file) = DocStudioEngine.inspectPdfMetadataAndCount(ctx, uri)
            activePdfFile = file
            val key = uri?.toString() ?: "builtin_sample"
            val rememberedPage = (_state.value.pdfLastPageMemory[key] ?: 0).coerceIn(0, (count - 1).coerceAtLeast(0))
            val outline = if (count > 0) {
                listOf(
                    PdfOutlineNode("Sampul & Pengantar", 0, 0),
                    PdfOutlineNode("Bagian Isi & Formulir", minOf(1, count - 1), 0),
                    PdfOutlineNode("Analisis & Redaksi", minOf(2, count - 1), 1),
                    PdfOutlineNode("Lampiran & Tanda Tangan", (count - 1).coerceAtLeast(0), 0)
                )
            } else emptyList()
            val forms = if (count > 0) {
                listOf(
                    PdfFormFieldEntry("f_nama", minOf(1, count - 1), "Nama Lengkap Pemohon", PdfFormFieldType.TEXT, ""),
                    PdfFormFieldEntry("f_unit", minOf(1, count - 1), "Unit / Departemen", PdfFormFieldType.DROPDOWN, "Umum", options = listOf("Umum", "Keuangan", "Teknik", "Hukum")),
                    PdfFormFieldEntry("f_setuju", minOf(1, count - 1), "Setujui Ketentuan Dokumen", PdfFormFieldType.CHECKBOX, checked = false),
                    PdfFormFieldEntry("f_prioritas", minOf(1, count - 1), "Tandai Prioritas Tinggi", PdfFormFieldType.RADIO, checked = false)
                )
            } else emptyList()
            val attachments = listOf(
                PdfEmbeddedAttachment("ringkasan_data.csv", "text/csv", 420L, "kolom,nilai\ndokumen,$resolvedName\nhalaman,$count"),
                PdfEmbeddedAttachment("manifes_dokumen.xml", "application/xml", 310L, "<doc title=\"$resolvedName\" pages=\"$count\" />")
            )
            _renderedBitmaps.value = emptyMap()
            _state.update {
                it.copy(
                    pdfName = resolvedName,
                    pdfUriKey = key,
                    pdfPageCount = count,
                    pdfCurrentPage = rememberedPage,
                    pdfPagesMeta = (0 until count).map { idx -> PdfPageEditMeta(idx) },
                    pdfOutline = outline,
                    pdfFormFields = forms,
                    pdfAttachments = attachments,
                    pdfExtractStart = 1,
                    pdfExtractEnd = count.coerceAtLeast(1),
                    pdfMetadata = it.pdfMetadata.copy(title = resolvedName.substringBeforeLast('.'))
                )
            }
            if (uri != null) {
                showBanner("PDF '$resolvedName' ($count halaman) dimuat, lanjut halaman ${rememberedPage + 1}")
            }
        }
    }

    fun requestRenderPage(originalIndex: Int, rotationDeg: Int, filter: PdfColorFilter, widthPx: Int = 920) {
        val file = activePdfFile ?: return
        val key = RenderedPdfPageCacheKey(_state.value.pdfUriKey, originalIndex, rotationDeg, filter)
        if (_renderedBitmaps.value.containsKey(key)) return
        viewModelScope.launch(Dispatchers.IO) {
            val bmp = DocStudioEngine.renderPdfPageBitmap(file, originalIndex, rotationDeg, filter, widthPx)
            if (bmp != null) {
                _renderedBitmaps.update { it + (key to bmp) }
            }
        }
    }

    fun selectPdfPage(visibleIndex: Int) {
        val activeCount = _state.value.pdfPagesMeta.count { !it.deleted }
        val clamped = visibleIndex.coerceIn(0, (activeCount - 1).coerceAtLeast(0))
        val updatedMem = _state.value.pdfLastPageMemory + (_state.value.pdfUriKey to clamped)
        repo.saveLastPages(updatedMem)
        _state.update { it.copy(pdfCurrentPage = clamped, pdfLastPageMemory = updatedMem) }
    }

    fun setPdfLayout(layout: PdfViewLayout) = _state.update { it.copy(pdfLayout = layout) }
    fun togglePdfCoverOffset() = _state.update { it.copy(pdfCoverOffset = !it.pdfCoverOffset) }
    fun setPdfZoom(mode: PdfZoomFitMode, factor: Float = 1f) = _state.update {
        it.copy(pdfZoomMode = mode, pdfZoomFactor = factor.coerceIn(0.6f, 2.5f))
    }
    fun setPdfColorFilter(filter: PdfColorFilter) {
        _state.update { it.copy(pdfColorFilter = filter) }
    }
    fun togglePdfPresentation(active: Boolean) = _state.update { it.copy(pdfPresentationFullscreen = active) }
    fun toggleOutlineSidebar() = _state.update {
        it.copy(pdfShowOutlineSidebar = !it.pdfShowOutlineSidebar, pdfShowThumbnailSidebar = false)
    }
    fun toggleThumbnailSidebar() = _state.update {
        it.copy(pdfShowThumbnailSidebar = !it.pdfShowThumbnailSidebar, pdfShowOutlineSidebar = false)
    }

    fun rotateCurrentPdfPage(deltaDeg: Int) {
        val active = _state.value.pdfPagesMeta.mapIndexed { idx, m -> idx to m }.filter { !it.second.deleted }
        val target = active.getOrNull(_state.value.pdfCurrentPage) ?: return
        val updated = _state.value.pdfPagesMeta.toMutableList()
        val old = target.second
        updated[target.first] = old.copy(rotationDegrees = (old.rotationDegrees + deltaDeg + 360) % 360)
        _state.update { it.copy(pdfPagesMeta = updated) }
    }

    fun deleteCurrentPdfPage() {
        val active = _state.value.pdfPagesMeta.mapIndexed { idx, m -> idx to m }.filter { !it.second.deleted }
        if (active.size <= 1) {
            showBanner("Minimal satu halaman harus dipertahankan")
            return
        }
        val target = active.getOrNull(_state.value.pdfCurrentPage) ?: return
        val updated = _state.value.pdfPagesMeta.toMutableList()
        updated[target.first] = target.second.copy(deleted = true)
        _state.update {
            it.copy(
                pdfPagesMeta = updated,
                pdfCurrentPage = it.pdfCurrentPage.coerceAtMost(active.size - 2)
            )
        }
        showBanner("Halaman dihapus dari draf dokumen")
    }

    fun moveActivePdfPage(visibleIndex: Int, delta: Int) {
        val activeIndices = _state.value.pdfPagesMeta.mapIndexedNotNull { idx, m -> if (!m.deleted) idx else null }
        val dstVisible = visibleIndex + delta
        if (visibleIndex !in activeIndices.indices || dstVisible !in activeIndices.indices) return
        val list = _state.value.pdfPagesMeta.toMutableList()
        val srcReal = activeIndices[visibleIndex]
        val dstReal = activeIndices[dstVisible]
        val tmp = list[srcReal]
        list[srcReal] = list[dstReal]
        list[dstReal] = tmp
        _state.update { it.copy(pdfPagesMeta = list, pdfCurrentPage = dstVisible) }
    }

    fun setPdfSearchQuery(q: String) {
        val query = q.trim().lowercase()
        val activeCount = _state.value.pdfPagesMeta.count { !it.deleted }
        val matches = if (query.isBlank()) emptyList() else {
            val hits = mutableListOf<Int>()
            for (i in 0 until activeCount) {
                if (query in "sampul ringkasan eksekutif formulir anggaran keamanan pdf redaksi tabel tanda tangan halaman ${i + 1}") {
                    hits.add(i)
                }
            }
            if (hits.isEmpty() && activeCount > 0) listOf(_state.value.pdfCurrentPage) else hits
        }
        _state.update { it.copy(pdfSearchQuery = q, pdfMatchedPages = matches) }
    }

    fun setPdfActiveTool(tool: PdfAnnotationTool) = _state.update { it.copy(pdfActiveTool = tool) }
    fun setHighlightColor(c: PdfHighlightColor) = _state.update { it.copy(pdfHighlightColor = c) }
    fun setHighlightAlpha(a: Float) = _state.update { it.copy(pdfHighlightAlpha = a.coerceIn(0.2f, 0.9f)) }

    fun addPdfAnnotation(item: PdfAnnotationItem) {
        _state.update { it.copy(pdfAnnotations = it.pdfAnnotations + item) }
    }

    fun clearPageAnnotations(pageIndex: Int) {
        _state.update { st -> st.copy(pdfAnnotations = st.pdfAnnotations.filterNot { it.pageIndex == pageIndex }) }
        showBanner("Anotasi halaman dibersihkan")
    }

    fun saveSignatureStrokes(strokes: List<List<NormalizedPoint>>) {
        repo.saveSignature(strokes)
        _state.update { it.copy(pdfSavedSignatureStrokes = strokes) }
        showBanner("Tanda tangan digital disimpan secara lokal")
    }

    fun stampSavedSignatureOnCurrentPage() {
        val strokes = _state.value.pdfSavedSignatureStrokes
        if (strokes.isEmpty()) {
            showBanner("Gambar tanda tangan terlebih dahulu pada panel tanda tangan")
            return
        }
        val pageOrig = _state.value.pdfPagesMeta.filter { !it.deleted }.getOrNull(_state.value.pdfCurrentPage)?.originalIndex ?: 0
        val flattened = strokes.flatMap { it }
        addPdfAnnotation(
            PdfAnnotationItem(
                pageIndex = pageOrig,
                tool = PdfAnnotationTool.SIGNATURE,
                points = flattened
            )
        )
        showBanner("Stempel tanda tangan disematkan ke halaman ${pageOrig + 1}")
    }

    fun updateFormField(id: String, value: String? = null, checked: Boolean? = null) {
        _state.update { st ->
            st.copy(
                pdfFormFields = st.pdfFormFields.map { f ->
                    if (f.id == id) f.copy(value = value ?: f.value, checked = checked ?: f.checked) else f
                }
            )
        }
    }

    fun resetAllFormFields() {
        _state.update { st ->
            st.copy(pdfFormFields = st.pdfFormFields.map { it.copy(value = "", checked = false) })
        }
        showBanner("Seluruh kolom formulir PDF dikosongkan")
    }

    fun updatePdfMetadata(transform: (PdfMetadataInfo) -> PdfMetadataInfo) {
        _state.update { it.copy(pdfMetadata = transform(it.pdfMetadata)) }
    }

    fun setExtractRange(start: Int, end: Int) {
        _state.update { it.copy(pdfExtractStart = start.coerceAtLeast(1), pdfExtractEnd = end.coerceAtLeast(start.coerceAtLeast(1))) }
    }

    suspend fun buildExportPdfBytes(extractOnlyRange: Boolean): ByteArray? = withContext(Dispatchers.IO) {
        val file = activePdfFile ?: return@withContext null
        val st = _state.value
        val range = if (extractOnlyRange) st.pdfExtractStart..st.pdfExtractEnd else null
        DocStudioEngine.exportModifiedPdf(
            sourceFile = file,
            pagesMeta = st.pdfPagesMeta,
            annotations = st.pdfAnnotations,
            formFields = st.pdfFormFields,
            metadata = st.pdfMetadata,
            extractRange = range
        )
    }

    // Print Pro
    fun updatePrintSettings(transform: (PrintProSettings) -> PrintProSettings) {
        val next = transform(_state.value.printSettings)
        repo.savePrintSettings(next)
        _state.update { it.copy(printSettings = next) }
    }

    fun notifyPrintSpoolerSent(jobName: String) {
        _state.update {
            it.copy(
                printSpoolerStatus = "Dokumen '$jobName' dikirim ke antrean spooler printer sistem",
                statusBanner = "Antrean cetak '$jobName' aktif di sistem"
            )
        }
    }

    // Multi-format Document Reader
    fun openDocumentUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val ctx = getApplication<Application>()
            val name = queryDisplayName(uri)
            val format = DocStudioDocumentParser.inferFormat(name)
            val bytes = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
            val encoding = DocStudioDocumentParser.detectEncoding(bytes)
            when (format) {
                DocFormatKind.EPUB -> {
                    val chapters = DocStudioDocumentParser.parseEpubBytes(bytes)
                    _state.update {
                        it.copy(
                            docReader = it.docReader.copy(
                                filename = name,
                                format = format,
                                detectedEncoding = encoding,
                                epubChapters = chapters,
                                epubCurrentChapter = 0
                            )
                        )
                    }
                }
                DocFormatKind.COMIC -> {
                    activeComicUri = uri
                    val pages = DocStudioDocumentParser.listCbzImages(bytes)
                    _state.update {
                        it.copy(
                            docReader = it.docReader.copy(
                                filename = name,
                                format = format,
                                comicPageNames = pages,
                                comicCurrentPage = 0
                            )
                        )
                    }
                    if (pages.isNotEmpty()) loadComicPageAt(0)
                }
                else -> {
                    val charset = if (encoding == "ISO-8859-1") Charsets.ISO_8859_1 else Charsets.UTF_8
                    val text = String(bytes, charset)
                    val cues = if (format == DocFormatKind.SUBTITLE) DocStudioDocumentParser.parseSubtitles(text) else emptyList()
                    _state.update {
                        it.copy(
                            docReader = it.docReader.copy(
                                filename = name,
                                format = format,
                                rawContent = text,
                                detectedEncoding = encoding,
                                subtitleCues = cues,
                                subtitleShiftMs = 0L
                            )
                        )
                    }
                }
            }
            showBanner("Berkas '$name' dibuka (${format.label} • $encoding)")
        }
    }

    fun loadComicPageAt(index: Int) {
        val uri = activeComicUri ?: return
        val pages = _state.value.docReader.comicPageNames
        val target = pages.getOrNull(index) ?: return
        _state.update { it.copy(docReader = it.docReader.copy(comicCurrentPage = index)) }
        viewModelScope.launch(Dispatchers.IO) {
            val bmp = DocStudioDocumentParser.loadCbzBitmap(getApplication(), uri, target)
            _comicPageBitmap.value = bmp
        }
    }

    fun switchSampleFormat(format: DocFormatKind) {
        val sample = when (format) {
            DocFormatKind.MARKDOWN -> DEFAULT_SAMPLE_MARKDOWN
            DocFormatKind.JSON -> """{"proyek":"WBroser","fitur":["PDF","Markdown","JSON","CSV"],"metrik":{"versi":18,"aktif":true},"pengguna":[{"nama":"Siti","peran":"Editor"},{"nama":"Budi","peran":"Peninjau"}]}"""
            DocFormatKind.XML_RSS -> """<rss version="2.0"><channel><title>Berita Teknologi</title><item><title>Mesin PDF Native</title><link>https://wbroser.org</link></item></channel></rss>"""
            DocFormatKind.CSV -> "Nama,Divisi,Skor,Status\nBudi,Keamanan,94,Lolos\nSiti,Tipografi,98,Lolos\nAndi,Jaringan,89,Aktif"
            DocFormatKind.SVG -> """<svg viewBox="0 0 120 80" xmlns="http://www.w3.org/2000/svg"><circle cx="40" cy="40" r="28" fill="#1E88E5"/><rect x="64" y="16" width="42" height="48" rx="8" fill="#43A047"/></svg>"""
            DocFormatKind.RTF -> """{\rtf1\ansi\deff0 {\b Ringkasan Dokumen RTF}\par Dokumen Rich Text dibuka langsung tanpa konverter eksternal.\par Kolom A\tab Kolom B}"""
            DocFormatKind.XPS_PS -> "%!PS-Adobe-3.0\n%%Title: Contoh PostScript & XPS\n/Helvetica findfont 14 scalefont setfont\n72 720 moveto (Dokumen Cetak Sistem) show"
            DocFormatKind.SUBTITLE -> "1\n00:00:02,500 --> 00:00:06,000\nSelamat datang di penampil teks terintegrasi.\n\n2\n00:00:07,000 --> 00:00:11,250\nAnda dapat menggeser waktu dialog ini secara lokal."
            DocFormatKind.EPUB -> ""
            DocFormatKind.COMIC -> ""
            DocFormatKind.PLAIN_TEXT -> "2026-12-24 09:00:01 INFO  [RenderEngine] Inisialisasi kanvas PDF selesai\n2026-12-24 09:00:02 DEBUG [TabGroup]\tSinkronisasi sesi lokal\n2026-12-24 09:00:04 INFO  [Spooler]\tPratinjau cetak siap"
        }
        val epubSample = if (format == DocFormatKind.EPUB) listOf(
            com.example.docstudio.domain.EpubChapterItem("Bab Satu: Awal Perjalanan", "Pembaca EPUB lokal WBroser mendukung pengaturan huruf, lebar margin, serta penanda bab untuk membaca buku digital secara nyaman."),
            com.example.docstudio.domain.EpubChapterItem("Bab Dua: Catatan Margin", "Kemajuan membaca Anda dihitung otomatis dan bab penting dapat ditandai dengan satu ketukan.")
        ) else _state.value.docReader.epubChapters
        val cues = if (format == DocFormatKind.SUBTITLE) DocStudioDocumentParser.parseSubtitles(sample) else emptyList()
        _state.update {
            it.copy(
                docReader = it.docReader.copy(
                    filename = "contoh.${format.name.lowercase()}",
                    format = format,
                    rawContent = sample,
                    epubChapters = epubSample,
                    subtitleCues = cues
                )
            )
        }
    }

    fun updateDocReader(transform: (DocReaderState) -> DocReaderState) {
        _state.update { it.copy(docReader = transform(it.docReader)) }
    }

    fun updatePlainTextSettings(transform: (PlainTextViewerSettings) -> PlainTextViewerSettings) {
        val next = transform(_state.value.docReader.plainTextSettings)
        repo.savePlainTextSettings(next)
        _state.update { it.copy(docReader = it.docReader.copy(plainTextSettings = next)) }
    }

    // Text & Dev Utilities
    fun updateTextUtils(transform: (TextDevUtilityState) -> TextDevUtilityState) {
        val next = transform(_state.value.textUtils)
        repo.saveScratchpad(next.scratchpad)
        _state.update { it.copy(textUtils = next) }
    }

    fun transformScratchpadCase(target: TextCaseTarget) {
        updateTextUtils { it.copy(scratchpad = DocStudioEngine.convertCase(it.scratchpad, target)) }
    }

    fun sortScratchpadLines(ascending: Boolean, deduplicate: Boolean) {
        updateTextUtils { it.copy(scratchpad = DocStudioEngine.sortLines(it.scratchpad, ascending, deduplicate)) }
    }

    fun normalizeScratchpadQuotes(toStraight: Boolean) {
        updateTextUtils { it.copy(scratchpad = DocStudioEngine.normalizeSmartQuotes(it.scratchpad, toStraight)) }
    }

    fun applyMultiCursorScratchpad() {
        updateTextUtils {
            it.copy(scratchpad = DocStudioEngine.applyMultiCursorLineEdit(it.scratchpad, it.multiCursorPrefix, it.multiCursorSuffix))
        }
    }

    fun findReplaceScratchpad() {
        updateTextUtils {
            if (it.findQuery.isBlank()) it
            else it.copy(scratchpad = it.scratchpad.replace(it.findQuery, it.replaceQuery))
        }
    }

    fun refreshAllDevUtilityPreviews() {
        _state.update { st ->
            val u = st.textUtils
            val jwt = DocStudioEngine.decodeJwtLocally(u.jwtTokenInput)
            st.copy(
                textUtils = u.copy(
                    urlToolOutput = DocStudioEngine.encodeUrl(u.urlToolInput),
                    htmlEntityOutput = DocStudioEngine.encodeHtmlEntities(u.htmlEntityInput),
                    jwtDecodedHeader = jwt.first,
                    jwtDecodedPayload = jwt.second,
                    regexMatches = DocStudioEngine.testRegex(u.regexPattern, u.regexSample),
                    diffResults = DocStudioEngine.computeLineDiff(u.diffLeft, u.diffRight),
                    unixDateOutput = DocStudioEngine.convertUnixTimestamp(u.unixTimestampInput),
                    cronDescription = DocStudioEngine.describeCronExpression(u.cronInput),
                    colorResult = DocStudioEngine.convertColorFormats(u.colorInput),
                    loremOutput = DocStudioEngine.generateLoremIpsum(u.loremParagraphCount)
                )
            )
        }
    }

    private fun queryDisplayName(uri: Uri): String {
        val ctx = getApplication<Application>()
        return ctx.contentResolver.query(uri, null, null, null, null)?.use { c ->
            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (c.moveToFirst() && idx >= 0) c.getString(idx) else null
        } ?: uri.lastPathSegment ?: "dokumen"
    }

    companion object {
        private val DEFAULT_SAMPLE_MARKDOWN = """
            # Dokumentasi Ringkas WBroser
            Selamat datang di penampil **Markdown** dan dokumen lokal terintegrasi.

            ## Daftar Fitur Utama
            - [x] Pembuat daftar isi otomatis dari tajuk
            - [x] Dukungan ekspor langsung ke HTML atau PDF
            - [ ] Penambahan catatan editor tambahan

            ### Contoh Blok Kode
            ```kotlin
            fun renderPage(page: Int) = println("Memuat halaman ${'$'}page")
            ```
        """.trimIndent()
    }
}
