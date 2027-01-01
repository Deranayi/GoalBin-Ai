package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.export.ExportUtils
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.core.i18n.DynamicTextLocalizer
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.LocalizedFormatter
import com.example.core.i18n.OddsFormat
import com.example.domain.model.AiMarketPrediction
import com.example.domain.model.AiReportOutput
import com.example.domain.model.EvaluatedMarket
import com.example.domain.model.MarketCategory
import com.example.domain.model.MatchAnalysis
import com.example.domain.model.MatchStatus
import com.example.ui.AiReportUiState
import com.example.ui.FifteenMarketUiState
import com.example.ui.components.DataProvenanceChecklistCard
import com.example.ui.components.FormPills
import com.example.ui.components.GoalBinCard
import com.example.ui.components.KickoffCountdownBadge
import com.example.ui.components.LivePulseBadge
import com.example.ui.components.OddsMovementChart
import com.example.ui.components.PitchTacticalLinesOverlay
import com.example.ui.components.ProbabilityTriBar
import com.example.ui.components.ReliabilityArcGauge
import com.example.ui.components.RiskBadge
import com.example.ui.components.ScorelineGrid
import com.example.ui.components.SmartEvCalculatorCard
import com.example.ui.components.StatusPill
import com.example.ui.components.TeamBadge
import com.example.ui.components.ThreeTierRecommendationsCard
import com.example.ui.theme.GoalBinThemeDefaults
import com.example.ui.theme.TabularNumberStyle
import com.example.ui.theme.goalBinAnimatedEntry

