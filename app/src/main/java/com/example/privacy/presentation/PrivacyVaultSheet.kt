package com.example.privacy.presentation

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.privacy.domain.AdBlockEngine
import com.example.privacy.domain.ClearSchedule
import com.example.privacy.domain.DnsProtocol
import com.example.privacy.domain.DnsProvider
import com.example.privacy.domain.PrivacySettings
import com.example.privacy.domain.ReferrerPolicy
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WbDanger
import com.example.ui.theme.WbSuccess
import com.example.ui.theme.WbWarning

@Composable
fun PrivacyVaultSheetContent(
    state: PrivacyUiState,
    currentHost: String,
    onUpdateSettings: ((PrivacySettings) -> PrivacySettings) -> Unit,
    onAddPassword: (String, String, String) -> Unit,
    onDeletePassword: (String) -> Unit,
    onAddCard: (String, String, String, String) -> Unit,
    onDeleteCard: (String) -> Unit,
    onAddFilterRule: (String) -> Unit,
    onRemoveFilterRule: (String) -> Unit,
    onSetProfilePin: (String) -> Unit,
    onSetMasterPassword: (String) -> Unit,
    onUnlockVault: (String) -> Boolean,
    onGenerateAlias: (String) -> Unit,
    onOpenAntiKeylogger: () -> Unit,
    onRevokeUnusedPermissions: () -> Unit,
    onCopyText: (String, String) -> Unit,
    onExportConfig: () -> Unit,
    onClearAllCookies: () -> Unit
) {
    var tabIdx by remember { mutableIntStateOf(0) }
    val tabs = listOf("Sandi", "Kartu", "DNS/Filter", "Laporan")

    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp)) {
        TabRow(selectedTabIndex = tabIdx) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = tabIdx == idx,
                    onClick = { tabIdx = idx },
                    text = { Text(title, style = MaterialTheme.typography.labelMedium, maxLines = 1) }
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        when (tabIdx) {
            0 -> PasswordVaultTab(
                state = state,
                currentHost = currentHost,
                onAddPassword = onAddPassword,
                onDeletePassword = onDeletePassword,
                onSetMasterPassword = onSetMasterPassword,
                onUnlockVault = onUnlockVault,
                onGenerateAlias = onGenerateAlias,
                onOpenAntiKeylogger = onOpenAntiKeylogger,
                onCopyText = onCopyText
            )
            1 -> CardVaultTab(state = state, onAddCard = onAddCard, onDeleteCard = onDeleteCard, onCopyText = onCopyText)
            2 -> DnsAndFiltersTab(
                settings = state.settings,
                onUpdateSettings = onUpdateSettings,
                onAddFilterRule = onAddFilterRule,
                onRemoveFilterRule = onRemoveFilterRule,
                onSetProfilePin = onSetProfilePin,
                onClearAllCookies = onClearAllCookies
            )
            else -> SecurityReportTab(
                state = state,
                onUpdateSettings = onUpdateSettings,
                onRevokeUnusedPermissions = onRevokeUnusedPermissions,
                onExportConfig = onExportConfig
            )
        }
    }
}

