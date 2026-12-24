package com.example.docstudio.domain

import android.graphics.Bitmap
import java.util.UUID

enum class PdfViewLayout(val label: String) {
    CONTINUOUS("Gulir Kontinu"),
    SINGLE_PAGE("Halaman Tunggal"),
    TWO_PAGE_SPREAD("Dua Halaman (Buku)")
}

enum class PdfZoomFitMode(val label: String) {
    FIT_WIDTH("Pas Lebar"),
    FIT_PAGE("Pas Halaman"),
    CUSTOM("Kustom")
}

enum class PdfColorFilter(val label: String) {
    NORMAL("Normal"),
    DARK_INVERT("Mode Gelap Inversi"),
    SEPIA_WARM("Kertas Hangat Sepia")
}

enum class PdfAnnotationTool(val label: String) {
    NONE("Navigasi"),
    FREEHAND_INK("Pena / Coretan"),
    HIGHLIGHT("Stabilo Teks"),
    UNDERLINE("Garis Bawah"),
    STRIKETHROUGH("Coretan Teks"),
    STICKY_NOTE("Catatan Tempel"),
    FREE_TEXT("Kotak Teks Bebas"),
    SIGNATURE("Stempel Tanda Tangan"),
    REDACTION("Redaksi Hitam Permanen")
}

enum class PdfHighlightColor(val label: String, val argbHex: Long) {
    YELLOW("Kuning", 0x77FFE042),
    GREEN("Hijau", 0x7766BB6A),
    PINK("Merah Muda", 0x77EC407A),
    BLUE("Biru", 0x7742A5F5)
}

data class NormalizedPoint(val x: Float, val y: Float)

data class PdfAnnotationItem(
    val id: String = UUID.randomUUID().toString(),
    val pageIndex: Int,
    val tool: PdfAnnotationTool,
    val points: List<NormalizedPoint> = emptyList(),
    val start: NormalizedPoint = NormalizedPoint(0.15f, 0.2f),
    val end: NormalizedPoint = NormalizedPoint(0.65f, 0.26f),
    val text: String = "",
    val colorArgb: Long = 0x77FFE042,
    val alpha: Float = 0.55f
)

enum class PdfFormFieldType { TEXT, CHECKBOX, RADIO, DROPDOWN }

data class PdfFormFieldEntry(
    val id: String,
    val pageIndex: Int,
    val label: String,
    val type: PdfFormFieldType,
    val value: String = "",
    val checked: Boolean = false,
    val options: List<String> = emptyList()
)

data class PdfOutlineNode(
    val title: String,
    val pageIndex: Int,
    val depth: Int = 0
)

data class PdfEmbeddedAttachment(
    val name: String,
    val mimeType: String,
    val sizeBytes: Long,
    val previewContent: String
)

data class PdfPageEditMeta(
    val originalIndex: Int,
    val rotationDegrees: Int = 0,
    val deleted: Boolean = false
)

data class PdfMetadataInfo(
    val title: String = "Dokumen WBroser",
    val author: String = "Pengguna",
    val subject: String = "",
    val keywords: String = "",
    val printAllowed: Boolean = true,
    val copyAllowed: Boolean = true,
    val aes256Password: String = "",
    val watermarkText: String = "",
    val addHeaderFooterNumbers: Boolean = false
)

enum class PrintProPaperSize(val label: String, val widthMm: Int, val heightMm: Int) {
    A4("A4", 210, 297),
    A3("A3", 297, 420),
    A5("A5", 148, 210),
    LETTER("Letter", 216, 279),
    LEGAL("Legal", 216, 356),
    TABLOID("Tabloid", 279, 432),
    FOLIO_F4("Folio / F4", 215, 330),
    B5("B5", 176, 250)
}

enum class PrintDuplexMode(val label: String) {
    OFF("Satu Sisi"),
    LONG_EDGE("Bolak-Balik Tepi Panjang"),
    SHORT_EDGE("Bolak-Balik Tepi Pendek")
}

enum class PrintDpiPreset(val label: String, val dpi: Int) {
    DRAFT("Draft (150 DPI)", 150),
    NORMAL("Normal (300 DPI)", 300),
    HIGH("Tinggi (600 DPI)", 600)
}

