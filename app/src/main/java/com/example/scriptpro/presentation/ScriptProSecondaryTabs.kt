package com.example.scriptpro.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.scriptpro.domain.HeaderRuleAction
import com.example.scriptpro.domain.MacroActionType
import com.example.scriptpro.domain.MacroStep
import com.example.scriptpro.domain.ScriptProEngine
import com.example.scriptpro.domain.ScriptProUiState
import com.example.scriptpro.domain.TabFormatMode
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WbDanger
import com.example.ui.theme.WbSuccess
import com.example.ui.theme.WbWarning
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun AutomationTabSection(
    state: ScriptProUiState,
    activeUrl: String,
    activeTitle: String,
    activeHost: String,
    vm: ScriptProViewModel,
    onRunTableScraper: () -> Unit,
    onRunMacroJs: (js: String, label: String) -> Unit,
    onExportText: (filename: String, content: String) -> Unit,
    onCopyText: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var macroName by remember { mutableStateOf("") }
    var macroSelector by remember { mutableStateOf("button") }
    var macroValue by remember { mutableStateOf("{tanggal}") }
    var macroAction by remember { mutableStateOf(MacroActionType.CLICK) }
    var macroLoops by remember { mutableIntStateOf(1) }
    var formatMode by remember { mutableStateOf(TabFormatMode.MARKDOWN) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Macro builder
        HairlineCard {
            MicroLabel("PEMBUAT MAKRO DETERMINISTIK")
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = macroName,
                onValueChange = { macroName = it },
                label = { Text("Nama makro") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MacroActionType.entries.forEach { act ->
                    SelectableHairlineChip(act.label, act == macroAction) { macroAction = act }
                }
            }
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = macroSelector,
                onValueChange = { macroSelector = it },
                label = { Text("Selektor CSS target") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = macroValue,
                onValueChange = { macroValue = it },
                label = { Text("Nilai ({tanggal}, {clipboard}, {domain})") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Putaran:", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                listOf(1, 2, 3, 5).forEach { count ->
                    SelectableHairlineChip("${count}x", macroLoops == count) { macroLoops = count }
                }
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    val step = MacroStep(ScriptProEngine.newId("ms"), macroAction, macroSelector, macroValue, 250)
                    vm.addMacro(macroName, listOf(step), 1.0f, macroLoops)
                    macroName = ""
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("script_add_macro_button")
            ) { Text("Simpan Makro") }
        }

        // Macro list
        state.macros.forEach { macro ->
            HairlineCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(macro.name, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                        Text(
                            "${macro.steps.size} langkah · ${macro.loopCount}x · ${macro.speedMultiplier}x",
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = {
                        val js = ScriptProEngine.buildMacroPlaybackJs(macro, activeHost, "")
                        onRunMacroJs(js, macro.name)
                    }) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = "Jalankan makro", tint = cs.primary)
                    }
                    IconButton(onClick = {
                        onExportText("makro_${macro.id}.json", ScriptProEngine.exportMacroAsJson(macro))
                    }) {
                        Icon(Icons.Filled.Download, contentDescription = "Ekspor makro JSON", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { vm.deleteMacro(macro.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Hapus makro", tint = WbDanger, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Table scraper
        HairlineCard {
            MicroLabel("EKSTRAKTOR TABEL KE CSV")
            Spacer(Modifier.height(6.dp))
            Text(
                "Tarik isi tabel HTML pertama dari halaman aktif menjadi format CSV.",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onRunTableScraper,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("script_scrape_table_button")
                ) { Text("Ekstrak Tabel") }
                if (state.lastScrapedOutput.isNotBlank()) {
                    OutlinedButton(
                        onClick = { onExportText("tabel_wbroser.csv", state.lastScrapedOutput) },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(0.8.dp, cs.outlineVariant)
                    ) { Text("Ekspor CSV") }
                }
            }
            if (state.lastScrapedOutput.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = state.lastScrapedOutput.take(360),
                    fontFamily = MonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
            }
        }

        // Tab formatter
        HairlineCard {
            MicroLabel("PEMFORMAT TAUTAN TAB")
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TabFormatMode.entries.forEach { mode ->
                    SelectableHairlineChip(mode.label, mode == formatMode) {
                        formatMode = mode
                        vm.formatActiveTab(activeTitle, activeUrl, mode)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            val preview = state.lastFormattedTabText.ifBlank {
                ScriptProEngine.formatTabText(activeTitle.ifBlank { activeHost }, activeUrl, formatMode)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = preview,
                    fontFamily = MonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                IconButton(onClick = { onCopyText(preview) }) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = "Salin tautan terformat", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
internal fun RulesAndProfilesTabSection(
    state: ScriptProUiState,
    vm: ScriptProViewModel
) {
    val cs = MaterialTheme.colorScheme
    var rdName by remember { mutableStateOf("") }
    var rdRegex by remember { mutableStateOf("") }
    var rdReplace by remember { mutableStateOf("") }
    var hdDomain by remember { mutableStateOf("*") }
    var hdName by remember { mutableStateOf("") }
    var hdVal by remember { mutableStateOf("") }
    var hdAction by remember { mutableStateOf(HeaderRuleAction.SET) }
    var ckDomain by remember { mutableStateOf("") }
    var ckKeep by remember { mutableStateOf("session,auth") }
    var blockInput by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Extension Group Profiles
        HairlineCard {
            MicroLabel("PROFIL GRUP EKSTENSI")
            Spacer(Modifier.height(6.dp))
            state.profiles.forEach { p ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(p.name, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                        Text(p.description, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                    Switch(checked = p.active, onCheckedChange = { vm.toggleProfile(p.id) })
                }
            }
        }

        // Redirect Rules
        HairlineCard {
            MicroLabel("ATURAN PENGALIHAN REGEX")
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = rdName, onValueChange = { rdName = it }, label = { Text("Nama aturan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(value = rdRegex, onValueChange = { rdRegex = it }, label = { Text("Pola Regex") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(value = rdReplace, onValueChange = { rdReplace = it }, label = { Text("Pengganti") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    vm.addRedirectRule(rdName, rdRegex, rdReplace)
                    rdName = ""; rdRegex = ""; rdReplace = ""
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Tambah Pengalihan") }
            Spacer(Modifier.height(6.dp))
            state.redirectRules.forEach { r ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(r.name, style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
                        Text(r.regexPattern, fontFamily = MonoFontFamily, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Switch(checked = r.enabled, onCheckedChange = { vm.toggleRedirectRule(r.id) })
                    IconButton(onClick = { vm.deleteRedirectRule(r.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Hapus aturan pengalihan", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Header & Cookie Rules
        HairlineCard {
            MicroLabel("ATURAN HEADER HTTP")
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                HeaderRuleAction.entries.forEach { a ->
                    SelectableHairlineChip(a.label, a == hdAction) { hdAction = a }
                }
            }
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(value = hdDomain, onValueChange = { hdDomain = it }, label = { Text("Domain") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(value = hdName, onValueChange = { hdName = it }, label = { Text("Nama Header") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            if (hdAction == HeaderRuleAction.SET) {
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = hdVal, onValueChange = { hdVal = it }, label = { Text("Nilai Header") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    vm.addHeaderRule(hdDomain, hdName, hdVal, hdAction)
                    hdName = ""; hdVal = ""
                },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(0.8.dp, cs.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Simpan Aturan Header") }
            state.headerRules.forEach { h ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${h.action.label} ${h.headerName} @ ${h.domain}", fontFamily = MonoFontFamily, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Switch(checked = h.enabled, onCheckedChange = { vm.toggleHeaderRule(h.id) })
                    IconButton(onClick = { vm.deleteHeaderRule(h.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Hapus header", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        HairlineCard {
            MicroLabel("PEMBERSIH COOKIE OTOMATIS")
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(value = ckDomain, onValueChange = { ckDomain = it }, label = { Text("Domain") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(value = ckKeep, onValueChange = { ckKeep = it }, label = { Text("Nama cookie dipertahankan (CSV)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    vm.addCookieRule(ckDomain, ckKeep)
                    ckDomain = ""
                },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(0.8.dp, cs.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Tambah Aturan Cookie") }
            state.cookieRules.forEach { c ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${c.domain} · simpan: ${c.keepNamesCsv}", fontFamily = MonoFontFamily, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Switch(checked = c.enabled, onCheckedChange = { vm.toggleCookieRule(c.id) })
                    IconButton(onClick = { vm.deleteCookieRule(c.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Hapus aturan cookie", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Security Policy & Blocklist
        HairlineCard {
            MicroLabel("KEBIJAKAN KEAMANAN & DAFTAR BLOKIR")
            Spacer(Modifier.height(6.dp))
            ToggleRow("Nonaktifkan di tab privat", state.settings.disabledInPrivateDefault) { v ->
                vm.updateSettings { it.copy(disabledInPrivateDefault = v) }
            }
            ToggleRow("Jeda saat penghemat baterai", state.settings.pauseOnBatterySaver) { v ->
                vm.updateSettings { it.copy(pauseOnBatterySaver = v) }
            }
            ToggleRow("Penjaga sumber daya web", state.settings.webAccessibleGuard) { v ->
                vm.updateSettings { it.copy(webAccessibleGuard = v) }
            }
            ToggleRow("Tunda refresh saat mengetik", state.settings.autoRefreshPauseOnInput) { v ->
                vm.updateSettings { it.copy(autoRefreshPauseOnInput = v) }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = blockInput,
                    onValueChange = { blockInput = it },
                    label = { Text("Tambah pola blokir") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = { vm.addBlocklistPattern(blockInput); blockInput = "" },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.8.dp, cs.outlineVariant)
                ) { Text("Blokir") }
            }
            Spacer(Modifier.height(6.dp))
            state.settings.blocklistPatterns.forEach { pat ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(pat, fontFamily = MonoFontFamily, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f))
                    IconButton(onClick = { vm.removeBlocklistPattern(pat) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Hapus pola blokir", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
internal fun DiagnosticsTabSection(
    state: ScriptProUiState,
    vm: ScriptProViewModel,
    onPickPackageZip: () -> Unit,
    onExportText: (filename: String, content: String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val fmt = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Package Inspector
        HairlineCard {
            MicroLabel("INSPEKTUR PAKET LOKAL (ZIP · CRX · XPI)")
            Spacer(Modifier.height(6.dp))
            Text(
                "Periksa manifest.json, izin, jumlah berkas, hash SHA-256, dan proteksi path traversal tanpa mengekstrak.",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onPickPackageZip,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("script_inspect_zip_button")
            ) {
                Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Pilih Paket Lokal")
            }
            state.lastPackageReport?.let { rep ->
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(thickness = 0.75.dp, color = cs.outlineVariant)
                Spacer(Modifier.height(8.dp))
                Text("${rep.manifestName} v${rep.manifestVersion}", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                Text(
                    "SHA-256: ${rep.sha256Hex.take(24)}… · ${rep.files.size} berkas",
                    fontFamily = MonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
                Text(
                    if (rep.traversalBlocked) "Peringatan: path traversal diblokir" else "Status struktur arsip: aman",
                    fontFamily = MonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (rep.traversalBlocked) WbDanger else WbSuccess
                )
                if (rep.permissions.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text("Izin: ${rep.permissions.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
            }
        }

        // Dev mode & export
        HairlineCard {
            ToggleRow("Mode Pengembang", state.settings.developerMode) { v ->
                vm.updateSettings { it.copy(developerMode = v) }
            }
            ToggleRow("Enkripsi penyimpanan skrip", state.settings.encryptStorageOption) { v ->
                vm.updateSettings { it.copy(encryptStorageOption = v) }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Batas waktu eksekusi: ${state.settings.executionTimeLimitMs} ms · Auto nonaktif: ${state.settings.autoDisableUnusedDays} hari",
                fontFamily = MonoFontFamily,
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { onExportText("wbroser_script_diagnostics.json", vm.exportDiagnosticsReport()) },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(0.8.dp, cs.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Ekspor Diagnostik JSON")
            }
        }

        // Background log stream
        HairlineCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MicroLabel("ALIRAN LOG LATAR BELAKANG (${state.logs.size})")
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { vm.clearLogs() }) { Text("Bersihkan") }
            }
            if (state.logs.isEmpty()) {
                Text("Belum ada aktivitas log.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            } else {
                state.logs.take(30).forEach { entry ->
                    val color = when (entry.level) {
                        "WARN" -> WbWarning
                        "ERROR" -> WbDanger
                        else -> cs.onSurfaceVariant
                    }
                    Text(
                        text = "${fmt.format(Date(entry.timestampMs))} [${entry.source}] ${entry.message}",
                        fontFamily = MonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = color,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
