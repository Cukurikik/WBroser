package com.example.a11ypro.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Title
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import com.example.a11ypro.domain.A11yProUiState
import com.example.ui.theme.WbSuccess
import kotlin.math.roundToInt

@Composable
fun A11yNavigationAuditPanel(
    state: A11yProUiState,
    currentHost: String,
    onApplyToActiveTab: () -> Unit,
    onScanHeadings: () -> Unit,
    onJumpToHeading: (Int) -> Unit,
    onScanLandmarks: () -> Unit,
    onJumpToLandmark: (Int) -> Unit,
    onRunAudit: () -> Unit,
    onSetSiteFontScale: (String, Int) -> Unit,
    onTranscriptSearch: (String) -> Unit,
    onExportTranscript: () -> Unit,
    onRunDiagnostics: () -> Unit,
    modifier: Modifier = Modifier
) {
    val siteScale = state.siteFontMultipliers[currentHost.trim().lowercase()] ?: 100
    var scaleDraft by remember(currentHost, siteScale) { mutableStateOf(siteScale.toFloat()) }

    LazyColumn(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("a11y_nav_audit_list"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            A11yCard(Icons.Filled.FormatSize, "Terapkan & Skala Huruf per Situs") {
                Button(onClick = onApplyToActiveTab, modifier = Modifier.fillMaxWidth().testTag("a11y_apply_page_btn")) {
                    Text("Terapkan Pengaturan Aksesibilitas ke Halaman Aktif")
                }
                if (currentHost.isNotBlank()) {
                    A11ySlider("Pengali Huruf: $currentHost", "${scaleDraft.roundToInt()}%", scaleDraft, 70f..220f) {
                        scaleDraft = it
                    }
                    OutlinedButton(
                        onClick = { onSetSiteFontScale(currentHost, scaleDraft.roundToInt()) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Simpan Skala Huruf untuk $currentHost") }
                }
            }
        }

        item {
            A11yCard(Icons.Filled.Title, "Struktur Tajuk Halaman (H1–H6)") {
                OutlinedButton(onClick = onScanHeadings, modifier = Modifier.fillMaxWidth().testTag("a11y_scan_headings_btn")) {
                    Text("Pindai Tajuk Halaman Aktif")
                }
                if (state.headings.isEmpty()) {
                    Text("Ketuk pindai untuk menampilkan navigasi tajuk.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        items(state.headings, key = { "h_${it.index}_${it.level}" }) { h ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { onJumpToHeading(h.index) }
                    .padding(start = ((h.level - 1) * 12).dp, top = 6.dp, bottom = 6.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("H${h.level}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("  ${h.text}", style = MaterialTheme.typography.bodyMedium, maxLines = 2)
            }
        }

        item {
            A11yCard(Icons.Filled.Explore, "Navigasi Landmark") {
                OutlinedButton(onClick = onScanLandmarks, modifier = Modifier.fillMaxWidth().testTag("a11y_scan_landmarks_btn")) {
                    Text("Pindai Landmark (Header/Nav/Main/Footer)")
                }
                state.landmarks.forEach { lm ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onJumpToLandmark(lm.index) }.padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(lm.role.uppercase(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text(lm.label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f).padding(start = 10.dp), maxLines = 1)
                    }
                }
            }
        }

        item {
            A11yCard(Icons.Filled.HealthAndSafety, "Audit Aksesibilitas & Alt-Text") {
                Button(onClick = onRunAudit, modifier = Modifier.fillMaxWidth().testTag("a11y_run_audit_btn")) {
                    Text("Jalankan Audit Halaman Aktif")
                }
                val r = state.auditReport
                Text(
                    "Gambar: ${r.totalImages} (${r.missingAltImages} tanpa alt) • Input tanpa label: ${r.unlabeledInputs} • Tajuk: ${r.headingCount} • Landmark: ${r.landmarkCount}",
                    style = MaterialTheme.typography.bodySmall
                )
                r.issues.forEach { iss ->
                    Text("• $iss", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                OutlinedButton(onClick = onRunDiagnostics, modifier = Modifier.fillMaxWidth().testTag("a11y_run_diag_btn")) {
                    Text("Perbarui Diagnostik Kompatibilitas")
                }
                state.diagnosticsSummary.forEach { (label, ok) ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            if (ok) Icons.Filled.CheckCircle else Icons.Filled.Error,
                            contentDescription = null,
                            tint = if (ok) WbSuccess else MaterialTheme.colorScheme.outline
                        )
                        Text(label, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        item {
            A11yCard(Icons.Filled.Subtitles, "Pencarian & Ekspor Transkrip") {
                OutlinedTextField(
                    value = state.transcriptSearch,
                    onValueChange = onTranscriptSearch,
                    label = { Text("Cari kata dalam transkrip") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                val q = state.transcriptSearch.trim().lowercase()
                val shown = if (q.isEmpty()) state.transcriptCues else state.transcriptCues.filter { it.text.lowercase().contains(q) }
                if (shown.isEmpty()) {
                    Text("Belum ada transkrip aktif untuk ditampilkan.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    shown.forEach { cue ->
                        Text("[${cue.timeSec / 60}:${(cue.timeSec % 60).toString().padStart(2, '0')}] ${cue.text}", style = MaterialTheme.typography.bodySmall)
                    }
                }
                OutlinedButton(onClick = onExportTranscript, modifier = Modifier.fillMaxWidth()) {
                    Text("Ekspor Transkrip (.txt)")
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}
