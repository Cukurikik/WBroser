package com.example.tabs.presentation

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.data.TabGroup
import com.example.data.TabItem
import com.example.data.Workspace
import com.example.tabs.data.PowerTabRepository
import com.example.tabs.domain.ClosedGroupBackup
import com.example.tabs.domain.NamedSessionTemplate
import com.example.tabs.domain.PowerTabEngine
import com.example.tabs.domain.PowerTabSettings
import com.example.tabs.domain.PowerTabUiState
import com.example.tabs.domain.QuickTabFilter
import com.example.tabs.domain.SessionHealthReport
import com.example.tabs.domain.SessionSnapshotEntry
import com.example.tabs.domain.TabUndoMoveRecord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PowerTabViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = PowerTabRepository(application)
    private val _state = MutableStateFlow(
        PowerTabUiState(
            settings = repo.loadSettings(),
            templates = repo.loadTemplates(),
            snapshots = repo.loadSnapshots(),
            windowZOrder = repo.loadWindowZOrder()
        )
    )
    val state: StateFlow<PowerTabUiState> = _state.asStateFlow()

    fun showBanner(msg: String?) {
        _state.update { it.copy(statusBanner = msg) }
    }

    fun updateSettings(transform: (PowerTabSettings) -> PowerTabSettings) {
        val next = transform(_state.value.settings)
        repo.saveSettings(next)
        _state.update { it.copy(settings = next) }
    }

    fun setQuickFilter(filter: QuickTabFilter) {
        _state.update { it.copy(quickFilter = filter) }
    }

    fun markTabOpenedUnread(tabId: String) {
        _state.update { it.copy(unreadTabIds = it.unreadTabIds + tabId) }
    }

    fun markTabViewed(tabId: String) {
        _state.update {
            it.copy(
                unreadTabIds = it.unreadTabIds - tabId,
                loadCompletedPulseTabIds = it.loadCompletedPulseTabIds - tabId
            )
        }
    }

    fun markTabLoadPulse(tabId: String, isBackground: Boolean) {
        if (!isBackground) return
        _state.update { it.copy(loadCompletedPulseTabIds = it.loadCompletedPulseTabIds + tabId) }
    }

    fun setTabBadge(tabId: String, badge: String?) {
        _state.update { s ->
            val next = if (badge.isNullOrBlank()) s.customBadgesByTabId - tabId
            else s.customBadgesByTabId + (tabId to badge.take(4))
            s.copy(customBadgesByTabId = next)
        }
    }

    fun toggleAwakeWhitelistDomain(domain: String, add: Boolean) {
        val clean = domain.trim().lowercase()
        if (clean.isBlank()) return
        updateSettings { s ->
            val next = if (add) (s.awakeWhitelistDomains + clean).distinct()
            else s.awakeWhitelistDomains.filterNot { it.equals(clean, true) }
            s.copy(awakeWhitelistDomains = next)
        }
    }

    fun recordTabMoveForUndo(record: TabUndoMoveRecord) {
        _state.update { it.copy(lastUndoMove = record) }
    }

    fun clearUndoMove() {
        _state.update { it.copy(lastUndoMove = null) }
    }

    fun recordClosedGroupBackup(backup: ClosedGroupBackup) {
        _state.update { it.copy(lastClosedGroup = backup) }
    }

    fun clearClosedGroupBackup() {
        _state.update { it.copy(lastClosedGroup = null) }
    }

    fun saveNamedTemplate(name: String, tabs: List<TabItem>, workspaceId: String) {
        val urls = tabs.map { it.url }.filter { it.startsWith("http") }.distinct()
        if (urls.isEmpty()) {
            showBanner("Belum ada halaman web terbuka untuk dijadikan templat")
            return
        }
        val tpl = NamedSessionTemplate(
            name = name.ifBlank { "Templat Sesi" },
            urls = urls,
            workspaceId = workspaceId
        )
        val updated = listOf(tpl) + _state.value.templates
        repo.saveTemplates(updated)
        _state.update { it.copy(templates = updated) }
        showBanner("Templat '${tpl.name}' (${urls.size} tautan) disimpan")
    }

    fun deleteTemplate(id: String) {
        val updated = _state.value.templates.filterNot { it.id == id }
        repo.saveTemplates(updated)
        _state.update { it.copy(templates = updated) }
    }

    fun captureSessionSnapshot(tabs: List<TabItem>, customLabel: String? = null) {
        val json = PowerTabEngine.serializeTabsJson(tabs)
        val stamp = SimpleDateFormat("HH:mm • dd MMM", Locale.getDefault()).format(Date())
        val entry = SessionSnapshotEntry(
            label = customLabel?.takeIf { it.isNotBlank() } ?: "Snapshot $stamp",
            tabCount = tabs.count { !it.isIncognito },
            tabsJson = json
        )
        val updated = (listOf(entry) + _state.value.snapshots).take(10)
        repo.saveSnapshots(updated)
        _state.update { it.copy(snapshots = updated) }
        if (customLabel != null) showBanner("Snapshot sesi disimpan (${entry.tabCount} tab)")
    }

    fun recordWindowFocus(windowId: String) {
        if (!_state.value.settings.persistWindowZOrder || windowId.isBlank()) return
        val next = (listOf(windowId) + _state.value.windowZOrder.filterNot { it == windowId }).take(12)
        repo.saveWindowZOrder(next)
        _state.update { it.copy(windowZOrder = next) }
    }

    fun toggleTreeBranchCollapsed(parentTabId: String) {
        _state.update { s ->
            val next = if (parentTabId in s.collapsedTreeParentIds) {
                s.collapsedTreeParentIds - parentTabId
            } else {
                s.collapsedTreeParentIds + parentTabId
            }
            s.copy(collapsedTreeParentIds = next)
        }
    }

    fun runSessionHealthCheck(
        tabs: List<TabItem>,
        windowIds: Set<String>,
        workspaces: List<Workspace>,
        groups: List<TabGroup>,
        sessionsJson: List<String>
    ): SessionHealthReport {
        val report = PowerTabEngine.inspectSessionHealth(tabs, windowIds, workspaces, groups, sessionsJson)
        _state.update { it.copy(lastHealthReport = report) }
        showBanner(report.summaryMessage)
        return report
    }
}
