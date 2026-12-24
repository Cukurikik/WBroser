package com.example.vaultpro.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SyncDisabled
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.vaultpro.domain.VaultProSettings
import kotlin.math.roundToInt

@Composable
fun VaultSettingsPanel(
    settings: VaultProSettings,
    onUpdateSettings: ((VaultProSettings) -> VaultProSettings) -> Unit,
    onSetFallbackPin: (String) -> Unit,
    onLockNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pinDraft by remember { mutableStateOf("") }
    var neverSaveDraft by remember(settings.neverSaveDomains) { mutableStateOf(settings.neverSaveDomains) }
    var yubiDraft by remember(settings.yubiKeyPinNote) { mutableStateOf(settings.yubiKeyPinNote) }

    LazyColumn(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("vault_settings_list"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            VaultSection(Icons.Filled.Lock, "Penguncian Otomatis & Memori") {
                VaultSwitch("Kunci Saat Browser Diperkecil", "Hapus kunci dekripsi saat aplikasi ke latar belakang", settings.autoLockOnMinimize) { c ->
                    onUpdateSettings { it.copy(autoLockOnMinimize = c) }
                }
                VaultSwitch("Kunci Saat Layar Sistem Terkunci", "Bersihkan kunci aktif ketika perangkat terkunci", settings.autoLockOnScreenLock) { c ->
                    onUpdateSettings { it.copy(autoLockOnScreenLock = c) }
                }
                VaultSlider("Jeda Kunci Otomatis", "${settings.autoLockTimeoutMinutes} menit", settings.autoLockTimeoutMinutes.toFloat(), 1f..60f) { v ->
                    onUpdateSettings { it.copy(autoLockTimeoutMinutes = v.roundToInt()) }
                }
                VaultSlider("Jeda Autentikasi Ulang", "${settings.reAuthTimeoutMinutes} menit", settings.reAuthTimeoutMinutes.toFloat(), 1f..30f) { v ->
                    onUpdateSettings { it.copy(reAuthTimeoutMinutes = v.roundToInt()) }
                }
                VaultSlider("Hapus Otomatis Clipboard", "${settings.clipboardClearSeconds} detik", settings.clipboardClearSeconds.toFloat(), 10f..120f) { v ->
                    onUpdateSettings { it.copy(clipboardClearSeconds = v.roundToInt()) }
                }
                VaultSwitch("Nonaktifkan Cache Sandi di RAM", "Minta verifikasi ulang lebih ketat tiap pengisian", settings.disableRamPasswordCache) { c ->
                    onUpdateSettings { it.copy(disableRamPasswordCache = c) }
                }
                VaultSwitch("Sembunyikan Saat Tangkapan Layar", "Aktifkan perlindungan FLAG_SECURE di brankas", settings.maskInScreenshots) { c ->
                    onUpdateSettings { it.copy(maskInScreenshots = c) }
                }
                VaultSwitch("Mode Hanya-Baca Darurat", "Cegah perubahan/penghapusan saat memakai perangkat cadangan", settings.readOnlyEmergencyMode) { c ->
                    onUpdateSettings { it.copy(readOnlyEmergencyMode = c) }
                }
                Button(onClick = onLockNow, modifier = Modifier.fillMaxWidth().testTag("vault_lock_now_btn")) {
                    Text("Kunci Brankas & Bersihkan Memori Sekarang")
                }
            }
        }

        item {
            VaultSection(Icons.Filled.VpnKey, "PIN Cadangan & Kunci Perangkat") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = pinDraft,
                        onValueChange = { pinDraft = it.filter { c -> c.isDigit() }.take(8) },
                        label = { Text("PIN Numerik Cadangan (4–8 digit)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = { onSetFallbackPin(pinDraft); pinDraft = "" }) { Text("Atur") }
                }
                VaultSwitch("Wajib Verifikasi Pengguna Passkey (UV)", "Minta konfirmasi sebelum memakai Passkey", settings.passkeyUvEnforced) { c ->
                    onUpdateSettings { it.copy(passkeyUvEnforced = c) }
                }
                OutlinedTextField(
                    value = yubiDraft,
                    onValueChange = {
                        yubiDraft = it
                        onUpdateSettings { st -> st.copy(yubiKeyPinNote = it) }
                    },
                    label = { Text("Catatan Kebijakan PIN Kunci Keamanan (YubiKey/FIDO2)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            VaultSection(Icons.Filled.Security, "Keamanan Pengisian Otomatis") {
                VaultSwitch("Blokir Autofill pada HTTP", "Cegah pengisian otomatis di halaman tidak terenkripsi", settings.disableAutofillOnHttp) { c ->
                    onUpdateSettings { it.copy(disableAutofillOnHttp = c) }
                }
                VaultSwitch("Peringatan Login HTTP Tidak Aman", "Tampilkan label peringatan di bawah kolom sandi HTTP", settings.showHttpInsecureWarning) { c ->
                    onUpdateSettings { it.copy(showHttpInsecureWarning = c) }
                }
                VaultSwitch("Blokir Pengisian Lintas Origin", "Cegah pencurian sandi lewat iframe domain lain", settings.blockCrossOriginFill) { c ->
                    onUpdateSettings { it.copy(blockCrossOriginFill = c) }
                }
                VaultSwitch("Ikon Mata Tampil/Sembunyi Sandi", "Tambahkan tombol intip di kolom sandi web", settings.showPasswordEyeIcon) { c ->
                    onUpdateSettings { it.copy(showPasswordEyeIcon = c) }
                }
                VaultSwitch("Nonaktifkan Tombol Intip Sandi", "Untuk privasi di perangkat bersama", settings.disablePasswordPeek) { c ->
                    onUpdateSettings { it.copy(disablePasswordPeek = c) }
                }
                VaultSwitch("Salin Kode 2FA Saat Autofill", "Otomatis salin TOTP ke clipboard saat mengisi sandi", settings.autoCopyTotpOnFill) { c ->
                    onUpdateSettings { it.copy(autoCopyTotpOnFill = c) }
                }
                VaultSwitch("Kirim Formulir Otomatis", "Tekan Masuk otomatis setelah mengisi (nonaktif bawaan)", settings.autoSubmitLoginForm) { c ->
                    onUpdateSettings { it.copy(autoSubmitLoginForm = c) }
                }
                VaultSwitch("Matikan Riwayat Form pada Sandi", "Mencegah browser menyimpan isi kolom sandi", settings.disableFormHistoryOnPassword) { c ->
                    onUpdateSettings { it.copy(disableFormHistoryOnPassword = c) }
                }
                VaultSwitch("Isi Tanpa Jejak Disk di Penyamaran", "Autofill memori-saja pada tab Incognito", settings.zeroDiskIncognitoFill) { c ->
                    onUpdateSettings { it.copy(zeroDiskIncognitoFill = c) }
                }
                VaultSwitch("Blokir Simpan Sandi Baru di Penyamaran", "Jangan tawarkan penyimpanan saat mode Incognito", settings.disableNewCaptureIncognito) { c ->
                    onUpdateSettings { it.copy(disableNewCaptureIncognito = c) }
                }
                VaultSlider("Jeda Autofill (SPA)", "${settings.autofillDelayMs} ms", settings.autofillDelayMs.toFloat(), 0f..1500f) { v ->
                    onUpdateSettings { it.copy(autofillDelayMs = v.roundToInt()) }
                }
                VaultSlider("Pengingat Kedaluwarsa Sandi", "${settings.expiryReminderDays} hari", settings.expiryReminderDays.toFloat(), 90f..365f) { v ->
                    onUpdateSettings { it.copy(expiryReminderDays = v.roundToInt()) }
                }
                OutlinedTextField(
                    value = neverSaveDraft,
                    onValueChange = {
                        neverSaveDraft = it
                        onUpdateSettings { st -> st.copy(neverSaveDomains = it) }
                    },
                    label = { Text("Daftar Pengecualian (Jangan Pernah Simpan)") },
                    placeholder = { Text("contoh.com, intranet.lokal") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            VaultSection(Icons.Filled.SyncDisabled, "Privasi Sinkronisasi & Pintasan") {
                VaultSwitch("Pisahkan Sandi dari Sinkronisasi Cloud", "Simpan brankas lokal saja meski bookmark disinkronkan", settings.disablePasswordSync) { c ->
                    onUpdateSettings { it.copy(disablePasswordSync = c) }
                }
                VaultSwitch("Pisahkan Kunci Master Sinkronisasi", "Gunakan kunci enkripsi berbeda dari akun cloud", settings.separateSyncMasterKey) { c ->
                    onUpdateSettings { it.copy(separateSyncMasterKey = c) }
                }
                VaultSwitch("Jembatan Ekstensi Lokal (KeePassXC/Bitwarden)", "Aktifkan kompatibilitas impor/ekspor desktop", settings.extensionBridgeEnabled) { c ->
                    onUpdateSettings { it.copy(extensionBridgeEnabled = c) }
                }
                Text(
                    "Pintasan Cepat: Ctrl+Shift+Y membuka pencarian brankas. Gunakan Tab, panah, dan Enter untuk navigasi keyboard.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun VaultSection(icon: ImageVector, title: String, content: @Composable () -> Unit) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            content()
        }
    }
}

@Composable
private fun VaultSwitch(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun VaultSlider(label: String, valueText: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(valueText, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
        }
        Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onChange, valueRange = range)
    }
}
