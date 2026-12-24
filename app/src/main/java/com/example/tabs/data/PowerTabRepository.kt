package com.example.tabs.data

import android.content.Context
import com.example.tabs.domain.CloseButtonVisibility
import com.example.tabs.domain.CloseFocusRedirect
import com.example.tabs.domain.DoubleClickTabAction
import com.example.tabs.domain.NamedSessionTemplate
import com.example.tabs.domain.NewTabPlacement
import com.example.tabs.domain.PowerTabSettings
import com.example.tabs.domain.SessionSnapshotEntry
import com.example.tabs.domain.SplitDirection
import org.json.JSONArray
import org.json.JSONObject

class PowerTabRepository(context: Context) {

    private val prefs = context.getSharedPreferences("wbroser_power_tabs", Context.MODE_PRIVATE)

    fun loadSettings(): PowerTabSettings {
        val raw = prefs.getString("settings_json", null) ?: return PowerTabSettings()
        return runCatching {
            val o = JSONObject(raw)
            PowerTabSettings(
                autoGroupByDomain = o.optBoolean("autoGroupByDomain", false),
                autoGroupByOpener = o.optBoolean("autoGroupByOpener", true),
                tabGroupAutoCollapseOthers = o.optBoolean("tabGroupAutoCollapseOthers", false),
                awakeWhitelistDomains = o.optJSONArray("awakeWhitelistDomains")?.let { arr ->
                    (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
                } ?: PowerTabSettings().awakeWhitelistDomains,
                showTabAgeIndicator = o.optBoolean("showTabAgeIndicator", true),
                showRamTooltip = o.optBoolean("showRamTooltip", true),
                showFreezeIcon = o.optBoolean("showFreezeIcon", true),
                showOverflowCounter = o.optBoolean("showOverflowCounter", true),
                showUnreadIndicator = o.optBoolean("showUnreadIndicator", true),
                showLoadCompletePulse = o.optBoolean("showLoadCompletePulse", true),
                highContrastActiveBorder = o.optBoolean("highContrastActiveBorder", true),
                closeFocusRedirect = runCatching {
                    CloseFocusRedirect.valueOf(o.optString("closeFocusRedirect", CloseFocusRedirect.MRU.name))
                }.getOrDefault(CloseFocusRedirect.MRU),
                preventClosingLastTab = o.optBoolean("preventClosingLastTab", true),
                confirmCloseMultipleThreshold = o.optInt("confirmCloseMultipleThreshold", 10),
                confirmClosingPinnedTab = o.optBoolean("confirmClosingPinnedTab", true),
                preventDuplicateTabs = o.optBoolean("preventDuplicateTabs", false),
                splitDirection = runCatching {
                    SplitDirection.valueOf(o.optString("splitDirection", SplitDirection.VERTICAL_COLUMNS.name))
                }.getOrDefault(SplitDirection.VERTICAL_COLUMNS),
                stackAccordionMode = o.optBoolean("stackAccordionMode", true),
                twoLevelStackBar = o.optBoolean("twoLevelStackBar", true),
                workspaceAutoHibernation = o.optBoolean("workspaceAutoHibernation", false),
                treeFlattenMode = o.optBoolean("treeFlattenMode", false),
                treeMaxDepth = o.optInt("treeMaxDepth", 4),
                titleMaskRegex = o.optString("titleMaskRegex", "\\(\\d+\\+?\\)\\s*"),
                titleMaskReplacement = o.optString("titleMaskReplacement", ""),
                newTabPlacement = runCatching {
                    NewTabPlacement.valueOf(o.optString("newTabPlacement", NewTabPlacement.NEXT_TO_CURRENT.name))
                }.getOrDefault(NewTabPlacement.NEXT_TO_CURRENT),
                emptyNewTabAutoFocusAddress = o.optBoolean("emptyNewTabAutoFocusAddress", true),
                doubleClickTabAction = runCatching {
                    DoubleClickTabAction.valueOf(o.optString("doubleClickTabAction", DoubleClickTabAction.CLOSE.name))
                }.getOrDefault(DoubleClickTabAction.CLOSE),
                doubleClickEmptyBarNewTab = o.optBoolean("doubleClickEmptyBarNewTab", true),
                middleClickTabCloses = o.optBoolean("middleClickTabCloses", true),
                autoScrollToActiveTab = o.optBoolean("autoScrollToActiveTab", true),
                lockWindowSizePositionJs = o.optBoolean("lockWindowSizePositionJs", true),
                disableWindowCloseByScript = o.optBoolean("disableWindowCloseByScript", true),
                forcePopupLinksIntoTabs = o.optBoolean("forcePopupLinksIntoTabs", true),
                allowAuthPopupExceptions = o.optBoolean("allowAuthPopupExceptions", true),
                popOutMinimalMode = o.optBoolean("popOutMinimalMode", false),
                stickyTabAudioMute = o.optBoolean("stickyTabAudioMute", true),
                hoverDelayMs = o.optInt("hoverDelayMs", 350),
                disablePreviewAnimation = o.optBoolean("disablePreviewAnimation", false),
                minTabWidthDp = o.optInt("minTabWidthDp", 96),
                maxTabWidthDp = o.optInt("maxTabWidthDp", 220),
                closeButtonVisibility = runCatching {
                    CloseButtonVisibility.valueOf(o.optString("closeButtonVisibility", CloseButtonVisibility.ALL.name))
                }.getOrDefault(CloseButtonVisibility.ALL),
                recentlyClosedMaxLimit = o.optInt("recentlyClosedMaxLimit", 50),
                windowTitlePrefix = o.optString("windowTitlePrefix", ""),
                windowTitleSuffix = o.optString("windowTitleSuffix", ""),
                mergeSessionOnOpen = o.optBoolean("mergeSessionOnOpen", true),
                cycleOnlyWithinActiveGroup = o.optBoolean("cycleOnlyWithinActiveGroup", false),
                tabBarLockMode = o.optBoolean("tabBarLockMode", false),
                persistWindowZOrder = o.optBoolean("persistWindowZOrder", true),
                invertTabScrollWheel = o.optBoolean("invertTabScrollWheel", false)
            )
        }.getOrDefault(PowerTabSettings())
    }

    fun saveSettings(s: PowerTabSettings) {
        val o = JSONObject().apply {
            put("autoGroupByDomain", s.autoGroupByDomain)
            put("autoGroupByOpener", s.autoGroupByOpener)
            put("tabGroupAutoCollapseOthers", s.tabGroupAutoCollapseOthers)
            put("awakeWhitelistDomains", JSONArray(s.awakeWhitelistDomains))
            put("showTabAgeIndicator", s.showTabAgeIndicator)
            put("showRamTooltip", s.showRamTooltip)
            put("showFreezeIcon", s.showFreezeIcon)
            put("showOverflowCounter", s.showOverflowCounter)
            put("showUnreadIndicator", s.showUnreadIndicator)
            put("showLoadCompletePulse", s.showLoadCompletePulse)
            put("highContrastActiveBorder", s.highContrastActiveBorder)
            put("closeFocusRedirect", s.closeFocusRedirect.name)
            put("preventClosingLastTab", s.preventClosingLastTab)
            put("confirmCloseMultipleThreshold", s.confirmCloseMultipleThreshold)
            put("confirmClosingPinnedTab", s.confirmClosingPinnedTab)
            put("preventDuplicateTabs", s.preventDuplicateTabs)
            put("splitDirection", s.splitDirection.name)
            put("stackAccordionMode", s.stackAccordionMode)
            put("twoLevelStackBar", s.twoLevelStackBar)
            put("workspaceAutoHibernation", s.workspaceAutoHibernation)
            put("treeFlattenMode", s.treeFlattenMode)
            put("treeMaxDepth", s.treeMaxDepth)
            put("titleMaskRegex", s.titleMaskRegex)
            put("titleMaskReplacement", s.titleMaskReplacement)
            put("newTabPlacement", s.newTabPlacement.name)
            put("emptyNewTabAutoFocusAddress", s.emptyNewTabAutoFocusAddress)
            put("doubleClickTabAction", s.doubleClickTabAction.name)
            put("doubleClickEmptyBarNewTab", s.doubleClickEmptyBarNewTab)
            put("middleClickTabCloses", s.middleClickTabCloses)
            put("autoScrollToActiveTab", s.autoScrollToActiveTab)
            put("lockWindowSizePositionJs", s.lockWindowSizePositionJs)
            put("disableWindowCloseByScript", s.disableWindowCloseByScript)
            put("forcePopupLinksIntoTabs", s.forcePopupLinksIntoTabs)
            put("allowAuthPopupExceptions", s.allowAuthPopupExceptions)
            put("popOutMinimalMode", s.popOutMinimalMode)
            put("stickyTabAudioMute", s.stickyTabAudioMute)
            put("hoverDelayMs", s.hoverDelayMs)
            put("disablePreviewAnimation", s.disablePreviewAnimation)
            put("minTabWidthDp", s.minTabWidthDp)
            put("maxTabWidthDp", s.maxTabWidthDp)
            put("closeButtonVisibility", s.closeButtonVisibility.name)
            put("recentlyClosedMaxLimit", s.recentlyClosedMaxLimit)
            put("windowTitlePrefix", s.windowTitlePrefix)
            put("windowTitleSuffix", s.windowTitleSuffix)
            put("mergeSessionOnOpen", s.mergeSessionOnOpen)
            put("cycleOnlyWithinActiveGroup", s.cycleOnlyWithinActiveGroup)
            put("tabBarLockMode", s.tabBarLockMode)
            put("persistWindowZOrder", s.persistWindowZOrder)
            put("invertTabScrollWheel", s.invertTabScrollWheel)
        }
        prefs.edit().putString("settings_json", o.toString()).apply()
    }

    fun loadTemplates(): List<NamedSessionTemplate> {
        val raw = prefs.getString("templates_json", null)
        if (raw.isNullOrBlank()) {
            return listOf(
                NamedSessionTemplate(
                    id = "tpl_daily",
                    name = "Riset & Referensi",
                    urls = listOf("https://id.wikipedia.org", "https://developer.mozilla.org", "https://github.com")
                ),
                NamedSessionTemplate(
                    id = "tpl_news",
                    name = "Pantauan Berita",
                    urls = listOf("https://news.ycombinator.com", "https://www.bbc.com")
                )
            )
        }
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val urlsArr = o.optJSONArray("urls") ?: JSONArray()
                NamedSessionTemplate(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    urls = (0 until urlsArr.length()).mapNotNull { urlsArr.optString(it).takeIf { u -> u.isNotBlank() } },
                    workspaceId = o.optString("workspaceId", "ws_general")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveTemplates(list: List<NamedSessionTemplate>) {
        val arr = JSONArray()
        list.forEach { t ->
            arr.put(JSONObject().apply {
                put("id", t.id)
                put("name", t.name)
                put("urls", JSONArray(t.urls))
                put("workspaceId", t.workspaceId)
            })
        }
        prefs.edit().putString("templates_json", arr.toString()).apply()
    }

    fun loadSnapshots(): List<SessionSnapshotEntry> {
        val raw = prefs.getString("snapshots_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                SessionSnapshotEntry(
                    id = o.optString("id"),
                    label = o.optString("label"),
                    tabCount = o.optInt("tabCount", 0),
                    tabsJson = o.optString("tabsJson", "[]"),
                    savedAt = o.optLong("savedAt", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveSnapshots(list: List<SessionSnapshotEntry>) {
        val arr = JSONArray()
        list.take(10).forEach { s ->
            arr.put(JSONObject().apply {
                put("id", s.id)
                put("label", s.label)
                put("tabCount", s.tabCount)
                put("tabsJson", s.tabsJson)
                put("savedAt", s.savedAt)
            })
        }
        prefs.edit().putString("snapshots_json", arr.toString()).apply()
    }

    fun loadWindowZOrder(): List<String> {
        val raw = prefs.getString("z_order_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { id -> id.isNotBlank() } }
        }.getOrDefault(emptyList())
    }

    fun saveWindowZOrder(ids: List<String>) {
        prefs.edit().putString("z_order_json", JSONArray(ids).toString()).apply()
    }
}
