package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.ai.configureAppCheck
import com.example.core.i18n.LocalAppStrings
import com.example.ui.GoalBinViewModel
import com.example.ui.screens.AiAssistantSheet
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MatchDetailScreen
import com.example.ui.screens.MatchesScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SlipsScreen
import com.example.ui.theme.GoalBinTheme

enum class AppDestination(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", Icons.Filled.Home, Icons.Outlined.Home),
    MATCHES("matches", Icons.Filled.SportsSoccer, Icons.Outlined.SportsSoccer),
    SLIPS("slips", Icons.Filled.ConfirmationNumber, Icons.Outlined.ConfirmationNumber),
    REPORTS("reports", Icons.Filled.Analytics, Icons.Outlined.Analytics),
    SETTINGS("settings", Icons.Filled.Settings, Icons.Outlined.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE Compose UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            GoalBinRoot()
        }
    }
}

@Composable
fun GoalBinRoot(vm: GoalBinViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val filteredFixtures by vm.filteredFixtures.collectAsStateWithLifecycle()
    val selectedAnalysis by vm.selectedAnalysis.collectAsStateWithLifecycle()
    val isLoadingAnalysis by vm.isLoadingAnalysis.collectAsStateWithLifecycle()
    val aiReportState by vm.aiReportState.collectAsStateWithLifecycle()
    val chatMessages by vm.chatMessages.collectAsStateWithLifecycle()
    val isChatStreaming by vm.isChatStreaming.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(AppDestination.HOME) }
    var showAssistant by remember { mutableStateOf(false) }

    LaunchedEffect(currentTab) {
        if (currentTab == AppDestination.SETTINGS) {
            vm.refreshProviderHealth()
        }
    }

    GoalBinTheme(
        themeMode = state.settings.themeMode,
        language = state.settings.language
    ) {
        val s = LocalAppStrings.current

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            if (selectedAnalysis != null) {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    floatingActionButton = {
                        FloatingActionButton(
                            onClick = { showAssistant = true },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("ai_assistant_fab")
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = s.aiAssistantTitle)
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                        MatchDetailScreen(
                            analysis = selectedAnalysis!!,
                            isLoadingDetail = isLoadingAnalysis,
                            aiReportState = aiReportState,
                            language = state.settings.language,
                            oddsFormat = state.settings.oddsFormat,
                            onBack = { vm.clearSelectedAnalysis() },
                            onToggleFavorite = { vm.toggleFavorite(selectedAnalysis!!.fixture) },
                            onGenerateAiReport = { vm.generateAiReportForCurrent() }
                        )
                    }
                }
            } else {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                AppDestination.entries.forEach { dest ->
                                    val label = destLabel(dest, s)
                                    val isSelected = currentTab == dest
                                    NavigationBarItem(
                                        selected = isSelected,
                                        onClick = { currentTab = dest },
                                        icon = {
                                            Icon(
                                                imageVector = if (isSelected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = label
                                            )
                                        },
                                        label = { Text(label, maxLines = 1) },
                                        modifier = Modifier.testTag("nav_${dest.route}")
                                    )
                                }
                            }
                        }
                    },
                    floatingActionButton = {
                        if (currentTab != AppDestination.SETTINGS) {
                            FloatingActionButton(
                                onClick = { showAssistant = true },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.testTag("ai_assistant_fab")
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = s.aiAssistantTitle)
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                AppDestination.entries.forEach { dest ->
                                    val label = destLabel(dest, s)
                                    val isSelected = currentTab == dest
                                    NavigationRailItem(
                                        selected = isSelected,
                                        onClick = { currentTab = dest },
                                        icon = {
                                            Icon(
                                                imageVector = if (isSelected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = label
                                            )
                                        },
                                        label = { Text(label, maxLines = 1) }
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            when (currentTab) {
                                AppDestination.HOME -> HomeScreen(
                                    state = state,
                                    onRefresh = { vm.refreshAll() },
                                    onOpenFixture = { vm.openFixtureAnalysis(it) },
                                    onToggleFavorite = { vm.toggleFavorite(it) },
                                    onNavigateToMatches = { currentTab = AppDestination.MATCHES },
                                    onNavigateToSlips = { currentTab = AppDestination.SLIPS }
                                )
                                AppDestination.MATCHES -> MatchesScreen(
                                    state = state,
                                    fixtures = filteredFixtures,
                                    onSearchChange = { vm.setSearchQuery(it) },
                                    onFilterChange = { vm.setFilter(it) },
                                    onLeagueChange = { vm.setLeagueFilter(it) },
                                    onRefresh = { vm.refreshAll() },
                                    onOpenFixture = { vm.openFixtureAnalysis(it) },
                                    onToggleFavorite = { vm.toggleFavorite(it) }
                                )
                                AppDestination.SLIPS -> SlipsScreen(
                                    state = state,
                                    onRegenerateSlips = { vm.regenerateSlips() }
                                )
                                AppDestination.REPORTS -> ReportsScreen(state = state)
                                AppDestination.SETTINGS -> SettingsScreen(
                                    state = state,
                                    onLanguageChange = { vm.setLanguage(it) },
                                    onThemeChange = { vm.setThemeMode(it) },
                                    onOddsFormatChange = { vm.setOddsFormat(it) },
                                    onNotifChange = { key, enabled -> vm.setNotificationPref(key, enabled) },
                                    onClearCache = { vm.clearApiCache() },
                                    onRefreshProviders = {
                                        vm.refreshAll()
                                        vm.refreshProviderHealth()
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (showAssistant) {
                AiAssistantSheet(
                    messages = chatMessages,
                    isStreaming = isChatStreaming,
                    onSend = { vm.sendAssistantMessage(it) },
                    onClear = { vm.clearChat() },
                    onDismiss = { showAssistant = false }
                )
            }
        }
    }
}

private fun destLabel(dest: AppDestination, s: com.example.core.i18n.AppStrings): String = when (dest) {
    AppDestination.HOME -> s.navHome
    AppDestination.MATCHES -> s.navMatches
    AppDestination.SLIPS -> s.navSlips
    AppDestination.REPORTS -> s.navReports
    AppDestination.SETTINGS -> s.navSettings
}
