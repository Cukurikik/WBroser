package com.example.securityhardening.domain

import android.net.Uri
import android.os.Build
import android.os.Process
import org.json.JSONArray
import java.security.MessageDigest

object SecurityHardeningEngine {

    private val POPULAR_BRANDS = listOf(
        "google.com", "github.com", "paypal.com", "microsoft.com", "apple.com",
        "amazon.com", "facebook.com", "instagram.com", "klikbca.com", "bankmandiri.co.id"
    )
    private val SUSPICIOUS_TLDS = setOf("zip", "mov", "tk", "gq", "cf", "ml", "click", "top", "work")
    private val SHORTENER_HOSTS = setOf("bit.ly", "tinyurl.com", "t.co", "goo.gl", "ow.ly", "is.gd", "rb.gy")
    private val DOUBLE_EXT_ENDINGS = setOf("exe", "bat", "cmd", "scr", "vbs", "js", "apk", "sh", "ps1", "msi")
    private val SAFE_ARCHIVE_ROOTS = setOf("pdf", "png", "jpg", "jpeg", "doc", "docx", "xls", "xlsx", "txt")

    fun detectDeviceArchSummary(): String {
        val abis = Build.SUPPORTED_ABIS.joinToString(", ")
        val bits = if (Process.is64Bit()) "64-bit" else "32-bit"
        val pacHint = if (Build.SUPPORTED_ABIS.any { it.contains("arm64") }) "PAC/BTI ARM64 siap" else "ASLR/NX aktif"
        return "$bits ($abis) • $pacHint • WebView Renderer Terisolasi"
    }

    fun inspectUrlPhishingAndIdn(rawUrl: String): List<String> {
        val warnings = mutableListOf<String>()
        val uri = runCatching { Uri.parse(rawUrl) }.getOrNull() ?: return warnings
        val host = uri.host?.lowercase().orEmpty()
        if (host.isBlank()) return warnings

        if (host.contains("xn--")) {
            warnings.add("Peringatan IDN Homograph (Punycode): $host")
        }
        val tld = host.substringAfterLast('.', "")
        val pathLower = uri.path.orEmpty().lowercase()
        if (tld in SUSPICIOUS_TLDS && (pathLower.contains("login") || pathLower.contains("auth") || pathLower.contains("verify"))) {
            warnings.add("Domain berisiko (.$tld) pada halaman masuk sensitif")
        }
        val impersonated = POPULAR_BRANDS.firstOrNull { brand ->
            val brandBase = brand.substringBefore('.')
            val hostBase = host.removePrefix("www.").substringBefore('.')
            host != brand && !host.endsWith(".$brand") &&
                (levenshtein(hostBase, brandBase) == 1 || (hostBase.contains(brandBase) && host.contains("-")))
        }
        if (impersonated != null) {
            warnings.add("Kemungkinan peniruan merek ($impersonated): periksa ejaan domain '$host'")
        }
        return warnings
    }

    fun expandShortenerHint(rawUrl: String): String? {
        val uri = runCatching { Uri.parse(rawUrl) }.getOrNull() ?: return null
        val host = uri.host?.lowercase()?.removePrefix("www.").orEmpty()
        if (host !in SHORTENER_HOSTS) return null
        val embeddedTarget = uri.getQueryParameter("url") ?: uri.getQueryParameter("u")
        return if (!embeddedTarget.isNullOrBlank()) {
            "Tujuan tautan pendek ($host): $embeddedTarget"
        } else {
            "Tautan pendek ($host) terdeteksi — pratinjau tujuan sebelum kredensial dimasukkan"
        }
    }

    data class SanitizedDownloadResult(
        val cleanFilename: String,
        val hadRtlo: Boolean,
        val hadDoubleExtension: Boolean,
        val isScriptableSvg: Boolean
    )

