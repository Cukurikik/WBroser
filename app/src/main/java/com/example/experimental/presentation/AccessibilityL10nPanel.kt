package com.example.experimental.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.TabItem
import com.example.experimental.domain.ColorBlindMode
import com.example.experimental.domain.ExperimentalEngine
import com.example.experimental.domain.ExperimentalState
import com.example.experimental.domain.RubyPhoneticsMode

@Composable
fun AccessibilityL10nPanel(
    expState: ExperimentalState,
    activeTab: TabItem?,
    viewModel: ExperimentalViewModel,
    onReadAloudPage: () -> Unit,
    onTranslatePage: (offlineOnly: Boolean) -> Unit,
    onReinjectA11y: () -> Unit,
    onStartVoiceCommand: () -> Unit
) {
    val a = expState.a11y

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 540.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // 1. Built-in Read Aloud TTS + Speed/Pitch + Word Sync Highlight (901-903)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Pembaca Suara (Read Aloud TTS) & Disleksia", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = onReadAloudPage) {
                        Icon(if (expState.isReadAloudSpeaking) Icons.Filled.Stop else Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(if (expState.isReadAloudSpeaking) "Hentikan Baca" else "Bacakan Halaman")
                    }
                    OutlinedButton(onClick = onStartVoiceCommand) {
                        Text("Dikte / Suara")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    listOf("id-ID" to "Indonesia", "en-US" to "English", "ja-JP" to "日本語", "ar-SA" to "العربية").forEach { (tag, label) ->
                        FilterChip(
                            selected = a.ttsLanguageTag == tag,
                            onClick = { viewModel.updateA11y { it.copy(ttsLanguageTag = tag) } },
                            label = { Text(label) }
                        )
                    }
                }
                Text("Kecepatan Suara: ${"%.1fx".format(a.ttsSpeed)} • Nada: ${"%.1fx".format(a.ttsPitch)}", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = a.ttsSpeed,
                    onValueChange = { s -> viewModel.updateA11y { it.copy(ttsSpeed = s) } },
                    valueRange = 0.5f..3.0f
                )
                Slider(
                    value = a.ttsPitch,
                    onValueChange = { p -> viewModel.updateA11y { it.copy(ttsPitch = p) } },
                    valueRange = 0.5f..2.0f
                )
                ToggleSettingRow("Sorotan Kata Sinkron saat Dibacakan", a.wordHighlightSync) { v ->
                    viewModel.updateA11y { it.copy(wordHighlightSync = v) }
                }
                ToggleSettingRow("Font Ramah Disleksia (OpenDyslexic Style)", a.dyslexiaFontEnabled) { v ->
                    viewModel.updateA11y { it.copy(dyslexiaFontEnabled = v) }
                    onReinjectA11y()
                }
                ToggleSettingRow("Mode Bionic Reading (Tebalkan Awal Kata)", a.bionicReadingEnabled) { v ->
                    viewModel.updateA11y { it.copy(bionicReadingEnabled = v) }
                    onReinjectA11y()
                }
                ToggleSettingRow("Penggaris Baca / Focus Mask Transparan", a.readingRulerEnabled) { v ->
                    viewModel.updateA11y { it.copy(readingRulerEnabled = v) }
                }
            }
        }

        // 2. Visual Contrast, Color Blindness, Motion & Typography Accessibility (908-924)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Visual, Kontras, Motorik & Tipografi Web", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("Filter Buta Warna Waktu-Nyata", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    ColorBlindMode.entries.forEach { mode ->
                        FilterChip(
                            selected = a.colorBlindMode == mode,
                            onClick = {
                                viewModel.updateA11y { it.copy(colorBlindMode = mode) }
                                onReinjectA11y()
                            },
                            label = { Text(mode.label) }
                        )
                    }
                }
                ToggleSettingRow("Filter Kontras Tinggi Web", a.highContrastWeb) { v ->
                    viewModel.updateA11y { it.copy(highContrastWeb = v) }; onReinjectA11y()
                }
                ToggleSettingRow("Matikan Animasi & Gerakan (Reduce Motion)", a.reduceMotion) { v ->
                    viewModel.updateA11y { it.copy(reduceMotion = v) }; onReinjectA11y()
                }
                ToggleSettingRow("Hentikan Elemen Berkedip / Fotosensitif", a.stopBlinkingContent) { v ->
                    viewModel.updateA11y { it.copy(stopBlinkingContent = v) }; onReinjectA11y()
                }
                ToggleSettingRow("Garis Fokus Tebal & Kursor Besar", a.largeCursorFocusRing) { v ->
                    viewModel.updateA11y { it.copy(largeCursorFocusRing = v) }; onReinjectA11y()
                }
                ToggleSettingRow("Label Pintasan Tautan Keyboard (Vimium A-Z)", a.vimiumLinkHintsEnabled) { v ->
                    viewModel.updateA11y { it.copy(vimiumLinkHintsEnabled = v) }; onReinjectA11y()
                }
                ToggleSettingRow("Tampilan Sederhana Bebas Kekacauan", a.simplifiedAccessibilityView) { v ->
                    viewModel.updateA11y { it.copy(simplifiedAccessibilityView = v) }; onReinjectA11y()
                }
                ToggleSettingRow("Lonceng Visual (Kilatan Tepi untuk Peringatan)", a.visualBellFlash) { v ->
                    viewModel.updateA11y { it.copy(visualBellFlash = v) }
                }
                ToggleSettingRow("Getar Haptik & Dukungan Switch Eksternal", a.hapticFeedbackEnabled) { v ->
                    viewModel.updateA11y { it.copy(hapticFeedbackEnabled = v, switchControlMode = v) }
                }
                Text("Ukuran Huruf Minimum: ${if (a.minFontSizePx == 0) "Default" else "${a.minFontSizePx}px"} • Tinggi Baris: ${"%.1fx".format(a.lineHeightMultiplier)}", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = a.minFontSizePx.toFloat(),
                    onValueChange = { px -> viewModel.updateA11y { it.copy(minFontSizePx = px.toInt()) } },
                    onValueChangeFinished = onReinjectA11y,
                    valueRange = 0f..22f
                )
                Slider(
                    value = a.lineHeightMultiplier,
                    onValueChange = { lh -> viewModel.updateA11y { it.copy(lineHeightMultiplier = lh) } },
                    onValueChangeFinished = onReinjectA11y,
                    valueRange = 1.0f..2.2f
                )
            }
        }

        // 3. Translator, Bilingual, Phonetics Ruby, RTL, Locale & Emoji Picker (925-940)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Penerjemah Halaman, Lokalisasi & Fonetik", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    ExperimentalEngine.SUPPORTED_TRANSLATE_LANGUAGES.forEach { (code, name) ->
                        FilterChip(
                            selected = a.targetTranslateLang == code,
                            onClick = { viewModel.updateA11y { it.copy(targetTranslateLang = code) } },
                            label = { Text(name) }
                        )
                    }
                }
                ToggleSettingRow("Mode Dwi-Bahasa Berdampingan (Asli + Terjemahan)", a.bilingualSideBySide) { v ->
                    viewModel.updateA11y { it.copy(bilingualSideBySide = v) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onTranslatePage(false) }, enabled = !expState.isTranslating) {
                        Icon(Icons.Filled.Translate, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(if (expState.isTranslating) "Menerjemahkan..." else "Terjemahkan Halaman")
                    }
                    OutlinedButton(onClick = { onTranslatePage(true) }) {
                        Text("Kamus Offline")
                    }
                }
                if (expState.translatedResultBody.isNotBlank()) {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(expState.translatedResultTitle, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Text(expState.translatedResultBody, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                HorizontalDivider()
                Text("Panduan Fonetik Ruby (Romaji / Pinyin)", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RubyPhoneticsMode.entries.forEach { rm ->
                        FilterChip(
                            selected = a.rubyMode == rm,
                            onClick = { viewModel.updateA11y { it.copy(rubyMode = rm) }; onReinjectA11y() },
                            label = { Text(rm.label) }
                        )
                    }
                }
                ToggleSettingRow("Tata Letak Kanan-ke-Kiri (RTL Arab/Ibrani)", a.rtlLayoutOverride) { v ->
                    viewModel.updateA11y { it.copy(rtlLayoutOverride = v) }; onReinjectA11y()
                }
                Text("Format Wilayah Aktif: ${ExperimentalEngine.formatLocaleNumberDemo(a.regionalLocaleCode)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    listOf("id-ID" to "ID (Rp)", "en-US" to "US ($)", "ja-JP" to "JP (¥)", "ar-SA" to "SA (ر.س)").forEach { (loc, lbl) ->
                        FilterChip(
                            selected = a.regionalLocaleCode == loc,
                            onClick = { viewModel.updateA11y { it.copy(regionalLocaleCode = loc) } },
                            label = { Text(lbl) }
                        )
                    }
                }
                OutlinedButton(onClick = { viewModel.toggleEmojiPicker(true) }) {
                    Icon(Icons.Filled.EmojiEmotions, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Buka Pemilih Emoji & Simbol Matematika")
                }
            }
        }
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp)
    ) {
        Text(title, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
