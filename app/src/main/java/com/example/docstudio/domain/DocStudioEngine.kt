package com.example.docstudio.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintManager
import java.io.File
import java.io.FileOutputStream
import java.net.URLDecoder
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Base64
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object DocStudioEngine {

    fun ensureBuiltinSamplePdf(context: Context): File {
        val file = File(context.cacheDir, "wbroser_sample_studio.pdf")
        if (file.exists() && file.length() > 512) return file
        val doc = PdfDocument()
        val titles = listOf(
            "Sampul Dokumen WBroser Studio",
            "Bab Pertama: Ringkasan Eksekutif & Formulir",
            "Bab Kedua: Grafik Vektor & Redaksi Data",
            "Lampiran: Tabel Referensi & Tanda Tangan"
        )
        val bodies = listOf(
            listOf(
                "Dokumen ini siap dirender secara native pada resolusi tinggi.",
                "Anda dapat menggulir kontinu, membuka dua halaman seperti buku, atau mode presentasi.",
                "Gunakan bilah alat untuk mencoret, menyorot, mengisi formulir, dan mengekspor PDF."
            ),
            listOf(
                "Kata kunci pencarian contoh: anggaran, keamanan, PDF, formulir.",
                "Nomor Referensi Internal: WBR-8821-DOC (Contoh area untuk uji kotak redaksi hitam).",
                "Catatan kaki: Klik Daftar Isi di bilah samping untuk melompat antar bab secara cepat."
            ),
            listOf(
                "Pengolahan halaman mendukung rotasi sembilan puluh derajat, hapus, dan susun ulang.",
                "Aktifkan mode malam inversi atau kertas hangat sepia agar nyaman dibaca lama.",
                "Semua anotasi dan watermark dapat digabung dan disimpan menjadi berkas PDF baru."
            ),
            listOf(
                "Ringkasan akhir dokumen PDF native untuk validasi cetak N-up dan duplex.",
                "Silakan bubuhkan stempel tanda tangan digital pada area di bawah ini."
            )
        )
        val bgPaint = Paint().apply { color = Color.WHITE }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1A237E")
            textSize = 22f
            isFakeBoldText = true
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#212121")
            textSize = 14f
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E8EAF6")
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3F51B5")
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        titles.forEachIndexed { idx, t ->
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, idx + 1).create()
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas
            canvas.drawRect(0f, 0f, 595f, 842f, bgPaint)
            canvas.drawRect(36f, 40f, 559f, 108f, accentPaint)
            canvas.drawRect(36f, 40f, 559f, 108f, borderPaint)
            canvas.drawText(t, 52f, 82f, titlePaint)
            var y = 154f
            bodies[idx].forEach { line ->
                canvas.drawText(line, 44f, y, bodyPaint)
                y += 32f
            }
            canvas.drawRoundRect(RectF(44f, 300f, 550f, 410f), 12f, 12f, borderPaint)
            canvas.drawText("Area Interaktif Formulir / Anotasi — Halaman ${idx + 1}", 64f, 345f, bodyPaint)
            canvas.drawText("Kotak tanda tangan & catatan tempel tersedia di bilah alat PDF Studio.", 64f, 375f, bodyPaint)
            doc.finishPage(page)
        }
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    fun inspectPdfMetadataAndCount(context: Context, uri: Uri?): Pair<Int, File?> {
        val file = if (uri == null) {
            ensureBuiltinSamplePdf(context)
        } else {
            val tmp = File(context.cacheDir, "active_doc_view.pdf")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tmp).use { out -> input.copyTo(out) }
            } ?: return 0 to null
            tmp
        }
        return runCatching {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    renderer.pageCount to file
                }
            }
        }.getOrDefault(0 to null)
    }

    fun renderPdfPageBitmap(
        file: File,
        pageIndex: Int,
        rotationDeg: Int,
        colorFilter: PdfColorFilter,
        targetWidthPx: Int = 1080
    ): Bitmap? = runCatching {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                if (pageIndex !in 0 until renderer.pageCount) return null
                renderer.openPage(pageIndex).use { page ->
                    val scale = targetWidthPx.toFloat() / max(1, page.width)
                    val w = max(200, (page.width * scale).roundToInt())
                    val h = max(200, (page.height * scale).roundToInt())
                    val raw = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    raw.eraseColor(Color.WHITE)
                    page.render(raw, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                    val rotated = if (rotationDeg % 360 != 0) {
                        val m = Matrix().apply { postRotate(rotationDeg.toFloat()) }
                        Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true).also {
                            if (it !== raw) raw.recycle()
                        }
                    } else raw

                    if (colorFilter == PdfColorFilter.NORMAL) {
                        rotated
                    } else {
                        val out = Bitmap.createBitmap(rotated.width, rotated.height, Bitmap.Config.ARGB_8888)
                        val c = Canvas(out)
                        val cm = when (colorFilter) {
                            PdfColorFilter.DARK_INVERT -> ColorMatrix(
                                floatArrayOf(
                                    -1f, 0f, 0f, 0f, 255f,
                                    0f, -1f, 0f, 0f, 255f,
                                    0f, 0f, -1f, 0f, 255f,
                                    0f, 0f, 0f, 1f, 0f
                                )
                            )
                            PdfColorFilter.SEPIA_WARM -> ColorMatrix(
                                floatArrayOf(
                                    0.98f, 0.04f, 0.02f, 0f, 0f,
                                    0.02f, 0.92f, 0.01f, 0f, 0f,
                                    0.01f, 0.02f, 0.78f, 0f, 0f,
                                    0f, 0f, 0f, 1f, 0f
                                )
                            )
                            PdfColorFilter.NORMAL -> ColorMatrix()
                        }
                        val paint = Paint().apply { this.colorFilter = ColorMatrixColorFilter(cm) }
                        c.drawBitmap(rotated, 0f, 0f, paint)
                        rotated.recycle()
                        out
                    }
                }
            }
        }
    }.getOrNull()

    fun exportModifiedPdf(
        sourceFile: File,
        pagesMeta: List<PdfPageEditMeta>,
        annotations: List<PdfAnnotationItem>,
        formFields: List<PdfFormFieldEntry>,
        metadata: PdfMetadataInfo,
        extractRange: IntRange? = null
    ): ByteArray? = runCatching {
        val activePages = pagesMeta.filter { !it.deleted }.let { list ->
            if (extractRange == null) list else list.filterIndexed { i, _ -> (i + 1) in extractRange }
        }
        if (activePages.isEmpty()) return null

        val outDoc = PdfDocument()
        ParcelFileDescriptor.open(sourceFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                activePages.forEachIndexed { outIdx, meta ->
                    if (meta.originalIndex in 0 until renderer.pageCount) {
                        val bmp = renderPdfPageBitmap(
                            file = sourceFile,
                            pageIndex = meta.originalIndex,
                            rotationDeg = meta.rotationDegrees,
                            colorFilter = PdfColorFilter.NORMAL,
                            targetWidthPx = 900
                        ) ?: return@forEachIndexed
                        val info = PdfDocument.PageInfo.Builder(bmp.width, bmp.height, outIdx + 1).create()
                        val page = outDoc.startPage(info)
                        val canvas = page.canvas
                        canvas.drawBitmap(bmp, 0f, 0f, null)

                        // Render annotations & redactions directly onto exported PDF page
                        annotations.filter { it.pageIndex == meta.originalIndex }.forEach { ann ->
                            drawAnnotationOnCanvas(canvas, ann, bmp.width.toFloat(), bmp.height.toFloat())
                        }

                        // Render filled AcroForm values
                        val formPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.parseColor("#0D47A1")
                            textSize = 18f
                        }
                        var fy = bmp.height * 0.45f
                        formFields.filter { it.pageIndex == meta.originalIndex }.forEach { f ->
                            val line = if (f.type == PdfFormFieldType.CHECKBOX || f.type == PdfFormFieldType.RADIO) {
                                "${f.label}: ${if (f.checked) "[X]" else "[ ]"}"
                            } else {
                                "${f.label}: ${f.value}"
                            }
                            if (f.value.isNotBlank() || f.checked) {
                                canvas.drawText(line, 56f, fy, formPaint)
                                fy += 24f
                            }
                        }

                        // Watermark
                        if (metadata.watermarkText.isNotBlank()) {
                            val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = Color.argb(65, 180, 28, 28)
                                textSize = bmp.width * 0.09f
                                textAlign = Paint.Align.CENTER
                                isFakeBoldText = true
                            }
                            canvas.save()
                            canvas.rotate(-32f, bmp.width / 2f, bmp.height / 2f)
                            canvas.drawText(metadata.watermarkText.uppercase(), bmp.width / 2f, bmp.height / 2f, wmPaint)
                            canvas.restore()
                        }

                        // Header & footer numbering
                        if (metadata.addHeaderFooterNumbers) {
                            val hfPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = Color.DKGRAY
                                textSize = 14f
                            }
                            val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
                            canvas.drawText(metadata.title.ifBlank { "Dokumen" }, 36f, 24f, hfPaint)
                            canvas.drawText(
                                "Hal ${outIdx + 1} dari ${activePages.size} • $dateStr",
                                36f,
                                bmp.height - 18f,
                                hfPaint
                            )
                        }

                        outDoc.finishPage(page)
                        bmp.recycle()
                    }
                }
            }
        }
        val baos = java.io.ByteArrayOutputStream()
        outDoc.writeTo(baos)
        outDoc.close()
        baos.toByteArray()
    }.getOrNull()

    private fun drawAnnotationOnCanvas(canvas: Canvas, ann: PdfAnnotationItem, w: Float, h: Float) {
        when (ann.tool) {
            PdfAnnotationTool.FREEHAND_INK, PdfAnnotationTool.SIGNATURE -> {
                if (ann.points.size >= 2) {
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = if (ann.tool == PdfAnnotationTool.SIGNATURE) Color.parseColor("#0D47A1") else Color.parseColor("#D32F2F")
                        strokeWidth = 4f
                        style = Paint.Style.STROKE
                        strokeCap = Paint.Cap.ROUND
                    }
                    for (i in 0 until ann.points.lastIndex) {
                        canvas.drawLine(
                            ann.points[i].x * w, ann.points[i].y * h,
                            ann.points[i + 1].x * w, ann.points[i + 1].y * h, p
                        )
                    }
                }
            }
            PdfAnnotationTool.HIGHLIGHT -> {
                val p = Paint().apply { color = ann.colorArgb.toInt() }
                canvas.drawRect(
                    min(ann.start.x, ann.end.x) * w, min(ann.start.y, ann.end.y) * h,
                    max(ann.start.x, ann.end.x) * w, max(ann.start.y, ann.end.y) * h, p
                )
            }
            PdfAnnotationTool.UNDERLINE, PdfAnnotationTool.STRIKETHROUGH -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#C62828")
                    strokeWidth = 3f
                }
                val y = if (ann.tool == PdfAnnotationTool.UNDERLINE) ann.end.y * h else ((ann.start.y + ann.end.y) / 2f) * h
                canvas.drawLine(ann.start.x * w, y, ann.end.x * w, y, p)
            }
            PdfAnnotationTool.REDACTION -> {
                val p = Paint().apply { color = Color.BLACK; style = Paint.Style.FILL }
                canvas.drawRect(
                    min(ann.start.x, ann.end.x) * w, min(ann.start.y, ann.end.y) * h,
                    max(ann.start.x, ann.end.x) * w, max(ann.start.y, ann.end.y) * h, p
                )
            }
            PdfAnnotationTool.FREE_TEXT, PdfAnnotationTool.STICKY_NOTE -> {
                val bg = Paint().apply {
                    color = if (ann.tool == PdfAnnotationTool.STICKY_NOTE) Color.parseColor("#FFF59D") else Color.argb(220, 255, 255, 255)
                }
                val tx = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; textSize = 18f }
                val x = ann.start.x * w
                val y = ann.start.y * h
                canvas.drawRoundRect(RectF(x, y - 24f, x + 260f, y + 18f), 8f, 8f, bg)
                canvas.drawText(ann.text.take(42), x + 10f, y + 4f, tx)
            }
            PdfAnnotationTool.NONE -> Unit
        }
    }

    fun dispatchSystemPrintJob(
        context: Context,
        jobName: String,
        adapter: PrintDocumentAdapter,
        settings: PrintProSettings
    ): Boolean {
        val pm = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return false
        val baseMedia = when (settings.paperSize) {
            PrintProPaperSize.A4 -> PrintAttributes.MediaSize.ISO_A4
            PrintProPaperSize.A3 -> PrintAttributes.MediaSize.ISO_A3
            PrintProPaperSize.A5 -> PrintAttributes.MediaSize.ISO_A5
            PrintProPaperSize.LETTER -> PrintAttributes.MediaSize.NA_LETTER
            PrintProPaperSize.LEGAL -> PrintAttributes.MediaSize.NA_LEGAL
            PrintProPaperSize.TABLOID -> PrintAttributes.MediaSize.NA_TABLOID
            PrintProPaperSize.FOLIO_F4 -> PrintAttributes.MediaSize.NA_FOOLSCAP
            PrintProPaperSize.B5 -> PrintAttributes.MediaSize.ISO_B5
        }
        val media = if (settings.landscape) baseMedia.asLandscape() else baseMedia.asPortrait()
        val colorMode = if (settings.grayscale) PrintAttributes.COLOR_MODE_MONOCHROME else PrintAttributes.COLOR_MODE_COLOR
        val res = PrintAttributes.Resolution(
            "wbroser_dpi",
            settings.dpiPreset.label,
            settings.dpiPreset.dpi,
            settings.dpiPreset.dpi
        )
        val attrsBuilder = PrintAttributes.Builder()
            .setMediaSize(media)
            .setColorMode(colorMode)
            .setResolution(res)
            .setMinMargins(
                PrintAttributes.Margins(
                    settings.marginLeftDp * 39,
                    settings.marginTopDp * 39,
                    settings.marginRightDp * 39,
                    settings.marginBottomDp * 39
                )
            )
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            val duplex = when (settings.duplexMode) {
                PrintDuplexMode.OFF -> PrintAttributes.DUPLEX_MODE_NONE
                PrintDuplexMode.LONG_EDGE -> PrintAttributes.DUPLEX_MODE_LONG_EDGE
                PrintDuplexMode.SHORT_EDGE -> PrintAttributes.DUPLEX_MODE_SHORT_EDGE
            }
            attrsBuilder.setDuplexMode(duplex)
        }
        pm.print(jobName, adapter, attrsBuilder.build())
        return true
    }

    fun parsePageRangeExpr(expr: String, totalPages: Int): List<Int> {
        if (totalPages <= 0) return emptyList()
        val clean = expr.trim().lowercase()
        if (clean.isBlank() || clean == "semua" || clean == "all") return (1..totalPages).toList()
        if (clean == "ganjil" || clean == "odd") return (1..totalPages).filter { it % 2 == 1 }
        if (clean == "genap" || clean == "even") return (1..totalPages).filter { it % 2 == 0 }
        val set = linkedSetOf<Int>()
        clean.split(',').forEach { part ->
            val t = part.trim()
            if ('-' in t) {
                val a = t.substringBefore('-').trim().toIntOrNull()
                val b = t.substringAfter('-').trim().toIntOrNull()
                if (a != null && b != null) {
                    for (p in min(a, b)..max(a, b)) if (p in 1..totalPages) set.add(p)
                }
            } else {
                t.toIntOrNull()?.takeIf { it in 1..totalPages }?.let { set.add(it) }
            }
        }
        return if (set.isEmpty()) (1..totalPages).toList() else set.toList()
    }

    // Web selection / clean article / Markdown / ASCII table / textarea find-replace JS helpers
    fun buildCleanArticleExportHtmlJs(cleanArticle: Boolean): String = if (cleanArticle) {
        """
        (function(){
          var art=document.querySelector('article,main,[role="main"]')||document.body;
          var clone=art.cloneNode(true);
          clone.querySelectorAll('nav,aside,footer,script,style,.ads,.comments,[class*="banner"],[class*="comment"]').forEach(function(e){e.remove();});
          return '<!doctype html><html><head><meta charset="utf-8"><style>body{font-family:Georgia,serif;max-width:720px;margin:24px auto;line-height:1.65;color:#111;padding:0 16px;}img{max-width:100%;height:auto;}</style></head><body><h1>'+document.title+'</h1><p><small>'+location.href+'</small></p><hr/>'+clone.innerHTML+'</body></html>';
        })();
        """.trimIndent()
    } else {
        "document.documentElement.outerHTML;"
    }

    fun buildSelectionActionJs(mode: String): String = when (mode) {
        "PLAIN" -> "window.getSelection ? String(window.getSelection().toString()) : '';"
        "QUOTE" -> """
            (function(){
              var t=(window.getSelection?window.getSelection().toString():'').trim();
              if(!t) return '';
              return '"'+t+'"\n— Sumber: '+location.href;
            })();
        """.trimIndent()
        "MARKDOWN" -> """
            (function(){
              var sel=window.getSelection();
              if(!sel||sel.rangeCount===0) return '';
              var div=document.createElement('div');
              div.appendChild(sel.getRangeAt(0).cloneContents());
              div.querySelectorAll('strong,b').forEach(function(e){e.textContent='**'+e.textContent+'**';});
              div.querySelectorAll('em,i').forEach(function(e){e.textContent='*'+e.textContent+'*';});
              div.querySelectorAll('a[href]').forEach(function(e){e.textContent='['+e.textContent+']('+e.href+')';});
              div.querySelectorAll('li').forEach(function(e){e.textContent='- '+e.textContent+'\n';});
              return (div.innerText||div.textContent||'').trim();
            })();
        """.trimIndent()
        "ASCII_TABLE" -> """
            (function(){
              var sel=window.getSelection();
              var node=sel&&sel.anchorNode?(sel.anchorNode.nodeType===1?sel.anchorNode:sel.anchorNode.parentElement):null;
              var tbl=node?node.closest('table'):document.querySelector('table');
              if(!tbl) return 'Tidak ada tabel HTML ditemukan pada halaman/sorotan.';
              var rows=[];
              tbl.querySelectorAll('tr').forEach(function(tr){
                var cells=[];
                tr.querySelectorAll('th,td').forEach(function(td){cells.push((td.innerText||'').replace(/\s+/g,' ').trim());});
                if(cells.length) rows.push(cells);
              });
              if(!rows.length) return '';
              var cols=Math.max.apply(null,rows.map(function(r){return r.length;}));
              var widths=new Array(cols).fill(3);
              rows.forEach(function(r){for(var i=0;i<cols;i++){widths[i]=Math.max(widths[i],(r[i]||'').length);}});
              var sep='+'+widths.map(function(w){return '-'.repeat(w+2);}).join('+')+'+';
              var out=[sep];
              rows.forEach(function(r,idx){
                var line='|'+widths.map(function(w,i){var s=r[i]||'';return ' '+s+' '.repeat(w-s.length+1);}).join('|')+'|';
                out.push(line);
                if(idx===0) out.push(sep);
              });
              out.push(sep);
              return out.join('\n');
            })();
        """.trimIndent()
        "PRINT_SELECTION_CSS" -> """
            (function(){
              var sel=window.getSelection();
              var t=sel?sel.toString().trim():'';
              if(!t) return false;
              var div=document.createElement('div');
              div.appendChild(sel.getRangeAt(0).cloneContents());
              document.body.innerHTML='<div style="padding:24px;font-family:sans-serif;line-height:1.6;">'+div.innerHTML+'</div>';
              return true;
            })();
        """.trimIndent()
        else -> "''"
    }

    fun buildTextareaFindReplaceJs(find: String, replace: String): String {
        val f = find.replace("\\", "\\\\").replace("'", "\\'")
        val r = replace.replace("\\", "\\\\").replace("'", "\\'")
        return """
            (function(){
              if(!'$f') return 0;
              var count=0;
              document.querySelectorAll('textarea,input[type="text"]').forEach(function(el){
                if(el.value && el.value.indexOf('$f')>=0){
                  var parts=el.value.split('$f');
                  count += parts.length - 1;
                  el.value = parts.join('$r');
                  el.dispatchEvent(new Event('input',{bubbles:true}));
                }
              });
              return count;
            })();
        """.trimIndent()
    }

    // Text & Dev Utilities
    fun computeCounters(text: String): TextUtilityCounters {
        val trimmed = text.trim()
        val words = if (trimmed.isEmpty()) 0 else trimmed.split(Regex("\\s+")).size
        val charsWith = text.length
        val charsWithout = text.count { !it.isWhitespace() }
        val lines = if (text.isEmpty()) 0 else text.lines().size
        val mins = max(1, (words + 199) / 200)
        return TextUtilityCounters(words, charsWith, charsWithout, lines, mins)
    }

    fun convertCase(text: String, target: TextCaseTarget): String = when (target) {
        TextCaseTarget.UPPER -> text.uppercase()
        TextCaseTarget.LOWER -> text.lowercase()
        TextCaseTarget.TITLE -> text.split(Regex("\\s+")).joinToString(" ") { w ->
            w.lowercase().replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }
        TextCaseTarget.CAMEL -> {
            val parts = text.trim().split(Regex("[\\s_-]+")).filter { it.isNotEmpty() }
            parts.mapIndexed { idx, w ->
                val lower = w.lowercase()
                if (idx == 0) lower else lower.replaceFirstChar { it.titlecase() }
            }.joinToString("")
        }
    }

    fun sortLines(text: String, ascending: Boolean, deduplicate: Boolean): String {
        var lines = text.lines()
        if (deduplicate) lines = lines.distinct()
        lines = if (ascending) lines.sorted() else lines.sortedDescending()
        return lines.joinToString("\n")
    }

    fun normalizeSmartQuotes(text: String, toStraight: Boolean): String = if (toStraight) {
        text.replace('“', '"').replace('”', '"').replace('‘', '\'').replace('’', '\'')
    } else {
        text.replace(Regex("\"(.*?)\""), "“$1”").replace(Regex("'(.*?)'"), "‘$1’")
    }

    fun applyMultiCursorLineEdit(text: String, prefix: String, suffix: String): String =
        text.lines().joinToString("\n") { "$prefix$it$suffix" }

    fun encodeUrl(input: String): String = runCatching { URLEncoder.encode(input, "UTF-8") }.getOrDefault(input)
    fun decodeUrl(input: String): String = runCatching { URLDecoder.decode(input, "UTF-8") }.getOrDefault(input)

    fun encodeHtmlEntities(input: String): String = input
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;")

    fun decodeHtmlEntities(input: String): String = input
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&amp;", "&")

    fun decodeJwtLocally(token: String): Pair<String, String> {
        val parts = token.trim().split('.')
        if (parts.size < 2) return "Format JWT tidak valid" to ""
        fun decodePart(p: String): String = runCatching {
            val padded = p.replace('-', '+').replace('_', '/').let {
                val rem = it.length % 4
                if (rem == 0) it else it + "=".repeat(4 - rem)
            }
            String(Base64.getDecoder().decode(padded), Charsets.UTF_8)
        }.getOrElse { "Gagal mendekode Base64URL: ${it.message}" }
        return decodePart(parts[0]) to decodePart(parts[1])
    }

    fun testRegex(pattern: String, sample: String): List<String> = runCatching {
        Regex(pattern).findAll(sample).map { it.value }.toList()
    }.getOrElse { listOf("Pola Regex tidak valid: ${it.message}") }

    fun computeLineDiff(left: String, right: String): List<DiffLineEntry> {
        val a = left.lines()
        val b = right.lines()
        val maxLen = max(a.size, b.size)
        val out = mutableListOf<DiffLineEntry>()
        for (i in 0 until maxLen) {
            val la = a.getOrNull(i)
            val rb = b.getOrNull(i)
            when {
                la == rb && la != null -> out.add(DiffLineEntry('=', la))
                else -> {
                    if (la != null) out.add(DiffLineEntry('-', la))
                    if (rb != null) out.add(DiffLineEntry('+', rb))
                }
            }
        }
        return out
    }

    fun convertUnixTimestamp(input: String): String {
        val clean = input.trim()
        val numeric = clean.toLongOrNull()
        return if (numeric != null) {
            val millis = if (numeric < 10_000_000_000L) numeric * 1000L else numeric
            val fmtUtc = SimpleDateFormat("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val fmtWib = SimpleDateFormat("yyyy-MM-dd HH:mm:ss 'WIB'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("Asia/Jakarta")
            }
            "${fmtWib.format(Date(millis))}\n${fmtUtc.format(Date(millis))}"
        } else {
            val parsed = runCatching {
                SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).parse(clean)?.time
            }.getOrNull()
            if (parsed != null) "Epoch detik: ${parsed / 1000L}" else "Masukkan epoch detik atau yyyy-MM-dd HH:mm:ss"
        }
    }

    fun describeCronExpression(expr: String): String {
        val parts = expr.trim().split(Regex("\\s+"))
        if (parts.size < 5) return "Format cron membutuhkan lima bidang: menit jam tanggal bulan hari"
        val (minP, hourP, domP, monP, dowP) = parts
        val minDesc = if (minP == "*") "setiap menit" else if (minP.startsWith("*/")) "setiap ${minP.drop(2)} menit" else "menit ke-$minP"
        val hourDesc = if (hourP == "*") "setiap jam" else "pukul $hourP"
        val dowDesc = when (dowP) {
            "*" -> "setiap hari"
            "1-5" -> "Senin sampai Jumat"
            "0,6", "6,0" -> "akhir pekan"
            else -> "hari ($dowP)"
        }
        val domDesc = if (domP == "*") "" else ", tanggal $domP"
        val monDesc = if (monP == "*") "" else ", bulan $monP"
        return "Dijalankan $hourDesc ($minDesc), $dowDesc$domDesc$monDesc."
    }

    fun convertColorFormats(hexInput: String): ColorConversionResult? = runCatching {
        val normalized = if (hexInput.trim().startsWith("#")) hexInput.trim() else "#${hexInput.trim()}"
        val colorInt = Color.parseColor(normalized)
        val r = Color.red(colorInt)
        val g = Color.green(colorInt)
        val b = Color.blue(colorInt)
        val hsv = FloatArray(3)
        Color.RGBToHSV(r, g, b, hsv)
        val rf = r / 255f; val gf = g / 255f; val bf = b / 255f
        val maxC = max(rf, max(gf, bf))
        val minC = min(rf, min(gf, bf))
        val l = (maxC + minC) / 2f
        val d = maxC - minC
        val s = if (d == 0f) 0f else d / (1f - kotlin.math.abs(2f * l - 1f))
        val k = 1f - maxC
        val c = if (k >= 0.999f) 0f else (1f - rf - k) / (1f - k)
        val m = if (k >= 0.999f) 0f else (1f - gf - k) / (1f - k)
        val y = if (k >= 0.999f) 0f else (1f - bf - k) / (1f - k)
        ColorConversionResult(
            hex = String.format("#%02X%02X%02X", r, g, b),
            rgb = "rgb($r, $g, $b)",
            hsl = "hsl(${hsv[0].roundToInt()}°, ${(s * 100).roundToInt()}%, ${(l * 100).roundToInt()}%)",
            cmyk = "cmyk(${(c * 100).roundToInt()}%, ${(m * 100).roundToInt()}%, ${(y * 100).roundToInt()}%, ${(k * 100).roundToInt()}%)",
            argb = colorInt
        )
    }.getOrNull()

    fun generateLoremIpsum(paragraphs: Int): String {
        val bank = listOf(
            "Lorem ipsum dolor sit amet, consectetur adipiscing elit. Sed do eiusmod tempor incididunt ut labore et dolore magna aliqua.",
            "Ut enim ad minim veniam, quis nostrud exercitation ullamco laboris nisi ut aliquip ex ea commodo consequat.",
            "Duis aute irure dolor in reprehenderit in voluptate velit esse cillum dolore eu fugiat nulla pariatur.",
            "Excepteur sint occaecat cupidatat non proident, sunt in culpa qui officia deserunt mollit anim id est laborum."
        )
        return (0 until paragraphs.coerceIn(1, 8)).joinToString("\n\n") { i ->
            "${bank[i % bank.size]} ${bank[(i + 1) % bank.size]}"
        }
    }

    fun generateUuidV4(): String = UUID.randomUUID().toString()
}
