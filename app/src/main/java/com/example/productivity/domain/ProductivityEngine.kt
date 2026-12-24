package com.example.productivity.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.URL
import java.net.URLEncoder
import java.nio.ByteBuffer
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import kotlin.math.abs
import kotlin.math.max

/**
 * Pure domain & WebView/Crypto/PDF/TOTP/Network engine for Category 9 (Features 801-900).
 */
object ProductivityEngine {

    // ---- 1. RFC 6238 TOTP 2FA Generator (Feature 896) ----

    fun generateTotpCode(secretBase32: String, periodSec: Int = 30, timeMs: Long = System.currentTimeMillis()): Pair<String, Int> {
        val clean = secretBase32.uppercase(Locale.US).replace(Regex("[^A-Z2-7]"), "")
        val step = (timeMs / 1000L) / periodSec.coerceAtLeast(15)
        val remaining = (periodSec - ((timeMs / 1000L) % periodSec)).toInt()
        if (clean.isEmpty()) return "000000" to remaining

        val keyBytes = decodeBase32(clean)
        if (keyBytes.isEmpty()) return "000000" to remaining

        val counterBytes = ByteBuffer.allocate(8).putLong(step).array()
        val mac = Mac.getInstance("HmacSHA1")
        mac.init(SecretKeySpec(keyBytes, "HmacSHA1"))
        val hash = mac.doFinal(counterBytes)
        val offset = hash[hash.size - 1].toInt() and 0x0F
        val binary = ((hash[offset].toInt() and 0x7F) shl 24) or
            ((hash[offset + 1].toInt() and 0xFF) shl 16) or
            ((hash[offset + 2].toInt() and 0xFF) shl 8) or
            (hash[offset + 3].toInt() and 0xFF)
        val otp = (binary % 1_000_000).toString().padStart(6, '0')
        return otp to remaining
    }

    private fun decodeBase32(input: String): ByteArray {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
        val out = ArrayList<Byte>()
        var buffer = 0
        var bitsLeft = 0
        for (c in input) {
            val idx = alphabet.indexOf(c)
            if (idx < 0) continue
            buffer = (buffer shl 5) or idx
            bitsLeft += 5
            if (bitsLeft >= 8) {
                bitsLeft -= 8
                out.add(((buffer shr bitsLeft) and 0xFF).toByte())
            }
        }
        return out.toByteArray()
    }

    // ---- 2. Academic Citations, DOI, Text Fragment, Markdown Links (829, 830, 857, 858) ----

    fun formatCitation(
        style: CitationStyle,
        title: String,
        url: String,
        author: String = "Penulis Anonim",
        siteName: String = "",
        year: String = Calendar.getInstance().get(Calendar.YEAR).toString()
    ): String {
        val safeAuthor = author.ifBlank { "Penulis Anonim" }
        val safeSite = siteName.ifBlank { Uri.parse(url).host.orEmpty().removePrefix("www.") }
        val today = SimpleDateFormat("dd MMM yyyy", Locale("id", "ID")).format(Date())
        return when (style) {
            CitationStyle.APA -> "$safeAuthor. ($year). $title. $safeSite. Diakses $today, dari $url"
            CitationStyle.MLA -> "$safeAuthor. \"$title.\" $safeSite, $year, $url. Diakses $today."
            CitationStyle.CHICAGO -> "$safeAuthor. \"$title.\" $safeSite. Diakses $today. $url."
            CitationStyle.BIBTEX -> {
                val key = safeSite.replace(Regex("[^a-zA-Z0-9]"), "").lowercase().ifBlank { "ref" } + year
                """@misc{$key,
  author = {$safeAuthor},
  title = {$title},
  howpublished = {\url{$url}},
  year = {$year},
  note = {Diakses $today}
}"""
            }
        }
    }

    fun resolveDoiToUrl(input: String): String? {
        val trimmed = input.trim().removePrefix("doi:").trim()
        return if (Regex("^10\\.\\d{4,9}/[-._;()/:A-Za-z0-9]+$").matches(trimmed)) {
            "https://doi.org/$trimmed"
        } else null
    }

    fun buildTextFragmentUrl(baseUrl: String, selectedText: String): String {
        val cleanBase = baseUrl.substringBefore("#:~:text=")
        val snippet = selectedText.trim().take(120)
        if (snippet.isBlank()) return cleanBase
        val encoded = URLEncoder.encode(snippet, "UTF-8").replace("+", "%20")
        return "$cleanBase#:~:text=$encoded"
    }

