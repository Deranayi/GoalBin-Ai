package com.example

import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalizedFormatter
import com.example.core.i18n.OddsFormat
import com.example.domain.analytics.MarketScanner
import com.example.domain.analytics.StatisticalEngine
import com.example.domain.model.FixtureSummary
import com.example.domain.model.MatchStatus
import com.example.domain.model.PredictionRecord
import com.example.domain.model.SelectionSettlement
import com.example.domain.model.TeamInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalBinAnalyticsTest {

    private fun fixture(
        id: String,
        hForm: String = "WWWDW",
        aForm: String = "LLDWL",
        homeOdds: Double? = 1.65,
        drawOdds: Double? = 3.80,
        awayOdds: Double? = 5.20
    ) = FixtureSummary(
        id = id,
        leagueId = "eng.1",
        leagueSlug = "eng.1",
        leagueName = "Premier League",
        country = "England",
        homeTeam = TeamInfo("h_$id", "Home $id", "H$id", form = hForm, played = 20, wins = 14, draws = 3, losses = 3, points = 45, goalsFor = 40, goalsAgainst = 16),
        awayTeam = TeamInfo("a_$id", "Away $id", "A$id", form = aForm, played = 20, wins = 6, draws = 4, losses = 10, points = 22, goalsFor = 21, goalsAgainst = 32),
        kickoffUtc = System.currentTimeMillis() + 86_400_000L,
        status = MatchStatus.SCHEDULED,
        homeBookOdds = homeOdds,
        drawBookOdds = drawOdds,
        awayBookOdds = awayOdds,
        sourceProvider = "TestUnit",
        lastUpdatedUtc = System.currentTimeMillis()
    )

    @Test
    fun dixonColesMatrix_normalizesToOne() {
        val matrix = StatisticalEngine.buildScoreMatrix(1.8, 1.1)
        var sum = 0.0
        for (row in matrix) for (p in row) sum += p
        assertEquals(1.0, sum, 0.0001)
    }

    @Test
    fun overroundRemoval_normalizesBookmakerMarket() {
        val fair = StatisticalEngine.removeOverround(listOf(1.90, 3.50, 4.20))
        assertEquals(1.0, fair.sum(), 0.0001)
        assertTrue(fair[0] > fair[1] && fair[1] > fair[2])
    }

    @Test
    fun expectedValue_calculatedCorrectly() {
        val ev = StatisticalEngine.expectedValue(estimatedProbability = 0.55, decimalOdds = 2.00)
        assertEquals(0.10, ev, 0.0001)
    }

    @Test
    fun negBinCorners_boundsValid() {
        val over = StatisticalEngine.negBinOverProb(9.5, mean = 10.4, dispersion = 12.0)
        assertTrue(over in 0.01..0.99)
    }

    @Test
    fun noBetEnforced_whenFewerThanThreeMatches() {
        val analyses = listOf(fixture("1"), fixture("2")).map { MarketScanner.analyzeFixture(it) }
        val slips = MarketScanner.generateDailySlips(analyses)
        assertEquals(3, slips.size)
        assertTrue(slips.all { it.isNoBet && it.selections.isEmpty() })
    }

    @Test
    fun dailySlips_useThreeDistinctFixtures() {
        val analyses = (1..5).map { MarketScanner.analyzeFixture(fixture("$it")) }
        val slips = MarketScanner.generateDailySlips(analyses)
        val safe = slips.first()
        assertFalse(safe.isNoBet)
        assertEquals(3, safe.selections.size)
        assertEquals(3, safe.selections.map { it.fixtureId }.distinct().size)
        assertNotNull(safe.combinedOdds)
    }

    @Test
    fun performanceStats_computesBrierAndLogLoss() {
        val records = listOf(
            PredictionRecord(
                id = "1", fixtureId = "f1", homeTeam = "A", awayTeam = "B", leagueName = "L",
                marketKey = "1X2", marketName = "1X2", selectionKey = "1", selectionLabel = "A",
                originalProbability = 0.70, originalOdds = 1.60, fairOdds = 1.43, originalEv = 0.12,
                predictionConfidence = 72, dataConfidence = 70, dataSources = "ESPN", modelVersion = "v1",
                aiExplanation = null, settlement = SelectionSettlement.WON, createdAtUtc = 0L, kickoffUtc = 1L
            ),
            PredictionRecord(
                id = "2", fixtureId = "f2", homeTeam = "C", awayTeam = "D", leagueName = "L",
                marketKey = "1X2", marketName = "1X2", selectionKey = "1", selectionLabel = "C",
                originalProbability = 0.60, originalOdds = 1.90, fairOdds = 1.67, originalEv = 0.14,
                predictionConfidence = 65, dataConfidence = 68, dataSources = "ESPN", modelVersion = "v1",
                aiExplanation = null, settlement = SelectionSettlement.LOST, createdAtUtc = 0L, kickoffUtc = 1L
            )
        )
        val stats = StatisticalEngine.computePerformanceStats(records)
        assertEquals(50.0, stats.accuracyPercent, 0.01)
        assertNotNull(stats.brierScore)
        assertNotNull(stats.logLoss)
        assertEquals(0.225, stats.brierScore!!, 0.001)
    }

    @Test
    fun localization_digitsAndOddsFormatting() {
        assertEquals("۲.۰۰", LocalizedFormatter.formatOdds(2.0, OddsFormat.DECIMAL, AppLanguage.PERSIAN))
        assertEquals("+100", LocalizedFormatter.formatOdds(2.0, OddsFormat.AMERICAN, AppLanguage.ENGLISH))
        assertEquals("١/١", LocalizedFormatter.formatOdds(2.0, OddsFormat.FRACTIONAL, AppLanguage.SORANI))
    }
}
