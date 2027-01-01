package com.example.domain.analytics

import com.example.domain.model.BettingSlip
import com.example.domain.model.EvaluatedMarket
import com.example.domain.model.FixtureSummary
import com.example.domain.model.MarketCategory
import com.example.domain.model.MatchAnalysis
import com.example.domain.model.MatchEventItem
import com.example.domain.model.MatchLineup
import com.example.domain.model.MatchStatus
import com.example.domain.model.OddsMovementSummary
import com.example.domain.model.PlayerAbsence
import com.example.domain.model.RiskLevel
import com.example.domain.model.SlipSelection
import com.example.domain.model.SlipTier
import com.example.domain.model.TeamMatchStats
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

object MarketScanner {

    fun analyzeFixture(
        fixture: FixtureSummary,
        homeStats: TeamMatchStats? = null,
        awayStats: TeamMatchStats? = null,
        events: List<MatchEventItem> = emptyList(),
        absences: List<PlayerAbsence> = emptyList(),
        lineup: MatchLineup? = null,
        oddsMovement: List<OddsMovementSummary> = emptyList(),
        h2hSummary: String? = null
    ): MatchAnalysis {
        val (lh, la) = StatisticalEngine.estimateExpectedGoals(fixture)
        val matrix = StatisticalEngine.buildScoreMatrix(lh, la)
        val uncertainty = StatisticalEngine.monteCarloUncertainty(lh, la, fixture.id)

        val homeElo = StatisticalEngine.estimateElo(fixture.homeTeam)
        val awayElo = StatisticalEngine.estimateElo(fixture.awayTeam)
        val sampleMatches = (fixture.homeTeam.played ?: 0) + (fixture.awayTeam.played ?: 0)
        val ageMinutes = ((System.currentTimeMillis() - fixture.lastUpdatedUtc) / 60_000L).coerceAtLeast(0L)
        val hasRealOdds = fixture.homeBookOdds != null && fixture.awayBookOdds != null

        val dataConfidence = StatisticalEngine.computeDataConfidence(
            fixture = fixture,
            hasDetailedStats = homeStats != null && awayStats != null,
            hasLineups = lineup != null,
            hasInjuries = absences.isNotEmpty(),
            hasRealOdds = hasRealOdds,
            ageMinutes = ageMinutes
        )

        val coverageNotes = mutableListOf<String>()
        if (!hasRealOdds) coverageNotes.add("Bookmaker odds unavailable from free feed — showing fair modeled odds only.")
        if (homeStats == null || awayStats == null) coverageNotes.add("Pre-match detailed xG/shots unavailable — using Dixon-Coles goal baseline.")
        if (lineup == null) coverageNotes.add("Official starting lineups not yet published.")
        if (absences.isEmpty()) coverageNotes.add("No confirmed injury/suspension report returned by provider.")

        // Matrix aggregations
        var pHome = 0.0; var pDraw = 0.0; var pAway = 0.0
        var pBtts = 0.0; var pNoGoal = 0.0
        var pOver05 = 0.0; var pOver15 = 0.0; var pOver25 = 0.0; var pOver35 = 0.0; var pOver45 = 0.0
        var pHomeOver05 = 0.0; var pHomeOver15 = 0.0; var pHomeOver25 = 0.0
        var pAwayOver05 = 0.0; var pAwayOver15 = 0.0; var pAwayOver25 = 0.0
        var pBand01 = 0.0; var pBand23 = 0.0; var pBand4Plus = 0.0
        var pWinBy1 = 0.0; var pWinBy2Plus = 0.0
        var pHomeMinus15 = 0.0; var pAwayMinus15 = 0.0

        for (h in matrix.indices) {
            for (a in matrix[h].indices) {
                val p = matrix[h][a]
                val total = h + a
                when {
                    h > a -> pHome += p
                    h == a -> pDraw += p
                    else -> pAway += p
                }
                if (h > 0 && a > 0) pBtts += p
                if (h == 0 && a == 0) pNoGoal += p
                if (total >= 1) pOver05 += p
                if (total >= 2) pOver15 += p
                if (total >= 3) pOver25 += p
                if (total >= 4) pOver35 += p
                if (total >= 5) pOver45 += p
                if (h >= 1) pHomeOver05 += p
                if (h >= 2) pHomeOver15 += p
                if (h >= 3) pHomeOver25 += p
                if (a >= 1) pAwayOver05 += p
                if (a >= 2) pAwayOver15 += p
                if (a >= 3) pAwayOver25 += p
                when {
                    total <= 1 -> pBand01 += p
                    total <= 3 -> pBand23 += p
                    else -> pBand4Plus += p
                }
                if (abs(h - a) == 1) pWinBy1 += p
                if (abs(h - a) >= 2) pWinBy2Plus += p
                if (h - a >= 2) pHomeMinus15 += p
                if (a - h >= 2) pAwayMinus15 += p
            }
        }

        // First-half / Second-half Poisson approximation (44% / 56% historical goal split)
        val lh1 = lh * 0.44; val la1 = la * 0.44
        val lh2 = lh * 0.56; val la2 = la * 0.56
        val p1hOver05 = 1.0 - StatisticalEngine.poissonPmf(0, lh1 + la1)
        val p1hOver15 = (1.0 - StatisticalEngine.poissonPmf(0, lh1 + la1) - StatisticalEngine.poissonPmf(1, lh1 + la1)).coerceIn(0.01, 0.99)
        val p2hOver05 = 1.0 - StatisticalEngine.poissonPmf(0, lh2 + la2)
        val p2hOver15 = (1.0 - StatisticalEngine.poissonPmf(0, lh2 + la2) - StatisticalEngine.poissonPmf(1, lh2 + la2)).coerceIn(0.01, 0.99)
        val p1hBtts = (1.0 - StatisticalEngine.poissonPmf(0, lh1)) * (1.0 - StatisticalEngine.poissonPmf(0, la1))
        val p2hBtts = (1.0 - StatisticalEngine.poissonPmf(0, lh2)) * (1.0 - StatisticalEngine.poissonPmf(0, la2))

        val matrix1H = StatisticalEngine.buildScoreMatrix(lh1, la1, maxGoals = 4)
        val matrix2H = StatisticalEngine.buildScoreMatrix(lh2, la2, maxGoals = 4)
        var p1hHome = 0.0; var p1hDraw = 0.0; var p1hAway = 0.0
        for (h in matrix1H.indices) for (a in matrix1H[h].indices) {
            when {
                h > a -> p1hHome += matrix1H[h][a]
                h == a -> p1hDraw += matrix1H[h][a]
                else -> p1hAway += matrix1H[h][a]
            }
        }

        // Overround-adjusted bookmaker implied probs for 1X2 when available
        val fair1x2 = if (fixture.homeBookOdds != null && fixture.drawBookOdds != null && fixture.awayBookOdds != null) {
            StatisticalEngine.removeOverround(listOf(fixture.homeBookOdds, fixture.drawBookOdds, fixture.awayBookOdds))
        } else null

        val fairOU25 = if (fixture.over25BookOdds != null && fixture.under25BookOdds != null) {
            StatisticalEngine.removeOverround(listOf(fixture.over25BookOdds, fixture.under25BookOdds))
        } else null

        val markets = mutableListOf<EvaluatedMarket>()
        val eloGap = homeElo - awayElo

        fun addMarket(
            category: MarketCategory,
            marketKey: String,
            marketName: String,
            selectionKey: String,
            selectionLabel: String,
            prob: Double,
            bookOdds: Double? = null,
            impliedProbOverride: Double? = null,
            isModeledOnly: Boolean = bookOdds == null,
            correlationTag: String,
            extraSupport: String? = null
        ) {
            val p = prob.coerceIn(0.01, 0.99)
            val fair = StatisticalEngine.fairOdds(p)
            val implied = impliedProbOverride ?: bookOdds?.let { StatisticalEngine.impliedProbability(it) }
            val ev = bookOdds?.let { StatisticalEngine.expectedValue(p, it) }
            val predConf = StatisticalEngine.computePredictionConfidence(p, uncertainty, sampleMatches, eloGap)
            val valScore = StatisticalEngine.computeValueScore(p, ev, dataConfidence, uncertainty)
            val risk = when {
                p >= 0.72 -> RiskLevel.LOW
                p >= 0.52 -> RiskLevel.MEDIUM
                p >= 0.34 -> RiskLevel.HIGH
                else -> RiskLevel.VERY_HIGH
            }
            val support = buildList {
                add("Dixon-Coles xG baseline: ${format2(lh)} - ${format2(la)}")
                add("Elo rating differential: ${if (eloGap >= 0) "+" else ""}${eloGap.toInt()} (home adjusted)")
                if (extraSupport != null) add(extraSupport)
                if (ev != null && ev > 0.0) add("Positive expected value edge: +${format1(ev * 100)}%")
            }
            val against = buildList {
                if (dataConfidence < 58) add("Incomplete input data (${dataConfidence}/100 Data Confidence)")
                if (uncertainty > 1.75) add("Elevated Monte Carlo goal variance (σ=${format2(uncertainty)})")
                if (ev != null && ev <= 0.0) add("Negative expected value vs bookmaker price (${format1(ev * 100)}%)")
                if (lineup == null) add("Official starting lineups not yet confirmed")
            }
            val recommended = dataConfidence >= 48 && when {
                ev != null -> ev >= 0.025 && p >= 0.42
                else -> p >= 0.62 && predConf >= 58
            }
            val provenance = when {
                bookOdds != null -> com.example.domain.model.DataProvenance.VERIFIED
                else -> com.example.domain.model.DataProvenance.STATISTICAL_ESTIMATE
            }
            val conf10 = ((predConf * 0.65 + dataConfidence * 0.35) / 10.0).toInt().coerceIn(1, 10)
            markets.add(
                EvaluatedMarket(
                    fixtureId = fixture.id,
                    homeTeam = fixture.homeTeam.name,
                    awayTeam = fixture.awayTeam.name,
                    leagueName = fixture.leagueName,
                    category = category,
                    marketKey = marketKey,
                    marketName = marketName,
                    selectionKey = selectionKey,
                    selectionLabel = selectionLabel,
                    estimatedProbability = p,
                    marketImpliedProbability = implied,
                    fairOdds = fair,
                    bookmakerOdds = bookOdds,
                    expectedValue = ev,
                    valueScore = valScore,
                    predictionConfidence = predConf,
                    dataConfidence = dataConfidence,
                    riskLevel = risk,
                    isRecommended = recommended,
                    isModeledOnly = isModeledOnly,
                    supportingReasons = support,
                    againstReasons = against,
                    correlationTag = correlationTag,
                    provenance = provenance,
                    confidenceOutOf10 = conf10
                )
            )
        }

        // 1. Match Result Markets
        addMarket(MarketCategory.RESULT, "1X2", "Match Result (1X2)", "1", "${fixture.homeTeam.shortName} Win", pHome, fixture.homeBookOdds, fair1x2?.get(0), correlationTag = "RESULT_HOME")
        addMarket(MarketCategory.RESULT, "1X2", "Match Result (1X2)", "X", "Draw", pDraw, fixture.drawBookOdds, fair1x2?.get(1), correlationTag = "RESULT_DRAW")
        addMarket(MarketCategory.RESULT, "1X2", "Match Result (1X2)", "2", "${fixture.awayTeam.shortName} Win", pAway, fixture.awayBookOdds, fair1x2?.get(2), correlationTag = "RESULT_AWAY")
        addMarket(MarketCategory.RESULT, "DC", "Double Chance", "1X", "1X (Home or Draw)", pHome + pDraw, correlationTag = "RESULT_HOME")
        addMarket(MarketCategory.RESULT, "DC", "Double Chance", "X2", "X2 (Draw or Away)", pDraw + pAway, correlationTag = "RESULT_AWAY")
        addMarket(MarketCategory.RESULT, "DC", "Double Chance", "12", "12 (No Draw)", pHome + pAway, correlationTag = "RESULT_DECISIVE")
        val dnbDenom = (pHome + pAway).coerceAtLeast(0.01)
        addMarket(MarketCategory.RESULT, "DNB", "Draw No Bet", "DNB_1", "${fixture.homeTeam.shortName} DNB", pHome / dnbDenom, correlationTag = "RESULT_HOME")
        addMarket(MarketCategory.RESULT, "DNB", "Draw No Bet", "DNB_2", "${fixture.awayTeam.shortName} DNB", pAway / dnbDenom, correlationTag = "RESULT_AWAY")
        addMarket(MarketCategory.RESULT, "AH", "Asian Handicap", "AH_H_-1.5", "${fixture.homeTeam.shortName} -1.5", pHomeMinus15, correlationTag = "RESULT_HOME")
        addMarket(MarketCategory.RESULT, "AH", "Asian Handicap", "AH_A_-1.5", "${fixture.awayTeam.shortName} -1.5", pAwayMinus15, correlationTag = "RESULT_AWAY")
        addMarket(MarketCategory.RESULT, "EH", "European Handicap", "EH_H_+1", "${fixture.homeTeam.shortName} +1", pHome + pDraw, correlationTag = "RESULT_HOME")

        // 2. Goals Markets
        addMarket(MarketCategory.GOALS, "OU", "Total Goals", "O0.5", "Over 0.5", pOver05, correlationTag = "GOALS_HIGH")
        addMarket(MarketCategory.GOALS, "OU", "Total Goals", "U0.5", "Under 0.5", 1.0 - pOver05, correlationTag = "GOALS_LOW")
        addMarket(MarketCategory.GOALS, "OU", "Total Goals", "O1.5", "Over 1.5", pOver15, correlationTag = "GOALS_HIGH")
        addMarket(MarketCategory.GOALS, "OU", "Total Goals", "U1.5", "Under 1.5", 1.0 - pOver15, correlationTag = "GOALS_LOW")
        addMarket(MarketCategory.GOALS, "OU", "Total Goals", "O2.5", "Over 2.5", pOver25, fixture.over25BookOdds, fairOU25?.get(0), correlationTag = "GOALS_HIGH")
        addMarket(MarketCategory.GOALS, "OU", "Total Goals", "U2.5", "Under 2.5", 1.0 - pOver25, fixture.under25BookOdds, fairOU25?.get(1), correlationTag = "GOALS_LOW")
        addMarket(MarketCategory.GOALS, "OU", "Total Goals", "O3.5", "Over 3.5", pOver35, correlationTag = "GOALS_HIGH")
        addMarket(MarketCategory.GOALS, "OU", "Total Goals", "U3.5", "Under 3.5", 1.0 - pOver35, correlationTag = "GOALS_LOW")
        addMarket(MarketCategory.GOALS, "OU", "Total Goals", "O4.5", "Over 4.5", pOver45, correlationTag = "GOALS_HIGH")
        addMarket(MarketCategory.GOALS, "OU", "Total Goals", "U4.5", "Under 4.5", 1.0 - pOver45, correlationTag = "GOALS_LOW")
        addMarket(MarketCategory.GOALS, "TGH", "Home Team Goals", "H_O0.5", "${fixture.homeTeam.shortName} Over 0.5", pHomeOver05, correlationTag = "GOALS_HOME")
        addMarket(MarketCategory.GOALS, "TGH", "Home Team Goals", "H_O1.5", "${fixture.homeTeam.shortName} Over 1.5", pHomeOver15, correlationTag = "GOALS_HOME")
        addMarket(MarketCategory.GOALS, "TGH", "Home Team Goals", "H_O2.5", "${fixture.homeTeam.shortName} Over 2.5", pHomeOver25, correlationTag = "GOALS_HOME")
        addMarket(MarketCategory.GOALS, "TGA", "Away Team Goals", "A_O0.5", "${fixture.awayTeam.shortName} Over 0.5", pAwayOver05, correlationTag = "GOALS_AWAY")
        addMarket(MarketCategory.GOALS, "TGA", "Away Team Goals", "A_O1.5", "${fixture.awayTeam.shortName} Over 1.5", pAwayOver15, correlationTag = "GOALS_AWAY")
        addMarket(MarketCategory.GOALS, "TGA", "Away Team Goals", "A_O2.5", "${fixture.awayTeam.shortName} Over 2.5", pAwayOver25, correlationTag = "GOALS_AWAY")
        addMarket(MarketCategory.GOALS, "1HG", "1st Half Goals", "1H_O0.5", "1H Over 0.5", p1hOver05, correlationTag = "GOALS_1H")
        addMarket(MarketCategory.GOALS, "1HG", "1st Half Goals", "1H_O1.5", "1H Over 1.5", p1hOver15, correlationTag = "GOALS_1H")
        addMarket(MarketCategory.GOALS, "2HG", "2nd Half Goals", "2H_O0.5", "2H Over 0.5", p2hOver05, correlationTag = "GOALS_2H")
        addMarket(MarketCategory.GOALS, "2HG", "2nd Half Goals", "2H_O1.5", "2H Over 1.5", p2hOver15, correlationTag = "GOALS_2H")
        addMarket(MarketCategory.GOALS, "BAND", "Goal Bands", "0-1", "0–1 Goals", pBand01, correlationTag = "GOALS_LOW")
        addMarket(MarketCategory.GOALS, "BAND", "Goal Bands", "2-3", "2–3 Goals", pBand23, correlationTag = "GOALS_MID")
        addMarket(MarketCategory.GOALS, "BAND", "Goal Bands", "4+", "4+ Goals", pBand4Plus, correlationTag = "GOALS_HIGH")

        // 3. BTTS Markets
        addMarket(MarketCategory.BTTS, "BTTS", "Both Teams To Score", "YES", "BTTS Yes", pBtts, correlationTag = "BTTS_YES")
        addMarket(MarketCategory.BTTS, "BTTS", "Both Teams To Score", "NO", "BTTS No", 1.0 - pBtts, correlationTag = "BTTS_NO")
        addMarket(MarketCategory.BTTS, "BTTS1H", "BTTS 1st Half", "1H_YES", "1H BTTS Yes", p1hBtts, correlationTag = "BTTS_YES")
        addMarket(MarketCategory.BTTS, "BTTS2H", "BTTS 2nd Half", "2H_YES", "2H BTTS Yes", p2hBtts, correlationTag = "BTTS_YES")

        // 4. Corners Model (Negative Binomial — derived only from real corners stat or league baseline labeled modeled)
        val expectedCorners = if (homeStats?.corners != null && awayStats?.corners != null) {
            (homeStats.corners + awayStats.corners).toDouble().coerceIn(5.0, 17.0)
        } else {
            // Transparently modeled count baseline tied to expected attacking intensity
            (7.4 + (lh + la) * 0.92).coerceIn(7.8, 12.6)
        }
        val cornersNote = if (homeStats?.corners != null) "Derived from match corner stats" else "Modeled from team attacking xG pace"
        addMarket(MarketCategory.CORNERS, "CRN", "Total Corners", "C_O8.5", "Over 8.5 Corners", StatisticalEngine.negBinOverProb(8.5, expectedCorners, 12.0), correlationTag = "CORNERS", extraSupport = cornersNote)
        addMarket(MarketCategory.CORNERS, "CRN", "Total Corners", "C_O9.5", "Over 9.5 Corners", StatisticalEngine.negBinOverProb(9.5, expectedCorners, 12.0), correlationTag = "CORNERS", extraSupport = cornersNote)
        addMarket(MarketCategory.CORNERS, "CRN", "Total Corners", "C_O10.5", "Over 10.5 Corners", StatisticalEngine.negBinOverProb(10.5, expectedCorners, 12.0), correlationTag = "CORNERS", extraSupport = cornersNote)
        addMarket(MarketCategory.CORNERS, "CRN", "Total Corners", "C_U10.5", "Under 10.5 Corners", 1.0 - StatisticalEngine.negBinOverProb(10.5, expectedCorners, 12.0), correlationTag = "CORNERS", extraSupport = cornersNote)

        // 5. Cards Model (Negative Binomial count baseline)
        val expectedCards = if (homeStats?.yellowCards != null && awayStats?.yellowCards != null) {
            (homeStats.yellowCards + awayStats.yellowCards).toDouble().coerceIn(1.5, 9.0)
        } else {
            (3.6 + (1.0 - abs(pHome - pAway)) * 1.1).coerceIn(3.2, 5.4)
        }
        val cardsNote = if (homeStats?.yellowCards != null) "Derived from match card stats" else "Modeled from match competitiveness index"
        addMarket(MarketCategory.CARDS, "CRD", "Total Yellow Cards", "YC_O2.5", "Over 2.5 Cards", StatisticalEngine.negBinOverProb(2.5, expectedCards, 8.0), correlationTag = "CARDS", extraSupport = cardsNote)
        addMarket(MarketCategory.CARDS, "CRD", "Total Yellow Cards", "YC_O3.5", "Over 3.5 Cards", StatisticalEngine.negBinOverProb(3.5, expectedCards, 8.0), correlationTag = "CARDS", extraSupport = cardsNote)
        addMarket(MarketCategory.CARDS, "CRD", "Total Yellow Cards", "YC_O4.5", "Over 4.5 Cards", StatisticalEngine.negBinOverProb(4.5, expectedCards, 8.0), correlationTag = "CARDS", extraSupport = cardsNote)

        // 6. Other Markets
        val scorelines = StatisticalEngine.topScorelines(matrix, limit = 6)
        addMarket(MarketCategory.OTHER, "1HR", "1st Half Result", "1H_1", "${fixture.homeTeam.shortName} 1H", p1hHome, correlationTag = "RESULT_1H")
        addMarket(MarketCategory.OTHER, "1HR", "1st Half Result", "1H_X", "Draw 1H", p1hDraw, correlationTag = "RESULT_1H")
        addMarket(MarketCategory.OTHER, "1HR", "1st Half Result", "1H_2", "${fixture.awayTeam.shortName} 1H", p1hAway, correlationTag = "RESULT_1H")
        addMarket(MarketCategory.OTHER, "WM", "Winning Margin", "WM_1", "Win by 1 Goal", pWinBy1, correlationTag = "MARGIN")
        addMarket(MarketCategory.OTHER, "WM", "Winning Margin", "WM_2+", "Win by 2+ Goals", pWinBy2Plus, correlationTag = "MARGIN")
        addMarket(MarketCategory.OTHER, "NG", "No Goal (0-0)", "NG_YES", "No Goal", pNoGoal, correlationTag = "GOALS_LOW")
        val ftsHome = (lh / (lh + la)) * (1.0 - pNoGoal)
        val ftsAway = (la / (lh + la)) * (1.0 - pNoGoal)
        addMarket(MarketCategory.OTHER, "FTS", "First Team to Score", "FTS_H", "${fixture.homeTeam.shortName} First", ftsHome, correlationTag = "RESULT_HOME")
        addMarket(MarketCategory.OTHER, "FTS", "First Team to Score", "FTS_A", "${fixture.awayTeam.shortName} First", ftsAway, correlationTag = "RESULT_AWAY")
        scorelines.firstOrNull()?.let { top ->
            addMarket(
                MarketCategory.OTHER,
                "CS",
                "Exact Score",
                "CS_${top.homeGoals}_${top.awayGoals}",
                "${top.homeGoals}-${top.awayGoals} (Top Modeled)",
                top.probability,
                correlationTag = "EXACT_SCORE"
            )
        }

        // 7. Comprehensive global market suite (extended goals, halves, handicaps, combos, corners, cards, shots, fouls, offsides)
        ComprehensiveMarketBuilder.emitExtendedMarkets(
            fixture = fixture,
            lh = lh,
            la = la,
            lh1 = lh1,
            la1 = la1,
            lh2 = lh2,
            la2 = la2,
            pHome = pHome,
            pDraw = pDraw,
            pAway = pAway,
            pNoGoal = pNoGoal,
            matrix = matrix,
            matrix1H = matrix1H,
            matrix2H = matrix2H,
            expectedCorners = expectedCorners,
            expectedCards = expectedCards,
            homeStats = homeStats,
            awayStats = awayStats,
            addMarket = ::addMarket
        )

        val sortedByValue = markets.sortedByDescending(::opportunityScore)
        val (lowestRec, balancedRec, riskyRec) = ComprehensiveMarketBuilder.buildThreeTierRecommendations(
            markets = sortedByValue,
            dataConfidence = dataConfidence
        )
        val unavailableMarkets = ComprehensiveMarketBuilder.buildUnavailableMarkets(
            lineup = lineup,
            absences = absences,
            homeStats = homeStats,
            awayStats = awayStats
        )
        val checklist = ComprehensiveMarketBuilder.buildAnalysisChecklist(
            fixture = fixture,
            hasRealOdds = hasRealOdds,
            homeStats = homeStats,
            awayStats = awayStats,
            absences = absences,
            lineup = lineup,
            h2hSummary = h2hSummary
        )
        val bestStat = lowestRec.market ?: markets.filter { it.category in listOf(MarketCategory.RESULT, MarketCategory.GOALS, MarketCategory.BTTS) }
            .maxByOrNull(::opportunityScore)
        val bestValue = markets.firstOrNull { it.expectedValue != null && it.expectedValue > 0.02 }
            ?: balancedRec.market
            ?: sortedByValue.firstOrNull { it.isRecommended }

        val rejected = markets.filter { !it.isRecommended }.take(6).map { m ->
            val reason = when {
                m.dataConfidence < 48 -> "Insufficient data confidence (${m.dataConfidence}/100)"
                m.expectedValue != null && m.expectedValue <= 0.0 -> "Negative EV (${format1(m.expectedValue * 100)}%)"
                m.estimatedProbability < 0.35 -> "High variance / low probability (${format1(m.estimatedProbability * 100)}%)"
                else -> "Edge below minimum reliability threshold"
            }
            m to reason
        }

        return MatchAnalysis(
            fixture = fixture,
            expectedHomeGoals = lh,
            expectedAwayGoals = la,
            expectedTotalCorners = expectedCorners,
            expectedTotalCards = expectedCards,
            homeElo = homeElo,
            awayElo = awayElo,
            homeWinProb = pHome,
            drawProb = pDraw,
            awayWinProb = pAway,
            bttsYesProb = pBtts,
            over25Prob = pOver25,
            predictionConfidence = StatisticalEngine.computePredictionConfidence(maxOf(pHome, pDraw, pAway), uncertainty, sampleMatches, eloGap),
            dataConfidence = dataConfidence,
            modelUncertainty = uncertainty,
            sampleSizeMatches = sampleMatches,
            homeStats = homeStats,
            awayStats = awayStats,
            events = events,
            absences = absences,
            lineup = lineup,
            likelyScorelines = scorelines,
            markets = sortedByValue,
            bestStatisticalPick = bestStat,
            bestValuePick = bestValue,
            rejectedMarkets = rejected,
            oddsMovement = oddsMovement,
            h2hSummary = h2hSummary,
            dataCoverageNotes = coverageNotes,
            sourceProvider = fixture.sourceProvider,
            generatedAtUtc = System.currentTimeMillis(),
            lowestRiskRec = lowestRec,
            balancedRiskRec = balancedRec,
            slightlyRiskyRec = riskyRec,
            unavailableMarkets = unavailableMarkets,
            analysisChecklist = checklist
        )
    }

