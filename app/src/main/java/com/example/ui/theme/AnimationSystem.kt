package com.example.ui.theme

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

enum class AnimationIntensity(val factor: Float, val durationMs: Int, val pressScale: Float) {
    LOW(factor = 0.55f, durationMs = 280, pressScale = 0.98f),
    MEDIUM(factor = 1.0f, durationMs = 420, pressScale = 0.945f),
    HIGH(factor = 1.55f, durationMs = 580, pressScale = 0.90f)
}

enum class AnimationStyle {
    SLIDE_UP,
    FADE_SCALE,
    SPRING_POP,
    SIDE_SWEEP,
    FLIP_3D,
    DROP_BOUNCE
}

@Immutable
data class AnimationConfig(
    val enabled: Boolean = true,
    val intensity: AnimationIntensity = AnimationIntensity.MEDIUM,
    val style: AnimationStyle = AnimationStyle.SPRING_POP
)

val LocalAnimationConfig = compositionLocalOf { AnimationConfig() }

fun animationFloatSpec(config: AnimationConfig): AnimationSpec<Float> {
    if (!config.enabled) return tween(durationMillis = 0)
    return when (config.style) {
        AnimationStyle.SPRING_POP -> spring(
            dampingRatio = when (config.intensity) {
                AnimationIntensity.LOW -> Spring.DampingRatioLowBouncy
                AnimationIntensity.MEDIUM -> Spring.DampingRatioMediumBouncy
                AnimationIntensity.HIGH -> 0.42f
            },
            stiffness = when (config.intensity) {
                AnimationIntensity.LOW -> Spring.StiffnessMediumLow
                AnimationIntensity.MEDIUM -> Spring.StiffnessLow
                AnimationIntensity.HIGH -> 180f
            }
        )
        AnimationStyle.DROP_BOUNCE -> spring(
            dampingRatio = when (config.intensity) {
                AnimationIntensity.LOW -> Spring.DampingRatioLowBouncy
                AnimationIntensity.MEDIUM -> 0.48f
                AnimationIntensity.HIGH -> 0.36f
            },
            stiffness = when (config.intensity) {
                AnimationIntensity.LOW -> Spring.StiffnessMedium
                AnimationIntensity.MEDIUM -> 260f
                AnimationIntensity.HIGH -> 210f
            }
        )
        else -> tween(durationMillis = config.intensity.durationMs, easing = FastOutSlowInEasing)
    }
}

/**
 * Expressive entry modifier driven by the user's AnimationConfig (ON/OFF, intensity, 6 styles).
 * Safe on LazyColumn/LazyRow items and regular cards/sections.
 */
fun Modifier.goalBinAnimatedEntry(
    index: Int = 0,
    triggerKey: Any? = Unit
): Modifier = composed {
    val config = LocalAnimationConfig.current
    val density = LocalDensity.current
    val progress = remember(triggerKey, config.enabled, config.style, config.intensity) {
        Animatable(if (config.enabled) 0f else 1f)
    }

    LaunchedEffect(triggerKey, config.enabled, config.style, config.intensity) {
        if (!config.enabled) {
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        val staggerMs = (index.coerceIn(0, 6) * (36f * config.intensity.factor)).toLong()
        progress.snapTo(0f)
        if (staggerMs > 0L) delay(staggerMs)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = animationFloatSpec(config)
        )
    }

    val f = config.intensity.factor
    val slidePx = with(density) { (38.dp * f).toPx() }
    val sweepPx = with(density) { (64.dp * f).toPx() }
    val dropPx = with(density) { (48.dp * f).toPx() }

    this.graphicsLayer {
        if (!config.enabled) return@graphicsLayer
        val p = progress.value
        val inv = 1f - p
        cameraDistance = 14f * density.density
        when (config.style) {
            AnimationStyle.SLIDE_UP -> {
                alpha = p.coerceIn(0f, 1f)
                translationY = slidePx * inv
                val s = 1f - (0.04f * f * inv)
                scaleX = s
                scaleY = s
            }
            AnimationStyle.FADE_SCALE -> {
                alpha = p.coerceIn(0f, 1f)
                val s = (1f - (0.18f * f * inv)).coerceAtLeast(0.62f)
                scaleX = s
                scaleY = s
            }
            AnimationStyle.SPRING_POP -> {
                alpha = (p * 1.4f).coerceIn(0f, 1f)
                val s = (0.78f + 0.22f * p).coerceAtLeast(0.6f)
                scaleX = s
                scaleY = s
                translationY = slidePx * 0.45f * inv
            }
            AnimationStyle.SIDE_SWEEP -> {
                alpha = p.coerceIn(0f, 1f)
                translationX = sweepPx * inv
                val s = 1f - (0.04f * f * inv)
                scaleX = s
                scaleY = s
            }
            AnimationStyle.FLIP_3D -> {
                alpha = (p * 1.3f).coerceIn(0f, 1f)
                rotationX = 32f * f * inv
                transformOrigin = TransformOrigin(0.5f, 0.2f)
                val s = (1f - 0.08f * f * inv).coerceAtLeast(0.78f)
                scaleX = s
                scaleY = s
            }
            AnimationStyle.DROP_BOUNCE -> {
                alpha = (p * 1.45f).coerceIn(0f, 1f)
                translationY = -dropPx * inv
                val s = (0.86f + 0.14f * p).coerceAtLeast(0.68f)
                scaleX = s
                scaleY = s
            }
        }
    }
}

