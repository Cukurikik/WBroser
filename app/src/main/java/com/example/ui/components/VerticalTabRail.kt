package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.SubdirectoryArrowRight
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.TabBarMode
import com.example.data.TabItem
import com.example.tabs.domain.CloseButtonVisibility
import com.example.tabs.domain.DoubleClickTabAction
import com.example.tabs.domain.PowerTabEngine
import com.example.tabs.domain.PowerTabSettings

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun HorizontalTabStrip(
    tabs: List<TabItem>,
    activeTabId: String,
    mode: TabBarMode,
    powerSettings: PowerTabSettings = PowerTabSettings(),
    unreadTabIds: Set<String> = emptySet(),
    loadPulseTabIds: Set<String> = emptySet(),
    customBadges: Map<String, String> = emptyMap(),
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onToggleMute: (String) -> Unit,
    onNewTab: () -> Unit,
    onDoubleClickTab: (TabItem) -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (tabs.size <= 1 && mode == TabBarMode.COMPACT) return

    val activeTab = tabs.firstOrNull { it.id == activeTabId }
    val activeStackId = activeTab?.stackId
    val stackTabs = if (activeStackId != null && powerSettings.twoLevelStackBar) {
        tabs.filter { it.stackId == activeStackId }
    } else emptyList()

    Column(modifier = modifier.fillMaxWidth()) {
        if (mode == TabBarMode.MULTI_ROW) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = {},
                        onDoubleClick = { if (powerSettings.doubleClickEmptyBarNewTab) onNewTab() }
                    )
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                tabs.forEach { tab ->
                    CompactTabPill(
                        tab = tab,
                        isActive = tab.id == activeTabId,
                        powerSettings = powerSettings,
                        isUnread = tab.id in unreadTabIds,
                        isPulse = tab.id in loadPulseTabIds,
                        customBadge = customBadges[tab.id],
                        onSelectTab = onSelectTab,
                        onCloseTab = onCloseTab,
                        onToggleMute = onToggleMute,
                        onDoubleClickTab = onDoubleClickTab
                    )
                }
                AddTabMiniButton(onNewTab)
            }
        } else {
            val listState = rememberLazyListState()
            val activeIdx = tabs.indexOfFirst { it.id == activeTabId }
            LaunchedEffect(activeTabId, powerSettings.autoScrollToActiveTab) {
                if (powerSettings.autoScrollToActiveTab && activeIdx >= 0) {
                    runCatching { listState.animateScrollToItem(activeIdx) }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = {},
                        onDoubleClick = { if (powerSettings.doubleClickEmptyBarNewTab) onNewTab() }
                    )
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                LazyRow(
                    state = listState,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    items(tabs, key = { it.id }) { tab ->
                        CompactTabPill(
                            tab = tab,
                            isActive = tab.id == activeTabId,
                            powerSettings = powerSettings,
                            isUnread = tab.id in unreadTabIds,
                            isPulse = tab.id in loadPulseTabIds,
                            customBadge = customBadges[tab.id],
                            onSelectTab = onSelectTab,
                            onCloseTab = onCloseTab,
                            onToggleMute = onToggleMute,
                            onDoubleClickTab = onDoubleClickTab
                        )
                    }
                    item { AddTabMiniButton(onNewTab) }
                }
                val visibleCount = listState.layoutInfo.visibleItemsInfo.size
                val overflowCount = (tabs.size - visibleCount).coerceAtLeast(0)
                if (powerSettings.showOverflowCounter && overflowCount > 0) {
                    Spacer(Modifier.width(4.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.border(0.6.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                    ) {
                        Text(
                            "+$overflowCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        if (stackTabs.size > 1) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text("STACK", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                stackTabs.forEach { st ->
                    val stActive = st.id == activeTabId
                    val isAccordionMini = powerSettings.stackAccordionMode && !stActive
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (stActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .border(
                                0.6.dp,
                                if (stActive) Color.Transparent else MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable { onSelectTab(st.id) }
                    ) {
                        Text(
                            text = if (isAccordionMini) st.displayTitle.take(6) else st.displayTitle.take(18),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (stActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CompactTabPill(
    tab: TabItem,
    isActive: Boolean,
    powerSettings: PowerTabSettings,
    isUnread: Boolean,
    isPulse: Boolean,
    customBadge: String?,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onToggleMute: (String) -> Unit,
    onDoubleClickTab: (TabItem) -> Unit
) {
    val bg = if (isActive) MaterialTheme.colorScheme.surface
    else MaterialTheme.colorScheme.surfaceContainerLow
    val alphaVal = PowerTabEngine.computeAgeAlpha(tab, enabled = powerSettings.showTabAgeIndicator)
    val maskedTitle = PowerTabEngine.applyTitleMask(
        tab.displayTitle,
        powerSettings.titleMaskRegex,
        powerSettings.titleMaskReplacement
    )
    val showClose = !tab.isPinned && when (powerSettings.closeButtonVisibility) {
        CloseButtonVisibility.ALL -> true
        CloseButtonVisibility.ACTIVE_ONLY, CloseButtonVisibility.HOVER_ONLY -> isActive
        CloseButtonVisibility.HIDDEN -> false
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bg,
        modifier = Modifier
            .alpha(alphaVal)
            .minimumInteractiveComponentSize()
            .widthIn(min = powerSettings.minTabWidthDp.dp, max = powerSettings.maxTabWidthDp.dp)
            .heightIn(min = 32.dp)
            .border(
                width = if (isActive && powerSettings.highContrastActiveBorder) 1.4.dp else 0.75.dp,
                color = if (isActive) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(10.dp)
            )
            .combinedClickable(
                onClick = { onSelectTab(tab.id) },
                onDoubleClick = {
                    if (powerSettings.doubleClickTabAction != DoubleClickTabAction.NONE) {
                        onDoubleClickTab(tab)
                    }
                }
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
        ) {
            if (tab.colorHex != null) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color(tab.colorHex))
                )
                Spacer(Modifier.width(5.dp))
            }
            if (tab.isPinned) {
                Icon(Icons.Filled.PushPin, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(11.dp))
                Spacer(Modifier.width(4.dp))
            }
            if (isUnread && powerSettings.showUnreadIndicator) {
                Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondary))
                Spacer(Modifier.width(4.dp))
            } else if (isPulse && powerSettings.showLoadCompletePulse) {
                Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(MaterialTheme.colorScheme.tertiary))
                Spacer(Modifier.width(4.dp))
            }
            if (tab.faviconOverride.symbol.isNotEmpty()) {
                Text(tab.faviconOverride.symbol, style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = if (tab.isPinned) maskedTitle.take(8) else maskedTitle,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                fontStyle = if (isUnread && powerSettings.showUnreadIndicator) FontStyle.Italic else FontStyle.Normal,
                color = if (isActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (!customBadge.isNullOrBlank()) {
                Spacer(Modifier.width(4.dp))
                Surface(shape = RoundedCornerShape(4.dp), color = MaterialTheme.colorScheme.primary) {
                    Text(customBadge, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.padding(horizontal = 3.dp))
                }
            }
            if (tab.isHibernated) {
                Spacer(Modifier.width(4.dp))
                Icon(
                    if (powerSettings.showFreezeIcon) Icons.Filled.AcUnit else Icons.Filled.Snooze,
                    null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(11.dp)
                )
            }
            if (tab.isPlayingAudio || tab.isMuted) {
                Spacer(Modifier.width(2.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .clickable { onToggleMute(tab.id) }
                ) {
                    Icon(
                        if (tab.isMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                        contentDescription = "Audio tab",
                        tint = if (tab.isMuted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
            if (showClose) {
                Spacer(Modifier.width(2.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .clickable { onCloseTab(tab.id) }
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Tutup", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(12.dp))
                }
            }
        }
    }
}

@Composable
private fun AddTabMiniButton(onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(30.dp)
            .border(0.7.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Add, contentDescription = "Tab baru", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(15.dp))
        }
    }
}

@Composable
fun VerticalTabRail(
    tabs: List<TabItem>,
    activeTabId: String,
    treeStyle: Boolean,
    powerSettings: PowerTabSettings = PowerTabSettings(),
    unreadTabIds: Set<String> = emptySet(),
    collapsedParentIds: Set<String> = emptySet(),
    onToggleCollapseParent: (String) -> Unit = {},
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onNewTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
            .width(204.dp)
            .fillMaxHeight()
            .border(0.7.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (treeStyle && !powerSettings.treeFlattenMode) "POHON TAB" else "TAB",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f).padding(start = 6.dp)
                )
                IconButton(onClick = onNewTab) {
                    Icon(Icons.Filled.Add, contentDescription = "Tab baru", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(17.dp))
                }
            }
            HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(bottom = 8.dp))
            val ordered = if (treeStyle && !powerSettings.treeFlattenMode) {
                orderAsTree(tabs, powerSettings.treeMaxDepth, collapsedParentIds)
            } else {
                tabs.map { TreeNodeItem(it, 0, hasChildren = false) }
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                items(ordered, key = { it.tab.id }) { node ->
                    val tab = node.tab
                    val isActive = tab.id == activeTabId
                    val isUnread = tab.id in unreadTabIds
                    val isCollapsed = tab.id in collapsedParentIds
                    val alphaVal = PowerTabEngine.computeAgeAlpha(tab, enabled = powerSettings.showTabAgeIndicator)
                    val title = PowerTabEngine.applyTitleMask(tab.displayTitle, powerSettings.titleMaskRegex, powerSettings.titleMaskReplacement)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(alphaVal)
                            .padding(start = (node.depth * 12).dp)
                            .heightIn(min = 42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isActive) MaterialTheme.colorScheme.surface
                                else Color.Transparent
                            )
                            .then(
                                if (isActive) {
                                    Modifier.border(
                                        if (powerSettings.highContrastActiveBorder) 1.2.dp else 0.7.dp,
                                        if (powerSettings.highContrastActiveBorder) MaterialTheme.colorScheme.onSurface
                                        else MaterialTheme.colorScheme.outlineVariant,
                                        RoundedCornerShape(10.dp)
                                    )
                                } else Modifier
                            )
                            .clickable { onSelectTab(tab.id) }
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        if (node.hasChildren) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .clickable { onToggleCollapseParent(tab.id) }
                            ) {
                                Icon(
                                    if (isCollapsed) Icons.Filled.ExpandMore else Icons.Filled.ExpandLess,
                                    contentDescription = "Lipat cabang tab",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        } else if (node.depth > 0) {
                            Icon(
                                Icons.Filled.SubdirectoryArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                        }
                        if (tab.isHibernated && powerSettings.showFreezeIcon) {
                            Icon(Icons.Filled.AcUnit, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(4.dp))
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                            fontStyle = if (isUnread && powerSettings.showUnreadIndicator) FontStyle.Italic else FontStyle.Normal,
                            color = if (isActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (!tab.isPinned && powerSettings.closeButtonVisibility != CloseButtonVisibility.HIDDEN) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .clickable { onCloseTab(tab.id) }
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Tutup", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(12.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class TreeNodeItem(val tab: TabItem, val depth: Int, val hasChildren: Boolean)

private fun orderAsTree(
    tabs: List<TabItem>,
    maxDepth: Int,
    collapsedParentIds: Set<String>
): List<TreeNodeItem> {
    val byId = tabs.associateBy { it.id }
    val children = tabs.groupBy { it.parentTabId }
    val result = mutableListOf<TreeNodeItem>()
    val visited = mutableSetOf<String>()

    fun dfs(tab: TabItem, depth: Int) {
        if (!visited.add(tab.id)) return
        val kids = children[tab.id].orEmpty()
        result.add(TreeNodeItem(tab, depth.coerceAtMost(maxDepth.coerceIn(1, 6)), kids.isNotEmpty()))
        if (tab.id !in collapsedParentIds) {
            kids.forEach { child -> dfs(child, depth + 1) }
        } else {
            kids.forEach { visited.add(it.id) }
        }
    }

    tabs.filter { it.parentTabId == null || it.parentTabId !in byId }.forEach { dfs(it, 0) }
    tabs.forEach { if (it.id !in visited) dfs(it, 0) }
    return result
}
