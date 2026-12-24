package com.example.downloadpro.domain

import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.security.MessageDigest
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DownloadProEngine {

    private val sizeFmt = DecimalFormat("#,##0.##")

    fun formatBytes(bytes: Long): String {
        if (bytes < 0L) return "Tidak diketahui"
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return "${sizeFmt.format(kb)} KB"
        val mb = kb / 1024.0
        if (mb < 1024.0) return "${sizeFmt.format(mb)} MB"
        return "${sizeFmt.format(mb / 1024.0)} GB"
    }

    fun formatSpeed(bps: Long): String = "${formatBytes(bps.coerceAtLeast(0L))}/s"

    fun parseContentDisposition(header: String?): String? {
        if (header.isNullOrBlank()) return null
        val rfc5987 = Regex("""filename\*\s*=\s*([^']+)'[^']*'([^;]+)""", RegexOption.IGNORE_CASE).find(header)
        if (rfc5987 != null) {
            val charset = rfc5987.groupValues[1].ifBlank { "UTF-8" }
            val encoded = rfc5987.groupValues[2].trim().trim('"')
            return runCatching { URLDecoder.decode(encoded, charset) }.getOrNull()?.takeIf { it.isNotBlank() }
        }
        val plain = Regex("""filename\s*=\s*"?([^";]+)"?""", RegexOption.IGNORE_CASE).find(header)
        return plain?.groupValues?.get(1)?.trim()?.takeIf { it.isNotBlank() }
    }

    fun sanitizeFilename(rawName: String, maxLength: Int = 120): String {
        val cleaned = rawName
            .replace(Regex("""[\\/:*?"<>|]"""), "_")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .trim('.')
            .ifBlank { "unduhan_${System.currentTimeMillis()}" }
        if (cleaned.length <= maxLength) return cleaned
        val dotIdx = cleaned.lastIndexOf('.')
        return if (dotIdx > 0 && cleaned.length - dotIdx <= 12) {
            val ext = cleaned.substring(dotIdx)
            val baseLen = (maxLength - ext.length).coerceAtLeast(8)
            cleaned.take(baseLen) + ext
        } else {
            cleaned.take(maxLength.coerceAtLeast(16))
        }
    }

    fun guessFilenameFromUrl(url: String, contentDisposition: String? = null, maxLength: Int = 120): String {
        val fromHeader = parseContentDisposition(contentDisposition)
        if (!fromHeader.isNullOrBlank()) return sanitizeFilename(fromHeader, maxLength)
        val pathSeg = runCatching { Uri.parse(url).lastPathSegment }.getOrNull().orEmpty()
        val decoded = runCatching { URLDecoder.decode(pathSeg, "UTF-8") }.getOrDefault(pathSeg)
        return sanitizeFilename(decoded.ifBlank { "file_${System.currentTimeMillis()}" }, maxLength)
    }

    fun resolveTargetSubfolder(
        url: String,
        mimeType: String,
        settings: DownloadProSettings,
        domainRules: List<DownloadDomainRule>
    ): String {
        val host = runCatching { Uri.parse(url).host.orEmpty().lowercase() }.getOrDefault("")
        domainRules.firstOrNull { host.contains(it.domainPattern.lowercase().trim()) && it.domainPattern.isNotBlank() }?.let {
            return it.subfolder.ifBlank { "Downloads" }
        }
        val base = when {
            settings.autoFolderByMime && (mimeType.contains("pdf") || mimeType.contains("document")) -> "Downloads/Documents"
            settings.autoFolderByMime && mimeType.startsWith("video/") -> "Downloads/Videos"
            settings.autoFolderByMime && mimeType.startsWith("audio/") -> "Downloads/Music"
            settings.autoFolderByMime && mimeType.startsWith("image/") -> "Downloads/Images"
            else -> "Downloads"
        }
        return if (settings.autoFolderByDate) {
            val ym = SimpleDateFormat("yyyy/MM", Locale.US).format(Date())
            "$base/$ym"
        } else base
    }

    fun planSegments(totalBytes: Long, maxSegments: Int): List<DownloadSegment> {
        val count = maxSegments.coerceIn(1, 32)
        if (totalBytes <= 0L || count <= 1 || totalBytes < 256L * 1024L) {
            return listOf(DownloadSegment(0, 0L, (totalBytes - 1L).coerceAtLeast(0L)))
        }
        val chunk = totalBytes / count
        return (0 until count).map { idx ->
            val start = idx * chunk
            val end = if (idx == count - 1) totalBytes - 1L else (start + chunk - 1L)
            DownloadSegment(index = idx, startByte = start, endByte = end)
        }
    }

    fun splitLargestRemainingSegment(segments: List<DownloadSegment>): List<DownloadSegment> {
        val candidate = segments
            .filter { !it.completed && (it.endByte - (it.startByte + it.downloadedBytes)) > 512L * 1024L }
            .maxByOrNull { it.endByte - (it.startByte + it.downloadedBytes) } ?: return segments
        val curPos = candidate.startByte + candidate.downloadedBytes
        val mid = curPos + ((candidate.endByte - curPos) / 2L)
        val updated = candidate.copy(endByte = mid)
        val nextIdx = (segments.maxOfOrNull { it.index } ?: 0) + 1
        val spawned = DownloadSegment(index = nextIdx, startByte = mid + 1L, endByte = candidate.endByte)
        return segments.map { if (it.index == candidate.index) updated else it } + spawned
    }

    fun effectiveBandwidthLimitKbps(settings: DownloadProSettings, hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): Int {
        if (!settings.bandwidthScheduleEnabled) return 0
        return if (hourOfDay >= settings.nightUnlimitedStartHour || hourOfDay < 6) 0 else settings.dayBandwidthCapKbps
    }

    fun expandUrlSequence(pattern: String): List<String> {
        val m = Regex("""\[(\d+)-(\d+)]""").find(pattern) ?: return listOf(pattern.trim()).filter { it.isNotBlank() }
        val startStr = m.groupValues[1]
        val endStr = m.groupValues[2]
        val start = startStr.toIntOrNull() ?: return listOf(pattern)
        val end = endStr.toIntOrNull() ?: return listOf(pattern)
        if (end < start || (end - start) > 500) return listOf(pattern)
        val padWidth = startStr.length
        return (start..end).map { num ->
            val formatted = num.toString().padStart(padWidth, '0')
            pattern.replaceRange(m.range, formatted)
        }
    }

    fun parseBatchUrls(raw: String): List<String> =
        raw.lineSequence()
            .flatMap { it.split(',', ';').asSequence() }
            .map { it.trim().trim('"') }
            .filter { it.startsWith("http://", true) || it.startsWith("https://", true) }
            .distinct()
            .toList()

    fun parseMetalinkMirrors(xml: String): List<String> {
        val rx = Regex("""<url[^>]*>([^<]+)</url>""", RegexOption.IGNORE_CASE)
        return rx.findAll(xml)
            .map { it.groupValues[1].trim() }
            .filter { it.startsWith("http://", true) || it.startsWith("https://", true) }
            .distinct()
            .toList()
    }

    fun computeFileDigest(file: File, algorithm: String = "SHA-256"): String {
        if (!file.exists() || !file.isFile) return ""
        val md = MessageDigest.getInstance(algorithm)
        file.inputStream().use { input ->
            val buf = ByteArray(16 * 1024)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                md.update(buf, 0, read)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    fun verifyChecksum(file: File, expected: String): Boolean {
        val clean = expected.trim().substringBefore(' ').lowercase()
        if (clean.isBlank()) return true
        val algo = when (clean.length) {
            32 -> "MD5"
            40 -> "SHA-1"
            else -> "SHA-256"
        }
        val actual = runCatching { computeFileDigest(file, algo).lowercase() }.getOrDefault("")
        return actual.isNotBlank() && actual == clean
    }

    fun buildLinkExtractorJs(extensionRegex: String): String {
        val safeRx = extensionRegex.replace("'", "")
        return """
            (function(){
              try{
                var rx=new RegExp('$safeRx','i');
                var urls=[];
                document.querySelectorAll('a[href],img[src],video source[src],source[src]').forEach(function(el){
                  var u=el.href||el.src||'';
                  if(u && (u.indexOf('http')===0) && rx.test(u) && urls.indexOf(u)<0){ urls.push(u); }
                });
                return JSON.stringify(urls.slice(0,200));
              }catch(e){return '[]';}
            })();
        """.trimIndent()
    }

    fun buildAria2AddUriPayload(url: String, filename: String, secret: String, headers: Map<String, String>): String {
        val params = JSONArray()
        if (secret.isNotBlank()) params.put("token:$secret")
        params.put(JSONArray().put(url))
        val opts = JSONObject().apply {
            if (filename.isNotBlank()) put("out", filename)
            if (headers.isNotEmpty()) {
                val hArr = JSONArray()
                headers.forEach { (k, v) -> hArr.put("$k: $v") }
                put("header", hArr)
            }
        }
        params.put(opts)
        return JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", "wbroser")
            put("method", "aria2.addUri")
            put("params", params)
        }.toString()
    }

    fun sendToAria2Rpc(rpcUrl: String, payload: String): Result<String> = runCatching {
        val conn = (URL(rpcUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 5000
            readTimeout = 5000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
        }
        conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
        val code = conn.responseCode
        val resp = (if (code in 200..299) conn.inputStream else conn.errorStream)
            ?.bufferedReader()?.use { it.readText() }.orEmpty()
        conn.disconnect()
        if (code !in 200..299) throw IllegalStateException("HTTP $code: $resp")
        resp
    }

    fun groupLabelForItem(item: DownloadProItem, mode: DownloadGroupMode): String = when (mode) {
        DownloadGroupMode.NONE -> "Semua Unduhan"
        DownloadGroupMode.DOMAIN -> item.sourceDomain.ifBlank { "Tidak diketahui" }
        DownloadGroupMode.DATE -> {
            val diffDays = ((System.currentTimeMillis() - item.createdAtMs).coerceAtLeast(0L)) / 86_400_000L
            when {
                diffDays == 0L -> "Hari Ini"
                diffDays == 1L -> "Kemarin"
                diffDays < 7L -> "Minggu Ini"
                else -> "Bulan Ini & Lama"
            }
        }
    }

    fun exportHistoryCsv(items: List<DownloadProItem>): String = buildString {
        appendLine("Nama,URL,Domain,Status,UkuranByte,SHA256,Tanggal")
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        items.forEach { i ->
            val safeName = i.filename.replace(",", " ")
            appendLine("\"$safeName\",\"${i.url}\",\"${i.sourceDomain}\",${i.status.name},${i.totalBytes},${i.sha256},${sdf.format(Date(i.createdAtMs))}")
        }
    }

    fun exportHistoryJson(items: List<DownloadProItem>): String {
        val arr = JSONArray()
        items.forEach { i ->
            arr.put(JSONObject().apply {
                put("id", i.id)
                put("filename", i.filename)
                put("url", i.url)
                put("domain", i.sourceDomain)
                put("status", i.status.name)
                put("bytesDownloaded", i.bytesDownloaded)
                put("totalBytes", i.totalBytes)
                put("sha256", i.sha256)
                put("etag", i.etag)
                put("tags", i.tags)
                put("notes", i.notes)
                put("createdAtMs", i.createdAtMs)
            })
        }
        return JSONObject().put("downloads", arr).toString(2)
    }

    fun exportHistoryHtml(items: List<DownloadProItem>): String = buildString {
        appendLine("<!doctype html><html><head><meta charset='utf-8'><title>Riwayat Unduhan WBroser</title></head><body>")
        appendLine("<h2>Riwayat Unduhan WBroser</h2><table border='1' cellpadding='6'><tr><th>Nama</th><th>Domain</th><th>Status</th><th>Ukuran</th></tr>")
        items.forEach { i ->
            appendLine("<tr><td>${i.filename}</td><td>${i.sourceDomain}</td><td>${i.status.label}</td><td>${formatBytes(i.totalBytes)}</td></tr>")
        }
        appendLine("</table></body></html>")
    }

    fun exportFailedUrls(items: List<DownloadProItem>): String =
        items.filter { it.status == TaskStatusPro.FAILED }.joinToString("\n") { it.url }

    fun saveRawHeadersSidecar(targetDir: File, filename: String, headers: String) {
        runCatching {
            if (!targetDir.exists()) targetDir.mkdirs()
            File(targetDir, "$filename.headers.txt").writeText(headers)
        }
    }
}
