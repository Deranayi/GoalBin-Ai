package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ai.ensureFirebaseInitialized
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.OddsFormat
import com.example.core.preferences.UserPreferencesRepository
import com.example.core.preferences.UserSettings
import com.example.data.ai.GoalBinAiService
import com.example.data.local.GoalBinDatabase
import com.example.data.remote.FootballApiManager
import com.example.data.repository.GoalBinRepository
import com.example.domain.analytics.MarketScanner
import com.example.domain.analytics.StatisticalEngine
import com.example.domain.model.AiReportOutput
import com.example.domain.model.BettingSlip
import com.example.domain.model.ChatMessage
import com.example.domain.model.EvaluatedMarket
import com.example.domain.model.FixtureSummary
import com.example.domain.model.MatchAnalysis
import com.example.domain.model.MatchStatus
import com.example.domain.model.NewsArticle
import com.example.domain.model.PerformanceStats
import com.example.domain.model.PredictionRecord
import com.example.domain.model.ProviderHealth
import com.example.ui.theme.ThemeMode
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface AiReportUiState {
    data object Idle : AiReportUiState
    data object Loading : AiReportUiState
    data class Success(val report: AiReportOutput) : AiReportUiState
    data class Error(val message: String) : AiReportUiState
}

enum class FixtureFilter { ALL, LIVE, UPCOMING, FINISHED, FAVORITES }

data class MainUiState(
    val settings: UserSettings = UserSettings(),
    val isSyncing: Boolean = false,
    val lastSyncError: String? = null,
    val lastSyncUtc: Long? = null,
    val fixtures: List<FixtureSummary> = emptyList(),
    val searchQuery: String = "",
    val activeFilter: FixtureFilter = FixtureFilter.ALL,
    val selectedLeagueSlug: String? = null,
    val topOpportunities: List<EvaluatedMarket> = emptyList(),
    val slips: List<BettingSlip> = emptyList(),
    val news: List<NewsArticle> = emptyList(),
    val predictions: List<PredictionRecord> = emptyList(),
    val performanceStats: PerformanceStats = StatisticalEngine.computePerformanceStats(emptyList()),
    val savedReports: List<Pair<String, AiReportOutput>> = emptyList(),
    val providers: List<ProviderHealth> = emptyList()
)

class GoalBinViewModel(application: Application) : AndroidViewModel(application) {
    private val tag = "GoalBinViewModel"
    private val db = GoalBinDatabase.getInstance(application)
    private val apiManager = FootballApiManager()
    val repository = GoalBinRepository(db.goalBinDao(), apiManager)
    private val prefsRepo = UserPreferencesRepository(application)
    private val aiService = GoalBinAiService()

    private val _isSyncing = MutableStateFlow(false)
    private val _lastSyncError = MutableStateFlow<String?>(null)
    private val _lastSyncUtc = MutableStateFlow<Long?>(null)
    private val _searchQuery = MutableStateFlow("")
    private val _activeFilter = MutableStateFlow(FixtureFilter.ALL)
    private val _selectedLeagueSlug = MutableStateFlow<String?>(null)
    private val _providers = MutableStateFlow(repository.getProviderHealth())

    private val _selectedAnalysis = MutableStateFlow<MatchAnalysis?>(null)
    val selectedAnalysis: StateFlow<MatchAnalysis?> = _selectedAnalysis.asStateFlow()

    private val _isLoadingAnalysis = MutableStateFlow(false)
    val isLoadingAnalysis: StateFlow<Boolean> = _isLoadingAnalysis.asStateFlow()

    private val _aiReportState = MutableStateFlow<AiReportUiState>(AiReportUiState.Idle)
    val aiReportState: StateFlow<AiReportUiState> = _aiReportState.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _isChatStreaming = MutableStateFlow(false)
    val isChatStreaming: StateFlow<Boolean> = _isChatStreaming.asStateFlow()

    private val chatHistory = mutableListOf<Content>()

    private val filterState = combine(
        _searchQuery,
        _activeFilter,
        _selectedLeagueSlug
    ) { q, f, l -> Triple(q, f, l) }

    private val syncState = combine(
        _isSyncing,
        _lastSyncError,
        _lastSyncUtc,
        _providers
    ) { syncing, err, ts, prov -> listOf(syncing, err, ts, prov) }

