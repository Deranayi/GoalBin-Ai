package com.example.data.repository

import com.example.data.local.ApiCacheEntity
import com.example.data.local.CompetitionEntity
import com.example.data.local.FavoriteEntity
import com.example.data.local.FixtureEntity
import com.example.data.local.GoalBinDao
import com.example.data.local.LeagueEntity
import com.example.data.local.MatchReportEntity
import com.example.data.local.NewsEntity
import com.example.data.local.OddsSnapshotEntity
import com.example.data.local.PredictionEntity
import com.example.data.local.SlipEntity
import com.example.data.local.SlipSelectionEntity
import com.example.data.local.TranslationEntity
import com.example.data.remote.FootballApiManager
import com.example.domain.analytics.MarketScanner
import com.example.domain.analytics.StatisticalEngine
import com.example.domain.model.AgeCategory
import com.example.domain.model.AiReportOutput
import com.example.domain.model.BettingSlip
import com.example.domain.model.CompetitionGender
import com.example.domain.model.CompetitionRecord
import com.example.domain.model.CompetitionStatus
import com.example.domain.model.CompetitionType
import com.example.domain.model.Confederation
import com.example.domain.model.DiscoveryChangeType
import com.example.domain.model.EvaluatedMarket
import com.example.domain.model.FixtureSummary
import com.example.domain.model.MatchAnalysis
import com.example.domain.model.MatchStatus
import com.example.domain.model.NewsArticle
import com.example.domain.model.OddsMovementSummary
import com.example.domain.model.OddsSnapshot
import com.example.domain.model.PredictionRecord
import com.example.domain.model.ProviderHealth
import com.example.domain.model.RiskLevel
import com.example.domain.model.SelectionSettlement
import com.example.domain.model.SlipSelection
import com.example.domain.model.SlipTier
import com.example.domain.model.TeamInfo
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import kotlin.math.abs

