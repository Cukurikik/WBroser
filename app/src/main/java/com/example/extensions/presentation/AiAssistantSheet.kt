package com.example.extensions.presentation

import android.graphics.Bitmap
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.HistoryEntry
import com.example.data.TabItem
import com.example.extensions.domain.AiModelTier
import com.example.extensions.domain.AiProviderType
import com.example.extensions.domain.AiSettings
import com.example.extensions.domain.ExtensionsEngine
import com.example.ui.theme.WbDanger
import com.example.ui.theme.WbSuccess

@Composable
fun AiAssistantTab(
    state: ExtensionsUiState,
    activeTab: TabItem?,
    allTabs: List<TabItem>,
    history: List<HistoryEntry>,
    onUpdateAiSettings: ((AiSettings) -> AiSettings) -> Unit,
    onRunPromptWithPageContext: (displayLabel: String, instructionPrefix: String) -> Unit,
    onAskMultiTabOrCustom: (String) -> Unit,
    onOrganizeTabs: () -> Unit,
    onShortenTabTitles: () -> Unit,
    onGenerateFlashcards: () -> Unit,
    onHighlightKeyTakeaways: () -> Unit,
    onSearchNaturalHistory: (String) -> Unit,
    onVisualLensActiveScreen: (String) -> Unit,
    onPickImageForAi: (String) -> Unit,
    onExtractTableCsv: () -> Unit,
    onApplyGeneratedRegexToFind: (String) -> Unit,
    onSpeakPodcast: (String) -> Unit,
    onVoiceInput: () -> Unit,
    onAddPromptTemplate: (String, String, String) -> Unit,
    onClearChat: () -> Unit,
    onAutoScrollPage: (Int) -> Unit
) {
    val s = state.aiSettings
    var input by remember { mutableStateOf("") }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showPromptBuilder by remember { mutableStateOf(false) }
    var showWritingTools by remember { mutableStateOf(false) }
    var writingInput by remember { mutableStateOf("") }
    var grammarIssues by remember { mutableStateOf<List<String>>(emptyList()) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        // Zero-AI Mode Banner (555)
        if (s.zeroAiMode) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Mode Zero-AI Aktif (Browser Murni)", style = MaterialTheme.typography.titleSmall)
                    Text("Seluruh fitur AI disembunyikan. Matikan sakelar di bawah jika ingin mengaktifkan WBroser AI Studio kembali.", style = MaterialTheme.typography.bodySmall)
                    Button(onClick = { onUpdateAiSettings { it.copy(zeroAiMode = false) } }) { Text("Aktifkan AI Studio") }
                }
            }
            return
        }

        // Model Switcher & Privacy Status Header (552, 553, 554)
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text("WBroser AI Studio", style = MaterialTheme.typography.titleSmall)
                Text(
                    "${s.modelTier.label} • ${if (s.piiRedactorEnabled) "PII Redactor ON" else "PII OFF"} • ${if (s.encryptChatHistory) "Chat Terenkripsi" else "Plain"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            OutlinedButton(onClick = { showSettingsDialog = true }) { Text("Model & BYOK") }
        }

        // Model Quick Chips (553)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            AiModelTier.entries.forEach { tier ->
                val sel = s.modelTier == tier
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.minimumInteractiveComponentSize().clickable {
                        onUpdateAiSettings { it.copy(modelTier = tier) }
                    }
                ) {
                    Text(tier.label.substringBefore(" ("), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp))
                }
            }
        }

        // One-Click Page & Tab AI Actions (518, 520, 521, 529, 533, 545, 546, 547, 589, 593, 596, 598)
        Text("Aksi Cepat Halaman & Tab", style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            AiActionChip("Ringkas Halaman") {
                onRunPromptWithPageContext("Ringkas halaman aktif", "Ringkas halaman ini menjadi poin-poin inti dan kesimpulan praktis:")
            }
            AiActionChip("Sorot Poin Penting") { onHighlightKeyTakeaways() }
            AiActionChip("YouTube Timestamp") {
                onRunPromptWithPageContext("Ringkas Video YouTube", "Buat ringkasan terstruktur dengan estimasi penanda waktu (timestamp) dan topik utama dari halaman video ini:")
            }
            AiActionChip("Kelompokkan Tab") { onOrganizeTabs() }
            AiActionChip("Pendekkan Judul Tab") { onShortenTabTitles() }
            AiActionChip("Bandingkan Tab") {
                onAskMultiTabOrCustom("Bandingkan spesifikasi, kelebihan, kekurangan, dan harga antar tab yang terbuka saat ini.")
            }
            AiActionChip("Laporan Riset") {
                onAskMultiTabOrCustom("Susun draf laporan riset lengkap beserta tautan sitasi dari semua tab yang terbuka.")
            }
            AiActionChip("Flashcard & Kuis") { onGenerateFlashcards() }
            AiActionChip("Podcast 2 Host") {
                onRunPromptWithPageContext("Konversi ke Podcast 2 Host", "Ubah isi artikel ini menjadi skrip dialog podcast santai antara Host A (Raka) dan Host B (Sari) dalam Bahasa Indonesia.")
            }
            AiActionChip("Sederhanakan Bacaan") {
                onRunPromptWithPageContext("Sederhanakan Artikel", "Jelaskan isi halaman teknis/ilmiah ini dengan bahasa sederhana untuk pemula:")
            }
            AiActionChip("Terjemah Kontekstual") {
                onRunPromptWithPageContext("Terjemahkan ke Indonesia", "Terjemahkan konten utama halaman ini ke Bahasa Indonesia yang alami dan sesuai konteks:")
            }
            AiActionChip("Cek Fakta") {
                onRunPromptWithPageContext("Indikator Cek Fakta", "Evaluasi klaim utama di halaman ini, soroti klaim yang perlu verifikasi silang, dan beri catatan netral:")
            }
            AiActionChip("Analisis Review Belanja") {
                onRunPromptWithPageContext("Analisis Produk & Review", "Rangkum kelebihan, kekurangan, nilai uang, serta saran kode kupon/alternatif produk dari halaman ini:")
            }
            AiActionChip("Jelaskan Kode") {
                onRunPromptWithPageContext("Jelaskan Potongan Kode", "Jelaskan blok kode pemrograman di halaman ini baris demi baris:")
            }
            AiActionChip("Deteksi Phishing URL") {
                onRunPromptWithPageContext("Audit Keamanan URL", "Analisis struktur URL (${activeTab?.url}) dan konten halaman untuk mendeteksi indikasi phishing atau penipuan:")
            }
            AiActionChip("Ekstrak Tabel CSV") { onExtractTableCsv() }
            AiActionChip("Asisten Error 404/500") {
                onRunPromptWithPageContext("Bantu Halaman Error", "Halaman ${activeTab?.url} bermasalah/error. Jelaskan kemungkinan penyebab dan cara mencari arsip/cache-nya:")
            }
        }

        // Multimodal Visual, Writing & Scroll Tools (522, 528, 537, 538, 541, 591, 592, 595, 599)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            OutlinedButton(onClick = { onVisualLensActiveScreen("Lakukan OCR: salin seluruh teks yang terbaca dari tangkapan layar tab ini.") }) { Text("OCR Layar") }
            OutlinedButton(onClick = { onPickImageForAi("Jelaskan isi gambar ini sebagai Alt-Text aksesibilitas dan identifikasi objek/produknya (Visual Search).") }) { Text("Lens / Alt-Text") }
            OutlinedButton(onClick = { showWritingTools = true }) { Text("Asisten Tulis & Grammar") }
            OutlinedButton(onClick = { onAutoScrollPage(s.autoScrollWpm) }) { Text("Auto-Scroll ${s.autoScrollWpm} WPM") }
            OutlinedButton(onClick = onVoiceInput) { Text("Suara") }
        }

        // Duplicate Content Detector Notice (590)
        val duplicateUrls = remember(allTabs) {
            allTabs.filter { it.url.startsWith("http") }.groupBy { it.title.lowercase().take(28) }.filterValues { it.size > 1 }
        }
        if (duplicateUrls.isNotEmpty()) {
            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Detektor Konten Ganda AI: ${duplicateUrls.size} topik tab terlihat memuat artikel serupa.",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(8.dp)
                )
            }
        }

        // Flashcards Output (546)
        if (state.flashcards.isNotEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Kartu Belajar & Kuis (${state.flashcards.size})", style = MaterialTheme.typography.labelLarge)
                    state.flashcards.forEachIndexed { i, fc ->
                        Text("${i + 1}. T: ${fc.question}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        Text("   J: ${fc.answer}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        // Prompt Library '/' Chips (527)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            state.promptLibrary.forEach { tpl ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.minimumInteractiveComponentSize().clickable {
                        onRunPromptWithPageContext(tpl.title, tpl.promptBody)
                    }
                ) {
                    Text(tpl.slashTrigger, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp))
                }
            }
            OutlinedButton(onClick = { showPromptBuilder = true }) { Text("+ Prompt /") }
        }

        // Chat Feed + Live Streaming Output
        state.chatMessages.takeLast(8).forEach { msg ->
            val isUser = msg.role == "user"
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isUser) "Anda" else "WBroser AI", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        if (msg.redactedPiiCount > 0) {
                            Text(" • ${msg.redactedPiiCount} PII disensor", style = MaterialTheme.typography.labelSmall, color = WbSuccess)
                        }
                        Spacer(Modifier.weight(1f))
                        if (!isUser) {
                            TextButton(onClick = { onSpeakPodcast(msg.content) }) {
                                Text(if (state.isSpeakingPodcast) "Stop Suara" else "Putar TTS")
                            }
                        }
                    }
                    Text(msg.content, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        when (val rs = state.aiRunState) {
            AiRunState.Idle -> Unit
            AiRunState.Loading -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CircularProgressIndicator(strokeWidth = 2.dp)
                Text("WBroser AI sedang berpikir...", style = MaterialTheme.typography.labelSmall)
            }
            is AiRunState.Streaming -> Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), modifier = Modifier.fillMaxWidth()) {
                Text(rs.text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
            }
            is AiRunState.Error -> Text(rs.message, style = MaterialTheme.typography.labelSmall, color = WbDanger)
        }

        // Chat Input Bar (supports /, /history, /regex)
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            label = { Text("Tanya AI, /prompt, 'cari riwayat ...', atau 'regex ...'") },
            singleLine = false,
            maxLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    val q = input.trim()
                    if (q.isEmpty()) return@Button
                    when {
                        q.startsWith("/") -> {
                            val match = state.promptLibrary.firstOrNull { it.slashTrigger.equals(q.substringBefore(" "), ignoreCase = true) }
                            if (match != null) onRunPromptWithPageContext(match.title, match.promptBody)
                            else onAskMultiTabOrCustom(q.removePrefix("/"))
                        }
                        q.startsWith("cari riwayat ", ignoreCase = true) -> {
                            onSearchNaturalHistory(q.substring(13))
                        }
                        q.startsWith("regex ", ignoreCase = true) -> {
                            onRunPromptWithPageContext(
                                "Bangun Regex Find-in-Page",
                                "Berikan HANYA 1 pola JavaScript RegExp (tanpa slash pembungkus) untuk: ${q.substring(6)}"
                            )
                        }
                        else -> onAskMultiTabOrCustom(q)
                    }
                    input = ""
                },
                modifier = Modifier.weight(1f)
            ) { Text("Kirim ke AI") }
            OutlinedButton(onClick = {
                if (input.isNotBlank()) {
                    onApplyGeneratedRegexToFind(input.trim())
                }
            }) { Text("Cari Regex") }
            TextButton(onClick = onClearChat) { Text("Bersihkan") }
        }
    }

    if (showSettingsDialog) {
        var endpoint by remember(s) { mutableStateOf(s.customApiEndpoint) }
        var apiKey by remember(s) { mutableStateOf(s.customApiKey) }
        var modelName by remember(s) { mutableStateOf(s.customModelName) }
        var provider by remember(s) { mutableStateOf(s.providerType) }
        var pii by remember(s) { mutableStateOf(s.piiRedactorEnabled) }
        var enc by remember(s) { mutableStateOf(s.encryptChatHistory) }
        var cookieAuto by remember(s) { mutableStateOf(s.cookieConsentAutoNegotiate) }
        var distract by remember(s) { mutableStateOf(s.distractionBlockerEnabled) }
        var zeroAi by remember(s) { mutableStateOf(s.zeroAiMode) }

        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            title = { Text("Pengaturan AI, Privasi & BYOK") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Penyedia API", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        AiProviderType.entries.forEach { p ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (provider == p) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.minimumInteractiveComponentSize().clickable { provider = p }
                            ) { Text(p.label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) }
                        }
                    }
                    if (provider != AiProviderType.FIREBASE_AI) {
                        OutlinedTextField(value = endpoint, onValueChange = { endpoint = it }, label = { Text("URL Endpoint") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = modelName, onValueChange = { modelName = it }, label = { Text("Nama Model") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = apiKey, onValueChange = { apiKey = it }, label = { Text("API Key BYOK (opsional utk Ollama)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    AiSwitchRow("Sensor PII Otomatis", pii) { pii = it }
                    AiSwitchRow("Enkripsi Riwayat Chat AES-GCM", enc) { enc = it }
                    AiSwitchRow("Auto-Tolak Cookie Non-Esensial", cookieAuto) { cookieAuto = it }
                    AiSwitchRow("Pengingat Anti-Distraksi Kerja", distract) { distract = it }
                    AiSwitchRow("Mode Zero-AI (Matikan Semua AI - 555)", zeroAi) { zeroAi = it }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateAiSettings {
                        it.copy(
                            providerType = provider,
                            customApiEndpoint = endpoint.trim(),
                            customApiKey = apiKey.trim(),
                            customModelName = modelName.trim(),
                            piiRedactorEnabled = pii,
                            encryptChatHistory = enc,
                            cookieConsentAutoNegotiate = cookieAuto,
                            distractionBlockerEnabled = distract,
                            zeroAiMode = zeroAi,
                            modelTier = if (provider == AiProviderType.FIREBASE_AI) AiModelTier.HYDROGEN_BALANCED else if (provider == AiProviderType.LOCAL_OLLAMA) AiModelTier.LOCAL_OLLAMA else AiModelTier.CUSTOM_BYOK
                        )
                    }
                    showSettingsDialog = false
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showSettingsDialog = false }) { Text("Batal") } }
        )
    }

    if (showPromptBuilder) {
        var slash by remember { mutableStateOf("/custom") }
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPromptBuilder = false },
            title = { Text("Tambah ke Pustaka Prompt") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = slash, onValueChange = { slash = it }, label = { Text("Pintasan (mis. /email)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Judul") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Isi Prompt") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddPromptTemplate(slash, title.ifBlank { slash }, body)
                    showPromptBuilder = false
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showPromptBuilder = false }) { Text("Batal") } }
        )
    }

    if (showWritingTools) {
        AlertDialog(
            onDismissRequest = { showWritingTools = false },
            title = { Text("Asisten Menulis, Nada & Grammar Offline") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = writingInput,
                        onValueChange = {
                            writingInput = it
                            grammarIssues = ExtensionsEngine.checkGrammarOffline(it)
                        },
                        label = { Text("Ketik atau tempel draf pesan / email") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (grammarIssues.isNotEmpty()) {
                        grammarIssues.forEach { issue ->
                            Text("• $issue", style = MaterialTheme.typography.labelSmall, color = WbDanger)
                        }
                    } else if (writingInput.isNotBlank()) {
                        Text("Ejaan & tanda baca dasar terlihat rapi (Cek Offline OK).", style = MaterialTheme.typography.labelSmall, color = WbSuccess)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        OutlinedButton(onClick = {
                            onAskMultiTabOrCustom("Ubah draf berikut menjadi lebih formal dan profesional:\n$writingInput")
                            showWritingTools = false
                        }) { Text("Nada Formal") }
                        OutlinedButton(onClick = {
                            onAskMultiTabOrCustom("Buat draf balasan email ringkas dan sopan untuk:\n$writingInput")
                            showWritingTools = false
                        }) { Text("Balas Email") }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showWritingTools = false }) { Text("Tutup") } }
        )
    }
}

@Composable
private fun AiActionChip(label: String, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.minimumInteractiveComponentSize().clickable(onClick = onClick)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
    }
}

@Composable
private fun AiSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
