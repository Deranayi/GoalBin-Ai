package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.core.i18n.DynamicTextLocalizer
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.LocalizedFormatter
import com.example.core.i18n.OddsFormat
import com.example.domain.analytics.StatisticalEngine
import com.example.domain.model.EvaluatedMarket
import com.example.domain.model.MatchStatus
import com.example.domain.model.PredictionRecord
import com.example.domain.model.RiskLevel
import com.example.domain.model.SlipSelection
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.AnimationIntensity
import com.example.ui.theme.CrimsonRisk
import com.example.ui.theme.CyanInfo
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.LocalAnimationConfig
import com.example.ui.theme.TabularNumberStyle
import kotlinx.coroutines.delay

/**
 * Static neutral tokens and confidence bar gradients shared across card tiers.
 */
private object MatchCardPalette {
    val NeonGreenCore = Color(0xFF1BF08A)
    val NeonGreenDeep = Color(0xFF0A8F50)
    val NeonGreenLight = Color(0xFF6EFAC0)
    val TextBright = Color(0xFFF7FCF9)
    val TextSoft = Color(0xFFD0DDD7)
    val TextLabel = Color(0xFFA6B8B0)
    val OrangeStart = Color(0xFFFF981A)
    val OrangeEnd = Color(0xFFFFC15A)
}

/**
 * Tier-specific obsidian glass background, border, glow, and surface tokens.
 */
@Immutable
private data class MatchCardTierTheme(
    val bgStart: Color,
    val bgDeep: Color,
    val bgMid: Color,
    val bgEnd: Color,
    val glassBoxFill: Color,
    val pillFill: Color,
    val trackDark: Color,
    val accentCore: Color,
    val accentMid: Color,
    val accentDeep: Color,
    val accentLight: Color,
    val streakTint: Color
)

private fun matchCardThemeFor(riskLevel: RiskLevel): MatchCardTierTheme = when (riskLevel) {
    RiskLevel.LOW -> MatchCardTierTheme(
        bgStart = Color(0xFF030807),
        bgDeep = Color(0xFF061A13),
        bgMid = Color(0xFF0A241B),
        bgEnd = Color(0xFF020A08),
        glassBoxFill = Color(0x9904130F),
        pillFill = Color(0xCC062118),
        trackDark = Color(0xFF103025),
        accentCore = Color(0xFF1BF08A),
        accentMid = EmeraldPrimary,
        accentDeep = EmeraldSoft,
        accentLight = Color(0xFF6EFAC0),
        streakTint = EmeraldBright
    )
    RiskLevel.MEDIUM -> MatchCardTierTheme(
        bgStart = Color(0xFF03070B),
        bgDeep = Color(0xFF061826),
        bgMid = Color(0xFF0A2538),
        bgEnd = Color(0xFF02080D),
        glassBoxFill = Color(0x9904131E),
        pillFill = Color(0xCC072033),
        trackDark = Color(0xFF102A3E),
        accentCore = Color(0xFF38BDF8),
        accentMid = CyanInfo,
        accentDeep = Color(0xFF0284C7),
        accentLight = Color(0xFF7DD3FC),
        streakTint = Color(0xFFBAE6FD)
    )
    RiskLevel.HIGH -> MatchCardTierTheme(
        bgStart = Color(0xFF0A0603),
        bgDeep = Color(0xFF211406),
        bgMid = Color(0xFF2E1C08),
        bgEnd = Color(0xFF0B0702),
        glassBoxFill = Color(0x991A1004),
        pillFill = Color(0xCC271705),
        trackDark = Color(0xFF35220B),
        accentCore = Color(0xFFF5A524),
        accentMid = AmberWarn,
        accentDeep = Color(0xFFD97706),
        accentLight = Color(0xFFFCD34D),
        streakTint = Color(0xFFFDE68A)
    )
    RiskLevel.VERY_HIGH -> MatchCardTierTheme(
        bgStart = Color(0xFF0A0305),
        bgDeep = Color(0xFF22080F),
        bgMid = Color(0xFF300B15),
        bgEnd = Color(0xFF0B0205),
        glassBoxFill = Color(0x991C060B),
        pillFill = Color(0xCC290912),
        trackDark = Color(0xFF3A121C),
        accentCore = Color(0xFFF43F5E),
        accentMid = CrimsonRisk,
        accentDeep = Color(0xFFBE123C),
        accentLight = Color(0xFFFDA4AF),
        streakTint = Color(0xFFFECDD3)
    )
}

/**
 * Immutable UI model consumed by [MatchPredictionCard].
 * Every displayed field is supplied dynamically by callers.
 */
