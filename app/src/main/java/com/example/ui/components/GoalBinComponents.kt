package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.LocalizedFormatter
import com.example.core.i18n.OddsFormat
import com.example.domain.model.CalibrationBucket
import com.example.domain.model.FixtureSummary
import com.example.domain.model.MatchStatus
import com.example.domain.model.OddsMovementSummary
import com.example.domain.model.RiskLevel
import com.example.domain.model.ScorelineProbability
import com.example.ui.theme.GoalBinThemeDefaults
import com.example.ui.theme.TabularNumberStyle

@Composable
fun GoalBinCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val ext = GoalBinThemeDefaults.colors
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, ext.border)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            content = content
        )
    }
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(containerColor)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = contentColor,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
fun LivePulseBadge(clockText: String) {
    val ext = GoalBinThemeDefaults.colors
    val transition = rememberInfiniteTransition(label = "livePulse")
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(750, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulseAlpha"
    )
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(ext.dangerContainer)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(ext.liveRed.copy(alpha = alpha))
        )
        Text(
            text = clockText,
            style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
            color = ext.danger,
            maxLines = 1
        )
    }
}

@Composable
fun RiskBadge(riskLevel: RiskLevel) {
    val s = LocalAppStrings.current
    val ext = GoalBinThemeDefaults.colors
    val (label, bg, fg) = when (riskLevel) {
        RiskLevel.LOW -> Triple(s.riskLow, ext.positiveContainer, ext.positive)
        RiskLevel.MEDIUM -> Triple(s.riskMedium, ext.infoContainer, ext.info)
        RiskLevel.HIGH -> Triple(s.riskHigh, ext.warningContainer, ext.warning)
        RiskLevel.VERY_HIGH -> Triple(s.riskVeryHigh, ext.dangerContainer, ext.danger)
    }
    StatusPill(label, bg, fg)
}

@Composable
fun DualConfidenceMeters(
    predictionConfidence: Int,
    dataConfidence: Int,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val ext = GoalBinThemeDefaults.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ConfidenceMeterItem(
            label = s.predictionConfidence,
            score = predictionConfidence,
            color = ext.positive,
            language = language,
            modifier = Modifier.weight(1f)
        )
        ConfidenceMeterItem(
            label = s.dataConfidence,
            score = dataConfidence,
            color = if (dataConfidence >= 65) ext.info else ext.warning,
            language = language,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ConfidenceMeterItem(
    label: String,
    score: Int,
    color: Color,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${LocalizedFormatter.formatInt(score, language)}/${LocalizedFormatter.formatInt(100, language)}",
                style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
                color = color
            )
        }
        LinearProgressIndicator(
            progress = { (score / 100f).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = color,
            trackColor = color.copy(alpha = 0.16f)
        )
    }
}

@Composable
fun FormPills(form: String?) {
    val ext = GoalBinThemeDefaults.colors
    val chars = form?.uppercase()?.filter { it == 'W' || it == 'D' || it == 'L' }?.takeLast(5).orEmpty()
    if (chars.isEmpty()) return
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        chars.forEach { ch ->
            val bg = when (ch) {
                'W' -> ext.positive
                'D' -> ext.warning
                else -> ext.danger
            }
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(bg.copy(alpha = 0.22f))
                    .border(0.75.dp, bg.copy(alpha = 0.6f), RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = ch.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = bg
                )
            }
        }
    }
}

@Composable
fun TeamBadge(name: String, logoUrl: String?, sizeDp: Int = 28) {
    if (!logoUrl.isNullOrBlank()) {
        AsyncImage(
            model = logoUrl,
            contentDescription = name,
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f)),
            contentScale = ContentScale.Fit
        )
    } else {
        val initials = name.split(" ").take(2).mapNotNull { it.firstOrNull() }.joinToString("").uppercase().ifBlank { "FC" }
        Box(
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initials,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
fun ProbabilityTriBar(
    homeProb: Double,
    drawProb: Double,
    awayProb: Double,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val ext = GoalBinThemeDefaults.colors
    val h = homeProb.toFloat().coerceAtLeast(0.05f)
    val d = drawProb.toFloat().coerceAtLeast(0.05f)
    val a = awayProb.toFloat().coerceAtLeast(0.05f)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(Modifier.weight(h).height(8.dp).background(ext.positive))
            Box(Modifier.weight(d).height(8.dp).background(ext.warning))
            Box(Modifier.weight(a).height(8.dp).background(ext.info))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                "${s.evtHome} ${LocalizedFormatter.formatPercent(homeProb * 100, language)}",
                style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                color = ext.positive
            )
            Text(
                "${s.evtDraw} ${LocalizedFormatter.formatPercent(drawProb * 100, language)}",
                style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                color = ext.warning
            )
            Text(
                "${s.evtAway} ${LocalizedFormatter.formatPercent(awayProb * 100, language)}",
                style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                color = ext.info
            )
        }
    }
}

@Composable
fun ScorelineGrid(scorelines: List<ScorelineProbability>, language: AppLanguage) {
    val ext = GoalBinThemeDefaults.colors
    val maxProb = scorelines.maxOfOrNull { it.probability }?.coerceAtLeast(0.01) ?: 0.2
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        scorelines.take(4).forEach { sc ->
            val ratio = (sc.probability / maxProb).toFloat().coerceIn(0.2f, 1f)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ext.positive.copy(alpha = 0.08f + ratio * 0.14f))
                    .border(1.dp, ext.positive.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = LocalizedFormatter.localizeDigits("${sc.homeGoals} - ${sc.awayGoals}", language),
                    style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = LocalizedFormatter.formatPercent(sc.probability * 100, language),
                    style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                    color = ext.positive
                )
            }
        }
    }
}

