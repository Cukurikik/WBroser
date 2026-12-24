package com.example.media.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.media.domain.MediaUiState

@Composable
fun MediaGamingAndWebRtcPanel(
    state: MediaUiState,
    viewModel: MediaViewModel,
    onOpenUrl: (String) -> Unit,
    onExportReplayMarker: () -> Unit
) {
    val g = state.gamingSettings
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Game Mode & Telemetry HUD (647, 648, 652, 689)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.SportsEsports, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Mode Game & Optimasi Performa Grafis", style = MaterialTheme.typography.titleSmall)
                }
                MediaToggleRow("Game Mode Boost (Prioritas CPU/GPU Penuh)", g.gameModeBoost) { c ->
                    viewModel.updateGamingSettings { it.copy(gameModeBoost = c) }
                }
                MediaToggleRow("Overlay FPS & Frame-Time Real-Time", g.fpsFrameTimeOverlay) { c ->
                    viewModel.updateGamingSettings { it.copy(fpsFrameTimeOverlay = c) }
                }
                MediaToggleRow("Mesin WebGL 2.0 & WebGPU Aktif", g.webGpuWebGl2Enabled) { c ->
                    viewModel.updateGamingSettings { it.copy(webGpuWebGl2Enabled = c) }
                }
                MediaToggleRow("Buffer Instant Replay 30 Detik", g.instantReplayBuffer) { c ->
                    viewModel.updateGamingSettings { it.copy(instantReplayBuffer = c) }
                }
                if (g.instantReplayBuffer && state.replayFramesCount > 0) {
                    Button(onClick = onExportReplayMarker, modifier = Modifier.fillMaxWidth()) {
                        Text("Simpan Momen Replay (${state.replayFramesCount} Frame)")
                    }
                }
                MediaToggleRow("Optimasi Cloud Gaming Latensi Rendah", g.cloudGamingLowLatency) { c ->
                    viewModel.updateGamingSettings { it.copy(cloudGamingLowLatency = c) }
                }
                MediaToggleRow("Pointer Lock FPS & Matikan Akselerasi Mouse", g.pointerLockEnabled && g.disableMouseAcceleration) { c ->
                    viewModel.updateGamingSettings { it.copy(pointerLockEnabled = c, disableMouseAcceleration = c) }
                }
                MediaToggleRow("Bisukan Notifikasi Saat Game Layar Penuh", g.fullscreenAutoMuteNotifications) { c ->
                    viewModel.updateGamingSettings { it.copy(fullscreenAutoMuteNotifications = c) }
                }
                MediaToggleRow("Dukungan Emulator Retro WebAssembly", g.wasmRetroEmulator) { c ->
                    viewModel.updateGamingSettings { it.copy(wasmRetroEmulator = c) }
                }
            }
        }

        // Gamepad & Controller Manager (645, 646, 690)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Gamepad, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Pengontrol & Gamepad (${state.gamepads.size} Terhubung)", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { viewModel.refreshDevices() }) { Text("Pindai") }
                }
                if (state.gamepads.isEmpty()) {
                    Text("Belum ada stik/gamepad USB atau Bluetooth terdeteksi.", style = MaterialTheme.typography.bodySmall)
                } else {
                    state.gamepads.forEach { gp ->
                        Text("• ${gp.name} (${gp.descriptor}) • Rumble: ${if (gp.supportsRumble) "Ya" else "Tidak"}", style = MaterialTheme.typography.bodySmall)
                    }
                }
                MediaToggleRow("Aktifkan Getaran / Haptic Gamepad", g.gamepadVibrationEnabled) { c ->
                    viewModel.updateGamingSettings { it.copy(gamepadVibrationEnabled = c) }
                }
                Text("Pemetaan Tombol Kustom:", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    val actions = listOf("Aksi / Lompat", "Kembali / Batal", "Serang", "Menu", "Boost / Lari")
                    g.gamepadButtonMap.forEach { (btn, act) ->
                        FilterChip(
                            selected = true,
                            onClick = {
                                val nextIdx = (actions.indexOf(act) + 1) % actions.size
                                viewModel.updateGamepadButtonMapping(btn, actions[nextIdx])
                            },
                            label = { Text("$btn → $act") }
                        )
                    }
                }
                OutlinedButton(onClick = { viewModel.testGamepadHaptic() }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Vibration, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Uji Getaran Haptic Controller")
                }
            }
        }

        // WebRTC & Rapat Video Optimization (640-643, 668, 692, 699)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.VideoCall, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Rapat Video WebRTC & Virtual Camera", style = MaterialTheme.typography.titleSmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("720p @ 30fps", "1080p @ 30fps", "1080p @ 60fps", "4K UHD").forEach { res ->
                        FilterChip(
                            selected = g.webcamResolution == res,
                            onClick = { viewModel.updateGamingSettings { it.copy(webcamResolution = res) } },
                            label = { Text(res.substringBefore(" ")) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = g.webrtcScreenShareFps == 30,
                        onClick = { viewModel.updateGamingSettings { it.copy(webrtcScreenShareFps = 30) } },
                        label = { Text("Screen Share 30fps") }
                    )
                    FilterChip(
                        selected = g.webrtcScreenShareFps == 60,
                        onClick = { viewModel.updateGamingSettings { it.copy(webrtcScreenShareFps = 60) } },
                        label = { Text("Screen Share 60fps") }
                    )
                }
                MediaToggleRow("Filter Virtual Cam Blur Latar", g.virtualCameraBlurBg) { c ->
                    viewModel.updateGamingSettings { it.copy(virtualCameraBlurBg = c) }
                }
                MediaToggleRow("Tombol Melayang Push-to-Talk Mikrofon", g.pushToTalkEnabled) { c ->
                    viewModel.updateGamingSettings { it.copy(pushToTalkEnabled = c) }
                }
                MediaToggleRow("Peredam Gema Akustik (Echo Cancellation)", g.acousticEchoCancellation) { c ->
                    viewModel.updateGamingSettings { it.copy(acousticEchoCancellation = c) }
                }
                MediaToggleRow("Sertakan Audio Tab Saat Rekam/Bagikan Layar", g.includeTabAudioInCapture) { c ->
                    viewModel.updateGamingSettings { it.copy(includeTabAudioInCapture = c) }
                }
            }
        }

        // Gaming Hub & Cloud Play Shortcuts (654)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Portal Gaming & Cloud Play", style = MaterialTheme.typography.titleSmall)
                state.gamingDeals.forEach { deal ->
                    HorizontalDivider()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable { onOpenUrl(deal.url) }
                            .padding(vertical = 4.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(deal.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Text("${deal.platform} • ${deal.discountBadge}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Icon(Icons.Filled.PlayArrow, contentDescription = "Buka")
                    }
                }
            }
        }
    }
}

