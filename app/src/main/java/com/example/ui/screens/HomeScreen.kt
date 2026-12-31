package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.DynamicTextLocalizer
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.LocalizedFormatter
import com.example.domain.model.BettingSlip
import com.example.domain.model.EvaluatedMarket
import com.example.domain.model.FixtureSummary
import com.example.domain.model.MatchStatus
import com.example.domain.model.SlipTier
import com.example.ui.MainUiState
import com.example.ui.components.DashedTicketDivider
import com.example.ui.components.DualConfidenceMeters
import com.example.ui.components.EmptyAnalyticsState
import com.example.ui.components.FixtureRowCard
import com.example.ui.components.GoalBinCard
import com.example.ui.components.PitchTacticalLinesOverlay
import com.example.ui.components.RiskBadge
import com.example.ui.components.ShimmerSkeletonCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.GoalBinThemeDefaults
import com.example.ui.theme.TabularNumberStyle

@Composable
fun HomeScreen(
    state: MainUiState,
    onRefresh: () -> Unit,
    onOpenFixture: (FixtureSummary) -> Unit,
    onToggleFavorite: (FixtureSummary) -> Unit,
    onNavigateToMatches: () -> Unit,
    onNavigateToSlips: () -> Unit,
    onNavigateToStandings: () -> Unit = {}
) {
    val s = LocalAppStrings.current
    val ext = GoalBinThemeDefaults.colors
    val lang = state.settings.language
    val context = LocalContext.current

    val liveFixtures = state.fixtures.filter { it.status == MatchStatus.LIVE || it.status == MatchStatus.HALFTIME }
    val upcomingCount = state.fixtures.count { it.status == MatchStatus.SCHEDULED }
    val finishedCount = state.fixtures.count { it.status == MatchStatus.FINISHED }
    val activeProviders = state.providers.count { it.isConfigured && it.isHealthy }

    val latestSlipsByTier = SlipTier.entries.mapNotNull { tier ->
        state.slips.firstOrNull { it.tier == tier }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // PitchIQ Command Center Hero Banner
        item {
            val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_stadium_1798682877637) else null
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 10.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(26.dp))
                    .border(1.dp, ext.positive.copy(alpha = 0.28f), RoundedCornerShape(26.dp))
            ) {
                AsyncImage(
                    model = R.drawable.img_hero_stadium_1798682877637,
                    contentDescription = s.appName,
                    placeholder = previewPainter,
                    error = previewPainter,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0xF0050A08),
                                    Color(0xCC07120D),
                                    Color(0x66062214)
                                )
                            )
                        )
                )
                PitchTacticalLinesOverlay(
                    modifier = Modifier.fillMaxSize().padding(6.dp),
                    lineColor = ext.positive.copy(alpha = 0.16f)
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            text = "● ${LocalizedFormatter.formatInt(activeProviders, lang)} ${s.activeProviders}",
                            containerColor = ext.positive.copy(alpha = 0.2f),
                            contentColor = ext.positive
                        )
                        Surface(
                            shape = CircleShape,
                            color = Color(0x9908120E),
                            border = androidx.compose.foundation.BorderStroke(1.dp, ext.positive.copy(alpha = 0.3f))
                        ) {
                            IconButton(
                                onClick = onRefresh,
                                modifier = Modifier.testTag("home_refresh_button")
                            ) {
                                if (state.isSyncing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = ext.positive
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = s.refresh,
                                        tint = ext.positive
                                    )
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = s.appName,
                            style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = s.heroSubtitle,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = ext.positive
                        )
                        if (state.lastSyncUtc != null) {
                            Text(
                                text = "${s.lastUpdated}: ${LocalizedFormatter.formatLocalTime(state.lastSyncUtc, lang)}",
                                style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                                color = Color(0xFFBFD3CA)
                            )
                        }
                    }
                }
            }
        }

        // Offline / Error Banner
        if (state.lastSyncError != null) {
            item {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ext.warningContainer)
                        .border(1.dp, ext.warning.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.WarningAmber, contentDescription = null, tint = ext.warning, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (state.fixtures.isNotEmpty()) s.offlineBanner else state.lastSyncError,
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.warning,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Unified PitchIQ Scoreboard KPI Strip
        item {
            GoalBinCard(
                modifier = Modifier.padding(horizontal = 16.dp),
                accentBorderColor = ext.border
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UnifiedKpiCell(
                        label = s.liveNow,
                        value = LocalizedFormatter.formatInt(liveFixtures.size, lang),
                        accent = if (liveFixtures.isNotEmpty()) ext.liveRed else ext.textMuted,
                        modifier = Modifier.weight(1f)
                    )
                    VerticalDivider(modifier = Modifier.height(34.dp), color = ext.borderSubtle)
                    UnifiedKpiCell(
                        label = s.upcoming,
                        value = LocalizedFormatter.formatInt(upcomingCount, lang),
                        accent = ext.positive,
                        modifier = Modifier.weight(1f)
                    )
                    VerticalDivider(modifier = Modifier.height(34.dp), color = ext.borderSubtle)
                    UnifiedKpiCell(
                        label = s.finished,
                        value = LocalizedFormatter.formatInt(finishedCount, lang),
                        accent = ext.info,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quick-access League Standings shortcut button
        item {
            Surface(
                onClick = onNavigateToStandings,
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = androidx.compose.foundation.BorderStroke(1.dp, ext.positive.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("home_standings_shortcut")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(ext.positiveContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.EmojiEvents,
                                contentDescription = s.standings.title,
                                tint = ext.positive,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = s.standings.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = s.featuredLeagues,
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.textMuted
                            )
                        }
                    }
                    StatusPill(
                        text = s.standings.viewStandings,
                        containerColor = ext.positiveContainer,
                        contentColor = ext.positive
                    )
                }
            }
        }

        // Loading Skeleton
        if (state.isSyncing && state.fixtures.isEmpty()) {
            items(3) {
                ShimmerSkeletonCard(modifier = Modifier.padding(horizontal = 16.dp))
            }
        }

        // Daily AI Slips Deck
        item {
            SectionHeader(title = s.dailyAiSlips, actionLabel = s.viewAll, onAction = onNavigateToSlips)
            Spacer(Modifier.height(6.dp))
            if (latestSlipsByTier.isEmpty()) {
                GoalBinCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text(s.noBetMessage, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(latestSlipsByTier, key = { it.id }) { slip ->
                        SlipPreviewCard(slip = slip, language = lang, onClick = onNavigateToSlips)
                    }
                }
            }
        }

        // Live Matches Section
        if (liveFixtures.isNotEmpty()) {
            item {
                SectionHeader(title = s.liveNow, actionLabel = s.viewAll, onAction = onNavigateToMatches)
            }
            items(liveFixtures.take(3), key = { "live_${it.id}" }) { f ->
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    FixtureRowCard(
                        fixture = f,
                        language = lang,
                        oddsFormat = state.settings.oddsFormat,
                        onClick = { onOpenFixture(f) },
                        onToggleFavorite = { onToggleFavorite(f) }
                    )
                }
            }
        }

        // Top 10 Opportunities Scanner
        item {
            SectionHeader(title = s.topOpportunities, actionLabel = s.viewAll, onAction = onNavigateToMatches)
        }
        if (state.topOpportunities.isEmpty()) {
            item {
                if (!state.isSyncing) {
                    EmptyAnalyticsState(
                        title = s.noMatchesTitle,
                        body = s.noMatchesBody
                    )
                }
            }
        } else {
            items(state.topOpportunities.take(5), key = { "${it.fixtureId}_${it.marketKey}_${it.selectionKey}" }) { opp ->
                OpportunityCard(
                    market = opp,
                    language = lang,
                    onClick = {
                        state.fixtures.firstOrNull { it.id == opp.fixtureId }?.let(onOpenFixture)
                    }
                )
            }
        }

        // Football Intelligence News (AI-translated when needed)
        if (state.news.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(s.latestNews, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.weight(1f))
                    if (state.isTranslating && lang != AppLanguage.ENGLISH) {
                        StatusPill(s.translatingWithAi, ext.modelContainer, ext.modelAccent)
                    }
                }
            }
            items(state.news.take(4), key = { it.id }) { article ->
                val trTitle = if (lang != AppLanguage.ENGLISH) state.translatedTexts["news_t_${article.id}"] else null
                val trSummary = if (lang != AppLanguage.ENGLISH) state.translatedTexts["news_s_${article.id}"] else null
                val isTranslated = trTitle != null || trSummary != null
                GoalBinCard(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    onClick = {
                        if (article.sourceUrl.isNotBlank()) {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(article.sourceUrl)))
                            }
                        }
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            StatusPill(article.sourceName, ext.infoContainer, ext.info)
                            if (isTranslated) {
                                StatusPill(s.aiTranslatedBadge, ext.modelContainer, ext.modelAccent)
                            }
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = article.sourceName,
                            tint = ext.textMuted,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = trTitle ?: article.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val shownSummary = trSummary ?: article.summary
                    if (shownSummary.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = shownSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Responsible Analytics Disclaimer
        item {
            GoalBinCard(
                modifier = Modifier.padding(horizontal = 16.dp),
                accentBorderColor = ext.positive.copy(alpha = 0.25f)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = ext.positive, modifier = Modifier.size(20.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(s.responsibleNoticeTitle, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        Text(s.responsibleNoticeBody, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun UnifiedKpiCell(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            value,
            style = MaterialTheme.typography.headlineMedium.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
            color = accent
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val ext = GoalBinThemeDefaults.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(18.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(ext.positive)
            )
            Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
        }
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun SlipPreviewCard(
    slip: BettingSlip,
    language: AppLanguage,
    onClick: () -> Unit
) {
    val s = LocalAppStrings.current
    val ext = GoalBinThemeDefaults.colors
    val (label, accent, icon) = when (slip.tier) {
        SlipTier.SAFE -> Triple(s.slipSafe, ext.positive, Icons.Default.CheckCircle)
        SlipTier.NORMAL -> Triple(s.slipNormal, ext.info, Icons.AutoMirrored.Filled.TrendingUp)
        SlipTier.RISKY -> Triple(s.slipRisky, ext.warning, Icons.Default.Bolt)
    }
    GoalBinCard(
        modifier = Modifier
            .width(226.dp)
            .testTag("home_slip_${slip.tier.name.lowercase()}"),
        accentBorderColor = accent.copy(alpha = 0.4f),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Text(label, style = MaterialTheme.typography.titleMedium, color = accent)
            }
            StatusPill(
                text = "v${LocalizedFormatter.formatInt(slip.version, language)}",
                containerColor = accent.copy(alpha = 0.14f),
                contentColor = accent
            )
        }
        Spacer(Modifier.height(10.dp))
        DashedTicketDivider(color = accent.copy(alpha = 0.3f))
        Spacer(Modifier.height(10.dp))
        if (slip.isNoBet) {
            StatusPill(s.noBetTitle, ext.warningContainer, ext.warning)
            Spacer(Modifier.height(6.dp))
            Text(s.insufficientMatchesTitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
        } else {
            Text(
                text = "${LocalizedFormatter.formatInt(slip.selections.size, language)} ${s.evtMatches}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "@ ${slip.combinedOdds?.let { LocalizedFormatter.formatDecimal(it, language) } ?: "—"}",
                style = MaterialTheme.typography.headlineMedium.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${s.combinedProb}: ${slip.combinedProbability?.let { LocalizedFormatter.formatPercent(it * 100, language) } ?: "—"}",
                style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle).copy(fontWeight = FontWeight.SemiBold),
                color = accent
            )
        }
    }
}

@Composable
private fun OpportunityCard(
    market: EvaluatedMarket,
    language: AppLanguage,
    onClick: () -> Unit
) {
    val s = LocalAppStrings.current
    val ext = GoalBinThemeDefaults.colors
    val accent = when {
        market.valueScore >= 75 -> ext.positive
        market.valueScore >= 60 -> ext.info
        else -> ext.warning
    }
    GoalBinCard(
        modifier = Modifier.padding(horizontal = 16.dp),
        accentBorderColor = accent.copy(alpha = 0.32f),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "${market.homeTeam} ${s.vsLabel} ${market.awayTeam}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${market.leagueName} · ${DynamicTextLocalizer.marketName(market.marketKey, market.marketName, s)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            RiskBadge(market.riskLevel)
        }
        Spacer(Modifier.height(8.dp))
        HorizontalDivider(color = ext.borderSubtle)
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusPill(
                text = DynamicTextLocalizer.selectionLabel(market.marketKey, market.selectionKey, market.selectionLabel, s),
                containerColor = accent.copy(alpha = 0.16f),
                contentColor = accent
            )
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(s.estProb, style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                    Text(
                        LocalizedFormatter.formatPercent(market.estimatedProbability * 100, language),
                        style = MaterialTheme.typography.labelLarge.merge(TabularNumberStyle),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(s.valueScore, style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                    Text(
                        LocalizedFormatter.formatInt(market.valueScore, language),
                        style = MaterialTheme.typography.labelLarge.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
                        color = accent
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        DualConfidenceMeters(
            predictionConfidence = market.predictionConfidence,
            dataConfidence = market.dataConfidence,
            language = language
        )
    }
}
