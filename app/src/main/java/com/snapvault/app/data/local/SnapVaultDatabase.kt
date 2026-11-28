package com.snapvault.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE movies ADD COLUMN mediaType TEXT NOT NULL DEFAULT 'MOVIE'")
        db.execSQL("ALTER TABLE movies ADD COLUMN genresCsv TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE movies ADD COLUMN runtimeOrEpisodes TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE movies ADD COLUMN status TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE movies ADD COLUMN tagline TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE movies ADD COLUMN externalUrl TEXT NOT NULL DEFAULT ''")
    }
}

@Database(
    entities = [
        ScreenshotEntity::class,
        MovieEntity::class,
        ListItemEntity::class,
        CalendarEventEntity::class,
        SavedLinkEntity::class
    ],
    version = 2,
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
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
