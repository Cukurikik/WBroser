package com.example.docstudio.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.docstudio.domain.DocStudioEngine
import com.example.docstudio.domain.DocStudioUiState
import com.example.docstudio.domain.TextCaseTarget

@Composable
fun TextDevUtilitiesPanel(
    docState: DocStudioUiState,
    viewModel: DocStudioViewModel,
    onRunWebCopyAction: (mode: String) -> Unit,
    onRunWebTextareaReplace: (find: String, replace: String) -> Unit,
    onCopyToClipboard: (text: String, banner: String) -> Unit
) {
    val u = docState.textUtils
    val counters = remember(u.scratchpad) { DocStudioEngine.computeCounters(u.scratchpad) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 590.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Section 1: Web Page Selection & Textarea Utilities
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Utilitas Salin Halaman & Kotak Teks Web", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    OutlinedButton(onClick = { onRunWebCopyAction("PLAIN") }) { Text("Salin Teks Polos") }
                    OutlinedButton(onClick = { onRunWebCopyAction("QUOTE") }) { Text("Salin sebagai Kutipan") }
                    OutlinedButton(onClick = { onRunWebCopyAction("MARKDOWN") }) { Text("Salin sebagai Markdown") }
                    OutlinedButton(onClick = { onRunWebCopyAction("ASCII_TABLE") }) { Text("Tabel ke ASCII") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = u.findQuery,
                        onValueChange = { v -> viewModel.updateTextUtils { it.copy(findQuery = v) } },
                        label = { Text("Cari") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = u.replaceQuery,
                        onValueChange = { v -> viewModel.updateTextUtils { it.copy(replaceQuery = v) } },
                        label = { Text("Ganti") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { viewModel.findReplaceScratchpad() },
                        modifier = Modifier.weight(1f)
                    ) { Text("Ganti di Scratchpad") }
                    Button(
                        onClick = { onRunWebTextareaReplace(u.findQuery, u.replaceQuery) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Ganti di Textarea Web") }
                }
            }
        }

        // Section 2: Scratchpad + Multi-Cursor + Counters + Case/Sort/Quotes
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Editor Scratchpad & Transformasi Teks", fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = u.scratchpad,
                    onValueChange = { v -> viewModel.updateTextUtils { it.copy(scratchpad = v) } },
                    label = { Text("Editor Teks & Multi-Baris") },
                    minLines = 4,
                    maxLines = 7,
                    modifier = Modifier.fillMaxWidth().testTag("text_util_scratchpad")
                )
                Text(
                    "${counters.words} kata • ${counters.charsWithSpaces} karakter (${counters.charsWithoutSpaces} tanpa spasi) • ${counters.lines} baris • ~${counters.estimatedMinutes} menit baca",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    TextCaseTarget.entries.forEach { target ->
                        FilterChip(
                            selected = false,
                            onClick = { viewModel.transformScratchpadCase(target) },
                            label = { Text(target.label) }
                        )
                    }
                    FilterChip(selected = false, onClick = { viewModel.sortScratchpadLines(true, false) }, label = { Text("Urut A–Z") })
                    FilterChip(selected = false, onClick = { viewModel.sortScratchpadLines(false, false) }, label = { Text("Urut Z–A") })
                    FilterChip(selected = false, onClick = { viewModel.sortScratchpadLines(true, true) }, label = { Text("Hapus Duplikat") })
                    FilterChip(selected = false, onClick = { viewModel.normalizeScratchpadQuotes(true) }, label = { Text("Kutip Lurus") })
                    FilterChip(selected = false, onClick = { viewModel.normalizeScratchpadQuotes(false) }, label = { Text("Kutip Lengkung") })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = u.multiCursorPrefix,
                        onValueChange = { v -> viewModel.updateTextUtils { it.copy(multiCursorPrefix = v) } },
                        label = { Text("Awalan Baris") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = u.multiCursorSuffix,
                        onValueChange = { v -> viewModel.updateTextUtils { it.copy(multiCursorSuffix = v) } },
                        label = { Text("Akhiran Baris") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = { viewModel.applyMultiCursorScratchpad() }) { Text("Multi-Baris") }
                }
            }
        }

        // Section 3: URL & HTML Entity Encoder/Decoder
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Konverter URL & Entitas HTML", fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = u.urlToolInput,
                    onValueChange = { v -> viewModel.updateTextUtils { it.copy(urlToolInput = v) } },
                    label = { Text("Teks / URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { viewModel.updateTextUtils { it.copy(urlToolOutput = DocStudioEngine.encodeUrl(it.urlToolInput)) } }) { Text("Encode URL") }
                    OutlinedButton(onClick = { viewModel.updateTextUtils { it.copy(urlToolOutput = DocStudioEngine.decodeUrl(it.urlToolInput)) } }) { Text("Decode URL") }
                }
                Text(u.urlToolOutput, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                HorizontalDivider()
                OutlinedTextField(
                    value = u.htmlEntityInput,
                    onValueChange = { v -> viewModel.updateTextUtils { it.copy(htmlEntityInput = v) } },
                    label = { Text("Teks HTML") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { viewModel.updateTextUtils { it.copy(htmlEntityOutput = DocStudioEngine.encodeHtmlEntities(it.htmlEntityInput)) } }) { Text("Encode HTML") }
                    OutlinedButton(onClick = { viewModel.updateTextUtils { it.copy(htmlEntityOutput = DocStudioEngine.decodeHtmlEntities(it.htmlEntityInput)) } }) { Text("Decode HTML") }
                }
                Text(u.htmlEntityOutput, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
            }
        }

        // Section 4: JWT Local Decoder & Regex Tester
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Dekoder JWT Lokal & Penguji Regex", fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = u.jwtTokenInput,
                    onValueChange = { v ->
                        val dec = DocStudioEngine.decodeJwtLocally(v)
                        viewModel.updateTextUtils { it.copy(jwtTokenInput = v, jwtDecodedHeader = dec.first, jwtDecodedPayload = dec.second) }
                    },
                    label = { Text("Token JWT") },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Header: ${u.jwtDecodedHeader}", fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                Text("Payload: ${u.jwtDecodedPayload}", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                HorizontalDivider()
                OutlinedTextField(
                    value = u.regexPattern,
                    onValueChange = { v ->
                        viewModel.updateTextUtils { it.copy(regexPattern = v, regexMatches = DocStudioEngine.testRegex(v, it.regexSample)) }
                    },
                    label = { Text("Pola Regex") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = u.regexSample,
                    onValueChange = { v ->
                        viewModel.updateTextUtils { it.copy(regexSample = v, regexMatches = DocStudioEngine.testRegex(it.regexPattern, v)) }
                    },
                    label = { Text("Teks Sampel Regex") },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Kecocokan (${u.regexMatches.size}): ${u.regexMatches.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        }

        // Section 5: Diff Checker, UUID, Unix Timestamp, Cron Parser, Color Converter, Lorem Ipsum
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Pembanding Diff, UUID, Timestamp, Cron, Warna & Lorem", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = u.diffLeft,
                        onValueChange = { v -> viewModel.updateTextUtils { it.copy(diffLeft = v, diffResults = DocStudioEngine.computeLineDiff(v, it.diffRight)) } },
                        label = { Text("Teks Lama") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = u.diffRight,
                        onValueChange = { v -> viewModel.updateTextUtils { it.copy(diffRight = v, diffResults = DocStudioEngine.computeLineDiff(it.diffLeft, v)) } },
                        label = { Text("Teks Baru") },
                        modifier = Modifier.weight(1f)
                    )
                }
                u.diffResults.forEach { d ->
                    val bg = when (d.kind) {
                        '+' -> Color(0x3343A047)
                        '-' -> Color(0x33E53935)
                        else -> Color.Transparent
                    }
                    Text("${d.kind} ${d.line}", fontFamily = FontFamily.Monospace, fontSize = 11.sp, modifier = Modifier.fillMaxWidth().background(bg).padding(horizontal = 4.dp))
                }
                HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(u.generatedUuid, fontFamily = FontFamily.Monospace, fontSize = 11.sp, modifier = Modifier.weight(1f))
                    OutlinedButton(onClick = { viewModel.updateTextUtils { it.copy(generatedUuid = DocStudioEngine.generateUuidV4()) } }) { Text("UUID Baru") }
                    Spacer(Modifier.width(4.dp))
                    OutlinedButton(onClick = { onCopyToClipboard(u.generatedUuid, "UUID disalin") }) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Salin UUID", modifier = Modifier.size(16.dp))
                    }
                }
                OutlinedTextField(
                    value = u.unixTimestampInput,
                    onValueChange = { v -> viewModel.updateTextUtils { it.copy(unixTimestampInput = v, unixDateOutput = DocStudioEngine.convertUnixTimestamp(v)) } },
                    label = { Text("Unix Epoch / Tanggal (yyyy-MM-dd HH:mm:ss)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(u.unixDateOutput, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                OutlinedTextField(
                    value = u.cronInput,
                    onValueChange = { v -> viewModel.updateTextUtils { it.copy(cronInput = v, cronDescription = DocStudioEngine.describeCronExpression(v)) } },
                    label = { Text("Ekspresi Cron") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(u.cronDescription, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = u.colorInput,
                        onValueChange = { v -> viewModel.updateTextUtils { it.copy(colorInput = v, colorResult = DocStudioEngine.convertColorFormats(v)) } },
                        label = { Text("Warna HEX") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    u.colorResult?.let { cr ->
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(Color(cr.argb), RoundedCornerShape(8.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                        )
                    }
                }
                u.colorResult?.let { cr ->
                    Text("${cr.hex} • ${cr.rgb}\n${cr.hsl} • ${cr.cmyk}", fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        viewModel.updateTextUtils { it.copy(loremOutput = DocStudioEngine.generateLoremIpsum(it.loremParagraphCount)) }
                    }) { Text("Buat Lorem Ipsum") }
                    OutlinedButton(onClick = { onCopyToClipboard(u.loremOutput, "Teks Lorem Ipsum disalin") }) { Text("Salin") }
                }
                Text(u.loremOutput, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