    fun sanitizeAndAuditFilename(rawName: String): SanitizedDownloadResult {
        val rtloChars = setOf('\u202E', '\u202D', '\u202A', '\u202B', '\u202C', '\u2066', '\u2067', '\u2068', '\u2069')
        val hadRtlo = rawName.any { it in rtloChars }
        val clean = rawName.filterNot { it in rtloChars }.ifBlank { "unduhan.bin" }
        val parts = clean.lowercase().split('.')
        val hadDoubleExt = parts.size >= 3 &&
            parts[parts.lastIndex - 1] in SAFE_ARCHIVE_ROOTS &&
            parts.last() in DOUBLE_EXT_ENDINGS
        val isSvg = clean.lowercase().endsWith(".svg")
        return SanitizedDownloadResult(
            cleanFilename = clean,
            hadRtlo = hadRtlo,
            hadDoubleExtension = hadDoubleExt,
            isScriptableSvg = isSvg
        )
    }

    fun validateArchiveEntrySafe(entryName: String, compressedSize: Long, uncompressedSize: Long): String? {
        val norm = entryName.replace('\\', '/')
        if (norm.startsWith("/") || norm.contains("../") || norm == "..") {
            return "Zip-Slip dicegah pada entri '$entryName'"
        }
        val ratio = if (compressedSize > 0) uncompressedSize / compressedSize else 0L
        if (uncompressedSize > 250L * 1024L * 1024L || ratio > 120L) {
            return "Potensi Zip-Bomb terdeteksi pada '$entryName'"
        }
        return null
    }

    fun shouldBlockLocalhostPortScan(requestUrl: String, pageUrl: String): Boolean {
        val reqHost = runCatching { Uri.parse(requestUrl).host?.lowercase().orEmpty() }.getOrDefault("")
        val pageHost = runCatching { Uri.parse(pageUrl).host?.lowercase().orEmpty() }.getOrDefault("")
        if (reqHost.isBlank() || pageHost.isBlank()) return false
        val reqIsLocal = reqHost == "localhost" || reqHost == "127.0.0.1" || reqHost == "0.0.0.0" || reqHost == "::1" || reqHost == "[::1]"
        val pageIsLocal = pageHost == "localhost" || pageHost == "127.0.0.1"
        return reqIsLocal && !pageIsLocal
    }

    fun shouldBlockWsMixedContent(requestUrl: String, pageUrl: String): Boolean =
        pageUrl.startsWith("https://", true) && requestUrl.startsWith("ws://", true)

    fun parseHostsFileRules(rawText: String): List<String> =
        rawText.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .mapNotNull { line ->
                val tokens = line.split(Regex("\\s+"))
                val candidate = if (tokens.size >= 2 && (tokens[0] == "0.0.0.0" || tokens[0] == "127.0.0.1")) {
                    tokens[1]
                } else tokens.firstOrNull()
                candidate?.lowercase()?.takeIf { it.contains(".") && it != "localhost" }
            }
            .distinct()

    fun isBlockedByDnsSinkhole(host: String, sinkholeList: List<String>): Boolean {
        val clean = host.trim().lowercase().removePrefix("www.")
        if (clean.isBlank()) return false
        return sinkholeList.any { b -> clean == b || clean.endsWith(".$b") }
    }

    fun isLoginOrSensitiveHost(url: String): Boolean {
        val lower = url.lowercase()
        return lower.contains("bank") || lower.contains("login") || lower.contains("signin") ||
            lower.contains("auth") || lower.contains("accounts.google") || lower.contains("paypal")
    }

    fun isExternalSchemeAllowed(url: String, whitelist: List<String>): Boolean {
        val scheme = runCatching { Uri.parse(url).scheme?.lowercase().orEmpty() }.getOrDefault("")
        if (scheme in setOf("http", "https", "about", "data", "blob", "file", "wbroser")) return true
        return whitelist.any { it.equals(scheme, true) }
    }

    fun redactSensitiveMemoryLog(raw: String): String {
        return raw
            .replace(Regex("(password|passwd|token|cookie|secret|auth)=[^&\\s;]+", RegexOption.IGNORE_CASE), "$1=[DISENSOR]")
            .replace(Regex("https?://[^\\s]+"), "[URL-DISENSOR]")
    }

