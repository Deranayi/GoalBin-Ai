package com.example.domain.analytics

import com.example.domain.model.CalibrationBucket
import com.example.domain.model.FixtureSummary
import com.example.domain.model.PerformanceStats
import com.example.domain.model.PredictionRecord
import com.example.domain.model.ScorelineProbability
import com.example.domain.model.SelectionSettlement
import com.example.domain.model.TeamInfo
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Pure quantitative sports analytics engine:
 * - Poisson & Dixon-Coles bivariate goal model
 * - Negative Binomial count model for corners & cards
 * - Bayesian shrinkage for small sample sizes
 * - Elo-style strength differential
 * - Monte Carlo match simulation for uncertainty bounds
 * - Value betting math (implied prob, overround removal, fair odds, EV, Value Score)
 * - Calibration metrics (Brier Score, Log Loss)
 */
object StatisticalEngine {
    const val MODEL_VERSION = "DC-Poisson-MC-v2.1"
    private const val LEAGUE_AVG_HOME_GOALS = 1.48
    private const val LEAGUE_AVG_AWAY_GOALS = 1.18
    private const val DIXON_COLES_RHO = -0.09

    fun poissonPmf(k: Int, lambda: Double): Double {
        if (k < 0 || lambda <= 0.0) return 0.0
        var logFactorial = 0.0
        for (i in 2..k) logFactorial += ln(i.toDouble())
        return exp(k * ln(lambda) - lambda - logFactorial)
    }

    /**
     * Dixon-Coles low-score correlation adjustment tau(x, y).
     */
    fun dixonColesTau(x: Int, y: Int, lambdaHome: Double, lambdaAway: Double, rho: Double = DIXON_COLES_RHO): Double {
        return when {
            x == 0 && y == 0 -> (1.0 - lambdaHome * lambdaAway * rho).coerceAtLeast(0.05)
            x == 0 && y == 1 -> (1.0 + lambdaHome * rho).coerceAtLeast(0.05)
            x == 1 && y == 0 -> (1.0 + lambdaAway * rho).coerceAtLeast(0.05)
            x == 1 && y == 1 -> (1.0 - rho).coerceAtLeast(0.05)
            else -> 1.0
        }
    }

    /**
     * Normalized 9x9 scoreline probability matrix (0..8 goals each side).
     */
    fun buildScoreMatrix(lambdaHome: Double, lambdaAway: Double, maxGoals: Int = 8): Array<DoubleArray> {
        val lh = lambdaHome.coerceIn(0.2, 4.8)
        val la = lambdaAway.coerceIn(0.2, 4.5)
        val matrix = Array(maxGoals + 1) { DoubleArray(maxGoals + 1) }
        var sum = 0.0
        for (h in 0..maxGoals) {
            val ph = poissonPmf(h, lh)
            for (a in 0..maxGoals) {
                val pa = poissonPmf(a, la)
                val tau = dixonColesTau(h, a, lh, la)
                val prob = ph * pa * tau
                matrix[h][a] = prob
                sum += prob
            }
        }
        if (sum > 0.0) {
            for (h in 0..maxGoals) {
                for (a in 0..maxGoals) {
                    matrix[h][a] /= sum
                }
            }
        }
        return matrix
    }

    /**
     * Negative Binomial PMF for overdispersed count markets (corners, cards).
     */
    fun negativeBinomialPmf(k: Int, mean: Double, dispersion: Double): Double {
        if (k < 0 || mean <= 0.0 || dispersion <= 0.0) return 0.0
        val p = dispersion / (dispersion + mean)
        val logProb = lnGamma(k + dispersion) - lnGamma(dispersion) - lnGamma(k + 1.0) +
            dispersion * ln(p) + k * ln(1.0 - p)
        return exp(logProb)
    }

    fun negBinOverProb(line: Double, mean: Double, dispersion: Double = 10.0): Double {
        val maxK = (mean * 3.5 + 15).toInt().coerceIn(20, 45)
        var overSum = 0.0
        for (k in 0..maxK) {
            if (k > line) overSum += negativeBinomialPmf(k, mean, dispersion)
        }
        return overSum.coerceIn(0.01, 0.99)
    }

    private fun lnGamma(z: Double): Double {
        // Lanczos approximation
        val g = 7
        val c = doubleArrayOf(
            0.9999999999998099,
            676.5203681218851,
            -1259.1392167224028,
            771.3234287776531,
            -176.6150291621406,
            12.507343278686905,
            -0.13857109526572012,
            9.984369578019572e-6,
            1.5056327351493116e-7
        )
        if (z < 0.5) return ln(Math.PI / kotlin.math.sin(Math.PI * z)) - lnGamma(1.0 - z)
        var x = c[0]
        val zm = z - 1.0
        for (i in 1..g + 1) x += c[i] / (zm + i)
        val t = zm + g + 0.5
        return 0.5 * ln(2 * Math.PI) + (zm + 0.5) * ln(t) - t + ln(x)
    }

