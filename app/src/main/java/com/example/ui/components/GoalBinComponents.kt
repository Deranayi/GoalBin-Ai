package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.runtime.produceState
import kotlinx.coroutines.delay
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
    accentBorderBrush: Brush? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val ext = GoalBinThemeDefaults.colors
    val borderStroke = if (accentBorderBrush != null) {
        BorderStroke(1.2.dp, accentBorderBrush)
    } else {
        BorderStroke(1.dp, accentBorderColor ?: ext.border)
    }
    val animConfig = com.example.ui.theme.LocalAnimationConfig.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val targetScale = if (onClick != null && isPressed && animConfig.enabled) {
        animConfig.intensity.pressScale
    } else 1f
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = if (animConfig.enabled) {
            spring(
                dampingRatio = when (animConfig.intensity) {
                    com.example.ui.theme.AnimationIntensity.HIGH -> Spring.DampingRatioLowBouncy
                    com.example.ui.theme.AnimationIntensity.MEDIUM -> Spring.DampingRatioMediumBouncy
                    com.example.ui.theme.AnimationIntensity.LOW -> Spring.DampingRatioNoBouncy
                },
                stiffness = Spring.StiffnessMediumLow
            )
        } else tween(0),
        label = "goalbin_card_press_scale"
    )
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(bounded = true, color = ext.positive.copy(alpha = 0.25f)),
                        onClick = onClick
                    )
                } else Modifier
            ),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 1.dp,
        border = borderStroke
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.22f),
                            Color.Transparent
                        )
                    )
                )
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
                .padding(13.dp),
            content = content
        )
    }
}

@Composable
fun TeamLogoPair(
    homeName: String,
    homeLogoUrl: String?,
    awayName: String,
    awayLogoUrl: String?,
    sizeDp: Int = 24,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        TeamBadge(homeName, homeLogoUrl, sizeDp)
        TeamBadge(awayName, awayLogoUrl, sizeDp)
    }
}

fun findTeamLogos(
    fixtures: List<FixtureSummary>,
    fixtureId: String?,
    homeName: String,
    awayName: String
): Pair<String?, String?> {
    if (!fixtureId.isNullOrBlank()) {
        val exact = fixtures.firstOrNull { it.id == fixtureId }
        if (exact != null) {
            return exact.homeTeam.logoUrl to exact.awayTeam.logoUrl
        }
    }
    val hNorm = homeName.trim().lowercase()
    val aNorm = awayName.trim().lowercase()
    fun lookupSingle(nameNorm: String): String? {
        if (nameNorm.isBlank()) return null
        for (f in fixtures) {
            if (f.homeTeam.name.trim().lowercase() == nameNorm && !f.homeTeam.logoUrl.isNullOrBlank()) {
                return f.homeTeam.logoUrl
            }
            if (f.awayTeam.name.trim().lowercase() == nameNorm && !f.awayTeam.logoUrl.isNullOrBlank()) {
                return f.awayTeam.logoUrl
            }
        }
        return null
    }
    return lookupSingle(hNorm) to lookupSingle(aNorm)
}

