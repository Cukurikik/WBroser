package com.example.dataprivacy.presentation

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
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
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
import com.example.dataprivacy.domain.DataPrivacyUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FingerprintDefensePanel(
    dpState: DataPrivacyUiState,
    activeUrl: String,
    clipboardUrlText: String,
    viewModel: DataPrivacyViewModel,
    onCopyCleanCurrentUrl: () -> Unit,
    onOpenCleanClipboardUrl: (String) -> Unit
) {
    val s = dpState.settings
    var tzDomainInput by remember(dpState.activeHost) { mutableStateOf(dpState.activeHost) }
    var tzZoneInput by remember { mutableStateOf("UTC") }
    var trackingParamInput by remember { mutableStateOf("") }
    var webglMaskInput by remember(s.webglRendererMaskString) { mutableStateOf(s.webglRendererMaskString) }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        item {
            Card {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CleaningServices, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Pembersihan Tautan, AMP & Referrer", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(onClick = onCopyCleanCurrentUrl, modifier = Modifier.testTag("dp_copy_clean_url_btn")) {
                            Icon(Icons.Filled.ContentCopy, null)
                            Spacer(Modifier.width(4.dp))
                            Text("Salin URL Bersih")
                        }
                        if (clipboardUrlText.startsWith("http", true)) {
                            OutlinedButton(onClick = {
                                val clean = viewModel.cleanUrlAndSave(clipboardUrlText)
                                onOpenCleanClipboardUrl(clean)
                            }) {
                                Icon(Icons.Filled.Link, null)
                                Spacer(Modifier.width(4.dp))
                                Text("Buka URL Bersih dari Clipboard")
                            }
                        }
                    }
                    dpState.lastCleanedUrl?.let {
                        Text("URL Terakhir Dibersihkan: $it", style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    PrivacySwitchRow("Bypass Otomatis Tautan Google AMP ke Situs Asli", s.ampLinkAutoBypass) { v ->
                        viewModel.updateSettings { it.copy(ampLinkAutoBypass = v) }
                    }
                    PrivacySwitchRow("Hapus Jalur Referrer Lintas Domain", s.crossDomainReferrerStripPath) { v ->
                        viewModel.updateSettings { it.copy(crossDomainReferrerStripPath = v) }
                    }
                    PrivacySwitchRow("Blokir Navigator sendBeacon API", s.blockBeaconApi) { v ->
                        viewModel.updateSettings { it.copy(blockBeaconApi = v) }
                    }
                    PrivacySwitchRow("Blokir Atribut Pelacak Tautan (<a ping>)", s.blockPingAttribute) { v ->
                        viewModel.updateSettings { it.copy(blockPingAttribute = v) }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = trackingParamInput,
                            onValueChange = { trackingParamInput = it },
                            label = { Text("Tambah Parameter Pelacak URL") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            viewModel.toggleStringSettingList(s.trackingQueryParams, trackingParamInput, true) { st, l ->
                                st.copy(trackingQueryParams = l)
                            }
                            trackingParamInput = ""
                        }) { Text("Tambah") }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        s.trackingQueryParams.forEach { p ->
                            AssistChip(
                                onClick = {
                                    viewModel.toggleStringSettingList(s.trackingQueryParams, p, false) { st, l ->
                                        st.copy(trackingQueryParams = l)
                                    }
                                },
                                label = { Text("?$p ✕") }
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
                        Icon(Icons.Filled.Fingerprint, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Pertahanan Sidik Jari Perangkat & Browser", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    PrivacySwitchRow("Batasi Daftar Font ke Font Dasar Sistem", s.fontFingerprintingDefense) { v ->
                        viewModel.updateSettings { it.copy(fontFingerprintingDefense = v) }
                    }
                    PrivacySwitchRow("Bulatkan Laporan Resolusi Layar & Jendela", s.screenResolutionRounding) { v ->
                        viewModel.updateSettings { it.copy(screenResolutionRounding = v) }
                    }
                    PrivacySwitchRow("Normalisasi Header Accept-Language", s.normalizeAcceptLanguage) { v ->
                        viewModel.updateSettings { it.copy(normalizeAcceptLanguage = v) }
                    }
                    PrivacySwitchRow("Acak Pembacaan Kanvas HTML5 (toDataURL)", s.canvasReadbackRandomize) { v ->
                        viewModel.updateSettings { it.copy(canvasReadbackRandomize = v) }
                    }
                    PrivacySwitchRow("Deteksi Ekstraksi Kanvas Tersembunyi", s.canvasPromptHiddenExtract) { v ->
                        viewModel.updateSettings { it.copy(canvasPromptHiddenExtract = v) }
                    }
                    PrivacySwitchRow("Tambahkan Noise Presisi ClientRects DOM", s.clientRectsNoise) { v ->
                        viewModel.updateSettings { it.copy(clientRectsNoise = v) }
                    }
                    PrivacySwitchRow("Reset window.name Otomatis Lintas Situs", s.resetWindowNameCrossSite) { v ->
                        viewModel.updateSettings { it.copy(resetWindowNameCrossSite = v) }
                    }
                    PrivacySwitchRow("Samarkan Panjang Riwayat Tab (history.length)", s.spoofHistoryLength) { v ->
                        viewModel.updateSettings { it.copy(spoofHistoryLength = v) }
                    }
                    PrivacySwitchRow("Lindungi Warna Tautan CSS :visited", s.protectVisitedLinkCss) { v ->
                        viewModel.updateSettings { it.copy(protectVisitedLinkCss = v) }
                    }

                    Text("Samarkan Jumlah Inti CPU (hardwareConcurrency)", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0 to "Asli", 2 to "2 Inti", 4 to "4 Inti", 8 to "8 Inti").forEach { (cores, lbl) ->
                            FilterChip(
                                selected = s.hardwareConcurrencyMask == cores,
                                onClick = { viewModel.updateSettings { it.copy(hardwareConcurrencyMask = cores) } },
                                label = { Text(lbl) }
                            )
                        }
                    }

                    Text("Samarkan Memori Perangkat (deviceMemory)", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0 to "Asli", 2 to "2 GB", 4 to "4 GB", 8 to "8 GB").forEach { (gb, lbl) ->
                            FilterChip(
                                selected = s.deviceMemoryMaskGb == gb,
                                onClick = { viewModel.updateSettings { it.copy(deviceMemoryMaskGb = gb) } },
                                label = { Text(lbl) }
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = webglMaskInput,
                            onValueChange = { webglMaskInput = it },
                            label = { Text("Penyamaran String Renderer WebGL") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            viewModel.updateSettings { it.copy(webglRendererMaskString = webglMaskInput) }
                            viewModel.showBanner("Masking renderer WebGL disimpan")
                        }) { Text("Terapkan") }
                    }
                }
            }
        }

        item {
            Card {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Penyamaran Zona Waktu & Blokir API Perangkat", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = tzDomainInput,
                            onValueChange = { tzDomainInput = it },
                            label = { Text("Domain") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = tzZoneInput,
                            onValueChange = { tzZoneInput = it },
                            label = { Text("Zona Waktu") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = { viewModel.setDomainTimezoneSpoof(tzDomainInput, tzZoneInput) }) {
                            Text("Set")
                        }
                    }
                    if (s.spoofedTimezoneByDomain.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            s.spoofedTimezoneByDomain.forEach { (dom, zone) ->
                                AssistChip(
                                    onClick = { viewModel.setDomainTimezoneSpoof(dom, null) },
                                    label = { Text("$dom -> $zone ✕") }
                                )
                            }
                        }
                    }
                    PrivacySwitchRow("Matikan Battery Status API", s.disableBatteryApi) { v ->
                        viewModel.updateSettings { it.copy(disableBatteryApi = v) }
                    }
                    PrivacySwitchRow("Blokir Sensor API (Akselerometer & Giroskop)", s.blockSensorApis) { v ->
                        viewModel.updateSettings { it.copy(blockSensorApis = v) }
                    }
                    PrivacySwitchRow("Gerbang Privasi Gamepad API (Tunggu Tombol)", s.gamepadPrivacyGate) { v ->
                        viewModel.updateSettings { it.copy(gamepadPrivacyGate = v) }
                    }
                    PrivacySwitchRow("Sembunyikan Label Kamera/Mikrofon Sebelum Izin", s.mediaDevicesEnumLock) { v ->
                        viewModel.updateSettings { it.copy(mediaDevicesEnumLock = v) }
                    }
                    PrivacySwitchRow("Matikan Antarmuka Web Speech API", s.disableWebSpeechApi) { v ->
                        viewModel.updateSettings { it.copy(disableWebSpeechApi = v) }
                    }
                }
            }
        }
    }
}
