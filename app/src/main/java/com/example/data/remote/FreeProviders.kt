package com.example.data.remote

import android.util.Log
import com.example.domain.model.FixtureSummary
import com.example.domain.model.MatchStatus
import com.example.domain.model.TeamInfo
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class StandingsEntry(
    val teamName: String,
    val normalizedName: String,
    val rank: Int,
    val played: Int,
    val wins: Int,
    val draws: Int,
    val losses: Int,
    val goalsFor: Int,
    val goalsAgainst: Int,
    val points: Int,
    val logoUrl: String? = null,
    val shortName: String = "",
    val note: String? = null
)

/**
 * Parsers and helpers for 100% free, zero-API-key public football sources:
 * - ESPN Public Standings API (real table, GF/GA, rank, points)
 * - OpenLigaDB (api.openligadb.de — Bundesliga, 2. BL, 3. Liga, DFB-Pokal)
 * - TheSportsDB v1 free public key ("123" / "3" fallback)
 * - OpenFootball public domain JSON (raw.githubusercontent.com/openfootball/football.json)
 */
object FreeFootballParsers {
    private const val TAG = "FreeFootballParsers"

    private val teamAliases = mapOf(
        "bayernmunchen" to "bayernmunich",
        "bayernmuenchen" to "bayernmunich",
        "borussiamgladbach" to "borussiamonchengladbach",
        "bayer04leverkusen" to "bayerleverkusen",
        "1koln" to "cologne",
        "koln" to "cologne",
        "koeln" to "cologne",
        "1nurnberg" to "nuremberg",
        "nurnberg" to "nuremberg",
        "intermilan" to "inter",
        "internazionale" to "inter",
        "psg" to "parissaintgermain",
        "parissg" to "parissaintgermain",
        "manutd" to "manchesterunited",
        "mancity" to "manchestercity",
        "spurs" to "tottenhamhotspur",
        "tottenham" to "tottenhamhotspur",
        "wolves" to "wolverhamptonwanderers",
        "wolverhampton" to "wolverhamptonwanderers",
        "atleticomadrid" to "atleticodemadrid",
        "athleticclub" to "athleticbilbao"
    )

