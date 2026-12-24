package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

class BrowserRepository(context: Context) {
    private val dao = BrowserDatabase.getInstance(context).browserDao()
    private val prefs = context.getSharedPreferences("wbroser_prefs", Context.MODE_PRIVATE)

    val windows: Flow<List<BrowserWindow>> = dao.observeWindows().map { list ->
        list.map { BrowserWindow(id = it.id, name = it.name, createdAt = it.createdAt) }
    }

    val workspaces: Flow<List<Workspace>> = dao.observeWorkspaces().map { list ->
        list.map { Workspace(it.id, it.name, it.colorHex, it.iconKey, it.sortOrder) }
    }

    val groups: Flow<List<TabGroup>> = dao.observeGroups().map { list ->
        list.map {
            TabGroup(
                id = it.id,
                name = it.name,
                colorHex = it.colorHex,
                workspaceId = it.workspaceId,
                parentGroupId = it.parentGroupId,
                isCollapsed = it.isCollapsed,
                sortOrder = it.sortOrder
            )
        }
    }

    val tabs: Flow<List<TabItem>> = dao.observeTabs().map { list ->
        list.map { it.toDomain() }
    }

    val recentlyClosed: Flow<List<RecentlyClosedTab>> = dao.observeRecentlyClosed().map { list ->
        list.map { RecentlyClosedTab(it.id, it.title, it.url, it.workspaceId, it.isIncognito, it.closedAt) }
    }

    val searchEngines: Flow<List<SearchEngine>> = dao.observeSearchEngines().map { list ->
        list.map { SearchEngine(it.id, it.name, it.keyword, it.urlTemplate, it.isDefault) }
    }

    val bookmarks: Flow<List<BookmarkItem>> = dao.observeBookmarks().map { list ->
        list.map { BookmarkItem(it.id, it.title, it.url, it.folder, it.createdAt) }
    }

    val history: Flow<List<HistoryEntry>> = dao.observeHistory().map { list ->
        list.map { HistoryEntry(it.id, it.title, it.url, it.visitedAt) }
    }

    val savedSessions: Flow<List<SavedSession>> = dao.observeSavedSessions().map { list ->
        list.map { SavedSession(it.id, it.name, it.tabsJson, it.tabCount, it.isAutoBackup, it.savedAt) }
    }

    val sendToSelf: Flow<List<SendToSelfItem>> = dao.observeSendToSelf().map { list ->
        list.map { SendToSelfItem(it.id, it.title, it.url, it.deviceLabel, it.createdAt) }
    }

    val siteRules: Flow<List<SiteRule>> = dao.observeSiteRules().map { list ->
        list.map { SiteRule(it.host, it.isMuted, it.zoomPercent) }
    }

    suspend fun getTabsSnapshot(): List<TabItem> = dao.getTabsSnapshot().map { it.toDomain() }

    suspend fun upsertWindow(w: BrowserWindow) = dao.upsertWindow(WindowEntity(w.id, w.name, w.createdAt))
    suspend fun deleteWindow(id: String) {
        dao.deleteTabsByWindow(id)
        dao.deleteWindow(id)
    }

    suspend fun upsertWorkspace(ws: Workspace) = dao.upsertWorkspace(
        WorkspaceEntity(ws.id, ws.name, ws.colorHex, ws.iconKey, ws.sortOrder)
    )
    suspend fun deleteWorkspace(id: String) {
        dao.deleteTabsByWorkspace(id)
        dao.deleteWorkspace(id)
    }

    suspend fun upsertGroup(g: TabGroup) = dao.upsertGroup(
        TabGroupEntity(g.id, g.name, g.colorHex, g.workspaceId, g.parentGroupId, g.isCollapsed, g.sortOrder)
    )
    suspend fun deleteGroup(id: String) = dao.deleteGroup(id)

    suspend fun upsertTab(t: TabItem) = dao.upsertTab(t.toEntity())
    suspend fun upsertTabs(tabs: List<TabItem>) = dao.upsertTabs(tabs.map { it.toEntity() })
    suspend fun deleteTab(id: String) = dao.deleteTab(id)
    suspend fun deleteTabs(ids: List<String>) = if (ids.isNotEmpty()) dao.deleteTabsByIds(ids) else Unit

