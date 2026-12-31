package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        LeagueEntity::class,
        TeamEntity::class,
        FixtureEntity::class,
        OddsSnapshotEntity::class,
        PredictionEntity::class,
        SlipEntity::class,
        SlipSelectionEntity::class,
        MatchReportEntity::class,
        ApiCacheEntity::class,
        FavoriteEntity::class,
        NewsEntity::class,
        TranslationEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class GoalBinDatabase : RoomDatabase() {
    abstract fun goalBinDao(): GoalBinDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE slips ADD COLUMN isTracked INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE slips ADD COLUMN trackedAtUtc INTEGER")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS translations (
                        cacheKey TEXT NOT NULL PRIMARY KEY,
                        targetLang TEXT NOT NULL,
                        translatedText TEXT NOT NULL,
                        updatedAtUtc INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var INSTANCE: GoalBinDatabase? = null

        fun getInstance(context: Context): GoalBinDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GoalBinDatabase::class.java,
                    "goalbin_ai.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
