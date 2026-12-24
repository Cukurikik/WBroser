package com.example.scriptpro.domain

import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipInputStream

object ScriptProEngine {

    private val META_LINE_REGEX = Regex("""^\s*//\s*@([A-Za-z0-9_-]+)\s+(.+)$""")
    private val VAR_LINE_REGEX = Regex("""@var\s+([A-Za-z0-9_-]+)\s+([^*\n]+)""")

    fun parseAndValidateUserscript(source: String): ScriptValidationResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        var name = "Skrip Kustom"
        var version = "1.0.0"
        val matches = mutableListOf<String>()

        var inMeta = false
        for (line in source.lines()) {
            if (line.contains("==UserScript==")) { inMeta = true; continue }
            if (line.contains("==/UserScript==")) { inMeta = false; continue }
            if (inMeta) {
                val m = META_LINE_REGEX.find(line) ?: continue
                when (m.groupValues[1].lowercase()) {
                    "name" -> name = m.groupValues[2].trim()
                    "version" -> version = m.groupValues[2].trim()
                    "match", "include" -> matches.add(m.groupValues[2].trim())
                }
            }
        }
        if (matches.isEmpty()) {
            matches.add("*://*/*")
            warnings.add("Tidak ada @match — default ke *://*/*.")
        }

        var brace = 0
        var paren = 0
        var bracket = 0
        for (ch in source) {
            when (ch) {
                '{' -> brace++
                '}' -> brace--
                '(' -> paren++
                ')' -> paren--
                '[' -> bracket++
                ']' -> bracket--
            }
            if (brace < 0) { errors.add("Tanda '}' berlebih."); break }
            if (paren < 0) { errors.add("Tanda ')' berlebih."); break }
            if (bracket < 0) { errors.add("Tanda ']' berlebih."); break }
        }
        if (brace > 0) errors.add("Tanda '{' belum ditutup ($brace).")
        if (paren > 0) errors.add("Tanda '(' belum ditutup ($paren).")
        if (bracket > 0) errors.add("Tanda '[' belum ditutup ($bracket).")

        if (Regex("""while\s*\(\s*true\s*\)""").containsMatchIn(source) && !source.contains("break")) {
            errors.add("Terdeteksi while(true) tanpa break — berisiko melewati batas waktu eksekusi.")
        }
        if (source.contains("eval(")) {
            warnings.add("Pemakaian eval() terdeteksi; pastikan sumber skrip tepercaya.")
        }

