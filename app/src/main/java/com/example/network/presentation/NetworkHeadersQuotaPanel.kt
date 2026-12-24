package com.example.network.presentation

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DataUsage
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Http
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.network.domain.CompressionFallback
import com.example.network.domain.HttpProtocolMode
import com.example.network.domain.IpStackPriority
import com.example.network.domain.NetworkEngine
import com.example.network.domain.NetworkUiState

@Composable
fun NetworkHeadersQuotaPanel(
    state: NetworkUiState,
    currentHost: String,
    activeTabId: String,
    viewModel: NetworkViewModel
) {
    val s = state.settings
    var uaDomain by remember(currentHost) { mutableStateOf(currentHost.ifBlank { "example.com" }) }
    var uaValue by remember { mutableStateOf("") }
    var hdrDomain by remember { mutableStateOf("*") }
    var hdrName by remember { mutableStateOf("X-Custom-Key") }
    var hdrVal by remember { mutableStateOf("") }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // 1047, 1048, 1049, 1050: Live Bandwidth Graph, Per-Tab & Monthly Quota Tracker
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.DataUsage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Grafik Bandwidth Real-Time & Kuota", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                Text(
                    "Unduh: ${"%.1f".format(state.currentRxKbps)} kbps • Unggah: ${"%.1f".format(state.currentTxKbps)} kbps • ${if (state.isConnectionMetered) "Jaringan Terukur (Metered)" else "Wi-Fi / Unlimited"}",
                    style = MaterialTheme.typography.labelMedium
                )
                Canvas(modifier = Modifier.fillMaxWidth().height(64.dp)) {
                    val rx = state.rxBandwidthHistoryKbps
                    val tx = state.txBandwidthHistoryKbps
                    val peak = (rx.maxOrNull() ?: 1f).coerceAtLeast(tx.maxOrNull() ?: 1f).coerceAtLeast(20f)
                    val stepX = size.width / (rx.size - 1).coerceAtLeast(1)
                    for (i in 0 until rx.size - 1) {
                        val x1 = i * stepX
                        val x2 = (i + 1) * stepX
                        val y1 = size.height - (rx[i] / peak) * (size.height - 8f)
                        val y2 = size.height - (rx[i + 1] / peak) * (size.height - 8f)
                        drawLine(Color(0xFF10B981), Offset(x1, y1), Offset(x2, y2), strokeWidth = 4f)
                        val ty1 = size.height - (tx[i] / peak) * (size.height - 8f)
                        val ty2 = size.height - (tx[i + 1] / peak) * (size.height - 8f)
                        drawLine(Color(0xFFF59E0B), Offset(x1, ty1), Offset(x2, ty2), strokeWidth = 3f)
                    }
                }
                val limitBytes = s.monthlyQuotaLimitMb.toLong().coerceAtLeast(1L) * 1024L * 1024L
                val frac = (state.totalMonthlyBytes.toFloat() / limitBytes.toFloat()).coerceIn(0f, 1f)
                LinearProgressIndicator(progress = { frac }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Total Bulan Ini: ${NetworkEngine.formatBytes(state.totalMonthlyBytes)} / ${s.monthlyQuotaLimitMb} MB",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (state.quotaAlertTriggered) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    OutlinedButton(onClick = { viewModel.resetMonthlyUsage() }) { Text("Reset") }
                }
                state.tabStats[activeTabId]?.let { ts ->
                    Text(
                        "Tab Aktif: Unduh ${NetworkEngine.formatBytes(ts.rxBytes)} • Unggah ${NetworkEngine.formatBytes(ts.txBytes)} • HTTP ${ts.lastStatusCode}",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                if (state.domainUsageBytes.isNotEmpty()) {
                    val top = state.domainUsageBytes.entries.sortedByDescending { it.value }.take(4)
                    Text("Domain Terboros:" + top.joinToString(" • ") { "${it.key} (${NetworkEngine.formatBytes(it.value)})" }, style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // 1030-1035, 1062-1066: Offline Mode, Metered Controls & Data Saver
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Mode Offline, Metered & Optimasi Kuota", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                }
                ToggleNetRow("Mode Offline Global (Putus Jaringan Browser)", s.offlineModeGlobal) { v -> viewModel.updateSettings { it.copy(offlineModeGlobal = v) } }
                ToggleNetRow("Muat Ulang Otomatis Saat Internet Kembali", s.offlineAutoRetry) { v -> viewModel.updateSettings { it.copy(offlineAutoRetry = v) } }
                ToggleNetRow("Deteksi Otomatis Hotspot / Jaringan Terukur", s.meteredAutoDetection) { v -> viewModel.updateSettings { it.copy(meteredAutoDetection = v) } }
                ToggleNetRow("Tangguhkan Jaringan Tab Latar di Mode Metered", s.suspendBgOnMetered) { v -> viewModel.updateSettings { it.copy(suspendBgOnMetered = v) } }
                ToggleNetRow("Batasi Polling Soket Tab Latar", s.bgTabSocketLimiter) { v -> viewModel.updateSettings { it.copy(bgTabSocketLimiter = v) } }
                ToggleNetRow("Fallback Gambar Resolusi Rendah Saat Lambat", s.slowNetLowResImages) { v -> viewModel.updateSettings { it.copy(slowNetLowResImages = v) } }
                ToggleNetRow("Proxy CDN Lokal Bebas Cookie", s.cookieFreeCdnLocal) { v -> viewModel.updateSettings { it.copy(cookieFreeCdnLocal = v) } }
                ToggleNetRow("Ganti Web Font Eksternal dengan Font Lokal", s.localFontReplacement) { v -> viewModel.updateSettings { it.copy(localFontReplacement = v) } }
                Text("Batas Alert Kuota Bulanan: ${s.monthlyQuotaLimitMb} MB", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = s.monthlyQuotaLimitMb.toFloat(),
                    onValueChange = { mb -> viewModel.updateSettings { it.copy(monthlyQuotaLimitMb = mb.toInt()) } },
                    valueRange = 200f..20000f
                )
            }
        }

        // 1005-1011, 1019, 1033-1034, 1065, 1082-1086, 1096: HTTP Protocol, TCP/MTU, Connection Limits & Network Sim
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Http, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Protokol HTTP, TCP Keep-Alive, MTU & Simulasi", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HttpProtocolMode.entries.forEach { m ->
                        FilterChip(selected = s.httpProtocolMode == m, onClick = { viewModel.updateSettings { it.copy(httpProtocolMode = m) } }, label = { Text(m.label) })
                    }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IpStackPriority.entries.forEach { p ->
                        FilterChip(selected = s.ipStackPriority == p, onClick = { viewModel.updateSettings { it.copy(ipStackPriority = p) } }, label = { Text(p.label) })
                    }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CompressionFallback.entries.forEach { c ->
                        FilterChip(selected = s.compressionFallback == c, onClick = { viewModel.updateSettings { it.copy(compressionFallback = c) } }, label = { Text(c.label) })
                    }
                }
                Text("Keep-Alive: ${s.keepAliveTimeoutSec}s • MTU: ${s.customMtuBytes}B • Max/Server: ${s.maxConnectionsPerServer}", style = MaterialTheme.typography.labelSmall)
                Slider(value = s.keepAliveTimeoutSec.toFloat(), onValueChange = { v -> viewModel.updateSettings { it.copy(keepAliveTimeoutSec = v.toInt()) } }, valueRange = 10f..180f)
                Slider(value = s.customMtuBytes.toFloat(), onValueChange = { v -> viewModel.updateSettings { it.copy(customMtuBytes = v.toInt()) } }, valueRange = 1280f..1500f)
                ToggleNetRow("TCP Fast Open (TFO)", s.tcpFastOpenEnabled) { v -> viewModel.updateSettings { it.copy(tcpFastOpenEnabled = v) } }
                ToggleNetRow("WebSockets Keep-Alive Ping (${s.wsKeepAliveSec}s)", s.wsKeepAliveSec > 0) { v -> viewModel.updateSettings { it.copy(wsKeepAliveSec = if (v) 30 else 0) } }
                ToggleNetRow("Toleransi Sinyal Wi-Fi Lemah", s.flakinessToleranceEnabled) { v -> viewModel.updateSettings { it.copy(flakinessToleranceEnabled = v) } }
                ToggleNetRow("Antrean Prioritas HTML/CSS & Stream HTTP/2-3", s.priorityQueuingEnabled) { v -> viewModel.updateSettings { it.copy(priorityQueuingEnabled = v, streamPrioritizationEnabled = v) } }
                ToggleNetRow("Auto-Reload Error 502/503", s.httpErrorAutoReload) { v -> viewModel.updateSettings { it.copy(httpErrorAutoReload = v) } }

                Text("Preset Simulasi Jaringan: ${s.simPreset.name}", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NetworkEngine.PRESET_SIMULATIONS.forEach { p ->
                        FilterChip(selected = s.simPreset.name == p.name, onClick = { viewModel.applySimPreset(p) }, label = { Text(p.name) })
                    }
                }
            }
        }

        // 1024-1029: User-Agent per Domain, Accept-Language, Client Hints, DNT/GPC, Custom Headers & Redirect Chain
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Header HTTP, User-Agent & Rantai Redirect", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                }
                OutlinedTextField(
                    value = s.acceptLanguageHeader,
                    onValueChange = { al -> viewModel.updateSettings { it.copy(acceptLanguageHeader = al) } },
                    label = { Text("Prioritas Accept-Language") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ToggleNetRow("Hapus Client Hints (Sec-CH-UA OS/CPU)", s.stripClientHints) { v -> viewModel.updateSettings { it.copy(stripClientHints = v) } }
                ToggleNetRow("Paksa & Inspeksi Header DNT + GPC", s.enforceDntGpcHeaders) { v -> viewModel.updateSettings { it.copy(enforceDntGpcHeaders = v) } }
                ToggleNetRow("Hapus Response Header Refresh", s.stripResponseRefreshHeaders) { v -> viewModel.updateSettings { it.copy(stripResponseRefreshHeaders = v) } }

                HorizontalDivider()
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = uaDomain, onValueChange = { uaDomain = it }, label = { Text("Domain") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = uaValue, onValueChange = { uaValue = it }, label = { Text("Custom User-Agent") }, singleLine = true, modifier = Modifier.weight(1.4f))
                    Button(onClick = { viewModel.setDomainUserAgent(uaDomain, uaValue) }) { Text("Set") }
                }
                s.customUaByDomain.forEach { (dom, ua) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("$dom -> ${ua.take(34)}...", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                        IconButton(onClick = { viewModel.setDomainUserAgent(dom, "") }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Hapus User-Agent domain")
                        }
                    }
                }

                HorizontalDivider()
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = hdrDomain, onValueChange = { hdrDomain = it }, label = { Text("Host") }, singleLine = true, modifier = Modifier.weight(0.8f))
                    OutlinedTextField(value = hdrName, onValueChange = { hdrName = it }, label = { Text("Header") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = hdrVal, onValueChange = { hdrVal = it }, label = { Text("Nilai") }, singleLine = true, modifier = Modifier.weight(1f))
                    Button(onClick = { viewModel.addCustomHeader(hdrDomain, hdrName, hdrVal) }) { Text("+") }
                }
                s.customRequestHeaders.forEach { h ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("[${h.domainPattern}] ${h.headerName}: ${h.headerValue}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f))
                        IconButton(onClick = { viewModel.removeCustomHeader(h.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Hapus header kustom")
                        }
                    }
                }

                if (state.redirectChain.isNotEmpty()) {
                    HorizontalDivider()
                    Text("Rantai Pengalihan Terbaru:", style = MaterialTheme.typography.labelLarge)
                    state.redirectChain.take(6).forEach { hop ->
                        Text("${hop.statusCode}: ${hop.fromUrl.take(34)} -> ${hop.toUrl.take(34)}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
