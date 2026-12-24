package com.example.media.presentation

import android.content.Intent
import android.graphics.Bitmap
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.media.domain.LocalMediaEntry
import com.example.media.domain.MediaUiState
import kotlin.math.roundToInt

@Composable
fun BrowserMediaHudOverlays(
    mediaState: MediaUiState,
    viewModel: MediaViewModel,
    onPlayPauseTab: (String) -> Unit,
    onToggleMuteTab: (String) -> Unit,
    onSeekTab: (String, Double) -> Unit,
    onSwitchToTab: (String) -> Unit,
    onExportReplay: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        // 1. FPS & Frame-Time Gaming HUD + Instant Replay (648, 689)
        if (mediaState.gamingSettings.fpsFrameTimeOverlay) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xCC0B1220),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 8.dp, end = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        "${mediaState.currentFps} FPS • ${String.format("%.1f", mediaState.frameTimeMs)} ms",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF4ADE80),
                        fontWeight = FontWeight.Bold
                    )
                    if (mediaState.gamingSettings.instantReplayBuffer) {
                        Spacer(Modifier.width(8.dp))
                        TextButton(onClick = onExportReplay) {
                            Text("Simpan Replay", color = Color(0xFF60A5FA), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // 2. Video Histogram Overlay (688)
        if (mediaState.videoSettings.histogramOverlay) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xBB090D16),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 8.dp, start = 10.dp)
                    .size(width = 136.dp, height = 56.dp)
            ) {
                Column(modifier = Modifier.padding(6.dp)) {
                    Text("Histogram RGB", style = MaterialTheme.typography.labelSmall, color = Color.White)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val bars = mediaState.spectrumBars
                        val step = size.width / bars.size.coerceAtLeast(1)
                        bars.forEachIndexed { i, v ->
                            val x = i * step + step * 0.5f
                            drawLine(
                                color = if (i % 3 == 0) Color(0xFFF87171) else if (i % 3 == 1) Color(0xFF4ADE80) else Color(0xFF60A5FA),
                                start = Offset(x, size.height),
                                end = Offset(x, size.height * (1f - v.coerceIn(0.1f, 1f))),
                                strokeWidth = 3f
                            )
                        }
                    }
                }
            }
        }

        // 3. Push-to-Talk & VAD Voice Indicator (642, 668)
        if (mediaState.gamingSettings.pushToTalkEnabled) {
            var micOpen by remember { mutableStateOf(false) }
            Surface(
                shape = CircleShape,
                color = if (micOpen || mediaState.vadSpeakingActive) Color(0xFF10B981) else Color(0xCC1E293B),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 12.dp, bottom = 78.dp)
            ) {
                IconButton(onClick = { micOpen = !micOpen }) {
                    Icon(
                        if (micOpen) Icons.Filled.Mic else Icons.Filled.MicOff,
                        contentDescription = "Push-to-Talk Mikrofon",
                        tint = Color.White
                    )
                }
            }
        }

        // 4. Built-in Live Captioning Overlay Bar (638)
        if (mediaState.subtitleSettings.liveCaptionEnabled) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xD90F172A),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 24.dp, vertical = 72.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text(
                        mediaState.liveCaptionText.ifBlank { "Live Caption mendengarkan audio..." },
                        color = Color.White,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    IconButton(onClick = { viewModel.setLiveCaptionActive(false) }) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup Live Caption", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // 5. Docked Mini-Players in Side Edge (664)
        val dockedPips = mediaState.pipWindows.filter { it.dockedToSidebar }
        if (dockedPips.isNotEmpty()) {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 10.dp, bottom = 84.dp)
            ) {
                dockedPips.forEach { pip ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        tonalElevation = 6.dp,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.width(210.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pip.title, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("Mini-Player Dock", style = MaterialTheme.typography.labelSmall)
                            }
                            IconButton(onClick = { onPlayPauseTab(pip.tabId) }) {
                                Icon(if (pip.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = "Putar/Jeda")
                            }
                            IconButton(onClick = { viewModel.closePipWindow(pip.id) }) {
                                Icon(Icons.Filled.Close, contentDescription = "Tutup")
                            }
                        }
                    }
                }
            }
        }

        // 6. Floating Draggable Multi-Window PiP & Live Chat Pop-outs (602-605, 694)
        mediaState.pipWindows.filterNot { it.dockedToSidebar }.forEach { pip ->
            Card(
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (pip.liveChatPopout) Color(0xEE18181B) else Color(0xEE0F172A)
                ),
                modifier = Modifier
                    .offset { IntOffset(pip.offsetX.roundToInt(), pip.offsetY.roundToInt()) }
                    .width(250.dp)
                    .alpha(pip.opacity)
                    .pointerInput(pip.id) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            viewModel.updatePipWindow(pip.id) {
                                it.copy(
                                    offsetX = (it.offsetX + dragAmount.x).coerceAtLeast(0f),
                                    offsetY = (it.offsetY + dragAmount.y).coerceAtLeast(0f)
                                )
                            }
                        }
                    }
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            pip.title,
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onSwitchToTab(pip.tabId) }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Ke Tab", tint = Color(0xFF60A5FA), modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { viewModel.closePipWindow(pip.id) }) {
                            Icon(Icons.Filled.Close, contentDescription = "Tutup PiP", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                    if (pip.liveChatPopout) {
                        Text("Panel obrolan siaran aktif disinkronkan dari tab.", color = Color(0xFFCBD5E1), style = MaterialTheme.typography.labelSmall)
                    } else {
                        if (pip.subtitleLine.isNotBlank()) {
                            Surface(color = Color(0xAA000000), shape = RoundedCornerShape(6.dp)) {
                                Text(pip.subtitleLine, color = Color.White, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(4.dp))
                            }
                        }
                        if (pip.durationSec > 0.0) {
                            Slider(
                                value = pip.currentSec.toFloat().coerceIn(0f, pip.durationSec.toFloat()),
                                onValueChange = { sec -> onSeekTab(pip.tabId, sec.toDouble()) },
                                valueRange = 0f..pip.durationSec.toFloat().coerceAtLeast(1f)
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onPlayPauseTab(pip.tabId) }) {
                                Icon(if (pip.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = "Putar/Jeda", tint = Color.White)
                            }
                            IconButton(onClick = {
                                viewModel.updatePipWindow(pip.id) { it.copy(isMuted = !it.isMuted) }
                                onToggleMuteTab(pip.tabId)
                            }) {
                                Icon(if (pip.isMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp, contentDescription = "Bisu", tint = Color.White)
                            }
                            Slider(
                                value = pip.opacity,
                                onValueChange = { op -> viewModel.updatePipWindow(pip.id) { it.copy(opacity = op) } },
                                valueRange = 0.3f..1.0f,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VideoSnapshotDialog(
    bitmap: Bitmap,
    onSavePng: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cuplikan Frame Video") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Snapshot Frame Video",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                )
                Text("Frame bersih tanpa overlay kontrol pemutar siap disimpan.", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = { onSavePng(); onDismiss() }) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Simpan PNG")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
    )
}

@Composable
fun LocalMediaMetadataDialog(
    entry: LocalMediaEntry,
    onSave: (title: String, artist: String, album: String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember(entry.id) { mutableStateOf(entry.title) }
    var artist by remember(entry.id) { mutableStateOf(entry.artist) }
    var album by remember(entry.id) { mutableStateOf(entry.album) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editor Metadata Media Lokal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Judul") }, singleLine = true)
                OutlinedTextField(value = artist, onValueChange = { artist = it }, label = { Text("Artis") }, singleLine = true)
                OutlinedTextField(value = album, onValueChange = { album = it }, label = { Text("Album") }, singleLine = true)
            }
        },
        confirmButton = { Button(onClick = { onSave(title, artist, album); onDismiss() }) { Text("Simpan") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
fun GallerySlideshowDialog(
    images: List<String>,
    index: Int,
    onStep: (Int) -> Unit,
    onOpenImageUrl: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val current = images.getOrNull(index).orEmpty()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Slideshow Galeri (${index + 1}/${images.size})") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(current, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { onStep(-1) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Sebelumnya")
                    }
                    OutlinedButton(onClick = { onStep(1) }, modifier = Modifier.weight(1f)) {
                        Text("Berikutnya")
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { if (current.isNotBlank()) onOpenImageUrl(current); onDismiss() }) { Text("Buka Gambar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
    )
}

@Composable
fun WirelessCastDialog(
    mediaState: MediaUiState,
    onSelectAudioOut: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Cast, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Cast, Miracast & DLNA")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Perangkat Audio / Display Nirkabel Lokal:", style = MaterialTheme.typography.labelLarge)
                mediaState.audioOutputs.forEach { dev ->
                    OutlinedButton(onClick = { onSelectAudioOut(dev.id) }, modifier = Modifier.fillMaxWidth()) {
                        Text("${dev.label} • ${dev.typeLabel}")
                    }
                }
                Button(
                    onClick = {
                        runCatching { context.startActivity(Intent(Settings.ACTION_CAST_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Buka Layar Nirkabel / Miracast Sistem")
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
    )
}
