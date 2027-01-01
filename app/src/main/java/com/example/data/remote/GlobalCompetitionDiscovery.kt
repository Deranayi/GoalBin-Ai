package com.example.data.remote

import android.util.Log
import com.example.domain.analytics.CompetitionClassifier
import com.example.domain.model.CompetitionGender
import com.example.domain.model.CompetitionRecord
import com.example.domain.model.CompetitionStatus
import com.example.domain.model.CompetitionType
import com.example.domain.model.DiscoveryChangeType
import com.example.domain.model.FixtureSummary
import com.example.domain.model.LeagueInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/**
 * Dynamic worldwide football competition discovery engine querying connected
 * public & optional keyed APIs across all 6 FIFA confederations (UEFA, AFC, CAF,
 * CONCACAF, CONMEBOL, OFC) plus Futsal and Beach Soccer.
 *
 * Strictly zero fictional competitions or fabricated fixtures: missing fixtures
 * and stats are explicitly flagged with clear provenance reasons.
 */
class GlobalCompetitionDiscovery(
    private val executeGet: suspend (url: String, provider: String, headers: Map<String, String>) -> String?,
    private val supportedEspnLeagues: List<LeagueInfo>,
    private val apiFootballKeyProvider: () -> String?,
    private val footballDataKeyProvider: () -> String?
) {
    private val tag = "GlobalCompetitionDisc"

    suspend fun discoverAll(
        existingCompetitions: List<CompetitionRecord>,
        liveFixtures: List<FixtureSummary>
    ): List<CompetitionRecord> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val fixturesBySlug = liveFixtures.groupBy { it.leagueSlug }
        val fixturesByNormName = liveFixtures.groupBy { CompetitionClassifier.normalizeToken(it.leagueName) }

        val discovered = coroutineScope {
            val espnJob = async { discoverFromEspnCatalog(now, fixturesBySlug) }
            val tsdbJob = async { discoverFromTheSportsDb(now) }
            val openLigaJob = async { discoverFromOpenLigaDb(now) }
            val apiFootballJob = async { discoverFromApiFootball(now) }
            val footballDataJob = async { discoverFromFootballData(now) }
            listOf(espnJob, tsdbJob, openLigaJob, apiFootballJob, footballDataJob).awaitAll().flatten()
        }

        if (discovered.isEmpty()) return@withContext existingCompetitions

        // Merge & deduplicate across all providers by canonical key
        val mergedByKey = linkedMapOf<String, CompetitionRecord>()
        for (raw in discovered) {
            val canonKey = CompetitionClassifier.canonicalKey(
                raw.country, raw.officialName, raw.gender, raw.ageCategory, raw.competitionType
            )
            // Also match by alias if another provider already registered the same competition
            val matchedKey = mergedByKey.entries.firstOrNull { (k, existing) ->
                k == canonKey || (
                    existing.country.equals(raw.country, ignoreCase = true) &&
                        existing.gender == raw.gender &&
                        existing.ageCategory == raw.ageCategory &&
                        existing.alternativeNames.any {
                            CompetitionClassifier.normalizeToken(it) == CompetitionClassifier.normalizeToken(raw.officialName)
                        }
                    )
            }?.key

            val enrichedRaw = attachFixtureCounts(raw, fixturesBySlug, fixturesByNormName)

            if (matchedKey == null) {
                mergedByKey[canonKey] = enrichedRaw
            } else {
                mergedByKey[matchedKey] = mergeRecords(mergedByKey[matchedKey]!!, enrichedRaw)
            }
        }

        // Diff against previously stored database records to detect NEW, RENAMED, and DISCONTINUED competitions
        val existingById = existingCompetitions.associateBy { it.id }
        val existingByCanon = existingCompetitions.associateBy {
            CompetitionClassifier.canonicalKey(it.country, it.officialName, it.gender, it.ageCategory, it.competitionType)
        }
        val seenIds = mutableSetOf<String>()
        val finalList = mutableListOf<CompetitionRecord>()

        for ((canonKey, item) in mergedByKey) {
            seenIds.add(item.id)
            val prevById = existingById[item.id]
            val prev = prevById ?: existingByCanon[canonKey]
            val change = when {
                existingCompetitions.isEmpty() -> DiscoveryChangeType.NONE
                prev == null -> DiscoveryChangeType.NEW
                !prev.officialName.equals(item.officialName, ignoreCase = true) && prevById != null -> DiscoveryChangeType.RENAMED
                prev.season != item.season || prev.teamCount != item.teamCount || prev.availableFixturesCount != item.availableFixturesCount -> DiscoveryChangeType.UPDATED
                else -> DiscoveryChangeType.NONE
            }
            val mergedAlts = if (prev != null && change == DiscoveryChangeType.RENAMED) {
                (item.alternativeNames + prev.officialName + prev.alternativeNames).distinct().filterNot {
                    it.equals(item.officialName, ignoreCase = true)
                }
            } else if (prev != null) {
                (item.alternativeNames + prev.alternativeNames).distinct().filterNot {
                    it.equals(item.officialName, ignoreCase = true)
                }
            } else {
                item.alternativeNames
            }
            val status = if (change == DiscoveryChangeType.RENAMED && item.status == CompetitionStatus.UNKNOWN) {
                CompetitionStatus.RENAMED
            } else {
                item.status
            }
            finalList.add(item.copy(alternativeNames = mergedAlts, status = status, discoveryChange = change))
        }

        // Preserve previously discovered competitions missing from current API snapshot as DISCONTINUED/INACTIVE
        for (prev in existingCompetitions) {
            if (prev.id !in seenIds) {
                val stillPresentByName = mergedByKey.containsKey(
                    CompetitionClassifier.canonicalKey(prev.country, prev.officialName, prev.gender, prev.ageCategory, prev.competitionType)
                )
                if (!stillPresentByName) {
                    finalList.add(
                        prev.copy(
                            status = CompetitionStatus.DISCONTINUED,
                            discoveryChange = DiscoveryChangeType.DISCONTINUED,
                            availableFixturesCount = 0,
                            hasMissingFixtures = true,
                            missingDataReason = "Not returned in latest provider discovery scan",
                            lastUpdatedUtc = now
                        )
                    )
                }
            }
        }

        finalList.sortedWith(
            compareBy<CompetitionRecord> { it.confederation.ordinal }
                .thenByDescending { it.availableFixturesCount > 0 }
                .thenBy { it.country.lowercase(Locale.US) }
                .thenBy { it.divisionLevel ?: 99 }
                .thenBy { it.officialName.lowercase(Locale.US) }
        )
    }

    private fun attachFixtureCounts(
        rec: CompetitionRecord,
        fixturesBySlug: Map<String, List<FixtureSummary>>,
        fixturesByNormName: Map<String, List<FixtureSummary>>
    ): CompetitionRecord {
        val bySlug = fixturesBySlug[rec.slug].orEmpty()
        val byName = if (bySlug.isEmpty()) fixturesByNormName[CompetitionClassifier.normalizeToken(rec.officialName)].orEmpty() else emptyList()
        val fx = if (bySlug.isNotEmpty()) bySlug else byName
        val hasRealOdds = fx.any { it.homeBookOdds != null }
        val markets = buildList {
            add("1X2 / Double Chance / DNB")
            add("Over/Under Goals & BTTS")
            add("Asian & European Handicaps")
            add("Corners, Cards, Shots (Statistical Estimate)")
            if (hasRealOdds) add("Verified Bookmaker 1X2 Odds")
        }
        val stats = buildList {
            addAll(rec.availableStatistics)
            if (fx.isNotEmpty() && !contains("Live Scores")) add("Live Scores")
            if (hasRealOdds && !contains("Bookmaker Odds")) add("Bookmaker Odds")
        }
        val missingFixtures = fx.isEmpty()
        val missingStats = stats.isEmpty()
        val reason = when {
            missingFixtures && missingStats -> "No active fixtures or statistics returned by connected providers"
            missingFixtures -> "No upcoming/live fixtures in current scan window"
            missingStats -> "Detailed match statistics unavailable from free feed"
            else -> rec.missingDataReason
        }
        val status = when {
            fx.isNotEmpty() -> CompetitionStatus.ACTIVE
            else -> rec.status
        }
        return rec.copy(
            availableFixturesCount = fx.size,
            availableStatistics = stats.distinct(),
            availableBettingMarkets = if (rec.availableBettingMarkets.isNotEmpty()) rec.availableBettingMarkets else markets,
            hasMissingFixtures = missingFixtures,
            hasMissingStats = missingStats,
            missingDataReason = reason,
            status = status
        )
    }

    private fun mergeRecords(primary: CompetitionRecord, incoming: CompetitionRecord): CompetitionRecord {
        val mergedAlts = (primary.alternativeNames + incoming.alternativeNames +
            listOfNotNull(incoming.officialName.takeIf { !it.equals(primary.officialName, ignoreCase = true) }))
            .distinct()
        val mergedSeasons = (primary.availableSeasons + incoming.availableSeasons + listOfNotNull(primary.season, incoming.season))
            .distinct()
            .sortedDescending()
        val providers = (primary.dataProvider.split(" + ") + incoming.dataProvider.split(" + "))
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(" + ")
        val mergedStats = (primary.availableStatistics + incoming.availableStatistics).distinct()
        val mergedMarkets = (primary.availableBettingMarkets + incoming.availableBettingMarkets).distinct()
        val bestFixtures = maxOf(primary.availableFixturesCount, incoming.availableFixturesCount)
        val bestStatus = when {
            primary.status == CompetitionStatus.ACTIVE || incoming.status == CompetitionStatus.ACTIVE -> CompetitionStatus.ACTIVE
            primary.status != CompetitionStatus.UNKNOWN -> primary.status
            else -> incoming.status
        }
        return primary.copy(
            alternativeNames = mergedAlts,
            divisionLevel = primary.divisionLevel ?: incoming.divisionLevel,
            season = primary.season ?: incoming.season,
            availableSeasons = mergedSeasons,
            startDate = primary.startDate ?: incoming.startDate,
            endDate = primary.endDate ?: incoming.endDate,
            status = bestStatus,
            teamCount = primary.teamCount ?: incoming.teamCount,
            availableFixturesCount = bestFixtures,
            availableStatistics = mergedStats,
            availableBettingMarkets = mergedMarkets,
            dataProvider = providers,
            lastUpdatedUtc = maxOf(primary.lastUpdatedUtc, incoming.lastUpdatedUtc),
            hasMissingFixtures = bestFixtures == 0,
            hasMissingStats = mergedStats.isEmpty(),
            missingDataReason = if (bestFixtures > 0 && mergedStats.isNotEmpty()) null else primary.missingDataReason ?: incoming.missingDataReason,
            logoUrl = primary.logoUrl ?: incoming.logoUrl
        )
    }

    private fun discoverFromEspnCatalog(
        now: Long,
        fixturesBySlug: Map<String, List<FixtureSummary>>
    ): List<CompetitionRecord> {
        return supportedEspnLeagues.map { league ->
            val gender = CompetitionClassifier.inferGender(league.name, league.slug)
            val age = CompetitionClassifier.inferAgeCategory(league.name)
            val (type, div) = CompetitionClassifier.inferTypeAndDivision(league.name, "Soccer", null, league.slug)
            val conf = CompetitionClassifier.inferConfederation(league.country, league.name)
            val fxCount = fixturesBySlug[league.slug]?.size ?: 0
            val stats = buildList {
                add("Scores & Schedules")
                if (league.slug in setOf("eng.1", "esp.1", "ita.1", "ger.1", "fra.1", "ned.1", "por.1", "tur.1", "ksa.1", "egy.1", "ger.2", "ger.3")) {
                    add("Standings")
                }
                if (league.provider.contains("ESPN")) {
                    add("Box Stats")
                    add("Match Events")
                }
            }
            CompetitionRecord(
                id = "espn_${league.slug}",
                slug = league.slug,
                officialName = league.name,
                country = league.country,
                confederation = conf,
                competitionType = type,
                gender = gender,
                ageCategory = age,
                divisionLevel = div,
                season = FreeFootballParsers.currentOpenFootballSeasonFolder(),
                availableSeasons = listOf(FreeFootballParsers.currentOpenFootballSeasonFolder()),
                status = if (fxCount > 0) CompetitionStatus.ACTIVE else CompetitionStatus.UNKNOWN,
                availableFixturesCount = fxCount,
                availableStatistics = stats,
                dataProvider = league.provider,
                lastUpdatedUtc = now,
                hasMissingFixtures = fxCount == 0,
                hasMissingStats = stats.isEmpty(),
                missingDataReason = if (fxCount == 0) "No fixtures in current 4-day scan window" else null,
                logoUrl = league.logoUrl
            )
        }
    }

    private suspend fun discoverFromTheSportsDb(now: Long): List<CompetitionRecord> {
        val urls = listOf(
            "https://www.thesportsdb.com/api/v1/json/123/all_leagues.php",
            "https://www.thesportsdb.com/api/v1/json/3/all_leagues.php"
        )
        var body: String? = null
        for (url in urls) {
            body = runCatching { executeGet(url, "thesportsdb", emptyMap()) }.getOrNull()
            if (!body.isNullOrBlank() && body.contains("\"leagues\"")) break
        }
        if (body.isNullOrBlank()) return emptyList()

        return runCatching {
            val arr = JSONObject(body).optJSONArray("leagues") ?: return emptyList()
            val out = mutableListOf<CompetitionRecord>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val sport = obj.optString("strSport").trim()
                val isSoccer = sport.equals("Soccer", ignoreCase = true) ||
                    sport.equals("Football", ignoreCase = true) ||
                    sport.equals("Futsal", ignoreCase = true) ||
                    sport.equals("Beach Soccer", ignoreCase = true)
                if (!isSoccer) continue
                val id = obj.optString("idLeague").takeIf { it.isNotBlank() } ?: continue
                val name = obj.optString("strLeague").takeIf { it.isNotBlank() } ?: continue
                if (name.startsWith("_No League", ignoreCase = true)) continue
                val altRaw = obj.optString("strLeagueAlternate").takeIf { it.isNotBlank() && it != "null" }
                val alts = altRaw?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() && !it.equals(name, true) }.orEmpty()
                val country = CompetitionClassifier.inferCountryFromName(name, "International")
                val conf = CompetitionClassifier.inferConfederation(country, name)
                val gender = CompetitionClassifier.inferGender(name)
                val age = CompetitionClassifier.inferAgeCategory(name)
                val (type, div) = CompetitionClassifier.inferTypeAndDivision(name, sport)
                out.add(
                    CompetitionRecord(
                        id = "tsdb_$id",
                        slug = "tsdb_$id",
                        officialName = name,
                        alternativeNames = alts,
                        country = country,
                        confederation = conf,
                        competitionType = type,
                        gender = gender,
                        ageCategory = age,
                        divisionLevel = div,
                        status = CompetitionStatus.UNKNOWN,
                        availableStatistics = listOf("Metadata"),
                        dataProvider = "TheSportsDB",
                        lastUpdatedUtc = now,
                        hasMissingFixtures = true,
                        hasMissingStats = true,
                        missingDataReason = "Catalog metadata only — fixtures require league-specific sync"
                    )
                )
            }
            out
        }.getOrElse {
            Log.w(tag, "TheSportsDB global discovery failed: ${it.message}")
            emptyList()
        }
    }

    private suspend fun discoverFromOpenLigaDb(now: Long): List<CompetitionRecord> {
        val body = runCatching {
            executeGet("https://api.openligadb.de/getavailableleagues", "openligadb", emptyMap())
        }.getOrNull() ?: return emptyList()

        return runCatching {
            val arr = JSONArray(body)
            data class GroupAcc(
                val shortcut: String,
                val name: String,
                val seasons: MutableList<String>,
                val sportName: String
            )
            val grouped = linkedMapOf<String, GroupAcc>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val sportObj = obj.optJSONObject("sport")
                val sportName = sportObj?.optString("sportName").orEmpty()
                if (sportName.isNotBlank() &&
                    !sportName.contains("Fußball", true) &&
                    !sportName.contains("Fussball", true) &&
                    !sportName.contains("Football", true) &&
                    !sportName.contains("Soccer", true) &&
                    !sportName.contains("Futsal", true) &&
                    !sportName.contains("Beach", true)
                ) continue
                val shortcut = obj.optString("leagueShortcut").takeIf { it.isNotBlank() } ?: continue
                val name = obj.optString("leagueName").takeIf { it.isNotBlank() } ?: continue
                val season = obj.optString("leagueSeason").takeIf { it.isNotBlank() }
                val existing = grouped[shortcut]
                if (existing == null) {
                    grouped[shortcut] = GroupAcc(
                        shortcut = shortcut,
                        name = name,
                        seasons = mutableListOf<String>().apply { if (season != null) add(season) },
                        sportName = sportName
                    )
                } else if (season != null && season !in existing.seasons) {
                    existing.seasons.add(season)
                }
            }
            val currentYear = FreeFootballParsers.currentEuropeanSeasonStartYear()
            grouped.values.take(250).map { g ->
                val sortedSeasons = g.seasons.sortedDescending()
                val latestSeason = sortedSeasons.firstOrNull()
                val latestYear = latestSeason?.take(4)?.toIntOrNull()
                val isRecent = latestYear != null && latestYear >= currentYear - 1
                val cleanName = g.name.replace(Regex("\\s+20\\d{2}(/\\d{2,4})?$"), "").trim().ifBlank { g.name }
                val country = CompetitionClassifier.inferCountryFromName(cleanName, "Germany")
                val conf = CompetitionClassifier.inferConfederation(country, cleanName)
                val gender = CompetitionClassifier.inferGender(cleanName)
                val age = CompetitionClassifier.inferAgeCategory(cleanName)
                val (type, div) = CompetitionClassifier.inferTypeAndDivision(cleanName, g.sportName, null, g.shortcut)
                CompetitionRecord(
                    id = "oldb_${g.shortcut}",
                    slug = g.shortcut,
                    officialName = cleanName,
                    alternativeNames = listOfNotNull(g.name.takeIf { it != cleanName }),
                    country = country,
                    confederation = conf,
                    competitionType = type,
                    gender = gender,
                    ageCategory = age,
                    divisionLevel = div,
                    season = latestSeason,
                    availableSeasons = sortedSeasons.take(12),
                    status = if (isRecent) CompetitionStatus.ACTIVE else CompetitionStatus.INACTIVE,
                    availableStatistics = listOf("Scores", "Tables"),
                    dataProvider = "OpenLigaDB",
                    lastUpdatedUtc = now,
                    hasMissingFixtures = !isRecent,
                    hasMissingStats = false,
                    missingDataReason = if (!isRecent) "Historical competition — latest season $latestSeason" else "Fixture sync scoped to major OpenLigaDB leagues"
                )
            }
        }.getOrElse {
            Log.w(tag, "OpenLigaDB discovery failed: ${it.message}")
            emptyList()
        }
    }

    private suspend fun discoverFromApiFootball(now: Long): List<CompetitionRecord> {
        val key = apiFootballKeyProvider()?.takeIf { it.isNotBlank() && !it.startsWith("MY_") } ?: return emptyList()
        val body = runCatching {
            executeGet(
                "https://v3.football.api-sports.io/leagues",
                "api_football",
                mapOf("x-apisports-key" to key)
            )
        }.getOrNull() ?: return emptyList()

        return runCatching {
            val arr = JSONObject(body).optJSONArray("response") ?: return emptyList()
            val out = mutableListOf<CompetitionRecord>()
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val lg = item.optJSONObject("league") ?: continue
                val co = item.optJSONObject("country")
                val id = lg.optInt("id", -1).takeIf { it > 0 } ?: continue
                val name = lg.optString("name").takeIf { it.isNotBlank() } ?: continue
                val apiType = lg.optString("type")
                val logo = lg.optString("logo").takeIf { it.startsWith("https://") }
                val country = co?.optString("name")?.takeIf { it.isNotBlank() } ?: "World"
                val seasonsArr = item.optJSONArray("seasons")
                val seasons = mutableListOf<String>()
                var currentSeason: String? = null
                var startDate: String? = null
                var endDate: String? = null
                val stats = mutableListOf<String>()
                var hasOdds = false

                if (seasonsArr != null) {
                    for (s in 0 until seasonsArr.length()) {
                        val sObj = seasonsArr.optJSONObject(s) ?: continue
                        val yr = sObj.optInt("year", 0).takeIf { it > 0 }?.toString() ?: continue
                        seasons.add(yr)
                        if (sObj.optBoolean("current", false) || currentSeason == null) {
                            currentSeason = yr
                            startDate = sObj.optString("start").takeIf { it.isNotBlank() }
                            endDate = sObj.optString("end").takeIf { it.isNotBlank() }
                            val cov = sObj.optJSONObject("coverage")
                            if (cov != null) {
                                if (cov.optBoolean("standings", false)) stats.add("Standings")
                                if (cov.optBoolean("players", false)) stats.add("Player Stats")
                                if (cov.optBoolean("injuries", false)) stats.add("Injuries")
                                if (cov.optBoolean("odds", false)) {
                                    hasOdds = true
                                    stats.add("Bookmaker Odds")
                                }
                                val fCov = cov.optJSONObject("fixtures")
                                if (fCov?.optBoolean("statistics_fixtures", false) == true) stats.add("Match Stats")
                                if (fCov?.optBoolean("events", false) == true) stats.add("Events")
                                if (fCov?.optBoolean("lineups", false) == true) stats.add("Lineups")
                            }
                        }
                    }
                }
                val conf = CompetitionClassifier.inferConfederation(country, name)
                val gender = CompetitionClassifier.inferGender(name)
                val age = CompetitionClassifier.inferAgeCategory(name)
                val (type, div) = CompetitionClassifier.inferTypeAndDivision(name, "Soccer", apiType)
                out.add(
                    CompetitionRecord(
                        id = "apif_$id",
                        slug = "apif_$id",
                        officialName = name,
                        country = country,
                        confederation = conf,
                        competitionType = type,
                        gender = gender,
                        ageCategory = age,
                        divisionLevel = div,
                        season = currentSeason,
                        availableSeasons = seasons.sortedDescending().take(10),
                        startDate = startDate,
                        endDate = endDate,
                        status = if (currentSeason != null) CompetitionStatus.ACTIVE else CompetitionStatus.INACTIVE,
                        availableStatistics = stats.distinct(),
                        availableBettingMarkets = if (hasOdds) listOf("Verified Bookmaker Odds", "1X2 / Goals / BTTS / Handicaps") else emptyList(),
                        dataProvider = "API-Football",
                        lastUpdatedUtc = now,
                        hasMissingFixtures = true,
                        hasMissingStats = stats.isEmpty(),
                        logoUrl = logo
                    )
                )
            }
            out
        }.getOrElse {
            Log.w(tag, "API-Football global discovery failed: ${it.message}")
            emptyList()
        }
    }

    private suspend fun discoverFromFootballData(now: Long): List<CompetitionRecord> {
        val key = footballDataKeyProvider()?.takeIf { it.isNotBlank() && !it.startsWith("MY_") } ?: return emptyList()
        val body = runCatching {
            executeGet(
                "https://api.football-data.org/v4/competitions",
                "football_data",
                mapOf("X-Auth-Token" to key)
            )
        }.getOrNull() ?: return emptyList()

        return runCatching {
            val arr = JSONObject(body).optJSONArray("competitions") ?: return emptyList()
            val out = mutableListOf<CompetitionRecord>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val code = obj.optString("code").ifBlank { obj.optInt("id").toString() }
                val name = obj.optString("name").takeIf { it.isNotBlank() } ?: continue
                val area = obj.optJSONObject("area")?.optString("name").orEmpty().ifBlank { "World" }
                val apiType = obj.optString("type")
                val emblem = obj.optString("emblem").takeIf { it.startsWith("https://") }
                val currSeason = obj.optJSONObject("currentSeason")
                val startDate = currSeason?.optString("startDate")?.takeIf { it.isNotBlank() }
                val endDate = currSeason?.optString("endDate")?.takeIf { it.isNotBlank() }
                val seasonStr = startDate?.take(4)
                val conf = CompetitionClassifier.inferConfederation(area, name)
                val gender = CompetitionClassifier.inferGender(name)
                val age = CompetitionClassifier.inferAgeCategory(name)
                val (type, div) = CompetitionClassifier.inferTypeAndDivision(name, "Soccer", apiType)
                out.add(
                    CompetitionRecord(
                        id = "fd_$code",
                        slug = "fd_$code",
                        officialName = name,
                        country = area,
                        confederation = conf,
                        competitionType = type,
                        gender = gender,
                        ageCategory = age,
                        divisionLevel = div,
                        season = seasonStr,
                        availableSeasons = listOfNotNull(seasonStr),
                        startDate = startDate,
                        endDate = endDate,
                        status = if (currSeason != null) CompetitionStatus.ACTIVE else CompetitionStatus.INACTIVE,
                        availableStatistics = listOf("Standings", "Scorers", "Matches"),
                        dataProvider = "Football-Data.org",
                        lastUpdatedUtc = now,
                        hasMissingFixtures = true,
                        hasMissingStats = false,
                        logoUrl = emblem
                    )
                )
            }
            out
        }.getOrElse {
            Log.w(tag, "Football-Data.org global discovery failed: ${it.message}")
            emptyList()
        }
    }
}
