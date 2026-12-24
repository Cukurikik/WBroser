package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AutoCloseDuration
import com.example.data.BookmarkItem
import com.example.data.BrowserSettings
import com.example.data.BrowserWindow
import com.example.data.ClosedWindowSnapshot
import com.example.data.HistoryEntry
import com.example.data.PrintMargin
import com.example.data.PrintOrientation
import com.example.data.PrintSettings
import com.example.data.RecentlyClosedTab
import com.example.data.SavedSession
import com.example.data.SearchEngine
import com.example.data.SendToSelfItem
import com.example.data.TabHistoryNode
import com.example.data.Workspace
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.TabAccentHexes
import com.example.util.QrCodeGenerator
import com.example.util.SmartOmniboxEngine

@Composable
fun QrCodeSheetContent(
    url: String,
    title: String,
    onCopyClean: () -> Unit,
    onShareExternal: (String) -> Unit
) {
    val cleanUrl = remember(url) { SmartOmniboxEngine.cleanTrackingParams(url) }
    val qrBitmap = remember(cleanUrl) { QrCodeGenerator.generate(cleanUrl, 512) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp)
    ) {
        Text("Kode QR Halaman", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(4.dp))
        Text(title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(16.dp))
        if (qrBitmap != null) {
            Surface(shape = RoundedCornerShape(20.dp), color = Color.White, shadowElevation = 4.dp) {
                Image(
                    bitmap = qrBitmap.asImageBitmap(),
                    contentDescription = "Kode QR untuk $cleanUrl",
                    modifier = Modifier
                        .size(220.dp)
                        .padding(14.dp)
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            cleanUrl,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onCopyClean, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.ContentCopy, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Salin Bersih")
            }
            Button(onClick = { onShareExternal(cleanUrl) }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.Share, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Bagikan")
            }
        }
    }
}

@Composable
fun SaveExportSheetContent(
    onSaveHtml: () -> Unit,
    onSaveMhtml: () -> Unit,
    onSavePdf: () -> Unit,
    onOpenPrintPreview: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp)
    ) {
        Text("Simpan & Ekspor Halaman", style = MaterialTheme.typography.titleLarge)
        Button(onClick = onSaveHtml, modifier = Modifier.fillMaxWidth()) {
            Text("Simpan sebagai HTML (.html)")
        }
        Button(onClick = onSaveMhtml, modifier = Modifier.fillMaxWidth()) {
            Text("Simpan sebagai MHTML Tunggal (.mht)")
        }
        Button(onClick = onSavePdf, modifier = Modifier.fillMaxWidth()) {
            Text("Simpan sebagai Dokumen PDF")
        }
        OutlinedButton(onClick = onOpenPrintPreview, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Print, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Pratinjau Cetak & Kontrol Margin")
        }
    }
}

