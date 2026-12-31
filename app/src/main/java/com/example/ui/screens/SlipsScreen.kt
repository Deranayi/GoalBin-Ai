package com.example.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.export.ExportUtils
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.LocalizedFormatter
import com.example.core.i18n.OddsFormat
import com.example.domain.model.BettingSlip
import com.example.domain.model.SlipTier
import com.example.ui.MainUiState
import com.example.ui.components.DualConfidenceMeters
import com.example.ui.components.EmptyAnalyticsState
import com.example.ui.components.GoalBinCard
import com.example.ui.components.RiskBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.GoalBinThemeDefaults
import com.example.ui.theme.TabularNumberStyle

@Composable
fun SlipsScreen(
    state: MainUiState,
    onRegenerateSlips: () -> Unit
) {
    val s = LocalAppStrings.current
    val ext = GoalBinThemeDefaults.colors
    val lang = state.settings.language
    val oddsFormat = state.settings.oddsFormat
    val context = LocalContext.current

    var modeTab by remember { mutableIntStateOf(0) } // 0=Today, 1=Archive
    var selectedTier by remember { mutableStateOf(SlipTier.SAFE) }

    val tierSlips = state.slips.filter { it.tier == selectedTier }
    val todaySlip = tierSlips.firstOrNull()
    val displayedSlips = if (modeTab == 0) listOfNotNull(todaySlip) else state.slips

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(s.navSlips, style = MaterialTheme.typography.headlineMedium)
            IconButton(onClick = onRegenerateSlips, modifier = Modifier.testTag("slips_refresh_btn")) {
                Icon(Icons.Default.Refresh, contentDescription = s.generateSlips)
            }
        }

        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            listOf(s.todaySlips, s.historySlips).forEachIndexed { idx, label ->
                SegmentedButton(
                    selected = modeTab == idx,
                    onClick = { modeTab = idx },
                    shape = SegmentedButtonDefaults.itemShape(idx, 2)
                ) {
                    Text(label)
                }
            }
        }

        if (modeTab == 0) {
            Spacer(Modifier.height(8.dp))
            PrimaryTabRow(selectedTabIndex = selectedTier.ordinal) {
                SlipTier.entries.forEach { tier ->
                    val label = when (tier) {
                        SlipTier.SAFE -> s.slipSafe
                        SlipTier.NORMAL -> s.slipNormal
                        SlipTier.RISKY -> s.slipRisky
                    }
                    Tab(
                        selected = selectedTier == tier,
                        onClick = { selectedTier = tier },
                        text = { Text(label) },
                        modifier = Modifier.testTag("slip_tier_${tier.name.lowercase()}")
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (displayedSlips.isEmpty()) {
                item {
                    EmptyAnalyticsState(
                        title = s.noBetTitle,
                        body = s.insufficientMatchesBody
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onRegenerateSlips,
                        modifier = Modifier.fillMaxWidth().testTag("generate_slips_btn")
                    ) {
                        Text(s.generateSlips)
                    }
                }
            } else {
                items(displayedSlips, key = { it.id }) { slip ->
                    FullSlipCard(
                        slip = slip,
                        language = lang,
                        oddsFormat = oddsFormat,
                        onCopy = {
                            val text = buildSlipShareText(slip, lang)
                            ExportUtils.copyText(context, "GoalBin AI Slip", text)
                            Toast.makeText(context, s.copied, Toast.LENGTH_SHORT).show()
                        },
                        onShareImage = {
                            val img = ExportUtils.exportSlipImage(context, slip, lang)
                            ExportUtils.shareFile(context, img, "image/png", s.shareImage)
                        },
                        onExportPdf = {
                            val sections = listOf(
                                "Slip Summary" to listOf(
                                    "Tier: ${slip.tier.name} (v${slip.version})",
                                    "Date: ${slip.dateKey}",
                                    "Mode: ${if (slip.isSimulation) s.simulationBadge else s.bookmakerReadyBadge}",
                                    "Combined Odds: ${slip.combinedOdds?.let { LocalizedFormatter.formatDecimal(it, lang) } ?: "—"}"
                                ),
                                "Selections" to slip.selections.map { sel ->
                                    "${sel.homeTeam} vs ${sel.awayTeam} | ${sel.marketName}: ${sel.selectionLabel} @ ${LocalizedFormatter.formatDecimal(sel.oddsUsed, lang)} (${LocalizedFormatter.formatPercent(sel.estimatedProbability * 100, lang)})"
                                }
                            )
                            val pdf = ExportUtils.exportReportPdf(
                                context,
                                "goalbin_slip_${slip.tier.name}_${slip.dateKey}",
                                "GoalBin AI — ${slip.tier.name} Slip",
                                "${slip.dateKey} · Version ${slip.version}",
                                sections
                            )
                            ExportUtils.shareFile(context, pdf, "application/pdf", s.exportPdf)
                        }
                    )
                }
                item {
                    GoalBinCard {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.WarningAmber, contentDescription = null, tint = ext.warning, modifier = Modifier.size(18.dp))
                            Text(s.responsibleNoticeBody, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(84.dp)) }
        }
    }
}

@Composable
private fun FullSlipCard(
    slip: BettingSlip,
    language: AppLanguage,
    oddsFormat: OddsFormat,
    onCopy: () -> Unit,
    onShareImage: () -> Unit,
    onExportPdf: () -> Unit
) {
    val s = LocalAppStrings.current
    val ext = GoalBinThemeDefaults.colors
    val tierColor = when (slip.tier) {
        SlipTier.SAFE -> ext.positive
        SlipTier.NORMAL -> ext.info
        SlipTier.RISKY -> ext.warning
    }
    GoalBinCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusPill(
                    text = "${slip.tier.name} v${slip.version}",
                    containerColor = tierColor.copy(alpha = 0.2f),
                    contentColor = tierColor
                )
                Text(slip.dateKey, style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle), color = ext.textMuted)
            }
            StatusPill(
                text = if (slip.isSimulation) s.simulationBadge else s.bookmakerReadyBadge,
                containerColor = ext.modelContainer,
                contentColor = ext.modelAccent
            )
        }

        Spacer(Modifier.height(12.dp))

        if (slip.isNoBet) {
            StatusPill(s.noBetTitle, ext.warningContainer, ext.warning)
            Spacer(Modifier.height(8.dp))
            Text(slip.noBetReason ?: s.noBetMessage, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(4.dp))
            Text(s.insufficientMatchesBody, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            slip.selections.forEachIndexed { idx, sel ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${idx + 1}. ${sel.homeTeam} vs ${sel.awayTeam}", style = MaterialTheme.typography.titleSmall)
                            Text("${sel.leagueName} · ${sel.marketName}", style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                        }
                        RiskBadge(sel.riskLevel)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(sel.selectionLabel, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = tierColor)
                        Text(
                            "@ ${LocalizedFormatter.formatOdds(sel.oddsUsed, oddsFormat, language)} (${LocalizedFormatter.formatPercent(sel.estimatedProbability * 100, language)})",
                            style = MaterialTheme.typography.labelLarge.merge(TabularNumberStyle)
                        )
                    }
                    Text(sel.rationale, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    DualConfidenceMeters(sel.predictionConfidence, sel.dataConfidence, language)
                }
                if (idx < slip.selections.lastIndex) {
                    Spacer(Modifier.height(12.dp))
                }
            }

            slip.correlationWarning?.let { warn ->
                Spacer(Modifier.height(10.dp))
                Text("⚠ $warn", style = MaterialTheme.typography.labelSmall, color = ext.warning)
            }

            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(s.combinedOdds, style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                    Text(
                        slip.combinedOdds?.let { LocalizedFormatter.formatDecimal(it, language) } ?: "—",
                        style = MaterialTheme.typography.headlineSmall.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
                        color = tierColor
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(s.combinedProb, style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                    Text(
                        slip.combinedProbability?.let { LocalizedFormatter.formatPercent(it * 100, language) } ?: "—",
                        style = MaterialTheme.typography.headlineSmall.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onCopy, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text(s.copy, maxLines = 1)
            }
            OutlinedButton(onClick = onShareImage, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text(s.shareImage, maxLines = 1)
            }
            OutlinedButton(onClick = onExportPdf, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text("PDF", maxLines = 1)
            }
        }
    }
}

private fun buildSlipShareText(slip: BettingSlip, language: AppLanguage): String = buildString {
    appendLine("GoalBin AI — ${slip.tier.name} Slip (${slip.dateKey}, v${slip.version})")
    if (slip.isNoBet) {
        appendLine("NO BET — Insufficient verified evidence.")
    } else {
        slip.selections.forEachIndexed { i, sel ->
            appendLine("${i + 1}. ${sel.homeTeam} vs ${sel.awayTeam} | ${sel.marketName}: ${sel.selectionLabel} @ ${LocalizedFormatter.formatDecimal(sel.oddsUsed, language)}")
        }
        appendLine("Combined Odds: ${slip.combinedOdds?.let { LocalizedFormatter.formatDecimal(it, language) } ?: "—"}")
        appendLine("Mode: ${if (slip.isSimulation) "Analytical Simulation (Fair Odds)" else "Verified Odds"}")
    }
    append("Decision-support only. Not guaranteed returns.")
}
