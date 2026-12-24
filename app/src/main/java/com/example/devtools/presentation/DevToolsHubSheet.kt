package com.example.devtools.presentation

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.devtools.domain.DevToolsDockMode
import com.example.devtools.domain.DevToolsThemeMode
import com.example.devtools.domain.DevToolsUiState

@Composable
fun DevToolsHubSheetContent(
    initialTab: Int = 0,
    devState: DevToolsUiState,
    currentUrl: String,
    viewModel: DevToolsViewModel,
    onRunJs: (String) -> Unit,
    onPollNow: () -> Unit,
    onRunAudit: () -> Unit,
    onRefreshStorageAndCookies: () -> Unit,
    onRefreshSeoSecurity: () -> Unit,
    onSearchGlobalSource: (String) -> Unit,
    onCaptureFullPage: () -> Unit,
    onImportHarFile: () -> Unit,
    onApplyUserAgent: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onCopyText: (String) -> Unit,
    onReinject: () -> Unit,
    onOpenDockedMode: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 5)) }
    var showQuickCmdDialog by remember { mutableStateOf(false) }
    var showMultiDeviceDialog by remember { mutableStateOf(false) }
    val tabTitles = listOf("Elements", "Console", "Network", "Perf & Audit", "Storage", "SEO & Flags")

    val headerContainerCol = when (devState.settings.themeMode) {
        DevToolsThemeMode.MONOKAI_DARK -> Color(0xFF1E293B)
        DevToolsThemeMode.HIGH_CONTRAST -> Color(0xFF000000)
        DevToolsThemeMode.LIGHT_CLEAN -> MaterialTheme.colorScheme.surfaceVariant
    }
    val headerTextCol = if (devState.settings.themeMode == DevToolsThemeMode.LIGHT_CLEAN) {
        MaterialTheme.colorScheme.onSurface
    } else Color.White

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        // Header + Dock switcher + Quick Command Menu (749, 750, 751)
        Surface(color = headerContainerCol, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("WBroser DevTools", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = headerTextCol, modifier = Modifier.weight(1f))
                    IconButton(onClick = { showQuickCmdDialog = true }) {
                        Icon(Icons.Filled.Terminal, contentDescription = "Palet Perintah DevTools (Ctrl+Shift+P)", tint = headerTextCol)
                    }
                    TextButton(onClick = onPollNow) { Text("Sync", color = Color(0xFF38BDF8)) }
                    TextButton(onClick = onDismiss) { Text("Tutup", color = headerTextCol) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    DevToolsDockMode.entries.forEach { d ->
                        FilterChip(
                            selected = devState.settings.dockMode == d,
                            onClick = {
                                viewModel.updateSettings { it.copy(dockMode = d) }
                                if (d != DevToolsDockMode.BOTTOM) onOpenDockedMode()
                            },
                            label = { Text(d.label) }
                        )
                    }
                    DevToolsThemeMode.entries.forEach { t ->
                        FilterChip(
                            selected = devState.settings.themeMode == t,
                            onClick = { viewModel.updateSettings { it.copy(themeMode = t) } },
                            label = { Text(t.label) }
                        )
                    }
                }
            }
        }

        if (!devState.statusBanner.isNullOrBlank()) {
            Surface(color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    Text(devState.statusBanner, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { viewModel.showBanner(null) }) { Text("OK") }
                }
            }
        }

        PrimaryScrollableTabRow(selectedTabIndex = selectedTab) {
            tabTitles.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = {
                        selectedTab = idx
                        onPollNow()
                        if (idx == 4) onRefreshStorageAndCookies()
                        if (idx == 5) onRefreshSeoSecurity()
                    },
                    text = { Text(label) }
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> DevToolsElementsAndStylesPanel(
                    state = devState,
                    viewModel = viewModel,
                    onRunJs = { js -> onRunJs(js); onPollNow() },
                    onCaptureFullPage = onCaptureFullPage,
                    onCopyText = onCopyText,
                    onReinject = onReinject
                )
                1 -> DevToolsConsoleAndDebuggerPanel(
                    state = devState,
                    viewModel = viewModel,
                    onRunJs = { js -> onRunJs(js); onPollNow() },
                    onSearchGlobalSource = onSearchGlobalSource,
                    onCopyText = onCopyText,
                    onReinject = onReinject
                )
                2 -> DevToolsNetworkAndApiPanel(
                    state = devState,
                    currentUrl = currentUrl,
                    viewModel = viewModel,
                    onImportHarFile = onImportHarFile,
                    onCopyText = onCopyText,
                    onReinject = onReinject
                )
                3 -> DevToolsDevicePerfPanel(
                    state = devState,
                    viewModel = viewModel,
                    onRunAudit = onRunAudit,
                    onOpenMultiDevicePreview = { showMultiDeviceDialog = true },
                    onCopyText = onCopyText,
                    onReinject = onReinject
                )
                4 -> DevToolsStorageAndCookiesPanel(
                    state = devState,
                    currentUrl = currentUrl,
                    viewModel = viewModel,
                    onRefreshStorageAndCookies = onRefreshStorageAndCookies,
                    onRunJs = onRunJs
                )
                else -> DevToolsSeoSecurityFlagsPanel(
                    state = devState,
                    viewModel = viewModel,
                    onRefreshSeoSecurity = onRefreshSeoSecurity,
                    onOpenUrl = { u -> onOpenUrl(u); onDismiss() },
                    onApplyUserAgent = onApplyUserAgent,
                    onReinject = onReinject
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showQuickCmdDialog) {
        DevToolsQuickCommandDialog(
            onJumpTab = { t -> selectedTab = t; showQuickCmdDialog = false },
            onCaptureFull = { showQuickCmdDialog = false; onCaptureFullPage() },
            onRunAudit = { showQuickCmdDialog = false; selectedTab = 3; onRunAudit() },
            onDismiss = { showQuickCmdDialog = false }
        )
    }

    if (showMultiDeviceDialog) {
        MultiDeviceSimultaneousDialog(
            currentUrl = currentUrl,
            presets = devState.devicePresets,
            onSelectPreset = { id ->
                viewModel.selectDevicePreset(id)
                showMultiDeviceDialog = false
            },
            onDismiss = { showMultiDeviceDialog = false }
        )
    }
}

