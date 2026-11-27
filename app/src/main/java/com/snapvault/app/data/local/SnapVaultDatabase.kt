package com.snapvault.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ScreenshotEntity::class,
        MovieEntity::class,
        ListItemEntity::class,
        CalendarEventEntity::class,
        SavedLinkEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SnapVaultDatabase : RoomDatabase() {
    abstract fun screenshotDao(): ScreenshotDao
    abstract fun movieDao(): MovieDao
    abstract fun listItemDao(): ListItemDao
    abstract fun calendarEventDao(): CalendarEventDao
    abstract fun savedLinkDao(): SavedLinkDao

    companion object {
        @Volatile
        private var INSTANCE: SnapVaultDatabase? = null

        fun getInstance(context: Context): SnapVaultDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    SnapVaultDatabase::class.java,
                    "snapvault.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