@Composable
fun OddsMovementChart(movement: OddsMovementSummary, modifier: Modifier = Modifier) {
    val ext = GoalBinThemeDefaults.colors
    val lineColor = if (movement.movementPercent <= 0) ext.positive else ext.warning
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(110.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(12.dp)
    ) {
        val pts = movement.snapshots
        if (pts.size < 2) return@Canvas
        val minVal = pts.minOf { it.decimalOdds }
        val maxVal = pts.maxOf { it.decimalOdds }
        val range = (maxVal - minVal).coerceAtLeast(0.05)

        val path = Path()
        pts.forEachIndexed { idx, snap ->
            val x = (idx.toFloat() / (pts.size - 1).coerceAtLeast(1)) * size.width
            val y = size.height - (((snap.decimalOdds - minVal) / range).toFloat() * size.height)
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            drawCircle(color = lineColor, radius = 4.dp.toPx(), center = Offset(x, y))
        }
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
fun CalibrationCanvasChart(buckets: List<CalibrationBucket>, modifier: Modifier = Modifier) {
    val ext = GoalBinThemeDefaults.colors
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(140.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp)
    ) {
        // Ideal diagonal reference line
        drawLine(
            color = ext.textMuted.copy(alpha = 0.5f),
            start = Offset(0f, size.height),
            end = Offset(size.width, 0f),
            strokeWidth = 1.5.dp.toPx()
        )
        if (buckets.isEmpty()) return@Canvas
        val path = Path()
        buckets.sortedBy { it.predictedMid }.forEachIndexed { idx, b ->
            val x = b.predictedMid.toFloat().coerceIn(0f, 1f) * size.width
            val y = size.height - b.actualRate.toFloat().coerceIn(0f, 1f) * size.height
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            drawCircle(color = ext.positive, radius = 5.dp.toPx(), center = Offset(x, y))
        }
        drawPath(path = path, color = ext.positive, style = Stroke(width = 2.5.dp.toPx()))
    }
}

@Composable
fun EmptyAnalyticsState(
    title: String,
    body: String,
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_empty_pitch_1798682877606) else null
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AsyncImage(
            model = R.drawable.img_empty_pitch_1798682877606,
            contentDescription = title,
            placeholder = previewPainter,
            error = previewPainter,
            modifier = Modifier
                .fillMaxWidth(0.75f)
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(18.dp)),
            contentScale = ContentScale.Crop
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun ShimmerSkeletonCard(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val x by transition.animateFloat(
        initialValue = 0f,
        targetValue = 600f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing)),
        label = "shimmerX"
    )
    val base = MaterialTheme.colorScheme.surfaceVariant
    val brush = Brush.linearGradient(
        colors = listOf(base, base.copy(alpha = 0.55f), base),
        start = Offset(x - 200f, 0f),
        end = Offset(x, 200f)
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp)
            .clip(MaterialTheme.shapes.large)
            .background(brush)
    )
}

@Composable
fun FixtureRowCard(
    fixture: FixtureSummary,
    language: AppLanguage,
    oddsFormat: OddsFormat,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val s = LocalAppStrings.current
    val ext = GoalBinThemeDefaults.colors
    GoalBinCard(
        modifier = Modifier.testTag("fixture_card_${fixture.id}"),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${fixture.leagueName} · ${fixture.country}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            when (fixture.status) {
                MatchStatus.LIVE -> LivePulseBadge(fixture.clockDisplay ?: s.live)
                MatchStatus.HALFTIME -> StatusPill(s.halftime, ext.warningContainer, ext.warning)
                MatchStatus.FINISHED -> StatusPill(s.fullTime, MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.onSurfaceVariant)
                MatchStatus.POSTPONED -> StatusPill(s.postponed, ext.warningContainer, ext.warning)
                else -> Text(
                    text = LocalizedFormatter.formatDateTime(fixture.kickoffUtc, language),
                    style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.testTag("fav_btn_${fixture.id}")
            ) {
                Icon(
                    imageVector = if (fixture.isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                    contentDescription = s.favorites,
                    tint = if (fixture.isFavorite) ext.warning else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TeamBadge(fixture.homeTeam.name, fixture.homeTeam.logoUrl, 24)
                    Text(
                        text = fixture.homeTeam.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (fixture.homeScore != null) {
                        Text(
                            text = LocalizedFormatter.formatInt(fixture.homeScore, language),
                            style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
                            color = if (fixture.status == MatchStatus.LIVE) ext.positive else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TeamBadge(fixture.awayTeam.name, fixture.awayTeam.logoUrl, 24)
                    Text(
                        text = fixture.awayTeam.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (fixture.awayScore != null) {
                        Text(
                            text = LocalizedFormatter.formatInt(fixture.awayScore, language),
                            style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
                            color = if (fixture.status == MatchStatus.LIVE) ext.positive else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        if (fixture.homeBookOdds != null && fixture.awayBookOdds != null) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OddsChip("1", LocalizedFormatter.formatOdds(fixture.homeBookOdds, oddsFormat, language), Modifier.weight(1f))
                OddsChip("X", LocalizedFormatter.formatOdds(fixture.drawBookOdds, oddsFormat, language), Modifier.weight(1f))
                OddsChip("2", LocalizedFormatter.formatOdds(fixture.awayBookOdds, oddsFormat, language), Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FormPills(fixture.homeTeam.form)
            }
            Text(
                text = "${s.source}: ${fixture.sourceProvider}",
                style = MaterialTheme.typography.labelSmall,
                color = ext.textMuted
            )
        }
    }
}

@Composable
private fun OddsChip(label: String, value: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.labelMedium.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
