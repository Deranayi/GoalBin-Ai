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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
    accentBorderColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val ext = GoalBinThemeDefaults.colors
    val borderColor = accentBorderColor ?: ext.border
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.35f),
                            Color.Transparent
                        )
                    )
                )
                .padding(14.dp),
            content = content
        )
    }
}

/**
 * Subtle PitchIQ tactical midfield & penalty-arc geometry drawn in pure Compose Canvas.
 */
@Composable
fun PitchTacticalLinesOverlay(
    modifier: Modifier = Modifier,
    lineColor: Color = GoalBinThemeDefaults.colors.positive.copy(alpha = 0.14f)
) {
    Canvas(modifier = modifier) {
        val stroke = Stroke(width = 1.25.dp.toPx())
        val cx = size.width / 2f
        val cy = size.height / 2f
        // Midfield vertical line
        drawLine(lineColor, Offset(cx, 0f), Offset(cx, size.height), strokeWidth = 1.25.dp.toPx())
        // Center circle & spot
        val r = (size.minDimension * 0.28f).coerceAtLeast(18.dp.toPx())
        drawCircle(lineColor, radius = r, center = Offset(cx, cy), style = stroke)
        drawCircle(lineColor, radius = 2.5.dp.toPx(), center = Offset(cx, cy))
        // Left & right penalty boxes
        val boxW = size.width * 0.14f
        val boxH = size.height * 0.56f
        val topY = (size.height - boxH) / 2f
        drawRect(lineColor, topLeft = Offset(-1f, topY), size = Size(boxW, boxH), style = stroke)
        drawRect(lineColor, topLeft = Offset(size.width - boxW + 1f, topY), size = Size(boxW, boxH), style = stroke)
    }
}