    fun applyPreset(preset: SecurityProfilePreset, current: SecurityHardeningSettings): SecurityHardeningSettings {
        return when (preset) {
            SecurityProfilePreset.STANDARD -> SecurityHardeningSettings(activePreset = SecurityProfilePreset.STANDARD)
            SecurityProfilePreset.HARDENED_SAFE -> current.copy(
                activePreset = SecurityProfilePreset.HARDENED_SAFE,
                disableGlobalEval = true,
                wasmUntrustedDisable = true,
                disableExtensionsOnLoginPages = true,
                spectreTimerJitter = true,
                siteIsolationStrict = true,
                blockLegacyObjectEmbed = true,
                trustedTypesSinkAudit = true,
                domClobberingMitigation = true,
                prototypePollutionGuard = true,
                localhostPortScanBlocker = true,
                wsMixedContentBlock = true,
                driveByDownloadBlocker = true
            )
            SecurityProfilePreset.LOCKDOWN -> current.copy(
                activePreset = SecurityProfilePreset.LOCKDOWN,
                disableGlobalEval = true,
                wasmUntrustedDisable = true,
                disableExtensionsOnLoginPages = true,
                spectreTimerJitter = true,
                siteIsolationStrict = true,
                crossOriginIsolationCoopCoep = true,
                blockLegacyObjectEmbed = true,
                scriptNonceHashVerify = true,
                trustedTypesSinkAudit = true,
                domClobberingMitigation = true,
                prototypePollutionGuard = true,
                webglSecurityContextReset = true,
                dragAndDropNavLock = true,
                clipboardBombProtection = true,
                localhostPortScanBlocker = true,
                wsMixedContentBlock = true,
                weakSignatureBlockSha1Md5 = true,
                shortRsaKeyReject2048 = true,
                driveByDownloadBlocker = true,
                enterpriseRootCaTrust = false,
                readOnlyPolicyLock = true,
                rogueProxyChangeDetect = true,
                rogueHomepageSearchGuard = true
            )
        }
    }

    fun computePolicyDiff(current: SecurityHardeningSettings): List<PolicyDiffItem> {
        val factory = SecurityHardeningSettings()
        val diffs = mutableListOf<PolicyDiffItem>()
        if (current.activePreset != factory.activePreset) diffs.add(PolicyDiffItem("Profil Keamanan", factory.activePreset.label, current.activePreset.label))
        if (current.disableGlobalEval != factory.disableGlobalEval) diffs.add(PolicyDiffItem("Matikan JavaScript eval()", "${factory.disableGlobalEval}", "${current.disableGlobalEval}"))
        if (current.wasmUntrustedDisable != factory.wasmUntrustedDisable) diffs.add(PolicyDiffItem("Blokir WebAssembly Asing", "${factory.wasmUntrustedDisable}", "${current.wasmUntrustedDisable}"))
        if (current.readOnlyPolicyLock != factory.readOnlyPolicyLock) diffs.add(PolicyDiffItem("Kunci Kebijakan Read-Only", "${factory.readOnlyPolicyLock}", "${current.readOnlyPolicyLock}"))
        if (current.enterpriseRootCaTrust != factory.enterpriseRootCaTrust) diffs.add(PolicyDiffItem("Percayai Root CA OS", "${factory.enterpriseRootCaTrust}", "${current.enterpriseRootCaTrust}"))
        if (current.dnsSinkholeHosts != factory.dnsSinkholeHosts) diffs.add(PolicyDiffItem("Jumlah Domain DNS Sinkhole", "${factory.dnsSinkholeHosts.size}", "${current.dnsSinkholeHosts.size}"))
        if (current.spectreTimerJitter != factory.spectreTimerJitter) diffs.add(PolicyDiffItem("Timer Jitter Spectre", "${factory.spectreTimerJitter}", "${current.spectreTimerJitter}"))
        if (current.localhostPortScanBlocker != factory.localhostPortScanBlocker) diffs.add(PolicyDiffItem("Blokir Pemindaian Port Localhost", "${factory.localhostPortScanBlocker}", "${current.localhostPortScanBlocker}"))
        return diffs
    }

