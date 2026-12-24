package com.example.render.domain

enum class SubpixelAaMode(val label: String) {
    DEFAULT("Otomatis Sistem"),
    LCD_RGB("LCD Subpixel RGB"),
    LCD_BGR("LCD Subpixel BGR"),
    OLED_GRAYSCALE("Grayscale / OLED")
}

enum class WritingModeOverride(val label: String, val cssValue: String) {
    AUTO("Sesuai Halaman", ""),
    HORIZONTAL_TB("Horizontal (Standar)", "horizontal-tb"),
    VERTICAL_RL("Vertikal Kanan-ke-Kiri", "vertical-rl"),
    VERTICAL_LR("Vertikal Kiri-ke-Kanan", "vertical-lr")
}

enum class ImageScalingQuality(val label: String, val cssValue: String) {
    AUTO("Otomatis", "auto"),
    HIGH_BICUBIC("Halus (Bicubic / High)", "high-quality"),
    CRISP_EDGES("Tajam (Pixelated / QR)", "pixelated")
}

enum class ColorGamutMode(val label: String) {
    AUTO_WIDE("Otomatis Gamut Lebar"),
    SRGB("Standar sRGB"),
    DISPLAY_P3("Display P3"),
    OKLCH_ENHANCED("Perseptual OKLCH / Lab")
}

enum class PrintPaperSize(val label: String, val cssSize: String) {
    A4("A4 (210 × 297 mm)", "A4"),
    LETTER("Letter (8.5 × 11 in)", "letter"),
    LEGAL("Legal (8.5 × 14 in)", "legal")
}

enum class PrintOrientation(val label: String, val cssValue: String) {
    PORTRAIT("Potret", "portrait"),
    LANDSCAPE("Lanskap", "landscape")
}

data class FallbackFontChainEntry(
    val scriptLabel: String,
    val primaryFont: String,
    val fallbackFonts: String
)

data class LocalFontAccessRule(
    val host: String,
    val allowed: Boolean
)

