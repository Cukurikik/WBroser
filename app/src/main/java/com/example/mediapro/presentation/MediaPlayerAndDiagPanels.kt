package com.example.mediapro.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mediapro.domain.MediaProSettings
import com.example.mediapro.domain.MediaProUiState
import com.example.ui.theme.MonoFontFamily

@Composable
fun MediaPlayerWebPanel(
    state: MediaProUiState,
    onUpdateSettings: ((MediaProSettings) -> MediaProSettings) -> Unit,
    onApplyToActiveTab: () -> Unit
) {
    val s = state.settings
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(
            onClick = onApplyToActiveTab,
            modifier = Modifier.fillMaxWidth().testTag("media_apply_player_js_btn")
        ) {
            Icon(Icons.Filled.PlayArrow, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Terapkan Optimasi Pemutar ke Tab Aktif")
        }

        MediaSection("Hemat Data & Daya Video") {
            MediaToggle("Paksa preload=\"none\" pada media web", s.enforcePreloadNone) { v -> onUpdateSettings { it.copy(enforcePreloadNone = v) } }
            MediaToggle("Jeda otomatis video berulang di luar layar", s.pauseOffscreenVideo) { v -> onUpdateSettings { it.copy(pauseOffscreenVideo = v) } }
            MediaToggle("Matikan autoplay video latar belakang", s.disableAutoplayBgVideo) { v -> onUpdateSettings { it.copy(disableAutoplayBgVideo = v) } }
            MediaToggle("Beralih audio-saja saat tab di latar belakang", s.audioOnlyBackgroundSwitch) { v -> onUpdateSettings { it.copy(audioOnlyBackgroundSwitch = v) } }
            Column {
                Text("Batas Memori Pipeline Media per Tab: ${s.mediaMemoryCapMb} MB", style = MaterialTheme.typography.bodyMedium)
                Slider(value = s.mediaMemoryCapMb.toFloat(), onValueChange = { v -> onUpdateSettings { it.copy(mediaMemoryCapMb = v.toInt()) } }, valueRange = 64f..1024f)
            }
        }

        MediaSection("Kontrol Pemutar & Picture-in-Picture") {
            MediaToggle("Klik ganda area video untuk layar penuh", s.doubleClickFullscreen) { v -> onUpdateSettings { it.copy(doubleClickFullscreen = v) } }
            MediaToggle("Shift + Klik Kanan membuka menu asli browser", s.shiftRightClickUnlock) { v -> onUpdateSettings { it.copy(shiftRightClickUnlock = v) } }
            MediaToggle("Pintasan keyboard (←/→ 5d, J/L 10d, 0–9)", s.keyboardSeekShortcuts) { v -> onUpdateSettings { it.copy(keyboardSeekShortcuts = v) } }
            MediaToggle("Sembunyikan kontrol & kursor setelah 3 detik", s.autoHideControls3s) { v -> onUpdateSettings { it.copy(autoHideControls3s = v) } }
            MediaToggle("Atur volume dengan scroll di atas video", s.scrollWheelVolume) { v -> onUpdateSettings { it.copy(scrollWheelVolume = v) } }
            MediaToggle("Kunci rasio aspek & tempel sudut pada PiP", s.pipAspectRatioLock) { v -> onUpdateSettings { it.copy(pipAspectRatioLock = v) } }
            MediaToggle("Bisukan audio PiP secara independen", s.independentPipMute) { v -> onUpdateSettings { it.copy(independentPipMute = v) } }
        }

        MediaSection("Pemulihan Streaming & Sinkronisasi") {
            MediaToggle("Pulihkan stream macet setelah 15 detik", s.stalledStreamRecovery15s) { v -> onUpdateSettings { it.copy(stalledStreamRecovery15s = v) } }
            MediaToggle("Kejar siaran langsung tertinggal (1.05x)", s.liveStreamCatchUp105x) { v -> onUpdateSettings { it.copy(liveStreamCatchUp105x = v) } }
            MediaToggle("Kompensasi drift audio & lip-sync", s.audioDriftCompensation) { v -> onUpdateSettings { it.copy(audioDriftCompensation = v) } }
            MediaToggle("Pemutaran tanpa jeda antar trek (gapless)", s.gaplessPlaybackHint) { v -> onUpdateSettings { it.copy(gaplessPlaybackHint = v) } }
            MediaToggle("Perbesar buffer offload saat layar mati", s.hardwareOffloadBgBuffer) { v -> onUpdateSettings { it.copy(hardwareOffloadBgBuffer = v) } }
        }
    }
}

@Composable
fun MediaDiagnosticsPanel(
    state: MediaProUiState,
    activeMediaTabs: List<Pair<String, String>>,
    onUpdateSettings: ((MediaProSettings) -> MediaProSettings) -> Unit,
    onAbrSamplesChange: (String) -> Unit,
    onExportJson: () -> Unit,
    onResetMediaSubsystem: () -> Unit
) {
    val s = state.settings
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Subsystem Reset & Export
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onResetMediaSubsystem,
                modifier = Modifier.weight(1f).testTag("media_reset_subsystem_btn")
            ) {
                Icon(Icons.Filled.RestartAlt, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Reset Audio/Video")
            }
            OutlinedButton(
                onClick = onExportJson,
                modifier = Modifier.weight(1f).testTag("media_export_json_btn")
            ) {
                Icon(Icons.Filled.Download, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Ekspor JSON")
            }
        }

        // ABR Bandwidth Estimator
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Estimator Bandwidth ABR (EWMA)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = state.abrSamplesMbps,
                    onValueChange = onAbrSamplesChange,
                    label = { Text("Sampel kecepatan Mbps (pisahkan koma)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("media_abr_input")
                )
                Text(
                    text = state.abrRecommendedTier,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = MonoFontFamily,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Active Media Session Priority List
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Daftar Prioritas Sesi Media Tab (${activeMediaTabs.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                if (activeMediaTabs.isEmpty()) {
                    Text("Belum ada tab web aktif dengan sesi media.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    activeMediaTabs.forEachIndexed { idx, (title, url) ->
                        Text("${idx + 1}. $title", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        Text(url, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        HorizontalDivider()
                    }
                }
            }
        }

        // Hardware & DRM/MIDI Standards Policy
        MediaSection("Keamanan DRM, MIDI & Bluetooth AVRCP") {
            MediaToggle("Izinkan perutean Web MIDI perangkat keras", s.webMidiAllowed) { v -> onUpdateSettings { it.copy(webMidiAllowed = v) } }
            MediaToggle("Prioritaskan CDM DRM perangkat keras terisolasi", s.drmHardwareCdmHint) { v -> onUpdateSettings { it.copy(drmHardwareCdmHint = v) } }
            MediaToggle("Periksa dukungan HDCP pada layar eksternal", s.hdcpCheckEnabled) { v -> onUpdateSettings { it.copy(hdcpCheckEnabled = v) } }
            MediaToggle("Sinkronisasi metadata Bluetooth AVRCP", s.bluetoothAvrcpSync) { v -> onUpdateSettings { it.copy(bluetoothAvrcpSync = v) } }
            Column {
                Text("Debounce tombol media headset: ${s.mediaKeyDebounceMs} ms", style = MaterialTheme.typography.bodyMedium)
                Slider(value = s.mediaKeyDebounceMs.toFloat(), onValueChange = { v -> onUpdateSettings { it.copy(mediaKeyDebounceMs = v.toInt()) } }, valueRange = 50f..500f)
            }
        }
    }
}

@Composable
private fun MediaSection(title: String, content: @Composable () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            content()
        }
    }
}

@Composable
private fun MediaToggle(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(end = 8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
