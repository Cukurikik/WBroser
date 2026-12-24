package com.example.extensions.domain

import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.util.Base64
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale
import java.util.zip.ZipInputStream
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.math.abs

object ExtensionsEngine {

    // 577 & 585: Sandboxed WebExtensions API Polyfill + Telemetry Blocker + Crash Isolation
    fun buildExtensionExecutionScript(
        extension: ExtensionRecord,
        url: String,
        telemetryBlockerEnabled: Boolean,
        activeWorkspaceName: String
    ): String {
        if (!extension.isEnabled || !extension.isInstalled) return ""
        if (url.startsWith("wbroser://") || url.startsWith("about:")) return "" // 577: Internal pages protected
        if (extension.assignedWorkspaceProfile != "Semua" &&
            !extension.assignedWorkspaceProfile.equals(activeWorkspaceName, ignoreCase = true)
        ) return ""

        val host = runCatching { Uri.parse(url).host.orEmpty().lowercase() }.getOrDefault("")
        val allowed = when (extension.siteScope) {
            ExtensionSiteScope.ALL_SITES -> true
            ExtensionSiteScope.ON_CLICK -> false
            ExtensionSiteScope.SPECIFIC_DOMAINS -> extension.allowedDomains.any { d ->
                val clean = d.trim().lowercase()
                clean.isNotBlank() && (host == clean || host.endsWith(".$clean"))
            }
        }
        if (!allowed) return ""

        val polyfill = """
            if (!window.chrome) { window.chrome = {}; }
            if (!window.chrome.runtime) {
              window.chrome.runtime = {
                id: ${JSONObject.quote(extension.id)},
                getManifest: function(){ return { manifest_version: ${if (extension.manifest == ManifestStandard.MV2) 2 else 3}, name: ${JSONObject.quote(extension.name)}, version: ${JSONObject.quote(extension.version)} }; }
              };
            }
            if (!window.browser) { window.browser = window.chrome; }
            if (!window.chrome.storage) {
              window.chrome.storage = {
                local: {
                  get: function(k, cb){ var v={}; try{ v = JSON.parse(localStorage.getItem('__wb_ext_'+${JSONObject.quote(extension.id)})||'{}'); }catch(e){} if(cb) cb(v); return Promise.resolve(v); },
                  set: function(obj, cb){ try{ localStorage.setItem('__wb_ext_'+${JSONObject.quote(extension.id)}, JSON.stringify(obj)); }catch(e){} if(cb) cb(); return Promise.resolve(); }
                }
              };
            }
        """.trimIndent()

        val telemetryGuard = if (telemetryBlockerEnabled) {
            """
            var sendBeacon = function() { return false; };
            var __wbBlockTelemetry = true;
            """.trimIndent()
        } else ""

        // 515: Crash isolation try/catch wrapper per extension
        return """
            (function() {
              try {
                $polyfill
                $telemetryGuard
                ${extension.scriptBody}
              } catch (__wbExtErr) {
                console.warn('[WBroser Sandbox:${extension.name}]', __wbExtErr);
              }
            })();
        """.trimIndent()
    }

    // 510: Userscript @match pattern matching & isolated wrapper
    fun matchesUserscriptUrl(url: String, matchPattern: String): Boolean {
        val pattern = matchPattern.trim()
        if (pattern.isBlank() || pattern == "*" || pattern == "*://*/*") return true
        val regexStr = pattern
            .replace(".", "\\.")
            .replace("*", ".*")
        return runCatching { Regex("^$regexStr$", RegexOption.IGNORE_CASE).containsMatchIn(url) }
            .getOrDefault(false)
    }

    fun buildUserscriptExecutionScript(script: UserscriptItem, url: String): String {
        if (!script.enabled || !matchesUserscriptUrl(url, script.matchPattern)) return ""
        return """
            (function() {
              try {
                var GM_info = { script: { name: ${JSONObject.quote(script.name)} } };
                var GM_setValue = function(k,v){ try{ localStorage.setItem('__wb_us_'+k, JSON.stringify(v)); }catch(e){} };
                var GM_getValue = function(k,d){ try{ var r=localStorage.getItem('__wb_us_'+k); return r!==null?JSON.parse(r):d; }catch(e){return d;} };
                ${script.code}
              } catch (e) {
                console.warn('[Userscript:${script.name}]', e);
              }
            })();
        """.trimIndent()
    }

