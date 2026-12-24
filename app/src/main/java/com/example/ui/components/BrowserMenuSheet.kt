package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DataSaverOn
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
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
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewQuilt
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AutoRefreshInterval
import com.example.data.BrowserSettings
import com.example.data.TabBarMode
import com.example.data.TabItem
import com.example.data.TileLayout
import com.example.ui.theme.MonoFontFamily

private data class ControlTileSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)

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
    onOpenDocStudio: () -> Unit = {},
    onOpenOmniboxPro: () -> Unit = {},
    onOpenEnterprise: () -> Unit = {},
    onOpenDownloadPro: () -> Unit = {},
    onOpenVaultPro: () -> Unit = {},
    onOpenA11yPro: () -> Unit = {},
    onOpenMobilePro: () -> Unit = {},
    onOpenCommPro: () -> Unit = {},
    onOpenKernelPro: () -> Unit = {},
    onOpenMediaPro: () -> Unit = {},
    onOpenGpuPro: () -> Unit = {},
    onOpenScriptPro: () -> Unit = {},
    onDismiss: () -> Unit = {},
    onOpenFeatureHub: () -> Unit = {},
    onNewIncognitoTab: () -> Unit = {},
    onToggleForceDark: () -> Unit = {},
    onToggleSplitScreen: () -> Unit = {},
    onOpenTranslate: () -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }
    var showDisplayControls by remember { mutableStateOf(false) }
    var showFullCatalog by remember { mutableStateOf(false) }

    val allTiles = remember(
        activeTab?.isMuted,
        settings.alwaysOnTop,
        isBookmarked
    ) {
        listOf(
            // HALAMAN & TAMPILAN
            ControlTileSpec("hard_reload", "Muat Ulang Keras", "Bypass cache", "HALAMAN", Icons.Filled.Refresh, onHardReload),
            ControlTileSpec("rewind", "Halaman Awal", "Lompat ke atas", "HALAMAN", Icons.Filled.FastRewind, onRewind),
            ControlTileSpec("fast_fwd", "Halaman Akhir", "Lompat ke bawah", "HALAMAN", Icons.Filled.FastForward, onFastForward),
            ControlTileSpec(
                "mute_tab",
                if (activeTab?.isMuted == true) "Suarakan Tab" else "Bisukan Tab",
                "Audio tab aktif",
                "HALAMAN",
                if (activeTab?.isMuted == true) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                onMuteTab
            ),
            ControlTileSpec("mute_site", "Bisukan Situs", "Seluruh domain", "HALAMAN", Icons.Filled.VolumeOff, onMuteSite),
            ControlTileSpec("fullscreen", "Layar Penuh", "Mode imersif", "HALAMAN", Icons.Filled.Fullscreen, onFullScreen),
            ControlTileSpec("pip", "Picture-in-Picture", "Video melayang", "HALAMAN", Icons.Filled.PictureInPictureAlt, onEnterPip),
            ControlTileSpec(
                "always_on_top",
                if (settings.alwaysOnTop) "Lepas Aktif" else "Tetap di Atas",
                "Layar menyala",
                "HALAMAN",
                Icons.Filled.PushPin,
                onToggleAlwaysOnTop
            ),
            ControlTileSpec("mini_browser", "Jendela Mini", "Popup melayang", "HALAMAN", Icons.Filled.ViewQuilt, onOpenMiniBrowser),
            ControlTileSpec("save_export", "Simpan Halaman", "HTML · MHTML · PDF", "HALAMAN", Icons.Filled.Save, onOpenSaveExport),
            ControlTileSpec("print_preview", "Pratinjau Cetak", "Tata letak kertas", "HALAMAN", Icons.Filled.Print, onOpenPrintPreview),
            ControlTileSpec("send_self", "Kirim Tab", "Antrean perangkat", "HALAMAN", Icons.Filled.SendToMobile, onSendToSelf),
            ControlTileSpec("copy_all_urls", "Salin Semua URL", "Tab terbuka", "HALAMAN", Icons.Filled.ContentCopy, onCopyAllUrls),
            ControlTileSpec("open_multi_urls", "Buka Banyak URL", "Sekaligus", "HALAMAN", Icons.Filled.Link, onOpenMultipleUrls),
            ControlTileSpec("customization", "Tema & Tampilan", "Kustomisasi UI", "HALAMAN", Icons.Filled.Palette, onOpenCustomization),
            ControlTileSpec("web_panels", "Web Panels", "Sisi layar", "HALAMAN", Icons.Filled.ViewQuilt, onOpenWebPanels),

            // TAB & RUANG KERJA
            ControlTileSpec("workspaces", "Ruang Kerja", "Grup terisolasi", "TAB & SESI", Icons.Filled.Layers, onOpenWorkspaces),
            ControlTileSpec("windows", "Jendela Browser", "Multi-jendela", "TAB & SESI", Icons.Filled.Window, onOpenWindows),
            ControlTileSpec("sessions", "Sesi & Backup", "Simpan otomatis", "TAB & SESI", Icons.Filled.Save, onOpenSessions),
            ControlTileSpec("power_tabs", "Tab Lanjutan", "Pohon & stack", "TAB & SESI", Icons.Filled.Tab, onOpenPowerTabHub),
            ControlTileSpec("quick_bm", "Bookmark Cepat", "Editor instan", "TAB & SESI", Icons.Filled.Bookmark, onOpenQuickBookmark),
            ControlTileSpec("bm_history", "Pustaka", "Bookmark & riwayat", "TAB & SESI", Icons.Filled.History, onOpenBookmarksHistory),

            // PRIVASI & KEAMANAN
            ControlTileSpec("data_privacy", "Privasi Data", "Cookie & storage", "PRIVASI & KEAMANAN", Icons.Filled.Shield, onOpenDataPrivacyHub),
            ControlTileSpec("security_hardening", "Keamanan Inti", "Sandbox & exploit", "PRIVASI & KEAMANAN", Icons.Filled.Security, onOpenSecurityHardening),
            ControlTileSpec("vault_pro", "Brankas Sandi", "Passkey & kunci", "PRIVASI & KEAMANAN", Icons.Filled.Key, onOpenVaultPro),
            ControlTileSpec("enterprise", "Kebijakan MDM", "Kepatuhan IT", "PRIVASI & KEAMANAN", Icons.Filled.AdminPanelSettings, onOpenEnterprise),

            // MEDIA, DOKUMEN & BACA
            ControlTileSpec("reading_list", "Daftar Baca", "Offline & koleksi", "MEDIA & DOKUMEN", Icons.AutoMirrored.Filled.MenuBook, onOpenReadingList),
            ControlTileSpec("media_hub", "Studio Media", "EQ, PiP & gaming", "MEDIA & DOKUMEN", Icons.Filled.VolumeUp, onOpenMediaHub),
            ControlTileSpec("media_pro", "Audio DSP", "Codec & player", "MEDIA & DOKUMEN", Icons.Filled.GraphicEq, onOpenMediaPro),
            ControlTileSpec("doc_studio", "Studio Dokumen", "PDF & cetak", "MEDIA & DOKUMEN", Icons.Filled.PictureAsPdf, onOpenDocStudio),
            ControlTileSpec("render_hub", "Tipografi & Grafis", "Layout 2D & 3D", "MEDIA & DOKUMEN", Icons.Filled.FontDownload, onOpenRenderHub),

            // KOMUNIKASI & KERJA
            ControlTileSpec("comm_pro", "Email & Kalender", "IMAP, CalDAV, RSS", "KOMUNIKASI & KERJA", Icons.Filled.Email, onOpenCommPro),
            ControlTileSpec("productivity", "Produktivitas", "Catatan & fokus", "KOMUNIKASI & KERJA", Icons.Filled.Layers, onOpenProductivity),
            ControlTileSpec("search_engines", "Mesin Pencari", "Bang & kata kunci", "KOMUNIKASI & KERJA", Icons.Filled.Search, onOpenSearchEngines),
            ControlTileSpec("omnibox_pro", "Omnibox Lanjutan", "Perintah cepat", "KOMUNIKASI & KERJA", Icons.Filled.Search, onOpenOmniboxPro),
            ControlTileSpec("download_pro", "Unduhan Lanjutan", "Multi-segmen", "KOMUNIKASI & KERJA", Icons.Filled.Download, onOpenDownloadPro),
            ControlTileSpec("a11y_pro", "Aksesibilitas", "Ergonomi fisik", "KOMUNIKASI & KERJA", Icons.Filled.AccessibilityNew, onOpenA11yPro),
            ControlTileSpec("mobile_pro", "Utilitas Seluler", "Sentuh & hemat daya", "KOMUNIKASI & KERJA", Icons.Filled.Smartphone, onOpenMobilePro),
            ControlTileSpec("experimental", "Bahasa & Lab", "Fitur eksperimental", "KOMUNIKASI & KERJA", Icons.Filled.AutoAwesome, onOpenExperimental),

            // SISTEM & REKAYASA
            ControlTileSpec("devtools", "DevTools & Flags", "Inspeksi & konsol", "SISTEM & REKAYASA", Icons.Filled.Terminal, onOpenDevTools),
            ControlTileSpec("script_pro", "Skrip & Otomasi", "Userscript · CSS · Makro", "SISTEM & REKAYASA", Icons.Filled.Code, onOpenScriptPro),
            ControlTileSpec("gpu_pro", "Grafis & GPU", "WebGL · WebGPU · WGSL", "SISTEM & REKAYASA", Icons.Filled.Memory, onOpenGpuPro),
            ControlTileSpec("kernel_pro", "Kernel & Memori", "Diagnostik internal", "SISTEM & REKAYASA", Icons.Filled.Memory, onOpenKernelPro),
            ControlTileSpec("network_hub", "Jaringan & DNS", "Proxy & protokol", "SISTEM & REKAYASA", Icons.Filled.Router, onOpenNetworkHub),
            ControlTileSpec("file_system", "File Lokal & OS", "Arsip & penyimpanan", "SISTEM & REKAYASA", Icons.Filled.FolderCopy, onOpenFileSystem),
            ControlTileSpec("web_standards", "Standar Web", "JS Engine & API", "SISTEM & REKAYASA", Icons.Filled.Code, onOpenWebStandards),
            ControlTileSpec("plugins", "Plugin Bawaan", "PDF, EPUB, JSON, QR", "SISTEM & REKAYASA", Icons.Filled.Widgets, onOpenPlugins)
        )
    }

    val ql = searchQuery.trim().lowercase()
    val grouped = remember(allTiles, ql) {
        val filtered = if (ql.isEmpty()) allTiles
        else allTiles.filter {
            it.title.lowercase().contains(ql) ||
                it.subtitle.lowercase().contains(ql) ||
                it.category.lowercase().contains(ql)
        }
        filtered.groupBy { it.category }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 6.dp)
    ) {
        // Screen 03 Header: Alat & Fitur Browser + Close
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Alat & Fitur Browser",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${allTiles.size + 16} alat tersedia",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .border(0.7.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(999.dp))
                    .clickable(onClick = onOpenCommandPalette)
                    .testTag("menu_cmd_palette_pill")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                ) {
                    Icon(
                        Icons.Filled.Terminal,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("⌘K", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                }
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("menu_close_dock_button")
            ) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = "Tutup dock fitur",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Instant Search Filter Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Icon(
                Icons.Filled.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.width(9.dp))
            BasicTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = MonoFontFamily,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .weight(1f)
                    .testTag("control_center_search_input"),
                decorationBox = { inner ->
                    if (searchQuery.isEmpty()) {
                        Text(
                            "Cari alat atau lompat ke fitur...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    inner()
                }
            )
            if (searchQuery.isNotEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { searchQuery = "" }
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Bersihkan", modifier = Modifier.size(16.dp))
                }
            }
        }

        // Screen 03 4-Column Feature Dock Grid (hidden while typing search filter)
        if (ql.isEmpty()) {
            val dockItems = remember(
                activeTab?.readerDetected,
                isBookmarked,
                zeroAiMode
            ) {
                listOf(
                    FeatureTileItem("dock_ai", "Rangkum AI", Icons.Filled.AutoAwesome, Color(0xFF3B82F6), Color(0xFF4F46E5)) {
                        if (!zeroAiMode) onOpenAiSidebar() else onOpenCommandPalette()
                    },
                    FeatureTileItem("dock_adblock", "AdBlock Aktif", Icons.Filled.Block, Color(0xFFEF4444), Color(0xFFB91C1C)) {
                        onOpenPrivacyShield()
                    },
                    FeatureTileItem("dock_translate", "Terjemahkan", Icons.Filled.Translate, Color(0xFF0EA5E9), Color(0xFF0284C7)) {
                        onOpenTranslate()
                    },
                    FeatureTileItem("dock_reader", "Mode Pembaca", Icons.AutoMirrored.Filled.MenuBook, Color(0xFF38BDF8), Color(0xFF2563EB)) {
                        onReaderMode()
                    },
                    FeatureTileItem("dock_shot", "Tangkapan Layar", Icons.Filled.CameraAlt, Color(0xFF6366F1), Color(0xFF4338CA)) {
                        onOpenSaveExport()
                    },
                    FeatureTileItem("dock_desktop", "Mode Desktop", Icons.Filled.DesktopWindows, Color(0xFF0EA5E9), Color(0xFF0369A1)) {
                        onOpenWebStandards()
                    },
                    FeatureTileItem("dock_voice", "Suara ke Teks", Icons.Filled.Mic, Color(0xFF14B8A6), Color(0xFF0F766E)) {
                        onOpenCommandPalette()
                    },
                    FeatureTileItem("dock_split", "Multi-Tab Split", Icons.Filled.ViewQuilt, Color(0xFF3B82F6), Color(0xFF1D4ED8)) {
                        onToggleSplitScreen()
                    },
                    FeatureTileItem("dock_dl", "Unduh Media", Icons.Filled.Download, Color(0xFF0284C7), Color(0xFF1E40AF)) {
                        onOpenDownloadPro()
                    },
                    FeatureTileItem("dock_vpn", "VPN Internal", Icons.Filled.Shield, Color(0xFF06B6D4), Color(0xFF0E7490)) {
                        onOpenNetworkHub()
                    },
                    FeatureTileItem("dock_incog", "Mode Samaran", Icons.Filled.VisibilityOff, Color(0xFF8B5CF6), Color(0xFF6D28D9)) {
                        onNewIncognitoTab()
                    },
                    FeatureTileItem("dock_find", "Cari di Halaman", Icons.Filled.FindInPage, Color(0xFF64748B), Color(0xFF334155)) {
                        onFindInPage()
                    },
                    FeatureTileItem("dock_dark", "Mode Malam", Icons.Filled.DarkMode, Color(0xFF475569), Color(0xFF1E293B)) {
                        onToggleForceDark()
                    },
                    FeatureTileItem("dock_datasaver", "Hemat Data", Icons.Filled.DataSaverOn, Color(0xFF10B981), Color(0xFF047857)) {
                        onOpenPerformance()
                    },
                    FeatureTileItem("dock_inspect", "Inspeksi Web", Icons.Filled.Terminal, Color(0xFF6366F1), Color(0xFF312E81)) {
                        onOpenDevTools()
                    },
                    FeatureTileItem("dock_scan", "Pindai Halaman", Icons.Filled.QrCodeScanner, Color(0xFF22D3EE), Color(0xFF0891B2)) {
                        onOpenQr()
                    }
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                dockItems.chunked(4).forEach { row ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        row.forEach { item ->
                            GlassFeatureSquareTile(
                                label = item.label,
                                icon = item.icon,
                                badgeStart = item.badgeStartColor,
                                badgeEnd = item.badgeEndColor,
                                onClick = item.onClick,
                                testTag = item.id,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Quick Bookmark / Share / Feature Hub CTA strip
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ControlDockButton(
                    icon = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                    label = "Tandai",
                    active = isBookmarked,
                    onClick = onBookmark
                )
                ControlDockButton(Icons.Filled.Share, "Salin", onClick = onShareCleanUrl)
                ControlDockButton(Icons.Filled.Print, "Cetak", onClick = onOpenPrintPreview)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(com.example.ui.theme.WbHeroGradientBrush)
                        .clickable(onClick = onOpenFeatureHub)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("dock_open_all_features")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Pusat Fitur",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                    }
                }
            }

            // Collapsible Hardware-Style Display Controls Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clickable { showDisplayControls = !showDisplayControls }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            Icons.Filled.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Tata Letak, Zoom & Refresh",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "${tileLayout.label} · ${activeTab?.pageZoomPercent ?: 100}% zoom · ${settings.tabBarMode.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            if (showDisplayControls) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = if (showDisplayControls) "Ciutkan" else "Bentangkan",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    AnimatedVisibility(
                        visible = showDisplayControls,
                        enter = expandVertically(),
                        exit = shrinkVertically()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
                        ) {
                            HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outlineVariant)

                            Text("SPLIT SCREEN", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                TileLayout.entries.forEach { layout ->
                                    val selected = tileLayout == layout
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .border(
                                                0.7.dp,
                                                if (selected) Color.Transparent else MaterialTheme.colorScheme.outlineVariant,
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable { onSetTileLayout(layout) }
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp)) {
                                            Text(
                                                layout.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            Text("BILAH TAB", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                TabBarMode.entries.forEach { mode ->
                                    val selected = settings.tabBarMode == mode
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .border(
                                                0.7.dp,
                                                if (selected) Color.Transparent else MaterialTheme.colorScheme.outlineVariant,
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable { onSetTabBarMode(mode) }
                                    ) {
                                        Text(
                                            mode.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                ZoomStepperCard(
                                    label = "ZOOM SITUS",
                                    percent = activeTab?.pageZoomPercent ?: 100,
                                    onMinus = { onAdjustPageZoom(-10) },
                                    onPlus = { onAdjustPageZoom(10) },
                                    modifier = Modifier.weight(1f)
                                )
                                ZoomStepperCard(
                                    label = "ZOOM TEKS",
                                    percent = activeTab?.textZoomPercent ?: 100,
                                    onMinus = { onAdjustTextZoom(-10) },
                                    onPlus = { onAdjustTextZoom(10) },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Text("SEGARKAN OTOMATIS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                AutoRefreshInterval.entries.forEach { iv ->
                                    val active = (activeTab?.autoRefreshSeconds ?: 0) == iv.seconds
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .border(
                                                0.7.dp,
                                                if (active) Color.Transparent else MaterialTheme.colorScheme.outlineVariant,
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable { onSetAutoRefresh(iv.seconds) }
                                    ) {
                                        Text(
                                            iv.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Toggleable / Searchable Categorized 2-Column Bento Catalog
        if (ql.isNotEmpty() || showFullCatalog) {
            if (grouped.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp)
                ) {
                    Text(
                        text = "Tidak ada alat yang cocok dengan \"$searchQuery\"",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                grouped.forEach { (categoryName, items) ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = categoryName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 2.dp, top = 2.dp)
                        )
                        items.chunked(2).forEach { pair ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                pair.forEach { spec ->
                                    ControlBentoTile(
                                        spec = spec,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                    .clickable { showFullCatalog = true }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Text(
                        "Tampilkan Semua ${allTiles.size} Kategori Suite",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Icon(Icons.Filled.ExpandMore, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
            }
        }

        // Persistent Bottom Anchor: Command Palette & Browser Settings
        HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenCommandPalette)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                ) {
                    Icon(Icons.Filled.Terminal, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.width(7.dp))
                    Text("Palet Perintah", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onOpenSettings)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                ) {
                    Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onPrimary)
                    Spacer(Modifier.width(7.dp))
                    Text("Pengaturan", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimary, maxLines = 1)
                }
            }
        }

        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun ControlDockButton(
    icon: ImageVector,
    label: String,
    active: Boolean = false,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(
                    if (active) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceContainerLow
                )
                .border(
                    0.8.dp,
                    if (active) Color.Transparent else MaterialTheme.colorScheme.outlineVariant,
                    RoundedCornerShape(15.dp)
                )
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.height(5.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SpotlightTile(
    title: String,
    meta: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
            .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 11.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.height(10.dp))
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                meta,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ControlBentoTile(
    spec: ControlTileSpec,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(15.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
            .heightIn(min = 60.dp)
            .border(0.75.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(15.dp))
            .clickable(onClick = spec.onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Icon(
                    spec.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    spec.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    spec.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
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
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.border(0.7.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onMinus) {
                    Icon(Icons.Filled.Remove, contentDescription = "Perkecil $label", modifier = Modifier.size(15.dp))
                }
                Text(
                    "$percent%",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onPlus) {
                    Icon(Icons.Filled.Add, contentDescription = "Perbesar $label", modifier = Modifier.size(15.dp))
                }
            }
        }
    }
}
