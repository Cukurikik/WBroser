package com.example.mobilepro.data

import android.content.Context
import com.example.mobilepro.domain.BottomToolbarItem
import com.example.mobilepro.domain.ExternalLinkPolicy
import com.example.mobilepro.domain.MobileProSettings
import com.example.mobilepro.domain.MobileProfileMode
import com.example.mobilepro.domain.TabOrientationLock
import org.json.JSONArray
import org.json.JSONObject

class MobileProRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("wbroser_mobile_pro", Context.MODE_PRIVATE)

    fun saveSettings(s: MobileProSettings) {
        val o = JSONObject().apply {
            put("bottomAddressBar", s.bottomAddressBar)
            put("swipeAddressBarTabs", s.swipeAddressBarTabs)
            put("pullDownAddressTabGrid", s.pullDownAddressTabGrid)
            put("pullToRefreshEnabled", s.pullToRefreshEnabled)
            put("pullToRefreshMinDp", s.pullToRefreshMinDp)
            put("oneHandedReachabilityShift", s.oneHandedReachabilityShift)
            put("floatingNavBubbleEnabled", s.floatingNavBubbleEnabled)
            put("edgeSwipeBackForwardPreview", s.edgeSwipeBackForwardPreview)
            put("doubleTapSmartZoom", s.doubleTapSmartZoom)
            put("forcePinchToZoom", s.forcePinchToZoom)
            put("twoFingerSwipeReload", s.twoFingerSwipeReload)
            put("longPressLinkNewTab", s.longPressLinkNewTab)
            put("longPressImageMenu", s.longPressImageMenu)
            put("hapticTapConfirmation", s.hapticTapConfirmation)
            put("adaptiveTabletSplitTabBar", s.adaptiveTabletSplitTabBar)
            put("bottomToolbarAutoHide", s.bottomToolbarAutoHide)
            put("permanentToolbarMode", s.permanentToolbarMode)
            put("enabledBottomItems", JSONArray().apply { s.enabledBottomItems.forEach { put(it.name) } })
            put("urlAutocorrectDisabled", s.urlAutocorrectDisabled)
            put("domainSuffixRowEnabled", s.domainSuffixRowEnabled)
            put("volumeButtonScrolling", s.volumeButtonScrolling)
            put("disableVolumeScrollInMedia", s.disableVolumeScrollInMedia)
            put("swipeDownMenuDismiss", s.swipeDownMenuDismiss)
            put("backGestureClosesOverlaysFirst", s.backGestureClosesOverlaysFirst)
            put("confirmExitDoubleBack", s.confirmExitDoubleBack)
            put("quickFontZoomPercent", s.quickFontZoomPercent)
            put("globalDesktopDefault", s.globalDesktopDefault)
            put("viewportSpoofWidthPx", s.viewportSpoofWidthPx)
            put("enableViewportSpoofing", s.enableViewportSpoofing)
            put("foldableHingeAware", s.foldableHingeAware)
            put("tabOrientationLock", s.tabOrientationLock.name)
            put("autoRotateVideoFullscreen", s.autoRotateVideoFullscreen)
            put("videoSwipeBrightnessVolume", s.videoSwipeBrightnessVolume)
            put("videoLongPress2xSpeed", s.videoLongPress2xSpeed)
            put("videoDoubleTapSeekSec", s.videoDoubleTapSeekSec)
            put("audioFocusPauseOnCall", s.audioFocusPauseOnCall)
            put("autoResumeMediaAfterCall", s.autoResumeMediaAfterCall)
            put("cellularDataSaver", s.cellularDataSaver)
            put("wifiOnlyDownloadMbThreshold", s.wifiOnlyDownloadMbThreshold)
            put("roamingDataGuard", s.roamingDataGuard)
            put("thermalFrameLimiting", s.thermalFrameLimiting)
            put("thermalLimitTempC", s.thermalLimitTempC)
            put("lowBatteryOledDimming", s.lowBatteryOledDimming)
            put("fastFreezeBackgroundTabsSec", s.fastFreezeBackgroundTabsSec)
            put("memoryPressureAutoTrim", s.memoryPressureAutoTrim)
            put("backgroundTabMediaMute", s.backgroundTabMediaMute)
            put("silentSyncWifiChargingOnly", s.silentSyncWifiChargingOnly)
            put("incognitoRecentAppsPrivacy", s.incognitoRecentAppsPrivacy)
            put("biometricIncognitoUnlock", s.biometricIncognitoUnlock)
            put("autoCloseIncognitoScreenOff", s.autoCloseIncognitoScreenOff)
            put("externalLinkPolicy", s.externalLinkPolicy.name)
            put("preventAppRedirectLoops", s.preventAppRedirectLoops)
            put("showOfflinePill", s.showOfflinePill)
            put("mobileCrashRecoveryBanner", s.mobileCrashRecoveryBanner)
            put("mobileExtensionSupport", s.mobileExtensionSupport)
            put("mobileDevToolsUsbBridge", s.mobileDevToolsUsbBridge)
            put("activeProfile", s.activeProfile.name)
        }
        prefs.edit().putString(KEY_SETTINGS, o.toString()).apply()
    }

    fun loadSettings(): MobileProSettings {
        val raw = prefs.getString(KEY_SETTINGS, null) ?: return MobileProSettings()
        return runCatching {
            val o = JSONObject(raw)
            val itemsArr = o.optJSONArray("enabledBottomItems")
            val items = if (itemsArr != null) {
                (0 until itemsArr.length()).mapNotNull {
                    runCatching { BottomToolbarItem.valueOf(itemsArr.getString(it)) }.getOrNull()
                }.toSet()
            } else MobileProSettings().enabledBottomItems
            MobileProSettings(
                bottomAddressBar = o.optBoolean("bottomAddressBar", false),
                swipeAddressBarTabs = o.optBoolean("swipeAddressBarTabs", true),
                pullDownAddressTabGrid = o.optBoolean("pullDownAddressTabGrid", true),
                pullToRefreshEnabled = o.optBoolean("pullToRefreshEnabled", true),
                pullToRefreshMinDp = o.optInt("pullToRefreshMinDp", 96),
                oneHandedReachabilityShift = o.optBoolean("oneHandedReachabilityShift", false),
                floatingNavBubbleEnabled = o.optBoolean("floatingNavBubbleEnabled", false),
                edgeSwipeBackForwardPreview = o.optBoolean("edgeSwipeBackForwardPreview", true),
                doubleTapSmartZoom = o.optBoolean("doubleTapSmartZoom", true),
                forcePinchToZoom = o.optBoolean("forcePinchToZoom", true),
                twoFingerSwipeReload = o.optBoolean("twoFingerSwipeReload", false),
                longPressLinkNewTab = o.optBoolean("longPressLinkNewTab", true),
                longPressImageMenu = o.optBoolean("longPressImageMenu", true),
                hapticTapConfirmation = o.optBoolean("hapticTapConfirmation", true),
                adaptiveTabletSplitTabBar = o.optBoolean("adaptiveTabletSplitTabBar", true),
                bottomToolbarAutoHide = o.optBoolean("bottomToolbarAutoHide", true),
                permanentToolbarMode = o.optBoolean("permanentToolbarMode", false),
                enabledBottomItems = items,
                urlAutocorrectDisabled = o.optBoolean("urlAutocorrectDisabled", true),
                domainSuffixRowEnabled = o.optBoolean("domainSuffixRowEnabled", true),
                volumeButtonScrolling = o.optBoolean("volumeButtonScrolling", false),
                disableVolumeScrollInMedia = o.optBoolean("disableVolumeScrollInMedia", true),
                swipeDownMenuDismiss = o.optBoolean("swipeDownMenuDismiss", true),
                backGestureClosesOverlaysFirst = o.optBoolean("backGestureClosesOverlaysFirst", true),
                confirmExitDoubleBack = o.optBoolean("confirmExitDoubleBack", true),
                quickFontZoomPercent = o.optInt("quickFontZoomPercent", 100),
                globalDesktopDefault = o.optBoolean("globalDesktopDefault", false),
                viewportSpoofWidthPx = o.optInt("viewportSpoofWidthPx", 1280),
                enableViewportSpoofing = o.optBoolean("enableViewportSpoofing", false),
                foldableHingeAware = o.optBoolean("foldableHingeAware", true),
                tabOrientationLock = runCatching { TabOrientationLock.valueOf(o.optString("tabOrientationLock")) }.getOrDefault(TabOrientationLock.AUTO),
                autoRotateVideoFullscreen = o.optBoolean("autoRotateVideoFullscreen", true),
                videoSwipeBrightnessVolume = o.optBoolean("videoSwipeBrightnessVolume", true),
                videoLongPress2xSpeed = o.optBoolean("videoLongPress2xSpeed", true),
                videoDoubleTapSeekSec = o.optInt("videoDoubleTapSeekSec", 10),
                audioFocusPauseOnCall = o.optBoolean("audioFocusPauseOnCall", true),
                autoResumeMediaAfterCall = o.optBoolean("autoResumeMediaAfterCall", true),
                cellularDataSaver = o.optBoolean("cellularDataSaver", false),
                wifiOnlyDownloadMbThreshold = o.optInt("wifiOnlyDownloadMbThreshold", 20),
                roamingDataGuard = o.optBoolean("roamingDataGuard", true),
                thermalFrameLimiting = o.optBoolean("thermalFrameLimiting", true),
                thermalLimitTempC = o.optInt("thermalLimitTempC", 39),
                lowBatteryOledDimming = o.optBoolean("lowBatteryOledDimming", true),
                fastFreezeBackgroundTabsSec = o.optInt("fastFreezeBackgroundTabsSec", 30),
                memoryPressureAutoTrim = o.optBoolean("memoryPressureAutoTrim", true),
                backgroundTabMediaMute = o.optBoolean("backgroundTabMediaMute", false),
                silentSyncWifiChargingOnly = o.optBoolean("silentSyncWifiChargingOnly", true),
                incognitoRecentAppsPrivacy = o.optBoolean("incognitoRecentAppsPrivacy", true),
                biometricIncognitoUnlock = o.optBoolean("biometricIncognitoUnlock", false),
                autoCloseIncognitoScreenOff = o.optBoolean("autoCloseIncognitoScreenOff", false),
                externalLinkPolicy = runCatching { ExternalLinkPolicy.valueOf(o.optString("externalLinkPolicy")) }.getOrDefault(ExternalLinkPolicy.ASK),
                preventAppRedirectLoops = o.optBoolean("preventAppRedirectLoops", true),
                showOfflinePill = o.optBoolean("showOfflinePill", true),
                mobileCrashRecoveryBanner = o.optBoolean("mobileCrashRecoveryBanner", true),
                mobileExtensionSupport = o.optBoolean("mobileExtensionSupport", true),
                mobileDevToolsUsbBridge = o.optBoolean("mobileDevToolsUsbBridge", false),
                activeProfile = runCatching { MobileProfileMode.valueOf(o.optString("activeProfile")) }.getOrDefault(MobileProfileMode.PERSONAL)
            )
        }.getOrDefault(MobileProSettings())
    }

    fun saveSiteDesktopOverrides(map: Map<String, Boolean>) {
        val o = JSONObject()
        map.forEach { (k, v) -> o.put(k, v) }
        prefs.edit().putString(KEY_SITE_DESKTOP, o.toString()).apply()
    }

    fun loadSiteDesktopOverrides(): Map<String, Boolean> {
        val raw = prefs.getString(KEY_SITE_DESKTOP, null) ?: return emptyMap()
        return runCatching {
            val o = JSONObject(raw)
            val out = mutableMapOf<String, Boolean>()
            o.keys().forEach { k -> out[k] = o.optBoolean(k, false) }
            out
        }.getOrDefault(emptyMap())
    }

    companion object {
        private const val KEY_SETTINGS = "mobile_settings"
        private const val KEY_SITE_DESKTOP = "mobile_site_desktop"
    }
}