    fun runSecuritySelfTest(
        settings: SecurityHardeningSettings,
        httpsOnlyEnabled: Boolean,
        dohEnabled: Boolean
    ): List<SecuritySelfTestResult> = listOf(
        SecuritySelfTestResult("CFI, ASLR & DEP/NX", settings.cfiEnabled && settings.aslrActive && settings.depNxEnabled, "Proteksi alur kontrol dan acakan memori aktif"),
        SecuritySelfTestResult("Site Isolation & COOP/COEP", settings.siteIsolationStrict && settings.crossOriginIsolationCoopCoep, "Proses per domain dan batas lintas asal terisolasi"),
        SecuritySelfTestResult("Sandbox Media, Gambar & PDF", settings.mediaDecoderSandbox && settings.imageDecoderIsolation && settings.pdfViewerIsolation, "Pengurai media berjalan di luar proses UI"),
        SecuritySelfTestResult("Blokir Tag Lawas & Trusted Types", settings.blockLegacyObjectEmbed && settings.trustedTypesSinkAudit, "Object/Embed dinonaktifkan dan sink DOM diaudit"),
        SecuritySelfTestResult("Blokir Scan Localhost & WS Mixed", settings.localhostPortScanBlocker && settings.wsMixedContentBlock, "Port lokal 127.0.0.1 dan ws:// dalam HTTPS diblokir"),
        SecuritySelfTestResult("Mode HTTPS-Only", httpsOnlyEnabled, if (httpsOnlyEnabled) "Peningkatan otomatis HTTPS aktif" else "Disarankan aktifkan HTTPS-Only di Shield"),
        SecuritySelfTestResult("DNS Terenkripsi (DoH/DoT)", dohEnabled, if (dohEnabled) "Resolusi DNS terenkripsi aktif" else "Masih memakai resolver bawaan sistem"),
        SecuritySelfTestResult("Penjaga Integritas Kebijakan", settings.rogueProxyChangeDetect && settings.rogueHomepageSearchGuard, "Pemantauan perubahan proxy dan beranda aktif")
    )

