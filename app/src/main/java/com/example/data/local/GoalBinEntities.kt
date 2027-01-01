package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "leagues")
data class LeagueEntity(
    @PrimaryKey val id: String,
    val slug: String,
    val name: String,
    val country: String,
    val logoUrl: String?,
    val provider: String,
    val updatedAtUtc: Long
)

@Entity(tableName = "teams")
data class TeamEntity(
    @PrimaryKey val id: String,
    val name: String,
    val shortName: String,
    val logoUrl: String?,
    val form: String?,
    val leagueRank: Int?,
    val points: Int?,
    val played: Int?,
    val wins: Int?,
    val draws: Int?,
    val losses: Int?,
    val goalsFor: Int?,
    val goalsAgainst: Int?,
    val updatedAtUtc: Long
)

@Entity(
    tableName = "fixtures",
    indices = [Index("leagueSlug"), Index("status"), Index("kickoffUtc")]
)
data class FixtureEntity(
    @PrimaryKey val id: String,
    val leagueId: String,
    val leagueSlug: String,
    val leagueName: String,
    val country: String,
    val homeTeamId: String,
    val homeTeamName: String,
    val homeTeamShort: String,
    val homeTeamLogo: String?,
    val homeTeamForm: String?,
    val homePlayed: Int?,
    val homeWins: Int?,
    val homeDraws: Int?,
    val homeLosses: Int?,
    val homeGoalsFor: Int?,
    val homeGoalsAgainst: Int?,
    val homeRank: Int?,
    val homePoints: Int?,
    val awayTeamId: String,
    val awayTeamName: String,
    val awayTeamShort: String,
    val awayTeamLogo: String?,
    val awayTeamForm: String?,
    val awayPlayed: Int?,
    val awayWins: Int?,
    val awayDraws: Int?,
    val awayLosses: Int?,
    val awayGoalsFor: Int?,
    val awayGoalsAgainst: Int?,
    val awayRank: Int?,
    val awayPoints: Int?,
    val kickoffUtc: Long,
    val status: String,
    val clockDisplay: String?,
    val homeScore: Int?,
    val awayScore: Int?,
    val homeHalfScore: Int?,
    val awayHalfScore: Int?,
    val venue: String?,
    val homeBookOdds: Double?,
    val drawBookOdds: Double?,
    val awayBookOdds: Double?,
    val over25BookOdds: Double?,
    val under25BookOdds: Double?,
    val sourceProvider: String,
    val lastUpdatedUtc: Long
)

@Entity(
    tableName = "odds_snapshots",
    indices = [Index("fixtureId"), Index("timestampUtc")]
)
data class OddsSnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fixtureId: String,
    val provider: String,
    val marketKey: String,
    val selectionKey: String,
    val decimalOdds: Double,
    val timestampUtc: Long
)

@Entity(
    tableName = "predictions",
    indices = [Index("fixtureId"), Index("createdAtUtc")]
)
data class PredictionEntity(
    @PrimaryKey val id: String,
    val fixtureId: String,
    val homeTeam: String,
    val awayTeam: String,
    val leagueName: String,
    val marketKey: String,
    val marketName: String,
    val selectionKey: String,
    val selectionLabel: String,
    val originalProbability: Double,
    val originalOdds: Double?,
    val fairOdds: Double,
    val originalEv: Double?,
    val predictionConfidence: Int,
    val dataConfidence: Int,
    val dataSources: String,
    val modelVersion: String,
    val aiExplanation: String?,
    val settlement: String,
    val createdAtUtc: Long,
    val kickoffUtc: Long
)

@Entity(
    tableName = "slips",
    indices = [Index("dateKey"), Index("tier")]
)
data class SlipEntity(
    @PrimaryKey val id: String,
    val dateKey: String,
    val tier: String,
    val version: Int,
    val combinedOdds: Double?,
    val combinedProbability: Double?,
    val isSimulation: Boolean,
    val isNoBet: Boolean,
    val noBetReason: String?,
    val correlationWarning: String?,
    val versionNote: String?,
    val createdAtUtc: Long,
    val updatedAtUtc: Long,
    val simulatedStake: Double,
    val simulatedProfitLoss: Double?,
    val isTracked: Boolean = false,
    val trackedAtUtc: Long? = null
)

@Entity(
    tableName = "slip_selections",
    foreignKeys = [
        ForeignKey(
            entity = SlipEntity::class,
            parentColumns = ["id"],
            childColumns = ["slipId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("slipId"), Index("fixtureId")]
)
data class SlipSelectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val slipId: String,
    val fixtureId: String,
    val homeTeam: String,
    val awayTeam: String,
    val leagueName: String,
    val kickoffUtc: Long,
    val marketKey: String,
    val marketName: String,
    val selectionKey: String,
    val selectionLabel: String,
    val estimatedProbability: Double,
    val oddsUsed: Double,
    val isFairOddsOnly: Boolean,
    val expectedValue: Double?,
    val predictionConfidence: Int,
    val dataConfidence: Int,
    val riskLevel: String,
    val rationale: String,
    val settlement: String,
    val correlationFlag: Boolean
)

@Entity(
    tableName = "match_reports",
    indices = [Index("fixtureId"), Index("languageCode")]
)
data class MatchReportEntity(
    @PrimaryKey val id: String,
    val fixtureId: String,
    val homeTeam: String,
    val awayTeam: String,
    val leagueName: String,
    val languageCode: String,
    val recommendation: String,
    val summary: String,
    val tacticalAnalysis: String,
    val supportingArgsJson: String,
    val counterArgsJson: String,
    val missingInfoJson: String,
    val confidenceExplanation: String,
    val riskClassification: String,
    val marketsToAvoidJson: String,
    val conclusion: String,
    val modelUsed: String,
    val generatedAtUtc: Long
)

@Entity(tableName = "api_cache")
data class ApiCacheEntity(
    @PrimaryKey val cacheKey: String,
    val payloadJson: String,
    val provider: String,
    val expiresAtUtc: Long,
    val savedAtUtc: Long
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val fixtureId: String,
    val addedAtUtc: Long
)

@Entity(
    tableName = "news_articles",
    indices = [Index("publishedAtUtc")]
)
data class NewsEntity(
    @PrimaryKey val id: String,
    val title: String,
    val summary: String,
    val sourceName: String,
    val sourceUrl: String,
    val publishedAtUtc: Long,
    val isVerifiedSource: Boolean,
    val category: String
)

@Entity(tableName = "translations")
data class TranslationEntity(
    @PrimaryKey val cacheKey: String,
    val targetLang: String,
    val translatedText: String,
    val updatedAtUtc: Long
)

@Entity(
    tableName = "competitions",
    indices = [
        Index("confederation"),
        Index("country"),
        Index("competitionType"),
        Index("gender"),
        Index("status")
    ]
)
data class CompetitionEntity(
    @PrimaryKey val id: String,
    val slug: String,
    val officialName: String,
    val alternativeNamesJson: String,
    val country: String,
    val confederation: String,
    val competitionType: String,
    val gender: String,
    val ageCategory: String,
    val divisionLevel: Int?,
    val season: String?,
    val availableSeasonsJson: String,
    val startDate: String?,
    val endDate: String?,
    val status: String,
    val teamCount: Int?,
    val availableFixturesCount: Int,
    val availableStatisticsJson: String,
    val availableBettingMarketsJson: String,
    val dataProvider: String,
    val lastUpdatedUtc: Long,
    val hasMissingFixtures: Boolean,
    val hasMissingStats: Boolean,
    val missingDataReason: String?,
    val logoUrl: String?,
    val discoveryChange: String
)