    /**
     * Bayesian-shrunk team attack/defense rating relative to league baseline.
     */
    fun computeAttackDefense(team: TeamInfo, isHome: Boolean): Pair<Double, Double> {
        val played = (team.played ?: 0).coerceAtLeast(0)
        val priorWeight = 8.0 // Bayesian shrinkage strength
        val baseAttack = if (isHome) LEAGUE_AVG_HOME_GOALS else LEAGUE_AVG_AWAY_GOALS
        val baseDefense = if (isHome) LEAGUE_AVG_AWAY_GOALS else LEAGUE_AVG_HOME_GOALS

        val rawGfPerGame = when {
            isHome && team.homeGoalsForAvg != null -> team.homeGoalsForAvg
            !isHome && team.awayGoalsForAvg != null -> team.awayGoalsForAvg
            played > 0 && team.goalsFor != null -> team.goalsFor.toDouble() / played
            else -> baseAttack
        }
        val rawGaPerGame = when {
            isHome && team.homeGoalsAgainstAvg != null -> team.homeGoalsAgainstAvg
            !isHome && team.awayGoalsAgainstAvg != null -> team.awayGoalsAgainstAvg
            played > 0 && team.goalsAgainst != null -> team.goalsAgainst.toDouble() / played
            else -> baseDefense
        }

        val formMultiplier = computeFormMultiplier(team.form)
        val shrunkGf = ((rawGfPerGame * played + baseAttack * priorWeight) / (played + priorWeight)) * (0.9 + 0.1 * formMultiplier)
        val shrunkGa = ((rawGaPerGame * played + baseDefense * priorWeight) / (played + priorWeight)) * (1.05 - 0.05 * formMultiplier)

        val attackRatio = (shrunkGf / baseAttack).coerceIn(0.45, 2.2)
        val defenseRatio = (shrunkGa / baseDefense).coerceIn(0.45, 2.2)
        return attackRatio to defenseRatio
    }

    fun computeFormMultiplier(form: String?): Double {
        if (form.isNullOrBlank()) return 1.0
        val recent = form.uppercase().filter { it == 'W' || it == 'D' || it == 'L' }.takeLast(5)
        if (recent.isEmpty()) return 1.0
        var points = 0.0
        var maxPoints = 0.0
        recent.forEachIndexed { idx, ch ->
            val weight = 0.7 + idx * 0.15
            maxPoints += 3.0 * weight
            points += when (ch) {
                'W' -> 3.0 * weight
                'D' -> 1.0 * weight
                else -> 0.0
            }
        }
        val pct = if (maxPoints > 0) points / maxPoints else 0.5
        return 0.75 + pct * 0.55 // 0.75..1.30
    }

    fun estimateElo(team: TeamInfo): Double {
        val played = (team.played ?: 0).coerceAtLeast(0)
        if (played == 0) return 1500.0
        val ppg = (team.points ?: ((team.wins ?: 0) * 3 + (team.draws ?: 0))).toDouble() / played
        val gdPerGame = ((team.goalsFor ?: 0) - (team.goalsAgainst ?: 0)).toDouble() / played
        val formAdj = (computeFormMultiplier(team.form) - 1.0) * 90.0
        return (1380.0 + ppg * 145.0 + gdPerGame * 65.0 + formAdj).coerceIn(1150.0, 2050.0)
    }

    fun estimateExpectedGoals(fixture: FixtureSummary): Pair<Double, Double> {
        val (hAtt, hDef) = computeAttackDefense(fixture.homeTeam, isHome = true)
        val (aAtt, aDef) = computeAttackDefense(fixture.awayTeam, isHome = false)
        val eloDiff = (estimateElo(fixture.homeTeam) + 65.0) - estimateElo(fixture.awayTeam)
        val eloAdj = (eloDiff / 900.0).coerceIn(-0.22, 0.22)

        val lh = (LEAGUE_AVG_HOME_GOALS * hAtt * aDef * (1.0 + eloAdj * 0.45)).coerceIn(0.35, 3.85)
        val la = (LEAGUE_AVG_AWAY_GOALS * aAtt * hDef * (1.0 - eloAdj * 0.45)).coerceIn(0.25, 3.45)

        // Blend gently with overround-adjusted market odds ONLY if real bookmaker odds exist
        if (fixture.homeBookOdds != null && fixture.drawBookOdds != null && fixture.awayBookOdds != null) {
            val fair = removeOverround(listOf(fixture.homeBookOdds, fixture.drawBookOdds, fixture.awayBookOdds))
            val marketHomeStrength = fair[0] - fair[2]
            val shift = marketHomeStrength * 0.14
            return (lh + shift).coerceIn(0.35, 3.85) to (la - shift * 0.7).coerceIn(0.25, 3.45)
        }
        return lh to la
    }

