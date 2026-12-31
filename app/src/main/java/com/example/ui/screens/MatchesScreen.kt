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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.LocalizedFormatter
import com.example.domain.model.FixtureSummary
import com.example.ui.FixtureFilter
import com.example.ui.MainUiState
import com.example.ui.components.EmptyAnalyticsState
import com.example.ui.components.FixtureRowCard
import com.example.ui.components.ShimmerSkeletonCard
import com.example.ui.components.StandingsSection
import com.example.ui.components.StatusPill
import com.example.ui.theme.GoalBinThemeDefaults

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
    onSelectStandingsLeague: (String, Boolean) -> Unit = { _, _ -> }
) {
    val s = LocalAppStrings.current
    val ext = GoalBinThemeDefaults.colors
    val lang = state.settings.language
    val availableLeagues = state.fixtures.map { it.leagueSlug to it.leagueName }.distinctBy { it.first }
    val showingStandings = state.showStandingsInMatches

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
                    text = if (showingStandings) s.standings.title else s.navMatches,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                val badgeCount = if (showingStandings) state.standingsRows.size else fixtures.size
                if (badgeCount > 0) {
                    StatusPill(
                        text = LocalizedFormatter.formatInt(badgeCount, lang),
                        containerColor = ext.positiveContainer,
                        contentColor = ext.positive
                    )
                }
            }
            if (!showingStandings) {
                IconButton(onClick = onRefresh, modifier = Modifier.testTag("matches_refresh_btn")) {
                    if (state.isSyncing) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = ext.positive)
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = s.refresh, tint = ext.positive)
                    }
                }
            }
        }

        // PitchIQ Pill Segmented Toggle: Matches | Standings
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, ext.border)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    Triple(false, s.standings.tabFixtures, "matches_tab_fixtures"),
                    Triple(true, s.standings.tabStandings, "matches_tab_standings")
                ).forEach { (isStandingsTab, label, tag) ->
                    val selected = showingStandings == isStandingsTab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .clickable { onSetShowStandings(isStandingsTab) }
                            .testTag(tag),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        if (showingStandings) {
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
                placeholder = { Text(s.searchPlaceholder) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = s.searchPlaceholder) },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Default.Close, contentDescription = s.close)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("matches_search_input")
            )

            Spacer(Modifier.height(8.dp))

            // Status filter chips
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
                    FilterChip(
                        selected = state.activeFilter == filter,
                        onClick = { onFilterChange(filter) },
                        label = { Text(label) },
                        modifier = Modifier.testTag("filter_${filter.name.lowercase()}")
                    )
                }
            }

            // League filter row
            if (availableLeagues.size > 1) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item {
                        FilterChip(
                            selected = state.selectedLeagueSlug == null,
                            onClick = { onLeagueChange(null) },
                            label = { Text(s.all) }
                        )
                    }
                    items(availableLeagues, key = { it.first }) { (slug, name) ->
                        FilterChip(
                            selected = state.selectedLeagueSlug == slug,
                            onClick = { onLeagueChange(if (state.selectedLeagueSlug == slug) null else slug) },
                            label = { Text(name) }
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (state.isSyncing && fixtures.isEmpty()) {
                    items(5) { ShimmerSkeletonCard() }
                } else if (fixtures.isEmpty()) {
                    item {
                        EmptyAnalyticsState(
                            title = s.noMatchesTitle,
                            body = s.noMatchesBody
                        )
                    }
                } else {
                    items(fixtures, key = { it.id }) { fixture ->
                        FixtureRowCard(
                            fixture = fixture,
                            language = lang,
                            oddsFormat = state.settings.oddsFormat,
                            onClick = { onOpenFixture(fixture) },
                            onToggleFavorite = { onToggleFavorite(fixture) }
                        )
                    }
                    item { Spacer(Modifier.height(92.dp)) }
                }
            }
        }
    }
}
