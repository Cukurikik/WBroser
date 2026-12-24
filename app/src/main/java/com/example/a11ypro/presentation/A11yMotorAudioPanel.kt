package com.example.a11ypro.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.ImportExport
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.a11ypro.domain.A11yProSettings
import com.example.a11ypro.domain.FocusRingColor
import com.example.a11ypro.domain.OneHandedSide
import com.example.a11ypro.domain.ScrollCurveMode
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun A11yMotorAudioPanel(
    settings: A11yProSettings,
    onUpdateSettings: ((A11yProSettings) -> A11yProSettings) -> Unit,
    onPlayTestCue: (String) -> Unit,
    onExportProfile: () -> Unit,
    onImportProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("a11y_motor_audio_list"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            A11yCard(Icons.Filled.Keyboard, "Fokus Keyboard & Pembaca Layar") {
                A11ySwitch("Sinkronisasi Live Region (aria-live)", "Kirim pembaruan dinamis tanpa memutus bacaan", settings.liveRegionSync) { c ->
                    onUpdateSettings { it.copy(liveRegionSync = c) }
                }
                A11ySwitch("Cincin Fokus Terlihat (:focus-visible)", "Garis tepi tegas di elemen yang sedang fokus", settings.customFocusRingEnabled) { c ->
                    onUpdateSettings { it.copy(customFocusRingEnabled = c) }
                }
                if (settings.customFocusRingEnabled) {
                    Text("Warna Cincin Fokus", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FocusRingColor.entries.forEach { col ->
                            FilterChip(
                                selected = settings.focusRingColor == col,
                                onClick = { onUpdateSettings { it.copy(focusRingColor = col) } },
                                label = { Text(col.label) }
                            )
                        }
                    }
                    A11ySlider("Ketebalan Cincin Fokus", "${settings.focusRingWidthPx} px", settings.focusRingWidthPx.toFloat(), 1f..8f) { v ->
                        onUpdateSettings { it.copy(focusRingWidthPx = v.roundToInt()) }
                    }
                }
                A11ySwitch("Tautan Lewati ke Konten Utama", "Sediakan pintasan di urutan tab pertama", settings.skipToContentLink) { c ->
                    onUpdateSettings { it.copy(skipToContentLink = c) }
                }
                A11ySwitch("Perangkap Fokus Dialog Modal", "Jaga tombol Tab tetap berada di dalam modal", settings.focusTrapGuard) { c ->
                    onUpdateSettings { it.copy(focusTrapGuard = c) }
                }
                A11ySwitch("Urutan Tab Konsisten", "Normalkan tabindex positif acak pada halaman", settings.consistentTabOrder) { c ->
                    onUpdateSettings { it.copy(consistentTabOrder = c) }
                }
                A11ySwitch("Indikator Kursor Teks (Caret)", "Pertebal warna kursor navigasi teks", settings.caretBrowsingIndicator) { c ->
                    onUpdateSettings { it.copy(caretBrowsingIndicator = c) }
                }
                A11ySwitch("Kompatibilitas Sticky Keys", "Dukung penekanan tombol pintasan berurutan", settings.stickyKeysCompatible) { c ->
                    onUpdateSettings { it.copy(stickyKeysCompatible = c) }
                }
                A11ySwitch("Perbaikan Label Formulir", "Bantu pembaca layar mengenali input tanpa label", settings.formLabelFixer) { c ->
                    onUpdateSettings { it.copy(formLabelFixer = c) }
                }
                A11ySwitch("Pengumuman Kesalahan Formulir", "Sorot pesan validasi untuk teknologi asistif", settings.formErrorAnnouncementBoost) { c ->
                    onUpdateSettings { it.copy(formErrorAnnouncementBoost = c) }
                }
            }
        }

        item {
            A11yCard(Icons.Filled.TouchApp, "Ergonomi Sentuh, Pointer & Guliran") {
                A11ySwitch("Panel Navigasi Besar di Layar", "Tombol Atas/Bawah/Kembali/Maju/Reload besar", settings.onScreenNavToolbar) { c ->
                    onUpdateSettings { it.copy(onScreenNavToolbar = c) }
                }
                A11ySwitch("Perluas Area Klik (Hitbox)", "Perbesar area bidik tombol & tautan kecil", settings.largeHitboxExpansion) { c ->
                    onUpdateSettings { it.copy(largeHitboxExpansion = c) }
                }
                A11ySwitch("Klik Tahan Otomatis (Dwell Click)", "Picu klik otomatis saat kursor diam", settings.dwellClickEnabled) { c ->
                    onUpdateSettings { it.copy(dwellClickEnabled = c) }
                }
                if (settings.dwellClickEnabled) {
                    A11ySlider("Durasi Tahan Dwell Click", "${settings.dwellClickDurationMs} ms", settings.dwellClickDurationMs.toFloat(), 300f..3000f) { v ->
                        onUpdateSettings { it.copy(dwellClickDurationMs = v.roundToInt()) }
                    }
                }
                A11ySlider("Filter Debounce Klik", "${settings.clickDebounceMs} ms", settings.clickDebounceMs.toFloat(), 0f..500f) { v ->
                    onUpdateSettings { it.copy(clickDebounceMs = v.roundToInt()) }
                }
                A11ySlider("Lebar Scrollbar Halaman", "${settings.scrollbarWidthPx} px", settings.scrollbarWidthPx.toFloat(), 8f..32f) { v ->
                    onUpdateSettings { it.copy(scrollbarWidthPx = v.roundToInt()) }
                }
                A11ySwitch("Scrollbar Selalu Terlihat", "Jangan sembunyikan scrollbar otomatis", settings.persistentScrollbar) { c ->
                    onUpdateSettings { it.copy(persistentScrollbar = c) }
                }
                A11ySlider("Tumpang Tindih Page Up/Down", "${settings.pageScrollOverlapPercent}%", settings.pageScrollOverlapPercent.toFloat(), 0f..50f) { v ->
                    onUpdateSettings { it.copy(pageScrollOverlapPercent = v.roundToInt()) }
                }
                Text("Kurva Guliran Halaman", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ScrollCurveMode.entries.forEach { m ->
                        FilterChip(
                            selected = settings.scrollCurveMode == m,
                            onClick = { onUpdateSettings { it.copy(scrollCurveMode = m) } },
                            label = { Text(m.label) }
                        )
                    }
                }
                Text("Mode Toolbar Satu Tangan", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OneHandedSide.entries.forEach { side ->
                        FilterChip(
                            selected = settings.oneHandedSide == side,
                            onClick = { onUpdateSettings { it.copy(oneHandedSide = side) } },
                            label = { Text(side.label) }
                        )
                    }
                }
                A11ySlider("Langkah Zoom Keyboard", "${settings.zoomStepPercent}%", settings.zoomStepPercent.toFloat(), 5f..25f) { v ->
                    onUpdateSettings { it.copy(zoomStepPercent = v.roundToInt()) }
                }
                A11ySlider("Skala UI Browser", "${settings.uiScalePercent}%", settings.uiScalePercent.toFloat(), 85f..140f) { v ->
                    onUpdateSettings { it.copy(uiScalePercent = v.roundToInt()) }
                }
                A11ySlider("Sensitivitas Sapuan Tepi", "${settings.edgeGestureThresholdDp} dp", settings.edgeGestureThresholdDp.toFloat(), 12f..64f) { v ->
                    onUpdateSettings { it.copy(edgeGestureThresholdDp = v.roundToInt()) }
                }
                A11ySlider("Durasi Tekan Lama", "${settings.longPressDurationMs} ms", settings.longPressDurationMs.toFloat(), 300f..1500f) { v ->
                    onUpdateSettings { it.copy(longPressDurationMs = v.roundToInt()) }
                }
                A11ySwitch("Ikon + Label Teks Toolbar", "Tampilkan keterangan di bawah ikon utama", settings.iconPlusTextToolbar) { c ->
                    onUpdateSettings { it.copy(iconPlusTextToolbar = c) }
                }
                A11ySwitch("Tampilan Pengaturan Ringkas", "Fokus pada opsi utama dengan teks lega", settings.simplifiedSettingsView) { c ->
                    onUpdateSettings { it.copy(simplifiedSettingsView = c) }
                }
                A11ySwitch("Peringatan Visual Popup Diblokir", "Tampilkan indikator visual untuk popup diblokir", settings.visualPopupBlockAlert) { c ->
                    onUpdateSettings { it.copy(visualPopupBlockAlert = c) }
                }
            }
        }

        item {
            A11yCard(Icons.Filled.GraphicEq, "Isyarat Audio & Keseimbangan Suara") {
                A11ySwitch("Nada Saat Halaman Selesai Dimuat", "Isyarat lembut ketika tab selesai memuat", settings.audioCuePageLoad) { c ->
                    onUpdateSettings { it.copy(audioCuePageLoad = c) }
                }
                A11ySwitch("Nada Navigasi Maju/Mundur", "Umpan balik suara perpindahan riwayat", settings.audioCueNavigation) { c ->
                    onUpdateSettings { it.copy(audioCueNavigation = c) }
                }
                A11ySwitch("Nada Perpindahan Tab", "Nada singkat saat berpindah antar tab", settings.audioCueTabSwitch) { c ->
                    onUpdateSettings { it.copy(audioCueTabSwitch = c) }
                }
                A11ySwitch("Nada Pencarian Berputar Ulang", "Penanda saat Find-in-Page kembali ke awal", settings.audioCueFindWrap) { c ->
                    onUpdateSettings { it.copy(audioCueFindWrap = c) }
                }
                A11ySlider(
                    "Keseimbangan Stereo (Kiri ↔ Kanan)",
                    when {
                        settings.audioBalance < -0.1f -> "Kiri ${(-settings.audioBalance * 100).roundToInt()}%"
                        settings.audioBalance > 0.1f -> "Kanan ${(settings.audioBalance * 100).roundToInt()}%"
                        else -> "Tengah"
                    },
                    settings.audioBalance,
                    -1f..1f
                ) { v -> onUpdateSettings { it.copy(audioBalance = v) } }
                A11ySwitch("Paksa Stereo ke Mono", "Gabungkan saluran kiri & kanan menjadi mono", settings.forceMonoAudio) { c ->
                    onUpdateSettings { it.copy(forceMonoAudio = c) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onPlayTestCue("load") }, modifier = Modifier.weight(1f)) { Text("Uji Nada") }
                    OutlinedButton(onClick = { onPlayTestCue("nav") }, modifier = Modifier.weight(1f)) { Text("Uji Nav") }
                }
            }
        }

        item {
            A11yCard(Icons.Filled.ImportExport, "Profil Aksesibilitas") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onExportProfile, modifier = Modifier.weight(1f).testTag("a11y_export_profile_btn")) {
                        Text("Ekspor Profil")
                    }
                    OutlinedButton(onClick = onImportProfile, modifier = Modifier.weight(1f).testTag("a11y_import_profile_btn")) {
                        Text("Impor Profil")
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}