    /**
     * Monte Carlo simulation (deterministic seed per fixture) estimating model uncertainty (std dev of total goals).
     */
    fun monteCarloUncertainty(lambdaHome: Double, lambdaAway: Double, fixtureId: String, trials: Int = 2000): Double {
        val rng = Random(fixtureId.hashCode())
        var sumTotal = 0.0
        var sumSq = 0.0
        for (i in 0 until trials) {
            val hg = samplePoisson(lambdaHome, rng)
            val ag = samplePoisson(lambdaAway, rng)
            val total = (hg + ag).toDouble()
            sumTotal += total
            sumSq += total * total
        }
        val mean = sumTotal / trials
        val variance = (sumSq / trials - mean * mean).coerceAtLeast(0.0)
        return sqrt(variance)
    }

    private fun samplePoisson(lambda: Double, rng: Random): Int {
        val l = exp(-lambda.coerceIn(0.1, 6.0))
        var k = 0
        var p = 1.0
        do {
            k++
            p *= rng.nextDouble()
        } while (p > l && k < 20)
        return k - 1
    }

    fun topScorelines(matrix: Array<DoubleArray>, limit: Int = 6): List<ScorelineProbability> {
        val list = mutableListOf<ScorelineProbability>()
        for (h in matrix.indices) {
            for (a in matrix[h].indices) {
                list.add(ScorelineProbability(h, a, matrix[h][a]))
            }
        }
        return list.sortedByDescending { it.probability }.take(limit)
    }

    fun impliedProbability(decimalOdds: Double): Double =
        if (decimalOdds > 1.0) (1.0 / decimalOdds).coerceIn(0.001, 0.999) else 0.0

    fun fairOdds(probability: Double): Double =
        if (probability > 0.001) (1.0 / probability).coerceIn(1.01, 100.0) else 100.0

    fun expectedValue(estimatedProbability: Double, decimalOdds: Double): Double =
        (estimatedProbability * decimalOdds) - 1.0

    /**
     * Proportional margin / overround removal for a complete market.
     */
    fun removeOverround(oddsList: List<Double>): List<Double> {
        val implied = oddsList.map { impliedProbability(it) }
        val overround = implied.sum()
        return if (overround > 0.0) implied.map { it / overround } else implied
    }

    fun computeValueScore(
        estimatedProb: Double,
        expectedValue: Double?,
        dataConfidence: Int,
        modelUncertainty: Double
    ): Int {
        val dataFactor = (dataConfidence / 100.0).coerceIn(0.2, 1.0)
        val uncertaintyPenalty = ((modelUncertainty - 1.2) * 12.0).coerceIn(0.0, 22.0)
        val evComponent = if (expectedValue != null) {
            ((expectedValue + 0.05) * 260.0).coerceIn(0.0, 68.0)
        } else {
            // Without book odds we score strictly on calibrated probability edge & data quality, capped conservatively
            (estimatedProb * 44.0).coerceIn(0.0, 42.0)
        }
        val probBonus = (estimatedProb * 28.0).coerceIn(0.0, 28.0)
        val raw = (evComponent + probBonus) * dataFactor - uncertaintyPenalty
        return raw.toInt().coerceIn(0, 99)
    }

    /**
     * Separate Data Confidence score reflecting completeness, recency, and reliability of real fetched inputs.
     */
    fun computeDataConfidence(
        fixture: FixtureSummary,
        hasDetailedStats: Boolean,
        hasLineups: Boolean,
        hasInjuries: Boolean,
        hasRealOdds: Boolean,
        ageMinutes: Long
    ): Int {
        var score = 26 // Baseline verified fixture metadata
        val homePlayed = fixture.homeTeam.played ?: 0
        val awayPlayed = fixture.awayTeam.played ?: 0
        score += min(16, (homePlayed + awayPlayed) / 2)
        if (!fixture.homeTeam.form.isNullOrBlank()) score += 7
        if (!fixture.awayTeam.form.isNullOrBlank()) score += 7
        if (fixture.homeTeam.goalsFor != null && fixture.awayTeam.goalsFor != null) score += 8
        if (hasRealOdds) score += 14
        if (hasDetailedStats) score += 10
        if (hasLineups) score += 7
        if (hasInjuries) score += 5
        // Freshness penalty
        if (ageMinutes > 180) score -= 10
        else if (ageMinutes > 60) score -= 4
        return score.coerceIn(15, 98)
    }

