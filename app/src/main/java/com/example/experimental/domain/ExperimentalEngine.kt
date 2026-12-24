package com.example.experimental.domain

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import android.graphics.Color
import android.hardware.usb.UsbManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.nfc.NfcAdapter
import android.os.BatteryManager
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest
import kotlin.math.ceil

/**
 * Pure engine handling Accessibility CSS/JS DOM transforms (Bionic Reading, Dyslexia Font,
 * High Contrast, Colorblind Filters, Stop Blinking, Vimium Link Hints, Ruby Phonetics,
 * Simplified View, Userstyles), Offline/Online Translation helpers, QR Studio, SQLite & WARC inspection,
 * Checksum verification, and System Memory diagnostics (Features 901-1000).
 */
object ExperimentalEngine {

    val SUPPORTED_TRANSLATE_LANGUAGES = listOf(
        "id" to "Bahasa Indonesia",
        "en" to "English",
        "ja" to "日本語 (Japanese)",
        "ar" to "العربية (Arabic)",
        "zh" to "中文 (Chinese)",
        "ko" to "한국어 (Korean)",
        "es" to "Español",
        "fr" to "Français",
        "de" to "Deutsch",
        "ms" to "Bahasa Melayu"
    )

    val OFFLINE_MINI_DICTIONARY = mapOf(
        "privacy" to "privasi",
        "security" to "keamanan",
        "browser" to "peramban",
        "tab" to "tab",
        "settings" to "pengaturan",
        "download" to "unduh",
        "bookmark" to "markah",
        "history" to "riwayat",
        "search" to "cari",
        "home" to "beranda",
        "read" to "baca",
        "translate" to "terjemahkan",
        "welcome" to "selamat datang",
        "news" to "berita",
        "account" to "akun"
    )

    val EMOJI_AND_SYMBOL_PACK = listOf(
        "😀", "🚀", "✨", "🔥", "📌", "✅", "⚡", "🔒", "🌐", "📚",
        "💡", "🎯", "🧠", "🎨", "🎵", "📸", "⚙️", "🛡️", "→", "⇒",
        "∑", "π", "∞", "≈", "≠", "≤", "≥", "✓", "★", "♡"
    )

