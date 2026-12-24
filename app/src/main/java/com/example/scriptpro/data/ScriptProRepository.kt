package com.example.scriptpro.data

import android.content.Context
import android.content.SharedPreferences
import com.example.scriptpro.domain.CookieAutoRule
import com.example.scriptpro.domain.DEFAULT_SAMPLE_USERSCRIPT
import com.example.scriptpro.domain.DEFAULT_SAMPLE_USERSTYLE
import com.example.scriptpro.domain.ElementHideRule
import com.example.scriptpro.domain.ExtensionGroupProfile
import com.example.scriptpro.domain.HeaderRule
import com.example.scriptpro.domain.HeaderRuleAction
import com.example.scriptpro.domain.MacroActionType
import com.example.scriptpro.domain.MacroItem
import com.example.scriptpro.domain.MacroStep
import com.example.scriptpro.domain.RedirectRule
import com.example.scriptpro.domain.RunAtTiming
import com.example.scriptpro.domain.ScriptProEngine
import com.example.scriptpro.domain.ScriptProSettings
import com.example.scriptpro.domain.StyleScopeMode
import com.example.scriptpro.domain.UserscriptItem
import com.example.scriptpro.domain.UserstyleItem
import org.json.JSONArray
import org.json.JSONObject

class ScriptProRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSettings(): ScriptProSettings {
        val raw = prefs.getString(KEY_SETTINGS, null) ?: return ScriptProSettings()
        return runCatching {
            val o = JSONObject(raw)
            val blocklist = o.optJSONArray("blocklistPatterns")?.toStringList()
                ?: ScriptProSettings().blocklistPatterns
            ScriptProSettings(
                safeModeDisableAll = o.optBoolean("safeModeDisableAll", false),
                disabledInPrivateDefault = o.optBoolean("disabledInPrivateDefault", true),
                pauseOnBatterySaver = o.optBoolean("pauseOnBatterySaver", true),
                developerMode = o.optBoolean("developerMode", false),
                webAccessibleGuard = o.optBoolean("webAccessibleGuard", true),
                encryptStorageOption = o.optBoolean("encryptStorageOption", false),
                autoRefreshPauseOnInput = o.optBoolean("autoRefreshPauseOnInput", true),
                dynamicRuleLimitOverride = o.optInt("dynamicRuleLimitOverride", 30000),
                executionTimeLimitMs = o.optInt("executionTimeLimitMs", 3000),
                autoDisableUnusedDays = o.optInt("autoDisableUnusedDays", 60),
                storeMirrorUrl = o.optString("storeMirrorUrl", ""),
                blocklistPatterns = blocklist
            )
        }.getOrDefault(ScriptProSettings())
    }

    fun saveSettings(settings: ScriptProSettings) {
        val o = JSONObject().apply {
            put("safeModeDisableAll", settings.safeModeDisableAll)
            put("disabledInPrivateDefault", settings.disabledInPrivateDefault)
            put("pauseOnBatterySaver", settings.pauseOnBatterySaver)
            put("developerMode", settings.developerMode)
            put("webAccessibleGuard", settings.webAccessibleGuard)
            put("encryptStorageOption", settings.encryptStorageOption)
            put("autoRefreshPauseOnInput", settings.autoRefreshPauseOnInput)
            put("dynamicRuleLimitOverride", settings.dynamicRuleLimitOverride)
            put("executionTimeLimitMs", settings.executionTimeLimitMs)
            put("autoDisableUnusedDays", settings.autoDisableUnusedDays)
            put("storeMirrorUrl", settings.storeMirrorUrl)
            put("blocklistPatterns", settings.blocklistPatterns.toJsonArray())
        }
        prefs.edit().putString(KEY_SETTINGS, o.toString()).apply()
    }

    fun loadUserscripts(): List<UserscriptItem> {
        val raw = prefs.getString(KEY_USERSCRIPTS, null)
        if (raw == null) {
            val seed = listOf(
                UserscriptItem(
                    id = "us_sample_reader",
                    name = "Pembersih Tampilan Artikel",
                    namespace = "wbroser.local",
                    version = "1.0.0",
                    description = "Menyederhanakan jarak baca dan menandai tautan eksternal.",
                    matches = listOf("*://*/*"),
                    runAt = RunAtTiming.DOCUMENT_END,
                    source = DEFAULT_SAMPLE_USERSCRIPT,
                    enabled = true,
                    sha256Hex = ScriptProEngine.sha256Hex(DEFAULT_SAMPLE_USERSCRIPT)
                )
            )
            saveUserscripts(seed)
            return seed
        }
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val storageMap = mutableMapOf<String, String>()
                    o.optJSONObject("gmStorage")?.let { so ->
                        val keys = so.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            storageMap[k] = so.optString(k)
                        }
                    }
                    val runAtStr = o.optString("runAt", RunAtTiming.DOCUMENT_END.value)
                    val runAt = RunAtTiming.entries.firstOrNull { it.value == runAtStr || it.name == runAtStr }
                        ?: RunAtTiming.DOCUMENT_END
                    val src = o.optString("source")
                    add(
                        UserscriptItem(
                            id = o.optString("id", ScriptProEngine.newId("us")),
                            name = o.optString("name", "Skrip Kustom"),
                            namespace = o.optString("namespace", "local"),
                            version = o.optString("version", "1.0.0"),
                            description = o.optString("description", ""),
                            matches = o.optJSONArray("matches")?.toStringList() ?: listOf("*://*/*"),
                            excludes = o.optJSONArray("excludes")?.toStringList() ?: emptyList(),
                            connectHosts = o.optJSONArray("connectHosts")?.toStringList() ?: emptyList(),
                            runAt = runAt,
                            requireUrls = o.optJSONArray("requireUrls")?.toStringList() ?: emptyList(),
                            updateUrl = o.optString("updateUrl", ""),
                            source = src,
                            enabled = o.optBoolean("enabled", true),
                            isolatedWorld = o.optBoolean("isolatedWorld", true),
                            consolePrefix = o.optBoolean("consolePrefix", true),
                            disabledTabIds = o.optJSONArray("disabledTabIds")?.toStringList()?.toSet() ?: emptySet(),
                            gmStorage = storageMap,
                            sha256Hex = o.optString("sha256Hex", ScriptProEngine.sha256Hex(src)),
                            sriExpected = o.optString("sriExpected", ""),
                            lastUpdateStatus = o.optString("lastUpdateStatus", "")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveUserscripts(items: List<UserscriptItem>) {
        val arr = JSONArray()
        items.forEach { it ->
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("name", it.name)
                put("namespace", it.namespace)
                put("version", it.version)
                put("description", it.description)
                put("matches", it.matches.toJsonArray())
                put("excludes", it.excludes.toJsonArray())
                put("connectHosts", it.connectHosts.toJsonArray())
                put("runAt", it.runAt.value)
                put("requireUrls", it.requireUrls.toJsonArray())
                put("updateUrl", it.updateUrl)
                put("source", it.source)
                put("enabled", it.enabled)
                put("isolatedWorld", it.isolatedWorld)
                put("consolePrefix", it.consolePrefix)
                put("disabledTabIds", it.disabledTabIds.toList().toJsonArray())
                put("gmStorage", JSONObject(it.gmStorage))
                put("sha256Hex", it.sha256Hex)
                put("sriExpected", it.sriExpected)
                put("lastUpdateStatus", it.lastUpdateStatus)
            })
        }
        prefs.edit().putString(KEY_USERSCRIPTS, arr.toString()).apply()
    }

    fun loadUserstyles(): List<UserstyleItem> {
        val raw = prefs.getString(KEY_USERSTYLES, null)
        if (raw == null) {
            val seed = listOf(
                UserstyleItem(
                    id = "st_sample_cobalt",
                    name = "Aksen Seleksi Halus",
                    scopePattern = "*",
                    scopeMode = StyleScopeMode.DOMAIN,
                    css = DEFAULT_SAMPLE_USERSTYLE,
                    variables = ScriptProEngine.extractUserstyleVars(DEFAULT_SAMPLE_USERSTYLE),
                    enabled = true,
                    overrideImportant = true
                )
            )
            saveUserstyles(seed)
            return seed
        }
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val vars = linkedMapOf<String, String>()
                    o.optJSONObject("variables")?.let { vo ->
                        val keys = vo.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            vars[k] = vo.optString(k)
                        }
                    }
                    val mode = runCatching {
                        StyleScopeMode.valueOf(o.optString("scopeMode", StyleScopeMode.DOMAIN.name))
                    }.getOrDefault(StyleScopeMode.DOMAIN)
                    add(
                        UserstyleItem(
                            id = o.optString("id", ScriptProEngine.newId("st")),
                            name = o.optString("name", "Gaya Kustom"),
                            scopePattern = o.optString("scopePattern", "*"),
                            scopeMode = mode,
                            css = o.optString("css", ""),
                            variables = vars,
                            enabled = o.optBoolean("enabled", true),
                            overrideImportant = o.optBoolean("overrideImportant", true)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveUserstyles(items: List<UserstyleItem>) {
        val arr = JSONArray()
        items.forEach { st ->
            arr.put(JSONObject().apply {
                put("id", st.id)
                put("name", st.name)
                put("scopePattern", st.scopePattern)
                put("scopeMode", st.scopeMode.name)
                put("css", st.css)
                put("variables", JSONObject(st.variables))
                put("enabled", st.enabled)
                put("overrideImportant", st.overrideImportant)
            })
        }
        prefs.edit().putString(KEY_USERSTYLES, arr.toString()).apply()
    }

    fun loadHideRules(): List<ElementHideRule> {
        val raw = prefs.getString(KEY_HIDE_RULES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        ElementHideRule(
                            id = o.optString("id", ScriptProEngine.newId("eh")),
                            domain = o.optString("domain", "*"),
                            selector = o.optString("selector", ""),
                            enabled = o.optBoolean("enabled", true),
                            createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveHideRules(items: List<ElementHideRule>) {
        val arr = JSONArray()
        items.forEach { r ->
            arr.put(JSONObject().apply {
                put("id", r.id)
                put("domain", r.domain)
                put("selector", r.selector)
                put("enabled", r.enabled)
                put("createdAtMs", r.createdAtMs)
            })
        }
        prefs.edit().putString(KEY_HIDE_RULES, arr.toString()).apply()
    }

    fun loadRedirectRules(): List<RedirectRule> {
        val raw = prefs.getString(KEY_REDIRECT_RULES, null)
        if (raw == null) {
            val seed = listOf(
                RedirectRule(
                    id = "rd_sample_amp",
                    name = "Lepas parameter UTM",
                    regexPattern = "([?&])utm_[^&]*(&|$)",
                    replacement = "$1",
                    enabled = false
                )
            )
            saveRedirectRules(seed)
            return seed
        }
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        RedirectRule(
                            id = o.optString("id", ScriptProEngine.newId("rd")),
                            name = o.optString("name", "Aturan Pengalihan"),
                            regexPattern = o.optString("regexPattern", ""),
                            replacement = o.optString("replacement", ""),
                            enabled = o.optBoolean("enabled", true)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveRedirectRules(items: List<RedirectRule>) {
        val arr = JSONArray()
        items.forEach { r ->
            arr.put(JSONObject().apply {
                put("id", r.id)
                put("name", r.name)
                put("regexPattern", r.regexPattern)
                put("replacement", r.replacement)
                put("enabled", r.enabled)
            })
        }
        prefs.edit().putString(KEY_REDIRECT_RULES, arr.toString()).apply()
    }

    fun loadHeaderRules(): List<HeaderRule> {
        val raw = prefs.getString(KEY_HEADER_RULES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val action = runCatching {
                        HeaderRuleAction.valueOf(o.optString("action", HeaderRuleAction.SET.name))
                    }.getOrDefault(HeaderRuleAction.SET)
                    add(
                        HeaderRule(
                            id = o.optString("id", ScriptProEngine.newId("hd")),
                            domain = o.optString("domain", "*"),
                            headerName = o.optString("headerName", ""),
                            headerValue = o.optString("headerValue", ""),
                            action = action,
                            enabled = o.optBoolean("enabled", true)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveHeaderRules(items: List<HeaderRule>) {
        val arr = JSONArray()
        items.forEach { r ->
            arr.put(JSONObject().apply {
                put("id", r.id)
                put("domain", r.domain)
                put("headerName", r.headerName)
                put("headerValue", r.headerValue)
                put("action", r.action.name)
                put("enabled", r.enabled)
            })
        }
        prefs.edit().putString(KEY_HEADER_RULES, arr.toString()).apply()
    }

    fun loadCookieRules(): List<CookieAutoRule> {
        val raw = prefs.getString(KEY_COOKIE_RULES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        CookieAutoRule(
                            id = o.optString("id", ScriptProEngine.newId("ck")),
                            domain = o.optString("domain", ""),
                            keepNamesCsv = o.optString("keepNamesCsv", ""),
                            enabled = o.optBoolean("enabled", true)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveCookieRules(items: List<CookieAutoRule>) {
        val arr = JSONArray()
        items.forEach { r ->
            arr.put(JSONObject().apply {
                put("id", r.id)
                put("domain", r.domain)
                put("keepNamesCsv", r.keepNamesCsv)
                put("enabled", r.enabled)
            })
        }
        prefs.edit().putString(KEY_COOKIE_RULES, arr.toString()).apply()
    }

    fun loadMacros(): List<MacroItem> {
        val raw = prefs.getString(KEY_MACROS, null)
        if (raw == null) {
            val seed = listOf(
                MacroItem(
                    id = "mc_sample_scroll",
                    name = "Tutup Banner & Gulir Catatan",
                    steps = listOf(
                        MacroStep("ms_1", MacroActionType.IF_EXISTS, "button[aria-label='Close']", "", 200),
                        MacroStep("ms_2", MacroActionType.SCROLL, "", "420", 300),
                        MacroStep("ms_3", MacroActionType.WAIT, "", "{tanggal} · {domain}", 250)
                    ),
                    speedMultiplier = 1.0f,
                    loopCount = 1,
                    enabled = true
                )
            )
            saveMacros(seed)
            return seed
        }
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val stepsArr = o.optJSONArray("steps") ?: JSONArray()
                    val steps = buildList {
                        for (j in 0 until stepsArr.length()) {
                            val s = stepsArr.optJSONObject(j) ?: continue
                            val action = runCatching {
                                MacroActionType.valueOf(s.optString("action", MacroActionType.CLICK.name))
                            }.getOrDefault(MacroActionType.CLICK)
                            add(
                                MacroStep(
                                    id = s.optString("id", ScriptProEngine.newId("ms")),
                                    action = action,
                                    selector = s.optString("selector", ""),
                                    value = s.optString("value", ""),
                                    delayMs = s.optInt("delayMs", 250)
                                )
                            )
                        }
                    }
                    add(
                        MacroItem(
                            id = o.optString("id", ScriptProEngine.newId("mc")),
                            name = o.optString("name", "Makro Kustom"),
                            steps = steps,
                            speedMultiplier = o.optDouble("speedMultiplier", 1.0).toFloat(),
                            loopCount = o.optInt("loopCount", 1).coerceIn(1, 5),
                            enabled = o.optBoolean("enabled", true)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveMacros(items: List<MacroItem>) {
        val arr = JSONArray()
        items.forEach { m ->
            val stepsArr = JSONArray()
            m.steps.forEach { s ->
                stepsArr.put(JSONObject().apply {
                    put("id", s.id)
                    put("action", s.action.name)
                    put("selector", s.selector)
                    put("value", s.value)
                    put("delayMs", s.delayMs)
                })
            }
            arr.put(JSONObject().apply {
                put("id", m.id)
                put("name", m.name)
                put("steps", stepsArr)
                put("speedMultiplier", m.speedMultiplier.toDouble())
                put("loopCount", m.loopCount)
                put("enabled", m.enabled)
            })
        }
        prefs.edit().putString(KEY_MACROS, arr.toString()).apply()
    }

    fun loadProfiles(): List<ExtensionGroupProfile> {
        val raw = prefs.getString(KEY_PROFILES, null)
        if (raw == null) {
            val seed = listOf(
                ExtensionGroupProfile(
                    id = "pf_design",
                    name = "Mode Desain",
                    description = "Aktifkan gaya CSS kustom & penyembunyi elemen.",
                    active = false
                ),
                ExtensionGroupProfile(
                    id = "pf_research",
                    name = "Mode Riset",
                    description = "Prioritaskan skrip baca, makro, dan pemformat tab.",
                    active = true
                )
            )
            saveProfiles(seed)
            return seed
        }
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        ExtensionGroupProfile(
                            id = o.optString("id", ScriptProEngine.newId("pf")),
                            name = o.optString("name", "Profil"),
                            description = o.optString("description", ""),
                            active = o.optBoolean("active", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveProfiles(items: List<ExtensionGroupProfile>) {
        val arr = JSONArray()
        items.forEach { p ->
            arr.put(JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("description", p.description)
                put("active", p.active)
            })
        }
        prefs.edit().putString(KEY_PROFILES, arr.toString()).apply()
    }

    private fun JSONArray.toStringList(): List<String> = buildList {
        for (i in 0 until length()) {
            val s = optString(i)
            if (s.isNotEmpty()) add(s)
        }
    }

    private fun List<String>.toJsonArray(): JSONArray = JSONArray().also { arr ->
        forEach { arr.put(it) }
    }

    companion object {
        private const val PREFS_NAME = "wbroser_script_pro"
        private const val KEY_SETTINGS = "settings_json"
        private const val KEY_USERSCRIPTS = "userscripts_json"
        private const val KEY_USERSTYLES = "userstyles_json"
        private const val KEY_HIDE_RULES = "hide_rules_json"
        private const val KEY_REDIRECT_RULES = "redirect_rules_json"
        private const val KEY_HEADER_RULES = "header_rules_json"
        private const val KEY_COOKIE_RULES = "cookie_rules_json"
        private const val KEY_MACROS = "macros_json"
        private const val KEY_PROFILES = "profiles_json"
    }
}
