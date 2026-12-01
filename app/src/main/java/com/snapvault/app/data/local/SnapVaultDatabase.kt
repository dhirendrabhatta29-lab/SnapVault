package com.snapvault.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ScreenshotEntity::class,
        MovieEntity::class,
        ListItemEntity::class,
        CalendarEventEntity::class,
        SavedLinkEntity::class
    ],
    version = 4,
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

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                migrateMoviesToV3Schema(db)
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                migrateMoviesToV3Schema(db)
            }
        }

        private val MIGRATION_1_3 = object : Migration(1, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                migrateMoviesToV3Schema(db)
            }
        }

        private fun migrateMoviesToV3Schema(db: SupportSQLiteDatabase) {
            val existingCols = mutableSetOf<String>()
            db.query("PRAGMA table_info(`movies`)").use { cursor ->
                val nameIndex = cursor.getColumnIndex("name")
                while (cursor.moveToNext()) {
                    if (nameIndex >= 0) {
                        existingCols += cursor.getString(nameIndex)
                    }
                }
            }

            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `movies_new` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`tmdbId` INTEGER, " +
                    "`mediaType` TEXT NOT NULL, " +
                    "`title` TEXT NOT NULL, " +
                    "`year` TEXT NOT NULL, " +
                    "`overview` TEXT NOT NULL, " +
                    "`posterUrl` TEXT, " +
                    "`backdropUrl` TEXT, " +
                    "`rating` REAL NOT NULL, " +
                    "`genresCsv` TEXT NOT NULL, " +
                    "`runtimeOrEpisodes` TEXT NOT NULL, " +
                    "`sourceType` TEXT NOT NULL, " +
                    "`sourceLabel` TEXT NOT NULL, " +
                    "`isWatched` INTEGER NOT NULL, " +
                    "`addedAtMillis` INTEGER NOT NULL)"
            )

            val mediaTypeExpr = if ("mediaType" in existingCols) {
                "CASE WHEN LOWER(`mediaType`) = 'tv' THEN 'tv' ELSE 'movie' END"
            } else {
                "'movie'"
            }
            val genresExpr = if ("genresCsv" in existingCols) "COALESCE(`genresCsv`, '')" else "''"
            val runtimeExpr = if ("runtimeOrEpisodes" in existingCols) "COALESCE(`runtimeOrEpisodes`, '')" else "''"

            db.execSQL(
                "INSERT INTO `movies_new` (" +
                    "`id`, `tmdbId`, `mediaType`, `title`, `year`, `overview`, " +
                    "`posterUrl`, `backdropUrl`, `rating`, `genresCsv`, `runtimeOrEpisodes`, " +
                    "`sourceType`, `sourceLabel`, `isWatched`, `addedAtMillis`) " +
                    "SELECT `id`, `tmdbId`, $mediaTypeExpr, `title`, `year`, `overview`, " +
                    "`posterUrl`, `backdropUrl`, `rating`, $genresExpr, $runtimeExpr, " +
                    "`sourceType`, `sourceLabel`, `isWatched`, `addedAtMillis` FROM `movies`"
            )

            db.execSQL("DROP TABLE `movies`")
            db.execSQL("ALTER TABLE `movies_new` RENAME TO `movies`")
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val existingCols = mutableSetOf<String>()
                db.query("PRAGMA table_info(`list_items`)").use { cursor ->
                    val nameIndex = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) {
                        if (nameIndex >= 0) {
                            existingCols += cursor.getString(nameIndex)
                        }
                    }
                }
                if ("imageUrl" !in existingCols) {
                    db.execSQL("ALTER TABLE `list_items` ADD COLUMN `imageUrl` TEXT")
                }
            }
        }

        fun getInstance(context: Context): SnapVaultDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    SnapVaultDatabase::class.java,
                    "snapvault.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_1_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
