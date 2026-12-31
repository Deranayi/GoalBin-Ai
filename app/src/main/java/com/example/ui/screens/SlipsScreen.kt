package com.example.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.export.ExportUtils
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.core.i18n.DynamicTextLocalizer
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.LocalizedFormatter
import com.example.core.i18n.OddsFormat
import com.example.domain.model.BettingSlip
import com.example.domain.model.SelectionSettlement
import com.example.domain.model.SlipTier
import com.example.ui.MainUiState
import com.example.ui.components.DashedTicketDivider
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
    onRegenerateSlips: () -> Unit,
    onTrackSlip: (String) -> Unit = {},
    onUntrackSlip: (String) -> Unit = {}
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(s.navSlips, style = MaterialTheme.typography.headlineMedium)
                if (state.slips.isNotEmpty()) {
                    StatusPill(
                        text = LocalizedFormatter.formatInt(state.slips.size, lang),
                        containerColor = ext.positiveContainer,
                        contentColor = ext.positive
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, ext.border)
            ) {
                IconButton(
                    onClick = onRegenerateSlips,
                    modifier = Modifier.testTag("slips_refresh_btn")
                ) {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = s.generateSlips,
                        tint = ext.positive
                    )
                }
            }
        }

        // PitchIQ Pill Segmented Control (Today / Archive)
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
                listOf(s.todaySlips, s.historySlips).forEachIndexed { idx, label ->
                    val selected = modeTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .clickable { modeTab = idx },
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

        if (modeTab == 0) {
            Spacer(Modifier.height(10.dp))
            // PitchIQ Pill Tier Selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SlipTier.entries.forEach { tier ->
                    val selected = selectedTier == tier
                    val tierColor = when (tier) {
                        SlipTier.SAFE -> ext.positive
                        SlipTier.NORMAL -> ext.info
                        SlipTier.RISKY -> ext.warning
                    }
                    Surface(
                        onClick = { selectedTier = tier },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("slip_tier_${tier.name.lowercase()}"),
                        shape = RoundedCornerShape(50),
                        color = if (selected) tierColor.copy(alpha = 0.18f)
                        else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (selected) tierColor else ext.border
                        )
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = DynamicTextLocalizer.slipTier(tier, s),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) tierColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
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
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("generate_slips_btn")
                    ) {
                        Text(s.generateSlips, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                items(displayedSlips, key = { it.id }) { slip ->
                    FullSlipCard(
                        slip = slip,
                        language = lang,
                        oddsFormat = oddsFormat,
                        onTrack = { onTrackSlip(slip.id) },
                        onUntrack = { onUntrackSlip(slip.id) },
                        onCopy = {
                            val text = buildSlipShareText(slip, lang, s)
                            ExportUtils.copyText(context, s.navSlips, text)
                            Toast.makeText(context, s.copied, Toast.LENGTH_SHORT).show()
                        },
                        onShareImage = {
                            val img = ExportUtils.exportSlipImage(context, slip, lang, s)
                            ExportUtils.shareFile(context, img, "image/png", s.shareImage)
                        },
                        onExportPdf = {
                            val tierLabel = DynamicTextLocalizer.slipTier(slip.tier, s)
                            val sections = listOf(
                                s.pdfSlipSummary to listOf(
                                    "$tierLabel (v${LocalizedFormatter.formatInt(slip.version, lang)})",
                                    slip.dateKey,
                                    if (slip.isSimulation) s.simulationBadge else s.bookmakerReadyBadge,
                                    "${s.combinedOdds}: ${slip.combinedOdds?.let { LocalizedFormatter.formatDecimal(it, lang) } ?: "—"}"
                                ),
                                s.pdfSelections to slip.selections.map { sel ->
                                    val mLoc = DynamicTextLocalizer.marketName(sel.marketKey, sel.marketName, s)
                                    val sLoc = DynamicTextLocalizer.selectionLabel(sel.marketKey, sel.selectionKey, sel.selectionLabel, s)
                                    "${sel.homeTeam} ${s.vsLabel} ${sel.awayTeam} | $mLoc: $sLoc @ ${LocalizedFormatter.formatDecimal(sel.oddsUsed, lang)} (${LocalizedFormatter.formatPercent(sel.estimatedProbability * 100, lang)})"
                                }
                            )
                            val pdf = ExportUtils.exportReportPdf(
                                context,
                                "goalbin_slip_${slip.tier.name}_${slip.dateKey}",
                                "${s.appName} — $tierLabel",
                                "${slip.dateKey} · ${s.evtVersion} ${LocalizedFormatter.formatInt(slip.version, lang)}",
                                sections
                            )
                            ExportUtils.shareFile(context, pdf, "application/pdf", s.exportPdf)
                        }
                    )
                }
                item {
                    GoalBinCard(accentBorderColor = ext.warning.copy(alpha = 0.28f)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                Icons.Default.WarningAmber,
                                contentDescription = null,
                                tint = ext.warning,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                s.responsibleNoticeBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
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
private fun FullSlipCard(
    slip: BettingSlip,
    language: AppLanguage,
    oddsFormat: OddsFormat,
    onTrack: () -> Unit,
    onUntrack: () -> Unit,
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
    val tierLabel = DynamicTextLocalizer.slipTier(slip.tier, s)
    val now = System.currentTimeMillis()
    val earliestKickoff = slip.selections.minOfOrNull { it.kickoffUtc }
    val allPending = slip.selections.all { it.settlement == SelectionSettlement.PENDING }
    val canUntrack = allPending && (earliestKickoff == null || earliestKickoff > now)

    GoalBinCard(accentBorderColor = tierColor.copy(alpha = 0.38f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    text = "$tierLabel v${LocalizedFormatter.formatInt(slip.version, language)}",
                    containerColor = tierColor.copy(alpha = 0.18f),
                    contentColor = tierColor
                )
                Text(
                    slip.dateKey,
                    style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                    color = ext.textMuted
                )
            }
            StatusPill(
                text = if (slip.isSimulation) s.simulationBadge else s.bookmakerReadyBadge,
                containerColor = ext.modelContainer,
                contentColor = ext.modelAccent
            )
        }

        Spacer(Modifier.height(14.dp))

        if (slip.isNoBet) {
            StatusPill(s.noBetTitle, ext.warningContainer, ext.warning)
            Spacer(Modifier.height(8.dp))
            Text(
                DynamicTextLocalizer.noBetReason(slip.noBetReason, s),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                s.insufficientMatchesBody,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            slip.selections.forEachIndexed { idx, sel ->
                val mLoc = DynamicTextLocalizer.marketName(sel.marketKey, sel.marketName, s)
                val sLoc = DynamicTextLocalizer.selectionLabel(sel.marketKey, sel.selectionKey, sel.selectionLabel, s)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    // PitchIQ emerald leg index accent bar
                    Box(
                        modifier = Modifier
                            .padding(top = 3.dp)
                            .width(3.dp)
                            .height(42.dp)
                            .clip(RoundedCornerShape(50))
                            .background(tierColor.copy(alpha = 0.7f))
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${LocalizedFormatter.formatInt(idx + 1, language)}. ${sel.homeTeam} ${s.vsLabel} ${sel.awayTeam}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                )
                                Text(
                                    "${sel.leagueName} · $mLoc",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.textMuted
                                )
                            }
                            RiskBadge(sel.riskLevel)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                sLoc,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = tierColor
                            )
                            StatusPill(
                                text = "@ ${LocalizedFormatter.formatOdds(sel.oddsUsed, oddsFormat, language)} · ${LocalizedFormatter.formatPercent(sel.estimatedProbability * 100, language)}",
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            DynamicTextLocalizer.slipRationale(slip.tier, sel.estimatedProbability, sel.dataConfidence, sel.oddsUsed, s),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        DualConfidenceMeters(sel.predictionConfidence, sel.dataConfidence, language)
                    }
                }
                if (idx < slip.selections.lastIndex) {
                    Spacer(Modifier.height(14.dp))
                }
            }

            slip.correlationWarning?.let { warn ->
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ext.warningContainer
                ) {
                    Text(
                        "⚠ ${DynamicTextLocalizer.correlationWarning(warn, s)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.warning,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            DashedTicketDivider(color = tierColor.copy(alpha = 0.32f))
            Spacer(Modifier.height(12.dp))

            // Ticket Odds & Probability Summary Strip
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, ext.borderSubtle)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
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
            when {
                slip.isTracked && canUntrack -> OutlinedButton(
                    onClick = onUntrack,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, ext.danger.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("untrack_slip_${slip.id}")
                ) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp), tint = ext.danger)
                    Spacer(Modifier.size(6.dp))
                    Text("${s.slipTracked} · ${s.removeSlip}", color = ext.danger, fontWeight = FontWeight.SemiBold)
                }
                slip.isTracked && !canUntrack -> Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(50),
                    color = ext.infoContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp), tint = ext.info)
                        Spacer(Modifier.size(6.dp))
                        Text(s.slipLockedStarted, style = MaterialTheme.typography.labelMedium, color = ext.info)
                    }
                }
                else -> Button(
                    onClick = onTrack,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tierColor,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("track_slip_${slip.id}")
                ) {
                    Icon(Icons.Default.AddTask, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(s.trackSlip, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onCopy,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, ext.border),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text(s.copy, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = onShareImage,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, ext.border),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text(s.shareImage, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = onExportPdf,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, ext.border),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text("PDF", maxLines = 1)
            }
        }
    }
}