@Immutable
data class MatchPredictionCardData(
    val id: String,
    val homeTeamName: String,
    val awayTeamName: String,
    val homeLogoUrl: String?,
    val awayLogoUrl: String?,
    val leagueName: String,
    val marketName: String,
    val selectionLabel: String,
    val riskLevel: RiskLevel,
    val riskBadgeText: String,
    val kickoffUtc: Long,
    val status: MatchStatus,
    val modelProbability: Double,
    val displayOdds: Double,
    val oddsLabel: String,
    val valueScore: Int,
    val predictionConfidence: Int,
    val dataConfidence: Int,
    val modelProbLabel: String,
    val valueScoreLabel: String,
    val predictionConfidenceLabel: String,
    val dataConfidenceLabel: String,
    val vsLabel: String,
    val scoreText: String? = null
)

/**
 * Shared localized label for the slightly risky tier across all match screens.
 */
fun slightlyRiskyText(language: AppLanguage): String = when (language) {
    AppLanguage.PERSIAN -> "کمی ریسکی"
    AppLanguage.SORANI -> "کەمێک مەترسیدار"
    AppLanguage.ENGLISH -> "Slightly Risky"
}

/**
 * Builds a unified [MatchPredictionCardData] instance from an [EvaluatedMarket]
 * generated by the shared Home screen [com.example.domain.analytics.MarketScanner] algorithm.
 */
fun buildMatchPredictionCardData(
    market: EvaluatedMarket,
    kickoffUtc: Long,
    status: MatchStatus,
    homeLogoUrl: String?,
    awayLogoUrl: String?,
    strings: AppStrings,
    language: AppLanguage,
    homeShort: String? = null,
    awayShort: String? = null,
    scoreText: String? = null,
    cardId: String = "${market.fixtureId}_${market.marketKey}_${market.selectionKey}"
): MatchPredictionCardData {
    val riskText = when (market.riskLevel) {
        RiskLevel.LOW -> strings.riskLow
        RiskLevel.MEDIUM -> strings.riskMedium
        RiskLevel.HIGH -> slightlyRiskyText(language)
        RiskLevel.VERY_HIGH -> strings.riskVeryHigh
    }
    val displayOdds = market.bookmakerOdds ?: market.fairOdds
    val oddsLabel = if (market.bookmakerOdds != null) strings.bookmakerOdds else strings.fairShort
    val resolvedSelection = if (homeShort != null && awayShort != null) {
        DynamicTextLocalizer.selectionLabel(
            market.marketKey,
            market.selectionKey,
            market.selectionLabel,
            strings,
            homeShort,
            awayShort
        )
    } else {
        DynamicTextLocalizer.selectionLabel(
            market.marketKey,
            market.selectionKey,
            market.selectionLabel,
            strings
        )
    }

    return MatchPredictionCardData(
        id = cardId,
        homeTeamName = market.homeTeam,
        awayTeamName = market.awayTeam,
        homeLogoUrl = homeLogoUrl,
        awayLogoUrl = awayLogoUrl,
        leagueName = market.leagueName,
        marketName = DynamicTextLocalizer.marketName(market.marketKey, market.marketName, strings),
        selectionLabel = resolvedSelection,
        riskLevel = market.riskLevel,
        riskBadgeText = riskText,
        kickoffUtc = kickoffUtc,
        status = status,
        modelProbability = market.estimatedProbability,
        displayOdds = displayOdds,
        oddsLabel = oddsLabel,
        valueScore = market.valueScore,
        predictionConfidence = market.predictionConfidence,
        dataConfidence = market.dataConfidence,
        modelProbLabel = strings.estProb,
        valueScoreLabel = strings.valueScore,
        predictionConfidenceLabel = strings.predictionConfidence,
        dataConfidenceLabel = strings.dataConfidence,
        vsLabel = strings.vsLabel,
        scoreText = scoreText
    )
}

/**
 * Matches the exact probability-to-risk-tier thresholds used by the Home screen scanner.
 */
fun riskLevelForProbability(prob: Double): RiskLevel = when {
    prob >= 0.72 -> RiskLevel.LOW
    prob >= 0.52 -> RiskLevel.MEDIUM
    prob >= 0.34 -> RiskLevel.HIGH
    else -> RiskLevel.VERY_HIGH
}

/**
 * Builds a unified [MatchPredictionCardData] from an AI Slip [SlipSelection]
 * using the same risk badge labels and value score formula as the Home screen.
 */
