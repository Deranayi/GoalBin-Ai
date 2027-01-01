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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.LocalizedFormatter
import com.example.domain.model.FixtureSummary
import com.example.ui.FixtureFilter
import com.example.ui.MainUiState
import com.example.ui.components.BroadcastSegmentedToggle
import com.example.ui.components.CompetitionsSection
import com.example.ui.components.EmptyAnalyticsState
import com.example.ui.components.FixtureRowCard
import com.example.ui.components.IsometricPitchEmptyState
import com.example.ui.components.ShimmerSkeletonCard
import com.example.ui.components.StandingsSection
import com.example.ui.components.StatusPill
import com.example.ui.theme.GoalBinThemeDefaults
import com.example.ui.theme.goalBinAnimatedEntry

@Composable
fun MatchesScreen(
    state: MainUiState,
    fixtures: List<FixtureSummary>,
    onSearchChange: (String) -> Unit,
    onFilterChange: (FixtureFilter) -> Unit,
    onLeagueChange: (String?) -> Unit,
    onRefresh: () -> Unit,
    onOpenFixture: (FixtureSummary) -> Unit,
    onToggleFavorite: (FixtureSummary) -> Unit,
    onSetShowStandings: (Boolean) -> Unit = {},
    onSelectStandingsLeague: (String, Boolean) -> Unit = { _, _ -> },
    onOpenCompareTeams: () -> Unit = {},
    onRefreshCompetitions: () -> Unit = {}
) {
    val s = LocalAppStrings.current
    val ext = GoalBinThemeDefaults.colors
    val lang = state.settings.language
    val availableLeagues = state.fixtures.map { it.leagueSlug to it.leagueName }.distinctBy { it.first }
    var showCompetitions by rememberSaveable { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(state.showStandingsInMatches) {
        if (state.showStandingsInMatches) showCompetitions = false
    }
    val showingStandings = state.showStandingsInMatches && !showCompetitions
    val showingCompetitions = showCompetitions && !state.showStandingsInMatches
    val leaguesTabLabel = when (lang) {
        AppLanguage.PERSIAN -> "رقابت‌ها"
        AppLanguage.SORANI -> "خولەکان"
        AppLanguage.ENGLISH -> "Leagues"
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        showingCompetitions -> leaguesTabLabel
                        showingStandings -> s.standings.title
                        else -> s.navMatches
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                val badgeCount = when {
                    showingCompetitions -> state.competitions.size
                    showingStandings -> state.standingsRows.size
                    else -> fixtures.size
                }
                if (badgeCount > 0) {
                    StatusPill(
                        text = LocalizedFormatter.formatInt(badgeCount, lang),
                        containerColor = ext.positiveContainer,
                        contentColor = ext.positive
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onOpenCompareTeams, modifier = Modifier.testTag("matches_compare_btn")) {
                    Icon(
                        Icons.Default.CompareArrows,
                        contentDescription = s.extras.compareTeamsTitle,
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (!showingStandings && !showingCompetitions) {
                    IconButton(onClick = onRefresh, modifier = Modifier.testTag("matches_refresh_btn")) {
                        if (state.isSyncing) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = ext.positive)
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = s.refresh, tint = ext.positive)
                        }
                    }
                }
            }
        }

        // Broadcast sliding pill toggle: Matches | Standings | Leagues
        BroadcastSegmentedToggle(
            items = listOf(
                s.standings.tabFixtures to "matches_tab_fixtures",
                s.standings.tabStandings to "matches_tab_standings",
                leaguesTabLabel to "matches_tab_leagues"
            ),
            selectedIndex = when {
                showingCompetitions -> 2
                showingStandings -> 1
                else -> 0
            },
            onSelect = { idx ->
                when (idx) {
                    0 -> { showCompetitions = false; onSetShowStandings(false) }
                    1 -> { showCompetitions = false; onSetShowStandings(true) }
                    2 -> { onSetShowStandings(false); showCompetitions = true }
                }
            },
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(Modifier.height(10.dp))

        if (showingCompetitions) {
            CompetitionsSection(
                competitions = state.competitions,
                isDiscovering = state.isDiscoveringCompetitions,
                lastDiscoveryUtc = state.competitionsLastDiscoveryUtc,
                discoveryError = state.competitionsDiscoveryError,
                language = lang,
                onRefresh = onRefreshCompetitions,
                onViewMatchesForSlug = { slug ->
                    showCompetitions = false
                    onSetShowStandings(false)
                    onLeagueChange(slug)
                }
            )
        } else if (showingStandings) {
            StandingsSection(
                leagues = state.standingsLeagues,
                selectedLeagueSlug = state.standingsLeagueSlug,
                rows = state.standingsRows,
                isLoading = state.isLoadingStandings,
                error = state.standingsError,
                highlightTeams = state.standingsHighlightTeams,
                language = lang,
                onSelectLeague = { slug -> onSelectStandingsLeague(slug, false) },
                onRefresh = { onSelectStandingsLeague(state.standingsLeagueSlug, true) }
            )
        } else {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchChange,
                placeholder = {
                    Text(
                        s.searchPlaceholder,
                        color = ext.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = s.searchPlaceholder,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = s.close,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(22.dp),
                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    focusedBorderColor = ext.positive.copy(alpha = 0.65f),
                    unfocusedBorderColor = ext.border,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                    cursorColor = ext.positive
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("matches_search_input")
            )

            Spacer(Modifier.height(6.dp))

            // Status filter pill row
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val filters = listOf(
                    FixtureFilter.ALL to s.all,
                    FixtureFilter.LIVE to s.live,
                    FixtureFilter.UPCOMING to s.upcoming,
                    FixtureFilter.FINISHED to s.finished,
                    FixtureFilter.FAVORITES to s.favorites
                )
                items(filters) { (filter, label) ->
                    ObsidianFilterPill(
                        label = label,
                        selected = state.activeFilter == filter,
                        onClick = { onFilterChange(filter) },
                        modifier = Modifier.testTag("filter_${filter.name.lowercase()}")
                    )
                }
            }

            // League filter pill row
            if (availableLeagues.size > 1) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        ObsidianFilterPill(
                            label = s.all,
                            selected = state.selectedLeagueSlug == null,
                            onClick = { onLeagueChange(null) }
                        )
                    }
                    items(availableLeagues, key = { it.first }) { (slug, name) ->
                        ObsidianFilterPill(
                            label = name,
                            selected = state.selectedLeagueSlug == slug,
                            onClick = { onLeagueChange(if (state.selectedLeagueSlug == slug) null else slug) }
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (state.isSyncing && fixtures.isEmpty()) {
                    items(5) { ShimmerSkeletonCard() }
                } else if (fixtures.isEmpty()) {
                    item {
                        IsometricPitchEmptyState(
                            title = s.noMatchesTitle,
                            body = s.noMatchesBody,
                            actionLabel = s.refresh,
                            onAction = onRefresh,
                            modifier = Modifier.goalBinAnimatedEntry(index = 0, triggerKey = "matches_empty")
                        )
                    }
                } else {
                    items(fixtures, key = { it.id }) { fixture ->
                        val fxIdx = fixtures.indexOf(fixture).coerceAtLeast(0)
                        Box(
                            modifier = Modifier
                                .animateItem()
                                .goalBinAnimatedEntry(index = fxIdx, triggerKey = "fx_${fixture.id}_${state.activeFilter.name}")
                        ) {
                            FixtureRowCard(
                                fixture = fixture,
                                language = lang,
                                oddsFormat = state.settings.oddsFormat,
                                onClick = { onOpenFixture(fixture) },
                                onToggleFavorite = { onToggleFavorite(fixture) }
                            )
                        }
                    }
                    item { Spacer(Modifier.height(92.dp)) }
                }
            }
        }
    }
}

@Composable
private fun ObsidianFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = GoalBinThemeDefaults.colors
    val bg = if (selected) ext.positiveContainer else MaterialTheme.colorScheme.surfaceVariant
    val borderColor = if (selected) ext.positive.copy(alpha = 0.85f) else ext.border
    val textColor = if (selected) ext.positive else MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = bg,
            border = BorderStroke(if (selected) 1.2.dp else 1.dp, borderColor)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = textColor,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
            )
        }
    }
}