    fun normalizeTeamName(name: String): String {
        val ascii = java.text.Normalizer.normalize(name.lowercase(Locale.US), java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        val stripped = ascii
            .replace(Regex("\\b(fc|cf|sc|ac|as|sv|vfl|vfb|tsg|rb|rc|afc|ssc|us|ud|cd|fk|sk|bk|if|ec|se|cr|fsv|bsc|bv)\\b"), " ")
            .replace(Regex("[^a-z0-9]"), "")
            .trim()
        return teamAliases[stripped] ?: stripped
    }

    fun parseEspnStandings(jsonStr: String): Map<String, StandingsEntry> {
        val map = mutableMapOf<String, StandingsEntry>()
        val root = JSONObject(jsonStr)
        val children = root.optJSONArray("children") ?: return map
        for (c in 0 until children.length()) {
            val entries = children.optJSONObject(c)
                ?.optJSONObject("standings")
                ?.optJSONArray("entries") ?: continue
            for (i in 0 until entries.length()) {
                val entry = entries.optJSONObject(i) ?: continue
                val teamObj = entry.optJSONObject("team")
                val teamName = teamObj?.optString("displayName")
                    ?.takeIf { it.isNotBlank() } ?: continue
                val shortName = teamObj.optString("abbreviation").orEmpty()
                val logoUrl = teamObj.optJSONArray("logos")?.optJSONObject(0)?.optString("href")
                    ?.takeIf { it.startsWith("https://") }
                    ?: teamObj.optString("logo").takeIf { it.startsWith("https://") }
                val note = entry.optJSONObject("note")?.optString("description")?.takeIf { it.isNotBlank() }
                val statsArr = entry.optJSONArray("stats") ?: continue
                val stats = mutableMapOf<String, Double>()
                for (s in 0 until statsArr.length()) {
                    val st = statsArr.optJSONObject(s) ?: continue
                    val key = st.optString("name")
                    val valNum = st.optDouble("value", Double.NaN)
                    if (!valNum.isNaN()) stats[key] = valNum
                }
                val norm = normalizeTeamName(teamName)
                map[norm] = StandingsEntry(
                    teamName = teamName,
                    normalizedName = norm,
                    rank = stats["rank"]?.toInt() ?: (i + 1),
                    played = stats["gamesPlayed"]?.toInt() ?: 0,
                    wins = stats["wins"]?.toInt() ?: 0,
                    draws = stats["ties"]?.toInt() ?: 0,
                    losses = stats["losses"]?.toInt() ?: 0,
                    goalsFor = stats["pointsFor"]?.toInt() ?: 0,
                    goalsAgainst = stats["pointsAgainst"]?.toInt() ?: 0,
                    points = stats["points"]?.toInt() ?: 0,
                    logoUrl = logoUrl,
                    shortName = shortName,
                    note = note
                )
            }
        }
        return map
    }

    /**
     * Parses OpenLigaDB match array (https://api.openligadb.de/getmatchdata/{league}/{season}).
     */
    fun parseOpenLigaMatches(
        jsonStr: String,
        leagueSlug: String,
        leagueName: String,
        country: String,
        windowStartUtc: Long,
        windowEndUtc: Long
    ): List<FixtureSummary> {
        val arr = JSONArray(jsonStr)
        val out = mutableListOf<FixtureSummary>()
        val now = System.currentTimeMillis()
        for (i in 0 until arr.length()) {
            val m = arr.optJSONObject(i) ?: continue
            val kickoff = parseIsoLocalOrUtc(m.optString("matchDateTimeUTC"))
            if (kickoff < windowStartUtc || kickoff > windowEndUtc) continue

            val t1 = m.optJSONObject("team1") ?: continue
            val t2 = m.optJSONObject("team2") ?: continue
            val homeName = t1.optString("teamName").takeIf { it.isNotBlank() } ?: continue
            val awayName = t2.optString("teamName").takeIf { it.isNotBlank() } ?: continue
            val finished = m.optBoolean("matchIsFinished", false)

            var hScore: Int? = null
            var aScore: Int? = null
            var hHalf: Int? = null
            var aHalf: Int? = null
            val results = m.optJSONArray("matchResults")
            if (results != null) {
                for (r in 0 until results.length()) {
                    val res = results.optJSONObject(r) ?: continue
                    val orderId = res.optInt("resultOrderID", -1)
                    if (orderId == 1) {
                        hHalf = res.optInt("pointsTeam1")
                        aHalf = res.optInt("pointsTeam2")
                    } else if (orderId == 2 || r == results.length() - 1) {
                        hScore = res.optInt("pointsTeam1")
                        aScore = res.optInt("pointsTeam2")
                    }
                }
            }

            val status = when {
                finished -> MatchStatus.FINISHED
                kickoff <= now && kickoff >= now - 2.5 * 3600_000L -> MatchStatus.LIVE
                else -> MatchStatus.SCHEDULED
            }

            out.add(
                FixtureSummary(
                    id = "oldb_${m.optLong("matchID")}",
                    leagueId = leagueSlug,
                    leagueSlug = leagueSlug,
                    leagueName = leagueName,
                    country = country,
                    homeTeam = TeamInfo(
                        id = "oldb_t_${t1.optLong("teamId")}",
                        name = homeName,
                        shortName = t1.optString("shortName").ifBlank { homeName.take(3).uppercase() },
                        logoUrl = t1.optString("teamIconUrl").takeIf { it.startsWith("https://") }
                    ),
                    awayTeam = TeamInfo(
                        id = "oldb_t_${t2.optLong("teamId")}",
                        name = awayName,
                        shortName = t2.optString("shortName").ifBlank { awayName.take(3).uppercase() },
                        logoUrl = t2.optString("teamIconUrl").takeIf { it.startsWith("https://") }
                    ),
                    kickoffUtc = kickoff,
                    status = status,
                    clockDisplay = if (status == MatchStatus.LIVE) "LIVE" else if (finished) "FT" else null,
                    homeScore = if (status == MatchStatus.SCHEDULED) null else hScore,
                    awayScore = if (status == MatchStatus.SCHEDULED) null else aScore,
                    homeHalfScore = hHalf,
                    awayHalfScore = aHalf,
                    venue = m.optJSONObject("location")?.optString("locationStadium")?.takeIf { it.isNotBlank() },
                    sourceProvider = "OpenLigaDB",
                    lastUpdatedUtc = now
                )
            )
        }
        return out
    }

    /**
     * Parses OpenLigaDB league table (https://api.openligadb.de/getbltable/{league}/{season}).
     */
    fun parseOpenLigaTable(jsonStr: String): Map<String, StandingsEntry> {
        val map = mutableMapOf<String, StandingsEntry>()
        val arr = JSONArray(jsonStr)
        for (i in 0 until arr.length()) {
            val row = arr.optJSONObject(i) ?: continue
            val name = row.optString("teamName").takeIf { it.isNotBlank() } ?: continue
            val norm = normalizeTeamName(name)
            map[norm] = StandingsEntry(
                teamName = name,
                normalizedName = norm,
                rank = i + 1,
                played = row.optInt("matches", 0),
                wins = row.optInt("won", 0),
                draws = row.optInt("draw", 0),
                losses = row.optInt("lost", 0),
                goalsFor = row.optInt("goals", 0),
                goalsAgainst = row.optInt("opponentGoals", 0),
                points = row.optInt("points", 0),
                logoUrl = row.optString("teamIconUrl").takeIf { it.startsWith("https://") },
                shortName = row.optString("shortName").orEmpty()
            )
        }
        return map
    }

    /**
     * Parses OpenFootball GitHub public-domain JSON matches to compute real historical team GF/GA & form
     * (https://raw.githubusercontent.com/openfootball/football.json/master/2025-26/en.1.json).
     */
    fun parseOpenFootballSeasonStats(jsonStr: String): Map<String, StandingsEntry> {
        data class Acc(var w: Int = 0, var d: Int = 0, var l: Int = 0, var gf: Int = 0, var ga: Int = 0, var name: String = "")
        val accMap = mutableMapOf<String, Acc>()
        val root = JSONObject(jsonStr)
        val matches = root.optJSONArray("matches") ?: return emptyMap()
        for (i in 0 until matches.length()) {
            val m = matches.optJSONObject(i) ?: continue
            val ft = m.optJSONObject("score")?.optJSONArray("ft") ?: continue
            if (ft.length() < 2) continue
            val hg = ft.optInt(0)
            val ag = ft.optInt(1)
            val t1 = m.optString("team1").takeIf { it.isNotBlank() } ?: continue
            val t2 = m.optString("team2").takeIf { it.isNotBlank() } ?: continue
            val n1 = normalizeTeamName(t1)
            val n2 = normalizeTeamName(t2)
            val a1 = accMap.getOrPut(n1) { Acc(name = t1) }
            val a2 = accMap.getOrPut(n2) { Acc(name = t2) }
            a1.gf += hg; a1.ga += ag
            a2.gf += ag; a2.ga += hg
            when {
                hg > ag -> { a1.w++; a2.l++ }
                hg < ag -> { a1.l++; a2.w++ }
                else -> { a1.d++; a2.d++ }
            }
        }
        return accMap.entries
            .sortedByDescending { it.value.w * 3 + it.value.d }
            .mapIndexed { idx, (norm, a) ->
                norm to StandingsEntry(
                    teamName = a.name,
                    normalizedName = norm,
                    rank = idx + 1,
                    played = a.w + a.d + a.l,
                    wins = a.w,
                    draws = a.d,
                    losses = a.l,
                    goalsFor = a.gf,
                    goalsAgainst = a.ga,
                    points = a.w * 3 + a.d
                )
            }.toMap()
    }

    /**
     * Parses OpenFootball raw JSON for upcoming/recent H2H calculation between two teams.
     */
    fun extractHeadToHeadSummary(jsonStr: String, homeName: String, awayName: String): String? {
        return try {
            val nHome = normalizeTeamName(homeName)
            val nAway = normalizeTeamName(awayName)
            val matches = JSONObject(jsonStr).optJSONArray("matches") ?: return null
            var hw = 0; var dw = 0; var aw = 0; var totalGoals = 0; var btts = 0; var count = 0
            for (i in 0 until matches.length()) {
                val m = matches.optJSONObject(i) ?: continue
                val t1 = normalizeTeamName(m.optString("team1"))
                val t2 = normalizeTeamName(m.optString("team2"))
                val isDirect = (t1 == nHome && t2 == nAway) || (t1 == nAway && t2 == nHome)
                if (!isDirect) continue
                val ft = m.optJSONObject("score")?.optJSONArray("ft") ?: continue
                if (ft.length() < 2) continue
                val g1 = ft.optInt(0)
                val g2 = ft.optInt(1)
                count++
                totalGoals += g1 + g2
                if (g1 > 0 && g2 > 0) btts++
                val hg = if (t1 == nHome) g1 else g2
                val ag = if (t1 == nHome) g2 else g1
                when {
                    hg > ag -> hw++
                    hg < ag -> aw++
                    else -> dw++
                }
            }
            if (count == 0) null
            else {
                val avgG = String.format(Locale.US, "%.2f", totalGoals.toDouble() / count)
                val bttsPct = (btts * 100) / count
                "OpenFootball H2H ($count matches): $homeName $hw wins · $dw draws · $awayName $aw wins | Avg Goals: $avgG | BTTS: $bttsPct%"
            }
        } catch (e: Exception) {
            Log.w(TAG, "H2H extraction failed: ${e.message}")
            null
        }
    }

    fun currentEuropeanSeasonStartYear(): Int {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) // 0 = Jan
        return if (month >= Calendar.JULY) year else year - 1
    }

    fun currentOpenFootballSeasonFolder(): String {
        val start = currentEuropeanSeasonStartYear()
        val endTwo = ((start + 1) % 100).toString().padStart(2, '0')
        return "$start-$endTwo"
    }

    fun parseIsoLocalOrUtc(raw: String?): Long {
        if (raw.isNullOrBlank()) return System.currentTimeMillis()
        val formats = listOf(
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss"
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