@Composable
fun ReliabilityArcGauge(
    label: String,
    score: Int,
    accent: Color,
    language: AppLanguage,
    modifier: Modifier = Modifier,
    diameter: Dp = 74.dp
) {
    val trackColor = accent.copy(alpha = 0.16f)
    val sweep = (score.coerceIn(0, 100) / 100f) * 240f
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            modifier = Modifier.size(diameter),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(diameter)) {
                val strokeWidth = 7.dp.toPx()
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                drawArc(
                    color = trackColor,
                    startAngle = 150f,
                    sweepAngle = 240f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                drawArc(
                    color = accent,
                    startAngle = 150f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
            Text(
                text = LocalizedFormatter.formatInt(score, language),
                style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
                color = accent
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun DashedTicketDivider(
    modifier: Modifier = Modifier,
    color: Color = GoalBinThemeDefaults.colors.border
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(2.dp)
    ) {
        drawLine(
            color = color,
            start = Offset(0f, size.height / 2f),
            end = Offset(size.width, size.height / 2f),
            strokeWidth = 1.25.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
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
            .clip(RoundedCornerShape(50))
            .background(containerColor)
            .padding(horizontal = 9.dp, vertical = 4.dp),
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
        targetValue = 0.2f,
        animationSpec = infiniteRepeatable(tween(700, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulseAlpha"
    )
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(ext.dangerContainer)
            .border(0.75.dp, ext.liveRed.copy(alpha = 0.45f), RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 4.dp),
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
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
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
                .clip(RoundedCornerShape(50)),
            color = color,
            trackColor = color.copy(alpha = 0.14f)
        )
    }
}

@Composable
fun FormPills(form: String?) {
    val ext = GoalBinThemeDefaults.colors
    val chars = form?.uppercase()?.filter { it == 'W' || it == 'D' || it == 'L' }?.takeLast(5).orEmpty()
    if (chars.isEmpty()) return
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        chars.forEach { ch ->
            val bg = when (ch) {
                'W' -> ext.positive
                'D' -> ext.warning
                else -> ext.danger
            }
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(bg.copy(alpha = 0.2f))
                    .border(0.75.dp, bg.copy(alpha = 0.65f), CircleShape),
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
fun TeamBadge(name: String, logoUrl: String?, sizeDp: Int = 32) {
    val ext = GoalBinThemeDefaults.colors
    if (!logoUrl.isNullOrBlank()) {
        Box(
            modifier = Modifier
                .size((sizeDp + 6).dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, ext.borderSubtle, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = logoUrl,
                contentDescription = name,
                modifier = Modifier.size(sizeDp.dp).clip(CircleShape),
                contentScale = ContentScale.Fit
            )
        }
    } else {
        val initials = name.split(" ").take(2).mapNotNull { it.firstOrNull() }.joinToString("").uppercase().ifBlank { "FC" }
        Box(
            modifier = Modifier
                .size((sizeDp + 6).dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer)
                .border(1.dp, ext.positive.copy(alpha = 0.35f), CircleShape),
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
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(50)),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Box(Modifier.weight(h).height(10.dp).clip(RoundedCornerShape(50)).background(ext.positive))
            Box(Modifier.weight(d).height(10.dp).clip(RoundedCornerShape(50)).background(ext.warning))
            Box(Modifier.weight(a).height(10.dp).clip(RoundedCornerShape(50)).background(ext.info))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            ProbLegendDot(s.evtHome, LocalizedFormatter.formatPercent(homeProb * 100, language), ext.positive)
            ProbLegendDot(s.evtDraw, LocalizedFormatter.formatPercent(drawProb * 100, language), ext.warning)
            ProbLegendDot(s.evtAway, LocalizedFormatter.formatPercent(awayProb * 100, language), ext.info)
        }
    }
}

@Composable
private fun ProbLegendDot(label: String, pct: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(color))
        Text(
            "$label $pct",
            style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle).copy(fontWeight = FontWeight.SemiBold),
            color = color
        )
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
                    .clip(RoundedCornerShape(14.dp))
                    .background(ext.positive.copy(alpha = 0.06f + ratio * 0.16f))
                    .border(1.dp, ext.positive.copy(alpha = 0.22f + ratio * 0.35f), RoundedCornerShape(14.dp))
                    .padding(vertical = 11.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = LocalizedFormatter.localizeDigits("${sc.homeGoals} - ${sc.awayGoals}", language),
                    style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = LocalizedFormatter.formatPercent(sc.probability * 100, language),
                    style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle).copy(fontWeight = FontWeight.SemiBold),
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
            .height(118.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, ext.borderSubtle, RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        val gridColor = ext.borderSubtle
        for (i in 0..2) {
            val gy = size.height * (i / 2f)
            drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1.dp.toPx())
        }
        val pts = movement.snapshots
        if (pts.size < 2) return@Canvas
        val minVal = pts.minOf { it.decimalOdds }
        val maxVal = pts.maxOf { it.decimalOdds }
        val range = (maxVal - minVal).coerceAtLeast(0.05)

        val linePath = Path()
        val fillPath = Path()
        pts.forEachIndexed { idx, snap ->
            val x = (idx.toFloat() / (pts.size - 1).coerceAtLeast(1)) * size.width
            val y = size.height - (((snap.decimalOdds - minVal) / range).toFloat() * size.height)
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
            if (idx == pts.lastIndex) {
                fillPath.lineTo(x, size.height)
                fillPath.close()
            }
            drawCircle(color = lineColor, radius = 4.dp.toPx(), center = Offset(x, y))
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.25f), Color.Transparent))
        )
        drawPath(
            path = linePath,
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
            .height(150.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, ext.borderSubtle, RoundedCornerShape(14.dp))
            .padding(16.dp)
    ) {
        val gridColor = ext.borderSubtle
        for (i in 0..2) {
            val gy = size.height * (i / 2f)
            drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1.dp.toPx())
        }
        // Ideal diagonal dashed reference line
        drawLine(
            color = ext.textMuted.copy(alpha = 0.55f),
            start = Offset(0f, size.height),
            end = Offset(size.width, 0f),
            strokeWidth = 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
        )
        if (buckets.isEmpty()) return@Canvas
        val sorted = buckets.sortedBy { it.predictedMid }
        val linePath = Path()
        val fillPath = Path()
        sorted.forEachIndexed { idx, b ->
            val x = b.predictedMid.toFloat().coerceIn(0f, 1f) * size.width
            val y = size.height - b.actualRate.toFloat().coerceIn(0f, 1f) * size.height
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
            if (idx == sorted.lastIndex) {
                fillPath.lineTo(x, size.height)
                fillPath.close()
            }
            drawCircle(color = ext.positive.copy(alpha = 0.28f), radius = 9.dp.toPx(), center = Offset(x, y))
            drawCircle(color = ext.positive, radius = 4.5.dp.toPx(), center = Offset(x, y))
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(listOf(ext.positive.copy(alpha = 0.22f), Color.Transparent))
        )
        drawPath(path = linePath, color = ext.positive, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
    }
}

