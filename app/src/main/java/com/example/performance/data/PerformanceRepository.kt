package com.example.performance.data

import android.content.Context
import com.example.performance.domain.CacheStrategy
import com.example.performance.domain.FrameRateCap
import com.example.performance.domain.PerformanceSettings
import org.json.JSONObject

class PerformanceRepository(context: Context) {
    private val prefs = context.getSharedPreferences("wbroser_perf_prefs", Context.MODE_PRIVATE)

    fun loadSettings(): PerformanceSettings {
        val raw = prefs.getString("perf_settings", null) ?: return PerformanceSettings()
        return runCatching {
            val j = JSONObject(raw)
            PerformanceSettings(
                memorySaverEnabled = j.optBoolean("memorySaverEnabled", true),
                aggressiveTabDiscarding = j.optBoolean("aggressiveTabDiscarding", false),
                lazyTabLoadingOnStartup = j.optBoolean("lazyTabLoadingOnStartup", true),
                energySaverEnabled = j.optBoolean("energySaverEnabled", false),
                hardwareAccelerationEnabled = j.optBoolean("hardwareAccelerationEnabled", true),
                adaptiveProcessPooling = j.optBoolean("adaptiveProcessPooling", true),
                dnsPrefetchingEnabled = j.optBoolean("dnsPrefetchingEnabled", true),
                tcpTlsPreconnectEnabled = j.optBoolean("tcpTlsPreconnectEnabled", true),
                predictivePrerenderEnabled = j.optBoolean("predictivePrerenderEnabled", false),
                bfcacheEnabled = j.optBoolean("bfcacheEnabled", true),
                backgroundThreadThrottling = j.optBoolean("backgroundThreadThrottling", true),
                lazyImagesAndIframes = j.optBoolean("lazyImagesAndIframes", true),
                lowDataLiteMode = j.optBoolean("lowDataLiteMode", false),
                noImageBrowsing = j.optBoolean("noImageBrowsing", false),
                preventLayoutShift = j.optBoolean("preventLayoutShift", true),
                safeFontFallback = j.optBoolean("safeFontFallback", true),
                offlineFallbackCache = j.optBoolean("offlineFallbackCache", true),
                memoryCompressionHints = j.optBoolean("memoryCompressionHints", true),
                preallocatedTabPool = j.optBoolean("preallocatedTabPool", true),
                backgroundAppsAllowed = j.optBoolean("backgroundAppsAllowed", false),
                thermalAwarenessEnabled = j.optBoolean("thermalAwarenessEnabled", true),
                reduceAnimationsLowSpec = j.optBoolean("reduceAnimationsLowSpec", false),
                ramLimitMb = j.optInt("ramLimitMb", 1024),
                cpuLimitPercent = j.optInt("cpuLimitPercent", 85),
                bandwidthLimitMbps = j.optInt("bandwidthLimitMbps", 0),
                diskCacheLimitMb = j.optInt("diskCacheLimitMb", 250),
                frameRateCap = runCatching { FrameRateCap.valueOf(j.optString("frameRateCap")) }.getOrDefault(FrameRateCap.AUTO),
                cacheStrategy = runCatching { CacheStrategy.valueOf(j.optString("cacheStrategy")) }.getOrDefault(CacheStrategy.STANDARD)
            )
        }.getOrDefault(PerformanceSettings())
    }

    fun saveSettings(s: PerformanceSettings) {
        val j = JSONObject().apply {
            put("memorySaverEnabled", s.memorySaverEnabled)
            put("aggressiveTabDiscarding", s.aggressiveTabDiscarding)
            put("lazyTabLoadingOnStartup", s.lazyTabLoadingOnStartup)
            put("energySaverEnabled", s.energySaverEnabled)
            put("hardwareAccelerationEnabled", s.hardwareAccelerationEnabled)
            put("adaptiveProcessPooling", s.adaptiveProcessPooling)
            put("dnsPrefetchingEnabled", s.dnsPrefetchingEnabled)
            put("tcpTlsPreconnectEnabled", s.tcpTlsPreconnectEnabled)
            put("predictivePrerenderEnabled", s.predictivePrerenderEnabled)
            put("bfcacheEnabled", s.bfcacheEnabled)
            put("backgroundThreadThrottling", s.backgroundThreadThrottling)
            put("lazyImagesAndIframes", s.lazyImagesAndIframes)
            put("lowDataLiteMode", s.lowDataLiteMode)
            put("noImageBrowsing", s.noImageBrowsing)
            put("preventLayoutShift", s.preventLayoutShift)
            put("safeFontFallback", s.safeFontFallback)
            put("offlineFallbackCache", s.offlineFallbackCache)
            put("memoryCompressionHints", s.memoryCompressionHints)
            put("preallocatedTabPool", s.preallocatedTabPool)
            put("backgroundAppsAllowed", s.backgroundAppsAllowed)
            put("thermalAwarenessEnabled", s.thermalAwarenessEnabled)
            put("reduceAnimationsLowSpec", s.reduceAnimationsLowSpec)
            put("ramLimitMb", s.ramLimitMb)
            put("cpuLimitPercent", s.cpuLimitPercent)
            put("bandwidthLimitMbps", s.bandwidthLimitMbps)
            put("diskCacheLimitMb", s.diskCacheLimitMb)
            put("frameRateCap", s.frameRateCap.name)
            put("cacheStrategy", s.cacheStrategy.name)
        }
        prefs.edit().putString("perf_settings", j.toString()).apply()
    }
}
