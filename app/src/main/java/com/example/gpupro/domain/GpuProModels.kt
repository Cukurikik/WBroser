package com.example.gpupro.domain

import kotlinx.serialization.Serializable

@Serializable
enum class GpuPowerPreference(val value: String, val label: String) {
    DEFAULT("default", "Otomatis"),
    LOW_POWER("low-power", "Hemat Daya"),
    HIGH_PERFORMANCE("high-performance", "Performa Tinggi")
}

@Serializable
enum class GpuContextPriority(val value: String, val label: String) {
    LOW("low", "Rendah"),
    MEDIUM("medium", "Normal"),
    HIGH("high", "Tinggi")
}

@Serializable
enum class CanvasColorSpace(val value: String, val label: String) {
    SRGB("srgb", "sRGB"),
    DISPLAY_P3("display-p3", "Display-P3")
}

@Serializable
enum class ToneMappingMode(val value: String, val label: String) {
    STANDARD("standard", "Standard"),
    EXTENDED("extended", "Extended HDR")
}

@Serializable
enum class WebXrSessionMode(val value: String, val label: String) {
    INLINE("inline", "Inline"),
    IMMERSIVE_VR("immersive-vr", "VR Stereoskopik"),
    IMMERSIVE_AR("immersive-ar", "AR Passthrough")
}

@Serializable
data class GpuProSettings(
    val powerPreference: GpuPowerPreference = GpuPowerPreference.DEFAULT,
    val contextPriority: GpuContextPriority = GpuContextPriority.MEDIUM,
    val forceWebgl1Fallback: Boolean = false,
    val maskDebugRendererInfo: Boolean = true,
    val msaaSamples: Int = 4,
    val anisotropyMax: Int = 16,
    val alphaToCoverage: Boolean = true,
    val reversedZDepthBuffer: Boolean = true,
    val robustBufferAccess: Boolean = true,
    val asyncShaderCompile: Boolean = true,
    val shaderDiskCacheEnabled: Boolean = true,
    val preserveDrawingBuffer: Boolean = false,
    val desynchronizedLowLatency: Boolean = false,
    val willReadFrequentlyHint: Boolean = false,
    val colorSpace: CanvasColorSpace = CanvasColorSpace.SRGB,
    val toneMappingMode: ToneMappingMode = ToneMappingMode.STANDARD,
    val hdrDisplaySupport: Boolean = true,
    val webGpuSubgroupsEnabled: Boolean = true,
    val webGpuF16Enabled: Boolean = true,
    val powerSaveOverride: Boolean = false,
    val autoDriverWorkarounds: Boolean = true,
    val softwareFallbackAllowed: Boolean = true,
    val vramLimitMbPerOrigin: Int = 512,
    val watchdogTimeoutMs: Int = 5000,
    val shaderCompileLimitMs: Int = 3000,
    val crashCircuitBreakerThreshold: Int = 3,
    val dynamicResTargetFps: Int = 60,
    val wireframeDiagnosticMode: Boolean = false,
    val overdrawHeatmapMode: Boolean = false,
    val callTraceCaptureEnabled: Boolean = false,
    val webXrFoveatedEnabled: Boolean = true,
    val webXrHitTestEnabled: Boolean = true,
    val preferredXrMode: WebXrSessionMode = WebXrSessionMode.INLINE
)

@Serializable
data class GpuDriverWorkaround(
    val id: String,
    val targetPattern: String,
    val description: String,
    val active: Boolean
)

@Serializable
data class GpuHardwareReport(
    val probedAtMs: Long = 0L,
    val probeSucceeded: Boolean = false,
    val probeError: String = "",
    val glVendor: String = "Belum dipindai",
    val glRenderer: String = "Belum dipindai",
    val glVersion: String = "—",
    val glslVersion: String = "—",
    val eglVendor: String = "—",
    val eglVersion: String = "—",
    val isSoftwareRasterizer: Boolean = false,
    val vulkanAvailable: Boolean = false,
    val vulkanLevel: Int = 0,
    val vulkanComputeSupported: Boolean = false,
    val maxTextureSize: Int = 0,
    val maxCubeMapSize: Int = 0,
    val maxRenderBufferSize: Int = 0,
    val maxVertexAttribs: Int = 0,
    val maxCombinedTexUnits: Int = 0,
    val maxSamples: Int = 0,
    val maxAnisotropy: Float = 1f,
    val maxColorAttachments: Int = 1,
    val supportsAstc: Boolean = false,
    val supportsEtc2: Boolean = false,
    val supportsS3tc: Boolean = false,
    val supportsBptc: Boolean = false,
    val supportsRgba16f: Boolean = false,
    val supportsRgba32f: Boolean = false,
    val supportsDepth32f: Boolean = false,
    val supportsRg11b10ufloat: Boolean = false,
    val supportsFloatBlend: Boolean = false,
    val supportsFenceSync: Boolean = false,
    val supportsHalfFloatVertex: Boolean = false,
    val supportsTextureSwizzle: Boolean = false,
    val supportsDualSourceBlend: Boolean = false,
    val supportsBlendMinMax: Boolean = false,
    val displayHdrSupported: Boolean = false,
    val wideColorGamutSupported: Boolean = false,
    val refreshRateHz: Float = 60f,
    val totalDeviceRamMb: Long = 0L,
    val extensions: List<String> = emptyList(),
    val appliedWorkarounds: List<GpuDriverWorkaround> = emptyList()
)

