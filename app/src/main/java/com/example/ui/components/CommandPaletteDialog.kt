package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material.icons.filled.Terminal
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.BookmarkItem
import com.example.data.HistoryEntry
import com.example.data.TabItem
import com.example.omniboxpro.domain.OmniboxProEngine
import com.example.ui.theme.MonoFontFamily

data class PaletteAction(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: String,
    val shortcut: String = "",
    val onRun: () -> Unit
)

@Composable
fun CommandPaletteDialog(
    tabs: List<TabItem>,
    bookmarks: List<BookmarkItem>,
    history: List<HistoryEntry>,
    actions: List<PaletteAction>,
    onSelectTab: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onRunAiSearch: (String) -> Unit,
    onDismiss: () -> Unit,
    recentCommandIds: List<String> = emptyList(),
    chainingEnabled: Boolean = false,
    onToggleChaining: (Boolean) -> Unit = {},
    onRecordRecentCommand: (String) -> Unit = {}
) {
    var query by remember { mutableStateOf("") }
    val ql = query.trim().lowercase()

    val entries = remember(query, tabs, bookmarks, history, actions, recentCommandIds) {
        val list = mutableListOf<PaletteAction>()
        if (query.isNotBlank()) {
            list.add(
                PaletteAction("ai_q", "Tanya AI: \"$query\"", "Pencarian web terkini", "AI") {
                    onRunAiSearch(query.trim())
                }
            )
        } else if (recentCommandIds.isNotEmpty()) {
            recentCommandIds.mapNotNull { rid -> actions.firstOrNull { it.id == rid } }
                .take(5)
                .forEach { act ->
                    list.add(act.copy(id = "rec_${act.id}", category = "Terbaru"))
                }
        }
        actions.filter {
            ql.isEmpty() ||
                OmniboxProEngine.fuzzyMatches(it.title, ql) ||
                OmniboxProEngine.fuzzyMatches(it.subtitle, ql) ||
                it.category.lowercase().contains(ql)
        }.forEach { list.add(it) }
        tabs.filter { ql.isNotEmpty() && (OmniboxProEngine.fuzzyMatches(it.displayTitle, ql) || it.url.lowercase().contains(ql)) }
            .take(5).forEach { tab ->
                list.add(PaletteAction("t_${tab.id}", tab.displayTitle, tab.url, "Tab") { onSelectTab(tab.id) })
            }
        bookmarks.filter { ql.isNotEmpty() && (OmniboxProEngine.fuzzyMatches(it.title, ql) || it.url.lowercase().contains(ql)) }
            .take(4).forEach { bm ->
                list.add(PaletteAction("b_${bm.id}", bm.title, bm.url, "Bookmark") { onOpenUrl(bm.url) })
            }
        history.filter { ql.isNotEmpty() && (OmniboxProEngine.fuzzyMatches(it.title, ql) || it.url.lowercase().contains(ql)) }
            .distinctBy { it.url }.take(4).forEach { h ->
                list.add(PaletteAction("h_${h.id}", h.title, h.url, "Riwayat") { onOpenUrl(h.url) })
            }
        list
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .border(0.9.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
        ) {
            Column {
                // Spotlight Input Row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
                ) {
                    Icon(
                        Icons.Filled.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = MonoFontFamily,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.secondary),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("command_palette_input"),
                        decorationBox = { inner ->
                            if (query.isEmpty()) {
                                Text(
                                    "Jalankan perintah, cari tab, atau ketik URL...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            inner()
                        }
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "Tutup",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                HorizontalDivider(thickness = 0.7.dp, color = MaterialTheme.colorScheme.outlineVariant)

                // Result meta strip & chaining toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${entries.size} HASIL",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (chainingEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .border(
                                0.7.dp,
                                if (chainingEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(999.dp)
                            )
                            .clickable { onToggleChaining(!chainingEnabled) }
                            .testTag("palette_chaining_chip")
                    ) {
                        Text(
                            "Rangkai Aksi",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (chainingEnabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outlineVariant)

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .padding(vertical = 6.dp)
                ) {
                    items(entries, key = { it.id }) { item ->
                        val icon = when (item.category) {
                            "AI" -> Icons.Filled.AutoAwesome
                            "Tab" -> Icons.Filled.Tab
                            "Bookmark" -> Icons.Filled.Bookmark
                            "Riwayat" -> Icons.Filled.History
                            "Terbaru" -> Icons.Filled.History
                            else -> Icons.Filled.Terminal
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clickable {
                                    val cleanId = item.id.removePrefix("rec_")
                                    if (!cleanId.startsWith("t_") && !cleanId.startsWith("b_") && !cleanId.startsWith("h_")) {
                                        onRecordRecentCommand(cleanId)
                                    }
                                    if (!chainingEnabled) onDismiss()
                                    item.onRun()
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainer)
                            ) {
                                Icon(
                                    icon,
                                    contentDescription = null,
                                    tint = if (item.category == "AI") MaterialTheme.colorScheme.secondary
                                    else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    item.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    item.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (item.shortcut.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .border(0.6.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(6.dp))
                                ) {
                                    Text(
                                        item.shortcut,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = MonoFontFamily,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                item.category.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (item.category == "AI") MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
