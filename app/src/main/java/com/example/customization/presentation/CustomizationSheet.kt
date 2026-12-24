package com.example.customization.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.customization.domain.AddressBarPosition
import com.example.customization.domain.BookmarksBarMode
import com.example.customization.domain.ClockFormatStyle
import com.example.customization.domain.CustomizationEngine
import com.example.customization.domain.CustomizationSettings
import com.example.customization.domain.IconPackStyle
import com.example.customization.domain.LayoutPreset
import com.example.customization.domain.LoadingBarStyle
import com.example.customization.domain.TabClosePosition
import com.example.customization.domain.TabShapeStyle
import com.example.customization.domain.ThemeGalleryItem
import com.example.customization.domain.ThemeMode
import com.example.customization.domain.ToastPosition
import com.example.customization.domain.UiDensity
import com.example.customization.domain.UiFontChoice
import com.example.customization.domain.WallpaperMode
import com.example.ui.theme.MonoFontFamily

@Composable
fun CustomizationSheetContent(
    state: CustomizationUiState,
    currentHost: String,
    onUpdateSettings: ((CustomizationSettings) -> CustomizationSettings) -> Unit,
    onApplyPreset: (LayoutPreset) -> Unit,
    onApplyGalleryTheme: (ThemeGalleryItem) -> Unit,
    onToggleDarkModeExclusion: (String) -> Unit,
    onExportJson: () -> Unit,
    onImportJson: (String) -> Boolean,
    onResetDefault: () -> Unit,
    onOpenWebPanels: () -> Unit
) {
    val s = state.settings
    var tabIdx by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var importBuffer by remember { mutableStateOf("") }
    var showImportBox by remember { mutableStateOf(false) }

    val tabs = listOf("Tema", "Tata Letak", "Tab Baru", "Galeri & CSS")
    val q = searchQuery.trim().lowercase()

    fun matches(label: String): Boolean = q.isEmpty() || label.lowercase().contains(q)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        // Header + Search (370)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Tema & Kustomisasi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(onClick = onResetDefault) {
                Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Reset", style = MaterialTheme.typography.labelMedium)
            }
        }

        Spacer(Modifier.height(8.dp))

        // Live UI Mini Preview Card (399)
        UiMiniPreviewCard(settings = s)

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Cari pengaturan tema, bilah, font, filter...") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(6.dp))

        TabRow(selectedTabIndex = tabIdx) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = tabIdx == idx,
                    onClick = { tabIdx = idx },
                    text = { Text(title, style = MaterialTheme.typography.labelMedium, maxLines = 1) }
                )
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 400.dp)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 10.dp)
        ) {
            when (tabIdx) {
                0 -> {
                    // 301–308: Theme mode & colors
                    if (matches("tema mode gelap terang oled terjadwal")) {
                        Text("Mode Tema", style = MaterialTheme.typography.labelLarge)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                ChoiceChipPill(
                                    label = mode.label,
                                    selected = s.themeMode == mode,
                                    onClick = { onUpdateSettings { it.copy(themeMode = mode) } }
                                )
                            }
                        }
                    }

                    if (s.themeMode == ThemeMode.SCHEDULED && matches("jadwal jam tema")) {
                        Text(
                            "Jadwal: Terang ${s.scheduleLightHour}:00 • Gelap ${s.scheduleDarkHour}:00",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Mulai Terang", style = MaterialTheme.typography.labelSmall)
                                Slider(
                                    value = s.scheduleLightHour.toFloat(),
                                    onValueChange = { v -> onUpdateSettings { it.copy(scheduleLightHour = v.toInt()) } },
                                    valueRange = 4f..10f
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Mulai Gelap", style = MaterialTheme.typography.labelSmall)
                                Slider(
                                    value = s.scheduleDarkHour.toFloat(),
                                    onValueChange = { v -> onUpdateSettings { it.copy(scheduleDarkHour = v.toInt()) } },
                                    valueRange = 16f..22f
                                )
                            }
                        }
                    }

                    if (matches("warna aksen palette")) {
                        Text("Warna Aksen Utama", style = MaterialTheme.typography.labelLarge)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            CustomizationEngine.ACCENT_PALETTE.forEach { (name, hex) ->
                                val selected = s.accentColorHex == hex
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color(hex))
                                        .border(
                                            if (selected) 2.5.dp else 1.dp,
                                            if (selected) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.25f),
                                            CircleShape
                                        )
                                        .clickable { onUpdateSettings { it.copy(accentColorHex = hex) } }
                                ) {
                                    if (selected) {
                                        Icon(Icons.Filled.Check, contentDescription = name, tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }

                    if (matches("material you warna dinamis wallpaper")) {
                        SettingSwitchRow("Warna Dinamis (Material You)", "Ambil palet dari wallpaper perangkat", s.dynamicMaterialYou) { v ->
                            onUpdateSettings { it.copy(dynamicMaterialYou = v) }
                        }
                    }
                    if (matches("warna situs dinamis theme color")) {
                        SettingSwitchRow("Warna Tema Situs Dinamis", "Bilah menyesuaikan warna situs aktif", s.dynamicWebsiteThemeColor) { v ->
                            onUpdateSettings { it.copy(dynamicWebsiteThemeColor = v) }
                        }
                    }
                    if (matches("force dark mode web gelap paksa")) {
                        SettingSwitchRow("Mode Gelap Paksa untuk Web", "Ubah situs terang menjadi gelap otomatis", s.forceDarkWebContent) { v ->
                            onUpdateSettings { it.copy(forceDarkWebContent = v) }
                        }
                        if (s.forceDarkWebContent && currentHost.isNotBlank()) {
                            val excluded = currentHost in s.darkModeExcludedHosts
                            OutlinedButton(
                                onClick = { onToggleDarkModeExclusion(currentHost) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (excluded) "Aktifkan Mode Gelap di $currentHost" else "Kecualikan $currentHost dari Mode Gelap")
                            }
                        }
                    }
                    if (matches("glassmorphism transparan mica acrylic")) {
                        SettingSwitchRow("Transparansi & Glassmorphism", "Efek kaca lembut pada bilah & menu", s.glassmorphismEnabled) { v ->
                            onUpdateSettings { it.copy(glassmorphismEnabled = v) }
                        }
                    }
                    if (matches("gradasi title bar bilah")) {
                        SettingSwitchRow("Gradasi Bilah Judul", "Latar belakang gradasi pada toolbar", s.gradientTitleBar) { v ->
                            onUpdateSettings { it.copy(gradientTitleBar = v) }
                        }
                    }
                    if (matches("kontras tinggi high contrast")) {
                        SettingSwitchRow("Mode Kontras Tinggi", "Pertegas batas garis dan keterbacaan teks", s.highContrastUi) { v ->
                            onUpdateSettings { it.copy(highContrastUi = v) }
                        }
                    }

                    HorizontalDivider()

                    // 378–380: Eye Comfort Filters
                    if (matches("filter cahaya biru night light sepia grayscale monokrom")) {
                        Text("Filter Kenyamanan Mata", style = MaterialTheme.typography.labelLarge)
                        Text("Filter Cahaya Biru (Night Light): ${s.blueLightFilterPercent}%", style = MaterialTheme.typography.labelSmall)
                        Slider(
                            value = s.blueLightFilterPercent.toFloat(),
                            onValueChange = { v -> onUpdateSettings { it.copy(blueLightFilterPercent = v.toInt()) } },
                            valueRange = 0f..60f
                        )
                        Text("Overlay Sepia Hangat: ${s.sepiaOverlayPercent}%", style = MaterialTheme.typography.labelSmall)
                        Slider(
                            value = s.sepiaOverlayPercent.toFloat(),
                            onValueChange = { v -> onUpdateSettings { it.copy(sepiaOverlayPercent = v.toInt()) } },
                            valueRange = 0f..50f
                        )
                        SettingSwitchRow("Mode Monokrom / Hitam-Putih", "Kurangi distraksi warna saat bekerja", s.monochromeMode) { v ->
                            onUpdateSettings { it.copy(monochromeMode = v) }
                        }
                    }
                }

                1 -> {
                    // 392: Layout Preset Switcher
                    if (matches("preset tata letak klasik modern minimalis power user")) {
                        Text("Preset Tata Letak Sekali Klik", style = MaterialTheme.typography.labelLarge)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            LayoutPreset.entries.forEach { preset ->
                                ChoiceChipPill(
                                    label = preset.label,
                                    selected = s.activePreset == preset,
                                    onClick = { onApplyPreset(preset) }
                                )
                            }
                        }
                    }

                    if (matches("kerapatan density compact touch")) {
                        Text("Kerapatan Antarmuka", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            UiDensity.entries.forEach { d ->
                                ChoiceChipPill(d.label, s.uiDensity == d) { onUpdateSettings { it.copy(uiDensity = d) } }
                            }
                        }
                    }

                    if (matches("posisi bilah alamat omnibox atas bawah")) {
                        Text("Posisi Bilah Alamat (Address Bar)", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AddressBarPosition.entries.forEach { pos ->
                                ChoiceChipPill(pos.label, s.addressBarPosition == pos) {
                                    onUpdateSettings { it.copy(addressBarPosition = pos) }
                                }
                            }
                        }
                    }

                    if (matches("bentuk sudut tab pill kapsul tajam melengkung")) {
                        Text("Bentuk Tab & Sudut", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TabShapeStyle.entries.forEach { sh ->
                                ChoiceChipPill(sh.label, s.tabShape == sh) {
                                    onUpdateSettings { it.copy(tabShape = sh, cornerRadiusDp = sh.cornerDp) }
                                }
                            }
                        }
                        Text("Radius Sudut Global: ${s.cornerRadiusDp}dp", style = MaterialTheme.typography.labelSmall)
                        Slider(
                            value = s.cornerRadiusDp.toFloat(),
                            onValueChange = { v -> onUpdateSettings { it.copy(cornerRadiusDp = v.toInt()) } },
                            valueRange = 0f..28f
                        )
                        Text("Tinggi Bilah Tab: ${s.customTabHeightDp}dp", style = MaterialTheme.typography.labelSmall)
                        Slider(
                            value = s.customTabHeightDp.toFloat(),
                            onValueChange = { v -> onUpdateSettings { it.copy(customTabHeightDp = v.toInt()) } },
                            valueRange = 28f..52f
                        )
                    }

                    if (matches("tombol tutup tab kanan kiri sembunyi")) {
                        Text("Posisi Tombol Tutup Tab (X)", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TabClosePosition.entries.forEach { cp ->
                                ChoiceChipPill(cp.label, s.tabClosePosition == cp) {
                                    onUpdateSettings { it.copy(tabClosePosition = cp) }
                                }
                            }
                        }
                    }

                    if (matches("font huruf ui ukuran")) {
                        Text("Gaya Huruf Antarmuka", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            UiFontChoice.entries.forEach { f ->
                                ChoiceChipPill(f.label, s.uiFontChoice == f) {
                                    onUpdateSettings { it.copy(uiFontChoice = f) }
                                }
                            }
                        }
                        Text("Skala Ukuran Teks UI: ${(s.uiFontScale * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                        Slider(
                            value = s.uiFontScale,
                            onValueChange = { v -> onUpdateSettings { it.copy(uiFontScale = v) } },
                            valueRange = 0.85f..1.25f
                        )
                    }

                    if (matches("paket ikon loading progress bar")) {
                        Text("Gaya Paket Ikon & Bilah Muat", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconPackStyle.entries.forEach { ip ->
                                ChoiceChipPill(ip.label, s.iconPack == ip) { onUpdateSettings { it.copy(iconPack = ip) } }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LoadingBarStyle.entries.forEach { lb ->
                                ChoiceChipPill(lb.label, s.loadingBarStyle == lb) { onUpdateSettings { it.copy(loadingBarStyle = lb) } }
                            }
                        }
                    }

                    if (matches("bookmark bar")) {
                        Text("Mode Bilah Bookmark", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            BookmarksBarMode.entries.forEach { bm ->
                                ChoiceChipPill(bm.label, s.bookmarksBarMode == bm) { onUpdateSettings { it.copy(bookmarksBarMode = bm) } }
                            }
                        }
                    }

                    if (matches("tombol toolbar fab zen fokus status bar")) {
                        SettingSwitchRow("Mode Zen / Fokus", "Sembunyikan semua bilah kecuali konten web", s.zenFocusMode) { v ->
                            onUpdateSettings { it.copy(zenFocusMode = v) }
                        }
                        SettingSwitchRow("Tombol Melayang (FAB)", "Akses cepat navigasi dengan satu ibu jari", s.showFab) { v ->
                            onUpdateSettings { it.copy(showFab = v) }
                        }
                        SettingSwitchRow("Bilah Status Bawah", "Tampilkan host, zoom, & % gulir", s.showStatusBar) { v ->
                            onUpdateSettings { it.copy(showStatusBar = v) }
                        }
                        SettingSwitchRow("Indikator Persentase Gulir", "Tampilkan posisi baca 0–100%", s.showScrollPercentIndicator) { v ->
                            onUpdateSettings { it.copy(showScrollPercentIndicator = v) }
                        }
                        SettingSwitchRow("Bilah Kemajuan Baca", "Garis tipis di atas artikel web", s.showReadingProgressBar) { v ->
                            onUpdateSettings { it.copy(showReadingProgressBar = v) }
                        }
                        SettingSwitchRow("Sembunyikan Toolbar saat Gulir", "Area baca lebih luas", s.autoHideToolbarOnScroll) { v ->
                            onUpdateSettings { it.copy(autoHideToolbarOnScroll = v) }
                        }
                        SettingSwitchRow("Sembunyikan Alamat di Tab Baru", "Hindari kotak pencarian ganda", s.hideAddressBarOnNewTab) { v ->
                            onUpdateSettings { it.copy(hideAddressBarOnNewTab = v) }
                        }
                        SettingSwitchRow("Tombol Command Palette di Toolbar", "Tampilkan ikon perintah cepat", s.showToolbarCommandButton) { v ->
                            onUpdateSettings { it.copy(showToolbarCommandButton = v) }
                        }
                        SettingSwitchRow("Tombol Shield di Toolbar", "Akses cepat pelindung privasi", s.showToolbarShieldButton) { v ->
                            onUpdateSettings { it.copy(showToolbarShieldButton = v) }
                        }
                        SettingSwitchRow("Sidebar Web Panel Melayang", "Buka panel web di atas konten", s.floatingSidebarMode) { v ->
                            onUpdateSettings { it.copy(floatingSidebarMode = v) }
                        }
                        OutlinedButton(onClick = onOpenWebPanels, modifier = Modifier.fillMaxWidth()) {
                            Text("Buka Sidebar Web Panels")
                        }
                    }

                    if (matches("tab pemisah favicon audio visualizer omnibox toast")) {
                        SettingSwitchRow("Garis Pemisah Antar Tab", "Tampilkan garis vertikal halus", s.showTabSeparators) { v ->
                            onUpdateSettings { it.copy(showTabSeparators = v) }
                        }
                        SettingSwitchRow("Sembunyikan Favicon Tab Pasif", "Tampilan minimalis pada tab latar belakang", s.hideFaviconOnInactiveTabs) { v ->
                            onUpdateSettings { it.copy(hideFaviconOnInactiveTabs = v) }
                        }
                        SettingSwitchRow("Visualizer Audio Mini di Tab", "Indikator suara aktif", s.showAudioVisualizer) { v ->
                            onUpdateSettings { it.copy(showAudioVisualizer = v) }
                        }
                        SettingSwitchRow("Teks Omnibox Rata Tengah", "Pusatkan URL saat tidak diedit", s.omniboxTextCentered) { v ->
                            onUpdateSettings { it.copy(omniboxTextCentered = v) }
                        }
                        Text("Posisi Notifikasi Toast", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ToastPosition.entries.forEach { tp ->
                                ChoiceChipPill(tp.label, s.toastPosition == tp) { onUpdateSettings { it.copy(toastPosition = tp) } }
                            }
                        }
                    }
                }

                2 -> {
                    // New Tab Page Customization (309–313, 328–329, 366–368)
                    if (matches("wallpaper latar belakang blur dim")) {
                        Text("Latar Belakang Tab Baru", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            WallpaperMode.entries.forEach { wm ->
                                ChoiceChipPill(wm.label, s.wallpaperMode == wm) { onUpdateSettings { it.copy(wallpaperMode = wm) } }
                            }
                        }
                        Text("Tingkat Blur Wallpaper: ${s.wallpaperBlurDp}dp", style = MaterialTheme.typography.labelSmall)
                        Slider(
                            value = s.wallpaperBlurDp.toFloat(),
                            onValueChange = { v -> onUpdateSettings { it.copy(wallpaperBlurDp = v.toInt()) } },
                            valueRange = 0f..20f
                        )
                        Text("Kegelapan (Dim) Wallpaper: ${s.wallpaperDimPercent}%", style = MaterialTheme.typography.labelSmall)
                        Slider(
                            value = s.wallpaperDimPercent.toFloat(),
                            onValueChange = { v -> onUpdateSettings { it.copy(wallpaperDimPercent = v.toInt()) } },
                            valueRange = 0f..70f
                        )
                    }

                    if (matches("minimalis widget pencarian speed dial kolom")) {
                        SettingSwitchRow("Mode Tab Baru Minimalis", "Tampilan fokus bersih", s.minimalistNewTabMode) { v ->
                            onUpdateSettings { it.copy(minimalistNewTabMode = v) }
                        }
                        SettingSwitchRow("Tampilkan Widget Tab Baru", "Ruang kerja, pintasan, antrean", s.showNewTabWidgets) { v ->
                            onUpdateSettings { it.copy(showNewTabWidgets = v) }
                        }
                        SettingSwitchRow("Kotak Pencarian di Tengah", "Tampilkan search bar di Tab Baru", s.showNewTabSearchBar) { v ->
                            onUpdateSettings { it.copy(showNewTabSearchBar = v) }
                        }
                        Text("Jumlah Kolom Speed Dial: ${s.speedDialColumns}", style = MaterialTheme.typography.labelSmall)
                        Slider(
                            value = s.speedDialColumns.toFloat(),
                            onValueChange = { v -> onUpdateSettings { it.copy(speedDialColumns = v.toInt()) } },
                            valueRange = 2f..6f,
                            steps = 3
                        )
                    }

                    if (matches("jam clock format sapaan greeting nama")) {
                        Text("Format Jam Tab Baru", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            ClockFormatStyle.entries.forEach { cf ->
                                ChoiceChipPill(cf.label, s.clockFormat == cf) { onUpdateSettings { it.copy(clockFormat = cf) } }
                            }
                        }
                        SettingSwitchRow("Zona Waktu Ganda", "Tampilkan UTC/WIB bersamaan", s.dualTimezoneEnabled) { v ->
                            onUpdateSettings { it.copy(dualTimezoneEnabled = v) }
                        }
                        SettingSwitchRow("Tampilkan Pesan Sapaan", "Sapaan dinamis pagi/siang/malam", s.showGreeting) { v ->
                            onUpdateSettings { it.copy(showGreeting = v) }
                        }
                        if (s.showGreeting) {
                            OutlinedTextField(
                                value = s.greetingName,
                                onValueChange = { name -> onUpdateSettings { it.copy(greetingName = name) } },
                                label = { Text("Nama Sapaan") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    if (matches("margin bingkai frameless ultrawide scrollbar")) {
                        Text("Margin Bingkai Konten: ${s.framelessMarginDp}dp", style = MaterialTheme.typography.labelSmall)
                        Slider(
                            value = s.framelessMarginDp.toFloat(),
                            onValueChange = { v -> onUpdateSettings { it.copy(framelessMarginDp = v.toInt()) } },
                            valueRange = 0f..12f
                        )
                        Text("Margin Layar Lebar: ${s.wideScreenMarginDp}px", style = MaterialTheme.typography.labelSmall)
                        Slider(
                            value = s.wideScreenMarginDp.toFloat(),
                            onValueChange = { v -> onUpdateSettings { it.copy(wideScreenMarginDp = v.toInt()) } },
                            valueRange = 0f..80f
                        )
                        SettingSwitchRow("Scrollbar Overlay Tipis", "Sesuaikan warna scrollbar dengan tema", s.customOverlayScrollbar) { v ->
                            onUpdateSettings { it.copy(customOverlayScrollbar = v) }
                        }
                        SettingSwitchRow("Cahaya Panel Split Screen Aktif", "Sorot panel yang sedang aktif", s.splitViewActiveGlow) { v ->
                            onUpdateSettings { it.copy(splitViewActiveGlow = v) }
                        }
                        SettingSwitchRow("Efek Suara Antarmuka (SFX)", "Bunyi ketuk lembut saat membuka tab", s.uiSoundEffectsEnabled) { v ->
                            onUpdateSettings { it.copy(uiSoundEffectsEnabled = v) }
                        }
                    }
                }

                3 -> {
                    // Theme Store / Gallery (338)
                    Text("Galeri Tema Kurasi (Satu Klik)", style = MaterialTheme.typography.labelLarge)
                    CustomizationEngine.THEME_GALLERY.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onApplyGalleryTheme(item) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(
                                                listOf(Color(item.accentColorHex), Color(item.accentColorHex).copy(alpha = 0.55f))
                                            )
                                        )
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, style = MaterialTheme.typography.titleSmall)
                                    Text(item.oledNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text(item.themeMode.label, style = MaterialTheme.typography.labelSmall, color = Color(item.accentColorHex))
                            }
                        }
                    }

                    HorizontalDivider()

                    // Custom CSS Injection (325–326)
                    Text("CSS Kustom Halaman Web (userContent.css)", style = MaterialTheme.typography.labelLarge)
                    OutlinedTextField(
                        value = s.userContentCss,
                        onValueChange = { css -> onUpdateSettings { it.copy(userContentCss = css) } },
                        placeholder = { Text("body { line-height: 1.7; }") },
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )

                    HorizontalDivider()

                    // Export & Import JSON (340, 400)
                    Text("Ekspor & Impor Tema (JSON)", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onExportJson, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Salin JSON")
                        }
                        OutlinedButton(onClick = { showImportBox = !showImportBox }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Impor JSON")
                        }
                    }
                    if (showImportBox) {
                        OutlinedTextField(
                            value = importBuffer,
                            onValueChange = { importBuffer = it },
                            placeholder = { Text("Tempel JSON konfigurasi tema di sini...") },
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                if (onImportJson(importBuffer)) {
                                    showImportBox = false
                                    importBuffer = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Terapkan Konfigurasi") }
                    }
                }
            }
        }
    }
}