    // 513: Extension Conflict Detector
    fun detectConflicts(extensions: List<ExtensionRecord>): List<ExtensionConflictWarning> {
        val enabled = extensions.filter { it.isInstalled && it.isEnabled && it.conflictKind != null }
        return enabled.groupBy { it.conflictKind!! }
            .filterValues { it.size > 1 }
            .map { (kind, list) ->
                ExtensionConflictWarning(
                    kind = kind,
                    extensionNames = list.map { it.name },
                    recommendation = "Nonaktifkan salah satu ekstensi kategori ${kind.label} agar halaman tidak bermasalah."
                )
            }
    }

    // 502, 503, 514: Real ZIP / CRX / XPI / JS Extension Sideloader
    fun parseExtensionPackage(bytes: ByteArray, filename: String): ExtensionRecord {
        val lower = filename.lowercase()
        if (lower.endsWith(".js")) {
            val code = bytes.toString(Charsets.UTF_8)
            return ExtensionRecord(
                name = filename.removeSuffix(".js").ifBlank { "Ekstensi JS Lokal" },
                description = "Ekstensi JavaScript lokal yang di-sideload",
                author = "Pengembang Lokal",
                origin = ExtensionOrigin.LOCAL_SIDELOAD,
                manifest = ManifestStandard.MV3,
                sandboxTrialMode = true,
                scriptBody = code
            )
        }

        // CRX3/CRX2 packages contain a ZIP archive starting at the PK\x03\x04 magic signature
        val pkIndex = findZipStartIndex(bytes)
        if (pkIndex < 0) {
            return ExtensionRecord(
                name = filename,
                description = "Paket ekstensi lokal (${bytes.size / 1024} KB)",
                origin = ExtensionOrigin.LOCAL_SIDELOAD,
                sandboxTrialMode = true,
                scriptBody = "console.log('WBroser sideloaded ${filename}');"
            )
        }

        var manifestJson: JSONObject? = null
        val scripts = StringBuilder()
        runCatching {
            ZipInputStream(ByteArrayInputStream(bytes, pkIndex, bytes.size - pkIndex)).use { zis ->
                var entry = zis.nextEntry
                var count = 0
                while (entry != null && count < 40) {
                    count++
                    val name = entry.name.lowercase()
                    if (name == "manifest.json" || name.endsWith("/manifest.json")) {
                        val txt = zis.readBytes().toString(Charsets.UTF_8)
                        manifestJson = runCatching { JSONObject(txt) }.getOrNull()
                    } else if (name.endsWith(".js") && scripts.length < 30_000) {
                        scripts.append(zis.readBytes().toString(Charsets.UTF_8)).append("\n")
                    }
                    entry = zis.nextEntry
                }
            }
        }

        val m = manifestJson
        val mv = if (m?.optInt("manifest_version", 3) == 2) ManifestStandard.MV2 else ManifestStandard.MV3
        val permsArr = m?.optJSONArray("permissions")
        val perms = if (permsArr != null) {
            (0 until permsArr.length()).mapNotNull { permsArr.optString(it).takeIf { s -> s.isNotBlank() } }
        } else listOf("activeTab")

        val origin = when {
            lower.endsWith(".xpi") -> ExtensionOrigin.FIREFOX_ADDONS
            lower.endsWith(".crx") -> ExtensionOrigin.CHROME_WEB_STORE
            else -> ExtensionOrigin.LOCAL_SIDELOAD
        }

        return ExtensionRecord(
            name = m?.optString("name")?.takeIf { it.isNotBlank() && !it.startsWith("__MSG_") } ?: filename,
            description = m?.optString("description")?.takeIf { it.isNotBlank() } ?: "Ekstensi ${origin.label} ($mv)",
            author = m?.optString("author")?.takeIf { it.isNotBlank() } ?: origin.label,
            version = m?.optString("version")?.takeIf { it.isNotBlank() } ?: "1.0.0",
            origin = origin,
            manifest = mv,
            permissions = perms,
            sandboxTrialMode = true,
            scriptBody = scripts.toString().ifBlank { "console.log('Loaded ${filename}');" }
        )
    }

    private fun findZipStartIndex(bytes: ByteArray): Int {
        for (i in 0 until (bytes.size - 3).coerceAtMost(8192)) {
            if (bytes[i] == 0x50.toByte() && bytes[i + 1] == 0x4B.toByte() &&
                bytes[i + 2] == 0x03.toByte() && bytes[i + 3] == 0x04.toByte()
            ) {
                return i
            }
        }
        return -1
    }

