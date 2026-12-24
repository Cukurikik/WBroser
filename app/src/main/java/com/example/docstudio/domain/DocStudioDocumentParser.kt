package com.example.docstudio.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

object DocStudioDocumentParser {

    fun detectEncoding(bytes: ByteArray): String {
        if (bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte()) {
            return "UTF-8 (BOM)"
        }
        if (bytes.size >= 2 && (
                (bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) ||
                    (bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte())
                )
        ) {
            return "UTF-16"
        }
        val asciiOnly = bytes.all { (it.toInt() and 0x80) == 0 }
        if (asciiOnly) return "ASCII"
        val validUtf8 = runCatching {
            val dec = Charsets.UTF_8.newDecoder()
            dec.decode(java.nio.ByteBuffer.wrap(bytes))
        }.isSuccess
        return if (validUtf8) "UTF-8" else "ISO-8859-1"
    }

    fun inferFormat(filename: String): DocFormatKind {
        val lower = filename.lowercase()
        return when {
            lower.endsWith(".md") || lower.endsWith(".markdown") -> DocFormatKind.MARKDOWN
            lower.endsWith(".rtf") -> DocFormatKind.RTF
            lower.endsWith(".xps") || lower.endsWith(".ps") || lower.endsWith(".eps") -> DocFormatKind.XPS_PS
            lower.endsWith(".json") -> DocFormatKind.JSON
            lower.endsWith(".xml") || lower.endsWith(".rss") || lower.endsWith(".atom") -> DocFormatKind.XML_RSS
            lower.endsWith(".csv") || lower.endsWith(".tsv") -> DocFormatKind.CSV
            lower.endsWith(".svg") -> DocFormatKind.SVG
            lower.endsWith(".epub") -> DocFormatKind.EPUB
            lower.endsWith(".cbz") || lower.endsWith(".cbr") -> DocFormatKind.COMIC
            lower.endsWith(".srt") || lower.endsWith(".vtt") -> DocFormatKind.SUBTITLE
            else -> DocFormatKind.PLAIN_TEXT
        }
    }

    // Markdown TOC & HTML conversion
    fun extractMarkdownToc(markdown: String): List<Pair<Int, String>> =
        markdown.lines().mapNotNull { line ->
            val trimmed = line.trim()
            when {
                trimmed.startsWith("### ") -> 3 to trimmed.removePrefix("### ").trim()
                trimmed.startsWith("## ") -> 2 to trimmed.removePrefix("## ").trim()
                trimmed.startsWith("# ") -> 1 to trimmed.removePrefix("# ").trim()
                else -> null
            }
        }

    fun markdownToStandaloneHtml(title: String, markdown: String): String {
        val body = StringBuilder()
        var inCode = false
        markdown.lines().forEach { line ->
            val t = line.trimEnd()
            if (t.trim().startsWith("```")) {
                body.append(if (inCode) "</code></pre>" else "<pre style='background:#f4f4f8;padding:12px;border-radius:8px;overflow:auto;'><code>")
                inCode = !inCode
            } else if (inCode) {
                body.append(DocStudioEngine.encodeHtmlEntities(t)).append("\n")
            } else when {
                t.startsWith("### ") -> body.append("<h3>${DocStudioEngine.encodeHtmlEntities(t.drop(4))}</h3>")
                t.startsWith("## ") -> body.append("<h2>${DocStudioEngine.encodeHtmlEntities(t.drop(3))}</h2>")
                t.startsWith("# ") -> body.append("<h1>${DocStudioEngine.encodeHtmlEntities(t.drop(2))}</h1>")
                t.trim().startsWith("- [x] ") -> body.append("<div>&#9745; ${DocStudioEngine.encodeHtmlEntities(t.trim().drop(6))}</div>")
                t.trim().startsWith("- [ ] ") -> body.append("<div>&#9744; ${DocStudioEngine.encodeHtmlEntities(t.trim().drop(6))}</div>")
                t.trim().startsWith("- ") -> body.append("<li>${DocStudioEngine.encodeHtmlEntities(t.trim().drop(2))}</li>")
                t.isBlank() -> body.append("<br/>")
                else -> {
                    val formatted = DocStudioEngine.encodeHtmlEntities(t)
                        .replace(Regex("\\*\\*(.+?)\\*\\*"), "<strong>$1</strong>")
                        .replace(Regex("`(.+?)`"), "<code>$1</code>")
                    body.append("<p>$formatted</p>")
                }
            }
        }
        return "<!doctype html><html><head><meta charset='utf-8'><title>${DocStudioEngine.encodeHtmlEntities(title)}</title>" +
            "<style>body{font-family:sans-serif;max-width:760px;margin:24px auto;line-height:1.6;padding:0 16px;}</style></head><body>$body</body></html>"
    }

