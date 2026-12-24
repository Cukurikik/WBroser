package com.example.enterprise.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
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
import com.example.enterprise.domain.DownloadRestrictionLevel
import com.example.enterprise.domain.EnterprisePolicyConfig
import com.example.enterprise.domain.EnterpriseUiState
import com.example.enterprise.domain.SafeBrowsingLockLevel

@Composable
fun EnterpriseControlsPanel(
    state: EnterpriseUiState,
    onUpdateConfig: ((EnterprisePolicyConfig) -> EnterprisePolicyConfig) -> Unit,
    onTestUrlPolicy: (String) -> String,
    onScanDlpSample: (String) -> String,
    onAddClientCertRule: (String, String) -> Unit,
    onRemoveClientCertRule: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = state.config
    var urlTestInput by remember { mutableStateOf("") }
    var urlTestResult by remember { mutableStateOf("") }
    var dlpSampleInput by remember { mutableStateOf("") }
    var dlpScanResult by remember { mutableStateOf("") }
    var certDomain by remember { mutableStateOf("") }
    var certIssuer by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // URL Blocklist / Allowlist & Exam Mode
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Akses URL & Mode Ujian (Lockdown)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = c.urlBlocklist,
                        onValueChange = { v -> onUpdateConfig { it.copy(urlBlocklist = v) } },
                        label = { Text("Daftar Blokir URL (pisahkan koma/baris)") },
                        modifier = Modifier.fillMaxWidth().testTag("url_blocklist_input")
                    )
                    OutlinedTextField(
                        value = c.urlAllowlistExceptions,
                        onValueChange = { v -> onUpdateConfig { it.copy(urlAllowlistExceptions = v) } },
                        label = { Text("Pengecualian URL (Allowlist)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = c.customBlockedMessage,
                        onValueChange = { v -> onUpdateConfig { it.copy(customBlockedMessage = v) } },
                        label = { Text("Pesan Khusus Halaman Diblokir") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    EnterpriseSwitch("Mode Ujian / Lockdown", "Kunci layar penuh, batasi clipboard & domain LMS", c.examLockdownMode, "toggle_exam_lockdown") { v ->
                        onUpdateConfig { it.copy(examLockdownMode = v) }
                    }
                    OutlinedTextField(
                        value = c.examWhitelistDomains,
                        onValueChange = { v -> onUpdateConfig { it.copy(examWhitelistDomains = v) } },
                        label = { Text("Domain LMS Ujian yang Diizinkan") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = urlTestInput,
                            onValueChange = { urlTestInput = it },
                            label = { Text("Uji alamat URL") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { urlTestResult = onTestUrlPolicy(urlTestInput) },
                            enabled = urlTestInput.isNotBlank()
                        ) { Text("Uji") }
                    }
                    if (urlTestResult.isNotBlank()) {
                        Text(urlTestResult, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        // DLP, Clipboard, Print Watermark & Restrictions
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Pencegahan Kebocoran Data (DLP) & Pembatasan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    EnterpriseSwitch("Matikan Mode Penyamaran", "Hilangkan opsi incognito demi audit jaringan", c.disableIncognito, "toggle_no_incognito") { v ->
                        onUpdateConfig { it.copy(disableIncognito = v) }
                    }
                    EnterpriseSwitch("Paksa Profil Sementara", "Hapus sesi otomatis pada komputer publik", c.forceIncognitoEphemeral, "toggle_force_ephemeral") { v ->
                        onUpdateConfig { it.copy(forceIncognitoEphemeral = v) }
                    }
                    EnterpriseSwitch("Matikan Mode Tamu", "Wajibkan akun pengguna yang tercatat", c.disableGuestMode, "toggle_no_guest") { v ->
                        onUpdateConfig { it.copy(disableGuestMode = v) }
                    }
                    EnterpriseSwitch("Kunci Alat Pengembang", "Nonaktifkan DevTools pada perangkat ujian/kios", c.disableDevTools, "toggle_no_devtools") { v ->
                        onUpdateConfig { it.copy(disableDevTools = v) }
                    }
                    EnterpriseSwitch("Matikan Pengelola Sandi Internal", "Gunakan pengelola sandi resmi organisasi", c.disablePasswordManager, "toggle_no_pw_mgr") { v ->
                        onUpdateConfig { it.copy(disablePasswordManager = v) }
                    }
                    EnterpriseSwitch("Matikan Sinkronisasi Cloud Publik", "Cegah data rahasia keluar dari perangkat", c.disableBrowserSync, "toggle_no_sync") { v ->
                        onUpdateConfig { it.copy(disableBrowserSync = v) }
                    }
                    EnterpriseSwitch("Blokir Simpan Halaman (Ctrl+S)", "Lindungi dokumen portal internal", c.disableSavingWebpages, "toggle_no_save_page") { v ->
                        onUpdateConfig { it.copy(disableSavingWebpages = v) }
                    }
                    EnterpriseSwitch("Matikan Cetak & Simpan PDF", "Terapkan pada perangkat data sensitif", c.disablePrinting, "toggle_no_print") { v ->
                        onUpdateConfig { it.copy(disablePrinting = v) }
                    }
                    EnterpriseSwitch("Watermark Cetak Otomatis", "Sertakan nama pengguna, IP, dan tanggal cetak", c.printWatermarkEnabled, "toggle_print_wm") { v ->
                        onUpdateConfig { it.copy(printWatermarkEnabled = v) }
                    }
                    EnterpriseSwitch("Blokir Tangkapan Layar", "Aktifkan perlindungan FLAG_SECURE pada layar", c.disableScreenCapture, "toggle_no_capture") { v ->
                        onUpdateConfig { it.copy(disableScreenCapture = v) }
                    }
                    EnterpriseSwitch("Batasi Salin dari Domain Internal", "Cegah salin teks sensitif ke situs luar", c.restrictClipboardCopyInternal, "toggle_no_copy_int") { v ->
                        onUpdateConfig { it.copy(restrictClipboardCopyInternal = v) }
                    }
                    EnterpriseSwitch("Batasi Tempel ke Situs Eksternal", "Cegah tempel data rahasia ke formulir luar", c.restrictClipboardPasteExternal, "toggle_no_paste_ext") { v ->
                        onUpdateConfig { it.copy(restrictClipboardPasteExternal = v) }
                    }

                    Spacer(Modifier.height(4.dp))
                    Text("Tingkat Pembatasan Unduhan", style = MaterialTheme.typography.labelLarge)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        DownloadRestrictionLevel.entries.forEach { lvl ->
                            FilterChip(
                                selected = c.downloadRestriction == lvl,
                                onClick = { onUpdateConfig { it.copy(downloadRestriction = lvl) } },
                                label = { Text(lvl.label) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = c.dlpRegexPatterns,
                        onValueChange = { v -> onUpdateConfig { it.copy(dlpRegexPatterns = v) } },
                        label = { Text("Pola Regex DLP (satu pola per baris)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = dlpSampleInput,
                            onValueChange = { dlpSampleInput = it },
                            label = { Text("Uji teks sensitif") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { dlpScanResult = onScanDlpSample(dlpSampleInput) },
                            enabled = dlpSampleInput.isNotBlank()
                        ) { Text("Pindai") }
                    }
                    if (dlpScanResult.isNotBlank()) {
                        Text(dlpScanResult, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        // SSO, Proxy, Certificates, Smart Card & Safe Browsing
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("SSO, Sertifikat, Kiosk & Keamanan Perangkat", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = c.enforcedProxyServer,
                        onValueChange = { v -> onUpdateConfig { it.copy(enforcedProxyServer = v) } },
                        label = { Text("Proxy Perusahaan Terkunci") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = c.authServerAllowlist,
                        onValueChange = { v -> onUpdateConfig { it.copy(authServerAllowlist = v) } },
                        label = { Text("Daftar Izin Server SSO (AuthServerAllowlist)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    EnterpriseSwitch("Kerberos / Negotiate SSO", "Login otomatis ke intranet Active Directory", c.kerberosNegotiateEnabled, "toggle_kerberos") { v ->
                        onUpdateConfig { it.copy(kerberosNegotiateEnabled = v) }
                    }
                    EnterpriseSwitch("Fallback Autentikasi NTLM", "Dukungan portal jaringan lokal lawas", c.ntlmFallbackEnabled, "toggle_ntlm") { v ->
                        onUpdateConfig { it.copy(ntlmFallbackEnabled = v) }
                    }
                    EnterpriseSwitch("Blokir Lewati Galat SSL", "Hilangkan tombol tetap lanjutkan peringatan sertifikat", c.disableCertErrorBypass, "toggle_no_cert_bypass") { v ->
                        onUpdateConfig { it.copy(disableCertErrorBypass = v) }
                    }
                    EnterpriseSwitch("Kartu Pintar / Modul PKCS#11", "Autentikasi e-KTP atau ID Card pegawai", c.smartCardPkcs11Enabled, "toggle_pkcs11") { v ->
                        onUpdateConfig { it.copy(smartCardPkcs11Enabled = v) }
                    }
                    EnterpriseSwitch("Wajib Kunci Fisik FIDO2", "Lindungi situs sensitif dengan hardware key", c.requireHardwareSecurityKey, "toggle_fido2") { v ->
                        onUpdateConfig { it.copy(requireHardwareSecurityKey = v) }
                    }
                    EnterpriseSwitch("Blokir Remote Debugging", "Matikan argumen pengambilan data sesi luar", c.disableRemoteDebuggingPort, "toggle_no_remote_dbg") { v ->
                        onUpdateConfig { it.copy(disableRemoteDebuggingPort = v) }
                    }
                    EnterpriseSwitch("Kunci Halaman Flags", "Cegah perubahan fitur eksperimen", c.disableExperimentalFlags, "toggle_no_flags") { v ->
                        onUpdateConfig { it.copy(disableExperimentalFlags = v) }
                    }
                    EnterpriseSwitch("Matikan Terjemahan & Ejaan Cloud", "Jaga teks tidak dikirim ke server luar", c.disableTranslate || c.disableCloudSpellcheck, "toggle_no_translate_spell") { v ->
                        onUpdateConfig { it.copy(disableTranslate = v, disableCloudSpellcheck = v) }
                    }

                    Text("Tingkat Safe Browsing", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SafeBrowsingLockLevel.entries.forEach { lvl ->
                            FilterChip(
                                selected = c.safeBrowsingLevel == lvl,
                                onClick = { onUpdateConfig { it.copy(safeBrowsingLevel = lvl) } },
                                label = { Text(lvl.label) }
                            )
                        }
                    }

                    Text("Zoom Bawaan: ${c.defaultZoomPercent}%", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = c.defaultZoomPercent.toFloat(),
                        onValueChange = { v -> onUpdateConfig { it.copy(defaultZoomPercent = v.toInt()) } },
                        valueRange = 75f..175f,
                        steps = 9
                    )

                    Text("Aturan Sertifikat Klien Otomatis", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = certDomain,
                            onValueChange = { certDomain = it },
                            label = { Text("Domain") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = certIssuer,
                            onValueChange = { certIssuer = it },
                            label = { Text("Issuer CN") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            onAddClientCertRule(certDomain, certIssuer)
                            certDomain = ""; certIssuer = ""
                        },
                        enabled = certDomain.isNotBlank() && certIssuer.isNotBlank()
                    ) { Text("Tambah Aturan Sertifikat") }
                    state.clientCertRules.forEach { rule ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${rule.domainPattern} → ${rule.issuerCn}", style = MaterialTheme.typography.bodySmall)
                            OutlinedButton(onClick = { onRemoveClientCertRule(rule.id) }) { Text("Hapus") }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun EnterpriseSwitch(
    title: String,
    subtitle: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = Modifier.testTag(tag))
    }
}
