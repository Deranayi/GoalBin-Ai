package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.export.ExportUtils
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.LocalizedFormatter
import com.example.core.i18n.OddsFormat
import com.example.domain.model.AiReportOutput
import com.example.domain.model.EvaluatedMarket
import com.example.domain.model.MarketCategory
import com.example.domain.model.MatchAnalysis
import com.example.domain.model.MatchStatus
import com.example.ui.AiReportUiState
import com.example.ui.components.DualConfidenceMeters
import com.example.ui.components.FormPills
import com.example.ui.components.GoalBinCard
import com.example.ui.components.LivePulseBadge
import com.example.ui.components.OddsMovementChart
import com.example.ui.components.ProbabilityTriBar
import com.example.ui.components.RiskBadge
import com.example.ui.components.ScorelineGrid
import com.example.ui.components.StatusPill
import com.example.ui.components.TeamBadge
import com.example.ui.theme.GoalBinThemeDefaults
import com.example.ui.theme.TabularNumberStyle

@Composable
fun MatchDetailScreen(
    analysis: MatchAnalysis,
    isLoadingDetail: Boolean,
    aiReportState: AiReportUiState,
    language: AppLanguage,
    oddsFormat: OddsFormat,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onGenerateAiReport: () -> Unit
) {
    BackHandler(onBack = onBack)
    val s = LocalAppStrings.current
    val ext = GoalBinThemeDefaults.colors
    val context = LocalContext.current
    val f = analysis.fixture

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
                    val reportSections = buildPdfSections(analysis, (aiReportState as? AiReportUiState.Success)?.report)
                    val file = ExportUtils.exportReportPdf(
                        context = context,
                        fileName = "goalbin_${f.homeTeam.shortName}_${f.awayTeam.shortName}",
                        title = "${f.homeTeam.name} vs ${f.awayTeam.name}",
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

        // Match Header Card
        GoalBinCard(modifier = Modifier.padding(horizontal = 16.dp)) {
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
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    when (f.status) {
                        MatchStatus.LIVE -> LivePulseBadge(f.clockDisplay ?: s.live)
                        MatchStatus.HALFTIME -> StatusPill(s.halftime, ext.warningContainer, ext.warning)
                        MatchStatus.FINISHED -> StatusPill(s.fullTime, MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.onSurfaceVariant)
                        else -> StatusPill(LocalizedFormatter.formatLocalTime(f.kickoffUtc, language), ext.infoContainer, ext.info)
                    }
                    if (f.homeScore != null && f.awayScore != null) {
                        Text(
                            text = "${LocalizedFormatter.formatInt(f.homeScore, language)} : ${LocalizedFormatter.formatInt(f.awayScore, language)}",
                            style = MaterialTheme.typography.headlineLarge.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold)
                        )
                    } else {
                        Text(
                            text = "VS",
                            style = MaterialTheme.typography.headlineSmall,
                            color = ext.textMuted
                        )
                    }
                    Text(
                        text = "${s.evtXg}: ${LocalizedFormatter.formatDecimal(analysis.expectedHomeGoals, language)} - ${LocalizedFormatter.formatDecimal(analysis.expectedAwayGoals, language)}",
                        style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                        color = ext.positive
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
            if (isLoadingDetail) {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(2.dp))
            }
        }

        Spacer(Modifier.height(8.dp))

        PrimaryScrollableTabRow(
            selectedTabIndex = selectedTab,
            edgePadding = 16.dp,
            containerColor = MaterialTheme.colorScheme.background
        ) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title, maxLines = 1) },
                    modifier = Modifier.testTag("detail_tab_$idx")
                )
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
                        GoalBinCard {
                            DualConfidenceMeters(
                                predictionConfidence = analysis.predictionConfidence,
                                dataConfidence = analysis.dataConfidence,
                                language = language
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "${s.uncertainty}: σ=${LocalizedFormatter.formatDecimal(analysis.modelUncertainty, language)}",
                                    style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                                    color = ext.textMuted
                                )
                                Text(
                                    "${s.sampleSize}: ${LocalizedFormatter.formatInt(analysis.sampleSizeMatches, language)} ${s.evtMatches}",
                                    style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                                    color = ext.textMuted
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
                    analysis.bestStatisticalPick?.let { pick ->
                        item {
                            HighlightPickCard(s.bestStatisticalPick, pick, language, oddsFormat, ext.positive)
                        }
                    }
                    analysis.bestValuePick?.let { pick ->
                        item {
                            HighlightPickCard(s.bestValuePick, pick, language, oddsFormat, ext.info)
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
                                    Text("• $note", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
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
                                        Text(ev.type, style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        GoalBinCard {
                            Text(s.headToHead, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                analysis.h2hSummary ?: s.dataUnavailable,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // 2: MARKETS SCANNER + ODDS MOVEMENT
                2 -> {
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
                            val cats = listOf(
                                MarketCategory.RESULT to s.mktResult,
                                MarketCategory.GOALS to s.mktGoals,
                                MarketCategory.BTTS to s.mktBtts,
                                MarketCategory.CORNERS to s.mktCorners,
                                MarketCategory.CARDS to s.mktCards,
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
                        MarketEvaluationCard(m, language, oddsFormat)
                    }
                    if (analysis.rejectedMarkets.isNotEmpty()) {
                        item {
                            GoalBinCard {
                                Text(s.evtRejectedMarkets, style = MaterialTheme.typography.titleSmall, color = ext.danger)
                                Spacer(Modifier.height(6.dp))
                                analysis.rejectedMarkets.forEach { (m, reason) ->
                                    Text("• ${m.marketName} (${m.selectionLabel}): $reason", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                            KeyValueRow("Home Elo", LocalizedFormatter.formatInt(analysis.homeElo.toInt(), language))
                            KeyValueRow("Away Elo", LocalizedFormatter.formatInt(analysis.awayElo.toInt(), language))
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
                                    Text("Formations: ${lineup.homeFormation ?: "?"} vs ${lineup.awayFormation ?: "?"}", style = MaterialTheme.typography.titleSmall, color = ext.positive)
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
                                GoalBinCard {
                                    StatusPill(r.modelUsed, ext.modelContainer, ext.modelAccent)
                                    Spacer(Modifier.height(8.dp))
                                    Text(r.recommendation, style = MaterialTheme.typography.titleMedium, color = ext.positive)
                                    Spacer(Modifier.height(8.dp))
                                    Text(r.summary, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                            item {
                                GoalBinCard {
                                    Text(s.tabTactical, style = MaterialTheme.typography.titleSmall, color = ext.info)
                                    Spacer(Modifier.height(4.dp))
                                    Text(r.tacticalAnalysis, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                            item {
                                GoalBinCard {
                                    Text(s.supportingFactors, style = MaterialTheme.typography.titleSmall, color = ext.positive)
                                    r.supportingArguments.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                                    Spacer(Modifier.height(8.dp))
                                    Text(s.counterArguments, style = MaterialTheme.typography.titleSmall, color = ext.danger)
                                    r.counterArguments.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                                }
                            }
                            item {
                                GoalBinCard {
                                    Text(s.marketsToAvoid, style = MaterialTheme.typography.titleSmall, color = ext.warning)
                                    r.marketsToAvoid.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                                    Spacer(Modifier.height(8.dp))
                                    Text(r.conclusion, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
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
    accent: androidx.compose.ui.graphics.Color
) {
    val s = LocalAppStrings.current
    GoalBinCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = accent)
            RiskBadge(market.riskLevel)
        }
        Spacer(Modifier.height(6.dp))
        Text("${market.marketName} · ${market.selectionLabel}", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("${s.estProb}: ${LocalizedFormatter.formatPercent(market.estimatedProbability * 100, language)}", style = MaterialTheme.typography.bodySmall.merge(TabularNumberStyle))
            Text("${s.fairOdds}: ${LocalizedFormatter.formatOdds(market.fairOdds, oddsFormat, language)}", style = MaterialTheme.typography.bodySmall.merge(TabularNumberStyle))
            Text("${s.valueScore}: ${LocalizedFormatter.formatInt(market.valueScore, language)}", style = MaterialTheme.typography.bodySmall.merge(TabularNumberStyle), color = accent)
        }
    }
}

@Composable
private fun MarketEvaluationCard(
    m: EvaluatedMarket,
    language: AppLanguage,
    oddsFormat: OddsFormat
) {
    val s = LocalAppStrings.current
    val ext = GoalBinThemeDefaults.colors
    GoalBinCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(m.marketName, style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                Text(m.selectionLabel, style = MaterialTheme.typography.titleSmall, color = if (m.isRecommended) ext.positive else MaterialTheme.colorScheme.onSurface)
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
        if (m.isModeledOnly) {
            Spacer(Modifier.height(6.dp))
            StatusPill(s.modeledEstimate, ext.modelContainer, ext.modelAccent)
        }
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

private fun buildPdfSections(analysis: MatchAnalysis, report: AiReportOutput?): List<Pair<String, List<String>>> {
    val sections = mutableListOf<Pair<String, List<String>>>()
    sections.add(
        "Quantitative Overview" to listOf(
            "Expected Goals (Dixon-Coles): ${String.format("%.2f - %.2f", analysis.expectedHomeGoals, analysis.expectedAwayGoals)}",
            "1X2 Probabilities: Home ${String.format("%.1f%%", analysis.homeWinProb * 100)} | Draw ${String.format("%.1f%%", analysis.drawProb * 100)} | Away ${String.format("%.1f%%", analysis.awayWinProb * 100)}",
            "BTTS Yes: ${String.format("%.1f%%", analysis.bttsYesProb * 100)} | Over 2.5: ${String.format("%.1f%%", analysis.over25Prob * 100)}",
            "Prediction Confidence: ${analysis.predictionConfidence}/100 | Data Confidence: ${analysis.dataConfidence}/100"
        )
    )
    sections.add(
        "Top Evaluated Markets" to analysis.markets.take(8).map {
            "${it.marketName}: ${it.selectionLabel} | Prob ${String.format("%.1f%%", it.estimatedProbability * 100)} | Fair ${String.format("%.2f", it.fairOdds)} | Score ${it.valueScore}/100"
        }
    )
    if (report != null) {
        sections.add("Gemini AI Summary (${report.modelUsed})" to listOf(report.recommendation, report.summary, report.tacticalAnalysis))
        sections.add("Supporting Evidence" to report.supportingArguments)
        sections.add("Risk Factors" to report.counterArguments)
        sections.add("Conclusion" to listOf(report.conclusion))
    }
    return sections
}
