package com.example.extensions.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.extensions.domain.ExtensionOrigin
import com.example.extensions.domain.ExtensionRecord
import com.example.extensions.domain.ExtensionSiteScope
import com.example.extensions.domain.UserscriptItem
import com.example.ui.theme.WbDanger
import com.example.ui.theme.WbSuccess
import com.example.ui.theme.WbWarning

@Composable
fun ExtensionsManagerTab(
    state: ExtensionsUiState,
    workspaces: List<String>,
    onToggleExtension: (String) -> Unit,
    onUpdateExtension: (ExtensionRecord) -> Unit,
    onRollbackExtension: (String) -> Unit,
    onPromoteSandbox: (String) -> Unit,
    onTogglePauseAll: () -> Unit,
    onToggleTelemetryBlocker: () -> Unit,
    onAutoUpdate: () -> Unit,
    onPickSideloadFile: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: (String) -> Unit
) {
    var originFilter by remember { mutableStateOf<ExtensionOrigin?>(null) }
    var showAuditDialog by remember { mutableStateOf(false) }
    var showConsoleDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var editingExt by remember { mutableStateOf<ExtensionRecord?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        // Controls & Safety Banner (515, 516, 578, 580, 584)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            OutlinedButton(onClick = onTogglePauseAll) {
                Text(if (state.allExtensionsPaused) "Lanjutkan Semua" else "Jeda Semua")
            }
            OutlinedButton(onClick = onPickSideloadFile) { Text("Sideload .crx/.xpi/.js") }
            OutlinedButton(onClick = onAutoUpdate) { Text("Cek Update") }
            OutlinedButton(onClick = { showAuditDialog = true }) { Text("Audit Izin") }
            OutlinedButton(onClick = { showConsoleDialog = true }) { Text("Konsol (${state.consoleLogs.size})") }
            OutlinedButton(onClick = onExportBackup) { Text("Backup JSON") }
            OutlinedButton(onClick = { showImportDialog = true }) { Text("Restore") }
        }

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Pemblokir Telemetri Ekstensi", style = MaterialTheme.typography.labelLarge)
                Text("Blokir pelacakan dari ekstensi pihak ketiga & lindungi halaman internal", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = state.telemetryBlockerEnabled, onCheckedChange = { onToggleTelemetryBlocker() })
        }

        // Conflict Detector (513)
        state.conflicts.forEach { c ->
            Surface(shape = RoundedCornerShape(10.dp), color = WbWarning.copy(alpha = 0.14f), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text("Konflik ${c.kind.label}: ${c.extensionNames.joinToString(" vs ")}", style = MaterialTheme.typography.labelMedium, color = WbWarning)
                    Text(c.recommendation, style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // Store Filter (501, 502)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            FilterChipBtn("Semua", originFilter == null) { originFilter = null }
            ExtensionOrigin.entries.forEach { orig ->
                FilterChipBtn(orig.label, originFilter == orig) { originFilter = orig }
            }
        }

        val visible = state.extensions.filter { originFilter == null || it.origin == originFilter }
        visible.forEach { ext ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ext.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${ext.origin.label} • ${ext.manifest.label} • v${ext.version} • Trust ${ext.trustScore}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (ext.isInstalled) {
                            Switch(checked = ext.isEnabled && !state.allExtensionsPaused, onCheckedChange = { onToggleExtension(ext.id) })
                        } else {
                            Button(onClick = { onToggleExtension(ext.id) }) { Text("Pasang") }
                        }
                    }
                    Text(ext.description, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("CPU ${ext.cpuQuotaPercent}% • RAM ~${ext.ramEstimateMb}MB", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (ext.sandboxTrialMode) {
                            TextButton(onClick = { onPromoteSandbox(ext.id) }) { Text("Sandbox Uji Coba → Permanen", color = WbSuccess) }
                        }
                        Spacer(Modifier.weight(1f))
                        if (ext.isInstalled) {
                            TextButton(onClick = { editingExt = ext }) { Text("Atur") }
                            if (!ext.previousVersion.isNullOrBlank()) {
                                TextButton(onClick = { onRollbackExtension(ext.id) }) { Text("Rollback") }
                            }
                        }
                    }
                }
            }
        }
    }

    editingExt?.let { ext ->
        var scope by remember(ext.id) { mutableStateOf(ext.siteScope) }
        var domains by remember(ext.id) { mutableStateOf(ext.allowedDomains.joinToString(", ")) }
        var incog by remember(ext.id) { mutableStateOf(ext.allowInIncognito) }
        var profile by remember(ext.id) { mutableStateOf(ext.assignedWorkspaceProfile) }
        var pinned by remember(ext.id) { mutableStateOf(ext.versionPinned) }
        var shortcut by remember(ext.id) { mutableStateOf(ext.shortcutKey) }
        var autoSleep by remember(ext.id) { mutableStateOf(ext.autoSleepWhenInactive) }
        var nativeMsg by remember(ext.id) { mutableStateOf(ext.nativeMessagingAllowed) }

        AlertDialog(
            onDismissRequest = { editingExt = null },
            title = { Text("Pengaturan: ${ext.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Akses Situs", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        ExtensionSiteScope.entries.forEach { s ->
                            FilterChipBtn(s.label, scope == s) { scope = s }
                        }
                    }
                    if (scope == ExtensionSiteScope.SPECIFIC_DOMAINS) {
                        OutlinedTextField(value = domains, onValueChange = { domains = it }, label = { Text("Domain (pisahkan koma)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    Text("Profil Workspace", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        (listOf("Semua") + workspaces).distinct().forEach { ws ->
                            FilterChipBtn(ws, profile == ws) { profile = ws }
                        }
                    }
                    OutlinedTextField(value = shortcut, onValueChange = { shortcut = it }, label = { Text("Pintasan Keyboard") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    ToggleLine("Izinkan di Mode Penyamaran", incog) { incog = it }
                    ToggleLine("Tahan Versi / Pin Update", pinned) { pinned = it }
                    ToggleLine("Auto-Sleep saat Pasif", autoSleep) { autoSleep = it }
                    ToggleLine("Native Messaging Host", nativeMsg) { nativeMsg = it }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateExtension(
                        ext.copy(
                            siteScope = scope,
                            allowedDomains = domains.split(",").map { it.trim() }.filter { it.isNotBlank() },
                            allowInIncognito = incog,
                            assignedWorkspaceProfile = profile,
                            versionPinned = pinned,
                            shortcutKey = shortcut.trim(),
                            autoSleepWhenInactive = autoSleep,
                            nativeMessagingAllowed = nativeMsg
                        )
                    )
                    editingExt = null
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { editingExt = null }) { Text("Batal") } }
        )
    }

    if (showAuditDialog) {
        AlertDialog(
            onDismissRequest = { showAuditDialog = false },
            title = { Text("Audit Izin Ekstensi") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.extensions.filter { it.isInstalled }.forEach { e ->
                        Text("${e.name} (${e.manifest.label}):", style = MaterialTheme.typography.labelMedium)
                        Text("Izin: ${e.permissions.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        HorizontalDivider()
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAuditDialog = false }) { Text("Tutup") } }
        )
    }

    if (showConsoleDialog) {
        AlertDialog(
            onDismissRequest = { showConsoleDialog = false },
            title = { Text("Konsol Pengembang Ekstensi") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (state.consoleLogs.isEmpty()) Text("Belum ada log aktivitas ekstensi.", style = MaterialTheme.typography.bodySmall)
                    state.consoleLogs.take(20).forEach { log ->
                        Text("[${log.level}] ${log.extensionName}: ${log.message}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showConsoleDialog = false }) { Text("Tutup") } }
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Pulihkan Ekstensi (JSON)") },
            text = {
                OutlinedTextField(value = importText, onValueChange = { importText = it }, label = { Text("Tempel JSON cadangan") }, minLines = 3, maxLines = 6, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(onClick = {
                    onImportBackup(importText)
                    showImportDialog = false
                }) { Text("Pulihkan") }
            },
            dismissButton = { TextButton(onClick = { showImportDialog = false }) { Text("Batal") } }
        )
    }
}

@Composable
fun UserscriptsManagerTab(
    scripts: List<UserscriptItem>,
    onToggle: (String) -> Unit,
    onSave: (id: String?, name: String, match: String, code: String) -> Unit,
    onDelete: (String) -> Unit,
    onTestOnActiveTab: (String) -> Unit
) {
    var editing by remember { mutableStateOf<UserscriptItem?>(null) }
    var creatingNew by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Userscript Manager Bawaan", style = MaterialTheme.typography.titleSmall)
                Text("Jalankan skrip kustom ala Tampermonkey/Greasemonkey", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(onClick = { creatingNew = true }) { Text("+ Skrip Baru") }
        }

        scripts.forEach { s ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.name, style = MaterialTheme.typography.titleSmall)
                            Text("@match ${s.matchPattern}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.primary)
                        }
                        Switch(checked = s.enabled, onCheckedChange = { onToggle(s.id) })
                    }
                    // Syntax-highlighted code preview (511)
                    Text(
                        text = buildHighlightedJs(s.code.lines().take(4).joinToString("\n")),
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { editing = s }) { Text("Edit Kode") }
                        OutlinedButton(onClick = { onTestOnActiveTab(s.code) }) { Text("Uji di Tab") }
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = { onDelete(s.id) }) { Text("Hapus", color = WbDanger) }
                    }
                }
            }
        }
    }

    if (creatingNew || editing != null) {
        val target = editing
        var name by remember(target) { mutableStateOf(target?.name ?: "Skrip Kustom Baru") }
        var match by remember(target) { mutableStateOf(target?.matchPattern ?: "*://*/*") }
        var code by remember(target) {
            mutableStateOf(
                target?.code ?: "// ==UserScript==\n// @name Skrip Baru\n// @match *://*/*\ndocument.body.style.outline = '2px solid #22D3EE';"
            )
        }
        AlertDialog(
            onDismissRequest = { creatingNew = false; editing = null },
            title = { Text("Editor Userscript") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Skrip") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = match, onValueChange = { match = it }, label = { Text("Pola @match") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it },
                        label = { Text("Kode JavaScript") },
                        minLines = 5,
                        maxLines = 9,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSave(target?.id, name, match, code)
                    creatingNew = false
                    editing = null
                }) { Text("Simpan") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { onTestOnActiveTab(code) }) { Text("Jalankan") }
                    TextButton(onClick = { creatingNew = false; editing = null }) { Text("Tutup") }
                }
            }
        )
    }
}

@Composable
private fun FilterChipBtn(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.minimumInteractiveComponentSize().clickable(onClick = onClick)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun ToggleLine(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun buildHighlightedJs(code: String) = buildAnnotatedString {
    val keywords = setOf("function", "var", "let", "const", "return", "if", "for", "try", "catch", "document", "window")
    val commentColor = MaterialTheme.colorScheme.onSurfaceVariant
    val kwColor = MaterialTheme.colorScheme.primary
    val strColor = MaterialTheme.colorScheme.tertiary
    code.lines().forEachIndexed { idx, line ->
        if (idx > 0) append("\n")
        val trimmed = line.trimStart()
        if (trimmed.startsWith("//")) {
            withStyle(SpanStyle(color = commentColor)) { append(line) }
        } else {
            val tokens = line.split(Regex("(?<=\\W)|(?=\\W)"))
            tokens.forEach { tok ->
                when {
                    tok in keywords -> withStyle(SpanStyle(color = kwColor, fontWeight = FontWeight.SemiBold)) { append(tok) }
                    tok.startsWith("'") || tok.startsWith("\"") -> withStyle(SpanStyle(color = strColor)) { append(tok) }
                    else -> append(tok)
                }
            }
        }
    }
}
