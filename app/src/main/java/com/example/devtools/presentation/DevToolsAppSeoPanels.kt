package com.example.devtools.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cookie
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.devtools.domain.CssMediaEmulation
import com.example.devtools.domain.DevToolsEngine
import com.example.devtools.domain.DevToolsUiState
import com.example.devtools.domain.UserAgentPreset

@Composable
fun DevToolsStorageAndCookiesPanel(
    state: DevToolsUiState,
    currentUrl: String,
    viewModel: DevToolsViewModel,
    onRefreshStorageAndCookies: () -> Unit,
    onRunJs: (String) -> Unit
) {
    var storeKey by remember { mutableStateOf("") }
    var storeVal by remember { mutableStateOf("") }
    var targetStore by remember { mutableStateOf("LOCAL") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Application Storage Manager (729-731)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("LocalStorage, SessionStorage & Service Worker", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    IconButton(onClick = onRefreshStorageAndCookies) { Icon(Icons.Filled.Refresh, contentDescription = "Segarkan") }
                }
                Text("Service Worker: ${state.seoSecurity.swStatus}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("LOCAL", "SESSION").forEach { st ->
                        FilterChip(selected = targetStore == st, onClick = { targetStore = st }, label = { Text("${st}Storage") })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = storeKey, onValueChange = { storeKey = it }, label = { Text("Key") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = storeVal, onValueChange = { storeVal = it }, label = { Text("Value") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Button(
                    onClick = {
                        if (storeKey.isNotBlank()) {
                            onRunJs(DevToolsEngine.updateStorageScript(targetStore, storeKey, storeVal, false))
                            storeKey = ""; storeVal = ""
                            onRefreshStorageAndCookies()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Simpan / Perbarui Entri Storage") }

                if (state.storageEntries.isEmpty()) {
                    Text("Kosong. Tekan ikon Refresh di kanan atas untuk memindai tab.", style = MaterialTheme.typography.bodySmall)
                }
                state.storageEntries.forEach { entry ->
                    HorizontalDivider()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("[${entry.storeKind}] ${entry.key}", fontFamily = FontFamily.Monospace, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(entry.value, fontFamily = FontFamily.Monospace, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = {
                            onRunJs(DevToolsEngine.updateStorageScript(entry.storeKind, entry.key, "", true))
                            onRefreshStorageAndCookies()
                        }) { Icon(Icons.Filled.Delete, contentDescription = "Hapus") }
                    }
                }
            }
        }

        // Cookie Attribute Inspector (729, 771)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Cookie, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Inspektur Atribut Cookie (${state.cookies.size})", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { viewModel.refreshCookies(currentUrl) }) { Text("Muat") }
                }
                if (state.cookies.isEmpty()) {
                    Text("Tidak ada cookie terbaca pada domain aktif ($currentUrl).", style = MaterialTheme.typography.bodySmall)
                }
                state.cookies.take(12).forEach { c ->
                    Text(
                        "• ${c.name}=${c.value.take(24)} (${c.sizeBytes}B) • HttpOnly:${c.httpOnly} • Secure:${c.secure} • SameSite:${c.sameSite}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    )
                }
            }
        }

        // WebAuthn Virtual Passkey Authenticator & Background Services (786, 787)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("WebAuthn Virtual Passkey & Background Services", style = MaterialTheme.typography.titleSmall)
                }
                Button(onClick = { viewModel.triggerVirtualPasskeyTest() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Simulasi Otentikasi Kunci Keamanan FIDO2 / Passkey")
                }
                Text("Push/Sync Log: Siap merekam peristiwa Background Fetch & Sync.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun DevToolsSeoSecurityFlagsPanel(
    state: DevToolsUiState,
    viewModel: DevToolsViewModel,
    onRefreshSeoSecurity: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onApplyUserAgent: (String) -> Unit,
    onReinject: () -> Unit
) {
    val seo = state.seoSecurity
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // User-Agent Switcher & CSS Media Emulation (761, 764, 765)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("User-Agent Switcher & Emulasi CSS Media", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    UserAgentPreset.entries.forEach { ua ->
                        FilterChip(
                            selected = state.settings.userAgentPreset == ua,
                            onClick = {
                                viewModel.updateSettings { it.copy(userAgentPreset = ua) }
                                onApplyUserAgent(ua.uaString)
                            },
                            label = { Text(ua.label) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    CssMediaEmulation.entries.forEach { med ->
                        FilterChip(
                            selected = state.settings.cssMediaEmulation == med,
                            onClick = {
                                viewModel.updateSettings { it.copy(cssMediaEmulation = med) }
                                onReinject()
                            },
                            label = { Text(med.label) }
                        )
                    }
                }
            }
        }

        // SEO, OpenGraph, Schema.org, Manifest, Robots/Sitemap & CSP Security (732, 733, 779-783)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Public, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("SEO, OpenGraph, JSON-LD, PWA & CSP", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    IconButton(onClick = onRefreshSeoSecurity) { Icon(Icons.Filled.Refresh, contentDescription = "Pindai SEO") }
                }
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Pratinjau Kartu Share (WhatsApp / X):", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(seo.ogTitle.ifBlank { seo.pageTitle.ifBlank { "Tekan Refresh untuk memindai halaman" } }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(seo.metaDescription.ifBlank { "Deskripsi meta belum ditemukan." }, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text("Twitter Card: ${seo.twitterCard.ifBlank { "-" }} • OG Image: ${if (seo.ogImage.isNotBlank()) "Tersedia" else "Tidak ada"}", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Text("Schema.org JSON-LD: ${seo.jsonLdCount} skema ditemukan", style = MaterialTheme.typography.labelMedium)
                if (seo.jsonLdPreview.isNotBlank()) {
                    Text(seo.jsonLdPreview.take(180), fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                }
                Text("Manifes PWA: ${seo.manifestStatus}", style = MaterialTheme.typography.bodySmall)
                Text("Iframe Sandbox Count: ${seo.iframeCount} • CSP: ${seo.cspSummary}", style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { if (seo.robotsUrl.isNotBlank()) onOpenUrl(seo.robotsUrl) }, modifier = Modifier.weight(1f)) {
                        Text("Buka robots.txt")
                    }
                    OutlinedButton(onClick = { if (seo.sitemapUrl.isNotBlank()) onOpenUrl(seo.sitemapUrl) }, modifier = Modifier.weight(1f)) {
                        Text("Buka sitemap.xml")
                    }
                }
            }
        }

        // DevTools Extensions API & CDP Headless Bridge (798, 799)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Ekstensi DevTools & Protokol Otomasi CDP", style = MaterialTheme.typography.titleSmall)
                }
                state.devToolsExtensions.forEach { ext ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ext.name, style = MaterialTheme.typography.labelLarge)
                            Text(ext.description, style = MaterialTheme.typography.labelSmall)
                        }
                        Switch(checked = ext.enabled, onCheckedChange = { viewModel.toggleDevToolsPlugin(ext.id) })
                    }
                }
                DevToggleRow("Antarmuka Protokol CDP / WebDriver (Port ${state.settings.cdpPort})", state.settings.cdpRemoteBridgeEnabled) { c ->
                    viewModel.updateSettings { it.copy(cdpRemoteBridgeEnabled = c) }
                }
            }
        }

        // Experimental Browser Flags (browser://flags) (800)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                    Spacer(Modifier.width(8.dp))
                    Text("Eksperimen Mesin Render (wbroser://flags)", style = MaterialTheme.typography.titleSmall)
                }
                state.browserFlags.forEach { fl ->
                    HorizontalDivider()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.toggleBrowserFlag(fl.key) }
                            .padding(vertical = 4.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("[${fl.category}] ${fl.title}", style = MaterialTheme.typography.labelLarge)
                            Text(fl.description, style = MaterialTheme.typography.labelSmall)
                        }
                        Switch(checked = fl.enabled, onCheckedChange = { viewModel.toggleBrowserFlag(fl.key) })
                    }
                }
            }
        }
    }
}
