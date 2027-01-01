package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.DynamicTextLocalizer
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.LocalizedFormatter
import com.example.core.i18n.OddsFormat
import com.example.domain.model.DataProvenance
import com.example.domain.model.EvaluatedMarket
import com.example.domain.model.MatchAnalysis
import com.example.domain.model.SlipTier
import com.example.domain.model.TierRecommendation
import com.example.ui.theme.GoalBinThemeDefaults
import com.example.ui.theme.TabularNumberStyle

@Composable
fun ThreeTierRecommendationsCard(
    analysis: MatchAnalysis,
    language: AppLanguage,
    oddsFormat: OddsFormat,
    trackedPredictionKeys: Set<String>,
    canEdit: Boolean,
    onTrackMarket: (EvaluatedMarket) -> Unit,
    onRemoveTrackedMarket: (String) -> Unit
) {
    val recs = listOfNotNull(
        analysis.lowestRiskRec,
        analysis.balancedRiskRec,
        analysis.slightlyRiskyRec
    )
    if (recs.isEmpty()) return

    val ext = GoalBinThemeDefaults.colors
    val f = analysis.fixture
    val title = when (language) {
        AppLanguage.PERSIAN -> "پیشنهادهای سه‌سطحی ریسک"
        AppLanguage.SORANI -> "پێشنیارە سێ ئاستییەکانی مەترسی"
        AppLanguage.ENGLISH -> "3-Tier Risk Recommendations"
    }
    val subtitle = when (language) {
        AppLanguage.PERSIAN -> "امتیاز اطمینان (۱–۱۰) مستقل از احتمال است؛ بدون اجبار، در صورت ضعف داده «NO BET» نمایش داده می‌شود."
        AppLanguage.SORANI -> "نمرەی متمانە (١–١٠) جیاوازە لە ئەگەر؛ لە کاتی کەمبوونی داتا «NO BET» پیشان دەدرێت."
        AppLanguage.ENGLISH -> "Confidence (1–10) is separate from probability. NO BET is shown whenever evidence is insufficient."
    }

    GoalBinCard(accentBorderColor = ext.positive.copy(alpha = 0.25f)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = ext.textMuted
        )
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            recs.forEach { rec ->
                val market = rec.market
                val key = market?.let { "${f.id}_${it.marketKey}_${it.selectionKey}" }
                TierRecommendationTile(
                    rec = rec,
                    language = language,
                    oddsFormat = oddsFormat,
                    homeShort = f.homeTeam.shortName,
                    awayShort = f.awayTeam.shortName,
                    isTracked = key != null && trackedPredictionKeys.contains(key),
                    canEdit = canEdit,
                    onTrack = { if (market != null) onTrackMarket(market) },
                    onRemove = { if (key != null) onRemoveTrackedMarket("pred_$key") }
                )
            }
        }
    }
}

