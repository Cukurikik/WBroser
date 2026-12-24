package com.example.commpro.presentation

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.commpro.domain.AutoPurgeDays
import com.example.commpro.domain.CommProUiState
import com.example.commpro.domain.FirstDayOfWeekOption
import com.example.commpro.domain.ProtocolHandlerMode

@Composable
fun CommSettingsPanel(
    state: CommProUiState,
    vm: CommProViewModel
) {
    val s = state.settings
    var showAddChatRoom by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Master Communication Module Toggle
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Modul Komunikasi Terpadu",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        "Matikan untuk menghemat memori dan menonaktifkan Email, Kalender, & RSS.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Switch(
                    checked = s.moduleEnabled,
                    onCheckedChange = { enabled -> vm.updateSettings { it.copy(moduleEnabled = enabled) } },
                    modifier = Modifier.testTag("comm_master_module_toggle")
                )
            }
        }

        // Mail Security & Privacy
        SettingsSectionCard("Privasi & Keamanan Email") {
            SettingToggleRow("Mode teks biasa (cegah skrip HTML)", s.plainTextOnlyDefault) { v ->
                vm.updateSettings { it.copy(plainTextOnlyDefault = v) }
            }
            SettingToggleRow("Blokir gambar pelacak jarak jauh", s.blockRemoteImages) { v ->
                vm.updateSettings { it.copy(blockRemoteImages = v) }
            }
            SettingToggleRow("Blokir tanda terima baca (read receipt)", s.blockReadReceipts) { v ->
                vm.updateSettings { it.copy(blockReadReceipts = v) }
            }
            SettingToggleRow("Nonaktifkan CSS eksternal di email", s.disableExternalCssInMail) { v ->
                vm.updateSettings { it.copy(disableExternalCssInMail = v) }
            }
            SettingToggleRow("Enkripsi OpenPGP / GnuPG", s.pgpEnabled) { v ->
                vm.updateSettings { it.copy(pgpEnabled = v) }
            }
            SettingToggleRow("Sertifikat digital S/MIME", s.smimeEnabled) { v ->
                vm.updateSettings { it.copy(smimeEnabled = v) }
            }
            SettingToggleRow("Unduh header saja (hemat kuota)", s.headersOnlyDefault) { v ->
                vm.updateSettings { it.copy(headersOnlyDefault = v) }
            }
            SettingToggleRow("Jam tenang notifikasi (${s.quietHoursStartHour}:00–${s.quietHoursEndHour}:00)", s.quietHoursEnabled) { v ->
                vm.updateSettings { it.copy(quietHoursEnabled = v) }
            }
            Column {
                Text("Timer Tunda Kirim: ${s.undoSendDelaySeconds} detik", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = s.undoSendDelaySeconds.toFloat(),
                    onValueChange = { v -> vm.updateSettings { it.copy(undoSendDelaySeconds = v.toInt()) } },
                    valueRange = 5f..30f,
                    steps = 4
                )
            }
            Column {
                Text("Batas peringatan lampiran: ${s.attachmentWarningMb} MB", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = s.attachmentWarningMb.toFloat(),
                    onValueChange = { v -> vm.updateSettings { it.copy(attachmentWarningMb = v.toInt()) } },
                    valueRange = 1f..50f
                )
            }
        }

        // Calendar & RSS preferences
        SettingsSectionCard("Kalender & Pembaca Feed") {
            Text("Hari pertama minggu", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FirstDayOfWeekOption.entries.forEach { opt ->
                    FilterChip(
                        selected = s.firstDayOfWeek == opt,
                        onClick = { vm.updateSettings { it.copy(firstDayOfWeek = opt) } },
                        label = { Text(opt.label) }
                    )
                }
            }
            SettingToggleRow("Tampilkan nomor minggu kalender", s.showWeekNumbers) { v ->
                vm.updateSettings { it.copy(showWeekNumbers = v) }
            }
            SettingToggleRow("Lazy-load gambar di artikel RSS", s.rssLazyLoadImages) { v ->
                vm.updateSettings { it.copy(rssLazyLoadImages = v) }
            }
            SettingToggleRow("Simpan cache gambar RSS luring", s.rssOfflineImageCache) { v ->
                vm.updateSettings { it.copy(rssOfflineImageCache = v) }
            }
            SettingToggleRow("Tampilan baca bersih (Clean CSS)", s.rssCleanCssView) { v ->
                vm.updateSettings { it.copy(rssCleanCssView = v) }
            }
            SettingToggleRow("Konversi buletin email ke folder RSS", s.newsletterConversionEnabled) { v ->
                vm.updateSettings { it.copy(newsletterConversionEnabled = v) }
            }
            Text("Hapus otomatis riwayat artikel dibaca", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AutoPurgeDays.entries.forEach { opt ->
                    FilterChip(
                        selected = s.rssAutoPurge == opt,
                        onClick = { vm.updateSettings { it.copy(rssAutoPurge = opt) } },
                        label = { Text(opt.label) }
                    )
                }
            }
        }

        // Protocol Handlers (mailto:, tel:, webcal://)
        SettingsSectionCard("Penangan Protokol Tautan") {
            ProtocolHandlerRow("mailto:", s.mailtoHandler) { m -> vm.updateSettings { it.copy(mailtoHandler = m) } }
            ProtocolHandlerRow("tel:", s.telHandler) { m -> vm.updateSettings { it.copy(telHandler = m) } }
            ProtocolHandlerRow("webcal://", s.webcalHandler) { m -> vm.updateSettings { it.copy(webcalHandler = m) } }
        }

        // Optional Chat Rooms (XMPP / IRC / WebRTC P2P)
        SettingsSectionCard("Ruang Obrolan Opsional (XMPP / IRC / WebRTC P2P)") {
            OutlinedButton(
                onClick = { showAddChatRoom = true },
                modifier = Modifier.fillMaxWidth().testTag("comm_add_chat_room_btn")
            ) {
                Icon(Icons.Filled.Add, null)
                Text("Tambah Konfigurasi Ruang")
            }
            if (state.chatRooms.isEmpty()) {
                Text(
                    "Opsional: simpan konfigurasi ruang XMPP, IRC, atau ruang obrolan WebRTC P2P.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                state.chatRooms.forEach { room ->
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${room.protocol} • ${room.roomName}", style = MaterialTheme.typography.labelLarge)
                            Text("${room.serverHost}:${room.port} (${room.nickname})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { vm.removeChatRoom(room.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Hapus Ruang", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }

    if (showAddChatRoom) {
        var protocol by remember { mutableStateOf("XMPP") }
        var host by remember { mutableStateOf("") }
        var port by remember { mutableStateOf("5222") }
        var roomName by remember { mutableStateOf("") }
        var nickname by remember { mutableStateOf("") }
        var useTls by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { showAddChatRoom = false },
            title = { Text("Tambah Ruang Obrolan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("XMPP", "IRC", "WebRTC P2P").forEach { p ->
                            FilterChip(
                                selected = protocol == p,
                                onClick = {
                                    protocol = p
                                    port = when (p) {
                                        "IRC" -> "6697"
                                        "WebRTC P2P" -> "443"
                                        else -> "5222"
                                    }
                                },
                                label = { Text(p) }
                            )
                        }
                    }
                    OutlinedTextField(value = host, onValueChange = { host = it }, label = { Text("Host Server / Signaling") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = port, onValueChange = { port = it.filter(Char::isDigit) }, label = { Text("Port") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = roomName, onValueChange = { roomName = it }, label = { Text("Nama Ruang / Channel") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = nickname, onValueChange = { nickname = it }, label = { Text("Nama Panggilan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    SettingToggleRow("Gunakan enkripsi TLS", useTls) { useTls = it }
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.addChatRoom(protocol, host, port.toIntOrNull() ?: 5222, roomName, nickname, useTls, "")
                    showAddChatRoom = false
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showAddChatRoom = false }) { Text("Batal") } }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            content()
        }
    }
}

@Composable
private fun SettingToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(end = 8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ProtocolHandlerRow(
    scheme: String,
    selected: ProtocolHandlerMode,
    onSelect: (ProtocolHandlerMode) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Tautan $scheme", style = MaterialTheme.typography.labelLarge)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ProtocolHandlerMode.entries.forEach { mode ->
                FilterChip(
                    selected = selected == mode,
                    onClick = { onSelect(mode) },
                    label = { Text(mode.label) }
                )
            }
        }
    }
}
