package com.example.domain.model

enum class MatchStatus {
    SCHEDULED, LIVE, HALFTIME, FINISHED, POSTPONED, CANCELLED
}

enum class RiskLevel { LOW, MEDIUM, HIGH, VERY_HIGH }

enum class DataProvenance {
    VERIFIED,
    STATISTICAL_ESTIMATE,
    AI_PREDICTION,
    UNAVAILABLE
}

enum class MarketCategory {
    RESULT, GOALS, BTTS, CORNERS, CARDS, SHOTS, SPECIALS, OTHER
}

enum class SlipTier { SAFE, NORMAL, RISKY }

enum class SelectionSettlement {
    PENDING, WON, LOST, VOID, HALF_WON, HALF_LOST
}

data class LeagueInfo(
    val id: String,
    val slug: String,
    val name: String,
    val country: String,
    val logoUrl: String? = null,
    val provider: String
)

data class TeamInfo(
    val id: String,
    val name: String,
    val shortName: String,
    val logoUrl: String? = null,
    val form: String? = null, // e.g., "WWDLW"
    val leagueRank: Int? = null,
    val points: Int? = null,
    val played: Int? = null,
    val wins: Int? = null,
    val draws: Int? = null,
    val losses: Int? = null,
    val goalsFor: Int? = null,
    val goalsAgainst: Int? = null,
    val homeGoalsForAvg: Double? = null,
    val homeGoalsAgainstAvg: Double? = null,
    val awayGoalsForAvg: Double? = null,
    val awayGoalsAgainstAvg: Double? = null
)

data class MatchEventItem(
    val minute: String,
    val type: String, // GOAL, YELLOW_CARD, RED_CARD, SUBSTITUTION, PENALTY
    val teamSide: String, // HOME, AWAY
    val playerName: String,
    val detail: String? = null
)

data class TeamMatchStats(
    val possession: Double? = null,
    val shots: Int? = null,
    val shotsOnTarget: Int? = null,
    val corners: Int? = null,
    val yellowCards: Int? = null,
    val redCards: Int? = null,
    val fouls: Int? = null,
    val offsides: Int? = null,
    val passAccuracy: Double? = null,
    val bigChances: Int? = null,
    val xg: Double? = null,
    val xgIsModeled: Boolean = true
)

data class PlayerAbsence(
    val name: String,
    val position: String?,
    val status: String, // INJURED, SUSPENDED, DOUBTFUL
    val reason: String?,
    val isConfirmed: Boolean,
    val impactLevel: String, // HIGH, MEDIUM, LOW
    val teamSide: String // HOME, AWAY
)

data class LineupPlayer(
    val name: String,
    val number: String?,
    val position: String?,
    val isStarter: Boolean
)

data class MatchLineup(
    val homeFormation: String?,
    val awayFormation: String?,
    val isOfficial: Boolean,
    val homePlayers: List<LineupPlayer>,
    val awayPlayers: List<LineupPlayer>
)

data class OddsSnapshot(
    val id: Long = 0,
    val fixtureId: String,
    val provider: String,
    val marketKey: String,
    val selectionKey: String,
    val decimalOdds: Double,
    val timestampUtc: Long
)

data class OddsMovementSummary(
    val marketKey: String,
    val selectionKey: String,
    val openingOdds: Double,
    val currentOdds: Double,
    val movementPercent: Double,
    val impliedProbShiftPercent: Double,
    val snapshots: List<OddsSnapshot>,
    val isSharpMove: Boolean,
    val valueStillValid: Boolean
)

data class FixtureSummary(
    val id: String,
    val leagueId: String,
    val leagueSlug: String,
    val leagueName: String,
    val country: String,
    val homeTeam: TeamInfo,
    val awayTeam: TeamInfo,
    val kickoffUtc: Long,
    val status: MatchStatus,
    val clockDisplay: String? = null,
    val homeScore: Int? = null,
    val awayScore: Int? = null,
    val homeHalfScore: Int? = null,
    val awayHalfScore: Int? = null,
    val venue: String? = null,
    val homeBookOdds: Double? = null,
    val drawBookOdds: Double? = null,
    val awayBookOdds: Double? = null,
    val over25BookOdds: Double? = null,
    val under25BookOdds: Double? = null,
    val sourceProvider: String,
    val lastUpdatedUtc: Long,
    val isFavorite: Boolean = false
)

data class EvaluatedMarket(
    val fixtureId: String,
    val homeTeam: String,
    val awayTeam: String,
    val leagueName: String,
    val category: MarketCategory,
    val marketKey: String,
    val marketName: String,
    val selectionKey: String,
    val selectionLabel: String,
    val estimatedProbability: Double, // 0..1
    val marketImpliedProbability: Double?, // 0..1 (overround adjusted if complete)
    val fairOdds: Double,
    val bookmakerOdds: Double?,
    val expectedValue: Double?, // (p * odds) - 1
    val valueScore: Int, // 0..100
    val predictionConfidence: Int, // 0..100
    val dataConfidence: Int, // 0..100
    val riskLevel: RiskLevel,
    val isRecommended: Boolean,
    val isModeledOnly: Boolean,
    val supportingReasons: List<String>,
    val againstReasons: List<String>,
    val correlationTag: String,
    val provenance: DataProvenance = DataProvenance.STATISTICAL_ESTIMATE,
    val confidenceOutOf10: Int = (predictionConfidence / 10).coerceIn(1, 10)
)