fun buildMatchPredictionCardDataFromSlipSelection(
    selection: SlipSelection,
    homeLogoUrl: String?,
    awayLogoUrl: String?,
    status: MatchStatus,
    strings: AppStrings,
    language: AppLanguage,
    scoreText: String? = null,
    cardId: String = "slip_${selection.fixtureId}_${selection.marketKey}_${selection.selectionKey}"
): MatchPredictionCardData {
    val riskText = when (selection.riskLevel) {
        RiskLevel.LOW -> strings.riskLow
        RiskLevel.MEDIUM -> strings.riskMedium
        RiskLevel.HIGH -> slightlyRiskyText(language)
        RiskLevel.VERY_HIGH -> strings.riskVeryHigh
    }
    val valueScore = StatisticalEngine.computeValueScore(
        estimatedProb = selection.estimatedProbability,
        expectedValue = selection.expectedValue,
        dataConfidence = selection.dataConfidence,
        modelUncertainty = 1.35
    )
    return MatchPredictionCardData(
        id = cardId,
        homeTeamName = selection.homeTeam,
        awayTeamName = selection.awayTeam,
        homeLogoUrl = homeLogoUrl,
        awayLogoUrl = awayLogoUrl,
        leagueName = selection.leagueName,
        marketName = DynamicTextLocalizer.marketName(selection.marketKey, selection.marketName, strings),
        selectionLabel = DynamicTextLocalizer.selectionLabel(
            selection.marketKey,
            selection.selectionKey,
            selection.selectionLabel,
            strings
        ),
        riskLevel = selection.riskLevel,
        riskBadgeText = riskText,
        kickoffUtc = selection.kickoffUtc,
        status = status,
        modelProbability = selection.estimatedProbability,
        displayOdds = selection.oddsUsed,
        oddsLabel = if (selection.isFairOddsOnly) strings.fairShort else strings.bookmakerOdds,
        valueScore = valueScore,
        predictionConfidence = selection.predictionConfidence,
        dataConfidence = selection.dataConfidence,
        modelProbLabel = strings.estProb,
        valueScoreLabel = strings.valueScore,
        predictionConfidenceLabel = strings.predictionConfidence,
        dataConfidenceLabel = strings.dataConfidence,
        vsLabel = strings.vsLabel,
        scoreText = scoreText
    )
}

/**
 * Builds a unified [MatchPredictionCardData] from a single tracked [PredictionRecord]
 * while preserving the immutable pre-match probability, odds, and confidence snapshot.
 */
fun buildMatchPredictionCardDataFromPredictionRecord(
    record: PredictionRecord,
    homeLogoUrl: String?,
    awayLogoUrl: String?,
    status: MatchStatus,
    strings: AppStrings,
    language: AppLanguage,
    scoreText: String? = null
): MatchPredictionCardData {
    val riskLevel = riskLevelForProbability(record.originalProbability)
    val riskText = when (riskLevel) {
        RiskLevel.LOW -> strings.riskLow
        RiskLevel.MEDIUM -> strings.riskMedium
        RiskLevel.HIGH -> slightlyRiskyText(language)
        RiskLevel.VERY_HIGH -> strings.riskVeryHigh
    }
    val valueScore = StatisticalEngine.computeValueScore(
        estimatedProb = record.originalProbability,
        expectedValue = record.originalEv,
        dataConfidence = record.dataConfidence,
        modelUncertainty = 1.35
    )
    val displayOdds = record.originalOdds ?: record.fairOdds
    return MatchPredictionCardData(
        id = record.id,
        homeTeamName = record.homeTeam,
        awayTeamName = record.awayTeam,
        homeLogoUrl = homeLogoUrl,
        awayLogoUrl = awayLogoUrl,
        leagueName = record.leagueName,
        marketName = DynamicTextLocalizer.marketName(record.marketKey, record.marketName, strings),
        selectionLabel = DynamicTextLocalizer.selectionLabel(
            record.marketKey,
            record.selectionKey,
            record.selectionLabel,
            strings
        ),
        riskLevel = riskLevel,
        riskBadgeText = riskText,
        kickoffUtc = record.kickoffUtc,
        status = status,
        modelProbability = record.originalProbability,
        displayOdds = displayOdds,
        oddsLabel = if (record.originalOdds != null) strings.bookmakerOdds else strings.fairShort,
        valueScore = valueScore,
        predictionConfidence = record.predictionConfidence,
        dataConfidence = record.dataConfidence,
        modelProbLabel = strings.estProb,
        valueScoreLabel = strings.valueScore,
        predictionConfidenceLabel = strings.predictionConfidence,
        dataConfidenceLabel = strings.dataConfidence,
        vsLabel = strings.vsLabel,
        scoreText = scoreText
    )
}

/**
 * Futuristic obsidian-emerald glassmorphism football prediction card.
 *
 * Adapts smoothly across compact mobile screens, wide foldables/tablets,
 * and both LTR and RTL locales while honoring [LocalAnimationConfig].
 */
