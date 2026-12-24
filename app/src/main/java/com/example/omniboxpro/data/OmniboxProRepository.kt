package com.example.omniboxpro.data

import android.content.Context
import com.example.omniboxpro.domain.KeybindingEntry
import com.example.omniboxpro.domain.KeywordTriggerMode
import com.example.omniboxpro.domain.MouseGestureRule
import com.example.omniboxpro.domain.OmniboxEngineProfile
import com.example.omniboxpro.domain.OmniboxProEngine
import com.example.omniboxpro.domain.OmniboxProSettings
import com.example.omniboxpro.domain.PinnedDomainRule
import org.json.JSONArray
import org.json.JSONObject

class OmniboxProRepository(context: Context) {
    private val prefs = context.getSharedPreferences("wbroser_omnibox_pro", Context.MODE_PRIVATE)

    fun loadSettings(): OmniboxProSettings {
        val raw = prefs.getString("settings", null) ?: return OmniboxProSettings()
        return runCatching {
            val o = JSONObject(raw)
            OmniboxProSettings(
                separateSearchBar = o.optBoolean("sepSearch", false),
                domainOnlyAutocomplete = o.optBoolean("domOnly", false),
                disableInlineAutocomplete = o.optBoolean("noInline", false),
                stripProtocolDisplay = o.optBoolean("stripProto", true),
                clickToSelectAll = o.optBoolean("clickSelAll", true),
                customDomainSuffix = o.optString("customSuffix", ".id"),
                shiftEnterSuffix = o.optString("shiftSuffix", ".net"),
                showSecurityLabel = o.optBoolean("secLabel", true),
                showSearchTermHighlight = o.optBoolean("termHighlight", true),
                maxSuggestionsLimit = o.optInt("maxSug", 8).coerceIn(3, 15),
                showSuggestionDescription = o.optBoolean("sugDesc", true),
                keywordTriggerMode = KeywordTriggerMode.entries.firstOrNull { it.name == o.optString("kwTrigger") } ?: KeywordTriggerMode.BOTH,
                disableNetworkQueries = o.optBoolean("noNetQueries", true),
                localhostHttpDefault = o.optBoolean("localHttp", true),
                bookmarkPriorityBoost = o.optBoolean("bmBoost", true),
                frecencyScoringEnabled = o.optBoolean("frecency", true),
                autoHideOnScroll = o.optBoolean("autoHide", false),
                readOnlyLockMode = o.optBoolean("readOnly", false),
                linkHintsEnabled = o.optBoolean("linkHints", true),
                linkHintsChars = o.optString("hintChars", "asdfjkl;"),
                viScrollingEnabled = o.optBoolean("viScroll", true),
                mouseGestureTrailEnabled = o.optBoolean("mgTrail", true),
                mouseGestureHintEnabled = o.optBoolean("mgHint", true),
                rockerGestureEnabled = o.optBoolean("rocker", false),
                edgeScrollTabSwitching = o.optBoolean("edgeScroll", false),
                mouseSideBackAction = o.optString("sideBack", "back"),
                mouseSideForwardAction = o.optString("sideFwd", "forward"),
                scrollAccelerationEnabled = o.optBoolean("scrollAccel", true),
                tiltWheelHorizontalScroll = o.optBoolean("tiltScroll", true),
                navigationLoopGuard = o.optBoolean("loopGuard", true),
                commandPaletteChaining = o.optBoolean("palChain", false),
                showPwaInstallIcon = o.optBoolean("pwaIcon", true),
                showTranslateIcon = o.optBoolean("trIcon", true),
                showPasswordKeyIcon = o.optBoolean("pwIcon", true),
                showPopupBlockedIcon = o.optBoolean("popIcon", true),
                showCameraMicActivePill = o.optBoolean("camPill", true)
            )
        }.getOrDefault(OmniboxProSettings())
    }

