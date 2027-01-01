package com.example.domain.analytics

import com.example.domain.model.AgeCategory
import com.example.domain.model.CompetitionGender
import com.example.domain.model.CompetitionType
import com.example.domain.model.Confederation
import java.text.Normalizer
import java.util.Locale

/**
 * Classifies football competitions across all 6 FIFA confederations, gender,
 * age category, division level (nullable), and 22+ competition categories.
 */
object CompetitionClassifier {

    private val uefaCountries = setOf(
        "albania", "andorra", "armenia", "austria", "azerbaijan", "belarus", "belgium",
        "bosnia", "bosnia and herzegovina", "bulgaria", "croatia", "cyprus", "czech", "czechia",
        "czech republic", "denmark", "england", "estonia", "faroe islands", "finland", "france",
        "georgia", "germany", "gibraltar", "greece", "hungary", "iceland", "ireland", "israel",
        "italy", "kazakhstan", "kosovo", "latvia", "liechtenstein", "lithuania", "luxembourg",
        "malta", "moldova", "montenegro", "netherlands", "holland", "north macedonia", "macedonia",
        "northern ireland", "norway", "poland", "portugal", "romania", "russia", "san marino",
        "scotland", "serbia", "slovakia", "slovenia", "spain", "sweden", "switzerland", "turkey",
        "ukraine", "wales", "europe", "uk", "united kingdom", "great britain"
    )

    private val afcCountries = setOf(
        "afghanistan", "australia", "bahrain", "bangladesh", "bhutan", "brunei", "cambodia",
        "china", "chinese taipei", "taiwan", "guam", "hong kong", "india", "indonesia", "iran",
        "iraq", "japan", "jordan", "kuwait", "kyrgyzstan", "laos", "lebanon", "macau", "malaysia",
        "maldives", "mongolia", "myanmar", "nepal", "north korea", "oman", "pakistan", "palestine",
        "philippines", "qatar", "saudi arabia", "singapore", "south korea", "korea", "sri lanka",
        "syria", "tajikistan", "thailand", "timor-leste", "turkmenistan", "uae",
        "united arab emirates", "uzbekistan", "vietnam", "yemen", "asia", "middle east"
    )

    private val cafCountries = setOf(
        "algeria", "angola", "benin", "botswana", "burkina faso", "burundi", "cameroon",
        "cape verde", "cabo verde", "central african republic", "chad", "comoros", "congo",
        "dr congo", "djibouti", "egypt", "equatorial guinea", "eritrea", "eswatini", "ethiopia",
        "gabon", "gambia", "ghana", "guinea", "guinea-bissau", "ivory coast", "cote d'ivoire",
        "kenya", "lesotho", "liberia", "libya", "madagascar", "malawi", "mali", "mauritania",
        "mauritius", "morocco", "mozambique", "namibia", "niger", "nigeria", "rwanda",
        "sao tome", "senegal", "seychelles", "sierra leone", "somalia", "south africa",
        "south sudan", "sudan", "tanzania", "togo", "tunisia", "uganda", "zambia", "zimbabwe",
        "africa"
    )

    private val concacafCountries = setOf(
        "anguilla", "antigua", "aruba", "bahamas", "barbados", "belize", "bermuda", "canada",
        "cayman islands", "costa rica", "cuba", "curacao", "dominica", "dominican republic",
        "el salvador", "grenada", "guadeloupe", "guatemala", "guyana", "haiti", "honduras",
        "jamaica", "martinique", "mexico", "montserrat", "nicaragua", "panama", "puerto rico",
        "saint kitts", "saint lucia", "saint vincent", "suriname", "trinidad", "trinidad and tobago",
        "usa", "united states", "us", "north america", "central america", "caribbean",
        "north & central america"
    )

    private val conmebolCountries = setOf(
        "argentina", "bolivia", "brazil", "chile", "colombia", "ecuador", "paraguay", "peru",
        "uruguay", "venezuela", "south america"
    )

    private val ofcCountries = setOf(
        "american samoa", "cook islands", "fiji", "new caledonia", "new zealand",
        "papua new guinea", "samoa", "solomon islands", "tahiti", "tonga", "vanuatu", "oceania"
    )