    // RTF clean parser
    fun rtfToReadableText(rtf: String): String {
        return rtf
            .replace(Regex("\\{\\\\\\*\\\\[^}]+\\}"), "")
            .replace("\\par", "\n")
            .replace("\\line", "\n")
            .replace("\\tab", "\t")
            .replace(Regex("\\\\[a-zA-Z]+-?\\d* ?"), "")
            .replace("{", "")
            .replace("}", "")
            .lines()
            .map { it.trimEnd() }
            .joinToString("\n")
            .trim()
    }

    // JSON collapsible tree & formatter
    fun formatJson(raw: String, pretty: Boolean): String = runCatching {
        val t = raw.trim()
        when {
            t.startsWith("{") -> if (pretty) JSONObject(t).toString(2) else JSONObject(t).toString()
            t.startsWith("[") -> if (pretty) JSONArray(t).toString(2) else JSONArray(t).toString()
            else -> raw
        }
    }.getOrDefault(raw)

    fun buildJsonTree(raw: String, collapsedPaths: Set<String>): List<JsonTreeEntry> {
        val out = mutableListOf<JsonTreeEntry>()
        fun walk(node: Any?, path: String, key: String, depth: Int) {
            when (node) {
                is JSONObject -> {
                    val keys = node.keys().asSequence().toList()
                    out.add(JsonTreeEntry(path, key, "{...}", depth, true, keys.size))
                    if (path !in collapsedPaths) {
                        keys.forEach { k -> walk(node.opt(k), "$path.$k", k, depth + 1) }
                    }
                }
                is JSONArray -> {
                    out.add(JsonTreeEntry(path, key, "[...]", depth, true, node.length()))
                    if (path !in collapsedPaths) {
                        for (i in 0 until node.length()) {
                            walk(node.opt(i), "$path[$i]", "[$i]", depth + 1)
                        }
                    }
                }
                else -> out.add(JsonTreeEntry(path, key, node?.toString() ?: "null", depth, false, 0))
            }
        }
        runCatching {
            val t = raw.trim()
            if (t.startsWith("{")) walk(JSONObject(t), "$", "$", 0)
            else if (t.startsWith("[")) walk(JSONArray(t), "$", "$", 0)
        }
        return out
    }

