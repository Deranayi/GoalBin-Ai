package com.example.domain.model

enum class Confederation(val displayName: String, val fullName: String) {
    UEFA("UEFA", "Europe"),
    AFC("AFC", "Asia"),
    CAF("CAF", "Africa"),
    CONCACAF("CONCACAF", "North & Central America"),
    CONMEBOL("CONMEBOL", "South America"),
    OFC("OFC", "Oceania"),
    GLOBAL("GLOBAL", "Worldwide / FIFA")
}

enum class CompetitionType(val displayName: String) {
    FIRST_DIVISION("1st Division League"),
    SECOND_DIVISION("2nd Division League"),
    THIRD_DIVISION("3rd Division League"),
    FOURTH_DIVISION("4th Division League"),
    LOWER_DIVISION("5th+ / Lower Division"),
    REGIONAL_STATE_LEAGUE("Regional / State League"),
    DOMESTIC_CUP("Domestic Cup"),
    LEAGUE_CUP("League Cup"),
    SUPER_CUP("Super Cup"),
    FEDERATION_CUP("Federation Cup"),
    INTERNATIONAL_CLUB("International Club"),
    NATIONAL_TEAM("National Team"),
    WORLD_CUP_QUALIFIER("World Cup Qualifier"),
    CONTINENTAL_CHAMPIONSHIP("Continental Championship"),
    INTERNATIONAL_FRIENDLY("International Friendly"),
    CLUB_FRIENDLY("Club Friendly"),
    WOMENS("Women's Competition"),
    YOUTH("Youth Competition"),
    RESERVE_DEVELOPMENT("Reserve & Development"),
    PLAYOFF("Promotion / Relegation Play-off"),
    PRESEASON_INVITATIONAL("Preseason / Invitational"),
    FUTSAL("Futsal"),
    BEACH_SOCCER("Beach Soccer"),
    OTHER("Other Football Competition")
}

enum class CompetitionGender(val displayName: String) {
    MEN("Men"),
    WOMEN("Women"),
    MIXED("Mixed"),
    UNKNOWN("Unspecified")
}

enum class AgeCategory(val displayName: String) {
    SENIOR("Senior"),
    U23("U23"),
    U21("U21"),
    U20("U20"),
    U19("U19"),
    U18("U18"),
    U17("U17"),
    YOUTH("Youth"),
    RESERVE("Reserve / B-Team")
}

enum class CompetitionStatus(val displayName: String) {
    ACTIVE("Active"),
    INACTIVE("Inactive"),
    UPCOMING("Upcoming"),
    COMPLETED("Completed"),
    RENAMED("Renamed"),
    DISCONTINUED("Discontinued"),
    UNKNOWN("Unknown")
}

enum class DiscoveryChangeType(val displayName: String) {
    NONE("Unchanged"),
    NEW("New"),
    RENAMED("Renamed"),
    UPDATED("Updated"),
    DISCONTINUED("Discontinued")
}

data class CompetitionRecord(
    val id: String,
    val slug: String,
    val officialName: String,
    val alternativeNames: List<String> = emptyList(),
    val country: String,
    val confederation: Confederation,
    val competitionType: CompetitionType,
    val gender: CompetitionGender = CompetitionGender.MEN,
    val ageCategory: AgeCategory = AgeCategory.SENIOR,
    val divisionLevel: Int? = null,
    val season: String? = null,
    val availableSeasons: List<String> = emptyList(),
    val startDate: String? = null,
    val endDate: String? = null,
    val status: CompetitionStatus = CompetitionStatus.UNKNOWN,
    val teamCount: Int? = null,
    val availableFixturesCount: Int = 0,
    val availableStatistics: List<String> = emptyList(),
    val availableBettingMarkets: List<String> = emptyList(),
    val dataProvider: String,
    val lastUpdatedUtc: Long,
    val hasMissingFixtures: Boolean = true,
    val hasMissingStats: Boolean = true,
    val missingDataReason: String? = null,
    val logoUrl: String? = null,
    val discoveryChange: DiscoveryChangeType = DiscoveryChangeType.NONE
)