    val LOW_RISK_PROB_RANGE: ClosedFloatingPointRange<Double> = 0.72..0.92
    val MEDIUM_RISK_PROB_RANGE: ClosedFloatingPointRange<Double> = 0.52..0.7199
    val HIGH_RISK_PROB_RANGE: ClosedFloatingPointRange<Double> = 0.34..0.5199

    /**
     * Unified opportunity scoring formula used on the Home screen and across all match sections.
     */
    fun opportunityScore(m: EvaluatedMarket): Double {
        val evBonus = if (m.expectedValue != null && m.expectedValue > 0.0) {
            (m.expectedValue * 100.0).coerceAtMost(20.0)
        } else 0.0
        return m.valueScore * 0.60 + m.dataConfidence * 0.25 + m.predictionConfidence * 0.15 + evBonus
    }

    /**
     * Selects the single highest-scoring opportunity for a match using the exact same
     * ranking formula, data threshold, and probability bounds as the Home screen scanner.
     */
    fun selectTopOpportunityForAnalysis(analysis: MatchAnalysis): EvaluatedMarket? {
        val eligible = analysis.markets.filter { m ->
            m.dataConfidence >= 40 && m.estimatedProbability in 0.34..0.92 && m.riskLevel != RiskLevel.VERY_HIGH
        }
        return eligible.maxByOrNull(::opportunityScore)
            ?: analysis.markets.maxByOrNull(::opportunityScore)
    }