@Composable
fun PrintPreviewSheetContent(
    settings: PrintSettings,
    onUpdate: ((PrintSettings) -> PrintSettings) -> Unit,
    onPrintNow: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp)
    ) {
        Text("Pratinjau Cetak & Tata Letak", style = MaterialTheme.typography.titleLarge)
        Text("Orientasi", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PrintOrientation.entries.forEach { o ->
                val sel = settings.orientation == o
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (sel) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clickable { onUpdate { it.copy(orientation = o) } }
                ) {
                    Text(o.label, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        Text("Margin", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PrintMargin.entries.forEach { m ->
                val sel = settings.margin == m
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clickable { onUpdate { it.copy(margin = m) } }
                ) {
                    Text(m.label, modifier = Modifier.padding(8.dp), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("Sertakan Header & Footer", modifier = Modifier.weight(1f))
            Switch(
                checked = settings.includeHeaderFooter,
                onCheckedChange = { c -> onUpdate { it.copy(includeHeaderFooter = c) } }
            )
        }
        Button(onClick = onPrintNow, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Print, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Buka Dialog Cetak / PDF")
        }
    }
}

@Composable
fun WorkspacesSheetContent(
    workspaces: List<Workspace>,
    activeWorkspaceId: String,
    onSwitch: (String) -> Unit,
    onCreate: (String, Long) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var colorIdx by remember { mutableIntStateOf(0) }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp)
    ) {
        Text("Ruang Kerja (Workspaces)", style = MaterialTheme.typography.titleLarge)
        workspaces.forEach { ws ->
            val selected = ws.id == activeWorkspaceId
            val accent = Color(ws.colorHex)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) accent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable { onSwitch(ws.id) }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                    Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(accent))
                    Spacer(Modifier.width(10.dp))
                    Text(ws.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    if (selected) Text("Aktif", style = MaterialTheme.typography.labelSmall, color = accent)
                }
            }
        }
        HorizontalDivider()
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Nama ruang kerja baru") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TabAccentHexes.take(6).forEachIndexed { i, hex ->
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .border(if (colorIdx == i) 2.5.dp else 0.dp, Color.White, CircleShape)
                        .clickable { colorIdx = i }
                )
            }
        }
        Button(
            onClick = {
                if (name.isNotBlank()) {
                    onCreate(name.trim(), TabAccentHexes[colorIdx])
                    name = ""
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Buat Ruang Kerja")
        }
    }
}

