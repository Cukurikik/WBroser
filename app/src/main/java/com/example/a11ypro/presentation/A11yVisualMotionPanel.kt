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
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.a11ypro.domain.A11yProSettings
import com.example.a11ypro.domain.FontOverrideMode
import com.example.a11ypro.domain.LinkColorPreset
import com.example.a11ypro.domain.ReaderColorPreset
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun A11yVisualMotionPanel(
    settings: A11yProSettings,
    onUpdateSettings: ((A11yProSettings) -> A11yProSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("a11y_visual_motion_list"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            A11yCard(Icons.Filled.Contrast, "Kontras, Warna & Pengurangan Distraksi") {
                A11ySwitch("Paksa Rasio Kontras Minimum (4.5:1)", "Gelapkan teks pudar agar terbaca tegas", settings.enforceMinContrast) { c ->
                    onUpdateSettings { it.copy(enforceMinContrast = c) }
                }
                A11ySwitch("Balik Warna (Lindungi Media)", "Latar gelap tanpa membalik warna foto/video", settings.invertColorsPreserveMedia) { c ->
                    onUpdateSettings { it.copy(invertColorsPreserveMedia = c) }
                }
                A11ySwitch("Mode Warna Terpaksa (Forced Colors)", "Palet kontras tinggi hitam-putih-kuning", settings.forcedColorsMode) { c ->
                    onUpdateSettings { it.copy(forcedColorsMode = c) }
                }
                A11ySwitch("Sembunyikan Gambar Latar Web", "Kurangi gambar dekoratif di belakang teks", settings.disableBackgroundImages) { c ->
                    onUpdateSettings { it.copy(disableBackgroundImages = c) }
                }
                A11ySlider("Lapisan Peredup Layar", "${settings.brightnessDimmerPercent}%", settings.brightnessDimmerPercent.toFloat(), 0f..75f) { v ->
                    onUpdateSettings { it.copy(brightnessDimmerPercent = v.roundToInt()) }
                }
                A11ySwitch("Palet Aman Buta Warna (Biru/Oranye)", "Ganti indikator merah/hijau menjadi biru/oranye", settings.colorblindSafePalette) { c ->
                    onUpdateSettings { it.copy(colorblindSafePalette = c) }
                }
                A11ySwitch("Toolbar Skala Abu-abu (Grayscale)", "Kurangi beban warna antarmuka browser", settings.grayscaleToolbarMode) { c ->
                    onUpdateSettings { it.copy(grayscaleToolbarMode = c) }
                }
                A11ySwitch("Kurangi Transparansi Menu", "Ganti efek buram dengan warna latar solid", settings.reducedTransparencyMode) { c ->
                    onUpdateSettings { it.copy(reducedTransparencyMode = c) }
                }
                A11ySwitch("Bilah Alamat Minim Distraksi", "Sembunyikan animasi ikon & lencana berlebih", settings.lowDistractionOmnibox) { c ->
                    onUpdateSettings { it.copy(lowDistractionOmnibox = c) }
                }
                A11ySwitch("Mode Cetak Kontras Tinggi", "Tata letak cetak tegas dengan huruf besar", settings.printHighContrastMode) { c ->
                    onUpdateSettings { it.copy(printHighContrastMode = c) }
                }
                Text("Preset Warna Tautan", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LinkColorPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = settings.linkColorPreset == preset,
                            onClick = { onUpdateSettings { it.copy(linkColorPreset = preset) } },
                            label = { Text(preset.label) }
                        )
                    }
                }
            }
        }

        item {
            A11yCard(Icons.Filled.TextFields, "Tipografi & Alat Bantu Baca") {
                A11ySwitch("Garis Pandu Baca", "Tampilkan garis horizontal yang dapat digeser", settings.readingLineGuideEnabled) { c ->
                    onUpdateSettings { it.copy(readingLineGuideEnabled = c) }
                }
                A11ySwitch("Masker Fokus Pita Baca", "Gelapkan area atas & bawah selain pita tengah", settings.readingMaskEnabled) { c ->
                    onUpdateSettings { it.copy(readingMaskEnabled = c) }
                }
                if (settings.readingMaskEnabled) {
                    A11ySlider("Tinggi Pita Masker Baca", "${settings.readingMaskHeightPercent}%", settings.readingMaskHeightPercent.toFloat(), 10f..50f) { v ->
                        onUpdateSettings { it.copy(readingMaskHeightPercent = v.roundToInt()) }
                    }
                }
                A11ySwitch("Paksa Perataan Kiri", "Ubah teks rata tengah/justify menjadi rata kiri", settings.forceLeftAlign) { c ->
                    onUpdateSettings { it.copy(forceLeftAlign = c) }
                }
                A11ySwitch("Jarak Paragraf Ekstra", "Renggangkan jarak vertikal antar paragraf", settings.extraParagraphSpacing) { c ->
                    onUpdateSettings { it.copy(extraParagraphSpacing = c) }
                }
                A11ySwitch("Spasi Antar Kata Ekstra", "Bantu pemrosesan visual teks padat", settings.extraWordSpacing) { c ->
                    onUpdateSettings { it.copy(extraWordSpacing = c) }
                }
                A11ySwitch("Nonaktifkan Huruf Kapital Semua", "Ubah ALL-CAPS menjadi format normal", settings.disableAllCaps) { c ->
                    onUpdateSettings { it.copy(disableAllCaps = c) }
                }
                A11ySwitch("Nonaktifkan Teks Miring", "Ubah teks miring panjang menjadi tegak", settings.disableItalics) { c ->
                    onUpdateSettings { it.copy(disableItalics = c) }
                }
                A11ySwitch("Angka Tabel Monospace", "Sejajarkan angka desimal dalam tabel", settings.monospaceTableNumbers) { c ->
                    onUpdateSettings { it.copy(monospaceTableNumbers = c) }
                }
                Text("Pengganti Keluarga Font", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FontOverrideMode.entries.forEach { m ->
                        FilterChip(
                            selected = settings.fontOverrideMode == m,
                            onClick = { onUpdateSettings { it.copy(fontOverrideMode = m) } },
                            label = { Text(m.label) }
                        )
                    }
                }
            }
        }

        item {
            A11yCard(Icons.Filled.Animation, "Kontrol Gerakan & Animasi") {
                A11ySwitch("Hentikan Animasi CSS", "Bekukan animasi putar, denyut, dan geser CSS", settings.stopCssAnimations) { c ->
                    onUpdateSettings { it.copy(stopCssAnimations = c) }
                }
                A11ySwitch("Hentikan Animasi SVG", "Bekukan grafik vektor bergerak", settings.stopSvgAnimations) { c ->
                    onUpdateSettings { it.copy(stopSvgAnimations = c) }
                }
                A11ySwitch("Matikan Efek Paralaks", "Hentikan latar berlapis pemicu pusing", settings.disableParallax) { c ->
                    onUpdateSettings { it.copy(disableParallax = c) }
                }
                A11ySwitch("Hentikan Gulir Tanpa Batas", "Dorong navigasi manual halaman panjang", settings.disableInfiniteScroll) { c ->
                    onUpdateSettings { it.copy(disableInfiniteScroll = c) }
                }
                A11ySwitch("Jeda Carousel Otomatis", "Berhentikan slideshow beranda agar tenang dibaca", settings.disableAutoCarousels) { c ->
                    onUpdateSettings { it.copy(disableAutoCarousels = c) }
                }
                A11ySwitch("Bisukan Video Putar Otomatis", "Tahan suara/gerak sebelum bingkai pertama", settings.muteAutoplayBeforeFirstFrame) { c ->
                    onUpdateSettings { it.copy(muteAutoplayBeforeFirstFrame = c) }
                }
                A11ySwitch("Cegah Kedip Judul Tab", "Hentikan perubahan judul tab yang mengganggu", settings.suppressTabTitleBlinking) { c ->
                    onUpdateSettings { it.copy(suppressTabTitleBlinking = c) }
                }
                A11ySwitch("Matikan Animasi Favicon", "Bekukan ikon tab bergerak", settings.disableFaviconAnimation) { c ->
                    onUpdateSettings { it.copy(disableFaviconAnimation = c) }
                }
                A11ySwitch("Mode Hemat Data Aksesibilitas", "Kurangi beban multimedia berat", settings.reducedDataA11yMode) { c ->
                    onUpdateSettings { it.copy(reducedDataA11yMode = c) }
                }
            }
        }

        item {
            A11yCard(Icons.Filled.AutoStories, "Kustomisasi Mode Baca") {
                Text("Preset Warna Mode Baca", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReaderColorPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = settings.readerPreset == preset,
                            onClick = { onUpdateSettings { it.copy(readerPreset = preset) } },
                            label = { Text(preset.label) }
                        )
                    }
                }
                A11ySlider("Lebar Kolom Artikel", "${settings.readerColumnWidthCh} karakter", settings.readerColumnWidthCh.toFloat(), 45f..95f) { v ->
                    onUpdateSettings { it.copy(readerColumnWidthCh = v.roundToInt()) }
                }
                A11ySwitch("Teks Rata Kiri-Kanan (Justify)", "Aktifkan perataan penuh di mode baca", settings.readerJustifyText) { c ->
                    onUpdateSettings { it.copy(readerJustifyText = c) }
                }
                A11ySwitch("Sorot Paragraf Fokus", "Redupkan paragraf lain saat membaca", settings.readerParagraphFocus) { c ->
                    onUpdateSettings { it.copy(readerParagraphFocus = c) }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
internal fun A11yCard(icon: ImageVector, title: String, content: @Composable () -> Unit) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            content()
        }
    }
}

@Composable
internal fun A11ySwitch(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
internal fun A11ySlider(label: String, valueText: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(valueText, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
        }
        Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onChange, valueRange = range)
    }
}
