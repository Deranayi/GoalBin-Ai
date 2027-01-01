package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalizedFormatter
import com.example.domain.model.CompetitionGender
import com.example.domain.model.CompetitionRecord
import com.example.domain.model.CompetitionStatus
import com.example.domain.model.CompetitionType
import com.example.domain.model.Confederation
import com.example.domain.model.DiscoveryChangeType
import com.example.ui.theme.GoalBinThemeDefaults
import com.example.ui.theme.TabularNumberStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class CompQuickFilter(val en: String, val fa: String, val ckb: String) {
    ALL("All", "همه", "هەموو"),
    WITH_FIXTURES("Has Fixtures", "دارای بازی", "یاریی هەیە"),
    DIV_1("1st Div", "لیگ برتر", "خولی یەکەم"),
    DIV_2("2nd Div", "دسته ۲", "خولی دووەم"),
    DIV_3_PLUS("3rd+", "دسته ۳+", "خولی سێیەم+"),
    REGIONAL("Regional", "منطقه‌ای", "هەرێمی"),
    CUPS("Cups", "جام‌ها", "جامەکان"),
    INTL_CLUB("Intl Club", "باشگاهی بین‌المللی", "یانەی نێودەوڵەتی"),
    NATIONAL("National & WCQ", "ملی و مقدماتی", "نیشتمانی و پاڵاوتن"),
    FRIENDLIES("Friendlies", "دوستانه", "دۆستانە"),
    WOMENS("Women", "بانوان", "ئافرەتان"),
    YOUTH("Youth & Reserve", "جوانان/رزرو", "لاوان/یەدەگ"),
    FUTSAL("Futsal", "فوتسال", "فوتساڵ"),
    BEACH("Beach Soccer", "ساحلی", "کەنار دەریا"),
    CHANGES("New/Renamed", "جدید/تغییرنام", "نوێ/ناوگۆڕاو"),
    INACTIVE("Inactive", "غیرفعال", "ناچالاک");

    fun label(lang: AppLanguage) = when (lang) {
        AppLanguage.PERSIAN -> fa
        AppLanguage.SORANI -> ckb
        AppLanguage.ENGLISH -> en
    }

    fun matches(c: CompetitionRecord): Boolean = when (this) {
        ALL -> true
        WITH_FIXTURES -> c.availableFixturesCount > 0
        DIV_1 -> c.competitionType == CompetitionType.FIRST_DIVISION || c.divisionLevel == 1
        DIV_2 -> c.competitionType == CompetitionType.SECOND_DIVISION || c.divisionLevel == 2
        DIV_3_PLUS -> c.competitionType in setOf(CompetitionType.THIRD_DIVISION, CompetitionType.FOURTH_DIVISION, CompetitionType.LOWER_DIVISION) || (c.divisionLevel != null && c.divisionLevel >= 3)
        REGIONAL -> c.competitionType == CompetitionType.REGIONAL_STATE_LEAGUE
        CUPS -> c.competitionType in setOf(CompetitionType.DOMESTIC_CUP, CompetitionType.LEAGUE_CUP, CompetitionType.SUPER_CUP, CompetitionType.FEDERATION_CUP, CompetitionType.PLAYOFF, CompetitionType.PRESEASON_INVITATIONAL)
        INTL_CLUB -> c.competitionType == CompetitionType.INTERNATIONAL_CLUB
        NATIONAL -> c.competitionType in setOf(CompetitionType.NATIONAL_TEAM, CompetitionType.WORLD_CUP_QUALIFIER, CompetitionType.CONTINENTAL_CHAMPIONSHIP)
        FRIENDLIES -> c.competitionType in setOf(CompetitionType.INTERNATIONAL_FRIENDLY, CompetitionType.CLUB_FRIENDLY)
        WOMENS -> c.gender == CompetitionGender.WOMEN || c.competitionType == CompetitionType.WOMENS
        YOUTH -> c.competitionType in setOf(CompetitionType.YOUTH, CompetitionType.RESERVE_DEVELOPMENT)
        FUTSAL -> c.competitionType == CompetitionType.FUTSAL
        BEACH -> c.competitionType == CompetitionType.BEACH_SOCCER
        CHANGES -> c.discoveryChange in setOf(DiscoveryChangeType.NEW, DiscoveryChangeType.RENAMED, DiscoveryChangeType.DISCONTINUED)
        INACTIVE -> c.status in setOf(CompetitionStatus.INACTIVE, CompetitionStatus.DISCONTINUED, CompetitionStatus.COMPLETED)
    }
}