    suspend fun addRecentlyClosed(item: RecentlyClosedTab) = dao.insertRecentlyClosed(
        RecentlyClosedTabEntity(item.id, item.title, item.url, item.workspaceId, item.isIncognito, item.closedAt)
    )
    suspend fun deleteRecentlyClosed(id: String) = dao.deleteRecentlyClosed(id)
    suspend fun clearRecentlyClosed() = dao.clearRecentlyClosed()

    suspend fun upsertSearchEngine(e: SearchEngine) = dao.upsertSearchEngine(
        SearchEngineEntity(e.id, e.name, e.keyword.lowercase().trim(), e.urlTemplate.trim(), e.isDefault)
    )
    suspend fun deleteSearchEngine(id: String) = dao.deleteSearchEngine(id)

    suspend fun upsertBookmark(b: BookmarkItem) = dao.upsertBookmark(
        BookmarkEntity(b.id, b.title, b.url, b.folder, b.createdAt)
    )
    suspend fun deleteBookmark(id: String) = dao.deleteBookmark(id)
    suspend fun deleteBookmarkByUrl(url: String) = dao.deleteBookmarkByUrl(url)

    suspend fun addHistory(entry: HistoryEntry) = dao.insertHistory(
        HistoryEntity(entry.id, entry.title, entry.url, entry.visitedAt)
    )
    suspend fun deleteHistory(id: String) = dao.deleteHistory(id)
    suspend fun deleteHistorySince(cutoffMs: Long) = dao.deleteHistorySince(cutoffMs)
    suspend fun deleteHistoryByDomain(domain: String) = dao.deleteHistoryByDomain(domain)
    suspend fun clearHistory() = dao.clearHistory()

