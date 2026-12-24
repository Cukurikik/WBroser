package com.example.gpupro.data

import android.content.Context
import com.example.gpupro.domain.CanvasColorSpace
import com.example.gpupro.domain.DEFAULT_WGSL_SAMPLE
import com.example.gpupro.domain.GpuContextPriority
import com.example.gpupro.domain.GpuPowerPreference
import com.example.gpupro.domain.GpuProSettings
import com.example.gpupro.domain.ShaderCacheEntry
import com.example.gpupro.domain.ToneMappingMode
import com.example.gpupro.domain.WebXrSessionMode
import org.json.JSONArray
import org.json.JSONObject

class GpuProRepository(context: Context) {
    private val prefs = context.getSharedPreferences("wbroser_gpu_pro", Context.MODE_PRIVATE)

    fun loadSettings(): GpuProSettings = runCatching {
        val raw = prefs.getString("settings", null) ?: return GpuProSettings()
        val o = JSONObject(raw)
        GpuProSettings(
            powerPreference = enumByName(o.optString("powerPreference"), GpuPowerPreference.DEFAULT),
            contextPriority = enumByName(o.optString("contextPriority"), GpuContextPriority.MEDIUM),
            forceWebgl1Fallback = o.optBoolean("forceWebgl1Fallback", false),
            maskDebugRendererInfo = o.optBoolean("maskDebugRendererInfo", true),
            msaaSamples = o.optInt("msaaSamples", 4),
            anisotropyMax = o.optInt("anisotropyMax", 16),
            alphaToCoverage = o.optBoolean("alphaToCoverage", true),
            reversedZDepthBuffer = o.optBoolean("reversedZDepthBuffer", true),
            robustBufferAccess = o.optBoolean("robustBufferAccess", true),
            asyncShaderCompile = o.optBoolean("asyncShaderCompile", true),
            shaderDiskCacheEnabled = o.optBoolean("shaderDiskCacheEnabled", true),
            preserveDrawingBuffer = o.optBoolean("preserveDrawingBuffer", false),
            desynchronizedLowLatency = o.optBoolean("desynchronizedLowLatency", false),
            willReadFrequentlyHint = o.optBoolean("willReadFrequentlyHint", false),
            colorSpace = enumByName(o.optString("colorSpace"), CanvasColorSpace.SRGB),
            toneMappingMode = enumByName(o.optString("toneMappingMode"), ToneMappingMode.STANDARD),
            hdrDisplaySupport = o.optBoolean("hdrDisplaySupport", true),
            webGpuSubgroupsEnabled = o.optBoolean("webGpuSubgroupsEnabled", true),
            webGpuF16Enabled = o.optBoolean("webGpuF16Enabled", true),
            powerSaveOverride = o.optBoolean("powerSaveOverride", false),
            autoDriverWorkarounds = o.optBoolean("autoDriverWorkarounds", true),
            softwareFallbackAllowed = o.optBoolean("softwareFallbackAllowed", true),
            vramLimitMbPerOrigin = o.optInt("vramLimitMbPerOrigin", 512),
            watchdogTimeoutMs = o.optInt("watchdogTimeoutMs", 5000),
            shaderCompileLimitMs = o.optInt("shaderCompileLimitMs", 3000),
            crashCircuitBreakerThreshold = o.optInt("crashCircuitBreakerThreshold", 3),
            dynamicResTargetFps = o.optInt("dynamicResTargetFps", 60),
            wireframeDiagnosticMode = o.optBoolean("wireframeDiagnosticMode", false),
            overdrawHeatmapMode = o.optBoolean("overdrawHeatmapMode", false),
            callTraceCaptureEnabled = o.optBoolean("callTraceCaptureEnabled", false),
            webXrFoveatedEnabled = o.optBoolean("webXrFoveatedEnabled", true),
            webXrHitTestEnabled = o.optBoolean("webXrHitTestEnabled", true),
            preferredXrMode = enumByName(o.optString("preferredXrMode"), WebXrSessionMode.INLINE)
        )
    }.getOrNull() ?: GpuProSettings()