    val uiState: StateFlow<MainUiState> = combine(
        prefsRepo.settingsFlow,
        repository.fixturesFlow,
        repository.slipsFlow,
        repository.newsFlow,
        repository.predictionsFlow,
    ) { settings, fixtures, slips, news, preds ->
        MainUiState(
            settings = settings,
            fixtures = fixtures,
            slips = slips,
            news = news,
            predictions = preds,
            performanceStats = StatisticalEngine.computePerformanceStats(preds)
        )
    }.combine(repository.reportsFlow) { base, reports ->
        base.copy(savedReports = reports.map { "${it.first.homeTeam} vs ${it.first.awayTeam}" to it.second })
    }.combine(filterState) { base, (q, f, l) ->
        val upcomingAnalyses = base.fixtures
            .filter { it.status == MatchStatus.SCHEDULED }
            .take(24)
            .map { MarketScanner.analyzeFixture(it) }
        val opps = MarketScanner.scanTopOpportunities(upcomingAnalyses, limit = 10)
        base.copy(
            searchQuery = q,
            activeFilter = f,
            selectedLeagueSlug = l,
            topOpportunities = opps
        )
    }.combine(syncState) { base, syncList ->
        @Suppress("UNCHECKED_CAST")
        base.copy(
            isSyncing = syncList[0] as Boolean,
            lastSyncError = syncList[1] as String?,
            lastSyncUtc = syncList[2] as Long?,
            providers = syncList[3] as List<ProviderHealth>
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState(providers = repository.getProviderHealth())
    )

    val settingsFlow: StateFlow<UserSettings> = prefsRepo.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserSettings()
    )

    val filteredFixtures: StateFlow<List<FixtureSummary>> = uiState.map { state ->
        state.fixtures.filter { f ->
            val matchesFilter = when (state.activeFilter) {
                FixtureFilter.ALL -> true
                FixtureFilter.LIVE -> f.status == MatchStatus.LIVE || f.status == MatchStatus.HALFTIME
                FixtureFilter.UPCOMING -> f.status == MatchStatus.SCHEDULED
                FixtureFilter.FINISHED -> f.status == MatchStatus.FINISHED
                FixtureFilter.FAVORITES -> f.isFavorite
            }
            val matchesLeague = state.selectedLeagueSlug == null || f.leagueSlug == state.selectedLeagueSlug
            val q = state.searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                f.homeTeam.name.lowercase().contains(q) ||
                f.awayTeam.name.lowercase().contains(q) ||
                f.leagueName.lowercase().contains(q) ||
                f.country.lowercase().contains(q)
            matchesFilter && matchesLeague && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        refreshAll()
    }

    fun refreshAll() {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            _lastSyncError.value = null
            val res = repository.syncAllData()
            res.onSuccess {
                _lastSyncUtc.value = System.currentTimeMillis()
                _lastSyncError.value = null
            }.onFailure { err ->
                Log.e(tag, "Data sync failed", err)
                _lastSyncError.value = err.localizedMessage ?: "Network unavailable"
            }
            _providers.value = repository.getProviderHealth()
            _isSyncing.value = false
        }
    }

    fun refreshProviderHealth() {
        _providers.value = repository.getProviderHealth()
    }

    fun regenerateSlips() {
        viewModelScope.launch {
            val currentFixtures = uiState.value.fixtures
            if (currentFixtures.isEmpty()) {
                refreshAll()
                return@launch
            }
            val analyses = currentFixtures
                .filter { it.status == MatchStatus.SCHEDULED }
                .map { MarketScanner.analyzeFixture(it) }
            val slips = MarketScanner.generateDailySlips(analyses)
            slips.forEach { repository.saveSlip(it) }
        }
    }

    fun setSearchQuery(q: String) { _searchQuery.value = q }
    fun setFilter(f: FixtureFilter) { _activeFilter.value = f }
    fun setLeagueFilter(slug: String?) { _selectedLeagueSlug.value = slug }

    fun toggleFavorite(fixture: FixtureSummary) {
        viewModelScope.launch {
            repository.toggleFavorite(fixture.id, fixture.isFavorite)
        }
    }

    fun openFixtureAnalysis(fixture: FixtureSummary) {
        viewModelScope.launch {
            _isLoadingAnalysis.value = true
            _aiReportState.value = AiReportUiState.Idle
            val initialQuick = MarketScanner.analyzeFixture(fixture)
            _selectedAnalysis.value = initialQuick

            // Check cached AI report in active language
            val lang = settingsFlow.value.language
            repository.getCachedAiReport(fixture.id, lang.code)?.let { cached ->
                _aiReportState.value = AiReportUiState.Success(cached)
            }

            // Enrich with real live detail/stats/lineups/events & lock pre-match prediction
            val full = repository.loadFullMatchAnalysis(fixture)
            _selectedAnalysis.value = full
            _isLoadingAnalysis.value = false
            _providers.value = repository.getProviderHealth()
        }
    }

    fun clearSelectedAnalysis() {
        _selectedAnalysis.value = null
        _aiReportState.value = AiReportUiState.Idle
    }

