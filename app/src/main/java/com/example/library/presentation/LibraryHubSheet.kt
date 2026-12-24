package com.example.library.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.HistoryEntry
import com.example.library.domain.BookmarkSortMode
import com.example.library.domain.DownloadSettings
import com.example.library.domain.DownloadTask
import com.example.library.domain.HistoryTimeRange
import com.example.library.domain.HistoryViewMode
import com.example.library.domain.ReadingFilter
import com.example.library.domain.ReadingListItem

@Composable
fun LibraryHubSheetContent(
    state: LibraryUiState,
    history: List<HistoryEntry>,
    currentHost: String,
    initialTab: Int = 0,
    onSelectFolder: (String) -> Unit,
    onCreateFolder: (String, String?) -> Unit,
    onSetSortMode: (BookmarkSortMode) -> Unit,
    onToggleGrid: () -> Unit,
    onToggleTrash: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onOpenAllInFolder: (List<String>) -> Unit,
    onBookmarkAllOpenTabs: () -> Unit,
    onAddCurrentToEditor: () -> Unit,
    onAddSeparator: (String) -> Unit,
    onMoveToTrash: (String) -> Unit,
    onRestoreFromTrash: (String) -> Unit,
    onScanDuplicates: () -> Unit,
    onDeduplicateAll: () -> Unit,
    onCheckDeadLinks: () -> Unit,
    onArchiveDeadLinks: () -> Unit,
    onExportBookmarksHtml: () -> Unit,
    onImportBookmarksRaw: (String) -> Unit,
    onSaveCurrentToReadingList: () -> Unit,
    onSetReadingFilter: (ReadingFilter) -> Unit,
    onToggleReadingDone: (String) -> Unit,
    onAddHighlight: (String, String) -> Unit,
    onSpeakItem: (ReadingListItem) -> Unit,
    onDeleteReadingItem: (String) -> Unit,
    onAddCurrentToCollection: (String, String, String) -> Unit,
    onDeleteCollectionItem: (String) -> Unit,
    onRefreshRss: () -> Unit,
    onAddRssFeed: (String, String) -> Unit,
    onExportOpml: () -> Unit,
    onImportOpml: (String) -> Unit,
    onSetHistoryViewMode: (HistoryViewMode) -> Unit,
    onDeleteHistoryRange: (HistoryTimeRange) -> Unit,
    onDeleteHistoryDomain: (String) -> Unit,
    onToggleHistoryExcludeDomain: (String) -> Unit,
    onExportHistoryCsv: () -> Unit,
    onEnqueueDownload: (String, String, Int?) -> Unit,
    onPauseDownload: (String) -> Unit,
    onResumeDownload: (String) -> Unit,
    onRefreshDownloadLink: (String, String) -> Unit,
    onDeleteDownload: (String, Boolean) -> Unit,
    onToggleSelectDownload: (String) -> Unit,
    onPauseSelectedDownloads: () -> Unit,
    onCleanCompletedDownloads: () -> Unit,
    onPreviewArchive: (DownloadTask) -> Unit,
    onCopyText: (String) -> Unit,
    onScanPageBatchMedia: () -> Unit,
    onUpdateDownloadSettings: ((DownloadSettings) -> DownloadSettings) -> Unit
) {
    var tabIdx by remember(initialTab) { mutableIntStateOf(initialTab) }
    val tabs = listOf("Bookmark", "Baca & RSS", "Riwayat", "Unduhan")

    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp)) {
        TabRow(selectedTabIndex = tabIdx) {
            tabs.forEachIndexed { idx, title ->
                val label = if (idx == 3 && state.activeDownloadsCount > 0) "$title (${state.activeDownloadsCount})" else title
                Tab(selected = tabIdx == idx, onClick = { tabIdx = idx }, text = { Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1) })
            }
        }
        Spacer(Modifier.height(10.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 460.dp)
                .verticalScroll(rememberScrollState())
        ) {
            when (tabIdx) {
                0 -> LibraryBookmarksTab(
                    state = state,
                    onSelectFolder = onSelectFolder,
                    onCreateFolder = onCreateFolder,
                    onSetSortMode = onSetSortMode,
                    onToggleGrid = onToggleGrid,
                    onToggleTrash = onToggleTrash,
                    onOpenUrl = onOpenUrl,
                    onOpenAllInFolder = onOpenAllInFolder,
                    onBookmarkAllOpenTabs = onBookmarkAllOpenTabs,
                    onAddCurrentToEditor = onAddCurrentToEditor,
                    onAddSeparator = onAddSeparator,
                    onMoveToTrash = onMoveToTrash,
                    onRestoreFromTrash = onRestoreFromTrash,
                    onScanDuplicates = onScanDuplicates,
                    onDeduplicateAll = onDeduplicateAll,
                    onCheckDeadLinks = onCheckDeadLinks,
                    onArchiveDeadLinks = onArchiveDeadLinks,
                    onExportHtml = onExportBookmarksHtml,
                    onImportRaw = onImportBookmarksRaw
                )
                1 -> LibraryReadingRssTab(
                    state = state,
                    onSaveCurrentToReadingList = onSaveCurrentToReadingList,
                    onSetReadingFilter = onSetReadingFilter,
                    onToggleReadingDone = onToggleReadingDone,
                    onAddHighlight = onAddHighlight,
                    onSpeakItem = onSpeakItem,
                    onDeleteReadingItem = onDeleteReadingItem,
                    onAddCurrentToCollection = onAddCurrentToCollection,
                    onDeleteCollectionItem = onDeleteCollectionItem,
                    onRefreshRss = onRefreshRss,
                    onAddRssFeed = onAddRssFeed,
                    onExportOpml = onExportOpml,
                    onImportOpml = onImportOpml,
                    onOpenUrl = onOpenUrl
                )
                2 -> LibraryHistoryTab(
                    state = state,
                    history = history,
                    currentHost = currentHost,
                    onSetViewMode = onSetHistoryViewMode,
                    onDeleteRange = onDeleteHistoryRange,
                    onDeleteDomain = onDeleteHistoryDomain,
                    onToggleExcludeDomain = onToggleHistoryExcludeDomain,
                    onExportCsv = onExportHistoryCsv,
                    onOpenUrl = onOpenUrl
                )
                3 -> LibraryDownloadsTab(
                    state = state,
                    onEnqueueDownload = onEnqueueDownload,
                    onPause = onPauseDownload,
                    onResume = onResumeDownload,
                    onRefreshUrl = onRefreshDownloadLink,
                    onDeleteTask = onDeleteDownload,
                    onToggleSelect = onToggleSelectDownload,
                    onPauseSelected = onPauseSelectedDownloads,
                    onCleanCompleted = onCleanCompletedDownloads,
                    onPreviewArchive = onPreviewArchive,
                    onCopyUrl = onCopyText,
                    onScanPageBatchMedia = onScanPageBatchMedia,
                    onUpdateSettings = onUpdateDownloadSettings
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
