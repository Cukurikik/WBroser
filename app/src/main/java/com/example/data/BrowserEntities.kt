package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "windows")
data class WindowEntity(
    @PrimaryKey val id: String,
    val name: String,
    val createdAt: Long
)

@Entity(tableName = "workspaces")
data class WorkspaceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorHex: Long,
    val iconKey: String,
    val sortOrder: Int
)

@Entity(tableName = "tab_groups")
data class TabGroupEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorHex: Long,
    val workspaceId: String,
    val parentGroupId: String?,
    val isCollapsed: Boolean,
    val sortOrder: Int
)

@Entity(tableName = "tabs")
data class TabEntity(
    @PrimaryKey val id: String,
    val windowId: String,
    val workspaceId: String,
    val groupId: String?,
    val stackId: String?,
    val parentTabId: String?,
    val containerId: String,
    val url: String,
    val title: String,
    val customTitle: String?,
    val colorHex: Long?,
    val faviconOverrideName: String,
    val isPinned: Boolean,
    val isLocked: Boolean,
    val isIncognito: Boolean,
    val isHibernated: Boolean,
    val isMuted: Boolean,
    val textZoomPercent: Int,
    val pageZoomPercent: Int,
    val autoRefreshSeconds: Int,
    val sortOrder: Int,
    val lastActiveAt: Long,
    val createdAt: Long
)

@Entity(tableName = "recently_closed_tabs")
data class RecentlyClosedTabEntity(
    @PrimaryKey val id: String,
    val title: String,
    val url: String,
    val workspaceId: String,
    val isIncognito: Boolean,
    val closedAt: Long
)

@Entity(tableName = "search_engines")
data class SearchEngineEntity(
    @PrimaryKey val id: String,
    val name: String,
    val keyword: String,
    val urlTemplate: String,
    val isDefault: Boolean
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey val id: String,
    val title: String,
    val url: String,
    val folder: String,
    val createdAt: Long
)

@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey val id: String,
    val title: String,
    val url: String,
    val visitedAt: Long
)

@Entity(tableName = "saved_sessions")
data class SavedSessionEntity(
    @PrimaryKey val id: String,
    val name: String,
    val tabsJson: String,
    val tabCount: Int,
    val isAutoBackup: Boolean,
    val savedAt: Long
)

@Entity(tableName = "send_to_self")
data class SendToSelfEntity(
    @PrimaryKey val id: String,
    val title: String,
    val url: String,
    val deviceLabel: String,
    val createdAt: Long
)

@Entity(tableName = "site_rules")
data class SiteRuleEntity(
    @PrimaryKey val host: String,
    val isMuted: Boolean,
    val zoomPercent: Int
)
