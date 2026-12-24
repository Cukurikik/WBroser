package com.example.privacy.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.privacy.domain.PrivacySettings
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WbDanger
import com.example.ui.theme.WbSuccess
import com.example.ui.theme.WbWarning

@Composable
fun PrivacyShieldSheetContent(
    state: PrivacyUiState,
    currentHost: String,
    onUpdateSettings: ((PrivacySettings) -> PrivacySettings) -> Unit,
    onToggleSiteJs: (String) -> Unit,
    onToggleCookieWhitelist: (String) -> Unit,
    onToggleFirewallDomain: (String, String) -> Unit,
    onClearDomainData: (String) -> Unit,
    onOpenVault: () -> Unit,
    onShowCertificate: () -> Unit,
    onPanicButton: () -> Unit
) {
    val siteCount = state.stats.perSiteBlocked[currentHost] ?: 0
    val siteRule = state.siteRules[currentHost]
    var fwInput by remember { mutableStateOf("") }
    var showLogs by remember { mutableStateOf(false) }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        // Shield Score Header Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(16.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                state.securityReport.score >= 80 -> WbSuccess.copy(alpha = 0.2f)
                                state.securityReport.score >= 60 -> WbWarning.copy(alpha = 0.2f)
                                else -> WbDanger.copy(alpha = 0.2f)
                            }
                        )
                ) {
                    Text(
                        text = state.securityReport.grade,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (state.securityReport.score >= 80) WbSuccess else WbWarning
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "WBroser Shield • Skor ${state.securityReport.score}/100",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (currentHost.isNotBlank()) "$currentHost: $siteCount diblokir"
                        else "Total ${state.stats.totalBlocked} ancaman & pelacak diblokir",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Counters grid
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            StatPill("Iklan", state.stats.adsBlocked, Modifier.weight(1f))
            StatPill("Pelacak", state.stats.trackersBlocked, Modifier.weight(1f))
            StatPill("Crypto", state.stats.cryptoBlocked, Modifier.weight(1f))
            StatPill("HTTPS↑", state.stats.httpsUpgrades, Modifier.weight(1f))
        }

        // Core quick switches
        ShieldToggle("Built-in Ad Blocker", state.settings.adBlockerEnabled) { c ->
            onUpdateSettings { it.copy(adBlockerEnabled = c) }
        }
        ShieldToggle("Cosmetic Filtering (Sembunyikan kotak iklan)", state.settings.cosmeticFilteringEnabled) { c ->
            onUpdateSettings { it.copy(cosmeticFilteringEnabled = c) }
        }
        ShieldToggle("Anti-Tracker & Social Embed Blocker", state.settings.antiTrackerEnabled) { c ->
            onUpdateSettings { it.copy(antiTrackerEnabled = c, socialEmbedBlockerEnabled = c) }
        }
        ShieldToggle("Anti-Fingerprinting (Canvas/WebGL/Audio)", state.settings.antiFingerprintingEnabled) { c ->
            onUpdateSettings { it.copy(antiFingerprintingEnabled = c) }
        }
        ShieldToggle("Cookie Banner Auto-Reject & 3rd-Party Block", state.settings.cookieBannerAutoReject) { c ->
            onUpdateSettings { it.copy(cookieBannerAutoReject = c, blockThirdPartyCookies = c) }
        }
        ShieldToggle("Mode HTTPS-Only (Paksa enkripsi)", state.settings.httpsOnlyMode) { c ->
            onUpdateSettings { it.copy(httpsOnlyMode = c) }
        }
        ShieldToggle("Proteksi Kebocoran IP WebRTC", state.settings.webrtcIpLeakProtection) { c ->
            onUpdateSettings { it.copy(webrtcIpLeakProtection = c) }
        }
        ShieldToggle("Blokir Tangkapan Layar Penyamaran (FLAG_SECURE)", state.settings.blockScreenshotsInIncognito) { c ->
            onUpdateSettings { it.copy(blockScreenshotsInIncognito = c) }
        }

        if (currentHost.isNotBlank()) {
            HorizontalDivider()
            Text("Kontrol Situs: $currentHost", style = MaterialTheme.typography.titleSmall)
            ShieldToggle("Izinkan JavaScript di situs ini", siteRule?.jsEnabled ?: true) {
                onToggleSiteJs(currentHost)
            }
            ShieldToggle("Simpan cookie situs (Whitelist)", currentHost in state.settings.cookieWhitelist) {
                onToggleCookieWhitelist(currentHost)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = fwInput,
                    onValueChange = { fwInput = it },
                    label = { Text("Firewall domain keluar") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = {
                    if (fwInput.isNotBlank()) {
                        onToggleFirewallDomain(currentHost, fwInput)
                        fwInput = ""
                    }
                }) { Text("Blokir") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onShowCertificate, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Lock, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Sertifikat SSL")
                }
                OutlinedButton(onClick = { onClearDomainData(currentHost) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.CleaningServices, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Hapus Data Situs")
                }
            }
        }

        HorizontalDivider()

        // Vault & Network Logger buttons
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = onOpenVault, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.Security, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Vault & DNS")
            }
            OutlinedButton(onClick = { showLogs = !showLogs }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.Shield, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (showLogs) "Tutup Log" else "Log Jaringan")
            }
        }

        if (showLogs) {
            Text("Log Permintaan Jaringan (${state.requestLogs.size})", style = MaterialTheme.typography.labelLarge)
            LazyColumn(modifier = Modifier.heightIn(max = 200.dp)) {
                items(state.requestLogs.take(40), key = { it.id }) { log ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Icon(
                            if (log.blocked) Icons.Filled.Block else Icons.Filled.GppGood,
                            contentDescription = null,
                            tint = if (log.blocked) WbDanger else WbSuccess,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                log.host,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                log.reason,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Panic Button
        Button(
            onClick = onPanicButton,
            colors = ButtonDefaults.buttonColors(containerColor = WbDanger, contentColor = Color.White),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.DeleteForever, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Tombol Panik (Tutup & Hapus Semua Sesi)")
        }

        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun StatPill(label: String, count: Int, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
        ) {
            Text(count.toString(), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ShieldToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
