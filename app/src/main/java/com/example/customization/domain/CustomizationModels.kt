package com.example.customization.domain

import java.util.UUID

enum class ThemeMode(val label: String) {
    SYSTEM("Sistem"),
    LIGHT("Terang"),
    DARK("Gelap"),
    OLED("OLED Hitam"),
    SCHEDULED("Terjadwal")
}

enum class UiDensity(val label: String, val scaleFactor: Float) {
    COMPACT("Padat", 0.85f),
    NORMAL("Normal", 1.0f),
    TOUCH("Lega / Sentuh", 1.18f)
}

enum class AddressBarPosition(val label: String) {
    TOP("Atas"),
    BOTTOM("Bawah")
}

enum class TabShapeStyle(val label: String, val cornerDp: Int) {
    ROUNDED("Melengkung", 12),
    SHARP("Kotak Tajam", 2),
    PILL("Kapsul", 24)
}

enum class TabClosePosition(val label: String) {
    RIGHT("Kanan"),
    LEFT("Kiri"),
    HIDDEN("Sembunyi")
}

enum class UiFontChoice(val label: String) {
    PLUS_JAKARTA("Jakarta"),
    SPACE_GROTESK("Grotesk"),
    JETBRAINS_MONO("Mono")
}

enum class LoadingBarStyle(val label: String) {
    LINE("Garis Tipis"),
    TAB_FILL("Isi Tab"),
    SPINNER("Putaran")
}

enum class BookmarksBarMode(val label: String) {
    AUTO_HIDE("Hanya Tab Baru"),
    ICON_ONLY("Ikon Saja"),
    CENTERED("Rata Tengah"),
    MULTI_ROW("Multi-Baris")
}

enum class ClockFormatStyle(val label: String) {
    DIGITAL_24("Digital 24 Jam"),
    DIGITAL_12("Digital 12 Jam"),
    ANALOG("Analog Minimalis")
}

enum class ToastPosition(val label: String) {
    BOTTOM("Bawah"),
    TOP("Atas")
}

enum class IconPackStyle(val label: String) {
    STANDARD("Standar"),
    OUTLINED("Garis Tipis"),
    ROUNDED("Membulat")
}

enum class LayoutPreset(val label: String, val summary: String) {
    CLASSIC("Klasik", "Bilah atas standar, panel lengkap"),
    MODERN("Modern", "Glassmorphism, kapsul, bilah bawah"),
    MINIMALIST("Minimalis", "Sederhana, fokus tinggi, tab rapi"),
    POWER_USER("Power User", "Padat, status bar, sidebar & pintasan")
}

enum class WallpaperMode(val label: String) {
    DEFAULT_ART("Bawaan HD"),
    DAILY("Ganti Harian"),
    GRADIENT("Gradasi Kustom"),
    MINIMAL_SOLID("Polos Fokus")
}

data class WebPanelItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val url: String,
    val badge: String
)

data class ThemeGalleryItem(
    val id: String,
    val name: String,
    val author: String,
    val themeMode: ThemeMode,
    val accentColorHex: Long,
    val glassmorphismEnabled: Boolean,
    val tabShape: TabShapeStyle,
    val cornerRadiusDp: Int,
    val gradientTitleBar: Boolean,
    val oledNote: String
)

