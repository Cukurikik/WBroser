package com.example.tabs.domain

import java.util.UUID

enum class CloseFocusRedirect(val label: String) {
    RIGHT("Tab Kanan"),
    LEFT("Tab Kiri"),
    OPENER("Tab Induk"),
    MRU("Terakhir Aktif")
}

enum class DoubleClickTabAction(val label: String) {
    NONE("Nonaktif"),
    CLOSE("Tutup Tab"),
    RELOAD("Muat Ulang"),
    HIBERNATE("Tidurkan"),
    DUPLICATE("Gandakan")
}

enum class CloseButtonVisibility(val label: String) {
    ALL("Semua Tab"),
    ACTIVE_ONLY("Tab Aktif Saja"),
    HOVER_ONLY("Saat Diarahkan"),
    HIDDEN("Sembunyikan")
}

enum class NewTabPlacement(val label: String) {
    NEXT_TO_CURRENT("Di Samping Tab Aktif"),
    END_OF_BAR("Di Ujung Bilah Tab")
}

enum class TabSortCriterion(val label: String) {
    CREATION_TIME("Waktu Dibuat"),
    TITLE_AZ("Judul A–Z"),
    TITLE_ZA("Judul Z–A"),
    DOMAIN("Nama Domain"),
    LAST_ACCESSED_RECENT("Baru Diakses")
}

enum class QuickTabFilter(val label: String) {
    ALL("Semua"),
    AUDIO("Audio"),
    UNREAD("Belum Dibaca"),
    HIBERNATED("Tidur"),
    PINNED("Disematkan")
}

enum class SplitDirection(val label: String) {
    VERTICAL_COLUMNS("Kiri–Kanan"),
    HORIZONTAL_ROWS("Atas–Bawah"),
    GRID_2X2("Kisi 2×2")
}

data class NamedSessionTemplate(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val urls: List<String>,
    val workspaceId: String = "ws_general"
)

data class SessionSnapshotEntry(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val tabCount: Int,
    val tabsJson: String,
    val savedAt: Long = System.currentTimeMillis()
)

data class SessionDiffSummary(
    val addedUrls: List<Pair<String, String>> = emptyList(),
    val removedUrls: List<Pair<String, String>> = emptyList(),
    val unchangedCount: Int = 0
)

data class SessionHealthReport(
    val isHealthy: Boolean,
    val totalTabs: Int,
    val totalWindows: Int,
    val totalWorkspaces: Int,
    val totalGroups: Int,
    val orphanedTabs: Int,
    val corruptedEntries: Int,
    val summaryMessage: String
)

data class TabUndoMoveRecord(
    val tabId: String,
    val previousSortOrder: Int,
    val previousWindowId: String,
    val previousWorkspaceId: String
)

data class ClosedGroupBackup(
    val groupName: String,
    val groupColorHex: Long,
    val workspaceId: String,
    val tabs: List<Pair<String, String>>
)

data class PowerTabSettings(
    val autoGroupByDomain: Boolean = false,
    val autoGroupByOpener: Boolean = true,
    val tabGroupAutoCollapseOthers: Boolean = false,
    val awakeWhitelistDomains: List<String> = listOf("meet.google.com", "slack.com", "discord.com"),
    val showTabAgeIndicator: Boolean = true,
    val showRamTooltip: Boolean = true,
    val showFreezeIcon: Boolean = true,
    val showOverflowCounter: Boolean = true,
    val showUnreadIndicator: Boolean = true,
    val showLoadCompletePulse: Boolean = true,
    val highContrastActiveBorder: Boolean = true,
    val closeFocusRedirect: CloseFocusRedirect = CloseFocusRedirect.MRU,
    val preventClosingLastTab: Boolean = true,
    val confirmCloseMultipleThreshold: Int = 10,
    val confirmClosingPinnedTab: Boolean = true,
    val preventDuplicateTabs: Boolean = false,
    val splitDirection: SplitDirection = SplitDirection.VERTICAL_COLUMNS,
    val stackAccordionMode: Boolean = true,
    val twoLevelStackBar: Boolean = true,
    val workspaceAutoHibernation: Boolean = false,
    val treeFlattenMode: Boolean = false,
    val treeMaxDepth: Int = 4,
    val titleMaskRegex: String = "\\(\\d+\\+?\\)\\s*",
    val titleMaskReplacement: String = "",
    val newTabPlacement: NewTabPlacement = NewTabPlacement.NEXT_TO_CURRENT,
    val emptyNewTabAutoFocusAddress: Boolean = true,
    val doubleClickTabAction: DoubleClickTabAction = DoubleClickTabAction.CLOSE,
    val doubleClickEmptyBarNewTab: Boolean = true,
    val middleClickTabCloses: Boolean = true,
    val autoScrollToActiveTab: Boolean = true,
    val lockWindowSizePositionJs: Boolean = true,
    val disableWindowCloseByScript: Boolean = true,
    val forcePopupLinksIntoTabs: Boolean = true,
    val allowAuthPopupExceptions: Boolean = true,
    val authPopupDomains: List<String> = listOf("accounts.google.com", "login.microsoftonline.com", "github.com", "paypal.com"),
    val popOutMinimalMode: Boolean = false,
    val stickyTabAudioMute: Boolean = true,
    val hoverDelayMs: Int = 350,
    val disablePreviewAnimation: Boolean = false,
    val minTabWidthDp: Int = 96,
    val maxTabWidthDp: Int = 220,
    val closeButtonVisibility: CloseButtonVisibility = CloseButtonVisibility.ALL,
    val recentlyClosedMaxLimit: Int = 50,
    val windowTitlePrefix: String = "",
    val windowTitleSuffix: String = "",
    val mergeSessionOnOpen: Boolean = true,
    val cycleOnlyWithinActiveGroup: Boolean = false,
    val tabBarLockMode: Boolean = false,
    val persistWindowZOrder: Boolean = true,
    val invertTabScrollWheel: Boolean = false
)

data class PowerTabUiState(
    val settings: PowerTabSettings = PowerTabSettings(),
    val quickFilter: QuickTabFilter = QuickTabFilter.ALL,
    val unreadTabIds: Set<String> = emptySet(),
    val loadCompletedPulseTabIds: Set<String> = emptySet(),
    val customBadgesByTabId: Map<String, String> = emptyMap(),
    val templates: List<NamedSessionTemplate> = emptyList(),
    val snapshots: List<SessionSnapshotEntry> = emptyList(),
    val windowZOrder: List<String> = emptyList(),
    val lastUndoMove: TabUndoMoveRecord? = null,
    val lastClosedGroup: ClosedGroupBackup? = null,
    val lastHealthReport: SessionHealthReport? = null,
    val collapsedTreeParentIds: Set<String> = emptySet(),
    val statusBanner: String? = null
)
