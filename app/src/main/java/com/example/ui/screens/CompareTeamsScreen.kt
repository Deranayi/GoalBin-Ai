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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.DynamicTextLocalizer
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.LocalizedFormatter
import com.example.core.i18n.OddsFormat
import com.example.domain.model.EvaluatedMarket
import com.example.domain.model.FixtureSummary
import com.example.domain.model.MatchStatus
import com.example.ui.CompareTeamOption
import com.example.ui.CompareTeamsResult
import com.example.ui.MainUiState
import com.example.ui.components.GoalBinCard
import com.example.ui.components.ProbabilityTriBar
import com.example.ui.components.RiskBadge
import com.example.ui.components.ScorelineGrid
import com.example.ui.components.StatusPill
import com.example.ui.components.TeamBadge
import com.example.ui.theme.GoalBinThemeDefaults
import com.example.ui.theme.TabularNumberStyle

@Composable
fun CompareTeamsScreen(
    state: MainUiState,
    compareResult: CompareTeamsResult?,
    allCatalogTeams: List<CompareTeamOption> = emptyList(),
    isLoadingAllTeams: Boolean = false,
    isCheckingSchedule: Boolean = false,
    onBack: () -> Unit,
    onCheckBestOptions: (CompareTeamOption, CompareTeamOption) -> Unit,
    onGenerateAiVerdict: () -> Unit,
    onTranslateAiVerdict: () -> Unit = {},
    onOpenUpcomingMatch: (FixtureSummary) -> Unit = {}
) {
    BackHandler(onBack = onBack)
    val s = LocalAppStrings.current
    val ext = GoalBinThemeDefaults.colors
    val lang = state.settings.language
    val oddsFormat = state.settings.oddsFormat

    // Deduplicated catalog merging all 28 leagues + live fixtures + standings
    val teamCatalog = remember(allCatalogTeams, state.fixtures, state.standingsRows, state.standingsLeagueSlug) {
        val map = linkedMapOf<String, CompareTeamOption>()

        fun upsert(candidate: CompareTeamOption) {
            val key = candidate.name.trim().lowercase()
            if (key.isBlank()) return
            val existing = map[key]
            if (existing == null) {
                map[key] = candidate
            } else {
                map[key] = existing.copy(
                    logoUrl = existing.logoUrl ?: candidate.logoUrl,
                    form = existing.form ?: candidate.form,
                    leagueRank = existing.leagueRank ?: candidate.leagueRank,
                    played = existing.played ?: candidate.played,
                    wins = existing.wins ?: candidate.wins,
                    draws = existing.draws ?: candidate.draws,
                    losses = existing.losses ?: candidate.losses,
                    goalsFor = existing.goalsFor ?: candidate.goalsFor,
                    goalsAgainst = existing.goalsAgainst ?: candidate.goalsAgainst,
                    points = existing.points ?: candidate.points
                )
            }
        }

        state.fixtures.forEach { f ->
            upsert(
                CompareTeamOption(
                    id = f.homeTeam.id,
                    name = f.homeTeam.name,
                    shortName = f.homeTeam.shortName,
                    leagueName = f.leagueName,
                    leagueSlug = f.leagueSlug,
                    logoUrl = f.homeTeam.logoUrl,
                    form = f.homeTeam.form,
                    leagueRank = f.homeTeam.leagueRank,
                    played = f.homeTeam.played,
                    wins = f.homeTeam.wins,
                    draws = f.homeTeam.draws,
                    losses = f.homeTeam.losses,
                    goalsFor = f.homeTeam.goalsFor,
                    goalsAgainst = f.homeTeam.goalsAgainst,
                    points = f.homeTeam.points
                )
            )
            upsert(
                CompareTeamOption(
                    id = f.awayTeam.id,
                    name = f.awayTeam.name,
                    shortName = f.awayTeam.shortName,
                    leagueName = f.leagueName,
                    leagueSlug = f.leagueSlug,
                    logoUrl = f.awayTeam.logoUrl,
                    form = f.awayTeam.form,
                    leagueRank = f.awayTeam.leagueRank,
                    played = f.awayTeam.played,
                    wins = f.awayTeam.wins,
                    draws = f.awayTeam.draws,
                    losses = f.awayTeam.losses,
                    goalsFor = f.awayTeam.goalsFor,
                    goalsAgainst = f.awayTeam.goalsAgainst,
                    points = f.awayTeam.points
                )
            )
        }
        state.standingsRows.forEach { row ->
            upsert(
                CompareTeamOption(
                    id = "st_${row.normalizedName}",
                    name = row.teamName,
                    shortName = row.shortName.ifBlank { row.teamName.take(3).uppercase() },
                    leagueName = state.standingsLeagues.firstOrNull { it.slug == state.standingsLeagueSlug }?.name ?: state.standingsLeagueSlug,
                    leagueSlug = state.standingsLeagueSlug,
                    logoUrl = row.logoUrl,
                    leagueRank = row.rank,
                    played = row.played,
                    wins = row.wins,
                    draws = row.draws,
                    losses = row.losses,
                    goalsFor = row.goalsFor,
                    goalsAgainst = row.goalsAgainst,
                    points = row.points
                )
            )
        }
        allCatalogTeams.forEach { upsert(it) }

        map.values.sortedBy { it.name.lowercase() }
    }

    val leagueOptions = remember(teamCatalog) {
        teamCatalog
            .map { it.leagueSlug to it.leagueName }
            .filter { it.first.isNotBlank() && it.first != "custom" }
            .distinctBy { it.first }
            .sortedBy { it.second.lowercase() }
    }

    val upcomingQuickMatches = remember(state.fixtures) {
        state.fixtures.filter { it.status == MatchStatus.SCHEDULED }.take(8)
    }

    var homeTeam by remember {
        mutableStateOf(
            compareResult?.analysis?.fixture?.homeTeam?.let { t ->
                CompareTeamOption(
                    id = t.id, name = t.name, shortName = t.shortName,
                    leagueName = compareResult.analysis.fixture.leagueName,
                    leagueSlug = compareResult.analysis.fixture.leagueSlug,
                    logoUrl = t.logoUrl, form = t.form, leagueRank = t.leagueRank,
                    played = t.played, wins = t.wins, draws = t.draws, losses = t.losses,
                    goalsFor = t.goalsFor, goalsAgainst = t.goalsAgainst, points = t.points
                )
            }
        )
    }
    var awayTeam by remember {
        mutableStateOf(
            compareResult?.analysis?.fixture?.awayTeam?.let { t ->
                CompareTeamOption(
                    id = t.id, name = t.name, shortName = t.shortName,
                    leagueName = compareResult.analysis.fixture.leagueName,
                    leagueSlug = compareResult.analysis.fixture.leagueSlug,
                    logoUrl = t.logoUrl, form = t.form, leagueRank = t.leagueRank,
                    played = t.played, wins = t.wins, draws = t.draws, losses = t.losses,
                    goalsFor = t.goalsFor, goalsAgainst = t.goalsAgainst, points = t.points
                )
            }
        )
    }

    var pickingHome by remember { mutableStateOf<Boolean?>(null) } // true=home, false=away
    var validationError by remember { mutableStateOf<String?>(null) }

    if (pickingHome != null) {
        TeamPickerDialog(
            title = if (pickingHome == true) s.extras.selectHomeTeam else s.extras.selectAwayTeam,
            teams = teamCatalog,
            leagues = leagueOptions,
            isLoadingAllTeams = isLoadingAllTeams,
            onSelect = { chosen ->
                if (pickingHome == true) homeTeam = chosen else awayTeam = chosen
                validationError = null
                pickingHome = null
            },
            onDismiss = { pickingHome = null }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("compare_back_btn")
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = s.close,
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = s.extras.compareTeamsTitle,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = s.extras.compareTeamsSubtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Team Selection Card
            item {
                GoalBinCard(accentBorderColor = ext.positive.copy(alpha = 0.30f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TeamSlotButton(
                            label = s.extras.selectHomeTeam,
                            team = homeTeam,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("compare_pick_home_btn"),
                            onClick = { pickingHome = true }
                        )

                        IconButton(
                            onClick = {
                                val tmp = homeTeam
                                homeTeam = awayTeam
                                awayTeam = tmp
                            },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(ext.positiveContainer)
                                .border(1.dp, ext.positive.copy(alpha = 0.4f), CircleShape)
                                .testTag("compare_swap_btn")
                        ) {
                            Icon(
                                Icons.Default.SwapHoriz,
                                contentDescription = s.extras.swapTeams,
                                tint = ext.positive
                            )
                        }

                        TeamSlotButton(
                            label = s.extras.selectAwayTeam,
                            team = awayTeam,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("compare_pick_away_btn"),
                            onClick = { pickingHome = false }
                        )
                    }

                    validationError?.let { err ->
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.danger,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    Button(
                        onClick = {
                            val h = homeTeam
                            val a = awayTeam
                            when {
                                h == null || a == null -> {
                                    validationError = s.extras.selectDifferentTeamsError
                                }
                                h.name.trim().equals(a.name.trim(), ignoreCase = true) -> {
                                    validationError = s.extras.selectDifferentTeamsError
                                }
                                else -> {
                                    validationError = null
                                    onCheckBestOptions(h, a)
                                }
                            }
                        },
                        enabled = !isCheckingSchedule,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("compare_check_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        if (isCheckingSchedule) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = s.extras.checkingScheduleNotice,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Icon(Icons.Default.CompareArrows, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = s.extras.checkBestOptions,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }

            // Quick Upcoming Matches Chips
            if (upcomingQuickMatches.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = s.extras.quickFromUpcoming,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(upcomingQuickMatches, key = { it.id }) { fx ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, ext.border),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            val hOpt = CompareTeamOption(
                                                id = fx.homeTeam.id,
                                                name = fx.homeTeam.name,
                                                shortName = fx.homeTeam.shortName,
                                                leagueName = fx.leagueName,
                                                leagueSlug = fx.leagueSlug,
                                                logoUrl = fx.homeTeam.logoUrl,
                                                form = fx.homeTeam.form,
                                                leagueRank = fx.homeTeam.leagueRank,
                                                played = fx.homeTeam.played,
                                                wins = fx.homeTeam.wins,
                                                draws = fx.homeTeam.draws,
                                                losses = fx.homeTeam.losses,
                                                goalsFor = fx.homeTeam.goalsFor,
                                                goalsAgainst = fx.homeTeam.goalsAgainst,
                                                points = fx.homeTeam.points
                                            )
                                            val aOpt = CompareTeamOption(
                                                id = fx.awayTeam.id,
                                                name = fx.awayTeam.name,
                                                shortName = fx.awayTeam.shortName,
                                                leagueName = fx.leagueName,
                                                leagueSlug = fx.leagueSlug,
                                                logoUrl = fx.awayTeam.logoUrl,
                                                form = fx.awayTeam.form,
                                                leagueRank = fx.awayTeam.leagueRank,
                                                played = fx.awayTeam.played,
                                                wins = fx.awayTeam.wins,
                                                draws = fx.awayTeam.draws,
                                                losses = fx.awayTeam.losses,
                                                goalsFor = fx.awayTeam.goalsFor,
                                                goalsAgainst = fx.awayTeam.goalsAgainst,
                                                points = fx.awayTeam.points
                                            )
                                            homeTeam = hOpt
                                            awayTeam = aOpt
                                            validationError = null
                                            onCheckBestOptions(hOpt, aOpt)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        TeamBadge(fx.homeTeam.shortName, fx.homeTeam.logoUrl, 22)
                                        Text(
                                            text = "${fx.homeTeam.shortName} - ${fx.awayTeam.shortName}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        TeamBadge(fx.awayTeam.shortName, fx.awayTeam.logoUrl, 22)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Results Section
            if (compareResult != null) {
                val analysis = compareResult.analysis
                val f = analysis.fixture
                val upcoming = compareResult.upcomingFixture

                // Scheduled Upcoming Match OR No Match Notice Banner
                item {
                    if (upcoming != null) {
                        UpcomingScheduledMatchCard(
                            fixture = upcoming,
                            language = lang,
                            oddsFormat = oddsFormat,
                            onOpenMatch = { onOpenUpcomingMatch(upcoming) }
                        )
                    } else {
                        GoalBinCard(accentBorderColor = ext.warning.copy(alpha = 0.50f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ext.warningContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.EventBusy,
                                        contentDescription = s.extras.noScheduledMatchTitle,
                                        tint = ext.warning,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = s.extras.noScheduledMatchTitle,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = ext.warning
                                    )
                                    Text(
                                        text = s.extras.noScheduledMatchBody,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Head-to-Head Summary & xG Card
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.surfaceVariant,
                                        MaterialTheme.colorScheme.surface
                                    )
                                )
                            )
                            .border(1.dp, ext.positive.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
                            .padding(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(f.leagueName, ext.infoContainer, ext.info)
                                if (compareResult.isCustomMatchup) {
                                    StatusPill(s.extras.compareCustomTeamBadge, ext.warningContainer, ext.warning)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    TeamBadge(f.homeTeam.name, f.homeTeam.logoUrl, 48)
                                    Text(
                                        text = f.homeTeam.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    f.homeTeam.leagueRank?.let { r ->
                                        Text(
                                            text = "#${LocalizedFormatter.formatInt(r, lang)}",
                                            style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = s.xgAnalysis,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${LocalizedFormatter.formatDecimal(analysis.expectedHomeGoals, lang)} – ${LocalizedFormatter.formatDecimal(analysis.expectedAwayGoals, lang)}",
                                        style = MaterialTheme.typography.titleLarge.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    TeamBadge(f.awayTeam.name, f.awayTeam.logoUrl, 48)
                                    Text(
                                        text = f.awayTeam.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    f.awayTeam.leagueRank?.let { r ->
                                        Text(
                                            text = "#${LocalizedFormatter.formatInt(r, lang)}",
                                            style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            ProbabilityTriBar(
                                homeProb = analysis.homeWinProb,
                                drawProb = analysis.drawProb,
                                awayProb = analysis.awayWinProb,
                                language = lang
                            )

                            if (analysis.likelyScorelines.isNotEmpty()) {
                                ScorelineGrid(analysis.likelyScorelines.take(4), lang)
                            }
                        }
                    }
                }

                // Tier 1: SAFE
                item {
                    TierSectionCard(
                        title = s.extras.tierSafeTitle,
                        subtitle = s.extras.tierSafeSubtitle,
                        icon = Icons.Default.CheckCircle,
                        accent = ext.positive,
                        containerBg = ext.positiveContainer,
                        markets = compareResult.safeOptions,
                        homeShort = f.homeTeam.shortName,
                        awayShort = f.awayTeam.shortName,
                        language = lang,
                        oddsFormat = oddsFormat,
                        emptyText = s.extras.compareNoMatchesForTier
                    )
                }

                // Tier 2: NORMAL
                item {
                    TierSectionCard(
                        title = s.extras.tierNormalTitle,
                        subtitle = s.extras.tierNormalSubtitle,
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        accent = ext.info,
                        containerBg = ext.infoContainer,
                        markets = compareResult.normalOptions,
                        homeShort = f.homeTeam.shortName,
                        awayShort = f.awayTeam.shortName,
                        language = lang,
                        oddsFormat = oddsFormat,
                        emptyText = s.extras.compareNoMatchesForTier
                    )
                }

                // Tier 3: SLIGHTLY RISKY
                item {
                    TierSectionCard(
                        title = s.extras.tierSlightlyRiskyTitle,
                        subtitle = s.extras.tierSlightlyRiskySubtitle,
                        icon = Icons.Default.Bolt,
                        accent = ext.warning,
                        containerBg = ext.warningContainer,
                        markets = compareResult.slightlyRiskyOptions,
                        homeShort = f.homeTeam.shortName,
                        awayShort = f.awayTeam.shortName,
                        language = lang,
                        oddsFormat = oddsFormat,
                        emptyText = s.extras.compareNoMatchesForTier
                    )
                }

                // Optional Gemini AI Matchup Verdict
                item {
                    GoalBinCard(accentBorderColor = ext.modelAccent.copy(alpha = 0.35f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = s.extras.compareAiInsightTitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            if (compareResult.aiVerdict != null) {
                                OutlinedButton(
                                    onClick = onTranslateAiVerdict,
                                    enabled = !compareResult.isTranslatingVerdict && !compareResult.isGeneratingVerdict,
                                    border = BorderStroke(1.dp, ext.modelAccent.copy(alpha = 0.55f)),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("compare_translate_verdict_btn")
                                ) {
                                    if (compareResult.isTranslatingVerdict) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = ext.modelAccent
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = s.extras.translateVerdictBtn,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ext.modelAccent
                                        )
                                    } else {
                                        Icon(
                                            Icons.Default.Translate,
                                            contentDescription = s.extras.translateVerdictBtn,
                                            tint = ext.modelAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = s.extras.translateVerdictBtn,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ext.modelAccent
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onGenerateAiVerdict,
                            enabled = !compareResult.isGeneratingVerdict && !compareResult.isTranslatingVerdict,
                            border = BorderStroke(1.dp, ext.modelAccent.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("compare_ai_verdict_btn")
                        ) {
                            if (compareResult.isGeneratingVerdict) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = ext.modelAccent
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(s.generatingAiReport, color = ext.modelAccent)
                            } else {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = ext.modelAccent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(s.extras.compareAiInsightBtn, color = ext.modelAccent)
                            }
                        }

                        compareResult.verdictError?.let { err ->
                            Spacer(Modifier.height(8.dp))
                            Text(err, style = MaterialTheme.typography.bodySmall, color = ext.warning)
                        }

                        compareResult.aiVerdict?.let { verdict ->
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = verdict,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(92.dp)) }
        }
    }
}

@Composable
private fun TeamSlotButton(
    label: String,
    team: CompareTeamOption?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = GoalBinThemeDefaults.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (team != null) ext.positive.copy(alpha = 0.45f) else ext.border),
        modifier = modifier
            .heightIn(min = 96.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
        ) {
            if (team != null) {
                TeamBadge(team.name, team.logoUrl, 34)
                Text(
                    text = team.name,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Search, contentDescription = label, tint = ext.textMuted, modifier = Modifier.size(18.dp))
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TierSectionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    containerBg: Color,
    markets: List<EvaluatedMarket>,
    homeShort: String,
    awayShort: String,
    language: AppLanguage,
    oddsFormat: OddsFormat,
    emptyText: String
) {
    val s = LocalAppStrings.current
    val ext = GoalBinThemeDefaults.colors

    GoalBinCard(accentBorderColor = accent.copy(alpha = 0.42f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(containerBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = accent
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = ext.borderSubtle)

        if (markets.isEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = emptyText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            markets.forEachIndexed { idx, m ->
                val mLoc = DynamicTextLocalizer.marketName(m.marketKey, m.marketName, s)
                val sLoc = DynamicTextLocalizer.selectionLabel(m.marketKey, m.selectionKey, m.selectionLabel, s, homeShort, awayShort)
                if (idx > 0) HorizontalDivider(color = ext.borderSubtle)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = mLoc,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = sLoc,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = LocalizedFormatter.formatPercent(m.estimatedProbability * 100, language),
                                style = MaterialTheme.typography.titleSmall.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
                                color = accent
                            )
                            Text(
                                text = "@ ${LocalizedFormatter.formatOdds(m.fairOdds, oddsFormat, language)}",
                                style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                            )
                        }
                        RiskBadge(m.riskLevel)
                    }
                }
            }
        }
    }
}

@Composable
private fun UpcomingScheduledMatchCard(
    fixture: FixtureSummary,
    language: AppLanguage,
    oddsFormat: OddsFormat,
    onOpenMatch: () -> Unit
) {
    val s = LocalAppStrings.current
    val ext = GoalBinThemeDefaults.colors

    GoalBinCard(accentBorderColor = ext.positive.copy(alpha = 0.65f)) {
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
                    Icons.Default.EventAvailable,
                    contentDescription = s.extras.upcomingMatchFoundBadge,
                    tint = ext.positive,
                    modifier = Modifier.size(18.dp)
                )
                StatusPill(s.extras.upcomingMatchFoundBadge, ext.positiveContainer, ext.positive)
            }
            StatusPill(fixture.leagueName, ext.infoContainer, ext.info)
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TeamBadge(fixture.homeTeam.name, fixture.homeTeam.logoUrl, 36)
                Text(
                    text = fixture.homeTeam.name,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.padding(horizontal = 8.dp)
            ) {
                val scoreText = if (fixture.homeScore != null && fixture.awayScore != null) {
                    "${LocalizedFormatter.formatInt(fixture.homeScore, language)} - ${LocalizedFormatter.formatInt(fixture.awayScore, language)}"
                } else {
                    s.vsLabel
                }
                Text(
                    text = scoreText,
                    style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
                    color = ext.positive
                )
                Text(
                    text = LocalizedFormatter.formatDateTime(fixture.kickoffUtc, language),
                    style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                if (!fixture.venue.isNullOrBlank()) {
                    Text(
                        text = fixture.venue,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TeamBadge(fixture.awayTeam.name, fixture.awayTeam.logoUrl, 36)
                Text(
                    text = fixture.awayTeam.name,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (fixture.homeBookOdds != null || fixture.drawBookOdds != null || fixture.awayBookOdds != null) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StatusPill("1: ${LocalizedFormatter.formatOdds(fixture.homeBookOdds, oddsFormat, language)}", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurface)
                StatusPill("X: ${LocalizedFormatter.formatOdds(fixture.drawBookOdds, oddsFormat, language)}", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurface)
                StatusPill("2: ${LocalizedFormatter.formatOdds(fixture.awayBookOdds, oddsFormat, language)}", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurface)
            }
        }

        Spacer(Modifier.height(10.dp))
        Button(
            onClick = onOpenMatch,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("compare_open_upcoming_btn"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ext.positiveContainer,
                contentColor = ext.positive
            )
        ) {
            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = s.extras.openFullMatchDetail,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}

@Composable
private fun TeamPickerDialog(
    title: String,
    teams: List<CompareTeamOption>,
    leagues: List<Pair<String, String>>,
    isLoadingAllTeams: Boolean,
    onSelect: (CompareTeamOption) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val ext = GoalBinThemeDefaults.colors
    var query by remember { mutableStateOf("") }
    var selectedLeagueSlug by remember { mutableStateOf<String?>(null) }
    val filtered = remember(teams, query, selectedLeagueSlug) {
        val q = query.trim().lowercase()
        teams.filter { team ->
            val leagueOk = selectedLeagueSlug == null || team.leagueSlug == selectedLeagueSlug
            val queryOk = q.isEmpty() ||
                team.name.lowercase().contains(q) ||
                team.shortName.lowercase().contains(q) ||
                team.leagueName.lowercase().contains(q)
            leagueOk && queryOk
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 32.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, ext.border)
        ) {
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
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = s.close, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(s.extras.searchTeamPlaceholder, color = ext.textMuted) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        focusedBorderColor = ext.positive,
                        unfocusedBorderColor = ext.border
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("team_picker_search")
                )

                if (isLoadingAllTeams) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = ext.positive
                        )
                        Text(
                            text = s.extras.loadingAllTeamsNotice,
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.textMuted
                        )
                    }
                }

                if (leagues.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        item(key = "all_leagues") {
                            val active = selectedLeagueSlug == null
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (active) ext.positive else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, if (active) ext.positive else ext.border),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { selectedLeagueSlug = null }
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = s.extras.allLeaguesChip,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        items(leagues, key = { it.first }) { (slug, name) ->
                            val active = selectedLeagueSlug == slug
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (active) ext.positive else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, if (active) ext.positive else ext.border),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { selectedLeagueSlug = if (active) null else slug }
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = name,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // Custom team entry option if query doesn't match an exact club name
                val trimmed = query.trim()
                if (trimmed.length >= 2 && teams.none { it.name.equals(trimmed, ignoreCase = true) }) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ext.positiveContainer,
                        border = BorderStroke(1.dp, ext.positive.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onSelect(
                                    CompareTeamOption(
                                        id = "custom_${trimmed.lowercase().replace(" ", "_")}",
                                        name = trimmed,
                                        shortName = trimmed.take(3).uppercase(),
                                        leagueName = s.extras.compareCustomTeamBadge,
                                        leagueSlug = "custom",
                                        isCustom = true
                                    )
                                )
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${s.extras.customTeamHint}: $trimmed",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = s.extras.useCustomTeam,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = ext.positive
                            )
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filtered, key = { "${it.id}_${it.name}" }) { team ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelect(team) }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TeamBadge(team.name, team.logoUrl, 30)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = team.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append(team.leagueName)
                                        if (team.leagueRank != null) append(" · #${team.leagueRank}")
                                        if (team.wins != null && team.draws != null && team.losses != null) {
                                            append(" · ${team.wins}-${team.draws}-${team.losses}")
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
