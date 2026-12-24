package com.example.mediapro.presentation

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import com.example.mediapro.domain.BiquadFilterType
import com.example.mediapro.domain.MediaProSettings
import com.example.mediapro.domain.MediaProUiState
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WbSuccess

@Composable
fun MediaDspPanel(
    state: MediaProUiState,
    onUpdateSettings: ((MediaProSettings) -> MediaProSettings) -> Unit,
    onRefreshHardware: () -> Unit,
    onRunDspTest: () -> Unit
) {
    val s = state.settings
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Real Hardware Output Summary
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Headphones, null, tint = MaterialTheme.colorScheme.primary)
                        Text("Output Audio Perangkat", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    }
                    IconButton(onClick = onRefreshHardware, modifier = Modifier.testTag("media_refresh_hw_btn")) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Segarkan Perangkat Audio")
                    }
                }
                Text(
                    "Laju Sampel: ${state.outputSampleRateHz / 1000.0} kHz • Buffer: ${state.framesPerBuffer} frame • " +
                        "Volume: ${state.musicVolume}/${state.musicMaxVolume}" + if (state.isMusicMuted) " (Bisu)" else "",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = MonoFontFamily
                )
                if (state.outputDevices.isEmpty()) {
                    Text("Tidak ada perangkat output terdeteksi.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    state.outputDevices.take(4).forEach { dev ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${dev.typeLabel}: ${dev.name}", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                            Text(
                                "${dev.maxSampleRateHz / 1000} kHz • ${dev.maxChannels}ch",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (state.hotPlugLog.isNotEmpty()) {
                    HorizontalDivider()
                    Text("Hot-plug terakhir: ${state.hotPlugLog.first()}", style = MaterialTheme.typography.labelSmall, color = WbSuccess)
                }
            }
        }

        // Loudness Meter & Real DSP Self-Test Report
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.GraphicEq, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text("Pengukur Kenyaringan (LUFS / Peak) & Uji DSP", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                state.lastDspReport?.let { r ->
                    val peakNorm = ((r.peakDbFs + 48f) / 48f).coerceIn(0f, 1f)
                    val rmsNorm = ((r.rmsLufsApprox + 48f) / 48f).coerceIn(0f, 1f)
                    Text("Peak: ${String.format("%.2f", r.peakDbFs)} dBFS • RMS ≈ ${String.format("%.2f", r.rmsLufsApprox)} dB • Daya Stereo L²+R²=${String.format("%.3f", r.stereoPowerSum)}", style = MaterialTheme.typography.labelSmall, fontFamily = MonoFontFamily, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    LinearProgressIndicator(progress = { peakNorm }, modifier = Modifier.fillMaxWidth())
                    LinearProgressIndicator(progress = { rmsNorm }, modifier = Modifier.fillMaxWidth())
                    Text(r.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                Button(onClick = onRunDspTest, modifier = Modifier.fillMaxWidth().testTag("media_run_dsp_test_btn")) {
                    Icon(Icons.Filled.PlayArrow, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Uji Rantai Sinyal DSP Sekarang")
                }
            }
        }

        // Biquad Filter Bank
        DspSection("Bank Filter Biquad & Voice Band") {
            DspToggle("Aktifkan filter Biquad", s.biquadEnabled) { v -> onUpdateSettings { it.copy(biquadEnabled = v) } }
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BiquadFilterType.entries.forEach { t ->
                    FilterChip(
                        selected = s.biquadType == t,
                        onClick = { onUpdateSettings { it.copy(biquadType = t, biquadEnabled = true) } },
                        label = { Text(t.label) }
                    )
                }
            }
            Text("Frekuensi Cutoff: ${s.biquadFreqHz.toInt()} Hz", style = MaterialTheme.typography.bodySmall)
            Slider(value = s.biquadFreqHz, onValueChange = { v -> onUpdateSettings { it.copy(biquadFreqHz = v) } }, valueRange = 80f..12000f)
            Text("Penguatan (Gain): ${String.format("%+.1f", s.biquadGainDb)} dB", style = MaterialTheme.typography.bodySmall)
            Slider(value = s.biquadGainDb, onValueChange = { v -> onUpdateSettings { it.copy(biquadGainDb = v) } }, valueRange = -12f..12f)
        }

        // Dynamics, Limiter, WaveShaper & Stereo Panner
        DspSection("Dinamika, Limiter & Panner Stereo") {
            Text("Volume Booster: ${s.volumeBoostPercent}%", style = MaterialTheme.typography.bodySmall)
            Slider(value = s.volumeBoostPercent.toFloat(), onValueChange = { v -> onUpdateSettings { it.copy(volumeBoostPercent = v.toInt()) } }, valueRange = 100f..200f)
            DspToggle("Software Limiter (Brickwall 0 dBFS)", s.brickwallLimiterEnabled) { v -> onUpdateSettings { it.copy(brickwallLimiterEnabled = v) } }
            DspToggle("Dynamics Compressor", s.compressorEnabled) { v -> onUpdateSettings { it.copy(compressorEnabled = v) } }
            DspToggle("Noise Gate deterministik (Non-AI)", s.noiseGateEnabled) { v -> onUpdateSettings { it.copy(noiseGateEnabled = v) } }
            Text("WaveShaper Drive: ${String.format("%.1f", s.waveShaperDrive)}", style = MaterialTheme.typography.bodySmall)
            Slider(value = s.waveShaperDrive, onValueChange = { v -> onUpdateSettings { it.copy(waveShaperDrive = v) } }, valueRange = 0f..5f)
            Text("Constant-Power Stereo Pan: ${String.format("%+.2f", s.stereoPan)}", style = MaterialTheme.typography.bodySmall)
            Slider(value = s.stereoPan, onValueChange = { v -> onUpdateSettings { it.copy(stereoPan = v) } }, valueRange = -1f..1f)
        }

        // Voice Communication & Audio Session Policies
        DspSection("Panggilan Suara & Sesi Audio") {
            DspToggle("Acoustic Echo Cancellation (AEC)", s.aecEnabled) { v -> onUpdateSettings { it.copy(aecEnabled = v) } }
            DspToggle("Automatic Gain Control (AGC)", s.agcEnabled) { v -> onUpdateSettings { it.copy(agcEnabled = v) } }
            DspToggle("Zero-Crossing fade 5ms saat Mute/Unmute", s.zeroCrossingMuteFadeEnabled) { v -> onUpdateSettings { it.copy(zeroCrossingMuteFadeEnabled = v) } }
            DspToggle("Ducking volume otomatis saat notifikasi OS", s.audioDuckingOnOsAlerts) { v -> onUpdateSettings { it.copy(audioDuckingOnOsAlerts = v) } }
            DspToggle("Sambung ulang otomatis ke speaker bila headset putus", s.autoReconnectAudioDevice) { v -> onUpdateSettings { it.copy(autoReconnectAudioDevice = v) } }
            DspToggle("Downmix audio spasial 5.1/7.1 ke stereo", s.spatialDownmixStereoFallback) { v -> onUpdateSettings { it.copy(spatialDownmixStereoFallback = v) } }
            DspToggle("Proteksi taint audio lintas domain (CORS)", s.corsAudioTaintProtection) { v -> onUpdateSettings { it.copy(corsAudioTaintProtection = v) } }
        }
    }
}

@Composable
private fun DspSection(title: String, content: @Composable () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            content()
        }
    }
}

@Composable
private fun DspToggle(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(end = 8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
