package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalizedFormatter
import com.example.ui.theme.GoalBinThemeDefaults
import com.example.ui.theme.TabularNumberStyle

/**
 * Broadcast-grade sliding pill segmented control (LTR & RTL safe).
 */
@Composable
fun BroadcastSegmentedToggle(
    items: List<Pair<String, String>>, // label to testTag
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = GoalBinThemeDefaults.colors
    if (items.isEmpty()) return
    val clampedIndex = selectedIndex.coerceIn(0, items.lastIndex)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, ext.border)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp)
                .height(42.dp)
        ) {
            val segmentWidth = maxWidth / items.size
            val indicatorOffset by animateDpAsState(
                targetValue = segmentWidth * clampedIndex,
                animationSpec = spring(dampingRatio = 0.85f, stiffness = 460f),
                label = "segmentSlide"
            )

            // Sliding active pill
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(segmentWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.primary)
            )

            Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
                items.forEachIndexed { idx, (label, tag) ->
                    val selected = idx == clampedIndex
                    val textColor by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(180),
                        label = "segmentText_$idx"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .clickable { onSelect(idx) }
                            .testTag(tag),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact circular probability progress arc for Home Daily AI Slips carousel cards.
 */
@Composable
fun ProbabilityMiniArc(
    probabilityPercent: Int,
    accent: Color,
    language: AppLanguage,
    diameter: Dp = 44.dp
) {
    val clamped = probabilityPercent.coerceIn(0, 100)
    Box(
        modifier = Modifier.size(diameter),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(diameter)) {
            val strokeW = 4.dp.toPx()
            val arcSize = Size(size.width - strokeW, size.height - strokeW)
            val topLeft = Offset(strokeW / 2f, strokeW / 2f)
            drawArc(
                color = accent.copy(alpha = 0.16f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
            drawArc(
                color = accent,
                startAngle = -90f,
                sweepAngle = (clamped / 100f) * 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
        }
        Text(
            text = "${LocalizedFormatter.formatInt(clamped, language)}%",
            style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle).copy(fontWeight = FontWeight.Bold),
            color = accent,
            maxLines = 1
        )
    }
}

/**
 * Subtle animated stadium-radar rings layered over the Home hero banner.
 */
@Composable
fun StadiumRadarOverlay(
    modifier: Modifier = Modifier,
    radarColor: Color = GoalBinThemeDefaults.colors.positive
) {
    val transition = rememberInfiniteTransition(label = "radarPulse")
    val pulse by transition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "radarRadius"
    )
    Canvas(modifier = modifier) {
        val cx = size.width * 0.78f
        val cy = size.height * 0.36f
        val maxR = size.minDimension * 0.85f

        drawCircle(
            color = radarColor.copy(alpha = 0.10f),
            radius = maxR * 0.35f,
            center = Offset(cx, cy),
            style = Stroke(width = 1.dp.toPx())
        )
        drawCircle(
            color = radarColor.copy(alpha = 0.08f),
            radius = maxR * 0.65f,
            center = Offset(cx, cy),
            style = Stroke(width = 1.dp.toPx())
        )
        drawCircle(
            color = radarColor.copy(alpha = (1f - pulse) * 0.28f),
            radius = maxR * pulse,
            center = Offset(cx, cy),
            style = Stroke(width = 1.5.dp.toPx())
        )
        drawCircle(
            color = radarColor.copy(alpha = 0.6f),
            radius = 3.dp.toPx(),
            center = Offset(cx, cy)
        )
    }
}

/**
 * Stylized isometric football pitch empty-state rendered in pure Compose Canvas
 * with a clear reconnect/refresh CTA button.
 */
@Composable
fun IsometricPitchEmptyState(
    title: String,
    body: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val ext = GoalBinThemeDefaults.colors
    val transition = rememberInfiniteTransition(label = "isoPulse")
    val scan by transition.animateFloat(
        initialValue = 0.18f,
        targetValue = 0.82f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Reverse),
        label = "isoScan"
    )

    GoalBinCard(
        modifier = modifier,
        accentBorderColor = ext.positive.copy(alpha = 0.22f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp)
            ) {
                val w = size.width
                val h = size.height
                val topLeft = Offset(w * 0.22f, h * 0.16f)
                val topRight = Offset(w * 0.78f, h * 0.16f)
                val bottomRight = Offset(w * 0.94f, h * 0.86f)
                val bottomLeft = Offset(w * 0.06f, h * 0.86f)

                val pitchPath = Path().apply {
                    moveTo(topLeft.x, topLeft.y)
                    lineTo(topRight.x, topRight.y)
                    lineTo(bottomRight.x, bottomRight.y)
                    lineTo(bottomLeft.x, bottomLeft.y)
                    close()
                }

                // Soft glowing pitch base
                drawPath(
                    path = pitchPath,
                    brush = Brush.verticalGradient(
                        listOf(
                            ext.positive.copy(alpha = 0.12f),
                            ext.positive.copy(alpha = 0.04f)
                        )
                    )
                )

                // Subtle mowed stripes + radar scan line inside clipped pitch
                clipPath(pitchPath) {
                    val stripeCount = 6
                    for (i in 0 until stripeCount step 2) {
                        val x0 = w * (i.toFloat() / stripeCount)
                        val x1 = w * ((i + 1f) / stripeCount)
                        drawRect(
                            color = ext.positive.copy(alpha = 0.04f),
                            topLeft = Offset(x0, 0f),
                            size = Size(x1 - x0, h)
                        )
                    }
                    val scanY = h * scan
                    drawLine(
                        brush = Brush.horizontalGradient(
                            listOf(Color.Transparent, ext.positive.copy(alpha = 0.6f), Color.Transparent)
                        ),
                        start = Offset(0f, scanY),
                        end = Offset(w, scanY),
                        strokeWidth = 2.dp.toPx()
                    )
                }

                // Outer pitch border
                val lineColor = ext.positive.copy(alpha = 0.48f)
                val stroke = Stroke(width = 1.4.dp.toPx())
                drawPath(pitchPath, color = lineColor, style = stroke)

                // Midfield horizontal line in perspective
                val midLeft = Offset((topLeft.x + bottomLeft.x) / 2f, (topLeft.y + bottomLeft.y) / 2f)
                val midRight = Offset((topRight.x + bottomRight.x) / 2f, (topRight.y + bottomRight.y) / 2f)
                drawLine(lineColor, midLeft, midRight, strokeWidth = 1.2.dp.toPx())

                // Center oval
                val cx = w / 2f
                val cy = (topLeft.y + bottomLeft.y) / 2f
                drawOval(
                    color = lineColor,
                    topLeft = Offset(cx - w * 0.11f, cy - h * 0.14f),
                    size = Size(w * 0.22f, h * 0.28f),
                    style = stroke
                )
                drawCircle(color = ext.positive, radius = 3.dp.toPx(), center = Offset(cx, cy))

                // Top & bottom penalty boxes (trapezoids)
                val topBox = Path().apply {
                    moveTo(w * 0.36f, topLeft.y)
                    lineTo(w * 0.64f, topRight.y)
                    lineTo(w * 0.67f, h * 0.30f)
                    lineTo(w * 0.33f, h * 0.30f)
                    close()
                }
                val botBox = Path().apply {
                    moveTo(w * 0.30f, h * 0.66f)
                    lineTo(w * 0.70f, h * 0.66f)
                    lineTo(w * 0.75f, bottomLeft.y)
                    lineTo(w * 0.25f, bottomRight.y)
                    close()
                }
                drawPath(topBox, color = lineColor.copy(alpha = 0.7f), style = stroke)
                drawPath(botBox, color = lineColor.copy(alpha = 0.7f), style = stroke)

                // Tactical glowing player nodes & passing vectors (matches reference pitch graphic)
                val nodes = listOf(
                    Offset(w * 0.29f, h * 0.42f) to ext.positive,
                    Offset(w * 0.42f, h * 0.34f) to ext.positive,
                    Offset(w * 0.57f, h * 0.56f) to ext.warning,
                    Offset(w * 0.71f, h * 0.47f) to ext.positive,
                    Offset(w * 0.46f, h * 0.71f) to ext.info,
                    Offset(w * 0.63f, h * 0.32f) to ext.warning
                )
                val links = listOf(0 to 1, 1 to 2, 2 to 3, 2 to 4, 1 to 5, 3 to 5)
                links.forEach { (a, b) ->
                    drawLine(
                        color = ext.positive.copy(alpha = 0.28f),
                        start = nodes[a].first,
                        end = nodes[b].first,
                        strokeWidth = 1.dp.toPx()
                    )
                }
                nodes.forEach { (pt, col) ->
                    drawCircle(color = col.copy(alpha = 0.22f), radius = 7.dp.toPx(), center = pt)
                    drawCircle(color = col, radius = 2.8.dp.toPx(), center = pt)
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            if (actionLabel != null && onAction != null) {
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("empty_pitch_retry_btn")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(actionLabel, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * Compact glowing emerald momentum sparkline chart displayed inside Matches fixture cards.
 * Uses deterministic points derived from fixture data (form/odds/score momentum).
 */
@Composable
fun MomentumSparklineCanvas(
    points: List<Float>,
    modifier: Modifier = Modifier,
    lineColor: Color = GoalBinThemeDefaults.colors.positive
) {
    Canvas(modifier = modifier) {
        if (points.size < 2) return@Canvas
        val w = size.width
        val h = size.height
        val padTop = 3.dp.toPx()
        val padBot = 2.dp.toPx()
        val usableH = (h - padTop - padBot).coerceAtLeast(1f)
        val minV = points.minOrNull() ?: 0f
        val maxV = points.maxOrNull() ?: 1f
        val range = (maxV - minV).coerceAtLeast(0.08f)

        val coords = points.mapIndexed { idx, v ->
            val x = (idx.toFloat() / (points.size - 1).coerceAtLeast(1)) * w
            val normalized = ((v - minV) / range).coerceIn(0f, 1f)
            val y = padTop + (1f - normalized) * usableH
            Offset(x, y)
        }

        val linePath = Path().apply {
            moveTo(coords.first().x, coords.first().y)
            for (i in 0 until coords.lastIndex) {
                val p0 = coords[i]
                val p1 = coords[i + 1]
                val midX = (p0.x + p1.x) / 2f
                cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
            }
        }
        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(coords.last().x, h)
            lineTo(coords.first().x, h)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                listOf(
                    lineColor.copy(alpha = 0.28f),
                    lineColor.copy(alpha = 0.02f)
                )
            )
        )
        // Subtle glow underlay
        drawPath(
            path = linePath,
            color = lineColor.copy(alpha = 0.28f),
            style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

/**
 * Crisp 4-point sparkle star icon matching the glowing mint AI FAB in the showcase.
 */
@Composable
fun FourPointSparkleIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val waist = w * 0.14f

        val path = Path().apply {
            moveTo(cx, h * 0.06f)
            quadraticTo(cx + waist, cy - waist, w * 0.94f, cy)
            quadraticTo(cx + waist, cy + waist, cx, h * 0.94f)
            quadraticTo(cx - waist, cy + waist, w * 0.06f, cy)
            quadraticTo(cx - waist, cy - waist, cx, h * 0.06f)
            close()
        }
        drawPath(path = path, color = tint)
    }
}

