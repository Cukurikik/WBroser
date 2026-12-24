package com.example.experimental.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import com.example.experimental.domain.ExperimentalState
import com.example.experimental.domain.UpdateChannel

@Composable
fun DiagnosticsConfigPanel(
    expState: ExperimentalState,
    currentHost: String,
    viewModel: ExperimentalViewModel,
    onExportUniversalConfig: () -> Unit,
    onImportUniversalConfig: () -> Unit
) {
    var bugText by remember { mutableStateOf("") }
    var selectedDocTopic by remember { mutableStateOf("pintasan") }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 540.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // 1. Kiosk, Child-Safe Family Profile, Gamification, Userstyles Marketplace (979-981, 997)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Kios Aman, Profil Keluarga, Gamifikasi & Userstyles", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("Poin Membaca Fokus: ${expState.readingPoints} pt • Lencana: ${expState.readingBadges.joinToString(", ")}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Mode Kios Aman (Kunci Bilah Alamat & Pameran)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Switch(checked = expState.safeKioskMode, onCheckedChange = { viewModel.toggleFlagState(kiosk = it) })
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Profil Ramah Anak & Keluarga (Batas ${expState.familyDailyLimitMin}m)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Switch(checked = expState.childSafeFamilyMode, onCheckedChange = { viewModel.toggleFlagState(family = it) })
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Hemat Refresh Otomatis saat Baterai < 20% (${expState.batteryLevelPct}%)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Switch(checked = expState.adaptiveBatteryAwareRefresh, onCheckedChange = { viewModel.toggleFlagState(batteryAware = it) })
                }
                Text("Katalog Gaya Situs (Userstyles):", style = MaterialTheme.typography.labelMedium)
                expState.userStylePresets.forEach { preset ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable { viewModel.toggleUserStyle(preset.id) }
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(preset.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            Text("Target: ${preset.hostPattern}", style = MaterialTheme.typography.labelSmall)
                        }
                        Switch(checked = preset.enabled, onCheckedChange = { viewModel.toggleUserStyle(preset.id) })
                    }
                }
            }
        }

        // 2. Self-Repair, Memory Dump Analyzer, Telemetry Audit, APK SHA-256 & Channel Switcher (976-977, 983-988, 993)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Diagnostik Mandiri, Verifikasi & Saluran Pembaruan", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("Saluran Rilis:", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    UpdateChannel.entries.forEach { ch ->
                        FilterChip(
                            selected = expState.updateChannel == ch,
                            onClick = { viewModel.toggleFlagState(channel = ch) },
                            label = { Text(ch.label) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    Button(onClick = { viewModel.runSelfRepair() }) {
                        Icon(Icons.Filled.Build, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Periksa & Perbaiki Mandiri")
                    }
                    OutlinedButton(onClick = { viewModel.recordCookieSnapshot() }) {
                        Icon(Icons.Filled.Save, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Snapshot Cookie")
                    }
                }
                if (expState.selfRepairReport.isNotBlank()) {
                    Text(expState.selfRepairReport, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
                Text(expState.memoryDumpReport, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                Text(
                    "Checksum APK (SHA-256): ${expState.appSha256Checksum.take(36)}...",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace
                )
                Text("Log Transparansi Telemetri (${expState.telemetryLogs.size} entri lokal):", style = MaterialTheme.typography.labelMedium)
                expState.telemetryLogs.take(3).forEach { log ->
                    Text("• ${log.event} -> ${log.destination} (${log.blockedOrLocal})", style = MaterialTheme.typography.labelSmall)
                }

                OutlinedTextField(
                    value = bugText,
                    onValueChange = { bugText = it },
                    label = { Text("Laporkan Situs Rusak (URL & Email disensor otomatis)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedButton(onClick = {
                    viewModel.submitPrivacyRedactedBugReport(bugText, currentHost)
                    bugText = ""
                }) {
                    Icon(Icons.Filled.Security, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Kirim Laporan Aman (${expState.bugReportsCount} tersimpan)")
                }
            }
        }

        // 3. Modular Feature Toggles (999), Onboarding Tour & F1 Cheatsheet (989, 991, 998) & .browsercfg Export/Import (1000)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Pusat Modul, Dokumentasi Offline & Ekspor .browsercfg", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    OutlinedButton(onClick = { viewModel.toggleCheatsheet(true) }) {
                        Icon(Icons.Filled.Keyboard, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Cheatsheet Pintasan (F1)")
                    }
                    OutlinedButton(onClick = { viewModel.toggleOnboardingTour(true, 0) }) {
                        Icon(Icons.Filled.Help, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Tur Fitur Interaktif")
                    }
                }
                Text("Aktifkan/Cabut Modul Browser (Modular Feature Center):", style = MaterialTheme.typography.labelMedium)
                expState.modularFeatureToggles.forEach { (modName, enabled) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable { viewModel.toggleModularFeature(modName) }
                    ) {
                        Text(modName, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Switch(checked = enabled, onCheckedChange = { viewModel.toggleModularFeature(modName) })
                    }
                }

                Text("Hub Dokumentasi Offline & API:", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("pintasan" to "Pintasan", "omnibox" to "Omnibox", "api" to "API Ekstensi").forEach { (key, lbl) ->
                        FilterChip(selected = selectedDocTopic == key, onClick = { selectedDocTopic = key }, label = { Text(lbl) })
                    }
                }
                Text(
                    when (selectedDocTopic) {
                        "omnibox" -> "Perintah Bilah Alamat: 'ai <tanya>', 'note <catatan>', 'todo <tugas>', 'doi:10.xxxx/...', 'g/ddg/yt/w/gh <cari>', 'browser://flags'."
                        "api" -> "WBroser mendukung Userscript DOM, WebMCP bridge JSON, CSS userstyles, MV2/MV3 manifest, dan inspeksi SQLite/WARC offline."
                        else -> "Ctrl+K (Palet), Ctrl+T (Tab Baru), Ctrl+W (Tutup), Ctrl+D (Bookmark), Ctrl+F (Regex Cari), F11 (Layar Penuh), F12 (DevTools), F1 (Panduan)."
                    },
                    style = MaterialTheme.typography.bodySmall
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onExportUniversalConfig, modifier = Modifier.weight(1f)) {
                        Text("Ekspor .browsercfg")
                    }
                    OutlinedButton(onClick = onImportUniversalConfig, modifier = Modifier.weight(1f)) {
                        Text("Impor .browsercfg")
                    }
                }
            }
        }
    }
}