private fun buildSlipShareText(slip: BettingSlip, language: AppLanguage, s: AppStrings): String = buildString {
    val tierLabel = DynamicTextLocalizer.slipTier(slip.tier, s)
    appendLine("${s.appName} — $tierLabel (${slip.dateKey}, v${LocalizedFormatter.formatInt(slip.version, language)})")
    if (slip.isNoBet) {
        appendLine(s.noBetMessage)
    } else {
        slip.selections.forEachIndexed { i, sel ->
            val mLoc = DynamicTextLocalizer.marketName(sel.marketKey, sel.marketName, s)
            val sLoc = DynamicTextLocalizer.selectionLabel(sel.marketKey, sel.selectionKey, sel.selectionLabel, s)
            appendLine("${LocalizedFormatter.formatInt(i + 1, language)}. ${sel.homeTeam} ${s.vsLabel} ${sel.awayTeam} | $mLoc: $sLoc @ ${LocalizedFormatter.formatDecimal(sel.oddsUsed, language)}")
        }
        appendLine("${s.combinedOdds}: ${slip.combinedOdds?.let { LocalizedFormatter.formatDecimal(it, language) } ?: "—"}")
        appendLine(if (slip.isSimulation) s.simulationBadge else s.bookmakerReadyBadge)
    }
    append(s.responsibleNoticeTitle)
}
