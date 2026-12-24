package com.example.customization.data

import android.content.Context
import com.example.customization.domain.AddressBarPosition
import com.example.customization.domain.BookmarksBarMode
import com.example.customization.domain.ClockFormatStyle
import com.example.customization.domain.CustomizationSettings
import com.example.customization.domain.IconPackStyle
import com.example.customization.domain.LayoutPreset
import com.example.customization.domain.LoadingBarStyle
import com.example.customization.domain.TabClosePosition
import com.example.customization.domain.TabShapeStyle
import com.example.customization.domain.ThemeMode
import com.example.customization.domain.ToastPosition
import com.example.customization.domain.UiDensity
import com.example.customization.domain.UiFontChoice
import com.example.customization.domain.WallpaperMode
import com.example.customization.domain.WebPanelItem
import org.json.JSONArray
import org.json.JSONObject

class CustomizationRepository(context: Context) {

    private val prefs = context.getSharedPreferences("wbroser_customization", Context.MODE_PRIVATE)

    fun load(): CustomizationSettings {
        val raw = prefs.getString(KEY_SETTINGS, null) ?: return CustomizationSettings()
        return runCatching { fromJson(JSONObject(raw)) }.getOrDefault(CustomizationSettings())
    }

    fun save(settings: CustomizationSettings) {
        prefs.edit().putString(KEY_SETTINGS, toJson(settings).toString()).apply()
    }

    fun exportJson(settings: CustomizationSettings): String = toJson(settings).toString(2)

    fun importJson(rawJson: String): CustomizationSettings? {
        return runCatching {
            val s = fromJson(JSONObject(rawJson))
            save(s)
            s
        }.getOrNull()
    }

    fun reset(): CustomizationSettings {
        val def = CustomizationSettings()
        save(def)
        return def
    }