@Composable
fun WindowsSheetContent(
    windows: List<BrowserWindow>,
    activeWindowId: String,
    closedWindows: List<ClosedWindowSnapshot>,
    onSwitchWindow: (String) -> Unit,
    onCreateWindow: (String) -> Unit,
    onRenameWindow: (String, String) -> Unit,
    onCloseWindow: (String) -> Unit,
    onReopenClosedWindow: (ClosedWindowSnapshot) -> Unit
) {
    var newName by remember { mutableStateOf("") }
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text("Manajemen Jendela", style = MaterialTheme.typography.titleLarge)
        windows.forEach { w ->
            val active = w.id == activeWindowId
            var editing by remember(w.id) { mutableStateOf(w.name) }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSwitchWindow(w.id) }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(10.dp)) {
                    OutlinedTextField(
                        value = editing,
                        onValueChange = { editing = it },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { onRenameWindow(w.id, editing) }) { Text("Simpan") }
                    if (windows.size > 1) {
                        IconButton(onClick = { onCloseWindow(w.id) }) {
                            Icon(Icons.Filled.Close, contentDescription = "Tutup jendela")
                        }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = newName,
                onValueChange = { newName = it },
                label = { Text("Nama jendela baru") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(onClick = { onCreateWindow(newName.trim()); newName = "" }) {
                Text("Buka")
            }
        }
        if (closedWindows.isNotEmpty()) {
            HorizontalDivider()
            Text("Jendela Baru Ditutup", style = MaterialTheme.typography.labelLarge)
            closedWindows.forEach { snap ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { onReopenClosedWindow(snap) }
                ) {
                    Icon(Icons.Filled.Restore, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("${snap.windowName} (${snap.tabUrls.size} tab)", modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun SessionsSheetContent(
    sessions: List<SavedSession>,
    onSave: (String) -> Unit,
    onRestore: (SavedSession) -> Unit,
    onDelete: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text("Sesi Tab & Auto-Backup", style = MaterialTheme.typography.titleLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nama sesi") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(onClick = { onSave(name.trim()); name = "" }) {
                Icon(Icons.Filled.Save, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Simpan")
            }
        }
        sessions.forEach { s ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (s.isAutoBackup) "⚡ ${s.name}" else s.name,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text("${s.tabCount} tab tersimpan", style = MaterialTheme.typography.labelSmall)
                    }
                    TextButton(onClick = { onRestore(s) }) { Text("Pulihkan") }
                    IconButton(onClick = { onDelete(s.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Hapus sesi", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun SearchEnginesSheetContent(
    engines: List<SearchEngine>,
    onSetDefault: (String) -> Unit,
    onAdd: (String, String, String) -> Unit,
    onDelete: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var keyword by remember { mutableStateOf("") }
    var template by remember { mutableStateOf("https://") }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text("Mesin Pencari & Kata Kunci", style = MaterialTheme.typography.titleLarge)
        engines.forEach { e ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { onSetDefault(e.id) }
            ) {
                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                    Text(e.keyword, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(e.name + if (e.isDefault) " (Bawaan)" else "", style = MaterialTheme.typography.titleSmall)
                    Text(e.urlTemplate, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (!e.isDefault) {
                    IconButton(onClick = { onDelete(e.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Hapus", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
        HorizontalDivider()
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama (misal: Bing)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = keyword, onValueChange = { keyword = it }, label = { Text("Kata kunci (misal: b)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = template, onValueChange = { template = it }, label = { Text("URL template (gunakan %s)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Button(
            onClick = {
                if (name.isNotBlank() && keyword.isNotBlank() && template.isNotBlank()) {
                    onAdd(name.trim(), keyword.trim(), template.trim())
                    name = ""; keyword = ""; template = "https://"
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Tambah Mesin Pencari") }
    }
}

@Composable
fun BookmarksHistorySheetContent(
    bookmarks: List<BookmarkItem>,
    history: List<HistoryEntry>,
    onOpenUrl: (String) -> Unit,
    onDeleteBookmark: (String) -> Unit,
    onClearHistory: () -> Unit
) {
    var tabIdx by remember { mutableIntStateOf(0) }
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        TabRow(selectedTabIndex = tabIdx) {
            Tab(selected = tabIdx == 0, onClick = { tabIdx = 0 }, text = { Text("Bookmark") }, icon = { Icon(Icons.Filled.Bookmark, null) })
            Tab(selected = tabIdx == 1, onClick = { tabIdx = 1 }, text = { Text("Riwayat") }, icon = { Icon(Icons.Filled.History, null) })
        }
        Spacer(Modifier.height(8.dp))
        if (tabIdx == 0) {
            LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                items(bookmarks, key = { it.id }) { bm ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .clickable { onOpenUrl(bm.url) }
                            .padding(vertical = 6.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(bm.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(bm.url, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Hapus bookmark", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        } else {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onClearHistory) { Text("Bersihkan Riwayat") }
            }
            LazyColumn(modifier = Modifier.heightIn(max = 340.dp)) {
                items(history, key = { it.id }) { h ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { onOpenUrl(h.url) }
                            .padding(vertical = 6.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(h.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(h.url, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OpenMultipleUrlsSheetContent(onOpenUrls: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().padding(20.dp)) {
        Text("Buka Banyak URL Sekaligus", style = MaterialTheme.typography.titleLarge)
        Text("Tempelkan daftar tautan (satu per baris atau dalam paragraf).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            minLines = 5,
            placeholder = { Text("https://example.com\nhttps://wikipedia.org") },
            modifier = Modifier.fillMaxWidth()
        )
        Button(onClick = { onOpenUrls(text) }, modifier = Modifier.fillMaxWidth()) {
            Text("Buka Semua URL")
        }
    }
}

@Composable
fun SendToSelfSheetContent(
    items: List<SendToSelfItem>,
    onSendCurrent: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    var device by remember { mutableStateOf("Ponsel / Tab Pribadi") }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().padding(20.dp)) {
        Text("Kirim Tab ke Perangkat / Diri Sendiri", style = MaterialTheme.typography.titleLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = device, onValueChange = { device = it }, label = { Text("Label perangkat") }, singleLine = true, modifier = Modifier.weight(1f))
            Button(onClick = { onSendCurrent(device.trim().ifBlank { "Perangkat Ini" }) }) { Text("Kirim") }
        }
        items.forEach { item ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { onOpenUrl(item.url) }
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${item.deviceLabel} • ${SmartOmniboxEngine.extractHost(item.url)}", style = MaterialTheme.typography.labelSmall)
                }
                IconButton(onClick = { onDelete(item.id) }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Hapus", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
fun RecentlyClosedSheetContent(
    items: List<RecentlyClosedTab>,
    onReopen: (RecentlyClosedTab) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(20.dp)) {
        Text("Tab Baru Saja Ditutup", style = MaterialTheme.typography.titleLarge)
        if (items.isEmpty()) {
            Text("Belum ada tab yang baru ditutup.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                items(items, key = { it.id }) { item ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .clickable { onReopen(item) }
                            .padding(vertical = 6.dp)
                    ) {
                        Icon(Icons.Filled.Restore, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(item.url, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TabHistorySheetContent(
    nodes: List<TabHistoryNode>,
    onJump: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().padding(20.dp)) {
        Text("Riwayat Navigasi Tab Ini", style = MaterialTheme.typography.titleLarge)
        if (nodes.isEmpty()) {
            Text("Belum ada riwayat navigasi pada tab ini.", style = MaterialTheme.typography.bodyMedium)
        } else {
            LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                items(nodes.reversed(), key = { it.index }) { node ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .background(
                                if (node.isCurrent) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                                else Color.Transparent,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { onJump(node.index) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(node.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(node.url, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsSheetContent(
    settings: BrowserSettings,
    workspaces: List<Workspace>,
    onUpdate: ((BrowserSettings) -> BrowserSettings) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text("Pengaturan WBroser", style = MaterialTheme.typography.titleLarge)
        SettingSwitchRow("Tampilkan URL Lengkap (https:// & www.)", settings.showFullUrl) { c ->
            onUpdate { it.copy(showFullUrl = c) }
        }
        SettingSwitchRow("Smooth Scrolling", settings.smoothScrolling) { c ->
            onUpdate { it.copy(smoothScrolling = c) }
        }
        SettingSwitchRow("Navigasi Tepi Geser (Edge Swipe)", settings.edgeSwipeEnabled) { c ->
            onUpdate { it.copy(edgeSwipeEnabled = c) }
        }
        SettingSwitchRow("Navigasi Spasial (Panah Keyboard)", settings.spatialNavigation) { c ->
            onUpdate { it.copy(spatialNavigation = c) }
        }
        SettingSwitchRow("Caret Browsing (Seleksi Keyboard)", settings.caretBrowsing) { c ->
            onUpdate { it.copy(caretBrowsing = c) }
        }
        SettingSwitchRow("Always on Top / Layar Tetap Menyala", settings.alwaysOnTop) { c ->
            onUpdate { it.copy(alwaysOnTop = c) }
        }
        SettingSwitchRow("Deteksi Otomatis Mode Baca", settings.readerSettings.autoDetectEnabled) { c ->
            onUpdate { it.copy(readerSettings = it.readerSettings.copy(autoDetectEnabled = c)) }
        }
        HorizontalDivider()
        Text("Tutup Otomatis Tab Pasif", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AutoCloseDuration.entries.forEach { d ->
                val sel = settings.autoCloseDuration == d
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (sel) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clickable { onUpdate { it.copy(autoCloseDuration = d) } }
                ) {
                    Text(d.label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(8.dp), maxLines = 1)
                }
            }
        }
        Text("Tautan Eksternal Dibuka di Workspace", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            workspaces.forEach { ws ->
                val sel = settings.externalLinkWorkspaceId == ws.id
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (sel) Color(ws.colorHex).copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { onUpdate { it.copy(externalLinkWorkspaceId = ws.id) } }
                ) {
                    Text(ws.name, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp))
                }
            }
        }
        Text("Tema Tampilan", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(null to "Sistem", false to "Terang", true to "Gelap").forEach { (value, label) ->
                val sel = settings.darkThemeOverride == value
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clickable { onUpdate { it.copy(darkThemeOverride = value) } }
                ) {
                    Text(label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(10.dp))
                }
            }
        }
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun SettingSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