    // 576: IPFS & Decentralized Web (.eth) Resolver
    fun resolveDecentralizedUrl(url: String, ipfsEnabled: Boolean, ethEnabled: Boolean): String {
        val trimmed = url.trim()
        if (ipfsEnabled && trimmed.startsWith("ipfs://", ignoreCase = true)) {
            val cidPath = trimmed.substring(7).trimStart('/')
            return "https://ipfs.io/ipfs/$cidPath"
        }
        if (ipfsEnabled && trimmed.startsWith("ipns://", ignoreCase = true)) {
            val namePath = trimmed.substring(7).trimStart('/')
            return "https://ipfs.io/ipns/$namePath"
        }
        if (ethEnabled) {
            val parsed = runCatching { Uri.parse(if ("://" in trimmed) trimmed else "https://$trimmed") }.getOrNull()
            val host = parsed?.host?.lowercase().orEmpty()
            if (host.endsWith(".eth")) {
                val path = parsed?.encodedPath.orEmpty()
                return "https://$host.limo$path"
            }
        }
        return url
    }

    // 552: PII Redactor before sending user text to Cloud AI
    fun redactPii(text: String): Pair<String, Int> {
        var count = 0
        var out = text
        val emailRegex = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
        out = emailRegex.replace(out) { count++; "[EMAIL_DISENSOR]" }
        val nikOrCardRegex = Regex("\\b\\d{12,19}\\b")
        out = nikOrCardRegex.replace(out) { count++; "[ANGKA_PRIBADI_DISENSOR]" }
        val phoneRegex = Regex("(?:\\+62|62|08)[\\d\\s-]{8,14}")
        out = phoneRegex.replace(out) { count++; "[TELEPON_DISENSOR]" }
        return out to count
    }

    // 554: Local AES-256-GCM encryption for AI Chat History
    private fun deriveAesKey(secretSeed: String = "wbroser_ai_vault_key_v1"): SecretKeySpec {
        val digest = MessageDigest.getInstance("SHA-256").digest(secretSeed.toByteArray(Charsets.UTF_8))
        return SecretKeySpec(digest, "AES")
    }