data class PrintProSettings(
    val paperSize: PrintProPaperSize = PrintProPaperSize.A4,
    val landscape: Boolean = false,
    val pageRangeExpr: String = "semua",
    val pagesPerSheetNup: Int = 1,
    val duplexMode: PrintDuplexMode = PrintDuplexMode.OFF,
    val collate: Boolean = true,
    val scalePercent: Int = 100,
    val marginTopDp: Int = 16,
    val marginBottomDp: Int = 16,
    val marginLeftDp: Int = 16,
    val marginRightDp: Int = 16,
    val showBrowserHeaderFooter: Boolean = true,
    val selectionOnly: Boolean = false,
    val grayscale: Boolean = false,
    val dpiPreset: PrintDpiPreset = PrintDpiPreset.NORMAL,
    val cleanArticleMode: Boolean = false,
    val singleLongPdfMode: Boolean = false
)

enum class PlainTextMonoFont(val label: String) {
    SYSTEM_MONO("Sistem Monospace"),
    JETBRAINS_STYLE("JetBrains Mono"),
    CONSOLAS_STYLE("Consolas"),
    COURIER_STYLE("Courier")
}

data class PlainTextViewerSettings(
    val wordWrap: Boolean = true,
    val tabWidth: Int = 4,
    val fontChoice: PlainTextMonoFont = PlainTextMonoFont.JETBRAINS_STYLE,
    val showLineNumbers: Boolean = true,
    val showWhitespaceSymbols: Boolean = false
)

enum class DocFormatKind(val label: String) {
    MARKDOWN("Markdown"),
    PLAIN_TEXT("Teks Polos / Log"),
    RTF("Rich Text (.rtf)"),
    XPS_PS("XPS / PostScript"),
    JSON("JSON Tree"),
    XML_RSS("XML / RSS"),
    CSV("Tabel CSV"),
    SVG("Vektor SVG"),
    EPUB("Buku Digital EPUB"),
    COMIC("Komik CBZ / CBR"),
    SUBTITLE("Subtitle SRT / VTT")
}

data class EpubChapterItem(
    val title: String,
    val bodyText: String
)

data class SubtitleCueItem(
    val index: Int,
    val startMs: Long,
    val endMs: Long,
    val text: String
)

data class JsonTreeEntry(
    val path: String,
    val key: String,
    val previewValue: String,
    val depth: Int,
    val isContainer: Boolean,
    val childCount: Int
)

data class DocReaderState(
    val filename: String = "catatan_sampel.md",
    val format: DocFormatKind = DocFormatKind.MARKDOWN,
    val rawContent: String = "",
    val detectedEncoding: String = "UTF-8",
    val plainTextSettings: PlainTextViewerSettings = PlainTextViewerSettings(),
    val jsonPretty: Boolean = true,
    val collapsedJsonPaths: Set<String> = emptySet(),
    val csvDelimiter: Char = ',',
    val csvSortColumn: Int = -1,
    val csvSortAscending: Boolean = true,
    val csvFilterQuery: String = "",
    val svgShowSource: Boolean = false,
    val svgCheckerboard: Boolean = true,
    val epubChapters: List<EpubChapterItem> = emptyList(),
    val epubCurrentChapter: Int = 0,
    val epubFontSizeSp: Int = 16,
    val epubMarginDp: Int = 16,
    val epubBookmarkedChapters: Set<Int> = emptySet(),
    val comicPageNames: List<String> = emptyList(),
    val comicCurrentPage: Int = 0,
    val comicRtlMangaMode: Boolean = false,
    val comicWebtoonVertical: Boolean = false,
    val comicDoublePageFit: Boolean = false,
    val subtitleCues: List<SubtitleCueItem> = emptyList(),
    val subtitleShiftMs: Long = 0L
)

enum class TextCaseTarget(val label: String) {
    UPPER("UPPERCASE"),
    LOWER("lowercase"),
    TITLE("Title Case"),
    CAMEL("camelCase")
}

data class TextUtilityCounters(
    val words: Int = 0,
    val charsWithSpaces: Int = 0,
    val charsWithoutSpaces: Int = 0,
    val lines: Int = 0,
    val estimatedMinutes: Int = 1
)

data class DiffLineEntry(
    val kind: Char, // '=', '+', '-'
    val line: String
)

data class ColorConversionResult(
    val hex: String,
    val rgb: String,
    val hsl: String,
    val cmyk: String,
    val argb: Int
)

