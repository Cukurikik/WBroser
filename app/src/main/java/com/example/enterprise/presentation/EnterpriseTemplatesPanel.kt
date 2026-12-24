package com.example.enterprise.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.enterprise.domain.EnterprisePolicyConfig
import com.example.enterprise.domain.EnterpriseUiState
import com.example.enterprise.domain.UpdateChannel

@Composable
fun EnterpriseTemplatesPanel(
    state: EnterpriseUiState,
    onUpdateConfig: ((EnterprisePolicyConfig) -> EnterprisePolicyConfig) -> Unit,
    onExportTemplate: (filename: String, mimeType: String, content: String) -> Unit,
    onGetAdmx: () -> String,
    onGetAdml: () -> String,
    onGetMacPlist: () -> String,
    onGetLinuxJson: () -> String,
    onGetDualBrowserXml: () -> String,
    modifier: Modifier = Modifier
) {
    val c = state.config
    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Centralized Policy Template Exports (GPO / MDM / Linux / LBS)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ekspor Templat Kebijakan Terpusat", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Hasilkan berkas konfigurasi resmi untuk Windows Group Policy, macOS MDM (Jamf/Kandji/Mosyle), Linux, dan Dual-Browser.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onExportTemplate("wbroser.admx", "application/xml", onGetAdmx()) },
                            modifier = Modifier.weight(1f).testTag("export_admx_button")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("ADMX", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onExportTemplate("wbroser.adml", "application/xml", onGetAdml()) },
                            modifier = Modifier.weight(1f).testTag("export_adml_button")
                        ) {
                            Text("ADML", maxLines = 1)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onExportTemplate("com.wbroser.enterprise.plist", "application/xml", onGetMacPlist()) },
                            modifier = Modifier.weight(1f).testTag("export_plist_button")
                        ) {
                            Text("macOS Plist", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onExportTemplate("wbroser-managed.json", "application/json", onGetLinuxJson()) },
                            modifier = Modifier.weight(1f).testTag("export_linux_json_button")
                        ) {
                            Text("Linux JSON", maxLines = 1)
                        }
                    }
                    OutlinedButton(
                        onClick = { onExportTemplate("dual-browser-sitelist.xml", "application/xml", onGetDualBrowserXml()) },
                        modifier = Modifier.fillMaxWidth().testTag("export_lbs_xml_button")
                    ) {
                        Text("Ekspor Daftar Transisi Dual-Browser (XML)")
                    }
                }
            }
        }

        // Update Management & Offline Repo
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Manajemen Pembaruan & Repositori Offline", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        UpdateChannel.entries.forEach { ch ->
                            FilterChip(
                                selected = c.updateChannel == ch,
                                onClick = { onUpdateConfig { it.copy(updateChannel = ch) } },
                                label = { Text(ch.label, maxLines = 1) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = c.targetVersionPrefixLock,
                            onValueChange = { v -> onUpdateConfig { it.copy(targetVersionPrefixLock = v) } },
                            label = { Text("Kunci Versi") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = c.updateTimeWindow,
                            onValueChange = { v -> onUpdateConfig { it.copy(updateTimeWindow = v) } },
                            label = { Text("Jendela Waktu") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = c.offlineLocalUpdateRepo,
                        onValueChange = { v -> onUpdateConfig { it.copy(offlineLocalUpdateRepo = v) } },
                        label = { Text("Repositori Update Lokal") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = c.rollbackTargetVersion,
                        onValueChange = { v -> onUpdateConfig { it.copy(rollbackTargetVersion = v) } },
                        label = { Text("Target Versi Rollback (opsional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    TplSwitch("Caching Update LAN (P2P)", "Bagikan file update antar perangkat lokal", c.p2pLanUpdateCaching) { v ->
                        onUpdateConfig { it.copy(p2pLanUpdateCaching = v) }
                    }
                    TplSwitch("Matikan Update Otomatis (Air-Gapped)", "Untuk jaringan tertutup tanpa internet", c.disableAutomaticUpdatesOffline) { v ->
                        onUpdateConfig { it.copy(disableAutomaticUpdatesOffline = v) }
                    }
                }
            }
        }

        // Kiosk, VDI, Roaming Profile & Legacy Browser Support
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Kiosk, VDI/Citrix & Kompatibilitas Lama", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    TplSwitch("Mulai Ulang Otomatis Kiosk", "Hidupkan kembali sesi kios saat tertutup", c.kioskAutoRestart) { v ->
                        onUpdateConfig { it.copy(kioskAutoRestart = v) }
                    }
                    TplSwitch("Keyboard Virtual Otomatis", "Munculkan keyboard saat menyentuh kolom input", c.kioskVirtualKeyboardTrigger) { v ->
                        onUpdateConfig { it.copy(kioskVirtualKeyboardTrigger = v) }
                    }
                    TplSwitch("Optimasi Sesi VDI / Citrix", "Hemat RAM grafis pada desktop virtual", c.vdiOptimizationEnabled) { v ->
                        onUpdateConfig { it.copy(vdiOptimizationEnabled = v) }
                    }
                    TplSwitch("Matikan Proses Latar Belakang", "Hentikan seluruh proses saat jendela ditutup", c.disableBackgroundMode) { v ->
                        onUpdateConfig { it.copy(disableBackgroundMode = v) }
                    }
                    OutlinedTextField(
                        value = c.roamingProfileExclusions,
                        onValueChange = { v -> onUpdateConfig { it.copy(roamingProfileExclusions = v) } },
                        label = { Text("Pengecualian Profil Roaming") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = c.legacyBrowserRedirectUrls,
                        onValueChange = { v -> onUpdateConfig { it.copy(legacyBrowserRedirectUrls = v) } },
                        label = { Text("Daftar URL Pengalihan Browser Lawas") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = c.gdprAutoAcceptInternalDomains,
                        onValueChange = { v -> onUpdateConfig { it.copy(gdprAutoAcceptInternalDomains = v) } },
                        label = { Text("Domain Internal Sembunyikan Notice Privasi") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun TplSwitch(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
