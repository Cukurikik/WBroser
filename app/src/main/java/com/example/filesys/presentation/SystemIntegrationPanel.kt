package com.example.filesys.presentation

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
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.AppShortcut
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.filesys.domain.AppIconVariant
import com.example.filesys.domain.CacheLocationMode
import com.example.filesys.domain.FileSystemUiState

@Composable
fun SystemIntegrationPanel(
    state: FileSystemUiState,
    currentSiteTitle: String,
    currentSiteUrl: String,
    viewModel: FileSystemViewModel,
    onPinWebsiteShortcut: (title: String, url: String) -> Unit,
    onExportUrlShortcutFile: (title: String, url: String) -> Unit,
    onSendTestOsNotification: () -> Unit,
    onAutoSaveClipboardImage: () -> Unit,
    onUploadRecentScreenshot: () -> Unit,
    onExportSystemLog: (String) -> Unit
) {
    val s = state.settings
    var ruleDomain by remember { mutableStateOf("") }
    var ruleSubfolder by remember { mutableStateOf("") }
    var ruleRegex by remember { mutableStateOf("") }
    var badgeInput by remember(s.profileBadgeLabel) { mutableStateOf(s.profileBadgeLabel) }
    var cliFlagsInput by remember(s.cliLaunchFlags) { mutableStateOf(s.cliLaunchFlags) }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // 1. OS Shortcuts, Jump List & Custom App Icon Switcher
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Pintasan Layar Utama, Jump List & Gaya Ikon", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onPinWebsiteShortcut(currentSiteTitle, currentSiteUrl) },
                        modifier = Modifier.weight(1f).testTag("pin_site_shortcut_btn")
                    ) {
                        Icon(Icons.Filled.AppShortcut, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Sematkan Situs")
                    }
                    OutlinedButton(
                        onClick = { onExportUrlShortcutFile(currentSiteTitle, currentSiteUrl) },
                        modifier = Modifier.weight(1f).testTag("export_url_file_btn")
                    ) {
                        Icon(Icons.Filled.AddLink, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Ekspor .URL")
                    }
                }
                Text("Varian Ikon & Lencana Profil Taskbar:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    AppIconVariant.entries.forEach { variant ->
                        FilterChip(
                            selected = s.selectedIconVariant == variant,
                            onClick = { viewModel.selectIconAndBadge(variant, badgeInput) },
                            label = { Text("${variant.badgeSymbol} • ${variant.label}") }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = badgeInput,
                        onValueChange = { badgeInput = it },
                        label = { Text("Lencana Profil") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = { viewModel.selectIconAndBadge(s.selectedIconVariant, badgeInput) }) {
                        Text("Terapkan")
                    }
                }
            }
        }

        // 2. Clipboard, Screenshot Upload & Native OS Notifications
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Clipboard, Notifikasi OS & Tangkapan Layar", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onAutoSaveClipboardImage, modifier = Modifier.weight(1f).testTag("save_clip_img_btn")) {
                        Icon(Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Simpan Gambar Clip")
                    }
                    OutlinedButton(onClick = onUploadRecentScreenshot, modifier = Modifier.weight(1f).testTag("upload_recent_shot_btn")) {
                        Text("Screenshot Terbaru")
                    }
                }
                OutlinedButton(onClick = onSendTestOsNotification, modifier = Modifier.fillMaxWidth().testTag("test_os_notif_btn")) {
                    Icon(Icons.Filled.Notifications, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Uji Notifikasi Sistem OS")
                }
                SysSwitchRow("Pertahankan Format Rich-Text Saat Salin", s.clipboardPreserveRichText) { v ->
                    viewModel.updateSettings { it.copy(clipboardPreserveRichText = v) }
                }
                SysSwitchRow("Tempel Sebagai Teks Polos Bawaan (Ctrl+Shift+V)", s.plainTextPasteDefault) { v ->
                    viewModel.updateSettings { it.copy(plainTextPasteDefault = v) }
                }
                SysSwitchRow("Simpan Gambar Otomatis Saat Diseret", s.autoSaveDragImage) { v ->
                    viewModel.updateSettings { it.copy(autoSaveDragImage = v) }
                }
            }
        }

        // 3. Custom Download Rules Per Domain & File Behavior
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Aturan Simpan Unduhan per Domain & Berkas Lokal", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = ruleDomain, onValueChange = { ruleDomain = it }, label = { Text("Domain (github.com)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = ruleSubfolder, onValueChange = { ruleSubfolder = it }, label = { Text("Folder Tujuan") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = ruleRegex, onValueChange = { ruleRegex = it }, label = { Text("Regex Bersih Nama (opsional)") }, singleLine = true, modifier = Modifier.weight(1f))
                    Button(onClick = {
                        viewModel.addDomainRule(ruleDomain, ruleSubfolder, ruleRegex)
                        ruleDomain = ""; ruleSubfolder = ""; ruleRegex = ""
                    }) { Text("Tambah") }
                }
                s.domainDownloadRules.forEach { rule ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("${rule.domain} → ${rule.targetSubfolder}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        IconButton(onClick = { viewModel.removeDomainRule(rule.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Hapus aturan", modifier = Modifier.size(16.dp))
                        }
                    }
                }
                SysSwitchRow("Izinkan Akses Lintas-Asal File Lokal (file://)", s.allowCrossOriginLocalFiles) { v ->
                    viewModel.updateSettings { it.copy(allowCrossOriginLocalFiles = v) }
                }
                SysSwitchRow("Pantau Folder Otomatis Buka HTML/PDF Baru", s.watchFolderEnabled) { v ->
                    viewModel.updateSettings { it.copy(watchFolderEnabled = v) }
                }
                SysSwitchRow("Fallback Unduh Mentah (Pertahankan Ekstensi Asing)", s.rawDownloadFallback) { v ->
                    viewModel.updateSettings { it.copy(rawDownloadFallback = v) }
                }
                SysSwitchRow("Tandai Karantina Keamanan File Eksekutabel", s.executableQuarantineTag) { v ->
                    viewModel.updateSettings { it.copy(executableQuarantineTag = v) }
                }
                SysSwitchRow("Ikuti Tautan Simbolik (Symlink) Secara Aman", s.followSymlinksSafely) { v ->
                    viewModel.updateSettings { it.copy(followSymlinksSafely = v) }
                }
                SysSwitchRow("Ingat Folder Unggahan Terakhir per Domain", s.rememberUploadFolderPerDomain) { v ->
                    viewModel.updateSettings { it.copy(rememberUploadFolderPerDomain = v) }
                }
            }
        }

        // 4. OS Hardware, Cache Location, Profile & Print Policies
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Integrasi Sistem, Cetak, Profil & Cache", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("Lokasi Cache & Sementara:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    CacheLocationMode.entries.forEach { mode ->
                        FilterChip(
                            selected = s.cacheLocationMode == mode,
                            onClick = { viewModel.updateSettings { it.copy(cacheLocationMode = mode) } },
                            label = { Text(mode.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = cliFlagsInput,
                    onValueChange = {
                        cliFlagsInput = it
                        viewModel.updateSettings { cur -> cur.copy(cliLaunchFlags = it) }
                    },
                    label = { Text("Argumen Peluncuran (CLI Flags)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                SysSwitchRow("Mode Profil Baca-Saja (Hapus Perubahan Saat Tutup)", s.readOnlyProfileMode) { v ->
                    viewModel.updateSettings { it.copy(readOnlyProfileMode = v) }
                }
                SysSwitchRow("Jalur Relatif Portabel (./Profile)", s.portableRelativeMode) { v ->
                    viewModel.updateSettings { it.copy(portableRelativeMode = v) }
                }
                SysSwitchRow("Langsung Gunakan Dialog Cetak Sistem OS", s.useSystemPrintDialog) { v ->
                    viewModel.updateSettings { it.copy(useSystemPrintDialog = v) }
                }
                SysSwitchRow("Mode Cetak Senyap (POS / Kios)", s.silentPrintPosMode) { v ->
                    viewModel.updateSettings { it.copy(silentPrintPosMode = v) }
                }
                SysSwitchRow("Prioritas I/O Disk Rendah untuk Cache Latar", s.lowDiskIoPriority) { v ->
                    viewModel.updateSettings { it.copy(lowDiskIoPriority = v) }
                }
                SysSwitchRow("Auto-Flush Buffer Disk Sebelum Aplikasi Ditutup", s.autoFlushOnShutdown) { v ->
                    viewModel.updateSettings { it.copy(autoFlushOnShutdown = v) }
                }
                SysSwitchRow("Sinkron Tema Terang/Gelap Real-Time OS", s.osDarkModeRealTimeSync) { v ->
                    viewModel.updateSettings { it.copy(osDarkModeRealTimeSync = v) }
                }
                SysSwitchRow("Sinkron Pengaturan Proxy Sistem OS", s.systemProxySync) { v ->
                    viewModel.updateSettings { it.copy(systemProxySync = v) }
                }
                SysSwitchRow("Hemat Daya Otomatis Saat OS Battery Saver", s.batterySaverAutoPowerPlan) { v ->
                    viewModel.updateSettings { it.copy(batterySaverAutoPowerPlan = v) }
                }
                SysSwitchRow("Cegah Tidur Hanya Saat Video Layar Penuh Aktif", s.preventSleepOnlyActiveVideo) { v ->
                    viewModel.updateSettings { it.copy(preventSleepOnlyActiveVideo = v) }
                }
                SysSwitchRow("Izinkan Deteksi Idle Sistem ke Situs Web", s.systemIdleDetectionAllowed) { v ->
                    viewModel.updateSettings { it.copy(systemIdleDetectionAllowed = v) }
                }
                SysSwitchRow("Jembatan Aksesibilitas Pembaca Layar OS", s.accessibilityBridgeEnabled) { v ->
                    viewModel.updateSettings { it.copy(accessibilityBridgeEnabled = v) }
                }
                SysSwitchRow("Sesi Audio Terpisah untuk Mixer Volume OS", s.separateAppAudioSession) { v ->
                    viewModel.updateSettings { it.copy(separateAppAudioSession = v) }
                }
                SysSwitchRow("Penegakan Satu Instans Jendela", s.singleInstanceEnforcement) { v ->
                    viewModel.updateSettings { it.copy(singleInstanceEnforcement = v) }
                }
            }
        }

        // 5. System Fonts Scan & Live OS Diagnostics Export
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Diagnostik Sistem, Font OS & Ekspor Log", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    IconButton(onClick = { viewModel.refreshSystemStatus() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Segarkan status sistem")
                    }
                }
                Text(
                    "Status Hemat Baterai OS: ${if (state.batterySaverActive) "Aktif" else "Normal"} • Proxy OS: ${state.systemProxySummary}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "Font Sistem Terdeteksi (${state.systemFonts.size}): ${state.systemFonts.take(12).joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall
                )
                if (state.systemDiagnosticsReport.isNotBlank()) {
                    Text(state.systemDiagnosticsReport, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                }
                Button(
                    onClick = { onExportSystemLog(state.systemDiagnosticsReport) },
                    modifier = Modifier.fillMaxWidth().testTag("export_system_log_btn")
                ) {
                    Icon(Icons.Filled.BugReport, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ekspor Log Diagnostik Sistem (.txt)")
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SysSwitchRow(label: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onToggle)
    }
}
