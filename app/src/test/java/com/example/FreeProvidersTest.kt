package com.example

import com.example.data.remote.FreeFootballParsers
import com.example.domain.model.MatchStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class FreeProvidersTest {

    @Test
    fun normalizeTeamName_stripsPrefixesDiacriticsAndMapsAliases() {
        assertEquals("bayernmunich", FreeFootballParsers.normalizeTeamName("FC Bayern München"))
        assertEquals("bayernmunich", FreeFootballParsers.normalizeTeamName("Bayern Munich"))
        assertEquals("cologne", FreeFootballParsers.normalizeTeamName("1. FC Köln"))
        assertEquals("parissaintgermain", FreeFootballParsers.normalizeTeamName("PSG"))
        assertEquals("parissaintgermain", FreeFootballParsers.normalizeTeamName("Paris Saint-Germain"))
        assertEquals("inter", FreeFootballParsers.normalizeTeamName("Inter Milan"))
        assertEquals("inter", FreeFootballParsers.normalizeTeamName("FC Internazionale"))
        assertEquals("arsenal", FreeFootballParsers.normalizeTeamName("Arsenal FC"))
    }

    @Test
    fun parseEspnStandings_extractsRankGoalsAndPoints() {
        val json = """
            {
              "children": [
                {
                  "standings": {
                    "entries": [
                      {
                        "team": { "displayName": "Arsenal FC" },
                        "stats": [
                          { "name": "rank", "value": 1 },
                          { "name": "gamesPlayed", "value": 20 },
                          { "name": "wins", "value": 15 },
                          { "name": "ties", "value": 3 },
                          { "name": "losses", "value": 2 },
                          { "name": "pointsFor", "value": 46 },
                          { "name": "pointsAgainst", "value": 15 },
                          { "name": "points", "value": 48 }
                        ]
                      }
                    ]
                  }
                }
              ]
            }
        """.trimIndent()

        val table = FreeFootballParsers.parseEspnStandings(json)
        val entry = table["arsenal"]
        assertNotNull(entry)
        assertEquals(1, entry!!.rank)
        assertEquals(20, entry.played)
        assertEquals(15, entry.wins)
        assertEquals(3, entry.draws)
        assertEquals(2, entry.losses)
        assertEquals(46, entry.goalsFor)
        assertEquals(15, entry.goalsAgainst)
        assertEquals(48, entry.points)
    }

    @Test
    fun parseOpenLigaMatches_filtersByWindowAndParsesScoresAndHalftime() {
        val now = System.currentTimeMillis()
        val inWindowIso = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }.format(java.util.Date(now - 3 * 3600_000L))
        val outWindowIso = "2020-01-01T15:00:00Z"

        val json = """
            [
              {
                "matchID": 1001,
                "matchDateTimeUTC": "$inWindowIso",
                "matchIsFinished": true,
                "team1": { "teamId": 40, "teamName": "FC Bayern München", "shortName": "FCB", "teamIconUrl": "https://example.com/fcb.png" },
                "team2": { "teamId": 7, "teamName": "Borussia Dortmund", "shortName": "BVB", "teamIconUrl": "https://example.com/bvb.png" },
                "matchResults": [
                  { "resultOrderID": 1, "pointsTeam1": 1, "pointsTeam2": 0 },
                  { "resultOrderID": 2, "pointsTeam1": 3, "pointsTeam2": 1 }
                ],
                "location": { "locationStadium": "Allianz Arena" }
              },
              {
                "matchID": 1002,
                "matchDateTimeUTC": "$outWindowIso",
                "matchIsFinished": true,
                "team1": { "teamId": 1, "teamName": "Team A" },
                "team2": { "teamId": 2, "teamName": "Team B" },
                "matchResults": []
              }
            ]
        """.trimIndent()

        val matches = FreeFootballParsers.parseOpenLigaMatches(
            jsonStr = json,
            leagueSlug = "ger.1",
            leagueName = "Bundesliga",
            country = "Germany",
            windowStartUtc = now - 24 * 3600_000L,
            windowEndUtc = now + 4 * 24 * 3600_000L
        )
        assertEquals(1, matches.size)
        val m = matches.first()
        assertEquals("oldb_1001", m.id)
        assertEquals(MatchStatus.FINISHED, m.status)
        assertEquals(3, m.homeScore)
        assertEquals(1, m.awayScore)
        assertEquals(1, m.homeHalfScore)
        assertEquals(0, m.awayHalfScore)
        assertEquals("Allianz Arena", m.venue)
        assertEquals("https://example.com/fcb.png", m.homeTeam.logoUrl)
        assertEquals("OpenLigaDB", m.sourceProvider)
    }

    @Test
    fun parseOpenLigaTable_extractsStandings() {
        val json = """
            [
              { "teamName": "Bayer 04 Leverkusen", "matches": 18, "won": 12, "draw": 4, "lost": 2, "goals": 39, "opponentGoals": 20, "points": 40 }
            ]
        """.trimIndent()

        val table = FreeFootballParsers.parseOpenLigaTable(json)
        val entry = table["bayerleverkusen"]
        assertNotNull(entry)
        assertEquals(1, entry!!.rank)
        assertEquals(39, entry.goalsFor)
        assertEquals(20, entry.goalsAgainst)
        assertEquals(40, entry.points)
    }

    @Test
    fun parseOpenFootballSeasonStats_computesTableAndIgnoresUnplayed() {
        val json = """
            {
              "matches": [
                { "team1": "Arsenal FC", "team2": "Liverpool FC", "score": { "ft": [2, 1] } },
                { "team1": "Liverpool FC", "team2": "Chelsea FC", "score": { "ft": [1, 1] } },
                { "team1": "Chelsea FC", "team2": "Arsenal FC" }
              ]
            }
        """.trimIndent()

        val stats = FreeFootballParsers.parseOpenFootballSeasonStats(json)
        assertEquals(3, stats.size)
        assertEquals(1, stats["arsenal"]!!.rank)
        assertEquals(3, stats["arsenal"]!!.points)
        assertEquals(2, stats["arsenal"]!!.goalsFor)
        assertEquals(1, stats["arsenal"]!!.goalsAgainst)
        assertEquals(2, stats["liverpool"]!!.played)
        assertEquals(1, stats["liverpool"]!!.points)
        assertEquals(1, stats["chelsea"]!!.draws)
    }

    @Test
    fun extractHeadToHeadSummary_aggregatesMatchesCorrectly() {
        val json = """
            {
              "matches": [
                { "team1": "Arsenal FC", "team2": "Chelsea FC", "score": { "ft": [2, 1] } },
                { "team1": "Chelsea FC", "team2": "Arsenal FC", "score": { "ft": [1, 1] } },
                { "team1": "Arsenal FC", "team2": "Liverpool FC", "score": { "ft": [0, 0] } }
              ]
            }
        """.trimIndent()

        val summary = FreeFootballParsers.extractHeadToHeadSummary(json, "Arsenal", "Chelsea")
        assertNotNull(summary)
        assertTrue(summary!!.contains("2 matches"))
        assertTrue(summary.contains("Arsenal 1 wins"))
        assertTrue(summary.contains("1 draws"))
        assertTrue(summary.contains("Chelsea 0 wins"))
        assertTrue(summary.contains("BTTS: 100%"))

        assertNull(FreeFootballParsers.extractHeadToHeadSummary(json, "Everton", "Fulham"))
    }
}