data class TierRecommendation(
    val tier: SlipTier,
    val isNoBet: Boolean,
    val noBetReason: String? = null,
    val market: EvaluatedMarket? = null,
    val confidenceScore1to10: Int = 0,
    val explanation: String = "",
    val provenance: DataProvenance = DataProvenance.STATISTICAL_ESTIMATE
)

data class ScorelineProbability(
    val homeGoals: Int,
    val awayGoals: Int,
    val probability: Double
)

data class MatchAnalysis(
    val fixture: FixtureSummary,
    val expectedHomeGoals: Double,
    val expectedAwayGoals: Double,
    val expectedTotalCorners: Double?,
    val expectedTotalCards: Double?,
    val homeElo: Double,
    val awayElo: Double,
    val homeWinProb: Double,
    val drawProb: Double,
    val awayWinProb: Double,
    val bttsYesProb: Double,
    val over25Prob: Double,
    val predictionConfidence: Int,
    val dataConfidence: Int,
    val modelUncertainty: Double, // std dev from Monte Carlo
    val sampleSizeMatches: Int,
    val homeStats: TeamMatchStats?,
    val awayStats: TeamMatchStats?,
    val events: List<MatchEventItem>,
    val absences: List<PlayerAbsence>,
    val lineup: MatchLineup?,
    val likelyScorelines: List<ScorelineProbability>,
    val markets: List<EvaluatedMarket>,
    val bestStatisticalPick: EvaluatedMarket?,
    val bestValuePick: EvaluatedMarket?,
    val rejectedMarkets: List<Pair<EvaluatedMarket, String>>,
    val oddsMovement: List<OddsMovementSummary>,
    val h2hSummary: String?,
    val dataCoverageNotes: List<String>,
    val sourceProvider: String,
    val generatedAtUtc: Long,
    val lowestRiskRec: TierRecommendation? = null,
    val balancedRiskRec: TierRecommendation? = null,
    val slightlyRiskyRec: TierRecommendation? = null,
    val unavailableMarkets: List<Pair<String, String>> = emptyList(),
    val analysisChecklist: List<Pair<String, DataProvenance>> = emptyList()
)

data class SlipSelection(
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
    val riskLevel: RiskLevel,
    val rationale: String,
    val settlement: SelectionSettlement = SelectionSettlement.PENDING,
    val correlationFlag: Boolean = false
)

data class BettingSlip(
    val id: String,
    val dateKey: String,
    val tier: SlipTier,
    val version: Int,
    val selections: List<SlipSelection>,
    val combinedOdds: Double?,
    val combinedProbability: Double?,
    val isSimulation: Boolean,
    val isNoBet: Boolean,
    val noBetReason: String?,
    val correlationWarning: String?,
    val versionNote: String?,
    val createdAtUtc: Long,
    val updatedAtUtc: Long,
    val simulatedStake: Double = 10.0,
    val simulatedProfitLoss: Double? = null,
    val isTracked: Boolean = false,
    val trackedAtUtc: Long? = null,
    val adjustedCombinedProbability: Double? = null
)

data class NewsArticle(
    val id: String,
    val title: String,
    val summary: String,
    val sourceName: String,
    val sourceUrl: String,
    val publishedAtUtc: Long,
    val isVerifiedSource: Boolean,
    val category: String
)

data class ProviderHealth(
    val id: String,
    val displayName: String,
    val isConfigured: Boolean,
    val isPublicFree: Boolean,
    val isHealthy: Boolean,
    val requestsToday: Int,
    val dailyLimit: Int?,
    val lastSuccessUtc: Long?,
    val lastError: String?,
    val capabilities: List<String>
)

data class PredictionRecord(
    val id: String,
    val fixtureId: String,
    val homeTeam: String,
    val awayTeam: String,
    val leagueName: String,
    val marketKey: String = "",
    val marketName: String,
    val selectionKey: String = "",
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
    val settlement: SelectionSettlement,
    val createdAtUtc: Long,
    val kickoffUtc: Long
)

data class PerformanceStats(
    val totalPredictions: Int,
    val settledPredictions: Int,
    val wonCount: Int,
    val lostCount: Int,
    val voidCount: Int,
    val accuracyPercent: Double,
    val simulatedRoiPercent: Double,
    val simulatedProfitLoss: Double,
    val averageOdds: Double,
    val brierScore: Double?,
    val logLoss: Double?,
    val calibrationBuckets: List<CalibrationBucket>,
    val marketAccuracy: List<Pair<String, Double>>,
    val leagueAccuracy: List<Pair<String, Double>>,
    val slipTierAccuracy: Map<SlipTier, Pair<Int, Int>> // won to total
)

data class CalibrationBucket(
    val predictedMid: Double,
    val actualRate: Double,
    val count: Int
)

data class AiReportOutput(
    val recommendation: String,
    val summary: String,
    val tacticalAnalysis: String,
    val supportingArguments: List<String>,
    val counterArguments: List<String>,
    val missingInformation: List<String>,
    val confidenceExplanation: String,
    val riskClassification: String,
    val marketsToAvoid: List<String>,
    val conclusion: String,
    val languageCode: String,
    val generatedAtUtc: Long,
    val modelUsed: String
)

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestampUtc: Long,
    val isError: Boolean = false
)

data class AiMarketPrediction(
    val marketName: String,
    val selection: String,
    val modelProbPercent: Double,
    val fairOdds: Double,
    val confidence: Int,
    val riskLevel: String,
    val reasoning: String
)

data class AiFifteenMarketOutput(
    val fixtureId: String,
    val overview: String,
    val markets: List<AiMarketPrediction>,
    val languageCode: String,
    val generatedAtUtc: Long,
    val modelUsed: String
)