@Composable
private fun PasswordVaultTab(
    state: PrivacyUiState,
    currentHost: String,
    onAddPassword: (String, String, String) -> Unit,
    onDeletePassword: (String) -> Unit,
    onSetMasterPassword: (String) -> Unit,
    onUnlockVault: (String) -> Boolean,
    onGenerateAlias: (String) -> Unit,
    onOpenAntiKeylogger: () -> Unit,
    onCopyText: (String, String) -> Unit
) {
    if (!state.isVaultUnlocked) {
        var input by remember { mutableStateOf("") }
        var err by remember { mutableStateOf(false) }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(12.dp)) {
            Text("Vault Terkunci", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(value = input, onValueChange = { input = it; err = false }, label = { Text("Master Password") }, isError = err, modifier = Modifier.fillMaxWidth())
            Button(onClick = { if (!onUnlockVault(input)) err = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Lock, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Buka Vault")
            }
        }
        return
    }

    var site by remember { mutableStateOf(currentHost) }
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var masterInput by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
        OutlinedTextField(value = site, onValueChange = { site = it }, label = { Text("Situs web") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = user, onValueChange = { user = it }, label = { Text("Email / Username") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = pass, onValueChange = { pass = it }, label = { Text("Kata sandi") }, singleLine = true, modifier = Modifier.weight(1f))
            IconButton(onClick = { pass = AdBlockEngine.generateStrongPassword(20) }) {
                Icon(Icons.Filled.Refresh, contentDescription = "Buat sandi kuat")
            }
            IconButton(onClick = onOpenAntiKeylogger) {
                Icon(Icons.Filled.Keyboard, contentDescription = "Keyboard anti-keylogger")
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = {
                if (site.isNotBlank() && user.isNotBlank() && pass.isNotBlank()) {
                    onAddPassword(site, user, pass)
                    user = ""; pass = ""
                }
            }, modifier = Modifier.weight(1f)) { Text("Simpan AES-256") }
            OutlinedButton(onClick = { onGenerateAlias(currentHost.ifBlank { "web" }) }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.AlternateEmail, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Alias Email")
            }
        }

        state.lastGeneratedAlias?.let { alias ->
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(10.dp)) {
                    Text(alias, style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), modifier = Modifier.weight(1f))
                    IconButton(onClick = { onCopyText("Alias", alias) }) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Salin alias", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        HorizontalDivider()
        Text("Tersimpan & Hasil Audit (${state.passwords.size})", style = MaterialTheme.typography.labelLarge)
        state.passwords.forEach { p ->
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(10.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(p.site, style = MaterialTheme.typography.titleSmall)
                        Text(p.username, style = MaterialTheme.typography.labelSmall)
                        if (p.isWeak || p.isReused || p.breachWarning != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Warning, null, tint = WbWarning, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    listOfNotNull(
                                        if (p.isWeak) "Lemah" else null,
                                        if (p.isReused) "Dipakai ulang" else null,
                                        p.breachWarning
                                    ).joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WbWarning
                                )
                            }
                        }
                    }
                    IconButton(onClick = { onCopyText("Sandi", p.passwordPlain) }) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Salin sandi", modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = { onDeletePassword(p.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Hapus sandi", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        HorizontalDivider()
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = masterInput, onValueChange = { masterInput = it }, label = { Text("Master Password Vault") }, singleLine = true, modifier = Modifier.weight(1f))
            Button(onClick = { onSetMasterPassword(masterInput); masterInput = "" }) { Text("Atur") }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun CardVaultTab(
    state: PrivacyUiState,
    onAddCard: (String, String, String, String) -> Unit,
    onDeleteCard: (String) -> Unit,
    onCopyText: (String, String) -> Unit
) {
    var label by remember { mutableStateOf("") }
    var holder by remember { mutableStateOf("") }
    var number by remember { mutableStateOf("") }
    var expiry by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
        Text("Vault Kartu (Terenkripsi AES-256-GCM)", style = MaterialTheme.typography.titleSmall)
        OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label kartu") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = holder, onValueChange = { holder = it }, label = { Text("Nama pemegang") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = number, onValueChange = { number = it }, label = { Text("Nomor kartu") }, singleLine = true, modifier = Modifier.weight(2f))
            OutlinedTextField(value = expiry, onValueChange = { expiry = it }, label = { Text("MM/YY") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        Button(onClick = {
            if (number.filter { it.isDigit() }.length >= 4) {
                onAddCard(label, holder, number, expiry)
                label = ""; holder = ""; number = ""; expiry = ""
            }
        }, modifier = Modifier.fillMaxWidth()) { Text("Simpan Kartu") }

        state.cards.forEach { c ->
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(10.dp)) {
                    Icon(Icons.Filled.CreditCard, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${c.label} •••• ${c.last4}", style = MaterialTheme.typography.titleSmall)
                        Text("${c.holderName} • ${c.expiry}", style = MaterialTheme.typography.labelSmall)
                    }
                    IconButton(onClick = { onCopyText("Nomor kartu", c.numberPlain) }) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Salin", modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = { onDeleteCard(c.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Hapus", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun DnsAndFiltersTab(
    settings: PrivacySettings,
    onUpdateSettings: ((PrivacySettings) -> PrivacySettings) -> Unit,
    onAddFilterRule: (String) -> Unit,
    onRemoveFilterRule: (String) -> Unit,
    onSetProfilePin: (String) -> Unit,
    onClearAllCookies: () -> Unit
) {
    var filterInput by remember { mutableStateOf("") }
    var customDns by remember { mutableStateOf(settings.customDnsUrl) }
    var pinInput by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
        Text("DNS Terenkripsi (${settings.dnsProtocol.label})", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DnsProtocol.entries.forEach { p ->
                val sel = settings.dnsProtocol == p
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (sel) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().clickable { onUpdateSettings { it.copy(dnsProtocol = p) } }
                ) { Text(p.name, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(10.dp)) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            DnsProvider.entries.forEach { d ->
                val sel = settings.dnsProvider == d
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.minimumInteractiveComponentSize().clickable { onUpdateSettings { it.copy(dnsProvider = d) } }
                ) { Text(d.label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) }
            }
        }
        if (settings.dnsProvider == DnsProvider.CUSTOM) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = customDns, onValueChange = { customDns = it }, label = { Text("URL DoH/DoT Kustom") }, singleLine = true, modifier = Modifier.weight(1f))
                Button(onClick = { onUpdateSettings { it.copy(customDnsUrl = customDns.trim()) } }) { Text("Set") }
            }
        }

        HorizontalDivider()
        Text("Referrer Header & Jadwal Pembersihan", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            ReferrerPolicy.entries.forEach { rp ->
                val sel = settings.referrerPolicy == rp
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (sel) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.minimumInteractiveComponentSize().clickable { onUpdateSettings { it.copy(referrerPolicy = rp) } }
                ) { Text(rp.label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ClearSchedule.entries.forEach { cs ->
                val sel = settings.clearSchedule == cs
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().clickable { onUpdateSettings { it.copy(clearSchedule = cs) } }
                ) { Text(cs.label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(8.dp)) }
            }
        }

        HorizontalDivider()
        Text("Daftar Filter Iklan Kustom (EasyList)", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = filterInput, onValueChange = { filterInput = it }, label = { Text("Contoh: ||ads.example.com^") }, singleLine = true, modifier = Modifier.weight(1f))
            Button(onClick = { onAddFilterRule(filterInput); filterInput = "" }) { Text("Tambah") }
        }
        settings.customFilterLists.forEach { rule ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(rule, style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), modifier = Modifier.weight(1f))
                IconButton(onClick = { onRemoveFilterRule(rule) }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Hapus filter", modifier = Modifier.size(16.dp))
                }
            }
        }

        HorizontalDivider()
        Text("Kunci Profil Browser (PIN)", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = pinInput, onValueChange = { pinInput = it }, label = { Text("PIN (kosongkan untuk hapus)") }, singleLine = true, modifier = Modifier.weight(1f))
            Button(onClick = { onSetProfilePin(pinInput); pinInput = "" }) { Text("Simpan") }
        }
        OutlinedButton(onClick = onClearAllCookies, modifier = Modifier.fillMaxWidth()) {
            Text("Hapus Semua Cookie & Data Situs Sekarang")
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SecurityReportTab(
    state: PrivacyUiState,
    onUpdateSettings: ((PrivacySettings) -> PrivacySettings) -> Unit,
    onRevokeUnusedPermissions: () -> Unit,
    onExportConfig: () -> Unit
) {
    val report = state.securityReport
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text("Laporan Transparansi Keamanan", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Skor: ${report.score}/100 (Grade ${report.grade}) • ${report.activeProtectionsCount}/${report.totalProtectionsCount} proteksi aktif",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (report.score >= 80) WbSuccess else WbWarning
                )
            }
        }

        ToggleSmall("Mode Zero-Telemetry", state.settings.zeroTelemetryMode) { c -> onUpdateSettings { it.copy(zeroTelemetryMode = c) } }
        ToggleSmall("Sinyal Global Privacy Control (GPC)", state.settings.globalPrivacyControl) { c -> onUpdateSettings { it.copy(globalPrivacyControl = c) } }
        ToggleSmall("Sinyal Do Not Track (DNT)", state.settings.doNotTrackEnabled) { c -> onUpdateSettings { it.copy(doNotTrackEnabled = c) } }
        ToggleSmall("Matikan Prefetching / Preloading", state.settings.disablePrefetching) { c -> onUpdateSettings { it.copy(disablePrefetching = c) } }
        ToggleSmall("Matikan Font Eksternal", state.settings.disableWebFonts) { c -> onUpdateSettings { it.copy(disableWebFonts = c) } }
        ToggleSmall("Izinkan WebAssembly (Wasm)", state.settings.wasmEnabled) { c -> onUpdateSettings { it.copy(wasmEnabled = c) } }
        ToggleSmall("Auto-Blur Kolom Sensitif (Sandi/Kartu)", state.settings.autoBlurSensitiveInfo) { c -> onUpdateSettings { it.copy(autoBlurSensitiveInfo = c) } }
        ToggleSmall("Location Spoofing (Jakarta Default)", state.settings.locationSpoofingEnabled) { c -> onUpdateSettings { it.copy(locationSpoofingEnabled = c) } }
        ToggleSmall("Hapus Cookie Otomatis Saat Keluar", state.settings.autoDeleteCookiesOnExit) { c -> onUpdateSettings { it.copy(autoDeleteCookiesOnExit = c) } }
        ToggleSmall("Mode Tamu (Guest Mode)", state.settings.guestModeEnabled) { c -> onUpdateSettings { it.copy(guestModeEnabled = c) } }
        ToggleSmall("Mode Aman (Safe Mode tanpa filter)", state.settings.safeModeEnabled) { c -> onUpdateSettings { it.copy(safeModeEnabled = c) } }

        if (report.recommendations.isNotEmpty()) {
            HorizontalDivider()
            Text("Rekomendasi Keamanan", style = MaterialTheme.typography.labelLarge)
            report.recommendations.forEach { rec ->
                Text("• $rec", style = MaterialTheme.typography.bodySmall, color = WbWarning)
            }
        }

        HorizontalDivider()
        Text("Audit Izin Terbaru (${state.auditLog.size})", style = MaterialTheme.typography.labelLarge)
        state.auditLog.take(6).forEach { entry ->
            Text(
                "${entry.host} • ${entry.permissionType}: ${entry.decision}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onRevokeUnusedPermissions, modifier = Modifier.weight(1f)) {
                Text("Cabut Izin Lama")
            }
            Button(onClick = onExportConfig, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.Share, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Ekspor Konfig")
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun ToggleSmall(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
