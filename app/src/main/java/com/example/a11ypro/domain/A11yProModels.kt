package com.example.a11ypro.domain

enum class FocusRingColor(val label: String, val cssHex: String) {
    BLUE("Biru Kontras", "#0066FF"),
    YELLOW("Kuning Terang", "#FFD600"),
    MAGENTA("Magenta", "#E91E63"),
    HIGH_CONTRAST_WHITE("Putih Tegas", "#FFFFFF")
}

enum class OneHandedSide(val label: String) {
    OFF("Nonaktif"),
    LEFT("Kiri"),
    RIGHT("Kanan")
}

enum class ScrollCurveMode(val label: String) {
    SMOOTH("Halus"),
    REDUCED("Minim Gerak"),
    INSTANT("Instan")
}

enum class FontOverrideMode(val label: String, val cssFamily: String) {
    DEFAULT("Bawaan Situs", ""),
    SANS_SERIF("Sans-Serif", "sans-serif"),
    SERIF("Serif", "serif"),
    MONOSPACE("Monospace", "monospace"),
    DYSLEXIC_FRIENDLY("Ramah Disleksia", "Verdana, Arial, sans-serif")
}

enum class LinkColorPreset(val label: String, val unvisitedHex: String, val visitedHex: String) {
    DEFAULT("Bawaan", "", ""),
    CLASSIC_BLUE("Biru & Ungu", "#0044CC", "#660099"),
    HIGH_YELLOW("Kuning & Oranye", "#FFE600", "#FF9800"),
    SAFE_TEAL("Teal & Cokelat", "#00695C", "#6D4C41")
}

enum class ReaderColorPreset(val label: String, val bgHex: String, val fgHex: String) {
    CREAM("Kertas Krem", "#FBF5E6", "#2B2418"),
    SOFT_GRAY("Abu-abu Lembut", "#ECEFF1", "#1F2933"),
    NIGHT_BLUE("Biru Malam", "#121C2B", "#DCE6F2"),
    HIGH_YELLOW_BLACK("Kuning-Hitam", "#000000", "#FFEA00")
}

data class A11yHeadingItem(
    val level: Int,
    val text: String,
    val index: Int
)

data class A11yLandmarkItem(
    val role: String,
    val label: String,
    val index: Int
)

data class A11yTranscriptCue(
    val timeSec: Int,
    val text: String
)

data class A11yAuditReport(
    val totalImages: Int = 0,
    val missingAltImages: Int = 0,
    val unlabeledInputs: Int = 0,
    val headingCount: Int = 0,
    val landmarkCount: Int = 0,
    val positiveTabIndexCount: Int = 0,
    val issues: List<String> = emptyList()
)