    fun saveSettings(s: GpuProSettings) {
        val o = JSONObject().apply {
            put("powerPreference", s.powerPreference.name)
            put("contextPriority", s.contextPriority.name)
            put("forceWebgl1Fallback", s.forceWebgl1Fallback)
            put("maskDebugRendererInfo", s.maskDebugRendererInfo)
            put("msaaSamples", s.msaaSamples)
            put("anisotropyMax", s.anisotropyMax)
            put("alphaToCoverage", s.alphaToCoverage)
            put("reversedZDepthBuffer", s.reversedZDepthBuffer)
            put("robustBufferAccess", s.robustBufferAccess)
            put("asyncShaderCompile", s.asyncShaderCompile)
            put("shaderDiskCacheEnabled", s.shaderDiskCacheEnabled)
            put("preserveDrawingBuffer", s.preserveDrawingBuffer)
            put("desynchronizedLowLatency", s.desynchronizedLowLatency)
            put("willReadFrequentlyHint", s.willReadFrequentlyHint)
            put("colorSpace", s.colorSpace.name)
            put("toneMappingMode", s.toneMappingMode.name)
            put("hdrDisplaySupport", s.hdrDisplaySupport)
            put("webGpuSubgroupsEnabled", s.webGpuSubgroupsEnabled)
            put("webGpuF16Enabled", s.webGpuF16Enabled)
            put("powerSaveOverride", s.powerSaveOverride)
            put("autoDriverWorkarounds", s.autoDriverWorkarounds)
            put("softwareFallbackAllowed", s.softwareFallbackAllowed)
            put("vramLimitMbPerOrigin", s.vramLimitMbPerOrigin)
            put("watchdogTimeoutMs", s.watchdogTimeoutMs)
            put("shaderCompileLimitMs", s.shaderCompileLimitMs)
            put("crashCircuitBreakerThreshold", s.crashCircuitBreakerThreshold)
            put("dynamicResTargetFps", s.dynamicResTargetFps)
            put("wireframeDiagnosticMode", s.wireframeDiagnosticMode)
            put("overdrawHeatmapMode", s.overdrawHeatmapMode)
            put("callTraceCaptureEnabled", s.callTraceCaptureEnabled)
            put("webXrFoveatedEnabled", s.webXrFoveatedEnabled)
            put("webXrHitTestEnabled", s.webXrHitTestEnabled)
            put("preferredXrMode", s.preferredXrMode.name)
        }
        prefs.edit().putString("settings", o.toString()).apply()
    }

    fun loadWgslSource(): String =
        prefs.getString("wgsl_source", null)?.takeIf { it.isNotBlank() } ?: DEFAULT_WGSL_SAMPLE

    fun saveWgslSource(source: String) {
        prefs.edit().putString("wgsl_source", source).apply()
    }

    fun loadShaderCache(): List<ShaderCacheEntry> = runCatching {
        val raw = prefs.getString("shader_cache", null) ?: return emptyList()
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    ShaderCacheEntry(
                        cacheKey = o.optString("cacheKey"),
                        label = o.optString("label"),
                        stageSummary = o.optString("stageSummary"),
                        sizeBytes = o.optInt("sizeBytes"),
                        cachedAtMs = o.optLong("cachedAtMs")
                    )
                )
            }
        }
    }.getOrNull().orEmpty()

    fun saveShaderCache(entries: List<ShaderCacheEntry>) {
        val arr = JSONArray()
        entries.take(24).forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("cacheKey", e.cacheKey)
                    put("label", e.label)
                    put("stageSummary", e.stageSummary)
                    put("sizeBytes", e.sizeBytes)
                    put("cachedAtMs", e.cachedAtMs)
                }
            )
        }
        prefs.edit().putString("shader_cache", arr.toString()).apply()
    }

    fun loadCrashCount(): Int = prefs.getInt("crash_count", 0)

    fun saveCrashCount(count: Int) {
        prefs.edit().putInt("crash_count", count.coerceAtLeast(0)).apply()
    }

    fun clearCache() {
        prefs.edit().remove("shader_cache").apply()
    }

    private inline fun <reified T : Enum<T>> enumByName(name: String, fallback: T): T =
        runCatching { enumValueOf<T>(name) }.getOrDefault(fallback)
}
