package com.example.mobilepro.presentation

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mobilepro.domain.BottomToolbarItem
import com.example.mobilepro.domain.MobileProSettings
import com.example.mobilepro.domain.TabOrientationLock
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MobileGesturesDisplayPanel(
    settings: MobileProSettings,
    currentHost: String,
    siteDesktopOverrides: Map<String, Boolean>,
    onUpdateSettings: ((MobileProSettings) -> MobileProSettings) -> Unit,
    onToggleBottomItem: (BottomToolbarItem) -> Unit,
    onSetSiteDesktop: (String, Boolean) -> Unit,
    onResetSiteDesktop: (String) -> Unit,
    onApplyMobileJs: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("mobile_gestures_display_list"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            MobileCard(Icons.Filled.Gesture, "Bilah Alamat & Gestur Sentuh") {
                MobileSwitch("Bilah Alamat di Bawah", "Mudah dijangkau ibu jari satu tangan", settings.bottomAddressBar) { c ->
                    onUpdateSettings { it.copy(bottomAddressBar = c) }
                }
                MobileSwitch("Geser Bilah Alamat untuk Pindah Tab", "Sapuan kiri/kanan berpindah tab langsung", settings.swipeAddressBarTabs) { c ->
                    onUpdateSettings { it.copy(swipeAddressBarTabs = c) }
                }
                MobileSwitch("Tarik Bawah Bilah Alamat untuk Kisi Tab", "Buka pratinjau semua tab dengan cepat", settings.pullDownAddressTabGrid) { c ->
                    onUpdateSettings { it.copy(pullDownAddressTabGrid = c) }
                }
                MobileSwitch("Tarik untuk Muat Ulang (Pull-to-Refresh)", "Segarkan halaman dari puncak layar", settings.pullToRefreshEnabled) { c ->
                    onUpdateSettings { it.copy(pullToRefreshEnabled = c) }
                }
                if (settings.pullToRefreshEnabled) {
                    MobileSlider("Jarak Tarik Minimum", "${settings.pullToRefreshMinDp} dp", settings.pullToRefreshMinDp.toFloat(), 64f..180f) { v ->
                        onUpdateSettings { it.copy(pullToRefreshMinDp = v.roundToInt()) }
                    }
                }
                MobileSwitch("Gelembung Navigasi Melayang", "Tombol cepat kembali, maju, tab baru & QR", settings.floatingNavBubbleEnabled) { c ->
                    onUpdateSettings { it.copy(floatingNavBubbleEnabled = c) }
                }
                MobileSwitch("Pratinjau Geser Tepi Kembali/Maju", "Geser tepi layar untuk navigasi riwayat", settings.edgeSwipeBackForwardPreview) { c ->
                    onUpdateSettings { it.copy(edgeSwipeBackForwardPreview = c) }
                }
                MobileSwitch("Konfirmasi Getar Halus (Haptic)", "Umpan balik sentuhan pada aksi tab/menu", settings.hapticTapConfirmation) { c ->
                    onUpdateSettings { it.copy(hapticTapConfirmation = c) }
                }
                MobileSwitch("Gulir dengan Tombol Volume", "Gunakan tombol volume untuk membaca artikel", settings.volumeButtonScrolling) { c ->
                    onUpdateSettings { it.copy(volumeButtonScrolling = c) }
                }
                MobileSwitch("Nonaktifkan Gulir Volume Saat Media Aktif", "Kembalikan kontrol suara otomatis saat menonton", settings.disableVolumeScrollInMedia) { c ->
                    onUpdateSettings { it.copy(disableVolumeScrollInMedia = c) }
                }
                MobileSwitch("Konfirmasi Keluar dengan Back Dua Kali", "Cegah browser tertutup tidak sengaja", settings.confirmExitDoubleBack) { c ->
                    onUpdateSettings { it.copy(confirmExitDoubleBack = c) }
                }
                MobileSwitch("Baris Akhiran Domain (.com, .id, .org)", "Pintasan cepat di atas keyboard virtual", settings.domainSuffixRowEnabled) { c ->
                    onUpdateSettings { it.copy(domainSuffixRowEnabled = c) }
                }
                MobileSwitch("Matikan Autocorrect pada URL", "Hindari salah koreksi saat mengetik alamat", settings.urlAutocorrectDisabled) { c ->
                    onUpdateSettings { it.copy(urlAutocorrectDisabled = c) }
                }
            }
        }

        item {
            MobileCard(Icons.Filled.ViewCarousel, "Toolbar Bawah & Ukuran Teks") {
                MobileSwitch("Sembunyikan Bilah Saat Menggulir", "Perluas ruang baca pada layar kecil", settings.bottomToolbarAutoHide) { c ->
                    onUpdateSettings { it.copy(bottomToolbarAutoHide = c, permanentToolbarMode = if (c) false else it.permanentToolbarMode) }
                }
                MobileSwitch("Toolbar Permanen", "Jaga bilah navigasi selalu terlihat", settings.permanentToolbarMode) { c ->
                    onUpdateSettings { it.copy(permanentToolbarMode = c, bottomToolbarAutoHide = if (c) false else it.bottomToolbarAutoHide) }
                }
                MobileSwitch("Bilah Tab Split Adaptif (Tablet/Lipat)", "Tampilkan tab horizontal saat layar lebar", settings.adaptiveTabletSplitTabBar) { c ->
                    onUpdateSettings { it.copy(adaptiveTabletSplitTabBar = c) }
                }
                Text("Ikon Toolbar Bawah", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BottomToolbarItem.entries.forEach { item ->
                        FilterChip(
                            selected = item in settings.enabledBottomItems,
                            onClick = { onToggleBottomItem(item) },
                            label = { Text(item.label) }
                        )
                    }
                }
                MobileSlider("Zoom Teks Cepat", "${settings.quickFontZoomPercent}%", settings.quickFontZoomPercent.toFloat(), 50f..200f) { v ->
                    onUpdateSettings { it.copy(quickFontZoomPercent = v.roundToInt()) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onUpdateSettings { it.copy(quickFontZoomPercent = 100) } }, modifier = Modifier.weight(1f)) {
                        Text("Reset 100%")
                    }
                    Button(onClick = onApplyMobileJs, modifier = Modifier.weight(1f).testTag("mobile_apply_zoom_btn")) {
                        Text("Terapkan")
                    }
                }
            }
        }

        item {
            MobileCard(Icons.Filled.DesktopWindows, "Tampilan Desktop, Viewport & Rotasi") {
                MobileSwitch("Paksa Aktifkan Pinch-to-Zoom", "Izinkan cubit perbesar walau dikunci situs", settings.forcePinchToZoom) { c ->
                    onUpdateSettings { it.copy(forcePinchToZoom = c) }
                }
                MobileSwitch("Ketuk Ganda Zoom Pintar", "Perbesar paragraf tepat selebar layar ponsel", settings.doubleTapSmartZoom) { c ->
                    onUpdateSettings { it.copy(doubleTapSmartZoom = c) }
                }
                MobileSwitch("Mode Situs Desktop Bawaan", "Minta versi desktop untuk semua situs", settings.globalDesktopDefault) { c ->
                    onUpdateSettings { it.copy(globalDesktopDefault = c) }
                }
                if (currentHost.isNotBlank()) {
                    val isDesk = siteDesktopOverrides[currentHost.lowercase()] ?: settings.globalDesktopDefault
                    Text("Situs aktif: $currentHost (${if (isDesk) "Desktop" else "Seluler"})", style = MaterialTheme.typography.bodySmall)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onSetSiteDesktop(currentHost, false) }, modifier = Modifier.weight(1f)) { Text("Seluler") }
                        OutlinedButton(onClick = { onSetSiteDesktop(currentHost, true) }, modifier = Modifier.weight(1f)) { Text("Desktop") }
                        OutlinedButton(onClick = { onResetSiteDesktop(currentHost) }, modifier = Modifier.weight(1f)) { Text("Reset") }
                    }
                }
                MobileSwitch("Viewport Virtual Kustom", "Tampilkan lebar desktop utuh di tablet", settings.enableViewportSpoofing) { c ->
                    onUpdateSettings { it.copy(enableViewportSpoofing = c) }
                }
                if (settings.enableViewportSpoofing) {
                    MobileSlider("Lebar Viewport", "${settings.viewportSpoofWidthPx} px", settings.viewportSpoofWidthPx.toFloat(), 720f..1920f) { v ->
                        onUpdateSettings { it.copy(viewportSpoofWidthPx = v.roundToInt()) }
                    }
                }
                MobileSwitch("Sadar Lipatan Layar (Foldable)", "Sesuaikan split screen pada engsel perangkat", settings.foldableHingeAware) { c ->
                    onUpdateSettings { it.copy(foldableHingeAware = c) }
                }
                Text("Kunci Orientasi Tab Aktif", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TabOrientationLock.entries.forEach { lock ->
                        FilterChip(
                            selected = settings.tabOrientationLock == lock,
                            onClick = { onUpdateSettings { it.copy(tabOrientationLock = lock) } },
                            label = { Text(lock.label) }
                        )
                    }
                }
            }
        }

        item {
            MobileCard(Icons.Filled.OndemandVideo, "Kontrol Video Sentuh") {
                MobileSwitch("Putar Otomatis Lanskap Saat Layar Penuh", "Sesuaikan orientasi saat membuka video penuh", settings.autoRotateVideoFullscreen) { c ->
                    onUpdateSettings { it.copy(autoRotateVideoFullscreen = c) }
                }
                MobileSwitch("Geser Kiri/Kanan Kecerahan & Volume", "Atur terang dan suara langsung di video", settings.videoSwipeBrightnessVolume) { c ->
                    onUpdateSettings { it.copy(videoSwipeBrightnessVolume = c) }
                }
                MobileSwitch("Tahan Lama untuk Kecepatan 2x", "Percepat pemutaran sementara saat disentuh", settings.videoLongPress2xSpeed) { c ->
                    onUpdateSettings { it.copy(videoLongPress2xSpeed = c) }
                }
                MobileSlider("Lompatan Ketuk Ganda Video", "${settings.videoDoubleTapSeekSec} detik", settings.videoDoubleTapSeekSec.toFloat(), 5f..30f) { v ->
                    onUpdateSettings { it.copy(videoDoubleTapSeekSec = v.roundToInt()) }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
internal fun MobileCard(icon: ImageVector, title: String, content: @Composable () -> Unit) {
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
internal fun MobileSwitch(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
internal fun MobileSlider(label: String, valueText: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(valueText, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
        }
        Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onChange, valueRange = range)
    }
}
