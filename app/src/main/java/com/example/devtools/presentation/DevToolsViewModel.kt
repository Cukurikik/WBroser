package com.example.devtools.presentation

import android.app.Application
import android.graphics.Bitmap
import android.os.Environment
import androidx.lifecycle.AndroidViewModel
import com.example.devtools.data.DevToolsRepository
import com.example.devtools.domain.AuditFinding
import com.example.devtools.domain.BreakpointKind
import com.example.devtools.domain.CodeSnippetItem
import com.example.devtools.domain.ConsoleLogEntry
import com.example.devtools.domain.ConsoleSeverity
import com.example.devtools.domain.DebuggerBreakpoint
import com.example.devtools.domain.DevToolsEngine
import com.example.devtools.domain.DevToolsSettings
import com.example.devtools.domain.DevToolsUiState
import com.example.devtools.domain.DevicePreset
import com.example.devtools.domain.DiffChangeItem
import com.example.devtools.domain.DomNodeSnapshot
import com.example.devtools.domain.ExecutionContextTarget
import com.example.devtools.domain.HttpHeaderOverrideRule
import com.example.devtools.domain.LiveExpressionItem
import com.example.devtools.domain.LocalOverrideRule
import com.example.devtools.domain.MockApiRule
import com.example.devtools.domain.NetworkLogEntry
import com.example.devtools.domain.NetworkThrottleProfile
import com.example.devtools.domain.SensorEmulationState
import com.example.devtools.domain.SeoSecurityReport
import com.example.devtools.domain.StorageEntry
import com.example.devtools.domain.WebSocketFrameEntry
import com.example.devtools.domain.WebVitalsReport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

class DevToolsViewModel(application: Application) : AndroidViewModel(application) {
    private val appCtx = application.applicationContext
    private val repo = DevToolsRepository(appCtx)

    private val _state = MutableStateFlow(
        DevToolsUiState(
            settings = repo.loadSettings(),
            snippets = repo.loadSnippets(),
            devicePresets = repo.loadDevicePresets(),
            browserFlags = repo.loadBrowserFlags(),
            mockRules = repo.loadMockRules(),
            localOverrides = repo.loadLocalOverrides(),
            headerOverrides = repo.loadHeaderOverrides(),
            devToolsExtensions = repo.defaultDevToolsPlugins()
        )
    )
    val state: StateFlow<DevToolsUiState> = _state.asStateFlow()

    fun updateSettings(transform: (DevToolsSettings) -> DevToolsSettings) {
        _state.update {
            val next = transform(it.settings)
            repo.saveSettings(next)
            it.copy(settings = next)
        }
    }

    fun toggleDockedPanel(open: Boolean? = null) {
        _state.update { it.copy(isPanelDockedOpen = open ?: !it.isPanelDockedOpen) }
    }

    fun toggleInspectPicker(active: Boolean? = null) {
        _state.update { it.copy(inspectPickerActive = active ?: !it.inspectPickerActive) }
    }

    fun appendConsoleLog(severity: ConsoleSeverity, message: String, source: String = "REPL") {
        _state.update { cur ->
            val next = (cur.consoleLogs + ConsoleLogEntry(severity = severity, message = message, source = source)).takeLast(200)
            cur.copy(consoleLogs = next)
        }
    }

    fun clearConsole() {
        _state.update { it.copy(consoleLogs = emptyList()) }
    }

    fun setConsoleFilter(sev: ConsoleSeverity, regex: String) {
        _state.update { it.copy(consoleFilter = sev, consoleRegexFilter = regex) }
    }

    fun setConsoleContext(ctx: ExecutionContextTarget) {
        _state.update { it.copy(consoleContext = ctx) }
    }

    fun addLiveExpression(expr: String) {
        if (expr.isBlank()) return
        _state.update { cur ->
            cur.copy(liveExpressions = cur.liveExpressions + LiveExpressionItem(expression = expr.trim()))
        }
    }

