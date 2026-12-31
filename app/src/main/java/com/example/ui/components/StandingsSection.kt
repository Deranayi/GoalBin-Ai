package com.example.ui.components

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
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.LocalizedFormatter
import com.example.data.remote.FreeFootballParsers
import com.example.data.remote.StandingsEntry
import com.example.domain.model.LeagueInfo
import com.example.ui.theme.GoalBinThemeDefaults
import com.example.ui.theme.TabularNumberStyle

@Composable
fun StandingsSection(
    leagues: List<LeagueInfo>,
    selectedLeagueSlug: String,
    rows: List<StandingsEntry>,
    isLoading: Boolean,
    error: String?,
    highlightTeams: Set<String>,
    language: AppLanguage,
    onSelectLeague: (String) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val ext = GoalBinThemeDefaults.colors
    val selectedLeague = leagues.firstOrNull { it.slug == selectedLeagueSlug }
    val normalizedHighlights = highlightTeams.map { FreeFootballParsers.normalizeTeamName(it) }.toSet()

    Column(modifier = modifier.fillMaxSize()) {
        // League Selector Pills
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(leagues, key = { it.slug }) { league ->
                val isSelected = league.slug == selectedLeagueSlug
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) MaterialTheme.colorScheme.primary else ext.border
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable { onSelectLeague(league.slug) }
                        .testTag("standings_league_${league.slug}")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = league.name,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // PitchIQ Tactical League Header Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.surfaceContainerHigh,
                                    MaterialTheme.colorScheme.surfaceVariant
                                )
                            )
                        )
                        .border(1.dp, ext.positive.copy(alpha = 0.28f), RoundedCornerShape(20.dp))
                ) {
                    PitchTacticalLinesOverlay(
                        modifier = Modifier.matchParentSize(),
                        lineColor = ext.positive.copy(alpha = 0.12f)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(ext.positiveContainer)
                                    .border(1.dp, ext.positive.copy(alpha = 0.4f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.EmojiEvents,
                                    contentDescription = s.standings.title,
                                    tint = ext.positive,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = selectedLeague?.name ?: selectedLeagueSlug,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    selectedLeague?.country?.let {
                                        Text(
                                            text = it,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ext.textMuted
                                        )
                                    }
                                    StatusPill(
                                        text = s.standings.liveTableBadge,
                                        containerColor = ext.positiveContainer,
                                        contentColor = ext.positive
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, ext.border)
                        ) {
                            IconButton(
                                onClick = onRefresh,
                                modifier = Modifier.testTag("standings_refresh_btn")
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = ext.positive
                                    )
                                } else {
                                    Icon(
                                        Icons.Default.Refresh,
                                        contentDescription = s.refresh,
                                        tint = ext.positive
                                    )
                                }
                            }
                        }
                    }
                }
            }

            when {
                isLoading && rows.isEmpty() -> {
                    items(6) { ShimmerSkeletonCard() }
                }
                error != null && rows.isEmpty() -> {
                    item {
                        EmptyAnalyticsState(
                            title = s.standings.title,
                            body = s.standings.error
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = onRefresh,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("standings_retry_btn")
                        ) {
                            Text(s.retry, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                rows.isEmpty() -> {
                    item {
                        EmptyAnalyticsState(
                            title = s.standings.title,
                            body = s.standings.empty
                        )
                    }
                }
                else -> {
                    item {
                        GoalBinCard(
                            accentBorderColor = ext.border,
                            modifier = Modifier.testTag("standings_table_card")
                        ) {
                            // Broadcast Table Header Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f))
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = s.standings.colPos,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ext.textMuted,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.width(24.dp)
                                )
                                Text(
                                    text = s.standings.colTeam,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ext.textMuted,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 6.dp)
                                )
                                StatHeaderCell(s.standings.colPlayed, 24.dp)
                                StatHeaderCell(s.standings.colWon, 24.dp)
                                StatHeaderCell(s.standings.colDraw, 24.dp)
                                StatHeaderCell(s.standings.colLost, 24.dp)
                                StatHeaderCell(s.standings.colGd, 30.dp)
                                Text(
                                    text = s.standings.colPts,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ext.positive,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.width(30.dp)
                                )
                            }
                            HorizontalDivider(color = ext.borderSubtle)

                            val totalRows = rows.size
                            rows.forEachIndexed { idx, entry ->
                                val zoneColor = resolveZoneColor(entry, totalRows, ext.positive, ext.info, ext.liveRed)
                                val isHighlighted = entry.normalizedName in normalizedHighlights
                                val gd = entry.goalsFor - entry.goalsAgainst
                                val gdText = when {
                                    gd > 0 -> "+${LocalizedFormatter.formatInt(gd, language)}"
                                    else -> LocalizedFormatter.formatInt(gd, language)
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            when {
                                                isHighlighted -> ext.positive.copy(alpha = 0.14f)
                                                idx % 2 == 1 -> MaterialTheme.colorScheme.surface.copy(alpha = 0.35f)
                                                else -> Color.Transparent
                                            }
                                        )
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Zone indicator strip
                                    Box(
                                        modifier = Modifier
                                            .width(3.dp)
                                            .height(26.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(zoneColor ?: Color.Transparent)
                                    )
                                    Spacer(Modifier.width(2.dp))
                                    // Rank
                                    Text(
                                        text = LocalizedFormatter.formatInt(entry.rank, language),
                                        style = MaterialTheme.typography.labelMedium.merge(TabularNumberStyle).copy(
                                            fontWeight = if (entry.rank <= 4 || isHighlighted) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = zoneColor ?: MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.width(24.dp)
                                    )
                                    // Team badge + name
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TeamBadge(entry.teamName, entry.logoUrl, 22)
                                        Text(
                                            text = entry.teamName,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = if (isHighlighted || entry.rank == 1) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (isHighlighted) ext.positive else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    StatValueCell(LocalizedFormatter.formatInt(entry.played, language), 24.dp)
                                    StatValueCell(LocalizedFormatter.formatInt(entry.wins, language), 24.dp)
                                    StatValueCell(LocalizedFormatter.formatInt(entry.draws, language), 24.dp)
                                    StatValueCell(LocalizedFormatter.formatInt(entry.losses, language), 24.dp)
                                    Text(
                                        text = gdText,
                                        style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                                        color = when {
                                            gd > 0 -> ext.positive
                                            gd < 0 -> ext.liveRed
                                            else -> ext.textMuted
                                        },
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        modifier = Modifier.width(30.dp)
                                    )
                                    Text(
                                        text = LocalizedFormatter.formatInt(entry.points, language),
                                        style = MaterialTheme.typography.labelMedium.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
                                        color = if (isHighlighted) ext.positive else MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        modifier = Modifier.width(30.dp)
                                    )
                                }

                                if (idx < rows.lastIndex) {
                                    HorizontalDivider(color = ext.borderSubtle.copy(alpha = 0.55f))
                                }
                            }
                        }
                    }

                    // Zone Legend
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LegendDotItem(ext.positive, s.standings.legendUcl)
                            LegendDotItem(ext.info, s.standings.legendUel)
                            LegendDotItem(ext.liveRed, s.standings.legendRelegation)
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(92.dp)) }
        }
    }
}

