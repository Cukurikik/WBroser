package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ActiveSheet
import com.example.data.BookmarkItem
import com.example.data.RecentlyClosedTab
import com.example.data.SendToSelfItem
import com.example.data.Workspace
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WbAiBadgeGradientBrush
import com.example.ui.theme.WbHeroGradientBrush
import com.example.util.SmartOmniboxEngine

@Composable
fun NewTabPage(
    isIncognito: Boolean,
    activeWorkspace: Workspace?,
    workspaces: List<Workspace>,
    bookmarks: List<BookmarkItem>,
    recentlyClosed: List<RecentlyClosedTab>,
    sendToSelfItems: List<SendToSelfItem>,
    onFocusOmnibox: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onSwitchWorkspace: (String) -> Unit,
    onOpenCommandPalette: () -> Unit,
    onOpenAiSearch: () -> Unit,
    onOpenSplitScreen: () -> Unit,
    onOpenTabSwitcher: () -> Unit,
    onReopenClosed: (RecentlyClosedTab) -> Unit,
    onOpenSheet: (ActiveSheet) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val bgColor = cs.background

    val quickAccessItems = remember(onOpenAiSearch, onOpenSheet) {
        listOf(
            FeatureTileItem("qa_ai", "AI Chat", Icons.Filled.AutoAwesome, Color(0xFF3B82F6), Color(0xFF4F46E5)) {
                onOpenAiSearch()
            },
            FeatureTileItem("qa_vpn", "VPN Shield", Icons.Filled.Shield, Color(0xFF0EA5E9), Color(0xFF2563EB)) {
                onOpenSheet(ActiveSheet.PrivacyShield)
            },
            FeatureTileItem("qa_dl", "Video Downloader", Icons.Filled.PlayCircleFilled, Color(0xFFF43F5E), Color(0xFFDC2626)) {
                onOpenSheet(ActiveSheet.DownloadProHub(0))
            },
            FeatureTileItem("qa_adblock", "AdBlock", Icons.Filled.Block, Color(0xFFEF4444), Color(0xFFB91C1C)) {
                onOpenSheet(ActiveSheet.SecurityHardeningHub(0))
            },
            FeatureTileItem("qa_translate", "Translator", Icons.Filled.Translate, Color(0xFF14B8A6), Color(0xFF0F766E)) {
                onOpenSheet(ActiveSheet.ExperimentalHub(1))
            },
            FeatureTileItem("qa_games", "Mini Games", Icons.Filled.SportsEsports, Color(0xFF6366F1), Color(0xFF4338CA)) {
                onOpenSheet(ActiveSheet.MediaHub(2))
            },
            FeatureTileItem("qa_cloud", "Cloud Drive", Icons.Filled.CloudQueue, Color(0xFF38BDF8), Color(0xFF0284C7)) {
                onOpenSheet(ActiveSheet.FileSystemHub(0))
            },
            FeatureTileItem("qa_vault", "Password Vault", Icons.Filled.Lock, Color(0xFF64748B), Color(0xFF334155)) {
                onOpenSheet(ActiveSheet.VaultProHub(0))
            }
        )
    }

    val popularItems = remember(onOpenSheet) {
        listOf(
            FeatureTileItem("pop_pdf", "PDF Tools", Icons.Filled.PictureAsPdf, Color(0xFFEF4444), Color(0xFFB91C1C)) {
                onOpenSheet(ActiveSheet.DocStudioHub(0))
            },
            FeatureTileItem("pop_speed", "Speed Test", Icons.Filled.Speed, Color(0xFF06B6D4), Color(0xFF0E7490)) {
                onOpenSheet(ActiveSheet.NetworkHub(0))
            },
            FeatureTileItem("pop_rec", "Screen Recorder", Icons.Filled.Videocam, Color(0xFFF97316), Color(0xFFC2410C)) {
                onOpenSheet(ActiveSheet.MediaHub(0))
            },
            FeatureTileItem("pop_files", "File Manager", Icons.Filled.Folder, Color(0xFFF59E0B), Color(0xFFB45309)) {
                onOpenSheet(ActiveSheet.FileSystemHub(0))
            },
            FeatureTileItem("pop_audio", "Audio Editor", Icons.Filled.GraphicEq, Color(0xFF3B82F6), Color(0xFF1D4ED8)) {
                onOpenSheet(ActiveSheet.MediaProHub(0))
            },
            FeatureTileItem("pop_qr", "QR Scan", Icons.Filled.QrCode2, Color(0xFF22D3EE), Color(0xFF0891B2)) {
                onOpenSheet(ActiveSheet.QrCode)
            },
            FeatureTileItem("pop_unit", "Unit Converter", Icons.Filled.Calculate, Color(0xFF6366F1), Color(0xFF4338CA)) {
                onOpenSheet(ActiveSheet.OmniboxProHub(0))
            },
            FeatureTileItem("pop_bm", "Bookmark Sync", Icons.Filled.Bookmark, Color(0xFF38BDF8), Color(0xFF0284C7)) {
                onOpenSheet(ActiveSheet.BookmarksHistory)
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .drawBehind {
                // Atmospheric deep sapphire & violet studio glow at top
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF2563EB).copy(alpha = if (isIncognito) 0.16f else 0.24f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.22f, size.height * 0.08f),
                        radius = size.width * 0.85f
                    ),
                    radius = size.width * 0.85f,
                    center = Offset(size.width * 0.22f, size.height * 0.08f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF7C3AED).copy(alpha = if (isIncognito) 0.24f else 0.18f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.86f, size.height * 0.12f),
                        radius = size.width * 0.72f
                    ),
                    radius = size.width * 0.72f,
                    center = Offset(size.width * 0.86f, size.height * 0.12f)
                )
            }
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Brand Header: Emblem + WBrowser + VIP Profile + QR Scanner
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                ) {
                    WBrowserEmblemLogo(size = 32.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "WBrowser",
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 21.sp,
                        letterSpacing = (-0.5).sp,
                        color = cs.onBackground
                    )
                    if (isIncognito) {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = cs.surfaceContainerHigh,
                            border = BorderStroke(0.8.dp, cs.outlineVariant)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Icon(Icons.Outlined.VisibilityOff, contentDescription = null, tint = cs.primary, modifier = Modifier.size(11.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("PRIVAT", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                            }
                        }
                    }
                    Spacer(Modifier.weight(1f))

                    // Profile Avatar Pill with VIP indicator
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onOpenSheet(ActiveSheet.Workspaces) }
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(cs.surfaceContainerHigh)
                                    .border(1.dp, Color(0xFF60A5FA).copy(alpha = 0.6f), CircleShape)
                            ) {
                                Icon(
                                    Icons.Filled.Person,
                                    contentDescription = "Ruang kerja & profil",
                                    tint = cs.onSurface,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFF92400E)
                            ) {
                                Text(
                                    text = "PRO",
                                    fontFamily = MonoFontFamily,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFDE68A),
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = { onOpenSheet(ActiveSheet.QrCode) },
                        modifier = Modifier.testTag("home_qr_scan_button")
                    ) {
                        Icon(
                            Icons.Filled.QrCodeScanner,
                            contentDescription = "Pindai QR",
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }

            // Glass Omnisearch Capsule with + AI badge, Mic & Search
            item {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = cs.surfaceContainerLow.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, Color(0xFF33446B)),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .clickable(onClick = onFocusOmnibox)
                        .testTag("newtab_search_trigger")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 15.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)
                    ) {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = null,
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Cari web, URL, atau alat...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Transparent,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .background(WbAiBadgeGradientBrush)
                                .clickable(onClick = onOpenAiSearch)
                                .testTag("home_ai_action")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "AI",
                                    fontFamily = MonoFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                        IconButton(
                            onClick = onOpenCommandPalette,
                            modifier = Modifier.testTag("home_cmd_action")
                        ) {
                            Icon(
                                Icons.Filled.Mic,
                                contentDescription = "Perintah & suara",
                                tint = cs.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Section 1: Akses Cepat (4x2)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Akses Cepat",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.onBackground
                    )
                    quickAccessItems.chunked(4).forEach { row ->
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
            }

            // Section 2: Fitur Populer (4x2)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Fitur Populer",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.onBackground
                    )
                    popularItems.chunked(4).forEach { row ->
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
            }

            // Hero Full-Width Gradient CTA Pill -> Opens Pusat Fitur & Alat
            item {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(WbHeroGradientBrush)
                        .clickable { onOpenSheet(ActiveSheet.FeatureHub("Semua")) }
                        .padding(horizontal = 20.dp, vertical = 13.dp)
                        .testTag("home_explore_all_features_cta")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Jelajahi Semua Fitur",
                            style = MaterialTheme.typography.labelLarge,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            // Compact Workspace & Saved Bookmarks Strip below main fold
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        workspaces.forEach { ws ->
                            val selected = ws.id == activeWorkspace?.id
                            val dotColor = Color(ws.colorHex)
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) cs.surfaceContainerHigh else cs.surfaceContainerLow,
                                border = BorderStroke(
                                    0.8.dp,
                                    if (selected) cs.primary else cs.outlineVariant
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { onSwitchWorkspace(ws.id) }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = ws.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) cs.onSurface else cs.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    if (bookmarks.isNotEmpty()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            bookmarks.take(8).forEach { bm ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = cs.surfaceContainerLow,
                                    border = BorderStroke(0.75.dp, cs.outlineVariant),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onOpenUrl(bm.url) }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = (bm.title.firstOrNull() ?: 'W').uppercase(),
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            color = cs.primary
                                        )
                                        Spacer(Modifier.width(7.dp))
                                        Text(
                                            text = bm.title,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = cs.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = 120.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (sendToSelfItems.isNotEmpty() || recentlyClosed.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cs.surfaceContainerLow,
                        border = BorderStroke(0.8.dp, cs.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            recentlyClosed.take(2).forEach { closed ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onReopenClosed(closed) }
                                        .padding(horizontal = 6.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Filled.History, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(closed.title, style = MaterialTheme.typography.bodySmall, color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(SmartOmniboxEngine.extractHost(closed.url), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                    }
                                    Text("Pulihkan", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
