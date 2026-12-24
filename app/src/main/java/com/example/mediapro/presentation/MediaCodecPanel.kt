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
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.mediapro.domain.MediaProUiState
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WbSuccess
import java.util.Locale

@Composable
fun MediaCodecPanel(
    state: MediaProUiState,
    onToggleHwOnly: () -> Unit,
    onCodecFilterChange: (String) -> Unit,
    onPickLocalMedia: () -> Unit,
    onPickSubtitleFile: () -> Unit
) {
    val filteredCodecs = remember(state.codecs, state.showHardwareCodecsOnly, state.codecFilterQuery) {
        val q = state.codecFilterQuery.trim().lowercase(Locale.ROOT)
        state.codecs.filter { c ->
            val hwOk = !state.showHardwareCodecsOnly || c.isHardwareAccelerated
            val qOk = q.isBlank() || c.name.lowercase(Locale.ROOT).contains(q) || c.mimeType.lowercase(Locale.ROOT).contains(q)
            hwOk && qOk
        }
    }

    val hwCount = remember(state.codecs) { state.codecs.count { it.isHardwareAccelerated } }
    val swCount = remember(state.codecs) { state.codecs.count { !it.isHardwareAccelerated } }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Local Media & Subtitle SAF Inspectors
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onPickLocalMedia,
                modifier = Modifier.weight(1f).testTag("media_pick_local_btn")
            ) {
                Icon(Icons.Filled.AudioFile, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Cek Metadata")
            }
            OutlinedButton(
                onClick = onPickSubtitleFile,
                modifier = Modifier.weight(1f).testTag("media_pick_subtitle_btn")
            ) {
                Icon(Icons.Filled.Subtitles, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Uji Subtitle")
            }
        }

        // Extracted Local Media Metadata Card
        state.localMetadata?.let { meta ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Metadata Berkas Lokal", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text("${meta.title} — ${meta.artist}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Text("Album: ${meta.album} • Sampul tertanam: ${if (meta.hasAlbumArt) "Ada" else "Tidak"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "Durasi: ${meta.durationMs / 1000}d • Bitrate: ${meta.bitrateBps / 1000} kbps • " +
                            if (meta.hasVideo) "Video ${meta.width}x${meta.height}" else "Audio ${meta.sampleRateHz} Hz",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = MonoFontFamily
                    )
                }
            }
        }

        // Parsed Subtitle Preview Card
        if (state.parsedSubtitles.isNotEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Pratinjau Subtitle (${state.parsedSubtitles.size} cue • ${state.detectedSubtitleCharset})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    state.parsedSubtitles.take(5).forEach { cue ->
                        Text(
                            "#${cue.index} [${cue.startMs / 1000.0}s–${cue.endMs / 1000.0}s] ${cue.text.replace('\n', ' ')}",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Real Hardware / Software MediaCodec Inventory
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Inventaris Codec Perangkat (HW: $hwCount • SW: $swCount)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = state.codecFilterQuery,
                        onValueChange = onCodecFilterChange,
                        placeholder = { Text("av1, vp9, hevc, opus, flac...") },
                        leadingIcon = { Icon(Icons.Filled.Search, null) },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("media_codec_search_input")
                    )
                    FilterChip(
                        selected = state.showHardwareCodecsOnly,
                        onClick = onToggleHwOnly,
                        label = { Text("HW Saja") }
                    )
                }

                filteredCodecs.take(30).forEach { c ->
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(c.mimeType, style = MaterialTheme.typography.labelLarge)
                            Text(c.name, style = MaterialTheme.typography.labelSmall, fontFamily = MonoFontFamily, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Surface(
                            color = (if (c.isHardwareAccelerated) WbSuccess else MaterialTheme.colorScheme.secondary).copy(alpha = 0.14f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                (if (c.isHardwareAccelerated) "HW" else "SW") + if (c.isEncoder) " ENC" else " DEC",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (c.isHardwareAccelerated) WbSuccess else MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}