data class TextDevUtilityState(
    val scratchpad: String = "Halo WBroser!\nBaris kedua contoh teks.\nBaris kedua contoh teks.\n\"Tanda kutip lengkung“ untuk diuji.",
    val multiCursorPrefix: String = "• ",
    val multiCursorSuffix: String = "",
    val findQuery: String = "",
    val replaceQuery: String = "",
    val urlToolInput: String = "https://contoh.id/cari?q=dokumen pdf & teks",
    val urlToolOutput: String = "",
    val htmlEntityInput: String = "<div class=\"kartu\">Teks & Simbol > 0</div>",
    val htmlEntityOutput: String = "",
    val jwtTokenInput: String = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjM0NTY3ODkwIiwibmFtZSI6IlBlbmdndW5hIFdCcm9zZXIiLCJpYXQiOjE3MzUwMDAwMDB9.tanda_tangan_lokal",
    val jwtDecodedHeader: String = "",
    val jwtDecodedPayload: String = "",
    val regexPattern: String = "\\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}\\b",
    val regexSample: String = "Hubungi admin@contoh.id atau tim.dev@wbroser.org hari ini.",
    val regexMatches: List<String> = emptyList(),
    val diffLeft: String = "baris satu\nbaris lama\nbaris tiga",
    val diffRight: String = "baris satu\nbaris baru diperbaiki\nbaris tiga\nbaris tambahan",
    val diffResults: List<DiffLineEntry> = emptyList(),
    val generatedUuid: String = UUID.randomUUID().toString(),
    val unixTimestampInput: String = (System.currentTimeMillis() / 1000L).toString(),
    val unixDateOutput: String = "",
    val cronInput: String = "0 9 * * 1-5",
    val cronDescription: String = "",
    val colorInput: String = "#1E88E5",
    val colorResult: ColorConversionResult? = null,
    val loremParagraphCount: Int = 2,
    val loremOutput: String = ""
)

data class DocStudioUiState(
    val pdfName: String = "Panduan_Dokumen_WBroser.pdf",
    val pdfUriKey: String = "builtin_sample",
    val pdfPageCount: Int = 0,
    val pdfCurrentPage: Int = 0,
    val pdfLayout: PdfViewLayout = PdfViewLayout.CONTINUOUS,
    val pdfCoverOffset: Boolean = false,
    val pdfZoomMode: PdfZoomFitMode = PdfZoomFitMode.FIT_WIDTH,
    val pdfZoomFactor: Float = 1f,
    val pdfColorFilter: PdfColorFilter = PdfColorFilter.NORMAL,
    val pdfPresentationFullscreen: Boolean = false,
    val pdfShowOutlineSidebar: Boolean = false,
    val pdfShowThumbnailSidebar: Boolean = false,
    val pdfSearchQuery: String = "",
    val pdfMatchedPages: List<Int> = emptyList(),
    val pdfActiveTool: PdfAnnotationTool = PdfAnnotationTool.NONE,
    val pdfHighlightColor: PdfHighlightColor = PdfHighlightColor.YELLOW,
    val pdfHighlightAlpha: Float = 0.55f,
    val pdfPagesMeta: List<PdfPageEditMeta> = emptyList(),
    val pdfOutline: List<PdfOutlineNode> = emptyList(),
    val pdfAnnotations: List<PdfAnnotationItem> = emptyList(),
    val pdfFormFields: List<PdfFormFieldEntry> = emptyList(),
    val pdfAttachments: List<PdfEmbeddedAttachment> = emptyList(),
    val pdfMetadata: PdfMetadataInfo = PdfMetadataInfo(),
    val pdfSavedSignatureStrokes: List<List<NormalizedPoint>> = emptyList(),
    val pdfLastPageMemory: Map<String, Int> = emptyMap(),
    val pdfExtractStart: Int = 1,
    val pdfExtractEnd: Int = 1,
    val printSettings: PrintProSettings = PrintProSettings(),
    val printSpoolerStatus: String? = null,
    val docReader: DocReaderState = DocReaderState(),
    val textUtils: TextDevUtilityState = TextDevUtilityState(),
    val statusBanner: String? = null
)

data class RenderedPdfPageCacheKey(
    val uriKey: String,
    val pageIndex: Int,
    val rotationDeg: Int,
    val colorFilter: PdfColorFilter
)
