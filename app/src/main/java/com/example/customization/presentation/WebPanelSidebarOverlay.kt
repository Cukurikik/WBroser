package com.example.customization.presentation

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.customization.domain.WebPanelItem

/**
 * Collapsible / Floating Web Panels Sidebar (Features 317-319) allowing mobile web apps
 * like WhatsApp Web, Telegram, Notion, or Wikipedia to stay pinned next to the main viewport.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebPanelSidebarOverlay(
    panels: List<WebPanelItem>,
    activePanel: WebPanelItem?,
    floating: Boolean,
    cornerRadiusDp: Int,
    onSelectPanel: (WebPanelItem) -> Unit,
    onAddPanel: (String, String) -> Unit,
    onRemovePanel: (String) -> Unit,
    onExpandToTab: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }
    val selected = activePanel ?: panels.firstOrNull()

    Surface(
        shape = RoundedCornerShape(
            topEnd = cornerRadiusDp.coerceIn(8, 24).dp,
            bottomEnd = cornerRadiusDp.coerceIn(8, 24).dp
        ),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (floating) 0.96f else 1f),
        tonalElevation = if (floating) 8.dp else 2.dp,
        modifier = modifier
            .fillMaxHeight()
            .width(308.dp)
            .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(
                    topEnd = cornerRadiusDp.coerceIn(8, 24).dp,
                    bottomEnd = cornerRadiusDp.coerceIn(8, 24).dp
                )
            )
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            // Icon strip
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxHeight()
                    .width(52.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(vertical = 8.dp)
            ) {
                panels.forEach { panel ->
                    val isSelected = panel.id == selected?.id
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surface
                            )
                            .clickable { onSelectPanel(panel) }
                    ) {
                        Text(
                            panel.badge.take(2),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                IconButton(onClick = { showAddDialog = true }) {
                    Icon(Icons.Filled.Add, contentDescription = "Tambah panel web")
                }
            }

            // Active Web Panel viewport
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        selected?.name ?: "Web Panel",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f)
                    )
                    if (selected != null) {
                        IconButton(onClick = { onExpandToTab(selected.url) }) {
                            Icon(Icons.Filled.OpenInNew, contentDescription = "Buka di tab penuh", modifier = Modifier.size(18.dp))
                        }
                        if (panels.size > 1) {
                            IconButton(onClick = { onRemovePanel(selected.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Hapus panel", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    IconButton(onClick = onClose) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup sidebar", modifier = Modifier.size(18.dp))
                    }
                }

                if (selected != null) {
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.cacheMode = WebSettings.LOAD_DEFAULT
                                webViewClient = WebViewClient()
                                loadUrl(selected.url)
                            }
                        },
                        update = { wv ->
                            if (wv.url != selected.url) wv.loadUrl(selected.url)
                        },
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var url by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Tambah Web Panel") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nama Panel") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        label = { Text("URL Situs") },
                        placeholder = { Text("https://web.telegram.org") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (url.isNotBlank()) {
                            onAddPanel(name, url)
                            showAddDialog = false
                        }
                    }
                ) { Text("Tambahkan") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Batal") }
            }
        )
    }
}