    fun removeLiveExpression(id: String) {
        _state.update { cur ->
            cur.copy(liveExpressions = cur.liveExpressions.filterNot { it.id == id })
        }
    }

    fun addSnippet(title: String, code: String) {
        if (title.isBlank() || code.isBlank()) return
        _state.update { cur ->
            val next = cur.snippets + CodeSnippetItem(title = title.trim(), code = code)
            repo.saveSnippets(next)
            cur.copy(snippets = next)
        }
    }

    fun deleteSnippet(id: String) {
        _state.update { cur ->
            val next = cur.snippets.filterNot { it.id == id }
            repo.saveSnippets(next)
            cur.copy(snippets = next)
        }
    }

    fun addBreakpoint(target: String, kind: BreakpointKind, condition: String) {
        if (target.isBlank()) return
        _state.update { cur ->
            cur.copy(breakpoints = cur.breakpoints + DebuggerBreakpoint(target = target.trim(), kind = kind, condition = condition))
        }
    }

    fun toggleBreakpoint(id: String) {
        _state.update { cur ->
            cur.copy(breakpoints = cur.breakpoints.map { if (it.id == id) it.copy(enabled = !it.enabled) else it })
        }
    }

    fun setDebuggerStepState(label: String?) {
        _state.update { it.copy(debuggerPausedLine = label) }
    }

    fun recordCssOrHtmlDiff(target: String, before: String, after: String) {
        _state.update { cur ->
            val next = (cur.diffChanges + DiffChangeItem(target = target, beforeSummary = before, afterSummary = after)).takeLast(40)
            cur.copy(diffChanges = next)
        }
    }

    fun toggleDisabledCssRule(propKey: String) {
        _state.update { cur ->
            val next = if (propKey in cur.disabledCssRules) cur.disabledCssRules - propKey else cur.disabledCssRules + propKey
            cur.copy(disabledCssRules = next)
        }
    }

    fun setNetworkThrottle(profile: NetworkThrottleProfile) {
        _state.update { it.copy(networkThrottle = profile) }
    }

    fun addBlockedPattern(pattern: String) {
        if (pattern.isBlank()) return
        _state.update { cur ->
            cur.copy(blockedUrlPatterns = (cur.blockedUrlPatterns + pattern.trim()).distinct())
        }
    }

    fun removeBlockedPattern(pattern: String) {
        _state.update { cur -> cur.copy(blockedUrlPatterns = cur.blockedUrlPatterns - pattern) }
    }

    fun clearNetworkLogs() {
        _state.update { it.copy(networkLogs = emptyList(), webSocketFrames = emptyList()) }
    }

    fun importHarLogs(rawHar: String) {
        val parsed = DevToolsEngine.parseHarJson(rawHar)
        if (parsed.isEmpty()) {
            showBanner("File HAR tidak berisi entri jaringan yang valid.")
        } else {
            _state.update { it.copy(networkLogs = parsed) }
            showBanner("${parsed.size} permintaan jaringan dimuat dari file .har.")
        }
    }

    fun addMockApiRule(urlPattern: String, statusCode: Int, bodyJson: String) {
        if (urlPattern.isBlank()) return
        _state.update { cur ->
            val next = cur.mockRules + MockApiRule(urlPattern = urlPattern.trim(), statusCode = statusCode, mockBodyJson = bodyJson)
            repo.saveMockRules(next)
            cur.copy(mockRules = next)
        }
    }

    fun toggleMockRule(id: String) {
        _state.update { cur ->
            val next = cur.mockRules.map { if (it.id == id) it.copy(enabled = !it.enabled) else it }
            repo.saveMockRules(next)
            cur.copy(mockRules = next)
        }
    }

    fun addHeaderOverride(name: String, value: String) {
        if (name.isBlank()) return
        _state.update { cur ->
            val next = cur.headerOverrides + HttpHeaderOverrideRule(headerName = name.trim(), headerValue = value)
            repo.saveHeaderOverrides(next)
            cur.copy(headerOverrides = next)
        }
    }

