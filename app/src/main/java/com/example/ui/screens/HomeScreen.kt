package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.Image
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.DynamicTextLocalizer
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.LocalizedFormatter
import com.example.core.i18n.OddsFormat
import com.example.domain.model.BettingSlip
import com.example.domain.model.EvaluatedMarket
import com.example.domain.model.FixtureSummary
import com.example.domain.model.MatchStatus
import com.example.domain.model.NewsArticle
import com.example.domain.model.RiskLevel
import com.example.domain.model.SlipTier
import com.example.ui.MainUiState
import com.example.ui.components.DualConfidenceMeters
import com.example.ui.components.GoalBinCard
import com.example.ui.components.IsometricPitchEmptyState
import com.example.ui.components.KickoffCountdownBadge
import com.example.ui.components.MatchPredictionCard
import com.example.ui.components.MatchPredictionCardData
import com.example.ui.components.RiskBadge
import com.example.ui.components.ShimmerSkeletonCard
import com.example.ui.components.StadiumRadarOverlay
import com.example.ui.components.StatusPill
import com.example.ui.components.TeamBadge
import com.example.ui.components.TeamLogoPair
import com.example.ui.components.findTeamLogos
import com.example.ui.theme.GoalBinThemeDefaults
import com.example.ui.theme.TabularNumberStyle
import com.example.ui.theme.goalBinAnimatedEntry
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    state: MainUiState,
    onRefresh: () -> Unit,
    onOpenFixture: (FixtureSummary) -> Unit,
    onToggleFavorite: (FixtureSummary) -> Unit,
    onNavigateToMatches: () -> Unit,
    onNavigateToSlips: () -> Unit,
    onNavigateToStandings: () -> Unit = {},
    onOpenCompareTeams: () -> Unit = {},
    onTranslateAllNews: () -> Unit = {},
    onTranslateNewsArticle: (NewsArticle) -> Unit = {}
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
    var selectedOppTier by remember { mutableStateOf<RiskLevel?>(null) }
    val lowRiskOpps = state.topOpportunities.filter { it.riskLevel == RiskLevel.LOW }
    val balancedOpps = state.topOpportunities.filter { it.riskLevel == RiskLevel.MEDIUM }
    val slightlyRiskyOpps = state.topOpportunities.filter { it.riskLevel == RiskLevel.HIGH }
    val displayedOpportunities = when (selectedOppTier) {
        RiskLevel.LOW -> lowRiskOpps
        RiskLevel.MEDIUM -> balancedOpps
        RiskLevel.HIGH -> slightlyRiskyOpps
        else -> state.topOpportunities
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 10.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Restored Stadium Hero Header Card with app name, refresh action & last-updated details
        item {
            Box(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .goalBinAnimatedEntry(index = 0, triggerKey = "home_hero")
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.dp, ext.positive.copy(alpha = 0.30f), RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_stadium_1798682877637),
                    contentDescription = s.appName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xCC060C09),
                                    Color(0xE6080F0C),
                                    Color(0xF509110E)
                                )
                            )
                        )
                )
                StadiumRadarOverlay(
                    modifier = Modifier
                        .matchParentSize(),
                    radarColor = ext.positive
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            text = if (liveFixtures.isNotEmpty()) {
                                "${s.liveNow.uppercase()} · ${LocalizedFormatter.formatInt(liveFixtures.size, lang)}"
                            } else {
                                s.liveNow.uppercase()
                            },
                            containerColor = ext.positiveContainer.copy(alpha = 0.9f),
                            contentColor = ext.positive
                        )
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f))
                                .border(1.dp, ext.positive.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                .testTag("home_refresh_button")
                        ) {
                            if (state.isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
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

                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = s.appName,
                            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = s.heroSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = ext.positive,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${LocalizedFormatter.formatInt(activeProviders, lang)} ${s.activeProviders}",
                                style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                        if (state.lastSyncUtc != null) {
                            Text(
                                text = "${s.extras.lastUpdatedLabel}: ${LocalizedFormatter.formatDateTime(state.lastSyncUtc, lang)}",
                                style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                                color = Color.White.copy(alpha = 0.90f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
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
                        .clip(RoundedCornerShape(12.dp))
                        .background(ext.warningContainer)
                        .border(1.dp, ext.warning.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.WarningAmber, contentDescription = null, tint = ext.warning, modifier = Modifier.size(16.dp))
                    Text(
                        text = if (state.fixtures.isNotEmpty()) s.offlineBanner else state.lastSyncError,
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.warning,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Unified 4-Column KPI + League Table Card (exact reference layout)
        item {
            GoalBinCard(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .goalBinAnimatedEntry(index = 1, triggerKey = "home_kpi"),
                accentBorderColor = ext.border
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompactKpiCell(
                        label = s.liveNow,
                        value = LocalizedFormatter.formatInt(liveFixtures.size, lang),
                        accent = if (liveFixtures.isNotEmpty()) MaterialTheme.colorScheme.onSurface else ext.textMuted,
                        modifier = Modifier.weight(1f)
                    )
                    VerticalDivider(modifier = Modifier.height(32.dp), color = ext.borderSubtle)
                    CompactKpiCell(
                        label = s.upcoming,
                        value = LocalizedFormatter.formatInt(upcomingCount, lang),
                        accent = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    VerticalDivider(modifier = Modifier.height(32.dp), color = ext.borderSubtle)
                    CompactKpiCell(
                        label = s.finished,
                        value = LocalizedFormatter.formatInt(finishedCount, lang),
                        accent = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    VerticalDivider(modifier = Modifier.height(32.dp), color = ext.borderSubtle)
                    Column(
                        modifier = Modifier
                            .weight(1.1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onNavigateToStandings)
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                            .testTag("home_standings_shortcut"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
                    ) {
                        Icon(
                            Icons.Default.EmojiEvents,
                            contentDescription = s.standings.title,
                            tint = ext.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = s.standings.viewStandings,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Compare Two Teams Quick Access Card
        item {
            GoalBinCard(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .goalBinAnimatedEntry(index = 2, triggerKey = "home_compare")
                    .testTag("home_compare_teams_card"),
                accentBorderColor = ext.positive.copy(alpha = 0.35f),
                onClick = onOpenCompareTeams
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ext.positiveContainer)
                            .border(1.dp, ext.positive.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.CompareArrows,
                            contentDescription = s.extras.compareTeamsTitle,
                            tint = ext.positive,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = s.extras.compareTeamsTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = s.extras.compareTeamsSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    StatusPill(
                        text = s.extras.compareTeamsCta,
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

        // Daily AI Slips Deck (compact side-by-side cards)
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(latestSlipsByTier, key = { it.id }) { slip ->
                        val slipIdx = latestSlipsByTier.indexOf(slip)
                        SlipPreviewCard(
                            slip = slip,
                            fixtures = state.fixtures,
                            language = lang,
                            onClick = onNavigateToSlips,
                            modifier = Modifier
                                .animateItem()
                                .goalBinAnimatedEntry(index = slipIdx, triggerKey = "home_slip_${slip.id}")
                        )
                    }
                }
            }
        }

        // Live Now Section (compact broadcast rows)
        if (liveFixtures.isNotEmpty()) {
            item {
                SectionHeader(title = s.liveNow, actionLabel = s.viewAll, onAction = onNavigateToMatches)
            }
            items(liveFixtures.take(3), key = { "live_${it.id}" }) { f ->
                val liveIdx = liveFixtures.indexOf(f).coerceAtLeast(0)
                Box(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .animateItem()
                        .goalBinAnimatedEntry(index = liveIdx, triggerKey = "home_live_${f.id}")
                ) {
                    CompactLiveMatchRow(
                        fixture = f,
                        language = lang,
                        onClick = { onOpenFixture(f) }
                    )
                }
            }
        }

        // Top 30 Opportunities Scanner (10 Low Risk, 10 Balanced, 10 Slightly Risky)
        item {
            SectionHeader(title = s.topOpportunities, actionLabel = s.viewAll, onAction = onNavigateToMatches)
        }
        if (state.topOpportunities.isNotEmpty()) {
            item {
                val allLabel = when (lang) {
                    AppLanguage.PERSIAN -> "همه"
                    AppLanguage.SORANI -> "هەموو"
                    AppLanguage.ENGLISH -> "All"
                }
                val slightlyRiskyLabel = slightlyRiskyText(lang)
                val chips = listOf(
                    Triple(null, "$allLabel (${LocalizedFormatter.formatInt(state.topOpportunities.size, lang)})", ext.positive),
                    Triple(RiskLevel.LOW, "${s.riskLow} (${LocalizedFormatter.formatInt(lowRiskOpps.size, lang)})", ext.positive),
                    Triple(RiskLevel.MEDIUM, "${s.riskMedium} (${LocalizedFormatter.formatInt(balancedOpps.size, lang)})", ext.info),
                    Triple(RiskLevel.HIGH, "$slightlyRiskyLabel (${LocalizedFormatter.formatInt(slightlyRiskyOpps.size, lang)})", ext.warning)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(chips, key = { it.first?.name ?: "ALL" }) { (tier, label, accent) ->
                        val selected = selectedOppTier == tier
                        FilterChip(
                            selected = selected,
                            onClick = { selectedOppTier = tier },
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    maxLines = 1
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accent.copy(alpha = 0.20f),
                                selectedLabelColor = accent
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = ext.border,
                                selectedBorderColor = accent.copy(alpha = 0.72f)
                            ),
                            modifier = Modifier.testTag("opp_tier_chip_${tier?.name ?: "ALL"}")
                        )
                    }
                }
            }
        }
        if (displayedOpportunities.isEmpty()) {
            item {
                if (!state.isSyncing) {
                    IsometricPitchEmptyState(
                        title = s.noMatchesTitle,
                        body = s.noMatchesBody,
                        actionLabel = s.refresh,
                        onAction = onRefresh,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        } else {
            itemsIndexed(
                items = displayedOpportunities,
                key = { _, it -> "${it.fixtureId}_${it.marketKey}_${it.selectionKey}" }
            ) { oppIdx, opp ->
                val matchedFixture = state.fixtures.firstOrNull { it.id == opp.fixtureId }
                val (homeLogo, awayLogo) = findTeamLogos(state.fixtures, opp.fixtureId, opp.homeTeam, opp.awayTeam)
                OpportunityCard(
                    market = opp,
                    kickoffUtc = matchedFixture?.kickoffUtc ?: 0L,
                    status = matchedFixture?.status ?: MatchStatus.SCHEDULED,
                    homeLogoUrl = homeLogo,
                    awayLogoUrl = awayLogo,
                    language = lang,
                    oddsFormat = state.settings.oddsFormat,
                    onClick = {
                        matchedFixture?.let(onOpenFixture)
                    },
                    modifier = Modifier
                        .animateItem()
                        .goalBinAnimatedEntry(
                            index = oppIdx.coerceAtMost(8),
                            triggerKey = "home_opp_${selectedOppTier?.name ?: "ALL"}_${opp.fixtureId}_${opp.selectionKey}"
                        )
                )
            }
        }

        // Football Intelligence News (vertical stacked cards with richer text)
        if (state.news.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeaderTitleOnly(title = s.latestNews, modifier = Modifier.weight(1f))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (state.isTranslating && lang != AppLanguage.ENGLISH) {
                            StatusPill(s.extras.translatingNowLabel, ext.modelContainer, ext.modelAccent)
                        }
                        if (lang != AppLanguage.ENGLISH) {
                            IconButton(
                                onClick = onTranslateAllNews,
                                enabled = !state.isTranslating,
                                modifier = Modifier.testTag("home_translate_all_news_btn")
                            ) {
                                if (state.isTranslating) {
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
                    }
                }
            }
            items(state.news.take(8), key = { "news_${it.id}" }) { article ->
                val newsIdx = state.news.indexOf(article).coerceAtLeast(0)
                val trTitle = if (lang != AppLanguage.ENGLISH) state.translatedTexts["news_t_${article.id}"] else null
                val trSummary = if (lang != AppLanguage.ENGLISH) state.translatedTexts["news_s_${article.id}"] else null
                val isTranslated = trTitle != null || trSummary != null
                val shownTitle = trTitle ?: article.title
                val shownSummary = (trSummary ?: article.summary).trim()
                GoalBinCard(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .animateItem()
                        .goalBinAnimatedEntry(index = newsIdx, triggerKey = "home_news_${article.id}_${lang.code}"),
                    accentBorderColor = ext.border,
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
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            StatusPill(article.sourceName, ext.positiveContainer, ext.positive)
                            if (isTranslated) {
                                StatusPill(s.aiTranslatedBadge, ext.modelContainer, ext.modelAccent)
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (lang != AppLanguage.ENGLISH) {
                                IconButton(
                                    onClick = { onTranslateNewsArticle(article) },
                                    enabled = !state.isTranslating,
                                    modifier = Modifier.testTag("translate_news_btn_${article.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Translate,
                                        contentDescription = s.extras.translateAllBtn,
                                        tint = if (isTranslated) ext.positive else ext.modelAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (article.publishedAtUtc > 0L) {
                                Text(
                                    text = LocalizedFormatter.formatDateTime(article.publishedAtUtc, lang),
                                    style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                                    color = ext.textMuted,
                                    maxLines = 1
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = article.sourceName,
                                tint = ext.textMuted,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = shownTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (shownSummary.isNotBlank() && shownSummary != shownTitle) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = shownSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 6,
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
                accentBorderColor = ext.border
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = ext.positive, modifier = Modifier.size(18.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(s.responsibleNoticeTitle, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                        Text(s.responsibleNoticeBody, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactKpiCell(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            value,
            style = MaterialTheme.typography.titleLarge.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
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
private fun CompactLiveMatchRow(
    fixture: FixtureSummary,
    language: AppLanguage,
    onClick: () -> Unit
) {
    val s = LocalAppStrings.current
    val ext = GoalBinThemeDefaults.colors
    // Approximate simple win-share bar from real bookmaker odds when available, else balanced 50%
    val homeProbShare = if (fixture.homeBookOdds != null && fixture.awayBookOdds != null && fixture.homeBookOdds > 1.0 && fixture.awayBookOdds > 1.0) {
        val ph = 1.0 / fixture.homeBookOdds
        val pa = 1.0 / fixture.awayBookOdds
        (ph / (ph + pa)).toFloat().coerceIn(0.1f, 0.9f)
    } else {
        0.5f
    }

    GoalBinCard(
        modifier = Modifier.testTag("home_live_${fixture.id}"),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1.25f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TeamBadge(fixture.homeTeam.name, fixture.homeTeam.logoUrl, 26)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = fixture.homeTeam.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${fixture.country} · ${fixture.sourceProvider}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 6.dp)
            ) {
                Text(
                    text = "${LocalizedFormatter.formatInt(fixture.homeScore ?: 0, language)} : ${LocalizedFormatter.formatInt(fixture.awayScore ?: 0, language)}",
                    style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold)
                )
                StatusPill(
                    text = fixture.clockDisplay ?: s.live.uppercase(),
                    containerColor = ext.positiveContainer,
                    contentColor = ext.positive
                )
                Text(
                    text = LocalizedFormatter.formatDateTime(fixture.kickoffUtc, language),
                    style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                    color = ext.textMuted,
                    maxLines = 1
                )
            }

            Row(
                modifier = Modifier.weight(1.25f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = fixture.awayTeam.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { homeProbShare },
                            modifier = Modifier
                                .width(44.dp)
                                .height(5.dp)
                                .clip(RoundedCornerShape(50)),
                            color = ext.positive,
                            trackColor = ext.borderSubtle
                        )
                        Text(
                            text = "${(homeProbShare * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f)
                        )
                    }
                }
                TeamBadge(fixture.awayTeam.name, fixture.awayTeam.logoUrl, 26)
            }
        }
    }
}

@Composable
private fun SectionHeaderTitleOnly(title: String, modifier: Modifier = Modifier) {
    val ext = GoalBinThemeDefaults.colors
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(16.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(ext.positive)
        )
        Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onBackground)
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SectionHeaderTitleOnly(title = title)
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun SlipPreviewCard(
    slip: BettingSlip,
    fixtures: List<FixtureSummary>,
    language: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val ext = GoalBinThemeDefaults.colors
    val (label, accent, icon) = when (slip.tier) {
        SlipTier.SAFE -> Triple(s.slipSafe, ext.positive, Icons.Default.CheckCircle)
        SlipTier.NORMAL -> Triple(s.slipNormal, ext.info, Icons.AutoMirrored.Filled.TrendingUp)
        SlipTier.RISKY -> Triple(s.slipRisky, ext.warning, Icons.Default.Bolt)
    }
    GoalBinCard(
        modifier = modifier
            .width(178.dp)
            .testTag("home_slip_${slip.tier.name.lowercase()}"),
        accentBorderColor = accent.copy(alpha = 0.45f),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                Text(label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = accent)
            }
            Text(
                text = "${LocalizedFormatter.formatInt(slip.selections.size, language)} ${s.evtMatches}",
                style = MaterialTheme.typography.labelSmall,
                color = ext.textMuted,
                maxLines = 1
            )
        }
        Spacer(Modifier.height(6.dp))
        if (slip.isNoBet) {
            StatusPill(s.noBetTitle, ext.warningContainer, ext.warning)
        } else {
            Text(
                text = "@ ${slip.combinedOdds?.let { LocalizedFormatter.formatDecimal(it, language) } ?: "—"}",
                style = MaterialTheme.typography.titleLarge.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${s.combinedProb}: ${slip.combinedProbability?.let { LocalizedFormatter.formatPercent(it * 100, language) } ?: "—"}",
                style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle).copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.90f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun OpportunityCard(
    market: EvaluatedMarket,
    kickoffUtc: Long,
    status: MatchStatus,
    homeLogoUrl: String?,
    awayLogoUrl: String?,
    language: AppLanguage,
    oddsFormat: OddsFormat,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val riskText = when (market.riskLevel) {
        RiskLevel.LOW -> s.riskLow
        RiskLevel.MEDIUM -> s.riskMedium
        RiskLevel.HIGH -> slightlyRiskyText(language)
        RiskLevel.VERY_HIGH -> s.riskVeryHigh
    }
    val displayOdds = market.bookmakerOdds ?: market.fairOdds
    val oddsLabel = if (market.bookmakerOdds != null) s.bookmakerOdds else s.fairShort

    val cardData = MatchPredictionCardData(
        id = "${market.fixtureId}_${market.marketKey}_${market.selectionKey}",
        homeTeamName = market.homeTeam,
        awayTeamName = market.awayTeam,
        homeLogoUrl = homeLogoUrl,
        awayLogoUrl = awayLogoUrl,
        leagueName = market.leagueName,
        marketName = DynamicTextLocalizer.marketName(market.marketKey, market.marketName, s),
        selectionLabel = DynamicTextLocalizer.selectionLabel(
            market.marketKey,
            market.selectionKey,
            market.selectionLabel,
            s
        ),
        riskLevel = market.riskLevel,
        riskBadgeText = riskText,
        kickoffUtc = kickoffUtc,
        status = status,
        modelProbability = market.estimatedProbability,
        displayOdds = displayOdds,
        oddsLabel = oddsLabel,
        valueScore = market.valueScore,
        predictionConfidence = market.predictionConfidence,
        dataConfidence = market.dataConfidence,
        modelProbLabel = s.estProb,
        valueScoreLabel = s.valueScore,
        predictionConfidenceLabel = s.predictionConfidence,
        dataConfidenceLabel = s.dataConfidence,
        vsLabel = s.vsLabel
    )

    MatchPredictionCard(
        data = cardData,
        language = language,
        oddsFormat = oddsFormat,
        onClick = onClick,
        onPredictionClick = onClick,
        modifier = modifier.padding(horizontal = 16.dp)
    )
}

private fun slightlyRiskyText(language: AppLanguage): String = when (language) {
    AppLanguage.PERSIAN -> "کمی ریسکی"
    AppLanguage.SORANI -> "کەمێک مەترسیدار"
    AppLanguage.ENGLISH -> "Slightly Risky"
}
