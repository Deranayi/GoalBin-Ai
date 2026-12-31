package com.example.data.remote

import com.example.domain.model.FixtureSummary
import com.example.domain.model.LineupPlayer
import com.example.domain.model.MatchEventItem
import com.example.domain.model.MatchLineup
import com.example.domain.model.MatchStatus
import com.example.domain.model.TeamInfo
import com.example.domain.model.TeamMatchStats
import org.json.JSONObject

/**
 * Pure JSON parsers for API-Football / API-Sports v3 responses
 * (https://v3.football.api-sports.io).
 */
object ApiFootballParser {

    fun parseFixtures(jsonStr: String, nowUtc: Long = System.currentTimeMillis()): List<FixtureSummary> {
        val root = JSONObject(jsonStr)
        val arr = root.optJSONArray("response") ?: return emptyList()
        val list = mutableListOf<FixtureSummary>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val fixture = item.optJSONObject("fixture") ?: continue
            val league = item.optJSONObject("league") ?: continue
            val teams = item.optJSONObject("teams") ?: continue
            val home = teams.optJSONObject("home") ?: continue
            val away = teams.optJSONObject("away") ?: continue
            val goals = item.optJSONObject("goals")
            val halfScore = item.optJSONObject("score")?.optJSONObject("halftime")

            val fixtureId = fixture.optLong("id", -1L)
            if (fixtureId <= 0L) continue
            val homeName = home.optString("name").takeIf { it.isNotBlank() } ?: continue
            val awayName = away.optString("name").takeIf { it.isNotBlank() } ?: continue

            val statusShort = fixture.optJSONObject("status")?.optString("short").orEmpty().uppercase()
            val elapsed = fixture.optJSONObject("status")?.optInt("elapsed", -1)?.takeIf { it > 0 }
            val status = when (statusShort) {
                "1H", "2H", "ET", "BT", "P", "LIVE" -> MatchStatus.LIVE
                "HT" -> MatchStatus.HALFTIME
                "FT", "AET", "PEN" -> MatchStatus.FINISHED
                "PST", "SUSP", "INT" -> MatchStatus.POSTPONED
                "CANC", "ABD", "AWD", "WO" -> MatchStatus.CANCELLED
                else -> MatchStatus.SCHEDULED
            }
            val clockDisplay = when {
                status == MatchStatus.HALFTIME -> "HT"
                status == MatchStatus.FINISHED -> statusShort
                status == MatchStatus.LIVE && elapsed != null -> "${elapsed}'"
                else -> null
            }

            val hGoals = if (goals != null && !goals.isNull("home")) goals.optInt("home") else null
            val aGoals = if (goals != null && !goals.isNull("away")) goals.optInt("away") else null
            val hHalf = if (halfScore != null && !halfScore.isNull("home")) halfScore.optInt("home") else null
            val aHalf = if (halfScore != null && !halfScore.isNull("away")) halfScore.optInt("away") else null

            val leagueId = league.optInt("id", 0).toString()
            val leagueName = league.optString("name", "Football")
            val country = league.optString("country", "International")
            val venue = fixture.optJSONObject("venue")?.optString("name")?.takeIf { it.isNotBlank() }
            val kickoffMs = fixture.optLong("timestamp", 0L).takeIf { it > 0L }?.times(1000L)
                ?: FreeFootballParsers.parseIsoLocalOrUtc(fixture.optString("date"))

            list.add(
                FixtureSummary(
                    id = "apif_$fixtureId",
                    leagueId = "apif_$leagueId",
                    leagueSlug = "apif_$leagueId",
                    leagueName = leagueName,
                    country = country,
                    homeTeam = TeamInfo(
                        id = "apif_t_${home.optLong("id")}",
                        name = homeName,
                        shortName = homeName.take(3).uppercase(),
                        logoUrl = home.optString("logo").takeIf { it.startsWith("https://") }
                    ),
                    awayTeam = TeamInfo(
                        id = "apif_t_${away.optLong("id")}",
                        name = awayName,
                        shortName = awayName.take(3).uppercase(),
                        logoUrl = away.optString("logo").takeIf { it.startsWith("https://") }
                    ),
                    kickoffUtc = kickoffMs,
                    status = status,
                    clockDisplay = clockDisplay,
                    homeScore = if (status == MatchStatus.SCHEDULED) null else hGoals,
                    awayScore = if (status == MatchStatus.SCHEDULED) null else aGoals,
                    homeHalfScore = hHalf,
                    awayHalfScore = aHalf,
                    venue = venue,
                    sourceProvider = "API-Football",
                    lastUpdatedUtc = nowUtc
                )
            )
        }
        return list
    }

    fun parseStatistics(jsonStr: String, homeTeamId: String): Pair<TeamMatchStats?, TeamMatchStats?> {
        val arr = JSONObject(jsonStr).optJSONArray("response") ?: return null to null
        var homeStats: TeamMatchStats? = null
        var awayStats: TeamMatchStats? = null
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val tid = item.optJSONObject("team")?.optLong("id")?.toString().orEmpty()
            val statsArr = item.optJSONArray("statistics") ?: continue
            val map = mutableMapOf<String, String>()
            for (j in 0 until statsArr.length()) {
                val st = statsArr.optJSONObject(j) ?: continue
                if (!st.isNull("value")) {
                    map[st.optString("type")] = st.optString("value")
                }
            }
            val parsed = TeamMatchStats(
                possession = map["Ball Possession"]?.replace("%", "")?.toDoubleOrNull(),
                shots = map["Total Shots"]?.toIntOrNull(),
                shotsOnTarget = map["Shots on Goal"]?.toIntOrNull(),
                corners = map["Corner Kicks"]?.toIntOrNull(),
                yellowCards = map["Yellow Cards"]?.toIntOrNull(),
                redCards = map["Red Cards"]?.toIntOrNull(),
                fouls = map["Fouls"]?.toIntOrNull(),
                offsides = map["Offsides"]?.toIntOrNull(),
                passAccuracy = map["Passes %"]?.replace("%", "")?.toDoubleOrNull(),
                xg = map["expected_goals"]?.toDoubleOrNull(),
                xgIsModeled = map["expected_goals"] == null
            )
            if (tid == homeTeamId || (i == 0 && homeStats == null)) {
                homeStats = parsed
            } else {
                awayStats = parsed
            }
        }
        return homeStats to awayStats
    }

    fun parseEvents(jsonStr: String, homeTeamId: String): List<MatchEventItem> {
        val arr = JSONObject(jsonStr).optJSONArray("response") ?: return emptyList()
        val out = mutableListOf<MatchEventItem>()
        for (i in 0 until arr.length()) {
            val ev = arr.optJSONObject(i) ?: continue
            val type = ev.optString("type")
            val detail = ev.optString("detail")
            val mappedType = when {
                type.equals("Goal", ignoreCase = true) -> "GOAL"
                type.equals("Card", ignoreCase = true) && detail.contains("Red", ignoreCase = true) -> "RED_CARD"
                type.equals("Card", ignoreCase = true) -> "YELLOW_CARD"
                type.equals("subst", ignoreCase = true) -> "SUBSTITUTION"
                else -> continue
            }
            val timeObj = ev.optJSONObject("time")
            val elapsed = timeObj?.optInt("elapsed", -1)?.takeIf { it >= 0 }
            val extra = timeObj?.optInt("extra", 0)?.takeIf { it > 0 }
            val minute = when {
                elapsed != null && extra != null -> "${elapsed}+${extra}'"
                elapsed != null -> "${elapsed}'"
                else -> "—"
            }
            val tid = ev.optJSONObject("team")?.optLong("id")?.toString().orEmpty()
            val side = if (tid == homeTeamId) "HOME" else "AWAY"
            val player = ev.optJSONObject("player")?.optString("name").orEmpty()
            out.add(
                MatchEventItem(
                    minute = minute,
                    type = mappedType,
                    teamSide = side,
                    playerName = player.ifBlank { detail },
                    detail = detail
                )
            )
        }
        return out
    }

    fun parseLineups(jsonStr: String, homeTeamId: String): MatchLineup? {
        val arr = JSONObject(jsonStr).optJSONArray("response") ?: return null
        if (arr.length() < 2) return null
        var hForm: String? = null
        var aForm: String? = null
        val hPlayers = mutableListOf<LineupPlayer>()
        val aPlayers = mutableListOf<LineupPlayer>()
        for (i in 0 until arr.length()) {
            val teamBlock = arr.optJSONObject(i) ?: continue
            val tid = teamBlock.optJSONObject("team")?.optLong("id")?.toString().orEmpty()
            val isHome = tid == homeTeamId || (i == 0 && hPlayers.isEmpty())
            val form = teamBlock.optString("formation").takeIf { it.isNotBlank() }
            if (isHome) hForm = form else aForm = form

            fun appendPlayers(groupKey: String, isStarter: Boolean) {
                val pArr = teamBlock.optJSONArray(groupKey) ?: return
                for (j in 0 until pArr.length()) {
                    val p = pArr.optJSONObject(j)?.optJSONObject("player") ?: continue
                    val name = p.optString("name").takeIf { it.isNotBlank() } ?: continue
                    val lp = LineupPlayer(
                        name = name,
                        number = if (!p.isNull("number")) p.optInt("number").toString() else null,
                        position = p.optString("pos").takeIf { it.isNotBlank() },
                        isStarter = isStarter
                    )
                    if (isHome) hPlayers.add(lp) else aPlayers.add(lp)
                }
            }
            appendPlayers("startXI", true)
            appendPlayers("substitutes", false)
        }
        return if (hPlayers.isNotEmpty() || aPlayers.isNotEmpty()) {
            MatchLineup(hForm, aForm, isOfficial = true, homePlayers = hPlayers, awayPlayers = aPlayers)
        } else null
    }
}
