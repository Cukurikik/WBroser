package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.BookmarkItem
import com.example.data.HistoryEntry
import com.example.data.TabItem
import com.example.ui.theme.MonoFontFamily

data class PaletteAction(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: String,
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
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val ql = query.trim().lowercase()

    val entries = remember(query, tabs, bookmarks, history, actions) {
        val list = mutableListOf<PaletteAction>()
        if (query.isNotBlank()) {
            list.add(
                PaletteAction("ai_q", "Tanya AI: \"$query\"", "Pencarian web terkini", "AI") {
                    onRunAiSearch(query.trim())
                }
            )
        }
        actions.filter { ql.isEmpty() || it.title.lowercase().contains(ql) || it.subtitle.lowercase().contains(ql) }
            .forEach { list.add(it) }
        tabs.filter { ql.isNotEmpty() && (it.displayTitle.lowercase().contains(ql) || it.url.lowercase().contains(ql)) }
            .take(5).forEach { tab ->
                list.add(PaletteAction("t_${tab.id}", tab.displayTitle, tab.url, "Tab") { onSelectTab(tab.id) })
            }
        bookmarks.filter { ql.isNotEmpty() && (it.title.lowercase().contains(ql) || it.url.lowercase().contains(ql)) }
            .take(4).forEach { bm ->
                list.add(PaletteAction("b_${bm.id}", bm.title, bm.url, "Bookmark") { onOpenUrl(bm.url) })
            }
        history.filter { ql.isNotEmpty() && (it.title.lowercase().contains(ql) || it.url.lowercase().contains(ql)) }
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
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(fontFamily = MonoFontFamily, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.secondary),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("command_palette_input"),
                        decorationBox = { inner ->
                            if (query.isEmpty()) {
                                Text(
                                    "Cari perintah, tab, bookmark, riwayat...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            inner()
                        }
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup", modifier = Modifier.size(18.dp))
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .padding(top = 8.dp)
                ) {
                    items(entries, key = { it.id }) { item ->
                        val icon = when (item.category) {
                            "AI" -> Icons.Filled.AutoAwesome
                            "Tab" -> Icons.Filled.Tab
                            "Bookmark" -> Icons.Filled.Bookmark
                            "Riwayat" -> Icons.Filled.History
                            else -> Icons.Filled.Terminal
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .clickable {
                                    onDismiss()
                                    item.onRun()
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                icon,
                                contentDescription = null,
                                tint = if (item.category == "AI") MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(item.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(
                                item.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }
    }
}