    // CSV parser, sorter, filter
    fun parseCsv(raw: String, delimiter: Char): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        raw.lines().filter { it.isNotBlank() }.forEach { line ->
            val cols = mutableListOf<String>()
            val cur = StringBuilder()
            var inQuotes = false
            for (ch in line) {
                when {
                    ch == '"' -> inQuotes = !inQuotes
                    ch == delimiter && !inQuotes -> {
                        cols.add(cur.toString().trim())
                        cur.clear()
                    }
                    else -> cur.append(ch)
                }
            }
            cols.add(cur.toString().trim())
            rows.add(cols)
        }
        return rows
    }

    // EPUB parser from bytes
    fun parseEpubBytes(bytes: ByteArray): List<EpubChapterItem> {
        val chapters = mutableListOf<EpubChapterItem>()
        runCatching {
            ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val lower = entry.name.lowercase()
                    if (!entry.isDirectory && (lower.endsWith(".xhtml") || lower.endsWith(".html") || lower.endsWith(".htm"))) {
                        val html = zis.readBytes().toString(Charsets.UTF_8)
                        val title = Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                            .find(html)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }
                            ?: entry.name.substringAfterLast('/').substringBeforeLast('.')
                        val stripped = html
                            .replace(Regex("<(script|style)[^>]*>.*?</\\1>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), "")
                            .replace(Regex("<(p|div|br|h[1-6]|li)[^>]*>", RegexOption.IGNORE_CASE), "\n")
                            .replace(Regex("<[^>]+>"), "")
                            .let { DocStudioEngine.decodeHtmlEntities(it) }
                            .lines().map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n\n")
                        if (stripped.isNotBlank()) {
                            chapters.add(EpubChapterItem(title, stripped))
                        }
                    }
                    entry = zis.nextEntry
                }
            }
        }
        return if (chapters.isNotEmpty()) chapters else listOf(
            EpubChapterItem("Bab Contoh", "Berkas EPUB tidak berisi halaman XHTML yang terbaca atau terproteksi DRM.")
        )
    }

    // CBZ comic parser
    fun listCbzImages(bytes: ByteArray): List<String> {
        val names = mutableListOf<String>()
        runCatching {
            ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val lower = entry.name.lowercase()
                    if (!entry.isDirectory && (lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png") || lower.endsWith(".webp"))) {
                        names.add(entry.name)
                    }
                    entry = zis.nextEntry
                }
            }
        }
        return names.sorted()
    }

    fun loadCbzBitmap(context: Context, uri: Uri, entryName: String): Bitmap? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            ZipInputStream(stream).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (entry.name == entryName) {
                        val b = zis.readBytes()
                        return BitmapFactory.decodeByteArray(b, 0, b.size)
                    }
                    entry = zis.nextEntry
                }
                null
            }
        }
    }.getOrNull()

    // Subtitle (.srt / .vtt) parser + time-shifter
    fun parseSubtitles(raw: String): List<SubtitleCueItem> {
        val blocks = raw.replace("\r\n", "\n").split(Regex("\n\\s*\n"))
        val cues = mutableListOf<SubtitleCueItem>()
        blocks.forEachIndexed { idx, block ->
            val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
            val timeLineIdx = lines.indexOfFirst { "-->" in it }
            if (timeLineIdx >= 0) {
                val timeLine = lines[timeLineIdx]
                val parts = timeLine.split("-->")
                val startMs = parseSubTimestampMs(parts.getOrNull(0).orEmpty())
                val endMs = parseSubTimestampMs(parts.getOrNull(1).orEmpty())
                val cueNum = lines.getOrNull(0)?.toIntOrNull() ?: (idx + 1)
                val text = lines.drop(timeLineIdx + 1).joinToString("\n")
                cues.add(SubtitleCueItem(cueNum, startMs, endMs, text))
            }
        }
        return cues
    }

    fun exportShiftedSrt(cues: List<SubtitleCueItem>, shiftMs: Long): String =
        cues.joinToString("\n\n") { c ->
            val s = formatSrtTimestamp((c.startMs + shiftMs).coerceAtLeast(0L))
            val e = formatSrtTimestamp((c.endMs + shiftMs).coerceAtLeast(0L))
            "${c.index}\n$s --> $e\n${c.text}"
        }

    private fun parseSubTimestampMs(raw: String): Long {
        val clean = raw.trim().substringBefore(' ').replace('.', ',')
        val hms = clean.substringBefore(',').split(':')
        val ms = clean.substringAfter(',', "0").padEnd(3, '0').take(3).toLongOrNull() ?: 0L
        return when (hms.size) {
            3 -> ((hms[0].toLongOrNull() ?: 0) * 3600 + (hms[1].toLongOrNull() ?: 0) * 60 + (hms[2].toLongOrNull() ?: 0)) * 1000L + ms
            2 -> ((hms[0].toLongOrNull() ?: 0) * 60 + (hms[1].toLongOrNull() ?: 0)) * 1000L + ms
            else -> 0L
        }
    }

    fun formatSrtTimestamp(msTotal: Long): String {
        val ms = msTotal % 1000L
        val totalSec = msTotal / 1000L
        val sec = totalSec % 60L
        val min = (totalSec / 60L) % 60L
        val hr = totalSec / 3600L
        return String.format("%02d:%02d:%02d,%03d", hr, min, sec, ms)
    }
}