    fun addLocalOverride(urlMatch: String, code: String, isCss: Boolean) {
        if (code.isBlank()) return
        _state.update { cur ->
            val next = cur.localOverrides + LocalOverrideRule(urlMatch = urlMatch.ifBlank { "*" }, overrideCode = code, isCss = isCss)
            repo.saveLocalOverrides(next)
            cur.copy(localOverrides = next)
        }
    }

    fun removeLocalOverride(id: String) {
        _state.update { cur ->
            val next = cur.localOverrides.filterNot { it.id == id }
            repo.saveLocalOverrides(next)
            cur.copy(localOverrides = next)
        }
    }

    fun selectDevicePreset(id: String?) {
        _state.update { it.copy(activeDevicePresetId = id) }
    }

    fun toggleMultiDevicePreview() {
        _state.update { it.copy(multiDevicePreviewEnabled = !it.multiDevicePreviewEnabled) }
    }

    fun addCustomDevicePreset(name: String, w: Int, h: Int, dpr: Float, ua: String) {
        if (name.isBlank()) return
        _state.update { cur ->
            val next = cur.devicePresets + DevicePreset(name = name.trim(), widthDp = w.coerceIn(240, 2560), heightDp = h.coerceIn(320, 2560), dpr = dpr, userAgent = ua)
            repo.saveDevicePresets(next)
            cur.copy(devicePresets = next)
        }
    }

    fun updateSensorState(transform: (SensorEmulationState) -> SensorEmulationState) {
        _state.update { it.copy(sensorState = transform(it.sensorState)) }
    }

    fun toggleBrowserFlag(key: String) {
        _state.update { cur ->
            val next = cur.browserFlags.map { if (it.key == key) it.copy(enabled = !it.enabled) else it }
            repo.saveBrowserFlags(next)
            cur.copy(browserFlags = next)
        }
    }

    fun toggleDevToolsPlugin(id: String) {
        _state.update { cur ->
            cur.copy(devToolsExtensions = cur.devToolsExtensions.map { if (it.id == id) it.copy(enabled = !it.enabled) else it })
        }
    }

    fun onPageNavigated(url: String) {
        if (!_state.value.settings.preserveLogOnNav) {
            _state.update { it.copy(consoleLogs = emptyList(), networkLogs = emptyList(), webSocketFrames = emptyList()) }
        }
        refreshCookies(url)
    }

    fun refreshCookies(url: String) {
        _state.update { it.copy(cookies = DevToolsEngine.parseCookiesForUrl(url)) }
    }

