package com.example.scriptpro.presentation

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.scriptpro.domain.DEFAULT_SAMPLE_USERSCRIPT
import com.example.scriptpro.domain.RunAtTiming
import com.example.scriptpro.domain.ScriptProEngine
import com.example.scriptpro.domain.ScriptProUiState
import com.example.scriptpro.domain.StyleScopeMode
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WbDanger
import com.example.ui.theme.WbSuccess
import com.example.ui.theme.WbWarning

private val SCRIPT_TABS = listOf("Skrip", "Gaya", "Otomasi", "Aturan", "Diagnostik")

@Composable
fun ScriptProHubSheetContent(
    state: ScriptProUiState,
    initialTab: Int = 0,
    activeTabId: String,
    activeUrl: String,
    activeTitle: String,
    vm: ScriptProViewModel,
    onInjectActivePage: () -> Unit,
    onActivateElementZapper: () -> Unit,
    onRunTableScraper: () -> Unit,
    onRunMacroJs: (js: String, label: String) -> Unit,
    onPickPackageZip: () -> Unit,
    onExportText: (filename: String, content: String) -> Unit,
    onCopyText: (String) -> Unit,
    onClose: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, SCRIPT_TABS.lastIndex)) }
    val cs = MaterialTheme.colorScheme
    val host = remember(activeUrl) { ScriptProEngine.extractHost(activeUrl).ifBlank { "Halaman Internal" } }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 680.dp)
            .background(cs.surface)
    ) {
        // Minimal editorial header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Skrip & Otomasi",
                    fontFamily = DisplayFontFamily,
                    style = MaterialTheme.typography.headlineMedium,
                    color = cs.onSurface
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (state.settings.safeModeDisableAll) "MODE AMAN AKTIF · $host"
                    else "${state.userscripts.count { it.enabled }} SKRIP · ${state.userstyles.count { it.enabled }} GAYA · $host",
                    fontFamily = MonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (state.settings.safeModeDisableAll) WbWarning else cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("script_pro_close_button")
            ) {
                Icon(Icons.Filled.Close, contentDescription = "Tutup panel skrip", tint = cs.onSurfaceVariant)
            }
        }

        // Status banner if present
        if (state.statusMessage.isNotBlank()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 10.dp),
                shape = RoundedCornerShape(10.dp),
                color = cs.surfaceContainerLow,
                border = BorderStroke(0.75.dp, cs.outlineVariant)
            ) {
                Text(
                    text = state.statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        // Underline navigation strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SCRIPT_TABS.forEachIndexed { idx, label ->
                val active = idx == selectedTab
                Column(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { selectedTab = idx }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("script_tab_$idx"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (active) cs.onSurface else cs.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height(2.dp)
                            .background(if (active) cs.primary else androidx.compose.ui.graphics.Color.Transparent)
                    )
                }
            }
        }
        HorizontalDivider(thickness = 0.75.dp, color = cs.outlineVariant)

        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> item {
                    UserscriptsTabSection(
                        state = state,
                        activeTabId = activeTabId,
                        vm = vm,
                        onInjectActivePage = onInjectActivePage
                    )
                }
                1 -> item {
                    UserstylesAndZapperTabSection(
                        state = state,
                        activeHost = host,
                        vm = vm,
                        onActivateElementZapper = onActivateElementZapper,
                        onApplyNow = onInjectActivePage
                    )
                }
                2 -> item {
                    AutomationTabSection(
                        state = state,
                        activeUrl = activeUrl,
                        activeTitle = activeTitle,
                        activeHost = host,
                        vm = vm,
                        onRunTableScraper = onRunTableScraper,
                        onRunMacroJs = onRunMacroJs,
                        onExportText = onExportText,
                        onCopyText = onCopyText
                    )
                }
                3 -> item {
                    RulesAndProfilesTabSection(state = state, vm = vm)
                }
                else -> item {
                    DiagnosticsTabSection(
                        state = state,
                        vm = vm,
                        onPickPackageZip = onPickPackageZip,
                        onExportText = onExportText
                    )
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun UserscriptsTabSection(
    state: ScriptProUiState,
    activeTabId: String,
    vm: ScriptProViewModel,
    onInjectActivePage: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var showEditor by remember { mutableStateOf(false) }
    var draftSource by remember { mutableStateOf(DEFAULT_SAMPLE_USERSCRIPT) }
    var draftUpdateUrl by remember { mutableStateOf("") }
    var draftSri by remember { mutableStateOf("") }
    var draftRunAt by remember { mutableStateOf(RunAtTiming.DOCUMENT_END) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Safe mode + primary actions
        HairlineCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Mode Aman", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                    Text(
                        "Matikan sementara semua skrip & gaya di halaman",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
                Switch(
                    checked = state.settings.safeModeDisableAll,
                    onCheckedChange = { checked ->
                        vm.updateSettings { it.copy(safeModeDisableAll = checked) }
                        vm.addLog("policy", "INFO", if (checked) "Mode Aman diaktifkan." else "Mode Aman dinonaktifkan.")
                    },
                    modifier = Modifier.testTag("script_safe_mode_switch")
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onInjectActivePage,
                    enabled = !state.settings.safeModeDisableAll,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("script_inject_page_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Terapkan ke Tab")
                }
                OutlinedButton(
                    onClick = { showEditor = !showEditor },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.8.dp, cs.outlineVariant),
                    modifier = Modifier.testTag("script_toggle_editor_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (showEditor) "Tutup" else "Skrip Baru")
                }
            }
        }

        if (showEditor) {
            HairlineCard {
                MicroLabel("EDITOR USERSCRIPT (.USER.JS)")
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = draftSource,
                    onValueChange = { draftSource = it },
                    label = { Text("Kode skrip & header ==UserScript==") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 140.dp)
                        .testTag("script_source_input"),
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily)
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RunAtTiming.entries.forEach { timing ->
                        val active = timing == draftRunAt
                        SelectableHairlineChip(
                            label = timing.value,
                            selected = active,
                            onClick = { draftRunAt = timing }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = draftUpdateUrl,
                    onValueChange = { draftUpdateUrl = it },
                    label = { Text("@updateURL (opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = draftSri,
                    onValueChange = { draftSri = it },
                    label = { Text("Pin SHA-256 / SRI (opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                state.lastValidation?.let { res ->
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (res.valid) "Valid · SHA-256: ${res.sha256Hex.take(16)}…"
                        else res.errors.joinToString("\n"),
                        fontFamily = MonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (res.valid) WbSuccess else WbDanger
                    )
                    if (res.warnings.isNotEmpty()) {
                        Text(
                            text = res.warnings.joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = WbWarning
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { vm.validateUserscript(draftSource) },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(0.8.dp, cs.outlineVariant),
                        modifier = Modifier.weight(1f)
                    ) { Text("Validasi") }
                    Button(
                        onClick = {
                            vm.saveNewUserscript(draftSource, draftRunAt, draftUpdateUrl, draftSri)
                            showEditor = false
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("script_save_button")
                    ) { Text("Simpan") }
                }
            }
        }

        MicroLabel("USERSCRIPT TERPASANG (${state.userscripts.size})")
        if (state.userscripts.isEmpty()) {
            EmptyHairlineState("Belum ada userscript terpasang.")
        } else {
            state.userscripts.forEach { sc ->
                val disabledOnTab = activeTabId in sc.disabledTabIds
                HairlineCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sc.name, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                            Text(
                                "v${sc.version} · ${sc.runAt.value} · ${sc.matches.joinToString(", ")}",
                                fontFamily = MonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (sc.description.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(sc.description, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            }
                            if (sc.lastUpdateStatus.isNotBlank()) {
                                Text(sc.lastUpdateStatus, style = MaterialTheme.typography.labelSmall, color = cs.secondary)
                            }
                        }
                        Switch(
                            checked = sc.enabled,
                            onCheckedChange = { vm.toggleUserscript(sc.id) }
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "SHA-256 ${sc.sha256Hex.take(14)}… · ${if (sc.isolatedWorld) "Isolated World" else "Page World"}",
                        fontFamily = MonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { vm.toggleUserscriptForTab(sc.id, activeTabId) }) {
                            Text(if (disabledOnTab) "Aktifkan di Tab" else "Jeda di Tab Ini")
                        }
                        if (sc.updateUrl.isNotBlank()) {
                            IconButton(onClick = { vm.checkScriptUpdate(sc.id) }) {
                                Icon(Icons.Filled.Refresh, contentDescription = "Periksa pembaruan skrip", modifier = Modifier.size(18.dp))
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = { vm.deleteUserscript(sc.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Hapus skrip", tint = WbDanger, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UserstylesAndZapperTabSection(
    state: ScriptProUiState,
    activeHost: String,
    vm: ScriptProViewModel,
    onActivateElementZapper: () -> Unit,
    onApplyNow: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var styleName by remember { mutableStateOf("") }
    var styleScope by remember { mutableStateOf(activeHost.takeIf { it != "Halaman Internal" } ?: "*") }
    var scopeMode by remember { mutableStateOf(StyleScopeMode.DOMAIN) }
    var styleCss by remember { mutableStateOf("/* @var bg #F7F7F4 */\nbody { letter-spacing: 0.01em; }") }
    var useImportant by remember { mutableStateOf(true) }
    var zapSelector by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Element Zapper
        HairlineCard {
            MicroLabel("PEMILIH ELEMEN VISUAL")
            Spacer(Modifier.height(6.dp))
            Text(
                "Sembunyikan banner, popup, atau blok halaman tertentu secara permanen.",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onActivateElementZapper,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("script_zapper_button")
                ) { Text("Mulai Zapper") }
                OutlinedButton(
                    onClick = { vm.undoLastElementHide() },
                    enabled = state.undoHideStack.isNotEmpty(),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.8.dp, cs.outlineVariant)
                ) {
                    Icon(Icons.Filled.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Undo")
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = zapSelector,
                    onValueChange = { zapSelector = it },
                    label = { Text("Selektor CSS manual (mis. .promo-banner)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = {
                        vm.addHiddenSelector(activeHost.ifBlank { "*" }, zapSelector)
                        zapSelector = ""
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.8.dp, cs.outlineVariant)
                ) { Text("Simpan") }
            }
            if (state.elementHideRules.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                state.elementHideRules.take(8).forEach { hr ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${hr.domain} · ${hr.selector}",
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurface,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        IconButton(onClick = { vm.deleteHideRule(hr.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Hapus aturan sembunyi", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // Userstyle composer
        HairlineCard {
            MicroLabel("GAYA KUSTOM (.USER.CSS)")
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = styleName,
                onValueChange = { styleName = it },
                label = { Text("Nama gaya") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = styleScope,
                onValueChange = { styleScope = it },
                label = { Text("Pola situs") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StyleScopeMode.entries.forEach { mode ->
                    SelectableHairlineChip(
                        label = mode.label,
                        selected = mode == scopeMode,
                        onClick = { scopeMode = mode }
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = styleCss,
                onValueChange = { styleCss = it },
                label = { Text("CSS (dukung /* @var nama nilai */)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 96.dp),
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Tambahkan !important otomatis", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                Switch(checked = useImportant, onCheckedChange = { useImportant = it })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        vm.addUserstyle(styleName, styleScope, scopeMode, styleCss, useImportant)
                        styleName = ""
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) { Text("Tambah Gaya") }
                OutlinedButton(
                    onClick = onApplyNow,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.8.dp, cs.outlineVariant)
                ) { Text("Muat Ulang CSS") }
            }
        }

        state.userstyles.forEach { st ->
            HairlineCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(st.name, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                        Text(
                            "${st.scopeMode.label}: ${st.scopePattern} · ${if (st.overrideImportant) "!important" else "normal"}",
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                    Switch(checked = st.enabled, onCheckedChange = { vm.toggleUserstyle(st.id) })
                }
                if (st.variables.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        st.variables.entries.joinToString("  ") { "--${it.key}: ${it.value}" },
                        fontFamily = MonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.secondary
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { vm.updateUserstyle(st.id, important = !st.overrideImportant) }) {
                        Text(if (st.overrideImportant) "Matikan !important" else "Paksa !important")
                    }
                    IconButton(onClick = { vm.deleteUserstyle(st.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Hapus gaya", tint = WbDanger, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
internal fun HairlineCard(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = cs.surfaceContainerLowest,
        border = BorderStroke(0.8.dp, cs.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), content = content)
    }
}

@Composable
internal fun MicroLabel(text: String) {
    Text(
        text = text,
        fontFamily = MonoFontFamily,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
internal fun EmptyHairlineState(text: String) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(0.75.dp, cs.outlineVariant)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant,
            modifier = Modifier.padding(14.dp)
        )
    }
}

@Composable
internal fun SelectableHairlineChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (selected) cs.primary else cs.surfaceContainerLow,
        border = BorderStroke(0.75.dp, if (selected) cs.primary else cs.outlineVariant),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            fontFamily = MonoFontFamily,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) cs.onPrimary else cs.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        )
    }
}
