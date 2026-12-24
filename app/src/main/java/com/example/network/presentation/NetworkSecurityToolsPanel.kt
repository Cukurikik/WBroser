package com.example.network.presentation

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Upload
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.network.domain.NetworkUiState
import com.example.network.domain.StrictReferrerMode

@Composable
fun NetworkSecurityToolsPanel(
    state: NetworkUiState,
    currentHost: String,
    viewModel: NetworkViewModel,
    onExportDiagnosticReport: () -> Unit,
    onExportOfflineCache: () -> Unit,
    onImportOfflineCache: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val s = state.settings
    var toolHost by remember(currentHost) { mutableStateOf(currentHost.ifBlank { "example.com" }) }
    var toolPort by remember { mutableStateOf("443") }
    var selfSignedInput by remember { mutableStateOf("") }
    var hstsInput by remember { mutableStateOf("") }
    var mtlsAlias by remember { mutableStateOf("Kantor VPN") }
    var mtlsCn by remember { mutableStateOf("user@company.local") }

    var explorerProto by remember { mutableStateOf("GEMINI") }
    var explorerAddr by remember { mutableStateOf("geminiprotocol.net") }
    var explorerPort by remember { mutableStateOf("1965") }
    var explorerUser by remember { mutableStateOf("") }
    var explorerPass by remember { mutableStateOf("") }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // 1038-1046, 1067-1092: TLS, ALPN, Cert Pinning, mTLS, HSTS, WebRTC & Isolation
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Keamanan TLS, Sertifikat, WebRTC & Isolasi", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                }
                Text("IPv6 Privasi: ${state.ipv6PrivacyReport}", style = MaterialTheme.typography.labelSmall)
                ToggleNetRow("Matikan TLS Session Tickets (Anti-Pelacakan)", !s.tlsSessionTicketsEnabled) { v -> viewModel.updateSettings { it.copy(tlsSessionTicketsEnabled = !v) } }
                ToggleNetRow("Verifikasi OCSP Stapling", s.ocspStaplingVerify) { v -> viewModel.updateSettings { it.copy(ocspStaplingVerify = v) } }
                ToggleNetRow("Blokir Downgrade di bawah TLS 1.2", s.tlsDowngradeBlock) { v -> viewModel.updateSettings { it.copy(tlsDowngradeBlock = v) } }
                ToggleNetRow("Peringatan HTTPS ke Alamat IP Mentah", s.ipLiteralHttpsWarn) { v -> viewModel.updateSettings { it.copy(ipLiteralHttpsWarn = v) } }
                ToggleNetRow("WebRTC Relay-Only TURN & Masking mDNS", s.webrtcRelayOnlyTurn) { v -> viewModel.updateSettings { it.copy(webrtcRelayOnlyTurn = v, webrtcLocalIpMdnsMasking = v) } }
                ToggleNetRow("Blokir Konten Pasif HTTP & Peringatan Form HTTP", s.blockMixedPassiveContent) { v -> viewModel.updateSettings { it.copy(blockMixedPassiveContent = v, warnInsecureFormSubmission = v) } }
                ToggleNetRow("Isolasi Cookie Subdomain & Pool Koneksi Container", s.sameSiteConnectionIsolation) { v -> viewModel.updateSettings { it.copy(sameSiteConnectionIsolation = v, subdomainCookieIsolation = v) } }
                ToggleNetRow("Partisi Cache Persisten per Domain", s.persistentCachePartitioning) { v -> viewModel.updateSettings { it.copy(persistentCachePartitioning = v) } }
                ToggleNetRow("Blokir Meta Refresh & Batasi Redirect (${s.maxRedirectLimit}x)", s.blockMetaRefresh) { v -> viewModel.updateSettings { it.copy(blockMetaRefresh = v) } }

                Text("Kebijakan Referrer Global:", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StrictReferrerMode.entries.forEach { m ->
                        FilterChip(selected = s.strictReferrerMode == m, onClick = { viewModel.updateSettings { it.copy(strictReferrerMode = m) } }, label = { Text(m.label) })
                    }
                }

                HorizontalDivider()
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = selfSignedInput, onValueChange = { selfSignedInput = it }, label = { Text("Whitelist Self-Signed") }, singleLine = true, modifier = Modifier.weight(1f))
                    Button(onClick = { viewModel.addSelfSignedHost(selfSignedInput); selfSignedInput = "" }) { Text("+") }
                }
                Text("Whitelist: ${s.selfSignedWhitelist.joinToString(", ")}", style = MaterialTheme.typography.labelSmall)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = hstsInput, onValueChange = { hstsInput = it }, label = { Text("Kunci Host HSTS") }, singleLine = true, modifier = Modifier.weight(1f))
                    Button(onClick = { viewModel.addHstsHost(hstsInput); hstsInput = "" }) { Text("+") }
                }
                Text("HSTS Pin: ${s.hstsPinnedHosts.joinToString(", ")}", style = MaterialTheme.typography.labelSmall)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = mtlsAlias, onValueChange = { mtlsAlias = it }, label = { Text("Alias mTLS") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = mtlsCn, onValueChange = { mtlsCn = it }, label = { Text("Subject CN") }, singleLine = true, modifier = Modifier.weight(1f))
                    Button(onClick = { viewModel.addClientCert(mtlsAlias, "*", mtlsCn) }) { Text("+") }
                }
            }
        }

        // 1055, 1056, 1057, 1041, 1071: Ping/Port, WHOIS & TLS/ALPN Inspector
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Build, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Utilitas Ping, Cek Port, WHOIS & Inspektor TLS/ALPN", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                }
                if (state.isToolRunning) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = toolHost, onValueChange = { toolHost = it }, label = { Text("Host / Domain") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = toolPort, onValueChange = { toolPort = it }, label = { Text("Port") }, singleLine = true, modifier = Modifier.width(88.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(onClick = { viewModel.runPingOrPortCheck(toolHost, toolPort.toIntOrNull() ?: 443) }, modifier = Modifier.weight(1f)) { Text("Ping & Port") }
                    OutlinedButton(onClick = { viewModel.runWhois(toolHost) }, modifier = Modifier.weight(1f)) { Text("WHOIS") }
                    OutlinedButton(onClick = { viewModel.runTlsAlpnInspect(toolHost, autoPin = true) }, modifier = Modifier.weight(1f)) { Text("TLS + Pin") }
                }
                Text(state.utilityToolOutput, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                HorizontalDivider()
                Text(state.tlsAlpnReport, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                s.certPins.forEach { pin ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Pin ${pin.host}: ${pin.sha256Fingerprint.take(18)}...", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                        IconButton(onClick = { viewModel.removeCertPin(pin.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Hapus pin sertifikat")
                        }
                    }
                }
            }
        }

        // 1020-1023: FTP / FTPS / SFTP / WebDAV / Gemini / Gopher Explorer
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Penjelajah Protokol: Gemini, Gopher, WebDAV, FTP & SFTP", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("GEMINI" to "1965", "GOPHER" to "70", "WEBDAV" to "443", "FTP" to "21", "FTPS" to "21", "SFTP" to "22").forEach { (proto, defPort) ->
                        FilterChip(
                            selected = explorerProto == proto,
                            onClick = { explorerProto = proto; explorerPort = defPort },
                            label = { Text(proto) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = explorerAddr, onValueChange = { explorerAddr = it }, label = { Text("Server / URL") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = explorerPort, onValueChange = { explorerPort = it }, label = { Text("Port") }, singleLine = true, modifier = Modifier.width(88.dp))
                }
                if (explorerProto in listOf("WEBDAV", "FTP", "FTPS", "SFTP")) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = explorerUser, onValueChange = { explorerUser = it }, label = { Text("Pengguna") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = explorerPass, onValueChange = { explorerPass = it }, label = { Text("Sandi") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                Button(onClick = { viewModel.exploreProtocol(explorerProto, explorerAddr, explorerPort.toIntOrNull() ?: 443, explorerUser, explorerPass) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Jelajahi Server $explorerProto")
                }
                Text(state.remoteExplorerOutput, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                state.remoteExplorerLinks.take(6).forEach { link ->
                    Text(
                        "-> $link",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable {
                            if (link.startsWith("http")) onOpenUrl(link)
                            else {
                                explorerAddr = link
                                viewModel.exploreProtocol(explorerProto, link, explorerPort.toIntOrNull() ?: 1965, explorerUser, explorerPass)
                            }
                        }.padding(vertical = 2.dp)
                    )
                }
            }
        }

        // 1087, 1099, 1100: Event Timeline, Offline Cache Bundle Export/Import & Network Diagnostic Report
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Log Event, Paket Cache Offline & Ekspor Laporan", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onExportOfflineCache, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Ekspor Cache")
                    }
                    OutlinedButton(onClick = onImportOfflineCache, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Impor Cache")
                    }
                }
                Button(onClick = onExportDiagnosticReport, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ekspor Laporan Diagnostik Jaringan (.txt)")
                }
                state.eventTimeline.take(6).forEach { ev ->
                    Text("• ${ev.title}: ${ev.detail}", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