    fun ingestPolledSnapshot(rawJson: String) {
        runCatching {
            val clean = runCatching { JSONObject("{\"v\":$rawJson}").getString("v") }.getOrDefault(rawJson)
            val o = JSONObject(clean)

            val newLogs = mutableListOf<ConsoleLogEntry>()
            val logsArr = o.optJSONArray("logs")
            if (logsArr != null) {
                for (i in 0 until logsArr.length()) {
                    val item = logsArr.optJSONObject(i) ?: continue
                    val sev = when (item.optString("sev")) {
                        "ERROR" -> ConsoleSeverity.ERROR
                        "WARN" -> ConsoleSeverity.WARN
                        "INFO" -> ConsoleSeverity.INFO
                        else -> ConsoleSeverity.LOG
                    }
                    newLogs.add(ConsoleLogEntry(severity = sev, message = item.optString("msg"), source = item.optString("src", "page")))
                }
            }

            val newNet = mutableListOf<NetworkLogEntry>()
            val netArr = o.optJSONArray("net")
            if (netArr != null) {
                for (i in 0 until netArr.length()) {
                    val item = netArr.optJSONObject(i) ?: continue
                    val dur = item.optInt("dur", 30)
                    newNet.add(
                        NetworkLogEntry(
                            method = item.optString("method", "GET"),
                            url = item.optString("url"),
                            resourceType = item.optString("type", "fetch"),
                            statusCode = item.optInt("status", 200),
                            protocol = item.optString("proto", "h2"),
                            sizeBytes = item.optLong("size", 0L),
                            durationMs = dur,
                            dnsMs = item.optInt("dns", (dur * 0.1).toInt()),
                            sslMs = item.optInt("ssl", (dur * 0.15).toInt()),
                            ttfbMs = item.optInt("ttfb", (dur * 0.45).toInt()),
                            downloadMs = item.optInt("dl", (dur * 0.3).toInt()),
                            requestHeaders = item.optString("reqH"),
                            payloadPreview = item.optString("payload"),
                            initiatorStack = item.optString("init", "document"),
                            isGraphQl = item.optBoolean("gql", false)
                        )
                    )
                }
            }

            val newWs = mutableListOf<WebSocketFrameEntry>()
            val wsArr = o.optJSONArray("ws")
            if (wsArr != null) {
                for (i in 0 until wsArr.length()) {
                    val item = wsArr.optJSONObject(i) ?: continue
                    newWs.add(WebSocketFrameEntry(url = item.optString("url"), direction = item.optString("dir"), payload = item.optString("payload")))
                }
            }

            val liveMap = hashMapOf<String, String>()
            val liveArr = o.optJSONArray("live")
            if (liveArr != null) {
                for (i in 0 until liveArr.length()) {
                    val item = liveArr.optJSONObject(i) ?: continue
                    liveMap[item.optString("id")] = item.optString("val")
                }
            }

            val domObj = o.optJSONObject("dom")
            val parsedDom = if (domObj != null) {
                val color = domObj.optString("color", "rgb(15, 23, 42)")
                val bg = domObj.optString("bg", "rgb(255, 255, 255)")
                val ratio = DevToolsEngine.computeContrastRatio(color, bg)
                val varsObj = domObj.optJSONObject("vars")
                val vars = linkedMapOf<String, String>()
                varsObj?.keys()?.forEach { k -> vars[k] = varsObj.optString(k) }
                val sel = domObj.optString("sel", "body")
                DomNodeSnapshot(
                    selector = sel,
                    xpath = domObj.optString("xpath", "/html/body"),
                    jsPath = "document.querySelector('${sel.replace("'", "\\'")}')",
                    tagName = domObj.optString("tag", "BODY"),
                    idAttr = domObj.optString("id"),
                    classAttr = domObj.optString("cls"),
                    textPreview = domObj.optString("text"),
                    outerHtml = domObj.optString("outerHtml"),
                    inlineStyle = domObj.optString("inlineStyle"),
                    computedStyles = linkedMapOf(
                        "display" to domObj.optString("display", "block"),
                        "position" to domObj.optString("pos", "static"),
                        "z-index" to domObj.optString("z", "auto"),
                        "color" to color,
                        "background-color" to bg,
                        "font" to domObj.optString("font", "sans-serif"),
                        "width" to "${domObj.optInt("w")}px",
                        "height" to "${domObj.optInt("h")}px"
                    ),
                    cssVariables = vars,
                    widthPx = domObj.optInt("w"),
                    heightPx = domObj.optInt("h"),
                    marginSummary = domObj.optString("margin", "0"),
                    borderSummary = domObj.optString("border", "0"),
                    paddingSummary = domObj.optString("padding", "0"),
                    contrastRatio = ratio,
                    wcagAA = ratio >= 4.5f,
                    wcagAAA = ratio >= 7.0f,
                    renderedFont = domObj.optString("font", "System Sans"),
                    svgSnippet = domObj.optString("svg"),
                    a11yRole = domObj.optString("role", "element"),
                    a11yName = domObj.optString("a11yName"),
                    specificityScore = DevToolsEngine.calculateCssSpecificity(sel)
                )
            } else null

            val treeArr = o.optJSONArray("tree")
            val parsedTree = if (treeArr != null) {
                (0 until treeArr.length()).mapNotNull { i ->
                    val n = treeArr.optJSONObject(i) ?: return@mapNotNull null
                    DomNodeSnapshot(
                        selector = n.optString("sel"),
                        tagName = n.optString("tag"),
                        idAttr = n.optString("id"),
                        classAttr = n.optString("cls"),
                        textPreview = n.optString("text")
                    )
                }
            } else null

            _state.update { cur ->
                cur.copy(
                    consoleLogs = (cur.consoleLogs + newLogs).takeLast(200),
                    networkLogs = (cur.networkLogs + newNet).takeLast(200),
                    webSocketFrames = (cur.webSocketFrames + newWs).takeLast(100),
                    liveExpressions = cur.liveExpressions.map { e ->
                        liveMap[e.id]?.let { v -> e.copy(lastValue = v) } ?: e
                    },
                    selectedDomNode = parsedDom ?: cur.selectedDomNode,
                    domTreeNodes = parsedTree ?: cur.domTreeNodes
                )
            }
        }
    }

