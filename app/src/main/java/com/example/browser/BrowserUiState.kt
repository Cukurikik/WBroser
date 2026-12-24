package com.example.browser

import android.graphics.Bitmap
import com.example.ai.AiSearchState
import com.example.data.ActiveSheet
import com.example.data.BookmarkItem
import com.example.data.BrowserSettings
import com.example.data.BrowserWindow
import com.example.data.ClosedWindowSnapshot
import com.example.data.FindState
import com.example.data.HistoryEntry
import com.example.data.LinkPreviewState
import com.example.data.MiniBrowserState
import com.example.data.ReaderArticle
import com.example.data.RecentlyClosedTab
import com.example.data.SavedSession
import com.example.data.SearchEngine
import com.example.data.SendToSelfItem
import com.example.data.SiteRule
import com.example.data.TabGroup
import com.example.data.TabHistoryNode
import com.example.data.TabItem
import com.example.data.TileLayout
import com.example.data.Workspace

data class BrowserUiState(
    val isReady: Boolean = false,
    val windows: List<BrowserWindow> = emptyList(),
    val activeWindowId: String = "",
    val workspaces: List<Workspace> = emptyList(),
    val activeWorkspaceId: String = "",
    val groups: List<TabGroup> = emptyList(),
    val allTabs: List<TabItem> = emptyList(),
    val activeTabId: String = "",
    val mruTabOrder: List<String> = emptyList(),
    val tileLayout: TileLayout = TileLayout.SINGLE,
    val tileTabIds: List<String> = emptyList(),
    val selectedTabIds: Set<String> = emptySet(),
    val isMultiSelectMode: Boolean = false,
    val recentlyClosed: List<RecentlyClosedTab> = emptyList(),
    val closedWindows: List<ClosedWindowSnapshot> = emptyList(),
    val searchEngines: List<SearchEngine> = emptyList(),
    val bookmarks: List<BookmarkItem> = emptyList(),
    val history: List<HistoryEntry> = emptyList(),
    val savedSessions: List<SavedSession> = emptyList(),
    val sendToSelfItems: List<SendToSelfItem> = emptyList(),
    val siteRules: Map<String, SiteRule> = emptyMap(),
    val settings: BrowserSettings = BrowserSettings(),
    val isFullScreen: Boolean = false,
    val isOmniboxFocused: Boolean = false,
    val omniboxQuery: String = "",
    val showBreadcrumbs: Boolean = false,
    val findState: FindState = FindState(),
    val isReaderModeActive: Boolean = false,
    val readerArticle: ReaderArticle? = null,
    val activeSheet: ActiveSheet = ActiveSheet.None,
    val tabHistoryNodes: List<TabHistoryNode> = emptyList(),
    val linkPreview: LinkPreviewState? = null,
    val miniBrowser: MiniBrowserState? = null,
    val aiSearchState: AiSearchState = AiSearchState.Idle,
    val showRecoveryPrompt: Boolean = false,
    val recoveryTabs: List<TabItem> = emptyList(),
    val thumbnails: Map<String, Bitmap> = emptyMap(),
    val toastMessage: String? = null
) {
    val activeWindow: BrowserWindow?
        get() = windows.firstOrNull { it.id == activeWindowId }

    val activeWorkspace: Workspace?
        get() = workspaces.firstOrNull { it.id == activeWorkspaceId }

    val currentWindowTabs: List<TabItem>
        get() = allTabs.filter { it.windowId == activeWindowId && it.workspaceId == activeWorkspaceId }

    val allWindowTabCount: Int
        get() = allTabs.count { it.windowId == activeWindowId }

    val activeTab: TabItem?
        get() = allTabs.firstOrNull { it.id == activeTabId } ?: currentWindowTabs.firstOrNull()

    val isCurrentBookmarked: Boolean
        get() {
            val url = activeTab?.url ?: return false
            return bookmarks.any { it.url == url }
        }
}
