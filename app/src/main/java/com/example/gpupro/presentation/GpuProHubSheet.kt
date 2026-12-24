package com.example.gpupro.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gpupro.domain.CanvasColorSpace
import com.example.gpupro.domain.GpuContextPriority
import com.example.gpupro.domain.GpuHardwareProbe
import com.example.gpupro.domain.GpuPowerPreference
import com.example.gpupro.domain.GpuProUiState
import com.example.gpupro.domain.ToneMappingMode
import com.example.gpupro.domain.WebXrSessionMode
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WbSuccess
import com.example.ui.theme.WbWarning

@Composable
fun GpuProHubSheetContent(
    state: GpuProUiState,
    initialTab: Int = 0,
    vm: GpuProViewModel,
    onApplyWebViewHook: () -> Unit,
    onExportReport: () -> Unit,
    onClose: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 3)) }
    val tabs = listOf("Ringkasan", "Pipeline", "Shader", "Diagnostik")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 720.dp)
            .padding(horizontal = 18.dp)
    ) {
        // Editorial Sheet Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Grafis & GPU",
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 22.sp,
                    letterSpacing = (-0.4).sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "WebGL · WebGPU · Komputasi & Telemetri",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = { vm.refreshHardwareProbe() },
                modifier = Modifier.testTag("gpu_probe_refresh_btn")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = "Pindai ulang GPU", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, contentDescription = "Tutup panel GPU", tint = MaterialTheme.colorScheme.onSurface)
            }
        }

        // Status Feedback Strip
        if (state.statusMessage.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.7.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
            ) {
                Text(
                    text = state.statusMessage,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Quiet Underline Navigation Tabs
        Column {
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp), modifier = Modifier.fillMaxWidth()) {
                tabs.forEachIndexed { idx, label ->
                    val active = selectedTab == idx
                    Column(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { selectedTab = idx }
                            .padding(vertical = 4.dp)
                            .testTag("gpu_tab_$idx")
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .width(if (active) 28.dp else 0.dp)
                                .height(2.dp)
                                .background(if (active) MaterialTheme.colorScheme.onSurface else Color.Transparent, RoundedCornerShape(999.dp))
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }

        // Tab Content Body
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 14.dp)
        ) {
            when (selectedTab) {
                0 -> GpuOverviewTab(state, vm)
                1 -> GpuPipelineTab(state, vm)
                2 -> GpuShaderComputeTab(state, vm)
                3 -> GpuDiagnosticsTab(state, vm, onApplyWebViewHook, onExportReport)
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GpuOverviewTab(state: GpuProUiState, vm: GpuProViewModel) {
    val hw = state.hardware
    val featureMatrix = remember(hw) { GpuHardwareProbe.buildFeatureMatrix(hw) }

    // Hardware Identity Card
    GpuHairlineCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Icon(Icons.Filled.Memory, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (state.isProbing) "Memindai perangkat keras..." else hw.glRenderer,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${hw.glVendor} · ${if (hw.isSoftwareRasterizer) "Software Rasterizer" else "Akselerasi Perangkat Keras"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusDotPill(
                label = if (state.circuitBreakerTripped) "AMAN" else if (hw.probeSucceeded) "AKTIF" else "INFO",
                color = if (state.circuitBreakerTripped) WbWarning else if (hw.probeSucceeded) WbSuccess else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(10.dp))
        HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(10.dp))
        InfoRow("Versi GLES", hw.glVersion)
        InfoRow("Versi GLSL", hw.glslVersion)
        InfoRow("EGL Runtime", "${hw.eglVendor} (${hw.eglVersion})")
        InfoRow("Vulkan", if (hw.vulkanAvailable) "Level ${hw.vulkanLevel} · Compute ${if (hw.vulkanComputeSupported) "Ya" else "Tidak"}" else "Tidak dilaporkan")
        InfoRow("Layar", "${"%.1f".format(hw.refreshRateHz)} Hz · ${if (hw.displayHdrSupported) "HDR" else "SDR"} · ${if (hw.wideColorGamutSupported) "Wide P3" else "sRGB"}")
    }

    // VRAM & Limits Grid
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        MetricMiniCard("TEKSTUR MAKS", "${hw.maxTextureSize}px", "Cube ${hw.maxCubeMapSize}px", Modifier.weight(1f))
        MetricMiniCard("MSAA / ANISO", "${hw.maxSamples}x / ${"%.0f".format(hw.maxAnisotropy)}x", "MRT ${hw.maxColorAttachments} target", Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        MetricMiniCard("VERTEX ATTR", "${hw.maxVertexAttribs}", "${hw.maxCombinedTexUnits} unit tekstur", Modifier.weight(1f))
        MetricMiniCard("FRAME BUDGET", "${"%.1f".format(state.avgFrameMs)} ms", "Target ${state.settings.dynamicResTargetFps} FPS", Modifier.weight(1f))
    }

    // VRAM Budget Progress
    GpuHairlineCard {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("ANGGARAN VRAM PER ORIGIN", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            Text("${state.vramUsedMbEstimate} / ${state.settings.vramLimitMbPerOrigin} MB", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { (state.vramUsedMbEstimate.toFloat() / state.settings.vramLimitMbPerOrigin.coerceAtLeast(1)).coerceIn(0f, 1f) },
            color = MaterialTheme.colorScheme.secondary,
            trackColor = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(999.dp))
        )
        Spacer(Modifier.height(10.dp))
        Text("LINIMASA FRAME PACING", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        MinimalSparkline(
            values = state.frameTimelineMs.ifEmpty { listOf(16.6f, 16.4f, 16.8f, 16.5f) },
            strokeColor = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.fillMaxWidth().height(52.dp)
        )
    }

    // Format Support Badges
    GpuHairlineCard {
        Text("FORMAT TEKSTUR & RENDER BUFFER", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FormatPill("ASTC", hw.supportsAstc)
            FormatPill("ETC2", hw.supportsEtc2)
            FormatPill("S3TC / BCn", hw.supportsS3tc)
            FormatPill("BPTC", hw.supportsBptc)
            FormatPill("RGBA16F", hw.supportsRgba16f)
            FormatPill("RGBA32F", hw.supportsRgba32f)
            FormatPill("Depth32F", hw.supportsDepth32f)
            FormatPill("RG11B10", hw.supportsRg11b10ufloat)
            FormatPill("FenceSync", hw.supportsFenceSync)
            FormatPill("HalfFloat", hw.supportsHalfFloatVertex)
            FormatPill("Swizzle", hw.supportsTextureSwizzle)
            FormatPill("Min/Max Blend", hw.supportsBlendMinMax)
            FormatPill("DualSource", hw.supportsDualSourceBlend)
        }
    }

    // Honest Platform Capability Matrix
    GpuHairlineCard {
        Text("MATRIKS KOMPATIBILITAS PLATFORM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        featureMatrix.forEachIndexed { idx, item ->
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.name, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                    Text(item.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.width(8.dp))
                Text(item.status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
            }
            if (idx < featureMatrix.lastIndex) {
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }

    if (state.circuitBreakerTripped) {
        OutlinedButton(
            onClick = { vm.resetSubsystem() },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Pulihkan Akselerasi Perangkat Keras")
        }
    }
}

@Composable
private fun GpuPipelineTab(state: GpuProUiState, vm: GpuProViewModel) {
    val cfg = state.settings

    GpuHairlineCard {
        Text("PREFERENSI ADAPTER & KONTEKS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        SegmentRow(
            options = GpuPowerPreference.entries.map { it to it.label },
            selected = cfg.powerPreference,
            onSelect = { p -> vm.updateSettings { it.copy(powerPreference = p) } }
        )
        Spacer(Modifier.height(10.dp))
        Text("PRIORITAS KONTEKS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        SegmentRow(
            options = GpuContextPriority.entries.map { it to it.label },
            selected = cfg.contextPriority,
            onSelect = { p -> vm.updateSettings { it.copy(contextPriority = p) } }
        )
        Spacer(Modifier.height(10.dp))
        Text("RUANG WARNA & TONE MAPPING", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        SegmentRow(
            options = CanvasColorSpace.entries.map { it to it.label },
            selected = cfg.colorSpace,
            onSelect = { c -> vm.updateSettings { it.copy(colorSpace = c) } }
        )
        Spacer(Modifier.height(6.dp))
        SegmentRow(
            options = ToneMappingMode.entries.map { it to it.label },
            selected = cfg.toneMappingMode,
            onSelect = { m -> vm.updateSettings { it.copy(toneMappingMode = m) } }
        )
        Spacer(Modifier.height(10.dp))
        Text("MODE WEBXR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        SegmentRow(
            options = WebXrSessionMode.entries.map { it to it.label },
            selected = cfg.preferredXrMode,
            onSelect = { m -> vm.updateSettings { it.copy(preferredXrMode = m) } }
        )
    }

    GpuHairlineCard {
        Text("KEBIJAKAN RENDER, PRIVASI & KEAMANAN", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        ToggleRow("Samarkan Info Model GPU", "Lindungi sidik jari WEBGL_debug_renderer_info", cfg.maskDebugRendererInfo) {
            vm.updateSettings { s -> s.copy(maskDebugRendererInfo = it) }
        }
        ToggleRow("Paksa Mode Hemat Daya", "Override semua tab ke GPU low-power", cfg.powerSaveOverride) {
            vm.updateSettings { s -> s.copy(powerSaveOverride = it) }
        }
        ToggleRow("Fallback WebGL 1.0", "Nonaktifkan konteks WebGL2 untuk uji kompatibilitas", cfg.forceWebgl1Fallback) {
            vm.updateSettings { s -> s.copy(forceWebgl1Fallback = it) }
        }
        ToggleRow("Robust Buffer Access", "Cegah akses shader di luar batas array", cfg.robustBufferAccess) {
            vm.updateSettings { s -> s.copy(robustBufferAccess = it) }
        }
        ToggleRow("Reversed-Z Depth Buffer", "Reduksi z-fighting pada adegan jarak jauh", cfg.reversedZDepthBuffer) {
            vm.updateSettings { s -> s.copy(reversedZDepthBuffer = it) }
        }
        ToggleRow("Alpha-to-Coverage", "Transparansi halus berbasis sampel MSAA", cfg.alphaToCoverage) {
            vm.updateSettings { s -> s.copy(alphaToCoverage = it) }
        }
        ToggleRow("Kompilasi Shader Asinkron", "Hindari freeze UI saat memuat adegan berat", cfg.asyncShaderCompile) {
            vm.updateSettings { s -> s.copy(asyncShaderCompile = it) }
        }
        ToggleRow("Cache Biner Shader Disk", "Simpan hash modul shader untuk muat ulang cepat", cfg.shaderDiskCacheEnabled) {
            vm.updateSettings { s -> s.copy(shaderDiskCacheEnabled = it) }
        }
        ToggleRow("Preserve Drawing Buffer", "Pertahankan frame terakhir untuk aplikasi gambar", cfg.preserveDrawingBuffer) {
            vm.updateSettings { s -> s.copy(preserveDrawingBuffer = it) }
        }
        ToggleRow("Kanvas Latensi Rendah", "Mode desynchronized untuk stylus & game", cfg.desynchronizedLowLatency) {
            vm.updateSettings { s -> s.copy(desynchronizedLowLatency = it) }
        }
        ToggleRow("willReadFrequently Hint", "Jalur CPU cepat untuk getImageData 2D", cfg.willReadFrequentlyHint) {
            vm.updateSettings { s -> s.copy(willReadFrequentlyHint = it) }
        }
        ToggleRow("WebGPU Subgroups & F16", "Izinkan operasi paralel & presisi setengah", cfg.webGpuSubgroupsEnabled && cfg.webGpuF16Enabled) {
            vm.updateSettings { s -> s.copy(webGpuSubgroupsEnabled = it, webGpuF16Enabled = it) }
        }
        ToggleRow("WebXR Foveated & Hit-Test", "Optimasi tepi pandangan & jangkar AR", cfg.webXrFoveatedEnabled) {
            vm.updateSettings { s -> s.copy(webXrFoveatedEnabled = it, webXrHitTestEnabled = it) }
        }
    }

    // Driver Workaround Database
    GpuHairlineCard {
        Text("PENAMBAL BUG DRIVER OTOMATIS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        state.hardware.appliedWorkarounds.forEach { w ->
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .padding(top = 5.dp)
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (w.active) WbSuccess else MaterialTheme.colorScheme.outlineVariant)
                )
                Spacer(Modifier.width(9.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(w.id, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text(w.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    // Searchable Extensions Inspector
    val filteredExts = remember(state.hardware.extensions, state.extensionFilter) {
        val q = state.extensionFilter.trim().lowercase()
        if (q.isEmpty()) state.hardware.extensions
        else state.hardware.extensions.filter { it.lowercase().contains(q) }
    }
    GpuHairlineCard {
        Text("EKSTENSI GPU AKTIF (${filteredExts.size})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .border(0.6.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(8.dp))
            BasicTextField(
                value = state.extensionFilter,
                onValueChange = { vm.setExtensionFilter(it) },
                singleLine = true,
                textStyle = TextStyle(fontFamily = MonoFontFamily, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.secondary),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    if (state.extensionFilter.isEmpty()) {
                        Text("Filter ekstensi GLES...", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    inner()
                }
            )
        }
        Spacer(Modifier.height(8.dp))
        filteredExts.take(28).forEach { ext ->
            Text(ext, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 2.dp))
        }
        if (filteredExts.size > 28) {
            Text("+${filteredExts.size - 28} ekstensi lainnya (ekspor laporan untuk daftar penuh).", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
        }
    }
}

@Composable
private fun GpuShaderComputeTab(state: GpuProUiState, vm: GpuProViewModel) {
    // WGSL Editor & Validator
    GpuHairlineCard {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("EDITOR & VALIDATOR WGSL", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            Text(
                state.lastCompile?.stageSummary?.uppercase() ?: "SIAP",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 160.dp, max = 240.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .border(0.7.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                .padding(10.dp)
        ) {
            BasicTextField(
                value = state.wgslSource,
                onValueChange = { vm.updateWgslSource(it) },
                textStyle = TextStyle(
                    fontFamily = MonoFontFamily,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.secondary),
                modifier = Modifier.fillMaxWidth().testTag("gpu_wgsl_editor")
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { vm.compileWgsl(saveToCache = true) },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                modifier = Modifier.weight(1f).testTag("gpu_compile_wgsl_btn")
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Validasi & Cache")
            }
            OutlinedButton(
                onClick = { vm.clearShaderCache() },
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = "Bersihkan cache", modifier = Modifier.size(16.dp))
            }
        }
    }

    // Compile Result & Uniform Alignment Guard
    state.lastCompile?.let { res ->
        GpuHairlineCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (res.valid) "STATUS: VALID · ${res.cacheKey}" else "STATUS: GALAT VALIDASI",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (res.valid) WbSuccess else MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f)
                )
                Text("${"%.2f".format(res.compileDurationMs)} ms", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(6.dp))
            InfoRow("Entry Points", res.entryPoints.joinToString(", ").ifBlank { "—" })
            InfoRow("Bind Groups / Uniform / Storage", "${res.bindGroupCount} group · ${res.uniformBufferCount} uniform · ${res.storageBufferCount} storage")
            InfoRow("Workgroup Size", res.workgroupSize)
            res.errors.forEach { err ->
                Text("• $err", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            res.warnings.forEach { warn ->
                Text("• $warn", style = MaterialTheme.typography.bodySmall, color = WbWarning)
            }
            res.uniformIssues.forEach { issue ->
                Text("• Align ${issue.structName}.${issue.fieldName}: ${issue.message}", style = MaterialTheme.typography.labelSmall, color = WbWarning)
            }
            if (res.spirvIrPreview.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = res.spirvIrPreview,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }

    // Parallel Compute Benchmark & Dynamic Resolution Scaling Hook
    GpuHairlineCard {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text("BENCHMARK KOMPUTASI PARTIKEL", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Uji laju 16.384 partikel & rekomendasi resolusi dinamis", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            }
            Button(
                onClick = { vm.runComputeBenchmark() },
                enabled = !state.isBenchmarking,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                modifier = Modifier.testTag("gpu_run_bench_btn")
            ) {
                Text(if (state.isBenchmarking) "Uji..." else "Jalankan")
            }
        }
        state.computeBench?.let { b ->
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(8.dp))
            InfoRow("Durasi", "${"%.2f".format(b.durationMs)} ms")
            InfoRow("Throughput", "${"%.1f".format(b.throughputMops)} MOPS")
            InfoRow("Checksum", b.checksum)
            InfoRow("Skala Resolusi", "${(b.recommendedScale * 100).toInt()}%")
            Text(b.notes, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
        }
    }

    // Shader Disk Cache
    if (state.shaderCache.isNotEmpty()) {
        GpuHairlineCard {
            Text("CACHE SHADER LOKAL (${state.shaderCache.size})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            state.shaderCache.forEach { entry ->
                InfoRow("${entry.cacheKey} · ${entry.stageSummary}", "${entry.sizeBytes} B")
            }
        }
    }
}

@Composable
private fun GpuDiagnosticsTab(
    state: GpuProUiState,
    vm: GpuProViewModel,
    onApplyWebViewHook: () -> Unit,
    onExportReport: () -> Unit
) {
    val cfg = state.settings

    GpuHairlineCard {
        Text("MODE DIAGNOSTIK & OVERLAY LIVE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        ToggleRow("Mode Wireframe", "Sorot garis batas elemen & kanvas di halaman aktif", cfg.wireframeDiagnosticMode) {
            vm.updateSettings { s -> s.copy(wireframeDiagnosticMode = it) }
        }
        ToggleRow("Heatmap Overdraw", "Visualisasi tumpang tindih lapisan transparan", cfg.overdrawHeatmapMode) {
            vm.updateSettings { s -> s.copy(overdrawHeatmapMode = it) }
        }
        ToggleRow("Perekam Call Trace", "Tangkap panggilan drawElements pada WebGL aktif", cfg.callTraceCaptureEnabled) {
            vm.updateSettings { s -> s.copy(callTraceCaptureEnabled = it) }
        }
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = onApplyWebViewHook,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
            modifier = Modifier.fillMaxWidth().testTag("gpu_apply_hook_btn")
        ) {
            Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(7.dp))
            Text("Terapkan ke Tab Aktif")
        }
        Spacer(Modifier.height(4.dp))
        Text("Status Hook: ${state.webViewHookStatus}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

    // Call Trace Capture Viewer
    GpuHairlineCard {
        Text("JEJAK PANGGILAN TERAKHIR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        state.callTrace.take(8).forEachIndexed { idx, entry ->
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("#${entry.seq}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(28.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(entry.command, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text(entry.detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("${entry.durationUs} µs", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
            }
            if (idx < state.callTrace.take(8).lastIndex) {
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }

    // Crash Circuit Breaker & Export
    GpuHairlineCard {
        Text("KEANDALAN & EKSPOR LAPORAN", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        InfoRow("Crash Circuit Breaker", "${state.crashCount} / ${cfg.crashCircuitBreakerThreshold} (${if (state.circuitBreakerTripped) "TRIPPED" else "Normal"})")
        InfoRow("Watchdog Shader", "${cfg.watchdogTimeoutMs} ms · Compile ${cfg.shaderCompileLimitMs} ms")
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { vm.resetSubsystem() },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text("Reset GPU")
            }
            Button(
                onClick = onExportReport,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                modifier = Modifier.weight(1f).testTag("gpu_export_report_btn")
            ) {
                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Ekspor")
            }
        }
    }
}

@Composable
private fun GpuHairlineCard(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(0.75.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp)) { content() }
    }
}

@Composable
private fun MetricMiniCard(label: String, value: String, meta: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.border(0.75.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Spacer(Modifier.height(4.dp))
            Text(value, fontFamily = DisplayFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
            Text(meta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(10.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun <T> SegmentRow(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
        options.forEach { (value, label) ->
            val active = value == selected
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .border(0.7.dp, if (active) Color.Transparent else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                    .clickable { onSelect(value) }
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun FormatPill(label: String, supported: Boolean) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (supported) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.border(
            0.6.dp,
            if (supported) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            RoundedCornerShape(8.dp)
        )
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(if (supported) WbSuccess else MaterialTheme.colorScheme.outlineVariant)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = if (supported) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
private fun StatusDotPill(label: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.border(0.7.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(999.dp))
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)) {
            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(color))
            Spacer(Modifier.width(5.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun MinimalSparkline(values: List<Float>, strokeColor: Color, modifier: Modifier = Modifier) {
    val lineColor = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier = modifier) {
        if (values.size < 2) return@Canvas
        val minV = (values.minOrNull() ?: 0f) * 0.85f
        val maxV = (values.maxOrNull() ?: 30f).coerceAtLeast(minV + 1f) * 1.1f
        val span = (maxV - minV).coerceAtLeast(1f)
        drawLine(lineColor, Offset(0f, size.height - 1f), Offset(size.width, size.height - 1f), strokeWidth = 1f)
        val path = Path()
        values.forEachIndexed { idx, v ->
            val x = (idx.toFloat() / (values.size - 1)) * size.width
            val y = size.height - ((v - minV) / span) * (size.height - 8f) - 4f
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color = strokeColor, style = Stroke(width = 3f, cap = StrokeCap.Round))
    }
}
