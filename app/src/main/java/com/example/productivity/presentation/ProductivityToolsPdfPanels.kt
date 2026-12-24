package com.example.productivity.presentation

import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessAlarm
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Splitscreen
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.HOME_URL
import com.example.data.TabItem
import com.example.productivity.domain.ProductivityEngine
import com.example.productivity.domain.ProductivityState
import kotlinx.coroutines.delay

@Composable
fun ProductivityToolsPdfPanel(
    prodState: ProductivityState,
    activeTab: TabItem?,
    viewModel: ProductivityViewModel,
    onOpenUrl: (String) -> Unit,
    onOpenUrlsBatch: (List<String>) -> Unit,
    onCopyText: (String) -> Unit,
    onScanPageEvents: () -> Unit,
    onAutofillActivePage: () -> Unit,
    onRestoreFormDraft: () -> Unit,
    onExtractTableMarkdown: () -> Unit,
    onExtractRegexLinks: (String) -> Unit,
    onSnoozeCurrentTab: (Int) -> Unit,
    onRunCommandMacro: (String) -> Unit,
    onPickPdfsToMerge: () -> Unit,
    onPickPdfToSplit: (fromPage: Int, toPage: Int) -> Unit,
    onPickPdfToCompress: () -> Unit,
    onPickImagesToPdf: () -> Unit
) {
    val context = LocalContext.current
    var clockNowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            clockNowMs = System.currentTimeMillis()
        }
    }

    var newProfileName by remember { mutableStateOf("") }
    var newProfileDomains by remember { mutableStateOf("") }
    var limitDomainInput by remember { mutableStateOf("") }
    var limitMinutesInput by remember { mutableStateOf("30") }
    var expShortcut by remember { mutableStateOf("") }
    var expExpansion by remember { mutableStateOf("") }
    var totpIssuer by remember { mutableStateOf("") }
    var totpAccount by remember { mutableStateOf("") }
    var totpSecret by remember { mutableStateOf("") }
    var regexLinkPattern by remember { mutableStateOf("https?://") }
    var diffLeft by remember { mutableStateOf("") }
    var diffRight by remember { mutableStateOf("") }
    var pdfSplitFrom by remember { mutableStateOf("1") }
    var pdfSplitTo by remember { mutableStateOf("2") }

    val activeUrl = activeTab?.url?.takeIf { it != HOME_URL }.orEmpty()

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // 1. Focus, Pomodoro, 20-20-20, Billable Work Tracker & Wellbeing (810-812, 866-867, 888-890, 900)
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                val mins = prodState.focus.pomodoroRemainingSec / 60
                val secs = prodState.focus.pomodoroRemainingSec % 60
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (prodState.focus.pomodoroBreakPhase) "Fase Istirahat" else "Fokus Pomodoro",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "%02d:%02d".format(mins, secs),
                        style = MaterialTheme.typography.titleLarge,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    "Selesai hari ini: ${prodState.focus.completedPomodoros} sesi • Jam kerja tagihan: ${prodState.focus.billableMinutesToday}m • Streak: ${prodState.focus.streakDays} hari",
                    style = MaterialTheme.typography.labelSmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.togglePomodoro() },
                        modifier = Modifier.weight(1f).testTag("pomodoro_toggle_button")
                    ) {
                        Text(if (prodState.focus.pomodoroRunning) "Jeda Fokus" else "Mulai Fokus 25m")
                    }
                    OutlinedButton(onClick = { viewModel.resetPomodoro(25) }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Reset Pomodoro", modifier = Modifier.size(16.dp))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Pengingat Istirahat Mata 20-20-20", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                    Switch(checked = prodState.focus.eyeStrain2020Enabled, onCheckedChange = { viewModel.toggleEyeStrain2020() })
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Blokir Situs di Luar Daftar Kerja saat Fokus", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                    Switch(
                        checked = prodState.focus.enforceAllowlistInFocus,
                        onCheckedChange = { viewModel.updateFocusSettings(enforceAllowlist = it) }
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Sinkronkan Suara Fokus Ambient saat Pomodoro", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                    Switch(
                        checked = prodState.focus.syncAmbientAudioWithFocus,
                        onCheckedChange = { viewModel.updateFocusSettings(syncAmbient = it) }
                    )
                }
            }
        }

        // Daily Site Time Limits (888)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = limitDomainInput, onValueChange = { limitDomainInput = it }, label = { Text("Domain batas (misal youtube.com)") }, modifier = Modifier.weight(1f), singleLine = true)
            OutlinedTextField(value = limitMinutesInput, onValueChange = { limitMinutesInput = it }, label = { Text("Menit") }, modifier = Modifier.width(84.dp), singleLine = true)
            Button(onClick = {
                viewModel.addSiteTimeLimit(limitDomainInput, limitMinutesInput.toIntOrNull() ?: 30)
                limitDomainInput = ""
            }) { Text("Set") }
        }

        HorizontalDivider()

        // 2. Presentation, Laser, Annotation Draw, Whiteboard, Morning Briefing, Agenda & World Clock (813-816, 840, 844, 849, 852-855, 891-892)
        Text("Presentasi, Papan Tulis, Agenda & Briefing Pagi", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            FilterChip(
                selected = prodState.presentation.presentationMode,
                onClick = { viewModel.togglePresentationFlag(presentation = !prodState.presentation.presentationMode) },
                label = { Text("Mode Presentasi") }
            )
            FilterChip(
                selected = prodState.presentation.laserPointerEnabled,
                onClick = { viewModel.togglePresentationFlag(laser = !prodState.presentation.laserPointerEnabled) },
                label = { Text("Laser Pointer") }
            )
            FilterChip(
                selected = prodState.presentation.screenAnnotationEnabled,
                onClick = { viewModel.togglePresentationFlag(annotation = !prodState.presentation.screenAnnotationEnabled) },
                label = { Text("Corat-Coret Layar") }
            )
            FilterChip(
                selected = prodState.presentation.splitScrollSyncEnabled,
                onClick = { viewModel.togglePresentationFlag(splitScrollSync = !prodState.presentation.splitScrollSyncEnabled) },
                label = { Text("Sinkron Gulir Split") }
            )
            FilterChip(
                selected = prodState.presentation.autoPrefixEmojiTitle,
                onClick = { viewModel.togglePresentationFlag(emojiPrefix = !prodState.presentation.autoPrefixEmojiTitle) },
                label = { Text("Emoji Judul Tab") }
            )
            FilterChip(
                selected = prodState.presentation.showWorldClockStrip,
                onClick = { viewModel.togglePresentationFlag(worldClock = !prodState.presentation.showWorldClockStrip) },
                label = { Text("Jam Dunia") }
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = { viewModel.toggleWhiteboard(true) }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.Brush, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Papan Tulis")
            }
            OutlinedButton(onClick = { viewModel.toggleMorningBriefing(true) }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.WbSunny, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Briefing Pagi")
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onScanPageEvents, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.Event, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Ekstrak Rapat")
            }
            OutlinedButton(
                onClick = {
                    val intent = Intent(Intent.ACTION_INSERT).apply {
                        data = CalendarContract.Events.CONTENT_URI
                        putExtra(CalendarContract.Events.TITLE, activeTab?.displayTitle ?: "Agenda WBroser")
                        putExtra(CalendarContract.Events.DESCRIPTION, activeUrl)
                    }
                    runCatching { context.startActivity(intent) }.onFailure { viewModel.showBanner("Aplikasi kalender tidak ditemukan") }
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Buat Acara")
            }
            OutlinedButton(
                onClick = {
                    val mailIntent = Intent(Intent.ACTION_SENDTO).apply {
                        data = Uri.parse("mailto:")
                        putExtra(Intent.EXTRA_SUBJECT, activeTab?.displayTitle ?: "Tautan dari WBroser")
                        putExtra(Intent.EXTRA_TEXT, activeUrl)
                    }
                    runCatching { context.startActivity(mailIntent) }.onFailure { viewModel.showBanner("Aplikasi email tidak ditemukan") }
                }
            ) {
                Icon(Icons.Filled.Email, contentDescription = "Kirim Email")
            }
        }
        prodState.agenda.take(3).forEach { ev ->
            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ev.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                        Text(ev.timeLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    ev.meetingUrl?.let { mUrl ->
                        TextButton(onClick = { onOpenUrl(mUrl) }) { Text("Gabung") }
                    }
                }
            }
        }

        HorizontalDivider()

        // 3. Profiles, URL Routing, Snooze Tab, Macros & Layout Presets (817-818, 838-839, 868-869, 885-887, 894)
        Text("Multi-Profil, Snooze Tab, Preset Tata Letak & Makro", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            prodState.profiles.forEach { prof ->
                FilterChip(
                    selected = prodState.activeProfileId == prof.id,
                    onClick = { viewModel.switchUserProfile(prof.id) },
                    label = { Text(prof.name) }
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = newProfileName, onValueChange = { newProfileName = it }, label = { Text("Nama Profil Baru") }, modifier = Modifier.weight(1f), singleLine = true)
            OutlinedTextField(value = newProfileDomains, onValueChange = { newProfileDomains = it }, label = { Text("Auto-Route Domain") }, modifier = Modifier.weight(1f), singleLine = true)
            IconButton(onClick = {
                viewModel.addUserProfile(newProfileName, newProfileDomains)
                newProfileName = ""; newProfileDomains = ""
            }) { Icon(Icons.Filled.PersonAdd, contentDescription = "Tambah Profil") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = { onSnoozeCurrentTab(60) }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.AccessAlarm, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Snooze Tab 1j")
            }
            OutlinedButton(
                onClick = {
                    if (activeUrl.isNotBlank()) viewModel.addScheduledPage(activeTab?.displayTitle ?: "Rutinitas", activeUrl, 8, 0)
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Jadwal 08:00")
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            prodState.layoutPresets.forEach { lp ->
                OutlinedButton(onClick = { onOpenUrlsBatch(lp.suggestedUrls) }) {
                    Icon(Icons.Filled.Splitscreen, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(lp.name)
                }
            }
            prodState.commandMacros.forEach { mac ->
                OutlinedButton(onClick = { onRunCommandMacro(mac.actionType) }) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(mac.name)
                }
            }
        }

        HorizontalDivider()

        // 4. Autofill, Draft Recovery, Text Expander, Table Markdown, Regex Links, Diff & TOTP 2FA (835-837, 842, 846-847, 859-860, 896-897)
        Text("Otomasi Formulir, Pintasan Teks & Autentikator 2FA", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = onAutofillActivePage, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Isi Formulir")
            }
            OutlinedButton(onClick = onRestoreFormDraft, modifier = Modifier.weight(1f)) {
                Text("Pulihkan Draf")
            }
            OutlinedButton(onClick = onExtractTableMarkdown) {
                Icon(Icons.Filled.TableChart, contentDescription = "Ekstrak Tabel Markdown")
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = expShortcut, onValueChange = { expShortcut = it }, label = { Text("Kode (;sig)") }, modifier = Modifier.width(105.dp), singleLine = true)
            OutlinedTextField(value = expExpansion, onValueChange = { expExpansion = it }, label = { Text("Teks Lengkap Expander") }, modifier = Modifier.weight(1f), singleLine = true)
            IconButton(onClick = {
                viewModel.addTextExpander(expShortcut, expExpansion)
                expShortcut = ""; expExpansion = ""
            }) { Icon(Icons.Filled.Add, contentDescription = "Tambah Expander") }
        }

        // Batch Regex Link Extractor (860)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = regexLinkPattern, onValueChange = { regexLinkPattern = it }, label = { Text("Filter Regex Tautan Halaman") }, modifier = Modifier.weight(1f), singleLine = true)
            Button(onClick = { onExtractRegexLinks(regexLinkPattern) }) { Text("Ekstrak") }
        }
        if (prodState.extractedLinks.isNotEmpty()) {
            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${prodState.extractedLinks.size} Tautan Ditemukan", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                        TextButton(onClick = { onCopyText(prodState.extractedLinks.joinToString("\n")) }) { Text("Salin Semua") }
                    }
                    prodState.extractedLinks.take(4).forEach { link ->
                        Text(link, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // 2FA TOTP Authenticator (896)
        Text("Autentikator 2FA (TOTP Live 30 Detik)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        prodState.totpEntries.forEach { entry ->
            val (code, rem) = ProductivityEngine.generateTotpCode(entry.secretBase32, entry.periodSec, clockNowMs)
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)) {
                Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${entry.issuer} (${entry.account})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            Text("${code.take(3)} ${code.drop(3)} • ${rem}d", style = MaterialTheme.typography.titleMedium, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = { onCopyText(code) }) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Salin OTP")
                        }
                        IconButton(onClick = { viewModel.deleteTotpEntry(entry.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Hapus 2FA")
                        }
                    }
                    LinearProgressIndicator(
                        progress = { rem.toFloat() / entry.periodSec.toFloat() },
                        modifier = Modifier.fillMaxWidth().height(4.dp)
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = totpIssuer, onValueChange = { totpIssuer = it }, label = { Text("Layanan") }, modifier = Modifier.weight(1f), singleLine = true)
            OutlinedTextField(value = totpAccount, onValueChange = { totpAccount = it }, label = { Text("Akun") }, modifier = Modifier.weight(1f), singleLine = true)
            OutlinedTextField(value = totpSecret, onValueChange = { totpSecret = it }, label = { Text("Secret Base32") }, modifier = Modifier.weight(1f), singleLine = true)
            IconButton(onClick = {
                viewModel.addTotpEntry(totpIssuer, totpAccount, totpSecret)
                totpIssuer = ""; totpAccount = ""; totpSecret = ""
            }) { Icon(Icons.Filled.Add, contentDescription = "Tambah TOTP") }
        }

        HorizontalDivider()

        // 5. Document Diff Checker (842) & Native PDF Studio Toolkit (872-876)
        Text("PDF Studio Toolkit (Merge, Split, Kompres, Gambar→PDF)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = onPickPdfsToMerge, modifier = Modifier.weight(1f).testTag("pdf_merge_button")) {
                Icon(Icons.Filled.MergeType, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Gabung PDF")
            }
            OutlinedButton(onClick = onPickPdfToCompress, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Kompres PDF")
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = pdfSplitFrom, onValueChange = { pdfSplitFrom = it }, label = { Text("Hal. Awal") }, modifier = Modifier.width(88.dp), singleLine = true)
            OutlinedTextField(value = pdfSplitTo, onValueChange = { pdfSplitTo = it }, label = { Text("Akhir") }, modifier = Modifier.width(88.dp), singleLine = true)
            OutlinedButton(
                onClick = {
                    val f = (pdfSplitFrom.toIntOrNull() ?: 1).coerceAtLeast(1)
                    val t = (pdfSplitTo.toIntOrNull() ?: f).coerceAtLeast(f)
                    onPickPdfToSplit(f, t)
                },
                modifier = Modifier.weight(1f)
            ) { Text("Pisah PDF") }
            OutlinedButton(onClick = onPickImagesToPdf) {
                Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Foto→PDF")
            }
        }

        Text("Pembanding Teks / Dokumen (Diff Checker)", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(value = diffLeft, onValueChange = { diffLeft = it }, label = { Text("Teks Asli") }, modifier = Modifier.weight(1f), maxLines = 3)
            OutlinedTextField(value = diffRight, onValueChange = { diffRight = it }, label = { Text("Teks Revisi") }, modifier = Modifier.weight(1f), maxLines = 3)
        }
        Button(onClick = { viewModel.computeDocumentDiff(diffLeft, diffRight) }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Draw, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Bandingkan Perbedaan Baris")
        }
        if (prodState.diffOutput.isNotBlank()) {
            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Text(prodState.diffOutput, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, modifier = Modifier.padding(10.dp))
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
