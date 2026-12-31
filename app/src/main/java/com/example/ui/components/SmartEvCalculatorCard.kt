package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.LocalizedFormatter
import com.example.domain.model.EvaluatedMarket
import com.example.ui.theme.GoalBinThemeDefaults
import com.example.ui.theme.TabularNumberStyle
import java.util.Locale

@Composable
fun SmartEvCalculatorCard(
    markets: List<EvaluatedMarket>,
    defaultStakeUnit: Double,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val extra = s.extras
    val ext = GoalBinThemeDefaults.colors

    val firstMarket = markets.firstOrNull()
    var oddsInput by remember(firstMarket?.marketKey) {
        mutableStateOf(
            String.format(Locale.US, "%.2f", firstMarket?.bookmakerOdds ?: firstMarket?.fairOdds ?: 2.00)
        )
    }
    var probInput by remember(firstMarket?.marketKey) {
        mutableStateOf(
            String.format(Locale.US, "%.1f", (firstMarket?.estimatedProbability ?: 0.50) * 100.0)
        )
    }
    var stakeInput by remember(defaultStakeUnit) {
        mutableStateOf(String.format(Locale.US, "%.0f", defaultStakeUnit))
    }

    val bookOdds = oddsInput.replace(',', '.').toDoubleOrNull()?.takeIf { it > 1.0 }
    val modelProbPct = probInput.replace(',', '.').toDoubleOrNull()?.coerceIn(1.0, 99.0)
    val stake = stakeInput.replace(',', '.').toDoubleOrNull()?.coerceAtLeast(1.0) ?: defaultStakeUnit

    val modelProb = modelProbPct?.div(100.0)
    val fairOdds = modelProb?.let { 1.0 / it }
    val impliedProbPct = bookOdds?.let { (1.0 / it) * 100.0 }
    val ev = if (bookOdds != null && modelProb != null) (modelProb * bookOdds) - 1.0 else null
    val edgePct = if (modelProbPct != null && impliedProbPct != null) modelProbPct - impliedProbPct else null
    val kellyQuarter = if (bookOdds != null && modelProb != null && bookOdds > 1.0) {
        val b = bookOdds - 1.0
        val f = ((b * modelProb) - (1.0 - modelProb)) / b
        (f * 0.25).coerceIn(0.0, 0.25) * stake
    } else null

    val isPositiveEv = (ev ?: 0.0) > 0.0

    GoalBinCard(
        modifier = modifier.fillMaxWidth().testTag("smart_ev_calculator_card"),
        accentBorderColor = if (ev != null) {
            if (isPositiveEv) ext.positive.copy(alpha = 0.45f) else ext.danger.copy(alpha = 0.35f)
        } else {
            ext.border
        }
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
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ext.positiveContainer)
                        .border(1.dp, ext.positive.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Calculate, contentDescription = null, tint = ext.positive, modifier = Modifier.size(18.dp))
                }
                Column {
                    Text(
                        text = extra.evCalculatorTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = extra.evCalculatorSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.textMuted
                    )
                }
            }
            if (ev != null) {
                StatusPill(
                    text = if (isPositiveEv) extra.evPositiveTag else extra.evNegativeTag,
                    containerColor = if (isPositiveEv) ext.positiveContainer else ext.dangerContainer,
                    contentColor = if (isPositiveEv) ext.positive else ext.danger
                )
            }
        }

        if (markets.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = extra.evSelectPreset,
                style = MaterialTheme.typography.labelSmall,
                color = ext.textMuted
            )
            Spacer(Modifier.height(4.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(end = 4.dp)
            ) {
                items(markets.take(6), key = { "${it.marketKey}_${it.selectionKey}" }) { m ->
                    FilterChip(
                        selected = false,
                        onClick = {
                            oddsInput = String.format(Locale.US, "%.2f", m.bookmakerOdds ?: m.fairOdds)
                            probInput = String.format(Locale.US, "%.1f", m.estimatedProbability * 100.0)
                        },
                        label = {
                            Text(
                                "${m.selectionLabel} · ${LocalizedFormatter.formatPercent(m.estimatedProbability * 100.0, language, 0)}",
                                maxLines = 1
                            )
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = oddsInput,
                onValueChange = { oddsInput = it },
                label = { Text(extra.evBookmakerOdds, maxLines = 1) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f).testTag("ev_odds_input")
            )
            OutlinedTextField(
                value = probInput,
                onValueChange = { probInput = it },
                label = { Text(extra.evModelProb, maxLines = 1) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f).testTag("ev_prob_input")
            )
            OutlinedTextField(
                value = stakeInput,
                onValueChange = { stakeInput = it },
                label = { Text(extra.evStakeUnit, maxLines = 1) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(0.85f).testTag("ev_stake_input")
            )
        }

        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EvOutputTile(
                label = extra.evFairOdds,
                value = fairOdds?.let { LocalizedFormatter.formatDecimal(it, language) } ?: "—",
                accent = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            EvOutputTile(
                label = extra.evImpliedProb,
                value = impliedProbPct?.let { LocalizedFormatter.formatPercent(it, language, 1) } ?: "—",
                accent = ext.info,
                modifier = Modifier.weight(1f)
            )
            EvOutputTile(
                label = extra.evExpectedValue,
                value = ev?.let { LocalizedFormatter.formatSignedPercent(it * 100.0, language, 1) } ?: "—",
                accent = when {
                    ev == null -> ext.textMuted
                    ev > 0 -> ext.positive
                    else -> ext.danger
                },
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EvOutputTile(
                label = extra.evEdge,
                value = edgePct?.let { LocalizedFormatter.formatSignedPercent(it, language, 1) } ?: "—",
                accent = when {
                    edgePct == null -> ext.textMuted
                    edgePct > 0 -> ext.positive
                    else -> ext.warning
                },
                modifier = Modifier.weight(1f)
            )
            EvOutputTile(
                label = extra.evKellyQuarter,
                value = kellyQuarter?.let { LocalizedFormatter.formatDecimal(it, language) } ?: "—",
                accent = ext.modelAccent,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun EvOutputTile(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    val ext = GoalBinThemeDefaults.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, ext.borderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = ext.textMuted,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1
            )
        }
    }
}