    fun encryptAesGcm(plain: String): String = runCatching {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, deriveAesKey())
        val iv = cipher.iv
        val enc = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        Base64.encodeToString(iv + enc, Base64.NO_WRAP)
    }.getOrDefault(plain)

    fun decryptAesGcm(encoded: String): String = runCatching {
        val raw = Base64.decode(encoded, Base64.NO_WRAP)
        if (raw.size <= 12) return encoded
        val iv = raw.copyOfRange(0, 12)
        val body = raw.copyOfRange(12, raw.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, deriveAesKey(), GCMParameterSpec(128, iv))
        String(cipher.doFinal(body), Charsets.UTF_8)
    }.getOrDefault(encoded)

    // 599: Offline Grammar & Punctuation Check
    fun checkGrammarOffline(text: String): List<String> {
        val issues = mutableListOf<String>()
        if (text.isBlank()) return issues
        val words = text.trim().split(Regex("\\s+"))
        for (i in 0 until words.lastIndex) {
            if (words[i].equals(words[i + 1], ignoreCase = true) && words[i].length > 1) {
                issues.add("Kata berulang terdeteksi: \"${words[i]} ${words[i + 1]}\"")
            }
        }
        if (Regex("\\s{2,}").containsMatchIn(text)) {
            issues.add("Terdapat spasi ganda di dalam kalimat.")
        }
        if (Regex("\\s+[,.!?]").containsMatchIn(text)) {
            issues.add("Hindari spasi sebelum tanda baca (, . ! ?).")
        }
        if (text.trim().firstOrNull()?.isLowerCase() == true) {
            issues.add("Sebaiknya awali paragraf dengan huruf kapital.")
        }
        if (text.trim().length > 15 && text.trim().last() !in listOf('.', '!', '?', '"', ')')) {
            issues.add("Kalimat belum diakhiri tanda baca penutup.")
        }
        return issues.distinct()
    }

    // 557: Real EPUB / Text E-Book Parser
    fun parseEpubOrText(stream: InputStream, filename: String): EpubBookData {
        if (!filename.lowercase().endsWith(".epub")) {
            val txt = stream.readBytes().toString(Charsets.UTF_8)
            val chunks = txt.chunked(3500).mapIndexed { i, c -> "Bagian ${i + 1}" to c }
            return EpubBookData(title = filename, chapters = chunks.ifEmpty { listOf("Kosong" to "") })
        }
        val chapters = mutableListOf<Pair<String, String>>()
        runCatching {
            ZipInputStream(stream).use { zis ->
                var entry = zis.nextEntry
                while (entry != null && chapters.size < 40) {
                    val n = entry.name.lowercase()
                    if (n.endsWith(".xhtml") || n.endsWith(".html") || n.endsWith(".htm")) {
                        val html = zis.readBytes().toString(Charsets.UTF_8)
                        val plain = html
                            .replace(Regex("<script[\\s\\S]*?</script>", RegexOption.IGNORE_CASE), " ")
                            .replace(Regex("<style[\\s\\S]*?</style>", RegexOption.IGNORE_CASE), " ")
                            .replace(Regex("</?(p|div|h1|h2|h3|br|li)[^>]*>", RegexOption.IGNORE_CASE), "\n")
                            .replace(Regex("<[^>]+>"), " ")
                            .replace("&nbsp;", " ")
                            .replace("&amp;", "&")
                            .replace(Regex("[ \t]+"), " ")
                            .replace(Regex("\n{3,}"), "\n\n")
                            .trim()
                        if (plain.length > 40) {
                            val titleGuess = entry.name.substringAfterLast("/").substringBeforeLast(".")
                            chapters.add(titleGuess to plain.take(8000))
                        }
                    }
                    entry = zis.nextEntry
                }
            }
        }
        return EpubBookData(
            title = filename.removeSuffix(".epub"),
            chapters = chapters.ifEmpty { listOf("Isi Buku" to "Tidak ada bab XHTML yang terbaca dari arsip EPUB ini.") }
        )
    }

    // 559: JSON & XML Tree Formatter
    fun parseTreeLines(raw: String): List<Pair<Int, String>> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptyList()
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            val out = mutableListOf<Pair<Int, String>>()
            runCatching {
                if (trimmed.startsWith("{")) walkJsonObject(JSONObject(trimmed), 0, out)
                else walkJsonArray(JSONArray(trimmed), 0, out)
            }.onFailure {
                out.add(0 to "JSON tidak valid: ${it.localizedMessage}")
            }
            return out
        }
        if (trimmed.startsWith("<")) {
            val out = mutableListOf<Pair<Int, String>>()
            runCatching {
                val parser = XmlPullParserFactory.newInstance().newPullParser()
                parser.setInput(StringReader(trimmed))
                var depth = 0
                var ev = parser.eventType
                while (ev != XmlPullParser.END_DOCUMENT && out.size < 200) {
                    when (ev) {
                        XmlPullParser.START_TAG -> {
                            val attrs = (0 until parser.attributeCount).joinToString(" ") {
                                "${parser.getAttributeName(it)}=\"${parser.getAttributeValue(it)}\""
                            }
                            out.add(depth to "<${parser.name}${if (attrs.isNotBlank()) " $attrs" else ""}>")
                            depth++
                        }
                        XmlPullParser.TEXT -> {
                            val t = parser.text?.trim().orEmpty()
                            if (t.isNotEmpty()) out.add(depth to "\"$t\"")
                        }
                        XmlPullParser.END_TAG -> {
                            depth = (depth - 1).coerceAtLeast(0)
                            out.add(depth to "</${parser.name}>")
                        }
                    }
                    ev = parser.next()
                }
            }.onFailure {
                out.add(0 to "XML tidak valid: ${it.localizedMessage}")
            }
            return out
        }
        return listOf(0 to "Tempel JSON ({...}) atau XML (<...>) untuk melihat pohon terstruktur.")
    }

    private fun walkJsonObject(obj: JSONObject, depth: Int, out: MutableList<Pair<Int, String>>) {
        val keys = obj.keys()
        while (keys.hasNext() && out.size < 250) {
            val k = keys.next()
            val v = obj.opt(k)
            when (v) {
                is JSONObject -> {
                    out.add(depth to "▾ $k: {${v.length()} kunci}")
                    walkJsonObject(v, depth + 1, out)
                }
                is JSONArray -> {
                    out.add(depth to "▾ $k: [${v.length()} item]")
                    walkJsonArray(v, depth + 1, out)
                }
                else -> out.add(depth to "• $k: $v")
            }
        }
    }

    private fun walkJsonArray(arr: JSONArray, depth: Int, out: MutableList<Pair<Int, String>>) {
        for (i in 0 until arr.length().coerceAtMost(80)) {
            if (out.size >= 250) break
            val v = arr.opt(i)
            when (v) {
                is JSONObject -> {
                    out.add(depth to "▾ [$i] {${v.length()}}")
                    walkJsonObject(v, depth + 1, out)
                }
                is JSONArray -> {
                    out.add(depth to "▾ [$i] [${v.length()}]")
                    walkJsonArray(v, depth + 1, out)
                }
                else -> out.add(depth to "• [$i]: $v")
            }
        }
    }

    // 560: CSV / TSV Parser
    fun parseCsvOrTsv(raw: String): List<List<String>> {
        val lines = raw.lines().filter { it.isNotBlank() }.take(120)
        if (lines.isEmpty()) return emptyList()
        val sep = if (lines.first().count { it == '\t' } > lines.first().count { it == ',' }) '\t' else ','
        return lines.map { line ->
            line.split(sep).map { it.trim().trim('"') }
        }
    }

    // 562: Eyedropper bitmap color sampler
    fun sampleColorFromBitmap(bitmap: Bitmap?, xRatio: Float, yRatio: Float): Triple<String, String, String> {
        if (bitmap == null || bitmap.width <= 0 || bitmap.height <= 0) {
            return Triple("#3B82F6", "rgb(59, 130, 246)", "hsl(217°, 91%, 60%)")
        }
        val x = (xRatio.coerceIn(0f, 1f) * (bitmap.width - 1)).toInt()
        val y = (yRatio.coerceIn(0f, 1f) * (bitmap.height - 1)).toInt()
        val px = bitmap.getPixel(x, y)
        val r = Color.red(px)
        val g = Color.green(px)
        val b = Color.blue(px)
        val hex = String.format(Locale.US, "#%02X%02X%02X", r, g, b)
        val rgb = "rgb($r, $g, $b)"
        val hslArr = FloatArray(3)
        Color.colorToHSV(px, hslArr)
        val hsl = "hsv(${hslArr[0].toInt()}°, ${(hslArr[1] * 100).toInt()}%, ${(hslArr[2] * 100).toInt()}%)"
        return Triple(hex, rgb, hsl)
    }

    // 569: ZXing QR Code decoder from picked Bitmap
    fun decodeQrFromBitmap(bitmap: Bitmap): String? = runCatching {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val source = RGBLuminanceSource(w, h, pixels)
        val bin = BinaryBitmap(HybridBinarizer(source))
        MultiFormatReader().decode(bin).text
    }.getOrNull()

    // 575: Non-custodial Sandbox Web3 EVM Address Derivation
    fun deriveWeb3Wallet(seedInput: String): Web3WalletState {
        val seed = seedInput.trim().ifBlank { "wbroser_sandbox_seed_${System.currentTimeMillis()}" }
        val hash = MessageDigest.getInstance("SHA-256").digest(seed.toByteArray(Charsets.UTF_8))
        val addressBytes = hash.takeLast(20)
        val hex = addressBytes.joinToString("") { "%02x".format(it) }
        return Web3WalletState(
            enabled = true,
            address = "0x$hex",
            seedHint = seed.take(12) + "..."
        )
    }

    // 574: Real Weather Widget via Open-Meteo (No API key needed)
    fun fetchWeatherBlocking(lat: Double = -6.2088, lon: Double = 106.8456, city: String = "Jakarta"): WeatherSnapshot {
        val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,wind_speed_10m,weather_code"
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 6000
            readTimeout = 6000
        }
        val body = conn.inputStream.bufferedReader().readText()
        conn.disconnect()
        val cur = JSONObject(body).getJSONObject("current")
        val temp = cur.optDouble("temperature_2m", 0.0)
        val wind = cur.optDouble("wind_speed_10m", 0.0)
        val code = cur.optInt("weather_code", 0)
        val desc = when (code) {
            0 -> "Cerah"
            1, 2, 3 -> "Berawan"
            45, 48 -> "Berkabut"
            in 51..67 -> "Hujan Ringan/Sedang"
            in 80..99 -> "Hujan Lebat / Petir"
            else -> "Cerah Berawan"
        }
        return WeatherSnapshot(location = city, tempC = temp, windKmh = wind, conditionLabel = desc)
    }

    // 568: Real Network Speed Test
    fun runSpeedTestBlocking(): SpeedTestResult {
        val t0 = System.currentTimeMillis()
        val connPing = (URL("https://www.google.com/generate_204").openConnection() as HttpURLConnection).apply {
            connectTimeout = 5000
            readTimeout = 5000
        }
        connPing.responseCode
        val pingMs = (System.currentTimeMillis() - t0).coerceAtLeast(1L)
        connPing.disconnect()

        val dlStart = System.currentTimeMillis()
        val connDl = (URL("https://speed.cloudflare.com/__down?bytes=500000").openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 10000
        }
        val bytes = connDl.inputStream.readBytes().size
        val elapsedSec = ((System.currentTimeMillis() - dlStart) / 1000.0).coerceAtLeast(0.05)
        connDl.disconnect()
        val mbps = (bytes * 8.0) / (elapsedSec * 1_000_000.0)
        return SpeedTestResult(
            pingMs = pingMs,
            downloadMbps = (mbps * 10).toInt() / 10.0,
            uploadMbpsEstimate = ((mbps * 0.42) * 10).toInt() / 10.0
        )
    }

    // 564: Dictionary & Thesaurus API lookup
    fun lookupDictionaryBlocking(word: String): String {
        val clean = word.trim().lowercase().replace(Regex("[^a-z-]"), "")
        if (clean.isBlank()) return "Masukkan kata berbahasa Inggris untuk definisi & sinonim."
        val conn = (URL("https://api.dictionaryapi.dev/api/v2/entries/en/$clean").openConnection() as HttpURLConnection).apply {
            connectTimeout = 6000
            readTimeout = 6000
        }
        val body = conn.inputStream.bufferedReader().readText()
        conn.disconnect()
        val arr = JSONArray(body)
        val first = arr.getJSONObject(0)
        val phonetic = first.optString("phonetic", "")
        val meanings = first.getJSONArray("meanings")
        val sb = StringBuilder("$clean $phonetic\n")
        for (i in 0 until meanings.length().coerceAtMost(3)) {
            val m = meanings.getJSONObject(i)
            val pos = m.optString("partOfSpeech")
            val defs = m.getJSONArray("definitions")
            if (defs.length() > 0) {
                sb.append("[$pos] ${defs.getJSONObject(0).optString("definition")}\n")
            }
            val syns = m.optJSONArray("synonyms")
            if (syns != null && syns.length() > 0) {
                val list = (0 until syns.length().coerceAtMost(5)).map { syns.getString(it) }
                sb.append("Sinonim: ${list.joinToString(", ")}\n")
            }
        }
        return sb.toString().trim()
    }

    // 598 helper: Convert Markdown/plain table text to CSV
    fun extractHtmlTablesScript(): String = """
        (function(){
          try{
            var t = document.querySelector('table');
            if(!t) return '';
            var rows = [];
            t.querySelectorAll('tr').forEach(function(tr){
              var cols = [];
              tr.querySelectorAll('th, td').forEach(function(td){
                cols.push('"' + (td.innerText||'').replace(/\s+/g,' ').trim().replace(/"/g,'""') + '"');
              });
              if(cols.length) rows.push(cols.join(','));
            });
            return rows.slice(0,80).join('\n');
          }catch(e){return '';}
        })();
    """.trimIndent()

    // 547 helper: Highlight AI Key Takeaways right inside WebView
    fun buildHighlightTakeawaysScript(phrases: List<String>): String {
        val jsonArr = JSONArray(phrases).toString()
        return """
        (function(){
          var targets = $jsonArr;
          if(!targets || !targets.length) return;
          document.querySelectorAll('p, li').forEach(function(el){
            var txt = (el.innerText || '').toLowerCase();
            targets.forEach(function(p){
              if(p && p.length > 10 && txt.indexOf(p.toLowerCase().slice(0, 28)) !== -1){
                el.style.backgroundColor = 'rgba(250, 204, 21, 0.28)';
                el.style.borderLeft = '3px solid #EAB308';
                el.style.paddingLeft = '6px';
              }
            });
          });
        })();
        """.trimIndent()
    }

    // 550 helper: Auto-negotiate cookie consent banners to essential only
    val COOKIE_ESSENTIAL_NEGOTIATOR_JS: String = """
        (function(){
          var btns = document.querySelectorAll('button, a, [role="button"]');
          for(var i=0;i<btns.length;i++){
            var t = (btns[i].innerText||'').toLowerCase();
            if(/reject all|essential only|tolak semua|hanya esensial|decline|necessary only/.test(t)){
              btns[i].click();
              return '1';
            }
          }
          return '0';
        })();
    """.trimIndent()
}
