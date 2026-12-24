package com.example.ui.components

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.DefaultContainers
import com.example.data.FaviconOverride
import com.example.data.LinkPreviewState
import com.example.data.MiniBrowserState
import com.example.data.TabGroup
import com.example.data.TabItem
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.TabAccentHexes
import kotlin.math.roundToInt

@Composable
fun EditTabDialog(
    tab: TabItem,
    groups: List<TabGroup>,
    onSave: (String?, Long?, FaviconOverride, String, String?) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(tab.customTitle ?: tab.title) }
    var colorHex by remember { mutableStateOf(tab.colorHex) }
    var favicon by remember { mutableStateOf(tab.faviconOverride) }
    var containerId by remember { mutableStateOf(tab.containerId) }
    var groupId by remember { mutableStateOf(tab.groupId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sesuaikan Tab") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Nama tampilan tab") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Warna Tab", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(if (colorHex == null) 2.dp else 0.dp, MaterialTheme.colorScheme.primary, CircleShape)
                            .clickable { colorHex = null }
                    ) { Text("Ø", style = MaterialTheme.typography.labelSmall) }
                    TabAccentHexes.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(if (colorHex == hex) 2.5.dp else 0.dp, Color.White, CircleShape)
                                .clickable { colorHex = hex }
                        )
                    }
                }
                Text("Ikon Favicon Override", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    FaviconOverride.entries.forEach { f ->
                        val sel = favicon == f
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (sel) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { favicon = f }
                        ) {
                            Text(
                                f.symbol.ifBlank { f.label },
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
                Text("Profil Container Tab", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    DefaultContainers.all.forEach { c ->
                        val sel = containerId == c.id
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (sel) Color(c.colorHex).copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { containerId = c.id }
                        ) {
                            Text(c.name, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp))
                        }
                    }
                }
                if (groups.isNotEmpty()) {
                    Text("Grup Tab", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (groupId == null) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { groupId = null }
                        ) { Text("Tanpa Grup", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(8.dp)) }
                        groups.forEach { g ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (groupId == g.id) Color(g.colorHex).copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { groupId = g.id }
                            ) { Text(g.name, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(8.dp)) }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(title.trim(), colorHex, favicon, containerId, groupId) }) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
fun CreateGroupDialog(
    isSubGroup: Boolean,
    onCreate: (String, Long) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var colorIdx by remember { mutableIntStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isSubGroup) "Buat Sub-Grup Tab" else "Buat Grup Tab") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama grup") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TabAccentHexes.take(6).forEachIndexed { idx, hex ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(if (colorIdx == idx) 2.5.dp else 0.dp, Color.White, CircleShape)
                                .clickable { colorIdx = idx }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onCreate(name.trim(), TabAccentHexes[colorIdx]) }) { Text("Buat") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
fun TabRecoveryDialog(
    recoveryTabs: List<TabItem>,
    onRestore: (Set<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var selected by remember(recoveryTabs) { mutableStateOf(recoveryTabs.map { it.id }.toSet()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pulihkan Sesi Sebelumnya?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "Sesi sebelumnya tertutup tidak wajar. Pilih tab yang ingin dipulihkan:",
                    style = MaterialTheme.typography.bodySmall
                )
                recoveryTabs.take(8).forEach { tab ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selected = if (tab.id in selected) selected - tab.id else selected + tab.id
                            }
                    ) {
                        Checkbox(
                            checked = tab.id in selected,
                            onCheckedChange = { checked ->
                                selected = if (checked) selected + tab.id else selected - tab.id
                            }
                        )
                        Text(tab.displayTitle, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onRestore(selected) }) { Text("Pulihkan (${selected.size})") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Lewati") }
        }
    )
}

@Composable
fun LinkPreviewDialog(
    preview: LinkPreviewState,
    onOpenForeground: () -> Unit,
    onOpenBackground: () -> Unit,
    onOpenIncognito: () -> Unit,
    onOpenMiniBrowser: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(preview.host.ifBlank { "Pratinjau Tautan" }, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(preview.url, style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), maxLines = 3, overflow = TextOverflow.Ellipsis)
                OutlinedButton(onClick = onOpenForeground, modifier = Modifier.fillMaxWidth()) { Text("Buka di Tab Baru (Depan)") }
                OutlinedButton(onClick = onOpenBackground, modifier = Modifier.fillMaxWidth()) { Text("Buka di Tab Latar Belakang") }
                OutlinedButton(onClick = onOpenMiniBrowser, modifier = Modifier.fillMaxWidth()) { Text("Buka di Jendela Mini Melayang") }
                OutlinedButton(onClick = onOpenIncognito, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.VisibilityOff, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Buka di Tab Penyamaran")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MiniBrowserFloatingWindow(
    state: MiniBrowserState,
    onExpandToTab: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var offsetX by remember { mutableStateOf(0f) }
    var offsetY by remember { mutableStateOf(0f) }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 10.dp,
        shadowElevation = 12.dp,
        modifier = modifier
            .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            .fillMaxWidth(0.9f)
            .height(320.dp)
            .border(1.5.dp, MaterialTheme.colorScheme.secondary, RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            offsetX += dragAmount.x
                            offsetY += dragAmount.y
                        }
                    }
                    .padding(horizontal = 10.dp, vertical = 2.dp)
            ) {
                Text(
                    state.title,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { onExpandToTab(state.url) }) {
                    Icon(Icons.Filled.OpenInFull, contentDescription = "Perluas ke tab penuh", modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Filled.Close, contentDescription = "Tutup jendela mini", modifier = Modifier.size(16.dp))
                }
            }
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        webViewClient = WebViewClient()
                        loadUrl(state.url)
                    }
                },
                modifier = Modifier.weight(1f).fillMaxWidth()
            )
        }
    }
}