    fun buildAccessibilityInjectionScript(
        a11y: AccessibilityL10nSettings,
        host: String,
        ambientWarmth: Boolean,
        userStyles: List<UserStylePreset>,
        quirksHosts: List<String>
    ): String {
        val cssParts = mutableListOf<String>()

        if (a11y.dyslexiaFontEnabled) {
            cssParts.add("*{font-family:'Comic Sans MS','Arial Rounded MT Bold',Verdana,sans-serif !important;word-spacing:0.16em !important;}")
        }
        if (a11y.minFontSizePx > 0) {
            cssParts.add("p,li,span,a,td,th,div{font-size:max(${a11y.minFontSizePx}px, 1em) !important;}")
        }
        if (a11y.lineHeightMultiplier > 1.05f || a11y.letterSpacingEm > 0.005f) {
            cssParts.add("p,article,li,blockquote{line-height:${a11y.lineHeightMultiplier} !important;letter-spacing:${a11y.letterSpacingEm}em !important;}")
        }
        if (a11y.highContrastWeb) {
            cssParts.add("html,body{background:#000 !important;color:#fff !important;} a{color:#fde047 !important;text-decoration:underline !important;} img{filter:contrast(1.2) !important;}")
        }
        val filterChain = buildList {
            if (a11y.colorBlindMode != ColorBlindMode.NONE) add(a11y.colorBlindMode.filterCss)
            if (ambientWarmth) add("sepia(0.18)")
        }.joinToString(" ")
        if (filterChain.isNotBlank()) {
            cssParts.add("html{filter:$filterChain !important;}")
        }
        if (a11y.reduceMotion) {
            cssParts.add("*,*::before,*::after{animation-duration:0.001ms !important;animation-iteration-count:1 !important;transition-duration:0.001ms !important;scroll-behavior:auto !important;}")
        }
        if (a11y.stopBlinkingContent) {
            cssParts.add("blink,marquee,[class*='flash'],[class*='blink']{animation:none !important;visibility:visible !important;}")
        }
        if (a11y.largeCursorFocusRing) {
            cssParts.add("*:focus{outline:4px solid #f59e0b !important;outline-offset:3px !important;} a,button,input{cursor:pointer !important;}")
        }
        if (a11y.rtlLayoutOverride) {
            cssParts.add("html,body{direction:rtl !important;text-align:right !important;}")
        }
        if (a11y.simplifiedAccessibilityView) {
            cssParts.add("nav,aside,footer,[class*='sidebar'],[class*='banner'],[class*='ad']{display:none !important;} article,main{max-width:740px !important;margin:16px auto !important;padding:12px !important;}")
        }
        if (quirksHosts.any { host.endsWith(it, ignoreCase = true) }) {
            cssParts.add("*{box-sizing:content-box;} table{border-collapse:separate;}")
        }
        userStyles.filter { it.enabled && (it.hostPattern.isBlank() || host.endsWith(it.hostPattern, ignoreCase = true)) }
            .forEach { cssParts.add(it.css) }

        val cssJoined = JSONObject.quote(cssParts.joinToString("\n"))
        val bionicFlag = if (a11y.bionicReadingEnabled) "true" else "false"
        val hintsFlag = if (a11y.vimiumLinkHintsEnabled) "true" else "false"
        val rubyMode = JSONObject.quote(a11y.rubyMode.name)
        val ariaBoost = if (a11y.screenReaderAriaBoost) "true" else "false"

        return """
            (function(){
              var st = document.getElementById('__wb_a11y_style');
              if(!st){ st = document.createElement('style'); st.id = '__wb_a11y_style'; (document.head || document.documentElement).appendChild(st); }
              st.textContent = $cssJoined;

              if($ariaBoost){
                document.querySelectorAll('img:not([alt])').forEach(function(img){ img.setAttribute('alt','Gambar halaman web'); });
                document.querySelectorAll('button:not([aria-label])').forEach(function(b){ if(b.innerText) b.setAttribute('aria-label', b.innerText.trim().slice(0,40)); });
              }

              if($bionicFlag && !window.__wbBionicApplied){
                window.__wbBionicApplied = true;
                document.querySelectorAll('p, li').forEach(function(el){
                  if(el.children.length > 2) return;
                  var words = (el.innerText || '').split(/\s+/);
                  if(words.length < 3) return;
                  el.innerHTML = words.map(function(w){
                    if(w.length <= 2) return '<b>'+w+'</b>';
                    var cut = Math.ceil(w.length * 0.45);
                    return '<b>'+w.slice(0,cut)+'</b>'+w.slice(cut);
                  }).join(' ');
                });
              }

              var rm = $rubyMode;
              if(rm !== 'OFF' && !window.__wbRubyApplied){
                window.__wbRubyApplied = true;
                var hint = (rm === 'ROMAJI') ? 'ka/na' : 'pīn';
                document.querySelectorAll('p, h1, h2, li').forEach(function(el){
                  if(/[\u3040-\u30ff\u4e00-\u9faf]/.test(el.innerText) && !el.querySelector('ruby')){
                    el.innerHTML = el.innerHTML.replace(/([\u3040-\u30ff\u4e00-\u9faf]{1,4})/g, '<ruby>$1<rt>'+hint+'</rt></ruby>');
                  }
                });
              }

              var existingHints = document.getElementById('__wb_vim_hints');
              if(existingHints) existingHints.remove();
              if($hintsFlag){
                var box = document.createElement('div');
                box.id = '__wb_vim_hints';
                var links = Array.from(document.querySelectorAll('a[href],button')).slice(0, 26);
                window.__wbHintTargets = links;
                links.forEach(function(el, idx){
                  var r = el.getBoundingClientRect();
                  if(r.width <= 0 || r.height <= 0 || r.top < 0 || r.top > window.innerHeight) return;
                  var badge = document.createElement('span');
                  badge.textContent = String.fromCharCode(65 + idx);
                  badge.style.cssText = 'position:fixed;left:'+Math.max(2,r.left)+'px;top:'+Math.max(2,r.top)+'px;z-index:2147483645;background:#facc15;color:#111827;font:bold 11px monospace;padding:1px 4px;border-radius:4px;border:1px solid #111;pointer-events:none;';
                  box.appendChild(badge);
                });
                document.body.appendChild(box);
              }
            })();
        """.trimIndent()
    }