    fun formatMarkdownLink(title: String, url: String): String {
        val safeTitle = title.replace("[", "\\[").replace("]", "\\]").ifBlank { url }
        return "[$safeTitle]($url)"
    }

    // ---- 3. Real URL Shortener via is.gd (Feature 861) ----

    fun shortenUrlOnline(longUrl: String): Result<String> = runCatching {
        val encoded = URLEncoder.encode(longUrl.trim(), "UTF-8")
        val endpoint = "https://is.gd/create.php?format=simple&url=$encoded"
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "WBroser-Android/1.0")
        }
        val code = conn.responseCode
        val text = (if (code in 200..299) conn.inputStream else conn.errorStream)
            ?.bufferedReader()?.use { it.readText().trim() }.orEmpty()
        conn.disconnect()
        if (code in 200..299 && text.startsWith("http")) text
        else error(text.ifBlank { "HTTP $code gagal memperpendek URL" })
    }

    // ---- 4. World Clock, Timezone & Event Extractor (815, 849, 878, 892) ----

    fun buildWorldClocks(): List<Pair<String, String>> {
        val zones = listOf(
            "Jakarta (WIB)" to "Asia/Jakarta",
            "Singapura" to "Asia/Singapore",
            "Tokyo (JST)" to "Asia/Tokyo",
            "London (GMT)" to "Europe/London",
            "New York (EST)" to "America/New_York"
        )
        return zones.map { (label, tzId) ->
            val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
            fmt.timeZone = TimeZone.getTimeZone(tzId)
            label to fmt.format(Date())
        }
    }

    fun extractEventsAndMeetingsFromText(pageTitle: String, pageUrl: String, text: String): List<CalendarAgendaItem> {
        val out = mutableListOf<CalendarAgendaItem>()
        val meetRegex = Regex("https?://(?:[\\w.-]*zoom\\.us/j/|meet\\.google\\.com/|teams\\.microsoft\\.com/l/meetup-join)[\\w/?=&%.-]+")
        val dateRegex = Regex("\\b(?:\\d{1,2}[:.]\\d{2}\\s?(?:WIB|WITA|WIT|AM|PM|UTC)?|\\d{1,2}\\s(?:Jan|Feb|Mar|Apr|Mei|Jun|Jul|Agu|Sep|Okt|Nov|Des)[a-z]*\\s?\\d{0,4})\\b", RegexOption.IGNORE_CASE)

        val meetUrls = meetRegex.findAll(text).map { it.value }.distinct().take(4).toList()
        val timeHints = dateRegex.findAll(text).map { it.value }.distinct().take(4).toList()

        meetUrls.forEachIndexed { idx, link ->
            out.add(
                CalendarAgendaItem(
                    title = "Rapat: ${pageTitle.take(40)}",
                    timeLabel = timeHints.getOrNull(idx) ?: "Jadwal dari halaman",
                    meetingUrl = link,
                    sourceUrl = pageUrl
                )
            )
        }
        if (out.isEmpty() && timeHints.isNotEmpty()) {
            out.add(
                CalendarAgendaItem(
                    title = pageTitle.ifBlank { "Acara Web" }.take(50),
                    timeLabel = timeHints.first(),
                    meetingUrl = null,
                    sourceUrl = pageUrl
                )
            )
        }
        return out
    }

    // ---- 5. Document Diff Comparer (Feature 842) ----

    fun computeLineDiff(leftText: String, rightText: String): String {
        val left = leftText.lines()
        val right = rightText.lines()
        val maxLen = max(left.size, right.size)
        val sb = StringBuilder()
        var added = 0
        var removed = 0
        for (i in 0 until maxLen) {
            val l = left.getOrNull(i)
            val r = right.getOrNull(i)
            when {
                l == r -> sb.append("  ").append(l.orEmpty()).append('\n')
                l == null -> { sb.append("+ ").append(r.orEmpty()).append('\n'); added++ }
                r == null -> { sb.append("- ").append(l).append('\n'); removed++ }
                else -> {
                    sb.append("- ").append(l).append('\n')
                    sb.append("+ ").append(r).append('\n')
                    removed++; added++
                }
            }
        }
        return "Ringkasan: +$added baris, -$removed baris\n\n$sb"
    }

    // ---- 6. AES-256-GCM Encrypted .wbprofile Archive (Feature 883) ----

    fun encryptBackupJson(plainJson: String, passphrase: String): String {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val key = deriveAesKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val encrypted = cipher.doFinal(plainJson.toByteArray(Charsets.UTF_8))
        return JSONObject().apply {
            put("format", "wbroser-encrypted-profile-v1")
            put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            put("iv", Base64.encodeToString(iv, Base64.NO_WRAP))
            put("payload", Base64.encodeToString(encrypted, Base64.NO_WRAP))
        }.toString(2)
    }

    fun decryptBackupJson(archiveJson: String, passphrase: String): Result<String> = runCatching {
        val obj = JSONObject(archiveJson)
        val salt = Base64.decode(obj.getString("salt"), Base64.DEFAULT)
        val iv = Base64.decode(obj.getString("iv"), Base64.DEFAULT)
        val ciphertext = Base64.decode(obj.getString("payload"), Base64.DEFAULT)
        val key = deriveAesKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }

    private fun deriveAesKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, 12000, 256)
        return SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
    }

    // ---- 7. P2P Wi-Fi LAN Sync HTTP Server & Client + Self-Hosted Sync (803, 804) ----

    fun getLocalIpv4Address(): String {
        return runCatching {
            NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
                .flatMap { it.inetAddresses.toList() }
                .firstOrNull { !it.isLoopbackAddress && it is Inet4Address }
                ?.hostAddress.orEmpty()
        }.getOrDefault("").ifBlank { "127.0.0.1" }
    }

    fun startLanSyncServer(
        port: Int,
        payloadProvider: () -> String,
        onIncomingSyncPayload: (String) -> Unit
    ): ServerSocket? {
        return runCatching {
            val server = ServerSocket(port)
            Thread {
                while (!server.isClosed) {
                    runCatching {
                        val socket = server.accept()
                        socket.use { sock ->
                            val reader = BufferedReader(InputStreamReader(sock.getInputStream()))
                            val reqLine = reader.readLine().orEmpty()
                            var contentLength = 0
                            while (true) {
                                val line = reader.readLine() ?: break
                                if (line.isEmpty()) break
                                if (line.startsWith("Content-Length:", ignoreCase = true)) {
                                    contentLength = line.substringAfter(":").trim().toIntOrNull() ?: 0
                                }
                            }
                            val responseBody: String
                            if (reqLine.startsWith("POST")) {
                                val buf = CharArray(contentLength.coerceIn(0, 512_000))
                                var readTotal = 0
                                while (readTotal < buf.size) {
                                    val r = reader.read(buf, readTotal, buf.size - readTotal)
                                    if (r <= 0) break
                                    readTotal += r
                                }
                                val body = String(buf, 0, readTotal)
                                if (body.isNotBlank()) onIncomingSyncPayload(body)
                                responseBody = """{"status":"ok","received":$readTotal}"""
                            } else {
                                responseBody = payloadProvider()
                            }
                            val out = sock.getOutputStream()
                            val bytes = responseBody.toByteArray(Charsets.UTF_8)
                            val header = "HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n"
                            out.write(header.toByteArray(Charsets.UTF_8))
                            out.write(bytes)
                            out.flush()
                        }
                    }
                }
            }.start()
            server
        }.getOrNull()
    }

    fun exchangeSyncPayloadHttp(targetUrl: String, payloadJson: String, bearerToken: String = ""): Result<String> = runCatching {
        val normalized = if (targetUrl.startsWith("http")) targetUrl else "http://$targetUrl"
        val conn = (URL(normalized).openConnection() as HttpURLConnection).apply {
            connectTimeout = 6000
            readTimeout = 8000
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            if (bearerToken.isNotBlank()) {
                setRequestProperty("Authorization", "Bearer $bearerToken")
            }
        }
        conn.outputStream.use { it.write(payloadJson.toByteArray(Charsets.UTF_8)) }
        val code = conn.responseCode
        val resp = (if (code in 200..299) conn.inputStream else conn.errorStream)
            ?.bufferedReader()?.use { it.readText() }.orEmpty()
        conn.disconnect()
        if (code !in 200..299) error("Sync HTTP $code: $resp")
        resp
    }

    // ---- 8. Browser Migration Importer (Chrome JSON / HTML Bookmarks, Feature 884) ----

    fun parseImportedBookmarks(raw: String): List<Pair<String, String>> {
        val results = mutableListOf<Pair<String, String>>()
        val trimmed = raw.trim()
        if (trimmed.startsWith("{")) {
            runCatching {
                fun walkNode(obj: JSONObject) {
                    if (obj.optString("type") == "url" && obj.has("url")) {
                        results.add(obj.optString("name", "Bookmark") to obj.getString("url"))
                    }
                    val children = obj.optJSONArray("children")
                    if (children != null) {
                        for (i in 0 until children.length()) {
                            children.optJSONObject(i)?.let { walkNode(it) }
                        }
                    }
                }
                val root = JSONObject(trimmed).optJSONObject("roots") ?: JSONObject(trimmed)
                root.keys().forEach { k -> root.optJSONObject(k)?.let { walkNode(it) } }
            }
        } else {
            val anchorRegex = Regex("<A[^>]+HREF=[\"']([^\"']+)[\"'][^>]*>([^<]*)</A>", RegexOption.IGNORE_CASE)
            anchorRegex.findAll(trimmed).forEach { m ->
                results.add((m.groupValues[2].trim().ifBlank { m.groupValues[1] }) to m.groupValues[1].trim())
            }
        }
        return results.distinctBy { it.second }.take(500)
    }

    // ---- 9. Native Android PDF Toolkit (Merge, Split, Compress, PDF->Image, Image->PDF: 872-876) ----

    fun mergePdfUris(context: Context, inputUris: List<Uri>, outputStream: OutputStream): Result<Int> = runCatching {
        val doc = PdfDocument()
        var totalPages = 0
        inputUris.forEach { uri ->
            val pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: return@forEach
            pfd.use { fd ->
                PdfRenderer(fd).use { renderer ->
                    for (i in 0 until renderer.pageCount) {
                        renderer.openPage(i).use { page ->
                            val w = page.width.coerceAtLeast(100)
                            val h = page.height.coerceAtLeast(100)
                            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            val pageInfo = PdfDocument.PageInfo.Builder(w, h, ++totalPages).create()
                            val outPage = doc.startPage(pageInfo)
                            outPage.canvas.drawBitmap(bmp, 0f, 0f, null)
                            doc.finishPage(outPage)
                            bmp.recycle()
                        }
                    }
                }
            }
        }
        doc.writeTo(outputStream)
        doc.close()
        totalPages
    }

    fun splitOrCompressPdf(
        context: Context,
        inputUri: Uri,
        outputStream: OutputStream,
        fromPageOneBased: Int = 1,
        toPageOneBased: Int = Int.MAX_VALUE,
        scaleFactor: Float = 1f
    ): Result<Int> = runCatching {
        val pfd: ParcelFileDescriptor = context.contentResolver.openFileDescriptor(inputUri, "r")
            ?: error("Tidak dapat membuka file PDF")
        val doc = PdfDocument()
        var written = 0
        pfd.use { fd ->
            PdfRenderer(fd).use { renderer ->
                val startIdx = (fromPageOneBased - 1).coerceIn(0, (renderer.pageCount - 1).coerceAtLeast(0))
                val endIdx = (toPageOneBased - 1).coerceIn(startIdx, (renderer.pageCount - 1).coerceAtLeast(0))
                for (i in startIdx..endIdx) {
                    renderer.openPage(i).use { page ->
                        val w = (page.width * scaleFactor).toInt().coerceAtLeast(120)
                        val h = (page.height * scaleFactor).toInt().coerceAtLeast(120)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565)
                        bmp.eraseColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        val pageInfo = PdfDocument.PageInfo.Builder(w, h, ++written).create()
                        val outPage = doc.startPage(pageInfo)
                        outPage.canvas.drawBitmap(bmp, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
                        doc.finishPage(outPage)
                        bmp.recycle()
                    }
                }
            }
        }
        doc.writeTo(outputStream)
        doc.close()
        written
    }

    fun renderPdfFirstPageBitmap(context: Context, inputUri: Uri, pageIndex: Int = 0): Pair<Bitmap?, Int> {
        return runCatching {
            val pfd = context.contentResolver.openFileDescriptor(inputUri, "r") ?: return null to 0
            pfd.use { fd ->
                PdfRenderer(fd).use { renderer ->
                    val count = renderer.pageCount
                    if (count <= 0) return null to 0
                    val safeIdx = pageIndex.coerceIn(0, count - 1)
                    renderer.openPage(safeIdx).use { page ->
                        val bmp = Bitmap.createBitmap(page.width.coerceAtLeast(200), page.height.coerceAtLeast(200), Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bmp to count
                    }
                }
            }
        }.getOrDefault(null to 0)
    }

    fun imagesToPdf(context: Context, imageUris: List<Uri>, outputStream: OutputStream): Result<Int> = runCatching {
        val doc = PdfDocument()
        var pages = 0
        imageUris.forEach { uri ->
            val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: return@forEach
            val pageInfo = PdfDocument.PageInfo.Builder(bmp.width.coerceAtLeast(100), bmp.height.coerceAtLeast(100), ++pages).create()
            val page = doc.startPage(pageInfo)
            val canvas: Canvas = page.canvas
            canvas.drawColor(Color.WHITE)
            canvas.drawBitmap(bmp, 0f, 0f, null)
            doc.finishPage(page)
            bmp.recycle()
        }
        doc.writeTo(outputStream)
        doc.close()
        pages
    }

    // ---- 10. WebView Productivity Scripts (Clipping, Annotations, Autofill, Form Drafts, Expanders, Tables, Links) ----

    const val CLIP_SELECTION_OR_SUMMARY_JS = """
        (function(){
          var sel = (window.getSelection && window.getSelection().toString()) ? window.getSelection().toString().trim() : '';
          if(!sel) {
            var p = document.querySelector('article p, main p, p');
            sel = p ? p.innerText.trim() : document.title;
          }
          return JSON.stringify({ title: document.title || '', url: location.href, selection: sel.slice(0, 2000) });
        })();
    """

    const val EXTRACT_TABLE_AS_MARKDOWN_JS = """
        (function(){
          var tables = document.querySelectorAll('table');
          if(!tables.length) return '';
          var out = [];
          tables.forEach(function(tbl, tIdx){
            var rows = Array.from(tbl.querySelectorAll('tr')).slice(0, 35);
            if(!rows.length) return;
            out.push('### Tabel ' + (tIdx + 1));
            rows.forEach(function(tr, rIdx){
              var cells = Array.from(tr.querySelectorAll('th,td')).map(function(c){
                return (c.innerText || '').replace(/\s+/g, ' ').trim().replace(/\|/g, '\\|');
              });
              if(!cells.length) return;
              out.push('| ' + cells.join(' | ') + ' |');
              if(rIdx === 0) out.push('| ' + cells.map(function(){ return '---'; }).join(' | ') + ' |');
            });
            out.push('');
          });
          return out.join('\n');
        })();
    """

    fun extractRegexLinksScript(pattern: String): String {
        val safePattern = JSONObject.quote(pattern.ifBlank { "https?://" })
        return """
            (function(){
              var re = new RegExp($safePattern, 'i');
              var urls = Array.from(document.querySelectorAll('a[href]')).map(function(a){ return a.href; })
                .filter(function(u, i, arr){ return u && arr.indexOf(u) === i && re.test(u); });
              return JSON.stringify(urls.slice(0, 120));
            })();
        """.trimIndent()
    }

    const val EXTRACT_FORM_DRAFT_JS = """
        (function(){
          var data = {};
          var count = 0;
          document.querySelectorAll('input, textarea, select').forEach(function(el, idx){
            var type = (el.type || '').toLowerCase();
            if(type === 'password' || type === 'hidden' || type === 'submit') return;
            var key = el.name || el.id || ('field_' + idx);
            if(el.value && el.value.trim().length > 0){
              data[key] = el.value;
              count++;
            }
          });
          return JSON.stringify({ count: count, fields: data });
        })();
    """

    fun buildRestoreFormDraftScript(fieldsJson: String): String {
        val safe = JSONObject.quote(fieldsJson)
        return """
            (function(){
              try {
                var data = JSON.parse($safe);
                document.querySelectorAll('input, textarea, select').forEach(function(el, idx){
                  var key = el.name || el.id || ('field_' + idx);
                  if(Object.prototype.hasOwnProperty.call(data, key)){
                    el.value = data[key];
                    el.dispatchEvent(new Event('input', {bubbles:true}));
                    el.dispatchEvent(new Event('change', {bubbles:true}));
                  }
                });
                return 'OK';
              } catch(e){ return 'ERR'; }
            })();
        """.trimIndent()
    }

    fun buildAutofillProfileScript(profile: AutofillFormProfile): String {
        val payload = JSONObject().apply {
            put("name", profile.fullName)
            put("email", profile.email)
            put("phone", profile.phone)
            put("address", profile.address)
            put("company", profile.company)
        }.toString()
        return """
            (function(){
              var p = $payload;
              var filled = 0;
              document.querySelectorAll('input, textarea').forEach(function(el){
                var sig = ((el.name||'') + ' ' + (el.id||'') + ' ' + (el.placeholder||'') + ' ' + (el.autocomplete||'')).toLowerCase();
                var val = null;
                if(/email|e-mail/.test(sig)) val = p.email;
                else if(/phone|tel|hp|mobile|wa/.test(sig)) val = p.phone;
                else if(/addr|alamat|street/.test(sig)) val = p.address;
                else if(/company|org|kantor/.test(sig)) val = p.company;
                else if(/name|nama|fullname/.test(sig)) val = p.name;
                if(val && !el.disabled && !el.readOnly && el.type !== 'password'){
                  el.value = val;
                  el.dispatchEvent(new Event('input', {bubbles:true}));
                  filled++;
                }
              });
              return String(filled);
            })();
        """.trimIndent()
    }

    fun buildTextExpanderAndOtpScript(expanders: List<TextExpanderRule>): String {
        val arr = JSONArray()
        expanders.forEach {
            arr.put(JSONObject().apply {
                put("s", it.shortcut)
                put("e", it.expansion)
            })
        }
        return """
            (function(){
              window.__wbExpanders = $arr;
              if(!window.__wbExpHooked){
                window.__wbExpHooked = true;
                document.addEventListener('input', function(ev){
                  var el = ev.target;
                  if(!el || (el.tagName !== 'INPUT' && el.tagName !== 'TEXTAREA')) return;
                  var v = el.value || '';
                  (window.__wbExpanders || []).forEach(function(r){
                    if(r.s && v.indexOf(r.s) !== -1){
                      el.value = v.split(r.s).join(r.e);
                    }
                  });
                }, true);
              }
              var hasOtp = !!document.querySelector('input[autocomplete="one-time-code"], input[name*="otp" i], input[name*="totp" i], input[id*="2fa" i]');
              return hasOtp ? 'OTP_DETECTED' : '';
            })();
        """.trimIndent()
    }

    fun buildInjectAnnotationsScript(annotations: List<WebAnnotationItem>, pageUrl: String): String {
        val matching = annotations.filter { it.url == pageUrl }
        val arr = JSONArray()
        matching.forEach {
            arr.put(JSONObject().apply {
                put("hl", it.highlightText)
                put("note", it.stickyNoteText)
                put("color", it.colorHex)
            })
        }
        return """
            (function(){
              var old = document.getElementById('__wb_sticky_dock');
              if(old) old.remove();
              var items = $arr;
              if(!items.length) return;
              var dock = document.createElement('div');
              dock.id = '__wb_sticky_dock';
              dock.style.cssText = 'position:fixed;bottom:14px;right:12px;z-index:2147483640;display:flex;flex-direction:column;gap:6px;max-width:220px;';
              items.forEach(function(it){
                var card = document.createElement('div');
                card.style.cssText = 'background:' + it.color + ';color:#111827;padding:8px 10px;border-radius:10px;font-size:12px;box-shadow:0 4px 12px rgba(0,0,0,0.25);font-family:sans-serif;';
                card.textContent = '📌 ' + (it.note || it.hl);
                dock.appendChild(card);
              });
              document.body.appendChild(dock);
            })();
        """.trimIndent()
    }

    fun buildPresentationModeScript(enabled: Boolean): String = if (enabled) {
        "document.documentElement.style.zoom='120%';document.documentElement.style.scrollBehavior='smooth';"
    } else {
        "document.documentElement.style.zoom='';"
    }

    fun buildScrollToRatioScript(ratio: Float): String {
        val clamped = ratio.coerceIn(0f, 1f)
        return "window.scrollTo(0, Math.round((document.documentElement.scrollHeight - window.innerHeight) * $clamped));"
    }

    fun computeSiteDistractionStatus(url: String, focus: FocusWellbeingState): String? {
        if (!url.startsWith("http")) return null
        val host = Uri.parse(url).host.orEmpty().lowercase().removePrefix("www.")
        val limitMin = focus.siteTimeLimitsMin.entries.firstOrNull { host.endsWith(it.key) }?.value
        val usedMin = (focus.dailySiteUsageSec[host] ?: 0) / 60
        if (limitMin != null && usedMin >= limitMin) {
            return "Batas waktu harian $host (${limitMin}m) tercapai!"
        }
        if (focus.enforceAllowlistInFocus && focus.pomodoroRunning && !focus.pomodoroBreakPhase) {
            val allowed = focus.focusAllowlistDomains.any { host.endsWith(it) }
            if (!allowed) return "Mode Fokus aktif: $host tidak ada di daftar situs kerja yang diizinkan."
        }
        return null
    }
}
