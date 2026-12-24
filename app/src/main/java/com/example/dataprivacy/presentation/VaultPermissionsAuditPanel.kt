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
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.dataprivacy.domain.DataPrivacyEngine
import com.example.dataprivacy.domain.DataPrivacyUiState
import com.example.dataprivacy.domain.GlobalPermissionPolicy
import com.example.dataprivacy.domain.PermissionExpiryDuration
import com.example.dataprivacy.domain.PhishingSchedule
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VaultPermissionsAuditPanel(
    dpState: DataPrivacyUiState,
    activeUrl: String,
    viewModel: DataPrivacyViewModel,
    onPurgeHistoryByKeyword: (String) -> Unit,
    onClearDownloadHistoryOnly: () -> Unit,
    onClearDrmMediaLicenses: () -> Unit,
    onPurgeSslSessionCache: () -> Unit,
    onResetSitePermissions: (String) -> Unit,
    onEncryptProfileVaultNow: (String) -> Unit,
    onExportAuditFile: (String, String) -> Unit,
    onNuclearWipeConfirmed: () -> Unit
) {
    val s = dpState.settings
    var keywordInput by remember { mutableStateOf("") }
    var hstsHostInput by remember(dpState.activeHost) { mutableStateOf(dpState.activeHost) }
    var blockPwdHostInput by remember { mutableStateOf("") }
    var hidTrustedInput by remember { mutableStateOf("") }
    var vaultPassphrase by remember { mutableStateOf("") }
    var nuclearStep by remember { mutableIntStateOf(0) }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                val b = dpState.dataBreakdown
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Pratinjau Ukuran Data Penjelajahan (${String.format(Locale.US, "%.2f", b.totalMb)} MB)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Cookie: ${String.format(Locale.US, "%.2f", b.cookiesMb)} MB • Cache: ${String.format(Locale.US, "%.2f", b.cacheMb)} MB • Storage: ${String.format(Locale.US, "%.2f", b.storageMb)} MB",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "Riwayat: ${String.format(Locale.US, "%.2f", b.historyMb)} MB • Daftar Unduhan: ${String.format(Locale.US, "%.2f", b.downloadsMetaMb)} MB • Ikon Situs: ${String.format(Locale.US, "%.2f", b.faviconCacheMb)} MB",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        item {
            Card {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pembersihan Selektif & Reset Status Situs", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = keywordInput,
                            onValueChange = { keywordInput = it },
                            label = { Text("Kata kunci riwayat untuk dihapus") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            if (keywordInput.isNotBlank()) {
                                onPurgeHistoryByKeyword(keywordInput.trim())
                                keywordInput = ""
                            }
                        }) { Text("Hapus") }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = hstsHostInput,
                            onValueChange = { hstsHostInput = it },
                            label = { Text("Reset HSTS / Izin Domain") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(onClick = { viewModel.resetHstsForHost(hstsHostInput) }) {
                            Text("Reset HSTS")
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { viewModel.cleanFaviconCache() }) { Text("Segarkan Cache Ikon") }
                        OutlinedButton(onClick = onClearDownloadHistoryOnly) { Text("Hapus Daftar Unduhan") }
                        OutlinedButton(onClick = onClearDrmMediaLicenses) { Text("Hapus Lisensi Media DRM") }
                        OutlinedButton(onClick = onPurgeSslSessionCache) { Text("Kosongkan Cache Sesi SSL") }
                        OutlinedButton(onClick = { onResetSitePermissions(hstsHostInput) }) { Text("Reset Izin Situs") }
                    }
                }
            }
        }

        item {
            Card {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Security, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Kebijakan Izin Global, Durasi & Perangkat Keras", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    PermissionPolicySelectorRow("Kamera", s.defaultCameraPolicy) { p ->
                        viewModel.updateSettings { it.copy(defaultCameraPolicy = p) }
                    }
                    PermissionPolicySelectorRow("Mikrofon", s.defaultMicPolicy) { p ->
                        viewModel.updateSettings { it.copy(defaultMicPolicy = p) }
                    }
                    PermissionPolicySelectorRow("Lokasi", s.defaultLocationPolicy) { p ->
                        viewModel.updateSettings { it.copy(defaultLocationPolicy = p) }
                    }
                    PermissionPolicySelectorRow("Notifikasi", s.defaultNotificationPolicy) { p ->
                        viewModel.updateSettings { it.copy(defaultNotificationPolicy = p) }
                    }
                    Text("Masa Berlaku Izin Perangkat Keras", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PermissionExpiryDuration.entries.forEach { d ->
                            FilterChip(
                                selected = s.permissionExpiryDuration == d,
                                onClick = { viewModel.updateSettings { it.copy(permissionExpiryDuration = d) } },
                                label = { Text(d.label) }
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Kamera", "Mikrofon", "Lokasi").forEach { perm ->
                            AssistChip(
                                onClick = { viewModel.grantTimedPermission(dpState.activeHost, perm) },
                                label = { Text("Uji Izin $perm (${s.permissionExpiryDuration.label})") }
                            )
                        }
                    }
                    PrivacySwitchRow("Blokir Diam-Diam Semua Popup Notifikasi", s.autoBlockNotificationPrompts) { v ->
                        viewModel.updateSettings { it.copy(autoBlockNotificationPrompts = v) }
                    }
                    PrivacySwitchRow("Batasi Penulisan Clipboard Tanpa Klik Langsung", s.restrictClipboardWriteWithoutGesture) { v ->
                        viewModel.updateSettings { it.copy(restrictClipboardWriteWithoutGesture = v) }
                    }
                    PrivacySwitchRow("Cabut Izin WebUSB Otomatis Saat Kabel Dilepas", s.usbAutoRevokeOnDetach) { v ->
                        viewModel.updateSettings { it.copy(usbAutoRevokeOnDetach = v) }
                    }
                    PrivacySwitchRow("Konfirmasi Sebelum Membaca Tag NFC", s.nfcRequireConfirmation) { v ->
                        viewModel.updateSettings { it.copy(nfcRequireConfirmation = v) }
                    }
                    PrivacySwitchRow("Pisahkan Izin MIDI SysEx Lanjutan", s.midiSysExSeparateGate) { v ->
                        viewModel.updateSettings { it.copy(midiSysExSeparateGate = v) }
                    }
                    PrivacySwitchRow("Blokir API Idle Detection (Pantau Aktivitas)", s.blockIdleDetectionApi) { v ->
                        viewModel.updateSettings { it.copy(blockIdleDetectionApi = v) }
                    }
                    PrivacySwitchRow("Konfirmasi Window Management Multi-Layar", s.promptWindowManagementApi) { v ->
                        viewModel.updateSettings { it.copy(promptWindowManagementApi = v) }
                    }
                    PrivacySwitchRow("Pita Peringatan Saat Mengakses File Lokal", s.warnLocalFileAccessBanner) { v ->
                        viewModel.updateSettings { it.copy(warnLocalFileAccessBanner = v) }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = hidTrustedInput,
                            onValueChange = { hidTrustedInput = it },
                            label = { Text("Domain Tepercaya Perangkat HID") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            viewModel.toggleStringSettingList(s.hidTrustedDomains, hidTrustedInput, true) { st, l ->
                                st.copy(hidTrustedDomains = l)
                            }
                            hidTrustedInput = ""
                        }) { Text("Izinkan") }
                    }
                    if (dpState.bluetoothRememberedDevices.isNotEmpty()) {
                        Text("Perangkat Bluetooth Terhubung (Ketuk untuk Lupakan)", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            dpState.bluetoothRememberedDevices.forEach { dev ->
                                AssistChip(onClick = { viewModel.forgetBluetoothDevice(dev) }, label = { Text("$dev ✕") })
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
                        Icon(Icons.Filled.Lock, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Vault Profil Terenkripsi, Penyamaran & Telemetri Nol", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    PrivacySwitchRow("Enkripsi Profil Lokal AES-256 Saat Tutup", s.encryptLocalProfileOnExit) { v ->
                        viewModel.updateSettings { it.copy(encryptLocalProfileOnExit = v) }
                    }
                    PrivacySwitchRow("Penyimpanan Penyamaran Hanya di RAM (Tanpa Disk)", s.inMemoryOnlyIncognito) { v ->
                        viewModel.updateSettings { it.copy(inMemoryOnlyIncognito = v) }
                    }
                    PrivacySwitchRow("Matikan Autofill Kartu Kredit di Mode Penyamaran", s.disableCreditCardAutofillIncognito) { v ->
                        viewModel.updateSettings { it.copy(disableCreditCardAutofillIncognito = v) }
                    }
                    PrivacySwitchRow("Simpan Riwayat Pencarian Secara Lokal Saja", s.searchHistoryLocalOnly) { v ->
                        viewModel.updateSettings { it.copy(searchHistoryLocalOnly = v) }
                    }
                    PrivacySwitchRow("Kecualikan LocalStorage dari Sinkronisasi Cloud", s.excludeLocalStorageFromSync) { v ->
                        viewModel.updateSettings { it.copy(excludeLocalStorageFromSync = v) }
                    }
                    PrivacySwitchRow("Pisahkan Cache DNS Normal & Penyamaran", s.separateDnsCacheIncognito) { v ->
                        viewModel.updateSettings { it.copy(separateDnsCacheIncognito = v) }
                    }
                    PrivacySwitchRow("Ambil Favicon Melalui Koneksi Terisolasi", s.faviconProxyIsolation) { v ->
                        viewModel.updateSettings { it.copy(faviconProxyIsolation = v) }
                    }
                    PrivacySwitchRow("Matikan Prapemuatan & Pratinjau Tautan Otomatis", s.disableAutomaticLinkPreviews) { v ->
                        viewModel.updateSettings { it.copy(disableAutomaticLinkPreviews = v) }
                    }
                    PrivacySwitchRow("Reset Izin Popup ke Blokir Setiap Sesi Baru", s.strictPopupResetPerSession) { v ->
                        viewModel.updateSettings { it.copy(strictPopupResetPerSession = v) }
                    }
                    PrivacySwitchRow("Hapus Referrer Saat Mengunduh Berkas", s.stripDownloadReferrer) { v ->
                        viewModel.updateSettings { it.copy(stripDownloadReferrer = v) }
                    }
                    PrivacySwitchRow("Buka Tautan Eksternal di Container Sementara", s.externalLinksTempContainer) { v ->
                        viewModel.updateSettings { it.copy(externalLinksTempContainer = v) }
                    }
                    PrivacySwitchRow("Bersihkan Container Sementara Otomatis", s.autoCleanTempContainers) { v ->
                        viewModel.updateSettings { it.copy(autoCleanTempContainers = v) }
                    }
                    PrivacySwitchRow("Pemeriksaan Safe Browsing Awalan Hash Saja", s.safeBrowsingHashPrefixOnly) { v ->
                        viewModel.updateSettings { it.copy(safeBrowsingHashPrefixOnly = v) }
                    }
                    PrivacySwitchRow("Matikan Unggahan Crash Dump & Simpan Lokal", s.disableCrashDumpUploads) { v ->
                        viewModel.updateSettings { it.copy(disableCrashDumpUploads = v) }
                    }
                    PrivacySwitchRow("Matikan Ping Telemetri Saat Pertama Dijalankan", s.disableFirstRunTelemetry) { v ->
                        viewModel.updateSettings { it.copy(disableFirstRunTelemetry = v) }
                    }
                    Text(
                        if (s.incognitoIdleLockMinutes == 0) "Kunci Otomatis Jendela Privat: Nonaktif"
                        else "Kunci Otomatis Jendela Privat Setelah Idle: ${s.incognitoIdleLockMinutes} menit",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Slider(
                        value = s.incognitoIdleLockMinutes.toFloat(),
                        onValueChange = { val m = it.toInt(); viewModel.updateSettings { st -> st.copy(incognitoIdleLockMinutes = m) } },
                        valueRange = 0f..30f
                    )

                    Text("Jadwal Pembaruan Daftar Phishing Offline", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PhishingSchedule.entries.forEach { ps ->
                            FilterChip(
                                selected = s.phishingUpdateSchedule == ps,
                                onClick = { viewModel.updateSettings { it.copy(phishingUpdateSchedule = ps) } },
                                label = { Text(ps.label) }
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = blockPwdHostInput,
                            onValueChange = { blockPwdHostInput = it },
                            label = { Text("Tolak Simpan Sandi untuk Situs") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            viewModel.toggleStringSettingList(s.passwordSaveBlockedDomains, blockPwdHostInput, true) { st, l ->
                                st.copy(passwordSaveBlockedDomains = l)
                            }
                            blockPwdHostInput = ""
                        }) { Text("Tambah") }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = vaultPassphrase,
                            onValueChange = { vaultPassphrase = it },
                            label = { Text("Frasa Sandi Vault Profil AES-256") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            onEncryptProfileVaultNow(vaultPassphrase)
                            vaultPassphrase = ""
                        }) { Text("Enkripsi") }
                    }
                    dpState.vaultEncryptedTimestamp?.let { ts ->
                        val fmt = SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date(ts))
                        Text("Vault profil lokal terakhir dienkripsi: $fmt", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        item {
            Card {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Log Audit Clipboard, Perangkat Keras, Crash & Ekspor", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Audit Clipboard: ${dpState.clipboardLogs.size} • Audit Hardware/USB/Serial: ${dpState.hardwareLogs.size} • Crash Lokal: ${dpState.crashLogs.size}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    dpState.lastHashPrefixCheck?.let {
                        Text("Prefix Hash SHA-256: $it", style = MaterialTheme.typography.labelSmall)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { viewModel.computeSafeBrowsingHashCheck(activeUrl) }) {
                            Text("Uji Hash-Prefix URL")
                        }
                        OutlinedButton(onClick = {
                            onExportAuditFile("wbroser_privacy_audit.json", DataPrivacyEngine.exportPrivacyAuditJson(dpState))
                        }) {
                            Icon(Icons.Filled.Download, null)
                            Spacer(Modifier.width(4.dp))
                            Text("Audit JSON")
                        }
                        OutlinedButton(onClick = {
                            onExportAuditFile("wbroser_privacy_audit.csv", DataPrivacyEngine.exportPrivacyAuditCsv(dpState))
                        }) {
                            Text("Audit CSV")
                        }
                        if (dpState.crashLogs.isNotEmpty()) {
                            OutlinedButton(onClick = { viewModel.clearLocalCrashLogs() }) {
                                Text("Hapus Log Crash")
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Warning, null, tint = MaterialTheme.colorScheme.onErrorContainer)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Nuclear Data Wipe",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                    Text(
                        "Menghapus seluruh profil lokal, cookie, cache, riwayat, kata sandi, dan pengaturan dalam hitungan detik.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Button(
                        onClick = { nuclearStep = 1 },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag("dp_nuclear_wipe_btn")
                    ) {
                        Icon(Icons.Filled.DeleteForever, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Hapus Seluruh Data Sekarang")
                    }
                }
            }
        }
    }

    if (nuclearStep == 1) {
        AlertDialog(
            onDismissRequest = { nuclearStep = 0 },
            title = { Text("Konfirmasi Tahap Pertama") },
            text = { Text("Tindakan ini akan menghapus seluruh data penjelajahan, cookie, penyimpanan lokal, vault kata sandi, dan riwayat dari perangkat. Lanjutkan ke verifikasi akhir?") },
            confirmButton = {
                Button(onClick = { nuclearStep = 2 }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) {
                    Text("Lanjut Konfirmasi Akhir")
                }
            },
            dismissButton = { TextButton(onClick = { nuclearStep = 0 }) { Text("Batal") } }
        )
    } else if (nuclearStep == 2) {
        AlertDialog(
            onDismissRequest = { nuclearStep = 0 },
            title = { Text("Konfirmasi Akhir Nuclear Wipe") },
            text = { Text("Tidak dapat dibatalkan setelah dijalankan. Ketuk Hapus Permanen untuk membersihkan seluruh data WBroser sekarang.") },
            confirmButton = {
                Button(
                    onClick = {
                        nuclearStep = 0
                        onNuclearWipeConfirmed()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("dp_nuclear_confirm_final_btn")
                ) {
                    Text("Hapus Permanen")
                }
            },
            dismissButton = { TextButton(onClick = { nuclearStep = 0 }) { Text("Batalkan") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PermissionPolicySelectorRow(
    title: String,
    selected: GlobalPermissionPolicy,
    onSelect: (GlobalPermissionPolicy) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(86.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GlobalPermissionPolicy.entries.forEach { policy ->
                FilterChip(
                    selected = selected == policy,
                    onClick = { onSelect(policy) },
                    label = { Text(policy.label) }
                )
            }
        }
    }
}
