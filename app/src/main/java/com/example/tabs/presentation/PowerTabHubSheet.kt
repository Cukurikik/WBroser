package com.example.tabs.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BrowserWindow
import com.example.data.RecentlyClosedTab
import com.example.data.SavedSession
import com.example.data.TabGroup
import com.example.data.TabItem
import com.example.data.TileLayout
import com.example.data.Workspace
import com.example.tabs.domain.PowerTabUiState
import com.example.tabs.domain.TabSortCriterion

@Composable
fun PowerTabHubSheetContent(
    initialTab: Int = 0,
    powerState: PowerTabUiState,
    allTabs: List<TabItem>,
    windowTabs: List<TabItem>,
    activeTab: TabItem?,
    groups: List<TabGroup>,
    workspaces: List<Workspace>,
    windows: List<BrowserWindow>,
    activeWindowId: String,
    activeWorkspaceId: String,
    savedSessions: List<SavedSession>,
    recentlyClosed: List<RecentlyClosedTab>,
    bookmarkFolders: List<String>,
    tileLayout: TileLayout,
    viewModel: PowerTabViewModel,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onHibernateTab: (String) -> Unit,
    onHibernateAllInactive: () -> Unit,
    onUnloadTabGroup: (String) -> Unit,
    onAutoGroupByDomain: () -> Unit,
    onSortTabs: (TabSortCriterion) -> Unit,
    onSetTabRefreshInterval: (String, Int) -> Unit,
    onStopAllAutoRefresh: () -> Unit,
    onToggleMuteTab: (String) -> Unit,
    onMoveTabToWindow: (String, String) -> Unit,
    onMoveTabToWorkspace: (String, String) -> Unit,
    onRenameGroup: (String, String) -> Unit,
    onSaveGroupAsBookmarkFolder: (String) -> Unit,
    onOpenBookmarkFolderAsGroup: (String) -> Unit,
    onMoveGroupToNewWindow: (String) -> Unit,
    onCloseGroupWithUndo: (String) -> Unit,
    onUndoCloseGroup: () -> Unit,
    onUndoLastTabMove: () -> Unit,
    onHibernateWorkspace: (String) -> Unit,
    onSwitchWorkspace: (String) -> Unit,
    onSetTileLayout: (TileLayout) -> Unit,
    onSwapSplitPanes: () -> Unit,
    onDetachSplitPane: (String) -> Unit,
    onTileActiveStack: () -> Unit,
    onMergeAllWindows: () -> Unit,
    onRestoreTabsJson: (String, Boolean) -> Unit,
    onLaunchTemplateUrls: (List<String>, String) -> Unit,
    onImportUrlTextList: (String) -> Unit,
    onExportSessionText: (String, String) -> Unit,
    onReopenClosedTab: (RecentlyClosedTab) -> Unit,
    onClearRecentlyClosed: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    val titles = listOf("Matriks & Grup", "Split, Jendela & Sesi", "Aturan & Pintasan")

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Icon(Icons.Filled.Tab, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Manajemen Tab, Sesi & Jendela Lanjutan",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "Matriks Domain • Split Grid • Snapshot & Diff • Aturan Power-User",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onDismiss, modifier = Modifier.testTag("powertab_close_btn")) {
                Icon(Icons.Filled.Close, contentDescription = "Tutup manajemen tab lanjutan")
            }
        }

        PrimaryTabRow(selectedTabIndex = selectedTab) {
            titles.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("powertab_tab_$idx")
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        when (selectedTab) {
            0 -> PowerTabMatrixPanel(
                powerState = powerState,
                allTabs = allTabs,
                windowTabs = windowTabs,
                activeTabId = activeTab?.id.orEmpty(),
                groups = groups,
                workspaces = workspaces,
                windows = windows,
                bookmarkFolders = bookmarkFolders,
                viewModel = viewModel,
                onSelectTab = onSelectTab,
                onCloseTab = onCloseTab,
                onHibernateTab = onHibernateTab,
                onHibernateAllInactive = onHibernateAllInactive,
                onUnloadTabGroup = onUnloadTabGroup,
                onAutoGroupByDomain = onAutoGroupByDomain,
                onSortTabs = onSortTabs,
                onSetTabRefreshInterval = onSetTabRefreshInterval,
                onStopAllAutoRefresh = onStopAllAutoRefresh,
                onToggleMuteTab = onToggleMuteTab,
                onMoveTabToWindow = onMoveTabToWindow,
                onMoveTabToWorkspace = onMoveTabToWorkspace,
                onRenameGroup = onRenameGroup,
                onSaveGroupAsBookmarkFolder = onSaveGroupAsBookmarkFolder,
                onOpenBookmarkFolderAsGroup = onOpenBookmarkFolderAsGroup,
                onMoveGroupToNewWindow = onMoveGroupToNewWindow,
                onCloseGroupWithUndo = onCloseGroupWithUndo,
                onUndoCloseGroup = onUndoCloseGroup,
                onUndoLastTabMove = onUndoLastTabMove,
                onHibernateWorkspace = onHibernateWorkspace,
                onSwitchWorkspace = onSwitchWorkspace
            )
            1 -> SessionWindowSplitPanel(
                powerState = powerState,
                allTabs = allTabs,
                windowTabs = windowTabs,
                windows = windows,
                activeWindowId = activeWindowId,
                workspaces = workspaces,
                activeWorkspaceId = activeWorkspaceId,
                groups = groups,
                savedSessions = savedSessions,
                tileLayout = tileLayout,
                activeTab = activeTab,
                viewModel = viewModel,
                onSetTileLayout = onSetTileLayout,
                onSwapSplitPanes = onSwapSplitPanes,
                onDetachSplitPane = onDetachSplitPane,
                onTileActiveStack = onTileActiveStack,
                onMergeAllWindows = onMergeAllWindows,
                onMoveActiveTabToWindow = { targetWinId ->
                    activeTab?.let { onMoveTabToWindow(it.id, targetWinId) }
                },
                onRestoreTabsJson = onRestoreTabsJson,
                onLaunchTemplateUrls = onLaunchTemplateUrls,
                onImportUrlTextList = onImportUrlTextList,
                onExportSessionText = onExportSessionText
            )
            else -> PowerTabBehaviorPanel(
                powerState = powerState,
                recentlyClosed = recentlyClosed,
                viewModel = viewModel,
                onReopenClosedTab = onReopenClosedTab,
                onClearRecentlyClosed = onClearRecentlyClosed
            )
        }
    }
}