data class A11yProSettings(
    // Focus, keyboard & structure
    val liveRegionSync: Boolean = true,
    val focusTrapGuard: Boolean = true,
    val customFocusRingEnabled: Boolean = true,
    val focusRingColor: FocusRingColor = FocusRingColor.BLUE,
    val focusRingWidthPx: Int = 3,
    val focusRingOffsetPx: Int = 2,
    val skipToContentLink: Boolean = true,
    val caretBrowsingIndicator: Boolean = false,
    val stickyKeysCompatible: Boolean = false,
    val consistentTabOrder: Boolean = true,
    val formErrorAnnouncementBoost: Boolean = true,
    val accessibleTableHeaders: Boolean = true,
    val formLabelFixer: Boolean = true,
    val accessKeyConflictGuard: Boolean = true,
    val focusRestoreOnCloseTab: Boolean = true,
    val modalEscapeKeyEnabled: Boolean = true,
    val safeExitFormConfirm: Boolean = true,
    // Motor & pointer
    val clickDebounceMs: Int = 120,
    val dwellClickEnabled: Boolean = false,
    val dwellClickDurationMs: Int = 1000,
    val largeHitboxExpansion: Boolean = false,
    val disableDoubleClickSelect: Boolean = false,
    val minButtonSpacingExtra: Boolean = false,
    val oneHandedSide: OneHandedSide = OneHandedSide.OFF,
    val scrollbarWidthPx: Int = 14,
    val persistentScrollbar: Boolean = false,
    val pageScrollOverlapPercent: Int = 15,
    val scrollCurveMode: ScrollCurveMode = ScrollCurveMode.SMOOTH,
    val onScreenNavToolbar: Boolean = false,
    val virtualTouchpadVisible: Boolean = false,
    val customCursorScale: Float = 1.0f,
    val cursorLocatorPulse: Boolean = false,
    val doubleClickToleranceMs: Int = 400,
    val longPressDurationMs: Int = 500,
    val edgeGestureThresholdDp: Int = 24,
    val disableAutofillFormTimeout: Boolean = false,
    // Visual, contrast & typography
    val enforceMinContrast: Boolean = false,
    val linkColorPreset: LinkColorPreset = LinkColorPreset.DEFAULT,
    val disableBackgroundImages: Boolean = false,
    val invertColorsPreserveMedia: Boolean = false,
    val brightnessDimmerPercent: Int = 0,
    val readingLineGuideEnabled: Boolean = false,
    val readingMaskEnabled: Boolean = false,
    val readingMaskHeightPercent: Int = 22,
    val forceLeftAlign: Boolean = false,
    val extraParagraphSpacing: Boolean = false,
    val extraWordSpacing: Boolean = false,
    val disableAllCaps: Boolean = false,
    val disableItalics: Boolean = false,
    val fontOverrideMode: FontOverrideMode = FontOverrideMode.DEFAULT,
    val monospaceTableNumbers: Boolean = false,
    val zoomStepPercent: Int = 10,
    val uiScalePercent: Int = 100,
    val highContrastTitleBar: Boolean = false,
    val visualPopupBlockAlert: Boolean = true,
    val colorblindSafePalette: Boolean = false,
    val iconPlusTextToolbar: Boolean = false,
    val simplifiedSettingsView: Boolean = false,
    val lowDistractionOmnibox: Boolean = false,
    val grayscaleToolbarMode: Boolean = false,
    val reducedTransparencyMode: Boolean = false,
    val forcedColorsMode: Boolean = false,
    val systemHighContrastAuto: Boolean = true,
    val reducedDataA11yMode: Boolean = false,
    val printHighContrastMode: Boolean = false,
    val altTextTooltipEnabled: Boolean = true,
    val missingAltIndicator: Boolean = false,
    val ariaRoleTooltipEnabled: Boolean = false,
    // Motion & media
    val disableParallax: Boolean = false,
    val disableInfiniteScroll: Boolean = false,
    val disableAutoCarousels: Boolean = false,
    val disableHoverOnlyMenus: Boolean = false,
    val stopCssAnimations: Boolean = false,
    val stopSvgAnimations: Boolean = false,
    val muteAutoplayBeforeFirstFrame: Boolean = false,
    val suppressTabTitleBlinking: Boolean = true,
    val disableFaviconAnimation: Boolean = true,
    val tooltipDurationMs: Int = 5000,
    val disableTooltipAutoFade: Boolean = false,
    // Audio cues & balance
    val audioCuePageLoad: Boolean = false,
    val audioCueNavigation: Boolean = false,
    val audioCueTabSwitch: Boolean = false,
    val audioCueFindWrap: Boolean = false,
    val audioBalance: Float = 0f,
    val forceMonoAudio: Boolean = false,
    // Reader mode
    val readerPreset: ReaderColorPreset = ReaderColorPreset.CREAM,
    val readerColumnWidthCh: Int = 68,
    val readerJustifyText: Boolean = false,
    val readerParagraphFocus: Boolean = false
)

data class A11yProUiState(
    val settings: A11yProSettings = A11yProSettings(),
    val siteFontMultipliers: Map<String, Int> = emptyMap(),
    val headings: List<A11yHeadingItem> = emptyList(),
    val landmarks: List<A11yLandmarkItem> = emptyList(),
    val auditReport: A11yAuditReport = A11yAuditReport(),
    val transcriptCues: List<A11yTranscriptCue> = emptyList(),
    val transcriptSearch: String = "",
    val readingGuideFractionY: Float = 0.45f,
    val diagnosticsSummary: List<Pair<String, Boolean>> = emptyList(),
    val statusBanner: String? = null
)