@Composable
fun EmptyAnalyticsState(
    title: String,
    body: String,
    modifier: Modifier = Modifier
) {
    val ext = GoalBinThemeDefaults.colors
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
                .fillMaxWidth(0.76f)
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(20.dp))
                .border(1.dp, ext.border, RoundedCornerShape(20.dp)),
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
            .height(104.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(brush)
    )
}

/**
 * PitchIQ-style Split Scoreboard Fixture Card:
 * League chip + Favorite button on top, side-by-side Home / Score-or-Time / Away center row,
 * compact 1X2 odds pill bar, and subtle form/provider footer.
 */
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
    val isLive = fixture.status == MatchStatus.LIVE || fixture.status == MatchStatus.HALFTIME

    GoalBinCard(
        modifier = Modifier.testTag("fixture_card_${fixture.id}"),
        accentBorderColor = if (isLive) ext.liveRed.copy(alpha = 0.45f) else null,
        onClick = onClick
    ) {
        // Top meta row: league pill & favorite star
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusPill(
                text = "${fixture.leagueName} · ${fixture.country}",
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f, fill = false)
            )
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

        Spacer(Modifier.height(4.dp))

        // Center PitchIQ split scoreboard
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TeamBadge(fixture.homeTeam.name, fixture.homeTeam.logoUrl, 30)
                Text(
                    text = fixture.homeTeam.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(horizontal = 8.dp)
            ) {
                when (fixture.status) {
                    MatchStatus.LIVE -> LivePulseBadge(fixture.clockDisplay ?: s.live)
                    MatchStatus.HALFTIME -> StatusPill(s.halftime, ext.warningContainer, ext.warning)
                    MatchStatus.FINISHED -> StatusPill(s.fullTime, MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.onSurfaceVariant)
                    MatchStatus.POSTPONED -> StatusPill(s.postponed, ext.warningContainer, ext.warning)
                    else -> StatusPill(
                        LocalizedFormatter.formatLocalTime(fixture.kickoffUtc, language),
                        ext.positiveContainer,
                        ext.positive
                    )
                }
                if (fixture.homeScore != null && fixture.awayScore != null) {
                    Text(
                        text = "${LocalizedFormatter.formatInt(fixture.homeScore, language)} : ${LocalizedFormatter.formatInt(fixture.awayScore, language)}",
                        style = MaterialTheme.typography.headlineSmall.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
                        color = if (fixture.status == MatchStatus.LIVE) ext.positive else MaterialTheme.colorScheme.onSurface
                    )
                } else {
                    Text(
                        text = LocalizedFormatter.formatDateTime(fixture.kickoffUtc, language),
                        style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                        color = ext.textMuted,
                        maxLines = 1
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TeamBadge(fixture.awayTeam.name, fixture.awayTeam.logoUrl, 30)
                Text(
                    text = fixture.awayTeam.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (fixture.homeBookOdds != null && fixture.awayBookOdds != null) {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OddsChip("1", LocalizedFormatter.formatOdds(fixture.homeBookOdds, oddsFormat, language), Modifier.weight(1f))
                OddsChip("X", LocalizedFormatter.formatOdds(fixture.drawBookOdds, oddsFormat, language), Modifier.weight(1f))
                OddsChip("2", LocalizedFormatter.formatOdds(fixture.awayBookOdds, oddsFormat, language), Modifier.weight(1f))
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FormPills(fixture.homeTeam.form)
            Text(
                text = fixture.sourceProvider,
                style = MaterialTheme.typography.labelSmall,
                color = ext.textMuted
            )
            FormPills(fixture.awayTeam.form)
        }
    }
}

@Composable
private fun OddsChip(label: String, value: String, modifier: Modifier = Modifier) {
    val ext = GoalBinThemeDefaults.colors
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, ext.borderSubtle, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
        Text(
            value,
            style = MaterialTheme.typography.labelMedium.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
            color = ext.positive
        )
    }
}
