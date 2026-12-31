package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.export.ExportUtils
import com.example.core.i18n.AppStrings
import com.example.core.i18n.DynamicTextLocalizer
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.LocalizedFormatter
import com.example.domain.model.BettingSlip
import com.example.domain.model.MatchStatus
import com.example.domain.model.SelectionSettlement
import com.example.domain.model.SlipTier
import com.example.ui.MainUiState
import com.example.ui.components.BroadcastSegmentedToggle
import com.example.ui.components.CalibrationCanvasChart
import com.example.ui.components.DashedTicketDivider
import com.example.ui.components.DualConfidenceMeters
import com.example.ui.components.EmptyAnalyticsState
import com.example.ui.components.GoalBinCard
import com.example.ui.components.KickoffCountdownBadge
import com.example.ui.components.ReliabilityArcGauge
import com.example.ui.components.StatusPill
import com.example.ui.components.TeamLogoPair
import com.example.ui.components.findTeamLogos
import com.example.ui.components.splitMatchTitleTeams
import com.example.ui.theme.GoalBinThemeDefaults
import com.example.ui.theme.TabularNumberStyle
import com.example.ui.theme.goalBinAnimatedEntry
import kotlin.math.roundToInt

private sealed interface PendingDeleteTarget {
    data class Prediction(val id: String) : PendingDeleteTarget
    data class Slip(val id: String) : PendingDeleteTarget
}

@Composable
fun ReportsScreen(
    state: MainUiState,
    userEmail: String? = null,
    isCloudSyncing: Boolean = false,
    onSyncNow: () -> Unit = {},
    onSignInGoogle: () -> Unit = {},
    onDeletePrediction: (String) -> Unit = {},
    onUntrackSlip: (String) -> Unit = {}
) {
    val s = LocalAppStrings.current
    val ext = GoalBinThemeDefaults.colors
    val lang = state.settings.language

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Tracked Bets, 1=Slips
    var pendingDelete by remember { mutableStateOf<PendingDeleteTarget?>(null) }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            title = { Text(s.deleteConfirmTitle) },
            text = { Text(s.deleteConfirmBody) },
            confirmButton = {
                TextButton(
                    onClick = {
                        when (target) {
                            is PendingDeleteTarget.Prediction -> onDeletePrediction(target.id)
                            is PendingDeleteTarget.Slip -> onUntrackSlip(target.id)
                        }
                        pendingDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_btn")
                ) {
                    Text(s.deleteAction, color = ext.danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(s.cancel)
                }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = s.performanceAnalytics,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f)
            )
            if (userEmail != null) {
                StatusPill(
                    text = if (isCloudSyncing) s.extras.cloudSyncing else s.extras.cloudSynced,
                    containerColor = ext.positiveContainer,
                    contentColor = ext.positive
                )
            } else {
                StatusPill(
                    text = s.extras.guestLocalMode,
                    containerColor = ext.infoContainer,
                    contentColor = ext.info
                )
            }
        }

        // Cloud Sync / Guest Upgrade Bar
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, if (userEmail != null) ext.positive.copy(alpha = 0.3f) else ext.border)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (userEmail != null) Icons.Default.CloudDone else Icons.Default.AccountCircle,
                        contentDescription = null,
                        tint = if (userEmail != null) ext.positive else ext.info,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = userEmail ?: s.extras.guestLocalDesc,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                if (userEmail != null) {
                    IconButton(
                        onClick = onSyncNow,
                        enabled = !isCloudSyncing,
                        modifier = Modifier.testTag("reports_sync_now_btn")
                    ) {
                        if (isCloudSyncing) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = ext.positive)
                        } else {
                            Icon(Icons.Default.Sync, contentDescription = s.extras.syncNow, tint = ext.positive)
                        }
                    }
                } else {
                    TextButton(
                        onClick = onSignInGoogle,
                        modifier = Modifier.testTag("reports_sign_in_btn")
                    ) {
                        Text(s.extras.signInGoogle, style = MaterialTheme.typography.labelMedium, color = ext.positive, maxLines = 1)
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))

        // Broadcast sliding pill tabs
        val slipCount = state.trackedSlips.size
        val slipsLabel = if (slipCount > 0) {
            "${s.tabTrackedSlips} (${LocalizedFormatter.formatInt(slipCount, lang)})"
        } else s.tabTrackedSlips
        BroadcastSegmentedToggle(
            items = listOf(
                s.tabTrackedBets to "reports_tab_bets",
                slipsLabel to "reports_tab_slips"
            ),
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it },
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        when (selectedTab) {
            0 -> TrackedBetsTabContent(
                state = state,
                s = s,
                onRequestDeletePrediction = { id -> pendingDelete = PendingDeleteTarget.Prediction(id) }
            )
            else -> TrackedSlipsTabContent(
                slips = state.trackedSlips,
                state = state,
                s = s,
                onRequestUntrackSlip = { id -> pendingDelete = PendingDeleteTarget.Slip(id) }
            )
        }
    }
}