    private fun firebaseMissingMessage(lang: AppLanguage): String = when (lang) {
        AppLanguage.PERSIAN -> "پیکربندی Firebase (فایل google-services.json) در این نسخه APK موجود نیست. لطفاً نسخه جدید را با وجود فایل app/google-services.json دوباره بسازید."
        AppLanguage.SORANI -> "ڕێکخستنی Firebase (فایلی google-services.json) لەم وەشانی APKدا نییە. تکایە وەشانی نوێ بە فایلی app/google-services.json دووبارە دروست بکەرەوە."
        AppLanguage.ENGLISH -> "Firebase configuration (app/google-services.json) is missing in this APK build. Rebuild the app with app/google-services.json included."
    }

    fun generateAiReportForCurrent() {
        val analysis = _selectedAnalysis.value ?: return
        val lang = settingsFlow.value.language
        viewModelScope.launch {
            _aiReportState.value = AiReportUiState.Loading
            if (!ensureFirebaseInitialized(getApplication())) {
                _aiReportState.value = AiReportUiState.Error(firebaseMissingMessage(lang))
                return@launch
            }
            try {
                val report = aiService.generateStructuredMatchReport(analysis, lang)
                repository.saveAiReport(analysis.fixture, report)
                _aiReportState.value = AiReportUiState.Success(report)
            } catch (e: TimeoutCancellationException) {
                Log.e(tag, "AI report generation timed out", e)
                _aiReportState.value = AiReportUiState.Error("Analysis timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(tag, "AI report generation failed", e)
                _aiReportState.value = AiReportUiState.Error(
                    e.localizedMessage ?: "Gemini analysis unavailable right now."
                )
            }
        }
    }

    fun sendAssistantMessage(question: String) {
        val trimmed = question.trim()
        if (trimmed.isEmpty() || _isChatStreaming.value) return
        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = trimmed,
            timestampUtc = System.currentTimeMillis()
        )
        val assistantMsgId = UUID.randomUUID().toString()
        val placeholder = ChatMessage(
            id = assistantMsgId,
            isUser = false,
            text = "",
            timestampUtc = System.currentTimeMillis()
        )
        _chatMessages.value = _chatMessages.value + userMsg + placeholder
        _isChatStreaming.value = true

        viewModelScope.launch {
            val state = uiState.value
            if (!ensureFirebaseInitialized(getApplication())) {
                _chatMessages.value = _chatMessages.value.map { m ->
                    if (m.id == assistantMsgId) m.copy(
                        text = firebaseMissingMessage(state.settings.language),
                        isError = true
                    ) else m
                }
                _isChatStreaming.value = false
                return@launch
            }
            try {
                val finalText = aiService.streamAssistantReply(
                    userQuestion = trimmed,
                    history = chatHistory.toList(),
                    fixtures = state.fixtures,
                    topOpportunities = state.topOpportunities,
                    language = state.settings.language,
                    onDelta = { partial ->
                        _chatMessages.value = _chatMessages.value.map { m ->
                            if (m.id == assistantMsgId) m.copy(text = partial) else m
                        }
                    }
                )
                if (finalText.isNotBlank()) {
                    chatHistory.add(content("user") { text(trimmed) })
                    chatHistory.add(content("model") { text(finalText) })
                    _chatMessages.value = _chatMessages.value.map { m ->
                        if (m.id == assistantMsgId) m.copy(text = finalText) else m
                    }
                } else {
                    _chatMessages.value = _chatMessages.value.map { m ->
                        if (m.id == assistantMsgId) m.copy(text = "Model returned an empty response.", isError = true) else m
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(tag, "Assistant streaming timed out", e)
                _chatMessages.value = _chatMessages.value.map { m ->
                    if (m.id == assistantMsgId) m.copy(text = "Request timed out. Please try again.", isError = true) else m
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(tag, "Assistant chat failed", e)
                _chatMessages.value = _chatMessages.value.map { m ->
                    if (m.id == assistantMsgId) m.copy(
                        text = e.localizedMessage ?: "AI assistant unavailable.",
                        isError = true
                    ) else m
                }
            } finally {
                _isChatStreaming.value = false
            }
        }
    }

    fun clearChat() {
        _chatMessages.value = emptyList()
        chatHistory.clear()
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { prefsRepo.setLanguage(language) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setOddsFormat(format: OddsFormat) {
        viewModelScope.launch { prefsRepo.setOddsFormat(format) }
    }

    fun setStakeUnit(amount: Double) {
        viewModelScope.launch { prefsRepo.setStakeUnit(amount) }
    }

    fun setNotificationPref(key: String, enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setNotificationPref(key, enabled) }
    }

    fun clearApiCache() {
        viewModelScope.launch { repository.clearCache() }
    }
}
