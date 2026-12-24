package com.example.render.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.render.domain.ColorGamutMode
import com.example.render.domain.ImageScalingQuality
import com.example.render.domain.RenderUiState

@Composable
fun LayoutGraphicsPanel(
    state: RenderUiState,
    viewModel: RenderViewModel
) {
    val s = state.settings
    val primaryCol = MaterialTheme.colorScheme.primary
    val tertiaryCol = MaterialTheme.colorScheme.tertiary
    val mixedColor = lerp(primaryCol, tertiaryCol, state.colorMixRatio)

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // Color-Mix, Wide Gamut & Conic/Linear Gradient Canvas Preview
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Ruang Warna Wide-Gamut, Color-Mix & Kanvas 2D", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Canvas(modifier = Modifier.fillMaxWidth().height(72.dp)) {
                    drawRoundRect(
                        brush = Brush.linearGradient(listOf(primaryCol, mixedColor, tertiaryCol)),
                        size = Size(size.width * 0.72f, size.height),
                        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                    )
                    drawCircle(
                        brush = Brush.sweepGradient(listOf(primaryCol, tertiaryCol, mixedColor, primaryCol)),
                        radius = size.height * 0.44f,
                        center = Offset(size.width * 0.86f, size.height * 0.5f)
                    )
                }
                Text("Rasio Color-Mix: ${(state.colorMixRatio * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = state.colorMixRatio,
                    onValueChange = { viewModel.updateColorMix(ratio = it) },
                    valueRange = 0f..1f
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    ColorGamutMode.entries.forEach { gm ->
                        FilterChip(
                            selected = s.colorGamutMode == gm,
                            onClick = { viewModel.updateSettings { it.copy(colorGamutMode = gm) } },
                            label = { Text(gm.label) }
                        )
                    }
                }
            }
        }

        // CSS Layout, Grid, Containment & Scroll Physics
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Mesin Tata Letak CSS, Grid & Fisika Gulir", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                RenderToggle("Subgrid, Multi-Kolom & Masonry Layout", s.subgridDebugOverlay || s.multiColumnBalance) { v ->
                    viewModel.updateSettings { it.copy(multiColumnBalance = v, subgridDebugOverlay = v, masonryGridHelper = v) }
                }
                RenderToggle("Sorot Container Queries & Cascade Layers (@layer)", s.containerQueryHighlight) { v ->
                    viewModel.updateSettings { it.copy(containerQueryHighlight = v) }
                }
                RenderToggle("Optimasi content-visibility & CSS Containment", s.contentVisibilityOpt && s.layoutContainmentGuard) { v ->
                    viewModel.updateSettings { it.copy(contentVisibilityOpt = v, layoutContainmentGuard = v) }
                }
                RenderToggle("Scroll-Snap, Sticky Compositor & Scroll Anchoring", s.scrollSnapPhysics && s.scrollAnchoring) { v ->
                    viewModel.updateSettings { it.copy(scrollSnapPhysics = v, stickyCompositorPinning = v, scrollAnchoring = v) }
                }
                RenderToggle("Scrollbar Gutter Stabil & View Transitions", s.scrollbarGutterStable && s.viewTransitionsEnabled) { v ->
                    viewModel.updateSettings { it.copy(scrollbarGutterStable = v, viewTransitionsEnabled = v) }
                }
                RenderToggle("Efek Elastis Overscroll Rubber-Banding", s.overscrollRubberBand) { v ->
                    viewModel.updateSettings { it.copy(overscrollRubberBand = v) }
                }
                RenderToggle("Backdrop Filter GPU, Blend Modes & Clip-Path", s.backdropFilterGpu && s.cssBlendModes && s.cssMaskClipPath) { v ->
                    viewModel.updateSettings { it.copy(backdropFilterGpu = v, cssBlendModes = v, cssMaskClipPath = v) }
                }
                RenderToggle("Fast-Path Tabel Fixed & Border Collapse", s.tableFixedFastPath && s.borderCollapseConflictFix) { v ->
                    viewModel.updateSettings { it.copy(tableFixedFastPath = v, borderCollapseConflictFix = v) }
                }
                RenderToggle("Dukungan MathML & Properti Logis LTR/RTL", s.mathMlNativeEnhance && s.logicalPropertiesMirror) { v ->
                    viewModel.updateSettings { it.copy(mathMlNativeEnhance = v, logicalPropertiesMirror = v) }
                }
            }
        }

        // Image Scaling, 3D Matrix & WebGL GPU Pipeline
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Grafis 2D/3D, Skala Gambar & WebGL GPU", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("Algoritma Penskalaan Gambar:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    ImageScalingQuality.entries.forEach { q ->
                        FilterChip(
                            selected = s.imageScalingQuality == q,
                            onClick = { viewModel.updateSettings { it.copy(imageScalingQuality = q) } },
                            label = { Text(q.label) }
                        )
                    }
                }
                Text("WebGL Antialiasing (MSAA):", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0, 2, 4).forEach { msaa ->
                        FilterChip(
                            selected = s.webglMsaaSamples == msaa,
                            onClick = { viewModel.updateSettings { it.copy(webglMsaaSamples = msaa) } },
                            label = { Text(if (msaa == 0) "Mati" else "${msaa}x MSAA") }
                        )
                    }
                }
                Text("Pemetaan Nada HDR Web Content: ${s.hdrToneMappingNits} nits", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = s.hdrToneMappingNits.toFloat(),
                    onValueChange = { v -> viewModel.updateSettings { it.copy(hdrToneMappingNits = v.toInt()) } },
                    valueRange = 200f..1000f
                )
                Text("Batas Lapisan Komposit GPU: ${s.compositeLayerLimit}", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = s.compositeLayerLimit.toFloat(),
                    onValueChange = { v -> viewModel.updateSettings { it.copy(compositeLayerLimit = v.toInt()) } },
                    valueRange = 32f..256f
                )
                RenderToggle("Backface Visibility Culling & Transform 3D", s.backfaceVisibilityCulling && s.transform3dMatrix) { v ->
                    viewModel.updateSettings { it.copy(backfaceVisibilityCulling = v, transform3dMatrix = v) }
                }
                RenderToggle("Kompresi Tekstur GPU (ASTC) & Glyph Atlas Cache", s.gpuTextureCompressionAstc && s.vectorGlyphAtlasCache) { v ->
                    viewModel.updateSettings { it.copy(gpuTextureCompressionAstc = v, vectorGlyphAtlasCache = v) }
                }
                RenderToggle("Pemulihan Otomatis WebGL Context Loss", s.webglContextLossRecovery) { v ->
                    viewModel.updateSettings { it.copy(webglContextLossRecovery = v) }
                }
                RenderToggle("V-Sync Frame Pacing & Refresh Rate Adaptif", s.vsyncFramePacing && s.adaptiveRefreshRate) { v ->
                    viewModel.updateSettings { it.copy(vsyncFramePacing = v, adaptiveRefreshRate = v) }
                }
                RenderToggle("Fallback Rasterizer CPU Saat Driver GPU Bermasalah", s.softwareRasterFallback) { v ->
                    viewModel.updateSettings { it.copy(softwareRasterFallback = v) }
                }
                RenderToggle("Auto-Rotate Orientasi EXIF Gambar & Progressive JPEG", s.exifOrientationAutoRotate && s.progressiveJpegInterlace) { v ->
                    viewModel.updateSettings { it.copy(exifOrientationAutoRotate = v, progressiveJpegInterlace = v) }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}
