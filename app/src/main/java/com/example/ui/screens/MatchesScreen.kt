package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalAppStrings
import com.example.domain.model.FixtureSummary
import com.example.ui.FixtureFilter
import com.example.ui.MainUiState
import com.example.ui.components.EmptyAnalyticsState
import com.example.ui.components.FixtureRowCard
import com.example.ui.components.ShimmerSkeletonCard

@Composable
fun MatchesScreen(
    state: MainUiState,
    fixtures: List<FixtureSummary>,
    onSearchChange: (String) -> Unit,
    onFilterChange: (FixtureFilter) -> Unit,
    onLeagueChange: (String?) -> Unit,
    onRefresh: () -> Unit,
    onOpenFixture: (FixtureSummary) -> Unit,
    onToggleFavorite: (FixtureSummary) -> Unit
) {
    val s = LocalAppStrings.current
    val availableLeagues = state.fixtures.map { it.leagueSlug to it.leagueName }.distinctBy { it.first }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(s.navMatches, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
            IconButton(onClick = onRefresh, modifier = Modifier.testTag("matches_refresh_btn")) {
                if (state.isSyncing) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.Refresh, contentDescription = s.refresh)
                }
            }
        }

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
            shape = RoundedCornerShape(14.dp),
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
                        language = state.settings.language,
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