    fun saveSettings(s: OmniboxProSettings) {
        val o = JSONObject().apply {
            put("sepSearch", s.separateSearchBar)
            put("domOnly", s.domainOnlyAutocomplete)
            put("noInline", s.disableInlineAutocomplete)
            put("stripProto", s.stripProtocolDisplay)
            put("clickSelAll", s.clickToSelectAll)
            put("customSuffix", s.customDomainSuffix)
            put("shiftSuffix", s.shiftEnterSuffix)
            put("secLabel", s.showSecurityLabel)
            put("termHighlight", s.showSearchTermHighlight)
            put("maxSug", s.maxSuggestionsLimit)
            put("sugDesc", s.showSuggestionDescription)
            put("kwTrigger", s.keywordTriggerMode.name)
            put("noNetQueries", s.disableNetworkQueries)
            put("localHttp", s.localhostHttpDefault)
            put("bmBoost", s.bookmarkPriorityBoost)
            put("frecency", s.frecencyScoringEnabled)
            put("autoHide", s.autoHideOnScroll)
            put("readOnly", s.readOnlyLockMode)
            put("linkHints", s.linkHintsEnabled)
            put("hintChars", s.linkHintsChars)
            put("viScroll", s.viScrollingEnabled)
            put("mgTrail", s.mouseGestureTrailEnabled)
            put("mgHint", s.mouseGestureHintEnabled)
            put("rocker", s.rockerGestureEnabled)
            put("edgeScroll", s.edgeScrollTabSwitching)
            put("sideBack", s.mouseSideBackAction)
            put("sideFwd", s.mouseSideForwardAction)
            put("scrollAccel", s.scrollAccelerationEnabled)
            put("tiltScroll", s.tiltWheelHorizontalScroll)
            put("loopGuard", s.navigationLoopGuard)
            put("palChain", s.commandPaletteChaining)
            put("pwaIcon", s.showPwaInstallIcon)
            put("trIcon", s.showTranslateIcon)
            put("pwIcon", s.showPasswordKeyIcon)
            put("popIcon", s.showPopupBlockedIcon)
            put("camPill", s.showCameraMicActivePill)
        }
        prefs.edit().putString("settings", o.toString()).apply()
    }

    fun loadEngines(): List<OmniboxEngineProfile> {
        val raw = prefs.getString("engines", null) ?: return OmniboxProEngine.DEFAULT_ENGINES
        val parsed = OmniboxProEngine.importEnginesFromJson(raw)
        return parsed.ifEmpty { OmniboxProEngine.DEFAULT_ENGINES }
    }

    fun saveEngines(list: List<OmniboxEngineProfile>) {
        prefs.edit().putString("engines", OmniboxProEngine.exportEnginesToJson(list)).apply()
    }

    fun loadSearchHistory(): List<String> {
        val raw = prefs.getString("search_history", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.getString(it) }
        }.getOrDefault(emptyList())
    }

    fun saveSearchHistory(list: List<String>) {
        val arr = JSONArray()
        list.take(40).forEach { arr.put(it) }
        prefs.edit().putString("search_history", arr.toString()).apply()
    }

    fun loadRecentCommandIds(): List<String> {
        val raw = prefs.getString("recent_commands", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.getString(it) }
        }.getOrDefault(emptyList())
    }

    fun saveRecentCommandIds(list: List<String>) {
        val arr = JSONArray()
        list.take(5).forEach { arr.put(it) }
        prefs.edit().putString("recent_commands", arr.toString()).apply()
    }

    fun loadPinnedDomains(): List<PinnedDomainRule> {
        val raw = prefs.getString("pinned_domains", null) ?: return listOf(
            PinnedDomainRule("pin_g", "g", "GitHub", "https://github.com")
        )
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                PinnedDomainRule(o.optString("id"), o.optString("prefix"), o.optString("title"), o.optString("url"))
            }
        }.getOrDefault(emptyList())
    }

    fun savePinnedDomains(list: List<PinnedDomainRule>) {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(JSONObject().apply {
                put("id", p.id); put("prefix", p.triggerPrefix); put("title", p.title); put("url", p.url)
            })
        }
        prefs.edit().putString("pinned_domains", arr.toString()).apply()
    }

    fun loadKeybindings(): List<KeybindingEntry> {
        val raw = prefs.getString("kb_map", null) ?: return OmniboxProEngine.DEFAULT_KEYBINDINGS
        return OmniboxProEngine.importKeybindingsAndGesturesJson(raw)?.first?.ifEmpty { OmniboxProEngine.DEFAULT_KEYBINDINGS }
            ?: OmniboxProEngine.DEFAULT_KEYBINDINGS
    }

    fun loadGestures(): List<MouseGestureRule> {
        val raw = prefs.getString("kb_map", null) ?: return OmniboxProEngine.DEFAULT_GESTURES
        return OmniboxProEngine.importKeybindingsAndGesturesJson(raw)?.second?.ifEmpty { OmniboxProEngine.DEFAULT_GESTURES }
            ?: OmniboxProEngine.DEFAULT_GESTURES
    }

    fun saveKeybindingsAndGestures(kbs: List<KeybindingEntry>, gs: List<MouseGestureRule>) {
        prefs.edit().putString("kb_map", OmniboxProEngine.exportKeybindingsAndGesturesJson(kbs, gs)).apply()
    }
}
