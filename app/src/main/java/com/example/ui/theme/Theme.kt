package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.LocalizedFormatter
import com.example.core.i18n.stringsFor

enum class ThemeMode { DARK, LIGHT, SYSTEM }

@Immutable
data class GoalBinExtendedColors(
    val border: Color,
    val borderSubtle: Color,
    val positive: Color,
    val positiveContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val modelAccent: Color,
    val modelContainer: Color,
    val cardElevated: Color,
    val textMuted: Color,
    val liveRed: Color
)

private val DarkExtendedColors = GoalBinExtendedColors(
    border = NavyBorder,
    borderSubtle = NavyBorderSubtle,
    positive = EmeraldPrimary,
    positiveContainer = EmeraldContainer,
    warning = AmberWarn,
    warningContainer = AmberContainer,
    danger = CrimsonRisk,
    dangerContainer = CrimsonContainer,
    info = CyanInfo,
    infoContainer = CyanContainer,
    modelAccent = IndigoModel,
    modelContainer = IndigoContainer,
    cardElevated = NavyCardElevated,
    textMuted = TextMutedDark,
    liveRed = CrimsonRisk
)

private val LightExtendedColors = GoalBinExtendedColors(
    border = LightBorder,
    borderSubtle = Color(0xFFE5ECF5),
    positive = EmeraldLightPrimary,
    positiveContainer = EmeraldLightContainer,
    warning = Color(0xFFD97706),
    warningContainer = Color(0xFFFEF3C7),
    danger = Color(0xFFDC2626),
    dangerContainer = Color(0xFFFEE2E2),
    info = Color(0xFF0284C7),
    infoContainer = Color(0xFFE0F2FE),
    modelAccent = Color(0xFF4F46E5),
    modelContainer = Color(0xFFE0E7FF),
    cardElevated = LightCardVariant,
    textMuted = TextMutedLight,
    liveRed = Color(0xFFDC2626)
)

val LocalGoalBinColors = staticCompositionLocalOf { DarkExtendedColors }

private val GoalBinDarkColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = OnEmerald,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldBright,
    secondary = CyanInfo,
    onSecondary = Color(0xFF042233),
    secondaryContainer = CyanContainer,
    onSecondaryContainer = CyanInfo,
    tertiary = IndigoModel,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = IndigoContainer,
    onTertiaryContainer = Color(0xFFDDD6FE),
    background = NavyDeep,
    onBackground = TextPrimaryDark,
    surface = NavySurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = NavyCard,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = NavyAbyss,
    surfaceContainerLow = NavySurface,
    surfaceContainer = NavyCard,
    surfaceContainerHigh = NavyCardElevated,
    surfaceContainerHighest = Color(0xFF1C2823),
    outline = NavyBorder,
    outlineVariant = NavyBorderSubtle,
    error = CrimsonRisk,
    onError = Color.White,
    errorContainer = CrimsonContainer,
    onErrorContainer = Color(0xFFFCA5A5)
)

private val GoalBinLightColorScheme = lightColorScheme(
    primary = EmeraldLightPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldLightContainer,
    onPrimaryContainer = Color(0xFF065F46),
    secondary = Color(0xFF0D9488),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCCFBF1),
    onSecondaryContainer = Color(0xFF115E59),
    tertiary = Color(0xFF7C3AED),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFEDE9FE),
    onTertiaryContainer = Color(0xFF4C1D95),
    background = LightBackground,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightCardVariant,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF7FAF8),
    surfaceContainer = LightCard,
    surfaceContainerHigh = LightCardVariant,
    surfaceContainerHighest = Color(0xFFDCE6E0),
    outline = LightBorder,
    outlineVariant = Color(0xFFDCE6E0),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF991B1B)
)

val GoalBinShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun GoalBinTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    language: AppLanguage = AppLanguage.ENGLISH,
    fontScale: Float = 1.0f,
    useEnglishDigits: Boolean = false,
    timezoneId: String = "AUTO",
    content: @Composable () -> Unit
) {
    // Keep formatter globals synchronized with user preferences
    LocalizedFormatter.alwaysEnglishDigits = useEnglishDigits
    LocalizedFormatter.activeTimeZoneId = timezoneId

    val darkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (darkTheme) GoalBinDarkColorScheme else GoalBinLightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors
    val layoutDirection = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val typography = goalBinTypography(isRtlScript = language.isRtl)
    val strings: AppStrings = stringsFor(language)
    val currentDensity = LocalDensity.current
    val scaledDensity = Density(
        density = currentDensity.density,
        fontScale = (currentDensity.fontScale * fontScale.coerceIn(0.85f, 1.30f))
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    CompositionLocalProvider(
        LocalDensity provides scaledDensity,
        LocalLayoutDirection provides layoutDirection,
        LocalGoalBinColors provides extendedColors,
        LocalAppStrings provides strings
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = GoalBinShapes,
            content = content
        )
    }
}

object GoalBinThemeDefaults {
    val colors: GoalBinExtendedColors
        @Composable get() = LocalGoalBinColors.current
}