@Composable
fun MatchPredictionCard(
    data: MatchPredictionCardData,
    language: AppLanguage,
    oddsFormat: OddsFormat,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onPredictionClick: () -> Unit = onClick,
    isFavorite: Boolean = false,
    onFavoriteClick: (() -> Unit)? = null,
    statusBadgeText: String? = null,
    statusBadgeColor: Color? = null,
    footerNote: String? = null,
    trailingHeaderContent: (@Composable () -> Unit)? = null
) {
    val s = LocalAppStrings.current
    val animConfig = LocalAnimationConfig.current
    val layoutDirection = LocalLayoutDirection.current
    val isRtl = layoutDirection == LayoutDirection.Rtl

    // Subtle press scale feedback matching app animation preferences
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && animConfig.enabled) animConfig.intensity.pressScale else 1f,
        animationSpec = if (animConfig.enabled) {
            spring(
                dampingRatio = when (animConfig.intensity) {
                    AnimationIntensity.HIGH -> Spring.DampingRatioLowBouncy
                    AnimationIntensity.MEDIUM -> Spring.DampingRatioMediumBouncy
                    AnimationIntensity.LOW -> Spring.DampingRatioNoBouncy
                },
                stiffness = Spring.StiffnessMediumLow
            )
        } else tween(0),
        label = "match_card_press_scale"
    )

    // Subtle animated progress values triggered on first composition / data change
    var entered by remember(data.id) { mutableStateOf(!animConfig.enabled) }
    LaunchedEffect(data.id, animConfig.enabled) {
        entered = true
    }

    val progressSpec = if (animConfig.enabled) {
        tween<Float>(
            durationMillis = when (animConfig.intensity) {
                AnimationIntensity.HIGH -> 780
                AnimationIntensity.MEDIUM -> 580
                AnimationIntensity.LOW -> 360
            },
            easing = FastOutSlowInEasing
        )
    } else tween(0)

    val modelProbFraction = data.modelProbability.toFloat().coerceIn(0f, 1f)
    val animatedModelProb by animateFloatAsState(
        targetValue = if (entered) modelProbFraction else 0f,
        animationSpec = progressSpec,
        label = "match_card_model_prob"
    )

    val animatedPredConf by animateFloatAsState(
        targetValue = if (entered) (data.predictionConfidence / 100f).coerceIn(0f, 1f) else 0f,
        animationSpec = progressSpec,
        label = "match_card_pred_conf"
    )

    val animatedDataConf by animateFloatAsState(
        targetValue = if (entered) (data.dataConfidence / 100f).coerceIn(0f, 1f) else 0f,
        animationSpec = progressSpec,
        label = "match_card_data_conf"
    )

    // Live ticking kickoff countdown for scheduled fixtures
    val shouldTick = data.status == MatchStatus.SCHEDULED && data.kickoffUtc > 0L
    val nowMillis by produceState(
        initialValue = System.currentTimeMillis(),
        key1 = data.kickoffUtc,
        key2 = shouldTick
    ) {
        if (!shouldTick) return@produceState
        while (true) {
            val now = System.currentTimeMillis()
            value = now
            val remaining = data.kickoffUtc - now
            if (remaining <= -60_000L) break
            delay(if (remaining in 1L..86_400_000L) 1_000L else 30_000L)
        }
    }
    val remainingMs = data.kickoffUtc - nowMillis
    val countdownText = if (shouldTick) formatKickoffCountdown(remainingMs, language) else null
    val isUrgentCountdown = shouldTick && remainingMs in 1L..3_600_000L

    val tierTheme = remember(data.riskLevel) { matchCardThemeFor(data.riskLevel) }
    val cardShape = RoundedCornerShape(20.dp)
    val borderBrush = remember(tierTheme) {
        Brush.linearGradient(
            colorStops = arrayOf(
                0.0f to tierTheme.accentCore.copy(alpha = 0.85f),
                0.22f to tierTheme.accentMid.copy(alpha = 0.45f),
                0.5f to tierTheme.accentDeep.copy(alpha = 0.25f),
                0.78f to tierTheme.accentMid.copy(alpha = 0.50f),
                1.0f to tierTheme.accentCore.copy(alpha = 0.82f)
            )
        )
    }

    val riskAccent = tierTheme.accentCore

    val cardA11y = "${data.homeTeamName} ${data.vsLabel} ${data.awayTeamName}, ${data.leagueName}, " +
        "${data.selectionLabel}, ${data.riskBadgeText}"

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(cardShape)
            .drawBehind {
                val w = size.width
                val h = size.height

                // Base obsidian-to-tier-tint diagonal surface
                drawRect(
                    brush = Brush.linearGradient(
                        colorStops = arrayOf(
                            0.0f to tierTheme.bgStart,
                            0.35f to tierTheme.bgDeep,
                            0.68f to tierTheme.bgMid,
                            1.0f to tierTheme.bgEnd
                        ),
                        start = Offset(if (isRtl) w else 0f, 0f),
                        end = Offset(if (isRtl) 0f else w, h)
                    )
                )

                // Soft radial glow near the top-start (behind team crests)
                val startGlowX = if (isRtl) w * 0.88f else w * 0.12f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            tierTheme.accentCore.copy(alpha = 0.18f),
                            Color.Transparent
                        ),
                        center = Offset(startGlowX, h * 0.10f),
                        radius = w * 0.42f
                    ),
                    center = Offset(startGlowX, h * 0.10f),
                    radius = w * 0.42f
                )

                // Soft radial glow behind the risk badge / upper-end edge
                val endGlowX = if (isRtl) w * 0.12f else w * 0.88f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            riskAccent.copy(alpha = 0.18f),
                            Color.Transparent
                        ),
                        center = Offset(endGlowX, h * 0.14f),
                        radius = w * 0.36f
                    ),
                    center = Offset(endGlowX, h * 0.14f),
                    radius = w * 0.36f
                )

                // Subtle bottom-start neon corner bevel flare echoing reference art
                val flareX = if (isRtl) w else 0f
                val flareDir = if (isRtl) -1f else 1f
                val bevelPath = Path().apply {
                    moveTo(flareX, h * 0.72f)
                    lineTo(flareX + flareDir * (w * 0.14f), h)
                    lineTo(flareX + flareDir * (w * 0.08f), h)
                    lineTo(flareX, h * 0.84f)
                    close()
                }
                drawPath(
                    path = bevelPath,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            tierTheme.accentCore.copy(alpha = 0.38f),
                            tierTheme.accentDeep.copy(alpha = 0.06f)
                        ),
                        start = Offset(flareX, h * 0.72f),
                        end = Offset(flareX + flareDir * (w * 0.14f), h)
                    )
                )

                // Delicate glossy diagonal light streaks through the dark glass surface
                val s1x0 = if (isRtl) w * 0.30f else w * 0.70f
                val s1x1 = if (isRtl) w * 0.56f else w * 0.44f
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            tierTheme.streakTint.copy(alpha = 0.12f),
                            Color.Transparent
                        ),
                        start = Offset(s1x0, 0f),
                        end = Offset(s1x1, h)
                    ),
                    start = Offset(s1x0, 0f),
                    end = Offset(s1x1, h),
                    strokeWidth = 2.dp.toPx()
                )
                val s2x0 = if (isRtl) w * 0.23f else w * 0.77f
                val s2x1 = if (isRtl) w * 0.50f else w * 0.50f
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            tierTheme.accentMid.copy(alpha = 0.07f),
                            Color.Transparent
                        ),
                        start = Offset(s2x0, 0f),
                        end = Offset(s2x1, h)
                    ),
                    start = Offset(s2x0, 0f),
                    end = Offset(s2x1, h),
                    strokeWidth = 10.dp.toPx()
                )

                // Subtle inner top-edge glass sheen
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.14f),
                            Color.Transparent
                        )
                    ),
                    start = Offset(w * 0.06f, 1.dp.toPx()),
                    end = Offset(w * 0.94f, 1.dp.toPx()),
                    strokeWidth = 1.dp.toPx()
                )
            }
            .border(width = 1.25.dp, brush = borderBrush, shape = cardShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = tierTheme.accentMid.copy(alpha = 0.28f)),
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = cardA11y }
            .testTag("match_prediction_card_${data.id}")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            val isWide = maxWidth >= 420.dp
            val isCompact = maxWidth < 340.dp
            val sideBySideConfidence = maxWidth >= 300.dp
            val railWidth = when {
                isWide -> 76.dp
                isCompact -> 54.dp
                else -> 64.dp
            }
            val crestSize = when {
                isWide -> 48.dp
                isCompact -> 36.dp
                else -> 42.dp
            }
            val gaugeSize = when {
                isWide -> 82.dp
                isCompact -> 66.dp
                else -> 76.dp
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                // Main upper section: left vertical team rail + vertical divider + match info/stats
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left vertical column: Home logo, VS, Away logo
                    Column(
                        modifier = Modifier
                            .width(railWidth)
                            .fillMaxHeight()
                            .padding(vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        MatchCardTeamCrest(
                            name = data.homeTeamName,
                            logoUrl = data.homeLogoUrl,
                            size = crestSize,
                            tierTheme = tierTheme
                        )
                        Spacer(Modifier.height(if (isCompact) 4.dp else 6.dp))
                        Text(
                            text = data.vsLabel.uppercase(),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.2.sp,
                                fontSize = if (isCompact) 11.sp else 13.sp
                            ),
                            color = MatchCardPalette.TextBright,
                            maxLines = 1
                        )
                        Spacer(Modifier.height(if (isCompact) 4.dp else 6.dp))
                        MatchCardTeamCrest(
                            name = data.awayTeamName,
                            logoUrl = data.awayLogoUrl,
                            size = crestSize,
                            tierTheme = tierTheme
                        )
                    }

                    // Thin glowing vertical tier divider
                    Box(
                        modifier = Modifier
                            .padding(horizontal = if (isCompact) 8.dp else 10.dp)
                            .fillMaxHeight()
                            .padding(vertical = 4.dp)
                            .width(1.5.dp)
                            .background(
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.0f to Color.Transparent,
                                        0.16f to tierTheme.accentCore.copy(alpha = 0.85f),
                                        0.50f to tierTheme.accentMid,
                                        0.84f to tierTheme.accentCore.copy(alpha = 0.80f),
                                        1.0f to Color.Transparent
                                    )
                                )
                            )
                    )

                    // Right main content area
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // 1. Header: Match title, league/market subtitle, glowing risk pill
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "${data.homeTeamName} ${data.vsLabel} ${data.awayTeamName}",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = if (isCompact) 13.5.sp else 15.5.sp,
                                        lineHeight = if (isCompact) 17.sp else 19.sp
                                    ),
                                    color = MatchCardPalette.TextBright,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.EmojiEvents,
                                        contentDescription = null,
                                        tint = MatchCardPalette.TextSoft.copy(alpha = 0.88f),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = data.leagueName,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = if (isCompact) 10.5.sp else 11.5.sp
                                        ),
                                        color = MatchCardPalette.TextSoft.copy(alpha = 0.90f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (data.marketName.isNotBlank()) {
                                    Text(
                                        text = data.marketName,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = if (isCompact) 10.5.sp else 11.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = tierTheme.accentLight.copy(alpha = 0.92f),
                                        softWrap = true
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                RiskShieldBadge(
                                    text = data.riskBadgeText,
                                    accent = riskAccent,
                                    compact = isCompact
                                )
                                if (onFavoriteClick != null) {
                                    IconButton(
                                        onClick = onFavoriteClick,
                                        modifier = Modifier.testTag("fav_btn_${data.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                            contentDescription = s.favorites,
                                            tint = if (isFavorite) AmberWarn else MatchCardPalette.TextLabel,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                                trailingHeaderContent?.invoke()
                            }
                        }

                        // 2. Match info + prediction button + MODEL PROB circular gauge
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                // Calendar icon + kickoff date/time
                                if (data.kickoffUtc > 0L) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CalendarMonth,
                                            contentDescription = null,
                                            tint = MatchCardPalette.TextSoft,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = LocalizedFormatter.formatDateTime(data.kickoffUtc, language),
                                            style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle).copy(
                                                fontSize = if (isCompact) 11.sp else 12.sp,
                                                fontWeight = FontWeight.Medium
                                            ),
                                            color = MatchCardPalette.TextBright.copy(alpha = 0.92f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                // Neon countdown timer pill (or live/status indicator if not scheduled)
                                when {
                                    !countdownText.isNullOrBlank() -> {
                                        CountdownNeonPill(
                                            text = countdownText,
                                            accent = if (isUrgentCountdown) AmberWarn else tierTheme.accentCore,
                                            pillFill = tierTheme.pillFill,
                                            compact = isCompact
                                        )
                                    }
                                    data.status == MatchStatus.LIVE || data.status == MatchStatus.HALFTIME -> {
                                        val liveBase = if (data.status == MatchStatus.HALFTIME) s.halftime else s.live
                                        val pillText = if (!data.scoreText.isNullOrBlank()) "$liveBase • ${data.scoreText}" else liveBase
                                        CountdownNeonPill(
                                            text = pillText,
                                            accent = CrimsonRisk,
                                            pillFill = tierTheme.pillFill,
                                            compact = isCompact
                                        )
                                    }
                                    data.status == MatchStatus.FINISHED -> {
                                        val pillText = if (!data.scoreText.isNullOrBlank()) "${s.finished} • ${data.scoreText}" else s.finished
                                        CountdownNeonPill(
                                            text = pillText,
                                            accent = MatchCardPalette.TextLabel,
                                            pillFill = tierTheme.pillFill,
                                            compact = isCompact
                                        )
                                    }
                                    data.status == MatchStatus.POSTPONED -> {
                                        CountdownNeonPill(
                                            text = s.postponed,
                                            accent = AmberWarn,
                                            pillFill = tierTheme.pillFill,
                                            compact = isCompact
                                        )
                                    }
                                }
                            }

                            // Glowing circular MODEL PROB gauge
                            ModelProbabilityGauge(
                                progress = animatedModelProb,
                                displayPercent = LocalizedFormatter.formatPercent(
                                    data.modelProbability * 100.0,
                                    language
                                ),
                                label = data.modelProbLabel.uppercase(),
                                diameter = gaugeSize,
                                compact = isCompact,
                                tierTheme = tierTheme
                            )
                        }

                        // 3. Selection tile beside Fair Odds & Value Score (icon removed, equal height)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 5.dp else 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SelectionGlassTile(
                                selectionLabel = data.selectionLabel,
                                compact = isCompact,
                                testTag = "prediction_pick_${data.id}",
                                tierTheme = tierTheme,
                                modifier = Modifier
                                    .weight(1.02f)
                                    .fillMaxHeight()
                            )
                            StatGlassTile(
                                value = LocalizedFormatter.formatOdds(data.displayOdds, oddsFormat, language),
                                label = data.oddsLabel.uppercase(),
                                valueColor = CyanInfo,
                                borderColor = CyanInfo.copy(alpha = 0.24f),
                                boxFill = tierTheme.glassBoxFill,
                                compact = isCompact,
                                modifier = Modifier
                                    .weight(0.84f)
                                    .fillMaxHeight()
                            )
                            StatGlassTile(
                                value = LocalizedFormatter.formatInt(data.valueScore, language),
                                label = data.valueScoreLabel.uppercase(),
                                valueColor = AmberWarn,
                                borderColor = AmberWarn.copy(alpha = 0.26f),
                                boxFill = tierTheme.glassBoxFill,
                                showTrendingArrow = true,
                                compact = isCompact,
                                modifier = Modifier
                                    .weight(1.14f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                }

                // 4. Bottom section: two horizontal animated confidence progress indicators
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Transparent,
                                    tierTheme.accentMid.copy(alpha = 0.36f),
                                    tierTheme.accentDeep.copy(alpha = 0.24f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Spacer(Modifier.height(9.dp))

                if (sideBySideConfidence) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CardConfidenceBar(
                            label = data.predictionConfidenceLabel,
                            score = data.predictionConfidence,
                            animatedProgress = animatedPredConf,
                            startColor = MatchCardPalette.NeonGreenDeep,
                            endColor = MatchCardPalette.NeonGreenCore,
                            valueColor = MatchCardPalette.NeonGreenLight,
                            trackColor = tierTheme.trackDark,
                            language = language,
                            modifier = Modifier.weight(1f)
                        )
                        CardConfidenceBar(
                            label = data.dataConfidenceLabel,
                            score = data.dataConfidence,
                            animatedProgress = animatedDataConf,
                            startColor = MatchCardPalette.OrangeStart,
                            endColor = MatchCardPalette.OrangeEnd,
                            valueColor = AmberWarn,
                            trackColor = tierTheme.trackDark,
                            language = language,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CardConfidenceBar(
                            label = data.predictionConfidenceLabel,
                            score = data.predictionConfidence,
                            animatedProgress = animatedPredConf,
                            startColor = MatchCardPalette.NeonGreenDeep,
                            endColor = MatchCardPalette.NeonGreenCore,
                            valueColor = MatchCardPalette.NeonGreenLight,
                            trackColor = tierTheme.trackDark,
                            language = language
                        )
                        CardConfidenceBar(
                            label = data.dataConfidenceLabel,
                            score = data.dataConfidence,
                            animatedProgress = animatedDataConf,
                            startColor = MatchCardPalette.OrangeStart,
                            endColor = MatchCardPalette.OrangeEnd,
                            valueColor = AmberWarn,
                            trackColor = tierTheme.trackDark,
                            language = language
                        )
                    }
                }

                if (!statusBadgeText.isNullOrBlank() || !footerNote.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!statusBadgeText.isNullOrBlank()) {
                            val badgeAccent = statusBadgeColor ?: tierTheme.accentCore
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = badgeAccent.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, badgeAccent.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = statusBadgeText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    ),
                                    color = badgeAccent,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        if (!footerNote.isNullOrBlank()) {
                            Text(
                                text = footerNote,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    lineHeight = 14.sp
                                ),
                                color = MatchCardPalette.TextSoft.copy(alpha = 0.85f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MatchCardTeamCrest(
    name: String,
    logoUrl: String?,
    size: Dp,
    tierTheme: MatchCardTierTheme
) {
    var loadFailed by remember(logoUrl) { mutableStateOf(false) }
    val showRemote = !logoUrl.isNullOrBlank() && !loadFailed

    if (showRemote) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            Color.White.copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = logoUrl,
                contentDescription = name,
                modifier = Modifier.fillMaxSize().padding(2.dp),
                contentScale = ContentScale.Fit,
                onError = { loadFailed = true }
            )
        }
    } else {
        val initials = remember(name) {
            name.split(" ")
                .filter { it.isNotBlank() }
                .take(2)
                .mapNotNull { it.firstOrNull() }
                .joinToString("")
                .uppercase()
                .ifBlank { "FC" }
        }
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(tierTheme.pillFill)
                .border(1.dp, tierTheme.accentCore.copy(alpha = 0.45f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initials,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.6.sp
                ),
                color = tierTheme.accentLight,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun RiskShieldBadge(
    text: String,
    accent: Color,
    compact: Boolean
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.72f))
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 7.dp else 9.dp,
                vertical = if (compact) 3.dp else 4.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Shield,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(if (compact) 11.dp else 13.dp)
            )
            Text(
                text = text.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (compact) 9.5.sp else 10.5.sp,
                    letterSpacing = 0.4.sp
                ),
                color = accent.copy(alpha = 0.96f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CountdownNeonPill(
    text: String,
    accent: Color,
    pillFill: Color,
    compact: Boolean
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = pillFill,
        border = BorderStroke(1.1.dp, accent.copy(alpha = 0.85f))
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 11.dp,
                vertical = if (compact) 3.dp else 4.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Timer,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(if (compact) 13.dp else 15.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.merge(TabularNumberStyle).copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (compact) 11.5.sp else 13.sp,
                    letterSpacing = 0.6.sp
                ),
                color = accent,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SelectionGlassTile(
    selectionLabel: String,
    compact: Boolean,
    testTag: String,
    tierTheme: MatchCardTierTheme,
    modifier: Modifier = Modifier
) {
    val tileShape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .clip(tileShape)
            .background(tierTheme.pillFill)
            .border(1.dp, tierTheme.accentCore.copy(alpha = 0.45f), tileShape)
            .padding(horizontal = if (compact) 6.dp else 8.dp, vertical = if (compact) 6.dp else 7.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = selectionLabel,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = if (compact) 11.5.sp else 12.5.sp,
                lineHeight = if (compact) 14.sp else 15.sp
            ),
            color = tierTheme.accentLight,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ModelProbabilityGauge(
    progress: Float,
    displayPercent: String,
    label: String,
    diameter: Dp,
    compact: Boolean,
    tierTheme: MatchCardTierTheme
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier.size(diameter),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = if (compact) 6.5.dp.toPx() else 7.5.dp.toPx()
                val inset = strokeWidth / 2f + 2.dp.toPx()
                val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                val topLeft = Offset(inset, inset)
                val sweep = (progress * 360f).coerceIn(0f, 360f)

                // Soft interior tier glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            tierTheme.accentCore.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = size.minDimension * 0.56f
                    ),
                    radius = size.minDimension * 0.56f,
                    center = center
                )

                // Dark track ring
                drawArc(
                    color = tierTheme.trackDark,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                if (sweep > 1f) {
                    // Subtle outer halo arc for neon effect without heavy blur
                    drawArc(
                        color = tierTheme.accentCore.copy(alpha = 0.24f),
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth + 4.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Crisp main tier progress arc
                    drawArc(
                        brush = Brush.sweepGradient(
                            colorStops = arrayOf(
                                0.0f to tierTheme.accentCore,
                                0.45f to tierTheme.accentLight,
                                0.85f to tierTheme.accentDeep,
                                1.0f to tierTheme.accentCore
                            )
                        ),
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }
            }

            Text(
                text = displayPercent,
                style = MaterialTheme.typography.titleSmall.merge(TabularNumberStyle).copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (compact) 12.5.sp else 14.5.sp
                ),
                color = MatchCardPalette.TextBright,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = if (compact) 9.sp else 10.sp,
                letterSpacing = 0.5.sp
            ),
            color = MatchCardPalette.TextLabel,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StatGlassTile(
    value: String,
    label: String,
    valueColor: Color,
    borderColor: Color,
    boxFill: Color,
    modifier: Modifier = Modifier,
    showTrendingArrow: Boolean = false,
    compact: Boolean = false
) {
    val tileShape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .clip(tileShape)
            .background(boxFill)
            .border(1.dp, borderColor, tileShape)
            .padding(horizontal = if (compact) 5.dp else 6.dp, vertical = if (compact) 6.dp else 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle).copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (compact) 15.sp else 17.sp
                ),
                color = valueColor,
                maxLines = 1
            )
            if (showTrendingArrow) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                    contentDescription = null,
                    tint = valueColor,
                    modifier = Modifier.size(if (compact) 13.dp else 15.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = if (compact) 7.5.sp else 8.2.sp,
                letterSpacing = 0.05.sp
            ),
            color = MatchCardPalette.TextLabel,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CardConfidenceBar(
    label: String,
    score: Int,
    animatedProgress: Float,
    startColor: Color,
    endColor: Color,
    valueColor: Color,
    trackColor: Color,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val formattedScore = "${LocalizedFormatter.formatInt(score, language)}/${LocalizedFormatter.formatInt(100, language)}"
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 10.5.sp
                ),
                color = MatchCardPalette.TextSoft.copy(alpha = 0.90f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 4.dp)
            )
            Text(
                text = formattedScore,
                style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle).copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 10.5.sp
                ),
                color = valueColor,
                maxLines = 1
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
        ) {
            val radius = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(
                color = trackColor,
                cornerRadius = radius
            )
            val fillWidth = (size.width * animatedProgress.coerceIn(0f, 1f))
            if (fillWidth > 1f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(startColor, endColor)),
                    size = Size(fillWidth, size.height),
                    cornerRadius = radius
                )
            }
        }
    }
}