    fun computePredictionConfidence(
        estimatedProb: Double,
        modelUncertainty: Double,
        sampleMatches: Int,
        eloGap: Double
    ): Int {
        val strength = (abs(estimatedProb - 0.5) * 90.0).coerceIn(8.0, 46.0)
        val sampleBonus = min(22, sampleMatches / 2)
        val eloBonus = min(14, (abs(eloGap) / 28.0).toInt())
        val uncertPenalty = ((modelUncertainty - 1.1) * 14.0).coerceIn(0.0, 24.0)
        val raw = 28.0 + strength + sampleBonus + eloBonus - uncertPenalty
        return raw.toInt().coerceIn(20, 95)
    }

    fun computePerformanceStats(records: List<PredictionRecord>): PerformanceStats {
        if (records.isEmpty()) {
            return PerformanceStats(
                totalPredictions = 0,
                settledPredictions = 0,
                wonCount = 0,
                lostCount = 0,
                voidCount = 0,
                accuracyPercent = 0.0,
                simulatedRoiPercent = 0.0,
                simulatedProfitLoss = 0.0,
                averageOdds = 0.0,
                brierScore = null,
                logLoss = null,
                calibrationBuckets = emptyList(),
                marketAccuracy = emptyList(),
                leagueAccuracy = emptyList(),
                slipTierAccuracy = emptyMap()
            )
        }
        val settled = records.filter {
            it.settlement == SelectionSettlement.WON ||
                it.settlement == SelectionSettlement.LOST ||
                it.settlement == SelectionSettlement.HALF_WON ||
                it.settlement == SelectionSettlement.HALF_LOST
        }
        val won = records.count { it.settlement == SelectionSettlement.WON || it.settlement == SelectionSettlement.HALF_WON }
        val lost = records.count { it.settlement == SelectionSettlement.LOST || it.settlement == SelectionSettlement.HALF_LOST }
        val voidCount = records.count { it.settlement == SelectionSettlement.VOID }
        val accuracy = if (settled.isNotEmpty()) (won.toDouble() / settled.size) * 100.0 else 0.0

        var totalStaked = 0.0
        var totalReturn = 0.0
        var brierSum = 0.0
        var logLossSum = 0.0
        var oddsSum = 0.0
        var oddsCount = 0

        settled.forEach { rec ->
            val usedOdds = rec.originalOdds ?: rec.fairOdds
            oddsSum += usedOdds
            oddsCount++
            totalStaked += 1.0
            val outcome = when (rec.settlement) {
                SelectionSettlement.WON -> { totalReturn += usedOdds; 1.0 }
                SelectionSettlement.HALF_WON -> { totalReturn += (usedOdds + 1.0) / 2.0; 0.75 }
                SelectionSettlement.HALF_LOST -> { totalReturn += 0.5; 0.25 }
                else -> 0.0
            }
            val p = rec.originalProbability.coerceIn(0.001, 0.999)
            brierSum += (p - outcome).pow(2)
            logLossSum += -(outcome * ln(p) + (1.0 - outcome) * ln(1.0 - p))
        }

        val pl = totalReturn - totalStaked
        val roi = if (totalStaked > 0) (pl / totalStaked) * 100.0 else 0.0

        val buckets = (0 until 5).mapNotNull { idx ->
            val lo = 0.4 + idx * 0.12
            val hi = lo + 0.12
            val inBucket = settled.filter { it.originalProbability >= lo && it.originalProbability < hi }
            if (inBucket.isEmpty()) null else {
                val actual = inBucket.count {
                    it.settlement == SelectionSettlement.WON || it.settlement == SelectionSettlement.HALF_WON
                }.toDouble() / inBucket.size
                CalibrationBucket(predictedMid = (lo + hi) / 2.0, actualRate = actual, count = inBucket.size)
            }
        }

        val marketAcc = settled.groupBy { it.marketName }.map { (m, list) ->
            m to (list.count { it.settlement == SelectionSettlement.WON }.toDouble() / list.size * 100.0)
        }.sortedByDescending { it.second }.take(6)

        val leagueAcc = settled.groupBy { it.leagueName }.map { (l, list) ->
            l to (list.count { it.settlement == SelectionSettlement.WON }.toDouble() / list.size * 100.0)
        }.sortedByDescending { it.second }.take(6)

        return PerformanceStats(
            totalPredictions = records.size,
            settledPredictions = settled.size,
            wonCount = won,
            lostCount = lost,
            voidCount = voidCount,
            accuracyPercent = accuracy,
            simulatedRoiPercent = roi,
            simulatedProfitLoss = pl,
            averageOdds = if (oddsCount > 0) oddsSum / oddsCount else 0.0,
            brierScore = if (settled.isNotEmpty()) brierSum / settled.size else null,
            logLoss = if (settled.isNotEmpty()) logLossSum / settled.size else null,
            calibrationBuckets = buckets,
            marketAccuracy = marketAcc,
            leagueAccuracy = leagueAcc,
            slipTierAccuracy = emptyMap()
        )
    }
}
