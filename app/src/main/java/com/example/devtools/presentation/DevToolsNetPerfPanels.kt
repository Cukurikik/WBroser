package com.example.devtools.presentation

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.devtools.domain.DevToolsEngine
import com.example.devtools.domain.DevToolsUiState
import com.example.devtools.domain.NetworkLogEntry
import com.example.devtools.domain.NetworkThrottleProfile

@Composable
fun DevToolsNetworkAndApiPanel(
    state: DevToolsUiState,
    currentUrl: String,
    viewModel: DevToolsViewModel,
    onImportHarFile: () -> Unit,
    onCopyText: (String) -> Unit,
    onReinject: () -> Unit
) {
    var blockInput by remember { mutableStateOf("") }
    var mockPat by remember { mutableStateOf("/api/") }
    var mockBody by remember { mutableStateOf("{\"ok\":true,\"data\":[]}") }
    var hdrName by remember { mutableStateOf("X-Debug-Mode") }
    var hdrVal by remember { mutableStateOf("true") }
    var overrideCode by remember { mutableStateOf("body { outline: 2px solid #0ea5e9; }") }
    var selectedLog by remember { mutableStateOf<NetworkLogEntry?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Throttling, Disable Cache, Preserve Log, HAR Import/Export (709, 712, 762, 763)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Throttling Jaringan, HAR & Cache", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    NetworkThrottleProfile.entries.forEach { p ->
                        FilterChip(
                            selected = state.networkThrottle == p,
                            onClick = { viewModel.setNetworkThrottle(p); onReinject() },
                            label = { Text(p.label) }
                        )
                    }
                }
                DevToggleRow("Disable Cache Saat DevTools Terbuka", state.settings.disableCacheWhileOpen) { c ->
                    viewModel.updateSettings { it.copy(disableCacheWhileOpen = c) }
                }
                DevToggleRow("Preserve Log Saat Navigasi", state.settings.preserveLogOnNav) { c ->
                    viewModel.updateSettings { it.copy(preserveLogOnNav = c) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { onCopyText(DevToolsEngine.buildHarJson(currentUrl, state.networkLogs)) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Ekspor HAR")
                    }
                    OutlinedButton(onClick = onImportHarFile, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Impor .har")
                    }
                    TextButton(onClick = { viewModel.clearNetworkLogs() }) { Text("Reset") }
                }
            }
        }

        // Network Monitor + Waterfall + cURL/Fetch + Payload + Protocol (707, 708, 711, 757, 770, 772, 773)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Monitor Jaringan & Waterfall (${state.networkLogs.size} Permintaan)", style = MaterialTheme.typography.titleSmall)
                if (state.networkLogs.isEmpty()) {
                    Text("Belum ada permintaan terekam. Muat ulang halaman atau buka tautan baru.", style = MaterialTheme.typography.bodySmall)
                }
                state.networkLogs.takeLast(12).reversed().forEach { log ->
                    val statusCol = if (log.statusCode in 200..299) Color(0xFF10B981) else Color(0xFFF43F5E)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedLog = log }
                    ) {
                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("${log.statusCode}", color = statusCol, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                Spacer(Modifier.width(6.dp))
                                Text("${log.method} [${log.protocol}]", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                if (log.isGraphQl) {
                                    Text(" • GraphQL", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                                }
                                Spacer(Modifier.weight(1f))
                                Text("${log.durationMs}ms", style = MaterialTheme.typography.labelSmall)
                            }
                            Text(log.url, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            // Waterfall Timing Bar (DNS + SSL + TTFB + DL)
                            val tot = (log.dnsMs + log.sslMs + log.ttfbMs + log.downloadMs).coerceAtLeast(1).toFloat()
                            Row(modifier = Modifier.fillMaxWidth().height(5.dp)) {
                                Box(Modifier.weight((log.dnsMs / tot).coerceAtLeast(0.05f)).height(5.dp).background(Color(0xFF38BDF8)))
                                Box(Modifier.weight((log.sslMs / tot).coerceAtLeast(0.05f)).height(5.dp).background(Color(0xFFA855F7)))
                                Box(Modifier.weight((log.ttfbMs / tot).coerceAtLeast(0.05f)).height(5.dp).background(Color(0xFF10B981)))
                                Box(Modifier.weight((log.downloadMs / tot).coerceAtLeast(0.05f)).height(5.dp).background(Color(0xFFF59E0B)))
                            }
                        }
                    }
                }
                selectedLog?.let { sLog ->
                    HorizontalDivider()
                    Text("Detail: ${sLog.method} ${sLog.url} (Initiator: ${sLog.initiatorStack})", style = MaterialTheme.typography.labelSmall)
                    if (sLog.payloadPreview.isNotBlank()) {
                        Text("Payload: ${sLog.payloadPreview}", fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onCopyText(DevToolsEngine.buildCurlCommand(sLog)) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Salin cURL")
                        }
                        OutlinedButton(onClick = { onCopyText(DevToolsEngine.buildFetchCommand(sLog)) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Salin fetch()")
                        }
                    }
                }
            }
        }

        // Request Blocker, Header Override, API Mock, Local Overrides & WebSocket Inspector (710, 713, 719, 755, 756)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Blokir URL, Mock JSON, Header Override & Local CSS/JS", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = blockInput, onValueChange = { blockInput = it }, label = { Text("Blokir Pola URL") }, singleLine = true, modifier = Modifier.weight(1f))
                    Button(onClick = { viewModel.addBlockedPattern(blockInput); blockInput = ""; onReinject() }) {
                        Icon(Icons.Filled.Block, contentDescription = "Blokir")
                    }
                }
                state.blockedUrlPatterns.forEach { pat ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Diblokir: $pat", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        IconButton(onClick = { viewModel.removeBlockedPattern(pat); onReinject() }) { Icon(Icons.Filled.Delete, contentDescription = "Hapus") }
                    }
                }

                HorizontalDivider()
                OutlinedTextField(value = mockPat, onValueChange = { mockPat = it }, label = { Text("Pola URL API Mock") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = mockBody, onValueChange = { mockBody = it }, label = { Text("Respons JSON Palsu") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                Button(onClick = { viewModel.addMockApiRule(mockPat, 200, mockBody); onReinject() }, modifier = Modifier.fillMaxWidth()) { Text("Tambah Aturan Mock API") }

                HorizontalDivider()
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = hdrName, onValueChange = { hdrName = it }, label = { Text("Header") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = hdrVal, onValueChange = { hdrVal = it }, label = { Text("Nilai") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedButton(onClick = { viewModel.addHeaderOverride(hdrName, hdrVal); onReinject() }, modifier = Modifier.fillMaxWidth()) { Text("Tambah Header Override") }

                HorizontalDivider()
                OutlinedTextField(value = overrideCode, onValueChange = { overrideCode = it }, label = { Text("Local Override CSS Permanen") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { viewModel.addLocalOverride("*", overrideCode, true); onReinject() }, modifier = Modifier.weight(1f)) { Text("Simpan CSS Override") }
                }
                state.localOverrides.forEach { ov ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(ov.overrideCode.take(45), fontFamily = FontFamily.Monospace, fontSize = 11.sp, modifier = Modifier.weight(1f))
                        IconButton(onClick = { viewModel.removeLocalOverride(ov.id); onReinject() }) { Icon(Icons.Filled.Delete, contentDescription = "Hapus") }
                    }
                }
            }
        }

        // WebSocket / SSE Inspector (713)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("WebSocket & SSE Real-Time Frames (${state.webSocketFrames.size})", style = MaterialTheme.typography.titleSmall)
                if (state.webSocketFrames.isEmpty()) Text("Belum ada pesan WebSocket/SSE terekam di halaman ini.", style = MaterialTheme.typography.bodySmall)
                state.webSocketFrames.takeLast(8).forEach { f ->
                    Text("[${f.direction}] ${f.payload}", fontFamily = FontFamily.Monospace, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
fun DevToolsDevicePerfPanel(
    state: DevToolsUiState,
    viewModel: DevToolsViewModel,
    onRunAudit: () -> Unit,
    onOpenMultiDevicePreview: () -> Unit,
    onCopyText: (String) -> Unit,
    onReinject: () -> Unit
) {
    val v = state.vitalsReport
    var devName by remember { mutableStateOf("") }
    var devWidth by remember { mutableStateOf("390") }
    var devHeight by remember { mutableStateOf("844") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Responsive Device Toolbar, Multi-Device & Sensor Emulation (720-724)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Devices, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Responsive Device, Multi-Preview & Sensor", style = MaterialTheme.typography.titleSmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    state.devicePresets.forEach { d ->
                        FilterChip(
                            selected = state.activeDevicePresetId == d.id,
                            onClick = { viewModel.selectDevicePreset(if (state.activeDevicePresetId == d.id) null else d.id) },
                            label = { Text("${d.name} (${d.widthDp}x${d.heightDp})") }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = devName, onValueChange = { devName = it }, label = { Text("Perangkat Kustom") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = devWidth, onValueChange = { devWidth = it }, label = { Text("W") }, singleLine = true, modifier = Modifier.width(68.dp))
                    OutlinedTextField(value = devHeight, onValueChange = { devHeight = it }, label = { Text("H") }, singleLine = true, modifier = Modifier.width(68.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = {
                        viewModel.addCustomDevicePreset(devName, devWidth.toIntOrNull() ?: 390, devHeight.toIntOrNull() ?: 844, 2.0f, "")
                        devName = ""
                    }, modifier = Modifier.weight(1f)) { Text("Tambah Preset") }
                    Button(onClick = onOpenMultiDevicePreview, modifier = Modifier.weight(1f)) { Text("Preview 3 Layar") }
                }
                DevToggleRow("Mock GPS Jakarta (-6.2088, 106.8456) & Touch", state.sensorState.mockGpsEnabled) { c ->
                    viewModel.updateSensorState { it.copy(mockGpsEnabled = c) }; onReinject()
                }
                Text("Simulasi CPU Throttling: ${state.sensorState.cpuThrottleRate}x Lambat", style = MaterialTheme.typography.labelSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1, 4, 6).forEach { rate ->
                        FilterChip(
                            selected = state.sensorState.cpuThrottleRate == rate,
                            onClick = { viewModel.updateSensorState { it.copy(cpuThrottleRate = rate) } },
                            label = { Text(if (rate == 1) "1x Normal" else "${rate}x Pelan") }
                        )
                    }
                }
            }
        }

        // Lighthouse Audit & Core Web Vitals & Memory Snapshots (725-728, 734, 735, 784, 788, 789)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Speed, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Audit Lighthouse, Web Vitals & Memori", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                }
                Button(onClick = onRunAudit, modifier = Modifier.fillMaxWidth()) { Text("Jalankan Audit & Potret Memori Sekarang") }
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    ScoreBadge("Perf", v.perfScore)
                    ScoreBadge("A11y", v.a11yScore)
                    ScoreBadge("Best", v.bestPracticesScore)
                    ScoreBadge("SEO", v.seoScore)
                }
                Text("LCP: ${v.lcpMs}ms • INP: ${v.inpMs}ms • CLS: ${v.clsScore} • TTFB: ${v.ttfbMs}ms", style = MaterialTheme.typography.labelMedium)
                Text("JS Heap: ${v.jsHeapUsedMb} / ${v.jsHeapTotalMb} MB • DOM Nodes: ${v.domNodesCount}", style = MaterialTheme.typography.bodySmall)
                Text("Coverage Terpakai: CSS ${v.cssUsedPercent}% • JS ${v.jsUsedPercent}%", style = MaterialTheme.typography.labelSmall)
                LinearProgressIndicator(progress = { v.cssUsedPercent / 100f }, modifier = Modifier.fillMaxWidth())

                v.findings.forEach { f ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (f.passed) Icons.Filled.CheckCircle else Icons.Filled.Error,
                            contentDescription = null,
                            tint = if (f.passed) Color(0xFF10B981) else Color(0xFFF59E0B),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("[${f.category}] ${f.title}", style = MaterialTheme.typography.bodySmall)
                    }
                }

                if (v.memorySnapshots.isNotEmpty()) {
                    HorizontalDivider()
                    Text("Perbandingan Memory Heap Snapshots:", style = MaterialTheme.typography.labelMedium)
                    v.memorySnapshots.forEach { (label, mb) ->
                        Text("• $label: $mb MB", fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    }
                }
                if (v.fontTimings.isNotEmpty()) {
                    Text("Font Loaded: ${v.fontTimings.joinToString(", ")}", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = { onCopyText(DevToolsEngine.buildCpuProfileJson(v, state.networkLogs)) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Ekspor Profil CPU & Vitals (.json)") }
            }
        }
    }
}

@Composable
private fun ScoreBadge(label: String, score: Int) {
    val col = when {
        score >= 90 -> Color(0xFF10B981)
        score >= 70 -> Color(0xFFF59E0B)
        else -> Color(0xFFF43F5E)
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(shape = RoundedCornerShape(20.dp), color = col.copy(alpha = 0.2f)) {
            Text("$score", color = col, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
        }
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}
