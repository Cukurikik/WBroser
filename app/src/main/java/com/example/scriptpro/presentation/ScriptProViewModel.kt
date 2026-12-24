package com.example.scriptpro.presentation

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.scriptpro.data.ScriptProRepository
import com.example.scriptpro.domain.CookieAutoRule
import com.example.scriptpro.domain.ElementHideRule
import com.example.scriptpro.domain.HeaderRule
import com.example.scriptpro.domain.HeaderRuleAction
import com.example.scriptpro.domain.MacroActionType
import com.example.scriptpro.domain.MacroItem
import com.example.scriptpro.domain.MacroStep
import com.example.scriptpro.domain.RedirectRule
import com.example.scriptpro.domain.RunAtTiming
import com.example.scriptpro.domain.ScriptLogEntry
import com.example.scriptpro.domain.ScriptProEngine
import com.example.scriptpro.domain.ScriptProSettings
import com.example.scriptpro.domain.ScriptProUiState
import com.example.scriptpro.domain.StyleScopeMode
import com.example.scriptpro.domain.TabFormatMode
import com.example.scriptpro.domain.UserscriptItem
import com.example.scriptpro.domain.UserstyleItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ScriptProViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = ScriptProRepository(application)

    private val _uiState = MutableStateFlow(
        ScriptProUiState(
            settings = repo.loadSettings(),
            userscripts = repo.loadUserscripts(),
            userstyles = repo.loadUserstyles(),
            elementHideRules = repo.loadHideRules(),
            redirectRules = repo.loadRedirectRules(),
            headerRules = repo.loadHeaderRules(),
            cookieRules = repo.loadCookieRules(),
            macros = repo.loadMacros(),
            profiles = repo.loadProfiles()
        )
    )
    val uiState: StateFlow<ScriptProUiState> = _uiState.asStateFlow()

    init {
        addLog("runtime", "INFO", "Mesin skrip lokal siap (${_uiState.value.userscripts.size} skrip, ${_uiState.value.userstyles.size} gaya).")
    }

    // Settings & Policies
    fun updateSettings(transform: (ScriptProSettings) -> ScriptProSettings) {
        _uiState.update { state ->
            val updated = transform(state.settings)
            repo.saveSettings(updated)
            state.copy(settings = updated)
        }
    }

    fun addBlocklistPattern(pattern: String) {
        val clean = pattern.trim()
        if (clean.isEmpty()) return
        updateSettings { s ->
            if (clean in s.blocklistPatterns) s else s.copy(blocklistPatterns = s.blocklistPatterns + clean)
        }
        addLog("policy", "INFO", "Pola blokir ditambahkan: $clean")
    }

    fun removeBlocklistPattern(pattern: String) {
        updateSettings { s -> s.copy(blocklistPatterns = s.blocklistPatterns.filterNot { it == pattern }) }
        addLog("policy", "INFO", "Pola blokir dihapus: $pattern")
    }

    // Userscripts
    fun validateUserscript(source: String) {
        val res = ScriptProEngine.parseAndValidateUserscript(source)
        _uiState.update {
            it.copy(
                lastValidation = res,
                statusMessage = if (res.valid) "Valid: ${res.parsedName} v${res.parsedVersion}" else "Ditemukan ${res.errors.size} kesalahan sintaks"
            )
        }
        addLog("validator", if (res.valid) "INFO" else "WARN", "${res.parsedName}: ${if (res.valid) "Valid" else res.errors.joinToString("; ")}")
    }

    fun saveNewUserscript(
        source: String,
        runAt: RunAtTiming = RunAtTiming.DOCUMENT_END,
        updateUrl: String = "",
        sriExpected: String = ""
    ) {
        val validation = ScriptProEngine.parseAndValidateUserscript(source)
        if (!validation.valid) {
            _uiState.update {
                it.copy(
                    lastValidation = validation,
                    statusMessage = "Tidak disimpan: perbaiki kesalahan sintaks dulu."
                )
            }
            return
        }
        val meta = ScriptProEngine.parseMetadata(source)
        val item = UserscriptItem(
            id = ScriptProEngine.newId("us"),
            name = validation.parsedName,
            namespace = meta["namespace"]?.firstOrNull().orEmpty().ifBlank { "local" },
            version = validation.parsedVersion,
            description = meta["description"]?.firstOrNull().orEmpty(),
            matches = validation.matches,
            excludes = meta["exclude"].orEmpty(),
            connectHosts = meta["connect"].orEmpty(),
            runAt = meta["run-at"]?.firstOrNull()?.let { v ->
                RunAtTiming.entries.firstOrNull { it.value.equals(v, true) }
            } ?: runAt,
            requireUrls = meta["require"].orEmpty(),
            updateUrl = updateUrl.trim().ifBlank { meta["updateurl"]?.firstOrNull().orEmpty() },
            source = source,
            enabled = true,
            sha256Hex = validation.sha256Hex,
            sriExpected = sriExpected.trim()
        )
        _uiState.update { state ->
            val list = listOf(item) + state.userscripts
            repo.saveUserscripts(list)
            state.copy(
                userscripts = list,
                lastValidation = validation,
                statusMessage = "Skrip \"${item.name}\" disimpan."
            )
        }
        addLog("userscript", "INFO", "Ditambahkan: ${item.name} (${item.sha256Hex.take(10)})")
    }

    fun toggleUserscript(id: String) {
        _uiState.update { state ->
            val list = state.userscripts.map { if (it.id == id) it.copy(enabled = !it.enabled) else it }
            repo.saveUserscripts(list)
            state.copy(userscripts = list)
        }
    }

    fun toggleUserscriptForTab(id: String, tabId: String) {
        if (tabId.isBlank()) return
        _uiState.update { state ->
            val list = state.userscripts.map { sc ->
                if (sc.id != id) sc else {
                    val next = if (tabId in sc.disabledTabIds) sc.disabledTabIds - tabId else sc.disabledTabIds + tabId
                    sc.copy(disabledTabIds = next)
                }
            }
            repo.saveUserscripts(list)
            state.copy(userscripts = list, statusMessage = "Status per-tab diperbarui.")
        }
    }

    fun deleteUserscript(id: String) {
        _uiState.update { state ->
            val list = state.userscripts.filterNot { it.id == id }
            repo.saveUserscripts(list)
            state.copy(userscripts = list, statusMessage = "Skrip dihapus.")
        }
    }

    fun checkScriptUpdate(id: String) {
        val item = _uiState.value.userscripts.firstOrNull { it.id == id } ?: return
        val urlStr = item.updateUrl.trim()
        if (!urlStr.startsWith("https://") && !urlStr.startsWith("http://")) {
            updateScriptStatus(id, "URL pembaruan tidak valid / kosong.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val result = runCatching {
                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 5000
                    requestMethod = "GET"
                }
                try {
                    val code = conn.responseCode
                    if (code in 200..299) {
                        val body = conn.inputStream.bufferedReader().use { it.readText().take(200_000) }
                        val meta = ScriptProEngine.parseMetadata(body)
                        val remoteVer = meta["version"]?.firstOrNull().orEmpty()
                        val remoteHash = ScriptProEngine.sha256Hex(body)
                        if (item.sriExpected.isNotBlank() && !item.sriExpected.equals(remoteHash, true)) {
                            "Hash SHA-256 berbeda — diblokir!"
                        } else if (remoteVer.isNotBlank() && remoteVer != item.version) {
                            "Versi baru tersedia: v$remoteVer"
                        } else {
                            "Sudah mutakhir (v${item.version})"
                        }
                    } else {
                        "HTTP $code"
                    }
                } finally {
                    conn.disconnect()
                }
            }.getOrElse { "Gagal terhubung: ${it.message?.take(48) ?: "error"}" }
            updateScriptStatus(id, result)
            addLog("update", "INFO", "${item.name}: $result")
        }
    }

    private fun updateScriptStatus(id: String, msg: String) {
        _uiState.update { state ->
            val list = state.userscripts.map { if (it.id == id) it.copy(lastUpdateStatus = msg) else it }
            repo.saveUserscripts(list)
            state.copy(userscripts = list, statusMessage = msg)
        }
    }

    fun buildInjectionJsForPage(url: String, activeTabId: String): String {
        val st = _uiState.value
        val js = ScriptProEngine.buildUserscriptInjectionJs(
            url = url,
            activeTabId = activeTabId,
            scripts = st.userscripts,
            styles = st.userstyles,
            hideRules = st.elementHideRules,
            settings = st.settings
        )
        addLog("inject", "INFO", "Menyuntikkan skrip & gaya ke ${ScriptProEngine.extractHost(url).ifBlank { url }}")
        return js
    }

    // Userstyles
    fun addUserstyle(name: String, scopePattern: String, scopeMode: StyleScopeMode, css: String, overrideImportant: Boolean) {
        val vars = ScriptProEngine.extractUserstyleVars(css)
        val item = UserstyleItem(
            id = ScriptProEngine.newId("st"),
            name = name.trim().ifBlank { "Gaya Kustom" },
            scopePattern = scopePattern.trim().ifBlank { "*" },
            scopeMode = scopeMode,
            css = css,
            variables = vars,
            enabled = true,
            overrideImportant = overrideImportant
        )
        _uiState.update { state ->
            val list = listOf(item) + state.userstyles
            repo.saveUserstyles(list)
            state.copy(userstyles = list, statusMessage = "Gaya \"${item.name}\" ditambahkan.")
        }
    }

    fun updateUserstyle(id: String, css: String? = null, vars: Map<String, String>? = null, important: Boolean? = null) {
        _uiState.update { state ->
            val list = state.userstyles.map { st ->
                if (st.id != id) st else {
                    val newCss = css ?: st.css
                    st.copy(
                        css = newCss,
                        variables = vars ?: if (css != null) ScriptProEngine.extractUserstyleVars(newCss) else st.variables,
                        overrideImportant = important ?: st.overrideImportant
                    )
                }
            }
            repo.saveUserstyles(list)
            state.copy(userstyles = list, statusMessage = "Gaya diperbarui.")
        }
    }

    fun toggleUserstyle(id: String) {
        _uiState.update { state ->
            val list = state.userstyles.map { if (it.id == id) it.copy(enabled = !it.enabled) else it }
            repo.saveUserstyles(list)
            state.copy(userstyles = list)
        }
    }

    fun deleteUserstyle(id: String) {
        _uiState.update { state ->
            val list = state.userstyles.filterNot { it.id == id }
            repo.saveUserstyles(list)
            state.copy(userstyles = list)
        }
    }

    // Element Hide Rules (Zapper)
    fun addHiddenSelector(domain: String, selector: String) {
        val sel = selector.trim()
        if (sel.isEmpty()) return
        val rule = ElementHideRule(
            id = ScriptProEngine.newId("eh"),
            domain = domain.trim().ifBlank { "*" },
            selector = sel
        )
        _uiState.update { state ->
            val list = listOf(rule) + state.elementHideRules
            repo.saveHideRules(list)
            state.copy(
                elementHideRules = list,
                undoHideStack = listOf(rule) + state.undoHideStack.take(20),
                statusMessage = "Elemen disembunyikan: $sel"
            )
        }
        addLog("zapper", "INFO", "Disembunyikan di ${rule.domain}: $sel")
    }

    fun undoLastElementHide() {
        _uiState.update { state ->
            val last = state.undoHideStack.firstOrNull() ?: return@update state.copy(statusMessage = "Tidak ada aturan untuk dibatalkan.")
            val list = state.elementHideRules.filterNot { it.id == last.id }
            repo.saveHideRules(list)
            state.copy(
                elementHideRules = list,
                undoHideStack = state.undoHideStack.drop(1),
                statusMessage = "Undo: ${last.selector} dikembalikan."
            )
        }
    }

    fun deleteHideRule(id: String) {
        _uiState.update { state ->
            val list = state.elementHideRules.filterNot { it.id == id }
            repo.saveHideRules(list)
            state.copy(elementHideRules = list)
        }
    }

    // Redirect / Header / Cookie Rules
    fun addRedirectRule(name: String, regexPattern: String, replacement: String) {
        if (regexPattern.isBlank()) return
        val r = RedirectRule(ScriptProEngine.newId("rd"), name.ifBlank { "Aturan URL" }, regexPattern.trim(), replacement, true)
        _uiState.update { state ->
            val list = listOf(r) + state.redirectRules
            repo.saveRedirectRules(list)
            state.copy(redirectRules = list, statusMessage = "Aturan pengalihan ditambahkan.")
        }
    }

    fun toggleRedirectRule(id: String) {
        _uiState.update { state ->
            val list = state.redirectRules.map { if (it.id == id) it.copy(enabled = !it.enabled) else it }
            repo.saveRedirectRules(list)
            state.copy(redirectRules = list)
        }
    }

    fun deleteRedirectRule(id: String) {
        _uiState.update { state ->
            val list = state.redirectRules.filterNot { it.id == id }
            repo.saveRedirectRules(list)
            state.copy(redirectRules = list)
        }
    }

    fun addHeaderRule(domain: String, name: String, value: String, action: HeaderRuleAction) {
        if (name.isBlank()) return
        val r = HeaderRule(ScriptProEngine.newId("hd"), domain.ifBlank { "*" }, name.trim(), value, action, true)
        _uiState.update { state ->
            val list = listOf(r) + state.headerRules
            repo.saveHeaderRules(list)
            state.copy(headerRules = list, statusMessage = "Aturan header disimpan.")
        }
    }

    fun toggleHeaderRule(id: String) {
        _uiState.update { state ->
            val list = state.headerRules.map { if (it.id == id) it.copy(enabled = !it.enabled) else it }
            repo.saveHeaderRules(list)
            state.copy(headerRules = list)
        }
    }

    fun deleteHeaderRule(id: String) {
        _uiState.update { state ->
            val list = state.headerRules.filterNot { it.id == id }
            repo.saveHeaderRules(list)
            state.copy(headerRules = list)
        }
    }

    fun addCookieRule(domain: String, keepCsv: String) {
        if (domain.isBlank()) return
        val r = CookieAutoRule(ScriptProEngine.newId("ck"), domain.trim(), keepCsv.trim(), true)
        _uiState.update { state ->
            val list = listOf(r) + state.cookieRules
            repo.saveCookieRules(list)
            state.copy(cookieRules = list, statusMessage = "Aturan cookie disimpan.")
        }
    }

    fun toggleCookieRule(id: String) {
        _uiState.update { state ->
            val list = state.cookieRules.map { if (it.id == id) it.copy(enabled = !it.enabled) else it }
            repo.saveCookieRules(list)
            state.copy(cookieRules = list)
        }
    }

    fun deleteCookieRule(id: String) {
        _uiState.update { state ->
            val list = state.cookieRules.filterNot { it.id == id }
            repo.saveCookieRules(list)
            state.copy(cookieRules = list)
        }
    }

    // Macros
    fun addMacro(name: String, steps: List<MacroStep>, speed: Float, loopCount: Int) {
        val m = MacroItem(
            id = ScriptProEngine.newId("mc"),
            name = name.trim().ifBlank { "Makro Baru" },
            steps = steps.ifEmpty { listOf(MacroStep(ScriptProEngine.newId("ms"), MacroActionType.SCROLL, "", "360", 250)) },
            speedMultiplier = speed.coerceIn(0.5f, 3.0f),
            loopCount = loopCount.coerceIn(1, 5),
            enabled = true
        )
        _uiState.update { state ->
            val list = listOf(m) + state.macros
            repo.saveMacros(list)
            state.copy(macros = list, statusMessage = "Makro \"${m.name}\" dibuat.")
        }
    }

    fun deleteMacro(id: String) {
        _uiState.update { state ->
            val list = state.macros.filterNot { it.id == id }
            repo.saveMacros(list)
            state.copy(macros = list)
        }
    }

    // Extension Group Profiles
    fun toggleProfile(id: String) {
        _uiState.update { state ->
            val list = state.profiles.map { if (it.id == id) it.copy(active = !it.active) else it }
            repo.saveProfiles(list)
            state.copy(profiles = list)
        }
    }

    // Package Inspector (ZIP / CRX / XPI)
    fun inspectPackageStream(fileName: String, input: InputStream) {
        viewModelScope.launch(Dispatchers.IO) {
            val report = runCatching {
                input.use { ScriptProEngine.inspectLocalPackage(fileName, it) }
            }.getOrNull()
            if (report != null) {
                _uiState.update {
                    it.copy(
                        lastPackageReport = report,
                        statusMessage = if (report.traversalBlocked) "Peringatan: path berbahaya diblokir." else "Paket \"${report.manifestName}\" diperiksa."
                    )
                }
                addLog("inspector", if (report.traversalBlocked) "WARN" else "INFO", "${report.manifestName} v${report.manifestVersion} · ${report.files.size} berkas")
            } else {
                _uiState.update { it.copy(statusMessage = "Gagal membaca arsip ZIP/CRX/XPI.") }
            }
        }
    }

    // Scraper & Tab Formatter
    fun onScrapedTableJson(rawJson: String) {
        val csv = ScriptProEngine.scrapedJsonToCsv(rawJson)
        _uiState.update {
            it.copy(
                lastScrapedOutput = csv.ifBlank { "Tidak ada tabel HTML ditemukan pada halaman ini." },
                statusMessage = if (csv.isNotBlank()) "Tabel diekstrak ke CSV." else "Tabel kosong."
            )
        }
        addLog("scraper", "INFO", if (csv.isNotBlank()) "Ekstraksi tabel CSV (${csv.lines().size} baris)." else "Tidak ada tabel.")
    }

    fun formatActiveTab(title: String, url: String, mode: TabFormatMode) {
        val formatted = ScriptProEngine.formatTabText(title.ifBlank { url }, url, mode)
        _uiState.update {
            it.copy(lastFormattedTabText = formatted, statusMessage = "Diformat ke ${mode.label}.")
        }
    }

    fun setStatus(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
    }

    fun addLog(source: String, level: String, message: String) {
        _uiState.update { state ->
            val entry = ScriptLogEntry(System.currentTimeMillis(), source, level, message)
            state.copy(logs = (listOf(entry) + state.logs).take(120))
        }
    }

    fun clearLogs() {
        _uiState.update { it.copy(logs = emptyList(), statusMessage = "Log dibersihkan.") }
    }

    fun exportDiagnosticsReport(): String {
        val st = _uiState.value
        val timeFmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        val logsArr = JSONArray().apply {
            st.logs.take(50).forEach { l ->
                put(JSONObject().apply {
                    put("time", timeFmt.format(Date(l.timestampMs)))
                    put("source", l.source)
                    put("level", l.level)
                    put("message", l.message)
                })
            }
        }
        return JSONObject().apply {
            put("app", "WBroser")
            put("safeMode", st.settings.safeModeDisableAll)
            put("developerMode", st.settings.developerMode)
            put("userscriptsCount", st.userscripts.size)
            put("userstylesCount", st.userstyles.size)
            put("hideRulesCount", st.elementHideRules.size)
            put("redirectRulesCount", st.redirectRules.size)
            put("headerRulesCount", st.headerRules.size)
            put("cookieRulesCount", st.cookieRules.size)
            put("macrosCount", st.macros.size)
            put("logs", logsArr)
        }.toString(2)
    }
}
