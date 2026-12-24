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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.omniboxpro.domain.KeywordTriggerMode
import com.example.omniboxpro.domain.OmniboxEngineProfile
import com.example.omniboxpro.domain.OmniboxProSettings
import com.example.omniboxpro.domain.OmniboxProUiState
import com.example.omniboxpro.domain.SearchEncoding
import com.example.omniboxpro.domain.SearchHttpMethod
import com.example.ui.theme.MonoFontFamily

@Composable
fun OmniboxSearchSettingsPanel(
    state: OmniboxProUiState,
    onUpdateSettings: ((OmniboxProSettings) -> OmniboxProSettings) -> Unit,
    onAddOrUpdateEngine: (OmniboxEngineProfile) -> Unit,
    onDeleteEngine: (String) -> Unit,
    onSetDefaultEngine: (String) -> Unit,
    onAcceptOpenSearch: () -> Unit,
    onDismissOpenSearch: () -> Unit,
    onAddPinnedDomain: (String, String, String) -> Unit,
    onRemovePinnedDomain: (String) -> Unit,
    onClearSearchHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = state.settings
    var showAddEngineDialog by remember { mutableStateOf(false) }
    var editingEngine by remember { mutableStateOf<OmniboxEngineProfile?>(null) }
    var showPinDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // OpenSearch auto-discovery prompt
        state.discoveredOpenSearch?.let { disc ->
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("opensearch_discovery_card")
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.Language,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Mesin Pencari Terdeteksi",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${disc.title} (${disc.host}) mendukung OpenSearch.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onAcceptOpenSearch,
                                modifier = Modifier.testTag("accept_opensearch_button")
                            ) {
                                Text("Tambahkan")
                            }
                            TextButton(
                                onClick = onDismissOpenSearch,
                                modifier = Modifier.testTag("dismiss_opensearch_button")
                            ) {
                                Text("Abaikan")
                            }
                        }
                    }
                }
            }
        }

        // Engine manager header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Mesin Pencari & Pintasan !bang",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Kelola kata kunci, metode GET/POST, dan pengodean karakter.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = {
                        editingEngine = null
                        showAddEngineDialog = true
                    },
                    modifier = Modifier.testTag("add_engine_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Tambah")
                }
            }
        }

        items(state.engines, key = { it.id }) { eng ->
            Surface(
                shape = MaterialTheme.shapes.medium,
                tonalElevation = if (eng.isDefault) 3.dp else 1.dp,
                color = if (eng.isDefault) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("engine_item_${eng.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 10.dp)
                    ) {
                        Text(
                            eng.iconBadge,
                            color = MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                eng.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                eng.bangKeyword,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonoFontFamily,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            "${eng.httpMethod.label} • ${eng.encoding.label} • ${if (eng.suggestionsEnabled) "Saran Aktif" else "Tanpa Saran"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { onSetDefaultEngine(eng.id) },
                        modifier = Modifier.testTag("set_default_engine_${eng.id}")
                    ) {
                        Icon(
                            if (eng.isDefault) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = "Jadikan default",
                            tint = if (eng.isDefault) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = {
                            editingEngine = eng
                            showAddEngineDialog = true
                        },
                        modifier = Modifier.testTag("edit_engine_${eng.id}")
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = "Edit mesin pencari")
                    }
                    if (state.engines.size > 1) {
                        IconButton(
                            onClick = { onDeleteEngine(eng.id) },
                            modifier = Modifier.testTag("delete_engine_${eng.id}")
                        ) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "Hapus mesin pencari",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        // Omnibox behavior section
        item {
            Spacer(Modifier.height(4.dp))
            Text(
                "Tampilan & Perilaku Bilah Alamat",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OmniboxSwitchRow("Bilah Pencarian Terpisah", "Pisahkan kotak pencarian dari bilah URL", s.separateSearchBar, "toggle_separate_search") { v ->
                        onUpdateSettings { it.copy(separateSearchBar = v) }
                    }
                    OmniboxSwitchRow("Sembunyikan Protokol", "Tampilkan domain ringkas tanpa https:// saat tidak fokus", s.stripProtocolDisplay, "toggle_strip_protocol") { v ->
                        onUpdateSettings { it.copy(stripProtocolDisplay = v) }
                    }
                    OmniboxSwitchRow("Pilih Semua Saat Diklik", "Otomatis menyorot seluruh URL saat fokus", s.clickToSelectAll, "toggle_select_all") { v ->
                        onUpdateSettings { it.copy(clickToSelectAll = v) }
                    }
                    OmniboxSwitchRow("Label Status Keamanan", "Tampilkan teks Aman, Tidak Aman, atau File Lokal", s.showSecurityLabel, "toggle_security_label") { v ->
                        onUpdateSettings { it.copy(showSecurityLabel = v) }
                    }
                    OmniboxSwitchRow("Sorotan Kata Pencarian", "Tampilkan kueri bersih di halaman hasil mesin pencari", s.showSearchTermHighlight, "toggle_term_highlight") { v ->
                        onUpdateSettings { it.copy(showSearchTermHighlight = v) }
                    }
                    OmniboxSwitchRow("Kunci Mode Hanya-Baca", "Cegah perubahan URL tanpa sengaja di mode kios", s.readOnlyLockMode, "toggle_read_only_omnibox") { v ->
                        onUpdateSettings { it.copy(readOnlyLockMode = v) }
                    }
                    OmniboxSwitchRow("Sembunyikan Otomatis Saat Gulir", "Beri ruang baca lebih luas saat menggulir ke bawah", s.autoHideOnScroll, "toggle_autohide_scroll") { v ->
                        onUpdateSettings { it.copy(autoHideOnScroll = v) }
                    }
                    OmniboxSwitchRow("HTTP Bawaan untuk Localhost", "Gunakan http:// otomatis untuk IP lokal dan port", s.localhostHttpDefault, "toggle_localhost_http") { v ->
                        onUpdateSettings { it.copy(localhostHttpDefault = v) }
                    }
                }
            }
        }

        // Suggestions & autocomplete rules
        item {
            Text(
                "Saran & Pelengkapan Otomatis",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Batas Maksimal Saran: ${s.maxSuggestionsLimit}",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Slider(
                        value = s.maxSuggestionsLimit.toFloat(),
                        onValueChange = { v -> onUpdateSettings { it.copy(maxSuggestionsLimit = v.toInt()) } },
                        valueRange = 3f..15f,
                        steps = 11,
                        modifier = Modifier.testTag("max_suggestions_slider")
                    )

                    Text("Pemicu Kata Kunci Mesin Pencari", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KeywordTriggerMode.entries.forEach { mode ->
                            FilterChip(
                                selected = s.keywordTriggerMode == mode,
                                onClick = { onUpdateSettings { it.copy(keywordTriggerMode = mode) } },
                                label = { Text(mode.label) },
                                modifier = Modifier.testTag("kw_trigger_${mode.name}")
                            )
                        }
                    }

                    OmniboxSwitchRow("Peringkat Frecency", "Urutkan saran dari gabungan frekuensi dan waktu akses", s.frecencyScoringEnabled, "toggle_frecency") { v ->
                        onUpdateSettings { it.copy(frecencyScoringEnabled = v) }
                    }
                    OmniboxSwitchRow("Prioritas Bookmark", "Tampilkan bookmark lebih atas dibanding riwayat biasa", s.bookmarkPriorityBoost, "toggle_bm_boost") { v ->
                        onUpdateSettings { it.copy(bookmarkPriorityBoost = v) }
                    }
                    OmniboxSwitchRow("Hanya Nama Domain", "Sederhanakan pelengkapan riwayat menjadi root domain", s.domainOnlyAutocomplete, "toggle_domain_only") { v ->
                        onUpdateSettings { it.copy(domainOnlyAutocomplete = v) }
                    }
                    OmniboxSwitchRow("Matikan Pelengkapan Sebaris", "Hanya tampilkan daftar saran tanpa mengubah teks ketikan", s.disableInlineAutocomplete, "toggle_disable_inline") { v ->
                        onUpdateSettings { it.copy(disableInlineAutocomplete = v) }
                    }
                    OmniboxSwitchRow("Tampilkan Deskripsi Saran", "Sertakan URL atau ringkasan di bawah judul saran", s.showSuggestionDescription, "toggle_sug_desc") { v ->
                        onUpdateSettings { it.copy(showSuggestionDescription = v) }
                    }
                    OmniboxSwitchRow("Matikan Kueri Jaringan Otomatis", "Jaga privasi dengan hanya menampilkan saran lokal", s.disableNetworkQueries, "toggle_disable_net_queries") { v ->
                        onUpdateSettings { it.copy(disableNetworkQueries = v) }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = s.customDomainSuffix,
                            onValueChange = { v -> onUpdateSettings { it.copy(customDomainSuffix = v) } },
                            label = { Text("Akhiran Kustom") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("custom_suffix_input")
                        )
                        OutlinedTextField(
                            value = s.shiftEnterSuffix,
                            onValueChange = { v -> onUpdateSettings { it.copy(shiftEnterSuffix = v) } },
                            label = { Text("Akhiran Shift+Enter") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("shift_suffix_input")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Riwayat pencarian tersimpan: ${state.searchHistory.size}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = onClearSearchHistory,
                            enabled = state.searchHistory.isNotEmpty(),
                            modifier = Modifier.testTag("clear_search_history_button")
                        ) {
                            Text("Bersihkan Riwayat")
                        }
                    }
                }
            }
        }

        // Pinned single-letter domains
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Domain Tersemat Satu Huruf",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Ketik satu huruf seperti 'g' untuk membuka domain pilihan langsung.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = { showPinDialog = true },
                    modifier = Modifier.testTag("add_pinned_domain_button")
                ) {
                    Icon(Icons.Filled.PushPin, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Sematkan")
                }
            }
        }

        items(state.pinnedDomains, key = { it.id }) { pin ->
            Surface(
                shape = MaterialTheme.shapes.small,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Text(
                            pin.triggerPrefix.uppercase(),
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(pin.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(pin.url, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onRemovePinnedDomain(pin.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Hapus sematan")
                    }
                }
            }
        }

        // Status icons visibility toggles
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text("Ikon Status Bilah Alamat", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    OmniboxSwitchRow("Ikon Instalasi PWA", "Tampilkan pintasan pasang aplikasi web", s.showPwaInstallIcon, "toggle_pwa_icon") { v ->
                        onUpdateSettings { it.copy(showPwaInstallIcon = v) }
                    }
                    OmniboxSwitchRow("Ikon Terjemahan Cepat", "Akses penerjemahan halaman dari bilah alamat", s.showTranslateIcon, "toggle_translate_icon") { v ->
                        onUpdateSettings { it.copy(showTranslateIcon = v) }
                    }
                    OmniboxSwitchRow("Ikon Kunci Kata Sandi", "Indikator akses cepat kredensial tersimpan", s.showPasswordKeyIcon, "toggle_password_icon") { v ->
                        onUpdateSettings { it.copy(showPasswordKeyIcon = v) }
                    }
                    OmniboxSwitchRow("Ikon Pop-up Diblokir", "Tampilkan peringatan saat pop-up dicegah", s.showPopupBlockedIcon, "toggle_popup_icon") { v ->
                        onUpdateSettings { it.copy(showPopupBlockedIcon = v) }
                    }
                    OmniboxSwitchRow("Pil Kamera & Mikrofon", "Tampilkan indikator aktif saat sensor dipakai", s.showCameraMicActivePill, "toggle_cammic_icon") { v ->
                        onUpdateSettings { it.copy(showCameraMicActivePill = v) }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showAddEngineDialog) {
        SearchEngineEditorDialog(
            initial = editingEngine,
            onDismiss = { showAddEngineDialog = false },
            onSave = {
                onAddOrUpdateEngine(it)
                showAddEngineDialog = false
            }
        )
    }

    if (showPinDialog) {
        var prefix by remember { mutableStateOf("") }
        var title by remember { mutableStateOf("") }
        var url by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("Sematkan Domain Pintasan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = prefix,
                        onValueChange = { prefix = it.take(2) },
                        label = { Text("Huruf pemicu (mis. g)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Nama tampilan") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        label = { Text("Alamat URL") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddPinnedDomain(prefix, title, url)
                        showPinDialog = false
                    },
                    enabled = prefix.isNotBlank() && url.isNotBlank()
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun OmniboxSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun SearchEngineEditorDialog(
    initial: OmniboxEngineProfile?,
    onDismiss: () -> Unit,
    onSave: (OmniboxEngineProfile) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var bang by remember { mutableStateOf(initial?.bangKeyword ?: "!") }
    var urlTemplate by remember { mutableStateOf(initial?.urlTemplate ?: "https://contoh.id/search?q=%s") }
    var badge by remember { mutableStateOf(initial?.iconBadge ?: "K") }
    var method by remember { mutableStateOf(initial?.httpMethod ?: SearchHttpMethod.GET) }
    var postBody by remember { mutableStateOf(initial?.postBodyTemplate ?: "q=%s") }
    var encoding by remember { mutableStateOf(initial?.encoding ?: SearchEncoding.UTF_8) }
    var suggestions by remember { mutableStateOf(initial?.suggestionsEnabled ?: true) }
    var isDefault by remember { mutableStateOf(initial?.isDefault ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Tambah Mesin Pencari" else "Edit Mesin Pencari") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama mesin pencari") },
                    singleLine = true,
                    modifier = Modifier.testTag("engine_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = bang,
                        onValueChange = { bang = it },
                        label = { Text("Kata kunci (!bang)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("engine_bang_input")
                    )
                    OutlinedTextField(
                        value = badge,
                        onValueChange = { badge = it.take(2) },
                        label = { Text("Ikon") },
                        singleLine = true,
                        modifier = Modifier.weight(0.6f)
                    )
                }
                OutlinedTextField(
                    value = urlTemplate,
                    onValueChange = { urlTemplate = it },
                    label = { Text("Template URL (gunakan %s)") },
                    singleLine = true,
                    modifier = Modifier.testTag("engine_url_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SearchHttpMethod.entries.forEach { m ->
                        FilterChip(
                            selected = method == m,
                            onClick = { method = m },
                            label = { Text(m.label) }
                        )
                    }
                }
                if (method == SearchHttpMethod.POST) {
                    OutlinedTextField(
                        value = postBody,
                        onValueChange = { postBody = it },
                        label = { Text("Isi Body POST (q=%s)") },
                        singleLine = true
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SearchEncoding.entries.forEach { enc ->
                        FilterChip(
                            selected = encoding == enc,
                            onClick = { encoding = enc },
                            label = { Text(enc.label, maxLines = 1) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Aktifkan saran", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = suggestions, onCheckedChange = { suggestions = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Jadikan default", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = isDefault, onCheckedChange = { isDefault = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        OmniboxEngineProfile(
                            id = initial?.id.orEmpty(),
                            name = name,
                            bangKeyword = bang,
                            urlTemplate = urlTemplate,
                            iconBadge = badge,
                            httpMethod = method,
                            postBodyTemplate = postBody,
                            encoding = encoding,
                            suggestionsEnabled = suggestions,
                            isDefault = isDefault
                        )
                    )
                },
                enabled = name.isNotBlank() && urlTemplate.isNotBlank(),
                modifier = Modifier.testTag("save_engine_button")
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
