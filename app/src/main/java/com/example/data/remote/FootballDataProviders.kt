package com.example.data.remote

import android.util.Log
import com.example.BuildConfig
import com.example.domain.model.CompetitionRecord
import com.example.domain.model.FixtureSummary
import com.example.domain.model.LeagueInfo
import com.example.domain.model.LineupPlayer
import com.example.domain.model.MatchEventItem
import com.example.domain.model.MatchLineup
import com.example.domain.model.MatchStatus
import com.example.domain.model.NewsArticle
import com.example.domain.model.ProviderHealth
import com.example.domain.model.TeamInfo
import com.example.domain.model.TeamMatchStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

data class FixtureDetailPayload(
    val homeStats: TeamMatchStats?,
    val awayStats: TeamMatchStats?,
    val events: List<MatchEventItem>,
    val lineup: MatchLineup?,
    val h2hSummary: String?
)

data class CatalogTeam(
    val id: String,
    val name: String,
    val shortName: String,
    val leagueName: String,
    val leagueSlug: String,
    val logoUrl: String? = null,
    val leagueRank: Int? = null,
    val played: Int? = null,
    val wins: Int? = null,
    val draws: Int? = null,
    val losses: Int? = null,
    val goalsFor: Int? = null,
    val goalsAgainst: Int? = null,
    val points: Int? = null
)

/**
 * Multi-provider football data manager integrating ALL free unauthenticated APIs actively:
 * 1. ESPN Public Soccer API (24+ global leagues — live scores, schedules, standings, events, box stats, lineups, news)
 * 2. OpenLigaDB Public API (api.openligadb.de — Bundesliga, 2. BL, 3. Liga, DFB-Pokal matches & live tables)
 * 3. TheSportsDB Free API v1 (public key "123"/"3" — supplementary upcoming fixtures & venues)
 * 4. OpenFootball Public Domain JSON (raw.githubusercontent.com/openfootball/football.json — season GF/GA & H2H history)
 * 5. Football-Data.org v4 (optional, unlocked when FOOTBALL_DATA_API_KEY secret is set)
 * 6. API-Football / API-Sports v3 (optional, unlocked when API_FOOTBALL_KEY secret is set)
 */
