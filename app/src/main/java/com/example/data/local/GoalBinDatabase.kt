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
        TranslationEntity::class,
        CompetitionEntity::class
    ],
    version = 3,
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

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS competitions (
                        id TEXT NOT NULL PRIMARY KEY,
                        slug TEXT NOT NULL,
                        officialName TEXT NOT NULL,
                        alternativeNamesJson TEXT NOT NULL,
                        country TEXT NOT NULL,
                        confederation TEXT NOT NULL,
                        competitionType TEXT NOT NULL,
                        gender TEXT NOT NULL,
                        ageCategory TEXT NOT NULL,
                        divisionLevel INTEGER,
                        season TEXT,
                        availableSeasonsJson TEXT NOT NULL,
                        startDate TEXT,
                        endDate TEXT,
                        status TEXT NOT NULL,
                        teamCount INTEGER,
                        availableFixturesCount INTEGER NOT NULL,
                        availableStatisticsJson TEXT NOT NULL,
                        availableBettingMarketsJson TEXT NOT NULL,
                        dataProvider TEXT NOT NULL,
                        lastUpdatedUtc INTEGER NOT NULL,
                        hasMissingFixtures INTEGER NOT NULL,
                        hasMissingStats INTEGER NOT NULL,
                        missingDataReason TEXT,
                        logoUrl TEXT,
                        discoveryChange TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_competitions_confederation ON competitions (confederation)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_competitions_country ON competitions (country)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_competitions_competitionType ON competitions (competitionType)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_competitions_gender ON competitions (gender)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_competitions_status ON competitions (status)")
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
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