    fun ingestAuditJson(rawJson: String) {
        runCatching {
            val clean = runCatching { JSONObject("{\"v\":$rawJson}").getString("v") }.getOrDefault(rawJson)
            val o = JSONObject(clean)
            val lcp = o.optInt("lcp", 800)
            val ttfb = o.optInt("ttfb", 90)
            val inp = o.optInt("inp", 40)
            val cls = o.optDouble("cls", 0.02).toFloat()
            val imgsNoAlt = o.optInt("imgsNoAlt", 0)
            val hasH1 = o.optBoolean("hasH1", true)
            val hasDesc = o.optBoolean("hasMetaDesc", true)
            val hasVp = o.optBoolean("hasViewport", true)
            val isHttps = o.optBoolean("https", true)
            val memUsed = o.optDouble("memUsed", 18.0).toFloat()
            val memTotal = o.optDouble("memTotal", 36.0).toFloat()
            val nodes = o.optInt("nodes", 120)
            val fontsArr = o.optJSONArray("fonts")
            val fonts = if (fontsArr != null) (0 until fontsArr.length()).map { fontsArr.optString(it) } else emptyList()

            val perf = (100 - (lcp / 80) - (nodes / 120)).coerceIn(35, 100)
            val a11y = (100 - imgsNoAlt * 8 - if (!hasH1) 12 else 0).coerceIn(40, 100)
            val bp = (if (isHttps) 95 else 55)
            val seo = (100 - (if (!hasDesc) 18 else 0) - (if (!hasVp) 18 else 0) - (if (!hasH1) 12 else 0)).coerceIn(40, 100)

            val findings = listOf(
                AuditFinding("Performa", "Largest Contentful Paint (LCP): ${lcp}ms", lcp < 2500, "Target rekomendasi < 2500ms"),
                AuditFinding("Aksesibilitas", "Atribut alt pada gambar ($imgsNoAlt hilang)", imgsNoAlt == 0, "Sediakan teks alt bagi pembaca layar"),
                AuditFinding("SEO", "Meta Description & Tag H1", hasDesc && hasH1, "Tag <meta name='description'> dan <h1>"),
                AuditFinding("Keamanan", "Protokol Transport HTTPS", isHttps, if (isHttps) "Terenkripsi TLS" else "Gunakan HTTPS untuk keamanan penuh")
            )

            _state.update { cur ->
                val snapshots = (cur.vitalsReport.memorySnapshots + ("Potret #${cur.vitalsReport.memorySnapshots.size + 1}" to memUsed)).takeLast(6)
                cur.copy(
                    vitalsReport = WebVitalsReport(
                        lcpMs = lcp,
                        inpMs = inp,
                        clsScore = cls,
                        ttfbMs = ttfb,
                        domNodesCount = nodes,
                        jsHeapUsedMb = memUsed,
                        jsHeapTotalMb = memTotal,
                        cssUsedPercent = (68 + (nodes % 25)).coerceAtMost(98),
                        jsUsedPercent = (62 + (o.optInt("scripts", 4) * 3)).coerceAtMost(96),
                        perfScore = perf,
                        a11yScore = a11y,
                        bestPracticesScore = bp,
                        seoScore = seo,
                        findings = findings,
                        fontTimings = fonts,
                        memorySnapshots = snapshots
                    )
                )
            }
        }
    }

