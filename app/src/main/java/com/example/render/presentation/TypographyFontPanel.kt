package com.example.render.presentation

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.render.domain.RenderUiState
import com.example.render.domain.SubpixelAaMode
import com.example.render.domain.WritingModeOverride

@Composable
fun TypographyFontPanel(
    state: RenderUiState,
    currentHost: String,
    viewModel: RenderViewModel
) {
    val s = state.settings
    var permHost by remember(currentHost) { mutableStateOf(currentHost) }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // Live Typography Specimen Preview
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Pratinjau Spesimen Tipografi Langsung", style = MaterialTheme.typography.labelLarge)
                val ff = buildString {
                    append(if (s.openTypeTabularNums) "\"tnum\" 1" else "\"tnum\" 0")
                    append(", ")
                    append(if (s.openTypeSmallCaps) "\"smcp\" 1" else "\"smcp\" 0")
                    append(", ")
                    append(if (s.openTypeLigatures) "\"calt\" 1, \"liga\" 1" else "\"calt\" 0, \"liga\" 0")
                }
                Text(
                    text = state.specimenSampleText,
                    style = TextStyle(
                        fontSize = 18.sp,
                        fontWeight = FontWeight(s.variableFontWght.coerceIn(100, 900)),
                        fontStyle = if (s.variableFontSlnt < -2) FontStyle.Italic else FontStyle.Normal,
                        fontFeatureSettings = ff
                    ),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                OutlinedTextField(
                    value = state.specimenSampleText,
                    onValueChange = { viewModel.setSpecimenText(it) },
                    label = { Text("Ubah teks uji (Latin, Arab BiDi, CJK, Emoji)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("typography_specimen_input")
                )
            }
        }

        // Variable Font Axis Sliders & OpenType
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Sumbu Variable Font & Fitur OpenType", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("Ketebalan (wght): ${s.variableFontWght}", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = s.variableFontWght.toFloat(),
                    onValueChange = { v -> viewModel.updateSettings { it.copy(variableFontWght = v.toInt()) } },
                    valueRange = 100f..900f
                )
                Text("Lebar Karakter (wdth): ${s.variableFontWdth}%", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = s.variableFontWdth.toFloat(),
                    onValueChange = { v -> viewModel.updateSettings { it.copy(variableFontWdth = v.toInt()) } },
                    valueRange = 75f..125f
                )
                Text("Kemiringan (slnt): ${s.variableFontSlnt}°", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = s.variableFontSlnt.toFloat(),
                    onValueChange = { v -> viewModel.updateSettings { it.copy(variableFontSlnt = v.toInt()) } },
                    valueRange = -15f..15f
                )
                RenderToggle("Penentuan Posisi Subpixel & HarfBuzz Shaping", s.subpixelPositioning && s.harfBuzzShaping) { v ->
                    viewModel.updateSettings { it.copy(subpixelPositioning = v, harfBuzzShaping = v) }
                }
                RenderToggle("Tabel Kerning Asli & Optical Sizing (opsz)", s.fontKerning && s.opticalSizing) { v ->
                    viewModel.updateSettings { it.copy(fontKerning = v, opticalSizing = v) }
                }
                RenderToggle("Angka Tabular Sejajar (tnum)", s.openTypeTabularNums) { v ->
                    viewModel.updateSettings { it.copy(openTypeTabularNums = v) }
                }
                RenderToggle("Huruf Kapital Kecil (smcp)", s.openTypeSmallCaps) { v ->
                    viewModel.updateSettings { it.copy(openTypeSmallCaps = v) }
                }
                RenderToggle("Ligatur Kontekstual (calt / liga)", s.openTypeLigatures) { v ->
                    viewModel.updateSettings { it.copy(openTypeLigatures = v) }
                }
            }
        }

        // Anti-Aliasing, Writing Mode & Shaping Policies
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Penghalusan Subpiksel, Arah Teks & Pemenggalan", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    SubpixelAaMode.entries.forEach { mode ->
                        FilterChip(
                            selected = s.subpixelAaMode == mode,
                            onClick = { viewModel.updateSettings { it.copy(subpixelAaMode = mode) } },
                            label = { Text(mode.label) }
                        )
                    }
                }
                Text("Mode Penulisan (Writing Mode):", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    WritingModeOverride.entries.forEach { wm ->
                        FilterChip(
                            selected = s.writingModeOverride == wm,
                            onClick = { viewModel.updateSettings { it.copy(writingModeOverride = wm) } },
                            label = { Text(wm.label) }
                        )
                    }
                }
                RenderToggle("Gamma-Correct Text Blending", s.gammaCorrectBlending) { v ->
                    viewModel.updateSettings { it.copy(gammaCorrectBlending = v) }
                }
                RenderToggle("Pemenggalan Kata Otomatis (Hyphenation)", s.autoHyphenation) { v ->
                    viewModel.updateSettings { it.copy(autoHyphenation = v) }
                }
                RenderToggle("Justifikasi Multi-Bahasa Proporsional", s.proportionalJustify) { v ->
                    viewModel.updateSettings { it.copy(proportionalJustify = v) }
                }
                RenderToggle("Algoritma Teks Dua Arah (BiDi) Ketat", s.bidiStrictIsolation) { v ->
                    viewModel.updateSettings { it.copy(bidiStrictIsolation = v) }
                }
                RenderToggle("Hanging Punctuation & Drop Cap Paragraf", s.hangingPunctuation && s.dropCapInitialLetter) { v ->
                    viewModel.updateSettings { it.copy(hangingPunctuation = v, dropCapInitialLetter = v) }
                }
                RenderToggle("Dukungan Emoji Vektor COLRv1 & Dekompresi WOFF2", s.colrV1EmojiSupport && s.woff2BrotliPrewarm) { v ->
                    viewModel.updateSettings { it.copy(colrV1EmojiSupport = v, woff2BrotliPrewarm = v) }
                }
                RenderToggle("Skip-Ink Garis Bawah & Penyelarasan Baseline", s.textDecorationSkipInk && s.baselineAlignmentStrict) { v ->
                    viewModel.updateSettings { it.copy(textDecorationSkipInk = v, baselineAlignmentStrict = v) }
                }
                RenderToggle("Aturan Ketat Baris CJK, Orphan/Widow & Ruby", s.cjkLineBreakStrict && s.orphanWidowControl && s.rubyAnnotationAlign) { v ->
                    viewModel.updateSettings { it.copy(cjkLineBreakStrict = v, orphanWidowControl = v, rubyAnnotationAlign = v) }
                }
                RenderToggle("Adaptasi Kursor Input & Sorotan Teks Kontras", s.caretContrastAdaptation && s.selectionHighlightBlend) { v ->
                    viewModel.updateSettings { it.copy(caretContrastAdaptation = v, selectionHighlightBlend = v) }
                }
            }
        }

        // Fallback Font Chain Visualizer & Local Font Permission Manager
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Rantai Font Cadangan Sistem (Fallback Chain)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                state.diagnostics.fallbackChain.forEach { entry ->
                    Text(
                        "${entry.scriptLabel}: ${entry.primaryFont} → ${entry.fallbackFonts}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Text("Izin Akses Font Lokal per Situs:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = permHost,
                        onValueChange = { permHost = it },
                        label = { Text("Host situs") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = { viewModel.setLocalFontPermission(permHost, true) }) { Text("Izinkan") }
                    OutlinedButton(onClick = { viewModel.setLocalFontPermission(permHost, false) }) { Text("Blokir") }
                }
                s.localFontAccessRules.forEach { r ->
                    Text(
                        "${r.host}: ${if (r.allowed) "Diizinkan" else "Diblokir"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (r.allowed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
internal fun RenderToggle(label: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onToggle)
    }
}
