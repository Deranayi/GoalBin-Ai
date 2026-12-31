package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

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
        NewsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class GoalBinDatabase : RoomDatabase() {
    abstract fun goalBinDao(): GoalBinDao

    companion object {
        @Volatile
        private var INSTANCE: GoalBinDatabase? = null

        fun getInstance(context: Context): GoalBinDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GoalBinDatabase::class.java,
                    "goalbin_ai.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
