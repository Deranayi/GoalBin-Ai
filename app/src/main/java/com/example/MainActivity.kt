package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.AnimationConfig
import com.example.ui.theme.GoalBinAnimatedContent
import com.example.ui.theme.LocalAnimationConfig
import com.example.ui.theme.goalBinAnimatedEntry
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.ai.configureAppCheck
import com.example.core.auth.attemptAutoSignIn
import com.example.core.auth.onGoogleSignInClicked
import com.example.core.auth.signOutWithCleanup
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppStrings
import com.example.ui.GoalBinViewModel
import com.example.ui.screens.AiAssistantSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CompareTeamsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MatchDetailScreen
import com.example.ui.screens.MatchesScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SlipsScreen
import com.example.ui.theme.GoalBinTheme
import com.example.ui.theme.GoalBinThemeDefaults
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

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
    val fifteenMarketState by vm.fifteenMarketState.collectAsStateWithLifecycle()
    val isTranslatingReport by vm.isTranslatingReport.collectAsStateWithLifecycle()
    val translationFeedback by vm.translationFeedback.collectAsStateWithLifecycle()
    val compareResult by vm.compareResult.collectAsStateWithLifecycle()
    val allCatalogTeams by vm.allCatalogTeams.collectAsStateWithLifecycle()
    val isLoadingAllTeams by vm.isLoadingAllTeams.collectAsStateWithLifecycle()
    val isCheckingCompareSchedule by vm.isCheckingCompareSchedule.collectAsStateWithLifecycle()
    val noMatchEvent by vm.noMatchEvent.collectAsStateWithLifecycle()
    val chatMessages by vm.chatMessages.collectAsStateWithLifecycle()
    val isChatStreaming by vm.isChatStreaming.collectAsStateWithLifecycle()
    val isCloudSyncing by vm.isCloudSyncing.collectAsStateWithLifecycle()
    val cloudSyncStatus by vm.cloudSyncStatus.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf<FirebaseUser?>(runCatching { Firebase.auth.currentUser }.getOrNull()) }
    var autoSignInChecked by remember { mutableStateOf(currentUser != null) }

    LaunchedEffect(Unit) {
        if (!autoSignInChecked) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = { user ->
                    currentUser = user
                    autoSignInChecked = true
                    vm.startCloudSyncForUser(user.uid)
                },
                onUnauthenticated = {
                    autoSignInChecked = true
                }
            )
        } else {
            currentUser?.uid?.let { vm.startCloudSyncForUser(it) }
        }
    }

    LaunchedEffect(currentUser?.uid) {
        val uid = currentUser?.uid
        if (uid != null) {
            vm.startCloudSyncForUser(uid)
        } else {
            vm.stopCloudSync()
        }
    }

    val triggerGoogleSignIn: () -> Unit = {
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = { user ->
                currentUser = user
                vm.startCloudSyncForUser(user.uid)
            },
            onAuthError = { msg ->
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }
        )
    }

    val triggerSignOut: () -> Unit = {
        signOutWithCleanup(
            credentialManager = credentialManager,
            scope = scope,
            onBeforeSignOut = { vm.stopCloudSync() },
            onSignOutComplete = {
                currentUser = null
                vm.setGuestModeAccepted(false)
            }
        )
    }

    var currentTab by remember { mutableStateOf(AppDestination.HOME) }
    var showAssistant by remember { mutableStateOf(false) }
    var showCompareTeams by remember { mutableStateOf(false) }

    LaunchedEffect(currentTab) {
        if (currentTab == AppDestination.SETTINGS) {
            vm.refreshProviderHealth()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.refreshAll()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(showCompareTeams) {
        if (showCompareTeams) {
            vm.loadAllCatalogTeams(forceRefresh = true)
        }
    }

    GoalBinTheme(
        themeMode = state.settings.themeMode,
        language = state.settings.language,
        fontScale = state.settings.fontScale,
        useEnglishDigits = state.settings.useEnglishDigits,
        timezoneId = state.settings.timezoneId
    ) {
        CompositionLocalProvider(
            LocalAnimationConfig provides AnimationConfig(
                enabled = state.settings.animationsEnabled,
                intensity = state.settings.animationIntensity,
                style = state.settings.animationStyle
            )
        ) {
        val s = LocalAppStrings.current
        val ext = GoalBinThemeDefaults.colors

        LaunchedEffect(translationFeedback) {
            val feedback = translationFeedback ?: return@LaunchedEffect
            val (ok, detail) = feedback
            val msg = if (ok) {
                s.extras.translationDoneToast
            } else {
                detail.ifBlank { s.extras.translationFailedToast }
            }
            Toast.makeText(context, msg, if (ok) Toast.LENGTH_SHORT else Toast.LENGTH_LONG).show()
            vm.consumeTranslationFeedback()
        }

        LaunchedEffect(noMatchEvent) {
            if (noMatchEvent != null) {
                Toast.makeText(context, s.extras.noScheduledMatchToast, Toast.LENGTH_LONG).show()
                vm.consumeNoMatchEvent()
            }
        }

        if (currentUser == null && !state.settings.guestModeAccepted) {
            AuthScreen(
                language = state.settings.language,
                onGoogleAuthSuccess = { user ->
                    currentUser = user
                    vm.startCloudSyncForUser(user.uid)
                },
                onContinueAsGuest = {
                    vm.setGuestModeAccepted(true)
                }
            )
            return@CompositionLocalProvider
        }

        key(currentUser?.uid ?: "guest") {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            if (selectedAnalysis != null) {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    floatingActionButton = {
                        PitchIqAiFab(
                            contentDescription = s.aiAssistantTitle,
                            onClick = { showAssistant = true }
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .goalBinAnimatedEntry(index = 0, triggerKey = selectedAnalysis?.fixture?.id)
                    ) {
                        MatchDetailScreen(
                            analysis = selectedAnalysis!!,
                            isLoadingDetail = isLoadingAnalysis,
                            aiReportState = aiReportState,
                            fifteenMarketState = fifteenMarketState,
                            language = state.settings.language,
                            oddsFormat = state.settings.oddsFormat,
                            defaultStakeUnit = state.settings.stakeUnit,
                            translatedTexts = state.translatedTexts,
                            isTranslating = state.isTranslating,
                            isTranslatingReport = isTranslatingReport,
                            trackedPredictionKeys = state.trackedPredictionKeys,
                            onBack = { vm.clearSelectedAnalysis() },
                            onToggleFavorite = { vm.toggleFavorite(selectedAnalysis!!.fixture) },
                            onGenerateAiReport = { vm.generateAiReportForCurrent() },
                            onGenerate15Markets = { vm.generate15MarketAnalysisForCurrent() },
                            onTranslateAiReport = { vm.translateCurrentAiReport() },
                            onTranslate15Markets = { vm.translateCurrent15Markets() },
                            onTrackMarket = { market ->
                                vm.trackMarket(selectedAnalysis!!.fixture, market) { ok ->
                                    Toast.makeText(context, if (ok) s.betAddedMsg else s.cannotRemoveStarted, Toast.LENGTH_SHORT).show()
                                }
                            },
                            onRemoveTrackedMarket = { predId ->
                                vm.deleteTrackedPrediction(predId) { ok ->
                                    Toast.makeText(context, if (ok) s.betRemovedMsg else s.cannotRemoveStarted, Toast.LENGTH_SHORT).show()
                                }
                            },
                            onViewLeagueStandings = { slug, teams ->
                                vm.clearSelectedAnalysis()
                                currentTab = AppDestination.MATCHES
                                vm.openStandingsForLeague(slug, teams)
                            }
                        )
                    }
                }
            } else if (showCompareTeams) {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    floatingActionButton = {
                        PitchIqAiFab(
                            contentDescription = s.aiAssistantTitle,
                            onClick = { showAssistant = true }
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .goalBinAnimatedEntry(index = 0, triggerKey = "compare_teams")
                    ) {
                        CompareTeamsScreen(
                            state = state,
                            compareResult = compareResult,
                            allCatalogTeams = allCatalogTeams,
                            isLoadingAllTeams = isLoadingAllTeams,
                            isCheckingSchedule = isCheckingCompareSchedule,
                            onBack = {
                                showCompareTeams = false
                            },
                            onCheckBestOptions = { home, away ->
                                vm.analyzeCompareTeams(home, away)
                            },
                            onGenerateAiVerdict = {
                                vm.generateCompareAiVerdict()
                            },
                            onTranslateAiVerdict = {
                                vm.translateCompareAiVerdict()
                            },
                            onOpenUpcomingMatch = { fx ->
                                showCompareTeams = false
                                vm.openFixtureAnalysis(fx)
                            }
                        )
                    }
                }
            } else {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    bottomBar = {
                        if (!useRail) {
                            PitchIqFloatingNavDock(
                                currentTab = currentTab,
                                strings = s,
                                onSelect = { currentTab = it }
                            )
                        }
                    },
                    floatingActionButton = {
                        if (currentTab != AppDestination.SETTINGS) {
                            PitchIqAiFab(
                                contentDescription = s.aiAssistantTitle,
                                onClick = { showAssistant = true }
                            )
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
                                        label = { Text(label, maxLines = 1) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = ext.positive,
                                            selectedTextColor = ext.positive,
                                            indicatorColor = ext.positiveContainer,
                                            unselectedIconColor = ext.textMuted,
                                            unselectedTextColor = ext.textMuted
                                        ),
                                        modifier = Modifier.testTag("nav_${dest.route}")
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            GoalBinAnimatedContent(
                                targetState = currentTab,
                                modifier = Modifier.fillMaxSize()
                            ) { tab ->
                                when (tab) {
                                    AppDestination.HOME -> HomeScreen(
                                        state = state,
                                        onRefresh = { vm.refreshAll() },
                                        onOpenFixture = { vm.openFixtureAnalysis(it) },
                                        onToggleFavorite = { vm.toggleFavorite(it) },
                                        onNavigateToMatches = {
                                            vm.setMatchesShowStandings(false)
                                            currentTab = AppDestination.MATCHES
                                        },
                                        onNavigateToSlips = { currentTab = AppDestination.SLIPS },
                                        onNavigateToStandings = {
                                            currentTab = AppDestination.MATCHES
                                            vm.openStandingsForLeague(null)
                                        },
                                        onOpenCompareTeams = {
                                            showCompareTeams = true
                                        },
                                        onTranslateAllNews = { vm.translateAllNewsNow() },
                                        onTranslateNewsArticle = { vm.translateNewsArticleNow(it) }
                                    )
                                    AppDestination.MATCHES -> MatchesScreen(
                                        state = state,
                                        fixtures = filteredFixtures,
                                        onSearchChange = { vm.setSearchQuery(it) },
                                        onFilterChange = { vm.setFilter(it) },
                                        onLeagueChange = { vm.setLeagueFilter(it) },
                                        onRefresh = { vm.refreshAll() },
                                        onOpenFixture = { vm.openFixtureAnalysis(it) },
                                        onToggleFavorite = { vm.toggleFavorite(it) },
                                        onSetShowStandings = { vm.setMatchesShowStandings(it) },
                                        onSelectStandingsLeague = { slug, force -> vm.selectStandingsLeague(slug, force) },
                                        onOpenCompareTeams = { showCompareTeams = true },
                                        onRefreshCompetitions = { vm.refreshGlobalCompetitions() }
                                    )
                                    AppDestination.SLIPS -> SlipsScreen(
                                        state = state,
                                        onRegenerateSlips = { vm.regenerateSlips() },
                                        onTrackSlip = { slipId ->
                                            vm.trackSlip(slipId) { ok ->
                                                if (ok) Toast.makeText(context, s.slipAddedMsg, Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        onUntrackSlip = { slipId ->
                                            vm.untrackSlip(slipId) { ok ->
                                                Toast.makeText(context, if (ok) s.slipRemovedMsg else s.cannotRemoveStarted, Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    )
                                    AppDestination.REPORTS -> ReportsScreen(
                                        state = state,
                                        userEmail = currentUser?.email ?: currentUser?.displayName,
                                        isCloudSyncing = isCloudSyncing,
                                        onSyncNow = { vm.syncNowToCloud() },
                                        onSignInGoogle = triggerGoogleSignIn,
                                        onDeletePrediction = { predId ->
                                            vm.deleteTrackedPrediction(predId) { ok ->
                                                Toast.makeText(context, if (ok) s.betRemovedMsg else s.cannotRemoveStarted, Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        onUntrackSlip = { slipId ->
                                            vm.untrackSlip(slipId) { ok ->
                                                Toast.makeText(context, if (ok) s.slipRemovedMsg else s.cannotRemoveStarted, Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    )
                                    AppDestination.SETTINGS -> SettingsScreen(
                                        state = state,
                                        userEmail = currentUser?.email ?: currentUser?.displayName,
                                        isCloudSyncing = isCloudSyncing,
                                        cloudSyncStatus = cloudSyncStatus,
                                        onLanguageChange = { vm.setLanguage(it) },
                                        onThemeChange = { vm.setThemeMode(it) },
                                        onOddsFormatChange = { vm.setOddsFormat(it) },
                                        onFontScaleChange = { vm.setFontScale(it) },
                                        onEnglishDigitsChange = { vm.setUseEnglishDigits(it) },
                                        onTimezoneChange = { vm.setTimezoneId(it) },
                                        onAnimationsEnabledChange = { vm.setAnimationsEnabled(it) },
                                        onAnimationIntensityChange = { vm.setAnimationIntensity(it) },
                                        onAnimationStyleChange = { vm.setAnimationStyle(it) },
                                        onNotifChange = { key, enabled -> vm.setNotificationPref(key, enabled) },
                                        onClearCache = { vm.clearApiCache() },
                                        onRefreshProviders = {
                                            vm.refreshAll()
                                            vm.refreshProviderHealth()
                                        },
                                        onSyncNow = { vm.syncNowToCloud() },
                                        onSignInGoogle = triggerGoogleSignIn,
                                        onSignOut = triggerSignOut
                                    )
                                }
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
    }
}

@Composable
private fun PitchIqAiFab(
    contentDescription: String,
    onClick: () -> Unit
) {
    val ext = GoalBinThemeDefaults.colors
    Box(contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .background(
                    brush = androidx.compose.ui.graphics.Brush.radialGradient(
                        colors = listOf(ext.positive.copy(alpha = 0.34f), Color.Transparent)
                    ),
                    shape = androidx.compose.foundation.shape.CircleShape
                )
        )
        FloatingActionButton(
            onClick = onClick,
            shape = androidx.compose.foundation.shape.CircleShape,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = 8.dp,
                pressedElevation = 4.dp
            ),
            modifier = Modifier
                .size(56.dp)
                .testTag("ai_assistant_fab")
                .semantics { this.contentDescription = contentDescription }
        ) {
            Box(
                modifier = Modifier.size(26.dp),
                contentAlignment = Alignment.Center
            ) {
                com.example.ui.components.FourPointSparkleIcon(
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
private fun PitchIqFloatingNavDock(
    currentTab: AppDestination,
    strings: AppStrings,
    onSelect: (AppDestination) -> Unit
) {
    val ext = GoalBinThemeDefaults.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .navigationBarsPadding()
    ) {
        androidx.compose.material3.HorizontalDivider(color = ext.border, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppDestination.entries.forEach { dest ->
                val isSelected = currentTab == dest
                val label = destLabel(dest, strings)
                val iconTint by animateColorAsState(
                    targetValue = if (isSelected) ext.positive else ext.textMuted,
                    label = "navIconTint_${dest.route}"
                )
                val interactionSource = remember { MutableInteractionSource() }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(bounded = true, color = ext.positive),
                            onClick = { onSelect(dest) }
                        )
                        .padding(vertical = 4.dp)
                        .testTag("nav_${dest.route}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
                ) {
                    Icon(
                        imageVector = if (isSelected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = label,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = iconTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun destLabel(dest: AppDestination, s: AppStrings): String = when (dest) {
    AppDestination.HOME -> s.navHome
    AppDestination.MATCHES -> s.navMatches
    AppDestination.SLIPS -> s.navSlips
    AppDestination.REPORTS -> s.navReports
    AppDestination.SETTINGS -> s.navSettings
}