    fun inferConfederation(country: String, name: String): Confederation {
        val c = country.trim().lowercase(Locale.US)
        val n = name.trim().lowercase(Locale.US)
        return when {
            "uefa" in n || c in uefaCountries -> Confederation.UEFA
            "afc" in n || "asian" in n || c in afcCountries -> Confederation.AFC
            "caf" in n || "african" in n || c in cafCountries -> Confederation.CAF
            "concacaf" in n || "gold cup" in n || c in concacafCountries -> Confederation.CONCACAF
            "conmebol" in n || "libertadores" in n || "sudamericana" in n || "copa america" in n || c in conmebolCountries -> Confederation.CONMEBOL
            "ofc" in n || c in ofcCountries -> Confederation.OFC
            "world cup" in n || "fifa" in n || "olympic" in n || "international" in n || c == "world" -> Confederation.GLOBAL
            else -> {
                val combined = "$c $n"
                when {
                    uefaCountries.any { it.length >= 4 && combined.contains(it) } -> Confederation.UEFA
                    afcCountries.any { it.length >= 4 && combined.contains(it) } -> Confederation.AFC
                    cafCountries.any { it.length >= 4 && combined.contains(it) } -> Confederation.CAF
                    conmebolCountries.any { it.length >= 4 && combined.contains(it) } -> Confederation.CONMEBOL
                    concacafCountries.any { it.length >= 4 && combined.contains(it) } -> Confederation.CONCACAF
                    ofcCountries.any { it.length >= 4 && combined.contains(it) } -> Confederation.OFC
                    else -> Confederation.GLOBAL
                }
            }
        }
    }

