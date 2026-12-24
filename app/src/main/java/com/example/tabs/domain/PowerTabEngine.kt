package com.example.tabs.domain

import com.example.data.HOME_URL
import com.example.data.TabGroup
import com.example.data.TabItem
import com.example.data.Workspace
import com.example.util.SmartOmniboxEngine
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs

object PowerTabEngine {

    fun extractDomainLabel(url: String): String {
        if (url == HOME_URL || url.isBlank()) return "Tab Baru"
        if (url.startsWith("file://")) return "Berkas Lokal"
        return SmartOmniboxEngine.extractHost(url).ifBlank { "Lainnya" }
    }

    fun applyTitleMask(title: String, regexPattern: String, replacement: String): String {
        if (regexPattern.isBlank()) return title
        return runCatching {
            title.replace(Regex(regexPattern), replacement).trim().ifBlank { title }
        }.getOrDefault(title)
    }

    fun estimateTabRamMb(tab: TabItem): Int {
        if (tab.isHibernated) return 4
        if (tab.url == HOME_URL) return 22
        var base = 68 + (abs(tab.id.hashCode()) % 45)
        if (tab.isPlayingAudio) base += 54
        if (tab.isLoading) base += 28
        if (tab.url.contains("youtube") || tab.url.contains("figma") || tab.url.contains("docs.google")) {
            base += 95
        }
        return base
    }

    fun computeAgeMinutes(tab: TabItem, nowMs: Long = System.currentTimeMillis()): Long =
        ((nowMs - tab.lastActiveAt).coerceAtLeast(0L)) / 60_000L

    fun computeAgeAlpha(tab: TabItem, nowMs: Long = System.currentTimeMillis(), enabled: Boolean): Float {
        if (!enabled) return 1f
        if (tab.isHibernated) return 0.62f
        val mins = computeAgeMinutes(tab, nowMs)
        return when {
            mins < 5 -> 1f
            mins < 30 -> 0.9f
            mins < 180 -> 0.78f
            else -> 0.66f
        }
    }

    fun formatAgeLabel(tab: TabItem, nowMs: Long = System.currentTimeMillis()): String {
        val mins = computeAgeMinutes(tab, nowMs)
        return when {
            mins < 1 -> "Baru saja"
            mins < 60 -> "${mins}m lalu"
            mins < 1440 -> "${mins / 60}j lalu"
            else -> "${mins / 1440}h lalu"
        }
    }

    fun isHostAwakeWhitelisted(url: String, whitelist: List<String>): Boolean {
        val host = SmartOmniboxEngine.extractHost(url)
        if (host.isBlank()) return false
        return whitelist.any { w -> host.equals(w, ignoreCase = true) || host.endsWith(".$w", ignoreCase = true) }
    }

    fun filterTabs(
        tabs: List<TabItem>,
        filter: QuickTabFilter,
        unreadIds: Set<String>,
        searchQuery: String = ""
    ): List<TabItem> {
        val byFilter = when (filter) {
            QuickTabFilter.ALL -> tabs
            QuickTabFilter.AUDIO -> tabs.filter { it.isPlayingAudio || it.isMuted }
            QuickTabFilter.UNREAD -> tabs.filter { it.id in unreadIds }
            QuickTabFilter.HIBERNATED -> tabs.filter { it.isHibernated }
            QuickTabFilter.PINNED -> tabs.filter { it.isPinned }
        }
        val q = searchQuery.trim().lowercase()
        return if (q.isBlank()) byFilter
        else byFilter.filter { it.displayTitle.lowercase().contains(q) || it.url.lowercase().contains(q) }
    }

    fun sortTabs(tabs: List<TabItem>, criterion: TabSortCriterion): List<TabItem> {
        val comparator = when (criterion) {
            TabSortCriterion.CREATION_TIME -> compareBy<TabItem> { !it.isPinned }.thenBy { it.createdAt }
            TabSortCriterion.TITLE_AZ -> compareBy<TabItem> { !it.isPinned }.thenBy { it.displayTitle.lowercase() }
            TabSortCriterion.TITLE_ZA -> compareBy<TabItem> { !it.isPinned }.thenByDescending { it.displayTitle.lowercase() }
            TabSortCriterion.DOMAIN -> compareBy<TabItem> { !it.isPinned }.thenBy { extractDomainLabel(it.url).lowercase() }.thenBy { it.sortOrder }
            TabSortCriterion.LAST_ACCESSED_RECENT -> compareBy<TabItem> { !it.isPinned }.thenByDescending { it.lastActiveAt }
        }
        return tabs.sortedWith(comparator).mapIndexed { idx, t -> t.copy(sortOrder = idx) }
    }

    fun groupByDomainMatrix(tabs: List<TabItem>): Map<String, List<TabItem>> =
        tabs.groupBy { extractDomainLabel(it.url) }
            .toList()
            .sortedByDescending { it.second.size }
            .toMap()