    fun ingestStorageJson(rawJson: String) {
        runCatching {
            val clean = runCatching { JSONObject("{\"v\":$rawJson}").getString("v") }.getOrDefault(rawJson)
            val o = JSONObject(clean)
            val arr = o.optJSONArray("items")
            val list = if (arr != null) {
                (0 until arr.length()).mapNotNull { i ->
                    val it = arr.optJSONObject(i) ?: return@mapNotNull null
                    StorageEntry(it.optString("store"), it.optString("key"), it.optString("val"))
                }
            } else emptyList()
            val sw = o.optString("sw", "Tidak ada Service Worker aktif")
            _state.update { cur ->
                cur.copy(
                    storageEntries = list,
                    seoSecurity = cur.seoSecurity.copy(swStatus = sw)
                )
            }
        }
    }

    fun ingestSeoSecurityJson(rawJson: String) {
        runCatching {
            val clean = runCatching { JSONObject("{\"v\":$rawJson}").getString("v") }.getOrDefault(rawJson)
            val o = JSONObject(clean)
            _state.update { cur ->
                cur.copy(
                    seoSecurity = cur.seoSecurity.copy(
                        pageTitle = o.optString("title"),
                        metaDescription = o.optString("desc"),
                        ogTitle = o.optString("ogTitle"),
                        ogImage = o.optString("ogImage"),
                        twitterCard = o.optString("twCard"),
                        jsonLdCount = o.optInt("ldCount"),
                        jsonLdPreview = o.optString("ldPreview"),
                        manifestUrl = o.optString("manifest"),
                        manifestStatus = if (o.optString("manifest").isNotBlank()) "Manifes PWA Valid Ditemukan" else "Tidak ada link rel='manifest'",
                        robotsUrl = o.optString("robots"),
                        sitemapUrl = o.optString("sitemap"),
                        iframeCount = o.optInt("iframes"),
                        cspSummary = o.optString("csp", "Normal")
                    )
                )
            }
        }
    }

    fun ingestSourceSearch(query: String, rawJson: String) {
        val clean = runCatching { JSONObject("{\"v\":$rawJson}").getString("v") }.getOrDefault(rawJson)
        val arr = runCatching { JSONArray(clean) }.getOrNull()
        val hits = if (arr != null) (0 until arr.length()).map { arr.optString(it) } else emptyList()
        _state.update { it.copy(sourceSearchQuery = query, sourceSearchResults = hits) }
    }

    fun setCapturedScreenshot(bmp: Bitmap?, title: String) {
        _state.update { it.copy(capturedScreenshot = bmp, capturedScreenshotTitle = title) }
    }

    fun saveScreenshotPng(bmp: Bitmap): String? {
        val dir = File(appCtx.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "WBroserDevTools")
        dir.mkdirs()
        val file = File(dir, "devtools_cap_${System.currentTimeMillis()}.png")
        return runCatching {
            FileOutputStream(file).use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 95, out) }
            showBanner("Tangkapan halaman disimpan: ${file.name}")
            file.absolutePath
        }.getOrNull()
    }

    fun triggerVirtualPasskeyTest(): String {
        val res = "Virtual FIDO2 Authenticator: Tantangan Passkey ditandatangani (UV=true, CredentialID=#wbroser_fido2)"
        appendConsoleLog(ConsoleSeverity.INFO, res, "WebAuthn")
        showBanner("Uji Passkey Virtual FIDO2 berhasil disimulasikan!")
        return res
    }

    fun showBanner(msg: String?) {
        _state.update { it.copy(statusBanner = msg) }
    }
}
