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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.export.ExportUtils
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.LocalizedFormatter
import com.example.domain.model.SelectionSettlement
import com.example.ui.MainUiState
import com.example.ui.components.CalibrationCanvasChart
import com.example.ui.components.DualConfidenceMeters
import com.example.ui.components.EmptyAnalyticsState
import com.example.ui.components.GoalBinCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.GoalBinThemeDefaults
import com.example.ui.theme.TabularNumberStyle

@Composable
fun ReportsScreen(state: MainUiState) {
    val s = LocalAppStrings.current
    val ext = GoalBinThemeDefaults.colors
    val lang = state.settings.language
    val stats = state.performanceStats
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(s.performanceAnalytics, style = MaterialTheme.typography.headlineMedium)
        }

        // Core Performance KPIs
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricBox(s.totalPredictions, LocalizedFormatter.formatInt(stats.totalPredictions, lang), ext.info, Modifier.weight(1f))
                MetricBox(s.accuracyRate, LocalizedFormatter.formatPercent(stats.accuracyPercent, lang), ext.positive, Modifier.weight(1f))
                MetricBox(s.simulatedRoi, LocalizedFormatter.formatSignedPercent(stats.simulatedRoiPercent, lang), if (stats.simulatedRoiPercent >= 0) ext.positive else ext.danger, Modifier.weight(1f))
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricBox(s.brierScore, stats.brierScore?.let { LocalizedFormatter.formatDecimal(it, lang, 3) } ?: "—", ext.modelAccent, Modifier.weight(1f))
                MetricBox(s.logLoss, stats.logLoss?.let { LocalizedFormatter.formatDecimal(it, lang, 3) } ?: "—", ext.warning, Modifier.weight(1f))
                MetricBox(s.avgOdds, if (stats.averageOdds > 0) LocalizedFormatter.formatDecimal(stats.averageOdds, lang) else "—", MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
            }
        }

        // Calibration Curve
        item {
            GoalBinCard {
                Text(s.calibrationChart, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                CalibrationCanvasChart(stats.calibrationBuckets)
            }
        }

        // Saved AI Match Reports
        if (state.savedReports.isNotEmpty()) {
            item { Text(s.savedReports, style = MaterialTheme.typography.titleLarge) }
            items(state.savedReports) { (matchTitle, report) ->
                GoalBinCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(matchTitle, style = MaterialTheme.typography.titleSmall)
                            Text(report.recommendation, style = MaterialTheme.typography.bodySmall, color = ext.positive)
                        }
                        IconButton(onClick = {
                            val pdf = ExportUtils.exportReportPdf(
                                context,
                                "report_${matchTitle.hashCode()}",
                                matchTitle,
                                "${report.modelUsed} · ${report.languageCode.uppercase()}",
                                listOf(
                                    "Summary" to listOf(report.summary),
                                    "Tactical" to listOf(report.tacticalAnalysis),
                                    "Conclusion" to listOf(report.conclusion)
                                )
                            )
                            ExportUtils.shareFile(context, pdf, "application/pdf", s.exportPdf)
                        }) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = s.exportPdf, tint = ext.positive)
                        }
                    }
                }
            }
        }

        // Immutable Pre-Match Predictions Log
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = ext.positive, modifier = Modifier.size(18.dp))
                Text(s.immutableLog, style = MaterialTheme.typography.titleLarge)
            }
        }

        if (state.predictions.isEmpty()) {
            item {
                EmptyAnalyticsState(title = s.immutableLog, body = s.noPredictionsYet)
            }
        } else {
            items(state.predictions, key = { it.id }) { pred ->
                val (badgeLabel, bg, fg) = when (pred.settlement) {
                    SelectionSettlement.WON -> Triple(s.statusWon, ext.positiveContainer, ext.positive)
                    SelectionSettlement.LOST -> Triple(s.statusLost, ext.dangerContainer, ext.danger)
                    SelectionSettlement.VOID -> Triple(s.statusVoid, MaterialTheme.colorScheme.surface, ext.textMuted)
                    SelectionSettlement.HALF_WON -> Triple(s.statusHalfWon, ext.positiveContainer, ext.positive)
                    SelectionSettlement.HALF_LOST -> Triple(s.statusHalfLost, ext.warningContainer, ext.warning)
                    SelectionSettlement.PENDING -> Triple(s.statusPending, ext.infoContainer, ext.info)
                }
                GoalBinCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${pred.homeTeam} vs ${pred.awayTeam}", style = MaterialTheme.typography.titleSmall)
                            Text("${pred.leagueName} · ${pred.marketName}", style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                        }
                        StatusPill(badgeLabel, bg, fg)
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(pred.selectionLabel, style = MaterialTheme.typography.titleSmall, color = ext.positive)
                        Text(
                            "${LocalizedFormatter.formatPercent(pred.originalProbability * 100, lang)} · Fair ${LocalizedFormatter.formatDecimal(pred.fairOdds, lang)}",
                            style = MaterialTheme.typography.labelMedium.merge(TabularNumberStyle)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    DualConfidenceMeters(pred.predictionConfidence, pred.dataConfidence, lang)
                    Spacer(Modifier.height(4.dp))
                    Text("${s.evtLockedPreMatch} · ${pred.modelVersion} · ${pred.dataSources}", style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                }
            }
        }
        item { Spacer(Modifier.height(88.dp)) }
    }
}

@Composable
private fun MetricBox(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    GoalBinCard(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.titleLarge.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold), color = accent)
    }
}
