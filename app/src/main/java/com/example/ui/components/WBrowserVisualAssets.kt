package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun WBrowserEmblemLogo(
    size: Dp = 32.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val ringBrush = Brush.linearGradient(
            colors = listOf(Color(0xFF38BDF8), Color(0xFF3B82F6), Color(0xFF8B5CF6)),
            start = Offset.Zero,
            end = Offset(this.size.width, this.size.height)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF38BDF8).copy(alpha = 0.28f), Color(0xFF1E293B).copy(alpha = 0.6f)),
                center = Offset(cx, cy),
                radius = r
            ),
            radius = r
        )
        drawCircle(
            brush = ringBrush,
            radius = r - 1.5f,
            style = Stroke(width = size.toPx() * 0.09f)
        )
        // Latitude / longitude subtle wireframe
        drawOval(
            color = Color(0xFF93C5FD).copy(alpha = 0.45f),
            topLeft = Offset(cx - r * 0.45f, cy - r * 0.85f),
            size = androidx.compose.ui.geometry.Size(r * 0.9f, r * 1.7f),
            style = Stroke(width = size.toPx() * 0.045f)
        )
        drawLine(
            color = Color(0xFF93C5FD).copy(alpha = 0.4f),
            start = Offset(cx - r * 0.84f, cy),
            end = Offset(cx + r * 0.84f, cy),
            strokeWidth = size.toPx() * 0.045f
        )
        // Bold W stroke
        val wPath = Path().apply {
            moveTo(cx - r * 0.52f, cy - r * 0.34f)
            lineTo(cx - r * 0.24f, cy + r * 0.38f)
            lineTo(cx, cy - r * 0.08f)
            lineTo(cx + r * 0.24f, cy + r * 0.38f)
            lineTo(cx + r * 0.52f, cy - r * 0.34f)
        }
        drawPath(
            path = wPath,
            brush = Brush.linearGradient(listOf(Color.White, Color(0xFFBFDBFE))),
            style = Stroke(
                width = size.toPx() * 0.14f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

data class FeatureTileItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val badgeStartColor: Color,
    val badgeEndColor: Color,
    val category: String = "Semua",
    val onClick: () -> Unit
)

@Composable
fun GlassFeatureSquareTile(
    label: String,
    icon: ImageVector,
    badgeStart: Color,
    badgeEnd: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cs.surfaceContainerLow.copy(alpha = 0.92f),
        border = BorderStroke(0.85.dp, cs.outlineVariant),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(onClick = onClick)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 11.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(badgeStart, badgeEnd)
                        )
                    )
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(Modifier.height(7.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                color = cs.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WBrowserBottomNavigationBar(
    isHomePage: Boolean,
    isFeatureHubActive: Boolean,
    isMenuActive: Boolean,
    isIncognito: Boolean,
    canGoBack: Boolean,
    canGoForward: Boolean,
    tabCount: Int,
    onGoHome: () -> Unit,
    onOpenFeatureHub: () -> Unit,
    onOpenTabSwitcher: () -> Unit,
    onCreateNewTab: () -> Unit,
    onCycleMruTab: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenMenu: () -> Unit,
    onBack: () -> Unit,
    onBackLongClick: () -> Unit,
    onForward: () -> Unit,
    onForwardLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        color = cs.surface.copy(alpha = 0.96f),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = 0.75.dp,
                color = cs.outlineVariant.copy(alpha = 0.85f)
            )
            Row(
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp)
            ) {
                if (isHomePage) {
                    val homeActive = !isFeatureHubActive && !isMenuActive
                    BottomDockNavItem(
                        label = "Home",
                        icon = Icons.Filled.Home,
                        isSelected = homeActive,
                        onClick = onGoHome,
                        testTag = "nav_home_button",
                        modifier = Modifier.weight(1f)
                    )
                    BottomDockNavItem(
                        label = "Pusat Fitur",
                        icon = Icons.Filled.GridView,
                        isSelected = isFeatureHubActive,
                        onClick = onOpenFeatureHub,
                        testTag = "nav_feature_hub_button",
                        modifier = Modifier.weight(1f)
                    )
                    BottomDockNavItem(
                        label = "Tabs",
                        icon = Icons.Filled.AddBox,
                        isSelected = false,
                        onClick = onOpenTabSwitcher,
                        onLongClick = onCreateNewTab,
                        testTag = "nav_tab_counter_button",
                        modifier = Modifier.weight(1f)
                    )
                    BottomDockNavItem(
                        label = "Bookmark",
                        icon = Icons.Filled.BookmarkBorder,
                        isSelected = false,
                        onClick = onOpenBookmarks,
                        testTag = "nav_bookmarks_button",
                        modifier = Modifier.weight(1f)
                    )
                    BottomDockNavItem(
                        label = "Menu",
                        icon = Icons.Filled.Menu,
                        isSelected = isMenuActive,
                        onClick = onOpenMenu,
                        testTag = "nav_menu_button",
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    BottomDockNavItem(
                        label = "Kembali",
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        isSelected = false,
                        enabled = canGoBack || !isHomePage,
                        onClick = onBack,
                        onLongClick = onBackLongClick,
                        testTag = "nav_back_button",
                        modifier = Modifier.weight(1f)
                    )
                    BottomDockNavItem(
                        label = "Maju",
                        icon = Icons.AutoMirrored.Filled.ArrowForward,
                        isSelected = false,
                        enabled = canGoForward,
                        onClick = onForward,
                        onLongClick = onForwardLongClick,
                        testTag = "nav_forward_button",
                        modifier = Modifier.weight(1f)
                    )
                    BottomDockNavItem(
                        label = "Pusat Fitur",
                        icon = Icons.Filled.GridView,
                        isSelected = isFeatureHubActive,
                        onClick = onOpenFeatureHub,
                        testTag = "nav_feature_hub_button",
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .combinedClickable(
                                onClick = onOpenTabSwitcher,
                                onLongClick = onCycleMruTab
                            )
                            .testTag("nav_tab_counter_button")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(21.dp)
                                    .border(
                                        1.5.dp,
                                        if (isIncognito) cs.primary else cs.onSurfaceVariant,
                                        RoundedCornerShape(6.dp)
                                    )
                            ) {
                                Text(
                                    text = if (tabCount > 99) "99+" else tabCount.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    ),
                                    color = cs.onSurface
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "Tab",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                    BottomDockNavItem(
                        label = "Alat",
                        icon = Icons.Filled.Menu,
                        isSelected = isMenuActive,
                        onClick = onOpenMenu,
                        testTag = "nav_menu_button",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BottomDockNavItem(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    testTag: String? = null
) {
    val cs = MaterialTheme.colorScheme
    val tint = when {
        !enabled -> cs.onSurfaceVariant.copy(alpha = 0.35f)
        isSelected -> cs.primary
        else -> cs.onSurfaceVariant
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 50.dp)
            .clip(RoundedCornerShape(14.dp))
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(vertical = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(21.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

