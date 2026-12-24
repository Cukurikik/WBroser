package com.example.media.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.media.domain.AmbientChannel
import com.example.media.domain.AspectRatioMode
import com.example.media.domain.ColorProfileMode
import com.example.media.domain.EqPreset
import com.example.media.domain.LocalMediaEntry
import com.example.media.domain.MediaEngine
import com.example.media.domain.MediaUiState
import com.example.media.domain.StreamingQualityLock

@Composable
fun MediaVideoAndSubtitlesPanel(
    state: MediaUiState,
    activeTabId: String,
    viewModel: MediaViewModel,
    onStepFrame: (Boolean) -> Unit,
    onCaptureSnapshot: () -> Unit,
    onPickSubtitleFile: () -> Unit,
    onStartSlideshow: () -> Unit,
    onSeekToSec: (Double) -> Unit,
    onReinjectActiveTab: () -> Unit
) {
    val v = state.videoSettings
    val sub = state.subtitleSettings
    val activeTrack = state.activeMediaTracks[activeTabId]

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Speed & Frame Stepping (612, 613, 614, 666)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Pemutar Video & Kecepatan (${String.format("%.2fx", v.playbackSpeed)})", style = MaterialTheme.typography.titleSmall)
                Slider(
                    value = v.playbackSpeed.coerceIn(0.1f, 8f),
                    onValueChange = { spd ->
                        viewModel.updateVideoSettings { it.copy(playbackSpeed = (spd * 10).toInt() / 10f) }
                        onReinjectActiveTab()
                    },
                    valueRange = 0.1f..8.0f
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    listOf(0.5f, 1.0f, 1.25f, 1.5f, 2.0f, 4.0f, 8.0f, 16.0f).forEach { spd ->
                        FilterChip(
                            selected = v.playbackSpeed == spd,
                            onClick = {
                                viewModel.updateVideoSettings { it.copy(playbackSpeed = spd) }
                                onReinjectActiveTab()
                            },
                            label = { Text("${spd}x") }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { onStepFrame(false) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.FastRewind, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Frame -1")
                    }
                    OutlinedButton(onClick = { onStepFrame(true) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.FastForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Frame +1")
                    }
                    Button(onClick = onCaptureSnapshot, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Foto")
                    }
                }
                MediaToggleRow("Pertahankan Nada Suara (Pitch) Saat Cepat", v.pitchPreservation) { checked ->
                    viewModel.updateVideoSettings { it.copy(pitchPreservation = checked) }
                    onReinjectActiveTab()
                }
            }
        }

        // Chapters if present (663)
        if (activeTrack != null && activeTrack.chapters.isNotEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Penanda Bab Video", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        activeTrack.chapters.forEach { ch ->
                            FilterChip(
                                selected = false,
                                onClick = { onSeekToSec(ch.startSec) },
                                label = { Text("${ch.label} (${ch.startSec.toInt()}d)") }
                            )
                        }
                    }
                }
            }
        }

        // A-B Loop & Audio-Only (615, 616)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MediaToggleRow("Mode Hanya Audio (Hemat Kuota & Baterai)", v.audioOnlyMode) { c ->
                    viewModel.updateVideoSettings { it.copy(audioOnlyMode = c) }
                    onReinjectActiveTab()
                }
                MediaToggleRow("Loop Segmen A-B (${v.abLoopStartSec.toInt()}d - ${v.abLoopEndSec.toInt()}d)", v.abLoopEnabled) { c ->
                    viewModel.updateVideoSettings { it.copy(abLoopEnabled = c) }
                    onReinjectActiveTab()
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val t = activeTrack?.currentTimeSec ?: 0.0
                            viewModel.updateVideoSettings { it.copy(abLoopStartSec = t) }
                            onReinjectActiveTab()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Set Titik A") }
                    OutlinedButton(
                        onClick = {
                            val t = (activeTrack?.currentTimeSec ?: 15.0).coerceAtLeast(v.abLoopStartSec + 2.0)
                            viewModel.updateVideoSettings { it.copy(abLoopEndSec = t, abLoopEnabled = true) }
                            onReinjectActiveTab()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Loop, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Set Titik B")
                    }
                }
            }
        }

        // Video Equalizer & Visual Enhancers (607-611, 659-661, 670-671)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Equalizer Visual Video & Transformasi", style = MaterialTheme.typography.titleSmall)
                Text("Kecerahan: ${v.brightness} | Kontras: ${v.contrast}% | Saturasi: ${v.saturation}%", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = v.brightness.toFloat(),
                    onValueChange = { b -> viewModel.updateVideoSettings { it.copy(brightness = b.toInt()) }; onReinjectActiveTab() },
                    valueRange = -50f..50f
                )
                Slider(
                    value = v.contrast.toFloat(),
                    onValueChange = { c -> viewModel.updateVideoSettings { it.copy(contrast = c.toInt()) }; onReinjectActiveTab() },
                    valueRange = 50f..200f
                )
                Slider(
                    value = v.saturation.toFloat(),
                    onValueChange = { s -> viewModel.updateVideoSettings { it.copy(saturation = s.toInt()) }; onReinjectActiveTab() },
                    valueRange = 0f..200f
                )
                Text("Zoom Video: ${String.format("%.1fx", v.videoZoom)} | Rotasi: ${v.videoRotateDeg}°", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = v.videoZoom,
                    onValueChange = { z -> viewModel.updateVideoSettings { it.copy(videoZoom = z) }; onReinjectActiveTab() },
                    valueRange = 1.0f..2.5f
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        viewModel.updateVideoSettings { it.copy(videoRotateDeg = (it.videoRotateDeg + 90) % 360) }
                        onReinjectActiveTab()
                    }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.RotateRight, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Putar 90°")
                    }
                    OutlinedButton(onClick = {
                        viewModel.updateVideoSettings { it.copy(videoFlipHorizontal = !it.videoFlipHorizontal) }
                        onReinjectActiveTab()
                    }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Flip, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (v.videoFlipHorizontal) "Mirror: ON" else "Mirror")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    AspectRatioMode.entries.forEach { mode ->
                        FilterChip(
                            selected = v.aspectRatio == mode,
                            onClick = { viewModel.updateVideoSettings { it.copy(aspectRatio = mode) }; onReinjectActiveTab() },
                            label = { Text(mode.label) }
                        )
                    }
                }
                MediaToggleRow("AI Video Super Resolution Upscale", v.aiSuperResolution) { c ->
                    viewModel.updateVideoSettings { it.copy(aiSuperResolution = c) }; onReinjectActiveTab()
                }
                MediaToggleRow("Interpolasi Frame Halus 60fps", v.frameInterpolation) { c ->
                    viewModel.updateVideoSettings { it.copy(frameInterpolation = c) }; onReinjectActiveTab()
                }
                MediaToggleRow("Lewati Bagian Hening / Skip Silence", v.skipSilence) { c ->
                    viewModel.updateVideoSettings { it.copy(skipSilence = c) }; onReinjectActiveTab()
                }
                MediaToggleRow("Lanjut Posisi Terakhir Ditonton", v.resumePositionEnabled) { c ->
                    viewModel.updateVideoSettings { it.copy(resumePositionEnabled = c) }
                }
                MediaToggleRow("Ambient Theater Glow & Paksa Teater", v.theaterGlow || v.theaterLayoutForce) { c ->
                    viewModel.updateVideoSettings { it.copy(theaterGlow = c, theaterLayoutForce = c) }; onReinjectActiveTab()
                }
                MediaToggleRow("GIF Putar Hanya Saat Disentuh", v.gifHoverToPlay) { c ->
                    viewModel.updateVideoSettings { it.copy(gifHoverToPlay = c) }; onReinjectActiveTab()
                }
                MediaToggleRow("Hentikan Preload Video di Hotspot Seluler", v.disablePreloadOnMetered) { c ->
                    viewModel.updateVideoSettings { it.copy(disablePreloadOnMetered = c) }; onReinjectActiveTab()
                }
                MediaToggleRow("Overlay Histogram Warna Video", v.histogramOverlay) { c ->
                    viewModel.updateVideoSettings { it.copy(histogramOverlay = c) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    StreamingQualityLock.entries.forEach { q ->
                        FilterChip(
                            selected = v.adaptiveQualityLock == q,
                            onClick = { viewModel.updateVideoSettings { it.copy(adaptiveQualityLock = q) } },
                            label = { Text(q.label) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    ColorProfileMode.entries.forEach { cp ->
                        FilterChip(
                            selected = v.colorProfile == cp,
                            onClick = { viewModel.updateVideoSettings { it.copy(colorProfile = cp) }; onReinjectActiveTab() },
                            label = { Text(cp.label) }
                        )
                    }
                }
                Button(onClick = onStartSlideshow, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Collections, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Mode Slideshow Galeri Halaman")
                }
            }
        }

        // Subtitle Engine (634-637)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Subtitles, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Kustomisasi & Subtitle Eksternal .SRT/.VTT", style = MaterialTheme.typography.titleSmall)
                }
                Text("Ukuran Teks: ${sub.fontSizeSp}sp • Sinkronisasi: ${sub.syncOffsetMs} ms", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = sub.fontSizeSp.toFloat(),
                    onValueChange = { sz -> viewModel.updateSubtitleSettings { it.copy(fontSizeSp = sz.toInt()) }; onReinjectActiveTab() },
                    valueRange = 12f..28f
                )
                Slider(
                    value = sub.syncOffsetMs.toFloat(),
                    onValueChange = { ms -> viewModel.updateSubtitleSettings { it.copy(syncOffsetMs = ms.toInt()) }; onReinjectActiveTab() },
                    valueRange = -5000f..5000f
                )
                MediaToggleRow("Tampilan Subtitle Ganda Dual-Bahasa", sub.dualSubtitleEnabled) { c ->
                    viewModel.updateSubtitleSettings { it.copy(dualSubtitleEnabled = c) }; onReinjectActiveTab()
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onPickSubtitleFile, modifier = Modifier.weight(1f)) {
                        Text(if (sub.externalSubtitleName.isBlank()) "Muat File .SRT / .VTT" else "Ganti: ${sub.externalSubtitleName}")
                    }
                    if (sub.externalCues.isNotEmpty()) {
                        TextButton(onClick = { viewModel.clearExternalSubtitles(); onReinjectActiveTab() }) {
                            Text("Hapus")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MediaAudioAndAmbientPanel(
    state: MediaUiState,
    viewModel: MediaViewModel,
    onPickLocalMedia: () -> Unit,
    onToggleTabAudioRecord: () -> Unit,
    onEditLocalMetadata: (LocalMediaEntry) -> Unit,
    onReinjectActiveTab: () -> Unit
) {
    val a = state.audioSettings
    val activeLocal = state.localLibrary.firstOrNull { it.id == state.activeLocalMediaId }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Spectrum Visualizer & Booster (618, 696)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Penguat Volume (${a.globalBoostPercent}%) & Equalizer 10-Band", style = MaterialTheme.typography.titleSmall)
                }
                if (a.spectrumVisualizer) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .padding(vertical = 4.dp)
                    ) {
                        state.spectrumBars.forEach { bar ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height((bar * 34).dp.coerceAtLeast(4.dp))
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                    }
                }
                Slider(
                    value = a.globalBoostPercent.toFloat(),
                    onValueChange = { pct ->
                        viewModel.updateAudioSettings { it.copy(globalBoostPercent = pct.toInt()) }
                        onReinjectActiveTab()
                    },
                    valueRange = 100f..600f
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    EqPreset.entries.forEach { p ->
                        FilterChip(
                            selected = a.eqPreset == p,
                            onClick = { viewModel.selectEqPreset(p); onReinjectActiveTab() },
                            label = { Text(p.label) }
                        )
                    }
                }
                // Compact 10-band EQ sliders
                MediaEngine.EQ_FREQUENCIES_HZ.forEachIndexed { idx, hz ->
                    val label = if (hz >= 1000) "${hz / 1000}k" else "${hz}Hz"
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(42.dp))
                        Slider(
                            value = a.eqBandsDb.getOrElse(idx) { 0 }.toFloat(),
                            onValueChange = { db -> viewModel.setEqBand(idx, db.toInt()); onReinjectActiveTab() },
                            valueRange = -12f..12f,
                            modifier = Modifier.weight(1f)
                        )
                        Text("${a.eqBandsDb.getOrElse(idx) { 0 }}dB", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(38.dp))
                    }
                }
            }
        }

        // Output Switcher, Audio Features & Recording (620-626, 639, 672-674, 687, 691, 693)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Perangkat Audio & Pemrosesan Suara", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    state.audioOutputs.forEach { out ->
                        FilterChip(
                            selected = a.selectedOutputDeviceId == out.id,
                            onClick = { viewModel.selectAudioOutput(out) },
                            label = { Text(out.label) }
                        )
                    }
                }
                Text("Kompensasi Sinkronisasi Audio-Video Bluetooth: ${a.avSyncOffsetMs} ms", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = a.avSyncOffsetMs.toFloat(),
                    onValueChange = { ms -> viewModel.updateAudioSettings { it.copy(avSyncOffsetMs = ms.toInt()) } },
                    valueRange = -500f..500f
                )
                MediaToggleRow("Normalisasi Suara / Loudness Limiter", a.normalizationEnabled) { c ->
                    viewModel.updateAudioSettings { it.copy(normalizationEnabled = c) }; onReinjectActiveTab()
                }
                MediaToggleRow("Campuran Audio Mono / Satu Earphone", a.monoMix) { c ->
                    viewModel.updateAudioSettings { it.copy(monoMix = c) }; onReinjectActiveTab()
                }
                MediaToggleRow("Simulasi Audio Spasial 3D Surround", a.spatial3dSurround) { c ->
                    viewModel.updateAudioSettings { it.copy(spatial3dSurround = c) }; onReinjectActiveTab()
                }
                MediaToggleRow("Audio Ducking (Kecilkan Musik Saat Panggilan)", a.audioDucking) { c ->
                    viewModel.updateAudioSettings { it.copy(audioDucking = c) }
                }
                MediaToggleRow("Pemutaran Latar Belakang & Kontrol OS", a.backgroundPlayback) { c ->
                    viewModel.updateAudioSettings { it.copy(backgroundPlayback = c, mediaSessionOsControls = c) }
                }
                MediaToggleRow("Jeda Tab Lama Saat Media Baru Diputar", a.autoPauseNewMedia) { c ->
                    viewModel.updateAudioSettings { it.copy(autoPauseNewMedia = c) }
                }
                MediaToggleRow("Mode Web Audio Latensi Rendah <10ms & MIDI", a.webAudioLowLatency) { c ->
                    viewModel.updateAudioSettings { it.copy(webAudioLowLatency = c, builtInMidiSynth = true) }; onReinjectActiveTab()
                }
                MediaToggleRow("Cegah Pembajakan Tombol Volume Fisik", a.preventVolumeKeyHijack) { c ->
                    viewModel.updateAudioSettings { it.copy(preventVolumeKeyHijack = c) }; onReinjectActiveTab()
                }
                Button(onClick = onToggleTabAudioRecord, modifier = Modifier.fillMaxWidth()) {
                    Icon(if (state.isRecordingTabAudio) Icons.Filled.Stop else Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (state.isRecordingTabAudio) "Hentikan Rekaman Audio" else "Rekam Audio ke File Lokal .M4A")
                }
            }
        }

        // Ambient Background Soundscapes (629)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.MusicNote, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Suara Latar Fokus (Ambient Soundscapes)", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    if (state.ambientVolumes.isNotEmpty()) {
                        TextButton(onClick = { viewModel.stopAllAmbient() }) { Text("Matikan") }
                    }
                }
                AmbientChannel.entries.forEach { ch ->
                    val vol = state.ambientVolumes[ch] ?: 0f
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(ch.label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(110.dp))
                        Slider(
                            value = vol,
                            onValueChange = { v -> viewModel.toggleAmbientChannel(ch, v) },
                            valueRange = 0f..1f,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Sleep Timer (667)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (state.sleepTimerRemainingSec > 0) "Timer Tidur Aktif: ${state.sleepTimerRemainingSec / 60}m ${state.sleepTimerRemainingSec % 60}d"
                        else "Timer Tidur Media Otomatis",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    listOf(0, 15, 30, 60, 90).forEach { m ->
                        FilterChip(
                            selected = a.sleepTimerMinutes == m,
                            onClick = { viewModel.setSleepTimer(m) },
                            label = { Text(if (m == 0) "Mati" else "$m mnt") }
                        )
                    }
                }
            }
        }

        // Built-in Local Media Player & Metadata Editor (624, 657, 658, 698)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.AudioFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Pemutar Media Lokal (MP4/MKV/FLAC/Opus)", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                }
                Button(onClick = onPickLocalMedia, modifier = Modifier.fillMaxWidth()) {
                    Text("Buka File Video / Musik dari Perangkat")
                }
                if (activeLocal != null) {
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(activeLocal.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text("${activeLocal.artist} • ${activeLocal.album}", style = MaterialTheme.typography.labelSmall)
                            if (state.localDurationMs > 0) {
                                Slider(
                                    value = state.localPositionMs.toFloat(),
                                    onValueChange = { viewModel.seekLocalMedia(it.toLong()) },
                                    valueRange = 0f..state.localDurationMs.toFloat().coerceAtLeast(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                IconButton(onClick = { viewModel.toggleLocalPlayPause() }) {
                                    Icon(if (state.localIsPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = "Putar/Jeda")
                                }
                                IconButton(onClick = { viewModel.stopLocalMedia() }) {
                                    Icon(Icons.Filled.Stop, contentDescription = "Hentikan")
                                }
                                TextButton(onClick = { onEditLocalMetadata(activeLocal) }) {
                                    Text("Edit Tag ID3")
                                }
                            }
                        }
                    }
                }
                state.localLibrary.take(5).forEach { entry ->
                    HorizontalDivider()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable { viewModel.playLocalMedia(entry) }
                            .padding(vertical = 4.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.title, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${entry.artist} • ${entry.mimeType}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { onEditLocalMetadata(entry) }) { Text("Edit") }
                    }
                }
            }
        }
    }
}

@Composable
fun MediaToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
