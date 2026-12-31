package com.example.ui.screens

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.AutoAwesomeMotion
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.LocalizedFormatter
import com.example.core.i18n.OddsFormat
import com.example.ui.MainUiState
import com.example.ui.components.GoalBinCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AnimationIntensity
import com.example.ui.theme.AnimationStyle
import com.example.ui.theme.GoalBinThemeDefaults
import com.example.ui.theme.TabularNumberStyle
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.goalBinAnimatedEntry
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: MainUiState,
    userEmail: String? = null,
    isCloudSyncing: Boolean = false,
    cloudSyncStatus: String? = null,
    onLanguageChange: (AppLanguage) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onOddsFormatChange: (OddsFormat) -> Unit,
    onFontScaleChange: (Float) -> Unit = {},
    onEnglishDigitsChange: (Boolean) -> Unit = {},
    onTimezoneChange: (String) -> Unit = {},
    onAnimationsEnabledChange: (Boolean) -> Unit = {},
    onAnimationIntensityChange: (AnimationIntensity) -> Unit = {},
    onAnimationStyleChange: (AnimationStyle) -> Unit = {},
    onNotifChange: (String, Boolean) -> Unit,
    onClearCache: () -> Unit,
    onRefreshProviders: () -> Unit = {},
    onSyncNow: () -> Unit = {},
    onSignInGoogle: () -> Unit = {},
    onSignOut: () -> Unit = {}
) {
    val s = LocalAppStrings.current
    val extra = s.extras
    val ext = GoalBinThemeDefaults.colors
    val context = LocalContext.current
    val settings = state.settings
    val lang = settings.language
    var previewTick by remember { mutableIntStateOf(0) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* handled gracefully */ }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(s.navSettings, style = MaterialTheme.typography.headlineMedium)
        }

        // Account & Cloud Sync Card
        item {
            GoalBinCard(
                accentBorderColor = if (userEmail != null) ext.positive.copy(alpha = 0.35f) else ext.border
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (userEmail != null) Icons.Default.CloudDone else Icons.Default.AccountCircle,
                            contentDescription = null,
                            tint = if (userEmail != null) ext.positive else ext.info,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(extra.accountSyncTitle, style = MaterialTheme.typography.titleMedium)
                    }
                    StatusPill(
                        text = when {
                            isCloudSyncing -> extra.cloudSyncing
                            userEmail != null -> extra.cloudSynced
                            else -> extra.guestLocalMode
                        },
                        containerColor = if (userEmail != null) ext.positiveContainer else ext.infoContainer,
                        contentColor = if (userEmail != null) ext.positive else ext.info
                    )
                }
                Spacer(Modifier.height(8.dp))
                if (userEmail != null) {
                    Text(
                        text = "${extra.signedInAs}: $userEmail",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!cloudSyncStatus.isNullOrBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = cloudSyncStatus,
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.positive
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onSyncNow,
                            enabled = !isCloudSyncing,
                            modifier = Modifier.weight(1f).testTag("settings_sync_now_btn")
                        ) {
                            if (isCloudSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(extra.syncNow, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            enabled = !isCloudSyncing,
                            modifier = Modifier.testTag("settings_sign_out_btn")
                        ) {
                            Text(extra.signOut, color = ext.danger, maxLines = 1)
                        }
                    }
                } else {
                    Text(
                        text = extra.guestLocalDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onSignInGoogle,
                        modifier = Modifier.fillMaxWidth().testTag("settings_google_sign_in_btn")
                    ) {
                        Icon(Icons.Default.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(extra.signInGoogle)
                    }
                }
            }
        }

        // Language Selection (EN / FA / CKB with instant RTL/LTR switch)
        item {
            GoalBinCard {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Language, contentDescription = null, tint = ext.positive, modifier = Modifier.size(20.dp))
                    Text(s.languageSetting, style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AppLanguage.entries.forEach { l ->
                        FilterChip(
                            selected = settings.language == l,
                            onClick = { onLanguageChange(l) },
                            label = { Text(l.nativeName, maxLines = 1) },
                            modifier = Modifier.testTag("lang_${l.code}")
                        )
                    }
                }
            }
        }

        // Font Size Control
        item {
            GoalBinCard {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.FormatSize, contentDescription = null, tint = ext.positive, modifier = Modifier.size(20.dp))
                    Text(extra.fontSizeTitle, style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(8.dp))
                val scales = listOf(
                    0.88f to extra.fontSmall,
                    1.00f to extra.fontNormal,
                    1.12f to extra.fontLarge,
                    1.24f to extra.fontExtraLarge
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    scales.forEach { (scale, label) ->
                        FilterChip(
                            selected = abs(settings.fontScale - scale) < 0.03f,
                            onClick = { onFontScaleChange(scale) },
                            label = { Text(label, maxLines = 1) },
                            modifier = Modifier.testTag("font_scale_${(scale * 100).toInt()}")
                        )
                    }
                }
            }
        }

        // Digit Style (Local vs Always English)
        item {
            GoalBinCard {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Pin, contentDescription = null, tint = ext.info, modifier = Modifier.size(20.dp))
                    Text(extra.digitStyleTitle, style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = !settings.useEnglishDigits,
                        onClick = { onEnglishDigitsChange(false) },
                        label = { Text(extra.digitsLocal, maxLines = 1) },
                        modifier = Modifier.testTag("digits_local_chip")
                    )
                    FilterChip(
                        selected = settings.useEnglishDigits,
                        onClick = { onEnglishDigitsChange(true) },
                        label = { Text(extra.digitsEnglish, maxLines = 1) },
                        modifier = Modifier.testTag("digits_english_chip")
                    )
                }
            }
        }

        // Timezone Region Selector
        item {
            GoalBinCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Schedule, contentDescription = null, tint = ext.warning, modifier = Modifier.size(20.dp))
                        Text(extra.timezoneTitle, style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = LocalizedFormatter.formatDateTime(System.currentTimeMillis(), lang),
                        style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                        color = ext.positive
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = LocalizedFormatter.formatTimezoneDisplay(settings.timezoneId, lang),
                    style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                    color = ext.textMuted
                )
                Spacer(Modifier.height(8.dp))
                val tzOptions = listOf(
                    "AUTO" to extra.timezoneAuto,
                    "Asia/Tehran" to "Tehran (+03:30)",
                    "Asia/Baghdad" to "Baghdad / Erbil (+03:00)",
                    "Europe/London" to "London (GMT/BST)",
                    "Europe/Berlin" to "Berlin (CET/CEST)",
                    "UTC" to "UTC (+00:00)"
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    tzOptions.forEach { (tzId, label) ->
                        FilterChip(
                            selected = settings.timezoneId.equals(tzId, ignoreCase = true),
                            onClick = { onTimezoneChange(tzId) },
                            label = { Text(label, maxLines = 1) },
                            modifier = Modifier.testTag("tz_${tzId.lowercase().replace('/', '_')}")
                        )
                    }
                }
            }
        }

        // Theme Selection
        item {
            GoalBinCard {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Palette, contentDescription = null, tint = ext.info, modifier = Modifier.size(20.dp))
                    Text(s.themeSetting, style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        ThemeMode.DARK to s.themeDark,
                        ThemeMode.LIGHT to s.themeLight,
                        ThemeMode.SYSTEM to s.themeSystem
                    ).forEach { (mode, label) ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onThemeChange(mode) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("theme_${mode.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // Motion & Animations Controls (ON/OFF, Intensity, 6 Styles + Live Preview)
        item {
            GoalBinCard(
                accentBorderColor = if (settings.animationsEnabled) ext.positive.copy(alpha = 0.35f) else ext.border,
                modifier = Modifier.goalBinAnimatedEntry(index = 2, triggerKey = "settings_motion")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesomeMotion,
                            contentDescription = null,
                            tint = if (settings.animationsEnabled) ext.positive else ext.textMuted,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(extra.animationsTitle, style = MaterialTheme.typography.titleMedium)
                            Text(
                                extra.animationsSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.textMuted
                            )
                        }
                    }
                    Switch(
                        checked = settings.animationsEnabled,
                        onCheckedChange = {
                            onAnimationsEnabledChange(it)
                            if (it) previewTick++
                        },
                        modifier = Modifier.testTag("animations_toggle")
                    )
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    extra.animationIntensityTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (settings.animationsEnabled) MaterialTheme.colorScheme.onSurface else ext.textMuted
                )
                Spacer(Modifier.height(4.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        AnimationIntensity.LOW to extra.intensityLow,
                        AnimationIntensity.MEDIUM to extra.intensityMedium,
                        AnimationIntensity.HIGH to extra.intensityHigh
                    ).forEach { (level, label) ->
                        FilterChip(
                            selected = settings.animationIntensity == level,
                            enabled = settings.animationsEnabled,
                            onClick = {
                                onAnimationIntensityChange(level)
                                previewTick++
                            },
                            label = { Text(label, maxLines = 1) },
                            modifier = Modifier.testTag("anim_intensity_${level.name.lowercase()}")
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    extra.animationStyleTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (settings.animationsEnabled) MaterialTheme.colorScheme.onSurface else ext.textMuted
                )
                Spacer(Modifier.height(4.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        AnimationStyle.SLIDE_UP to extra.animSlideUp,
                        AnimationStyle.FADE_SCALE to extra.animFadeScale,
                        AnimationStyle.SPRING_POP to extra.animSpringPop,
                        AnimationStyle.SIDE_SWEEP to extra.animSideSweep,
                        AnimationStyle.FLIP_3D to extra.animFlip3d,
                        AnimationStyle.DROP_BOUNCE to extra.animDropBounce
                    ).forEach { (style, label) ->
                        FilterChip(
                            selected = settings.animationStyle == style,
                            enabled = settings.animationsEnabled,
                            onClick = {
                                onAnimationStyleChange(style)
                                previewTick++
                            },
                            label = { Text(label, maxLines = 1) },
                            modifier = Modifier.testTag("anim_style_${style.name.lowercase()}")
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                GoalBinCard(
                    accentBorderColor = ext.positive.copy(alpha = 0.45f),
                    onClick = { previewTick++ },
                    modifier = Modifier
                        .goalBinAnimatedEntry(index = 0, triggerKey = previewTick)
                        .testTag("anim_preview_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Animation,
                                contentDescription = null,
                                tint = ext.positive,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(extra.previewCardTitle, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    extra.previewCardBody,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { previewTick++ },
                            modifier = Modifier.testTag("anim_preview_btn")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(extra.previewAnimationBtn, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Odds Format
        item {
            GoalBinCard {
                Text(s.oddsFormatSetting, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        OddsFormat.DECIMAL to s.oddsDecimal,
                        OddsFormat.FRACTIONAL to s.oddsFractional,
                        OddsFormat.AMERICAN to s.oddsAmerican
                    ).forEach { (fmt, label) ->
                        FilterChip(
                            selected = settings.oddsFormat == fmt,
                            onClick = { onOddsFormatChange(fmt) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        // Data Providers Health Monitor
        item {
            GoalBinCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Storage, contentDescription = null, tint = ext.positive, modifier = Modifier.size(20.dp))
                        Text(s.dataProvidersTitle, style = MaterialTheme.typography.titleMedium)
                    }
                    IconButton(
                        onClick = onRefreshProviders,
                        enabled = !state.isSyncing,
                        modifier = Modifier.testTag("refresh_providers_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = s.refresh, tint = ext.positive)
                    }
                }
                Spacer(Modifier.height(6.dp))
                state.providers.forEach { p ->
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(p.displayName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            val badge = when {
                                p.isPublicFree -> s.evtPublicFeed
                                p.isConfigured -> s.evtKeyConfigured
                                else -> s.evtKeyMissing
                            }
                            StatusPill(
                                badge,
                                if (p.isHealthy) ext.positiveContainer else ext.warningContainer,
                                if (p.isHealthy) ext.positive else ext.warning
                            )
                        }
                        Text(
                            "${s.requestsLabel}: ${LocalizedFormatter.formatInt(p.requestsToday, settings.language)}${p.dailyLimit?.let { "/${LocalizedFormatter.formatInt(it, settings.language)}" } ?: ""} · ${p.capabilities.joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                            color = ext.textMuted
                        )
                        if (!p.lastError.isNullOrBlank()) {
                            Text(
                                p.lastError,
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.warning
                            )
                        }
                    }
                }
            }
        }

        // Local Notifications
        item {
            GoalBinCard {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Notifications, contentDescription = null, tint = ext.warning, modifier = Modifier.size(20.dp))
                    Text(s.notificationsTitle, style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(6.dp))
                NotifToggleRow(s.notifDailySlips, settings.notifDailySlips) { enabled ->
                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    onNotifChange("daily_slips", enabled)
                }
                NotifToggleRow(s.notifMatchStart, settings.notifMatchStart) { onNotifChange("match_start", it) }
                NotifToggleRow(s.notifLineups, settings.notifLineups) { onNotifChange("lineups", it) }
                NotifToggleRow(s.notifOddsMove, settings.notifOddsMove) { onNotifChange("odds_move", it) }
                NotifToggleRow(s.notifResults, settings.notifResults) { onNotifChange("results", it) }
            }
        }

        // Cache & Privacy
        item {
            GoalBinCard {
                Text(s.cacheAndStorage, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        onClearCache()
                        Toast.makeText(context, s.cacheCleared, Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth().testTag("clear_cache_btn")
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(s.clearCache)
                }
            }
        }
        item {
            GoalBinCard {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = ext.info, modifier = Modifier.size(20.dp))
                    Text(s.privacyPolicyTitle, style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(6.dp))
                Text(s.privacyPolicyBody, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Text(s.responsibleNoticeBody, style = MaterialTheme.typography.bodySmall, color = ext.warning)
            }
        }
        item { Spacer(Modifier.height(88.dp)) }
    }
}

@Composable
private fun NotifToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