data class CustomizationSettings(
    // 301–308: Theme & Appearance
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val scheduleLightHour: Int = 6,
    val scheduleDarkHour: Int = 18,
    val accentColorHex: Long = 0xFF2563EBL,
    val dynamicWebsiteThemeColor: Boolean = true,
    val dynamicMaterialYou: Boolean = false,
    val forceDarkWebContent: Boolean = false,
    val darkModeExcludedHosts: Set<String> = emptySet(),
    val glassmorphismEnabled: Boolean = false,
    val highContrastUi: Boolean = false,
    val gradientTitleBar: Boolean = false,

    // 309–313, 328–329, 366–368: New Tab Customization
    val wallpaperMode: WallpaperMode = WallpaperMode.DEFAULT_ART,
    val wallpaperBlurDp: Int = 0,
    val wallpaperDimPercent: Int = 15,
    val showNewTabWidgets: Boolean = true,
    val showNewTabSearchBar: Boolean = true,
    val minimalistNewTabMode: Boolean = false,
    val speedDialColumns: Int = 4,
    val clockFormat: ClockFormatStyle = ClockFormatStyle.DIGITAL_24,
    val dualTimezoneEnabled: Boolean = false,
    val showGreeting: Boolean = true,
    val greetingName: String = "Pengguna",

    // 314–324, 330, 355–357, 363–364, 381–384: Layout, Bars & Tabs
    val uiDensity: UiDensity = UiDensity.NORMAL,
    val addressBarPosition: AddressBarPosition = AddressBarPosition.TOP,
    val hideAddressBarOnNewTab: Boolean = false,
    val autoHideToolbarOnScroll: Boolean = false,
    val zenFocusMode: Boolean = false,
    val floatingSidebarMode: Boolean = true,
    val showStatusBar: Boolean = false,
    val showReadingProgressBar: Boolean = true,
    val showScrollPercentIndicator: Boolean = false,
    val customTabHeightDp: Int = 36,
    val tabShape: TabShapeStyle = TabShapeStyle.ROUNDED,
    val tabClosePosition: TabClosePosition = TabClosePosition.RIGHT,
    val tabTitleCentered: Boolean = false,
    val showTabSeparators: Boolean = true,
    val hideFaviconOnInactiveTabs: Boolean = false,
    val showAudioVisualizer: Boolean = true,
    val cornerRadiusDp: Int = 16,
    val framelessMarginDp: Int = 0,
    val wideScreenMarginDp: Int = 0,
    val omniboxTextCentered: Boolean = false,
    val compactSuggestionCount: Int = 6,
    val omniboxVisualCategories: Boolean = true,
    val bookmarksBarMode: BookmarksBarMode = BookmarksBarMode.AUTO_HIDE,

    // 323–327, 335–337, 351–354, 358–359, 375, 378–380, 387–388: Styling, Filters, Controls
    val uiFontChoice: UiFontChoice = UiFontChoice.PLUS_JAKARTA,
    val uiFontScale: Float = 1.0f,
    val iconPack: IconPackStyle = IconPackStyle.STANDARD,
    val userChromeCss: String = "",
    val userContentCss: String = "",
    val customOverlayScrollbar: Boolean = true,
    val splitViewActiveGlow: Boolean = true,
    val loadingBarStyle: LoadingBarStyle = LoadingBarStyle.LINE,
    val loadingBarColorHex: Long = 0xFF06B6D4L,
    val animationSpeedMultiplier: Float = 1.0f,
    val uiSoundEffectsEnabled: Boolean = false,
    val showFab: Boolean = false,
    val blueLightFilterPercent: Int = 0,
    val sepiaOverlayPercent: Int = 0,
    val monochromeMode: Boolean = false,
    val toastPosition: ToastPosition = ToastPosition.BOTTOM,
    val toastDurationSec: Int = 3,
    val showToolbarCommandButton: Boolean = true,
    val showToolbarShieldButton: Boolean = true,
    val showToolbarNewTabButton: Boolean = true,
    val activeProfileAvatar: String = "W",
    val activePreset: LayoutPreset = LayoutPreset.MODERN,
    val customGroupPalette: List<Long> = listOf(
        0xFF3B82F6L, 0xFF06B6D4L, 0xFF10B981L, 0xFFF59E0BL,
        0xFFF43F5EL, 0xFF8B5CF6L, 0xFFEC4899L, 0xFF64748BL
    ),
    val webPanels: List<WebPanelItem> = defaultWebPanels()
) {
    companion object {
        fun defaultWebPanels(): List<WebPanelItem> = listOf(
            WebPanelItem("wp_wa", "WhatsApp", "https://web.whatsapp.com", "WA"),
            WebPanelItem("wp_tg", "Telegram", "https://web.telegram.org", "TG"),
            WebPanelItem("wp_notion", "Notion", "https://www.notion.so", "N"),
            WebPanelItem("wp_wiki", "Wikipedia", "https://id.wikipedia.org", "W")
        )
    }
}