@Composable
fun CompetitionsSection(
    competitions: List<CompetitionRecord>,
    isDiscovering: Boolean,
    lastDiscoveryUtc: Long?,
    discoveryError: String?,
    language: AppLanguage,
    onRefresh: () -> Unit,
    onViewMatchesForSlug: (String) -> Unit
) {
    val ext = GoalBinThemeDefaults.colors
    var search by remember { mutableStateOf("") }
    var selectedConf by remember { mutableStateOf<Confederation?>(null) }
    var quickFilter by remember { mutableStateOf(CompQuickFilter.ALL) }
    var expandedId by remember { mutableStateOf<String?>(null) }

    val confCounts = remember(competitions) {
        competitions.groupingBy { it.confederation }.eachCount()
    }
    val countryCount = remember(competitions) {
        competitions.map { it.country.lowercase(Locale.US) }.distinct().size
    }
    val activeWithFixturesCount = remember(competitions) {
        competitions.count { it.availableFixturesCount > 0 }
    }
    val newOrRenamedCount = remember(competitions) {
        competitions.count { it.discoveryChange in setOf(DiscoveryChangeType.NEW, DiscoveryChangeType.RENAMED) }
    }

    val filtered = remember(competitions, search, selectedConf, quickFilter) {
        val q = search.trim().lowercase(Locale.US)
        competitions.filter { c ->
            (selectedConf == null || c.confederation == selectedConf) &&
                quickFilter.matches(c) &&
                (q.isEmpty() ||
                    c.officialName.lowercase(Locale.US).contains(q) ||
                    c.country.lowercase(Locale.US).contains(q) ||
                    c.dataProvider.lowercase(Locale.US).contains(q) ||
                    c.alternativeNames.any { it.lowercase(Locale.US).contains(q) })
        }
    }

    val titleText = when (language) {
        AppLanguage.PERSIAN -> "پایگاه داده جهانی رقابت‌ها"
        AppLanguage.SORANI -> "بنکەی داتای جیهانی خولەکان"
        AppLanguage.ENGLISH -> "Global Competition Database"
    }
    val searchPlaceholder = when (language) {
        AppLanguage.PERSIAN -> "جستجوی لیگ، کشور، نام جایگزین یا منبع..."
        AppLanguage.SORANI -> "گەڕان بۆ خول، وڵات، ناوی دیکە یان سەرچاوە..."
        AppLanguage.ENGLISH -> "Search league, country, alias or provider..."
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Coverage Summary Card
        GoalBinCard(
            modifier = Modifier.padding(horizontal = 16.dp),
            accentBorderColor = ext.positive.copy(alpha = 0.25f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Public, contentDescription = null, tint = ext.positive, modifier = Modifier.size(20.dp))
                    Column {
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val metaLine = when (language) {
                            AppLanguage.PERSIAN -> "${LocalizedFormatter.formatInt(competitions.size, language)} رقابت · ${LocalizedFormatter.formatInt(countryCount, language)} کشور · ${LocalizedFormatter.formatInt(activeWithFixturesCount, language)} با بازی فعال"
                            AppLanguage.SORANI -> "${LocalizedFormatter.formatInt(competitions.size, language)} خول · ${LocalizedFormatter.formatInt(countryCount, language)} وڵات · ${LocalizedFormatter.formatInt(activeWithFixturesCount, language)} بە یاریی چالاک"
                            AppLanguage.ENGLISH -> "${competitions.size} competitions · $countryCount countries · $activeWithFixturesCount with live fixtures"
                        }
                        Text(
                            text = metaLine,
                            style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                            color = ext.textMuted
                        )
                    }
                }
                IconButton(
                    onClick = onRefresh,
                    enabled = !isDiscovering,
                    modifier = Modifier.testTag("competitions_refresh_btn")
                ) {
                    if (isDiscovering) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = ext.positive)
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = "Discover competitions", tint = ext.positive)
                    }
                }
            }
            if (newOrRenamedCount > 0 || discoveryError != null || lastDiscoveryUtc != null) {
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (newOrRenamedCount > 0) {
                        StatusPill(
                            text = "$newOrRenamedCount New/Renamed",
                            containerColor = ext.infoContainer,
                            contentColor = ext.info
                        )
                    }
                    if (lastDiscoveryUtc != null) {
                        Text(
                            text = SimpleDateFormat("dd MMM HH:mm", Locale.US).format(Date(lastDiscoveryUtc)),
                            style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                            color = ext.textMuted
                        )
                    }
                }
                if (discoveryError != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(discoveryError, style = MaterialTheme.typography.bodySmall, color = ext.warning)
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text(searchPlaceholder, color = ext.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
            trailingIcon = {
                if (search.isNotEmpty()) {
                    IconButton(onClick = { search = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(22.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                focusedBorderColor = ext.positive.copy(alpha = 0.65f),
                unfocusedBorderColor = ext.border
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("competitions_search_input")
        )

        Spacer(Modifier.height(6.dp))

        // 6 FIFA Confederations + Global filter row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                CompFilterPill(
                    label = "ALL (${competitions.size})",
                    selected = selectedConf == null,
                    onClick = { selectedConf = null },
                    modifier = Modifier.testTag("conf_all")
                )
            }
            items(Confederation.entries) { conf ->
                val count = confCounts[conf] ?: 0
                CompFilterPill(
                    label = "${conf.displayName} ($count)",
                    selected = selectedConf == conf,
                    onClick = { selectedConf = if (selectedConf == conf) null else conf },
                    modifier = Modifier.testTag("conf_${conf.name.lowercase()}")
                )
            }
        }

        // Category & lifecycle filter row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(CompQuickFilter.entries) { f ->
                CompFilterPill(
                    label = f.label(language),
                    selected = quickFilter == f,
                    onClick = { quickFilter = f },
                    modifier = Modifier.testTag("comp_filter_${f.name.lowercase()}")
                )
            }
        }

        // Discovered competitions list
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (competitions.isEmpty() && !isDiscovering) {
                item {
                    GoalBinCard {
                        Text(
                            text = when (language) {
                                AppLanguage.PERSIAN -> "هنوز اسکن جهانی رقابت‌ها انجام نشده است"
                                AppLanguage.SORANI -> "هێشتا گەڕانی جیهانی خولەکان نەکراوە"
                                AppLanguage.ENGLISH -> "Global competition catalog not synced yet"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = when (language) {
                                AppLanguage.PERSIAN -> "برای کشف واقعی رقابت‌ها از UEFA, AFC, CAF, CONCACAF, CONMEBOL و OFC روی دکمه زیر بزنید."
                                AppLanguage.SORANI -> "بۆ دۆزینەوەی خولە ڕاستەقینەکان لە هەموو کیشوەرەکان کرتە لە دوگمەی خوارەوە بکە."
                                AppLanguage.ENGLISH -> "Tap below to dynamically discover real competitions from connected APIs across all 6 FIFA confederations."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.textMuted
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(onClick = onRefresh, modifier = Modifier.fillMaxWidth().testTag("competitions_empty_discover_btn")) {
                            Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(
                                when (language) {
                                    AppLanguage.PERSIAN -> "کشف رقابت‌های جهانی"
                                    AppLanguage.SORANI -> "دۆزینەوەی خولە جیهانییەکان"
                                    AppLanguage.ENGLISH -> "Discover Competitions"
                                }
                            )
                        }
                    }
                }
            } else if (isDiscovering && competitions.isEmpty()) {
                items(5) { ShimmerSkeletonCard() }
            } else if (filtered.isEmpty()) {
                item {
                    GoalBinCard {
                        Text(
                            text = when (language) {
                                AppLanguage.PERSIAN -> "رقابتی با این فیلتر پیدا نشد"
                                AppLanguage.SORANI -> "هیچ خولێک بەم فلتەرە نەدۆزرایەوە"
                                AppLanguage.ENGLISH -> "No competitions match the selected filters"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.textMuted
                        )
                    }
                }
            } else {
                items(filtered.take(250), key = { it.id }) { comp ->
                    CompetitionRecordCard(
                        comp = comp,
                        expanded = expandedId == comp.id,
                        language = language,
                        onToggleExpand = { expandedId = if (expandedId == comp.id) null else comp.id },
                        onViewMatches = { onViewMatchesForSlug(comp.slug) }
                    )
                }
                if (filtered.size > 250) {
                    item {
                        Text(
                            text = "Showing 250 of ${filtered.size} matching competitions — refine search or confederation filter.",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.textMuted,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
                item { Spacer(Modifier.height(92.dp)) }
            }
        }
    }
}

@Composable
private fun CompetitionRecordCard(
    comp: CompetitionRecord,
    expanded: Boolean,
    language: AppLanguage,
    onToggleExpand: () -> Unit,
    onViewMatches: () -> Unit
) {
    val ext = GoalBinThemeDefaults.colors
    val statusColors = when (comp.status) {
        CompetitionStatus.ACTIVE -> ext.positiveContainer to ext.positive
        CompetitionStatus.RENAMED, CompetitionStatus.UPCOMING -> ext.infoContainer to ext.info
        CompetitionStatus.DISCONTINUED -> ext.dangerContainer to ext.danger
        else -> MaterialTheme.colorScheme.surface to ext.textMuted
    }
    GoalBinCard(
        accentBorderColor = if (comp.availableFixturesCount > 0) ext.positive.copy(alpha = 0.35f) else ext.border
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onToggleExpand)
                .testTag("comp_card_${comp.slug}"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = comp.officialName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${comp.country} · ${comp.confederation.displayName} · ${comp.competitionType.displayName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(comp.status.displayName, statusColors.first, statusColors.second)
                    if (comp.gender == CompetitionGender.WOMEN) {
                        StatusPill("Women", ext.modelContainer, ext.modelAccent)
                    }
                    if (comp.divisionLevel != null) {
                        StatusPill("Div ${comp.divisionLevel}", MaterialTheme.colorScheme.surface, ext.textMuted)
                    }
                    if (comp.discoveryChange in setOf(DiscoveryChangeType.NEW, DiscoveryChangeType.RENAMED, DiscoveryChangeType.DISCONTINUED)) {
                        StatusPill(comp.discoveryChange.displayName, ext.infoContainer, ext.info)
                    }
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                if (comp.availableFixturesCount > 0) {
                    StatusPill(
                        text = "${comp.availableFixturesCount} fx",
                        containerColor = ext.positiveContainer,
                        contentColor = ext.positive
                    )
                } else {
                    StatusPill(
                        text = "0 fx",
                        containerColor = ext.warningContainer,
                        contentColor = ext.warning
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = ext.textMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier.padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                MetaLine("Competition ID", comp.id)
                if (comp.alternativeNames.isNotEmpty()) {
                    MetaLine("Alternative Names", comp.alternativeNames.joinToString(", "))
                }
                MetaLine("Confederation / Country", "${comp.confederation.displayName} (${comp.confederation.fullName}) · ${comp.country}")
                MetaLine("Type / Gender / Age", "${comp.competitionType.displayName} · ${comp.gender.displayName} · ${comp.ageCategory.displayName}")
                MetaLine("Division Level", comp.divisionLevel?.let { "Tier $it" } ?: "Not specified / Cup")
                MetaLine("Season", comp.season ?: "Unavailable")
                if (comp.availableSeasons.size > 1) {
                    MetaLine("Historical Seasons", comp.availableSeasons.joinToString(", "))
                }
                MetaLine("Dates", if (comp.startDate != null || comp.endDate != null) "${comp.startDate ?: "?"} → ${comp.endDate ?: "?"}" else "Unavailable from provider")
                MetaLine("Participating Teams", comp.teamCount?.toString() ?: "Unavailable")
                MetaLine("Available Stats", comp.availableStatistics.ifEmpty { listOf("None returned") }.joinToString(", "))
                MetaLine("Betting Markets", comp.availableBettingMarkets.ifEmpty { listOf("Unavailable") }.joinToString(", "))
                MetaLine("Data Provider", comp.dataProvider)
                MetaLine("Last Updated", SimpleDateFormat("dd MMM yyyy HH:mm", Locale.US).format(Date(comp.lastUpdatedUtc)))

                if (comp.hasMissingFixtures || comp.hasMissingStats) {
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.WarningAmber, contentDescription = null, tint = ext.warning, modifier = Modifier.size(15.dp))
                        Text(
                            text = comp.missingDataReason ?: "Fixtures or statistics unavailable from connected providers",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.warning
                        )
                    }
                }
                if (comp.availableFixturesCount > 0) {
                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = onViewMatches,
                        modifier = Modifier.fillMaxWidth().testTag("comp_view_matches_${comp.slug}")
                    ) {
                        Text(
                            when (language) {
                                AppLanguage.PERSIAN -> "مشاهده بازی‌های این رقابت"
                                AppLanguage.SORANI -> "پیشاندانی یارییەکانی ئەم خولە"
                                AppLanguage.ENGLISH -> "View Available Matches"
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetaLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = GoalBinThemeDefaults.colors.textMuted,
            modifier = Modifier.padding(end = 10.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.merge(TabularNumberStyle),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun CompFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = GoalBinThemeDefaults.colors
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = if (selected) ext.positiveContainer else MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(if (selected) 1.2.dp else 1.dp, if (selected) ext.positive.copy(alpha = 0.85f) else ext.border)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                color = if (selected) ext.positive else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
            )
        }
    }
}
