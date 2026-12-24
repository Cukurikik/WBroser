package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BrowserDao {

    // Windows
    @Query("SELECT * FROM windows ORDER BY createdAt ASC")
    fun observeWindows(): Flow<List<WindowEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWindow(window: WindowEntity)

    @Query("DELETE FROM windows WHERE id = :id")
    suspend fun deleteWindow(id: String)

    // Workspaces
    @Query("SELECT * FROM workspaces ORDER BY sortOrder ASC")
    fun observeWorkspaces(): Flow<List<WorkspaceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkspace(workspace: WorkspaceEntity)

    @Query("DELETE FROM workspaces WHERE id = :id")
    suspend fun deleteWorkspace(id: String)

    // Tab Groups
    @Query("SELECT * FROM tab_groups ORDER BY sortOrder ASC")
    fun observeGroups(): Flow<List<TabGroupEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGroup(group: TabGroupEntity)

    @Query("DELETE FROM tab_groups WHERE id = :id")
    suspend fun deleteGroup(id: String)

    // Tabs
    @Query("SELECT * FROM tabs ORDER BY isPinned DESC, sortOrder ASC, createdAt ASC")
    fun observeTabs(): Flow<List<TabEntity>>

    @Query("SELECT * FROM tabs ORDER BY isPinned DESC, sortOrder ASC, createdAt ASC")
    suspend fun getTabsSnapshot(): List<TabEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTab(tab: TabEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTabs(tabs: List<TabEntity>)

    @Query("DELETE FROM tabs WHERE id = :id")
    suspend fun deleteTab(id: String)

    @Query("DELETE FROM tabs WHERE id IN (:ids)")
    suspend fun deleteTabsByIds(ids: List<String>)

    @Query("DELETE FROM tabs WHERE windowId = :windowId")
    suspend fun deleteTabsByWindow(windowId: String)

    @Query("DELETE FROM tabs WHERE workspaceId = :workspaceId")
    suspend fun deleteTabsByWorkspace(workspaceId: String)

    // Recently Closed
    @Query("SELECT * FROM recently_closed_tabs ORDER BY closedAt DESC LIMIT 40")
    fun observeRecentlyClosed(): Flow<List<RecentlyClosedTabEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecentlyClosed(item: RecentlyClosedTabEntity)

    @Query("DELETE FROM recently_closed_tabs WHERE id = :id")
    suspend fun deleteRecentlyClosed(id: String)

    @Query("DELETE FROM recently_closed_tabs")
    suspend fun clearRecentlyClosed()

    // Search Engines
    @Query("SELECT * FROM search_engines ORDER BY isDefault DESC, name ASC")
    fun observeSearchEngines(): Flow<List<SearchEngineEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSearchEngine(engine: SearchEngineEntity)

    @Query("DELETE FROM search_engines WHERE id = :id")
    suspend fun deleteSearchEngine(id: String)

    // Bookmarks
    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    fun observeBookmarks(): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: String)

    @Query("DELETE FROM bookmarks WHERE url = :url")
    suspend fun deleteBookmarkByUrl(url: String)

    // History
    @Query("SELECT * FROM history ORDER BY visitedAt DESC LIMIT 200")
    fun observeHistory(): Flow<List<HistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(entry: HistoryEntity)

    @Query("DELETE FROM history WHERE id = :id")
    suspend fun deleteHistory(id: String)

    @Query("DELETE FROM history WHERE visitedAt >= :cutoffMs")
    suspend fun deleteHistorySince(cutoffMs: Long)

    @Query("DELETE FROM history WHERE LOWER(url) LIKE '%' || LOWER(:domain) || '%'")
    suspend fun deleteHistoryByDomain(domain: String)

    @Query("DELETE FROM history")
    suspend fun clearHistory()

    // Saved Sessions
    @Query("SELECT * FROM saved_sessions ORDER BY isAutoBackup ASC, savedAt DESC LIMIT 30")
    fun observeSavedSessions(): Flow<List<SavedSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: SavedSessionEntity)

    @Query("DELETE FROM saved_sessions WHERE id = :id")
    suspend fun deleteSession(id: String)

    @Query("DELETE FROM saved_sessions WHERE isAutoBackup = 1")
    suspend fun clearAutoBackups()

    // Send To Self
    @Query("SELECT * FROM send_to_self ORDER BY createdAt DESC LIMIT 50")
    fun observeSendToSelf(): Flow<List<SendToSelfEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSendToSelf(item: SendToSelfEntity)

    @Query("DELETE FROM send_to_self WHERE id = :id")
    suspend fun deleteSendToSelf(id: String)

    // Site Rules
    @Query("SELECT * FROM site_rules")
    fun observeSiteRules(): Flow<List<SiteRuleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSiteRule(rule: SiteRuleEntity)
}