    private fun toJson(s: CustomizationSettings): JSONObject = JSONObject().apply {
        put("themeMode", s.themeMode.name)
        put("scheduleLightHour", s.scheduleLightHour)
        put("scheduleDarkHour", s.scheduleDarkHour)
        put("accentColorHex", s.accentColorHex)
        put("dynamicWebsiteThemeColor", s.dynamicWebsiteThemeColor)
        put("dynamicMaterialYou", s.dynamicMaterialYou)
        put("forceDarkWebContent", s.forceDarkWebContent)
        put("darkModeExcludedHosts", JSONArray(s.darkModeExcludedHosts.toList()))
        put("glassmorphismEnabled", s.glassmorphismEnabled)
        put("highContrastUi", s.highContrastUi)
        put("gradientTitleBar", s.gradientTitleBar)
        put("wallpaperMode", s.wallpaperMode.name)
        put("wallpaperBlurDp", s.wallpaperBlurDp)
        put("wallpaperDimPercent", s.wallpaperDimPercent)
        put("showNewTabWidgets", s.showNewTabWidgets)
        put("showNewTabSearchBar", s.showNewTabSearchBar)
        put("minimalistNewTabMode", s.minimalistNewTabMode)
        put("speedDialColumns", s.speedDialColumns)
        put("clockFormat", s.clockFormat.name)
        put("dualTimezoneEnabled", s.dualTimezoneEnabled)
        put("showGreeting", s.showGreeting)
        put("greetingName", s.greetingName)
        put("uiDensity", s.uiDensity.name)
        put("addressBarPosition", s.addressBarPosition.name)
        put("hideAddressBarOnNewTab", s.hideAddressBarOnNewTab)
        put("autoHideToolbarOnScroll", s.autoHideToolbarOnScroll)
        put("zenFocusMode", s.zenFocusMode)
        put("floatingSidebarMode", s.floatingSidebarMode)
        put("showStatusBar", s.showStatusBar)
        put("showReadingProgressBar", s.showReadingProgressBar)
        put("showScrollPercentIndicator", s.showScrollPercentIndicator)
        put("customTabHeightDp", s.customTabHeightDp)
        put("tabShape", s.tabShape.name)
        put("tabClosePosition", s.tabClosePosition.name)
        put("tabTitleCentered", s.tabTitleCentered)
        put("showTabSeparators", s.showTabSeparators)
        put("hideFaviconOnInactiveTabs", s.hideFaviconOnInactiveTabs)
        put("showAudioVisualizer", s.showAudioVisualizer)
        put("cornerRadiusDp", s.cornerRadiusDp)
        put("framelessMarginDp", s.framelessMarginDp)
        put("wideScreenMarginDp", s.wideScreenMarginDp)
        put("omniboxTextCentered", s.omniboxTextCentered)
        put("compactSuggestionCount", s.compactSuggestionCount)
        put("omniboxVisualCategories", s.omniboxVisualCategories)
        put("bookmarksBarMode", s.bookmarksBarMode.name)
        put("uiFontChoice", s.uiFontChoice.name)
        put("uiFontScale", s.uiFontScale.toDouble())
        put("iconPack", s.iconPack.name)
        put("userChromeCss", s.userChromeCss)
        put("userContentCss", s.userContentCss)
        put("customOverlayScrollbar", s.customOverlayScrollbar)
        put("splitViewActiveGlow", s.splitViewActiveGlow)
        put("loadingBarStyle", s.loadingBarStyle.name)
        put("loadingBarColorHex", s.loadingBarColorHex)
        put("animationSpeedMultiplier", s.animationSpeedMultiplier.toDouble())
        put("uiSoundEffectsEnabled", s.uiSoundEffectsEnabled)
        put("showFab", s.showFab)
        put("blueLightFilterPercent", s.blueLightFilterPercent)
        put("sepiaOverlayPercent", s.sepiaOverlayPercent)
        put("monochromeMode", s.monochromeMode)
        put("toastPosition", s.toastPosition.name)
        put("toastDurationSec", s.toastDurationSec)
        put("showToolbarCommandButton", s.showToolbarCommandButton)
        put("showToolbarShieldButton", s.showToolbarShieldButton)
        put("showToolbarNewTabButton", s.showToolbarNewTabButton)
        put("activeProfileAvatar", s.activeProfileAvatar)
        put("activePreset", s.activePreset.name)
        put("webPanels", JSONArray().apply {
            s.webPanels.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("url", p.url)
                    put("badge", p.badge)
                })
            }
        })
    }

    private fun fromJson(o: JSONObject): CustomizationSettings {
        val def = CustomizationSettings()
        val excl = o.optJSONArray("darkModeExcludedHosts")?.let { arr ->
            (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }.toSet()
        } ?: def.darkModeExcludedHosts

        val panels = o.optJSONArray("webPanels")?.let { arr ->
            (0 until arr.length()).mapNotNull { i ->
                val p = arr.optJSONObject(i) ?: return@mapNotNull null
                WebPanelItem(
                    id = p.optString("id"),
                    name = p.optString("name"),
                    url = p.optString("url"),
                    badge = p.optString("badge", "W")
                )
            }.takeIf { it.isNotEmpty() }
        } ?: def.webPanels

        return def.copy(
            themeMode = enumOrDefault(o.optString("themeMode"), def.themeMode),
            scheduleLightHour = o.optInt("scheduleLightHour", def.scheduleLightHour),
            scheduleDarkHour = o.optInt("scheduleDarkHour", def.scheduleDarkHour),
            accentColorHex = o.optLong("accentColorHex", def.accentColorHex),
            dynamicWebsiteThemeColor = o.optBoolean("dynamicWebsiteThemeColor", def.dynamicWebsiteThemeColor),
            dynamicMaterialYou = o.optBoolean("dynamicMaterialYou", def.dynamicMaterialYou),
            forceDarkWebContent = o.optBoolean("forceDarkWebContent", def.forceDarkWebContent),
            darkModeExcludedHosts = excl,
            glassmorphismEnabled = o.optBoolean("glassmorphismEnabled", def.glassmorphismEnabled),
            highContrastUi = o.optBoolean("highContrastUi", def.highContrastUi),
            gradientTitleBar = o.optBoolean("gradientTitleBar", def.gradientTitleBar),
            wallpaperMode = enumOrDefault(o.optString("wallpaperMode"), def.wallpaperMode),
            wallpaperBlurDp = o.optInt("wallpaperBlurDp", def.wallpaperBlurDp),
            wallpaperDimPercent = o.optInt("wallpaperDimPercent", def.wallpaperDimPercent),
            showNewTabWidgets = o.optBoolean("showNewTabWidgets", def.showNewTabWidgets),
            showNewTabSearchBar = o.optBoolean("showNewTabSearchBar", def.showNewTabSearchBar),
            minimalistNewTabMode = o.optBoolean("minimalistNewTabMode", def.minimalistNewTabMode),
            speedDialColumns = o.optInt("speedDialColumns", def.speedDialColumns).coerceIn(2, 6),
            clockFormat = enumOrDefault(o.optString("clockFormat"), def.clockFormat),
            dualTimezoneEnabled = o.optBoolean("dualTimezoneEnabled", def.dualTimezoneEnabled),
            showGreeting = o.optBoolean("showGreeting", def.showGreeting),
            greetingName = o.optString("greetingName", def.greetingName),
            uiDensity = enumOrDefault(o.optString("uiDensity"), def.uiDensity),
            addressBarPosition = enumOrDefault(o.optString("addressBarPosition"), def.addressBarPosition),
            hideAddressBarOnNewTab = o.optBoolean("hideAddressBarOnNewTab", def.hideAddressBarOnNewTab),
            autoHideToolbarOnScroll = o.optBoolean("autoHideToolbarOnScroll", def.autoHideToolbarOnScroll),
            zenFocusMode = o.optBoolean("zenFocusMode", def.zenFocusMode),
            floatingSidebarMode = o.optBoolean("floatingSidebarMode", def.floatingSidebarMode),
            showStatusBar = o.optBoolean("showStatusBar", def.showStatusBar),
            showReadingProgressBar = o.optBoolean("showReadingProgressBar", def.showReadingProgressBar),
            showScrollPercentIndicator = o.optBoolean("showScrollPercentIndicator", def.showScrollPercentIndicator),
            customTabHeightDp = o.optInt("customTabHeightDp", def.customTabHeightDp).coerceIn(28, 52),
            tabShape = enumOrDefault(o.optString("tabShape"), def.tabShape),
            tabClosePosition = enumOrDefault(o.optString("tabClosePosition"), def.tabClosePosition),
            tabTitleCentered = o.optBoolean("tabTitleCentered", def.tabTitleCentered),
            showTabSeparators = o.optBoolean("showTabSeparators", def.showTabSeparators),
            hideFaviconOnInactiveTabs = o.optBoolean("hideFaviconOnInactiveTabs", def.hideFaviconOnInactiveTabs),
            showAudioVisualizer = o.optBoolean("showAudioVisualizer", def.showAudioVisualizer),
            cornerRadiusDp = o.optInt("cornerRadiusDp", def.cornerRadiusDp).coerceIn(0, 28),
            framelessMarginDp = o.optInt("framelessMarginDp", def.framelessMarginDp).coerceIn(0, 12),
            wideScreenMarginDp = o.optInt("wideScreenMarginDp", def.wideScreenMarginDp).coerceIn(0, 96),
            omniboxTextCentered = o.optBoolean("omniboxTextCentered", def.omniboxTextCentered),
            compactSuggestionCount = o.optInt("compactSuggestionCount", def.compactSuggestionCount).coerceIn(2, 12),
            omniboxVisualCategories = o.optBoolean("omniboxVisualCategories", def.omniboxVisualCategories),
            bookmarksBarMode = enumOrDefault(o.optString("bookmarksBarMode"), def.bookmarksBarMode),
            uiFontChoice = enumOrDefault(o.optString("uiFontChoice"), def.uiFontChoice),
            uiFontScale = o.optDouble("uiFontScale", def.uiFontScale.toDouble()).toFloat().coerceIn(0.85f, 1.3f),
            iconPack = enumOrDefault(o.optString("iconPack"), def.iconPack),
            userChromeCss = o.optString("userChromeCss", def.userChromeCss),
            userContentCss = o.optString("userContentCss", def.userContentCss),
            customOverlayScrollbar = o.optBoolean("customOverlayScrollbar", def.customOverlayScrollbar),
            splitViewActiveGlow = o.optBoolean("splitViewActiveGlow", def.splitViewActiveGlow),
            loadingBarStyle = enumOrDefault(o.optString("loadingBarStyle"), def.loadingBarStyle),
            loadingBarColorHex = o.optLong("loadingBarColorHex", def.loadingBarColorHex),
            animationSpeedMultiplier = o.optDouble("animationSpeedMultiplier", def.animationSpeedMultiplier.toDouble()).toFloat(),
            uiSoundEffectsEnabled = o.optBoolean("uiSoundEffectsEnabled", def.uiSoundEffectsEnabled),
            showFab = o.optBoolean("showFab", def.showFab),
            blueLightFilterPercent = o.optInt("blueLightFilterPercent", def.blueLightFilterPercent).coerceIn(0, 60),
            sepiaOverlayPercent = o.optInt("sepiaOverlayPercent", def.sepiaOverlayPercent).coerceIn(0, 50),
            monochromeMode = o.optBoolean("monochromeMode", def.monochromeMode),
            toastPosition = enumOrDefault(o.optString("toastPosition"), def.toastPosition),
            toastDurationSec = o.optInt("toastDurationSec", def.toastDurationSec).coerceIn(1, 8),
            showToolbarCommandButton = o.optBoolean("showToolbarCommandButton", def.showToolbarCommandButton),
            showToolbarShieldButton = o.optBoolean("showToolbarShieldButton", def.showToolbarShieldButton),
            showToolbarNewTabButton = o.optBoolean("showToolbarNewTabButton", def.showToolbarNewTabButton),
            activeProfileAvatar = o.optString("activeProfileAvatar", def.activeProfileAvatar),
            activePreset = enumOrDefault(o.optString("activePreset"), def.activePreset),
            webPanels = panels
        )
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(value: String?, default: T): T {
        if (value.isNullOrBlank()) return default
        return runCatching { enumValueOf<T>(value) }.getOrDefault(default)
    }

    companion object {
        private const val KEY_SETTINGS = "settings_json"
    }
}