class GoalBinRepository(
    private val dao: GoalBinDao,
    val apiManager: FootballApiManager
) {
    val fixturesFlow: Flow<List<FixtureSummary>> = combine(
        dao.observeAllFixtures(),
        dao.observeFavoriteIds()
    ) { entities, favIds ->
        val favSet = favIds.toSet()
        entities.map { it.toDomain(favSet.contains(it.id)) }
    }

    val newsFlow: Flow<List<NewsArticle>> = dao.observeNews().map { list ->
        list.map {
            NewsArticle(
                id = it.id,
                title = it.title,
                summary = it.summary,
                sourceName = it.sourceName,
                sourceUrl = it.sourceUrl,
                publishedAtUtc = it.publishedAtUtc,
                isVerifiedSource = it.isVerifiedSource,
                category = it.category
            )
        }
    }

    val predictionsFlow: Flow<List<PredictionRecord>> = dao.observeAllPredictions().map { list ->
        list.map {
            PredictionRecord(
                id = it.id,
                fixtureId = it.fixtureId,
                homeTeam = it.homeTeam,
                awayTeam = it.awayTeam,
                leagueName = it.leagueName,
                marketKey = it.marketKey,
                marketName = it.marketName,
                selectionKey = it.selectionKey,
                selectionLabel = it.selectionLabel,
                originalProbability = it.originalProbability,
                originalOdds = it.originalOdds,
                fairOdds = it.fairOdds,
                originalEv = it.originalEv,
                predictionConfidence = it.predictionConfidence,
                dataConfidence = it.dataConfidence,
                dataSources = it.dataSources,
                modelVersion = it.modelVersion,
                aiExplanation = it.aiExplanation,
                settlement = runCatching { SelectionSettlement.valueOf(it.settlement) }
                    .getOrDefault(SelectionSettlement.PENDING),
                createdAtUtc = it.createdAtUtc,
                kickoffUtc = it.kickoffUtc
            )
        }
    }

    val slipsFlow: Flow<List<BettingSlip>> = dao.observeAllSlips().map { entities ->
        entities.map { slip ->
            val sels = dao.getSelectionsForSlip(slip.id).map { s ->
                SlipSelection(
                    fixtureId = s.fixtureId,
                    homeTeam = s.homeTeam,
                    awayTeam = s.awayTeam,
                    leagueName = s.leagueName,
                    kickoffUtc = s.kickoffUtc,
                    marketKey = s.marketKey,
                    marketName = s.marketName,
                    selectionKey = s.selectionKey,
                    selectionLabel = s.selectionLabel,
                    estimatedProbability = s.estimatedProbability,
                    oddsUsed = s.oddsUsed,
                    isFairOddsOnly = s.isFairOddsOnly,
                    expectedValue = s.expectedValue,
                    predictionConfidence = s.predictionConfidence,
                    dataConfidence = s.dataConfidence,
                    riskLevel = runCatching { RiskLevel.valueOf(s.riskLevel) }.getOrDefault(RiskLevel.MEDIUM),
                    rationale = s.rationale,
                    settlement = runCatching { SelectionSettlement.valueOf(s.settlement) }
                        .getOrDefault(SelectionSettlement.PENDING),
                    correlationFlag = s.correlationFlag
                )
            }
            BettingSlip(
                id = slip.id,
                dateKey = slip.dateKey,
                tier = runCatching { SlipTier.valueOf(slip.tier) }.getOrDefault(SlipTier.NORMAL),
                version = slip.version,
                selections = sels,
                combinedOdds = slip.combinedOdds,
                combinedProbability = slip.combinedProbability,
                isSimulation = slip.isSimulation,
                isNoBet = slip.isNoBet,
                noBetReason = slip.noBetReason,
                correlationWarning = slip.correlationWarning,
                versionNote = slip.versionNote,
                createdAtUtc = slip.createdAtUtc,
                updatedAtUtc = slip.updatedAtUtc,
                simulatedStake = slip.simulatedStake,
                simulatedProfitLoss = slip.simulatedProfitLoss,
                isTracked = slip.isTracked,
                trackedAtUtc = slip.trackedAtUtc
            )
        }
    }

    val reportsFlow: Flow<List<Pair<MatchReportEntity, AiReportOutput>>> = dao.observeAllReports().map { list ->
        list.map { it to it.toAiReportOutput() }
    }

    val competitionsFlow: Flow<List<CompetitionRecord>> = dao.observeCompetitions().map { list ->
        list.map { it.toDomain() }
    }

    fun getProviderHealth(): List<ProviderHealth> = apiManager.getProviderHealthList()

    val supportedStandingsLeagues get() = apiManager.supportedLeagues.filter {
        it.slug !in setOf(
            "uefa.champions", "uefa.europa", "uefa.europa.conf",
            "afc.champions", "caf.champions", "caf.confed",
            "conmebol.libertadores", "conmebol.sudamericana", "concacaf.champions",
            "eng.fa", "esp.copa_del_rey", "ita.coppa_italia", "ger.dfb_pokal", "fra.coupe_de_france"
        )
    }

    suspend fun getLeagueStandings(leagueSlug: String, forceRefresh: Boolean = true) =
        apiManager.fetchLeagueStandings(leagueSlug, forceRefresh)

    suspend fun getAllLeagueTeams(forceRefresh: Boolean = true) =
        apiManager.fetchAllLeagueTeams(forceRefresh)

    suspend fun findUpcomingMatchBetween(
        homeName: String,
        awayName: String,
        homeId: String,
        awayId: String,
        homeLeagueSlug: String,
        awayLeagueSlug: String,
        existingFixtures: List<FixtureSummary>
    ) = apiManager.findUpcomingMatchBetween(
        homeName = homeName,
        awayName = awayName,
        homeId = homeId,
        awayId = awayId,
        homeLeagueSlug = homeLeagueSlug,
        awayLeagueSlug = awayLeagueSlug,
        existingFixtures = existingFixtures
    )

    suspend fun pruneNonTodayFixtures(timezoneId: String? = null) {
        val (dayStart, dayEnd) = com.example.core.i18n.LocalizedFormatter.todayBoundsMillis(
            overrideTimeZoneId = timezoneId
        )
        dao.deleteFixturesOutsideRange(dayStart, dayEnd)
    }

    suspend fun syncAllData(
        timezoneId: String? = null,
        onPartialFixtures: suspend (Int) -> Unit = {}
    ): Result<Int> = runCatching {
        val now = System.currentTimeMillis()
        val tz = com.example.core.i18n.LocalizedFormatter.resolveTimeZone(timezoneId)
        val (dayStart, dayEnd) = com.example.core.i18n.LocalizedFormatter.todayBoundsMillis(
            nowMillis = now,
            overrideTimeZoneId = timezoneId
        )

        // Never serve stale cache or previous days' fixtures after 00:00
        dao.clearApiCache()
        dao.deleteFixturesOutsideRange(dayStart, dayEnd)

        val leagues = apiManager.supportedLeagues.map {
            LeagueEntity(it.id, it.slug, it.name, it.country, it.logoUrl, it.provider, now)
        }
        dao.upsertLeagues(leagues)

        val (fixturesRaw, news) = coroutineScope {
            val newsDef = async { apiManager.fetchLatestNews() }
            val fixturesList = apiManager.fetchFixturesForLeagues(
                dayStartUtc = dayStart,
                dayEndUtc = dayEnd,
                timeZone = tz,
                onPartialBatch = { batch ->
                    val todayBatch = batch.filter { it.kickoffUtc in dayStart..dayEnd }
                    if (todayBatch.isNotEmpty()) {
                        dao.upsertFixtures(todayBatch.map { it.toEntity() })
                        onPartialFixtures(todayBatch.size)
                    }
                }
            )
            fixturesList to newsDef.await()
        }

        val fixtures = fixturesRaw.filter { it.kickoffUtc in dayStart..dayEnd }
        dao.replaceAllFixtures(fixtures.map { it.toEntity() })

        if (fixtures.isNotEmpty()) {
            // Persist real timestamped odds snapshots ONLY when real bookmaker odds exist
            val snapshots = mutableListOf<OddsSnapshotEntity>()
            val snapNow = System.currentTimeMillis()
            for (f in fixtures) {
                f.homeBookOdds?.let { snapshots.add(OddsSnapshotEntity(fixtureId = f.id, provider = f.sourceProvider, marketKey = "1X2", selectionKey = "1", decimalOdds = it, timestampUtc = snapNow)) }
                f.drawBookOdds?.let { snapshots.add(OddsSnapshotEntity(fixtureId = f.id, provider = f.sourceProvider, marketKey = "1X2", selectionKey = "X", decimalOdds = it, timestampUtc = snapNow)) }
                f.awayBookOdds?.let { snapshots.add(OddsSnapshotEntity(fixtureId = f.id, provider = f.sourceProvider, marketKey = "1X2", selectionKey = "2", decimalOdds = it, timestampUtc = snapNow)) }
                f.over25BookOdds?.let { snapshots.add(OddsSnapshotEntity(fixtureId = f.id, provider = f.sourceProvider, marketKey = "OU", selectionKey = "O2.5", decimalOdds = it, timestampUtc = snapNow)) }
            }
            if (snapshots.isNotEmpty()) dao.insertOddsSnapshots(snapshots)

            // Generate daily slips strictly from today's verified upcoming matches
            val analyses = fixtures
                .filter { it.status == MatchStatus.SCHEDULED }
                .map { MarketScanner.analyzeFixture(it) }
            val dailySlips = MarketScanner.generateDailySlips(analyses, snapNow)
            dailySlips.forEach { saveSlip(it) }

            // Settle any pending pre-match predictions and tracked slips whose fixtures are now FINISHED
            settleCompletedPredictions(fixtures)
            settleTrackedSlips(fixtures)
        }

        dao.replaceAllNews(
            news.map {
                NewsEntity(it.id, it.title, it.summary, it.sourceName, it.sourceUrl, it.publishedAtUtc, it.isVerifiedSource, it.category)
            }
        )
        // Best-effort dynamic worldwide competition discovery refresh alongside fixtures
        runCatching { syncGlobalCompetitions(fixtures) }
        fixtures.size
    }

    suspend fun syncGlobalCompetitions(
        liveFixtures: List<FixtureSummary> = emptyList()
    ): Result<Int> = runCatching {
        val existing = dao.getAllCompetitionsOnce().map { it.toDomain() }
        val discovered = apiManager.discoverGlobalCompetitions(existing, liveFixtures)
        if (discovered.isNotEmpty()) {
            dao.upsertCompetitions(discovered.map { it.toEntity() })
        }
        discovered.size
    }

    suspend fun loadFullMatchAnalysis(fixture: FixtureSummary): MatchAnalysis {
        val detail = apiManager.fetchFixtureDetail(fixture)
        val rawSnapshots = dao.getOddsSnapshotsForFixture(fixture.id)
        val movementSummaries = buildOddsMovement(rawSnapshots)

        val analysis = MarketScanner.analyzeFixture(
            fixture = fixture,
            homeStats = detail?.homeStats,
            awayStats = detail?.awayStats,
            events = detail?.events.orEmpty(),
            lineup = detail?.lineup,
            oddsMovement = movementSummaries,
            h2hSummary = detail?.h2hSummary
        )

        return analysis
    }

    suspend fun trackPrediction(fixture: FixtureSummary, pick: EvaluatedMarket): Boolean {
        if (fixture.status != MatchStatus.SCHEDULED || fixture.kickoffUtc <= System.currentTimeMillis()) {
            return false
        }
        recordPrediction(fixture, pick)
        return true
    }

    suspend fun deletePredictionBeforeKickoff(predictionId: String): Boolean {
        val deleted = dao.deletePredictionBeforeKickoff(predictionId, System.currentTimeMillis())
        return deleted > 0
    }

    suspend fun trackSlip(slipId: String): Boolean {
        val existing = dao.getSlipById(slipId) ?: return false
        if (existing.isNoBet) return false
        val now = System.currentTimeMillis()
        dao.updateSlipTracked(slipId, tracked = true, trackedAtUtc = now, nowUtc = now)
        return true
    }

    suspend fun untrackSlipBeforeKickoff(slipId: String): Boolean {
        val selections = dao.getSelectionsForSlip(slipId)
        val now = System.currentTimeMillis()
        val earliestKickoff = selections.minOfOrNull { it.kickoffUtc }
        val allPending = selections.all { it.settlement == SelectionSettlement.PENDING.name }
        if (!allPending || (earliestKickoff != null && earliestKickoff <= now)) {
            return false
        }
        dao.updateSlipTracked(slipId, tracked = false, trackedAtUtc = null, nowUtc = now)
        return true
    }

    suspend fun upsertSyncedPredictions(records: List<PredictionRecord>) {
        records.forEach { pred ->
            dao.insertPredictionImmutable(
                PredictionEntity(
                    id = pred.id,
                    fixtureId = pred.fixtureId,
                    homeTeam = pred.homeTeam,
                    awayTeam = pred.awayTeam,
                    leagueName = pred.leagueName,
                    marketKey = pred.marketKey,
                    marketName = pred.marketName,
                    selectionKey = pred.selectionKey,
                    selectionLabel = pred.selectionLabel,
                    originalProbability = pred.originalProbability,
                    originalOdds = pred.originalOdds,
                    fairOdds = pred.fairOdds,
                    originalEv = pred.originalEv,
                    predictionConfidence = pred.predictionConfidence,
                    dataConfidence = pred.dataConfidence,
                    dataSources = pred.dataSources,
                    modelVersion = pred.modelVersion,
                    aiExplanation = pred.aiExplanation,
                    settlement = pred.settlement.name,
                    createdAtUtc = pred.createdAtUtc,
                    kickoffUtc = pred.kickoffUtc
                )
            )
            if (pred.settlement != SelectionSettlement.PENDING) {
                dao.settlePrediction(pred.id, pred.settlement.name)
            }
        }
    }

    suspend fun upsertSyncedSlips(slips: List<BettingSlip>) {
        slips.forEach { slip ->
            saveSlip(slip)
            if (slip.isTracked) {
                dao.updateSlipTracked(
                    slipId = slip.id,
                    tracked = true,
                    trackedAtUtc = slip.trackedAtUtc ?: slip.updatedAtUtc,
                    nowUtc = slip.updatedAtUtc
                )
            }
        }
    }

    suspend fun getCachedTranslations(keys: List<String>, langCode: String): Map<String, String> {
        if (keys.isEmpty()) return emptyMap()
        return dao.getTranslations(keys, langCode).associate { it.cacheKey to it.translatedText }
    }

    suspend fun saveTranslations(langCode: String, entries: Map<String, String>) {
        if (entries.isEmpty()) return
        val now = System.currentTimeMillis()
        dao.upsertTranslations(entries.map { (k, v) -> TranslationEntity(k, langCode, v, now) })
    }

    private suspend fun recordPrediction(fixture: FixtureSummary, pick: EvaluatedMarket) {
        val id = "pred_${fixture.id}_${pick.marketKey}_${pick.selectionKey}"
        dao.insertPredictionImmutable(
            PredictionEntity(
                id = id,
                fixtureId = fixture.id,
                homeTeam = fixture.homeTeam.name,
                awayTeam = fixture.awayTeam.name,
                leagueName = fixture.leagueName,
                marketKey = pick.marketKey,
                marketName = pick.marketName,
                selectionKey = pick.selectionKey,
                selectionLabel = pick.selectionLabel,
                originalProbability = pick.estimatedProbability,
                originalOdds = pick.bookmakerOdds,
                fairOdds = pick.fairOdds,
                originalEv = pick.expectedValue,
                predictionConfidence = pick.predictionConfidence,
                dataConfidence = pick.dataConfidence,
                dataSources = fixture.sourceProvider,
                modelVersion = StatisticalEngine.MODEL_VERSION,
                aiExplanation = null,
                settlement = SelectionSettlement.PENDING.name,
                createdAtUtc = System.currentTimeMillis(),
                kickoffUtc = fixture.kickoffUtc
            )
        )
    }

    private suspend fun settleCompletedPredictions(latestFixtures: List<FixtureSummary>) {
        val byId = latestFixtures.associateBy { it.id }
        val pending = dao.getPendingPredictions()
        for (pred in pending) {
            val f = byId[pred.fixtureId] ?: continue
            if (f.status == MatchStatus.POSTPONED || f.status == MatchStatus.CANCELLED) {
                dao.settlePrediction(pred.id, SelectionSettlement.VOID.name)
                continue
            }
            if (f.status != MatchStatus.FINISHED || f.homeScore == null || f.awayScore == null) continue
            val settlement = evaluateSelectionOutcome(pred.marketKey, pred.selectionKey, f.homeScore, f.awayScore)
            if (settlement != SelectionSettlement.PENDING) {
                dao.settlePrediction(pred.id, settlement.name)
            }
        }
    }

    private fun evaluateSelectionOutcome(marketKey: String, selKey: String, hg: Int, ag: Int): SelectionSettlement {
        val total = hg + ag
        return when (marketKey) {
            "1X2" -> when (selKey) {
                "1" -> if (hg > ag) SelectionSettlement.WON else SelectionSettlement.LOST
                "X" -> if (hg == ag) SelectionSettlement.WON else SelectionSettlement.LOST
                "2" -> if (ag > hg) SelectionSettlement.WON else SelectionSettlement.LOST
                else -> SelectionSettlement.VOID
            }
            "DC" -> when (selKey) {
                "1X" -> if (hg >= ag) SelectionSettlement.WON else SelectionSettlement.LOST
                "X2" -> if (ag >= hg) SelectionSettlement.WON else SelectionSettlement.LOST
                "12" -> if (hg != ag) SelectionSettlement.WON else SelectionSettlement.LOST
                else -> SelectionSettlement.VOID
            }
            "DNB" -> when {
                hg == ag -> SelectionSettlement.VOID
                selKey == "DNB_1" && hg > ag -> SelectionSettlement.WON
                selKey == "DNB_2" && ag > hg -> SelectionSettlement.WON
                else -> SelectionSettlement.LOST
            }
            "OU" -> when (selKey) {
                "O0.5" -> if (total > 0) SelectionSettlement.WON else SelectionSettlement.LOST
                "O1.5" -> if (total > 1) SelectionSettlement.WON else SelectionSettlement.LOST
                "O2.5" -> if (total > 2) SelectionSettlement.WON else SelectionSettlement.LOST
                "O3.5" -> if (total > 3) SelectionSettlement.WON else SelectionSettlement.LOST
                "U2.5" -> if (total <= 2) SelectionSettlement.WON else SelectionSettlement.LOST
                "U3.5" -> if (total <= 3) SelectionSettlement.WON else SelectionSettlement.LOST
                else -> SelectionSettlement.VOID
            }
            "BTTS" -> when (selKey) {
                "YES" -> if (hg > 0 && ag > 0) SelectionSettlement.WON else SelectionSettlement.LOST
                "NO" -> if (hg == 0 || ag == 0) SelectionSettlement.WON else SelectionSettlement.LOST
                else -> SelectionSettlement.VOID
            }
            else -> SelectionSettlement.PENDING
        }
    }

    private suspend fun settleTrackedSlips(latestFixtures: List<FixtureSummary>) {
        val byId = latestFixtures.associateBy { it.id }
        val pendingSelections = dao.getPendingSlipSelections()
        val affectedSlipIds = mutableSetOf<String>()
        for (sel in pendingSelections) {
            val f = byId[sel.fixtureId] ?: continue
            if (f.status == MatchStatus.POSTPONED || f.status == MatchStatus.CANCELLED) {
                dao.updateSelectionSettlement(sel.id, SelectionSettlement.VOID.name)
                affectedSlipIds.add(sel.slipId)
                continue
            }
            if (f.status != MatchStatus.FINISHED || f.homeScore == null || f.awayScore == null) continue
            val st = evaluateSelectionOutcome(sel.marketKey, sel.selectionKey, f.homeScore, f.awayScore)
            if (st != SelectionSettlement.PENDING) {
                dao.updateSelectionSettlement(sel.id, st.name)
                affectedSlipIds.add(sel.slipId)
            }
        }
        if (affectedSlipIds.isNotEmpty()) {
            val now = System.currentTimeMillis()
            val allLegs = dao.getSelectionsForSlipIds(affectedSlipIds.toList()).groupBy { it.slipId }
            for (slipId in affectedSlipIds) {
                val legs = allLegs[slipId].orEmpty()
                if (legs.isEmpty()) continue
                val anyPending = legs.any { it.settlement == SelectionSettlement.PENDING.name }
                if (anyPending) continue
                val slip = dao.getSlipById(slipId) ?: continue
                val stake = slip.simulatedStake
                val anyLost = legs.any { it.settlement == SelectionSettlement.LOST.name }
                val activeLegs = legs.filter { it.settlement != SelectionSettlement.VOID.name }
                val pnl = when {
                    anyLost -> -stake
                    activeLegs.isEmpty() -> 0.0
                    else -> {
                        val effectiveOdds = activeLegs.fold(1.0) { acc, l ->
                            val legOdds = if (l.settlement == SelectionSettlement.HALF_WON.name) {
                                (l.oddsUsed + 1.0) / 2.0
                            } else if (l.settlement == SelectionSettlement.HALF_LOST.name) {
                                0.5
                            } else {
                                l.oddsUsed
                            }
                            acc * legOdds
                        }
                        stake * (effectiveOdds - 1.0)
                    }
                }
                dao.updateSlipProfitLoss(slipId, pnl, now)
            }
        }
    }

    suspend fun saveSlip(slip: BettingSlip) {
        val existing = dao.getSlipById(slip.id)
        if (existing != null && existing.isTracked) {
            // Preserve user-tracked slip selections, settlements, and combined odds intact
            return
        }
        val entity = SlipEntity(
            id = slip.id,
            dateKey = slip.dateKey,
            tier = slip.tier.name,
            version = slip.version,
            combinedOdds = slip.combinedOdds,
            combinedProbability = slip.combinedProbability,
            isSimulation = slip.isSimulation,
            isNoBet = slip.isNoBet,
            noBetReason = slip.noBetReason,
            correlationWarning = slip.correlationWarning,
            versionNote = slip.versionNote,
            createdAtUtc = existing?.createdAtUtc ?: slip.createdAtUtc,
            updatedAtUtc = slip.updatedAtUtc,
            simulatedStake = existing?.simulatedStake ?: slip.simulatedStake,
            simulatedProfitLoss = existing?.simulatedProfitLoss ?: slip.simulatedProfitLoss,
            isTracked = existing?.isTracked ?: slip.isTracked,
            trackedAtUtc = existing?.trackedAtUtc ?: slip.trackedAtUtc
        )
        val selectionEntities = slip.selections.map { s ->
            SlipSelectionEntity(
                slipId = slip.id,
                fixtureId = s.fixtureId,
                homeTeam = s.homeTeam,
                awayTeam = s.awayTeam,
                leagueName = s.leagueName,
                kickoffUtc = s.kickoffUtc,
                marketKey = s.marketKey,
                marketName = s.marketName,
                selectionKey = s.selectionKey,
                selectionLabel = s.selectionLabel,
                estimatedProbability = s.estimatedProbability,
                oddsUsed = s.oddsUsed,
                isFairOddsOnly = s.isFairOddsOnly,
                expectedValue = s.expectedValue,
                predictionConfidence = s.predictionConfidence,
                dataConfidence = s.dataConfidence,
                riskLevel = s.riskLevel.name,
                rationale = s.rationale,
                settlement = s.settlement.name,
                correlationFlag = s.correlationFlag
            )
        }
        dao.saveSlipWithSelections(entity, selectionEntities)
    }

    suspend fun saveAiReport(fixture: FixtureSummary, report: AiReportOutput) {
        val entity = MatchReportEntity(
            id = "rep_${fixture.id}_${report.languageCode}",
            fixtureId = fixture.id,
            homeTeam = fixture.homeTeam.name,
            awayTeam = fixture.awayTeam.name,
            leagueName = fixture.leagueName,
            languageCode = report.languageCode,
            recommendation = report.recommendation,
            summary = report.summary,
            tacticalAnalysis = report.tacticalAnalysis,
            supportingArgsJson = JSONArray(report.supportingArguments).toString(),
            counterArgsJson = JSONArray(report.counterArguments).toString(),
            missingInfoJson = JSONArray(report.missingInformation).toString(),
            confidenceExplanation = report.confidenceExplanation,
            riskClassification = report.riskClassification,
            marketsToAvoidJson = JSONArray(report.marketsToAvoid).toString(),
            conclusion = report.conclusion,
            modelUsed = report.modelUsed,
            generatedAtUtc = report.generatedAtUtc
        )
        dao.upsertReport(entity)
    }

    suspend fun getCachedAiReport(fixtureId: String, languageCode: String): AiReportOutput? =
        dao.getReportForFixture(fixtureId, languageCode)?.toAiReportOutput()

    suspend fun getAnyCachedAiReport(fixtureId: String): AiReportOutput? =
        dao.getAnyReportForFixture(fixtureId)?.toAiReportOutput()

    suspend fun toggleFavorite(fixtureId: String, currentlyFavorite: Boolean) {
        if (currentlyFavorite) dao.removeFavorite(fixtureId)
        else dao.addFavorite(FavoriteEntity(fixtureId, System.currentTimeMillis()))
    }

    suspend fun clearCache() {
        dao.clearApiCache()
    }

    private fun buildOddsMovement(raw: List<OddsSnapshotEntity>): List<OddsMovementSummary> {
        if (raw.isEmpty()) return emptyList()
        return raw.groupBy { it.marketKey to it.selectionKey }.mapNotNull { (key, list) ->
            val sorted = list.sortedBy { it.timestampUtc }
            if (sorted.size < 2) return@mapNotNull null
            val open = sorted.first().decimalOdds
            val curr = sorted.last().decimalOdds
            val movePct = ((curr - open) / open) * 100.0
            val probShift = (StatisticalEngine.impliedProbability(curr) - StatisticalEngine.impliedProbability(open)) * 100.0
            OddsMovementSummary(
                marketKey = key.first,
                selectionKey = key.second,
                openingOdds = open,
                currentOdds = curr,
                movementPercent = movePct,
                impliedProbShiftPercent = probShift,
                snapshots = sorted.map {
                    OddsSnapshot(it.id, it.fixtureId, it.provider, it.marketKey, it.selectionKey, it.decimalOdds, it.timestampUtc)
                },
                isSharpMove = abs(movePct) >= 8.0,
                valueStillValid = movePct >= -10.0
            )
        }
    }

    private fun FixtureSummary.toEntity() = FixtureEntity(
        id = id,
        leagueId = leagueId,
        leagueSlug = leagueSlug,
        leagueName = leagueName,
        country = country,
        homeTeamId = homeTeam.id,
        homeTeamName = homeTeam.name,
        homeTeamShort = homeTeam.shortName,
        homeTeamLogo = homeTeam.logoUrl,
        homeTeamForm = homeTeam.form,
        homePlayed = homeTeam.played,
        homeWins = homeTeam.wins,
        homeDraws = homeTeam.draws,
        homeLosses = homeTeam.losses,
        homeGoalsFor = homeTeam.goalsFor,
        homeGoalsAgainst = homeTeam.goalsAgainst,
        homeRank = homeTeam.leagueRank,
        homePoints = homeTeam.points,
        awayTeamId = awayTeam.id,
        awayTeamName = awayTeam.name,
        awayTeamShort = awayTeam.shortName,
        awayTeamLogo = awayTeam.logoUrl,
        awayTeamForm = awayTeam.form,
        awayPlayed = awayTeam.played,
        awayWins = awayTeam.wins,
        awayDraws = awayTeam.draws,
        awayLosses = awayTeam.losses,
        awayGoalsFor = awayTeam.goalsFor,
        awayGoalsAgainst = awayTeam.goalsAgainst,
        awayRank = awayTeam.leagueRank,
        awayPoints = awayTeam.points,
        kickoffUtc = kickoffUtc,
        status = status.name,
        clockDisplay = clockDisplay,
        homeScore = homeScore,
        awayScore = awayScore,
        homeHalfScore = homeHalfScore,
        awayHalfScore = awayHalfScore,
        venue = venue,
        homeBookOdds = homeBookOdds,
        drawBookOdds = drawBookOdds,
        awayBookOdds = awayBookOdds,
        over25BookOdds = over25BookOdds,
        under25BookOdds = under25BookOdds,
        sourceProvider = sourceProvider,
        lastUpdatedUtc = lastUpdatedUtc
    )

    private fun FixtureEntity.toDomain(isFav: Boolean) = FixtureSummary(
        id = id,
        leagueId = leagueId,
        leagueSlug = leagueSlug,
        leagueName = leagueName,
        country = country,
        homeTeam = TeamInfo(
            id = homeTeamId, name = homeTeamName, shortName = homeTeamShort, logoUrl = homeTeamLogo,
            form = homeTeamForm, leagueRank = homeRank, points = homePoints, played = homePlayed,
            wins = homeWins, draws = homeDraws, losses = homeLosses, goalsFor = homeGoalsFor, goalsAgainst = homeGoalsAgainst
        ),
        awayTeam = TeamInfo(
            id = awayTeamId, name = awayTeamName, shortName = awayTeamShort, logoUrl = awayTeamLogo,
            form = awayTeamForm, leagueRank = awayRank, points = awayPoints, played = awayPlayed,
            wins = awayWins, draws = awayDraws, losses = awayLosses, goalsFor = awayGoalsFor, goalsAgainst = awayGoalsAgainst
        ),
        kickoffUtc = kickoffUtc,
        status = runCatching { MatchStatus.valueOf(status) }.getOrDefault(MatchStatus.SCHEDULED),
        clockDisplay = clockDisplay,
        homeScore = homeScore,
        awayScore = awayScore,
        homeHalfScore = homeHalfScore,
        awayHalfScore = awayHalfScore,
        venue = venue,
        homeBookOdds = homeBookOdds,
        drawBookOdds = drawBookOdds,
        awayBookOdds = awayBookOdds,
        over25BookOdds = over25BookOdds,
        under25BookOdds = under25BookOdds,
        sourceProvider = sourceProvider,
        lastUpdatedUtc = lastUpdatedUtc,
        isFavorite = isFav
    )

    private fun MatchReportEntity.toAiReportOutput(): AiReportOutput = AiReportOutput(
        recommendation = recommendation,
        summary = summary,
        tacticalAnalysis = tacticalAnalysis,
        supportingArguments = parseStringArray(supportingArgsJson),
        counterArguments = parseStringArray(counterArgsJson),
        missingInformation = parseStringArray(missingInfoJson),
        confidenceExplanation = confidenceExplanation,
        riskClassification = riskClassification,
        marketsToAvoid = parseStringArray(marketsToAvoidJson),
        conclusion = conclusion,
        languageCode = languageCode,
        generatedAtUtc = generatedAtUtc,
        modelUsed = modelUsed
    )

    private fun parseStringArray(json: String): List<String> = runCatching {
        val arr = JSONArray(json)
        (0 until arr.length()).map { arr.optString(it) }
    }.getOrDefault(emptyList())

    private fun listToJson(items: List<String>): String = JSONArray(items).toString()

    private fun CompetitionRecord.toEntity(): CompetitionEntity = CompetitionEntity(
        id = id,
        slug = slug,
        officialName = officialName,
        alternativeNamesJson = listToJson(alternativeNames),
        country = country,
        confederation = confederation.name,
        competitionType = competitionType.name,
        gender = gender.name,
        ageCategory = ageCategory.name,
        divisionLevel = divisionLevel,
        season = season,
        availableSeasonsJson = listToJson(availableSeasons),
        startDate = startDate,
        endDate = endDate,
        status = status.name,
        teamCount = teamCount,
        availableFixturesCount = availableFixturesCount,
        availableStatisticsJson = listToJson(availableStatistics),
        availableBettingMarketsJson = listToJson(availableBettingMarkets),
        dataProvider = dataProvider,
        lastUpdatedUtc = lastUpdatedUtc,
        hasMissingFixtures = hasMissingFixtures,
        hasMissingStats = hasMissingStats,
        missingDataReason = missingDataReason,
        logoUrl = logoUrl,
        discoveryChange = discoveryChange.name
    )

    private fun CompetitionEntity.toDomain(): CompetitionRecord = CompetitionRecord(
        id = id,
        slug = slug,
        officialName = officialName,
        alternativeNames = parseStringArray(alternativeNamesJson),
        country = country,
        confederation = runCatching { Confederation.valueOf(confederation) }.getOrDefault(Confederation.GLOBAL),
        competitionType = runCatching { CompetitionType.valueOf(competitionType) }.getOrDefault(CompetitionType.OTHER),
        gender = runCatching { CompetitionGender.valueOf(gender) }.getOrDefault(CompetitionGender.UNKNOWN),
        ageCategory = runCatching { AgeCategory.valueOf(ageCategory) }.getOrDefault(AgeCategory.SENIOR),
        divisionLevel = divisionLevel,
        season = season,
        availableSeasons = parseStringArray(availableSeasonsJson),
        startDate = startDate,
        endDate = endDate,
        status = runCatching { CompetitionStatus.valueOf(status) }.getOrDefault(CompetitionStatus.UNKNOWN),
        teamCount = teamCount,
        availableFixturesCount = availableFixturesCount,
        availableStatistics = parseStringArray(availableStatisticsJson),
        availableBettingMarkets = parseStringArray(availableBettingMarketsJson),
        dataProvider = dataProvider,
        lastUpdatedUtc = lastUpdatedUtc,
        hasMissingFixtures = hasMissingFixtures,
        hasMissingStats = hasMissingStats,
        missingDataReason = missingDataReason,
        logoUrl = logoUrl,
        discoveryChange = runCatching { DiscoveryChangeType.valueOf(discoveryChange) }.getOrDefault(DiscoveryChangeType.NONE)
    )
}
