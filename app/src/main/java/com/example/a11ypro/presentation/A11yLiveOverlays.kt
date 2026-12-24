package com.example.a11ypro.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.a11ypro.domain.A11yProSettings
import kotlin.math.roundToInt

@Composable
fun A11yLiveOverlays(
    settings: A11yProSettings,
    readingGuideFractionY: Float,
    onGuideDragY: (Float) -> Unit,
    onScrollUp: () -> Unit,
    onScrollDown: () -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReload: () -> Unit,
    onCloseTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val totalHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        // Smart brightness dimmer overlay (non-blocking visual tint)
        if (settings.brightnessDimmerPercent > 0) {
            val alpha = (settings.brightnessDimmerPercent.coerceIn(0, 75) / 100f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = alpha))
            )
        }

        // Reading Mask Aperture (dims top and bottom leaving a clear reading band)
        if (settings.readingMaskEnabled) {
            val bandHeightPx = (totalHeightPx * (settings.readingMaskHeightPercent.coerceIn(10, 50) / 100f))
            val centerY = totalHeightPx * readingGuideFractionY
            val topEndPx = (centerY - bandHeightPx / 2f).coerceAtLeast(0f)
            val bottomStartPx = (centerY + bandHeightPx / 2f).coerceAtMost(totalHeightPx)
            val maskColor = Color.Black.copy(alpha = 0.58f)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height((topEndPx / (LocalDensityScale())).dp)
                    .background(maskColor)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(0, bottomStartPx.roundToInt()) }
                    .height(((totalHeightPx - bottomStartPx) / LocalDensityScale()).dp)
                    .background(maskColor)
            )
        }

        // Draggable Reading Line Guide bar
        if (settings.readingLineGuideEnabled || settings.readingMaskEnabled) {
            val guideY = (totalHeightPx * readingGuideFractionY).roundToInt()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(0, guideY) }
                    .height(24.dp)
                    .pointerInput(totalHeightPx) {
                        detectVerticalDragGestures { _, dragAmount ->
                            onGuideDragY((readingGuideFractionY + dragAmount / totalHeightPx).coerceIn(0.08f, 0.92f))
                        }
                    }
                    .testTag("a11y_reading_line_guide"),
                contentAlignment = Alignment.Center
            ) {
                if (settings.readingLineGuideEnabled) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.85f))
                    )
                }
            }
        }

        // On-Screen Large Navigation Toolbar (Joystick / Head-Pointer Friendly)
        if (settings.onScreenNavToolbar) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                tonalElevation = 6.dp,
                shadowElevation = 6.dp,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 80.dp)
                    .testTag("a11y_onscreen_nav_toolbar")
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        IconButton(onClick = onScrollUp, modifier = Modifier.testTag("a11y_nav_up")) {
                            Icon(Icons.Filled.ArrowUpward, contentDescription = "Gulir ke atas")
                        }
                        IconButton(onClick = onScrollDown, modifier = Modifier.testTag("a11y_nav_down")) {
                            Icon(Icons.Filled.ArrowDownward, contentDescription = "Gulir ke bawah")
                        }
                        IconButton(onClick = onBack, modifier = Modifier.testTag("a11y_nav_back")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                        }
                        IconButton(onClick = onForward, modifier = Modifier.testTag("a11y_nav_forward")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Maju")
                        }
                        IconButton(onClick = onReload, modifier = Modifier.testTag("a11y_nav_reload")) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Muat ulang")
                        }
                        IconButton(onClick = onCloseTab, modifier = Modifier.testTag("a11y_nav_close_tab")) {
                            Icon(Icons.Filled.Close, contentDescription = "Tutup tab")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LocalDensityScale(): Float = androidx.compose.ui.platform.LocalDensity.current.density
