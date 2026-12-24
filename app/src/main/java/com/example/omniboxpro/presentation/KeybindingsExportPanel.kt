package com.example.omniboxpro.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.omniboxpro.domain.KeybindingEntry
import com.example.omniboxpro.domain.OmniboxProUiState
import com.example.ui.theme.MonoFontFamily

@Composable
fun KeybindingsExportPanel(
    state: OmniboxProUiState,
    onUpdateKeybinding: (String, String) -> Unit,
    onResetAll: () -> Unit,
    onExportEnginesJson: () -> Unit,
    onImportEnginesJson: () -> Unit,
    onExportKeybindingsJson: () -> Unit,
    onImportKeybindingsJson: () -> Unit,
    modifier: Modifier = Modifier
) {
    var editingEntry by remember { mutableStateOf<KeybindingEntry?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Conflict Checker Banner
        if (state.keybindingConflicts.isNotEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("keybinding_conflict_banner")
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Konflik Pintasan Terdeteksi",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        state.keybindingConflicts.forEach { msg ->
                            Text(
                                msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }
        }

        // Prefix & Cheatsheet card
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Keyboard, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Awalan Cepat Omnibox",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    PrefixHintLine("^", "Cari khusus riwayat kunjungan")
                    PrefixHintLine("*", "Cari khusus daftar bookmark")
                    PrefixHintLine("%", "Cari dan beralih antar tab / grup terbuka")
                    PrefixHintLine("$", "Cari file di daftar unduhan")
                    PrefixHintLine(">", "Jalankan perintah pengaturan & utilitas")
                    PrefixHintLine("!w / !gh", "Pintasan mesin pencari instan")
                    PrefixHintLine(":3000", "Buka http://localhost:3000 secara instan")
                    PrefixHintLine("site:", "Batasi pencarian pada domain tab aktif")
                }
            }
        }

        // Export / Import JSON section
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Ekspor & Impor Konfigurasi (JSON)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Simpan atau pulihkan alias mesin pencari, pintasan keyboard, dan pola gestur.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onExportEnginesJson,
                            modifier = Modifier.weight(1f).testTag("export_engines_json_button")
                        ) {
                            Icon(Icons.Filled.Upload, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Ekspor Mesin", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onImportEnginesJson,
                            modifier = Modifier.weight(1f).testTag("import_engines_json_button")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Impor Mesin", maxLines = 1)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onExportKeybindingsJson,
                            modifier = Modifier.weight(1f).testTag("export_keybindings_json_button")
                        ) {
                            Icon(Icons.Filled.Upload, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Ekspor Pintasan", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onImportKeybindingsJson,
                            modifier = Modifier.weight(1f).testTag("import_keybindings_json_button")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Impor Pintasan", maxLines = 1)
                        }
                    }
                }
            }
        }

        // Keybindings header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Editor Pintasan & Chord",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Mendukung rangkaian dua langkah seperti Ctrl+K Ctrl+S.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onResetAll,
                    modifier = Modifier.testTag("reset_keybindings_button")
                ) {
                    Icon(Icons.Filled.RestartAlt, contentDescription = "Kembalikan pintasan bawaan")
                }
            }
        }

        items(state.keybindings, key = { it.id }) { kb ->
            Surface(
                shape = MaterialTheme.shapes.small,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(kb.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(
                            kb.category,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            kb.shortcut,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                    IconButton(
                        onClick = { editingEntry = kb },
                        modifier = Modifier.testTag("edit_keybinding_${kb.id}")
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = "Ubah pintasan")
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }

    editingEntry?.let { entry ->
        var shortcutDraft by remember(entry.id) { mutableStateOf(entry.shortcut) }
        AlertDialog(
            onDismissRequest = { editingEntry = null },
            title = { Text("Ubah Pintasan: ${entry.label}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = shortcutDraft,
                        onValueChange = { shortcutDraft = it },
                        label = { Text("Kombinasi (mis. Ctrl+K Ctrl+S)") },
                        singleLine = true,
                        modifier = Modifier.testTag("keybinding_shortcut_input")
                    )
                    Text(
                        "Pisahkan dua langkah chord dengan spasi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateKeybinding(entry.id, shortcutDraft)
                        editingEntry = null
                    },
                    enabled = shortcutDraft.isNotBlank(),
                    modifier = Modifier.testTag("save_keybinding_button")
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingEntry = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun PrefixHintLine(prefix: String, desc: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surface
        ) {
            Text(
                prefix,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(desc, style = MaterialTheme.typography.bodySmall)
    }
}
