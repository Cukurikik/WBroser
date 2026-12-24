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
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FilePresent
import androidx.compose.material.icons.filled.Phishing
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.securityhardening.domain.SecurityHardeningEngine
import com.example.securityhardening.domain.SecurityHardeningUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DomPhishingShieldPanel(
    secState: SecurityHardeningUiState,
    activeUrl: String,
    viewModel: SecurityHardeningViewModel
) {
    val s = secState.settings
    var wasmDomainInput by remember { mutableStateOf("") }
    var testUrlInput by remember(activeUrl) { mutableStateOf(activeUrl) }
    var archiveEntryInput by remember { mutableStateOf("../../evil.sh") }
    var testResultMsg by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        if (secState.sriFailureActiveOnPage) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Text(
                        "Indikator SRI Merah: File skrip eksternal di halaman ini gagal verifikasi hash Subresource Integrity.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        item {
            Card {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Code, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("CSP, Header Keamanan, DOM & Eksekusi Skrip", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    SecSwitchRow("Strict MIME Sniffing (X-Content-Type-Options: nosniff)", s.strictMimeNosniff) { v ->
                        viewModel.updateSettings { it.copy(strictMimeNosniff = v) }
                    }
                    SecSwitchRow("Penegakan X-Frame-Options (Anti-Clickjacking)", s.enforceXFrameOptions) { v ->
                        viewModel.updateSettings { it.copy(enforceXFrameOptions = v) }
                    }
                    SecSwitchRow("CSP Frame-Ancestors & Form-Action", s.enforceFrameAncestorsCsp && s.enforceFormActionCsp) { v ->
                        viewModel.updateSettings { it.copy(enforceFrameAncestorsCsp = v, enforceFormActionCsp = v) }
                    }
                    SecSwitchRow("Pencegahan Pembajakan Tag <base>", s.baseUriHijackGuard) { v ->
                        viewModel.updateSettings { it.copy(baseUriHijackGuard = v) }
                    }
                    SecSwitchRow("Blokir Tag Lawas (<object>, <embed>, <applet>)", s.blockLegacyObjectEmbed) { v ->
                        viewModel.updateSettings { it.copy(blockLegacyObjectEmbed = v) }
                    }
                    SecSwitchRow("Verifikasi Nonce & Hash Skrip Inline", s.scriptNonceHashVerify) { v ->
                        viewModel.updateSettings { it.copy(scriptNonceHashVerify = v) }
                    }
                    SecSwitchRow("Audit Trusted Types (eval / document.write / innerHTML)", s.trustedTypesSinkAudit) { v ->
                        viewModel.updateSettings { it.copy(trustedTypesSinkAudit = v) }
                    }
                    SecSwitchRow("Mitigasi DOM Clobbering & Prototype Pollution", s.domClobberingMitigation && s.prototypePollutionGuard) { v ->
                        viewModel.updateSettings { it.copy(domClobberingMitigation = v, prototypePollutionGuard = v) }
                    }
                    SecSwitchRow("Matikan JavaScript eval() & new Function() Global", s.disableGlobalEval) { v ->
                        viewModel.updateSettings { it.copy(disableGlobalEval = v) }
                    }
                    SecSwitchRow("Matikan WebAssembly pada Situs Tak Tepercaya", s.wasmUntrustedDisable) { v ->
                        viewModel.updateSettings { it.copy(wasmUntrustedDisable = v) }
                    }
                    SecSwitchRow("Reset Konteks Keamanan WebGL (Tainted Canvas)", s.webglSecurityContextReset) { v ->
                        viewModel.updateSettings { it.copy(webglSecurityContextReset = v) }
                    }
                    SecSwitchRow("Putuskan window.opener pada target=\"_blank\"", s.autoNoopenerTargetBlank) { v ->
                        viewModel.updateSettings { it.copy(autoNoopenerTargetBlank = v) }
                    }
                    SecSwitchRow("Indikator Kegagalan Subresource Integrity (SRI)", s.sriFailureIndicator) { v ->
                        viewModel.updateSettings { it.copy(sriFailureIndicator = v) }
                    }
                    SecSwitchRow("Blokir Pemindaian Port Localhost (127.0.0.1)", s.localhostPortScanBlocker) { v ->
                        viewModel.updateSettings { it.copy(localhostPortScanBlocker = v) }
                    }
                    SecSwitchRow("Blokir WebSocket ws:// dalam Halaman HTTPS", s.wsMixedContentBlock) { v ->
                        viewModel.updateSettings { it.copy(wsMixedContentBlock = v) }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = wasmDomainInput,
                            onValueChange = { wasmDomainInput = it },
                            label = { Text("Domain Tepercaya WebAssembly") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            viewModel.toggleStringList(s.wasmTrustedDomains, wasmDomainInput, true) { st, l ->
                                st.copy(wasmTrustedDomains = l)
                            }
                            wasmDomainInput = ""
                        }) { Text("Izinkan") }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        s.wasmTrustedDomains.forEach { d ->
                            AssistChip(
                                onClick = {
                                    viewModel.toggleStringList(s.wasmTrustedDomains, d, false) { st, l ->
                                        st.copy(wasmTrustedDomains = l)
                                    }
                                },
                                label = { Text("Wasm: $d ✕") }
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
                        Icon(Icons.Filled.Phishing, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Anti-Phishing, IDN, Spoofing & Jebakan Navigasi", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = testUrlInput,
                            onValueChange = { testUrlInput = it },
                            label = { Text("Periksa URL (IDN, Typosquat, Shortener)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val warn = viewModel.inspectUrlWarnings(testUrlInput)
                                testResultMsg = warn ?: "URL lolos pemeriksaan IDN, peniruan merek, dan TLD berisiko"
                            },
                            modifier = Modifier.testTag("sec_inspect_url_btn")
                        ) { Text("Periksa") }
                    }
                    testResultMsg?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary) }

                    SecSwitchRow("Peringatan Reverse Tabnabbing Tab Latar", s.reverseTabnabbingAlert) { v ->
                        viewModel.updateSettings { it.copy(reverseTabnabbingAlert = v) }
                    }
                    SecSwitchRow("Tampilkan Punycode IDN Homograph (xn--)", s.idnHomographVisualWarn) { v ->
                        viewModel.updateSettings { it.copy(idnHomographVisualWarn = v) }
                    }
                    SecSwitchRow("Deteksi Peniruan Merek (Typosquatting)", s.brandImpersonationCheck) { v ->
                        viewModel.updateSettings { it.copy(brandImpersonationCheck = v) }
                    }
                    SecSwitchRow("Peringatan TLD Berisiko di Halaman Login", s.suspiciousTldWarning) { v ->
                        viewModel.updateSettings { it.copy(suspiciousTldWarning = v) }
                    }
                    SecSwitchRow("Pengurai Tujuan Tautan Pendek (bit.ly / t.co)", s.urlShortenerExpander) { v ->
                        viewModel.updateSettings { it.copy(urlShortenerExpander = v) }
                    }
                    SecSwitchRow("Pindai Phishing Otomatis Saat Menempel URL", s.pastedUrlPhishingCheck) { v ->
                        viewModel.updateSettings { it.copy(pastedUrlPhishingCheck = v) }
                    }
                    SecSwitchRow("Kunci Navigasi Drag-and-Drop File Lokal", s.dragAndDropNavLock) { v ->
                        viewModel.updateSettings { it.copy(dragAndDropNavLock = v) }
                    }
                    SecSwitchRow("Pita Petunjuk Keluar Layar Penuh", s.fullscreenExitInstructionBanner) { v ->
                        viewModel.updateSettings { it.copy(fullscreenExitInstructionBanner = v) }
                    }
                    SecSwitchRow("Deteksi Overlay Bilah Alamat Palsu", s.fakeAddressBarSpoofGuard) { v ->
                        viewModel.updateSettings { it.copy(fakeAddressBarSpoofGuard = v) }
                    }
                    SecSwitchRow("Anti-Clickjacking & Kunci Fokus Popup Izin", s.permissionPromptAntiClickjack && s.permissionPromptFocusLock) { v ->
                        viewModel.updateSettings { it.copy(permissionPromptAntiClickjack = v, permissionPromptFocusLock = v) }
                    }
                    SecSwitchRow("Blokir Banjir Dialog alert() / confirm()", s.antiAlertConfirmLoopBlock) { v ->
                        viewModel.updateSettings { it.copy(antiAlertConfirmLoopBlock = v) }
                    }
                    SecSwitchRow("Cegah Spam History API pada Tombol Back", s.historyApiSpamTrapGuard) { v ->
                        viewModel.updateSettings { it.copy(historyApiSpamTrapGuard = v) }
                    }
                    SecSwitchRow("Abaikan Dialog BeforeUnload Tanpa Interaksi", s.beforeUnloadAbuseBlock) { v ->
                        viewModel.updateSettings { it.copy(beforeUnloadAbuseBlock = v) }
                    }
                }
            }
        }

        item {
            Card {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.FilePresent, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Unduhan, Arsip, Clipboard & Pengisian Sandi", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    SecSwitchRow("Catat URL Asal & Perujuk File Unduhan", s.downloadOriginTagging) { v ->
                        viewModel.updateSettings { it.copy(downloadOriginTagging = v) }
                    }
                    SecSwitchRow("Peringatan Ekstensi Ganda & Filter RTLO Unicode", s.doubleExtensionWarning && s.rtloFilenameFilter) { v ->
                        viewModel.updateSettings { it.copy(doubleExtensionWarning = v, rtloFilenameFilter = v) }
                    }
                    SecSwitchRow("Proteksi Zip-Slip & Deteksi Zip-Bomb Arsip", s.archiveZipSlipProtection && s.archiveZipBombDetection) { v ->
                        viewModel.updateSettings { it.copy(archiveZipSlipProtection = v, archiveZipBombDetection = v) }
                    }
                    SecSwitchRow("Peringatan File SVG Mengandung Skrip", s.svgScriptableWarning) { v ->
                        viewModel.updateSettings { it.copy(svgScriptableWarning = v) }
                    }
                    SecSwitchRow("Blokir Unduhan Otomatis (Drive-By) & Multi-Unduhan", s.driveByDownloadBlocker && s.multipleDownloadsLimitPrompt) { v ->
                        viewModel.updateSettings { it.copy(driveByDownloadBlocker = v, multipleDownloadsLimitPrompt = v) }
                    }
                    SecSwitchRow("Peringatan Arsip Terenkripsi & Cegah Eksekusi Diam", s.encryptedArchiveScanWarn && s.preventSilentFileExecution) { v ->
                        viewModel.updateSettings { it.copy(encryptedArchiveScanWarn = v, preventSilentFileExecution = v) }
                    }
                    SecSwitchRow("Sanitizer Gambar Clipboard & Anti Clipboard-Bomb", s.clipboardImageSanitizer && s.clipboardBombProtection) { v ->
                        viewModel.updateSettings { it.copy(clipboardImageSanitizer = v, clipboardBombProtection = v) }
                    }
                    SecSwitchRow("Cocokkan Domain & HTTPS Persis Saat Isi Sandi", s.autofillDomainStrictMatch) { v ->
                        viewModel.updateSettings { it.copy(autofillDomainStrictMatch = v) }
                    }
                    SecSwitchRow("Peringatan Isi Sandi ke Subdomain Asing", s.subdomainPasswordFillWarn) { v ->
                        viewModel.updateSettings { it.copy(subdomainPasswordFillWarn = v) }
                    }
                    SecSwitchRow("Paksa Izinkan Paste di Kolom Kata Sandi", s.passwordInputPasteUnblock) { v ->
                        viewModel.updateSettings { it.copy(passwordInputPasteUnblock = v) }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = archiveEntryInput,
                            onValueChange = { archiveEntryInput = it },
                            label = { Text("Uji Entri Arsip (Zip-Slip)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(onClick = {
                            val err = SecurityHardeningEngine.validateArchiveEntrySafe(archiveEntryInput, 100L, 200L)
                            viewModel.showBanner(err ?: "Entri arsip aman untuk diekstrak")
                        }) { Text("Uji") }
                    }

                    if (secState.downloadAudits.isNotEmpty()) {
                        Text("Audit Asal Unduhan Terbaru", style = MaterialTheme.typography.labelMedium)
                        secState.downloadAudits.take(5).forEach { a ->
                            Text(
                                "${a.filename} <- ${a.originUrl.take(45)}",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