    fun inferCountryFromName(name: String, fallback: String = "International"): String {
        val n = name.lowercase(Locale.US)
        return when {
            "english" in n || "premier league" == n || "efl " in n || "fa cup" in n || "wsl" in n -> "England"
            "spanish" in n || "la liga" in n || "copa del rey" in n || "segunda division" in n -> "Spain"
            "italian" in n || "serie a" in n || "serie b" in n || "coppa italia" in n -> "Italy"
            "german" in n || "bundesliga" in n || "dfb" in n || "3. liga" in n || "regionalliga" in n || "oberliga" in n -> "Germany"
            "french" in n || "ligue 1" in n || "ligue 2" in n || "coupe de france" in n -> "France"
            "dutch" in n || "eredivisie" in n || "eerste divisie" in n -> "Netherlands"
            "portuguese" in n || "primeira liga" in n || "taca de portugal" in n -> "Portugal"
            "turkish" in n || "super lig" in n -> "Turkey"
            "scottish" in n || "scotland" in n -> "Scotland"
            "belgian" in n || "jupiler" in n -> "Belgium"
            "brazilian" in n || "brasileiro" in n || "brasileirao" in n || "paulista" in n || "carioca" in n -> "Brazil"
            "argentin" in n || "copa de la liga" in n -> "Argentina"
            "colombian" in n || "primera a" in n -> "Colombia"
            "chilean" in n -> "Chile"
            "uruguayan" in n -> "Uruguay"
            "mexican" in n || "liga mx" in n -> "Mexico"
            "american" in n || "major league soccer" in n || "mls" in n || "nwsl" in n || "usl" in n -> "USA"
            "canadian" in n || "canada" in n -> "Canada"
            "saudi" in n -> "Saudi Arabia"
            "persian gulf" in n || "iran" in n || "azadegan" in n -> "Iran"
            "iraq" in n -> "Iraq"
            "uae" in n || "emirates" in n -> "UAE"
            "qatar" in n -> "Qatar"
            "japanese" in n || "j1" in n || "j2" in n || "j-league" in n || "j league" in n -> "Japan"
            "korean" in n || "k league" in n -> "South Korea"
            "chinese" in n || "china" in n -> "China"
            "indian" in n || "isl" in n || "i-league" in n -> "India"
            "a-league" in n || "australian" in n -> "Australia"
            "new zealand" in n -> "New Zealand"
            "egypt" in n -> "Egypt"
            "morocc" in n || "botola" in n -> "Morocco"
            "tunis" in n -> "Tunisia"
            "alger" in n -> "Algeria"
            "south africa" in n || "psl" in n -> "South Africa"
            "nigeria" in n -> "Nigeria"
            "ghana" in n -> "Ghana"
            "kenya" in n -> "Kenya"
            "uefa" in n -> "Europe"
            "afc" in n -> "Asia"
            "caf" in n -> "Africa"
            "conmebol" in n || "libertadores" in n || "sudamericana" in n -> "South America"
            "concacaf" in n -> "North & Central America"
            "ofc" in n -> "Oceania"
            else -> {
                val allKnown = (uefaCountries + afcCountries + cafCountries + concacafCountries + conmebolCountries + ofcCountries)
                    .filter { it.length >= 4 && it !in setOf("asia", "europe", "africa", "oceania", "world") }
                    .sortedByDescending { it.length }
                val hit = allKnown.firstOrNull { Regex("\\b${Regex.escape(it)}\\b").containsMatchIn(n) }
                hit?.split(" ")?.joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } } ?: fallback
            }
        }
    }

    fun inferGender(name: String, rawGenderHint: String? = null): CompetitionGender {
        val n = name.lowercase(Locale.US)
        val hint = rawGenderHint.orEmpty().lowercase(Locale.US)
        return when {
            hint.contains("women") || hint.contains("female") -> CompetitionGender.WOMEN
            hint.contains("mixed") -> CompetitionGender.MIXED
            Regex("\\b(women|womens|women's|woman|fem|femenina|feminino|feminin|féminin|femminile|frauen|damen|dames|ladies|wsl|nwsl|uwcl|w-league|w league|nadeshiko|liga f)\\b").containsMatchIn(n) ->
                CompetitionGender.WOMEN
            n.contains("(w)") || n.endsWith(" w") || n.contains(".w.") -> CompetitionGender.WOMEN
            else -> CompetitionGender.MEN
        }
    }

    fun inferAgeCategory(name: String): AgeCategory {
        val n = name.lowercase(Locale.US)
        return when {
            Regex("\\bu[- ]?17\\b").containsMatchIn(n) -> AgeCategory.U17
            Regex("\\bu[- ]?18\\b").containsMatchIn(n) -> AgeCategory.U18
            Regex("\\bu[- ]?19\\b").containsMatchIn(n) -> AgeCategory.U19
            Regex("\\bu[- ]?20\\b").containsMatchIn(n) -> AgeCategory.U20
            Regex("\\bu[- ]?21\\b").containsMatchIn(n) -> AgeCategory.U21
            Regex("\\bu[- ]?23\\b").containsMatchIn(n) -> AgeCategory.U23
            Regex("\\b(youth|juniors|junior|academy|primavera|juvenil|sub[- ]?\\d+|junioren|a-junioren|b-junioren)\\b").containsMatchIn(n) -> AgeCategory.YOUTH
            Regex("\\b(reserve|reserves|development|pl2|b team|ii|2nd team|next pro)\\b").containsMatchIn(n) -> AgeCategory.RESERVE
            else -> AgeCategory.SENIOR
        }
    }

    fun inferTypeAndDivision(
        name: String,
        sportHint: String? = null,
        apiTypeHint: String? = null,
        slug: String = ""
    ): Pair<CompetitionType, Int?> {
        val n = name.lowercase(Locale.US)
        val s = sportHint.orEmpty().lowercase(Locale.US)
        val t = apiTypeHint.orEmpty().lowercase(Locale.US)
        val sl = slug.lowercase(Locale.US)

        if ("futsal" in s || "futsal" in n) return CompetitionType.FUTSAL to null
        if ("beach" in s || "beach soccer" in n || "beach football" in n) return CompetitionType.BEACH_SOCCER to null

        if (inferAgeCategory(name) == AgeCategory.RESERVE) return CompetitionType.RESERVE_DEVELOPMENT to null
        if (inferAgeCategory(name) != AgeCategory.SENIOR) return CompetitionType.YOUTH to null

        if ("play-off" in n || "playoff" in n || "relegation" in n || "promotion" in n) return CompetitionType.PLAYOFF to null
        if ("pre-season" in n || "preseason" in n || "invitational" in n || "international champions cup" in n || "emirates cup" in n) {
            return CompetitionType.PRESEASON_INVITATIONAL to null
        }
        if ("world cup" in n && ("qual" in n || "wcq" in n)) return CompetitionType.WORLD_CUP_QUALIFIER to null
        if ("friendly" in n || "friendlies" in n || "testspiel" in n) {
            return if ("club" in n) CompetitionType.CLUB_FRIENDLY to null else CompetitionType.INTERNATIONAL_FRIENDLY to null
        }
        if ("super cup" in n || "supercopa" in n || "supercoppa" in n || "supercoupe" in n || "supercup" in n || "community shield" in n || "recopa" in n) {
            return CompetitionType.SUPER_CUP to null
        }
        if ("league cup" in n || "efl cup" in n || "carabao" in n || "taca da liga" in n || "coupe de la ligue" in n || "nabisco" in n || "j.league cup" in n || "levain" in n) {
            return CompetitionType.LEAGUE_CUP to null
        }
        if ("federation cup" in n || "confederation cup" in n || "federation" in n && "cup" in n) {
            return if ("caf" in n) CompetitionType.INTERNATIONAL_CLUB to null else CompetitionType.FEDERATION_CUP to null
        }
        if ("champions league" in n || "europa league" in n || "conference league" in n || "libertadores" in n || "sudamericana" in n || "champions cup" in n || "club world cup" in n) {
            return CompetitionType.INTERNATIONAL_CLUB to null
        }
        if ("euro " in n || "european championship" in n || "copa america" in n || "asian cup" in n || "afcon" in n || "africa cup" in n || "gold cup" in n || "ofc nations" in n || "nations league" in n) {
            return CompetitionType.CONTINENTAL_CHAMPIONSHIP to null
        }
        if ("world cup" in n || "olympic" in n || "fifa" in n) {
            return CompetitionType.NATIONAL_TEAM to null
        }
        if (inferGender(name) == CompetitionGender.WOMEN) {
            val div = inferDivisionLevel(n, sl)
            return CompetitionType.WOMENS to div
        }
        if ("regionalliga" in n || "oberliga" in n || "state" in n || "regional" in n || "county" in n || "landesliga" in n || "verbandsliga" in n || "bezirksliga" in n || "paulista" in n || "carioca" in n || "mineiro" in n || "gaucho" in n || "national league north" in n || "national league south" in n) {
            return CompetitionType.REGIONAL_STATE_LEAGUE to inferDivisionLevel(n, sl)
        }
        if (t == "cup" || Regex("\\b(cup|copa|coppa|coupe|pokal|taca|taça|kupa|kubok|beker|dfb|fa cup)\\b").containsMatchIn(n)) {
            return CompetitionType.DOMESTIC_CUP to null
        }

        val div = inferDivisionLevel(n, sl)
        val type = when (div) {
            1 -> CompetitionType.FIRST_DIVISION
            2 -> CompetitionType.SECOND_DIVISION
            3 -> CompetitionType.THIRD_DIVISION
            4 -> CompetitionType.FOURTH_DIVISION
            5, 6, 7, 8, 9 -> CompetitionType.LOWER_DIVISION
            else -> CompetitionType.OTHER
        }
        return type to div
    }

    private fun inferDivisionLevel(nameLower: String, slugLower: String): Int? {
        if (slugLower.endsWith(".1") || slugLower.endsWith(".w.1")) return 1
        if (slugLower.endsWith(".2") || slugLower.endsWith(".w.2")) return 2
        if (slugLower.endsWith(".3")) return 3
        if (slugLower.endsWith(".4")) return 4
        if (slugLower.endsWith(".5")) return 5
        return when {
            Regex("\\b(5th|fifth|5\\. liga|national league|oberliga|serie d)\\b").containsMatchIn(nameLower) -> 5
            Regex("\\b(4th|fourth|league two|4\\. liga|regionalliga|segunda federacion|national 2)\\b").containsMatchIn(nameLower) -> 4
            Regex("\\b(3rd|third|league one|3\\. liga|serie c|primera federacion|national 1|3\\. division|segunda b)\\b").containsMatchIn(nameLower) -> 3
            Regex("\\b(2nd|second|championship|2\\. bundesliga|la liga 2|segunda|serie b|ligue 2|eerste divisie|liga portugal 2|j2|k league 2|division 2|1\\. division|azadegan|usl championship|primera b)\\b").containsMatchIn(nameLower) -> 2
            Regex("\\b(premier|la liga|serie a|bundesliga|ligue 1|eredivisie|primeira liga|super lig|super league|pro league|ekstraklasa|allsvenskan|eliteserien|superliga|premiership|j1|k league 1|a-league|mls|liga mx|brasileirao|brasileiro serie a|liga profesional|primera division|primera a|1st division|first division|division 1)\\b").containsMatchIn(nameLower) -> 1
            else -> null
        }
    }

    fun canonicalKey(country: String, name: String, gender: CompetitionGender, age: AgeCategory, type: CompetitionType): String {
        val cNorm = normalizeToken(country)
        val nNorm = normalizeToken(name)
        val sportSuffix = when (type) {
            CompetitionType.FUTSAL -> "_futsal"
            CompetitionType.BEACH_SOCCER -> "_beach"
            else -> ""
        }
        return "${cNorm}_${nNorm}_${gender.name}_${age.name}$sportSuffix"
    }

    fun normalizeToken(raw: String): String {
        val ascii = Normalizer.normalize(raw.lowercase(Locale.US), Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        return ascii
            .replace(Regex("[^a-z0-9]"), "")
            .trim()
    }
}