@Composable
fun DevToolsQuickCommandDialog(
    onJumpTab: (Int) -> Unit,
    onCaptureFull: () -> Unit,
    onRunAudit: () -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val items = listOf(
        "Panel: Elements & Live CSS Inspector" to { onJumpTab(0) },
        "Panel: Console REPL & Breakpoints" to { onJumpTab(1) },
        "Panel: Network Monitor, Waterfall & Mock API" to { onJumpTab(2) },
        "Panel: Responsive Device & Lighthouse Audit" to { onJumpTab(3) },
        "Panel: Storage, Cookies & WebAuthn Passkey" to { onJumpTab(4) },
        "Panel: SEO, OpenGraph & browser://flags" to { onJumpTab(5) },
        "Aksi: Ambil Screenshot Seluruh Halaman (Full Page)" to onCaptureFull,
        "Aksi: Jalankan Audit Performa Lighthouse Sekarang" to onRunAudit
    ).filter { query.isBlank() || it.first.contains(query, true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Menu Perintah Cepat DevTools") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = query, onValueChange = { query = it }, label = { Text("Cari aksi atau panel...") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                items.forEach { (label, act) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable { act() }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(label, style = MaterialTheme.typography.bodySmall)
                    }
                    HorizontalDivider()
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
    )
}

@Composable
fun MultiDeviceSimultaneousDialog(
    currentUrl: String,
    presets: List<com.example.devtools.domain.DevicePreset>,
    onSelectPreset: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pratinjau Multi-Perangkat Simultan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("URL Aktif: $currentUrl", style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    presets.take(4).forEach { dev ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                            modifier = Modifier
                                .width(150.dp)
                                .clickable { onSelectPreset(dev.id) }
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(dev.name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Text("${dev.widthDp} × ${dev.heightDp} dp", style = MaterialTheme.typography.labelSmall)
                                Text("DPR: ${dev.dpr}x", style = MaterialTheme.typography.labelSmall)
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.fillMaxWidth().height(72.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                        Text("Viewport ${dev.widthDp}px", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
    )
}

@Composable
fun DevToolsScreenshotDialog(
    bitmap: Bitmap,
    title: String,
    onSavePng: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title.ifBlank { "Tangkapan DevTools" }) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Screenshot DevTools",
                    modifier = Modifier.fillMaxWidth().height(210.dp)
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSavePng(); onDismiss() }) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Simpan PNG")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
    )
}

@Composable
fun DevToolsDockedFloatingStrip(
    dockMode: DevToolsDockMode,
    vitLcpMs: Int,
    vitCls: Float,
    showVitals: Boolean,
    consoleCount: Int,
    netCount: Int,
    onExpandFullDevTools: () -> Unit,
    onCloseDocked: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 6.dp,
        color = Color(0xEE0F172A),
        modifier = modifier.padding(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(
                buildString {
                    append("DevTools [${dockMode.label}] • Log $consoleCount • Net $netCount")
                    if (showVitals) append(" • LCP ${vitLcpMs}ms CLS $vitCls")
                },
                color = Color(0xFF38BDF8),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.clickable(onClick = onExpandFullDevTools)
            )
            Spacer(Modifier.width(6.dp))
            IconButton(onClick = onCloseDocked) {
                Icon(Icons.Filled.Close, contentDescription = "Tutup Bar DevTools", tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
    }
}