@Composable
fun MediaDiagnosticsPanel(
    state: MediaUiState,
    activeTabId: String,
    viewModel: MediaViewModel
) {
    LaunchedEffect(Unit) {
        viewModel.refreshDevices()
    }
    val d = state.diagnostics
    val activeTrack = state.activeMediaTracks[activeTabId]

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Build, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Dasbor Diagnostik Media & Codec", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { viewModel.refreshDevices() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Refresh")
                    }
                }
                DiagnosticRow("Resolusi Tab Aktif", if (activeTrack != null && activeTrack.videoWidth > 0) "${activeTrack.videoWidth} x ${activeTrack.videoHeight}" else "Belum ada video aktif")
                DiagnosticRow("Dropped Frames", "${activeTrack?.droppedFrames ?: 0} frame")
                DiagnosticRow("Dukungan HDR Monitor", "${d.hdrTypesLabel} (Wide Color: ${if (d.wideColorGamut) "Ya" else "Tidak"})")
                DiagnosticRow("Jalur Video DRM", "${d.widevineStatus} • HW Protect: ${if (state.videoSettings.hardwareProtectedPath) "Aktif" else "Nonaktif"}")
                DiagnosticRow("Jaringan Terukur (Metered)", if (d.meteredNetwork) "Ya (Hemat Preload)" else "Wi-Fi / Unlimited")
                DiagnosticRow("Output Audio Terdeteksi", "${d.audioOutputsCount} perangkat (${state.audioSettings.selectedOutputDeviceLabel})")
                DiagnosticRow("Gamepad Terhubung", "${d.connectedGamepads} perangkat")
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Dekoder Video Perangkat Keras (AV1 / VP9 / HEVC)", style = MaterialTheme.typography.labelLarge)
                d.activeVideoCodecs.forEach { codec ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(6.dp))
                        Text(codec, style = MaterialTheme.typography.bodySmall)
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("Dekoder Audio Hi-Res & Surround", style = MaterialTheme.typography.labelLarge)
                d.activeAudioCodecs.forEach { codec ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(6.dp))
                        Text(codec, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    }
}