fun splitMatchTitleTeams(title: String): Pair<String, String>? {
    val separators = listOf(" vs ", " VS ", " - ", " – ")
    for (sep in separators) {
        val idx = title.indexOf(sep)
        if (idx > 0 && idx + sep.length < title.length) {
            val h = title.substring(0, idx).trim()
            val a = title.substring(idx + sep.length).trim()
            if (h.isNotBlank() && a.isNotBlank()) return h to a
        }
    }
    return null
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
    diameter: Dp = 74.dp,
    suffix: String = ""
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
                text = "${LocalizedFormatter.formatInt(score, language)}$suffix",
                style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1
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
            .background(ext.positiveContainer)
            .border(0.75.dp, ext.positive.copy(alpha = 0.45f), RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(ext.positive.copy(alpha = alpha))
        )
        Text(
            text = clockText,
            style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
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
            color = ext.warning,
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
                color = MaterialTheme.colorScheme.onSurface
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
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f)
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
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.90f)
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
 * Reference-matched Matches Fixture Card:
 * League pill + Star icon on top, centered Team Crest/Name | Live Pill + Score | Crest/Name,
 * and bottom 3-part analytics strip: AI Win emerald bar | glowing mint sparkline | Draw coral bar.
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
    val stats = rememberFixtureStripMetrics(fixture)

    GoalBinCard(
        modifier = Modifier.testTag("fixture_card_${fixture.id}"),
        accentBorderColor = if (isLive) ext.positive.copy(alpha = 0.36f) else ext.border,
        onClick = onClick
    ) {
        // Top meta row: league pill badge & favorite star
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "${fixture.leagueName} · ${fixture.country}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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

        // Center 3-column scoreboard
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                TeamBadge(fixture.homeTeam.name, fixture.homeTeam.logoUrl, 34)
                Text(
                    text = fixture.homeTeam.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.padding(horizontal = 10.dp)
            ) {
                when (fixture.status) {
                    MatchStatus.LIVE -> LivePulseBadge(fixture.clockDisplay ?: s.live)
                    MatchStatus.HALFTIME -> StatusPill(s.halftime, ext.warningContainer, ext.warning)
                    MatchStatus.FINISHED -> StatusPill(s.fullTime, MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.onSurfaceVariant)
                    MatchStatus.POSTPONED -> StatusPill(s.postponed, ext.warningContainer, ext.warning)
                    else -> StatusPill(
                        LocalizedFormatter.formatLocalTime(fixture.kickoffUtc, language),
                        ext.positiveContainer,
                        ext.positive
                    )
                }
                if (fixture.homeScore != null && fixture.awayScore != null) {
                    Text(
                        text = "${LocalizedFormatter.formatInt(fixture.homeScore, language)}  :  ${LocalizedFormatter.formatInt(fixture.awayScore, language)}",
                        style = MaterialTheme.typography.headlineSmall.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
                        color = if (isLive) ext.positive else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
                KickoffCountdownBadge(
                    kickoffUtc = fixture.kickoffUtc,
                    status = fixture.status,
                    language = language,
                    compact = true
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                TeamBadge(fixture.awayTeam.name, fixture.awayTeam.logoUrl, 34)
                Text(
                    text = fixture.awayTeam.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Bottom analytics strip: strictly driven by real per-match odds, standings, form, or score
        when {
            !stats.hasRealData -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when (language) {
                            AppLanguage.PERSIAN -> "آمار و ضرایب این بازی هنوز دریافت نشده"
                            AppLanguage.SORANI -> "ئامار و ڕێژەی ئەم یارییە هێشتا نەهاتووە"
                            AppLanguage.ENGLISH -> "Pre-match odds & form not yet available"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = fixture.sourceProvider,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = ext.positive.copy(alpha = 0.85f),
                        maxLines = 1
                    )
                }
            }
            else -> {
                val animConfig = com.example.ui.theme.LocalAnimationConfig.current
                val leftBarFraction by animateFloatAsState(
                    targetValue = (stats.favWinPct / 100f).coerceIn(0.06f, 1f),
                    animationSpec = if (animConfig.enabled) tween(animConfig.intensity.durationMs) else tween(0),
                    label = "fixture_left_bar"
                )
                val rightBarFraction by animateFloatAsState(
                    targetValue = (stats.drawPct / 100f).coerceIn(0.06f, 1f),
                    animationSpec = if (animConfig.enabled) tween(animConfig.intensity.durationMs) else tween(0),
                    label = "fixture_right_bar"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Left bar: favored team win % (or winner if finished)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction = leftBarFraction)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(stats.favColor)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stats.favLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Text(
                                text = "${LocalizedFormatter.formatInt(stats.favWinPct, language)}%",
                                style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }

                    // Center real visual: form trajectory sparkline (when W/D/L exists) OR 1/X/2 mini bar chart
                    if (stats.hasFormSeries) {
                        MomentumSparklineCanvas(
                            points = stats.formSparkline,
                            lineColor = stats.favColor,
                            modifier = Modifier.size(width = 62.dp, height = 30.dp)
                        )
                    } else {
                        MiniOneXTwoBars(
                            homePct = stats.homeWinPct,
                            drawPct = stats.drawPct,
                            awayPct = stats.awayWinPct,
                            homeColor = ext.positive,
                            drawColor = ext.warning,
                            awayColor = ext.info,
                            modifier = Modifier.size(width = 62.dp, height = 32.dp)
                        )
                    }

                    // Right bar: draw %
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction = rightBarFraction)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(ext.danger)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = s.evtDraw,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${LocalizedFormatter.formatInt(stats.drawPct, language)}%",
                                style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniOneXTwoBars(
    homePct: Int,
    drawPct: Int,
    awayPct: Int,
    homeColor: Color,
    drawColor: Color,
    awayColor: Color,
    modifier: Modifier = Modifier
) {
    val maxP = maxOf(homePct, drawPct, awayPct, 1).toFloat()
    val bars = listOf(
        Triple("1", (homePct / maxP).coerceIn(0.12f, 1f), homeColor),
        Triple("X", (drawPct / maxP).coerceIn(0.12f, 1f), drawColor),
        Triple("2", (awayPct / maxP).coerceIn(0.12f, 1f), awayColor)
    )
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.Bottom
    ) {
        bars.forEach { (label, ratio, color) ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 12.dp, height = 20.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((20f * ratio).dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(color)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = androidx.compose.ui.unit.TextUnit(8.5f, androidx.compose.ui.unit.TextUnitType.Sp)
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

private data class FixtureStripMetrics(
    val hasRealData: Boolean,
    val homeWinPct: Int,
    val drawPct: Int,
    val awayWinPct: Int,
    val favWinPct: Int,
    val favLabel: String,
    val favColor: Color,
    val hasFormSeries: Boolean,
    val formSparkline: List<Float>
)

@Composable
private fun rememberFixtureStripMetrics(fixture: FixtureSummary): FixtureStripMetrics {
    val ext = GoalBinThemeDefaults.colors
    val s = LocalAppStrings.current

    return remember(
        fixture.id,
        fixture.status,
        fixture.homeScore,
        fixture.awayScore,
        fixture.homeBookOdds,
        fixture.drawBookOdds,
        fixture.awayBookOdds,
        fixture.homeTeam.form,
        fixture.awayTeam.form,
        fixture.homeTeam.played,
        fixture.homeTeam.points,
        fixture.homeTeam.goalsFor,
        fixture.homeTeam.goalsAgainst,
        fixture.awayTeam.played,
        fixture.awayTeam.points,
        fixture.awayTeam.goalsFor,
        fixture.awayTeam.goalsAgainst,
        s.evtDraw,
        s.aiWinLabel
    ) {
        val hasOdds = fixture.homeBookOdds != null && fixture.awayBookOdds != null &&
            fixture.homeBookOdds > 1.0 && fixture.awayBookOdds > 1.0
        val hasStandings = (fixture.homeTeam.played ?: 0) > 0 || (fixture.awayTeam.played ?: 0) > 0 ||
            fixture.homeTeam.points != null || fixture.awayTeam.points != null ||
            fixture.homeTeam.goalsFor != null || fixture.awayTeam.goalsFor != null
        val homeChars = fixture.homeTeam.form?.uppercase()?.filter { it == 'W' || it == 'D' || it == 'L' }.orEmpty()
        val awayChars = fixture.awayTeam.form?.uppercase()?.filter { it == 'W' || it == 'D' || it == 'L' }.orEmpty()
        val hasForm = homeChars.length >= 2 || awayChars.length >= 2
        val hasScore = fixture.homeScore != null && fixture.awayScore != null &&
            (fixture.status == MatchStatus.LIVE || fixture.status == MatchStatus.HALFTIME || fixture.status == MatchStatus.FINISHED)

        val hasRealData = hasOdds || hasStandings || hasForm || hasScore
        if (!hasRealData) {
            return@remember FixtureStripMetrics(
                hasRealData = false,
                homeWinPct = 0,
                drawPct = 0,
                awayWinPct = 0,
                favWinPct = 0,
                favLabel = "",
                favColor = ext.positive,
                hasFormSeries = false,
                formSparkline = emptyList()
            )
        }

        // True Dixon-Coles bivariate score matrix + Elo + standings + optional real odds blend
        val (lh, la) = com.example.domain.analytics.StatisticalEngine.estimateExpectedGoals(fixture)
        val matrix = com.example.domain.analytics.StatisticalEngine.buildScoreMatrix(lh, la, maxGoals = 6)
        var pHome = 0.0
        var pDraw = 0.0
        var pAway = 0.0
        for (h in matrix.indices) {
            for (a in matrix[h].indices) {
                val p = matrix[h][a]
                when {
                    h > a -> pHome += p
                    h == a -> pDraw += p
                    else -> pAway += p
                }
            }
        }

        // If real bookmaker odds exist, blend smoothly with overround-removed market probs
        if (hasOdds) {
            val oddsList = listOfNotNull(
                fixture.homeBookOdds,
                fixture.drawBookOdds ?: (1.0 / pDraw.coerceIn(0.12, 0.45)),
                fixture.awayBookOdds
            )
            val fair = com.example.domain.analytics.StatisticalEngine.removeOverround(oddsList)
            if (fair.size == 3) {
                pHome = pHome * 0.35 + fair[0] * 0.65
                pDraw = pDraw * 0.35 + fair[1] * 0.65
                pAway = pAway * 0.35 + fair[2] * 0.65
            }
        }

        // Adjust cleanly for real live or finished score
        if (hasScore) {
            val diff = (fixture.homeScore ?: 0) - (fixture.awayScore ?: 0)
            if (fixture.status == MatchStatus.FINISHED) {
                when {
                    diff > 0 -> { pHome = 1.0; pDraw = 0.0; pAway = 0.0 }
                    diff < 0 -> { pHome = 0.0; pDraw = 0.0; pAway = 1.0 }
                    else -> { pHome = 0.0; pDraw = 1.0; pAway = 0.0 }
                }
            } else {
                // Live / HT: shift probability toward leading team proportional to goal margin
                val boost = (diff * 0.24).coerceIn(-0.48, 0.48)
                pHome = (pHome + boost).coerceIn(0.03, 0.94)
                pAway = (pAway - boost).coerceIn(0.03, 0.94)
                pDraw = if (diff == 0) {
                    (pDraw * 1.28).coerceIn(0.14, 0.56)
                } else {
                    (pDraw * (0.72 - kotlin.math.abs(diff) * 0.14)).coerceIn(0.04, 0.34)
                }
            }
        }

        val total = (pHome + pDraw + pAway).coerceAtLeast(0.001)
        val homePct = ((pHome / total) * 100.0).toInt().coerceIn(0, 100)
        val drawPct = ((pDraw / total) * 100.0).toInt().coerceIn(0, 100)
        val awayPct = (100 - homePct - drawPct).coerceIn(0, 100)

        val homeCode = fixture.homeTeam.shortName.ifBlank { fixture.homeTeam.name.take(3).uppercase() }
        val awayCode = fixture.awayTeam.shortName.ifBlank { fixture.awayTeam.name.take(3).uppercase() }

        val (favPct, favLabel, favColor) = when {
            homePct >= awayPct && homePct >= drawPct -> Triple(homePct, homeCode, ext.positive)
            awayPct > homePct && awayPct >= drawPct -> Triple(awayPct, awayCode, ext.info)
            else -> Triple(maxOf(homePct, awayPct), if (homePct >= awayPct) homeCode else awayCode, ext.warning)
        }

        // Only use sparkline when REAL W/D/L match form exists — never fake a wave!
        val formSeries = if (hasForm) {
            val baseChars = if (homeChars.length >= awayChars.length) homeChars.takeLast(5) else awayChars.takeLast(5)
            val flipForAway = awayChars.length > homeChars.length
            baseChars.map { ch ->
                val v = when (ch) {
                    'W' -> 0.86f
                    'D' -> 0.48f
                    else -> 0.16f
                }
                if (flipForAway) 1f - v else v
            } + listOf((homePct / 100f).coerceIn(0.08f, 0.96f))
        } else {
            emptyList()
        }

        FixtureStripMetrics(
            hasRealData = true,
            homeWinPct = homePct,
            drawPct = drawPct,
            awayWinPct = awayPct,
            favWinPct = favPct,
            favLabel = favLabel,
            favColor = favColor,
            hasFormSeries = formSeries.size >= 3,
            formSparkline = formSeries
        )
    }
}

/**
 * Reusable live-updating match date, local kickoff time, and countdown pill.
 * Ticks every 1s for matches within 24h, every 30s when farther out, and stops for live/finished fixtures.
 */
@Composable
fun KickoffCountdownBadge(
    kickoffUtc: Long,
    status: MatchStatus,
    language: AppLanguage,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val ext = GoalBinThemeDefaults.colors
    val shouldTick = status == MatchStatus.SCHEDULED && kickoffUtc > 0L
    val nowMillis by produceState(initialValue = System.currentTimeMillis(), key1 = kickoffUtc, key2 = shouldTick) {
        if (!shouldTick) return@produceState
        while (true) {
            val now = System.currentTimeMillis()
            value = now
            val remaining = kickoffUtc - now
            if (remaining <= -60_000L) break
            delay(if (remaining in 1L..86_400_000L) 1_000L else 30_000L)
        }
    }

    val remainingMs = kickoffUtc - nowMillis
    val dateTimeText = if (kickoffUtc > 0L) LocalizedFormatter.formatDateTime(kickoffUtc, language) else "—"
    val isUrgent = shouldTick && remainingMs in 1L..3_600_000L
    val countdownText = if (shouldTick) formatKickoffCountdown(remainingMs, language) else null
    val pillAccent = if (isUrgent) ext.warning else ext.positive
    val pillBg = if (isUrgent) ext.warningContainer else ext.positiveContainer

    Column(
        modifier = modifier,
        horizontalAlignment = if (compact) Alignment.CenterHorizontally else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Schedule,
                contentDescription = null,
                tint = ext.textMuted,
                modifier = Modifier.size(if (compact) 11.dp else 13.dp)
            )
            Text(
                text = dateTimeText,
                style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        if (!countdownText.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(50),
                color = pillBg,
                border = BorderStroke(0.8.dp, pillAccent.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = if (compact) 7.dp else 9.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        tint = pillAccent,
                        modifier = Modifier.size(if (compact) 11.dp else 12.dp)
                    )
                    Text(
                        text = countdownText,
                        style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
                        color = pillAccent,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

fun formatKickoffCountdown(remainingMs: Long, language: AppLanguage): String {
    if (remainingMs <= 0L) {
        return when (language) {
            AppLanguage.PERSIAN -> "در حال شروع"
            AppLanguage.SORANI -> "بەم زووانە"
            AppLanguage.ENGLISH -> "Starting soon"
        }
    }
    val totalSec = remainingMs / 1000L
    val days = totalSec / 86400L
    val hours = (totalSec % 86400L) / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    val raw = if (days > 0L) {
        val dUnit = when (language) {
            AppLanguage.PERSIAN -> "ر"
            AppLanguage.SORANI -> "ڕ"
            AppLanguage.ENGLISH -> "d"
        }
        val hUnit = when (language) {
            AppLanguage.PERSIAN -> "س"
            AppLanguage.SORANI -> "ک"
            AppLanguage.ENGLISH -> "h"
        }
        val mUnit = when (language) {
            AppLanguage.PERSIAN -> "د"
            AppLanguage.SORANI -> "خ"
            AppLanguage.ENGLISH -> "m"
        }
        "${days}$dUnit ${hours.toString().padStart(2, '0')}$hUnit ${mins.toString().padStart(2, '0')}$mUnit"
    } else {
        "\u2066${hours.toString().padStart(2, '0')}:${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}\u2069"
    }
    return LocalizedFormatter.localizeDigits(raw, language)
}

