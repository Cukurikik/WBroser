package com.example.securityhardening.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.securityhardening.domain.SecurityHardeningUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PolicySelfTestPanel(
    secState: SecurityHardeningUiState,
    httpsOnlyEnabled: Boolean,
    dohEnabled: Boolean,
    viewModel: SecurityHardeningViewModel
) {
    val s = secState.settings
    var hostsInput by remember { mutableStateOf("") }
    var schemeInput by remember { mutableStateOf("") }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        if (secState.settingsTamperDetected) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "Peringatan Integritas Pengaturan: Perubahan luar terdeteksi pada berkas kebijakan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Button(onClick = { viewModel.restoreFactorySettings() }) {
                            Text("Pulihkan Standar Pabrik")
                        }
                    }
                }
            }
        }

        item {
            Card {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.FactCheck, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Uji Diagnostik Keamanan Otomatis", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Button(
                            onClick = { viewModel.runAutomatedSelfTest(httpsOnlyEnabled, dohEnabled) },
                            modifier = Modifier.testTag("sec_run_selftest_btn")
                        ) {
                            Text("Jalankan Uji")
                        }
                    }
                    secState.selfTests.forEach { res ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Icon(
                                if (res.passed) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                                contentDescription = null,
                                tint = if (res.passed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(res.checkName, style = MaterialTheme.typography.labelLarge)
                                Text(res.detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        item {
            Card {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Perbedaan Kebijakan vs Standar Pabrik", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = { viewModel.restoreFactorySettings() }) { Text("Reset Pabrik") }
                    }
                    if (secState.policyDiffs.isEmpty()) {
                        Text("Seluruh kebijakan sesuai standar pabrik.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        secState.policyDiffs.forEach { diff ->
                            Text(
                                "${diff.settingName}: ${diff.factoryValue} -> ${diff.currentValue}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }

        item {
            Card {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Lock, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Sertifikat SSL, Ekstensi & Integritas Kebijakan", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    SecSwitchRow("Pemeriksaan CRLSet Pencabutan Sertifikat Lokal", s.crlSetLocalCheck) { v ->
                        viewModel.updateSettings { it.copy(crlSetLocalCheck = v) }
                    }
                    SecSwitchRow("Tolak Algoritma Lemah SSL (SHA-1 / MD5)", s.weakSignatureBlockSha1Md5) { v ->
                        viewModel.updateSettings { it.copy(weakSignatureBlockSha1Md5 = v) }
                    }
                    SecSwitchRow("Tolak Kunci RSA Pendek di Bawah 2048-bit", s.shortRsaKeyReject2048) { v ->
                        viewModel.updateSettings { it.copy(shortRsaKeyReject2048 = v) }
                    }
                    SecSwitchRow("Percayai Root CA Enterprise Tingkat OS", s.enterpriseRootCaTrust) { v ->
                        viewModel.updateSettings { it.copy(enterpriseRootCaTrust = v) }
                    }
                    SecSwitchRow("Hapus Pengecualian Bypass SSL Setelah 24 Jam", s.tempCertBypass24hExpiry) { v ->
                        viewModel.updateSettings { it.copy(tempCertBypass24hExpiry = v) }
                    }
                    SecSwitchRow("Enkripsi Kunci Master di Memori & Isolasi Ekstensi", s.masterKeyMemoryEncryption && s.zeroKnowledgeExtStorage) { v ->
                        viewModel.updateSettings { it.copy(masterKeyMemoryEncryption = v, zeroKnowledgeExtStorage = v) }
                    }
                    SecSwitchRow("Verifikasi Tanda Tangan & Cek Integritas Ekstensi", s.signedExtensionVerify && s.extensionIntegritySelfCheck) { v ->
                        viewModel.updateSettings { it.copy(signedExtensionVerify = v, extensionIntegritySelfCheck = v) }
                    }
                    SecSwitchRow("Matikan Ekstensi Saat Membuka Halaman Login/Bank", s.disableExtensionsOnLoginPages) { v ->
                        viewModel.updateSettings { it.copy(disableExtensionsOnLoginPages = v) }
                    }
                    SecSwitchRow("Kunci Kebijakan Konfigurasi Read-Only", s.readOnlyPolicyLock) { v ->
                        viewModel.updateSettings { it.copy(readOnlyPolicyLock = v) }
                    }
                    SecSwitchRow("Deteksi Perubahan Proxy, Beranda & Pencarian Liar", s.rogueProxyChangeDetect && s.rogueHomepageSearchGuard) { v ->
                        viewModel.updateSettings { it.copy(rogueProxyChangeDetect = v, rogueHomepageSearchGuard = v) }
                    }
                    SecSwitchRow("Konfirmasi Ganda Skema URI Aplikasi Eksternal", s.safeUriSchemeConfirm) { v ->
                        viewModel.updateSettings { it.copy(safeUriSchemeConfirm = v) }
                    }
                    SecSwitchRow("Sensor URL & Cookie pada Catatan Galat Lokal", s.telemetryLogRedaction) { v ->
                        viewModel.updateSettings { it.copy(telemetryLogRedaction = v) }
                    }
                }
            }
        }

        item {
            Card {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("DNS Sinkhole Lokal & Whitelist Protokol Eksternal", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = hostsInput,
                        onValueChange = { hostsInput = it },
                        label = { Text("Tempel aturan format hosts (0.0.0.0 domain.com)") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(onClick = {
                        viewModel.importDnsSinkholeRules(hostsInput)
                        hostsInput = ""
                    }) { Text("Impor ke DNS Sinkhole") }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        s.dnsSinkholeHosts.take(10).forEach { h ->
                            AssistChip(
                                onClick = {
                                    viewModel.toggleStringList(s.dnsSinkholeHosts, h, false) { st, l ->
                                        st.copy(dnsSinkholeHosts = l)
                                    }
                                },
                                label = { Text("$h ✕") }
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = schemeInput,
                            onValueChange = { schemeInput = it },
                            label = { Text("Skema Eksternal Diizinkan (mailto/tel)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(onClick = {
                            viewModel.toggleStringList(s.externalProtocolWhitelist, schemeInput, true) { st, l ->
                                st.copy(externalProtocolWhitelist = l)
                            }
                            schemeInput = ""
                        }) { Text("Izinkan") }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        s.externalProtocolWhitelist.forEach { sc ->
                            AssistChip(
                                onClick = {
                                    viewModel.toggleStringList(s.externalProtocolWhitelist, sc, false) { st, l ->
                                        st.copy(externalProtocolWhitelist = l)
                                    }
                                },
                                label = { Text("$sc:// ✕") }
                            )
                        }
                    }
                }
            }
        }

        item {
            Card {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Log Pengecualian SSL & Peristiwa Sandbox (${secState.securityEvents.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        if (secState.certBypassLogs.isNotEmpty()) {
                            OutlinedButton(onClick = { viewModel.clearExpiredOrAllCertBypasses() }) { Text("Hapus Bypass") }
                        }
                    }
                    secState.certBypassLogs.forEach { b ->
                        Text("Bypass SSL: ${b.host} — ${b.reason}", style = MaterialTheme.typography.labelSmall)
                    }
                    secState.securityEvents.take(8).forEach { ev ->
                        Text("[${ev.severity}] ${ev.category} (${ev.host}): ${ev.detail}", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}
