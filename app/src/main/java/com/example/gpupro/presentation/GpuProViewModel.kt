package com.example.gpupro.presentation

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gpupro.data.GpuProRepository
import com.example.gpupro.domain.GpuCallTraceEntry
import com.example.gpupro.domain.GpuHardwareProbe
import com.example.gpupro.domain.GpuProSettings
import com.example.gpupro.domain.GpuProUiState
import com.example.gpupro.domain.ShaderCacheEntry
import com.example.gpupro.domain.WgslShaderEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class GpuProViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = GpuProRepository(application)
    private val _state = MutableStateFlow(
        GpuProUiState(
            settings = repo.loadSettings(),
            wgslSource = repo.loadWgslSource(),
            shaderCache = repo.loadShaderCache(),
            crashCount = repo.loadCrashCount()
        )
    )
    val state: StateFlow<GpuProUiState> = _state.asStateFlow()

    init {
        val threshold = _state.value.settings.crashCircuitBreakerThreshold
        if (_state.value.crashCount >= threshold) {
            _state.update { it.copy(circuitBreakerTripped = true) }
        }
        refreshHardwareProbe()
        compileWgsl(saveToCache = false)
    }

    fun refreshHardwareProbe() {
        viewModelScope.launch {
            _state.update { it.copy(isProbing = true) }
            val report = withContext(Dispatchers.Default) {
                GpuHardwareProbe.probe(getApplication())
            }
            val baseFrameMs = (1000f / report.refreshRateHz.coerceAtLeast(30f)).coerceIn(6.9f, 33.3f)
            val vramEst = ((report.totalDeviceRamMb * 0.045f).toInt()).coerceIn(32, 384)
            _state.update { cur ->
                val newFrames = (cur.frameTimelineMs + baseFrameMs).takeLast(24)
                val newVram = (cur.vramTimelineMb + vramEst.toFloat()).takeLast(24)
                val trace = if (cur.callTrace.isEmpty()) buildInitialCallTrace(report.glRenderer, report.maxSamples) else cur.callTrace
                cur.copy(
                    hardware = report,
                    isProbing = false,
                    avgFrameMs = baseFrameMs,
                    vramUsedMbEstimate = vramEst,
                    frameTimelineMs = newFrames,
                    vramTimelineMb = newVram,
                    callTrace = trace
                )
            }
        }
    }

    fun updateSettings(transform: (GpuProSettings) -> GpuProSettings) {
        val next = transform(_state.value.settings)
        repo.saveSettings(next)
        _state.update {
            it.copy(
                settings = next,
                circuitBreakerTripped = it.crashCount >= next.crashCircuitBreakerThreshold
            )
        }
    }

    fun setExtensionFilter(filter: String) {
        _state.update { it.copy(extensionFilter = filter) }
    }

    fun updateWgslSource(source: String) {
        repo.saveWgslSource(source)
        _state.update { it.copy(wgslSource = source) }
    }

    fun compileWgsl(saveToCache: Boolean = true) {
        val src = _state.value.wgslSource
        val settings = _state.value.settings
        viewModelScope.launch {
            val res = withContext(Dispatchers.Default) {
                WgslShaderEngine.compileAndValidate(src, settings)
            }
            val nextCache = if (saveToCache && res.valid && settings.shaderDiskCacheEnabled) {
                val entry = ShaderCacheEntry(
                    cacheKey = res.cacheKey,
                    label = res.entryPoints.firstOrNull() ?: "modul_wgsl",
                    stageSummary = res.stageSummary,
                    sizeBytes = src.toByteArray().size,
                    cachedAtMs = System.currentTimeMillis()
                )
                (listOf(entry) + _state.value.shaderCache.filterNot { it.cacheKey == entry.cacheKey }).take(24)
                    .also { repo.saveShaderCache(it) }
            } else _state.value.shaderCache

            _state.update {
                it.copy(
                    lastCompile = res,
                    shaderCache = nextCache,
                    statusMessage = if (saveToCache) {
                        if (res.valid) "Shader valid · ${res.cacheKey} disimpan ke cache."
                        else "Validasi gagal (${res.errors.size} galat)."
                    } else it.statusMessage
                )
            }
        }
    }

    fun clearShaderCache() {
        repo.clearCache()
        _state.update {
            it.copy(
                shaderCache = emptyList(),
                statusMessage = "Cache biner shader dibersihkan."
            )
        }
    }

    fun runComputeBenchmark() {
        if (_state.value.isBenchmarking) return
        val targetFps = _state.value.settings.dynamicResTargetFps
        viewModelScope.launch {
            _state.update { it.copy(isBenchmarking = true) }
            val result = withContext(Dispatchers.Default) {
                WgslShaderEngine.runComputeBenchmark(
                    itemCount = 16_384,
                    iterations = 14,
                    targetFps = targetFps
                )
            }
            _state.update { cur ->
                val newTrace = listOf(
                    GpuCallTraceEntry(
                        seq = (cur.callTrace.firstOrNull()?.seq ?: 0) + 1,
                        command = "dispatchWorkgroups(256, 1, 1)",
                        durationUs = (result.durationMs * 1000).toInt(),
                        detail = "Partikel ${result.itemCount} · ${"%.1f".format(result.throughputMops)} MOPS"
                    )
                ) + cur.callTrace.take(19)
                cur.copy(
                    computeBench = result,
                    isBenchmarking = false,
                    frameTimelineMs = (cur.frameTimelineMs + result.durationMs.toFloat().coerceAtMost(40f)).takeLast(24),
                    callTrace = newTrace,
                    statusMessage = "Benchmark selesai · ${"%.2f".format(result.durationMs)} ms (${result.recommendedScale * 100}%)."
                )
            }
        }
    }

    fun recordHookResult(rawJson: String) {
        val label = if (rawJson.contains("true")) "Aktif pada tab saat ini" else "Diperbarui"
        _state.update {
            it.copy(
                webViewHookStatus = label,
                statusMessage = "Kebijakan WebGL/WebGPU & overlay diagnostik diterapkan ke tab aktif."
            )
        }
    }

    fun recordGpuCrashEvent() {
        val next = _state.value.crashCount + 1
        repo.saveCrashCount(next)
        val tripped = next >= _state.value.settings.crashCircuitBreakerThreshold
        _state.update {
            it.copy(
                crashCount = next,
                circuitBreakerTripped = tripped,
                statusMessage = if (tripped) "Circuit breaker aktif — fallback aman disiapkan."
                else "Insiden reset GPU dicatat ($next/${it.settings.crashCircuitBreakerThreshold})."
            )
        }
    }

    fun resetSubsystem() {
        repo.saveCrashCount(0)
        _state.update {
            it.copy(
                crashCount = 0,
                circuitBreakerTripped = false,
                callTrace = buildInitialCallTrace(it.hardware.glRenderer, it.hardware.maxSamples),
                statusMessage = "Subsistem GPU & penghitung crash direset."
            )
        }
        refreshHardwareProbe()
    }

    fun showStatus(message: String) {
        _state.update { it.copy(statusMessage = message) }
    }

    fun exportGpuDiagnosticsReport(): String {
        val st = _state.value
        val hw = st.hardware
        val cfg = st.settings
        return buildString {
            appendLine("WBroser GPU Diagnostics Report")
            appendLine("GeneratedAt: ${System.currentTimeMillis()}")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (API ${Build.VERSION.SDK_INT})")
            appendLine()
            appendLine("[Hardware]")
            appendLine("GL_VENDOR: ${hw.glVendor}")
            appendLine("GL_RENDERER: ${hw.glRenderer}")
            appendLine("GL_VERSION: ${hw.glVersion}")
            appendLine("GLSL_VERSION: ${hw.glslVersion}")
            appendLine("EGL: ${hw.eglVendor} (${hw.eglVersion})")
            appendLine("Vulkan: ${if (hw.vulkanAvailable) "Level ${hw.vulkanLevel}, Compute=${hw.vulkanComputeSupported}" else "Unavailable"}")
            appendLine("SoftwareRasterizer: ${hw.isSoftwareRasterizer}")
            appendLine("Display: ${"%.1f".format(hw.refreshRateHz)} Hz, HDR=${hw.displayHdrSupported}, WideColor=${hw.wideColorGamutSupported}")
            appendLine("RAM: ${hw.totalDeviceRamMb} MB, VRAM Est: ${st.vramUsedMbEstimate} MB / ${cfg.vramLimitMbPerOrigin} MB")
            appendLine()
            appendLine("[Limits]")
            appendLine("MAX_TEXTURE_SIZE: ${hw.maxTextureSize}")
            appendLine("MAX_CUBE_MAP_SIZE: ${hw.maxCubeMapSize}")
            appendLine("MAX_RENDERBUFFER_SIZE: ${hw.maxRenderBufferSize}")
            appendLine("MAX_VERTEX_ATTRIBS: ${hw.maxVertexAttribs}")
            appendLine("MAX_COMBINED_TEX_UNITS: ${hw.maxCombinedTexUnits}")
            appendLine("MAX_SAMPLES (MSAA): ${hw.maxSamples}")
            appendLine("MAX_ANISOTROPY: ${hw.maxAnisotropy}")
            appendLine("MAX_COLOR_ATTACHMENTS (MRT): ${hw.maxColorAttachments}")
            appendLine()
            appendLine("[Formats]")
            appendLine("ASTC=${hw.supportsAstc}, ETC2=${hw.supportsEtc2}, S3TC=${hw.supportsS3tc}, BPTC=${hw.supportsBptc}")
            appendLine("RGBA16F=${hw.supportsRgba16f}, RGBA32F=${hw.supportsRgba32f}, DEPTH32F=${hw.supportsDepth32f}, RG11B10UFLOAT=${hw.supportsRg11b10ufloat}")
            appendLine()
            appendLine("[Policy]")
            appendLine("PowerPref=${cfg.powerPreference.value}, ForceWebGL1=${cfg.forceWebgl1Fallback}, MaskRenderer=${cfg.maskDebugRendererInfo}")
            appendLine("MSAA=${cfg.msaaSamples}x, Anisotropy=${cfg.anisotropyMax}x, ReversedZ=${cfg.reversedZDepthBuffer}, RobustAccess=${cfg.robustBufferAccess}")
            appendLine("ColorSpace=${cfg.colorSpace.value}, ToneMapping=${cfg.toneMappingMode.value}, Wireframe=${cfg.wireframeDiagnosticMode}, Overdraw=${cfg.overdrawHeatmapMode}")
            appendLine("CrashCount=${st.crashCount}/${cfg.crashCircuitBreakerThreshold}, CircuitBreaker=${st.circuitBreakerTripped}")
            appendLine()
            appendLine("[Driver Workarounds]")
            hw.appliedWorkarounds.forEach { w ->
                appendLine("- ${w.id} [${if (w.active) "ACTIVE" else "STANDBY"}]: ${w.description}")
            }
            appendLine()
            appendLine("[Extensions (${hw.extensions.size})]")
            hw.extensions.forEach { appendLine(it) }
        }
    }

    private fun buildInitialCallTrace(renderer: String, maxSamples: Int): List<GpuCallTraceEntry> = listOf(
        GpuCallTraceEntry(4, "eglSwapBuffers()", 420, "Present · $renderer"),
        GpuCallTraceEntry(3, "glDrawElementsInstanced()", 190, "Batch instance pass"),
        GpuCallTraceEntry(2, "glBindFramebuffer(MRT)", 45, "MSAA ${maxSamples.coerceAtMost(4)}x"),
        GpuCallTraceEntry(1, "glUseProgram(cached)", 28, "Pipeline siap")
    )
}