@Composable
private fun TierRecommendationTile(
    rec: TierRecommendation,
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

    val (tierLabel, tierColor, tierContainer, tierIcon) = tierVisuals(rec.tier, language, ext)
    val provBadge = provenanceVisuals(rec.provenance, language, ext)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, tierColor.copy(alpha = if (rec.isNoBet) 0.22f else 0.42f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tier_rec_${rec.tier.name.lowercase()}")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                    Icon(
                        imageVector = tierIcon,
                        contentDescription = null,
                        tint = tierColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = tierLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = tierColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusPill(
                    text = provBadge.first,
                    containerColor = provBadge.third,
                    contentColor = provBadge.second
                )
            }

            if (rec.isNoBet || rec.market == null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Block,
                        contentDescription = null,
                        tint = ext.warning,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = rec.noBetReason ?: s.noBetMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                val m = rec.market
                val mLoc = DynamicTextLocalizer.marketName(m.marketKey, m.marketName, s)
                val sLoc = DynamicTextLocalizer.selectionLabel(m.marketKey, m.selectionKey, m.selectionLabel, s, homeShort, awayShort)
                val oddsLabel = if (m.bookmakerOdds != null) {
                    when (language) {
                        AppLanguage.PERSIAN -> "ضریب واقعی"
                        AppLanguage.SORANI -> "ڕێژەی ڕاستەقینە"
                        AppLanguage.ENGLISH -> "Available Odds"
                    }
                } else {
                    when (language) {
                        AppLanguage.PERSIAN -> "منصفانه مدل"
                        AppLanguage.SORANI -> "هاوسەنگی مۆدێل"
                        AppLanguage.ENGLISH -> "Modeled Fair"
                    }
                }
                val oddsDisplay = LocalizedFormatter.formatOdds(
                    m.bookmakerOdds ?: m.fairOdds,
                    oddsFormat,
                    language
                )
                val confLabel = when (language) {
                    AppLanguage.PERSIAN -> "اطمینان"
                    AppLanguage.SORANI -> "متمانە"
                    AppLanguage.ENGLISH -> "Confidence"
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = mLoc,
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = sLoc,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    when {
                        isTracked && canEdit -> IconButton(
                            onClick = onRemove,
                            modifier = Modifier.testTag("tier_remove_${rec.tier.name.lowercase()}")
                        ) {
                            Icon(
                                Icons.Default.RemoveCircleOutline,
                                contentDescription = s.removeBet,
                                tint = ext.danger,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        isTracked && !canEdit -> StatusPill(s.betTracked, tierContainer, tierColor)
                        canEdit -> IconButton(
                            onClick = onTrack,
                            modifier = Modifier.testTag("tier_track_${rec.tier.name.lowercase()}")
                        ) {
                            Icon(
                                Icons.Default.AddCircleOutline,
                                contentDescription = s.trackBet,
                                tint = tierColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        else -> Icon(
                            Icons.Default.Lock,
                            contentDescription = s.evtLockedPreMatch,
                            tint = ext.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TierMetricChip(
                        label = s.estProb,
                        value = LocalizedFormatter.formatPercent(m.estimatedProbability * 100, language),
                        valueColor = tierColor
                    )
                    TierMetricChip(
                        label = oddsLabel,
                        value = oddsDisplay,
                        valueColor = MaterialTheme.colorScheme.onSurface
                    )
                    TierMetricChip(
                        label = confLabel,
                        value = "${LocalizedFormatter.formatInt(rec.confidenceScore1to10, language)}/10",
                        valueColor = if (rec.confidenceScore1to10 >= 7) ext.positive else ext.warning
                    )
                }

                if (rec.explanation.isNotBlank()) {
                    Text(
                        text = rec.explanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun TierMetricChip(label: String, value: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = GoalBinThemeDefaults.colors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
            color = valueColor
        )
    }
}

@Composable
fun DataProvenanceChecklistCard(
    analysis: MatchAnalysis,
    language: AppLanguage
) {
    if (analysis.analysisChecklist.isEmpty() && analysis.unavailableMarkets.isEmpty()) return
    val ext = GoalBinThemeDefaults.colors
    var expanded by remember { mutableStateOf(false) }

    val cardTitle = when (language) {
        AppLanguage.PERSIAN -> "شفافیت منابع داده و بازارهای ناموجود"
        AppLanguage.SORANI -> "ڕوونی سەرچاوەی داتا و بازاڕە بەردەستنەبووەکان"
        AppLanguage.ENGLISH -> "Data Provenance & Unavailable Markets"
    }
    val verifiedCount = analysis.analysisChecklist.count { it.second == DataProvenance.VERIFIED }
    val estimateCount = analysis.analysisChecklist.count { it.second == DataProvenance.STATISTICAL_ESTIMATE }
    val unavailCount = analysis.analysisChecklist.count { it.second == DataProvenance.UNAVAILABLE }
    val summaryText = when (language) {
        AppLanguage.PERSIAN -> "$verifiedCount تاییدشده · $estimateCount برآورد · $unavailCount ناموجود"
        AppLanguage.SORANI -> "$verifiedCount پشتڕاستکراو · $estimateCount خەمڵاندن · $unavailCount بەردەست نییە"
        AppLanguage.ENGLISH -> "$verifiedCount verified · $estimateCount modeled · $unavailCount unavailable"
    }
    val unavailableHeader = when (language) {
        AppLanguage.PERSIAN -> "بازارهایی که بدون داده معتبر ارائه نمی‌شوند"
        AppLanguage.SORANI -> "بازاڕانەی بەبێ داتای پشتڕاستکراو دەرناکرێن"
        AppLanguage.ENGLISH -> "Markets withheld (never fabricated)"
    }

    GoalBinCard(accentBorderColor = ext.border) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { expanded = !expanded }
                .testTag("provenance_checklist_toggle"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.VerifiedUser,
                    contentDescription = null,
                    tint = ext.info,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = cardTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = summaryText,
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.textMuted
                    )
                }
            }
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = ext.textMuted
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier.padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                analysis.analysisChecklist.forEach { (factor, prov) ->
                    val (badgeText, badgeColor, badgeContainer) = provenanceVisuals(prov, language, ext)
                    val icon = when (prov) {
                        DataProvenance.VERIFIED -> Icons.Default.CheckCircle
                        DataProvenance.STATISTICAL_ESTIMATE, DataProvenance.AI_PREDICTION -> Icons.Default.HelpOutline
                        DataProvenance.UNAVAILABLE -> Icons.Default.Block
                    }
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
                            Icon(icon, contentDescription = null, tint = badgeColor, modifier = Modifier.size(14.dp))
                            Text(
                                text = factor,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                        }
                        StatusPill(badgeText, badgeContainer, badgeColor)
                    }
                }

                if (analysis.unavailableMarkets.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = unavailableHeader,
                        style = MaterialTheme.typography.labelLarge,
                        color = ext.warning
                    )
                    analysis.unavailableMarkets.forEach { (market, reason) ->
                        Text(
                            text = "• $market — $reason",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.textMuted
                        )
                    }
                }
            }
        }
    }
}

private data class TierVisual(
    val label: String,
    val color: Color,
    val container: Color,
    val icon: ImageVector
)

private fun tierVisuals(
    tier: SlipTier,
    language: AppLanguage,
    ext: com.example.ui.theme.GoalBinExtendedColors
): TierVisual = when (tier) {
    SlipTier.SAFE -> TierVisual(
        label = when (language) {
            AppLanguage.PERSIAN -> "کمترین ریسک"
            AppLanguage.SORANI -> "کەمترین مەترسی"
            AppLanguage.ENGLISH -> "LOWEST RISK"
        },
        color = ext.positive,
        container = ext.positiveContainer,
        icon = Icons.Default.Shield
    )
    SlipTier.NORMAL -> TierVisual(
        label = when (language) {
            AppLanguage.PERSIAN -> "ریسک متعادل"
            AppLanguage.SORANI -> "مەترسی هاوسەنگ"
            AppLanguage.ENGLISH -> "BALANCED RISK"
        },
        color = ext.info,
        container = ext.infoContainer,
        icon = Icons.Default.TrendingUp
    )
    SlipTier.RISKY -> TierVisual(
        label = when (language) {
            AppLanguage.PERSIAN -> "کمی پرریسک"
            AppLanguage.SORANI -> "کەمێک مەترسیدار"
            AppLanguage.ENGLISH -> "SLIGHTLY RISKY"
        },
        color = ext.warning,
        container = ext.warningContainer,
        icon = Icons.Default.Bolt
    )
}

private fun provenanceVisuals(
    prov: DataProvenance,
    language: AppLanguage,
    ext: com.example.ui.theme.GoalBinExtendedColors
): Triple<String, Color, Color> = when (prov) {
    DataProvenance.VERIFIED -> Triple(
        when (language) {
            AppLanguage.PERSIAN -> "تاییدشده"
            AppLanguage.SORANI -> "پشتڕاستکراو"
            AppLanguage.ENGLISH -> "VERIFIED"
        },
        ext.positive,
        ext.positiveContainer
    )
    DataProvenance.STATISTICAL_ESTIMATE -> Triple(
        when (language) {
            AppLanguage.PERSIAN -> "برآورد آماری"
            AppLanguage.SORANI -> "خەمڵاندنی ئاماری"
            AppLanguage.ENGLISH -> "ESTIMATE"
        },
        ext.modelAccent,
        ext.modelContainer
    )
    DataProvenance.AI_PREDICTION -> Triple(
        when (language) {
            AppLanguage.PERSIAN -> "پیش‌بینی AI"
            AppLanguage.SORANI -> "پێشبینی AI"
            AppLanguage.ENGLISH -> "AI PRED"
        },
        ext.info,
        ext.infoContainer
    )
    DataProvenance.UNAVAILABLE -> Triple(
        when (language) {
            AppLanguage.PERSIAN -> "ناموجود"
            AppLanguage.SORANI -> "بەردەست نییە"
            AppLanguage.ENGLISH -> "UNAVAILABLE"
        },
        ext.warning,
        ext.warningContainer
    )
}
