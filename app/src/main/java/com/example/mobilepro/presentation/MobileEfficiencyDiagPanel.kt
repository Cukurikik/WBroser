package com.example.mobilepro.presentation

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.DataSaverOn
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mobilepro.domain.ExternalLinkPolicy
import com.example.mobilepro.domain.MobileNetworkDiag
import com.example.mobilepro.domain.MobileProEngine
import com.example.mobilepro.domain.MobileProSettings
import com.example.mobilepro.domain.MobileProfileMode
import com.example.ui.theme.MonoFontFamily
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MobileEfficiencyDiagPanel(
    settings: MobileProSettings,
    diagnostics: MobileNetworkDiag,
    onUpdateSettings: ((MobileProSettings) -> MobileProSettings) -> Unit,
    onSwitchProfile: (MobileProfileMode) -> Unit,
    onRefreshDiag: () -> Unit,
    onExportPortableZip: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("mobile_efficiency_diag_list"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            MobileCard(Icons.Filled.NetworkCheck, "Diagnostik Jaringan & Baterai") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Koneksi: ${diagnostics.connectionType}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "IP Lokal: ${diagnostics.localIp} • Baterai: ${diagnostics.batteryPercent}% (${diagnostics.batteryTempC}°C)",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = MonoFontFamily
                        )
                    }
                    IconButton(onClick = onRefreshDiag, modifier = Modifier.testTag("mobile_refresh_diag_btn")) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Perbarui diagnostik")
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DiagChip(if (diagnostics.isOffline) "Offline" else "Online")
                    DiagChip(if (diagnostics.isMetered) "Kuota Terukur" else "Tanpa Meteran")
                    if (diagnostics.isRoaming) DiagChip("Roaming")
                    if (diagnostics.isCharging) DiagChip("Mengisi Daya")
                    DiagChip("Hemat: ${MobileProEngine.formatSavedBytes(diagnostics.dataSavedBytes)}")
                }
            }
        }

        item {
            MobileCard(Icons.Filled.Person, "Profil Cepat & Cadangan Portabel") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MobileProfileMode.entries.forEach { prof ->
                        FilterChip(
                            selected = settings.activeProfile == prof,
                            onClick = { onSwitchProfile(prof) },
                            label = { Text(prof.label) }
                        )
                    }
                }
                Button(onClick = onExportPortableZip, modifier = Modifier.fillMaxWidth().testTag("mobile_export_zip_btn")) {
                    Text("Ekspor Cadangan Portabel (.zip)")
                }
            }
        }

        item {
            MobileCard(Icons.Filled.DataSaverOn, "Penghemat Kuota & Mode Offline") {
                MobileSwitch("Mode Hemat Data Seluler", "Tunda gambar berat saat jaringan 4G/5G", settings.cellularDataSaver) { c ->
                    onUpdateSettings { it.copy(cellularDataSaver = c) }
                }
                MobileSlider("Batas Unduh Wi-Fi Saja", "${settings.wifiOnlyDownloadMbThreshold} MB", settings.wifiOnlyDownloadMbThreshold.toFloat(), 5f..200f) { v ->
                    onUpdateSettings { it.copy(wifiOnlyDownloadMbThreshold = v.roundToInt()) }
                }
                MobileSwitch("Pelindung Data Roaming", "Peringatkan/tahan video saat roaming", settings.roamingDataGuard) { c ->
                    onUpdateSettings { it.copy(roamingDataGuard = c) }
                }
                MobileSwitch("Pita Indikator Mode Offline", "Tampilkan status offline saat tanpa sinyal", settings.showOfflinePill) { c ->
                    onUpdateSettings { it.copy(showOfflinePill = c) }
                }
                MobileSwitch("Sinkronisasi Saat Wi-Fi & Mengisi Daya", "Hemat baterai & kuota di latar belakang", settings.silentSyncWifiChargingOnly) { c ->
                    onUpdateSettings { it.copy(silentSyncWifiChargingOnly = c) }
                }
            }
        }

        item {
            MobileCard(Icons.Filled.BatterySaver, "Efisiensi Baterai, Suhu & Memori") {
                MobileSwitch("Pembatas Frame Saat Panas", "Turunkan ke 60Hz di atas ${settings.thermalLimitTempC}°C", settings.thermalFrameLimiting) { c ->
                    onUpdateSettings { it.copy(thermalFrameLimiting = c) }
                }
                MobileSwitch("Peredup OLED Baterai Rendah (<20%)", "Aktifkan lapisan gelap hemat daya otomatis", settings.lowBatteryOledDimming) { c ->
                    onUpdateSettings { it.copy(lowBatteryOledDimming = c) }
                }
                MobileSlider("Bekukan Tab Latar Belakang", "${settings.fastFreezeBackgroundTabsSec} dtk", settings.fastFreezeBackgroundTabsSec.toFloat(), 15f..180f) { v ->
                    onUpdateSettings { it.copy(fastFreezeBackgroundTabsSec = v.roundToInt()) }
                }
                MobileSwitch("Pangkas Cache Saat Memori Ketat", "Bersihkan cache gambar tab lama otomatis", settings.memoryPressureAutoTrim) { c ->
                    onUpdateSettings { it.copy(memoryPressureAutoTrim = c) }
                }
                MobileSwitch("Bisukan Media Tab Latar Belakang", "Hentikan suara tab yang tidak sedang dibuka", settings.backgroundTabMediaMute) { c ->
                    onUpdateSettings { it.copy(backgroundTabMediaMute = c) }
                }
                MobileSwitch("Jeda Audio Otomatis Saat Telepon", "Jeda musik/video saat panggilan masuk", settings.audioFocusPauseOnCall) { c ->
                    onUpdateSettings { it.copy(audioFocusPauseOnCall = c) }
                }
                MobileSwitch("Lanjutkan Media Setelah Telepon", "Putar kembali secara otomatis seusai panggilan", settings.autoResumeMediaAfterCall) { c ->
                    onUpdateSettings { it.copy(autoResumeMediaAfterCall = c) }
                }
            }
        }

        item {
            MobileCard(Icons.Filled.Security, "Privasi Penyamaran & Stabilitas") {
                MobileSwitch("Sembunyikan Snapshot di Recent Apps", "Kaburkan pratinjau penyamaran di pengalih aplikasi", settings.incognitoRecentAppsPrivacy) { c ->
                    onUpdateSettings { it.copy(incognitoRecentAppsPrivacy = c) }
                }
                MobileSwitch("Tutup Penyamaran Saat Layar Mati", "Hapus sesi privat otomatis saat layar dikunci", settings.autoCloseIncognitoScreenOff) { c ->
                    onUpdateSettings { it.copy(autoCloseIncognitoScreenOff = c) }
                }
                MobileSwitch("Pita Pemulihan Crash Seluler", "Tawarkan pemulihan tab jika OS menutup paksa", settings.mobileCrashRecoveryBanner) { c ->
                    onUpdateSettings { it.copy(mobileCrashRecoveryBanner = c) }
                }
                MobileSwitch("Dukungan Ekstensi Seluler", "Tampilkan ekstensi sebagai lembar naik nyaman", settings.mobileExtensionSupport) { c ->
                    onUpdateSettings { it.copy(mobileExtensionSupport = c) }
                }
                MobileSwitch("Jembatan USB DevTools Seluler", "Izinkan inspeksi jarak jauh melalui kabel USB", settings.mobileDevToolsUsbBridge) { c ->
                    onUpdateSettings { it.copy(mobileDevToolsUsbBridge = c) }
                }
            }
        }

        item {
            MobileCard(Icons.Filled.Link, "Kebijakan Tautan Eksternal") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExternalLinkPolicy.entries.forEach { policy ->
                        FilterChip(
                            selected = settings.externalLinkPolicy == policy,
                            onClick = { onUpdateSettings { it.copy(externalLinkPolicy = policy) } },
                            label = { Text(policy.label) }
                        )
                    }
                }
                MobileSwitch("Cegah Putaran Pengalihan Aplikasi", "Tahan tautan agar tidak bolak-balik ke toko aplikasi", settings.preventAppRedirectLoops) { c ->
                    onUpdateSettings { it.copy(preventAppRedirectLoops = c) }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun DiagChip(text: String) {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.small) {
        Text(
            text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
