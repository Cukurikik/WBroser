package com.example.tabs.presentation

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BrowserWindow
import com.example.data.TabGroup
import com.example.data.TabItem
import com.example.data.Workspace
import com.example.tabs.domain.PowerTabEngine
import com.example.tabs.domain.PowerTabUiState
import com.example.tabs.domain.QuickTabFilter
import com.example.tabs.domain.TabSortCriterion

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PowerTabMatrixPanel(
    powerState: PowerTabUiState,
    allTabs: List<TabItem>,
    windowTabs: List<TabItem>,
    activeTabId: String,
    groups: List<TabGroup>,
    workspaces: List<Workspace>,
    windows: List<BrowserWindow>,
    bookmarkFolders: List<String>,
    viewModel: PowerTabViewModel,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onHibernateTab: (String) -> Unit,
    onHibernateAllInactive: () -> Unit,
    onUnloadTabGroup: (String) -> Unit,
    onAutoGroupByDomain: () -> Unit,
    onSortTabs: (TabSortCriterion) -> Unit,
    onSetTabRefreshInterval: (String, Int) -> Unit,
    onStopAllAutoRefresh: () -> Unit,
    onToggleMuteTab: (String) -> Unit,
    onMoveTabToWindow: (String, String) -> Unit,
    onMoveTabToWorkspace: (String, String) -> Unit,
    onRenameGroup: (String, String) -> Unit,
    onSaveGroupAsBookmarkFolder: (String) -> Unit,
    onOpenBookmarkFolderAsGroup: (String) -> Unit,
    onMoveGroupToNewWindow: (String) -> Unit,
    onCloseGroupWithUndo: (String) -> Unit,
    onUndoCloseGroup: () -> Unit,
    onUndoLastTabMove: () -> Unit,
    onHibernateWorkspace: (String) -> Unit,
    onSwitchWorkspace: (String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var groupRenameTarget by remember { mutableStateOf<TabGroup?>(null) }
    var renameText by remember { mutableStateOf("") }
    var badgeEditTab by remember { mutableStateOf<TabItem?>(null) }
    var badgeText by remember { mutableStateOf("") }

    val filtered = remember(windowTabs, powerState.quickFilter, powerState.unreadTabIds, search) {
        PowerTabEngine.filterTabs(windowTabs, powerState.quickFilter, powerState.unreadTabIds, search)
    }
    val matrix = remember(filtered) { PowerTabEngine.groupByDomainMatrix(filtered) }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // Search & Quick Filters
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            label = { Text("Saring tab berdasarkan judul atau URL") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("power_tab_search")
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            QuickTabFilter.entries.forEach { f ->
                val count = remember(windowTabs, powerState.unreadTabIds, f) {
                    PowerTabEngine.filterTabs(windowTabs, f, powerState.unreadTabIds).size
                }
                FilterChip(
                    selected = powerState.quickFilter == f,
                    onClick = { viewModel.setQuickFilter(f) },
                    label = { Text("${f.label} ($count)") },
                    modifier = Modifier.testTag("power_filter_${f.name.lowercase()}")
                )
            }
        }

        // Undo Banners when available
        if (powerState.lastClosedGroup != null || powerState.lastUndoMove != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (powerState.lastClosedGroup != null) {
                    FilledTonalButton(onClick = onUndoCloseGroup, modifier = Modifier.weight(1f)) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Urungkan Tutup Grup", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (powerState.lastUndoMove != null) {
                    FilledTonalButton(onClick = onUndoLastTabMove, modifier = Modifier.weight(1f)) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Urungkan Pindah Tab", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // Quick Power Operations
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(12.dp)) {
                Text("Aksi Cepat Manajemen Tab", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilledTonalButton(onClick = onHibernateAllInactive, modifier = Modifier.testTag("btn_hibernate_all_inactive")) {
                        Icon(Icons.Filled.Snooze, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Tidurkan Semua Pasif")
                    }
                    FilledTonalButton(onClick = onAutoGroupByDomain, modifier = Modifier.testTag("btn_auto_group_domain")) {
                        Icon(Icons.Filled.GridView, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Kelompokkan per Domain")
                    }
                    OutlinedButton(onClick = onStopAllAutoRefresh, modifier = Modifier.testTag("btn_stop_all_refresh")) {
                        Icon(Icons.Filled.PauseCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Hentikan Auto-Refresh")
                    }
                }
                HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Sort, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Text("Urutkan:", style = MaterialTheme.typography.labelMedium)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    TabSortCriterion.entries.forEach { criterion ->
                        AssistChip(
                            onClick = { onSortTabs(criterion) },
                            label = { Text(criterion.label) },
                            modifier = Modifier.testTag("sort_${criterion.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // Workspace Tab Counters & Hibernation
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(12.dp)) {
                Text("Ruang Kerja & Jumlah Tab", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                workspaces.forEach { ws ->
                    val wsTabs = allTabs.filter { it.workspaceId == ws.id }
                    val hibernated = wsTabs.count { it.isHibernated }
                    val accent = Color(ws.colorHex)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSwitchWorkspace(ws.id) }
                            .padding(horizontal = 6.dp, vertical = 6.dp)
                    ) {
                        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(accent))
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ws.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("${wsTabs.size} tab ($hibernated tertidur)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { onHibernateWorkspace(ws.id) }) {
                            Text("Tidurkan")
                        }
                    }
                }
            }
        }

        // Tab Group Color Legend & Bookmark Folder Integration
        if (groups.isNotEmpty() || bookmarkFolders.isNotEmpty()) {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(12.dp)) {
                    Text("Legenda & Operasi Grup Tab", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    groups.forEach { g ->
                        val gTabs = allTabs.filter { it.groupId == g.id }
                        var menuOpen by remember(g.id) { mutableStateOf(false) }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(Color(g.colorHex)))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "${g.name} (${gTabs.size})",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Box {
                                IconButton(onClick = { menuOpen = true }) {
                                    Icon(Icons.Filled.MoreVert, contentDescription = "Opsi grup ${g.name}")
                                }
                                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                    DropdownMenuItem(
                                        text = { Text("Ubah Nama Grup") },
                                        onClick = {
                                            menuOpen = false
                                            groupRenameTarget = g
                                            renameText = g.name
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Tidurkan Semua Tab di Grup") },
                                        onClick = { menuOpen = false; onUnloadTabGroup(g.id) }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Simpan Grup sebagai Folder Bookmark") },
                                        onClick = { menuOpen = false; onSaveGroupAsBookmarkFolder(g.id) }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Pindahkan Grup ke Jendela Baru") },
                                        onClick = { menuOpen = false; onMoveGroupToNewWindow(g.id) }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Tutup Seluruh Grup (Urungkan)") },
                                        onClick = { menuOpen = false; onCloseGroupWithUndo(g.id) }
                                    )
                                }
                            }
                        }
                    }

                    if (bookmarkFolders.isNotEmpty()) {
                        HorizontalDivider()
                        Text("Buka Folder Bookmark sebagai Grup Tab:", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            bookmarkFolders.forEach { folder ->
                                AssistChip(
                                    onClick = { onOpenBookmarkFolderAsGroup(folder) },
                                    leadingIcon = { Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                    label = { Text(folder) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Domain Matrix Overview
        Text(
            "Matriks Tab per Domain (${filtered.size} tab • ${matrix.size} domain)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        if (matrix.isEmpty()) {
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Text("Tidak ada tab yang cocok dengan filter.", modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodySmall)
            }
        } else {
            matrix.forEach { (domain, domainTabs) ->
                val domainRam = domainTabs.sumOf { PowerTabEngine.estimateTabRamMb(it) }
                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Filled.Layers, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(6.dp))
                            Text(domain, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Text("${domainTabs.size} tab • ~${domainRam} MB", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        HorizontalDivider()
                        domainTabs.forEach { tab ->
                            val isActive = tab.id == activeTabId
                            val isUnread = tab.id in powerState.unreadTabIds
                            val isPulse = tab.id in powerState.loadCompletedPulseTabIds
                            val ramMb = PowerTabEngine.estimateTabRamMb(tab)
                            val ageAlpha = PowerTabEngine.computeAgeAlpha(tab, enabled = powerState.settings.showTabAgeIndicator)
                            val displayTitle = PowerTabEngine.applyTitleMask(
                                tab.displayTitle,
                                powerState.settings.titleMaskRegex,
                                powerState.settings.titleMaskReplacement
                            )
                            val customBadge = powerState.customBadgesByTabId[tab.id]
                            var rowMenuOpen by remember(tab.id) { mutableStateOf(false) }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .alpha(ageAlpha)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isActive) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                    .then(
                                        if (isActive && powerState.settings.highContrastActiveBorder) {
                                            Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp))
                                        } else Modifier
                                    )
                                    .clickable {
                                        viewModel.markTabViewed(tab.id)
                                        onSelectTab(tab.id)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                if (tab.isPinned) {
                                    Icon(Icons.Filled.PushPin, contentDescription = "Disematkan", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(4.dp))
                                }
                                if (tab.isHibernated && powerState.settings.showFreezeIcon) {
                                    Icon(Icons.Filled.AcUnit, contentDescription = "Tab tertidur", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.tertiary)
                                    Spacer(Modifier.width(4.dp))
                                }
                                if (isUnread && powerState.settings.showUnreadIndicator) {
                                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                                    Spacer(Modifier.width(5.dp))
                                } else if (isPulse && powerState.settings.showLoadCompletePulse) {
                                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(MaterialTheme.colorScheme.tertiary))
                                    Spacer(Modifier.width(5.dp))
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            displayTitle,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                            fontStyle = if (isUnread) FontStyle.Italic else FontStyle.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (!customBadge.isNullOrBlank()) {
                                            Spacer(Modifier.width(5.dp))
                                            Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.primary) {
                                                Text(customBadge, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp))
                                            }
                                        }
                                    }
                                    val metaParts = buildList {
                                        if (powerState.settings.showRamTooltip) add("~${ramMb} MB")
                                        add(PowerTabEngine.formatAgeLabel(tab))
                                        if (tab.autoRefreshSeconds > 0) add("Refresh ${tab.autoRefreshSeconds}d")
                                        if (tab.isPlayingAudio) add("Audio Aktif")
                                    }
                                    Text(
                                        metaParts.joinToString(" • "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Box {
                                    IconButton(onClick = { rowMenuOpen = true }) {
                                        Icon(Icons.Filled.MoreVert, contentDescription = "Menu tab $displayTitle")
                                    }
                                    DropdownMenu(expanded = rowMenuOpen, onDismissRequest = { rowMenuOpen = false }) {
                                        DropdownMenuItem(
                                            text = { Text(if (tab.isHibernated) "Bangunkan Tab" else "Tidurkan Tab Ini") },
                                            leadingIcon = { Icon(Icons.Filled.Snooze, contentDescription = null) },
                                            onClick = { rowMenuOpen = false; onHibernateTab(tab.id) }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(if (tab.isMuted) "Aktifkan Suara Tab" else "Bisukan Tab") },
                                            leadingIcon = { Icon(if (tab.isMuted) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff, contentDescription = null) },
                                            onClick = { rowMenuOpen = false; onToggleMuteTab(tab.id) }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Auto-Refresh: 10 detik") },
                                            leadingIcon = { Icon(Icons.Filled.Refresh, contentDescription = null) },
                                            onClick = { rowMenuOpen = false; onSetTabRefreshInterval(tab.id, 10) }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Auto-Refresh: 5 menit") },
                                            leadingIcon = { Icon(Icons.Filled.Refresh, contentDescription = null) },
                                            onClick = { rowMenuOpen = false; onSetTabRefreshInterval(tab.id, 300) }
                                        )
                                        if (tab.autoRefreshSeconds > 0) {
                                            DropdownMenuItem(
                                                text = { Text("Matikan Auto-Refresh Tab Ini") },
                                                onClick = { rowMenuOpen = false; onSetTabRefreshInterval(tab.id, 0) }
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text("Pasang Lencana Khusus") },
                                            leadingIcon = { Icon(Icons.Filled.BookmarkAdd, contentDescription = null) },
                                            onClick = {
                                                rowMenuOpen = false
                                                badgeEditTab = tab
                                                badgeText = powerState.customBadgesByTabId[tab.id].orEmpty()
                                            }
                                        )
                                        windows.filter { it.id != tab.windowId }.forEach { w ->
                                            DropdownMenuItem(
                                                text = { Text("Pindah ke Jendela: ${w.name}") },
                                                onClick = { rowMenuOpen = false; onMoveTabToWindow(tab.id, w.id) }
                                            )
                                        }
                                        workspaces.filter { it.id != tab.workspaceId }.forEach { ws ->
                                            DropdownMenuItem(
                                                text = { Text("Pindah ke Ruang Kerja: ${ws.name}") },
                                                onClick = { rowMenuOpen = false; onMoveTabToWorkspace(tab.id, ws.id) }
                                            )
                                        }
                                    }
                                }

                                IconButton(onClick = { onCloseTab(tab.id) }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Tutup $displayTitle", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    groupRenameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { groupRenameTarget = null },
            title = { Text("Ubah Nama Grup Tab") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    label = { Text("Nama Grup Baru") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRenameGroup(target.id, renameText)
                    groupRenameTarget = null
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { groupRenameTarget = null }) { Text("Batal") } }
        )
    }

    badgeEditTab?.let { target ->
        AlertDialog(
            onDismissRequest = { badgeEditTab = null },
            title = { Text("Lencana Khusus Tab") },
            text = {
                OutlinedTextField(
                    value = badgeText,
                    onValueChange = { badgeText = it.take(4) },
                    singleLine = true,
                    label = { Text("Teks Lencana (maks 4 karakter, kosong untuk hapus)") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setTabBadge(target.id, badgeText)
                    badgeEditTab = null
                }) { Text("Terapkan") }
            },
            dismissButton = { TextButton(onClick = { badgeEditTab = null }) { Text("Batal") } }
        )
    }
}