data class RenderEngineSettings(
    // Typography & Text Shaping
    val subpixelPositioning: Boolean = true,
    val harfBuzzShaping: Boolean = true,
    val fontKerning: Boolean = true,
    val variableFontWght: Int = 400,
    val variableFontWdth: Int = 100,
    val variableFontSlnt: Int = 0,
    val opticalSizing: Boolean = true,
    val openTypeTabularNums: Boolean = false,
    val openTypeSmallCaps: Boolean = false,
    val openTypeLigatures: Boolean = true,
    val subpixelAaMode: SubpixelAaMode = SubpixelAaMode.DEFAULT,
    val gammaCorrectBlending: Boolean = true,
    val autoHyphenation: Boolean = true,
    val proportionalJustify: Boolean = false,
    val bidiStrictIsolation: Boolean = true,
    val writingModeOverride: WritingModeOverride = WritingModeOverride.AUTO,
    val hangingPunctuation: Boolean = true,
    val dropCapInitialLetter: Boolean = false,
    val colrV1EmojiSupport: Boolean = true,
    val woff2BrotliPrewarm: Boolean = true,
    val syntheticBoldItalicFallback: Boolean = true,
    val textDecorationSkipInk: Boolean = true,
    val baselineAlignmentStrict: Boolean = true,
    val cjkLineBreakStrict: Boolean = true,
    val orphanWidowControl: Boolean = true,
    val rubyAnnotationAlign: Boolean = true,
    val textOverflowEllipsisGuard: Boolean = true,
    val caretContrastAdaptation: Boolean = true,
    val selectionHighlightBlend: Boolean = true,
    val localFontAccessRules: List<LocalFontAccessRule> = emptyList(),

    // Layout & CSS Engine
    val multiColumnBalance: Boolean = true,
    val subgridDebugOverlay: Boolean = false,
    val containerQueryHighlight: Boolean = false,
    val cascadeLayerAudit: Boolean = true,
    val cssNestingSupport: Boolean = true,
    val cssMathPrecision: Boolean = true,
    val dynamicViewportUnits: Boolean = true,
    val intrinsicAspectRatioGuard: Boolean = true,
    val cssShapesWrapping: Boolean = true,
    val scrollSnapPhysics: Boolean = true,
    val stickyCompositorPinning: Boolean = true,
    val backdropFilterGpu: Boolean = true,
    val cssBlendModes: Boolean = true,
    val cssMaskClipPath: Boolean = true,
    val cssFilterPipeline: Boolean = true,
    val masonryGridHelper: Boolean = false,
    val mathMlNativeEnhance: Boolean = true,
    val logicalPropertiesMirror: Boolean = true,
    val contentVisibilityOpt: Boolean = true,
    val layoutContainmentGuard: Boolean = true,
    val scrollAnchoring: Boolean = true,
    val scrollDrivenOffload: Boolean = true,
    val viewTransitionsEnabled: Boolean = true,
    val scrollbarGutterStable: Boolean = true,
    val tableFixedFastPath: Boolean = true,
    val borderCollapseConflictFix: Boolean = true,
    val listMarkerStyling: Boolean = true,
    val overscrollRubberBand: Boolean = true,
    val momentumDecelerationScale: Float = 1.0f,

    // 2D/3D Graphics, WebGL, Print & Diagnostics
    val colorGamutMode: ColorGamutMode = ColorGamutMode.AUTO_WIDE,
    val colorMixLinear: Boolean = true,
    val gradientDithering: Boolean = true,
    val svgFilterPrimitives: Boolean = true,
    val canvasPath2dCache: Boolean = true,
    val asyncImageDecode: Boolean = true,
    val imageScalingQuality: ImageScalingQuality = ImageScalingQuality.HIGH_BICUBIC,
    val animatedWebpApng: Boolean = true,
    val progressiveJpegInterlace: Boolean = true,
    val transform3dMatrix: Boolean = true,
    val backfaceVisibilityCulling: Boolean = true,
    val subLayerOpacityFlatten: Boolean = true,
    val hardwareTessellationRadius: Boolean = true,
    val boxShadowFastPath: Boolean = true,
    val crispIconFractionalDpi: Boolean = true,
    val roundedClipAntiAlias: Boolean = true,
    val exifOrientationAutoRotate: Boolean = true,
    val webglMsaaSamples: Int = 4,
    val webglContextLossRecovery: Boolean = true,
    val gpuTextureCompressionAstc: Boolean = true,
    val depthStencilIsolation: Boolean = true,
    val vsyncFramePacing: Boolean = true,
    val adaptiveRefreshRate: Boolean = true,
    val softwareRasterFallback: Boolean = false,
    val vectorGlyphAtlasCache: Boolean = true,
    val colorConversionLut: Boolean = true,
    val hdrToneMappingNits: Int = 400,
    val gpuPipelineWarmUp: Boolean = true,
    val textureEvictionSeconds: Int = 45,
    val compositeLayerLimit: Int = 128,
    val printPaperSize: PrintPaperSize = PrintPaperSize.A4,
    val printOrientation: PrintOrientation = PrintOrientation.PORTRAIT,
    val printBackgroundGraphics: Boolean = true,
    val vectorPdfExportPreferred: Boolean = true,
    val diagnosticsOverlayEnabled: Boolean = false
)

data class RenderDiagnosticsSnapshot(
    val glEsVersion: String = "3.2",
    val refreshRateHz: Float = 60f,
    val isHdrCapable: Boolean = false,
    val isWideColorGamut: Boolean = false,
    val densityDpi: Int = 420,
    val scaledDensity: Float = 2.625f,
    val activeDomNodes: Int = 0,
    val compositedLayers: Int = 0,
    val layoutTimeMs: Float = 0f,
    val paintTimeMs: Float = 0f,
    val activeTileCount: Int = 0,
    val glyphAtlasKb: Int = 0,
    val vramEstimateMb: Int = 0,
    val fallbackChain: List<FallbackFontChainEntry> = emptyList()
)

data class RenderUiState(
    val settings: RenderEngineSettings = RenderEngineSettings(),
    val diagnostics: RenderDiagnosticsSnapshot = RenderDiagnosticsSnapshot(),
    val specimenSampleText: String = "Tipografi Presisi AV To 12345 — مرحبا • 日本語 • Δ = b² - 4ac",
    val colorMixA: String = "#2563EB",
    val colorMixB: String = "#10B981",
    val colorMixRatio: Float = 0.5f,
    val statusBanner: String? = null
)