    suspend fun saveSession(name: String, tabs: List<TabItem>, isAutoBackup: Boolean = false) {
        val arr = JSONArray()
        tabs.filterNot { it.isIncognito }.forEach { tab ->
            arr.put(
                JSONObject().apply {
                    put("title", tab.displayTitle)
                    put("url", tab.url)
                    put("workspaceId", tab.workspaceId)
                    put("containerId", tab.containerId)
                    put("isPinned", tab.isPinned)
                }
            )
        }
        if (isAutoBackup) dao.clearAutoBackups()
        dao.upsertSession(
            SavedSessionEntity(
                id = if (isAutoBackup) "auto_backup_latest" else java.util.UUID.randomUUID().toString(),
                name = name,
                tabsJson = arr.toString(),
                tabCount = arr.length(),
                isAutoBackup = isAutoBackup,
                savedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteSession(id: String) = dao.deleteSession(id)

    suspend fun addSendToSelf(item: SendToSelfItem) = dao.insertSendToSelf(
        SendToSelfEntity(item.id, item.title, item.url, item.deviceLabel, item.createdAt)
    )
    suspend fun deleteSendToSelf(id: String) = dao.deleteSendToSelf(id)

    suspend fun upsertSiteRule(rule: SiteRule) = dao.upsertSiteRule(
        SiteRuleEntity(rule.host.lowercase(), rule.isMuted, rule.zoomPercent)
    )

    fun loadSettings(): BrowserSettings {
        val tabBarMode = runCatching {
            TabBarMode.valueOf(prefs.getString("tab_bar_mode", TabBarMode.COMPACT.name)!!)
        }.getOrDefault(TabBarMode.COMPACT)
        val autoClose = runCatching {
            AutoCloseDuration.valueOf(prefs.getString("auto_close", AutoCloseDuration.NEVER.name)!!)
        }.getOrDefault(AutoCloseDuration.NEVER)
        val readerTheme = runCatching {
            ReaderTheme.valueOf(prefs.getString("reader_theme", ReaderTheme.DARK.name)!!)
        }.getOrDefault(ReaderTheme.DARK)
        val readerFont = runCatching {
            ReaderFont.valueOf(prefs.getString("reader_font", ReaderFont.SANS.name)!!)
        }.getOrDefault(ReaderFont.SANS)
        val darkOverrideRaw = prefs.getInt("dark_theme_override", -1)
        return BrowserSettings(
            showFullUrl = prefs.getBoolean("show_full_url", false),
            smoothScrolling = prefs.getBoolean("smooth_scrolling", true),
            spatialNavigation = prefs.getBoolean("spatial_nav", false),
            caretBrowsing = prefs.getBoolean("caret_browsing", false),
            edgeSwipeEnabled = prefs.getBoolean("edge_swipe", true),
            alwaysOnTop = prefs.getBoolean("always_on_top", false),
            tabBarMode = tabBarMode,
            autoCloseDuration = autoClose,
            externalLinkWorkspaceId = prefs.getString("external_ws_id", null),
            darkThemeOverride = when (darkOverrideRaw) {
                0 -> false
                1 -> true
                else -> null
            },
            readerSettings = ReaderSettings(
                theme = readerTheme,
                font = readerFont,
                fontSizeSp = prefs.getInt("reader_font_size", 17),
                lineHeightMultiplier = prefs.getFloat("reader_line_height", 1.6f),
                horizontalPaddingDp = prefs.getInt("reader_padding", 20),
                autoDetectEnabled = prefs.getBoolean("reader_auto_detect", true)
            )
        )
    }

    fun persistSettings(s: BrowserSettings) {
        prefs.edit()
            .putBoolean("show_full_url", s.showFullUrl)
            .putBoolean("smooth_scrolling", s.smoothScrolling)
            .putBoolean("spatial_nav", s.spatialNavigation)
            .putBoolean("caret_browsing", s.caretBrowsing)
            .putBoolean("edge_swipe", s.edgeSwipeEnabled)
            .putBoolean("always_on_top", s.alwaysOnTop)
            .putString("tab_bar_mode", s.tabBarMode.name)
            .putString("auto_close", s.autoCloseDuration.name)
            .putString("external_ws_id", s.externalLinkWorkspaceId)
            .putInt(
                "dark_theme_override",
                when (s.darkThemeOverride) {
                    false -> 0
                    true -> 1
                    null -> -1
                }
            )
            .putString("reader_theme", s.readerSettings.theme.name)
            .putString("reader_font", s.readerSettings.font.name)
            .putInt("reader_font_size", s.readerSettings.fontSizeSp)
            .putFloat("reader_line_height", s.readerSettings.lineHeightMultiplier)
            .putInt("reader_padding", s.readerSettings.horizontalPaddingDp)
            .putBoolean("reader_auto_detect", s.readerSettings.autoDetectEnabled)
            .apply()
    }

    fun wasUncleanShutdown(): Boolean = prefs.getBoolean("session_running", false)
    fun markSessionRunning(running: Boolean) {
        prefs.edit().putBoolean("session_running", running).apply()
    }

    fun isSeeded(): Boolean = prefs.getBoolean("seeded_v1", false)
    fun markSeeded() {
        prefs.edit().putBoolean("seeded_v1", true).apply()
    }

    private fun TabEntity.toDomain() = TabItem(
        id = id,
        windowId = windowId,
        workspaceId = workspaceId,
        groupId = groupId,
        stackId = stackId,
        parentTabId = parentTabId,
        containerId = containerId,
        url = url,
        title = title,
        customTitle = customTitle,
        colorHex = colorHex,
        faviconOverride = runCatching { FaviconOverride.valueOf(faviconOverrideName) }
            .getOrDefault(FaviconOverride.NONE),
        isPinned = isPinned,
        isLocked = isLocked,
        isIncognito = isIncognito,
        isHibernated = isHibernated,
        isMuted = isMuted,
        textZoomPercent = textZoomPercent,
        pageZoomPercent = pageZoomPercent,
        autoRefreshSeconds = autoRefreshSeconds,
        sortOrder = sortOrder,
        lastActiveAt = lastActiveAt,
        createdAt = createdAt
    )

    private fun TabItem.toEntity() = TabEntity(
        id = id,
        windowId = windowId,
        workspaceId = workspaceId,
        groupId = groupId,
        stackId = stackId,
        parentTabId = parentTabId,
        containerId = containerId,
        url = url,
        title = title,
        customTitle = customTitle,
        colorHex = colorHex,
        faviconOverrideName = faviconOverride.name,
        isPinned = isPinned,
        isLocked = isLocked,
        isIncognito = isIncognito,
        isHibernated = isHibernated,
        isMuted = isMuted,
        textZoomPercent = textZoomPercent,
        pageZoomPercent = pageZoomPercent,
        autoRefreshSeconds = autoRefreshSeconds,
        sortOrder = sortOrder,
        lastActiveAt = lastActiveAt,
        createdAt = createdAt
    )
}
