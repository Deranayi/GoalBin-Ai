package com.example.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.OddsFormat
import com.example.ui.theme.AnimationIntensity
import com.example.ui.theme.AnimationStyle
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.goalBinDataStore: DataStore<Preferences> by preferencesDataStore(name = "goalbin_preferences")

data class UserSettings(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val oddsFormat: OddsFormat = OddsFormat.DECIMAL,
    val stakeUnit: Double = 10.0,
    val currencySymbol: String = "$",
    val notifDailySlips: Boolean = true,
    val notifMatchStart: Boolean = true,
    val notifLineups: Boolean = true,
    val notifOddsMove: Boolean = true,
    val notifResults: Boolean = true,
    val fontScale: Float = 1.0f,
    val useEnglishDigits: Boolean = false,
    val timezoneId: String = "AUTO",
    val guestModeAccepted: Boolean = false,
    val animationsEnabled: Boolean = true,
    val animationIntensity: AnimationIntensity = AnimationIntensity.MEDIUM,
    val animationStyle: AnimationStyle = AnimationStyle.SPRING_POP
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ODDS_FORMAT = stringPreferencesKey("odds_format")
        val STAKE_UNIT = doublePreferencesKey("stake_unit")
        val CURRENCY = stringPreferencesKey("currency_symbol")
        val NOTIF_DAILY_SLIPS = booleanPreferencesKey("notif_daily_slips")
        val NOTIF_MATCH_START = booleanPreferencesKey("notif_match_start")
        val NOTIF_LINEUPS = booleanPreferencesKey("notif_lineups")
        val NOTIF_ODDS_MOVE = booleanPreferencesKey("notif_odds_move")
        val NOTIF_RESULTS = booleanPreferencesKey("notif_results")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val USE_ENGLISH_DIGITS = booleanPreferencesKey("use_english_digits")
        val TIMEZONE_ID = stringPreferencesKey("timezone_id")
        val GUEST_MODE_ACCEPTED = booleanPreferencesKey("guest_mode_accepted")
        val ANIMATIONS_ENABLED = booleanPreferencesKey("animations_enabled")
        val ANIMATION_INTENSITY = stringPreferencesKey("animation_intensity")
        val ANIMATION_STYLE = stringPreferencesKey("animation_style")
    }

    val settingsFlow: Flow<UserSettings> = context.goalBinDataStore.data.map { prefs ->
        UserSettings(
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE] ?: AppLanguage.ENGLISH.code),
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name)
            }.getOrDefault(ThemeMode.DARK),
            oddsFormat = runCatching {
                OddsFormat.valueOf(prefs[Keys.ODDS_FORMAT] ?: OddsFormat.DECIMAL.name)
            }.getOrDefault(OddsFormat.DECIMAL),
            stakeUnit = prefs[Keys.STAKE_UNIT] ?: 10.0,
            currencySymbol = prefs[Keys.CURRENCY] ?: "$",
            notifDailySlips = prefs[Keys.NOTIF_DAILY_SLIPS] ?: true,
            notifMatchStart = prefs[Keys.NOTIF_MATCH_START] ?: true,
            notifLineups = prefs[Keys.NOTIF_LINEUPS] ?: true,
            notifOddsMove = prefs[Keys.NOTIF_ODDS_MOVE] ?: true,
            notifResults = prefs[Keys.NOTIF_RESULTS] ?: true,
            fontScale = (prefs[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.30f),
            useEnglishDigits = prefs[Keys.USE_ENGLISH_DIGITS] ?: false,
            timezoneId = prefs[Keys.TIMEZONE_ID] ?: "AUTO",
            guestModeAccepted = prefs[Keys.GUEST_MODE_ACCEPTED] ?: false,
            animationsEnabled = prefs[Keys.ANIMATIONS_ENABLED] ?: true,
            animationIntensity = runCatching {
                AnimationIntensity.valueOf(prefs[Keys.ANIMATION_INTENSITY] ?: AnimationIntensity.MEDIUM.name)
            }.getOrDefault(AnimationIntensity.MEDIUM),
            animationStyle = runCatching {
                AnimationStyle.valueOf(prefs[Keys.ANIMATION_STYLE] ?: AnimationStyle.SPRING_POP.name)
            }.getOrDefault(AnimationStyle.SPRING_POP)
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.goalBinDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.goalBinDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setOddsFormat(format: OddsFormat) {
        context.goalBinDataStore.edit { it[Keys.ODDS_FORMAT] = format.name }
    }

    suspend fun setStakeUnit(amount: Double) {
        context.goalBinDataStore.edit { it[Keys.STAKE_UNIT] = amount.coerceIn(1.0, 10000.0) }
    }

    suspend fun setNotificationPref(key: String, enabled: Boolean) {
        context.goalBinDataStore.edit { prefs ->
            when (key) {
                "daily_slips" -> prefs[Keys.NOTIF_DAILY_SLIPS] = enabled
                "match_start" -> prefs[Keys.NOTIF_MATCH_START] = enabled
                "lineups" -> prefs[Keys.NOTIF_LINEUPS] = enabled
                "odds_move" -> prefs[Keys.NOTIF_ODDS_MOVE] = enabled
                "results" -> prefs[Keys.NOTIF_RESULTS] = enabled
            }
        }
    }

    suspend fun setFontScale(scale: Float) {
        context.goalBinDataStore.edit { it[Keys.FONT_SCALE] = scale.coerceIn(0.85f, 1.30f) }
    }

    suspend fun setUseEnglishDigits(enabled: Boolean) {
        context.goalBinDataStore.edit { it[Keys.USE_ENGLISH_DIGITS] = enabled }
    }

    suspend fun setTimezoneId(tzId: String) {
        context.goalBinDataStore.edit { it[Keys.TIMEZONE_ID] = tzId.ifBlank { "AUTO" } }
    }

    suspend fun setGuestModeAccepted(accepted: Boolean) {
        context.goalBinDataStore.edit { it[Keys.GUEST_MODE_ACCEPTED] = accepted }
    }

    suspend fun setAnimationsEnabled(enabled: Boolean) {
        context.goalBinDataStore.edit { it[Keys.ANIMATIONS_ENABLED] = enabled }
    }

    suspend fun setAnimationIntensity(intensity: AnimationIntensity) {
        context.goalBinDataStore.edit { it[Keys.ANIMATION_INTENSITY] = intensity.name }
    }

    suspend fun setAnimationStyle(style: AnimationStyle) {
        context.goalBinDataStore.edit { it[Keys.ANIMATION_STYLE] = style.name }
    }
}
