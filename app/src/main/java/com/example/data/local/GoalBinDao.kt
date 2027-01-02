package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface GoalBinDao {
    // Fixtures
    @Query("SELECT * FROM fixtures ORDER BY CASE status WHEN 'LIVE' THEN 0 WHEN 'HALFTIME' THEN 0 WHEN 'SCHEDULED' THEN 1 WHEN 'FINISHED' THEN 2 ELSE 3 END, kickoffUtc ASC")
    fun observeAllFixtures(): Flow<List<FixtureEntity>>

    @Query("SELECT * FROM fixtures WHERE id = :fixtureId LIMIT 1")
    suspend fun getFixtureById(fixtureId: String): FixtureEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFixtures(fixtures: List<FixtureEntity>)

    @Query("DELETE FROM fixtures")
    suspend fun clearFixtures()

    @Query("DELETE FROM fixtures WHERE kickoffUtc < :startUtc OR kickoffUtc > :endUtc")
    suspend fun deleteFixturesOutsideRange(startUtc: Long, endUtc: Long)

    @Transaction
    suspend fun replaceAllFixtures(fixtures: List<FixtureEntity>) {
        clearFixtures()
        if (fixtures.isNotEmpty()) upsertFixtures(fixtures)
    }

    // Leagues
    @Query("SELECT * FROM leagues ORDER BY name ASC")
    fun observeLeagues(): Flow<List<LeagueEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLeagues(leagues: List<LeagueEntity>)

    // Favorites
    @Query("SELECT fixtureId FROM favorites")
    fun observeFavoriteIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE fixtureId = :fixtureId")
    suspend fun removeFavorite(fixtureId: String)

    // Odds Snapshots
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOddsSnapshots(snapshots: List<OddsSnapshotEntity>)

    @Query("SELECT * FROM odds_snapshots WHERE fixtureId = :fixtureId ORDER BY timestampUtc ASC")
    suspend fun getOddsSnapshotsForFixture(fixtureId: String): List<OddsSnapshotEntity>

    // Immutable Predictions — IGNORE on conflict so pre-match records are NEVER overwritten
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPredictionImmutable(prediction: PredictionEntity)

    @Query("SELECT * FROM predictions ORDER BY createdAtUtc DESC")
    fun observeAllPredictions(): Flow<List<PredictionEntity>>

    @Query("SELECT * FROM predictions WHERE settlement = 'PENDING'")
    suspend fun getPendingPredictions(): List<PredictionEntity>

    @Query("UPDATE predictions SET settlement = :settlement WHERE id = :id AND settlement = 'PENDING'")
    suspend fun settlePrediction(id: String, settlement: String)

    @Query("DELETE FROM predictions WHERE id = :id AND settlement = 'PENDING' AND kickoffUtc > :nowUtc")
    suspend fun deletePredictionBeforeKickoff(id: String, nowUtc: Long): Int

    // Slips & Selections
    @Query("SELECT * FROM slips ORDER BY dateKey DESC, version DESC, tier ASC")
    fun observeAllSlips(): Flow<List<SlipEntity>>

    @Query("SELECT * FROM slip_selections WHERE slipId = :slipId")
    suspend fun getSelectionsForSlip(slipId: String): List<SlipSelectionEntity>

    @Query("SELECT * FROM slip_selections WHERE slipId IN (:slipIds)")
    fun observeSelectionsForSlips(slipIds: List<String>): Flow<List<SlipSelectionEntity>>

    @Query("SELECT * FROM slip_selections WHERE slipId IN (:slipIds)")
    suspend fun getSelectionsForSlipIds(slipIds: List<String>): List<SlipSelectionEntity>

    @Query("SELECT * FROM slip_selections WHERE settlement = 'PENDING'")
    suspend fun getPendingSlipSelections(): List<SlipSelectionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSlip(slip: SlipEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSlipSelections(selections: List<SlipSelectionEntity>)

    @Query("DELETE FROM slip_selections WHERE slipId = :slipId")
    suspend fun deleteSelectionsForSlip(slipId: String)

    @Transaction
    suspend fun saveSlipWithSelections(slip: SlipEntity, selections: List<SlipSelectionEntity>) {
        insertSlip(slip)
        deleteSelectionsForSlip(slip.id)
        if (selections.isNotEmpty()) insertSlipSelections(selections)
    }

    @Query("UPDATE slip_selections SET settlement = :settlement WHERE id = :id")
    suspend fun updateSelectionSettlement(id: Long, settlement: String)

    @Query("UPDATE slips SET isTracked = :tracked, trackedAtUtc = :trackedAtUtc, updatedAtUtc = :nowUtc WHERE id = :slipId")
    suspend fun updateSlipTracked(slipId: String, tracked: Boolean, trackedAtUtc: Long?, nowUtc: Long)

    @Query("UPDATE slips SET simulatedProfitLoss = :pnl, updatedAtUtc = :nowUtc WHERE id = :slipId")
    suspend fun updateSlipProfitLoss(slipId: String, pnl: Double?, nowUtc: Long)

    @Query("SELECT * FROM slips WHERE isTracked = 1 ORDER BY trackedAtUtc DESC, dateKey DESC")
    fun observeTrackedSlips(): Flow<List<SlipEntity>>

    @Query("SELECT * FROM slips WHERE id = :slipId LIMIT 1")
    suspend fun getSlipById(slipId: String): SlipEntity?

    // Match Reports
    @Query("SELECT * FROM match_reports ORDER BY generatedAtUtc DESC")
    fun observeAllReports(): Flow<List<MatchReportEntity>>

    @Query("SELECT * FROM match_reports WHERE fixtureId = :fixtureId AND languageCode = :lang LIMIT 1")
    suspend fun getReportForFixture(fixtureId: String, lang: String): MatchReportEntity?

    @Query("SELECT * FROM match_reports WHERE fixtureId = :fixtureId ORDER BY generatedAtUtc DESC LIMIT 1")
    suspend fun getAnyReportForFixture(fixtureId: String): MatchReportEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReport(report: MatchReportEntity)

    // News
    @Query("SELECT * FROM news_articles ORDER BY publishedAtUtc DESC LIMIT 30")
    fun observeNews(): Flow<List<NewsEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNews(articles: List<NewsEntity>)

    @Query("DELETE FROM news_articles")
    suspend fun clearNews()

    @Transaction
    suspend fun replaceAllNews(articles: List<NewsEntity>) {
        clearNews()
        if (articles.isNotEmpty()) upsertNews(articles)
    }

    // API Cache
    @Query("SELECT * FROM api_cache WHERE cacheKey = :key LIMIT 1")
    suspend fun getCache(key: String): ApiCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putCache(entry: ApiCacheEntity)

    @Query("DELETE FROM api_cache")
    suspend fun clearApiCache()

    // AI Translations Cache
    @Query("SELECT * FROM translations WHERE cacheKey IN (:keys) AND targetLang = :lang")
    suspend fun getTranslations(keys: List<String>, lang: String): List<TranslationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTranslations(items: List<TranslationEntity>)

    // Global Competition Database
    @Query("SELECT * FROM competitions ORDER BY confederation ASC, country ASC, officialName ASC")
    fun observeCompetitions(): Flow<List<CompetitionEntity>>

    @Query("SELECT * FROM competitions")
    suspend fun getAllCompetitionsOnce(): List<CompetitionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCompetitions(items: List<CompetitionEntity>)
}
