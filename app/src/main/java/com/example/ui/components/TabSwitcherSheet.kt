package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DefaultContainers
import com.example.data.HOME_URL
import com.example.data.TabGroup
import com.example.data.TabItem
import com.example.data.Workspace
import com.example.ui.theme.MonoFontFamily
import com.example.util.SmartOmniboxEngine

@Composable
fun TabSwitcherPanel(
    tabs: List<TabItem>,
    activeTabId: String,
    groups: List<TabGroup>,
    workspaces: List<Workspace>,
    activeWorkspaceId: String,
    thumbnails: Map<String, Bitmap>,
    selectedTabIds: Set<String>,
    isMultiSelectMode: Boolean,
    recentlyClosedCount: Int,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onNewTab: (Boolean) -> Unit,
    onDuplicateTab: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onToggleLock: (String) -> Unit,
    onToggleHibernate: (String) -> Unit,
    onToggleMute: (String) -> Unit,
    onMuteOtherTabs: () -> Unit,
    onCloseTabsToRight: (String) -> Unit,
    onCloseTabsToLeft: (String) -> Unit,
    onCloseOtherTabs: (String) -> Unit,
    onCloseDuplicates: () -> Unit,
    onHibernateInactive: () -> Unit,
    onDetachToNewWindow: (String) -> Unit,
    onMoveOrder: (String, Int) -> Unit,
    onEditTab: (String) -> Unit,
    onToggleMultiSelect: (String) -> Unit,
    onClearMultiSelect: () -> Unit,
    onStackSelected: () -> Unit,
    onCloseSelected: () -> Unit,
    onHibernateSelected: () -> Unit,
    onCreateGroup: (String?) -> Unit,
    onToggleGroupCollapsed: (String) -> Unit,
    onSwitchWorkspace: (String) -> Unit,
    onOpenRecentlyClosed: () -> Unit,
    onClosePanel: () -> Unit,
    modifier: Modifier = Modifier
) {
    var search by remember { mutableStateOf("") }
    var expandedStackIds by remember { mutableStateOf(setOf<String>()) }

    val filteredTabs = remember(tabs, search) {
        if (search.isBlank()) tabs
        else {
            val ql = search.trim().lowercase()
            tabs.filter {
                it.displayTitle.lowercase().contains(ql) || it.url.lowercase().contains(ql)
            }
        }
    }
    val pinnedTabs = filteredTabs.filter { it.isPinned }
    val unpinnedTabs = filteredTabs.filterNot { it.isPinned }
    val workspaceGroups = groups.filter { it.workspaceId == activeWorkspaceId }
    val rootGroups = workspaceGroups.filter { it.parentGroupId == null }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = modifier.fillMaxSize()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar with tab count, actions, close
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "${tabs.size} Tab Terbuka",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { onCreateGroup(null) }) {
                    Icon(Icons.Filled.CreateNewFolder, contentDescription = "Buat grup tab")
                }
                IconButton(onClick = { onNewTab(true) }) {
                    Icon(
                        Icons.Outlined.VisibilityOff,
                        contentDescription = "Tab penyamaran baru",
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                }
                IconButton(onClick = onClosePanel) {
                    Icon(Icons.Filled.Close, contentDescription = "Tutup pengelola tab")
                }
            }

            // Workspaces bar
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                workspaces.forEach { ws ->
                    val selected = ws.id == activeWorkspaceId
                    val accent = Color(ws.colorHex)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) accent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .border(
                                width = if (selected) 1.5.dp else 0.dp,
                                color = if (selected) accent else Color.Transparent,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { onSwitchWorkspace(ws.id) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(ws.name, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Tab Search box
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Icon(
                    Icons.Filled.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                BasicTextField(
                    value = search,
                    onValueChange = { search = it },
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.secondary),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tab_search_input"),
                    decorationBox = { inner ->
                        if (search.isEmpty()) {
                            Text(
                                "Cari judul atau URL tab...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        inner()
                    }
                )
                if (search.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { search = "" }
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Hapus pencarian", modifier = Modifier.size(16.dp))
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Utility strip: Close duplicates, Hibernate inactive, Mute others, Recently Closed
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                UtilityChip("Tutup Duplikat", Icons.Filled.CleaningServices, onCloseDuplicates)
                UtilityChip("Tidurkan Pasif", Icons.Filled.Snooze, onHibernateInactive)
                UtilityChip("Bisukan Lainnya", Icons.Filled.VolumeOff, onMuteOtherTabs)
                if (recentlyClosedCount > 0) {
                    UtilityChip("Ditutup ($recentlyClosedCount)", Icons.Filled.Restore, onOpenRecentlyClosed)
                }
            }

            // Multi-Tab Selection batch toolbar
            if (isMultiSelectMode) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            "${selectedTabIds.size} dipilih",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onStackSelected) { Text("Tumpuk") }
                        TextButton(onClick = { onCreateGroup(null) }) { Text("Grup") }
                        TextButton(onClick = onHibernateSelected) { Text("Tidur") }
                        TextButton(onClick = onCloseSelected) { Text("Tutup") }
                        IconButton(onClick = onClearMultiSelect) {
                            Icon(Icons.Filled.Close, contentDescription = "Batal pilih", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // Main scrollable tab list (pinned strip + collapsible nested groups + stacks + ungrouped tabs)
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                if (pinnedTabs.isNotEmpty()) {
                    item(key = "pinned_header") {
                        Text(
                            "Disematkan",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            pinnedTabs.forEach { tab ->
                                val isActive = tab.id == activeTabId
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isActive) MaterialTheme.colorScheme.secondaryContainer
                                    else MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .border(
                                            if (isActive) 1.5.dp else 1.dp,
                                            if (isActive) MaterialTheme.colorScheme.secondary
                                            else MaterialTheme.colorScheme.outlineVariant,
                                            RoundedCornerShape(14.dp)
                                        )
                                        .clickable { onSelectTab(tab.id) }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.PushPin,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = tab.faviconOverride.symbol.ifBlank {
                                                tab.displayTitle.take(10)
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Render Tab Groups (supporting Nested Sub-Groups)
                rootGroups.forEach { group ->
                    item(key = "grp_${group.id}") {
                        GroupSectionBlock(
                            group = group,
                            allGroups = workspaceGroups,
                            allTabs = unpinnedTabs,
                            activeTabId = activeTabId,
                            thumbnails = thumbnails,
                            selectedTabIds = selectedTabIds,
                            isMultiSelectMode = isMultiSelectMode,
                            depth = 0,
                            onToggleCollapsed = onToggleGroupCollapsed,
                            onCreateSubGroup = { parentId -> onCreateGroup(parentId) },
                            onSelectTab = onSelectTab,
                            onCloseTab = onCloseTab,
                            onDuplicateTab = onDuplicateTab,
                            onTogglePin = onTogglePin,
                            onToggleLock = onToggleLock,
                            onToggleHibernate = onToggleHibernate,
                            onToggleMute = onToggleMute,
                            onCloseTabsToRight = onCloseTabsToRight,
                            onCloseTabsToLeft = onCloseTabsToLeft,
                            onCloseOtherTabs = onCloseOtherTabs,
                            onDetachToNewWindow = onDetachToNewWindow,
                            onMoveOrder = onMoveOrder,
                            onEditTab = onEditTab,
                            onToggleMultiSelect = onToggleMultiSelect
                        )
                    }
                }

                // Ungrouped tabs (grouping Tab Stacks together into collapsible slots)
                val ungrouped = unpinnedTabs.filter { it.groupId == null || workspaceGroups.none { g -> g.id == it.groupId } }
                val stacked = ungrouped.filter { it.stackId != null }.groupBy { it.stackId!! }
                stacked.forEach { (stackId, stackTabs) ->
                    item(key = "stack_$stackId") {
                        val expanded = stackId in expandedStackIds
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable {
                                            expandedStackIds = if (expanded) expandedStackIds - stackId else expandedStackIds + stackId
                                        }
                                ) {
                                    Icon(Icons.Filled.Layers, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        "Tumpukan (${stackTabs.size} tab)",
                                        style = MaterialTheme.typography.titleSmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                        contentDescription = null
                                    )
                                }
                                if (expanded) {
                                    stackTabs.forEach { tab ->
                                        TabPreviewCard(
                                            tab = tab,
                                            isActive = tab.id == activeTabId,
                                            thumbnail = thumbnails[tab.id],
                                            isSelected = tab.id in selectedTabIds,
                                            isMultiSelectMode = isMultiSelectMode,
                                            onSelect = { onSelectTab(tab.id) },
                                            onClose = { onCloseTab(tab.id) },
                                            onDuplicate = { onDuplicateTab(tab.id) },
                                            onTogglePin = { onTogglePin(tab.id) },
                                            onToggleLock = { onToggleLock(tab.id) },
                                            onToggleHibernate = { onToggleHibernate(tab.id) },
                                            onToggleMute = { onToggleMute(tab.id) },
                                            onCloseRight = { onCloseTabsToRight(tab.id) },
                                            onCloseLeft = { onCloseTabsToLeft(tab.id) },
                                            onCloseOther = { onCloseOtherTabs(tab.id) },
                                            onDetach = { onDetachToNewWindow(tab.id) },
                                            onMoveUp = { onMoveOrder(tab.id, -1) },
                                            onMoveDown = { onMoveOrder(tab.id, 1) },
                                            onEdit = { onEditTab(tab.id) },
                                            onToggleMultiSelect = { onToggleMultiSelect(tab.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                val looseTabs = ungrouped.filter { it.stackId == null }
                items(looseTabs, key = { it.id }) { tab ->
                    TabPreviewCard(
                        tab = tab,
                        isActive = tab.id == activeTabId,
                        thumbnail = thumbnails[tab.id],
                        isSelected = tab.id in selectedTabIds,
                        isMultiSelectMode = isMultiSelectMode,
                        onSelect = { onSelectTab(tab.id) },
                        onClose = { onCloseTab(tab.id) },
                        onDuplicate = { onDuplicateTab(tab.id) },
                        onTogglePin = { onTogglePin(tab.id) },
                        onToggleLock = { onToggleLock(tab.id) },
                        onToggleHibernate = { onToggleHibernate(tab.id) },
                        onToggleMute = { onToggleMute(tab.id) },
                        onCloseRight = { onCloseTabsToRight(tab.id) },
                        onCloseLeft = { onCloseTabsToLeft(tab.id) },
                        onCloseOther = { onCloseOtherTabs(tab.id) },
                        onDetach = { onDetachToNewWindow(tab.id) },
                        onMoveUp = { onMoveOrder(tab.id, -1) },
                        onMoveDown = { onMoveOrder(tab.id, 1) },
                        onEdit = { onEditTab(tab.id) },
                        onToggleMultiSelect = { onToggleMultiSelect(tab.id) }
                    )
                }
            }

            // Bottom creation bar
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                OutlinedButton(
                    onClick = { onNewTab(true) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.VisibilityOff, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Penyamaran")
                }
                Button(
                    onClick = { onNewTab(false) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tab_switcher_new_tab_btn")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Tab Baru")
                }
            }
        }
    }
}

@Composable
private fun GroupSectionBlock(
    group: TabGroup,
    allGroups: List<TabGroup>,
    allTabs: List<TabItem>,
    activeTabId: String,
    thumbnails: Map<String, Bitmap>,
    selectedTabIds: Set<String>,
    isMultiSelectMode: Boolean,
    depth: Int,
    onToggleCollapsed: (String) -> Unit,
    onCreateSubGroup: (String) -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onDuplicateTab: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onToggleLock: (String) -> Unit,
    onToggleHibernate: (String) -> Unit,
    onToggleMute: (String) -> Unit,
    onCloseTabsToRight: (String) -> Unit,
    onCloseTabsToLeft: (String) -> Unit,
    onCloseOtherTabs: (String) -> Unit,
    onDetachToNewWindow: (String) -> Unit,
    onMoveOrder: (String, Int) -> Unit,
    onEditTab: (String) -> Unit,
    onToggleMultiSelect: (String) -> Unit
) {
    val accent = Color(group.colorHex)
    val groupTabs = allTabs.filter { it.groupId == group.id }
    val subGroups = allGroups.filter { it.parentGroupId == group.id }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = 0.08f),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = (depth * 12).dp)
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { onToggleCollapsed(group.id) }
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${group.name} (${groupTabs.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = accent,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { onCreateSubGroup(group.id) }) {
                    Icon(Icons.Filled.CreateNewFolder, contentDescription = "Buat sub-grup", tint = accent, modifier = Modifier.size(16.dp))
                }
                Icon(
                    if (group.isCollapsed) Icons.Filled.ExpandMore else Icons.Filled.ExpandLess,
                    contentDescription = if (group.isCollapsed) "Bentangkan grup" else "Lipat grup",
                    tint = accent
                )
            }
            if (!group.isCollapsed) {
                subGroups.forEach { child ->
                    GroupSectionBlock(
                        group = child,
                        allGroups = allGroups,
                        allTabs = allTabs,
                        activeTabId = activeTabId,
                        thumbnails = thumbnails,
                        selectedTabIds = selectedTabIds,
                        isMultiSelectMode = isMultiSelectMode,
                        depth = depth + 1,
                        onToggleCollapsed = onToggleCollapsed,
                        onCreateSubGroup = onCreateSubGroup,
                        onSelectTab = onSelectTab,
                        onCloseTab = onCloseTab,
                        onDuplicateTab = onDuplicateTab,
                        onTogglePin = onTogglePin,
                        onToggleLock = onToggleLock,
                        onToggleHibernate = onToggleHibernate,
                        onToggleMute = onToggleMute,
                        onCloseTabsToRight = onCloseTabsToRight,
                        onCloseTabsToLeft = onCloseTabsToLeft,
                        onCloseOtherTabs = onCloseOtherTabs,
                        onDetachToNewWindow = onDetachToNewWindow,
                        onMoveOrder = onMoveOrder,
                        onEditTab = onEditTab,
                        onToggleMultiSelect = onToggleMultiSelect
                    )
                }
                groupTabs.forEach { tab ->
                    TabPreviewCard(
                        tab = tab,
                        isActive = tab.id == activeTabId,
                        thumbnail = thumbnails[tab.id],
                        isSelected = tab.id in selectedTabIds,
                        isMultiSelectMode = isMultiSelectMode,
                        onSelect = { onSelectTab(tab.id) },
                        onClose = { onCloseTab(tab.id) },
                        onDuplicate = { onDuplicateTab(tab.id) },
                        onTogglePin = { onTogglePin(tab.id) },
                        onToggleLock = { onToggleLock(tab.id) },
                        onToggleHibernate = { onToggleHibernate(tab.id) },
                        onToggleMute = { onToggleMute(tab.id) },
                        onCloseRight = { onCloseTabsToRight(tab.id) },
                        onCloseLeft = { onCloseTabsToLeft(tab.id) },
                        onCloseOther = { onCloseOtherTabs(tab.id) },
                        onDetach = { onDetachToNewWindow(tab.id) },
                        onMoveUp = { onMoveOrder(tab.id, -1) },
                        onMoveDown = { onMoveOrder(tab.id, 1) },
                        onEdit = { onEditTab(tab.id) },
                        onToggleMultiSelect = { onToggleMultiSelect(tab.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TabPreviewCard(
    tab: TabItem,
    isActive: Boolean,
    thumbnail: Bitmap?,
    isSelected: Boolean,
    isMultiSelectMode: Boolean,
    onSelect: () -> Unit,
    onClose: () -> Unit,
    onDuplicate: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleLock: () -> Unit,
    onToggleHibernate: () -> Unit,
    onToggleMute: () -> Unit,
    onCloseRight: () -> Unit,
    onCloseLeft: () -> Unit,
    onCloseOther: () -> Unit,
    onDetach: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onEdit: () -> Unit,
    onToggleMultiSelect: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val customBg = tab.colorHex?.let { Color(it).copy(alpha = 0.14f) }
    val container = DefaultContainers.byId(tab.containerId)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = customBg ?: if (isActive) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
        else MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isActive || isSelected) 1.5.dp else 1.dp,
                color = when {
                    isSelected -> MaterialTheme.colorScheme.primary
                    isActive -> MaterialTheme.colorScheme.secondary
                    else -> MaterialTheme.colorScheme.outlineVariant
                },
                shape = RoundedCornerShape(16.dp)
            )
            .clickable {
                if (isMultiSelectMode) onToggleMultiSelect() else onSelect()
            }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(8.dp)
        ) {
            if (isMultiSelectMode) {
                IconButton(onClick = onToggleMultiSelect) {
                    Icon(
                        if (isSelected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                        contentDescription = "Pilih tab",
                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Tab Thumbnail Preview
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .width(68.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                if (thumbnail != null && !tab.isHibernated) {
                    Image(
                        bitmap = thumbnail.asImageBitmap(),
                        contentDescription = "Pratinjau ${tab.displayTitle}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = tab.faviconOverride.symbol.ifBlank {
                            when {
                                tab.isHibernated -> "💤"
                                tab.isIncognito -> "Ø"
                                tab.url == HOME_URL -> "W"
                                else -> tab.displayTitle.firstOrNull()?.uppercaseChar()?.toString() ?: "W"
                            }
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    if (tab.isIncognito) {
                        Icon(Icons.Outlined.VisibilityOff, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(13.dp))
                    } else if (tab.containerId != DefaultContainers.PERSONAL.id) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(container.colorHex))
                        )
                    }
                    if (tab.isLocked) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(13.dp))
                    }
                    Text(
                        text = tab.displayTitle,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = when {
                        tab.isHibernated -> "Tertidur • hemat RAM"
                        tab.url == HOME_URL -> "Beranda WBroser"
                        else -> SmartOmniboxEngine.extractHost(tab.url).ifBlank { tab.url }
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // One-click audio mute indicator
            if (tab.isPlayingAudio || tab.isMuted) {
                IconButton(onClick = onToggleMute) {
                    Icon(
                        if (tab.isMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                        contentDescription = stringResource(if (tab.isMuted) R.string.cd_unmute_tab else R.string.cd_mute_tab),
                        tint = if (tab.isMuted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "Aksi tab", modifier = Modifier.size(18.dp))
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text(if (isSelected) "Batal pilih" else "Pilih multi-tab") },
                        leadingIcon = { Icon(Icons.Filled.CheckCircle, null) },
                        onClick = { menuExpanded = false; onToggleMultiSelect() }
                    )
                    DropdownMenuItem(
                        text = { Text("Ubah nama / warna / container") },
                        leadingIcon = { Icon(Icons.Filled.Edit, null) },
                        onClick = { menuExpanded = false; onEdit() }
                    )
                    DropdownMenuItem(
                        text = { Text(if (tab.isPinned) "Lepas sematan" else "Sematkan tab") },
                        leadingIcon = { Icon(Icons.Filled.PushPin, null) },
                        onClick = { menuExpanded = false; onTogglePin() }
                    )
                    DropdownMenuItem(
                        text = { Text(if (tab.isLocked) "Buka kunci tab" else "Kunci tab") },
                        leadingIcon = { Icon(Icons.Filled.Lock, null) },
                        onClick = { menuExpanded = false; onToggleLock() }
                    )
                    DropdownMenuItem(
                        text = { Text("Gandakan tab") },
                        leadingIcon = { Icon(Icons.Filled.ContentCopy, null) },
                        onClick = { menuExpanded = false; onDuplicate() }
                    )
                    DropdownMenuItem(
                        text = { Text(if (tab.isHibernated) "Bangunkan tab" else "Tidurkan tab") },
                        leadingIcon = { Icon(Icons.Filled.Snooze, null) },
                        onClick = { menuExpanded = false; onToggleHibernate() }
                    )
                    DropdownMenuItem(
                        text = { Text("Lepas ke jendela baru") },
                        leadingIcon = { Icon(Icons.Filled.OpenInNew, null) },
                        onClick = { menuExpanded = false; onDetach() }
                    )
                    DropdownMenuItem(
                        text = { Text("Geser ke atas") },
                        leadingIcon = { Icon(Icons.Filled.ArrowUpward, null) },
                        onClick = { menuExpanded = false; onMoveUp() }
                    )
                    DropdownMenuItem(
                        text = { Text("Geser ke bawah") },
                        leadingIcon = { Icon(Icons.Filled.ArrowDownward, null) },
                        onClick = { menuExpanded = false; onMoveDown() }
                    )
                    DropdownMenuItem(
                        text = { Text("Tutup tab di kanan") },
                        onClick = { menuExpanded = false; onCloseRight() }
                    )
                    DropdownMenuItem(
                        text = { Text("Tutup tab di kiri") },
                        onClick = { menuExpanded = false; onCloseLeft() }
                    )
                    DropdownMenuItem(
                        text = { Text("Tutup tab lainnya") },
                        onClick = { menuExpanded = false; onCloseOther() }
                    )
                }
            }

            IconButton(onClick = onClose) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = stringResource(R.string.cd_close_tab),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun UtilityChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(5.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}
