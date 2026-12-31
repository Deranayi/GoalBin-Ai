package com.example.ui.screens

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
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
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.LocalizedFormatter
import com.example.core.i18n.OddsFormat
import com.example.ui.MainUiState
import com.example.ui.components.GoalBinCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.GoalBinThemeDefaults
import com.example.ui.theme.TabularNumberStyle
import com.example.ui.theme.ThemeMode

@Composable
fun SettingsScreen(
    state: MainUiState,
    onLanguageChange: (AppLanguage) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onOddsFormatChange: (OddsFormat) -> Unit,
    onNotifChange: (String, Boolean) -> Unit,
    onClearCache: () -> Unit,
    onRefreshProviders: () -> Unit = {}
) {
    val s = LocalAppStrings.current
    val ext = GoalBinThemeDefaults.colors
    val context = LocalContext.current
    val settings = state.settings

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

        // No Registration Card
        item {
            GoalBinCard {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LockOpen, contentDescription = null, tint = ext.positive)
                    Text(s.noAuthNotice, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = settings.language == lang,
                            onClick = { onLanguageChange(lang) },
                            label = { Text(lang.nativeName, maxLines = 1) },
                            modifier = Modifier.testTag("lang_${lang.code}")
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

        // Odds Format
        item {
            GoalBinCard {
                Text(s.oddsFormatSetting, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