    fun computeSessionDiff(currentTabs: List<TabItem>, sessionTabsJson: String): SessionDiffSummary {
        val currentMap = currentTabs.filter { it.url != HOME_URL }.associateBy { it.url }
        val savedPairs = mutableListOf<Pair<String, String>>()
        runCatching {
            val arr = JSONArray(sessionTabsJson)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val u = o.optString("url")
                if (u.isNotBlank() && u != HOME_URL) {
                    savedPairs.add(o.optString("title", u) to u)
                }
            }
        }
        val savedSet = savedPairs.map { it.second }.toSet()
        val added = savedPairs.filter { it.second !in currentMap }
        val removed = currentMap.values.filter { it.url !in savedSet }.map { it.displayTitle to it.url }
        val unchanged = savedPairs.count { it.second in currentMap }
        return SessionDiffSummary(addedUrls = added, removedUrls = removed, unchangedCount = unchanged)
    }

    fun serializeTabsJson(tabs: List<TabItem>): String {
        val arr = JSONArray()
        tabs.filterNot { it.isIncognito }.forEach { t ->
            arr.put(
                JSONObject().apply {
                    put("title", t.displayTitle)
                    put("url", t.url)
                    put("workspaceId", t.workspaceId)
                    put("containerId", t.containerId)
                    put("isPinned", t.isPinned)
                }
            )
        }
        return arr.toString()
    }

    fun exportTabsAsText(tabs: List<TabItem>, format: String): String = when (format.uppercase()) {
        "JSON" -> serializeTabsJson(tabs)
        "HTML" -> buildString {
            appendLine("<!DOCTYPE NETSCAPE-Bookmark-file-1>")
            appendLine("<TITLE>Sesi Tab WBroser</TITLE><H1>Daftar Tab Terbuka</H1><DL><p>")
            tabs.forEach { t ->
                appendLine("  <DT><A HREF=\"${t.url}\">${t.displayTitle}</A>")
            }
            appendLine("</DL><p>")
        }
        else -> buildString {
            appendLine("# Sesi Tab WBroser (${tabs.size} tab)")
            tabs.forEach { t ->
                appendLine("- [${t.displayTitle}](${t.url})")
            }
        }
    }

    fun inspectSessionHealth(
        tabs: List<TabItem>,
        windowIds: Set<String>,
        workspaces: List<Workspace>,
        groups: List<TabGroup>,
        sessionsJson: List<String>
    ): SessionHealthReport {
        val wsIds = workspaces.map { it.id }.toSet()
        val orphaned = tabs.count { it.windowId !in windowIds || it.workspaceId !in wsIds }
        val corrupted = sessionsJson.count { raw -> runCatching { JSONArray(raw) }.isFailure }
        val healthy = orphaned == 0 && corrupted == 0 && tabs.isNotEmpty()
        val msg = if (healthy) {
            "Integritas database sesi utuh (${tabs.size} tab, ${groups.size} grup, ${sessionsJson.size} arsip valid)."
        } else {
            "Ditemukan $orphaned tab yatim dan $corrupted arsip JSON bermasalah."
        }
        return SessionHealthReport(
            isHealthy = healthy,
            totalTabs = tabs.size,
            totalWindows = windowIds.size,
            totalWorkspaces = workspaces.size,
            totalGroups = groups.size,
            orphanedTabs = orphaned,
            corruptedEntries = corrupted,
            summaryMessage = msg
        )
    }

    fun buildWindowScriptProtectionJs(settings: PowerTabSettings, host: String): String {
        val authAllowed = settings.allowAuthPopupExceptions &&
            settings.authPopupDomains.any { host.endsWith(it, ignoreCase = true) }

        return """
            (function(){
              if (${settings.lockWindowSizePositionJs} && !window.__wbResizeLocked) {
                window.__wbResizeLocked = true;
                window.resizeTo = function(){};
                window.resizeBy = function(){};
                window.moveTo = function(){};
                window.moveBy = function(){};
              }
              if (${settings.disableWindowCloseByScript} && !window.__wbCloseLocked) {
                window.__wbCloseLocked = true;
                var origClose = window.close;
                window.close = function(){
                  if (window.opener) return origClose.apply(window, arguments);
                  return false;
                };
              }
              if (${settings.forcePopupLinksIntoTabs} && !${authAllowed} && !window.__wbPopupIntercepted) {
                window.__wbPopupIntercepted = true;
                var origOpen = window.open;
                window.open = function(u, target, features){
                  if (features && !${authAllowed} && u) {
                    return origOpen.call(window, u, '_blank');
                  }
                  return origOpen.apply(window, arguments);
                };
              }
            })();
        """.trimIndent()
    }
}