    /**
     * Selects top non-overlapping markets in a specific risk tier for a single match analysis
     * using the exact same scoring formula and probability ranges as the Home screen scanner.
     */
    fun selectTierMarketsForAnalysis(
        analysis: MatchAnalysis,
        riskLevel: RiskLevel,
        probRange: ClosedFloatingPointRange<Double>,
        limit: Int = 4
    ): List<EvaluatedMarket> {
        return analysis.markets
            .filter { m ->
                m.riskLevel == riskLevel && m.estimatedProbability in probRange
            }
            .distinctBy { it.correlationTag }
            .sortedByDescending(::opportunityScore)
            .take(limit)
    }

    /**
     * Scans all eligible upcoming fixtures and returns up to [limit] daily opportunities
     * split evenly across 3 risk tiers: Low Risk (LOW), Balanced (MEDIUM), and Slightly Risky (HIGH).
     * Maximizes fixture diversity first, then non-overlapping correlation tags within each tier.
     */
    fun scanTopOpportunities(analyses: List<MatchAnalysis>, limit: Int = 30): List<EvaluatedMarket> {
        val perTier = (limit / 3).coerceAtLeast(1)
        val scheduled = analyses.filter { it.fixture.status == MatchStatus.SCHEDULED }

        fun pickTier(riskLevel: RiskLevel, probRange: ClosedFloatingPointRange<Double>): List<EvaluatedMarket> {
            val pool = scheduled
                .flatMap { analysis ->
                    analysis.markets
                        .filter { m ->
                            m.riskLevel == riskLevel &&
                                m.dataConfidence >= 40 &&
                                m.estimatedProbability in probRange
                        }
                        .distinctBy { it.correlationTag }
                }
                .sortedByDescending(::opportunityScore)

            val selected = mutableListOf<EvaluatedMarket>()
            val usedKeys = mutableSetOf<String>()
            val usedFixtures = mutableSetOf<String>()

            // Pass 1: maximum fixture diversity (1 top pick per match)
            for (m in pool) {
                if (selected.size >= perTier) break
                val key = "${m.fixtureId}_${m.marketKey}_${m.selectionKey}"
                if (m.fixtureId !in usedFixtures && usedKeys.add(key)) {
                    usedFixtures.add(m.fixtureId)
                    selected.add(m)
                }
            }

            // Pass 2: fill remaining slots with non-overlapping correlation tags from distinct markets
            if (selected.size < perTier) {
                val usedFixtureTag = selected.map { "${it.fixtureId}_${it.correlationTag}" }.toMutableSet()
                for (m in pool) {
                    if (selected.size >= perTier) break
                    val key = "${m.fixtureId}_${m.marketKey}_${m.selectionKey}"
                    val ftKey = "${m.fixtureId}_${m.correlationTag}"
                    if (key !in usedKeys && ftKey !in usedFixtureTag) {
                        usedKeys.add(key)
                        usedFixtureTag.add(ftKey)
                        selected.add(m)
                    }
                }
            }

            return selected
        }

        val lowRisk = pickTier(RiskLevel.LOW, LOW_RISK_PROB_RANGE)
        val balanced = pickTier(RiskLevel.MEDIUM, MEDIUM_RISK_PROB_RANGE)
        val slightlyRisky = pickTier(RiskLevel.HIGH, HIGH_RISK_PROB_RANGE)

        return (lowRisk + balanced + slightlyRisky).take(limit)
    }

