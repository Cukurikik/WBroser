package com.example.gpupro.domain

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES20
import android.opengl.GLES30
import android.os.Build
import android.view.Display

object GpuHardwareProbe {

    private val KNOWN_WORKAROUNDS = listOf(
        Triple("adreno_6xx_tex_subimage", "adreno", "Hindari partial mipmap sub-upload beruntun pada driver Adreno tertentu."),
        Triple("mali_clear_depth_stencil", "mali", "Normalisasi urutan clear depth+stencil untuk mencegah artefak tile-based GPU."),
        Triple("powervr_precision_highp", "powervr", "Paksa presisi mediump/highp aman pada fragment shader yang berisiko overflow."),
        Triple("swiftshader_sync_fence", "swiftshader", "Aktifkan timeout watchdog lebih longgar saat berjalan di software rasterizer.")
    )

    fun probe(context: Context): GpuHardwareReport {
        val now = System.currentTimeMillis()
        val pm = context.packageManager
        val vulkanAvailable = pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_VERSION) ||
            pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL)
        val vulkanLevel = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
                pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL, 1) -> 1
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
                pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL, 0) -> 0
            else -> if (vulkanAvailable) 0 else -1
        }
        val vulkanCompute = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_COMPUTE)
        } else false

        val displayManager = context.getSystemService(DisplayManager::class.java)
        val defaultDisplay = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
        val refreshRate = defaultDisplay?.refreshRate ?: 60f
        val hdrSupported = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            defaultDisplay?.isHdr == true
        } else false
        val wideColor = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            defaultDisplay?.isWideColorGamut == true
        } else false

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val ramMb = memInfo.totalMem / (1024L * 1024L)

        var eglDisplay: EGLDisplay = EGL14.EGL_NO_DISPLAY
        var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
        var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE
        val prevDisplay = EGL14.eglGetCurrentDisplay()
        val prevDraw = EGL14.eglGetCurrentSurface(EGL14.EGL_DRAW)
        val prevRead = EGL14.eglGetCurrentSurface(EGL14.EGL_READ)
        val prevCtx = EGL14.eglGetCurrentContext()

        return try {
            eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            if (eglDisplay == EGL14.EGL_NO_DISPLAY) {
                return GpuHardwareReport(
                    probedAtMs = now,
                    probeError = "EGL display tidak tersedia",
                    vulkanAvailable = vulkanAvailable,
                    vulkanLevel = vulkanLevel.coerceAtLeast(0),
                    vulkanComputeSupported = vulkanCompute,
                    displayHdrSupported = hdrSupported,
                    wideColorGamutSupported = wideColor,
                    refreshRateHz = refreshRate,
                    totalDeviceRamMb = ramMb
                )
            }
            val version = IntArray(2)
            if (!EGL14.eglInitialize(eglDisplay, version, 0, version, 1)) {
                return GpuHardwareReport(
                    probedAtMs = now,
                    probeError = "eglInitialize gagal",
                    vulkanAvailable = vulkanAvailable,
                    vulkanLevel = vulkanLevel.coerceAtLeast(0),
                    vulkanComputeSupported = vulkanCompute,
                    displayHdrSupported = hdrSupported,
                    wideColorGamutSupported = wideColor,
                    refreshRateHz = refreshRate,
                    totalDeviceRamMb = ramMb
                )
            }
            val eglVendor = EGL14.eglQueryString(eglDisplay, EGL14.EGL_VENDOR).orEmpty().ifBlank { "—" }
            val eglVersionStr = "${version[0]}.${version[1]}"

            val es3Flag = 0x00000040
            val configAttribs = intArrayOf(
                EGL14.EGL_RENDERABLE_TYPE, es3Flag,
                EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
                EGL14.EGL_RED_SIZE, 8,
                EGL14.EGL_GREEN_SIZE, 8,
                EGL14.EGL_BLUE_SIZE, 8,
                EGL14.EGL_ALPHA_SIZE, 8,
                EGL14.EGL_DEPTH_SIZE, 16,
                EGL14.EGL_NONE
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val numConfigs = IntArray(1)
            var isEs3 = EGL14.eglChooseConfig(eglDisplay, configAttribs, 0, configs, 0, 1, numConfigs, 0) && numConfigs[0] > 0
            if (!isEs3) {
                val es2Attribs = intArrayOf(
                    EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                    EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
                    EGL14.EGL_RED_SIZE, 8,
                    EGL14.EGL_GREEN_SIZE, 8,
                    EGL14.EGL_BLUE_SIZE, 8,
                    EGL14.EGL_ALPHA_SIZE, 8,
                    EGL14.EGL_NONE
                )
                EGL14.eglChooseConfig(eglDisplay, es2Attribs, 0, configs, 0, 1, numConfigs, 0)
            }
            val cfg = configs[0] ?: return GpuHardwareReport(
                probedAtMs = now,
                probeError = "Tidak ada EGLConfig kompatibel",
                eglVendor = eglVendor,
                eglVersion = eglVersionStr,
                vulkanAvailable = vulkanAvailable,
                vulkanLevel = vulkanLevel.coerceAtLeast(0),
                vulkanComputeSupported = vulkanCompute,
                displayHdrSupported = hdrSupported,
                wideColorGamutSupported = wideColor,
                refreshRateHz = refreshRate,
                totalDeviceRamMb = ramMb
            )

            val ctxAttribs = intArrayOf(
                EGL14.EGL_CONTEXT_CLIENT_VERSION, if (isEs3) 3 else 2,
                EGL14.EGL_NONE
            )
            eglContext = EGL14.eglCreateContext(eglDisplay, cfg, EGL14.EGL_NO_CONTEXT, ctxAttribs, 0)
            if (eglContext == EGL14.EGL_NO_CONTEXT && isEs3) {
                isEs3 = false
                eglContext = EGL14.eglCreateContext(
                    eglDisplay,
                    cfg,
                    EGL14.EGL_NO_CONTEXT,
                    intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE),
                    0
                )
            }
            val surfaceAttribs = intArrayOf(
                EGL14.EGL_WIDTH, 1,
                EGL14.EGL_HEIGHT, 1,
                EGL14.EGL_NONE
            )
            eglSurface = EGL14.eglCreatePbufferSurface(eglDisplay, cfg, surfaceAttribs, 0)
            if (eglContext == EGL14.EGL_NO_CONTEXT || eglSurface == EGL14.EGL_NO_SURFACE ||
                !EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)
            ) {
                return GpuHardwareReport(
                    probedAtMs = now,
                    probeError = "Gagal membuat konteks offscreen GLES",
                    eglVendor = eglVendor,
                    eglVersion = eglVersionStr,
                    vulkanAvailable = vulkanAvailable,
                    vulkanLevel = vulkanLevel.coerceAtLeast(0),
                    vulkanComputeSupported = vulkanCompute,
                    displayHdrSupported = hdrSupported,
                    wideColorGamutSupported = wideColor,
                    refreshRateHz = refreshRate,
                    totalDeviceRamMb = ramMb
                )
            }

            val vendor = GLES20.glGetString(GLES20.GL_VENDOR).orEmpty().ifBlank { "Unknown" }
            val renderer = GLES20.glGetString(GLES20.GL_RENDERER).orEmpty().ifBlank { "Unknown" }
            val glVersion = GLES20.glGetString(GLES20.GL_VERSION).orEmpty().ifBlank { "—" }
            val glslVersion = GLES20.glGetString(GLES20.GL_SHADING_LANGUAGE_VERSION).orEmpty().ifBlank { "—" }
            val extRaw = GLES20.glGetString(GLES20.GL_EXTENSIONS).orEmpty()
            val extensions = extRaw.split(' ').map { it.trim() }.filter { it.isNotEmpty() }.distinct().sorted()
            val extSet = extensions.map { it.lowercase() }.toSet()

            fun getInt(pname: Int): Int {
                val buf = IntArray(1)
                GLES20.glGetIntegerv(pname, buf, 0)
                return buf[0]
            }

            val maxTex = getInt(GLES20.GL_MAX_TEXTURE_SIZE)
            val maxCube = getInt(GLES20.GL_MAX_CUBE_MAP_TEXTURE_SIZE)
            val maxRb = getInt(GLES20.GL_MAX_RENDERBUFFER_SIZE)
            val maxVert = getInt(GLES20.GL_MAX_VERTEX_ATTRIBS)
            val maxUnits = getInt(GLES20.GL_MAX_COMBINED_TEXTURE_IMAGE_UNITS)
            val maxSamples = if (isEs3) getInt(GLES30.GL_MAX_SAMPLES) else 0
            val maxAttach = if (isEs3) getInt(GLES30.GL_MAX_COLOR_ATTACHMENTS) else 1

            val maxAniso = if ("gl_ext_texture_filter_anisotropic" in extSet) {
                val fbuf = FloatArray(1)
                GLES20.glGetFloatv(0x84FF, fbuf, 0) // GL_MAX_TEXTURE_MAX_ANISOTROPY_EXT
                fbuf[0].coerceAtLeast(1f)
            } else 1f

            val lowerRenderer = "$vendor $renderer".lowercase()
            val isSoftware = lowerRenderer.contains("swiftshader") ||
                lowerRenderer.contains("llvmpipe") ||
                lowerRenderer.contains("software")

            val workarounds = KNOWN_WORKAROUNDS.map { (id, pattern, desc) ->
                GpuDriverWorkaround(
                    id = id,
                    targetPattern = pattern,
                    description = desc,
                    active = lowerRenderer.contains(pattern)
                )
            }

            GpuHardwareReport(
                probedAtMs = now,
                probeSucceeded = true,
                glVendor = vendor,
                glRenderer = renderer,
                glVersion = glVersion,
                glslVersion = glslVersion,
                eglVendor = eglVendor,
                eglVersion = eglVersionStr,
                isSoftwareRasterizer = isSoftware,
                vulkanAvailable = vulkanAvailable,
                vulkanLevel = vulkanLevel.coerceAtLeast(0),
                vulkanComputeSupported = vulkanCompute,
                maxTextureSize = maxTex,
                maxCubeMapSize = maxCube,
                maxRenderBufferSize = maxRb,
                maxVertexAttribs = maxVert,
                maxCombinedTexUnits = maxUnits,
                maxSamples = maxSamples,
                maxAnisotropy = maxAniso,
                maxColorAttachments = maxAttach.coerceAtLeast(1),
                supportsAstc = extSet.any { it.contains("texture_compression_astc") },
                supportsEtc2 = isEs3 || extSet.any { it.contains("etc") },
                supportsS3tc = extSet.any { it.contains("s3tc") || it.contains("dxt") },
                supportsBptc = extSet.any { it.contains("bptc") || it.contains("rgtc") },
                supportsRgba16f = isEs3 || extSet.any { it.contains("color_buffer_half_float") || it.contains("half_float") },
                supportsRgba32f = extSet.any { it.contains("color_buffer_float") || it.contains("texture_float") },
                supportsDepth32f = isEs3 || extSet.any { it.contains("depth_texture") },
                supportsRg11b10ufloat = isEs3 && extSet.any { it.contains("color_buffer_float") },
                supportsFloatBlend = extSet.any { it.contains("float_blend") },
                supportsFenceSync = isEs3 || extSet.any { it.contains("sync") },
                supportsHalfFloatVertex = isEs3 || extSet.any { it.contains("half_float") },
                supportsTextureSwizzle = isEs3,
                supportsDualSourceBlend = extSet.any { it.contains("blend_func_extended") },
                supportsBlendMinMax = isEs3 || extSet.any { it.contains("blend_minmax") },
                displayHdrSupported = hdrSupported,
                wideColorGamutSupported = wideColor,
                refreshRateHz = refreshRate,
                totalDeviceRamMb = ramMb,
                extensions = extensions,
                appliedWorkarounds = workarounds
            )
        } catch (t: Throwable) {
            GpuHardwareReport(
                probedAtMs = now,
                probeError = t.message ?: "Gagal membaca informasi GPU",
                vulkanAvailable = vulkanAvailable,
                vulkanLevel = vulkanLevel.coerceAtLeast(0),
                vulkanComputeSupported = vulkanCompute,
                displayHdrSupported = hdrSupported,
                wideColorGamutSupported = wideColor,
                refreshRateHz = refreshRate,
                totalDeviceRamMb = ramMb
            )
        } finally {
            runCatching {
                if (prevDisplay != EGL14.EGL_NO_DISPLAY && prevCtx != EGL14.EGL_NO_CONTEXT) {
                    EGL14.eglMakeCurrent(prevDisplay, prevDraw, prevRead, prevCtx)
                } else if (eglDisplay != EGL14.EGL_NO_DISPLAY) {
                    EGL14.eglMakeCurrent(eglDisplay, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                }
                if (eglSurface != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(eglDisplay, eglSurface)
                if (eglContext != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(eglDisplay, eglContext)
                if (eglDisplay != EGL14.EGL_NO_DISPLAY) EGL14.eglTerminate(eglDisplay)
            }
        }
    }

    fun buildFeatureMatrix(hw: GpuHardwareReport): List<GpuFeatureMatrixItem> = listOf(
        GpuFeatureMatrixItem("WebGPU & Vulkan", "Pipeline", if (hw.vulkanAvailable) "Tersedia (L${hw.vulkanLevel})" else "Fallback GLES", if (hw.vulkanComputeSupported) "Komputasi Vulkan didukung" else "Gunakan WebGL / Compute simulasi CPU"),
        GpuFeatureMatrixItem("ANGLE / Driver", "Abstraksi", if (hw.probeSucceeded) hw.glVersion else "Belum dipindai", "Android memetakan GLES/ANGLE ke Vulkan atau OpenGL ES native."),
        GpuFeatureMatrixItem("WebXR VR/AR", "Imersif", "Sesuai Runtime", "Memerlukan dukungan OpenXR/ARCore/headset pada peramban & OS."),
        GpuFeatureMatrixItem("OffscreenCanvas", "Worker", "Didukung Chromium", "Rendering Worker terpisah & transfer ImageBitmap zero-copy."),
        GpuFeatureMatrixItem("ASTC / ETC2", "Kompresi", "${if (hw.supportsAstc) "ASTC" else "—"} · ${if (hw.supportsEtc2) "ETC2" else "—"}", "Format kompresi tekstur mobile untuk hemat VRAM."),
        GpuFeatureMatrixItem("BCn (S3TC / BPTC)", "Kompresi", "${if (hw.supportsS3tc) "S3TC" else "—"} · ${if (hw.supportsBptc) "BPTC" else "—"}", "Umumnya tersedia pada GPU desktop."),
        GpuFeatureMatrixItem("RGBA16F / 32F / HDR", "Render", if (hw.supportsRgba16f) "HDR Buffer Siap" else "LDR 8-bit", if (hw.displayHdrSupported) "Layar perangkat mendukung HDR." else "Layar perangkat berprofil SDR."),
        GpuFeatureMatrixItem("DMA-BUF / IOSurface / DXGI", "Interop OS", "Desktop / Sistem", "Berbagi memori lintas proses spesifik Linux, macOS, & Windows.")
    )
}
