package com.example.downloadpro.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.downloadpro.domain.ConflictPolicy
import com.example.downloadpro.domain.DownloadProSettings
import com.example.downloadpro.domain.DownloadProUiState
import com.example.downloadpro.domain.ImageSaveFormat
import com.example.downloadpro.domain.PostDownloadAction
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DownloadEngineSettingsPanel(
    state: DownloadProUiState,
    onUpdateSettings: ((DownloadProSettings) -> DownloadProSettings) -> Unit,
    onAddDomainRule: (String, String) -> Unit,
    onRemoveDomainRule: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = state.settings
    var newDomain by remember { mutableStateOf("") }
    var newFolder by remember { mutableStateOf("") }
    var aria2UrlDraft by remember(s.aria2RpcUrl) { mutableStateOf(s.aria2RpcUrl) }
    var aria2SecretDraft by remember(s.aria2RpcSecret) { mutableStateOf(s.aria2RpcSecret) }
    var proxyDraft by remember(s.defaultProxyOverride) { mutableStateOf(s.defaultProxyOverride) }
    var bypassVpnDraft by remember(s.bypassVpnDomains) { mutableStateOf(s.bypassVpnDomains) }
    var smbDraft by remember(s.smbSharePath) { mutableStateOf(s.smbSharePath) }
    var extSchemeDraft by remember(s.externalManagerScheme) { mutableStateOf(s.externalManagerScheme) }

    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("download_engine_settings_list"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SettingsSectionCard(icon = Icons.Filled.Speed, title = "Mesin Segmen & Kecepatan") {
                SliderSettingRow(
                    label = "Maksimum Segmen Paralel",
                    valueText = "${s.maxSegments} koneksi",
                    value = s.maxSegments.toFloat(),
                    range = 1f..32f,
                    steps = 30,
                    testTag = "dl_max_segments_slider",
                    onValueChange = { v -> onUpdateSettings { it.copy(maxSegments = v.roundToInt().coerceIn(1, 32)) } }
                )
                SliderSettingRow(
                    label = "Batas Koneksi per Host",
                    valueText = "${s.perHostConnectionLimit} koneksi",
                    value = s.perHostConnectionLimit.toFloat(),
                    range = 1f..16f,
                    steps = 14,
                    testTag = "dl_per_host_limit_slider",
                    onValueChange = { v -> onUpdateSettings { it.copy(perHostConnectionLimit = v.roundToInt().coerceIn(1, 16)) } }
                )
                SwitchSettingRow(
                    title = "Pemecahan Segmen Dinamis",
                    subtitle = "Bagi ulang sisa segmen ke koneksi yang sudah selesai",
                    checked = s.dynamicSegmentSplitting,
                    testTag = "dl_dynamic_split_switch",
                    onCheckedChange = { c -> onUpdateSettings { it.copy(dynamicSegmentSplitting = c) } }
                )
                SwitchSettingRow(
                    title = "Penjadwal Bandwidth per Jam",
                    subtitle = "Batasi kecepatan siang & buka penuh mulai jam ${s.nightUnlimitedStartHour}:00",
                    checked = s.bandwidthScheduleEnabled,
                    testTag = "dl_bw_schedule_switch",
                    onCheckedChange = { c -> onUpdateSettings { it.copy(bandwidthScheduleEnabled = c) } }
                )
                if (s.bandwidthScheduleEnabled) {
                    SliderSettingRow(
                        label = "Batas Kecepatan Siang",
                        valueText = "${s.dayBandwidthCapKbps} KB/d",
                        value = s.dayBandwidthCapKbps.toFloat(),
                        range = 128f..10240f,
                        steps = 19,
                        testTag = "dl_day_cap_slider",
                        onValueChange = { v -> onUpdateSettings { it.copy(dayBandwidthCapKbps = v.roundToInt()) } }
                    )
                    SliderSettingRow(
                        label = "Jam Mulai Tanpa Batas",
                        valueText = "${s.nightUnlimitedStartHour}:00",
                        value = s.nightUnlimitedStartHour.toFloat(),
                        range = 18f..23f,
                        steps = 4,
                        testTag = "dl_night_hour_slider",
                        onValueChange = { v -> onUpdateSettings { it.copy(nightUnlimitedStartHour = v.roundToInt()) } }
                    )
                }
                SliderSettingRow(
                    label = "Buffer Tulis RAM",
                    valueText = "${s.ramWriteBufferMb} MB",
                    value = s.ramWriteBufferMb.toFloat(),
                    range = 1f..32f,
                    steps = 30,
                    testTag = "dl_ram_buffer_slider",
                    onValueChange = { v -> onUpdateSettings { it.copy(ramWriteBufferMb = v.roundToInt()) } }
                )
                SliderSettingRow(
                    label = "Batas Waktu Stall",
                    valueText = "${s.stallTimeoutSeconds} dtk",
                    value = s.stallTimeoutSeconds.toFloat(),
                    range = 10f..120f,
                    steps = 10,
                    testTag = "dl_stall_timeout_slider",
                    onValueChange = { v -> onUpdateSettings { it.copy(stallTimeoutSeconds = v.roundToInt()) } }
                )
                Text("Aksi Setelah Semua Selesai", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    PostDownloadAction.entries.forEach { action ->
                        FilterChip(
                            selected = s.postDownloadAction == action,
                            onClick = { onUpdateSettings { it.copy(postDownloadAction = action) } },
                            label = { Text(action.label) },
                            modifier = Modifier.testTag("dl_post_action_${action.name.lowercase()}")
                        )
                    }
                }
            }
        }

        item {
            SettingsSectionCard(icon = Icons.Filled.Storage, title = "Integritas Disk & Nama File") {
                SwitchSettingRow(
                    title = "Pelindung Ekstensi .part",
                    subtitle = "Simpan sebagai berkas sementara hingga seluruh byte utuh",
                    checked = s.usePartExtensionGuard,
                    testTag = "dl_part_guard_switch",
                    onCheckedChange = { c -> onUpdateSettings { it.copy(usePartExtensionGuard = c) } }
                )
                SwitchSettingRow(
                    title = "Ganti Nama Atomik Saat Selesai",
                    subtitle = "Pindahkan ke nama akhir hanya setelah verifikasi lulus",
                    checked = s.atomicRenameOnComplete,
                    testTag = "dl_atomic_rename_switch",
                    onCheckedChange = { c -> onUpdateSettings { it.copy(atomicRenameOnComplete = c) } }
                )
                SwitchSettingRow(
                    title = "Pra-Alokasi Ruang Disk",
                    subtitle = "Cegah kehabisan penyimpanan di tengah unduhan besar",
                    checked = s.preAllocateDiskSpace,
                    testTag = "dl_prealloc_switch",
                    onCheckedChange = { c -> onUpdateSettings { it.copy(preAllocateDiskSpace = c) } }
                )
                SwitchSettingRow(
                    title = "Penulisan Sparse File",
                    subtitle = "Tulis segmen paralel tanpa menulis nol di awal",
                    checked = s.sparseFileWriting,
                    testTag = "dl_sparse_switch",
                    onCheckedChange = { c -> onUpdateSettings { it.copy(sparseFileWriting = c) } }
                )
                SwitchSettingRow(
                    title = "Pertahankan Header Last-Modified",
                    subtitle = "Sinkronkan tanggal berkas dengan waktu asli di server",
                    checked = s.preserveLastModified,
                    testTag = "dl_last_mod_switch",
                    onCheckedChange = { c -> onUpdateSettings { it.copy(preserveLastModified = c) } }
                )
                SwitchSettingRow(
                    title = "Sanitasi & Pemotongan Nama File",
                    subtitle = "Hapus karakter terlarang dan batasi ${s.maxFilenameLength} karakter",
                    checked = s.sanitizeFilenames,
                    testTag = "dl_sanitize_switch",
                    onCheckedChange = { c -> onUpdateSettings { it.copy(sanitizeFilenames = c) } }
                )
                SwitchSettingRow(
                    title = "Periksa Checksum Sidecar Otomatis",
                    subtitle = "Cari berkas .sha256/.md5/.sha512 pendamping",
                    checked = s.autoCheckSidecarChecksum,
                    testTag = "dl_sidecar_switch",
                    onCheckedChange = { c -> onUpdateSettings { it.copy(autoCheckSidecarChecksum = c) } }
                )
                SwitchSettingRow(
                    title = "Validasi Tanda Tangan PGP/ASC",
                    subtitle = "Periksa ketersediaan berkas tanda tangan publik",
                    checked = s.pgpVerificationEnabled,
                    testTag = "dl_pgp_switch",
                    onCheckedChange = { c -> onUpdateSettings { it.copy(pgpVerificationEnabled = c) } }
                )
                SwitchSettingRow(
                    title = "Simpan Header HTTP Mentah",
                    subtitle = "Lampiran berkas .headers untuk analisis pengembang",
                    checked = s.saveRawResponseHeaders,
                    testTag = "dl_raw_headers_switch",
                    onCheckedChange = { c -> onUpdateSettings { it.copy(saveRawResponseHeaders = c) } }
                )
                SwitchSettingRow(
                    title = "Deteksi Duplikat ETag/Ukuran & Smart Skip",
                    subtitle = "Hindari mengunduh ulang berkas yang sudah ada",
                    checked = s.detectDuplicateByEtagOrSize && s.smartSkipExisting,
                    testTag = "dl_dup_detect_switch",
                    onCheckedChange = { c ->
                        onUpdateSettings { it.copy(detectDuplicateByEtagOrSize = c, smartSkipExisting = c) }
                    }
                )
                Text("Kebijakan Konflik Nama", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ConflictPolicy.entries.forEach { policy ->
                        FilterChip(
                            selected = s.conflictPolicy == policy,
                            onClick = { onUpdateSettings { it.copy(conflictPolicy = policy) } },
                            label = { Text(policy.label) },
                            modifier = Modifier.testTag("dl_conflict_${policy.name.lowercase()}")
                        )
                    }
                }
            }
        }

        item {
            SettingsSectionCard(icon = Icons.Filled.Folder, title = "Perutean Folder & Otomatisasi") {
                SwitchSettingRow(
                    title = "Kelompokkan Folder per MIME",
                    subtitle = "Pisahkan Dokumen, Gambar, Video, Audio, dan Arsip",
                    checked = s.autoFolderByMime,
                    testTag = "dl_folder_mime_switch",
                    onCheckedChange = { c -> onUpdateSettings { it.copy(autoFolderByMime = c) } }
                )
                SwitchSettingRow(
                    title = "Subfolder Tanggal Otomatis",
                    subtitle = "Simpan di folder tahun-bulan-hari",
                    checked = s.autoFolderByDate,
                    testTag = "dl_folder_date_switch",
                    onCheckedChange = { c -> onUpdateSettings { it.copy(autoFolderByDate = c) } }
                )
                SwitchSettingRow(
                    title = "Dropzone Mengambang",
                    subtitle = "Tombol cepat untuk menempel URL dari papan klip",
                    checked = s.floatingDropzoneEnabled,
                    testTag = "dl_dropzone_switch",
                    onCheckedChange = { c -> onUpdateSettings { it.copy(floatingDropzoneEnabled = c) } }
                )
                SwitchSettingRow(
                    title = "Mode Unduhan Hening",
                    subtitle = "Sembunyikan pop-up notifikasi kemajuan",
                    checked = s.silentDownloadMode,
                    testTag = "dl_silent_switch",
                    onCheckedChange = { c -> onUpdateSettings { it.copy(silentDownloadMode = c) } }
                )
                SwitchSettingRow(
                    title = "Progres Mini pada Favicon Tab",
                    subtitle = "Tampilkan indikator progres saat tab mengunduh",
                    checked = s.miniFaviconProgress,
                    testTag = "dl_favicon_prog_switch",
                    onCheckedChange = { c -> onUpdateSettings { it.copy(miniFaviconProgress = c) } }
                )
                SwitchSettingRow(
                    title = "Hapus Installer Lama (>30 Hari)",
                    subtitle = "Tandai berkas installer usang untuk dibersihkan",
                    checked = s.autoDeleteInstallers30Days,
                    testTag = "dl_cleanup_installer_switch",
                    onCheckedChange = { c -> onUpdateSettings { it.copy(autoDeleteInstallers30Days = c) } }
                )
                SwitchSettingRow(
                    title = "Peringatan Arsip/Eksekusi Otomatis",
                    subtitle = "Minta konfirmasi sebelum unduhan arsip dimulai sendiri",
                    checked = s.warnAutoDownloadArchives,
                    testTag = "dl_warn_archive_switch",
                    onCheckedChange = { c -> onUpdateSettings { it.copy(warnAutoDownloadArchives = c) } }
                )
                SwitchSettingRow(
                    title = "Bunyi Peringatan Selesai",
                    subtitle = "Mainkan nada singkat saat berkas selesai diunduh",
                    checked = s.soundAlertEnabled,
                    testTag = "dl_sound_alert_switch",
                    onCheckedChange = { c -> onUpdateSettings { it.copy(soundAlertEnabled = c) } }
                )

                Spacer(Modifier.height(4.dp))
                Text("Aturan Folder per Domain", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newDomain,
                        onValueChange = { newDomain = it },
                        label = { Text("Domain") },
                        placeholder = { Text("github.com") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("dl_rule_domain_input")
                    )
                    OutlinedTextField(
                        value = newFolder,
                        onValueChange = { newFolder = it },
                        label = { Text("Subfolder") },
                        placeholder = { Text("Kode") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("dl_rule_folder_input")
                    )
                }
                Button(
                    onClick = {
                        if (newDomain.isNotBlank() && newFolder.isNotBlank()) {
                            onAddDomainRule(newDomain.trim(), newFolder.trim())
                            newDomain = ""
                            newFolder = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("dl_add_domain_rule_btn")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Text("  Tambah Aturan Domain")
                }
            }
        }

        items(state.domainRules, key = { it.id }) { rule ->
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(rule.domainPattern, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text("Folder: ${rule.subfolder}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(
                        onClick = { onRemoveDomainRule(rule.id) },
                        modifier = Modifier.testTag("dl_remove_rule_${rule.id}")
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = "Hapus aturan domain")
                    }
                }
            }
        }

        item {
            SettingsSectionCard(icon = Icons.Filled.NetworkCheck, title = "Jaringan, Baterai & Integrasi Eksternal") {
                SliderSettingRow(
                    label = "Jeda Otomatis Jaringan Metered",
                    valueText = "${s.autoPauseOnMeteredMb} MB",
                    value = s.autoPauseOnMeteredMb.toFloat(),
                    range = 10f..500f,
                    steps = 48,
                    testTag = "dl_metered_slider",
                    onValueChange = { v -> onUpdateSettings { it.copy(autoPauseOnMeteredMb = v.roundToInt()) } }
                )
                SliderSettingRow(
                    label = "Jeda Otomatis Baterai Rendah",
                    valueText = "${s.autoPauseLowBatteryPercent}%",
                    value = s.autoPauseLowBatteryPercent.toFloat(),
                    range = 5f..50f,
                    steps = 8,
                    testTag = "dl_battery_slider",
                    onValueChange = { v -> onUpdateSettings { it.copy(autoPauseLowBatteryPercent = v.roundToInt()) } }
                )
                SwitchSettingRow(
                    title = "Lanjutkan Otomatis Saat Terhubung",
                    subtitle = "Sambungkan ulang antrean saat sinyal kembali stabil",
                    checked = s.autoResumeOnReconnect,
                    testTag = "dl_auto_resume_switch",
                    onCheckedChange = { c -> onUpdateSettings { it.copy(autoResumeOnReconnect = c) } }
                )
                SwitchSettingRow(
                    title = "Fallback IPv4 Dual-Stack",
                    subtitle = "Beralih ke IPv4 jika koneksi IPv6 terhambat",
                    checked = s.dualStackIpv4Fallback,
                    testTag = "dl_ipv4_fallback_switch",
                    onCheckedChange = { c -> onUpdateSettings { it.copy(dualStackIpv4Fallback = c) } }
                )
                SwitchSettingRow(
                    title = "Lanjutkan Sesi TLS",
                    subtitle = "Percepat jabat tangan ulang saat menyambung segmen",
                    checked = s.tlsSessionResume,
                    testTag = "dl_tls_resume_switch",
                    onCheckedChange = { c -> onUpdateSettings { it.copy(tlsSessionResume = c) } }
                )
                SwitchSettingRow(
                    title = "Mode Streaming Hemat Memori",
                    subtitle = "Tulis langsung bertahap agar ramah perangkat RAM kecil",
                    checked = s.lowMemoryStreamingMode,
                    testTag = "dl_low_mem_switch",
                    onCheckedChange = { c -> onUpdateSettings { it.copy(lowMemoryStreamingMode = c) } }
                )
                OutlinedTextField(
                    value = aria2UrlDraft,
                    onValueChange = {
                        aria2UrlDraft = it
                        onUpdateSettings { st -> st.copy(aria2RpcUrl = it) }
                    },
                    label = { Text("Endpoint JSON-RPC aria2") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("dl_aria2_url_input")
                )
                OutlinedTextField(
                    value = aria2SecretDraft,
                    onValueChange = {
                        aria2SecretDraft = it
                        onUpdateSettings { st -> st.copy(aria2RpcSecret = it) }
                    },
                    label = { Text("Token Secret aria2 (Opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("dl_aria2_secret_input")
                )
                OutlinedTextField(
                    value = proxyDraft,
                    onValueChange = {
                        proxyDraft = it
                        onUpdateSettings { st -> st.copy(defaultProxyOverride = it) }
                    },
                    label = { Text("Override Proxy Khusus Unduhan") },
                    placeholder = { Text("http://127.0.0.1:8080") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("dl_proxy_override_input")
                )
                OutlinedTextField(
                    value = bypassVpnDraft,
                    onValueChange = {
                        bypassVpnDraft = it
                        onUpdateSettings { st -> st.copy(bypassVpnDomains = it) }
                    },
                    label = { Text("Domain Lewati VPN (pisahkan koma)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("dl_bypass_vpn_input")
                )
                OutlinedTextField(
                    value = smbDraft,
                    onValueChange = {
                        smbDraft = it
                        onUpdateSettings { st -> st.copy(smbSharePath = it) }
                    },
                    label = { Text("Jalur Berbagi SMB/LAN (Opsional)") },
                    placeholder = { Text("smb://nas.local/downloads") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("dl_smb_path_input")
                )
                OutlinedTextField(
                    value = extSchemeDraft,
                    onValueChange = {
                        extSchemeDraft = it
                        onUpdateSettings { st -> st.copy(externalManagerScheme = it) }
                    },
                    label = { Text("Skema Manajer Eksternal (Opsional)") },
                    placeholder = { Text("adm:// atau 1dm://") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("dl_ext_scheme_input")
                )
            }
        }

        item {
            SettingsSectionCard(icon = Icons.Filled.Image, title = "Konversi Gambar & Batch Media") {
                Text("Format Simpan Gambar", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ImageSaveFormat.entries.forEach { fmt ->
                        FilterChip(
                            selected = s.imageSaveFormat == fmt,
                            onClick = { onUpdateSettings { it.copy(imageSaveFormat = fmt) } },
                            label = { Text(fmt.label) },
                            modifier = Modifier.testTag("dl_img_fmt_${fmt.name.lowercase()}")
                        )
                    }
                }
                SliderSettingRow(
                    label = "Kualitas Kompresi JPEG/WebP",
                    valueText = "${s.jpegQualityPercent}%",
                    value = s.jpegQualityPercent.toFloat(),
                    range = 50f..100f,
                    steps = 49,
                    testTag = "dl_jpeg_quality_slider",
                    onValueChange = { v -> onUpdateSettings { it.copy(jpegQualityPercent = v.roundToInt()) } }
                )
                SliderSettingRow(
                    label = "Digit Penomoran Batch",
                    valueText = "${s.batchZeroPadDigits} digit",
                    value = s.batchZeroPadDigits.toFloat(),
                    range = 1f..5f,
                    steps = 3,
                    testTag = "dl_zero_pad_slider",
                    onValueChange = { v -> onUpdateSettings { it.copy(batchZeroPadDigits = v.roundToInt()) } }
                )
                SliderSettingRow(
                    label = "Resolusi Minimum Gambar",
                    valueText = "${s.batchMinImageWidth}×${s.batchMinImageHeight} px",
                    value = s.batchMinImageWidth.toFloat(),
                    range = 100f..2400f,
                    steps = 22,
                    testTag = "dl_min_img_slider",
                    onValueChange = { v ->
                        val w = v.roundToInt()
                        onUpdateSettings { it.copy(batchMinImageWidth = w, batchMinImageHeight = (w * 3) / 4) }
                    }
                )
                SwitchSettingRow(
                    title = "Hapus Profil Warna ICC",
                    subtitle = "Perkecil ukuran berkas gambar saat menyimpan massal",
                    checked = s.stripColorProfile,
                    testTag = "dl_strip_icc_switch",
                    onCheckedChange = { c -> onUpdateSettings { it.copy(stripColorProfile = c) } }
                )
                SwitchSettingRow(
                    title = "Patuhi robots.txt",
                    subtitle = "Hormati aturan akses otomatis pada ekstraksi batch",
                    checked = s.respectRobotsTxt,
                    testTag = "dl_robots_switch",
                    onCheckedChange = { c -> onUpdateSettings { it.copy(respectRobotsTxt = c) } }
                )
            }
        }

        item {
            SettingsSectionCard(icon = Icons.Filled.Security, title = "Protokol BitTorrent") {
                SwitchSettingRow(
                    title = "Wajibkan Enkripsi BitTorrent",
                    subtitle = "Lindungi koneksi peer dari pembatasan trafik",
                    checked = s.btEncryptionEnforced,
                    testTag = "dl_bt_enc_switch",
                    onCheckedChange = { c -> onUpdateSettings { it.copy(btEncryptionEnforced = c) } }
                )
                SwitchSettingRow(
                    title = "Aktifkan DHT & PEX",
                    subtitle = "Temukan peer terdesentralisasi untuk file legal",
                    checked = s.btDhtPexEnabled,
                    testTag = "dl_bt_dht_switch",
                    onCheckedChange = { c -> onUpdateSettings { it.copy(btDhtPexEnabled = c) } }
                )
                SwitchSettingRow(
                    title = "Penemuan Peer Lokal (LPD)",
                    subtitle = "Percepat transfer antar perangkat di Wi-Fi sama",
                    checked = s.btLocalPeerDiscovery,
                    testTag = "dl_bt_lpd_switch",
                    onCheckedChange = { c -> onUpdateSettings { it.copy(btLocalPeerDiscovery = c) } }
                )
                SliderSettingRow(
                    label = "Batas Rasio Seed",
                    valueText = String.format("%.1fx", s.btDefaultSeedRatio),
                    value = s.btDefaultSeedRatio,
                    range = 0f..5f,
                    steps = 9,
                    testTag = "dl_bt_ratio_slider",
                    onValueChange = { v -> onUpdateSettings { it.copy(btDefaultSeedRatio = (v * 10f).roundToInt() / 10f) } }
                )
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun SettingsSectionCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            content()
        }
    }
}

@Composable
private fun SwitchSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun SliderSettingRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    testTag: String,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(valueText, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            steps = steps,
            modifier = Modifier.fillMaxWidth().testTag(testTag)
        )
    }
}
