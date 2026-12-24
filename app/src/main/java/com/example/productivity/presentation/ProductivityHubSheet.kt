package com.example.productivity.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Workspaces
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BookmarkItem
import com.example.data.TabItem
import com.example.productivity.domain.ProductivityState

@Composable
fun ProductivityHubSheetContent(
    initialTab: Int = 0,
    prodState: ProductivityState,
    tabs: List<TabItem>,
    bookmarks: List<BookmarkItem>,
    activeTab: TabItem?,
    viewModel: ProductivityViewModel,
    onOpenUrl: (String) -> Unit,
    onOpenUrlsBatch: (List<String>) -> Unit,
    onCopyText: (String) -> Unit,
    onExportEncryptedBackup: (String) -> Unit,
    onImportEncryptedBackup: (String) -> Unit,
    onImportBrowserBookmarks: () -> Unit,
    onOpenQrPairing: () -> Unit,
    onClipActivePageToNote: () -> Unit,
    onToggleVoiceMemoWithPermission: () -> Unit,
    onInjectAnnotations: () -> Unit,
    onScanPageEvents: () -> Unit,
    onAutofillActivePage: () -> Unit,
    onRestoreFormDraft: () -> Unit,
    onExtractTableMarkdown: () -> Unit,
    onExtractRegexLinks: (String) -> Unit,
    onSnoozeCurrentTab: (Int) -> Unit,
    onRunCommandMacro: (String) -> Unit,
    onPickPdfsToMerge: () -> Unit,
    onPickPdfToSplit: (Int, Int) -> Unit,
    onPickPdfToCompress: () -> Unit,
    onPickImagesToPdf: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    val tabTitles = listOf("Sync & Tim", "Catatan & Tugas", "Fokus, 2FA & PDF")

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Icon(Icons.Filled.Workspaces, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Pusat Produktivitas & Kolaborasi",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "Cloud Sync • P2P LAN • Catatan • Kanban • Pomodoro • 2FA • PDF Studio",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Filled.Close, contentDescription = "Tutup pusat produktivitas")
            }
        }

        PrimaryTabRow(selectedTabIndex = selectedTab) {
            tabTitles.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        when (selectedTab) {
            0 -> ProductivitySyncTeamPanel(
                prodState = prodState,
                tabs = tabs,
                bookmarks = bookmarks,
                activeTab = activeTab,
                viewModel = viewModel,
                onOpenUrl = onOpenUrl,
                onCopyText = onCopyText,
                onExportEncryptedBackup = onExportEncryptedBackup,
                onImportEncryptedBackup = onImportEncryptedBackup,
                onImportBrowserBookmarks = onImportBrowserBookmarks,
                onOpenQrPairing = onOpenQrPairing
            )
            1 -> ProductivityNotesTasksPanel(
                prodState = prodState,
                activeTab = activeTab,
                viewModel = viewModel,
                onClipActivePageToNote = onClipActivePageToNote,
                onToggleVoiceMemoWithPermission = onToggleVoiceMemoWithPermission,
                onInjectAnnotations = onInjectAnnotations,
                onCopyText = onCopyText
            )
            else -> ProductivityToolsPdfPanel(
                prodState = prodState,
                activeTab = activeTab,
                viewModel = viewModel,
                onOpenUrl = onOpenUrl,
                onOpenUrlsBatch = onOpenUrlsBatch,
                onCopyText = onCopyText,
                onScanPageEvents = onScanPageEvents,
                onAutofillActivePage = onAutofillActivePage,
                onRestoreFormDraft = onRestoreFormDraft,
                onExtractTableMarkdown = onExtractTableMarkdown,
                onExtractRegexLinks = onExtractRegexLinks,
                onSnoozeCurrentTab = onSnoozeCurrentTab,
                onRunCommandMacro = onRunCommandMacro,
                onPickPdfsToMerge = onPickPdfsToMerge,
                onPickPdfToSplit = onPickPdfToSplit,
                onPickPdfToCompress = onPickPdfToCompress,
                onPickImagesToPdf = onPickImagesToPdf
            )
        }
    }
}
