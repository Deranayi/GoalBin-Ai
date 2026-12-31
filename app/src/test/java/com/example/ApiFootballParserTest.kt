package com.example

import com.example.data.remote.ApiFootballParser
import com.example.domain.model.MatchStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class ApiFootballParserTest {

    @Test
    fun parseFixtures_extractsScoresStatusLogosAndVenue() {
        val json = """
            {
              "errors": [],
              "response": [
                {
                  "fixture": {
                    "id": 998877,
                    "date": "2026-12-30T19:00:00+00:00",
                    "timestamp": 1798657200,
                    "venue": { "name": "Emirates Stadium" },
                    "status": { "short": "2H", "elapsed": 67 }
                  },
                  "league": { "id": 39, "name": "Premier League", "country": "England" },
                  "teams": {
                    "home": { "id": 42, "name": "Arsenal", "logo": "https://media.api-sports.io/football/teams/42.png" },
                    "away": { "id": 49, "name": "Chelsea", "logo": "https://media.api-sports.io/football/teams/49.png" }
                  },
                  "goals": { "home": 2, "away": 1 },
                  "score": { "halftime": { "home": 1, "away": 0 } }
                }
              ]
            }
        """.trimIndent()

        val fixtures = ApiFootballParser.parseFixtures(json)
        assertEquals(1, fixtures.size)
        val f = fixtures.first()
        assertEquals("apif_998877", f.id)
        assertEquals(MatchStatus.LIVE, f.status)
        assertEquals("67'", f.clockDisplay)
        assertEquals(2, f.homeScore)
        assertEquals(1, f.awayScore)
        assertEquals(1, f.homeHalfScore)
        assertEquals(0, f.awayHalfScore)
        assertEquals("Emirates Stadium", f.venue)
        assertEquals("API-Football", f.sourceProvider)
        assertEquals("https://media.api-sports.io/football/teams/42.png", f.homeTeam.logoUrl)
    }

    @Test
    fun parseStatisticsEventsAndLineups_extractsDetails() {
        val statsJson = """
            {
              "response": [
                {
                  "team": { "id": 42 },
                  "statistics": [
                    { "type": "Ball Possession", "value": "58%" },
                    { "type": "Total Shots", "value": 14 },
                    { "type": "Shots on Goal", "value": 6 },
                    { "type": "Corner Kicks", "value": 7 },
                    { "type": "expected_goals", "value": "1.95" }
                  ]
                },
                {
                  "team": { "id": 49 },
                  "statistics": [
                    { "type": "Ball Possession", "value": "42%" },
                    { "type": "Total Shots", "value": 9 }
                  ]
                }
              ]
            }
        """.trimIndent()
        val (hStats, aStats) = ApiFootballParser.parseStatistics(statsJson, "42")
        assertNotNull(hStats)
        assertNotNull(aStats)
        assertEquals(58.0, hStats!!.possession!!, 0.01)
        assertEquals(14, hStats.shots)
        assertEquals(6, hStats.shotsOnTarget)
        assertEquals(7, hStats.corners)
        assertEquals(1.95, hStats.xg!!, 0.01)
        assertEquals(false, hStats.xgIsModeled)
        assertEquals(42.0, aStats!!.possession!!, 0.01)

        val eventsJson = """
            {
              "response": [
                {
                  "time": { "elapsed": 45, "extra": 2 },
                  "team": { "id": 42 },
                  "player": { "name": "B. Saka" },
                  "type": "Goal",
                  "detail": "Normal Goal"
                },
                {
                  "time": { "elapsed": 71, "extra": null },
                  "team": { "id": 49 },
                  "player": { "name": "R. James" },
                  "type": "Card",
                  "detail": "Yellow Card"
                }
              ]
            }
        """.trimIndent()
        val events = ApiFootballParser.parseEvents(eventsJson, "42")
        assertEquals(2, events.size)
        assertEquals("45+2'", events[0].minute)
        assertEquals("GOAL", events[0].type)
        assertEquals("HOME", events[0].teamSide)
        assertEquals("YELLOW_CARD", events[1].type)
        assertEquals("AWAY", events[1].teamSide)

        val lineupsJson = """
            {
              "response": [
                {
                  "team": { "id": 42 },
                  "formation": "4-3-3",
                  "startXI": [{ "player": { "name": "D. Raya", "number": 22, "pos": "G" } }],
                  "substitutes": [{ "player": { "name": "L. Trossard", "number": 19, "pos": "F" } }]
                },
                {
                  "team": { "id": 49 },
                  "formation": "4-2-3-1",
                  "startXI": [{ "player": { "name": "R. Sanchez", "number": 1, "pos": "G" } }],
                  "substitutes": []
                }
              ]
            }
        """.trimIndent()
        val lineup = ApiFootballParser.parseLineups(lineupsJson, "42")
        assertNotNull(lineup)
        assertEquals("4-3-3", lineup!!.homeFormation)
        assertEquals("4-2-3-1", lineup.awayFormation)
        assertTrue(lineup.isOfficial)
        assertEquals(2, lineup.homePlayers.size)
        assertEquals("22", lineup.homePlayers.first().number)
    }
}
