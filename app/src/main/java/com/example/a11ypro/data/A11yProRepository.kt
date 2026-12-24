package com.example.a11ypro.data

import android.content.Context
import com.example.a11ypro.domain.A11yProEngine
import com.example.a11ypro.domain.A11yProSettings
import org.json.JSONObject

class A11yProRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("wbroser_a11y_pro", Context.MODE_PRIVATE)

    fun saveSettings(s: A11yProSettings) {
        val o = JSONObject(A11yProEngine.settingsToJson(s)).apply {
            put("liveRegionSync", s.liveRegionSync)
            put("focusTrapGuard", s.focusTrapGuard)
            put("customFocusRingEnabled", s.customFocusRingEnabled)
            put("focusRingOffsetPx", s.focusRingOffsetPx)
            put("caretBrowsingIndicator", s.caretBrowsingIndicator)
            put("stickyKeysCompatible", s.stickyKeysCompatible)
            put("consistentTabOrder", s.consistentTabOrder)
            put("formErrorAnnouncementBoost", s.formErrorAnnouncementBoost)
            put("accessibleTableHeaders", s.accessibleTableHeaders)
            put("formLabelFixer", s.formLabelFixer)
            put("accessKeyConflictGuard", s.accessKeyConflictGuard)
            put("focusRestoreOnCloseTab", s.focusRestoreOnCloseTab)
            put("modalEscapeKeyEnabled", s.modalEscapeKeyEnabled)
            put("safeExitFormConfirm", s.safeExitFormConfirm)
            put("clickDebounceMs", s.clickDebounceMs)
            put("largeHitboxExpansion", s.largeHitboxExpansion)
            put("disableDoubleClickSelect", s.disableDoubleClickSelect)
            put("minButtonSpacingExtra", s.minButtonSpacingExtra)
            put("persistentScrollbar", s.persistentScrollbar)
            put("onScreenNavToolbar", s.onScreenNavToolbar)
            put("virtualTouchpadVisible", s.virtualTouchpadVisible)
            put("customCursorScale", s.customCursorScale.toDouble())
            put("cursorLocatorPulse", s.cursorLocatorPulse)
            put("doubleClickToleranceMs", s.doubleClickToleranceMs)
            put("longPressDurationMs", s.longPressDurationMs)
            put("edgeGestureThresholdDp", s.edgeGestureThresholdDp)
            put("disableAutofillFormTimeout", s.disableAutofillFormTimeout)
            put("disableBackgroundImages", s.disableBackgroundImages)
            put("readingMaskHeightPercent", s.readingMaskHeightPercent)
            put("forceLeftAlign", s.forceLeftAlign)
            put("extraParagraphSpacing", s.extraParagraphSpacing)
            put("extraWordSpacing", s.extraWordSpacing)
            put("disableAllCaps", s.disableAllCaps)
            put("disableItalics", s.disableItalics)
            put("monospaceTableNumbers", s.monospaceTableNumbers)
            put("highContrastTitleBar", s.highContrastTitleBar)
            put("visualPopupBlockAlert", s.visualPopupBlockAlert)
            put("iconPlusTextToolbar", s.iconPlusTextToolbar)
            put("simplifiedSettingsView", s.simplifiedSettingsView)
            put("lowDistractionOmnibox", s.lowDistractionOmnibox)
            put("forcedColorsMode", s.forcedColorsMode)
            put("systemHighContrastAuto", s.systemHighContrastAuto)
            put("reducedDataA11yMode", s.reducedDataA11yMode)
            put("printHighContrastMode", s.printHighContrastMode)
            put("altTextTooltipEnabled", s.altTextTooltipEnabled)
            put("missingAltIndicator", s.missingAltIndicator)
            put("ariaRoleTooltipEnabled", s.ariaRoleTooltipEnabled)
            put("disableInfiniteScroll", s.disableInfiniteScroll)
            put("disableAutoCarousels", s.disableAutoCarousels)
            put("disableHoverOnlyMenus", s.disableHoverOnlyMenus)
            put("muteAutoplayBeforeFirstFrame", s.muteAutoplayBeforeFirstFrame)
            put("suppressTabTitleBlinking", s.suppressTabTitleBlinking)
            put("disableFaviconAnimation", s.disableFaviconAnimation)
            put("tooltipDurationMs", s.tooltipDurationMs)
            put("disableTooltipAutoFade", s.disableTooltipAutoFade)
            put("audioCuePageLoad", s.audioCuePageLoad)
            put("audioCueNavigation", s.audioCueNavigation)
            put("audioCueTabSwitch", s.audioCueTabSwitch)
            put("audioCueFindWrap", s.audioCueFindWrap)
            put("readerJustifyText", s.readerJustifyText)
            put("readerParagraphFocus", s.readerParagraphFocus)
        }
        prefs.edit().putString(KEY_SETTINGS, o.toString()).apply()
    }

    fun loadSettings(): A11yProSettings {
        val raw = prefs.getString(KEY_SETTINGS, null) ?: return A11yProSettings()
        return runCatching {
            val base = A11yProEngine.settingsFromJson(raw, A11yProSettings())
            val o = JSONObject(raw)
            base.copy(
                liveRegionSync = o.optBoolean("liveRegionSync", true),
                focusTrapGuard = o.optBoolean("focusTrapGuard", true),
                customFocusRingEnabled = o.optBoolean("customFocusRingEnabled", true),
                focusRingOffsetPx = o.optInt("focusRingOffsetPx", 2),
                caretBrowsingIndicator = o.optBoolean("caretBrowsingIndicator", false),
                stickyKeysCompatible = o.optBoolean("stickyKeysCompatible", false),
                consistentTabOrder = o.optBoolean("consistentTabOrder", true),
                formErrorAnnouncementBoost = o.optBoolean("formErrorAnnouncementBoost", true),
                accessibleTableHeaders = o.optBoolean("accessibleTableHeaders", true),
                formLabelFixer = o.optBoolean("formLabelFixer", true),
                accessKeyConflictGuard = o.optBoolean("accessKeyConflictGuard", true),
                focusRestoreOnCloseTab = o.optBoolean("focusRestoreOnCloseTab", true),
                modalEscapeKeyEnabled = o.optBoolean("modalEscapeKeyEnabled", true),
                safeExitFormConfirm = o.optBoolean("safeExitFormConfirm", true),
                clickDebounceMs = o.optInt("clickDebounceMs", 120),
                largeHitboxExpansion = o.optBoolean("largeHitboxExpansion", false),
                disableDoubleClickSelect = o.optBoolean("disableDoubleClickSelect", false),
                minButtonSpacingExtra = o.optBoolean("minButtonSpacingExtra", false),
                persistentScrollbar = o.optBoolean("persistentScrollbar", false),
                onScreenNavToolbar = o.optBoolean("onScreenNavToolbar", false),
                virtualTouchpadVisible = o.optBoolean("virtualTouchpadVisible", false),
                customCursorScale = o.optDouble("customCursorScale", 1.0).toFloat(),
                cursorLocatorPulse = o.optBoolean("cursorLocatorPulse", false),
                doubleClickToleranceMs = o.optInt("doubleClickToleranceMs", 400),
                longPressDurationMs = o.optInt("longPressDurationMs", 500),
                edgeGestureThresholdDp = o.optInt("edgeGestureThresholdDp", 24),
                disableAutofillFormTimeout = o.optBoolean("disableAutofillFormTimeout", false),
                disableBackgroundImages = o.optBoolean("disableBackgroundImages", false),
                readingMaskHeightPercent = o.optInt("readingMaskHeightPercent", 22),
                forceLeftAlign = o.optBoolean("forceLeftAlign", false),
                extraParagraphSpacing = o.optBoolean("extraParagraphSpacing", false),
                extraWordSpacing = o.optBoolean("extraWordSpacing", false),
                disableAllCaps = o.optBoolean("disableAllCaps", false),
                disableItalics = o.optBoolean("disableItalics", false),
                monospaceTableNumbers = o.optBoolean("monospaceTableNumbers", false),
                highContrastTitleBar = o.optBoolean("highContrastTitleBar", false),
                visualPopupBlockAlert = o.optBoolean("visualPopupBlockAlert", true),
                iconPlusTextToolbar = o.optBoolean("iconPlusTextToolbar", false),
                simplifiedSettingsView = o.optBoolean("simplifiedSettingsView", false),
                lowDistractionOmnibox = o.optBoolean("lowDistractionOmnibox", false),
                forcedColorsMode = o.optBoolean("forcedColorsMode", false),
                systemHighContrastAuto = o.optBoolean("systemHighContrastAuto", true),
                reducedDataA11yMode = o.optBoolean("reducedDataA11yMode", false),
                printHighContrastMode = o.optBoolean("printHighContrastMode", false),
                altTextTooltipEnabled = o.optBoolean("altTextTooltipEnabled", true),
                missingAltIndicator = o.optBoolean("missingAltIndicator", false),
                ariaRoleTooltipEnabled = o.optBoolean("ariaRoleTooltipEnabled", false),
                disableInfiniteScroll = o.optBoolean("disableInfiniteScroll", false),
                disableAutoCarousels = o.optBoolean("disableAutoCarousels", false),
                disableHoverOnlyMenus = o.optBoolean("disableHoverOnlyMenus", false),
                muteAutoplayBeforeFirstFrame = o.optBoolean("muteAutoplayBeforeFirstFrame", false),
                suppressTabTitleBlinking = o.optBoolean("suppressTabTitleBlinking", true),
                disableFaviconAnimation = o.optBoolean("disableFaviconAnimation", true),
                tooltipDurationMs = o.optInt("tooltipDurationMs", 5000),
                disableTooltipAutoFade = o.optBoolean("disableTooltipAutoFade", false),
                audioCuePageLoad = o.optBoolean("audioCuePageLoad", false),
                audioCueNavigation = o.optBoolean("audioCueNavigation", false),
                audioCueTabSwitch = o.optBoolean("audioCueTabSwitch", false),
                audioCueFindWrap = o.optBoolean("audioCueFindWrap", false),
                readerJustifyText = o.optBoolean("readerJustifyText", false),
                readerParagraphFocus = o.optBoolean("readerParagraphFocus", false)
            )
        }.getOrDefault(A11yProSettings())
    }

    fun saveSiteMultipliers(map: Map<String, Int>) {
        val o = JSONObject()
        map.forEach { (k, v) -> o.put(k, v) }
        prefs.edit().putString(KEY_SITE_FONTS, o.toString()).apply()
    }

    fun loadSiteMultipliers(): Map<String, Int> {
        val raw = prefs.getString(KEY_SITE_FONTS, null) ?: return emptyMap()
        return runCatching {
            val o = JSONObject(raw)
            val out = mutableMapOf<String, Int>()
            o.keys().forEach { k -> out[k] = o.optInt(k, 100) }
            out
        }.getOrDefault(emptyMap())
    }

    companion object {
        private const val KEY_SETTINGS = "a11y_settings"
        private const val KEY_SITE_FONTS = "a11y_site_fonts"
    }
}
