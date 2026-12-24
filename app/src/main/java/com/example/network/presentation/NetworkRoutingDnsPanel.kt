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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.VpnKey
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
import androidx.compose.material3.Switch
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
import com.example.network.domain.NetworkEngine
import com.example.network.domain.NetworkUiState
import com.example.network.domain.ProxyType

@Composable
fun NetworkRoutingDnsPanel(
    state: NetworkUiState,
    currentUrl: String,
    viewModel: NetworkViewModel
) {
    val s = state.settings
    var proxyDomain by remember { mutableStateOf("*") }
    var proxyHost by remember { mutableStateOf("127.0.0.1") }
    var proxyPort by remember { mutableStateOf("1080") }
    var proxyUser by remember { mutableStateOf("") }
    var proxyPass by remember { mutableStateOf("") }
    var selectedProxyType by remember { mutableStateOf(ProxyType.SOCKS5) }
    var isFailoverRule by remember { mutableStateOf(false) }
    var vaultPass by remember { mutableStateOf("") }

    var hostDomain by remember { mutableStateOf("") }
    var hostIp by remember { mutableStateOf("127.0.0.1") }

    var pacText by remember(s.pacScriptContent) { mutableStateOf(s.pacScriptContent) }
    var dnsQueryInput by remember { mutableStateOf("") }
    var splitSuffix by remember { mutableStateOf(".internal") }
    var splitIp by remember { mutableStateOf("192.168.1.2") }
    var splitDoH by remember { mutableStateOf(false) }

    val activeDecision = remember(currentUrl, s) {
        NetworkEngine.resolveRouteDecision(currentUrl, s)
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Live Route Summary
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Router, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Keputusan Routing Aktif", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                Text("Rute tab ini: $activeDecision", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                Text("Antarmuka jaringan terikat: ${s.boundInterfaceName}", style = MaterialTheme.typography.labelSmall)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.activeInterfaces.forEach { iface ->
                        FilterChip(
                            selected = s.boundInterfaceName == iface,
                            onClick = { viewModel.updateSettings { it.copy(boundInterfaceName = iface) } },
                            label = { Text(iface) }
                        )
                    }
                }
            }
        }

        // 1001, 1002, 1058, 1059: Per-Domain Proxy & SOCKS5 Auth
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Routing Proxy Per-Domain, SOCKS5 Auth & Failover", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ProxyType.entries.forEach { pt ->
                        FilterChip(selected = selectedProxyType == pt, onClick = { selectedProxyType = pt }, label = { Text(pt.label) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = proxyDomain, onValueChange = { proxyDomain = it }, label = { Text("Domain (*=semua)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = proxyHost, onValueChange = { proxyHost = it }, label = { Text("Host Proxy") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = proxyPort, onValueChange = { proxyPort = it }, label = { Text("Port") }, singleLine = true, modifier = Modifier.width(86.dp))
                }
                if (selectedProxyType == ProxyType.SOCKS5 || selectedProxyType == ProxyType.HTTP || selectedProxyType == ProxyType.HTTPS) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = proxyUser, onValueChange = { proxyUser = it }, label = { Text("User Auth") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = proxyPass, onValueChange = { proxyPass = it }, label = { Text("Sandi Auth") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = isFailoverRule, onCheckedChange = { isFailoverRule = it })
                    Spacer(Modifier.width(8.dp))
                    Text("Jadikan proxy cadangan (Failover)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Button(onClick = {
                        viewModel.addProxyRule(proxyDomain, selectedProxyType, proxyHost, proxyPort.toIntOrNull() ?: 1080, proxyUser, proxyPass, true, isFailoverRule)
                    }) {
                        Icon(Icons.Filled.Add, contentDescription = "Tambah proxy", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Tambah")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { viewModel.testAllProxyLatencies() }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Uji Latensi Proxy")
                    }
                    OutlinedButton(onClick = { viewModel.updateSettings { it.copy(failoverProxyEnabled = !it.failoverProxyEnabled) } }, modifier = Modifier.weight(1f)) {
                        Text(if (s.failoverProxyEnabled) "Failover: Aktif" else "Failover: Mati")
                    }
                }
                s.proxyRules.forEach { rule ->
                    HorizontalDivider()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = rule.enabled, onCheckedChange = { viewModel.toggleProxyRule(rule.id) })
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${rule.domainPattern} -> ${rule.proxyType.name} ${rule.host}:${rule.port}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            val latStr = if (rule.lastLatencyMs > 0) "${rule.lastLatencyMs} ms" else if (rule.lastLatencyMs == -1) "Belum diuji" else "Timeout"
                            Text("Auth: ${rule.username.ifBlank { "-" }} • Failover: ${if (rule.isFailover) "Ya" else "Utama"} • $latStr", style = MaterialTheme.typography.labelSmall)
                        }
                        IconButton(onClick = { viewModel.removeProxyRule(rule.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Hapus aturan proxy")
                        }
                    }
                }
            }
        }

        // 1088: Proxy Authentication Vault (AES-256-GCM)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.VpnKey, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Brankas Kredensial Proxy Terenkripsi", style = MaterialTheme.typography.titleSmall)
                }
                OutlinedTextField(value = vaultPass, onValueChange = { vaultPass = it }, label = { Text("Frasa Sandi Brankas AES-256") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { viewModel.saveOrUnlockProxyVault(vaultPass, saveNew = true) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Simpan Terenkripsi")
                    }
                    OutlinedButton(onClick = { viewModel.saveOrUnlockProxyVault(vaultPass, saveNew = false) }, modifier = Modifier.weight(1f)) {
                        Text(if (state.proxyVaultUnlocked) "Terbuka (${state.proxyVaultCredentials.size})" else "Buka Brankas")
                    }
                }
            }
        }

        // 1003, 1004, 1060, 1061: PAC Script, Custom Hosts Override & Subnet Bypass
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Skrip PAC, Override Hosts & Whitelist Intranet", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Aktifkan Skrip PAC (.pac)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Switch(checked = s.pacEnabled, onCheckedChange = { en -> viewModel.updateSettings { it.copy(pacEnabled = en, pacScriptContent = pacText) } })
                }
                OutlinedTextField(
                    value = pacText,
                    onValueChange = { pacText = it },
                    label = { Text("FindProxyForURL(url, host)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(onClick = { viewModel.updateSettings { it.copy(pacScriptContent = pacText) }; viewModel.showBanner("Skrip PAC disimpan") }) {
                    Text("Simpan & Terapkan Skrip PAC")
                }
                HorizontalDivider()
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = hostDomain, onValueChange = { hostDomain = it }, label = { Text("Domain") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = hostIp, onValueChange = { hostIp = it }, label = { Text("IP Tujuan") }, singleLine = true, modifier = Modifier.weight(1f))
                    Button(onClick = { viewModel.addHostOverride(hostDomain, hostIp); hostDomain = "" }) { Text("Map") }
                }
                s.hostOverrides.forEach { ov ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${ov.domain} -> ${ov.ipAddress}", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f))
                        IconButton(onClick = { viewModel.removeHostOverride(ov.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Hapus host override")
                        }
                    }
                }
                ToggleNetRow("Bypass Proxy untuk Intranet (tanpa titik)", s.bypassIntranetNames) { v ->
                    viewModel.updateSettings { it.copy(bypassIntranetNames = v) }
                }
                Text("Subnet Langsung: ${s.subnetWhitelist.joinToString(", ")}", style = MaterialTheme.typography.labelSmall)
            }
        }

        // 1012-1018, 1036-1037, 1075, 1093-1095: DNSSEC, Custom DNS, DoQ, ECH, OHTTP, mDNS, Split-Horizon, Flush & Logger
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Dns, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("DNSSEC, DoQ, ECH, OHTTP & Logger DNS", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(
                    value = s.customLocalDnsIp,
                    onValueChange = { ip -> viewModel.updateSettings { it.copy(customLocalDnsIp = ip) } },
                    label = { Text("Custom Local DNS IP (Pi-hole / AdGuard)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ToggleNetRow("Validasi DNSSEC Lokal", s.dnssecValidationEnforced) { v -> viewModel.updateSettings { it.copy(dnssecValidationEnforced = v) } }
                ToggleNetRow("Perlindungan DNS Rebinding (Blokir IP Privat)", s.dnsRebindingProtection) { v -> viewModel.updateSettings { it.copy(dnsRebindingProtection = v) } }
                ToggleNetRow("Penemuan mDNS (.local)", s.mdnsDiscoveryEnabled) { v -> viewModel.updateSettings { it.copy(mdnsDiscoveryEnabled = v) } }
                ToggleNetRow("DNS-over-QUIC (DoQ)", s.doqEnabled) { v -> viewModel.updateSettings { it.copy(doqEnabled = v) } }
                ToggleNetRow("Encrypted Client Hello (ECH)", s.echEnabled) { v -> viewModel.updateSettings { it.copy(echEnabled = v) } }
                ToggleNetRow("Oblivious HTTP (OHTTP) Relay", s.ohttpRelayEnabled) { v -> viewModel.updateSettings { it.copy(ohttpRelayEnabled = v) } }
                ToggleNetRow("Prefetch DNS Hanya Saat Hover", s.prefetchDnsOnHover) { v -> viewModel.updateSettings { it.copy(prefetchDnsOnHover = v) } }
                ToggleNetRow("Matikan Preconnect Otomatis", s.preconnectDisabled) { v -> viewModel.updateSettings { it.copy(preconnectDisabled = v) } }

                HorizontalDivider()
                Text("Split-Horizon DNS", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = splitSuffix, onValueChange = { splitSuffix = it }, label = { Text("Akhiran") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = splitIp, onValueChange = { splitIp = it }, label = { Text("Resolver") }, singleLine = true, modifier = Modifier.weight(1f))
                    Button(onClick = { viewModel.addSplitHorizonRule(splitSuffix, splitIp, splitDoH) }) { Text("+") }
                }
                s.splitHorizonRules.forEach { r ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${r.domainSuffix} -> ${r.resolverIp} (${if (r.useDoH) "DoH" else "Lokal"})", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        IconButton(onClick = { viewModel.removeSplitHorizonRule(r.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Hapus split DNS")
                        }
                    }
                }

                HorizontalDivider()
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = dnsQueryInput, onValueChange = { dnsQueryInput = it }, label = { Text("Uji Resolusi Domain") }, singleLine = true, modifier = Modifier.weight(1f))
                    Button(onClick = { viewModel.runManualDnsLookup(dnsQueryInput) }) { Text("Resolve") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { viewModel.flushDnsCache() }, modifier = Modifier.weight(1f)) {
                        Text("Flush Cache DNS (${state.dnsCacheEntries.size})")
                    }
                    Text("TTL Cache: ${s.dnsCacheTtlSec} dtk", style = MaterialTheme.typography.labelSmall, modifier = Modifier.align(Alignment.CenterVertically))
                }
                state.dnsQueryLogs.take(8).forEach { log ->
                    Text(
                        "${log.domain} -> ${log.resolvedIps} (${log.rttMs}ms • ${log.resolver}${if (log.dnssecValid) " • DNSSEC✓" else ""})",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
internal fun ToggleNetRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(vertical = 2.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
