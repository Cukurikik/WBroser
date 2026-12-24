package com.example.dataprivacy.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cookie
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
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
import com.example.dataprivacy.domain.CookieMaxAgePreset
import com.example.dataprivacy.domain.CookieRecord
import com.example.dataprivacy.domain.DataPrivacyEngine
import com.example.dataprivacy.domain.DataPrivacyUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CookieStorageInspectorPanel(
    dpState: DataPrivacyUiState,
    activeUrl: String,
    viewModel: DataPrivacyViewModel,
    onRefreshInspection: () -> Unit,
    onRemoveLocalStorageKey: (String) -> Unit,
    onClearSessionStorage: () -> Unit,
    onClearCacheApi: () -> Unit,
    onUnregisterServiceWorkers: () -> Unit,
    onExportCookiesText: (String, String) -> Unit
) {
    val s = dpState.settings
    var showAddCookieDialog by remember { mutableStateOf(false) }
    var editingCookie by remember { mutableStateOf<CookieRecord?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }
    var exceptionInput by remember { mutableStateOf("") }
    var exitDomainInput by remember { mutableStateOf("") }
    var autofillHostInput by remember { mutableStateOf("") }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(12.dp)
                ) {
                    Icon(Icons.Filled.Cookie, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            dpState.activeHost.ifBlank { "Halaman Beranda" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Skor Privasi Situs: ${dpState.activePrivacyScore}/100 • ${dpState.activeHostCookies.size} cookie aktif",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.primary) {
                        Text(
                            "${dpState.activePrivacyScore}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = { editingCookie = null; showAddCookieDialog = true },
                    modifier = Modifier.testTag("dp_add_cookie_btn")
                ) {
                    Icon(Icons.Filled.Add, null)
                    Spacer(Modifier.width(4.dp))
                    Text("Tambah Cookie")
                }
                OutlinedButton(
                    onClick = { viewModel.captureCookieSnapshot(activeUrl) },
                    modifier = Modifier.testTag("dp_snapshot_cookie_btn")
                ) {
                    Icon(Icons.Filled.CameraAlt, null)
                    Spacer(Modifier.width(4.dp))
                    Text("Snapshot")
                }
                OutlinedButton(
                    onClick = {
                        val json = DataPrivacyEngine.exportCookiesJson(dpState.activeHostCookies)
                        onExportCookiesText("wbroser_cookies.json", json)
                    }
                ) {
                    Icon(Icons.Filled.Download, null)
                    Spacer(Modifier.width(4.dp))
                    Text("Ekspor JSON")
                }
                OutlinedButton(
                    onClick = {
                        val netscape = DataPrivacyEngine.exportCookiesNetscape(dpState.activeHostCookies)
                        onExportCookiesText("wbroser_cookies.txt", netscape)
                    }
                ) {
                    Text("Ekspor Netscape")
                }
                OutlinedButton(onClick = { showImportDialog = true }) {
                    Icon(Icons.Filled.Upload, null)
                    Spacer(Modifier.width(4.dp))
                    Text("Impor")
                }
                OutlinedButton(onClick = onRefreshInspection, modifier = Modifier.testTag("dp_refresh_storage_btn")) {
                    Icon(Icons.Filled.Refresh, null)
                    Spacer(Modifier.width(4.dp))
                    Text("Pindai Storage")
                }
            }
        }

        if (dpState.siteInspection.oversizedCookieAlerts.isNotEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Text(
                        "Peringatan Cookie > 4 KB: ${dpState.siteInspection.oversizedCookieAlerts.joinToString()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }

        item {
            Text("Editor Cookie Granular (${dpState.activeHostCookies.size})", style = MaterialTheme.typography.titleSmall)
        }

        if (dpState.activeHostCookies.isEmpty()) {
            item {
                Text(
                    "Belum ada cookie terbaca pada domain aktif.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(dpState.activeHostCookies, key = { it.compositeKey }) { cookie ->
                Card {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cookie.name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            Text(cookie.value, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                buildString {
                                    append(if (cookie.isHttpOnly) "HttpOnly • " else "JS-Readable • ")
                                    append(if (cookie.isSecure) "Secure • " else "Non-Secure • ")
                                    append("SameSite=${cookie.sameSite} • ${cookie.byteSize} B")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { viewModel.toggleCookieReadOnlyLock(cookie) }) {
                            Icon(
                                if (cookie.isReadOnlyLocked) Icons.Filled.Lock else Icons.Filled.LockOpen,
                                contentDescription = "Kunci Read-Only Cookie"
                            )
                        }
                        IconButton(onClick = { editingCookie = cookie; showAddCookieDialog = true }) {
                            Icon(Icons.Filled.Cookie, contentDescription = "Ubah Cookie")
                        }
                        IconButton(onClick = { viewModel.deleteSingleCookie(activeUrl, cookie) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Hapus Cookie")
                        }
                    }
                }
            }
        }

        if (dpState.snapshots.isNotEmpty()) {
            item {
                Text("Snapshot Cookie Tersimpan", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    dpState.snapshots.take(6).forEach { snap ->
                        AssistChip(
                            onClick = { viewModel.restoreCookieSnapshot(snap) },
                            leadingIcon = { Icon(Icons.Filled.Restore, null) },
                            label = { Text("${snap.label} (${snap.cookies.size})") }
                        )
                    }
                }
            }
        }

        item {
            Card {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Storage, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Inspektur Penyimpanan Lokal & PWA", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    val ins = dpState.siteInspection
                    Text(
                        "LocalStorage: ${ins.localStorage.size} kunci • SessionStorage: ${ins.sessionStorage.size} kunci • IndexedDB: ${ins.indexedDbs.size} DB • Cache API: ${ins.cacheApiNames.size} • Service Worker: ${ins.serviceWorkerCount}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    ins.localStorage.take(8).forEach { kv ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(kv.key, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(kv.value, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(onClick = { onRemoveLocalStorageKey(kv.key) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Hapus kunci localStorage")
                            }
                        }
                    }
                    if (ins.indexedDbs.isNotEmpty()) {
                        Text(
                            "Basis Data IndexedDB: ${ins.indexedDbs.joinToString { "${it.dbName} (v${it.version})" }}",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = onClearSessionStorage) { Text("Bersihkan SessionStorage Tab") }
                        OutlinedButton(onClick = onClearCacheApi) { Text("Hapus Cache API Situs") }
                        OutlinedButton(onClick = onUnregisterServiceWorkers) { Text("Matikan Service Worker") }
                    }
                }
            }
        }

        item {
            Card {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Kebijakan Masa Berlaku, Isolasi & Partisi Cookie", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Batas Maksimal Usia Cookie Persisten", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CookieMaxAgePreset.entries.forEach { preset ->
                            FilterChip(
                                selected = s.cookieMaxAgePreset == preset,
                                onClick = { viewModel.updateSettings { it.copy(cookieMaxAgePreset = preset) } },
                                label = { Text(preset.label) }
                            )
                        }
                    }
                    PrivacySwitchRow("Mode Cookie Sesi Saja (Hapus Saat Tutup)", s.sessionOnlyCookiesMode) { v ->
                        viewModel.updateSettings { it.copy(sessionOnlyCookiesMode = v) }
                    }
                    PrivacySwitchRow("Isolasi Cookie Jar per Container Tab", s.cookieContainerIsolation) { v ->
                        viewModel.updateSettings { it.copy(cookieContainerIsolation = v) }
                    }
                    PrivacySwitchRow("Blokir First-Party Sets (Berbagi Cookie Lintas Situs)", s.blockFirstPartySets) { v ->
                        viewModel.updateSettings { it.copy(blockFirstPartySets = v) }
                    }
                    PrivacySwitchRow("Konfirmasi Storage Access API untuk Iframe Pihak Ketiga", s.storageAccessApiPrompt) { v ->
                        viewModel.updateSettings { it.copy(storageAccessApiPrompt = v) }
                    }
                    PrivacySwitchRow("Partisi Penyimpanan Pihak Ketiga per Situs Induk", s.thirdPartyStoragePartitioning) { v ->
                        viewModel.updateSettings { it.copy(thirdPartyStoragePartitioning = v) }
                    }
                    PrivacySwitchRow("Wajibkan SameSite=Lax Bawaan (Anti-CSRF)", s.enforceSameSiteLaxDefault) { v ->
                        viewModel.updateSettings { it.copy(enforceSameSiteLaxDefault = v) }
                    }
                    PrivacySwitchRow("Tolak Cookie Secure di HTTP Non-Terenkripsi", s.enforceSecureFlag) { v ->
                        viewModel.updateSettings { it.copy(enforceSecureFlag = v) }
                    }
                    PrivacySwitchRow("Peringatan Konsol Cookie > 4 KB", s.warnCookieSizeOver4Kb) { v ->
                        viewModel.updateSettings { it.copy(warnCookieSizeOver4Kb = v) }
                    }
                    PrivacySwitchRow("Blokir Cookie Redirect Pelacak Lintas Situs", s.crossSiteRedirectCookieBlocker) { v ->
                        viewModel.updateSettings { it.copy(crossSiteRedirectCookieBlocker = v) }
                    }
                    PrivacySwitchRow("Blokir Objek Penyimpanan Lawas / Flash LSO", s.blockLegacySharedObjects) { v ->
                        viewModel.updateSettings { it.copy(blockLegacySharedObjects = v) }
                    }
                    PrivacySwitchRow("Sembunyikan Overlay Banner Cookie Tanpa Klik", s.cookieBannerHideOnly) { v ->
                        viewModel.updateSettings { it.copy(cookieBannerHideOnly = v) }
                    }
                    PrivacySwitchRow("Otomatis Tolak Semua Banner Cookie (Aturan CSS)", s.cookieBannerAutoRejectRules) { v ->
                        viewModel.updateSettings { it.copy(cookieBannerAutoRejectRules = v) }
                    }
                    Text("Batas Maks Cookie per Domain: ${s.maxCookiesPerDomain}", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = s.maxCookiesPerDomain.toFloat(),
                        onValueChange = { val n = it.toInt(); viewModel.updateSettings { st -> st.copy(maxCookiesPerDomain = n) } },
                        valueRange = 10f..120f
                    )
                    Text("Batas Kuota IndexedDB per Situs: ${s.indexedDbQuotaMb} MB", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = s.indexedDbQuotaMb.toFloat(),
                        onValueChange = { val n = it.toInt(); viewModel.updateSettings { st -> st.copy(indexedDbQuotaMb = n) } },
                        valueRange = 20f..500f
                    )
                }
            }
        }

        item {
            Card {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pengecualian Wildcard, Hapus Saat Tutup Domain & Autofill", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = exceptionInput,
                            onValueChange = { exceptionInput = it },
                            label = { Text("Whitelist Wildcard (mis. *.example.com)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            viewModel.toggleStringSettingList(s.cookieSessionExceptions, exceptionInput, true) { st, l ->
                                st.copy(cookieSessionExceptions = l)
                            }
                            exceptionInput = ""
                        }) { Text("Tambah") }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        s.cookieSessionExceptions.forEach { pat ->
                            AssistChip(
                                onClick = {
                                    viewModel.toggleStringSettingList(s.cookieSessionExceptions, pat, false) { st, l ->
                                        st.copy(cookieSessionExceptions = l)
                                    }
                                },
                                label = { Text("$pat ✕") }
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = exitDomainInput,
                            onValueChange = { exitDomainInput = it },
                            label = { Text("Hapus Data Saat Keluar Domain") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            viewModel.toggleStringSettingList(s.clearOnDomainExitDomains, exitDomainInput, true) { st, l ->
                                st.copy(clearOnDomainExitDomains = l)
                            }
                            exitDomainInput = ""
                        }) { Text("Tambah") }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        s.clearOnDomainExitDomains.forEach { dom ->
                            AssistChip(
                                onClick = {
                                    viewModel.toggleStringSettingList(s.clearOnDomainExitDomains, dom, false) { st, l ->
                                        st.copy(clearOnDomainExitDomains = l)
                                    }
                                },
                                label = { Text("Keluar: $dom ✕") }
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = autofillHostInput,
                            onValueChange = { autofillHostInput = it },
                            label = { Text("Matikan Autofill Formulir di Situs") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            viewModel.toggleStringSettingList(s.autofillDisabledDomains, autofillHostInput, true) { st, l ->
                                st.copy(autofillDisabledDomains = l)
                            }
                            autofillHostInput = ""
                        }) { Text("Blokir") }
                    }
                }
            }
        }

        item {
            Card {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Peringkat Penggunaan Data Situs", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        TextButton(
                            onClick = { viewModel.wipeThirdPartySiteData(dpState.activeHost) },
                            modifier = Modifier.testTag("dp_wipe_third_party_btn")
                        ) {
                            Text("Hapus Data Pihak Ketiga")
                        }
                    }
                    dpState.siteRankings.forEach { item ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.host, style = MaterialTheme.typography.labelLarge)
                                Text(
                                    "${item.cookieCount} cookie • ~${item.estimatedKb} KB • Skor ${item.privacyScore}/100",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddCookieDialog) {
        CookieEditorDialog(
            initial = editingCookie,
            defaultDomain = dpState.activeHost.ifBlank { "wbroser.local" },
            onSave = { name, value, secure, httpOnly, sessionOnly, sameSite ->
                viewModel.upsertCookie(activeUrl, name, value, secure, httpOnly, sessionOnly, sameSite)
                showAddCookieDialog = false
            },
            onDismiss = { showAddCookieDialog = false }
        )
    }

    if (showImportDialog) {
        var rawImport by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Impor Cookie (JSON / Netscape)") },
            text = {
                OutlinedTextField(
                    value = rawImport,
                    onValueChange = { rawImport = it },
                    label = { Text("Tempel teks JSON atau Netscape cookie") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.importCookiesRaw(rawImport, activeUrl)
                    showImportDialog = false
                }) { Text("Impor") }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun CookieEditorDialog(
    initial: CookieRecord?,
    defaultDomain: String,
    onSave: (String, String, Boolean, Boolean, Boolean, String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var value by remember { mutableStateOf(initial?.value.orEmpty()) }
    var isSecure by remember { mutableStateOf(initial?.isSecure ?: true) }
    var isHttpOnly by remember { mutableStateOf(initial?.isHttpOnly ?: false) }
    var isSession by remember { mutableStateOf(initial?.isSessionOnly ?: false) }
    var sameSite by remember { mutableStateOf(initial?.sameSite ?: "Lax") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Tambah Cookie ($defaultDomain)" else "Ubah Cookie ${initial.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Cookie") },
                    singleLine = true,
                    enabled = initial == null
                )
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text("Nilai Cookie") },
                    maxLines = 3
                )
                PrivacySwitchRow("Secure (HTTPS Saja)", isSecure) { isSecure = it }
                PrivacySwitchRow("HttpOnly (Anti Skrip JS)", isHttpOnly) { isHttpOnly = it }
                PrivacySwitchRow("Session Cookie", isSession) { isSession = it }
                OutlinedTextField(
                    value = sameSite,
                    onValueChange = { sameSite = it },
                    label = { Text("SameSite (Lax / Strict / None)") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name, value, isSecure, isHttpOnly, isSession, sameSite) }) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
internal fun PrivacySwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f).padding(end = 8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
