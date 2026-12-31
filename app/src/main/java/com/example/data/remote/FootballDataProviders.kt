package com.example.data.remote

import android.util.Log
import com.example.BuildConfig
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

/**
 * Multi-provider football data manager supporting:
 * 1. ESPN Public Soccer API (primary free unauthenticated global feed — fixtures, live scores, events, stats, news)
 * 2. TheSportsDB Public Free API (fallback metadata & events)
 * 3. Football-Data.org v4 (optional, activated when FOOTBALL_DATA_API_KEY secret is set)
 * 4. API-Football / API-Sports v3 (optional, activated when API_FOOTBALL_KEY secret is set)
 *
 * Implements exponential backoff retries, HTTP 429 rate-limit detection, provider health tracking, and failover.
 */
class FootballApiManager(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
) {
    private val tag = "FootballApiManager"

    val supportedLeagues: List<LeagueInfo> = listOf(
        LeagueInfo("eng.1", "eng.1", "Premier League", "England", provider = "ESPN"),
        LeagueInfo("esp.1", "esp.1", "La Liga", "Spain", provider = "ESPN"),
        LeagueInfo("ita.1", "ita.1", "Serie A", "Italy", provider = "ESPN"),
        LeagueInfo("ger.1", "ger.1", "Bundesliga", "Germany", provider = "ESPN"),
        LeagueInfo("fra.1", "fra.1", "Ligue 1", "France", provider = "ESPN"),
        LeagueInfo("uefa.champions", "uefa.champions", "UEFA Champions League", "Europe", provider = "ESPN"),
        LeagueInfo("uefa.europa", "uefa.europa", "UEFA Europa League", "Europe", provider = "ESPN"),
        LeagueInfo("ned.1", "ned.1", "Eredivisie", "Netherlands", provider = "ESPN"),
        LeagueInfo("por.1", "por.1", "Primeira Liga", "Portugal", provider = "ESPN"),
        LeagueInfo("tur.1", "tur.1", "Süper Lig", "Turkey", provider = "ESPN"),
        LeagueInfo("eng.2", "eng.2", "Championship", "England", provider = "ESPN"),
        LeagueInfo("usa.1", "usa.1", "MLS", "USA", provider = "ESPN"),
        LeagueInfo("bra.1", "bra.1", "Brasileirão Série A", "Brazil", provider = "ESPN"),
        LeagueInfo("mex.1", "mex.1", "Liga MX", "Mexico", provider = "ESPN"),
        LeagueInfo("sau.1", "sau.1", "Saudi Pro League", "Saudi Arabia", provider = "ESPN"),
        LeagueInfo("arg.1", "arg.1", "Liga Profesional", "Argentina", provider = "ESPN"),
        LeagueInfo("sco.1", "sco.1", "Scottish Premiership", "Scotland", provider = "ESPN"),
        LeagueInfo("bel.1", "bel.1", "Belgian Pro League", "Belgium", provider = "ESPN"),
        LeagueInfo("jpn.1", "jpn.1", "J1 League", "Japan", provider = "ESPN"),
        LeagueInfo("conmebol.libertadores", "conmebol.libertadores", "Copa Libertadores", "South America", provider = "ESPN")
    )

    private val espnRequests = AtomicInteger(0)
    private val sportsDbRequests = AtomicInteger(0)
    private val footballDataRequests = AtomicInteger(0)
    private val apiFootballRequests = AtomicInteger(0)

    @Volatile private var espnHealthy = true
    @Volatile private var espnLastSuccess: Long? = null
    @Volatile private var espnLastError: String? = null

    @Volatile private var sportsDbHealthy = true
    @Volatile private var sportsDbLastSuccess: Long? = null
    @Volatile private var sportsDbLastError: String? = null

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
            capabilities = listOf("Global Fixtures", "Live Scores", "Match Events", "Box Stats", "Lineups", "News")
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
            capabilities = listOf("Fallback Fixtures", "Team Metadata", "Venues")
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
     * Fetches global live, today's, and upcoming fixtures from ESPN Public Soccer API across active leagues.
     * Falls back to Football-Data.org / TheSportsDB on error.
     */
    suspend fun fetchFixturesForLeagues(slugs: List<String> = supportedLeagues.take(12).map { it.slug }): List<FixtureSummary> =
        withContext(Dispatchers.IO) {
            val allFixtures = mutableListOf<FixtureSummary>()
            val dateStr = SimpleDateFormat("yyyyMMdd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }.format(System.currentTimeMillis())

            // Next 3 days window for upcoming matches too
            val cal = java.util.Calendar.getInstance(TimeZone.getTimeZone("UTC"))
            cal.add(java.util.Calendar.DAY_OF_YEAR, 3)
            val endDateStr = SimpleDateFormat("yyyyMMdd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }.format(cal.timeInMillis)

            val leagueBySlug = supportedLeagues.associateBy { it.slug }

            for (slug in slugs) {
                val league = leagueBySlug[slug] ?: continue
                try {
                    val url = "https://site.api.espn.com/apis/site/v2/sports/soccer/$slug/scoreboard?dates=$dateStr-$endDateStr&limit=50"
                    val body = executeWithRetry(url, provider = "espn")
                    if (body != null) {
                        val parsed = parseEspnScoreboard(body, league)
                        allFixtures.addAll(parsed)
                        espnHealthy = true
                        espnLastSuccess = System.currentTimeMillis()
                        espnLastError = null
                    }
                } catch (e: Exception) {
                    espnLastError = e.localizedMessage
                    Log.w(tag, "ESPN fetch failed for $slug: ${e.message}")
                }
            }

            // Failover to Football-Data.org if configured and ESPN returned nothing
            if (allFixtures.isEmpty() && isFootballDataConfigured()) {
                try {
                    val fdFixtures = fetchFootballDataMatches()
                    allFixtures.addAll(fdFixtures)
                } catch (e: Exception) {
                    footballDataHealthy = false
                    footballDataLastError = e.localizedMessage
                }
            }

            // Failover to TheSportsDB if still empty
            if (allFixtures.isEmpty()) {
                try {
                    val tsdb = fetchTheSportsDbUpcoming()
                    allFixtures.addAll(tsdb)
                    if (tsdb.isNotEmpty()) {
                        sportsDbHealthy = true
                        sportsDbLastSuccess = System.currentTimeMillis()
                        sportsDbLastError = null
                    }
                } catch (e: Exception) {
                    sportsDbHealthy = false
                    sportsDbLastError = e.localizedMessage
                }
            }

            if (allFixtures.isEmpty()) espnHealthy = false
            allFixtures.distinctBy { it.id }
        }

    suspend fun fetchFixtureDetail(fixture: FixtureSummary): FixtureDetailPayload? =
        withContext(Dispatchers.IO) {
            if (!fixture.sourceProvider.startsWith("ESPN")) return@withContext null
            try {
                val eventId = fixture.id.removePrefix("espn_")
                val url = "https://site.api.espn.com/apis/site/v2/sports/soccer/${fixture.leagueSlug}/summary?event=$eventId"
                val body = executeWithRetry(url, provider = "espn") ?: return@withContext null
                parseEspnSummary(body, fixture.homeTeam.id.removePrefix("espn_t_"))
            } catch (e: Exception) {
                Log.w(tag, "Failed to fetch fixture summary for ${fixture.id}: ${e.message}")
                null
            }
        }

    suspend fun fetchLatestNews(leagueSlugs: List<String> = listOf("eng.1", "esp.1", "uefa.champions", "ita.1")): List<NewsArticle> =
        withContext(Dispatchers.IO) {
            val articles = mutableListOf<NewsArticle>()
            for (slug in leagueSlugs.take(3)) {
                try {
                    val url = "https://site.api.espn.com/apis/site/v2/sports/soccer/$slug/news?limit=6"
                    val body = executeWithRetry(url, provider = "espn") ?: continue
                    val root = JSONObject(body)
                    val arr = root.optJSONArray("articles") ?: continue
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val title = obj.optString("headline").takeIf { it.isNotBlank() } ?: continue
                        val desc = obj.optString("description").ifBlank { obj.optString("story") }
                        val links = obj.optJSONObject("links")?.optJSONObject("web")?.optString("href").orEmpty()
                        val published = parseIsoUtc(obj.optString("published"))
                        val id = "espn_news_${obj.optString("id", title.hashCode().toString())}"
                        articles.add(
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
                } catch (e: Exception) {
                    Log.w(tag, "News fetch failed for $slug: ${e.message}")
                }
            }
            articles.distinctBy { it.id }.sortedByDescending { it.publishedAtUtc }.take(20)
        }

    private suspend fun fetchFootballDataMatches(): List<FixtureSummary> {
        val key = BuildConfig.FOOTBALL_DATA_API_KEY
        if (key.isBlank()) return emptyList()
        footballDataRequests.incrementAndGet()
        val req = Request.Builder()
            .url("https://api.football-data.org/v4/matches")
            .header("X-Auth-Token", key)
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

    private suspend fun fetchTheSportsDbUpcoming(): List<FixtureSummary> {
        val list = mutableListOf<FixtureSummary>()
        val leagueIds = listOf("4328", "4335", "4332", "4331", "4334") // EPL, La Liga, Serie A, Bundesliga, Ligue 1
        for (lid in leagueIds) {
            val body = executeWithRetry(
                "https://www.thesportsdb.com/api/v1/json/3/eventsnextleague.php?id=$lid",
                provider = "thesportsdb"
            ) ?: continue
            val events = JSONObject(body).optJSONArray("events") ?: continue
            for (i in 0 until events.length()) {
                val e = events.optJSONObject(i) ?: continue
                val homeName = e.optString("strHomeTeam").takeIf { it.isNotBlank() } ?: continue
                val awayName = e.optString("strAwayTeam").takeIf { it.isNotBlank() } ?: continue
                val dateUtc = parseIsoUtc("${e.optString("dateEvent")}T${e.optString("strTime", "15:00:00")}Z")
                val hScore = e.optString("intHomeScore").toIntOrNull()
                val aScore = e.optString("intAwayScore").toIntOrNull()
                list.add(
                    FixtureSummary(
                        id = "tsdb_${e.optString("idEvent")}",
                        leagueId = lid,
                        leagueSlug = "tsdb_$lid",
                        leagueName = e.optString("strLeague", "Football"),
                        country = e.optString("strCountry", "Europe"),
                        homeTeam = TeamInfo(
                            id = "tsdb_t_${e.optString("idHomeTeam")}",
                            name = homeName,
                            shortName = homeName.take(3).uppercase()
                        ),
                        awayTeam = TeamInfo(
                            id = "tsdb_t_${e.optString("idAwayTeam")}",
                            name = awayName,
                            shortName = awayName.take(3).uppercase()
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
        return list
    }

    private suspend fun executeWithRetry(url: String, provider: String, maxAttempts: Int = 2): String? {
        var backoffMs = 500L
        repeat(maxAttempts) { attempt ->
            try {
                when (provider) {
                    "espn" -> espnRequests.incrementAndGet()
                    "thesportsdb" -> sportsDbRequests.incrementAndGet()
                    "api_football" -> apiFootballRequests.incrementAndGet()
                }
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "GoalBinAI/1.0 (Android Analytics)")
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