@Composable
private fun TrackedBetsTabContent(
    state: MainUiState,
    s: AppStrings,
    onRequestDeletePrediction: (String) -> Unit
) {
    val ext = GoalBinThemeDefaults.colors
    val lang = state.settings.language
    val stats = state.performanceStats
    val context = LocalContext.current
    val now = System.currentTimeMillis()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // PitchIQ Performance Arc Gauge + Headline KPIs
        item {
            GoalBinCard(
                accentBorderColor = ext.positive.copy(alpha = 0.28f),
                modifier = Modifier.goalBinAnimatedEntry(index = 0, triggerKey = "reports_kpi")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ReliabilityArcGauge(
                        label = s.accuracyRate,
                        score = stats.accuracyPercent.roundToInt(),
                        accent = ext.positive,
                        language = lang,
                        diameter = 88.dp,
                        suffix = "%"
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InlineMetricRow(
                            label = s.totalPredictions,
                            value = LocalizedFormatter.formatInt(stats.totalPredictions, lang),
                            accent = ext.info
                        )
                        InlineMetricRow(
                            label = s.accuracyRate,
                            value = LocalizedFormatter.formatPercent(stats.accuracyPercent, lang),
                            accent = ext.positive
                        )
                        InlineMetricRow(
                            label = s.simulatedRoi,
                            value = LocalizedFormatter.formatSignedPercent(stats.simulatedRoiPercent, lang),
                            accent = if (stats.simulatedRoiPercent >= 0) ext.positive else ext.danger
                        )
                    }
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricBox(s.brierScore, stats.brierScore?.let { LocalizedFormatter.formatDecimal(it, lang, 3) } ?: "—", ext.modelAccent, Modifier.weight(1f))
                MetricBox(s.logLoss, stats.logLoss?.let { LocalizedFormatter.formatDecimal(it, lang, 3) } ?: "—", ext.warning, Modifier.weight(1f))
                MetricBox(s.avgOdds, if (stats.averageOdds > 0) LocalizedFormatter.formatDecimal(stats.averageOdds, lang) else "—", MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
            }
        }

        // Calibration Curve
        item {
            GoalBinCard(accentBorderColor = ext.border) {
                ReportsSectionHeader(s.calibrationChart, ext.positive)
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, ext.borderSubtle)
                ) {
                    Box(modifier = Modifier.padding(10.dp)) {
                        CalibrationCanvasChart(stats.calibrationBuckets)
                    }
                }
            }
        }

        // Saved AI Match Reports (distinct NO BET / Recommendation cards)
        if (state.savedReports.isNotEmpty()) {
            item { ReportsSectionHeader(s.savedReports, ext.modelAccent) }
            items(state.savedReports, key = { "${it.first}_${it.second.generatedAtUtc}" }) { (matchTitle, report) ->
                val keyBase = "rep_${report.generatedAtUtc}"
                val trRec = if (report.languageCode != lang.code) state.translatedTexts["${keyBase}_rec"] else null
                val trSum = if (report.languageCode != lang.code) state.translatedTexts["${keyBase}_sum"] else null
                val shownRec = trRec ?: report.recommendation
                val shownSum = trSum ?: report.summary
                val isTranslated = trRec != null || trSum != null
                val isNoBet = report.recommendation.contains("NO BET", ignoreCase = true) ||
                    report.recommendation.contains("AVOID", ignoreCase = true)
                val badgeAccent = if (isNoBet) ext.warning else ext.positive
                val badgeBg = if (isNoBet) ext.warningContainer else ext.positiveContainer
                val parsedTeams = splitMatchTitleTeams(matchTitle)
                val repIdx = state.savedReports.indexOfFirst { it.second.generatedAtUtc == report.generatedAtUtc }.coerceAtLeast(0)
                GoalBinCard(
                    modifier = Modifier
                        .animateItem()
                        .goalBinAnimatedEntry(index = repIdx, triggerKey = "rep_${report.generatedAtUtc}_${lang.code}"),
                    accentBorderColor = badgeAccent.copy(alpha = 0.35f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (parsedTeams != null) {
                                    val (hLogo, aLogo) = findTeamLogos(state.fixtures, null, parsedTeams.first, parsedTeams.second)
                                    TeamLogoPair(parsedTeams.first, hLogo, parsedTeams.second, aLogo, sizeDp = 22)
                                }
                                Text(
                                    matchTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                StatusPill(
                                    text = shownRec,
                                    containerColor = badgeBg,
                                    contentColor = badgeAccent
                                )
                                if (isTranslated) {
                                    StatusPill(s.aiTranslatedBadge, ext.modelContainer, ext.modelAccent)
                                }
                            }
                        }
                        IconButton(onClick = {
                            val pdf = ExportUtils.exportReportPdf(
                                context,
                                "report_${matchTitle.hashCode()}",
                                matchTitle,
                                "${report.modelUsed} · ${lang.code.uppercase()}",
                                listOf(
                                    s.pdfSummary to listOf(shownSum),
                                    s.pdfTactical to listOf(report.tacticalAnalysis),
                                    s.pdfConclusion to listOf(report.conclusion)
                                )
                            )
                            ExportUtils.shareFile(context, pdf, "application/pdf", s.exportPdf)
                        }) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = s.exportPdf, tint = ext.modelAccent)
                        }
                    }
                    if (shownSum.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = shownSum,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // User-Tracked Pre-Match Bets Log (removable before kickoff)
        item {
            ReportsSectionHeader(s.userTrackedLog, ext.positive)
        }

        if (state.predictions.isEmpty()) {
            item {
                EmptyAnalyticsState(title = s.immutableLog, body = s.noPredictionsYet)
            }
        } else {
            items(state.predictions, key = { it.id }) { pred ->
                val (badgeLabel, bg, fg) = settlementStyle(pred.settlement, s, ext)
                val canDelete = pred.settlement == SelectionSettlement.PENDING && pred.kickoffUtc > now
                val mLoc = DynamicTextLocalizer.marketName(pred.marketKey, pred.marketName, s)
                val sLoc = DynamicTextLocalizer.selectionLabel(pred.marketKey, pred.selectionKey, pred.selectionLabel, s)

                val predIdx = state.predictions.indexOf(pred).coerceAtLeast(0)
                val (hLogo, aLogo) = findTeamLogos(state.fixtures, pred.fixtureId, pred.homeTeam, pred.awayTeam)
                GoalBinCard(
                    modifier = Modifier
                        .animateItem()
                        .goalBinAnimatedEntry(index = predIdx, triggerKey = "pred_${pred.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TeamLogoPair(pred.homeTeam, hLogo, pred.awayTeam, aLogo, sizeDp = 24)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${pred.homeTeam} ${s.vsLabel} ${pred.awayTeam}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${pred.leagueName} · $mLoc",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StatusPill(badgeLabel, bg, fg)
                            if (canDelete) {
                                IconButton(
                                    onClick = { onRequestDeletePrediction(pred.id) },
                                    modifier = Modifier.testTag("delete_pred_${pred.id}")
                                ) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = s.removeBet,
                                        tint = ext.danger,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    if (pred.kickoffUtc > 0L) {
                        val predStatus = if (pred.settlement == SelectionSettlement.PENDING && pred.kickoffUtc > now) {
                            MatchStatus.SCHEDULED
                        } else {
                            MatchStatus.FINISHED
                        }
                        KickoffCountdownBadge(
                            kickoffUtc = pred.kickoffUtc,
                            status = predStatus,
                            language = lang,
                            compact = false
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(sLoc, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = ext.positive)
                        Text(
                            "${LocalizedFormatter.formatPercent(pred.originalProbability * 100, lang)} · ${s.fairShort} ${LocalizedFormatter.formatDecimal(pred.fairOdds, lang)}",
                            style = MaterialTheme.typography.labelMedium.merge(TabularNumberStyle)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    DualConfidenceMeters(pred.predictionConfidence, pred.dataConfidence, lang)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${pred.modelVersion} · ${pred.dataSources}", style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                        if (!canDelete) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = ext.textMuted, modifier = Modifier.size(13.dp))
                                Text(s.evtLockedPreMatch, style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(92.dp)) }
    }
}

@Composable
private fun TrackedSlipsTabContent(
    slips: List<BettingSlip>,
    state: MainUiState,
    s: AppStrings,
    onRequestUntrackSlip: (String) -> Unit
) {
    val ext = GoalBinThemeDefaults.colors
    val lang = state.settings.language
    val oddsFormat = state.settings.oddsFormat
    val now = System.currentTimeMillis()

    val slipOutcomes = slips.map { slip ->
        val legs = slip.selections
        when {
            legs.isEmpty() -> SelectionSettlement.PENDING
            legs.any { it.settlement == SelectionSettlement.LOST } -> SelectionSettlement.LOST
            legs.any { it.settlement == SelectionSettlement.PENDING } -> SelectionSettlement.PENDING
            legs.all { it.settlement == SelectionSettlement.VOID } -> SelectionSettlement.VOID
            else -> SelectionSettlement.WON
        }
    }
    val wonCount = slipOutcomes.count { it == SelectionSettlement.WON }
    val lostCount = slipOutcomes.count { it == SelectionSettlement.LOST }
    val pendingCount = slipOutcomes.count { it == SelectionSettlement.PENDING }
    val settledCount = wonCount + lostCount
    val hitRate = if (settledCount > 0) (wonCount * 100.0 / settledCount) else 0.0
    val avgOdds = slips.mapNotNull { it.combinedOdds }.takeIf { it.isNotEmpty() }?.average() ?: 0.0
    val totalPnl = slips.mapNotNull { it.simulatedProfitLoss }.sum()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // PitchIQ Hit-Rate Arc Gauge + Headline KPIs
        item {
            GoalBinCard(
                accentBorderColor = ext.positive.copy(alpha = 0.28f),
                modifier = Modifier.goalBinAnimatedEntry(index = 0, triggerKey = "slips_reports_kpi")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ReliabilityArcGauge(
                        label = s.trackedSlipsHitRate,
                        score = hitRate.roundToInt(),
                        accent = ext.positive,
                        language = lang,
                        diameter = 88.dp,
                        suffix = "%"
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InlineMetricRow(
                            label = s.trackedSlipsCount,
                            value = LocalizedFormatter.formatInt(slips.size, lang),
                            accent = ext.info
                        )
                        InlineMetricRow(
                            label = s.trackedSlipsHitRate,
                            value = LocalizedFormatter.formatPercent(hitRate, lang),
                            accent = ext.positive
                        )
                        InlineMetricRow(
                            label = s.trackedSlipsPending,
                            value = LocalizedFormatter.formatInt(pendingCount, lang),
                            accent = ext.warning
                        )
                    }
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricBox(s.slipWonCount, LocalizedFormatter.formatInt(wonCount, lang), ext.positive, Modifier.weight(1f))
                MetricBox(s.slipAvgOdds, if (avgOdds > 0) LocalizedFormatter.formatDecimal(avgOdds, lang) else "—", MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                MetricBox(s.simulatedProfitLoss, LocalizedFormatter.formatDecimal(totalPnl, lang), if (totalPnl >= 0) ext.positive else ext.danger, Modifier.weight(1f))
            }
        }

        if (slips.isEmpty()) {
            item {
                EmptyAnalyticsState(
                    title = s.noTrackedSlipsTitle,
                    body = s.noTrackedSlipsBody
                )
            }
        } else {
            items(slips, key = { it.id }) { slip ->
                val tierLabel = DynamicTextLocalizer.slipTier(slip.tier, s)
                val tierColor = when (slip.tier) {
                    SlipTier.SAFE -> ext.positive
                    SlipTier.NORMAL -> ext.info
                    SlipTier.RISKY -> ext.warning
                }
                val earliestKickoff = slip.selections.minOfOrNull { it.kickoffUtc }
                val allPending = slip.selections.all { it.settlement == SelectionSettlement.PENDING }
                val canDelete = allPending && (earliestKickoff == null || earliestKickoff > now)
                val overallOutcome = when {
                    slip.selections.isEmpty() -> SelectionSettlement.PENDING
                    slip.selections.any { it.settlement == SelectionSettlement.LOST } -> SelectionSettlement.LOST
                    slip.selections.any { it.settlement == SelectionSettlement.PENDING } -> SelectionSettlement.PENDING
                    slip.selections.all { it.settlement == SelectionSettlement.VOID } -> SelectionSettlement.VOID
                    else -> SelectionSettlement.WON
                }
                val (badgeLabel, bg, fg) = settlementStyle(overallOutcome, s, ext)

                val slipIdx = slips.indexOf(slip).coerceAtLeast(0)
                GoalBinCard(
                    modifier = Modifier
                        .animateItem()
                        .goalBinAnimatedEntry(index = slipIdx, triggerKey = "tracked_slip_${slip.id}"),
                    accentBorderColor = tierColor.copy(alpha = 0.38f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(tierLabel, tierColor.copy(alpha = 0.18f), tierColor)
                            Text(
                                slip.dateKey,
                                style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                                color = ext.textMuted
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StatusPill(badgeLabel, bg, fg)
                            if (canDelete) {
                                IconButton(
                                    onClick = { onRequestUntrackSlip(slip.id) },
                                    modifier = Modifier.testTag("delete_tracked_slip_${slip.id}")
                                ) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = s.removeSlip,
                                        tint = ext.danger,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    slip.selections.forEach { sel ->
                        val (legLabel, legBg, legFg) = settlementStyle(sel.settlement, s, ext)
                        val mLoc = DynamicTextLocalizer.marketName(sel.marketKey, sel.marketName, s)
                        val sLoc = DynamicTextLocalizer.selectionLabel(sel.marketKey, sel.selectionKey, sel.selectionLabel, s)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val (hLogo, aLogo) = findTeamLogos(state.fixtures, sel.fixtureId, sel.homeTeam, sel.awayTeam)
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TeamLogoPair(sel.homeTeam, hLogo, sel.awayTeam, aLogo, sizeDp = 22)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${sel.homeTeam} ${s.vsLabel} ${sel.awayTeam}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "$mLoc · $sLoc @ ${LocalizedFormatter.formatOdds(sel.oddsUsed, oddsFormat, lang)}",
                                        style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                                        color = ext.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            StatusPill(legLabel, legBg, legFg)
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    DashedTicketDivider(color = tierColor.copy(alpha = 0.32f))
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(s.combinedOdds, style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                            Text(
                                slip.combinedOdds?.let { LocalizedFormatter.formatDecimal(it, lang) } ?: "—",
                                style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
                                color = tierColor
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(s.combinedProb, style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                            Text(
                                slip.combinedProbability?.let { LocalizedFormatter.formatPercent(it * 100, lang) } ?: "—",
                                style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle)
                            )
                        }
                        if (slip.simulatedProfitLoss != null) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(s.simulatedProfitLoss, style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                                Text(
                                    LocalizedFormatter.formatDecimal(slip.simulatedProfitLoss, lang),
                                    style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
                                    color = if (slip.simulatedProfitLoss >= 0) ext.positive else ext.danger
                                )
                            }
                        } else if (!canDelete) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = ext.textMuted, modifier = Modifier.size(13.dp))
                                Text(s.slipLockedStarted, style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(92.dp)) }
    }
}

@Composable
private fun ReportsSectionHeader(title: String, accent: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(18.dp)
                .clip(RoundedCornerShape(50))
                .background(accent)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
        )
    }
}

@Composable
private fun InlineMetricRow(label: String, value: String, accent: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
            color = accent
        )
    }
}

@Composable
private fun settlementStyle(
    status: SelectionSettlement,
    s: AppStrings,
    ext: com.example.ui.theme.GoalBinExtendedColors
) = when (status) {
    SelectionSettlement.WON -> Triple(DynamicTextLocalizer.settlement(status, s), ext.positiveContainer, ext.positive)
    SelectionSettlement.LOST -> Triple(DynamicTextLocalizer.settlement(status, s), ext.dangerContainer, ext.danger)
    SelectionSettlement.VOID -> Triple(DynamicTextLocalizer.settlement(status, s), MaterialTheme.colorScheme.surface, ext.textMuted)
    SelectionSettlement.HALF_WON -> Triple(DynamicTextLocalizer.settlement(status, s), ext.positiveContainer, ext.positive)
    SelectionSettlement.HALF_LOST -> Triple(DynamicTextLocalizer.settlement(status, s), ext.warningContainer, ext.warning)
    SelectionSettlement.PENDING -> Triple(DynamicTextLocalizer.settlement(status, s), ext.infoContainer, ext.info)
}

@Composable
private fun MetricBox(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    GoalBinCard(modifier = modifier) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Text(
            value,
            style = MaterialTheme.typography.titleLarge.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
            color = accent
        )
    }
}
