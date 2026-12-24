package com.example.vaultpro.presentation

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewStream
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.MonoFontFamily
import com.example.vaultpro.domain.PasswordGenMode
import com.example.vaultpro.domain.TotpAlgorithm
import com.example.vaultpro.domain.UrlMatchMode
import com.example.vaultpro.domain.VaultCategory
import com.example.vaultpro.domain.VaultCustomField
import com.example.vaultpro.domain.VaultEntry
import com.example.vaultpro.domain.VaultFilterMode
import com.example.vaultpro.domain.VaultProEngine
import com.example.vaultpro.domain.VaultProUiState
import com.example.vaultpro.domain.VaultRecoveryCode
import com.example.vaultpro.domain.VaultSortMode
import com.example.vaultpro.domain.WordlistLang

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VaultEntriesPanel(
    state: VaultProUiState,
    activeUrl: String,
    onSetSearch: (String) -> Unit,
    onSetFilter: (VaultFilterMode) -> Unit,
    onSetSort: (VaultSortMode) -> Unit,
    onSetFolder: (String) -> Unit,
    onToggleCompact: () -> Unit,
    onUpsertEntry: (VaultEntry) -> Unit,
    onMoveToTrash: (String) -> Unit,
    onRestoreFromTrash: (String) -> Unit,
    onDeletePermanently: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onToggleSelect: (String) -> Unit,
    onClearSelection: () -> Unit,
    onBulkMove: (String) -> Unit,
    onBulkDelete: () -> Unit,
    onBulkExportSelected: () -> Unit,
    onCopySensitive: (label: String, value: String, banner: String) -> Unit,
    onAutofillEntry: (VaultEntry) -> Unit,
    onOpenUrl: (String) -> Unit,
    onToggleRecoveryUsed: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var editingEntry by remember { mutableStateOf<VaultEntry?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var bulkFolderText by remember { mutableStateOf("") }
    var showBulkMoveDialog by remember { mutableStateOf(false) }
    var revealedCardIds by remember { mutableStateOf(emptySet<String>()) }

    val activeEntries = remember(state.entries) { state.entries.filterNot { it.isInTrash } }
    val reusedHashes = remember(activeEntries) {
        activeEntries.filter { it.password.isNotEmpty() }
            .groupingBy { VaultProEngine.sha256Hex(it.password) }
            .eachCount()
            .filterValues { it > 1 }
            .keys
    }
    val folders = remember(activeEntries) {
        listOf("Semua") + activeEntries.map { it.folder }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val expiryCutoffMs = state.settings.expiryReminderDays * 86_400_000L
    val nowMs = System.currentTimeMillis()

    val filtered = remember(state.entries, state.filterMode, state.sortMode, state.selectedFolder, state.searchQuery, reusedHashes) {
        val base = when (state.filterMode) {
            VaultFilterMode.TRASH -> state.entries.filter { it.isInTrash }
            VaultFilterMode.FAVORITES -> activeEntries.filter { it.pinned }
            VaultFilterMode.MISSING_2FA -> activeEntries.filter { it.category == VaultCategory.LOGIN && it.totpSecret.isBlank() && !it.usernameOnly }
            VaultFilterMode.REUSED -> activeEntries.filter { it.password.isNotEmpty() && VaultProEngine.sha256Hex(it.password) in reusedHashes }
            VaultFilterMode.WEAK -> activeEntries.filter { VaultProEngine.isWeakPassword(it.password) }
            VaultFilterMode.EXPIRING -> activeEntries.filter { it.password.isNotEmpty() && nowMs - it.updatedAtMs >= expiryCutoffMs }
            VaultFilterMode.ALL -> activeEntries
        }
        val byFolder = if (state.selectedFolder == "Semua") base else base.filter { it.folder == state.selectedFolder }
        val q = state.searchQuery.trim().lowercase()
        val byQuery = if (q.isEmpty()) byFolder else byFolder.filter {
            it.title.lowercase().contains(q) ||
                it.username.lowercase().contains(q) ||
                it.url.lowercase().contains(q) ||
                it.tags.lowercase().contains(q) ||
                it.notes.lowercase().contains(q)
        }
        val sorted = when (state.sortMode) {
            VaultSortMode.MODIFIED -> byQuery.sortedByDescending { it.updatedAtMs }
            VaultSortMode.CREATED -> byQuery.sortedByDescending { it.createdAtMs }
            VaultSortMode.LAST_USED -> byQuery.sortedByDescending { it.lastUsedAtMs }
            VaultSortMode.TITLE -> byQuery.sortedBy { it.title.lowercase() }
        }
        sorted.sortedByDescending { it.pinned }
    }

    val matchingActive = remember(state.entries, activeUrl, state.settings.disableAutofillOnHttp) {
        if (state.settings.disableAutofillOnHttp && activeUrl.startsWith("http://", true)) emptyList()
        else activeEntries.filter { VaultProEngine.matchesEntryUrl(it, activeUrl) }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("vault_entries_list"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (matchingActive.isNotEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "Cocok untuk halaman aktif (${matchingActive.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        matchingActive.forEach { m ->
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(m.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text(m.username.ifBlank { "(tanpa username)" }, style = MaterialTheme.typography.bodySmall)
                                }
                                Button(
                                    onClick = { onAutofillEntry(m) },
                                    modifier = Modifier.testTag("vault_quick_fill_${m.id}")
                                ) {
                                    Icon(Icons.Filled.AutoFixHigh, contentDescription = null)
                                    Text("  Isi")
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSetSearch,
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    label = { Text("Cari situs, email, tag, catatan") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("vault_search_input")
                )
                IconButton(onClick = onToggleCompact, modifier = Modifier.testTag("vault_compact_toggle")) {
                    Icon(
                        if (state.settings.compactView) Icons.Filled.ViewAgenda else Icons.Filled.ViewStream,
                        contentDescription = "Ubah kepadatan tampilan"
                    )
                }
                IconButton(
                    onClick = {
                        editingEntry = null
                        showEditor = true
                    },
                    modifier = Modifier.testTag("vault_add_entry_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Tambah entri baru")
                }
            }
        }

        if (state.selectedEntryIds.isNotEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${state.selectedEntryIds.size} dipilih", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Row {
                            IconButton(onClick = { showBulkMoveDialog = true }, modifier = Modifier.testTag("vault_bulk_move_btn")) {
                                Icon(Icons.Filled.DriveFileMove, contentDescription = "Pindah folder massal")
                            }
                            IconButton(onClick = onBulkExportSelected, modifier = Modifier.testTag("vault_bulk_export_btn")) {
                                Icon(Icons.Filled.FileDownload, contentDescription = "Ekspor pilihan")
                            }
                            IconButton(onClick = onBulkDelete, modifier = Modifier.testTag("vault_bulk_delete_btn")) {
                                Icon(Icons.Filled.Delete, contentDescription = "Hapus massal")
                            }
                            TextButton(onClick = onClearSelection) { Text("Batal") }
                        }
                    }
                }
            }
        }

        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                VaultFilterMode.entries.forEach { mode ->
                    FilterChip(
                        selected = state.filterMode == mode,
                        onClick = { onSetFilter(mode) },
                        label = { Text(mode.label) },
                        modifier = Modifier.testTag("vault_filter_${mode.name.lowercase()}")
                    )
                }
            }
        }

        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                folders.forEach { f ->
                    FilterChip(
                        selected = state.selectedFolder == f,
                        onClick = { onSetFolder(f) },
                        label = { Text(f) }
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Urut:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                VaultSortMode.entries.forEach { s ->
                    FilterChip(
                        selected = state.sortMode == s,
                        onClick = { onSetSort(s) },
                        label = { Text(s.label) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(8.dp))
                        Text("Belum ada entri yang cocok.", style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { editingEntry = null; showEditor = true }) {
                            Text("Tambah Entri Pertama")
                        }
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { entry ->
                val isSelected = entry.id in state.selectedEntryIds
                val isCardRevealed = entry.id in revealedCardIds
                val totp = if (entry.totpSecret.isNotBlank()) {
                    VaultProEngine.generateTotp(entry.totpSecret, entry.totpAlgorithm, entry.totpDigits, entry.totpPeriodSec, state.totpTickEpochSec)
                } else ""

                OutlinedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            editingEntry = entry
                            showEditor = true
                        }
                ) {
                    if (state.settings.compactView) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { onToggleSelect(entry.id) }) {
                                Icon(
                                    if (isSelected) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                                    contentDescription = "Pilih entri"
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text(entry.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(entry.username.ifBlank { entry.category.label }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                            if (entry.password.isNotBlank()) {
                                IconButton(onClick = { onCopySensitive("password", entry.password, "Kata sandi disalin") }) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Salin sandi")
                                }
                            }
                        }
                    } else {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onToggleSelect(entry.id) }) {
                                    Icon(
                                        if (isSelected) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                                        contentDescription = "Pilih entri"
                                    )
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(entry.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${entry.category.label} • ${entry.folder} • ${VaultProEngine.formatPasswordAge(entry.updatedAtMs)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onTogglePin(entry.id) }) {
                                    Icon(
                                        if (entry.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                        contentDescription = "Sematkan entri"
                                    )
                                }
                            }
                            if (entry.username.isNotBlank()) {
                                Text("Pengguna: ${entry.username}", style = MaterialTheme.typography.bodySmall)
                            }
                            if (entry.category == VaultCategory.CARD && entry.cardNumber.isNotBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        if (isCardRevealed) entry.cardNumber else VaultProEngine.maskCardNumber(entry.cardNumber),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = MonoFontFamily,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = {
                                        revealedCardIds = if (isCardRevealed) revealedCardIds - entry.id else revealedCardIds + entry.id
                                    }) {
                                        Icon(
                                            if (isCardRevealed) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                            contentDescription = "Tampilkan nomor kartu"
                                        )
                                    }
                                }
                            }
                            if (totp.isNotBlank()) {
                                val rem = entry.totpPeriodSec - (state.totpTickEpochSec % entry.totpPeriodSec).toInt()
                                Text(
                                    "2FA: $totp (${rem}d)",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = MonoFontFamily,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (entry.username.isNotBlank()) {
                                    TextButton(onClick = { onCopySensitive("username", entry.username, "Nama pengguna disalin") }) {
                                        Text("Salin User")
                                    }
                                }
                                if (entry.password.isNotBlank()) {
                                    TextButton(onClick = { onCopySensitive("password", entry.password, "Kata sandi disalin") }) {
                                        Text("Salin Sandi")
                                    }
                                }
                                if (totp.isNotBlank()) {
                                    TextButton(onClick = { onCopySensitive("totp", totp, "Kode 2FA disalin") }) {
                                        Text("Salin 2FA")
                                    }
                                }
                                Spacer(Modifier.weight(1f))
                                if (entry.isInTrash) {
                                    IconButton(onClick = { onRestoreFromTrash(entry.id) }) {
                                        Icon(Icons.Filled.Restore, contentDescription = "Pulihkan entri")
                                    }
                                    IconButton(onClick = { onDeletePermanently(entry.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Hapus permanen")
                                    }
                                } else {
                                    IconButton(onClick = { editingEntry = entry; showEditor = true }) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Sunting entri")
                                    }
                                    IconButton(onClick = { onMoveToTrash(entry.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Pindah ke sampah")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    if (showBulkMoveDialog) {
        AlertDialog(
            onDismissRequest = { showBulkMoveDialog = false },
            title = { Text("Pindahkan Entri ke Folder") },
            text = {
                OutlinedTextField(
                    value = bulkFolderText,
                    onValueChange = { bulkFolderText = it },
                    label = { Text("Nama folder tujuan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onBulkMove(bulkFolderText)
                    bulkFolderText = ""
                    showBulkMoveDialog = false
                }) { Text("Pindahkan") }
            },
            dismissButton = { TextButton(onClick = { showBulkMoveDialog = false }) { Text("Batal") } }
        )
    }

    if (showEditor) {
        VaultEntryEditorDialog(
            initial = editingEntry,
            activeUrl = activeUrl,
            readOnly = state.settings.readOnlyEmergencyMode,
            onSave = {
                onUpsertEntry(it)
                showEditor = false
            },
            onOpenUrl = onOpenUrl,
            onToggleRecoveryUsed = onToggleRecoveryUsed,
            onDismiss = { showEditor = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VaultEntryEditorDialog(
    initial: VaultEntry?,
    activeUrl: String,
    readOnly: Boolean,
    onSave: (VaultEntry) -> Unit,
    onOpenUrl: (String) -> Unit,
    onToggleRecoveryUsed: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember(initial) { mutableStateOf(initial?.title.orEmpty()) }
    var category by remember(initial) { mutableStateOf(initial?.category ?: VaultCategory.LOGIN) }
    var folder by remember(initial) { mutableStateOf(initial?.folder ?: "Umum") }
    var tags by remember(initial) { mutableStateOf(initial?.tags.orEmpty()) }
    var url by remember(initial) { mutableStateOf(initial?.url ?: activeUrl.takeIf { it.startsWith("http") }.orEmpty()) }
    var aliasDomains by remember(initial) { mutableStateOf(initial?.aliasDomains.orEmpty()) }
    var neverMatchUrls by remember(initial) { mutableStateOf(initial?.neverMatchUrls.orEmpty()) }
    var urlMatchMode by remember(initial) { mutableStateOf(initial?.urlMatchMode ?: UrlMatchMode.DOMAIN) }
    var urlRegex by remember(initial) { mutableStateOf(initial?.urlRegex.orEmpty()) }
    var changePassUrl by remember(initial) { mutableStateOf(initial?.changePasswordUrl.orEmpty()) }
    var ruleNotes by remember(initial) { mutableStateOf(initial?.passwordRuleNotes.orEmpty()) }
    var username by remember(initial) { mutableStateOf(initial?.username.orEmpty()) }
    var password by remember(initial) { mutableStateOf(initial?.password.orEmpty()) }
    var showPassword by remember { mutableStateOf(false) }
    var usernameOnly by remember(initial) { mutableStateOf(initial?.usernameOnly ?: false) }
    var totpSecret by remember(initial) { mutableStateOf(initial?.totpSecret.orEmpty()) }
    var notes by remember(initial) { mutableStateOf(initial?.notes.orEmpty()) }
    var cardNumber by remember(initial) { mutableStateOf(initial?.cardNumber.orEmpty()) }
    var cardHolder by remember(initial) { mutableStateOf(initial?.cardHolder.orEmpty()) }
    var cardMonth by remember(initial) { mutableStateOf(initial?.cardExpiryMonth?.takeIf { it > 0 }?.toString().orEmpty()) }
    var cardYear by remember(initial) { mutableStateOf(initial?.cardExpiryYear?.takeIf { it > 0 }?.toString().orEmpty()) }
    var docNumber by remember(initial) { mutableStateOf(initial?.docNumber.orEmpty()) }
    var docType by remember(initial) { mutableStateOf(initial?.docType.orEmpty()) }
    var iban by remember(initial) { mutableStateOf(initial?.ibanNumber.orEmpty()) }
    var swift by remember(initial) { mutableStateOf(initial?.swiftCode.orEmpty()) }
    var bankName by remember(initial) { mutableStateOf(initial?.bankName.orEmpty()) }
    var wifiSsid by remember(initial) { mutableStateOf(initial?.wifiSsid.orEmpty()) }
    var licenseKey by remember(initial) { mutableStateOf(initial?.licenseKey.orEmpty()) }
    var host by remember(initial) { mutableStateOf(initial?.serverHost.orEmpty()) }
    var port by remember(initial) { mutableStateOf(initial?.serverPort.orEmpty()) }
    var dbName by remember(initial) { mutableStateOf(initial?.databaseName.orEmpty()) }
    var ignoreAutofill by remember(initial) { mutableStateOf(initial?.ignoreFormAutofill ?: false) }
    var newRecovery by remember { mutableStateOf("") }
    var recoveryList by remember(initial) { mutableStateOf(initial?.recoveryCodes.orEmpty()) }
    var newFieldLabel by remember { mutableStateOf("") }
    var newFieldValue by remember { mutableStateOf("") }
    var customFields by remember(initial) { mutableStateOf(initial?.customFields.orEmpty()) }

    val entropy = remember(password) { VaultProEngine.calculateEntropyBits(password) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Entri Brankas Baru" else "Detail & Sunting Entri") },
        text = {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(title, { title = it }, label = { Text("Judul Akun") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("vault_editor_title"))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    VaultCategory.entries.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.label) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(folder, { folder = it }, label = { Text("Folder") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(tags, { tags = it }, label = { Text("Tag") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                when (category) {
                    VaultCategory.CARD -> {
                        OutlinedTextField(cardNumber, { cardNumber = it.filter { c -> c.isDigit() || c == ' ' } }, label = { Text("Nomor Kartu (tanpa menyimpan CVV)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(cardHolder, { cardHolder = it }, label = { Text("Nama Pemilik") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(cardMonth, { cardMonth = it.filter { c -> c.isDigit() }.take(2) }, label = { Text("Bulan (MM)") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(cardYear, { cardYear = it.filter { c -> c.isDigit() }.take(4) }, label = { Text("Tahun (YYYY)") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Text("Demi keamanan, kode CVV tidak pernah disimpan oleh aplikasi.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                    VaultCategory.IDENTITY -> {
                        OutlinedTextField(docType, { docType = it }, label = { Text("Jenis (Paspor / NPWP / KTP)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(docNumber, { docNumber = it }, label = { Text("Nomor Dokumen") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    VaultCategory.BANK_IBAN -> {
                        OutlinedTextField(bankName, { bankName = it }, label = { Text("Nama Bank") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(iban, { iban = it }, label = { Text("Nomor Rekening / IBAN") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(swift, { swift = it }, label = { Text("Kode SWIFT") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    VaultCategory.WIFI -> {
                        OutlinedTextField(wifiSsid, { wifiSsid = it }, label = { Text("Nama Jaringan (SSID)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    VaultCategory.LICENSE -> {
                        OutlinedTextField(licenseKey, { licenseKey = it }, label = { Text("Kunci Lisensi / Serial") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    VaultCategory.SERVER_DB -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(host, { host = it }, label = { Text("Host") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(port, { port = it }, label = { Text("Port") }, singleLine = true, modifier = Modifier.weight(0.5f))
                        }
                        OutlinedTextField(dbName, { dbName = it }, label = { Text("Nama Basis Data") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    else -> {
                        OutlinedTextField(url, { url = it }, label = { Text("URL Situs") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            UrlMatchMode.entries.forEach { m ->
                                FilterChip(selected = urlMatchMode == m, onClick = { urlMatchMode = m }, label = { Text(m.label) })
                            }
                        }
                        if (urlMatchMode == UrlMatchMode.REGEX) {
                            OutlinedTextField(urlRegex, { urlRegex = it }, label = { Text("Pola Regex URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        }
                        OutlinedTextField(aliasDomains, { aliasDomains = it }, label = { Text("Alias Domain (pisahkan koma)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(neverMatchUrls, { neverMatchUrls = it }, label = { Text("Jangan Pernah Cocok di URL Ini") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(changePassUrl, { changePassUrl = it }, label = { Text("URL Ganti Kata Sandi Langsung") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        if (changePassUrl.startsWith("http")) {
                            TextButton(onClick = { onOpenUrl(changePassUrl) }) { Text("Buka Halaman Ganti Sandi") }
                        }
                    }
                }
                OutlinedTextField(username, { username = it }, label = { Text("Nama Pengguna / Email") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("vault_editor_username"))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Hanya nama pengguna (Magic Link)", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = usernameOnly, onCheckedChange = { usernameOnly = it })
                }
                if (!usernameOnly) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Kata Sandi") },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, contentDescription = "Lihat sandi")
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("vault_editor_password")
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Entropi: ${entropy.toInt()} bit (${VaultProEngine.entropyLabel(entropy)})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        TextButton(onClick = {
                            password = VaultProEngine.generatePassword(
                                PasswordGenMode.RANDOM, 18, true, true, true, true, "!@#$%^&*", 4, WordlistLang.INDONESIAN, ""
                            )
                        }) { Text("Buat Acak") }
                    }
                }
                OutlinedTextField(totpSecret, { totpSecret = it }, label = { Text("Kunci Rahasia TOTP (Base32, opsional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(ruleNotes, { ruleNotes = it }, label = { Text("Catatan Aturan Sandi Situs") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(notes, { notes = it }, label = { Text("Catatan Rahasia") }, modifier = Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Abaikan autofill otomatis untuk entri ini", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = ignoreAutofill, onCheckedChange = { ignoreAutofill = it })
                }

                // Custom Fields
                Text("Bidang Rahasia Kustom", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                customFields.forEach { cf ->
                    Text("• ${cf.label}: ${cf.value}", style = MaterialTheme.typography.bodySmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(newFieldLabel, { newFieldLabel = it }, label = { Text("Label") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(newFieldValue, { newFieldValue = it }, label = { Text("Nilai") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                TextButton(onClick = {
                    if (newFieldLabel.isNotBlank() && newFieldValue.isNotBlank()) {
                        customFields = customFields + VaultCustomField(label = newFieldLabel.trim(), value = newFieldValue.trim())
                        newFieldLabel = ""; newFieldValue = ""
                    }
                }) { Text("+ Tambah Bidang Kustom") }

                // Recovery Codes
                Text("Kode Pemulihan 2FA", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                recoveryList.forEach { rc ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = rc.used,
                            onCheckedChange = {
                                if (initial != null) onToggleRecoveryUsed(initial.id, rc.id)
                                recoveryList = recoveryList.map { if (it.id == rc.id) it.copy(used = !it.used) else it }
                            }
                        )
                        Text(rc.code, style = MaterialTheme.typography.bodySmall, fontFamily = MonoFontFamily)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(newRecovery, { newRecovery = it }, label = { Text("Kode baru") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedButton(onClick = {
                        if (newRecovery.isNotBlank()) {
                            recoveryList = recoveryList + VaultRecoveryCode(code = newRecovery.trim())
                            newRecovery = ""
                        }
                    }) { Text("Tambah") }
                }

                // Password History
                if (initial != null && initial.passwordHistory.isNotEmpty()) {
                    Text("Riwayat Sandi Lama (${initial.passwordHistory.size})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    initial.passwordHistory.take(5).forEach { h ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("•••••• (${VaultProEngine.formatPasswordAge(h.changedAtMs)})", style = MaterialTheme.typography.bodySmall)
                            TextButton(onClick = { password = h.password }) { Text("Pulihkan") }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!readOnly) {
                Button(
                    onClick = {
                        val safeTitle = title.ifBlank { VaultProEngine.extractHost(url).ifBlank { "Akun Baru" } }
                        onSave(
                            (initial ?: VaultEntry(title = safeTitle)).copy(
                                title = safeTitle,
                                category = category,
                                folder = folder.ifBlank { "Umum" },
                                tags = tags,
                                url = url.trim(),
                                aliasDomains = aliasDomains,
                                neverMatchUrls = neverMatchUrls,
                                urlMatchMode = urlMatchMode,
                                urlRegex = urlRegex,
                                changePasswordUrl = changePassUrl.trim(),
                                passwordRuleNotes = ruleNotes,
                                username = username.trim(),
                                password = if (usernameOnly) "" else password,
                                usernameOnly = usernameOnly,
                                totpSecret = totpSecret.trim(),
                                totpAlgorithm = initial?.totpAlgorithm ?: TotpAlgorithm.SHA1,
                                totpDigits = initial?.totpDigits ?: 6,
                                totpPeriodSec = initial?.totpPeriodSec ?: 30,
                                recoveryCodes = recoveryList,
                                customFields = customFields,
                                notes = notes,
                                cardNumber = cardNumber,
                                cardHolder = cardHolder,
                                cardExpiryMonth = cardMonth.toIntOrNull() ?: 0,
                                cardExpiryYear = cardYear.toIntOrNull() ?: 0,
                                docNumber = docNumber,
                                docType = docType,
                                ibanNumber = iban,
                                swiftCode = swift,
                                bankName = bankName,
                                wifiSsid = wifiSsid,
                                licenseKey = licenseKey,
                                serverHost = host,
                                serverPort = port,
                                databaseName = dbName,
                                ignoreFormAutofill = ignoreAutofill
                            )
                        )
                    },
                    modifier = Modifier.testTag("vault_editor_save_btn")
                ) { Text("Simpan") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
    )
}