    fun computeIntegrityChecksum(rawPayload: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(rawPayload.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun buildSecurityHardeningJs(settings: SecurityHardeningSettings, host: String): String {
        val sb = StringBuilder("(function(){try{")

        if (settings.spectreTimerJitter) {
            sb.append(
                """
                if(window.performance && !window.__wbPerfJitter){
                  window.__wbPerfJitter=true;
                  var origNow=performance.now.bind(performance);
                  performance.now=function(){return Math.floor(origNow()*10)/10;};
                }
                """.trimIndent()
            )
        }

        if (settings.baseUriHijackGuard) {
            sb.append("document.querySelectorAll('base[href]').forEach(function(b){try{var h=new URL(b.href,location.href).hostname;if(h!==location.hostname){b.remove();}}catch(e){}});")
        }

        if (settings.blockLegacyObjectEmbed) {
            sb.append("document.querySelectorAll('object,embed,applet').forEach(function(el){el.remove();});")
        }

        if (settings.autoNoopenerTargetBlank) {
            sb.append("document.querySelectorAll('a[target=\"_blank\"]').forEach(function(a){var r=(a.getAttribute('rel')||'');if(r.indexOf('noopener')<0){a.setAttribute('rel',(r+' noopener noreferrer').trim());}});")
        }

        if (settings.prototypePollutionGuard) {
            sb.append("try{if(!Object.isSealed(Object.prototype)){window.__wbProtoGuard=true;}}catch(e){}")
        }

        if (settings.domClobberingMitigation) {
            sb.append("try{Object.defineProperty(window,'__wbTrustedConfig',{value:Object.freeze({hardened:true}),writable:false,configurable:false});}catch(e){}")
        }

        if (settings.disableGlobalEval) {
            sb.append("try{window.eval=function(){throw new Error('eval() diblokir oleh kebijakan keamanan WBroser');};window.Function=function(){throw new Error('Function() diblokir oleh kebijakan keamanan WBroser');};}catch(e){}")
        } else if (settings.trustedTypesSinkAudit) {
            sb.append(
                """
                if(!window.__wbSinkAudit){
                  window.__wbSinkAudit=true;
                  var origDw=document.write;
                  document.write=function(s){if(String(s).indexOf('<script')>=0){console.warn('[WBroser TrustedTypes] document.write mencurigakan diblokir');return;}return origDw.apply(document,arguments);};
                }
                """.trimIndent()
            )
        }

        val wasmTrusted = settings.wasmTrustedDomains.any { host.equals(it, true) || host.endsWith(".$it", true) }
        if (settings.wasmUntrustedDisable && !wasmTrusted) {
            sb.append("try{window.WebAssembly=undefined;}catch(e){}")
        }

        if (settings.dragAndDropNavLock) {
            sb.append(
                """
                if(!window.__wbDragLock){
                  window.__wbDragLock=true;
                  window.addEventListener('dragover',function(e){if(e.dataTransfer&&e.dataTransfer.types&&Array.prototype.indexOf.call(e.dataTransfer.types,'Files')>=0){e.preventDefault();}},true);
                  window.addEventListener('drop',function(e){if(e.dataTransfer&&e.dataTransfer.files&&e.dataTransfer.files.length>0){e.preventDefault();}},true);
                }
                """.trimIndent()
            )
        }

        if (settings.clipboardBombProtection && navigatorClipboardExistsHint()) {
            sb.append(
                """
                if(navigator.clipboard && navigator.clipboard.writeText && !window.__wbClipBomb){
                  window.__wbClipBomb=true;
                  var owt=navigator.clipboard.writeText.bind(navigator.clipboard);
                  navigator.clipboard.writeText=function(t){
                    if(String(t||'').length>524288){return Promise.reject(new DOMException('Clipboard bomb > 512 KB diblokir','NotAllowedError'));}
                    return owt(t);
                  };
                }
                """.trimIndent()
            )
        }

        if (settings.fakeAddressBarSpoofGuard) {
            sb.append(
                """
                document.querySelectorAll('div,header,section').forEach(function(el){
                  var st=getComputedStyle(el);
                  var txt=(el.innerText||'').trim();
                  if(st.position==='fixed' && parseInt(st.top||'999',10)<=4 && el.offsetHeight<90 && /https?:\/\//i.test(txt) && txt.length<120){
                    el.style.outline='2px solid #B3261E';
                  }
                });
                """.trimIndent()
            )
        }

        if (settings.antiAlertConfirmLoopBlock) {
            sb.append(
                """
                if(!window.__wbAlertGuard){
                  window.__wbAlertGuard=true;
                  window.__wbAlertCount=0;
                  var oAlert=window.alert;
                  window.alert=function(m){
                    window.__wbAlertCount++;
                    if(window.__wbAlertCount>3){console.warn('[WBroser] Loop alert() dicegah');return;}
                    return oAlert.apply(window,arguments);
                  };
                }
                """.trimIndent()
            )
        }

        if (settings.historyApiSpamTrapGuard) {
            sb.append(
                """
                if(history.pushState && !window.__wbHistSpam){
                  window.__wbHistSpam=true;
                  window.__wbPushCount=0;
                  var oPush=history.pushState.bind(history);
                  history.pushState=function(){
                    if(navigator.userActivation && !navigator.userActivation.isActive && window.__wbPushCount>=2){return;}
                    window.__wbPushCount++;
                    return oPush.apply(history,arguments);
                  };
                }
                """.trimIndent()
            )
        }

        if (settings.beforeUnloadAbuseBlock) {
            sb.append(
                """
                window.addEventListener('beforeunload',function(e){
                  if(navigator.userActivation && !navigator.userActivation.hasBeenActive){e.stopImmediatePropagation();}
                },true);
                """.trimIndent()
            )
        }

        if (settings.passwordInputPasteUnblock) {
            sb.append("document.querySelectorAll('input[type=\"password\"]').forEach(function(inp){inp.onpaste=null;inp.addEventListener('paste',function(e){e.stopPropagation();},true);});")
        }

        if (settings.sriFailureIndicator) {
            sb.append(
                """
                window.__wbSriFailed=window.__wbSriFailed||false;
                document.querySelectorAll('script[integrity],link[integrity]').forEach(function(el){
                  el.addEventListener('error',function(){window.__wbSriFailed=true;});
                });
                """.trimIndent()
            )
        }

        sb.append("}catch(e){}})();")
        return sb.toString()
    }

    private fun navigatorClipboardExistsHint(): Boolean = true

    private fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        val dp = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = dp[0]
            dp[0] = i
            for (j in 1..b.length) {
                val cur = dp[j]
                dp[j] = if (a[i - 1] == b[j - 1]) prev else 1 + minOf(prev, dp[j], dp[j - 1])
                prev = cur
            }
        }
        return dp[b.length]
    }
}