class FootballApiManager(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .cache(null)
        .addInterceptor { chain ->
            val req = chain.request().newBuilder()
                .header("Cache-Control", "no-cache, no-store, max-age=0, must-revalidate")
                .header("Pragma", "no-cache")
                .header("Expires", "0")
                .build()
            chain.proceed(req)
        }
        .dispatcher(
            okhttp3.Dispatcher().apply {
                maxRequests = 32
                maxRequestsPerHost = 12
            }
        )
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(7, TimeUnit.SECONDS)
        .callTimeout(9, TimeUnit.SECONDS)
        .build()
) {
    private val tag = "FootballApiManager"

    val supportedLeagues: List<LeagueInfo> = listOf(
        // Top European & UEFA Competitions
        LeagueInfo("eng.1", "eng.1", "Premier League", "England", provider = "ESPN + OpenFootball"),
        LeagueInfo("esp.1", "esp.1", "La Liga", "Spain", provider = "ESPN + OpenFootball"),
        LeagueInfo("ita.1", "ita.1", "Serie A", "Italy", provider = "ESPN + OpenFootball"),
        LeagueInfo("ger.1", "ger.1", "Bundesliga", "Germany", provider = "ESPN + OpenLigaDB"),
        LeagueInfo("fra.1", "fra.1", "Ligue 1", "France", provider = "ESPN + OpenFootball"),
        LeagueInfo("uefa.champions", "uefa.champions", "UEFA Champions League", "Europe", provider = "ESPN"),
        LeagueInfo("uefa.europa", "uefa.europa", "UEFA Europa League", "Europe", provider = "ESPN"),
        LeagueInfo("uefa.europa.conf", "uefa.europa.conf", "UEFA Conference League", "Europe", provider = "ESPN"),
        // Middle East & North Africa
        LeagueInfo("irn.1", "irn.1", "Persian Gulf Pro League", "Iran", provider = "TheSportsDB"),
        LeagueInfo("ksa.1", "ksa.1", "Saudi Pro League", "Saudi Arabia", provider = "ESPN + TheSportsDB"),
        LeagueInfo("irq.1", "irq.1", "Iraq Stars League", "Iraq", provider = "TheSportsDB"),
        LeagueInfo("uae.1", "uae.1", "UAE Pro League", "UAE", provider = "TheSportsDB"),
        LeagueInfo("egy.1", "egy.1", "Egyptian Premier League", "Egypt", provider = "ESPN + TheSportsDB"),
        LeagueInfo("afc.champions", "afc.champions", "AFC Champions League Elite", "Asia", provider = "ESPN"),
        LeagueInfo("caf.champions", "caf.champions", "CAF Champions League", "Africa", provider = "ESPN"),
        LeagueInfo("caf.confed", "caf.confed", "CAF Confederation Cup", "Africa", provider = "ESPN"),
        LeagueInfo("tur.1", "tur.1", "Süper Lig", "Turkey", provider = "ESPN + TheSportsDB"),
        // Additional European Leagues
        LeagueInfo("ned.1", "ned.1", "Eredivisie", "Netherlands", provider = "ESPN + TheSportsDB"),
        LeagueInfo("por.1", "por.1", "Primeira Liga", "Portugal", provider = "ESPN + TheSportsDB"),
        LeagueInfo("eng.2", "eng.2", "Championship", "England", provider = "ESPN"),
        LeagueInfo("ger.2", "ger.2", "2. Bundesliga", "Germany", provider = "ESPN + OpenLigaDB"),
        LeagueInfo("ger.3", "ger.3", "3. Liga", "Germany", provider = "OpenLigaDB"),
        LeagueInfo("esp.2", "esp.2", "La Liga 2", "Spain", provider = "ESPN"),
        LeagueInfo("ita.2", "ita.2", "Serie B", "Italy", provider = "ESPN"),
        LeagueInfo("fra.2", "fra.2", "Ligue 2", "France", provider = "ESPN"),
        LeagueInfo("sco.1", "sco.1", "Scottish Premiership", "Scotland", provider = "ESPN"),
        LeagueInfo("bel.1", "bel.1", "Belgian Pro League", "Belgium", provider = "ESPN"),
        LeagueInfo("gre.1", "gre.1", "Super League Greece", "Greece", provider = "ESPN"),
        LeagueInfo("sui.1", "sui.1", "Swiss Super League", "Switzerland", provider = "ESPN"),
        LeagueInfo("aut.1", "aut.1", "Austrian Bundesliga", "Austria", provider = "ESPN"),
        LeagueInfo("den.1", "den.1", "Danish Superliga", "Denmark", provider = "ESPN"),
        LeagueInfo("nor.1", "nor.1", "Eliteserien", "Norway", provider = "ESPN"),
        LeagueInfo("swe.1", "swe.1", "Allsvenskan", "Sweden", provider = "ESPN"),
        LeagueInfo("pol.1", "pol.1", "Ekstraklasa", "Poland", provider = "ESPN"),
        LeagueInfo("cze.1", "cze.1", "Czech First League", "Czechia", provider = "ESPN"),
        LeagueInfo("rou.1", "rou.1", "Liga I", "Romania", provider = "ESPN"),
        LeagueInfo("ukr.1", "ukr.1", "Ukrainian Premier League", "Ukraine", provider = "ESPN"),
        LeagueInfo("rus.1", "rus.1", "Russian Premier League", "Russia", provider = "ESPN"),
        LeagueInfo("cyp.1", "cyp.1", "Cypriot First Division", "Cyprus", provider = "ESPN"),
        // Asia, Oceania & Africa
        LeagueInfo("jpn.1", "jpn.1", "J1 League", "Japan", provider = "ESPN"),
        LeagueInfo("kor.1", "kor.1", "K League 1", "South Korea", provider = "ESPN"),
        LeagueInfo("chn.1", "chn.1", "Chinese Super League", "China", provider = "ESPN"),
        LeagueInfo("aus.1", "aus.1", "A-League Men", "Australia", provider = "ESPN"),
        LeagueInfo("rsa.1", "rsa.1", "South African Premiership", "South Africa", provider = "ESPN"),
        // Americas & Continental Cups
        LeagueInfo("usa.1", "usa.1", "MLS", "USA", provider = "ESPN"),
        LeagueInfo("mex.1", "mex.1", "Liga MX", "Mexico", provider = "ESPN"),
        LeagueInfo("bra.1", "bra.1", "Brasileirão Série A", "Brazil", provider = "ESPN"),
        LeagueInfo("arg.1", "arg.1", "Liga Profesional", "Argentina", provider = "ESPN"),
        LeagueInfo("col.1", "col.1", "Categoría Primera A", "Colombia", provider = "ESPN"),
        LeagueInfo("chi.1", "chi.1", "Chilean Primera División", "Chile", provider = "ESPN"),
        LeagueInfo("uru.1", "uru.1", "Uruguayan Primera División", "Uruguay", provider = "ESPN"),
        LeagueInfo("conmebol.libertadores", "conmebol.libertadores", "Copa Libertadores", "South America", provider = "ESPN"),
        LeagueInfo("conmebol.sudamericana", "conmebol.sudamericana", "Copa Sudamericana", "South America", provider = "ESPN"),
        LeagueInfo("concacaf.champions", "concacaf.champions", "CONCACAF Champions Cup", "North America", provider = "ESPN"),
        // Domestic Cups
        LeagueInfo("eng.fa", "eng.fa", "FA Cup", "England", provider = "ESPN"),
        LeagueInfo("esp.copa_del_rey", "esp.copa_del_rey", "Copa del Rey", "Spain", provider = "ESPN"),
        LeagueInfo("ita.coppa_italia", "ita.coppa_italia", "Coppa Italia", "Italy", provider = "ESPN"),
        LeagueInfo("ger.dfb_pokal", "ger.dfb_pokal", "DFB-Pokal", "Germany", provider = "ESPN + OpenLigaDB"),
        LeagueInfo("fra.coupe_de_france", "fra.coupe_de_france", "Coupe de France", "France", provider = "ESPN"),
        // International, Friendlies & Women's Football
        LeagueInfo("fifa.friendly", "fifa.friendly", "International Friendlies", "World", provider = "ESPN"),
        LeagueInfo("fifa.world", "fifa.world", "FIFA World Cup", "World", provider = "ESPN"),
        LeagueInfo("uefa.nations", "uefa.nations", "UEFA Nations League", "Europe", provider = "ESPN"),
        LeagueInfo("eng.w.1", "eng.w.1", "Women's Super League", "England", provider = "ESPN"),
        LeagueInfo("usa.nwsl", "usa.nwsl", "NWSL (Women)", "USA", provider = "ESPN"),
        LeagueInfo("uefa.wchampions", "uefa.wchampions", "UEFA Women's Champions League", "Europe", provider = "ESPN")
    )

    // Verified TheSportsDB league IDs mapped to canonical GoalBin league slugs
    private val theSportsDbLeagueMap = linkedMapOf(
        "irn.1" to "4742", // Persian Gulf Pro League (Iran)
        "ksa.1" to "4668", // Saudi Pro League
        "irq.1" to "5056", // Iraq Stars League / Iraqi Premier League
        "uae.1" to "4678", // UAE Pro League
        "egy.1" to "4829", // Egyptian Premier League
        "eng.1" to "4328",
        "esp.1" to "4335",
        "ita.1" to "4332",
        "ger.1" to "4331",
        "fra.1" to "4334",
        "ned.1" to "4337",
        "por.1" to "4344",
        "tur.1" to "4339"
    )

    // Slugs served exclusively via OpenLigaDB / TheSportsDB rather than ESPN
    private val nonEspnSlugs = setOf("ger.3", "irn.1", "irq.1", "uae.1")

    private val openFootballSlugMap = mapOf(
        "eng.1" to "en.1.json",
        "esp.1" to "es.1.json",
        "ita.1" to "it.1.json",
        "ger.1" to "de.1.json",
        "fra.1" to "fr.1.json"
    )

    // Caching intentionally disabled — every sync and lookup fetches fresh live data.

    private val espnRequests = AtomicInteger(0)
    private val openLigaRequests = AtomicInteger(0)
    private val sportsDbRequests = AtomicInteger(0)
    private val openFootballRequests = AtomicInteger(0)
    private val footballDataRequests = AtomicInteger(0)
    private val apiFootballRequests = AtomicInteger(0)

    @Volatile private var espnHealthy = true
    @Volatile private var espnLastSuccess: Long? = null
    @Volatile private var espnLastError: String? = null

    @Volatile private var openLigaHealthy = true
    @Volatile private var openLigaLastSuccess: Long? = null
    @Volatile private var openLigaLastError: String? = null

    @Volatile private var sportsDbHealthy = true
    @Volatile private var sportsDbLastSuccess: Long? = null
    @Volatile private var sportsDbLastError: String? = null

    @Volatile private var openFootballHealthy = true
    @Volatile private var openFootballLastSuccess: Long? = null
    @Volatile private var openFootballLastError: String? = null

    @Volatile private var footballDataHealthy = true
    @Volatile private var footballDataLastSuccess: Long? = null
    @Volatile private var footballDataLastError: String? = null

    @Volatile private var apiFootballHealthy = true
    @Volatile private var apiFootballLastSuccess: Long? = null
    @Volatile private var apiFootballLastError: String? = null

    fun isApiFootballConfigured(): Boolean = runCatching {
        val k = BuildConfig.API_FOOTBALL_KEY
        k.isNotBlank() && !k.startsWith("MY_")
    }.getOrDefault(false)

    fun isFootballDataConfigured(): Boolean = runCatching {
        val k = BuildConfig.FOOTBALL_DATA_API_KEY
        k.isNotBlank() && !k.startsWith("MY_")
    }.getOrDefault(false)

    fun getProviderHealthList(): List<ProviderHealth> = listOf(
        ProviderHealth(
            id = "espn",
            displayName = "ESPN Public Soccer Feed",
            isConfigured = true,
            isPublicFree = true,
            isHealthy = espnHealthy,
            requestsToday = espnRequests.get(),
            dailyLimit = null,
            lastSuccessUtc = espnLastSuccess,
            lastError = espnLastError,
            capabilities = listOf("${supportedLeagues.size} Leagues", "Live Scores", "Standings", "Events", "Box Stats", "Lineups", "News")
        ),
        ProviderHealth(
            id = "openligadb",
            displayName = "OpenLigaDB Free API",
            isConfigured = true,
            isPublicFree = true,
            isHealthy = openLigaHealthy,
            requestsToday = openLigaRequests.get(),
            dailyLimit = null,
            lastSuccessUtc = openLigaLastSuccess,
            lastError = openLigaLastError,
            capabilities = listOf("Bundesliga", "2. Bundesliga", "3. Liga", "DFB-Pokal", "Live Tables", "HT/FT Scores")
        ),
        ProviderHealth(
            id = "thesportsdb",
            displayName = "TheSportsDB Free API",
            isConfigured = true,
            isPublicFree = true,
            isHealthy = sportsDbHealthy,
            requestsToday = sportsDbRequests.get(),
            dailyLimit = 500,
            lastSuccessUtc = sportsDbLastSuccess,
            lastError = sportsDbLastError,
            capabilities = listOf("Upcoming Fixtures", "Team Metadata", "Venues")
        ),
        ProviderHealth(
            id = "openfootball",
            displayName = "OpenFootball JSON Dataset",
            isConfigured = true,
            isPublicFree = true,
            isHealthy = openFootballHealthy,
            requestsToday = openFootballRequests.get(),
            dailyLimit = null,
            lastSuccessUtc = openFootballLastSuccess,
            lastError = openFootballLastError,
            capabilities = listOf("Season GF/GA", "Historical H2H", "BTTS & Goal Avg")
        ),
        ProviderHealth(
            id = "football_data",
            displayName = "Football-Data.org v4",
            isConfigured = isFootballDataConfigured(),
            isPublicFree = false,
            isHealthy = footballDataHealthy && isFootballDataConfigured(),
            requestsToday = footballDataRequests.get(),
            dailyLimit = 100,
            lastSuccessUtc = footballDataLastSuccess,
            lastError = footballDataLastError,
            capabilities = listOf("Standings", "Scorers", "European Competitions")
        ),
        ProviderHealth(
            id = "api_football",
            displayName = "API-Football (API-Sports v3)",
            isConfigured = isApiFootballConfigured(),
            isPublicFree = false,
            isHealthy = apiFootballHealthy && isApiFootballConfigured(),
            requestsToday = apiFootballRequests.get(),
            dailyLimit = 100,
            lastSuccessUtc = apiFootballLastSuccess,
            lastError = apiFootballLastError,
            capabilities = listOf("Bookmaker Odds", "Injuries", "Lineups", "Deep Stats")
        )
    )

    /**
     * Actively combines ALL free zero-key providers (ESPN Scoreboard + Standings, OpenLigaDB,
     * TheSportsDB, and OpenFootball JSON), plus optional keyed providers when configured.
     * Deduplicates overlapping matches while enriching missing GF/GA, rank, venue, and odds fields.
     */
    suspend fun fetchFixturesForLeagues(
        slugs: List<String> = supportedLeagues.map { it.slug },
        dayStartUtc: Long? = null,
        dayEndUtc: Long? = null,
        timeZone: TimeZone = TimeZone.getDefault(),
        onPartialBatch: suspend (List<FixtureSummary>) -> Unit = {}
    ): List<FixtureSummary> =
        withContext(Dispatchers.IO) {
            val allFixtures = java.util.Collections.synchronizedList(mutableListOf<FixtureSummary>())
            val standingsIndex = java.util.concurrent.ConcurrentHashMap<String, StandingsEntry>()

            val now = System.currentTimeMillis()
            val windowStart: Long
            val windowEnd: Long
            if (dayStartUtc != null && dayEndUtc != null) {
                windowStart = dayStartUtc
                windowEnd = dayEndUtc
            } else {
                val localCal = java.util.Calendar.getInstance(timeZone).apply {
                    timeInMillis = now
                    set(java.util.Calendar.HOUR_OF_DAY, 0)
                    set(java.util.Calendar.MINUTE, 0)
                    set(java.util.Calendar.SECOND, 0)
                    set(java.util.Calendar.MILLISECOND, 0)
                }
                windowStart = localCal.timeInMillis
                localCal.add(java.util.Calendar.DAY_OF_YEAR, 1)
                windowEnd = localCal.timeInMillis - 1L
            }

            // Compute inclusive UTC date range covering [windowStart, windowEnd] so midnight timezone offsets never clip matches
            val utcTz = TimeZone.getTimeZone("UTC")
            val espnDateFmt = SimpleDateFormat("yyyyMMdd", Locale.US).apply { this.timeZone = utcTz }
            val isoDateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { this.timeZone = utcTz }
            val utcStartStr = espnDateFmt.format(windowStart)
            val utcEndStr = espnDateFmt.format(windowEnd)
            val overlappingUtcDates = buildList {
                val cur = java.util.Calendar.getInstance(utcTz).apply {
                    timeInMillis = windowStart
                    set(java.util.Calendar.HOUR_OF_DAY, 0)
                    set(java.util.Calendar.MINUTE, 0)
                    set(java.util.Calendar.SECOND, 0)
                    set(java.util.Calendar.MILLISECOND, 0)
                }
                while (cur.timeInMillis <= windowEnd) {
                    add(isoDateFmt.format(cur.timeInMillis))
                    cur.add(java.util.Calendar.DAY_OF_YEAR, 1)
                }
            }.distinct()
            val localDateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { this.timeZone = timeZone }.format(windowStart)
            val allQueryDates = (overlappingUtcDates + localDateStr).distinct()
            val isoFrom = overlappingUtcDates.firstOrNull() ?: localDateStr
            val isoTo = overlappingUtcDates.lastOrNull() ?: localDateStr

            val leagueBySlug = supportedLeagues.associateBy { it.slug }
            val prioritySlugs = setOf(
                "eng.1", "esp.1", "ita.1", "ger.1", "fra.1",
                "uefa.champions", "uefa.europa", "ned.1"
            )
            val espnStandingsSlugs = setOf(
                "eng.1", "esp.1", "ita.1", "ger.1", "fra.1",
                "ned.1", "por.1", "tur.1", "ksa.1", "egy.1"
            )

            fun inTodayWindow(f: FixtureSummary): Boolean = f.kickoffUtc in windowStart..windowEnd

            suspend fun fetchEspnLeague(slug: String): Pair<List<FixtureSummary>, Map<String, StandingsEntry>> {
                val league = leagueBySlug[slug] ?: return emptyList<FixtureSummary>() to emptyMap()
                return coroutineScope {
                    val fixturesDef = async {
                        try {
                            val dateParam = if (utcStartStr == utcEndStr) utcStartStr else "$utcStartStr-$utcEndStr"
                            val url = "https://site.api.espn.com/apis/site/v2/sports/soccer/$slug/scoreboard?dates=$dateParam&limit=200"
                            val body = executeWithRetry(url, provider = "espn", maxAttempts = 1)
                            if (body != null) {
                                espnHealthy = true
                                espnLastSuccess = System.currentTimeMillis()
                                espnLastError = null
                                parseEspnScoreboard(body, league).filter(::inTodayWindow)
                            } else emptyList()
                        } catch (e: Exception) {
                            espnLastError = e.localizedMessage
                            Log.w(tag, "ESPN scoreboard failed for $slug: ${e.message}")
                            emptyList()
                        }
                    }
                    val standingsDef = async {
                        if (slug in espnStandingsSlugs) {
                            try {
                                val stUrl = "https://site.api.espn.com/apis/v2/sports/soccer/$slug/standings"
                                val stBody = executeWithRetry(stUrl, provider = "espn", maxAttempts = 1)
                                if (stBody != null) {
                                    FreeFootballParsers.parseEspnStandings(stBody)
                                } else emptyMap()
                            } catch (e: Exception) {
                                Log.w(tag, "ESPN standings failed for $slug: ${e.message}")
                                emptyMap()
                            }
                        } else emptyMap()
                    }
                    fixturesDef.await() to standingsDef.await()
                }
            }

            // Phase A (Fast Tier): Fetch top 8 priority leagues in parallel and emit immediately for instant UI display
            val espnSlugs = slugs.filter { it !in nonEspnSlugs }
            val (fastSlugs, restSlugs) = espnSlugs.partition { it in prioritySlugs }
            if (fastSlugs.isNotEmpty()) {
                val fastResults = coroutineScope {
                    fastSlugs.map { slug -> async { fetchEspnLeague(slug) } }.awaitAll()
                }
                for ((fixtures, standings) in fastResults) {
                    allFixtures.addAll(fixtures)
                    standingsIndex.putAll(standings)
                }
                if (allFixtures.isNotEmpty()) {
                    val partialMerged = mergeAndDeduplicate(allFixtures.toList())
                        .filter(::inTodayWindow)
                        .map { enrichWithStandings(it, standingsIndex) }
                    if (partialMerged.isNotEmpty()) {
                        onPartialBatch(partialMerged)
                    }
                }
            }

            // Phase B (Full Tier): Remaining ESPN leagues, OpenLigaDB, OpenFootball, TheSportsDB (by-day + mapped leagues), and optional keyed APIs ALL concurrently
            coroutineScope {
                val restEspnJob = async {
                    restSlugs.map { slug ->
                        async {
                            val (fixtures, standings) = fetchEspnLeague(slug)
                            allFixtures.addAll(fixtures)
                            standingsIndex.putAll(standings)
                        }
                    }.awaitAll()
                }

                val openLigaJob = async {
                    val seasonYear = FreeFootballParsers.currentEuropeanSeasonStartYear()
                    val openLigaTargets = listOf(
                        Triple("bl1", "Bundesliga", "Germany"),
                        Triple("bl2", "2. Bundesliga", "Germany"),
                        Triple("bl3", "3. Liga", "Germany"),
                        Triple("dfb", "DFB-Pokal", "Germany")
                    )
                    openLigaTargets.map { (shortcut, name, country) ->
                        async {
                            try {
                                val mBody = executeWithRetry(
                                    "https://api.openligadb.de/getmatchdata/$shortcut/$seasonYear",
                                    provider = "openligadb",
                                    maxAttempts = 1
                                )
                                if (mBody != null) {
                                    val slugMapped = when (shortcut) {
                                        "bl1" -> "ger.1"
                                        "bl2" -> "ger.2"
                                        "bl3" -> "ger.3"
                                        else -> "ger.dfb"
                                    }
                                    val parsed = FreeFootballParsers.parseOpenLigaMatches(
                                        mBody,
                                        leagueSlug = slugMapped,
                                        leagueName = name,
                                        country = country,
                                        windowStartUtc = windowStart,
                                        windowEndUtc = windowEnd
                                    ).filter(::inTodayWindow)
                                    allFixtures.addAll(parsed)
                                    openLigaHealthy = true
                                    openLigaLastSuccess = System.currentTimeMillis()
                                    openLigaLastError = null
                                }
                                if (shortcut == "bl1" || shortcut == "bl2" || shortcut == "bl3") {
                                    val tBody = executeWithRetry(
                                        "https://api.openligadb.de/getbltable/$shortcut/$seasonYear",
                                        provider = "openligadb",
                                        maxAttempts = 1
                                    )
                                    if (tBody != null) {
                                        val parsed = FreeFootballParsers.parseOpenLigaTable(tBody)
                                        standingsIndex.putAll(parsed)
                                    }
                                }
                            } catch (e: Exception) {
                                openLigaHealthy = false
                                openLigaLastError = e.localizedMessage
                                Log.w(tag, "OpenLigaDB failed for $shortcut: ${e.message}")
                            }
                        }
                    }.awaitAll()
                }

                val openFootballJob = async {
                    val ofSeason = FreeFootballParsers.currentOpenFootballSeasonFolder()
                    openFootballSlugMap.entries.map { (espnSlug, fileName) ->
                        async {
                            try {
                                val raw = executeWithRetry(
                                    "https://raw.githubusercontent.com/openfootball/football.json/master/$ofSeason/$fileName",
                                    provider = "openfootball",
                                    maxAttempts = 1
                                )
                                if (raw != null) {
                                    val stats = FreeFootballParsers.parseOpenFootballSeasonStats(raw)
                                    stats.forEach { (norm, entry) ->
                                        standingsIndex.putIfAbsent(norm, entry)
                                    }
                                    openFootballHealthy = true
                                    openFootballLastSuccess = System.currentTimeMillis()
                                    openFootballLastError = null
                                }
                            } catch (e: Exception) {
                                openFootballHealthy = false
                                openFootballLastError = e.localizedMessage
                                Log.w(tag, "OpenFootball JSON failed for $espnSlug: ${e.message}")
                            }
                        }
                    }.awaitAll()
                }

                val sportsDbJob = async {
                    try {
                        val byDay = fetchTheSportsDbByDates(allQueryDates).filter(::inTodayWindow)
                        val mapped = fetchTheSportsDbUpcoming().filter(::inTodayWindow)
                        val combined = byDay + mapped
                        if (combined.isNotEmpty()) {
                            allFixtures.addAll(combined)
                            sportsDbHealthy = true
                            sportsDbLastSuccess = System.currentTimeMillis()
                            sportsDbLastError = null
                        }
                    } catch (e: Exception) {
                        sportsDbHealthy = false
                        sportsDbLastError = e.localizedMessage
                    }
                }

                val footballDataJob = async {
                    if (isFootballDataConfigured()) {
                        try {
                            allFixtures.addAll(fetchFootballDataMatches(isoFrom, isoTo).filter(::inTodayWindow))
                        } catch (e: Exception) {
                            footballDataHealthy = false
                            footballDataLastError = e.localizedMessage
                        }
                    }
                }

                val apiFootballJob = async {
                    if (isApiFootballConfigured()) {
                        try {
                            allFixtures.addAll(fetchApiFootballFixtures(allQueryDates).filter(::inTodayWindow))
                        } catch (e: Exception) {
                            apiFootballHealthy = false
                            apiFootballLastError = e.localizedMessage
                            Log.w(tag, "API-Football fetch failed: ${e.message}")
                        }
                    }
                }

                awaitAll(restEspnJob, openLigaJob, openFootballJob, sportsDbJob, footballDataJob, apiFootballJob)
            }

            if (allFixtures.isEmpty()) espnHealthy = false

            // Merge & deduplicate fixtures strictly within today's [windowStart, windowEnd], then enrich with live standings GF/GA/rank
            val merged = mergeAndDeduplicate(allFixtures.toList()).filter(::inTodayWindow)
            merged.map { enrichWithStandings(it, standingsIndex) }
        }

    suspend fun fetchFixtureDetail(fixture: FixtureSummary): FixtureDetailPayload? =
        withContext(Dispatchers.IO) {
            var payload: FixtureDetailPayload? = null
            if (fixture.sourceProvider.contains("ESPN")) {
                try {
                    val eventId = fixture.id.removePrefix("espn_")
                    val primaryUrl = "https://site.api.espn.com/apis/site/v2/sports/soccer/${fixture.leagueSlug}/summary?event=$eventId"
                    val fallbackUrl = "https://site.web.api.espn.com/apis/site/v2/sports/soccer/${fixture.leagueSlug}/summary?event=$eventId"
                    val body = executeWithRetry(primaryUrl, provider = "espn")
                        ?: executeWithRetry(fallbackUrl, provider = "espn", maxAttempts = 1)
                    if (body != null) {
                        payload = parseEspnSummary(body, fixture.homeTeam.id.removePrefix("espn_t_"))
                    }
                } catch (e: Exception) {
                    Log.w(tag, "Failed to fetch ESPN summary for ${fixture.id}: ${e.message}")
                }
            } else if (fixture.id.startsWith("apif_") && isApiFootballConfigured()) {
                try {
                    payload = fetchApiFootballFixtureDetail(
                        fixtureId = fixture.id.removePrefix("apif_"),
                        homeTeamId = fixture.homeTeam.id.removePrefix("apif_t_")
                    )
                } catch (e: Exception) {
                    Log.w(tag, "Failed to fetch API-Football detail for ${fixture.id}: ${e.message}")
                }
            }

            // Enrich H2H from OpenFootball public-domain season dataset (fresh fetch, no cache) if ESPN had no H2H text
            val ofFile = openFootballSlugMap[fixture.leagueSlug]
            if (payload?.h2hSummary.isNullOrBlank() && ofFile != null) {
                val ofSeason = FreeFootballParsers.currentOpenFootballSeasonFolder()
                val raw = runCatching {
                    executeWithRetry(
                        "https://raw.githubusercontent.com/openfootball/football.json/master/$ofSeason/$ofFile",
                        provider = "openfootball",
                        maxAttempts = 1
                    )
                }.getOrNull()
                if (raw != null) {
                    val h2h = FreeFootballParsers.extractHeadToHeadSummary(raw, fixture.homeTeam.name, fixture.awayTeam.name)
                    if (h2h != null) {
                        payload = payload?.copy(h2hSummary = h2h)
                            ?: FixtureDetailPayload(null, null, emptyList(), null, h2h)
                    }
                }
            }
            payload
        }

    /**
     * Fetches the live league standings table fresh on every request (caching disabled).
     * Sources: ESPN Public Standings API → OpenLigaDB (DE) → OpenFootball JSON fallback → TheSportsDB.
     */
    suspend fun fetchLeagueStandings(
        leagueSlug: String,
        @Suppress("UNUSED_PARAMETER") forceRefresh: Boolean = true
    ): List<StandingsEntry> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()

        // 1. Try OpenLigaDB first for 3. Liga (ESPN doesn't host ger.3)
        val openLigaShortcut = when (leagueSlug) {
            "ger.1" -> "bl1"
            "ger.2" -> "bl2"
            "ger.3" -> "bl3"
            else -> null
        }

        var rows: List<StandingsEntry> = emptyList()

        // Try ESPN Public Standings API for ESPN-hosted leagues
        if (leagueSlug !in nonEspnSlugs && !leagueSlug.startsWith("tsdb_")) {
            try {
                val url = "https://site.api.espn.com/apis/v2/sports/soccer/$leagueSlug/standings"
                val body = executeWithRetry(url, provider = "espn", maxAttempts = 2)
                if (body != null) {
                    val parsed = FreeFootballParsers.parseEspnStandings(body)
                    if (parsed.isNotEmpty()) {
                        rows = parsed.values.sortedWith(compareBy<StandingsEntry> { it.rank }.thenByDescending { it.points })
                        espnHealthy = true
                        espnLastSuccess = now
                    }
                }
            } catch (e: Exception) {
                Log.w(tag, "ESPN standings fetch failed for $leagueSlug: ${e.message}")
            }
        }

        // 2. Fallback or primary for German leagues via OpenLigaDB
        if (rows.isEmpty() && openLigaShortcut != null) {
            try {
                val seasonYear = FreeFootballParsers.currentEuropeanSeasonStartYear()
                val tBody = executeWithRetry(
                    "https://api.openligadb.de/getbltable/$openLigaShortcut/$seasonYear",
                    provider = "openligadb",
                    maxAttempts = 2
                )
                if (tBody != null) {
                    val parsed = FreeFootballParsers.parseOpenLigaTable(tBody)
                    if (parsed.isNotEmpty()) {
                        rows = parsed.values.sortedWith(compareBy<StandingsEntry> { it.rank }.thenByDescending { it.points })
                        openLigaHealthy = true
                        openLigaLastSuccess = now
                    }
                }
            } catch (e: Exception) {
                Log.w(tag, "OpenLigaDB table fetch failed for $leagueSlug: ${e.message}")
            }
        }

        // 3. Fallback for Top 5 leagues via OpenFootball public domain JSON
        val ofFile = openFootballSlugMap[leagueSlug]
        if (rows.isEmpty() && ofFile != null) {
            try {
                val ofSeason = FreeFootballParsers.currentOpenFootballSeasonFolder()
                val raw = executeWithRetry(
                    "https://raw.githubusercontent.com/openfootball/football.json/master/$ofSeason/$ofFile",
                    provider = "openfootball",
                    maxAttempts = 1
                )
                if (raw != null) {
                    val parsed = FreeFootballParsers.parseOpenFootballSeasonStats(raw)
                    if (parsed.isNotEmpty()) {
                        rows = parsed.values.sortedWith(compareBy<StandingsEntry> { it.rank }.thenByDescending { it.points })
                        openFootballHealthy = true
                        openFootballLastSuccess = now
                    }
                }
            } catch (e: Exception) {
                Log.w(tag, "OpenFootball standings fallback failed for $leagueSlug: ${e.message}")
            }
        }

        // 4. Fallback for Middle East / North Africa / TheSportsDB leagues via lookuptable.php
        val tsdbLeagueId = theSportsDbLeagueMap[leagueSlug]
        if (rows.isEmpty() && tsdbLeagueId != null) {
            try {
                val tsBody = fetchTheSportsDbGet("lookuptable.php?l=$tsdbLeagueId")
                if (tsBody != null) {
                    val parsed = parseTheSportsDbStandings(tsBody)
                    if (parsed.isNotEmpty()) {
                        rows = parsed
                        sportsDbHealthy = true
                        sportsDbLastSuccess = now
                    }
                }
            } catch (e: Exception) {
                Log.w(tag, "TheSportsDB standings fallback failed for $leagueSlug ($tsdbLeagueId): ${e.message}")
            }
        }

        rows
    }

    /**
     * Fetches clubs from ALL supported leagues fresh concurrently (caching disabled).
     * Sources: ESPN `/teams` endpoint across leagues + TheSportsDB + OpenLigaDB `bl3` table.
     */
    suspend fun fetchAllLeagueTeams(@Suppress("UNUSED_PARAMETER") forceRefresh: Boolean = true): List<CatalogTeam> = withContext(Dispatchers.IO) {
        val standingsByNorm = java.util.concurrent.ConcurrentHashMap<String, StandingsEntry>()

        val leagueBySlug = supportedLeagues.associateBy { it.slug }
        val allTeams = coroutineScope {
            val espnJobs = supportedLeagues.filter { it.slug !in nonEspnSlugs }.map { league ->
                async {
                    try {
                        val url = "https://site.api.espn.com/apis/site/v2/sports/soccer/${league.slug}/teams?limit=50"
                        val body = executeWithRetry(url, provider = "espn", maxAttempts = 1) ?: return@async emptyList()
                        parseEspnLeagueTeams(body, league, standingsByNorm)
                    } catch (e: Exception) {
                        Log.w(tag, "Failed to fetch teams for ${league.slug}: ${e.message}")
                        emptyList()
                    }
                }
            }
            val tsdbPrioritySlugs = listOf("irn.1", "ksa.1", "irq.1", "uae.1", "egy.1")
            val tsdbJobs = tsdbPrioritySlugs.mapNotNull { slug ->
                val lid = theSportsDbLeagueMap[slug] ?: return@mapNotNull null
                val league = leagueBySlug[slug] ?: return@mapNotNull null
                async {
                    try {
                        val body = fetchTheSportsDbGet("lookup_all_teams.php?id=$lid") ?: return@async emptyList()
                        parseTheSportsDbTeams(body, league, standingsByNorm)
                    } catch (e: Exception) {
                        Log.w(tag, "Failed to fetch TheSportsDB teams for $slug ($lid): ${e.message}")
                        emptyList()
                    }
                }
            }
            val bl3Job = async {
                try {
                    val seasonYear = FreeFootballParsers.currentEuropeanSeasonStartYear()
                    val tBody = executeWithRetry(
                        "https://api.openligadb.de/getbltable/bl3/$seasonYear",
                        provider = "openligadb",
                        maxAttempts = 1
                    ) ?: return@async emptyList()
                    val parsed = FreeFootballParsers.parseOpenLigaTable(tBody)
                    parsed.values.map { row ->
                        CatalogTeam(
                            id = "oldb_t_${row.normalizedName}",
                            name = row.teamName,
                            shortName = row.shortName.ifBlank { row.teamName.take(3).uppercase() },
                            leagueName = "3. Liga",
                            leagueSlug = "ger.3",
                            logoUrl = row.logoUrl,
                            leagueRank = row.rank,
                            played = row.played,
                            wins = row.wins,
                            draws = row.draws,
                            losses = row.losses,
                            goalsFor = row.goalsFor,
                            goalsAgainst = row.goalsAgainst,
                            points = row.points
                        )
                    }
                } catch (e: Exception) {
                    Log.w(tag, "Failed to fetch 3. Liga teams: ${e.message}")
                    emptyList()
                }
            }
            (espnJobs.awaitAll().flatten() + tsdbJobs.awaitAll().flatten() + bl3Job.await())
        }

        // Deduplicate by normalized team name, preferring entries with domestic league & standings stats
        val deduped = allTeams
            .groupBy { FreeFootballParsers.normalizeTeamName(it.name) }
            .values
            .map { group ->
                group.sortedBy {
                    when {
                        it.leagueSlug.startsWith("uefa.") || it.leagueSlug.startsWith("conmebol.") -> 2
                        it.leagueRank != null -> 0
                        else -> 1
                    }
                }.first()
            }
            .sortedBy { it.name.lowercase(Locale.US) }

        deduped
    }

    private fun parseEspnLeagueTeams(
        jsonStr: String,
        league: LeagueInfo,
        standingsByNorm: Map<String, StandingsEntry>
    ): List<CatalogTeam> {
        val root = JSONObject(jsonStr)
        val sports = root.optJSONArray("sports") ?: return emptyList()
        val leaguesArr = sports.optJSONObject(0)?.optJSONArray("leagues") ?: return emptyList()
        val teamsArr = leaguesArr.optJSONObject(0)?.optJSONArray("teams") ?: return emptyList()
        val out = mutableListOf<CatalogTeam>()
        for (i in 0 until teamsArr.length()) {
            val teamObj = teamsArr.optJSONObject(i)?.optJSONObject("team") ?: continue
            val id = teamObj.optString("id").takeIf { it.isNotBlank() } ?: continue
            val name = teamObj.optString("displayName")
                .ifBlank { teamObj.optString("name") }
                .takeIf { it.isNotBlank() } ?: continue
            val shortName = teamObj.optString("abbreviation")
                .ifBlank { teamObj.optString("shortDisplayName") }
                .ifBlank { name.take(3).uppercase() }
            val logos = teamObj.optJSONArray("logos")
            val logoUrl = if (logos != null && logos.length() > 0) {
                logos.optJSONObject(0)?.optString("href")?.takeIf { it.startsWith("http") }
            } else null
            val st = standingsByNorm[FreeFootballParsers.normalizeTeamName(name)]
            out.add(
                CatalogTeam(
                    id = "espn_t_$id",
                    name = name,
                    shortName = shortName,
                    leagueName = league.name,
                    leagueSlug = league.slug,
                    logoUrl = logoUrl ?: st?.logoUrl,
                    leagueRank = st?.rank,
                    played = st?.played,
                    wins = st?.wins,
                    draws = st?.draws,
                    losses = st?.losses,
                    goalsFor = st?.goalsFor,
                    goalsAgainst = st?.goalsAgainst,
                    points = st?.points
                )
            )
        }
        return out
    }

    private fun teamNamesMatch(a: String, b: String): Boolean {
        val na = FreeFootballParsers.normalizeTeamName(a)
        val nb = FreeFootballParsers.normalizeTeamName(b)
        if (na.isBlank() || nb.isBlank()) return false
        return na == nb || (na.length >= 4 && nb.length >= 4 && (na.contains(nb) || nb.contains(na)))
    }

    /**
     * Searches existing fixtures + live future schedules (ESPN team schedules, 45-day scoreboards
     * across shared & continental competitions, and OpenLigaDB) to check if two clubs have an
     * upcoming/live match against each other.
     */
    suspend fun findUpcomingMatchBetween(
        homeName: String,
        awayName: String,
        homeId: String,
        awayId: String,
        homeLeagueSlug: String,
        awayLeagueSlug: String,
        existingFixtures: List<FixtureSummary>
    ): FixtureSummary? = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val cutoff = now - 3 * 3600_000L

        fun matchesPair(f: FixtureSummary): Boolean {
            val hMatch = teamNamesMatch(f.homeTeam.name, homeName) && teamNamesMatch(f.awayTeam.name, awayName)
            val aMatch = teamNamesMatch(f.homeTeam.name, awayName) && teamNamesMatch(f.awayTeam.name, homeName)
            return hMatch || aMatch
        }

        // 1. Check already loaded fixtures first
        existingFixtures
            .filter { matchesPair(it) && (it.status == MatchStatus.LIVE || it.status == MatchStatus.HALFTIME || (it.status == MatchStatus.SCHEDULED && it.kickoffUtc >= cutoff)) }
            .minByOrNull { it.kickoffUtc }
            ?.let { return@withContext it }

        val candidates = java.util.Collections.synchronizedList(mutableListOf<FixtureSummary>())
        val leagueBySlug = supportedLeagues.associateBy { it.slug }

        val dateFmt = SimpleDateFormat("yyyyMMdd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        val startStr = dateFmt.format(now)
        val cal = java.util.Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.add(java.util.Calendar.DAY_OF_YEAR, 45)
        val endStr = dateFmt.format(cal.timeInMillis)

        coroutineScope {
            // 2. Query ESPN team schedule endpoint (covers rest of season!) for both teams
            val teamScheduleTargets = buildList {
                val hNum = homeId.removePrefix("espn_t_").takeIf { homeId.startsWith("espn_t_") && it.all(Char::isDigit) }
                val aNum = awayId.removePrefix("espn_t_").takeIf { awayId.startsWith("espn_t_") && it.all(Char::isDigit) }
                if (hNum != null && homeLeagueSlug.isNotBlank() && homeLeagueSlug !in nonEspnSlugs && homeLeagueSlug != "custom") {
                    add(homeLeagueSlug to hNum)
                }
                if (aNum != null && awayLeagueSlug.isNotBlank() && awayLeagueSlug !in nonEspnSlugs && awayLeagueSlug != "custom") {
                    add(awayLeagueSlug to aNum)
                }
            }.distinct()

            val scheduleJobs = teamScheduleTargets.map { (slug, tid) ->
                async {
                    try {
                        val url = "https://site.api.espn.com/apis/site/v2/sports/soccer/$slug/teams/$tid/schedule?fixture=next"
                        val body = executeWithRetry(url, provider = "espn", maxAttempts = 1)
                        val league = leagueBySlug[slug] ?: LeagueInfo(slug, slug, slug, "", provider = "ESPN")
                        if (body != null) {
                            candidates.addAll(parseEspnScoreboard(body, league))
                        }
                        // Also fetch full season schedule without fixture=next filter
                        val urlAll = "https://site.api.espn.com/apis/site/v2/sports/soccer/$slug/teams/$tid/schedule"
                        val bodyAll = executeWithRetry(urlAll, provider = "espn", maxAttempts = 1)
                        if (bodyAll != null) {
                            candidates.addAll(parseEspnScoreboard(bodyAll, league))
                        }
                    } catch (e: Exception) {
                        Log.w(tag, "Team schedule fetch failed for $slug/$tid: ${e.message}")
                    }
                }
            }

            // 3. Query 45-day ESPN scoreboards for shared league + UEFA + AFC + CAF + Libertadores
            val scoreboardSlugs = buildSet {
                if (homeLeagueSlug.isNotBlank() && homeLeagueSlug !in nonEspnSlugs && homeLeagueSlug != "custom") add(homeLeagueSlug)
                if (awayLeagueSlug.isNotBlank() && awayLeagueSlug !in nonEspnSlugs && awayLeagueSlug != "custom") add(awayLeagueSlug)
                add("uefa.champions")
                add("uefa.europa")
                add("uefa.europa.conf")
                add("afc.champions")
                add("caf.champions")
                add("conmebol.libertadores")
            }
            val scoreboardJobs = scoreboardSlugs.map { slug ->
                async {
                    try {
                        val url = "https://site.api.espn.com/apis/site/v2/sports/soccer/$slug/scoreboard?dates=$startStr-$endStr&limit=100"
                        val body = executeWithRetry(url, provider = "espn", maxAttempts = 1) ?: return@async
                        val league = leagueBySlug[slug] ?: LeagueInfo(slug, slug, slug, "", provider = "ESPN")
                        candidates.addAll(parseEspnScoreboard(body, league))
                    } catch (e: Exception) {
                        Log.w(tag, "Future scoreboard fetch failed for $slug: ${e.message}")
                    }
                }
            }

            // 4. OpenLigaDB check for German clubs
            val germanJobs = if (homeLeagueSlug.startsWith("ger.") || awayLeagueSlug.startsWith("ger.")) {
                val seasonYear = FreeFootballParsers.currentEuropeanSeasonStartYear()
                listOf("bl1" to "Bundesliga", "bl2" to "2. Bundesliga", "bl3" to "3. Liga", "dfb" to "DFB-Pokal").map { (sc, name) ->
                    async {
                        try {
                            val body = executeWithRetry("https://api.openligadb.de/getmatchdata/$sc/$seasonYear", provider = "openligadb", maxAttempts = 1) ?: return@async
                            val slugMapped = when (sc) {
                                "bl1" -> "ger.1"
                                "bl2" -> "ger.2"
                                "bl3" -> "ger.3"
                                else -> "ger.dfb"
                            }
                            candidates.addAll(
                                FreeFootballParsers.parseOpenLigaMatches(
                                    body,
                                    leagueSlug = slugMapped,
                                    leagueName = name,
                                    country = "Germany",
                                    windowStartUtc = cutoff,
                                    windowEndUtc = now + 365L * 24 * 3600_000L
                                )
                            )
                        } catch (e: Exception) {
                            Log.w(tag, "OpenLigaDB future check failed for $sc: ${e.message}")
                        }
                    }
                }
            } else emptyList()

            // 5. TheSportsDB check for Iran, Saudi Arabia, Iraq, UAE, Egypt & mapped leagues
            val tsdbSlugs = buildSet {
                if (theSportsDbLeagueMap.containsKey(homeLeagueSlug)) add(homeLeagueSlug)
                if (theSportsDbLeagueMap.containsKey(awayLeagueSlug)) add(awayLeagueSlug)
            }
            val tsdbJobs = tsdbSlugs.mapNotNull { slug ->
                val lid = theSportsDbLeagueMap[slug] ?: return@mapNotNull null
                async {
                    try {
                        val body = fetchTheSportsDbGet("eventsnextleague.php?id=$lid") ?: return@async
                        candidates.addAll(parseTheSportsDbEvents(body, lid, slug, leagueBySlug[slug]))
                    } catch (e: Exception) {
                        Log.w(tag, "TheSportsDB future check failed for $slug ($lid): ${e.message}")
                    }
                }
            }

            (scheduleJobs + scoreboardJobs + germanJobs + tsdbJobs).awaitAll()
        }

        val matching = candidates
            .filter { matchesPair(it) && (it.status == MatchStatus.LIVE || it.status == MatchStatus.HALFTIME || (it.status == MatchStatus.SCHEDULED && it.kickoffUtc >= cutoff)) }
            .distinctBy { it.id }
            .minByOrNull { it.kickoffUtc }

        matching
    }

    private fun mergeAndDeduplicate(fixtures: List<FixtureSummary>): List<FixtureSummary> {
        val dayFmt = SimpleDateFormat("yyyyMMdd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        val grouped = fixtures.groupBy { f ->
            val h = FreeFootballParsers.normalizeTeamName(f.homeTeam.name)
            val a = FreeFootballParsers.normalizeTeamName(f.awayTeam.name)
            val day = dayFmt.format(f.kickoffUtc)
            "${h}_${a}_$day"
        }
        return grouped.values.map { duplicates ->
            // Prefer ESPN or API-Football / Football-Data first, then OpenLigaDB, then TheSportsDB
            val sorted = duplicates.sortedBy {
                when {
                    it.sourceProvider.contains("ESPN") -> 0
                    it.sourceProvider.contains("API-Football") -> 1
                    it.sourceProvider.contains("Football-Data") -> 2
                    it.sourceProvider.contains("OpenLigaDB") -> 3
                    else -> 4
                }
            }
            val primary = sorted.first()
            val sources = sorted.map { it.sourceProvider }.distinct().joinToString(" + ")
            var merged = primary.copy(sourceProvider = sources)
            for (other in sorted.drop(1)) {
                merged = merged.copy(
                    venue = merged.venue ?: other.venue,
                    homeScore = merged.homeScore ?: other.homeScore,
                    awayScore = merged.awayScore ?: other.awayScore,
                    homeHalfScore = merged.homeHalfScore ?: other.homeHalfScore,
                    awayHalfScore = merged.awayHalfScore ?: other.awayHalfScore,
                    homeBookOdds = merged.homeBookOdds ?: other.homeBookOdds,
                    drawBookOdds = merged.drawBookOdds ?: other.drawBookOdds,
                    awayBookOdds = merged.awayBookOdds ?: other.awayBookOdds,
                    homeTeam = merged.homeTeam.copy(logoUrl = merged.homeTeam.logoUrl ?: other.homeTeam.logoUrl),
                    awayTeam = merged.awayTeam.copy(logoUrl = merged.awayTeam.logoUrl ?: other.awayTeam.logoUrl)
                )
            }
            merged
        }.sortedBy { it.kickoffUtc }
    }

    private fun enrichWithStandings(f: FixtureSummary, table: Map<String, StandingsEntry>): FixtureSummary {
        val hEntry = table[FreeFootballParsers.normalizeTeamName(f.homeTeam.name)]
        val aEntry = table[FreeFootballParsers.normalizeTeamName(f.awayTeam.name)]
        val h = if (hEntry != null) {
            f.homeTeam.copy(
                leagueRank = f.homeTeam.leagueRank ?: hEntry.rank,
                played = f.homeTeam.played ?: hEntry.played,
                wins = f.homeTeam.wins ?: hEntry.wins,
                draws = f.homeTeam.draws ?: hEntry.draws,
                losses = f.homeTeam.losses ?: hEntry.losses,
                goalsFor = f.homeTeam.goalsFor ?: hEntry.goalsFor,
                goalsAgainst = f.homeTeam.goalsAgainst ?: hEntry.goalsAgainst,
                points = f.homeTeam.points ?: hEntry.points
            )
        } else f.homeTeam
        val a = if (aEntry != null) {
            f.awayTeam.copy(
                leagueRank = f.awayTeam.leagueRank ?: aEntry.rank,
                played = f.awayTeam.played ?: aEntry.played,
                wins = f.awayTeam.wins ?: aEntry.wins,
                draws = f.awayTeam.draws ?: aEntry.draws,
                losses = f.awayTeam.losses ?: aEntry.losses,
                goalsFor = f.awayTeam.goalsFor ?: aEntry.goalsFor,
                goalsAgainst = f.awayTeam.goalsAgainst ?: aEntry.goalsAgainst,
                points = f.awayTeam.points ?: aEntry.points
            )
        } else f.awayTeam
        return f.copy(homeTeam = h, awayTeam = a)
    }

    suspend fun fetchLatestNews(leagueSlugs: List<String> = listOf("eng.1", "esp.1", "uefa.champions", "ita.1")): List<NewsArticle> =
        withContext(Dispatchers.IO) {
            val articles = coroutineScope {
                leagueSlugs.take(3).map { slug ->
                    async {
                        try {
                            val url = "https://site.api.espn.com/apis/site/v2/sports/soccer/$slug/news?limit=6"
                            val body = executeWithRetry(url, provider = "espn", maxAttempts = 1) ?: return@async emptyList()
                            val root = JSONObject(body)
                            val arr = root.optJSONArray("articles") ?: return@async emptyList()
                            buildList {
                                for (i in 0 until arr.length()) {
                                    val obj = arr.optJSONObject(i) ?: continue
                                    val title = obj.optString("headline").takeIf { it.isNotBlank() } ?: continue
                                    val desc = obj.optString("description").ifBlank { obj.optString("story") }
                                    val links = obj.optJSONObject("links")?.optJSONObject("web")?.optString("href").orEmpty()
                                    val published = parseIsoUtc(obj.optString("published"))
                                    val id = "espn_news_${obj.optString("id", title.hashCode().toString())}"
                                    add(
                                        NewsArticle(
                                            id = id,
                                            title = title,
                                            summary = desc,
                                            sourceName = "ESPN Football",
                                            sourceUrl = links,
                                            publishedAtUtc = published,
                                            isVerifiedSource = true,
                                            category = slug.uppercase()
                                        )
                                    )
                                }
                            }
                        } catch (e: Exception) {
                            Log.w(tag, "News fetch failed for $slug: ${e.message}")
                            emptyList()
                        }
                    }
                }.awaitAll().flatten()
            }
            articles.distinctBy { it.id }.sortedByDescending { it.publishedAtUtc }.take(20)
        }

    private suspend fun fetchFootballDataMatches(dateFrom: String, dateTo: String): List<FixtureSummary> {
        val key = BuildConfig.FOOTBALL_DATA_API_KEY
        if (key.isBlank()) return emptyList()
        footballDataRequests.incrementAndGet()
        val req = Request.Builder()
            .url("https://api.football-data.org/v4/matches?dateFrom=$dateFrom&dateTo=$dateTo")
            .header("X-Auth-Token", key)
            .header("Cache-Control", "no-cache, no-store, max-age=0, must-revalidate")
            .header("Pragma", "no-cache")
            .build()
        val resp = client.newCall(req).execute()
        if (!resp.isSuccessful) {
            resp.close()
            throw IOException("Football-Data HTTP ${resp.code}")
        }
        val body = resp.body?.string().orEmpty()
        resp.close()
        footballDataHealthy = true
        footballDataLastSuccess = System.currentTimeMillis()
        val root = JSONObject(body)
        val matches = root.optJSONArray("matches") ?: return emptyList()
        val list = mutableListOf<FixtureSummary>()
        for (i in 0 until matches.length()) {
            val m = matches.optJSONObject(i) ?: continue
            val id = "fd_${m.optLong("id")}"
            val comp = m.optJSONObject("competition")
            val home = m.optJSONObject("homeTeam") ?: continue
            val away = m.optJSONObject("awayTeam") ?: continue
            val score = m.optJSONObject("score")?.optJSONObject("fullTime")
            val statusStr = m.optString("status")
            val status = when (statusStr) {
                "IN_PLAY", "LIVE" -> MatchStatus.LIVE
                "PAUSED" -> MatchStatus.HALFTIME
                "FINISHED" -> MatchStatus.FINISHED
                "POSTPONED" -> MatchStatus.POSTPONED
                "CANCELLED" -> MatchStatus.CANCELLED
                else -> MatchStatus.SCHEDULED
            }
            list.add(
                FixtureSummary(
                    id = id,
                    leagueId = comp?.optString("code", "fd") ?: "fd",
                    leagueSlug = comp?.optString("code", "fd") ?: "fd",
                    leagueName = comp?.optString("name", "Football") ?: "Football",
                    country = m.optJSONObject("area")?.optString("name", "International") ?: "International",
                    homeTeam = TeamInfo(
                        id = "fd_t_${home.optLong("id")}",
                        name = home.optString("name"),
                        shortName = home.optString("tla").ifBlank { home.optString("shortName").take(3).uppercase() },
                        logoUrl = home.optString("crest").takeIf { it.isNotBlank() }
                    ),
                    awayTeam = TeamInfo(
                        id = "fd_t_${away.optLong("id")}",
                        name = away.optString("name"),
                        shortName = away.optString("tla").ifBlank { away.optString("shortName").take(3).uppercase() },
                        logoUrl = away.optString("crest").takeIf { it.isNotBlank() }
                    ),
                    kickoffUtc = parseIsoUtc(m.optString("utcDate")),
                    status = status,
                    homeScore = if (score != null && !score.isNull("home")) score.optInt("home") else null,
                    awayScore = if (score != null && !score.isNull("away")) score.optInt("away") else null,
                    sourceProvider = "Football-Data.org",
                    lastUpdatedUtc = System.currentTimeMillis()
                )
            )
        }
        return list
    }

    private fun executeApiFootballGet(pathAndQuery: String): String {
        val key = BuildConfig.API_FOOTBALL_KEY
        if (key.isBlank() || key.startsWith("MY_")) {
            throw IOException("API-Football key not configured")
        }
        apiFootballRequests.incrementAndGet()
        val req = Request.Builder()
            .url("https://v3.football.api-sports.io/$pathAndQuery")
            .header("x-apisports-key", key)
            .header("User-Agent", "GoalBinAI/1.0 (Android Analytics)")
            .header("Cache-Control", "no-cache, no-store, max-age=0, must-revalidate")
            .header("Pragma", "no-cache")
            .build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IOException("API-Football HTTP ${resp.code}")
            }
            val root = JSONObject(body)
            val errorsObj = root.optJSONObject("errors")
            if (errorsObj != null && errorsObj.length() > 0) {
                val firstKey = errorsObj.keys().next()
                throw IOException("API-Football error: ${errorsObj.optString(firstKey)}")
            }
            apiFootballHealthy = true
            apiFootballLastSuccess = System.currentTimeMillis()
            apiFootballLastError = null
            return body
        }
    }

    private fun fetchApiFootballFixtures(dates: List<String>): List<FixtureSummary> {
        val results = mutableListOf<FixtureSummary>()
        for (dateStr in dates.distinct()) {
            val body = runCatching { executeApiFootballGet("fixtures?date=$dateStr") }.getOrNull()
            if (body != null) {
                results.addAll(ApiFootballParser.parseFixtures(body))
            }
        }
        return results
    }

    private fun fetchApiFootballFixtureDetail(fixtureId: String, homeTeamId: String): FixtureDetailPayload {
        val statsBody = runCatching { executeApiFootballGet("fixtures/statistics?fixture=$fixtureId") }.getOrNull()
        val eventsBody = runCatching { executeApiFootballGet("fixtures/events?fixture=$fixtureId") }.getOrNull()
        val lineupsBody = runCatching { executeApiFootballGet("fixtures/lineups?fixture=$fixtureId") }.getOrNull()

        val (homeStats, awayStats) = if (statsBody != null) {
            ApiFootballParser.parseStatistics(statsBody, homeTeamId)
        } else null to null
        val events = if (eventsBody != null) {
            ApiFootballParser.parseEvents(eventsBody, homeTeamId)
        } else emptyList()
        val lineup = if (lineupsBody != null) {
            ApiFootballParser.parseLineups(lineupsBody, homeTeamId)
        } else null
        return FixtureDetailPayload(homeStats, awayStats, events, lineup, null)
    }

    private suspend fun fetchTheSportsDbGet(pathAndQuery: String): String? {
        return runCatching {
            executeWithRetry(
                "https://www.thesportsdb.com/api/v1/json/123/$pathAndQuery",
                provider = "thesportsdb",
                maxAttempts = 1
            )
        }.getOrNull() ?: runCatching {
            executeWithRetry(
                "https://www.thesportsdb.com/api/v1/json/3/$pathAndQuery",
                provider = "thesportsdb",
                maxAttempts = 1
            )
        }.getOrNull()
    }

    private fun parseTheSportsDbEvents(
        body: String,
        lid: String,
        canonicalSlug: String,
        leagueInfo: LeagueInfo?
    ): List<FixtureSummary> {
        val events = JSONObject(body).optJSONArray("events") ?: return emptyList()
        return buildList {
            for (i in 0 until events.length()) {
                val e = events.optJSONObject(i) ?: continue
                val homeName = e.optString("strHomeTeam").takeIf { it.isNotBlank() } ?: continue
                val awayName = e.optString("strAwayTeam").takeIf { it.isNotBlank() } ?: continue
                val timePart = e.optString("strTime").takeIf { it.isNotBlank() } ?: "15:00:00"
                val dateUtc = parseIsoUtc("${e.optString("dateEvent")}T${timePart}Z")
                val hScore = e.optString("intHomeScore").toIntOrNull()
                val aScore = e.optString("intAwayScore").toIntOrNull()
                val homeBadge = e.optString("strHomeTeamBadge").takeIf { it.startsWith("https://") }
                val awayBadge = e.optString("strAwayTeamBadge").takeIf { it.startsWith("https://") }
                add(
                    FixtureSummary(
                        id = "tsdb_${e.optString("idEvent")}",
                        leagueId = canonicalSlug,
                        leagueSlug = canonicalSlug,
                        leagueName = leagueInfo?.name ?: e.optString("strLeague", "Football"),
                        country = leagueInfo?.country ?: e.optString("strCountry", "International"),
                        homeTeam = TeamInfo(
                            id = "tsdb_t_${e.optString("idHomeTeam")}",
                            name = homeName,
                            shortName = homeName.take(3).uppercase(),
                            logoUrl = homeBadge
                        ),
                        awayTeam = TeamInfo(
                            id = "tsdb_t_${e.optString("idAwayTeam")}",
                            name = awayName,
                            shortName = awayName.take(3).uppercase(),
                            logoUrl = awayBadge
                        ),
                        kickoffUtc = dateUtc,
                        status = if (hScore != null && aScore != null) MatchStatus.FINISHED else MatchStatus.SCHEDULED,
                        homeScore = hScore,
                        awayScore = aScore,
                        venue = e.optString("strVenue").takeIf { it.isNotBlank() },
                        sourceProvider = "TheSportsDB",
                        lastUpdatedUtc = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    private fun parseTheSportsDbTeams(
        body: String,
        league: LeagueInfo,
        standingsByNorm: Map<String, StandingsEntry>
    ): List<CatalogTeam> {
        val teamsArr = JSONObject(body).optJSONArray("teams") ?: return emptyList()
        return buildList {
            for (i in 0 until teamsArr.length()) {
                val t = teamsArr.optJSONObject(i) ?: continue
                val id = t.optString("idTeam").takeIf { it.isNotBlank() } ?: continue
                val name = t.optString("strTeam").takeIf { it.isNotBlank() } ?: continue
                val shortName = t.optString("strTeamShort")
                    .ifBlank { name.take(3).uppercase() }
                val badge = t.optString("strBadge")
                    .ifBlank { t.optString("strTeamBadge") }
                    .takeIf { it.startsWith("http") }
                val st = standingsByNorm[FreeFootballParsers.normalizeTeamName(name)]
                add(
                    CatalogTeam(
                        id = "tsdb_t_$id",
                        name = name,
                        shortName = shortName,
                        leagueName = league.name,
                        leagueSlug = league.slug,
                        logoUrl = badge ?: st?.logoUrl,
                        leagueRank = st?.rank,
                        played = st?.played,
                        wins = st?.wins,
                        draws = st?.draws,
                        losses = st?.losses,
                        goalsFor = st?.goalsFor,
                        goalsAgainst = st?.goalsAgainst,
                        points = st?.points
                    )
                )
            }
        }
    }

    private fun parseTheSportsDbStandings(body: String): List<StandingsEntry> {
        val tableArr = JSONObject(body).optJSONArray("table") ?: return emptyList()
        return buildList {
            for (i in 0 until tableArr.length()) {
                val row = tableArr.optJSONObject(i) ?: continue
                val teamName = row.optString("strTeam").takeIf { it.isNotBlank() } ?: continue
                val badge = row.optString("strBadge")
                    .ifBlank { row.optString("strTeamBadge") }
                    .takeIf { it.startsWith("http") }
                val rank = row.optString("intRank").toIntOrNull() ?: (i + 1)
                val played = row.optString("intPlayed").toIntOrNull() ?: 0
                val wins = row.optString("intWin").toIntOrNull() ?: 0
                val draws = row.optString("intDraw").toIntOrNull() ?: 0
                val losses = row.optString("intLoss").toIntOrNull() ?: 0
                val gf = row.optString("intGoalsFor").toIntOrNull() ?: 0
                val ga = row.optString("intGoalsAgainst").toIntOrNull() ?: 0
                val pts = row.optString("intPoints").toIntOrNull() ?: (wins * 3 + draws)
                add(
                    StandingsEntry(
                        normalizedName = FreeFootballParsers.normalizeTeamName(teamName),
                        teamName = teamName,
                        shortName = teamName.take(3).uppercase(),
                        logoUrl = badge,
                        rank = rank,
                        played = played,
                        wins = wins,
                        draws = draws,
                        losses = losses,
                        goalsFor = gf,
                        goalsAgainst = ga,
                        points = pts,
                        note = row.optString("strDescription").takeIf { it.isNotBlank() }
                    )
                )
            }
        }.sortedWith(compareBy<StandingsEntry> { it.rank }.thenByDescending { it.points })
    }

    private suspend fun fetchTheSportsDbUpcoming(): List<FixtureSummary> = coroutineScope {
        val leagueBySlug = supportedLeagues.associateBy { it.slug }
        theSportsDbLeagueMap.entries.map { (canonicalSlug, lid) ->
            async {
                val body = fetchTheSportsDbGet("eventsnextleague.php?id=$lid") ?: return@async emptyList()
                parseTheSportsDbEvents(body, lid, canonicalSlug, leagueBySlug[canonicalSlug])
            }
        }.awaitAll().flatten()
    }

    private suspend fun fetchTheSportsDbByDates(dates: List<String>): List<FixtureSummary> = coroutineScope {
        val leagueBySlug = supportedLeagues.associateBy { it.slug }
        val slugByTsdbId = theSportsDbLeagueMap.entries.associate { (slug, id) -> id to slug }
        dates.distinct().map { d ->
            async {
                val body = fetchTheSportsDbGet("eventsday.php?d=$d&s=Soccer") ?: return@async emptyList()
                val events = JSONObject(body).optJSONArray("events") ?: return@async emptyList()
                buildList {
                    for (i in 0 until events.length()) {
                        val e = events.optJSONObject(i) ?: continue
                        val homeName = e.optString("strHomeTeam").takeIf { it.isNotBlank() } ?: continue
                        val awayName = e.optString("strAwayTeam").takeIf { it.isNotBlank() } ?: continue
                        val lid = e.optString("idLeague")
                        val canonicalSlug = slugByTsdbId[lid] ?: "tsdb_${lid.ifBlank { e.optString("strLeague").lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_") }}"
                        val leagueInfo = leagueBySlug[canonicalSlug]
                        val timePart = e.optString("strTime").takeIf { it.isNotBlank() && it != "00:00:00" } ?: "15:00:00"
                        val dateUtc = parseIsoUtc("${e.optString("dateEvent")}T${timePart}Z")
                        val hScore = e.optString("intHomeScore").toIntOrNull()
                        val aScore = e.optString("intAwayScore").toIntOrNull()
                        val homeBadge = e.optString("strHomeTeamBadge").takeIf { it.startsWith("https://") }
                        val awayBadge = e.optString("strAwayTeamBadge").takeIf { it.startsWith("https://") }
                        add(
                            FixtureSummary(
                                id = "tsdb_${e.optString("idEvent")}",
                                leagueId = canonicalSlug,
                                leagueSlug = canonicalSlug,
                                leagueName = leagueInfo?.name ?: e.optString("strLeague", "Football"),
                                country = leagueInfo?.country ?: e.optString("strCountry", "International"),
                                homeTeam = TeamInfo(
                                    id = "tsdb_t_${e.optString("idHomeTeam")}",
                                    name = homeName,
                                    shortName = homeName.take(3).uppercase(),
                                    logoUrl = homeBadge
                                ),
                                awayTeam = TeamInfo(
                                    id = "tsdb_t_${e.optString("idAwayTeam")}",
                                    name = awayName,
                                    shortName = awayName.take(3).uppercase(),
                                    logoUrl = awayBadge
                                ),
                                kickoffUtc = dateUtc,
                                status = if (hScore != null && aScore != null) MatchStatus.FINISHED else MatchStatus.SCHEDULED,
                                homeScore = hScore,
                                awayScore = aScore,
                                venue = e.optString("strVenue").takeIf { it.isNotBlank() },
                                sourceProvider = "TheSportsDB",
                                lastUpdatedUtc = System.currentTimeMillis()
                            )
                        )
                    }
                }
            }
        }.awaitAll().flatten()
    }

    private suspend fun executeWithRetry(url: String, provider: String, maxAttempts: Int = 2): String? {
        var backoffMs = 500L
        repeat(maxAttempts) { attempt ->
            try {
                when (provider) {
                    "espn" -> espnRequests.incrementAndGet()
                    "openligadb" -> openLigaRequests.incrementAndGet()
                    "thesportsdb" -> sportsDbRequests.incrementAndGet()
                    "openfootball" -> openFootballRequests.incrementAndGet()
                    "api_football" -> apiFootballRequests.incrementAndGet()
                }
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "GoalBinAI/1.0 (Android Analytics)")
                    .header("Cache-Control", "no-cache, no-store, max-age=0, must-revalidate")
                    .header("Pragma", "no-cache")
                    .build()
                client.newCall(request).execute().use { response ->
                    when {
                        response.isSuccessful -> return response.body?.string()
                        response.code == 429 -> {
                            Log.w(tag, "HTTP 429 rate limit on $provider — backing off ${backoffMs * 2}ms")
                            delay(backoffMs * 2)
                        }
                        response.code in 500..599 -> {
                            delay(backoffMs)
                        }
                        else -> return null
                    }
                }
            } catch (e: IOException) {
                if (attempt == maxAttempts - 1) throw e
                delay(backoffMs)
            }
            backoffMs *= 2
        }
        return null
    }

    private suspend fun executeGetWithHeaders(
        url: String,
        provider: String,
        headers: Map<String, String>
    ): String? {
        if (headers.isEmpty()) return executeWithRetry(url, provider, maxAttempts = 1)
        when (provider) {
            "football_data" -> footballDataRequests.incrementAndGet()
            "api_football" -> apiFootballRequests.incrementAndGet()
            "thesportsdb" -> sportsDbRequests.incrementAndGet()
            "openligadb" -> openLigaRequests.incrementAndGet()
            else -> espnRequests.incrementAndGet()
        }
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", "GoalBinAI/1.0 (Android Analytics)")
            .header("Cache-Control", "no-cache, no-store, max-age=0, must-revalidate")
            .header("Pragma", "no-cache")
        headers.forEach { (k, v) -> builder.header(k, v) }
        return runCatching {
            client.newCall(builder.build()).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string() else null
            }
        }.getOrNull()
    }

    private val competitionDiscovery by lazy {
        GlobalCompetitionDiscovery(
            executeGet = ::executeGetWithHeaders,
            supportedEspnLeagues = supportedLeagues,
            apiFootballKeyProvider = { if (isApiFootballConfigured()) BuildConfig.API_FOOTBALL_KEY else null },
            footballDataKeyProvider = { if (isFootballDataConfigured()) BuildConfig.FOOTBALL_DATA_API_KEY else null }
        )
    }

    suspend fun discoverGlobalCompetitions(
        existingCompetitions: List<CompetitionRecord>,
        liveFixtures: List<FixtureSummary>
    ): List<CompetitionRecord> = competitionDiscovery.discoverAll(existingCompetitions, liveFixtures)

    private fun parseEspnScoreboard(jsonStr: String, league: LeagueInfo): List<FixtureSummary> {
        val root = JSONObject(jsonStr)
        val events = root.optJSONArray("events") ?: return emptyList()
        val now = System.currentTimeMillis()
        val out = mutableListOf<FixtureSummary>()
        for (i in 0 until events.length()) {
            val ev = events.optJSONObject(i) ?: continue
            val eventId = ev.optString("id").takeIf { it.isNotBlank() } ?: continue
            val comp = ev.optJSONArray("competitions")?.optJSONObject(0) ?: continue
            val competitors = comp.optJSONArray("competitors") ?: continue
            if (competitors.length() < 2) continue

            var homeObj: JSONObject? = null
            var awayObj: JSONObject? = null
            for (c in 0 until competitors.length()) {
                val item = competitors.optJSONObject(c) ?: continue
                if (item.optString("homeAway") == "home") homeObj = item else awayObj = item
            }
            val h = homeObj ?: competitors.optJSONObject(0) ?: continue
            val a = awayObj ?: competitors.optJSONObject(1) ?: continue

            val statusObj = ev.optJSONObject("status")
            val state = statusObj?.optJSONObject("type")?.optString("state").orEmpty()
            val detail = statusObj?.optJSONObject("type")?.optString("shortDetail").orEmpty()
            val status = when {
                detail.contains("HT", ignoreCase = true) -> MatchStatus.HALFTIME
                detail.contains("Postponed", ignoreCase = true) -> MatchStatus.POSTPONED
                detail.contains("Cancel", ignoreCase = true) -> MatchStatus.CANCELLED
                state == "in" -> MatchStatus.LIVE
                state == "post" -> MatchStatus.FINISHED
                else -> MatchStatus.SCHEDULED
            }

            // Parse REAL bookmaker odds ONLY if returned by ESPN competition object
            var homeOdds: Double? = null
            var drawOdds: Double? = null
            var awayOdds: Double? = null
            var over25Odds: Double? = null
            var under25Odds: Double? = null
            val oddsArr = comp.optJSONArray("odds")
            if (oddsArr != null && oddsArr.length() > 0) {
                val o = oddsArr.optJSONObject(0)
                if (o != null) {
                    val ml = o.optJSONObject("moneyline")
                    if (ml != null) {
                        homeOdds = americanToDecimal(ml.optJSONObject("home")?.optJSONObject("close")?.optString("odds"))
                        drawOdds = americanToDecimal(ml.optJSONObject("draw")?.optJSONObject("close")?.optString("odds"))
                        awayOdds = americanToDecimal(ml.optJSONObject("away")?.optJSONObject("close")?.optString("odds"))
                    }
                    if (homeOdds == null) {
                        homeOdds = americanToDecimal(o.optJSONObject("homeTeamOdds")?.optString("moneyLine"))
                    }
                    if (awayOdds == null) {
                        awayOdds = americanToDecimal(o.optJSONObject("awayTeamOdds")?.optString("moneyLine"))
                    }
                    if (drawOdds == null) {
                        drawOdds = americanToDecimal(o.optString("drawOdds"))
                    }
                    val total = o.optDouble("overUnder", Double.NaN)
                    if (!total.isNaN() && total in 2.25..2.75) {
                        over25Odds = americanToDecimal(o.optString("overOdds"))
                        under25Odds = americanToDecimal(o.optString("underOdds"))
                    }
                }
            }

            val hTeam = parseEspnTeam(h)
            val aTeam = parseEspnTeam(a)
            val hScore = h.optString("score").toIntOrNull()
            val aScore = a.optString("score").toIntOrNull()
            val venue = comp.optJSONObject("venue")?.optString("fullName")?.takeIf { it.isNotBlank() }

            out.add(
                FixtureSummary(
                    id = "espn_$eventId",
                    leagueId = league.id,
                    leagueSlug = league.slug,
                    leagueName = league.name,
                    country = league.country,
                    homeTeam = hTeam,
                    awayTeam = aTeam,
                    kickoffUtc = parseIsoUtc(ev.optString("date")),
                    status = status,
                    clockDisplay = detail.takeIf { it.isNotBlank() && status != MatchStatus.SCHEDULED },
                    homeScore = if (status == MatchStatus.SCHEDULED) null else hScore,
                    awayScore = if (status == MatchStatus.SCHEDULED) null else aScore,
                    venue = venue,
                    homeBookOdds = homeOdds,
                    drawBookOdds = drawOdds,
                    awayBookOdds = awayOdds,
                    over25BookOdds = over25Odds,
                    under25BookOdds = under25Odds,
                    sourceProvider = "ESPN Public",
                    lastUpdatedUtc = now
                )
            )
        }
        return out
    }

    private fun parseEspnTeam(compObj: JSONObject): TeamInfo {
        val teamObj = compObj.optJSONObject("team") ?: JSONObject()
        val form = compObj.optString("form").takeIf { it.isNotBlank() }
        val records = compObj.optJSONArray("records")
        var played: Int? = null
        var wins: Int? = null
        var draws: Int? = null
        var losses: Int? = null
        var points: Int? = null
        if (records != null && records.length() > 0) {
            val summary = records.optJSONObject(0)?.optString("summary").orEmpty()
            val parts = summary.split("-").mapNotNull { it.trim().toIntOrNull() }
            if (parts.size >= 3) {
                wins = parts[0]
                draws = parts[1]
                losses = parts[2]
                played = wins + draws + losses
                points = wins * 3 + draws
            }
        }
        val name = teamObj.optString("displayName", teamObj.optString("name", "Team"))
        val short = teamObj.optString("abbreviation").ifBlank { name.take(3).uppercase() }
        return TeamInfo(
            id = "espn_t_${teamObj.optString("id", name.hashCode().toString())}",
            name = name,
            shortName = short,
            logoUrl = teamObj.optString("logo").takeIf { it.isNotBlank() },
            form = form,
            played = played,
            wins = wins,
            draws = draws,
            losses = losses,
            points = points
        )
    }

    private fun parseEspnSummary(jsonStr: String, homeTeamId: String): FixtureDetailPayload {
        val root = JSONObject(jsonStr)
        // Parse Box Score Team Stats
        var homeStats: TeamMatchStats? = null
        var awayStats: TeamMatchStats? = null
        val teamsArr = root.optJSONObject("boxscore")?.optJSONArray("teams")
        if (teamsArr != null) {
            for (i in 0 until teamsArr.length()) {
                val t = teamsArr.optJSONObject(i) ?: continue
                val tid = t.optJSONObject("team")?.optString("id").orEmpty()
                val statsArr = t.optJSONArray("statistics") ?: continue
                val stats = parseEspnStats(statsArr)
                if (tid == homeTeamId || (i == 0 && homeStats == null)) {
                    homeStats = stats
                } else {
                    awayStats = stats
                }
            }
        }

        // Parse Match Events
        val eventsList = mutableListOf<MatchEventItem>()
        val keyEvents = root.optJSONArray("keyEvents")
        if (keyEvents != null) {
            for (i in 0 until keyEvents.length()) {
                val ev = keyEvents.optJSONObject(i) ?: continue
                val typeText = ev.optJSONObject("type")?.optString("text").orEmpty()
                val mappedType = when {
                    typeText.contains("Goal", ignoreCase = true) -> "GOAL"
                    typeText.contains("Yellow", ignoreCase = true) -> "YELLOW_CARD"
                    typeText.contains("Red", ignoreCase = true) -> "RED_CARD"
                    typeText.contains("Sub", ignoreCase = true) -> "SUBSTITUTION"
                    else -> continue
                }
                val tid = ev.optJSONObject("team")?.optString("id").orEmpty()
                val side = if (tid == homeTeamId) "HOME" else "AWAY"
                val clock = ev.optJSONObject("clock")?.optString("displayValue").orEmpty()
                val text = ev.optString("text")
                eventsList.add(
                    MatchEventItem(
                        minute = clock.ifBlank { "—" },
                        type = mappedType,
                        teamSide = side,
                        playerName = text.take(48),
                        detail = typeText
                    )
                )
            }
        }

        // Parse Lineups
        var lineup: MatchLineup? = null
        val rosters = root.optJSONArray("rosters")
        if (rosters != null && rosters.length() >= 2) {
            var hForm: String? = null; var aForm: String? = null
            val hPlayers = mutableListOf<LineupPlayer>()
            val aPlayers = mutableListOf<LineupPlayer>()
            for (i in 0 until rosters.length()) {
                val r = rosters.optJSONObject(i) ?: continue
                val isHome = r.optString("homeAway") == "home" || (r.optJSONObject("team")?.optString("id") == homeTeamId)
                val form = r.optString("formation").takeIf { it.isNotBlank() }
                if (isHome) hForm = form else aForm = form
                val rosterArr = r.optJSONArray("roster") ?: continue
                for (j in 0 until rosterArr.length()) {
                    val p = rosterArr.optJSONObject(j) ?: continue
                    val athlete = p.optJSONObject("athlete") ?: continue
                    val lp = LineupPlayer(
                        name = athlete.optString("displayName"),
                        number = p.optString("jersey").takeIf { it.isNotBlank() },
                        position = p.optJSONObject("position")?.optString("abbreviation"),
                        isStarter = p.optBoolean("starter", j < 11)
                    )
                    if (isHome) hPlayers.add(lp) else aPlayers.add(lp)
                }
            }
            if (hPlayers.isNotEmpty() || aPlayers.isNotEmpty()) {
                lineup = MatchLineup(hForm, aForm, isOfficial = true, homePlayers = hPlayers, awayPlayers = aPlayers)
            }
        }

        // H2H summary if present
        var h2hSummary: String? = null
        val h2hArr = root.optJSONArray("headToHeadGames")
        if (h2hArr != null && h2hArr.length() > 0) {
            val games = h2hArr.optJSONObject(0)?.optJSONArray("events")
            if (games != null && games.length() > 0) {
                h2hSummary = "${games.length()} recent direct encounters returned by ESPN."
            }
        }

        return FixtureDetailPayload(homeStats, awayStats, eventsList, lineup, h2hSummary)
    }

    private fun parseEspnStats(arr: JSONArray): TeamMatchStats {
        val map = mutableMapOf<String, String>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            map[item.optString("name")] = item.optString("displayValue")
        }
        return TeamMatchStats(
            possession = map["possessionPct"]?.replace("%", "")?.toDoubleOrNull(),
            shots = map["totalShots"]?.toIntOrNull(),
            shotsOnTarget = map["shotsOnTarget"]?.toIntOrNull(),
            corners = map["wonCorners"]?.toIntOrNull(),
            yellowCards = map["yellowCards"]?.toIntOrNull(),
            redCards = map["redCards"]?.toIntOrNull(),
            fouls = map["foulsCommitted"]?.toIntOrNull(),
            offsides = map["offsides"]?.toIntOrNull(),
            passAccuracy = map["passPct"]?.replace("%", "")?.toDoubleOrNull(),
            xg = map["expectedGoals"]?.toDoubleOrNull(),
            xgIsModeled = map["expectedGoals"] == null
        )
    }

    fun americanToDecimal(raw: String?): Double? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trim().uppercase()
        if (cleaned == "EVEN" || cleaned == "EV") return 2.0
        val value = cleaned.toDoubleOrNull() ?: return null
        return when {
            value >= 100.0 -> (1.0 + value / 100.0).coerceIn(1.02, 50.0)
            value <= -100.0 -> (1.0 + 100.0 / kotlin.math.abs(value)).coerceIn(1.02, 50.0)
            value in 1.02..50.0 -> value
            else -> null
        }
    }

    private fun parseIsoUtc(raw: String?): Long {
        if (raw.isNullOrBlank()) return System.currentTimeMillis()
        val formats = listOf(
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'"
        )
        for (f in formats) {
            try {
                val sdf = SimpleDateFormat(f, Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
                sdf.parse(raw)?.let { return it.time }
            } catch (_: Exception) {
            }
        }
        return System.currentTimeMillis()
    }
}