@Composable
private fun UiMiniPreviewCard(settings: CustomizationSettings) {
    val accent = Color(settings.accentColorHex)
    val bg = when (settings.themeMode) {
        ThemeMode.OLED -> Color.Black
        ThemeMode.LIGHT -> Color(0xFFF4F7FB)
        else -> Color(0xFF0F1624)
    }
    val barBg = if (settings.gradientTitleBar) {
        Brush.horizontalGradient(listOf(accent.copy(alpha = 0.28f), bg))
    } else {
        Brush.horizontalGradient(listOf(bg, bg))
    }
    val shape = RoundedCornerShape(settings.cornerRadiusDp.coerceIn(4, 24).dp)

    Surface(
        shape = shape,
        color = bg,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accent.copy(alpha = 0.55f), shape)
    ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            val barBlock: @Composable () -> Unit = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(settings.tabShape.cornerDp.dp))
                        .background(barBg)
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(accent))
                    Box(modifier = Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)).background(accent.copy(alpha = 0.35f)))
                    Box(modifier = Modifier.width(18.dp).height(8.dp).clip(RoundedCornerShape(4.dp)).background(accent.copy(alpha = 0.7f)))
                }
            }
            if (settings.addressBarPosition == AddressBarPosition.TOP) barBlock()
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                repeat(3) { i ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(10.dp)
                            .clip(RoundedCornerShape(settings.tabShape.cornerDp.dp))
                            .background(if (i == 0) accent.copy(alpha = 0.75f) else Color.Gray.copy(alpha = 0.25f))
                    )
                }
            }
            if (settings.addressBarPosition == AddressBarPosition.BOTTOM) barBlock()
        }
    }
}

@Composable
private fun ChoiceChipPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
        )
    }
}

@Composable
private fun SettingSwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
