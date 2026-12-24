package com.example.filesys.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderCopy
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
import com.example.data.TabItem
import com.example.filesys.domain.FileSystemUiState

@Composable
fun FileSystemHubSheetContent(
    initialTab: Int = 0,
    fsState: FileSystemUiState,
    activeTab: TabItem?,
    viewModel: FileSystemViewModel,
    onPickSafDirectory: () -> Unit,
    onPickArchiveToInspect: () -> Unit,
    onPickArchiveToExtract: (password: String) -> Unit,
    onPickFileForHash: () -> Unit,
    onPickPhotoForExif: (stripCopy: Boolean) -> Unit,
    onOpenInBrowserTab: (String) -> Unit,
    onOpenWithExternalApp: (String) -> Unit,
    onPinWebsiteShortcut: (title: String, url: String) -> Unit,
    onExportUrlShortcutFile: (title: String, url: String) -> Unit,
    onSendTestOsNotification: () -> Unit,
    onAutoSaveClipboardImage: () -> Unit,
    onUploadRecentScreenshot: () -> Unit,
    onExportSystemLog: (String) -> Unit,
    onCopyText: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    val titles = listOf("Penjelajah Lokal", "Arsip, Hash & EXIF", "Sistem & OS")

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Icon(Icons.Filled.FolderCopy, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Manajemen File Lokal, Arsip & Sistem OS",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "Explorer Dua Panel • ZIP/TAR/ISO • Hash & EXIF • Pintasan & Diagnostik OS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onDismiss, modifier = Modifier.testTag("filesys_close_btn")) {
                Icon(Icons.Filled.Close, contentDescription = "Tutup manajemen file lokal")
            }
        }

        PrimaryTabRow(selectedTabIndex = selectedTab) {
            titles.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("filesys_tab_$idx")
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        when (selectedTab) {
            0 -> LocalExplorerPanel(
                state = fsState,
                viewModel = viewModel,
                onPickSafDirectory = onPickSafDirectory,
                onOpenInBrowserTab = onOpenInBrowserTab,
                onOpenWithExternalApp = onOpenWithExternalApp
            )
            1 -> ArchiveCryptoPanel(
                state = fsState,
                viewModel = viewModel,
                onPickArchiveToInspect = onPickArchiveToInspect,
                onPickArchiveToExtract = onPickArchiveToExtract,
                onPickFileForHash = onPickFileForHash,
                onPickPhotoForExif = onPickPhotoForExif,
                onCopyText = onCopyText
            )
            else -> SystemIntegrationPanel(
                state = fsState,
                currentSiteTitle = activeTab?.displayTitle ?: "WBroser",
                currentSiteUrl = activeTab?.url ?: "https://wbroser.app",
                viewModel = viewModel,
                onPinWebsiteShortcut = onPinWebsiteShortcut,
                onExportUrlShortcutFile = onExportUrlShortcutFile,
                onSendTestOsNotification = onSendTestOsNotification,
                onAutoSaveClipboardImage = onAutoSaveClipboardImage,
                onUploadRecentScreenshot = onUploadRecentScreenshot,
                onExportSystemLog = onExportSystemLog
            )
        }
    }
}