@Serializable
data class UniformAlignmentIssue(
    val structName: String,
    val fieldName: String,
    val declaredType: String,
    val expectedAlignBytes: Int,
    val message: String
)

@Serializable
data class WgslCompileResult(
    val valid: Boolean = false,
    val cacheKey: String = "",
    val stageSummary: String = "",
    val entryPoints: List<String> = emptyList(),
    val bindGroupCount: Int = 0,
    val uniformBufferCount: Int = 0,
    val storageBufferCount: Int = 0,
    val storageTextureCount: Boolean = false,
    val usesF16: Boolean = false,
    val usesSubgroups: Boolean = false,
    val workgroupSize: String = "—",
    val uniformIssues: List<UniformAlignmentIssue> = emptyList(),
    val warnings: List<String> = emptyList(),
    val errors: List<String> = emptyList(),
    val spirvIrPreview: String = "",
    val compileDurationMs: Double = 0.0
)

@Serializable
data class ShaderCacheEntry(
    val cacheKey: String,
    val label: String,
    val stageSummary: String,
    val sizeBytes: Int,
    val cachedAtMs: Long
)

@Serializable
data class GpuComputeBenchResult(
    val ranAtMs: Long = 0L,
    val itemCount: Int = 0,
    val iterations: Int = 0,
    val durationMs: Double = 0.0,
    val throughputMops: Double = 0.0,
    val checksum: String = "—",
    val recommendedScale: Float = 1.0f,
    val notes: String = ""
)

@Serializable
data class GpuCallTraceEntry(
    val seq: Int,
    val command: String,
    val durationUs: Int,
    val detail: String
)

@Serializable
data class GpuFeatureMatrixItem(
    val name: String,
    val category: String,
    val status: String,
    val note: String
)

@Serializable
data class GpuProUiState(
    val settings: GpuProSettings = GpuProSettings(),
    val hardware: GpuHardwareReport = GpuHardwareReport(),
    val isProbing: Boolean = false,
    val wgslSource: String = DEFAULT_WGSL_SAMPLE,
    val lastCompile: WgslCompileResult? = null,
    val shaderCache: List<ShaderCacheEntry> = emptyList(),
    val computeBench: GpuComputeBenchResult? = null,
    val isBenchmarking: Boolean = false,
    val crashCount: Int = 0,
    val circuitBreakerTripped: Boolean = false,
    val vramUsedMbEstimate: Int = 0,
    val avgFrameMs: Float = 16.6f,
    val frameTimelineMs: List<Float> = emptyList(),
    val vramTimelineMb: List<Float> = emptyList(),
    val callTrace: List<GpuCallTraceEntry> = emptyList(),
    val extensionFilter: String = "",
    val webViewHookStatus: String = "Siap diterapkan",
    val statusMessage: String = ""
)

const val DEFAULT_WGSL_SAMPLE = """enable f16;

struct CameraUniform {
    viewProj : mat4x4<f32>,
    tint     : vec3<f32>,
    time     : f32,
};

@group(0) @binding(0) var<uniform> camera : CameraUniform;
@group(0) @binding(1) var<storage, read_write> particles : array<vec4<f32>>;

@compute @workgroup_size(64, 1, 1)
fn main(@builtin(global_invocation_id) gid : vec3<u32>) {
    let idx = gid.x;
    if (idx >= arrayLength(&particles)) {
        return;
    }
    var p = particles[idx];
    p.y = p.y + sin(camera.time + f32(idx) * 0.05) * 0.01;
    particles[idx] = p;
}"""