@Composable
private fun StatHeaderCell(label: String, width: androidx.compose.ui.unit.Dp) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = GoalBinThemeDefaults.colors.textMuted,
        textAlign = TextAlign.Center,
        maxLines = 1,
        modifier = Modifier.width(width)
    )
}

@Composable
private fun StatValueCell(value: String, width: androidx.compose.ui.unit.Dp) {
    Text(
        text = value,
        style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        maxLines = 1,
        modifier = Modifier.width(width)
    )
}

@Composable
private fun LegendDotItem(color: Color, label: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = GoalBinThemeDefaults.colors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun resolveZoneColor(
    entry: StandingsEntry,
    totalRows: Int,
    positive: Color,
    info: Color,
    danger: Color
): Color? {
    val noteLower = entry.note?.lowercase().orEmpty()
    if (noteLower.isNotBlank()) {
        return when {
            noteLower.contains("champions") || noteLower.contains("promotion") || noteLower.contains("libertadores") -> positive
            noteLower.contains("europa") || noteLower.contains("conference") || noteLower.contains("playoff") -> info
            noteLower.contains("relegation") -> danger
            else -> null
        }
    }
    return when {
        totalRows >= 12 && entry.rank <= 4 -> positive
        totalRows >= 12 && entry.rank in 5..6 -> info
        totalRows >= 12 && entry.rank > totalRows - 3 -> danger
        else -> null
    }
}
