package com.example.devtools.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.TouchApp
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
import androidx.compose.material3.Slider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.devtools.domain.BreakpointKind
import com.example.devtools.domain.ConsoleSeverity
import com.example.devtools.domain.CvdSimulationMode
import com.example.devtools.domain.DevToolsEngine
import com.example.devtools.domain.DevToolsUiState
import com.example.devtools.domain.ExecutionContextTarget

@Composable
fun DevToolsElementsAndStylesPanel(
    state: DevToolsUiState,
    viewModel: DevToolsViewModel,
    onRunJs: (String) -> Unit,
    onCaptureFullPage: () -> Unit,
    onCopyText: (String) -> Unit,
    onReinject: () -> Unit
) {
    val dom = state.selectedDomNode
    val codeSp = state.settings.codeFontSizeSp.sp
    var cssPropInput by remember { mutableStateOf("color") }
    var cssValInput by remember { mutableStateOf("#38bdf8") }
    var htmlEditDraft by remember(dom.outerHtml) { mutableStateOf(dom.outerHtml) }
    var showHtmlEditor by remember { mutableStateOf(false) }
    var computedFilter by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Picker, Screenshots, Scroll into View, Store temp1 (701, 753, 754, 795, 796)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Inspektur Elemen DOM & Tangkapan Presisi", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            viewModel.toggleInspectPicker()
                            onReinject()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.TouchApp, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (state.inspectPickerActive) "Picker: AKTIF" else "Pilih di Web")
                    }
                    OutlinedButton(onClick = onCaptureFullPage, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Full Screenshot")
                    }
                }
                Text("Elemen Aktif: <${dom.tagName}> ${dom.selector}", style = MaterialTheme.typography.labelLarge, fontFamily = FontFamily.Monospace)
                Text("Specificity: ${dom.specificityScore} • Font: ${dom.renderedFont}", style = MaterialTheme.typography.labelSmall)
                Text("A11y Tree: role=${dom.a11yRole} • name=\"${dom.a11yName}\"", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    FilterChip(selected = false, onClick = { onCopyText(dom.xpath) }, label = { Text("Salin XPath") })
                    FilterChip(selected = false, onClick = { onCopyText(dom.selector) }, label = { Text("Salin CSS") })
                    FilterChip(selected = false, onClick = { onCopyText(dom.jsPath) }, label = { Text("Salin JS Path") })
                    FilterChip(selected = false, onClick = { onCopyText(dom.outerHtml) }, label = { Text("Salin outerHTML") })
                    FilterChip(selected = false, onClick = { onRunJs(DevToolsEngine.SCROLL_SELECTED_INTO_VIEW_JS) }, label = { Text("Gulir ke Elemen") })
                    FilterChip(selected = false, onClick = { onRunJs(DevToolsEngine.STORE_TEMP1_JS) }, label = { Text("Simpan temp1") })
                    FilterChip(selected = false, onClick = { showHtmlEditor = !showHtmlEditor }, label = { Text("Edit as HTML") })
                    FilterChip(
                        selected = false,
                        onClick = {
                            onRunJs(DevToolsEngine.DELETE_SELECTED_NODE_JS)
                            viewModel.recordCssOrHtmlDiff(dom.selector, "Ada", "Dihapus")
                        },
                        label = { Text("Hapus Node") }
                    )
                }
                if (showHtmlEditor) {
                    OutlinedTextField(
                        value = htmlEditDraft,
                        onValueChange = { htmlEditDraft = it },
                        label = { Text("Edit as HTML") },
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(onClick = {
                        onRunJs(DevToolsEngine.editOuterHtmlScript(htmlEditDraft))
                        viewModel.recordCssOrHtmlDiff(dom.selector, "outerHTML lama", htmlEditDraft.take(60))
                        showHtmlEditor = false
                    }) { Text("Terapkan HTML ke Halaman") }
                }
            }
        }

        // Visual Box Model & Contrast Checker (703, 737, 740)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Visual Box Model & Rasio Kontras WCAG", style = MaterialTheme.typography.titleSmall)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFFF59E0B), RoundedCornerShape(8.dp))
                        .background(Color(0x22F59E0B))
                        .padding(10.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("margin: ${dom.marginSummary}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                                .border(2.dp, Color(0xFF10B981), RoundedCornerShape(6.dp))
                                .background(Color(0x2210B981))
                                .padding(8.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("padding: ${dom.paddingSummary}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                                Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(4.dp), modifier = Modifier.padding(top = 4.dp)) {
                                    Text(
                                        "Konten: ${dom.widthPx} x ${dom.heightPx} px",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Text(
                    "Rasio Kontras: ${String.format("%.2f", dom.contrastRatio)}:1 • WCAG AA: ${if (dom.wcagAA) "LOLOS" else "GAGAL"} • AAA: ${if (dom.wcagAAA) "LOLOS" else "GAGAL"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (dom.wcagAA) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
            }
        }

        // DOM Tree Child Selector (701, 793)
        if (state.domTreeNodes.isNotEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Pohon DOM Anak Utama (Klik untuk pilih)", style = MaterialTheme.typography.titleSmall)
                    state.domTreeNodes.take(10).forEach { node ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable { onRunJs(DevToolsEngine.selectDomTreeNodeScript(node.selector)) }
                                .padding(vertical = 2.dp)
                        ) {
                            Text(
                                "<${node.tagName.lowercase()}> ${if (node.idAttr.isNotBlank()) "#${node.idAttr}" else ""}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = codeSp,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.width(135.dp)
                            )
                            Text(node.textPreview, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // Live CSS Style Editor, Pseudo-States, CSS Variables & Computed Filter (702, 745, 746, 790-792)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Editor Gaya CSS Langsung & Pseudo-State", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = cssPropInput, onValueChange = { cssPropInput = it }, label = { Text("Properti") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = cssValInput, onValueChange = { cssValInput = it }, label = { Text("Nilai") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Button(
                    onClick = {
                        onRunJs(DevToolsEngine.applyCssEditScript(dom.selector, cssPropInput, cssValInput))
                        viewModel.recordCssOrHtmlDiff(dom.selector, cssPropInput, "$cssPropInput: $cssValInput")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Terapkan Gaya CSS") }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    listOf(":hover", ":active", ":focus", ":visited").forEach { ps ->
                        val active = ps in dom.lockedPseudoStates
                        FilterChip(
                            selected = active,
                            onClick = { onRunJs(DevToolsEngine.togglePseudoStateScript(ps, !active)) },
                            label = { Text(ps) }
                        )
                    }
                }

                OutlinedTextField(value = computedFilter, onValueChange = { computedFilter = it }, label = { Text("Filter Computed Styles") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                dom.computedStyles.filterKeys { computedFilter.isBlank() || it.contains(computedFilter, true) }.forEach { (k, v) ->
                    val disabled = k in state.disabledCssRules
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable {
                                viewModel.toggleDisabledCssRule(k)
                                if (!disabled) onRunJs(DevToolsEngine.applyCssEditScript(dom.selector, k, "unset"))
                            }
                    ) {
                        Text(
                            if (disabled) "✕ $k: $v (nonaktif)" else "✓ $k: $v",
                            fontFamily = FontFamily.Monospace,
                            fontSize = codeSp,
                            color = if (disabled) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                if (dom.cssVariables.isNotEmpty()) {
                    HorizontalDivider()
                    Text("Variabel CSS (--var) Terdeteksi:", style = MaterialTheme.typography.labelMedium)
                    dom.cssVariables.entries.take(8).forEach { (k, v) ->
                        Text("$k: $v", fontFamily = FontFamily.Monospace, fontSize = codeSp)
                    }
                }
                if (dom.svgSnippet.isNotBlank()) {
                    OutlinedButton(onClick = { onCopyText(dom.svgSnippet) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Salin Kode Vektor <svg>")
                    }
                }
            }
        }

        // Visual Overlays, Grid/Flex, Paint Flashing, 3D Layers, Ruler, CVD & Animations (704, 738, 739, 741-744, 776, 777)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Overlay Rendering, A11y Buta Warna & Animasi", style = MaterialTheme.typography.titleSmall)
                DevToggleRow("Overlay CSS Grid & Flexbox", state.settings.gridFlexOverlay) { c -> viewModel.updateSettings { it.copy(gridFlexOverlay = c) }; onReinject() }
                DevToggleRow("Paint Flashing Indicator (Kotak Hijau)", state.settings.paintFlashing) { c -> viewModel.updateSettings { it.copy(paintFlashing = c) }; onReinject() }
                DevToggleRow("Layer & Compositor 3D View", state.settings.layer3dView) { c -> viewModel.updateSettings { it.copy(layer3dView = c) }; onReinject() }
                DevToggleRow("Pengukur Jarak Antar Elemen / Ruler", state.settings.elementRulerActive) { c -> viewModel.updateSettings { it.copy(elementRulerActive = c) }; onReinject() }
                DevToggleRow("Tooltip Ukuran Asli Gambar <img>", state.settings.imageIntrinsicTooltip) { c -> viewModel.updateSettings { it.copy(imageIntrinsicTooltip = c) }; onReinject() }
                DevToggleRow("Overlay Core Web Vitals & FPS Meter", state.settings.coreWebVitalsOverlay) { c -> viewModel.updateSettings { it.copy(coreWebVitalsOverlay = c, fpsMeterOverlay = c) }; onReinject() }
                DevToggleRow("Jeda Semua Animasi CSS", state.settings.animationsPaused) { c -> viewModel.updateSettings { it.copy(animationsPaused = c) }; onReinject() }
                Text("Simulator Defisiensi Penglihatan Warna:", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    CvdSimulationMode.entries.forEach { m ->
                        FilterChip(
                            selected = state.settings.cvdSimulation == m,
                            onClick = { viewModel.updateSettings { it.copy(cvdSimulation = m) }; onReinject() },
                            label = { Text(m.label) }
                        )
                    }
                }
            }
        }

        // Session Diff Changes (766)
        if (state.diffChanges.isNotEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Changes Diff Viewer (${state.diffChanges.size} ubahan)", style = MaterialTheme.typography.titleSmall)
                    state.diffChanges.takeLast(6).forEach { d ->
                        Text("• ${d.target}: ${d.beforeSummary} → ${d.afterSummary}", fontFamily = FontFamily.Monospace, fontSize = codeSp)
                    }
                }
            }
        }
    }
}

@Composable
fun DevToolsConsoleAndDebuggerPanel(
    state: DevToolsUiState,
    viewModel: DevToolsViewModel,
    onRunJs: (String) -> Unit,
    onSearchGlobalSource: (String) -> Unit,
    onCopyText: (String) -> Unit,
    onReinject: () -> Unit
) {
    var jsInput by remember { mutableStateOf("") }
    var liveExprInput by remember { mutableStateOf("") }
    var snippetTitle by remember { mutableStateOf("") }
    var bpTarget by remember { mutableStateOf("") }
    var bpKind by remember { mutableStateOf(BreakpointKind.DOM_MUTATION) }
    var sourceQuery by remember { mutableStateOf(state.sourceSearchQuery) }
    var minifyRawInput by remember { mutableStateOf("") }
    val codeSp = state.settings.codeFontSizeSp.sp

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Console Live Expressions (706) & Execution Context (768)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Konsol Interaktif & Live Expressions", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    ExecutionContextTarget.entries.forEach { ctx ->
                        FilterChip(
                            selected = state.consoleContext == ctx,
                            onClick = { viewModel.setConsoleContext(ctx) },
                            label = { Text(ctx.label) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = liveExprInput, onValueChange = { liveExprInput = it }, label = { Text("Ekspresi Live (mis: window.scrollY)") }, singleLine = true, modifier = Modifier.weight(1f))
                    Button(onClick = {
                        viewModel.addLiveExpression(liveExprInput)
                        liveExprInput = ""
                        onReinject()
                    }) { Icon(Icons.Filled.Add, contentDescription = "Pin Ekspresi") }
                }
                state.liveExpressions.forEach { expr ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${expr.expression} → ${expr.lastValue}", fontFamily = FontFamily.Monospace, fontSize = codeSp, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                        IconButton(onClick = { viewModel.removeLiveExpression(expr.id); onReinject() }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Hapus")
                        }
                    }
                }

                // Filters (774, 775)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    ConsoleSeverity.entries.forEach { sev ->
                        FilterChip(
                            selected = state.consoleFilter == sev,
                            onClick = { viewModel.setConsoleFilter(sev, state.consoleRegexFilter) },
                            label = { Text(sev.label) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = state.consoleRegexFilter,
                        onValueChange = { viewModel.setConsoleFilter(state.consoleFilter, it) },
                        label = { Text("Filter Teks / Regex Konsol") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { viewModel.clearConsole() }) { Text("Bersihkan") }
                }

                // Log Feed
                val filteredLogs = state.consoleLogs.filter { entry ->
                    (state.consoleFilter == ConsoleSeverity.ALL || entry.severity == state.consoleFilter) &&
                        (state.consoleRegexFilter.isBlank() || entry.message.contains(state.consoleRegexFilter, true))
                }
                Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFF0B1120), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (filteredLogs.isEmpty()) {
                            Text(">> Konsol siap. Ketik perintah JavaScript di bawah.", color = Color(0xFF94A3B8), fontFamily = FontFamily.Monospace, fontSize = codeSp)
                        }
                        filteredLogs.takeLast(14).forEach { log ->
                            val col = when (log.severity) {
                                ConsoleSeverity.ERROR -> Color(0xFFF87171)
                                ConsoleSeverity.WARN -> Color(0xFFFBBF24)
                                ConsoleSeverity.INFO -> Color(0xFF38BDF8)
                                else -> Color(0xFFE2E8F0)
                            }
                            Text("[${log.severity.name}] ${log.message}", color = col, fontFamily = FontFamily.Monospace, fontSize = codeSp)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = jsInput, onValueChange = { jsInput = it }, label = { Text("> Jalankan JS di Tab...") }, modifier = Modifier.weight(1f))
                    Button(onClick = {
                        if (jsInput.isNotBlank()) {
                            onRunJs(jsInput)
                            jsInput = ""
                        }
                    }) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = "Jalankan")
                    }
                }
            }
        }

        // JS Breakpoints & Wasm Debugger (714-716, 758)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.BugReport, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("JS Breakpoint, DOM Mutation & Wasm WAT", style = MaterialTheme.typography.titleSmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BreakpointKind.entries.forEach { k ->
                        FilterChip(selected = bpKind == k, onClick = { bpKind = k }, label = { Text(k.label) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = bpTarget, onValueChange = { bpTarget = it }, label = { Text("Selektor DOM / Kondisi JS") }, singleLine = true, modifier = Modifier.weight(1f))
                    Button(onClick = {
                        viewModel.addBreakpoint(bpTarget, bpKind, "")
                        bpTarget = ""
                        onReinject()
                    }) { Text("Pasang") }
                }
                state.breakpoints.forEach { bp ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${bp.kind.label}: ${bp.target}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Switch(checked = bp.enabled, onCheckedChange = { viewModel.toggleBreakpoint(bp.id); onReinject() })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { viewModel.setDebuggerStepState("Step Over → L42") }, modifier = Modifier.weight(1f)) { Text("Step Over") }
                    OutlinedButton(onClick = { viewModel.setDebuggerStepState("Step Into → fn()") }, modifier = Modifier.weight(1f)) { Text("Step Into") }
                    OutlinedButton(onClick = { viewModel.setDebuggerStepState(null) }, modifier = Modifier.weight(1f)) { Text("Resume") }
                }
                state.debuggerPausedLine?.let {
                    Text("Status Debugger: $it", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
                Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFF0F172A), modifier = Modifier.fillMaxWidth()) {
                    Text("WebAssembly (.wat) Preview:\n${state.wasmWatPreview}", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = Color(0xFFA5F3FC), modifier = Modifier.padding(8.dp))
                }
            }
        }

        // Code Snippets & Pretty-Print & Global Source Search (718, 752, 769)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Code Snippets, Pretty-Print & Cari Sumber", style = MaterialTheme.typography.titleSmall)
                state.snippets.forEach { s ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.title, style = MaterialTheme.typography.labelLarge)
                            Text(s.code, fontFamily = FontFamily.Monospace, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { onRunJs(s.code) }) { Icon(Icons.Filled.PlayArrow, contentDescription = "Jalankan Snippet") }
                        IconButton(onClick = { viewModel.deleteSnippet(s.id) }) { Icon(Icons.Filled.Delete, contentDescription = "Hapus") }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = snippetTitle, onValueChange = { snippetTitle = it }, label = { Text("Judul Snippet Baru") }, singleLine = true, modifier = Modifier.weight(1f))
                    Button(onClick = {
                        viewModel.addSnippet(snippetTitle, jsInput.ifBlank { "document.title" })
                        snippetTitle = ""
                    }) { Text("Simpan") }
                }
                HorizontalDivider()
                OutlinedTextField(value = minifyRawInput, onValueChange = { minifyRawInput = it }, label = { Text("Pretty-Print Kode Minified JS/CSS") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                if (minifyRawInput.isNotBlank()) {
                    Button(onClick = { onCopyText(DevToolsEngine.prettyPrintCode(minifyRawInput)) }) {
                        Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Format & Salin Kode Rapi")
                    }
                }
                HorizontalDivider()
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = sourceQuery, onValueChange = { sourceQuery = it }, label = { Text("Global Source Search (HTML/JS/CSS)") }, singleLine = true, modifier = Modifier.weight(1f))
                    IconButton(onClick = { onSearchGlobalSource(sourceQuery) }) { Icon(Icons.Filled.Search, contentDescription = "Cari") }
                }
                state.sourceSearchResults.take(8).forEach { hit ->
                    Text(hit, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
fun DevToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
