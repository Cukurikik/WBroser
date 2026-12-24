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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.ui.theme.DisplayFontFamily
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
            // Minimalist Editorial Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${tabs.size} Tab",
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 26.sp,
                        letterSpacing = (-0.6).sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = workspaces.firstOrNull { it.id == activeWorkspaceId }?.name ?: "Umum",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { onCreateGroup(null) }) {
                    Icon(
                        Icons.Filled.CreateNewFolder,
                        contentDescription = "Buat grup tab",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = { onNewTab(true) }) {
                    Icon(
                        Icons.Outlined.VisibilityOff,
                        contentDescription = "Tab penyamaran baru",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onClosePanel) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = "Tutup pengelola tab",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            // Quiet Underline Workspace Selector
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    workspaces.forEach { ws ->
                        val selected = ws.id == activeWorkspaceId
                        val accent = Color(ws.colorHex)
                        Column(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { onSwitchWorkspace(ws.id) }
                                .padding(vertical = 2.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) accent else accent.copy(alpha = 0.4f))
                                )
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    ws.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onBackground
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(7.dp))
                            Box(
                                modifier = Modifier
                                    .width(if (selected) 26.dp else 0.dp)
                                    .height(2.dp)
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                                        RoundedCornerShape(999.dp)
                                    )
                            )
                        }
                    }
                }
                HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outlineVariant)
            }

            Spacer(Modifier.height(12.dp))

            // Whisper-Hairline Search Capsule
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .heightIn(min = 46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                    .padding(horizontal = 13.dp, vertical = 9.dp)
            ) {
                Icon(
                    Icons.Filled.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(Modifier.width(9.dp))
                BasicTextField(
                    value = search,
                    onValueChange = { search = it },
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.secondary),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tab_search_input"),
                    decorationBox = { inner ->
                        if (search.isEmpty()) {
                            Text(
                                "Cari judul atau URL tab...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        inner()
                    }
                )
                if (search.isNotEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { search = "" }
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Hapus pencarian", modifier = Modifier.size(15.dp))
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Restrained Batch Utility Chips
            Row(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
            ) {
                UtilityChip("Duplikat", Icons.Filled.CleaningServices, onCloseDuplicates)
                UtilityChip("Tidurkan", Icons.Filled.Snooze, onHibernateInactive)
                UtilityChip("Bisukan", Icons.Filled.VolumeOff, onMuteOtherTabs)
                if (recentlyClosedCount > 0) {
                    UtilityChip("Ditutup ($recentlyClosedCount)", Icons.Filled.Restore, onOpenRecentlyClosed)
                }
            }

            // Multi-Tab Selection Toolbar
            if (isMultiSelectMode) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                        .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            "${selectedTabIds.size} dipilih",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onStackSelected) { Text("Tumpuk") }
                        TextButton(onClick = { onCreateGroup(null) }) { Text("Grup") }
                        TextButton(onClick = onHibernateSelected) { Text("Tidur") }
                        TextButton(onClick = onCloseSelected) { Text("Tutup") }
                        IconButton(onClick = onClearMultiSelect) {
                            Icon(Icons.Filled.Close, contentDescription = "Batal pilih", modifier = Modifier.size(17.dp))
                        }
                    }
                }
            }

            // Gallery Tab List
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(9.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                if (pinnedTabs.isNotEmpty()) {
                    item(key = "pinned_header") {
                        Text(
                            "DISEMATKAN",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(7.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            pinnedTabs.forEach { tab ->
                                val isActive = tab.id == activeTabId
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isActive) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .border(
                                            0.8.dp,
                                            if (isActive) Color.Transparent else MaterialTheme.colorScheme.outlineVariant,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable { onSelectTab(tab.id) }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.PushPin,
                                            contentDescription = null,
                                            tint = if (isActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = tab.faviconOverride.symbol.ifBlank { tab.displayTitle.take(10) },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                }

                // Groups (Nested Sub-Groups)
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

                // Tab Stacks
                val ungrouped = unpinnedTabs.filter { it.groupId == null || workspaceGroups.none { g -> g.id == it.groupId } }
                val stacked = ungrouped.filter { it.stackId != null }.groupBy { it.stackId!! }
                stacked.forEach { (stackId, stackTabs) ->
                    item(key = "stack_$stackId") {
                        val expanded = stackId in expandedStackIds
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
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
                                    Icon(Icons.Filled.Layers, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        "Tumpukan · ${stackTabs.size} tab",
                                        style = MaterialTheme.typography.titleSmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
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

            // Minimalist Hairline Bottom Creation Dock
            HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                OutlinedButton(
                    onClick = { onNewTab(true) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Outlined.VisibilityOff, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("Penyamaran", style = MaterialTheme.typography.labelLarge)
                }
                Button(
                    onClick = { onNewTab(false) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("tab_switcher_new_tab_btn")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("Tab Baru", style = MaterialTheme.typography.labelLarge)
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
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = (depth * 12).dp)
            .border(0.8.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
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
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Spacer(Modifier.width(9.dp))
                Text(
                    text = group.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${groupTabs.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 4.dp)
                )
                IconButton(onClick = { onCreateSubGroup(group.id) }) {
                    Icon(Icons.Filled.CreateNewFolder, contentDescription = "Buat sub-grup", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                }
                Icon(
                    if (group.isCollapsed) Icons.Filled.ExpandMore else Icons.Filled.ExpandLess,
                    contentDescription = if (group.isCollapsed) "Bentangkan grup" else "Lipat grup",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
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
    val container = DefaultContainers.byId(tab.containerId)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isActive || isSelected) 1.3.dp else 0.75.dp,
                color = when {
                    isSelected -> MaterialTheme.colorScheme.secondary
                    isActive -> MaterialTheme.colorScheme.onSurface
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
            modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 8.dp, end = 2.dp)
        ) {
            if (isMultiSelectMode) {
                IconButton(onClick = onToggleMultiSelect) {
                    Icon(
                        if (isSelected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                        contentDescription = "Pilih tab",
                        tint = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Clean Thumbnail Frame
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .width(66.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .border(0.6.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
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
                                tab.isHibernated -> "zZ"
                                tab.isIncognito -> "Ø"
                                tab.url == HOME_URL -> "W"
                                else -> tab.displayTitle.firstOrNull()?.uppercaseChar()?.toString() ?: "W"
                            }
                        },
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    if (tab.isIncognito) {
                        Icon(Icons.Outlined.VisibilityOff, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(12.dp))
                    } else if (tab.containerId != DefaultContainers.PERSONAL.id) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color(container.colorHex))
                        )
                    } else if (tab.colorHex != null) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color(tab.colorHex))
                        )
                    }
                    if (tab.isLocked) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(12.dp))
                    }
                    Text(
                        text = tab.displayTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = when {
                        tab.isHibernated -> "Tertidur · hemat memori"
                        tab.url == HOME_URL -> "Beranda"
                        else -> SmartOmniboxEngine.extractHost(tab.url).ifBlank { tab.url }
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (tab.isPlayingAudio || tab.isMuted) {
                IconButton(onClick = onToggleMute) {
                    Icon(
                        if (tab.isMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                        contentDescription = stringResource(if (tab.isMuted) R.string.cd_unmute_tab else R.string.cd_mute_tab),
                        tint = if (tab.isMuted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        Icons.Filled.MoreVert,
                        contentDescription = "Aksi tab",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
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
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@Composable
private fun UtilityChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .border(0.7.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(5.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
        }
    }
}
