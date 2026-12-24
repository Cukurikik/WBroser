package com.example.tabs.presentation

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import com.example.data.RecentlyClosedTab
import com.example.tabs.domain.CloseButtonVisibility
import com.example.tabs.domain.CloseFocusRedirect
import com.example.tabs.domain.DoubleClickTabAction
import com.example.tabs.domain.NewTabPlacement
import com.example.tabs.domain.PowerTabEngine
import com.example.tabs.domain.PowerTabUiState
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PowerTabBehaviorPanel(
    powerState: PowerTabUiState,
    recentlyClosed: List<RecentlyClosedTab>,
    viewModel: PowerTabViewModel,
    onReopenClosedTab: (RecentlyClosedTab) -> Unit,
    onClearRecentlyClosed: () -> Unit
) {
    val s = powerState.settings
    var newAwakeDomain by remember { mutableStateOf("") }
    var closedSearch by remember { mutableStateOf("") }
    var sampleTitleInput by remember { mutableStateOf("(99+) Kotak Masuk - Kerja") }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // 1. Focus & Close Guard
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(12.dp)) {
                Text("Perilaku Penutupan & Fokus Tab", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("Arah Fokus Setelah Menutup Tab:", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CloseFocusRedirect.entries.forEach { dir ->
                        FilterChip(
                            selected = s.closeFocusRedirect == dir,
                            onClick = { viewModel.updateSettings { it.copy(closeFocusRedirect = dir) } },
                            label = { Text(dir.label) }
                        )
                    }
                }
                BehaviorSwitch("Cegah Menutup Tab Terakhir", "Tetap tampilkan Tab Baru kosong saat tab terakhir ditutup", s.preventClosingLastTab) { v ->
                    viewModel.updateSettings { it.copy(preventClosingLastTab = v) }
                }
                BehaviorSwitch("Konfirmasi Sebelum Menutup Tab Disematkan", "Tampilkan dialog konfirmasi saat menutup tab penting yang disematkan", s.confirmClosingPinnedTab) { v ->
                    viewModel.updateSettings { it.copy(confirmClosingPinnedTab = v) }
                }
                BehaviorSwitch("Cegah Tab Duplikat Otomatis", "Alihkan langsung ke tab yang sudah membuka URL serupa", s.preventDuplicateTabs) { v ->
                    viewModel.updateSettings { it.copy(preventDuplicateTabs = v) }
                }
                Text("Konfirmasi Tutup Banyak Tab (batas: ${s.confirmCloseMultipleThreshold} tab)", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = s.confirmCloseMultipleThreshold.toFloat(),
                    onValueChange = { v -> viewModel.updateSettings { it.copy(confirmCloseMultipleThreshold = v.roundToInt()) } },
                    valueRange = 2f..30f
                )
            }
        }

        // 2. Grouping, Tree & Stack Rules
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(12.dp)) {
                Text("Grup, Tumpukan (Stack) & Pohon Tab", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                BehaviorSwitch("Auto-Group berdasarkan Opener", "Taruh tab anak langsung di grup induknya", s.autoGroupByOpener) { v ->
                    viewModel.updateSettings { it.copy(autoGroupByOpener = v) }
                }
                BehaviorSwitch("Otomatis Lipat Grup Tab Lain", "Lipat grup lain saat Anda membuka satu grup tab", s.tabGroupAutoCollapseOthers) { v ->
                    viewModel.updateSettings { it.copy(tabGroupAutoCollapseOthers = v) }
                }
                BehaviorSwitch("Mode Akordeon Tumpukan Tab", "Perluas tab aktif dan ciutkan tab lain dalam tumpukan", s.stackAccordionMode) { v ->
                    viewModel.updateSettings { it.copy(stackAccordionMode = v) }
                }
                BehaviorSwitch("Bilah Tumpukan Dua Tingkat", "Tampilkan baris kedua khusus isi tumpukan tab aktif", s.twoLevelStackBar) { v ->
                    viewModel.updateSettings { it.copy(twoLevelStackBar = v) }
                }
                BehaviorSwitch("Tidurkan Ruang Kerja Pasif Otomatis", "Hemat RAM dengan menidurkan tab di ruang kerja yang ditinggalkan", s.workspaceAutoHibernation) { v ->
                    viewModel.updateSettings { it.copy(workspaceAutoHibernation = v) }
                }
                BehaviorSwitch("Ratakan Hierarki Pohon Tab (Flatten)", "Tampilkan pohon tab sebagai daftar linear satu tingkat", s.treeFlattenMode) { v ->
                    viewModel.updateSettings { it.copy(treeFlattenMode = v) }
                }
                Text("Batas Kedalaman Geseran Pohon Tab (${s.treeMaxDepth} tingkat)", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = s.treeMaxDepth.toFloat(),
                    onValueChange = { v -> viewModel.updateSettings { it.copy(treeMaxDepth = v.roundToInt()) } },
                    valueRange = 1f..6f
                )
            }
        }

        // 3. Visual Strip & Mouse/Touch Interactions
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(12.dp)) {
                Text("Bilah Tab, Lebar, Gestur & Indikator", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("Posisi Tab Baru:", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NewTabPlacement.entries.forEach { p ->
                        FilterChip(
                            selected = s.newTabPlacement == p,
                            onClick = { viewModel.updateSettings { it.copy(newTabPlacement = p) } },
                            label = { Text(p.label) }
                        )
                    }
                }
                Text("Aksi Klik Ganda pada Judul Tab:", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DoubleClickTabAction.entries.forEach { act ->
                        FilterChip(
                            selected = s.doubleClickTabAction == act,
                            onClick = { viewModel.updateSettings { it.copy(doubleClickTabAction = act) } },
                            label = { Text(act.label) }
                        )
                    }
                }
                Text("Visibilitas Tombol Tutup (X):", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CloseButtonVisibility.entries.forEach { rule ->
                        FilterChip(
                            selected = s.closeButtonVisibility == rule,
                            onClick = { viewModel.updateSettings { it.copy(closeButtonVisibility = rule) } },
                            label = { Text(rule.label) }
                        )
                    }
                }

                Text("Lebar Minimum Tab: ${s.minTabWidthDp} dp", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = s.minTabWidthDp.toFloat(),
                    onValueChange = { v -> viewModel.updateSettings { it.copy(minTabWidthDp = v.roundToInt().coerceAtMost(it.maxTabWidthDp)) } },
                    valueRange = 56f..160f
                )
                Text("Lebar Maksimum Tab: ${s.maxTabWidthDp} dp", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = s.maxTabWidthDp.toFloat(),
                    onValueChange = { v -> viewModel.updateSettings { it.copy(maxTabWidthDp = v.roundToInt().coerceAtLeast(it.minTabWidthDp)) } },
                    valueRange = 120f..320f
                )
                Text("Jeda Pratinjau Hover: ${s.hoverDelayMs} ms", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = s.hoverDelayMs.toFloat(),
                    onValueChange = { v -> viewModel.updateSettings { it.copy(hoverDelayMs = v.roundToInt()) } },
                    valueRange = 0f..1200f
                )

                BehaviorSwitch("Border Tab Aktif Kontras Tinggi", "Garis tepi tegas pada tab yang aktif", s.highContrastActiveBorder) { v ->
                    viewModel.updateSettings { it.copy(highContrastActiveBorder = v) }
                }
                BehaviorSwitch("Penghitung Tab Meluap (+N)", "Tampilkan jumlah tab tersembunyi di ujung bilah tab", s.showOverflowCounter) { v ->
                    viewModel.updateSettings { it.copy(showOverflowCounter = v) }
                }
                BehaviorSwitch("Indikator Usia & Beku Tab", "Redupkan tab lama dan tampilkan ikon beku pada tab tidur", s.showTabAgeIndicator && s.showFreezeIcon) { v ->
                    viewModel.updateSettings { it.copy(showTabAgeIndicator = v, showFreezeIcon = v) }
                }
                BehaviorSwitch("Indikator Tab Belum Dibaca & Selesai Muat", "Tandai tab latar belakang yang belum pernah dilihat", s.showUnreadIndicator && s.showLoadCompletePulse) { v ->
                    viewModel.updateSettings { it.copy(showUnreadIndicator = v, showLoadCompletePulse = v) }
                }
                BehaviorSwitch("Fokus Otomatis Bilah Alamat di Tab Baru", "Langsung fokus omnibox setiap tab baru dibuka", s.emptyNewTabAutoFocusAddress) { v ->
                    viewModel.updateSettings { it.copy(emptyNewTabAutoFocusAddress = v) }
                }
                BehaviorSwitch("Kunci Urutan Bilah Tab (Touch Lock)", "Cegah tab terseret tidak sengaja pada layar sentuh", s.tabBarLockMode) { v ->
                    viewModel.updateSettings { it.copy(tabBarLockMode = v) }
                }
                BehaviorSwitch("Ctrl+Tab Hanya di Grup Tab Aktif", "Batasi perputaran pintasan tab di dalam grup saat ini", s.cycleOnlyWithinActiveGroup) { v ->
                    viewModel.updateSettings { it.copy(cycleOnlyWithinActiveGroup = v) }
                }
                BehaviorSwitch("Auto-Scroll Bilah ke Tab Aktif", "Pastikan tab aktif selalu terlihat di bilah gulir", s.autoScrollToActiveTab) { v ->
                    viewModel.updateSettings { it.copy(autoScrollToActiveTab = v) }
                }
                BehaviorSwitch("Balik Arah Roda Gulir Bilah Tab", "Balik arah perpindahan tab saat menggulir di bilah tab", s.invertTabScrollWheel) { v ->
                    viewModel.updateSettings { it.copy(invertTabScrollWheel = v) }
                }
                BehaviorSwitch("Matikan Animasi Pratinjau Tab", "Tampilkan kotak pratinjau tanpa transisi pudar", s.disablePreviewAnimation) { v ->
                    viewModel.updateSettings { it.copy(disablePreviewAnimation = v) }
                }
            }
        }

        // 4. Regex Title Masking & Keep Awake Whitelist
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(12.dp)) {
                Text("Masking Judul Tab (Regex) & Anti-Tidur", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = s.titleMaskRegex,
                    onValueChange = { v -> viewModel.updateSettings { it.copy(titleMaskRegex = v) } },
                    label = { Text("Pola Regex Judul (mis. \\(\\d+\\+?\\)\\s*)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = sampleTitleInput,
                    onValueChange = { sampleTitleInput = it },
                    label = { Text("Uji Sampel Judul") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Hasil Masking: ${PowerTabEngine.applyTitleMask(sampleTitleInput, s.titleMaskRegex, s.titleMaskReplacement)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                HorizontalDivider()
                Text("Daftar Putih Domain Anti-Tidur (Selalu Aktif):", style = MaterialTheme.typography.labelMedium)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newAwakeDomain,
                        onValueChange = { newAwakeDomain = it },
                        label = { Text("Tambah domain (mis. grafana.internal)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = {
                        viewModel.toggleAwakeWhitelistDomain(newAwakeDomain, add = true)
                        newAwakeDomain = ""
                    }) {
                        Icon(Icons.Filled.Add, contentDescription = "Tambah domain anti-tidur")
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    s.awakeWhitelistDomains.forEach { d ->
                        FilterChip(
                            selected = true,
                            onClick = { viewModel.toggleAwakeWhitelistDomain(d, add = false) },
                            label = { Text("$d ×") }
                        )
                    }
                }
            }
        }

        // 5. JS Window & Popup Script Protection
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(12.dp)) {
                Text("Keamanan Skrip Jendela, Popup & Audio", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                BehaviorSwitch("Kunci Ukuran & Posisi Jendela", "Blokir resizeTo / moveTo oleh JavaScript", s.lockWindowSizePositionJs) { v ->
                    viewModel.updateSettings { it.copy(lockWindowSizePositionJs = v) }
                }
                BehaviorSwitch("Blokir window.close() oleh Skrip", "Cegah halaman menutup tab yang tidak dibuka skrip", s.disableWindowCloseByScript) { v ->
                    viewModel.updateSettings { it.copy(disableWindowCloseByScript = v) }
                }
                BehaviorSwitch("Paksa Jendela Popup Jadi Tab Biasa", "Ubah popup iklan menjadi tab reguler", s.forcePopupLinksIntoTabs) { v ->
                    viewModel.updateSettings { it.copy(forcePopupLinksIntoTabs = v) }
                }
                BehaviorSwitch("Pengecualian Popup Login OAuth / SSO", "Tetap izinkan popup kecil untuk gerbang login & pembayaran", s.allowAuthPopupExceptions) { v ->
                    viewModel.updateSettings { it.copy(allowAuthPopupExceptions = v) }
                }
                BehaviorSwitch("Pertahankan Status Bisu Tab (Sticky Mute)", "Tab tetap bisu meski halaman dimuat ulang atau berpindah URL", s.stickyTabAudioMute) { v ->
                    viewModel.updateSettings { it.copy(stickyTabAudioMute = v) }
                }
            }
        }

        // 6. Recently Closed Limit, Search & Clear
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(12.dp)) {
                Text("Riwayat Tab Tertutup & Pemulihan Spesifik", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("Batas Antrean Tab Tertutup: ${s.recentlyClosedMaxLimit} tab", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = s.recentlyClosedMaxLimit.toFloat(),
                    onValueChange = { v -> viewModel.updateSettings { it.copy(recentlyClosedMaxLimit = v.roundToInt()) } },
                    valueRange = 25f..200f
                )
                OutlinedTextField(
                    value = closedSearch,
                    onValueChange = { closedSearch = it },
                    label = { Text("Cari judul/URL tab yang baru ditutup") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                val matchedClosed = recentlyClosed.filter {
                    closedSearch.isBlank() || it.title.contains(closedSearch, true) || it.url.contains(closedSearch, true)
                }.take(8)
                matchedClosed.forEach { item ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(item.url, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        TextButton(onClick = { onReopenClosedTab(item) }) {
                            Icon(Icons.Filled.Restore, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Buka")
                        }
                    }
                }
                OutlinedButton(
                    onClick = onClearRecentlyClosed,
                    enabled = recentlyClosed.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Bersihkan Daftar Tab Tertutup (${recentlyClosed.size})")
                }
            }
        }

        // 7. Keyboard Shortcuts Reference
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(12.dp)) {
                Text("Pintasan Keyboard Power-User Aktif", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("• Ctrl+1 s.d. Ctrl+8: Lompat ke tab urutan 1–8", style = MaterialTheme.typography.bodySmall)
                Text("• Ctrl+9: Lompat langsung ke tab paling akhir", style = MaterialTheme.typography.bodySmall)
                Text("• Ctrl+Tab: Putar tab aktif (atau hanya dalam grup aktif)", style = MaterialTheme.typography.bodySmall)
                Text("• Alt+Panah Kiri / Kanan: Pindah Ruang Kerja Sebelumnya / Berikutnya", style = MaterialTheme.typography.bodySmall)
                Text("• Ctrl+Shift+M: Bisukan seluruh audio di semua tab sekaligus", style = MaterialTheme.typography.bodySmall)
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun BehaviorSwitch(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