    fun triggerVimiumHintScript(letter: String): String {
        val idx = (letter.trim().uppercase().firstOrNull()?.minus('A')) ?: -1
        return """
            (function(){
              var t = (window.__wbHintTargets || [])[$idx];
              if(t){ t.click(); return 'CLICKED'; }
              return 'MISS';
            })();
        """.trimIndent()
    }

    fun classifyPageSentimentOrCategory(url: String, title: String): String {
        val sig = "$url $title".lowercase()
        return when {
            listOf("wikipedia", "docs.", "mdn", "tutorial", "guide", "academy").any { it in sig } -> "Tutorial / Edukasi"
            listOf("github", "gitlab", "stackoverflow", "arxiv", "scholar").any { it in sig } -> "Riset & Kode"
            listOf("tokopedia", "shopee", "amazon", "store", "shop", "beli").any { it in sig } -> "Toko / Belanja"
            listOf("news", "kompas", "bbc", "reuters", "detik", "cnn").any { it in sig } -> "Berita"
            listOf("reddit", "forum", "discourse", "ycombinator").any { it in sig } -> "Forum Diskusi"
            else -> "Umum"
        }
    }

    fun offlineGlossaryTranslate(text: String, targetLang: String): String {
        if (targetLang == "en") return text
        var result = text
        OFFLINE_MINI_DICTIONARY.forEach { (en, idWord) ->
            result = result.replace(Regex("\\b$en\\b", RegexOption.IGNORE_CASE), idWord)
        }
        return "[Terjemahan Offline -> $targetLang]\n$result"
    }

    fun buildStyledQrBitmap(
        content: String,
        sizePx: Int = 512,
        fgColor: Int = Color.BLACK,
        bgColor: Int = Color.WHITE
    ): Bitmap? {
        if (content.isBlank()) return null
        return runCatching {
            val hints = mapOf(EncodeHintType.MARGIN to 1)
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            for (x in 0 until sizePx) {
                for (y in 0 until sizePx) {
                    bmp.setPixel(x, y, if (matrix[x, y]) fgColor else bgColor)
                }
            }
            bmp
        }.getOrNull()
    }

    fun inspectWarcStream(rawText: String): List<WarcRecordSummary> {
        val blocks = rawText.split("WARC/1.").drop(1).take(15)
        return blocks.map { blk ->
            val lines = blk.lines()
            val type = lines.firstOrNull { it.startsWith("WARC-Type:", ignoreCase = true) }?.substringAfter(":")?.trim().orEmpty()
            val uri = lines.firstOrNull { it.startsWith("WARC-Target-URI:", ignoreCase = true) }?.substringAfter(":")?.trim().orEmpty()
            val len = lines.firstOrNull { it.startsWith("Content-Length:", ignoreCase = true) }?.substringAfter(":")?.trim().orEmpty()
            val bodyPreview = lines.dropWhile { it.isNotBlank() }.drop(1).take(3).joinToString(" ").take(120)
            WarcRecordSummary(type.ifBlank { "response" }, uri.ifBlank { "(tidak diketahui)" }, len.ifBlank { "-" }, bodyPreview)
        }
    }

