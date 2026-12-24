package com.example.performance.domain

enum class FrameRateCap(val label: String, val fps: Int) {
    AUTO("Otomatis (VRR)", 0),
    FPS_120("120 FPS", 120),
    FPS_60("60 FPS", 60),
    FPS_30("30 FPS (Hemat)", 30)
}

enum class CacheStrategy(val label: String) {
    STANDARD("Standar (Disk + LRU)"),
    RAM_PRIORITY("Prioritas RAM Cepat"),
    OFFLINE_FIRST("Cadangan Offline")
}

data class PerformanceSettings(
    val memorySaverEnabled: Boolean = true,
    val aggressiveTabDiscarding: Boolean = false,
    val lazyTabLoadingOnStartup: Boolean = true,
    val energySaverEnabled: Boolean = false,
    val hardwareAccelerationEnabled: Boolean = true,
    val adaptiveProcessPooling: Boolean = true,
    val dnsPrefetchingEnabled: Boolean = true,
    val tcpTlsPreconnectEnabled: Boolean = true,
    val predictivePrerenderEnabled: Boolean = false,
    val bfcacheEnabled: Boolean = true,
    val backgroundThreadThrottling: Boolean = true,
    val lazyImagesAndIframes: Boolean = true,
    val lowDataLiteMode: Boolean = false,
    val noImageBrowsing: Boolean = false,
    val preventLayoutShift: Boolean = true,
    val safeFontFallback: Boolean = true,
    val offlineFallbackCache: Boolean = true,
    val memoryCompressionHints: Boolean = true,
    val preallocatedTabPool: Boolean = true,
    val backgroundAppsAllowed: Boolean = false,
    val thermalAwarenessEnabled: Boolean = true,
    val reduceAnimationsLowSpec: Boolean = false,
    val ramLimitMb: Int = 1024,
    val cpuLimitPercent: Int = 85,
    val bandwidthLimitMbps: Int = 0, // 0 = unlimited
    val diskCacheLimitMb: Int = 250,
    val frameRateCap: FrameRateCap = FrameRateCap.AUTO,
    val cacheStrategy: CacheStrategy = CacheStrategy.STANDARD
) {
    companion object {
        fun lowSpecPreset(): PerformanceSettings = PerformanceSettings(
            memorySaverEnabled = true,
            aggressiveTabDiscarding = true,
            lazyTabLoadingOnStartup = true,
            energySaverEnabled = true,
            hardwareAccelerationEnabled = true,
            adaptiveProcessPooling = true,
            predictivePrerenderEnabled = false,
            backgroundThreadThrottling = true,
            lazyImagesAndIframes = true,
            lowDataLiteMode = true,
            noImageBrowsing = false,
            preventLayoutShift = true,
            reduceAnimationsLowSpec = true,
            ramLimitMb = 512,
            cpuLimitPercent = 60,
            diskCacheLimitMb = 100,
            frameRateCap = FrameRateCap.FPS_30,
            cacheStrategy = CacheStrategy.STANDARD
        )
    }
}

data class TabResourceUsage(
    val tabId: String,
    val title: String,
    val host: String,
    val isActive: Boolean,
    val isHibernated: Boolean,
    val isPlayingAudio: Boolean,
    val estimatedRamMb: Int,
    val isMemoryLeakSuspect: Boolean
)

data class SystemResourceSnapshot(
    val appHeapUsedMb: Int = 0,
    val appHeapMaxMb: Int = 0,
    val deviceRamAvailableMb: Int = 0,
    val deviceRamTotalMb: Int = 0,
    val isLowMemory: Boolean = false,
    val batteryPercent: Int = 100,
    val isBatteryCharging: Boolean = false,
    val isThermalThrottling: Boolean = false,
    val coldStartMs: Long = 0L,
    val cacheUsedMb: Int = 0
)

data class PerformanceHealthReport(
    val score: Int,
    val grade: String,
    val summary: String,
    val activeOptimizations: Int,
    val recommendations: List<String>
)