        return ScriptValidationResult(
            valid = errors.isEmpty(),
            errors = errors,
            warnings = warnings,
            parsedName = name,
            parsedVersion = version,
            matches = matches,
            sha256Hex = sha256Hex(source)
        )
    }

    fun parseMetadata(source: String): Map<String, List<String>> {
        val map = mutableMapOf<String, MutableList<String>>()
        var inMeta = false
        for (line in source.lines()) {
            if (line.contains("==UserScript==")) { inMeta = true; continue }
            if (line.contains("==/UserScript==")) { inMeta = false; continue }
            if (inMeta) {
                val m = META_LINE_REGEX.find(line) ?: continue
                map.getOrPut(m.groupValues[1].lowercase()) { mutableListOf() }.add(m.groupValues[2].trim())
            }
        }
        return map
    }

    fun matchesUrl(url: String, patterns: List<String>): Boolean {
        val target = url.trim().lowercase()
        return patterns.any { pattern ->
            val regexStr = pattern.trim().lowercase()
                .replace(".", "\\.")
                .replace("?", "\\?")
                .replace("*", ".*")
            runCatching { Regex("^$regexStr$").matches(target) }.getOrDefault(false)
        }
    }

    fun isBlockedByPolicy(url: String, blocklist: List<String>): Boolean =
        matchesUrl(url, blocklist)

    fun applyRedirectRules(url: String, rules: List<RedirectRule>): String {
        var current = url
        for (rule in rules.filter { it.enabled }) {
            val replaced = runCatching {
                val r = Regex(rule.regexPattern)
                if (r.containsMatchIn(current)) r.replace(current, rule.replacement) else current
            }.getOrDefault(current)
            if (replaced != current) return replaced
        }
        return current
    }

    fun extractUserstyleVars(css: String): Map<String, String> {
        val result = linkedMapOf<String, String>()
        VAR_LINE_REGEX.findAll(css).forEach { m ->
            result[m.groupValues[1].trim()] = m.groupValues[2].trim()
        }
        return result
    }

    fun composeUserstyleCss(style: UserstyleItem): String {
        val varsBlock = if (style.variables.isNotEmpty()) {
            val entries = style.variables.entries.joinToString(" ") { "--${it.key}: ${it.value};" }
            ":root { $entries }\n"
        } else ""
        val body = if (style.overrideImportant) {
            style.css.lines().joinToString("\n") { line ->
                if (line.contains(":") && line.trim().endsWith(";") && !line.contains("!important")) {
                    line.trimEnd().removeSuffix(";") + " !important;"
                } else line
            }
        } else style.css
        return varsBlock + body
    }

    fun buildUserscriptInjectionJs(
        url: String,
        activeTabId: String,
        scripts: List<UserscriptItem>,
        styles: List<UserstyleItem>,
        hideRules: List<ElementHideRule>,
        settings: ScriptProSettings
    ): String {
        if (settings.safeModeDisableAll || isBlockedByPolicy(url, settings.blocklistPatterns)) {
            return "JSON.stringify({ ok: false, reason: 'blocked_or_safe_mode', injected: 0 });"
        }
        val sb = StringBuilder()
        sb.append("(function(){ var __injected = 0; try {\n")

        // Userstyles
        styles.filter { it.enabled && styleMatches(url, it) }.forEach { st ->
            val cssJson = JSONObject.quote(composeUserstyleCss(st))
            sb.append("""
                (function(){
                  var id = '__wb_style_${safeId(st.id)}';
                  var el = document.getElementById(id) || document.createElement('style');
                  el.id = id; el.textContent = $cssJson;
                  (document.head || document.documentElement).appendChild(el);
                  __injected++;
                })();
            """.trimIndent()).append("\n")
        }

        // Persistent element hide rules
        val host = extractHost(url)
        val matchingHides = hideRules.filter { it.enabled && (it.domain == "*" || host.contains(it.domain.lowercase())) }
        if (matchingHides.isNotEmpty()) {
            val hideCss = matchingHides.joinToString("\n") { "${it.selector} { display: none !important; }" }
            val hideJson = JSONObject.quote(hideCss)
            sb.append("""
                (function(){
                  var id = '__wb_hide_rules';
                  var el = document.getElementById(id) || document.createElement('style');
                  el.id = id; el.textContent = $hideJson;
                  (document.head || document.documentElement).appendChild(el);
                  __injected++;
                })();
            """.trimIndent()).append("\n")
        }

        // Matching userscripts
        scripts.filter {
            it.enabled && activeTabId !in it.disabledTabIds &&
                matchesUrl(url, it.matches) &&
                (it.excludes.isEmpty() || !matchesUrl(url, it.excludes))
        }.forEach { sc ->
            val storageJson = JSONObject(sc.gmStorage).toString()
            val prefix = JSONObject.quote("[${sc.name}]")
            val body = if (sc.consolePrefix) {
                sc.source.replace("console.log(", "console.log($prefix, ")
            } else sc.source
            sb.append("""
                (function(){
                  var __store = $storageJson;
                  var GM_getValue = function(k, d){ return (k in __store) ? __store[k] : d; };
                  var GM_setValue = function(k, v){ __store[k] = String(v); };
                  var GM_addStyle = function(css){
                    var s = document.createElement('style'); s.textContent = css;
                    (document.head || document.documentElement).appendChild(s);
                  };
                  var GM_registerMenuCommand = function(label){ console.log($prefix, 'menu:', label); };
                  var GM_xmlhttpRequest = function(){ console.log($prefix, 'XHR Proxy sandboxed'); };
                  try { $body } catch (err) { console.error($prefix, err); }
                  __injected++;
                })();
            """.trimIndent()).append("\n")
        }

        sb.append("return JSON.stringify({ ok: true, injected: __injected });")
        sb.append("} catch(e) { return JSON.stringify({ ok: false, err: String(e) }); }})();")
        return sb.toString()
    }

    fun buildElementZapperJs(): String = """
(function(){
  var handler = function(ev) {
    ev.preventDefault();
    ev.stopPropagation();
    document.removeEventListener('click', handler, true);
    var t = ev.target;
    if (!t || t === document.body || t === document.documentElement) return '';
    t.style.setProperty('display', 'none', 'important');
    var sel = t.tagName.toLowerCase();
    if (t.id) sel += '#' + t.id;
    else if (t.className && typeof t.className === 'string') {
      var cls = t.className.trim().split(/\s+/).filter(Boolean).slice(0,2).join('.');
      if (cls) sel += '.' + cls;
    }
    window.__wbLastZappedSelector = sel;
    return sel;
  };
  document.addEventListener('click', handler, true);
  return 'Zapper aktif — ketuk elemen yang ingin disembunyikan.';
})();
    """.trimIndent()

    fun buildTableScraperJs(): String = """
(function(){
  var rows = [];
  var tables = document.querySelectorAll('table');
  if (tables.length > 0) {
    var trs = tables[0].querySelectorAll('tr');
    for (var i = 0; i < Math.min(trs.length, 60); i++) {
      var cells = trs[i].querySelectorAll('th, td');
      var arr = [];
      for (var j = 0; j < cells.length; j++) {
        arr.push((cells[j].innerText || '').trim().replace(/\s+/g, ' '));
      }
      if (arr.length > 0) rows.push(arr);
    }
  }
  return JSON.stringify(rows);
})();
    """.trimIndent()

    fun scrapedJsonToCsv(rawJson: String): String = runCatching {
        val clean = rawJson.trim().removeSurrounding("\"").replace("\\\"", "\"")
        val arr = JSONArray(clean)
        buildString {
            for (i in 0 until arr.length()) {
                val row = arr.optJSONArray(i) ?: continue
                val vals = (0 until row.length()).map { idx ->
                    "\"" + row.optString(idx).replace("\"", "\"\"") + "\""
                }
                appendLine(vals.joinToString(","))
            }
        }
    }.getOrDefault("")

    fun buildMacroPlaybackJs(
        macro: MacroItem,
        domain: String,
        clipboard: String
    ): String {
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val sb = StringBuilder()
        sb.append("(function(){ var executed = 0; try {\n")
        val loops = macro.loopCount.coerceIn(1, 5)
        for (l in 0 until loops) {
            for (step in macro.steps) {
                val expandedVal = step.value
                    .replace("{tanggal}", dateStr)
                    .replace("{domain}", domain)
                    .replace("{clipboard}", clipboard)
                val sel = JSONObject.quote(step.selector)
                val vl = JSONObject.quote(expandedVal)
                when (step.action) {
                    MacroActionType.CLICK -> sb.append("var e=document.querySelector($sel); if(e){ e.click(); executed++; }\n")
                    MacroActionType.TYPE -> sb.append("var i=document.querySelector($sel); if(i){ i.value=$vl; i.dispatchEvent(new Event('input',{bubbles:true})); executed++; }\n")
                    MacroActionType.SCROLL -> {
                        val px = expandedVal.toIntOrNull() ?: 400
                        sb.append("window.scrollBy(0, $px); executed++;\n")
                    }
                    MacroActionType.IF_EXISTS -> sb.append("if(document.querySelector($sel)){ var c=document.querySelector($sel); c.click(); executed++; }\n")
                    MacroActionType.WAIT -> sb.append("executed++;\n")
                }
            }
        }
        sb.append("return JSON.stringify({ ok: true, executed: executed });")
        sb.append("} catch(err){ return JSON.stringify({ ok: false, err: String(err) }); }})();")
        return sb.toString()
    }

    fun exportMacroAsJson(macro: MacroItem): String {
        val arr = JSONArray()
        macro.steps.forEach { st ->
            arr.put(JSONObject().apply {
                put("action", st.action.name)
                put("selector", st.selector)
                put("value", st.value)
                put("delayMs", st.delayMs)
            })
        }
        return JSONObject().apply {
            put("name", macro.name)
            put("speedMultiplier", macro.speedMultiplier.toDouble())
            put("loopCount", macro.loopCount)
            put("steps", arr)
        }.toString(2)
    }

    fun formatTabText(title: String, url: String, mode: TabFormatMode): String = when (mode) {
        TabFormatMode.MARKDOWN -> "[$title]($url)"
        TabFormatMode.HTML -> "<a href=\"$url\">$title</a>"
        TabFormatMode.ORG -> "[[$url][$title]]"
        TabFormatMode.BBCODE -> "[url=$url]$title[/url]"
        TabFormatMode.WIKI -> "[$url $title]"
    }

    fun inspectLocalPackage(fileName: String, input: InputStream): LocalPackageReport {
        val digest = MessageDigest.getInstance("SHA-256")
        val files = mutableListOf<String>()
        var manifestRaw = ""
        var traversalBlocked = false

        ZipInputStream(input).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val entryName = entry.name
                if (entryName.contains("..") || entryName.startsWith("/") || entryName.startsWith("\\")) {
                    traversalBlocked = true
                } else {
                    files.add(entryName)
                    if (entryName.equals("manifest.json", true) || entryName.endsWith("/manifest.json", true)) {
                        val bytes = zis.readBytes()
                        digest.update(bytes)
                        if (manifestRaw.isEmpty()) manifestRaw = bytes.toString(Charsets.UTF_8)
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        val manifestObj = runCatching { JSONObject(manifestRaw) }.getOrNull()
        val perms = mutableListOf<String>()
        manifestObj?.optJSONArray("permissions")?.let { arr ->
            for (i in 0 until arr.length()) perms.add(arr.optString(i))
        }
        if (manifestRaw.isEmpty()) digest.update(fileName.toByteArray())
        val hash = digest.digest().joinToString("") { "%02x".format(it) }

        return LocalPackageReport(
            fileName = fileName,
            manifestName = manifestObj?.optString("name")?.ifBlank { fileName } ?: fileName,
            manifestVersion = manifestObj?.optString("version")?.ifBlank { "—" } ?: "—",
            permissions = perms,
            files = files.take(60),
            rawManifestJson = manifestRaw.ifBlank { "{}" },
            sha256Hex = hash,
            traversalBlocked = traversalBlocked
        )
    }

    fun styleMatches(url: String, style: UserstyleItem): Boolean {
        val target = url.trim().lowercase()
        val pat = style.scopePattern.trim().lowercase()
        if (pat.isEmpty() || pat == "*") return true
        return when (style.scopeMode) {
            StyleScopeMode.DOMAIN -> extractHost(target).contains(pat)
            StyleScopeMode.PREFIX -> target.startsWith(pat)
            StyleScopeMode.REGEX -> runCatching { Regex(style.scopePattern).containsMatchIn(url) }.getOrDefault(false)
        }
    }

    fun extractHost(url: String): String =
        url.substringAfter("://", url).substringBefore('/').substringBefore('?').substringBefore(':').lowercase()

    fun sha256Hex(text: String): String =
        MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }

    fun newId(prefix: String): String = "${prefix}_${UUID.randomUUID().toString().take(8)}"

    private fun safeId(raw: String): String = raw.replace(Regex("[^A-Za-z0-9_-]"), "_")
}
