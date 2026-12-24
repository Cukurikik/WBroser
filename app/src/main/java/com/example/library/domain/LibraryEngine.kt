package com.example.library.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import com.example.data.HistoryEntry
import com.example.util.SmartOmniboxEngine
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.File
import java.io.FileOutputStream
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.zip.ZipFile

/**
 * Pure domain & IO helper engine for Batch 5 (Features 401-500):
 * - Bookmark tree, duplicates, dead-link live HTTP probing, HTML/JSON import-export, shareable HTML folder
 * - RSS / Atom XML & OPML parsing
 * - History timeline, domain grouping, topic journeys, 7x24 heatmap, CSV/JSON export
 * - Download categorization, extension fixer, disk free check, SHA-256 checksum, ZIP archive preview, WebP->PNG/JPG converter
 */
object LibraryEngine {

    fun sortBookmarks(list: List<RichBookmark>, mode: BookmarkSortMode): List<RichBookmark> {
        return when (mode) {
            BookmarkSortMode.ALPHABETICAL -> list.sortedWith(compareBy<RichBookmark> { !it.isSeparator }.thenBy { it.title.lowercase() })
            BookmarkSortMode.DATE_ADDED -> list.sortedByDescending { it.createdAt }
            BookmarkSortMode.VISIT_FREQUENCY -> list.sortedByDescending { it.visitCount }
        }
    }

    fun filterSmartFolder(all: List<RichBookmark>, smart: SmartBookmarkFolder): List<RichBookmark> {
        return all.filter { b ->
            !b.isDeletedTrash && !b.isSeparator &&
                (smart.tagFilter == null || b.tags.any { it.equals(smart.tagFilter, ignoreCase = true) }) &&
                (smart.domainFilter == null || b.url.contains(smart.domainFilter, ignoreCase = true))
        }
    }

    fun findDuplicates(all: List<RichBookmark>): List<List<RichBookmark>> {
        return all.filter { !it.isDeletedTrash && !it.isSeparator }
            .groupBy { it.url.trim().trimEnd('/').lowercase() }
            .values
            .filter { it.size > 1 }
    }

