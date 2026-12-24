package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        WindowEntity::class,
        WorkspaceEntity::class,
        TabGroupEntity::class,
        TabEntity::class,
        RecentlyClosedTabEntity::class,
        SearchEngineEntity::class,
        BookmarkEntity::class,
        HistoryEntity::class,
        SavedSessionEntity::class,
        SendToSelfEntity::class,
        SiteRuleEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class BrowserDatabase : RoomDatabase() {
    abstract fun browserDao(): BrowserDao

    companion object {
        @Volatile
        private var INSTANCE: BrowserDatabase? = null

        fun getInstance(context: Context): BrowserDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BrowserDatabase::class.java,
                    "wbroser.db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