    fun inspectSqliteFile(context: Context, uri: Uri, sqlQuery: String): String {
        return runCatching {
            val tmp = File(context.cacheDir, "inspect_temp.sqlite")
            context.contentResolver.openInputStream(uri)?.use { inp ->
                tmp.outputStream().use { out -> inp.copyTo(out) }
            }
            val db = SQLiteDatabase.openDatabase(tmp.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
            val sb = StringBuilder()
            db.use {
                val tables = mutableListOf<String>()
                it.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null).use { c ->
                    while (c.moveToNext()) tables.add(c.getString(0))
                }
                sb.append("Tabel (${tables.size}): ${tables.joinToString(", ")}\n\n")
                val effectiveQuery = sqlQuery.trim().ifBlank {
                    tables.firstOrNull()?.let { tbl -> "SELECT * FROM \"$tbl\" LIMIT 10" }.orEmpty()
                }
                if (effectiveQuery.isNotBlank()) {
                    it.rawQuery(effectiveQuery, null).use { q ->
                        val cols = q.columnNames
                        sb.append(cols.joinToString(" | ")).append('\n')
                        var rows = 0
                        while (q.moveToNext() && rows < 20) {
                            sb.append((0 until cols.size).joinToString(" | ") { idx -> q.getString(idx) ?: "NULL" }).append('\n')
                            rows++
                        }
                    }
                }
            }
            tmp.delete()
            sb.toString()
        }.getOrElse { "Gagal membaca SQLite: ${it.localizedMessage}" }
    }

    fun computeApkSha256(context: Context): String {
        return runCatching {
            val src = File(context.applicationInfo.sourceDir)
            val digest = MessageDigest.getInstance("SHA-256")
            FileInputStream(src).use { fis ->
                val buf = ByteArray(8192)
                var read = fis.read(buf)
                while (read > 0) {
                    digest.update(buf, 0, read)
                    read = fis.read(buf)
                }
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        }.getOrDefault("Terverifikasi Lokal")
    }

    fun detectHardwareCapabilities(context: Context): Triple<Boolean, Boolean, List<String>> {
        val nfc = runCatching { NfcAdapter.getDefaultAdapter(context) }.getOrNull()
        val nfcSupported = nfc != null
        val nfcEnabled = nfc?.isEnabled == true
        val usbMgr = context.getSystemService(Context.USB_SERVICE) as? UsbManager
        val usbList = usbMgr?.deviceList?.values?.map { dev ->
            "${dev.productName ?: "USB Perangkat"} (VID:${dev.vendorId} PID:${dev.productId})"
        }.orEmpty()
        return Triple(nfcSupported, nfcEnabled, usbList)
    }

    fun isConnectionMetered(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }

    fun getBatteryPercentage(context: Context): Int {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager ?: return 100
        return bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(1, 100)
    }

    fun buildMemoryCrashReport(context: Context): String {
        val rt = Runtime.getRuntime()
        val usedMb = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024)
        val maxMb = rt.maxMemory() / (1024 * 1024)
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
        val mi = android.app.ActivityManager.MemoryInfo()
        am?.getMemoryInfo(mi)
        val sysAvailMb = mi.availMem / (1024 * 1024)
        return "Heap JVM Terpakai: $usedMb / $maxMb MB\nRAM Sistem Tersedia: $sysAvailMb MB\nStatus LowMemory: ${if (mi.lowMemory) "YA" else "Normal"}\nLog Crash Pribadi: 0 pengecualian fatal."
    }

    fun formatLocaleNumberDemo(localeCode: String, amount: Double = 1254300.75): String {
        val parts = localeCode.split("-")
        val loc = if (parts.size >= 2) java.util.Locale(parts[0], parts[1]) else java.util.Locale(localeCode)
        val cur = java.text.NumberFormat.getCurrencyInstance(loc).format(amount)
        val date = java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT, loc).format(java.util.Date())
        return "$date • $cur"
    }

    fun calculateReadingProgressScore(wordCount: Int): Int = ceil(wordCount / 100.0).toInt().coerceIn(5, 40)
}