    fun checkUrlAliveBlocking(url: String): Boolean {
        if (!url.startsWith("http")) return true
        return runCatching {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "HEAD"
                connectTimeout = 5000
                readTimeout = 5000
                instanceFollowRedirects = true
            }
            val code = conn.responseCode
            conn.disconnect()
            code in 200..399
        }.getOrDefault(false)
    }

    fun exportBookmarksHtml(bookmarks: List<RichBookmark>, folderName: String = "WBroser Bookmarks"): String {
        val sb = StringBuilder()
        sb.appendLine("<!DOCTYPE NETSCAPE-Bookmark-file-1>")
        sb.appendLine("<META HTTP-EQUIV=\"Content-Type\" CONTENT=\"text/html; charset=UTF-8\">")
        sb.appendLine("<TITLE>$folderName</TITLE>")
        sb.appendLine("<H1>$folderName</H1>")
        sb.appendLine("<DL><p>")
        bookmarks.filter { !it.isDeletedTrash && !it.isSeparator }.forEach { b ->
            sb.appendLine("  <DT><A HREF=\"${b.url}\" ADD_DATE=\"${b.createdAt / 1000}\">${b.title}</A>")
            if (b.notes.isNotBlank()) {
                sb.appendLine("  <DD>${b.notes}")
            }
        }
        sb.appendLine("</DL><p>")
        return sb.toString()
    }

    fun importBookmarksHtmlOrJson(raw: String): List<RichBookmark> {
        val trimmed = raw.trim()
        if (trimmed.startsWith("[") || trimmed.startsWith("{")) {
            return runCatching {
                val arr = if (trimmed.startsWith("[")) JSONArray(trimmed) else JSONObject(trimmed).getJSONArray("bookmarks")
                (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    val url = o.optString("url")
                    if (url.isBlank()) return@mapNotNull null
                    RichBookmark(
                        title = o.optString("title", url),
                        url = url,
                        notes = o.optString("notes", ""),
                        nickname = o.optString("nickname", "")
                    )
                }
            }.getOrDefault(emptyList())
        }
        val regex = Regex("<A[^>]+HREF=\"([^\"]+)\"[^>]*>([^<]*)</A>", RegexOption.IGNORE_CASE)
        return regex.findAll(trimmed).map { m ->
            RichBookmark(
                title = m.groupValues[2].ifBlank { m.groupValues[1] },
                url = m.groupValues[1]
            )
        }.toList()
    }

    // ---- RSS / Atom & OPML (418–419) ----

    fun fetchAndParseFeedBlocking(source: RssFeedSource): List<RssArticleItem> {
        val xml = runCatching {
            val conn = (URL(source.feedUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 7000
                readTimeout = 7000
                setRequestProperty("User-Agent", "WBroser/1.0")
            }
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }.also { conn.disconnect() }
        }.getOrNull() ?: return emptyList()

        return parseRssOrAtomXml(xml, source)
    }

    fun parseRssOrAtomXml(xml: String, source: RssFeedSource): List<RssArticleItem> {
        val items = mutableListOf<RssArticleItem>()
        runCatching {
            val parser = XmlPullParserFactory.newInstance().newPullParser()
            parser.setInput(StringReader(xml))
            var event = parser.eventType
            var insideItem = false
            var title = ""
            var link = ""
            var summary = ""
            var pubDate = ""
            while (event != XmlPullParser.END_DOCUMENT && items.size < 25) {
                val tag = parser.name?.lowercase().orEmpty()
                when (event) {
                    XmlPullParser.START_TAG -> {
                        if (tag == "item" || tag == "entry") {
                            insideItem = true; title = ""; link = ""; summary = ""; pubDate = ""
                        } else if (insideItem) {
                            when (tag) {
                                "title" -> title = parser.nextText().trim()
                                "link" -> {
                                    val href = parser.getAttributeValue(null, "href")
                                    link = href?.takeIf { it.isNotBlank() } ?: runCatching { parser.nextText().trim() }.getOrDefault("")
                                }
                                "description", "summary", "content" -> {
                                    summary = parser.nextText().replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ").trim().take(180)
                                }
                                "pubdate", "updated", "published" -> pubDate = parser.nextText().trim().take(22)
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        if ((tag == "item" || tag == "entry") && insideItem) {
                            if (title.isNotBlank() && link.isNotBlank()) {
                                items.add(RssArticleItem(source.id, source.title, title, link, summary, pubDate))
                            }
                            insideItem = false
                        }
                    }
                }
                event = parser.next()
            }
        }
        return items
    }

    fun exportOpml(feeds: List<RssFeedSource>): String {
        val sb = StringBuilder()
        sb.appendLine("<?xml version=\"1.0\" encoding=\"UTF-8\"?>")
        sb.appendLine("<opml version=\"2.0\"><head><title>WBroser Feeds</title></head><body>")
        feeds.forEach { f ->
            sb.appendLine("  <outline text=\"${f.title}\" title=\"${f.title}\" type=\"rss\" xmlUrl=\"${f.feedUrl}\" />")
        }
        sb.appendLine("</body></opml>")
        return sb.toString()
    }

    fun importOpml(raw: String): List<RssFeedSource> {
        val regex = Regex("<outline[^>]+xmlUrl=\"([^\"]+)\"[^>]*>", RegexOption.IGNORE_CASE)
        val titleRegex = Regex("(?:title|text)=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
        return regex.findAll(raw).map { m ->
            val url = m.groupValues[1]
            val t = titleRegex.find(m.value)?.groupValues?.get(1) ?: SmartOmniboxEngine.extractHost(url)
            RssFeedSource(title = t, feedUrl = url)
        }.toList()
    }

    // ---- History Analytics, Timeline, Topics & Export (426–439, 487) ----

    fun groupHistoryTimeline(entries: List<HistoryEntry>): Map<String, List<HistoryEntry>> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val startToday = cal.timeInMillis
        val startYesterday = startToday - 86_400_000L
        val startWeek = startToday - 7L * 86_400_000L
        return entries.groupBy { h ->
            when {
                h.visitedAt >= startToday -> "Hari Ini"
                h.visitedAt >= startYesterday -> "Kemarin"
                h.visitedAt >= startWeek -> "Minggu Ini"
                else -> "Lebih Lama"
            }
        }
    }

    fun inferTopic(entry: HistoryEntry): String {
        val text = "${entry.title} ${entry.url}".lowercase()
        return when {
            listOf("github", "stackoverflow", "developer", "kotlin", "docs", "api").any { text.contains(it) } -> "Pengembangan & Kode"
            listOf("youtube", "spotify", "twitch", "music", "video").any { text.contains(it) } -> "Media & Hiburan"
            listOf("tokopedia", "shopee", "amazon", "harga", "beli").any { text.contains(it) } -> "Belanja & Produk"
            listOf("wikipedia", "scholar", "arxiv", "berita", "news").any { text.contains(it) } -> "Riset & Berita"
            else -> "Penjelajahan Umum"
        }
    }

    fun buildHourlyHeatmap(entries: List<HistoryEntry>): List<Int> {
        val buckets = IntArray(24)
        val cal = Calendar.getInstance()
        entries.forEach { e ->
            cal.timeInMillis = e.visitedAt
            val h = cal.get(Calendar.HOUR_OF_DAY).coerceIn(0, 23)
            buckets[h]++
        }
        return buckets.toList()
    }

    fun exportHistoryCsv(entries: List<HistoryEntry>): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        val sb = StringBuilder("Waktu,Judul,URL\n")
        entries.forEach { e ->
            val t = e.title.replace("\"", "\"\"")
            val u = e.url.replace("\"", "\"\"")
            sb.appendLine("\"${fmt.format(Date(e.visitedAt))}\",\"$t\",\"$u\"")
        }
        return sb.toString()
    }

    // ---- Download Helpers (447, 449, 465, 466, 468, 469, 478, 493) ----

    fun categorizeFilename(filename: String): DownloadCategory {
        val ext = filename.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "pdf", "doc", "docx", "txt", "md", "csv", "xlsx", "pptx", "epub" -> DownloadCategory.DOCUMENTS
            "png", "jpg", "jpeg", "webp", "gif", "svg", "avif" -> DownloadCategory.IMAGES
            "mp4", "mkv", "webm", "mov", "avi" -> DownloadCategory.VIDEOS
            "mp3", "wav", "ogg", "flac", "m4a", "aac" -> DownloadCategory.AUDIO
            "zip", "rar", "7z", "tar", "gz", "apk" -> DownloadCategory.ARCHIVES
            else -> DownloadCategory.OTHER
        }
    }

    fun fixMissingExtension(filename: String, mimeType: String?): String {
        if (filename.contains('.') && filename.substringAfterLast('.').length in 1..6) return filename
        val ext = when {
            mimeType?.contains("pdf", true) == true -> "pdf"
            mimeType?.contains("png", true) == true -> "png"
            mimeType?.contains("jpeg", true) == true || mimeType?.contains("jpg", true) == true -> "jpg"
            mimeType?.contains("webp", true) == true -> "webp"
            mimeType?.contains("mp4", true) == true -> "mp4"
            mimeType?.contains("zip", true) == true -> "zip"
            mimeType?.contains("html", true) == true -> "html"
            else -> "bin"
        }
        return "$filename.$ext"
    }

    fun applyFilenameTemplate(template: String, rawName: String, domain: String): String {
        val dateStr = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
        val base = rawName.substringBeforeLast('.', rawName)
        val ext = rawName.substringAfterLast('.', "")
        val replaced = template
            .replace("{tanggal}", dateStr)
            .replace("{domain}", domain.ifBlank { "web" })
            .replace("{namafile}", base)
        return if (ext.isNotBlank() && !replaced.endsWith(".$ext", true)) "$replaced.$ext" else replaced
    }

    fun ensureUniqueFile(dir: File, filename: String, autoRename: Boolean): File {
        var candidate = File(dir, filename)
        if (!autoRename || !candidate.exists()) return candidate
        val base = filename.substringBeforeLast('.', filename)
        val ext = filename.substringAfterLast('.', "")
        var idx = 1
        while (candidate.exists() && idx < 500) {
            val nextName = if (ext.isNotBlank()) "$base ($idx).$ext" else "$base ($idx)"
            candidate = File(dir, nextName)
            idx++
        }
        return candidate
    }

    fun getDownloadDirectory(context: Context, category: DownloadCategory, autoCategorize: Boolean): File {
        val base = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
        val dir = if (autoCategorize && category.subfolder.isNotBlank()) {
            File(base, category.subfolder)
        } else base
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun getAvailableStorageMb(context: Context): Long {
        val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
        val stat = StatFs(dir.absolutePath)
        return (stat.availableBytes / (1024L * 1024L))
    }

    fun computeSha256(file: File): String {
        if (!file.exists()) return ""
        return runCatching {
            val md = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { inp ->
                val buf = ByteArray(8192)
                var read: Int
                while (inp.read(buf).also { read = it } != -1) {
                    md.update(buf, 0, read)
                }
            }
            md.digest().joinToString("") { "%02x".format(it) }
        }.getOrDefault("")
    }

    fun previewZipEntries(file: File): List<String> {
        if (!file.exists() || !file.name.endsWith(".zip", true)) return emptyList()
        return runCatching {
            ZipFile(file).use { zip ->
                val entries = zip.entries()
                val out = mutableListOf<String>()
                while (entries.hasMoreElements() && out.size < 60) {
                    val e = entries.nextElement()
                    out.add("${e.name} (${e.size / 1024} KB)")
                }
                out
            }
        }.getOrDefault(emptyList())
    }

    fun convertImageFileIfNeeded(file: File, targetFormat: ImageConvertFormat): File {
        if (targetFormat == ImageConvertFormat.ORIGINAL || !file.exists()) return file
        val bmp = BitmapFactory.decodeFile(file.absolutePath) ?: return file
        val outFile = File(file.parentFile, "${file.nameWithoutExtension}.${targetFormat.ext}")
        val compressFmt = if (targetFormat == ImageConvertFormat.PNG) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
        FileOutputStream(outFile).use { out ->
            bmp.compress(compressFmt, 92, out)
        }
        bmp.recycle()
        return outFile
    }
}
