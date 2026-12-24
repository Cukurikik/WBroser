package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ActiveSheet
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WbHeroGradientBrush

private val FEATURE_HUB_CATEGORIES = listOf(
    "Semua",
    "AI & Kreatif",
    "Utilitas",
    "Keamanan",
    "Ekstensi",
    "Produktif",
    "Hiburan"
)

private data class FeatureGroupSpec(
    val sectionTitle: String,
    val filterCategory: String,
    val items: List<FeatureTileItem>
)

@Composable
fun FeatureHubSheetContent(
    initialCategory: String = "Semua",
    onOpenSheet: (ActiveSheet) -> Unit,
    onOpenAiSearch: () -> Unit,
    onCreateIncognitoTab: () -> Unit,
    onToggleForceDark: () -> Unit,
    onClose: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var selectedCategory by remember(initialCategory) {
        mutableStateOf(if (initialCategory in FEATURE_HUB_CATEGORIES) initialCategory else "Semua")
    }
    var query by remember { mutableStateOf("") }

    val groups = remember(onOpenSheet, onOpenAiSearch, onCreateIncognitoTab, onToggleForceDark) {
        listOf(
            FeatureGroupSpec(
                sectionTitle = "AI & Kreativitas",
                filterCategory = "AI & Kreatif",
                items = listOf(
                    FeatureTileItem("fh_ai_chat", "AI Chatbot", Icons.Filled.AutoAwesome, Color(0xFF3B82F6), Color(0xFF4F46E5)) {
                        onOpenSheet(ActiveSheet.AiSidebar)
                    },
                    FeatureTileItem("fh_summarize", "Rangkum Teks", Icons.Filled.Summarize, Color(0xFF0EA5E9), Color(0xFF2563EB)) {
                        onOpenAiSearch()
                    },
                    FeatureTileItem("fh_img_gen", "Pembuat Gambar", Icons.Filled.Image, Color(0xFFF59E0B), Color(0xFFD97706)) {
                        onOpenSheet(ActiveSheet.RenderHub(0))
                    },
                    FeatureTileItem("fh_doc_trans", "Terjemah Dokumen", Icons.Filled.Translate, Color(0xFF38BDF8), Color(0xFF0284C7)) {
                        onOpenSheet(ActiveSheet.ExperimentalHub(1))
                    }
                )
            ),
            FeatureGroupSpec(
                sectionTitle = "Utilitas & File",
                filterCategory = "Utilitas",
                items = listOf(
                    FeatureTileItem("fh_pdf", "PDF Suite", Icons.Filled.PictureAsPdf, Color(0xFFEF4444), Color(0xFFB91C1C)) {
                        onOpenSheet(ActiveSheet.DocStudioHub(0))
                    },
                    FeatureTileItem("fh_archive", "Ekstrak Arsip", Icons.Filled.FolderZip, Color(0xFF0EA5E9), Color(0xFF0369A1)) {
                        onOpenSheet(ActiveSheet.FileSystemHub(0))
                    },
                    FeatureTileItem("fh_video_dl", "Pengunduh Video", Icons.Filled.Download, Color(0xFFF43F5E), Color(0xFFBE123C)) {
                        onOpenSheet(ActiveSheet.DownloadProHub(0))
                    },
                    FeatureTileItem("fh_audio_ed", "Editor Audio", Icons.Filled.GraphicEq, Color(0xFF3B82F6), Color(0xFF1D4ED8)) {
                        onOpenSheet(ActiveSheet.MediaProHub(0))
                    },
                    FeatureTileItem("fh_compress", "Kompresor File", Icons.Filled.Compress, Color(0xFF14B8A6), Color(0xFF0F766E)) {
                        onOpenSheet(ActiveSheet.FileSystemHub(1))
                    },
                    FeatureTileItem("fh_webgpu", "Grafis & WebGPU", Icons.Filled.Memory, Color(0xFF6366F1), Color(0xFF4338CA)) {
                        onOpenSheet(ActiveSheet.GpuProHub(0))
                    },
                    FeatureTileItem("fh_kernel", "Kernel & Memori", Icons.Filled.Speed, Color(0xFF06B6D4), Color(0xFF0E7490)) {
                        onOpenSheet(ActiveSheet.KernelProHub(0))
                    },
                    FeatureTileItem("fh_net", "Jaringan & DNS", Icons.Filled.Router, Color(0xFF2563EB), Color(0xFF1E40AF)) {
                        onOpenSheet(ActiveSheet.NetworkHub(0))
                    }
                )
            ),
            FeatureGroupSpec(
                sectionTitle = "Keamanan & Privasi",
                filterCategory = "Keamanan",
                items = listOf(
                    FeatureTileItem("fh_vpn", "VPN Cepat", Icons.Filled.Shield, Color(0xFF0EA5E9), Color(0xFF2563EB)) {
                        onOpenSheet(ActiveSheet.PrivacyShield)
                    },
                    FeatureTileItem("fh_adblock", "AdBlock Pro", Icons.Filled.Block, Color(0xFFEF4444), Color(0xFFB91C1C)) {
                        onOpenSheet(ActiveSheet.SecurityHardeningHub(0))
                    },
                    FeatureTileItem("fh_private", "Mode Privat", Icons.Filled.VisibilityOff, Color(0xFF6366F1), Color(0xFF4338CA)) {
                        onCreateIncognitoTab()
                    },
                    FeatureTileItem("fh_vault", "Pengelola Sandi", Icons.Filled.Key, Color(0xFF64748B), Color(0xFF334155)) {
                        onOpenSheet(ActiveSheet.VaultProHub(0))
                    },
                    FeatureTileItem("fh_data_priv", "Privasi Data", Icons.Filled.Security, Color(0xFF10B981), Color(0xFF047857)) {
                        onOpenSheet(ActiveSheet.DataPrivacyHub(0))
                    },
                    FeatureTileItem("fh_mdm", "Kebijakan MDM", Icons.Filled.AdminPanelSettings, Color(0xFF475569), Color(0xFF1E293B)) {
                        onOpenSheet(ActiveSheet.EnterpriseHub(0))
                    }
                )
            ),
            FeatureGroupSpec(
                sectionTitle = "Ekstensi Browser",
                filterCategory = "Ekstensi",
                items = listOf(
                    FeatureTileItem("fh_store", "Toko Ekstensi", Icons.Filled.Extension, Color(0xFF3B82F6), Color(0xFF4F46E5)) {
                        onOpenSheet(ActiveSheet.ExtensionsHub(0))
                    },
                    FeatureTileItem("fh_dark", "Dark Mode", Icons.Filled.DarkMode, Color(0xFF475569), Color(0xFF1E293B)) {
                        onToggleForceDark()
                    },
                    FeatureTileItem("fh_scripts", "Script Manager", Icons.Filled.Code, Color(0xFF0EA5E9), Color(0xFF1D4ED8)) {
                        onOpenSheet(ActiveSheet.ScriptProHub(0))
                    },
                    FeatureTileItem("fh_webtrans", "Web Translator", Icons.Filled.Public, Color(0xFF06B6D4), Color(0xFF0284C7)) {
                        onOpenSheet(ActiveSheet.ExperimentalHub(1))
                    },
                    FeatureTileItem("fh_devtools", "DevTools & Flags", Icons.Filled.Terminal, Color(0xFF6366F1), Color(0xFF312E81)) {
                        onOpenSheet(ActiveSheet.DevToolsHub(0))
                    },
                    FeatureTileItem("fh_webstd", "Standar Web", Icons.Filled.Code, Color(0xFF14B8A6), Color(0xFF0F766E)) {
                        onOpenSheet(ActiveSheet.WebStandardsHub(0))
                    }
                )
            ),
            FeatureGroupSpec(
                sectionTitle = "Produktif & Komunikasi",
                filterCategory = "Produktif",
                items = listOf(
                    FeatureTileItem("fh_comm", "Email & Kalender", Icons.Filled.Email, Color(0xFF3B82F6), Color(0xFF2563EB)) {
                        onOpenSheet(ActiveSheet.CommProHub(0))
                    },
                    FeatureTileItem("fh_prod", "Catatan & Fokus", Icons.Filled.Layers, Color(0xFF8B5CF6), Color(0xFF6D28D9)) {
                        onOpenSheet(ActiveSheet.ProductivityHub(0))
                    },
                    FeatureTileItem("fh_tabs", "Tab Lanjutan", Icons.Filled.Tab, Color(0xFF0EA5E9), Color(0xFF0369A1)) {
                        onOpenSheet(ActiveSheet.PowerTabHub(0))
                    },
                    FeatureTileItem("fh_a11y", "Aksesibilitas", Icons.Filled.AccessibilityNew, Color(0xFF10B981), Color(0xFF059669)) {
                        onOpenSheet(ActiveSheet.A11yProHub(0))
                    },
                    FeatureTileItem("fh_mobile", "Utilitas Seluler", Icons.Filled.Smartphone, Color(0xFFF59E0B), Color(0xFFD97706)) {
                        onOpenSheet(ActiveSheet.MobileProHub(0))
                    },
                    FeatureTileItem("fh_omni", "Omnibox Lanjutan", Icons.Filled.Search, Color(0xFF6366F1), Color(0xFF4338CA)) {
                        onOpenSheet(ActiveSheet.OmniboxProHub(0))
                    },
                    FeatureTileItem("fh_qr", "Pindai QR", Icons.Filled.QrCode2, Color(0xFF06B6D4), Color(0xFF0891B2)) {
                        onOpenSheet(ActiveSheet.QrCode)
                    },
                    FeatureTileItem("fh_settings", "Pengaturan", Icons.Filled.Settings, Color(0xFF64748B), Color(0xFF334155)) {
                        onOpenSheet(ActiveSheet.Settings)
                    }
                )
            ),
            FeatureGroupSpec(
                sectionTitle = "Hiburan & Tampilan",
                filterCategory = "Hiburan",
                items = listOf(
                    FeatureTileItem("fh_media", "Studio Media", Icons.Filled.SportsEsports, Color(0xFFEC4899), Color(0xFFBE185D)) {
                        onOpenSheet(ActiveSheet.MediaHub(0))
                    },
                    FeatureTileItem("fh_reading", "Daftar Baca", Icons.AutoMirrored.Filled.MenuBook, Color(0xFF38BDF8), Color(0xFF0284C7)) {
                        onOpenSheet(ActiveSheet.LibraryHub(1))
                    },
                    FeatureTileItem("fh_theme", "Tema & UI", Icons.Filled.Palette, Color(0xFF8B5CF6), Color(0xFF6D28D9)) {
                        onOpenSheet(ActiveSheet.Customization)
                    },
                    FeatureTileItem("fh_plugin", "Plugin Bawaan", Icons.Filled.Extension, Color(0xFF06B6D4), Color(0xFF0E7490)) {
                        onOpenSheet(ActiveSheet.LibraryHub(0))
                    }
                )
            )
        )
    }

    val ql = query.trim().lowercase()
    val filteredGroups = remember(groups, selectedCategory, ql) {
        groups.mapNotNull { grp ->
            if (selectedCategory != "Semua" && grp.filterCategory != selectedCategory) {
                null
            } else {
                val matchedItems = if (ql.isEmpty()) grp.items
                else grp.items.filter { it.label.lowercase().contains(ql) || grp.sectionTitle.lowercase().contains(ql) }
                if (matchedItems.isEmpty()) null else grp.copy(items = matchedItems)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 700.dp)
            .background(cs.background)
    ) {
        // Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Text(
                text = "Pusat Fitur & Alat",
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 23.sp,
                color = cs.onBackground,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("feature_hub_close_button")
            ) {
                Icon(Icons.Filled.Close, contentDescription = "Tutup pusat fitur", tint = cs.onSurfaceVariant)
            }
        }

        // Search Capsule
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = cs.surfaceContainerLow,
            border = BorderStroke(0.9.dp, cs.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .heightIn(min = 46.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Icon(Icons.Filled.Search, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = MonoFontFamily,
                        fontSize = 13.sp,
                        color = cs.onSurface
                    ),
                    cursorBrush = SolidColor(cs.primary),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("feature_hub_search_input"),
                    decorationBox = { inner ->
                        if (query.isEmpty()) {
                            Text(
                                text = "Cari fitur, alat, atau ekstensi...",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        inner()
                    }
                )
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = "Bersihkan pencarian", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Category Filter Pills
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
        ) {
            FEATURE_HUB_CATEGORIES.forEach { cat ->
                val active = cat == selectedCategory
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(999.dp))
                        .then(
                            if (active) Modifier.background(WbHeroGradientBrush)
                            else Modifier
                                .background(cs.surfaceContainerLow)
                                .then(Modifier)
                        )
                        .clickable { selectedCategory = cat }
                        .padding(horizontal = 15.dp, vertical = 8.dp)
                        .testTag("feature_cat_$cat")
                ) {
                    Text(
                        text = cat,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (active) Color.White else cs.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (filteredGroups.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = cs.surfaceContainerLow,
                        border = BorderStroke(0.8.dp, cs.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Tidak ada fitur yang cocok dengan \"$query\".",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                filteredGroups.forEach { group ->
                    item(key = group.sectionTitle) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = group.sectionTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onBackground
                            )
                            group.items.chunked(4).forEach { rowItems ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    rowItems.forEach { tile ->
                                        GlassFeatureSquareTile(
                                            label = tile.label,
                                            icon = tile.icon,
                                            badgeStart = tile.badgeStartColor,
                                            badgeEnd = tile.badgeEndColor,
                                            onClick = tile.onClick,
                                            testTag = tile.id,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    repeat(4 - rowItems.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}