@Composable
fun MatchDetailScreen(
    analysis: MatchAnalysis,
    isLoadingDetail: Boolean,
    aiReportState: AiReportUiState,
    fifteenMarketState: FifteenMarketUiState = FifteenMarketUiState.Idle,
    language: AppLanguage,
    oddsFormat: OddsFormat,
    defaultStakeUnit: Double = 10.0,
    translatedTexts: Map<String, String> = emptyMap(),
    isTranslating: Boolean = false,
    isTranslatingReport: Boolean = false,
    trackedPredictionKeys: Set<String> = emptySet(),
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onGenerateAiReport: () -> Unit,
    onGenerate15Markets: () -> Unit = {},
    onTranslateAiReport: () -> Unit = {},
    onTranslate15Markets: () -> Unit = {},
    onTrackMarket: (EvaluatedMarket) -> Unit = {},
    onRemoveTrackedMarket: (String) -> Unit = {},
    onViewLeagueStandings: (String, Set<String>) -> Unit = { _, _ -> }
) {
    BackHandler(onBack = onBack)
    val s = LocalAppStrings.current
    val ext = GoalBinThemeDefaults.colors
    val context = LocalContext.current
    val f = analysis.fixture
    val canEditBets = f.status == MatchStatus.SCHEDULED && f.kickoffUtc > System.currentTimeMillis()

    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedCategory by remember { mutableStateOf<MarketCategory?>(null) }
    val tabs = listOf(s.tabOverview, s.tabStats, s.tabMarkets, s.tabTactical, s.tabLineups, s.tabAiReport)

    Column(modifier = Modifier.fillMaxSize()) {
        // Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_btn")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = s.back)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(f.leagueName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${s.source}: ${f.sourceProvider}", style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
            }
            IconButton(
                onClick = {
                    val reportSections = buildPdfSections(analysis, (aiReportState as? AiReportUiState.Success)?.report, s)
                    val file = ExportUtils.exportReportPdf(
                        context = context,
                        fileName = "goalbin_${f.homeTeam.shortName}_${f.awayTeam.shortName}",
                        title = "${f.homeTeam.name} ${s.vsLabel} ${f.awayTeam.name}",
                        subtitle = "${f.leagueName} · ${f.sourceProvider}",
                        sections = reportSections
                    )
                    ExportUtils.shareFile(context, file, "application/pdf", s.exportPdf)
                },
                modifier = Modifier.testTag("detail_export_pdf_btn")
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = s.exportPdf, tint = ext.positive)
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (f.isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                    contentDescription = s.favorites,
                    tint = if (f.isFavorite) ext.warning else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // PitchIQ Tactical Scoreboard Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.surfaceContainerHigh,
                            MaterialTheme.colorScheme.surfaceVariant
                        )
                    )
                )
                .border(1.dp, ext.positive.copy(alpha = 0.25f), RoundedCornerShape(22.dp))
        ) {
            PitchTacticalLinesOverlay(
                modifier = Modifier.matchParentSize(),
                lineColor = ext.positive.copy(alpha = 0.14f)
            )
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TeamBadge(f.homeTeam.name, f.homeTeam.logoUrl, 44)
                        Text(f.homeTeam.name, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center, maxLines = 2)
                        FormPills(f.homeTeam.form)
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        when (f.status) {
                            MatchStatus.LIVE -> LivePulseBadge(f.clockDisplay ?: s.live)
                            MatchStatus.HALFTIME -> StatusPill(s.halftime, ext.warningContainer, ext.warning)
                            MatchStatus.FINISHED -> StatusPill(s.fullTime, MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.onSurfaceVariant)
                            else -> StatusPill(LocalizedFormatter.formatLocalTime(f.kickoffUtc, language), ext.positiveContainer, ext.positive)
                        }
                        if (f.homeScore != null && f.awayScore != null) {
                            Text(
                                text = "${LocalizedFormatter.formatInt(f.homeScore, language)} : ${LocalizedFormatter.formatInt(f.awayScore, language)}",
                                style = MaterialTheme.typography.displayLarge.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold)
                            )
                        } else {
                            Text(
                                text = s.vsLabel,
                                style = MaterialTheme.typography.headlineSmall,
                                color = ext.textMuted
                            )
                        }
                        StatusPill(
                            text = "${s.evtXg}: ${LocalizedFormatter.formatDecimal(analysis.expectedHomeGoals, language)} - ${LocalizedFormatter.formatDecimal(analysis.expectedAwayGoals, language)}",
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            contentColor = ext.positive
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TeamBadge(f.awayTeam.name, f.awayTeam.logoUrl, 44)
                        Text(f.awayTeam.name, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center, maxLines = 2)
                        FormPills(f.awayTeam.form)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    KickoffCountdownBadge(
                        kickoffUtc = f.kickoffUtc,
                        status = f.status,
                        language = language,
                        compact = true
                    )
                }
                if (isLoadingDetail) {
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(2.dp).clip(RoundedCornerShape(50)),
                        color = ext.positive
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Surface(
                        onClick = {
                            onViewLeagueStandings(
                                f.leagueSlug,
                                setOf(f.homeTeam.name, f.awayTeam.name)
                            )
                        },
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                        border = BorderStroke(1.dp, ext.positive.copy(alpha = 0.35f)),
                        modifier = Modifier.testTag("detail_view_standings_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.EmojiEvents,
                                contentDescription = s.standings.viewStandings,
                                tint = ext.positive,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${f.leagueName} · ${s.standings.title}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = ext.positive,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // PitchIQ Pill-Style Scrollable Tabs
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(tabs) { idx, title ->
                val isSelected = selectedTab == idx
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isSelected) ext.positive else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, if (isSelected) ext.positive else ext.border),
                    modifier = Modifier
                        .testTag("detail_tab_$idx")
                        .clip(RoundedCornerShape(50))
                        .clickable { selectedTab = idx }
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium),
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                // 0: OVERVIEW
                0 -> {
                    item {
                        GoalBinCard(accentBorderColor = ext.positive.copy(alpha = 0.25f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ReliabilityArcGauge(
                                    label = s.predictionConfidence,
                                    score = analysis.predictionConfidence,
                                    accent = ext.positive,
                                    language = language,
                                    modifier = Modifier.weight(1f)
                                )
                                ReliabilityArcGauge(
                                    label = s.dataConfidence,
                                    score = analysis.dataConfidence,
                                    accent = if (analysis.dataConfidence >= 65) ext.info else ext.warning,
                                    language = language,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                StatusPill(
                                    "${s.uncertainty}: σ=${LocalizedFormatter.formatDecimal(analysis.modelUncertainty, language)}",
                                    MaterialTheme.colorScheme.surface,
                                    ext.textMuted
                                )
                                StatusPill(
                                    "${s.sampleSize}: ${LocalizedFormatter.formatInt(analysis.sampleSizeMatches, language)} ${s.evtMatches}",
                                    MaterialTheme.colorScheme.surface,
                                    ext.textMuted
                                )
                            }
                        }
                    }
                    item {
                        GoalBinCard {
                            Text(s.mktResult, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(10.dp))
                            ProbabilityTriBar(analysis.homeWinProb, analysis.drawProb, analysis.awayWinProb, language)
                            Spacer(Modifier.height(12.dp))
                            Text(s.likelyScorelines, style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(8.dp))
                            ScorelineGrid(analysis.likelyScorelines, language)
                        }
                    }
                    item {
                        ThreeTierRecommendationsCard(
                            analysis = analysis,
                            language = language,
                            oddsFormat = oddsFormat,
                            trackedPredictionKeys = trackedPredictionKeys,
                            canEdit = canEditBets,
                            onTrackMarket = onTrackMarket,
                            onRemoveTrackedMarket = onRemoveTrackedMarket
                        )
                    }
                    analysis.bestStatisticalPick?.let { pick ->
                        item {
                            val key = "${f.id}_${pick.marketKey}_${pick.selectionKey}"
                            val predId = "pred_$key"
                            HighlightPickCard(
                                title = s.bestStatisticalPick,
                                market = pick,
                                language = language,
                                oddsFormat = oddsFormat,
                                accent = ext.positive,
                                homeShort = f.homeTeam.shortName,
                                awayShort = f.awayTeam.shortName,
                                isTracked = trackedPredictionKeys.contains(key),
                                canEdit = canEditBets,
                                onTrack = { onTrackMarket(pick) },
                                onRemove = { onRemoveTrackedMarket(predId) }
                            )
                        }
                    }
                    analysis.bestValuePick?.let { pick ->
                        item {
                            val key = "${f.id}_${pick.marketKey}_${pick.selectionKey}"
                            val predId = "pred_$key"
                            HighlightPickCard(
                                title = s.bestValuePick,
                                market = pick,
                                language = language,
                                oddsFormat = oddsFormat,
                                accent = ext.info,
                                homeShort = f.homeTeam.shortName,
                                awayShort = f.awayTeam.shortName,
                                isTracked = trackedPredictionKeys.contains(key),
                                canEdit = canEditBets,
                                onTrack = { onTrackMarket(pick) },
                                onRemove = { onRemoveTrackedMarket(predId) }
                            )
                        }
                    }
                    if (analysis.dataCoverageNotes.isNotEmpty()) {
                        item {
                            GoalBinCard {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.WarningAmber, contentDescription = null, tint = ext.warning, modifier = Modifier.size(18.dp))
                                    Text(s.reliability, style = MaterialTheme.typography.titleSmall, color = ext.warning)
                                }
                                Spacer(Modifier.height(6.dp))
                                analysis.dataCoverageNotes.forEach { note ->
                                    Text("• ${DynamicTextLocalizer.coverageNote(note, s)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    item {
                        DataProvenanceChecklistCard(
                            analysis = analysis,
                            language = language
                        )
                    }
                }

                // 1: STATS & H2H + LIVE EVENTS
                1 -> {
                    item {
                        GoalBinCard {
                            Text(s.verifiedStat, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(10.dp))
                            val hs = analysis.homeStats
                            val aws = analysis.awayStats
                            if (hs == null || aws == null) {
                                Text(s.dataUnavailable, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                StatCompareRow(s.evtPossession, hs.possession?.toInt(), aws.possession?.toInt(), "%")
                                StatCompareRow(s.evtShots, hs.shots, aws.shots)
                                StatCompareRow(s.evtShotsOnTarget, hs.shotsOnTarget, aws.shotsOnTarget)
                                StatCompareRow(s.evtCorners, hs.corners, aws.corners)
                                StatCompareRow(s.evtYellowCards, hs.yellowCards, aws.yellowCards)
                                StatCompareRow(s.evtRedCards, hs.redCards, aws.redCards)
                                StatCompareRow(s.evtFouls, hs.fouls, aws.fouls)
                                StatCompareRow(s.evtOffsides, hs.offsides, aws.offsides)
                            }
                        }
                    }
                    if (analysis.events.isNotEmpty()) {
                        item {
                            GoalBinCard {
                                Text(s.liveNow, style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(8.dp))
                                analysis.events.forEach { ev ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        StatusPill(ev.minute, ext.infoContainer, ext.info)
                                        Text(
                                            ev.playerName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(DynamicTextLocalizer.eventType(ev.type, s), style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        val trH2h = if (language != AppLanguage.ENGLISH) translatedTexts["h2h_${f.id}"] else null
                        GoalBinCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(s.headToHead, style = MaterialTheme.typography.titleMedium)
                                if (trH2h != null) {
                                    StatusPill(s.aiTranslatedBadge, ext.modelContainer, ext.modelAccent)
                                } else if (isTranslating && language != AppLanguage.ENGLISH && !analysis.h2hSummary.isNullOrBlank()) {
                                    StatusPill(s.translatingWithAi, ext.modelContainer, ext.modelAccent)
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                trH2h ?: analysis.h2hSummary ?: s.dataUnavailable,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // 2: MARKETS SCANNER + SMART EV ENGINE + ODDS MOVEMENT
                2 -> {
                    item {
                        SmartEvCalculatorCard(
                            markets = analysis.markets,
                            defaultStakeUnit = defaultStakeUnit,
                            language = language
                        )
                    }
                    item {
                        GoalBinCard {
                            Text(s.oddsMovement, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            if (analysis.oddsMovement.isEmpty()) {
                                Text(s.oddsHistoryUnavailable, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                analysis.oddsMovement.take(2).forEach { mv ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("${mv.marketKey} · ${mv.selectionKey}", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${LocalizedFormatter.formatDecimal(mv.openingOdds, language)} → ${LocalizedFormatter.formatDecimal(mv.currentOdds, language)} (${LocalizedFormatter.formatSignedPercent(mv.movementPercent, language)})",
                                            style = MaterialTheme.typography.labelMedium.merge(TabularNumberStyle),
                                            color = if (mv.isSharpMove) ext.warning else ext.positive
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    OddsMovementChart(mv)
                                    Spacer(Modifier.height(10.dp))
                                }
                            }
                        }
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(selected = selectedCategory == null, onClick = { selectedCategory = null }, label = { Text(s.all) })
                            }
                            val shotsLabel = when (language) {
                                AppLanguage.PERSIAN -> "شوت‌ها"
                                AppLanguage.SORANI -> "شوتەکان"
                                AppLanguage.ENGLISH -> "Shots"
                            }
                            val specialsLabel = when (language) {
                                AppLanguage.PERSIAN -> "ویژه"
                                AppLanguage.SORANI -> "تایبەت"
                                AppLanguage.ENGLISH -> "Specials"
                            }
                            val cats = listOf(
                                MarketCategory.RESULT to s.mktResult,
                                MarketCategory.GOALS to s.mktGoals,
                                MarketCategory.BTTS to s.mktBtts,
                                MarketCategory.CORNERS to s.mktCorners,
                                MarketCategory.CARDS to s.mktCards,
                                MarketCategory.SHOTS to shotsLabel,
                                MarketCategory.SPECIALS to specialsLabel,
                                MarketCategory.OTHER to s.mktOther
                            )
                            items(cats) { (cat, label) ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                    val shownMarkets = analysis.markets.filter { selectedCategory == null || it.category == selectedCategory }
                    items(shownMarkets, key = { "${it.marketKey}_${it.selectionKey}" }) { m ->
                        val key = "${f.id}_${m.marketKey}_${m.selectionKey}"
                        val predId = "pred_$key"
                        MarketEvaluationCard(
                            m = m,
                            language = language,
                            oddsFormat = oddsFormat,
                            homeShort = f.homeTeam.shortName,
                            awayShort = f.awayTeam.shortName,
                            isTracked = trackedPredictionKeys.contains(key),
                            canEdit = canEditBets,
                            onTrack = { onTrackMarket(m) },
                            onRemove = { onRemoveTrackedMarket(predId) }
                        )
                    }
                    if (analysis.rejectedMarkets.isNotEmpty()) {
                        item {
                            GoalBinCard {
                                Text(s.evtRejectedMarkets, style = MaterialTheme.typography.titleSmall, color = ext.danger)
                                Spacer(Modifier.height(6.dp))
                                analysis.rejectedMarkets.forEachIndexed { idx, (m, reason) ->
                                    val mLoc = DynamicTextLocalizer.marketName(m.marketKey, m.marketName, s)
                                    val sLoc = DynamicTextLocalizer.selectionLabel(m.marketKey, m.selectionKey, m.selectionLabel, s, f.homeTeam.shortName, f.awayTeam.shortName)
                                    val trReason = translatedTexts["rej_${f.id}_$idx"] ?: DynamicTextLocalizer.rejectedReason(reason, s)
                                    Text("• $mLoc ($sLoc): $trReason", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f))
                                }
                            }
                        }
                    }
                }

                // 3: TACTICAL & MODELS
                3 -> {
                    item {
                        GoalBinCard {
                            Text(s.tabTactical, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(10.dp))
                            KeyValueRow(s.homeElo, LocalizedFormatter.formatInt(analysis.homeElo.toInt(), language))
                            KeyValueRow(s.awayElo, LocalizedFormatter.formatInt(analysis.awayElo.toInt(), language))
                            KeyValueRow("${s.xgAnalysis} (${s.modeledEstimate})", "${LocalizedFormatter.formatDecimal(analysis.expectedHomeGoals, language)} – ${LocalizedFormatter.formatDecimal(analysis.expectedAwayGoals, language)}")
                            KeyValueRow("${s.cornersAnalysis} (${s.modeledEstimate})", analysis.expectedTotalCorners?.let { LocalizedFormatter.formatDecimal(it, language) } ?: s.dataUnavailable)
                            KeyValueRow("${s.cardsAnalysis} (${s.modeledEstimate})", analysis.expectedTotalCards?.let { LocalizedFormatter.formatDecimal(it, language) } ?: s.dataUnavailable)
                            KeyValueRow(s.uncertainty, "σ = ${LocalizedFormatter.formatDecimal(analysis.modelUncertainty, language)}")
                        }
                    }
                }

                // 4: LINEUPS & INJURIES
                4 -> {
                    item {
                        GoalBinCard {
                            Text(s.expectedLineups, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            val lineup = analysis.lineup
                            if (lineup == null) {
                                Text(s.dataUnavailable, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                if (!lineup.homeFormation.isNullOrBlank() || !lineup.awayFormation.isNullOrBlank()) {
                                    Text("${s.formationsLabel}: ${lineup.homeFormation ?: "?"} ${s.vsLabel} ${lineup.awayFormation ?: "?"}", style = MaterialTheme.typography.titleSmall, color = ext.positive)
                                    Spacer(Modifier.height(8.dp))
                                }
                                Text(f.homeTeam.name, style = MaterialTheme.typography.titleSmall)
                                lineup.homePlayers.filter { it.isStarter }.take(11).forEach { p ->
                                    Text("• #${p.number ?: "-"} ${p.name} (${p.position ?: ""})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(f.awayTeam.name, style = MaterialTheme.typography.titleSmall)
                                lineup.awayPlayers.filter { it.isStarter }.take(11).forEach { p ->
                                    Text("• #${p.number ?: "-"} ${p.name} (${p.position ?: ""})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    item {
                        GoalBinCard {
                            Text(s.injuriesSuspensions, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(6.dp))
                            if (analysis.absences.isEmpty()) {
                                Text(s.dataUnavailable, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                analysis.absences.forEach { a ->
                                    Text("• ${a.name} — ${a.status} (${a.impactLevel})", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }

                // 5: AI REPORT (GEMINI)
                5 -> {
                    item {
                        GoalBinCard {
                            Text(s.aiReportNotice, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = onGenerateAiReport,
                                enabled = aiReportState !is AiReportUiState.Loading,
                                modifier = Modifier.fillMaxWidth().testTag("generate_ai_report_btn")
                            ) {
                                if (aiReportState is AiReportUiState.Loading) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                    Spacer(Modifier.size(8.dp))
                                    Text(s.generatingAiReport)
                                } else {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(8.dp))
                                    Text(s.generateAiReport)
                                }
                            }
                        }
                    }
                    when (aiReportState) {
                        is AiReportUiState.Error -> item {
                            GoalBinCard {
                                Text(s.geminiUnavailableFallback, style = MaterialTheme.typography.titleSmall, color = ext.warning)
                                Spacer(Modifier.height(4.dp))
                                Text(aiReportState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        is AiReportUiState.Success -> {
                            val r = aiReportState.report
                            item {
                                GoalBinCard(
                                    modifier = Modifier.goalBinAnimatedEntry(index = 0, triggerKey = "ai_rep_main_${r.generatedAtUtc}_${r.languageCode}")
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        StatusPill(r.modelUsed, ext.modelContainer, ext.modelAccent)
                                        IconButton(
                                            onClick = onTranslateAiReport,
                                            enabled = !isTranslatingReport,
                                            modifier = Modifier.testTag("translate_ai_report_btn")
                                        ) {
                                            if (isTranslatingReport) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(18.dp),
                                                    strokeWidth = 2.dp,
                                                    color = ext.modelAccent
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Default.Translate,
                                                    contentDescription = s.extras.translateAllBtn,
                                                    tint = ext.modelAccent
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(r.recommendation, style = MaterialTheme.typography.titleMedium, color = ext.positive)
                                    Spacer(Modifier.height(8.dp))
                                    Text(r.summary, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                            item {
                                GoalBinCard(
                                    modifier = Modifier.goalBinAnimatedEntry(index = 1, triggerKey = "ai_rep_tac_${r.generatedAtUtc}_${r.languageCode}")
                                ) {
                                    Text(s.tabTactical, style = MaterialTheme.typography.titleSmall, color = ext.info)
                                    Spacer(Modifier.height(4.dp))
                                    Text(r.tacticalAnalysis, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                            item {
                                GoalBinCard(
                                    modifier = Modifier.goalBinAnimatedEntry(index = 2, triggerKey = "ai_rep_fac_${r.generatedAtUtc}_${r.languageCode}")
                                ) {
                                    Text(s.supportingFactors, style = MaterialTheme.typography.titleSmall, color = ext.positive)
                                    r.supportingArguments.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                                    Spacer(Modifier.height(8.dp))
                                    Text(s.counterArguments, style = MaterialTheme.typography.titleSmall, color = ext.danger)
                                    r.counterArguments.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                                }
                            }
                            item {
                                GoalBinCard(
                                    modifier = Modifier.goalBinAnimatedEntry(index = 3, triggerKey = "ai_rep_conc_${r.generatedAtUtc}_${r.languageCode}")
                                ) {
                                    Text(s.marketsToAvoid, style = MaterialTheme.typography.titleSmall, color = ext.warning)
                                    r.marketsToAvoid.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                                    Spacer(Modifier.height(8.dp))
                                    Text(r.conclusion, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                        else -> Unit
                    }

                    // 15-Market Structured Gemini Analysis
                    item {
                        GoalBinCard(accentBorderColor = ext.modelAccent.copy(alpha = 0.35f)) {
                            Text(
                                text = s.extras.fifteenMarketsTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = s.extras.fifteenMarketsSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.textMuted
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = onGenerate15Markets,
                                enabled = fifteenMarketState !is FifteenMarketUiState.Loading,
                                border = BorderStroke(1.dp, ext.modelAccent.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth().testTag("generate_15_markets_btn")
                            ) {
                                if (fifteenMarketState is FifteenMarketUiState.Loading) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = ext.modelAccent)
                                    Spacer(Modifier.size(8.dp))
                                    Text(s.extras.generating15Markets, color = ext.modelAccent)
                                } else {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp), tint = ext.modelAccent)
                                    Spacer(Modifier.size(8.dp))
                                    Text(s.extras.generate15Markets, color = ext.modelAccent)
                                }
                            }
                        }
                    }

                    when (fifteenMarketState) {
                        is FifteenMarketUiState.Error -> item {
                            GoalBinCard(accentBorderColor = ext.warning.copy(alpha = 0.4f)) {
                                Text(s.extras.fifteenMarketsError, style = MaterialTheme.typography.titleSmall, color = ext.warning)
                                Spacer(Modifier.height(4.dp))
                                Text(fifteenMarketState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        is FifteenMarketUiState.Success -> {
                            val out = fifteenMarketState.output
                            if (out.overview.isNotBlank() || out.markets.isNotEmpty()) {
                                item {
                                    GoalBinCard(
                                        modifier = Modifier.goalBinAnimatedEntry(index = 0, triggerKey = "f15_ov_${out.generatedAtUtc}_${out.languageCode}")
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            StatusPill(out.modelUsed, ext.modelContainer, ext.modelAccent)
                                            IconButton(
                                                onClick = onTranslate15Markets,
                                                enabled = !isTranslatingReport,
                                                modifier = Modifier.testTag("translate_15_markets_btn")
                                            ) {
                                                if (isTranslatingReport) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.size(18.dp),
                                                        strokeWidth = 2.dp,
                                                        color = ext.modelAccent
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Default.Translate,
                                                        contentDescription = s.extras.translateAllBtn,
                                                        tint = ext.modelAccent
                                                    )
                                                }
                                            }
                                        }
                                        if (out.overview.isNotBlank()) {
                                            Spacer(Modifier.height(6.dp))
                                            Text(out.overview, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f))
                                        }
                                    }
                                }
                            }
                            itemsIndexed(out.markets) { idx, mp ->
                                Box(modifier = Modifier.goalBinAnimatedEntry(index = idx, triggerKey = "f15_m_${idx}_${out.languageCode}")) {
                                    FifteenMarketPredictionCard(index = idx + 1, item = mp, language = language)
                                }
                            }
                        }
                        else -> Unit
                    }
                }
            }
            item { Spacer(Modifier.height(80.dp)) }
        }
    }
}

@Composable
private fun HighlightPickCard(
    title: String,
    market: EvaluatedMarket,
    language: AppLanguage,
    oddsFormat: OddsFormat,
    accent: androidx.compose.ui.graphics.Color,
    homeShort: String,
    awayShort: String,
    isTracked: Boolean,
    canEdit: Boolean,
    onTrack: () -> Unit,
    onRemove: () -> Unit
) {
    val s = LocalAppStrings.current
    val ext = GoalBinThemeDefaults.colors
    val mLoc = DynamicTextLocalizer.marketName(market.marketKey, market.marketName, s)
    val sLoc = DynamicTextLocalizer.selectionLabel(market.marketKey, market.selectionKey, market.selectionLabel, s, homeShort, awayShort)
    GoalBinCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = accent)
            RiskBadge(market.riskLevel)
        }
        Spacer(Modifier.height(6.dp))
        Text("$mLoc · $sLoc", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("${s.estProb}: ${LocalizedFormatter.formatPercent(market.estimatedProbability * 100, language)}", style = MaterialTheme.typography.bodySmall.merge(TabularNumberStyle))
            Text("${s.fairOdds}: ${LocalizedFormatter.formatOdds(market.fairOdds, oddsFormat, language)}", style = MaterialTheme.typography.bodySmall.merge(TabularNumberStyle))
            Text("${s.valueScore}: ${LocalizedFormatter.formatInt(market.valueScore, language)}", style = MaterialTheme.typography.bodySmall.merge(TabularNumberStyle), color = accent)
        }
        Spacer(Modifier.height(10.dp))
        TrackBetActionRow(
            isTracked = isTracked,
            canEdit = canEdit,
            tagSuffix = "highlight_${market.marketKey}_${market.selectionKey}",
            onTrack = onTrack,
            onRemove = onRemove
        )
    }
}

@Composable
private fun MarketEvaluationCard(
    m: EvaluatedMarket,
    language: AppLanguage,
    oddsFormat: OddsFormat,
    homeShort: String,
    awayShort: String,
    isTracked: Boolean,
    canEdit: Boolean,
    onTrack: () -> Unit,
    onRemove: () -> Unit
) {
    val s = LocalAppStrings.current
    val ext = GoalBinThemeDefaults.colors
    val mLoc = DynamicTextLocalizer.marketName(m.marketKey, m.marketName, s)
    val sLoc = DynamicTextLocalizer.selectionLabel(m.marketKey, m.selectionKey, m.selectionLabel, s, homeShort, awayShort)
    GoalBinCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(mLoc, style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                Text(sLoc, style = MaterialTheme.typography.titleSmall, color = if (m.isRecommended) ext.positive else MaterialTheme.colorScheme.onSurface)
            }
            RiskBadge(m.riskLevel)
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            MetricMini(s.estProb, LocalizedFormatter.formatPercent(m.estimatedProbability * 100, language))
            MetricMini(s.fairOdds, LocalizedFormatter.formatOdds(m.fairOdds, oddsFormat, language))
            MetricMini(s.bookmakerOdds, LocalizedFormatter.formatOdds(m.bookmakerOdds, oddsFormat, language))
            MetricMini(s.expectedValue, m.expectedValue?.let { LocalizedFormatter.formatSignedPercent(it * 100, language) } ?: "—")
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (m.isModeledOnly) {
                StatusPill(s.modeledEstimate, ext.modelContainer, ext.modelAccent)
            } else {
                Spacer(Modifier.size(1.dp))
            }
            TrackBetCompactAction(
                isTracked = isTracked,
                canEdit = canEdit,
                tagSuffix = "${m.marketKey}_${m.selectionKey}",
                onTrack = onTrack,
                onRemove = onRemove
            )
        }
    }
}

@Composable
private fun TrackBetActionRow(
    isTracked: Boolean,
    canEdit: Boolean,
    tagSuffix: String,
    onTrack: () -> Unit,
    onRemove: () -> Unit
) {
    val s = LocalAppStrings.current
    val ext = GoalBinThemeDefaults.colors
    when {
        isTracked && canEdit -> OutlinedButton(
            onClick = onRemove,
            border = BorderStroke(1.dp, ext.danger.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth().testTag("remove_bet_$tagSuffix")
        ) {
            Icon(
                imageVector = Icons.Default.RemoveCircleOutline,
                contentDescription = s.removeBet,
                modifier = Modifier.size(20.dp),
                tint = ext.danger
            )
        }
        isTracked && !canEdit -> StatusPill(s.evtLockedPreMatch, ext.infoContainer, ext.info)
        canEdit -> Button(
            onClick = onTrack,
            modifier = Modifier.fillMaxWidth().testTag("track_bet_$tagSuffix")
        ) {
            Icon(Icons.Default.AddCircleOutline, contentDescription = s.trackBet, modifier = Modifier.size(20.dp))
        }
        else -> Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(14.dp), tint = ext.textMuted)
            Text(s.evtLockedPreMatch, style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
        }
    }
}

@Composable
private fun TrackBetCompactAction(
    isTracked: Boolean,
    canEdit: Boolean,
    tagSuffix: String,
    onTrack: () -> Unit,
    onRemove: () -> Unit
) {
    val s = LocalAppStrings.current
    val ext = GoalBinThemeDefaults.colors
    when {
        isTracked && canEdit -> IconButton(
            onClick = onRemove,
            modifier = Modifier.testTag("remove_mkt_$tagSuffix")
        ) {
            Icon(
                imageVector = Icons.Default.RemoveCircleOutline,
                contentDescription = s.removeBet,
                tint = ext.danger,
                modifier = Modifier.size(24.dp)
            )
        }
        isTracked && !canEdit -> StatusPill(s.betTracked, ext.positiveContainer, ext.positive)
        canEdit -> IconButton(
            onClick = onTrack,
            modifier = Modifier.testTag("track_mkt_$tagSuffix")
        ) {
            Icon(
                imageVector = Icons.Default.AddCircleOutline,
                contentDescription = s.trackBet,
                tint = ext.positive,
                modifier = Modifier.size(24.dp)
            )
        }
        else -> Icon(Icons.Default.Lock, contentDescription = s.evtLockedPreMatch, modifier = Modifier.size(16.dp), tint = ext.textMuted)
    }
}

@Composable
private fun MetricMini(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelLarge.merge(TabularNumberStyle), fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun StatCompareRow(label: String, home: Int?, away: Int?, suffix: String = "") {
    val ext = GoalBinThemeDefaults.colors
    if (home == null && away == null) return
    val hVal = home ?: 0
    val aVal = away ?: 0
    val total = (hVal + aVal).coerceAtLeast(1).toFloat()
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("$hVal$suffix", style = MaterialTheme.typography.labelMedium.merge(TabularNumberStyle), color = ext.positive)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("$aVal$suffix", style = MaterialTheme.typography.labelMedium.merge(TabularNumberStyle), color = ext.info)
        }
        Row(modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Box(Modifier.weight((hVal / total).coerceAtLeast(0.05f)).height(6.dp).background(ext.positive))
            Box(Modifier.weight((aVal / total).coerceAtLeast(0.05f)).height(6.dp).background(ext.info))
        }
    }
}

@Composable
private fun KeyValueRow(key: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(key, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall.merge(TabularNumberStyle))
    }
}

private fun buildPdfSections(
    analysis: MatchAnalysis,
    report: AiReportOutput?,
    s: AppStrings
): List<Pair<String, List<String>>> {
    val lang = s.language
    val sections = mutableListOf<Pair<String, List<String>>>()
    sections.add(
        s.pdfQuantOverview to listOf(
            "${s.xgAnalysis}: ${LocalizedFormatter.formatDecimal(analysis.expectedHomeGoals, lang)} - ${LocalizedFormatter.formatDecimal(analysis.expectedAwayGoals, lang)}",
            "${s.mktResult}: ${s.evtHome} ${LocalizedFormatter.formatPercent(analysis.homeWinProb * 100, lang)} | ${s.evtDraw} ${LocalizedFormatter.formatPercent(analysis.drawProb * 100, lang)} | ${s.evtAway} ${LocalizedFormatter.formatPercent(analysis.awayWinProb * 100, lang)}",
            "${s.mktBtts}: ${LocalizedFormatter.formatPercent(analysis.bttsYesProb * 100, lang)} | O2.5: ${LocalizedFormatter.formatPercent(analysis.over25Prob * 100, lang)}",
            "${s.predictionConfidence}: ${analysis.predictionConfidence}/100 | ${s.dataConfidence}: ${analysis.dataConfidence}/100"
        )
    )
    sections.add(
        s.pdfTopMarkets to analysis.markets.take(8).map {
            val mLoc = DynamicTextLocalizer.marketName(it.marketKey, it.marketName, s)
            val sLoc = DynamicTextLocalizer.selectionLabel(it.marketKey, it.selectionKey, it.selectionLabel, s, analysis.fixture.homeTeam.shortName, analysis.fixture.awayTeam.shortName)
            "$mLoc: $sLoc | ${s.estProb} ${LocalizedFormatter.formatPercent(it.estimatedProbability * 100, lang)} | ${s.fairShort} ${LocalizedFormatter.formatDecimal(it.fairOdds, lang)} | ${s.valueScore} ${it.valueScore}/100"
        }
    )
    if (report != null) {
        sections.add("${s.pdfSummary} (${report.modelUsed})" to listOf(report.recommendation, report.summary, report.tacticalAnalysis))
        sections.add(s.supportingFactors to report.supportingArguments)
        sections.add(s.counterArguments to report.counterArguments)
        sections.add(s.pdfConclusion to listOf(report.conclusion))
    }
    return sections
}

@Composable
private fun FifteenMarketPredictionCard(
    index: Int,
    item: AiMarketPrediction,
    language: AppLanguage
) {
    val ext = GoalBinThemeDefaults.colors
    val riskColors = when (item.riskLevel.uppercase()) {
        "LOW" -> ext.positiveContainer to ext.positive
        "HIGH", "VERY_HIGH" -> ext.dangerContainer to ext.danger
        else -> ext.warningContainer to ext.warning
    }
    GoalBinCard(accentBorderColor = ext.border) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${LocalizedFormatter.formatInt(index, language)}. ${item.marketName}",
                style = MaterialTheme.typography.labelLarge,
                color = ext.modelAccent,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            StatusPill(
                text = item.riskLevel,
                containerColor = riskColors.first,
                contentColor = riskColors.second
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = item.selection,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${LocalizedFormatter.formatPercent(item.modelProbPercent, language, 1)} · @${LocalizedFormatter.formatDecimal(item.fairOdds, language)}",
                style = MaterialTheme.typography.labelMedium.merge(TabularNumberStyle),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f)
            )
        }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { (item.confidence / 100f).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
            color = riskColors.second,
            trackColor = ext.borderSubtle
        )
        if (item.reasoning.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = item.reasoning,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
