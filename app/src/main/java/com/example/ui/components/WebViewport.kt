package com.example.ui.components

import android.view.ViewGroup
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.browser.WebViewPool
import com.example.data.ActiveSheet
import com.example.data.BookmarkItem
import com.example.data.BrowserSettings
import com.example.data.FindState
import com.example.data.HOME_URL
import com.example.data.RecentlyClosedTab
import com.example.data.SendToSelfItem
import com.example.data.TabItem
import com.example.data.TileLayout
import com.example.data.Workspace
import com.example.tabs.domain.SplitDirection

@Composable
fun WebViewport(
    tileLayout: TileLayout,
    activeTab: TabItem?,
    tiledTabs: List<TabItem>,
    webViewPool: WebViewPool,
    settings: BrowserSettings,
    findState: FindState,
    isFullScreen: Boolean,
    workspaces: List<Workspace>,
    activeWorkspace: Workspace?,
    bookmarks: List<BookmarkItem>,
    recentlyClosed: List<RecentlyClosedTab>,
    sendToSelfItems: List<SendToSelfItem>,
    onSelectPaneTab: (String) -> Unit,
    onFocusOmnibox: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onSwitchWorkspace: (String) -> Unit,
    onOpenCommandPalette: () -> Unit,
    onOpenAiSearch: () -> Unit,
    onOpenSplitScreen: () -> Unit,
    onOpenTabSwitcher: () -> Unit,
    onReopenClosed: (RecentlyClosedTab) -> Unit,
    onEdgeBack: () -> Unit,
    onEdgeForward: () -> Unit,
    onScrollTop: () -> Unit,
    onScrollBottom: () -> Unit,
    onExitFullScreen: () -> Unit,
    onWakeTab: (String) -> Unit,
    splitDirection: SplitDirection = SplitDirection.VERTICAL_COLUMNS,
    onSwapSplitPanes: () -> Unit = {},
    onDetachSplitPane: (String) -> Unit = {},
    onOpenSheet: (ActiveSheet) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        // Real Single or Multi-Pane Split Screen (2, 3, 4 live WebViews)
        when (tileLayout) {
            TileLayout.SINGLE -> {
                val tab = activeTab
                if (tab != null) {
                    SingleTabPane(
                        tab = tab,
                        isActive = true,
                        showPaneHeader = false,
                        webViewPool = webViewPool,
                        settings = settings,
                        workspaces = workspaces,
                        activeWorkspace = activeWorkspace,
                        bookmarks = bookmarks,
                        recentlyClosed = recentlyClosed,
                        sendToSelfItems = sendToSelfItems,
                        onSelectPaneTab = onSelectPaneTab,
                        onFocusOmnibox = onFocusOmnibox,
                        onOpenUrl = onOpenUrl,
                        onSwitchWorkspace = onSwitchWorkspace,
                        onOpenCommandPalette = onOpenCommandPalette,
                        onOpenAiSearch = onOpenAiSearch,
                        onOpenSplitScreen = onOpenSplitScreen,
                        onOpenTabSwitcher = onOpenTabSwitcher,
                        onReopenClosed = onReopenClosed,
                        onWakeTab = onWakeTab,
                        onSwapSplitPanes = onSwapSplitPanes,
                        onDetachSplitPane = onDetachSplitPane,
                        onOpenSheet = onOpenSheet,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            TileLayout.SPLIT_2 -> {
                if (splitDirection == SplitDirection.VERTICAL_COLUMNS) {
                    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        tiledTabs.take(2).forEach { tab ->
                            SingleTabPane(
                                tab = tab,
                                isActive = tab.id == activeTab?.id,
                                showPaneHeader = true,
                                webViewPool = webViewPool,
                                settings = settings,
                                workspaces = workspaces,
                                activeWorkspace = activeWorkspace,
                                bookmarks = bookmarks,
                                recentlyClosed = recentlyClosed,
                                sendToSelfItems = sendToSelfItems,
                                onSelectPaneTab = onSelectPaneTab,
                                onFocusOmnibox = onFocusOmnibox,
                                onOpenUrl = onOpenUrl,
                                onSwitchWorkspace = onSwitchWorkspace,
                                onOpenCommandPalette = onOpenCommandPalette,
                                onOpenAiSearch = onOpenAiSearch,
                                onOpenSplitScreen = onOpenSplitScreen,
                                onOpenTabSwitcher = onOpenTabSwitcher,
                                onReopenClosed = onReopenClosed,
                                onWakeTab = onWakeTab,
                                onSwapSplitPanes = onSwapSplitPanes,
                                onDetachSplitPane = onDetachSplitPane,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        tiledTabs.take(2).forEach { tab ->
                            SingleTabPane(
                                tab = tab,
                                isActive = tab.id == activeTab?.id,
                                showPaneHeader = true,
                                webViewPool = webViewPool,
                                settings = settings,
                                workspaces = workspaces,
                                activeWorkspace = activeWorkspace,
                                bookmarks = bookmarks,
                                recentlyClosed = recentlyClosed,
                                sendToSelfItems = sendToSelfItems,
                                onSelectPaneTab = onSelectPaneTab,
                                onFocusOmnibox = onFocusOmnibox,
                                onOpenUrl = onOpenUrl,
                                onSwitchWorkspace = onSwitchWorkspace,
                                onOpenCommandPalette = onOpenCommandPalette,
                                onOpenAiSearch = onOpenAiSearch,
                                onOpenSplitScreen = onOpenSplitScreen,
                                onOpenTabSwitcher = onOpenTabSwitcher,
                                onReopenClosed = onReopenClosed,
                                onWakeTab = onWakeTab,
                                onSwapSplitPanes = onSwapSplitPanes,
                                onDetachSplitPane = onDetachSplitPane,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            )
                        }
                    }
                }
            }
            TileLayout.SPLIT_3 -> {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    tiledTabs.firstOrNull()?.let { first ->
                        SingleTabPane(
                            tab = first,
                            isActive = first.id == activeTab?.id,
                            showPaneHeader = true,
                            webViewPool = webViewPool,
                            settings = settings,
                            workspaces = workspaces,
                            activeWorkspace = activeWorkspace,
                            bookmarks = bookmarks,
                            recentlyClosed = recentlyClosed,
                            sendToSelfItems = sendToSelfItems,
                            onSelectPaneTab = onSelectPaneTab,
                            onFocusOmnibox = onFocusOmnibox,
                            onOpenUrl = onOpenUrl,
                            onSwitchWorkspace = onSwitchWorkspace,
                            onOpenCommandPalette = onOpenCommandPalette,
                            onOpenAiSearch = onOpenAiSearch,
                            onOpenSplitScreen = onOpenSplitScreen,
                            onOpenTabSwitcher = onOpenTabSwitcher,
                            onReopenClosed = onReopenClosed,
                            onWakeTab = onWakeTab,
                            onOpenSheet = onOpenSheet,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        )
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        tiledTabs.drop(1).take(2).forEach { tab ->
                            SingleTabPane(
                                tab = tab,
                                isActive = tab.id == activeTab?.id,
                                showPaneHeader = true,
                                webViewPool = webViewPool,
                                settings = settings,
                                workspaces = workspaces,
                                activeWorkspace = activeWorkspace,
                                bookmarks = bookmarks,
                                recentlyClosed = recentlyClosed,
                                sendToSelfItems = sendToSelfItems,
                                onSelectPaneTab = onSelectPaneTab,
                                onFocusOmnibox = onFocusOmnibox,
                                onOpenUrl = onOpenUrl,
                                onSwitchWorkspace = onSwitchWorkspace,
                                onOpenCommandPalette = onOpenCommandPalette,
                                onOpenAiSearch = onOpenAiSearch,
                                onOpenSplitScreen = onOpenSplitScreen,
                                onOpenTabSwitcher = onOpenTabSwitcher,
                                onReopenClosed = onReopenClosed,
                                onWakeTab = onWakeTab,
                                onOpenSheet = onOpenSheet,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                }
            }
            TileLayout.SPLIT_4 -> {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    tiledTabs.take(4).chunked(2).forEach { rowTabs ->
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            rowTabs.forEach { tab ->
                                SingleTabPane(
                                    tab = tab,
                                    isActive = tab.id == activeTab?.id,
                                    showPaneHeader = true,
                                    webViewPool = webViewPool,
                                    settings = settings,
                                    workspaces = workspaces,
                                    activeWorkspace = activeWorkspace,
                                    bookmarks = bookmarks,
                                    recentlyClosed = recentlyClosed,
                                    sendToSelfItems = sendToSelfItems,
                                    onSelectPaneTab = onSelectPaneTab,
                                    onFocusOmnibox = onFocusOmnibox,
                                    onOpenUrl = onOpenUrl,
                                    onSwitchWorkspace = onSwitchWorkspace,
                                    onOpenCommandPalette = onOpenCommandPalette,
                                    onOpenAiSearch = onOpenAiSearch,
                                    onOpenSplitScreen = onOpenSplitScreen,
                                    onOpenTabSwitcher = onOpenTabSwitcher,
                                    onReopenClosed = onReopenClosed,
                                    onWakeTab = onWakeTab,
                                    onSwapSplitPanes = onSwapSplitPanes,
                                    onDetachSplitPane = onDetachSplitPane,
                                    onOpenSheet = onOpenSheet,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                        }
                    }
                }
            }
        }

        // Edge Swipe Back/Forward gesture strips
        if (settings.edgeSwipeEnabled && activeTab?.url != HOME_URL) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(14.dp)
                    .fillMaxHeight()
                    .pointerInput(activeTab?.id) {
                        var total = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { total = 0f },
                            onHorizontalDrag = { _, delta -> total += delta },
                            onDragEnd = { if (total > 64f) onEdgeBack() }
                        )
                    }
            )
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(14.dp)
                    .fillMaxHeight()
                    .pointerInput(activeTab?.id) {
                        var total = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { total = 0f },
                            onHorizontalDrag = { _, delta -> total += delta },
                            onDragEnd = { if (total < -64f) onEdgeForward() }
                        )
                    }
            )
        }

        // Find in Page Scrollbar Match Markers
        if (findState.isVisible && findState.scrollbarMarkers.isNotEmpty()) {
            Canvas(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 2.dp, top = 8.dp, bottom = 8.dp)
                    .width(8.dp)
                    .fillMaxHeight()
            ) {
                drawRect(color = Color.Black.copy(alpha = 0.25f))
                findState.scrollbarMarkers.forEach { norm ->
                    val y = (norm * size.height).coerceIn(0f, size.height - 4f)
                    drawRect(
                        color = Color(0xFFFDE047),
                        topLeft = Offset(0f, y),
                        size = Size(size.width, 4.dp.toPx())
                    )
                }
            }
        }

        // Auto-Refresh live indicator pill
        if (activeTab != null && activeTab.autoRefreshSeconds > 0) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Icon(
                        Icons.Filled.Refresh,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "${activeTab.autoRefreshSeconds}d",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        // Floating Scroll-to-Top / Scroll-to-Bottom quick buttons
        AnimatedVisibility(
            visible = activeTab != null && activeTab.url != HOME_URL && !isFullScreen && tileLayout == TileLayout.SINGLE,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(38.dp)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                        .clickable(onClick = onScrollTop)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Filled.KeyboardArrowUp,
                            contentDescription = stringResource(R.string.cd_scroll_top),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(38.dp)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                        .clickable(onClick = onScrollBottom)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Filled.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.cd_scroll_bottom),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Full-Screen Exit Pill
        if (isFullScreen) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onExitFullScreen)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(
                        Icons.Filled.FullscreenExit,
                        contentDescription = stringResource(R.string.cd_exit_fullscreen),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Keluar Layar Penuh", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun SingleTabPane(
    tab: TabItem,
    isActive: Boolean,
    showPaneHeader: Boolean,
    webViewPool: WebViewPool,
    settings: BrowserSettings,
    workspaces: List<Workspace>,
    activeWorkspace: Workspace?,
    bookmarks: List<BookmarkItem>,
    recentlyClosed: List<RecentlyClosedTab>,
    sendToSelfItems: List<SendToSelfItem>,
    onSelectPaneTab: (String) -> Unit,
    onFocusOmnibox: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onSwitchWorkspace: (String) -> Unit,
    onOpenCommandPalette: () -> Unit,
    onOpenAiSearch: () -> Unit,
    onOpenSplitScreen: () -> Unit,
    onOpenTabSwitcher: () -> Unit,
    onReopenClosed: (RecentlyClosedTab) -> Unit,
    onWakeTab: (String) -> Unit,
    onSwapSplitPanes: () -> Unit = {},
    onDetachSplitPane: (String) -> Unit = {},
    onOpenSheet: (ActiveSheet) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .border(
                width = if (showPaneHeader && isActive) 2.dp else if (showPaneHeader) 1.dp else 0.dp,
                color = if (showPaneHeader && isActive) MaterialTheme.colorScheme.secondary
                else if (showPaneHeader) MaterialTheme.colorScheme.outlineVariant
                else Color.Transparent
            )
            .clickable(enabled = showPaneHeader) { onSelectPaneTab(tab.id) }
    ) {
        if (showPaneHeader) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (isActive) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = tab.displayTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isActive) MaterialTheme.colorScheme.onSecondaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(26.dp)
                        .clip(CircleShape)
                        .clickable { onSwapSplitPanes() }
                ) {
                    Icon(Icons.Filled.SwapHoriz, contentDescription = "Tukar panel split", modifier = Modifier.size(14.dp))
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(26.dp)
                        .clip(CircleShape)
                        .clickable { onDetachSplitPane(tab.id) }
                ) {
                    Icon(Icons.Filled.CallSplit, contentDescription = "Lepas panel ke tab", modifier = Modifier.size(14.dp))
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                tab.url == HOME_URL -> NewTabPage(
                    isIncognito = tab.isIncognito,
                    activeWorkspace = activeWorkspace,
                    workspaces = workspaces,
                    bookmarks = bookmarks,
                    recentlyClosed = recentlyClosed,
                    sendToSelfItems = sendToSelfItems,
                    onFocusOmnibox = onFocusOmnibox,
                    onOpenUrl = onOpenUrl,
                    onSwitchWorkspace = onSwitchWorkspace,
                    onOpenCommandPalette = onOpenCommandPalette,
                    onOpenAiSearch = onOpenAiSearch,
                    onOpenSplitScreen = onOpenSplitScreen,
                    onOpenTabSwitcher = onOpenTabSwitcher,
                    onReopenClosed = onReopenClosed,
                    onOpenSheet = onOpenSheet
                )
                tab.isHibernated -> Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .clickable { onWakeTab(tab.id) }
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Filled.Snooze,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(Modifier.size(10.dp))
                        Text("Tab Sedang Tertidur", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Ketuk untuk membangunkan secara instan",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                else -> key(tab.id) {
                    AndroidView(
                        factory = {
                            webViewPool.getOrCreate(
                                tab = tab,
                                smoothScroll = settings.smoothScrolling,
                                caretBrowsing = settings.caretBrowsing,
                                spatialNav = settings.spatialNavigation
                            )
                        },
                        update = { wv ->
                            wv.layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}