/**
 * Reusable screen/tab transition honoring AnimationConfig (ON/OFF, intensity, 6 styles).
 */
@Composable
fun <T> GoalBinAnimatedContent(
    targetState: T,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit
) {
    val config = LocalAnimationConfig.current
    AnimatedContent(
        targetState = targetState,
        modifier = modifier,
        transitionSpec = {
            transitionForConfig(config)
        },
        label = "goalbin_animated_content"
    ) { state ->
        Box {
            content(state)
        }
    }
}

private fun transitionForConfig(config: AnimationConfig): ContentTransform {
    if (!config.enabled) {
        return fadeIn(tween(0)) togetherWith fadeOut(tween(0))
    }
    val dur = config.intensity.durationMs
    val outDur = (dur * 0.6f).toInt().coerceAtLeast(120)
    val scaleFactor = (1f - 0.14f * config.intensity.factor).coerceIn(0.68f, 0.94f)
    val div = when (config.intensity) {
        AnimationIntensity.LOW -> 8
        AnimationIntensity.MEDIUM -> 4
        AnimationIntensity.HIGH -> 2
    }
    return when (config.style) {
        AnimationStyle.SLIDE_UP -> (
            slideInVertically(tween(dur, easing = FastOutSlowInEasing)) { it / div } + fadeIn(tween(dur))
            ) togetherWith (
            slideOutVertically(tween(outDur)) { -it / (div * 2) } + fadeOut(tween(outDur))
            )
        AnimationStyle.FADE_SCALE -> (
            scaleIn(tween(dur, easing = FastOutSlowInEasing), initialScale = scaleFactor) + fadeIn(tween(dur))
            ) togetherWith (
            scaleOut(tween(outDur), targetScale = 1.06f) + fadeOut(tween(outDur))
            )
        AnimationStyle.SPRING_POP -> (
            scaleIn(
                spring(
                    dampingRatio = when (config.intensity) {
                        AnimationIntensity.LOW -> Spring.DampingRatioLowBouncy
                        AnimationIntensity.MEDIUM -> Spring.DampingRatioMediumBouncy
                        AnimationIntensity.HIGH -> 0.44f
                    },
                    stiffness = Spring.StiffnessMediumLow
                ),
                initialScale = scaleFactor
            ) + fadeIn(tween(dur / 2))
            ) togetherWith (
            scaleOut(tween(outDur), targetScale = scaleFactor) + fadeOut(tween(outDur))
            )
        AnimationStyle.SIDE_SWEEP -> (
            slideInHorizontally(tween(dur, easing = FastOutSlowInEasing)) { it / div } + fadeIn(tween(dur))
            ) togetherWith (
            slideOutHorizontally(tween(outDur)) { -it / div } + fadeOut(tween(outDur))
            )
        AnimationStyle.FLIP_3D -> (
            scaleIn(tween(dur, easing = FastOutSlowInEasing), initialScale = (scaleFactor * 0.96f).coerceIn(0.65f, 0.95f)) +
                slideInVertically(tween(dur)) { it / (div * 2) } +
                fadeIn(tween(dur))
            ) togetherWith (
            scaleOut(tween(outDur), targetScale = 0.88f) + fadeOut(tween(outDur))
            )
        AnimationStyle.DROP_BOUNCE -> (
            slideInVertically(
                spring(
                    dampingRatio = when (config.intensity) {
                        AnimationIntensity.LOW -> Spring.DampingRatioLowBouncy
                        AnimationIntensity.MEDIUM -> 0.50f
                        AnimationIntensity.HIGH -> 0.38f
                    },
                    stiffness = 250f
                )
            ) { -it / div } + fadeIn(tween(dur / 2))
            ) togetherWith (
            slideOutVertically(tween(outDur)) { it / (div * 2) } + fadeOut(tween(outDur))
            )
    }
}
