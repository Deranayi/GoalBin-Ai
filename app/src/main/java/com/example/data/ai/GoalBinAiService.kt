package com.example.data.ai

import android.util.Log
import com.example.core.i18n.AppLanguage
import com.example.domain.model.AiFifteenMarketOutput
import com.example.domain.model.AiMarketPrediction
import com.example.domain.model.AiReportOutput
import com.example.domain.model.EvaluatedMarket
import com.example.domain.model.FixtureSummary
import com.example.domain.model.MatchAnalysis
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.Locale

private const val TAG = "GoalBinAiService"
private const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class GoalBinAiService {

    private val matchReportSchema = Schema.obj(
        properties = mapOf(
            "recommendation" to Schema.string(description = "Primary analytical recommendation or NO BET statement"),
            "summary" to Schema.string(description = "Concise executive match overview strictly grounded in provided data"),
            "tacticalAnalysis" to Schema.string(description = "Expected tactical dynamics, tempo, and offensive/defensive balance"),
            "supportingArguments" to Schema.array(
                items = Schema.string(),
                description = "Key statistical evidence supporting the top selections"
            ),
            "counterArguments" to Schema.array(
                items = Schema.string(),
                description = "Contradictions, variance risks, or reasons against the prediction"
            ),
            "missingInformation" to Schema.array(
                items = Schema.string(),
                description = "Data gaps such as missing official lineups, bookmaker odds, or injury news"
            ),
            "confidenceExplanation" to Schema.string(description = "Explanation contrasting Prediction Confidence vs Data Confidence"),
            "riskClassification" to Schema.string(description = "LOW, MEDIUM, HIGH, or VERY_HIGH with brief reason"),
            "marketsToAvoid" to Schema.array(
                items = Schema.string(),
                description = "Specific markets to avoid due to poor value, variance, or insufficient data"
            ),
            "conclusion" to Schema.string(description = "Responsible analytical conclusion without guaranteed-win claims")
        )
    )

    private fun reportConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = matchReportSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun chatConfig(level: ThinkingLevel) = generationConfig {
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val systemPrompt = content {
        text(
            "You are GoalBin AI, an institutional football analytics and quantitative sports intelligence assistant. " +
                "STRICT RULES: " +
                "1. NEVER invent numerical probabilities, bookmaker odds, injuries, lineups, or match events. " +
                "2. ONLY interpret and explain the exact verified match data and statistical model outputs provided to you. " +
                "3. Always distinguish Prediction Confidence from Data Confidence. " +
                "4. Never promise guaranteed wins or risk-free returns. Recommend NO BET when evidence is weak. " +
                "5. Write your ENTIRE response strictly in the user's requested language (English, Persian/Farsi, or Kurdish Sorani). Do not mix languages."
        )
    }

    private val primaryReportModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL_NAME,
            generationConfig = reportConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackReportModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL_NAME,
            generationConfig = reportConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    private val primaryChatModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL_NAME,
            generationConfig = chatConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackChatModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL_NAME,
            generationConfig = chatConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    private val fifteenMarketSchema = Schema.obj(
        properties = mapOf(
            "overview" to Schema.string(description = "Brief tactical overview of the match grounded in provided data"),
            "markets" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "marketName" to Schema.string(description = "Market category e.g. 1X2 Result, Double Chance, Draw No Bet, BTTS, Over/Under 1.5, Over/Under 2.5, Over/Under 3.5, Home Team Goals, Away Team Goals, First Half Result, First Half Goals, Correct Score, Total Corners, Total Cards, Asian Handicap"),
                        "selection" to Schema.string(description = "Recommended analytical selection"),
                        "modelProbPercent" to Schema.double(description = "Model probability from 0 to 100 based strictly on stats"),
                        "fairOdds" to Schema.double(description = "Fair decimal odds = 100 / modelProbPercent"),
                        "confidence" to Schema.integer(description = "Confidence score 1 to 100"),
                        "riskLevel" to Schema.string(description = "LOW, MEDIUM, or HIGH"),
                        "reasoning" to Schema.string(description = "Concise stat-grounded rationale in target language")
                    )
                ),
                description = "Exactly 15 distinct football betting markets"
            )
        )
    )

    private fun fifteenMarketConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = fifteenMarketSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primary15MarketModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL_NAME,
            generationConfig = fifteenMarketConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallback15MarketModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL_NAME,
            generationConfig = fifteenMarketConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel, String) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary, PRIMARY_MODEL_NAME) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; switching to fallback", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; switching to fallback", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback, FALLBACK_MODEL_NAME) }
    }

    suspend fun generateStructuredMatchReport(
        analysis: MatchAnalysis,
        language: AppLanguage
    ): AiReportOutput {
        val langName = when (language) {
            AppLanguage.ENGLISH -> "English"
            AppLanguage.PERSIAN -> "Persian (Farsi)"
            AppLanguage.SORANI -> "Kurdish Sorani (using standard Sorani Arabic script)"
        }
        val f = analysis.fixture
        val topMarkets = analysis.markets.take(8).joinToString("\n") { m ->
            val evStr = m.expectedValue?.let { String.format(Locale.US, "%+.1f%%", it * 100) } ?: "N/A (no book odds)"
            "- ${m.marketName}: ${m.selectionLabel} | ModelProb=${pct(m.estimatedProbability)} | FairOdds=${d2(m.fairOdds)} | BookOdds=${m.bookmakerOdds?.let(::d2) ?: "Unavailable"} | EV=$evStr | ValueScore=${m.valueScore}/100 | PredConf=${m.predictionConfidence}/100"
        }
        val rejectedStr = analysis.rejectedMarkets.take(4).joinToString("\n") { (m, reason) ->
            "- ${m.marketName} (${m.selectionLabel}): Rejected — $reason"
        }
        val coverageStr = if (analysis.dataCoverageNotes.isEmpty()) "All core inputs present." else analysis.dataCoverageNotes.joinToString("; ")

        val prompt = """
Generate a complete, structured pre-match intelligence report strictly in $langName.

FIXTURE: ${f.homeTeam.name} vs ${f.awayTeam.name}
LEAGUE: ${f.leagueName} (${f.country})
STATUS: ${f.status.name} | DATA SOURCE: ${f.sourceProvider}
RECORD (W-D-L / Form):
- Home (${f.homeTeam.name}): ${f.homeTeam.wins ?: "?"}-${f.homeTeam.draws ?: "?"}-${f.homeTeam.losses ?: "?"} | Form: ${f.homeTeam.form ?: "Unavailable"} | Elo: ${analysis.homeElo.toInt()}
- Away (${f.awayTeam.name}): ${f.awayTeam.wins ?: "?"}-${f.awayTeam.draws ?: "?"}-${f.awayTeam.losses ?: "?"} | Form: ${f.awayTeam.form ?: "Unavailable"} | Elo: ${analysis.awayElo.toInt()}

STATISTICAL MODEL OUTPUTS (Dixon-Coles Poisson + Monte Carlo):
- Expected Goals (modeled): ${d2(analysis.expectedHomeGoals)} - ${d2(analysis.expectedAwayGoals)}
- 1X2 Probabilities: Home ${pct(analysis.homeWinProb)} | Draw ${pct(analysis.drawProb)} | Away ${pct(analysis.awayWinProb)}
- BTTS Yes: ${pct(analysis.bttsYesProb)} | Over 2.5: ${pct(analysis.over25Prob)}
- Expected Corners (modeled): ${analysis.expectedTotalCorners?.let(::d2) ?: "Unavailable"}
- Expected Cards (modeled): ${analysis.expectedTotalCards?.let(::d2) ?: "Unavailable"}
- Prediction Confidence: ${analysis.predictionConfidence}/100
- Data Confidence: ${analysis.dataConfidence}/100
- Model Uncertainty (std dev): ${d2(analysis.modelUncertainty)}
- Sample Size: ${analysis.sampleSizeMatches} matches
- Top Likely Scorelines: ${analysis.likelyScorelines.take(4).joinToString { "${it.homeGoals}-${it.awayGoals} (${pct(it.probability)})" }}

TOP EVALUATED MARKETS:
$topMarkets

REJECTED / LOW-QUALITY MARKETS:
$rejectedStr

MISSING DATA / COVERAGE NOTES:
$coverageStr

Do NOT invent any missing facts or odds. Write every JSON field strictly in $langName.
        """.trimIndent()

        val (rawJson, modelUsed) = runWithFallback(primaryReportModel, fallbackReportModel) { model, modelName ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString() to modelName
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("Gemini returned an empty structured response.")
        }

        val json = JSONObject(rawJson)
        fun arrList(key: String): List<String> {
            val arr = json.optJSONArray(key) ?: return emptyList()
            return (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }
        }

        return AiReportOutput(
            recommendation = json.optString("recommendation"),
            summary = json.optString("summary"),
            tacticalAnalysis = json.optString("tacticalAnalysis"),
            supportingArguments = arrList("supportingArguments"),
            counterArguments = arrList("counterArguments"),
            missingInformation = arrList("missingInformation"),
            confidenceExplanation = json.optString("confidenceExplanation"),
            riskClassification = json.optString("riskClassification"),
            marketsToAvoid = arrList("marketsToAvoid"),
            conclusion = json.optString("conclusion"),
            languageCode = language.code,
            generatedAtUtc = System.currentTimeMillis(),
            modelUsed = modelUsed
        )
    }

    suspend fun generate15MarketAnalysis(
        analysis: MatchAnalysis,
        language: AppLanguage
    ): AiFifteenMarketOutput {
        val langName = when (language) {
            AppLanguage.ENGLISH -> "English"
            AppLanguage.PERSIAN -> "Persian (Farsi)"
            AppLanguage.SORANI -> "Kurdish Sorani (using standard Sorani Arabic script)"
        }
        val f = analysis.fixture
        val evaluatedSummary = analysis.markets.take(15).joinToString("\n") { m ->
            "- ${m.marketName}: ${m.selectionLabel} | ModelProb=${pct(m.estimatedProbability)} | FairOdds=${d2(m.fairOdds)} | BookOdds=${m.bookmakerOdds?.let(::d2) ?: "N/A"} | Conf=${m.predictionConfidence}/100"
        }

        val prompt = """
Generate a structured 15-market football prediction breakdown strictly in $langName.
Return EXACTLY 15 distinct markets covering:
1. 1X2 Result
2. Double Chance
3. Draw No Bet
4. Both Teams To Score (BTTS)
5. Over/Under 1.5 Goals
6. Over/Under 2.5 Goals
7. Over/Under 3.5 Goals
8. Home Team Total Goals
9. Away Team Total Goals
10. First Half Result
11. First Half Goals Over/Under 0.5 or 1.5
12. Top Correct Score
13. Total Corners
14. Total Cards
15. Asian Handicap

MATCH DATA (strictly use these stats, do not invent missing facts):
Fixture: ${f.homeTeam.name} vs ${f.awayTeam.name} (${f.leagueName}, ${f.country})
Home Form: ${f.homeTeam.form ?: "N/A"} | Elo: ${analysis.homeElo.toInt()} | xG: ${d2(analysis.expectedHomeGoals)}
Away Form: ${f.awayTeam.form ?: "N/A"} | Elo: ${analysis.awayElo.toInt()} | xG: ${d2(analysis.expectedAwayGoals)}
1X2 Model Probs: Home ${pct(analysis.homeWinProb)} | Draw ${pct(analysis.drawProb)} | Away ${pct(analysis.awayWinProb)}
BTTS Yes: ${pct(analysis.bttsYesProb)} | Over 2.5: ${pct(analysis.over25Prob)}
Expected Corners: ${analysis.expectedTotalCorners?.let(::d2) ?: "N/A"} | Expected Cards: ${analysis.expectedTotalCards?.let(::d2) ?: "N/A"}
Prediction Conf: ${analysis.predictionConfidence}/100 | Data Conf: ${analysis.dataConfidence}/100
H2H: ${analysis.h2hSummary ?: "Not available"}
Bookmaker 1X2 Odds: H=${f.homeBookOdds?.let(::d2) ?: "N/A"} D=${f.drawBookOdds?.let(::d2) ?: "N/A"} A=${f.awayBookOdds?.let(::d2) ?: "N/A"}
Top Scorelines: ${analysis.likelyScorelines.take(4).joinToString { "${it.homeGoals}-${it.awayGoals} (${pct(it.probability)})" }}

QUANT MODEL MARKETS:
$evaluatedSummary

Write overview, marketName, selection, and reasoning strictly in $langName. Keep riskLevel as LOW, MEDIUM, or HIGH.
        """.trimIndent()

        val (rawJson, modelUsed) = runWithFallback(primary15MarketModel, fallback15MarketModel) { model, modelName ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString() to modelName
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("Gemini returned an empty 15-market analysis.")
        }

        val root = JSONObject(rawJson)
        val arr = root.optJSONArray("markets")
        val parsedMarkets = buildList {
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val prob = obj.optDouble("modelProbPercent", 50.0).coerceIn(1.0, 99.0)
                    val fair = obj.optDouble("fairOdds", 100.0 / prob).let { if (it.isNaN() || it <= 1.0) 100.0 / prob else it }
                    add(
                        AiMarketPrediction(
                            marketName = obj.optString("marketName").ifBlank { "Market ${i + 1}" },
                            selection = obj.optString("selection").ifBlank { "—" },
                            modelProbPercent = prob,
                            fairOdds = fair,
                            confidence = obj.optInt("confidence", analysis.predictionConfidence).coerceIn(1, 100),
                            riskLevel = obj.optString("riskLevel", "MEDIUM").uppercase(),
                            reasoning = obj.optString("reasoning")
                        )
                    )
                }
            }
        }

        return AiFifteenMarketOutput(
            fixtureId = f.id,
            overview = root.optString("overview"),
            markets = parsedMarkets,
            languageCode = language.code,
            generatedAtUtc = System.currentTimeMillis(),
            modelUsed = modelUsed
        )
    }

    suspend fun streamAssistantReply(
        userQuestion: String,
        history: List<Content>,
        fixtures: List<FixtureSummary>,
        topOpportunities: List<EvaluatedMarket>,
        language: AppLanguage,
        onDelta: (String) -> Unit
    ): String {
        val langName = when (language) {
            AppLanguage.ENGLISH -> "English"
            AppLanguage.PERSIAN -> "Persian (Farsi)"
            AppLanguage.SORANI -> "Kurdish Sorani"
        }
        val fixtureContext = fixtures.take(15).joinToString("\n") { f ->
            "- [${f.status.name}] ${f.leagueName}: ${f.homeTeam.name} vs ${f.awayTeam.name} " +
                "(${f.homeScore?.toString() ?: "-"}-${f.awayScore?.toString() ?: "-"}) | Form H:${f.homeTeam.form ?: "?"} A:${f.awayTeam.form ?: "?"} | Odds H:${f.homeBookOdds?.let(::d2) ?: "N/A"} D:${f.drawBookOdds?.let(::d2) ?: "N/A"} A:${f.awayBookOdds?.let(::d2) ?: "N/A"}"
        }.ifBlank { "No fixtures currently loaded in local cache." }

        val oppsContext = topOpportunities.take(8).joinToString("\n") { o ->
            "- ${o.homeTeam} vs ${o.awayTeam}: ${o.marketName} -> ${o.selectionLabel} | Prob=${pct(o.estimatedProbability)} | Fair=${d2(o.fairOdds)} | Book=${o.bookmakerOdds?.let(::d2) ?: "N/A"} | ValScore=${o.valueScore} | DataConf=${o.dataConfidence}"
        }.ifBlank { "No qualifying top opportunities found yet." }

        val fullPrompt = """
Respond strictly in $langName. Ground your answer ONLY in the following real application data:

CURRENT FIXTURES:
$fixtureContext

TOP RANKED OPPORTUNITIES:
$oppsContext

USER QUESTION: $userQuestion
        """.trimIndent()

        return runWithFallback(primaryChatModel, fallbackChatModel) { model, _ ->
            val chat = model.startChat(history = history)
            val sb = StringBuilder()
            chat.sendMessageStream(fullPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                    onDelta(sb.toString())
                }
            }
            sb.toString()
        }
    }

    private val translationSchema = Schema.obj(
        properties = mapOf(
            "translations" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "id" to Schema.string(description = "Exact input item id"),
                        "text" to Schema.string(description = "Accurate translation in the target language")
                    )
                ),
                description = "Translated items matching the input ids"
            )
        )
    )

    private val translationModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = translationSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = content {
                text(
                    "You are a precise sports journalism and football analytics translator. " +
                        "Translate every provided text accurately and naturally into the requested target language. " +
                        "Keep team names, player names, numbers, acronyms (xG, BTTS, 1X2, DNB, FT, HT), and exact IDs intact. " +
                        "Do NOT summarize, invent details, or add commentary."
                )
            }
        )
    }

    suspend fun translateTexts(
        items: Map<String, String>,
        targetLanguage: AppLanguage
    ): Map<String, String> {
        if (items.isEmpty()) return emptyMap()
        val langName = when (targetLanguage) {
            AppLanguage.PERSIAN -> "Persian (Farsi)"
            AppLanguage.SORANI -> "Kurdish Sorani (standard Sorani Arabic script)"
            AppLanguage.ENGLISH -> "English"
        }
        val payload = org.json.JSONArray()
        items.entries.take(24).forEach { (id, text) ->
            payload.put(
                JSONObject()
                    .put("id", id)
                    .put("text", text)
            )
        }
        val prompt = """
Translate every item's "text" field strictly into $langName. Return the exact same "id" for each item. If an item is already in $langName, keep it clean and natural in $langName.

INPUT:
$payload
        """.trimIndent()

        return try {
            val rawJson = withTimeout(20_000L) {
                val sb = StringBuilder()
                translationModel.generateContentStream(prompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }
            if (rawJson.isBlank()) return emptyMap()
            val arr = JSONObject(rawJson).optJSONArray("translations") ?: return emptyMap()
            buildMap {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val txt = obj.optString("text")
                    if (id.isNotBlank() && txt.isNotBlank() && items.containsKey(id)) {
                        put(id, txt)
                    }
                }
            }
        } catch (e: TimeoutCancellationException) {
            Log.w(TAG, "Batch translation timed out", e)
            emptyMap()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Batch translation failed", e)
            emptyMap()
        }
    }

    suspend fun translateAiReport(
        report: AiReportOutput,
        targetLanguage: AppLanguage
    ): AiReportOutput {
        if (report.languageCode == targetLanguage.code) return report
        val langName = when (targetLanguage) {
            AppLanguage.ENGLISH -> "English"
            AppLanguage.PERSIAN -> "Persian (Farsi)"
            AppLanguage.SORANI -> "Kurdish Sorani (using standard Sorani Arabic script)"
        }
        val sourceJson = JSONObject()
            .put("recommendation", report.recommendation)
            .put("summary", report.summary)
            .put("tacticalAnalysis", report.tacticalAnalysis)
            .put("supportingArguments", org.json.JSONArray(report.supportingArguments))
            .put("counterArguments", org.json.JSONArray(report.counterArguments))
            .put("missingInformation", org.json.JSONArray(report.missingInformation))
            .put("confidenceExplanation", report.confidenceExplanation)
            .put("riskClassification", report.riskClassification)
            .put("marketsToAvoid", org.json.JSONArray(report.marketsToAvoid))
            .put("conclusion", report.conclusion)

        val prompt = """
Translate this entire structured football analytics JSON report accurately and naturally into $langName.
Preserve every number, percentage, decimal odds, team name, player name, and standard acronym (xG, BTTS, 1X2, DNB, EV, LOW, MEDIUM, HIGH).
Do NOT add, remove, or invent any analytical claims.

SOURCE REPORT JSON:
$sourceJson
        """.trimIndent()

        val (rawJson, modelUsed) = runWithFallback(fallbackReportModel, fallbackReportModel) { model, modelName ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString() to modelName
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("AI returned an empty translated report.")
        }

        val json = JSONObject(rawJson)
        fun arrList(key: String, fallback: List<String>): List<String> {
            val arr = json.optJSONArray(key) ?: return fallback
            val out = (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }
            return if (out.isNotEmpty()) out else fallback
        }

        return report.copy(
            recommendation = json.optString("recommendation").ifBlank { report.recommendation },
            summary = json.optString("summary").ifBlank { report.summary },
            tacticalAnalysis = json.optString("tacticalAnalysis").ifBlank { report.tacticalAnalysis },
            supportingArguments = arrList("supportingArguments", report.supportingArguments),
            counterArguments = arrList("counterArguments", report.counterArguments),
            missingInformation = arrList("missingInformation", report.missingInformation),
            confidenceExplanation = json.optString("confidenceExplanation").ifBlank { report.confidenceExplanation },
            riskClassification = json.optString("riskClassification").ifBlank { report.riskClassification },
            marketsToAvoid = arrList("marketsToAvoid", report.marketsToAvoid),
            conclusion = json.optString("conclusion").ifBlank { report.conclusion },
            languageCode = targetLanguage.code,
            modelUsed = "${report.modelUsed} → $modelUsed"
        )
    }

    suspend fun translate15MarketOutput(
        output: AiFifteenMarketOutput,
        targetLanguage: AppLanguage
    ): AiFifteenMarketOutput {
        if (output.languageCode == targetLanguage.code) return output
        val langName = when (targetLanguage) {
            AppLanguage.ENGLISH -> "English"
            AppLanguage.PERSIAN -> "Persian (Farsi)"
            AppLanguage.SORANI -> "Kurdish Sorani (using standard Sorani Arabic script)"
        }
        val items = linkedMapOf<String, String>()
        if (output.overview.isNotBlank()) items["ov"] = output.overview
        output.markets.forEachIndexed { idx, m ->
            items["mn_$idx"] = m.marketName
            items["sl_$idx"] = m.selection
            if (m.reasoning.isNotBlank()) items["rs_$idx"] = m.reasoning
        }
        val allTranslated = mutableMapOf<String, String>()
        items.entries.chunked(24).forEach { chunk ->
            val map = chunk.associate { it.key to it.value }
            val res = translateTexts(map, targetLanguage)
            allTranslated.putAll(res)
        }
        if (allTranslated.isEmpty()) {
            throw IllegalStateException("Could not translate 15-market analysis to $langName.")
        }
        return output.copy(
            overview = allTranslated["ov"] ?: output.overview,
            markets = output.markets.mapIndexed { idx, m ->
                m.copy(
                    marketName = allTranslated["mn_$idx"] ?: m.marketName,
                    selection = allTranslated["sl_$idx"] ?: m.selection,
                    reasoning = allTranslated["rs_$idx"] ?: m.reasoning
                )
            },
            languageCode = targetLanguage.code
        )
    }

    suspend fun generateMatchupVerdict(
        analysis: MatchAnalysis,
        safeOptions: List<EvaluatedMarket>,
        normalOptions: List<EvaluatedMarket>,
        riskyOptions: List<EvaluatedMarket>,
        language: AppLanguage
    ): String {
        val langName = when (language) {
            AppLanguage.ENGLISH -> "English"
            AppLanguage.PERSIAN -> "Persian (Farsi)"
            AppLanguage.SORANI -> "Kurdish Sorani (using standard Sorani Arabic script)"
        }
        val f = analysis.fixture
        fun fmtTier(list: List<EvaluatedMarket>) = list.take(3).joinToString("; ") {
            "${it.marketName}: ${it.selectionLabel} (${pct(it.estimatedProbability)}, fair ${d2(it.fairOdds)})"
        }.ifBlank { "None" }

        val prompt = """
Write a concise, practical matchup verdict (max 5 short sentences) strictly in $langName for comparing these two football teams.
Explain the safest option, the balanced normal option, and the slightly risky higher-odds option, noting data limits clearly without guaranteeing wins.

MATCHUP: ${f.homeTeam.name} vs ${f.awayTeam.name} (${f.leagueName})
Home xG: ${d2(analysis.expectedHomeGoals)} | Away xG: ${d2(analysis.expectedAwayGoals)}
1X2 Probs: Home ${pct(analysis.homeWinProb)} | Draw ${pct(analysis.drawProb)} | Away ${pct(analysis.awayWinProb)}
BTTS Yes: ${pct(analysis.bttsYesProb)} | Over 2.5: ${pct(analysis.over25Prob)}
Data Confidence: ${analysis.dataConfidence}/100 | Prediction Confidence: ${analysis.predictionConfidence}/100
SAFE options: ${fmtTier(safeOptions)}
NORMAL options: ${fmtTier(normalOptions)}
SLIGHTLY RISKY options: ${fmtTier(riskyOptions)}
        """.trimIndent()

        return runWithFallback(primaryChatModel, fallbackChatModel) { model, _ ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString().trim()
        }
    }

    private fun pct(v: Double): String = String.format(Locale.US, "%.1f%%", v * 100.0)
    private fun d2(v: Double): String = String.format(Locale.US, "%.2f", v)
}
