package com.example.mobilepro.domain

enum class ExternalLinkPolicy(val label: String) {
    ASK("Tanya Dulu"),
    ALWAYS_BROWSER("Selalu di Browser"),
    ALWAYS_INCOGNITO("Tab Penyamaran"),
    ALLOW_NATIVE_APP("Izinkan Aplikasi Resmi")
}

enum class TabOrientationLock(val label: String) {
    AUTO("Otomatis"),
    PORTRAIT("Potret"),
    LANDSCAPE("Lanskap")
}

enum class MobileProfileMode(val label: String) {
    PERSONAL("Pribadi"),
    WORK("Kerja")
}

enum class BottomToolbarItem(val label: String) {
    BACK("Kembali"),
    SEARCH("Cari"),
    TABS("Tab"),
    HOME("Beranda"),
    DOWNLOADS("Unduhan"),
    MENU("Menu")
}

data class MobileNetworkDiag(
    val connectionType: String = "Tidak Diketahui",
    val isOffline: Boolean = false,
    val isMetered: Boolean = false,
    val isRoaming: Boolean = false,
    val localIp: String = "-",
    val batteryPercent: Int = 100,
    val batteryTempC: Float = 0f,
    val isCharging: Boolean = false,
    val dataSavedBytes: Long = 0L
)

data class MobileProSettings(
    // Touch, gestures & toolbar
    val bottomAddressBar: Boolean = false,
    val swipeAddressBarTabs: Boolean = true,
    val pullDownAddressTabGrid: Boolean = true,
    val pullToRefreshEnabled: Boolean = true,
    val pullToRefreshMinDp: Int = 96,
    val oneHandedReachabilityShift: Boolean = false,
    val floatingNavBubbleEnabled: Boolean = false,
    val edgeSwipeBackForwardPreview: Boolean = true,
    val doubleTapSmartZoom: Boolean = true,
    val forcePinchToZoom: Boolean = true,
    val twoFingerSwipeReload: Boolean = false,
    val longPressLinkNewTab: Boolean = true,
    val longPressImageMenu: Boolean = true,
    val hapticTapConfirmation: Boolean = true,
    val adaptiveTabletSplitTabBar: Boolean = true,
    val bottomToolbarAutoHide: Boolean = true,
    val permanentToolbarMode: Boolean = false,
    val enabledBottomItems: Set<BottomToolbarItem> = setOf(
        BottomToolbarItem.BACK,
        BottomToolbarItem.SEARCH,
        BottomToolbarItem.TABS,
        BottomToolbarItem.HOME,
        BottomToolbarItem.MENU
    ),
    val urlAutocorrectDisabled: Boolean = true,
    val domainSuffixRowEnabled: Boolean = true,
    val volumeButtonScrolling: Boolean = false,
    val disableVolumeScrollInMedia: Boolean = true,
    val swipeDownMenuDismiss: Boolean = true,
    val backGestureClosesOverlaysFirst: Boolean = true,
    val confirmExitDoubleBack: Boolean = true,
    val quickFontZoomPercent: Int = 100,
    // Desktop/Viewport & Video
    val globalDesktopDefault: Boolean = false,
    val viewportSpoofWidthPx: Int = 1280,
    val enableViewportSpoofing: Boolean = false,
    val foldableHingeAware: Boolean = true,
    val tabOrientationLock: TabOrientationLock = TabOrientationLock.AUTO,
    val autoRotateVideoFullscreen: Boolean = true,
    val videoSwipeBrightnessVolume: Boolean = true,
    val videoLongPress2xSpeed: Boolean = true,
    val videoDoubleTapSeekSec: Int = 10,
    // Audio, Data & Battery efficiency
    val audioFocusPauseOnCall: Boolean = true,
    val autoResumeMediaAfterCall: Boolean = true,
    val cellularDataSaver: Boolean = false,
    val wifiOnlyDownloadMbThreshold: Int = 20,
    val roamingDataGuard: Boolean = true,
    val thermalFrameLimiting: Boolean = true,
    val thermalLimitTempC: Int = 39,
    val lowBatteryOledDimming: Boolean = true,
    val fastFreezeBackgroundTabsSec: Int = 30,
    val memoryPressureAutoTrim: Boolean = true,
    val backgroundTabMediaMute: Boolean = false,
    val silentSyncWifiChargingOnly: Boolean = true,
    // Privacy, External links & Integrations
    val incognitoRecentAppsPrivacy: Boolean = true,
    val biometricIncognitoUnlock: Boolean = false,
    val autoCloseIncognitoScreenOff: Boolean = false,
    val externalLinkPolicy: ExternalLinkPolicy = ExternalLinkPolicy.ASK,
    val preventAppRedirectLoops: Boolean = true,
    val showOfflinePill: Boolean = true,
    val mobileCrashRecoveryBanner: Boolean = true,
    val mobileExtensionSupport: Boolean = true,
    val mobileDevToolsUsbBridge: Boolean = false,
    val activeProfile: MobileProfileMode = MobileProfileMode.PERSONAL
)

data class MobileProUiState(
    val settings: MobileProSettings = MobileProSettings(),
    val siteDesktopOverrides: Map<String, Boolean> = emptyMap(),
    val diagnostics: MobileNetworkDiag = MobileNetworkDiag(),
    val reachabilityShifted: Boolean = false,
    val statusBanner: String? = null
)
