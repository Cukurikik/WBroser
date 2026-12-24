package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SendToMobile
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.ViewQuilt
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.Window
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AutoRefreshInterval
import com.example.data.BrowserSettings
import com.example.data.TabBarMode
import com.example.data.TabItem
import com.example.data.TileLayout

@Composable
fun BrowserMenuSheetContent(
    activeTab: TabItem?,
    isBookmarked: Boolean,
    tileLayout: TileLayout,
    settings: BrowserSettings,
    activeDownloadsCount: Int = 0,
    activeExtensionsCount: Int = 0,
    zeroAiMode: Boolean = false,
    onBookmark: () -> Unit,
    onOpenQuickBookmark: () -> Unit,
    onOpenMediaHub: () -> Unit = {},
    onOpenDevTools: () -> Unit = {},
    onReaderMode: () -> Unit,
    onFindInPage: () -> Unit,
    onFullScreen: () -> Unit,
    onEnterPip: () -> Unit,
    onToggleAlwaysOnTop: () -> Unit,
    onHardReload: () -> Unit,
    onRewind: () -> Unit,
    onFastForward: () -> Unit,
    onSetAutoRefresh: (Int) -> Unit,
    onAdjustPageZoom: (Int) -> Unit,
    onAdjustTextZoom: (Int) -> Unit,
    onMuteTab: () -> Unit,
    onMuteSite: () -> Unit,
    onSetTileLayout: (TileLayout) -> Unit,
    onSetTabBarMode: (TabBarMode) -> Unit,
    onOpenQr: () -> Unit,
    onShareCleanUrl: () -> Unit,
    onCopyAllUrls: () -> Unit,
    onSendToSelf: () -> Unit,
    onOpenMultipleUrls: () -> Unit,
    onOpenSaveExport: () -> Unit,
    onOpenPrintPreview: () -> Unit,
    onOpenBookmarksHistory: () -> Unit,
    onOpenReadingList: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenExtensions: () -> Unit,
    onOpenAiSidebar: () -> Unit,
    onOpenPlugins: () -> Unit,
    onOpenWorkspaces: () -> Unit,
    onOpenWindows: () -> Unit,
    onOpenSessions: () -> Unit,
    onOpenSearchEngines: () -> Unit,
    onOpenCommandPalette: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenMiniBrowser: () -> Unit,
    onOpenPrivacyShield: () -> Unit,
    onOpenPrivacyVault: () -> Unit,
    onOpenPerformance: () -> Unit,
    onOpenCustomization: () -> Unit,
    onOpenWebPanels: () -> Unit,
    onOpenProductivity: () -> Unit = {},
    onOpenExperimental: () -> Unit = {},
    onOpenNetworkHub: () -> Unit = {},
    onOpenFileSystem: () -> Unit = {},
    onOpenRenderHub: () -> Unit = {},
    onOpenWebStandards: () -> Unit = {},
    onOpenPowerTabHub: () -> Unit = {},
    onOpenDataPrivacyHub: () -> Unit = {},
    onOpenSecurityHardening: () -> Unit = {},
    onOpenDocStudio: () -> Unit = {}
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // Quick Top Icon Row
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            MenuQuickBtn(
                if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                "Bookmark",
                onBookmark,
                active = isBookmarked
            )
            MenuQuickBtn(Icons.AutoMirrored.Filled.MenuBook, "Baca", onReaderMode, active = activeTab?.readerDetected == true)
            MenuQuickBtn(Icons.Filled.FindInPage, "Cari", onFindInPage)
            MenuQuickBtn(Icons.Filled.QrCode2, "QR", onOpenQr)
            MenuQuickBtn(Icons.Filled.Share, "Salin", onShareCleanUrl)
        }

        HorizontalDivider()

        // Privacy Shield, Vault & Performance Module Hubs
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onOpenPrivacyShield)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
                    Spacer(Modifier.width(4.dp))
                    Text("Shield", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onOpenPrivacyVault)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    Spacer(Modifier.width(4.dp))
                    Text("Vault", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onOpenPerformance)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Filled.Speed, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onTertiaryContainer)
                    Spacer(Modifier.width(4.dp))
                    Text("Performa", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        // Batch 4 Theme & Web Panels quick buttons
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onOpenCustomization)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Filled.Palette, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(6.dp))
                    Text("Tema & UI", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onOpenWebPanels)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Filled.ViewQuilt, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.width(6.dp))
                    Text("Web Panels", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        // Batch 5 & 6 Hub Row: Unduhan, Ekstensi, Asisten AI, Plugin
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onOpenDownloads)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        if (activeDownloadsCount > 0) "Unduh ($activeDownloadsCount)" else "Unduhan",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onOpenExtensions)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Filled.Extension, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        if (activeExtensionsCount > 0) "Ekstensi ($activeExtensionsCount)" else "Ekstensi",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (!zeroAiMode) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onOpenAiSidebar)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        Spacer(Modifier.width(4.dp))
                        Text("AI Studio", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        HorizontalDivider()

        // Split Screen Tiling selector
        Text("Split Screen / Tiling", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            TileLayout.entries.forEach { layout ->
                val selected = tileLayout == layout
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .border(
                            if (selected) 1.dp else 0.dp,
                            if (selected) MaterialTheme.colorScheme.secondary else Color.Transparent,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { onSetTileLayout(layout) }
                ) {
                    Text(
                        layout.label,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Tab Bar Mode selector
        Text("Mode Bilah Tab", style = MaterialTheme.typography.labelLarge)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            TabBarMode.entries.forEach { mode ->
                val selected = settings.tabBarMode == mode
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { onSetTabBarMode(mode) }
                ) {
                    Text(
                        mode.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }
        }

        // Zoom steppers (Per-Site & Text-Only)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            ZoomStepperCard(
                label = "Zoom Situs",
                percent = activeTab?.pageZoomPercent ?: 100,
                onMinus = { onAdjustPageZoom(-10) },
                onPlus = { onAdjustPageZoom(10) },
                modifier = Modifier.weight(1f)
            )
            ZoomStepperCard(
                label = "Zoom Teks",
                percent = activeTab?.textZoomPercent ?: 100,
                onMinus = { onAdjustTextZoom(-10) },
                onPlus = { onAdjustTextZoom(10) },
                modifier = Modifier.weight(1f)
            )
        }

        // Auto-refresh interval chips
        Text("Segarkan Otomatis", style = MaterialTheme.typography.labelLarge)
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            AutoRefreshInterval.entries.forEach { iv ->
                val active = (activeTab?.autoRefreshSeconds ?: 0) == iv.seconds
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { onSetAutoRefresh(iv.seconds) }
                ) {
                    Text(
                        iv.label,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }
        }

        HorizontalDivider()

        // Action list rows
        MenuRowItem(Icons.Filled.Refresh, "Muat Ulang Keras (Bypass Cache)", onHardReload)
        MenuRowItem(Icons.Filled.FastRewind, "Lompat ke Halaman Pertama", onRewind)
        MenuRowItem(Icons.Filled.FastForward, "Lompat ke Halaman Terakhir", onFastForward)
        MenuRowItem(
            if (activeTab?.isMuted == true) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
            if (activeTab?.isMuted == true) "Aktifkan Suara Tab" else "Bisukan Tab Ini",
            onMuteTab
        )
        MenuRowItem(Icons.Filled.VolumeOff, "Bisukan Seluruh Situs Ini", onMuteSite)
        MenuRowItem(Icons.Filled.Fullscreen, "Mode Layar Penuh (F11)", onFullScreen)
        MenuRowItem(Icons.Filled.PictureInPictureAlt, "Picture-in-Picture (PiP)", onEnterPip)
        MenuRowItem(Icons.Filled.PushPin, if (settings.alwaysOnTop) "Matikan Tetap Aktif (Always on Top)" else "Tetap di Atas / Layar Menyala", onToggleAlwaysOnTop)
        MenuRowItem(Icons.Filled.ViewQuilt, "Buka di Jendela Mini Melayang", onOpenMiniBrowser)
        MenuRowItem(Icons.Filled.Download, "Simpan Halaman (HTML / MHTML / PDF)", onOpenSaveExport)
        MenuRowItem(Icons.Filled.Print, "Pratinjau Cetak & Tata Letak", onOpenPrintPreview)
        MenuRowItem(Icons.Filled.SendToMobile, "Kirim Tab ke Perangkat / Antrean", onSendToSelf)
        MenuRowItem(Icons.Filled.ContentCopy, "Salin Semua URL Tab Terbuka", onCopyAllUrls)
        MenuRowItem(Icons.Filled.Link, "Buka Banyak URL Sekaligus", onOpenMultipleUrls)
        MenuRowItem(Icons.Filled.Layers, "Kelola Ruang Kerja (Workspaces)", onOpenWorkspaces)
        MenuRowItem(Icons.Filled.Window, "Jendela Browser & Pemulihan", onOpenWindows)
        MenuRowItem(Icons.Filled.Save, "Sesi Tersimpan & Auto-Backup", onOpenSessions)
        MenuRowItem(Icons.Filled.Search, "Mesin Pencari & Kata Kunci", onOpenSearchEngines)
        MenuRowItem(Icons.Filled.Bookmark, "Editor Bookmark Cepat (Ctrl+D)", onOpenQuickBookmark)
        MenuRowItem(Icons.AutoMirrored.Filled.MenuBook, "Daftar Baca Offline, Koleksi & RSS", onOpenReadingList)
        MenuRowItem(Icons.Filled.VolumeUp, "Studio Media, EQ, PiP & Gaming", onOpenMediaHub)
        MenuRowItem(Icons.Filled.Terminal, "Alat Pengembang (DevTools) & Flags", onOpenDevTools)
        MenuRowItem(Icons.Filled.Layers, "Produktivitas, Sync, Catatan & PDF", onOpenProductivity)
        MenuRowItem(Icons.Filled.AutoAwesome, "Aksesibilitas, Bahasa & Lab", onOpenExperimental)
        MenuRowItem(Icons.Filled.Router, "Protokol Jaringan, Proxy & DNS", onOpenNetworkHub)
        MenuRowItem(Icons.Filled.FolderCopy, "File Lokal, Arsip & Sistem OS", onOpenFileSystem)
        MenuRowItem(Icons.Filled.FontDownload, "Tipografi, Tata Letak & Grafis 2D/3D", onOpenRenderHub)
        MenuRowItem(Icons.Filled.Code, "Standar Web, Mesin JS & API Modern", onOpenWebStandards)
        MenuRowItem(Icons.Filled.Tab, "Manajemen Tab, Sesi & Jendela Lanjutan", onOpenPowerTabHub)
        MenuRowItem(Icons.Filled.Shield, "Privasi Data Granular, Cookie & Storage", onOpenDataPrivacyHub)
        MenuRowItem(Icons.Filled.Security, "Keamanan Aplikasi, Exploit & Sandbox", onOpenSecurityHardening)
        MenuRowItem(Icons.Filled.PictureAsPdf, "Studio Dokumen, PDF, Cetak & Utilitas Teks", onOpenDocStudio)
        MenuRowItem(Icons.Filled.Widgets, "Plugin Bawaan (PDF, EPUB, JSON, Cuaca, QR, Web3)", onOpenPlugins)
        MenuRowItem(Icons.Filled.History, "Pustaka Bookmark, Riwayat & Unduhan", onOpenBookmarksHistory)
        MenuRowItem(Icons.Filled.Terminal, "Palet Perintah Cepat (Ctrl+K)", onOpenCommandPalette)
        MenuRowItem(Icons.Filled.Settings, "Pengaturan Browser", onOpenSettings)

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun MenuQuickBtn(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    active: Boolean = false
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .background(
                    if (active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    RoundedCornerShape(14.dp)
                )
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (active) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun ZoomStepperCard(
    label: String,
    percent: Int,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onMinus) {
                    Icon(Icons.Filled.Remove, contentDescription = "Perkecil $label", modifier = Modifier.size(16.dp))
                }
                Text(
                    "$percent%",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onPlus) {
                    Icon(Icons.Filled.Add, contentDescription = "Perbesar $label", modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun MenuRowItem(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(14.dp))
        Text(title, style = MaterialTheme.typography.bodyMedium)
    }
}