    /**
     * Generates strictly 3 daily slips (Safe, Normal, Risky) with 3 DISTINCT upcoming fixtures each.
     * Enforces mandatory NO BET when fewer than 3 qualifying fixtures pass strict evidence gates.
     */
    fun generateDailySlips(analyses: List<MatchAnalysis>, nowUtc: Long = System.currentTimeMillis()): List<BettingSlip> {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getDefault() }
        val dateKey = dateFmt.format(Date(nowUtc))
        val eligible = analyses.filter {
            it.fixture.status == MatchStatus.SCHEDULED && it.dataConfidence >= 40
        }

        val safe = buildSlip(SlipTier.SAFE, dateKey, eligible, nowUtc)
        val normal = buildSlip(SlipTier.NORMAL, dateKey, eligible, nowUtc)
        val risky = buildSlip(SlipTier.RISKY, dateKey, eligible, nowUtc)
        return listOf(safe, normal, risky)
    }

    private fun buildSlip(
        tier: SlipTier,
        dateKey: String,
        eligible: List<MatchAnalysis>,
        nowUtc: Long
    ): BettingSlip {
        val chosen = mutableListOf<SlipSelection>()
        val usedFixtures = mutableSetOf<String>()
        val usedCorrelation = mutableMapOf<String, Int>()

        val candidatePool = eligible.mapNotNull { analysis ->
            val pick = when (tier) {
                SlipTier.SAFE -> analysis.markets
                    .filter {
                        it.riskLevel == RiskLevel.LOW &&
                            it.category in listOf(MarketCategory.RESULT, MarketCategory.GOALS, MarketCategory.BTTS) &&
                            it.estimatedProbability in LOW_RISK_PROB_RANGE &&
                            it.dataConfidence >= 40 &&
                            it.selectionKey !in listOf("O3.5", "O4.5", "U1.5", "U0.5")
                    }
                    .maxByOrNull(::opportunityScore)
                    ?: analysis.markets
                        .filter {
                            it.category in listOf(MarketCategory.RESULT, MarketCategory.GOALS) &&
                                it.estimatedProbability in LOW_RISK_PROB_RANGE &&
                                it.dataConfidence >= 40
                        }
                        .maxByOrNull(::opportunityScore)

                SlipTier.NORMAL -> analysis.markets
                    .filter {
                        it.riskLevel == RiskLevel.MEDIUM &&
                            it.estimatedProbability in MEDIUM_RISK_PROB_RANGE &&
                            it.dataConfidence >= 40
                    }
                    .maxByOrNull(::opportunityScore)

                SlipTier.RISKY -> analysis.markets
                    .filter {
                        it.riskLevel == RiskLevel.HIGH &&
                            it.estimatedProbability in HIGH_RISK_PROB_RANGE &&
                            it.dataConfidence >= 40
                    }
                    .maxByOrNull(::opportunityScore)
            }
            pick?.let { analysis to it }
        }.sortedByDescending { (_, m) -> opportunityScore(m) }

        for ((analysis, market) in candidatePool) {
            if (chosen.size >= 3) break
            if (analysis.fixture.id in usedFixtures) continue
            val isSimOdds = market.bookmakerOdds == null
            val oddsUsed = market.bookmakerOdds ?: market.fairOdds
            val corrCount = usedCorrelation.getOrDefault(market.correlationTag, 0)
            usedCorrelation[market.correlationTag] = corrCount + 1
            usedFixtures.add(analysis.fixture.id)

            val rationale = when (tier) {
                SlipTier.SAFE -> "High modeled stability (${format1(market.estimatedProbability * 100)}%) with ${market.dataConfidence}/100 data confidence."
                SlipTier.NORMAL -> "Balanced probability (${format1(market.estimatedProbability * 100)}%) and value score ${market.valueScore}/100."
                SlipTier.RISKY -> "Aggressive return profile @ ${format2(oddsUsed)} — elevated variance, treat as high-risk simulation."
            }

            chosen.add(
                SlipSelection(
                    fixtureId = analysis.fixture.id,
                    homeTeam = analysis.fixture.homeTeam.name,
                    awayTeam = analysis.fixture.awayTeam.name,
                    leagueName = analysis.fixture.leagueName,
                    kickoffUtc = analysis.fixture.kickoffUtc,
                    marketKey = market.marketKey,
                    marketName = market.marketName,
                    selectionKey = market.selectionKey,
                    selectionLabel = market.selectionLabel,
                    estimatedProbability = market.estimatedProbability,
                    oddsUsed = oddsUsed,
                    isFairOddsOnly = isSimOdds,
                    expectedValue = market.expectedValue,
                    predictionConfidence = market.predictionConfidence,
                    dataConfidence = market.dataConfidence,
                    riskLevel = market.riskLevel,
                    rationale = rationale,
                    correlationFlag = corrCount >= 2
                )
            )
        }

        val isNoBet = chosen.size < 3
        val anySimulation = chosen.any { it.isFairOddsOnly }
        val combinedOdds = if (!isNoBet) chosen.fold(1.0) { acc, s -> acc * s.oddsUsed } else null
        val rawCombinedProb = if (!isNoBet) chosen.fold(1.0) { acc, s -> acc * s.estimatedProbability } else null
        val duplicateTags = chosen.count { it.correlationFlag }
        val corrFactor = if (duplicateTags > 0) Math.pow(0.90, duplicateTags.toDouble()) else 1.0
        val adjustedCombinedProb = rawCombinedProb?.let { (it * corrFactor).coerceIn(0.01, 0.99) }
        val corrWarning = if (chosen.any { it.correlationFlag }) {
            "Correlated selections detected (${chosen.firstOrNull { it.correlationFlag }?.marketName}) — joint probability adjusted by ${format1((1.0 - corrFactor) * 100)}%."
        } else null

        return BettingSlip(
            id = "slip_${dateKey}_${tier.name.lowercase()}_v1",
            dateKey = dateKey,
            tier = tier,
            version = 1,
            selections = if (isNoBet) emptyList() else chosen,
            combinedOdds = combinedOdds,
            combinedProbability = adjustedCombinedProb,
            isSimulation = anySimulation,
            isNoBet = isNoBet,
            noBetReason = if (isNoBet) {
                "NO BET — Only ${chosen.size} of 3 required distinct upcoming fixtures met strict ${tier.name} evidence thresholds."
            } else null,
            correlationWarning = corrWarning,
            versionNote = "Initial daily statistical scan",
            createdAtUtc = nowUtc,
            updatedAtUtc = nowUtc,
            adjustedCombinedProbability = adjustedCombinedProb
        )
    }

    private fun format1(v: Double): String = String.format(Locale.US, "%.1f", v)
    private fun format2(v: Double): String = String.format(Locale.US, "%.2f", v)
}
