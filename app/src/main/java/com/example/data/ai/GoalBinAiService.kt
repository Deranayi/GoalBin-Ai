package com.example.data.ai

import android.util.Log
import com.example.core.i18n.AppLanguage
import com.example.data.remote.PublicTranslator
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
import java.util.concurrent.ConcurrentHashMap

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

    private fun languageInstruction(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH ->
            "MANDATORY OUTPUT LANGUAGE: ENGLISH ONLY (Latin script). " +
                "Every single sentence, title, market name, selection, bullet point, and recommendation MUST be written 100% in natural English. Never switch to Persian or Kurdish."
        AppLanguage.PERSIAN ->
            "MANDATORY OUTPUT LANGUAGE: PERSIAN / FARSI ONLY (زبان فارسی، الفبای فارسی). " +
                "Every single prose value, title, summary, tactical analysis, recommendation, bullet point, market name, selection, and reasoning MUST be written 100% in natural, fluent Persian (Farsi) using Persian script. " +
                "NEVER output English sentences. Only preserve team/player names, numbers, percentages, decimal odds, standard acronyms (xG, BTTS, 1X2, DNB, EV, FT, HT), and enum codes (LOW, MEDIUM, HIGH for riskLevel)."
        AppLanguage.SORANI ->
            "MANDATORY OUTPUT LANGUAGE: KURDISH SORANI ONLY (زمانی کوردی سۆرانی، ئەلفوبێی عەرەبی سۆرانی). " +
                "Every single prose value, title, summary, tactical analysis, recommendation, bullet point, market name, selection, and reasoning MUST be written 100% in natural, fluent Central Kurdish (Sorani) using standard Sorani Arabic script (ە، ێ، ۆ، ڕ، ڵ، ڤ، گ، چ، پ، ژ). " +
                "NEVER output English sentences or Persian instead of Sorani. Only preserve team/player names, numbers, percentages, decimal odds, standard acronyms (xG, BTTS, 1X2, DNB, EV, FT, HT), and enum codes (LOW, MEDIUM, HIGH for riskLevel)."
    }

    private fun languageLabel(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> "English (Latin script)"
        AppLanguage.PERSIAN -> "Persian / Farsi (فارسی — Persian script ONLY)"
        AppLanguage.SORANI -> "Kurdish Sorani (کوردی سۆرانی — standard Sorani Arabic script ONLY)"
    }

    private fun systemPromptFor(language: AppLanguage): Content = content {
        text(
            "You are GoalBin AI, an institutional football analytics and quantitative sports intelligence assistant. " +
                languageInstruction(language) + " " +
                "STRICT RULES: " +
                "1. NEVER fabricate odds, statistics, injuries, starting lineups, weather, referee data, xGOT, player props, or match events. " +
                "2. ONLY interpret and explain the exact verified match data and statistical model outputs provided to you. Distinguish VERIFIED data, STATISTICAL ESTIMATE, and UNAVAILABLE information. " +
                "3. Organize recommendations into three independent risk tiers: LOWEST RISK, BALANCED RISK, and SLIGHTLY RISKY. Never force a pick — explicitly state NO BET when evidence or data confidence is weak. " +
                "4. Always distinguish confidence scores (1-10) from estimated probabilities (%), and Prediction Confidence from Data Confidence. " +
                "5. Never promise guaranteed wins or risk-free selections. Account for correlated markets. " +
                "6. NEVER mix languages in your response."
        )
    }

    private val translatorSystemPrompt = content {
        text(
            "You are a professional, faithful sports journalism and football analytics translator. " +
                "Your ONLY job is to translate every piece of provided text accurately and naturally into the EXACT requested target language. " +
                "STRICT RULES: " +
                "1. Translate ALL prose, headings, bullet points, and recommendations into the target language script (Persian/Arabic script for Persian and Kurdish Sorani; Latin script for English). " +
                "2. NEVER leave sentences untranslated in the source language. " +
                "3. Preserve numbers, percentages, decimal odds, club/player names, and standard abbreviations (xG, BTTS, 1X2, DNB, EV, FT, HT). " +
                "4. Do NOT add commentary, analysis, or explanations."
        )
    }

    private val reportModels = ConcurrentHashMap<String, GenerativeModel>()
    private val fifteenMarketModels = ConcurrentHashMap<String, GenerativeModel>()
    private val chatModels = ConcurrentHashMap<String, GenerativeModel>()

    private fun reportModel(language: AppLanguage, fallback: Boolean): GenerativeModel {
        val key = "${language.code}_$fallback"
        return reportModels.getOrPut(key) {
            Firebase.ai.generativeModel(
                modelName = if (fallback) FALLBACK_MODEL_NAME else PRIMARY_MODEL_NAME,
                generationConfig = reportConfig(if (fallback) ThinkingLevel.MINIMAL else ThinkingLevel.LOW),
                systemInstruction = systemPromptFor(language)
            )
        }
    }

    private fun chatModel(language: AppLanguage, fallback: Boolean): GenerativeModel {
        val key = "${language.code}_$fallback"
        return chatModels.getOrPut(key) {
            Firebase.ai.generativeModel(
                modelName = if (fallback) FALLBACK_MODEL_NAME else PRIMARY_MODEL_NAME,
                generationConfig = chatConfig(if (fallback) ThinkingLevel.MINIMAL else ThinkingLevel.LOW),
                systemInstruction = systemPromptFor(language)
            )
        }
    }

    private fun fifteenMarketModel(language: AppLanguage, fallback: Boolean): GenerativeModel {
        val key = "${language.code}_$fallback"
        return fifteenMarketModels.getOrPut(key) {
            Firebase.ai.generativeModel(
                modelName = if (fallback) FALLBACK_MODEL_NAME else PRIMARY_MODEL_NAME,
                generationConfig = fifteenMarketConfig(if (fallback) ThinkingLevel.MINIMAL else ThinkingLevel.LOW),
                systemInstruction = systemPromptFor(language)
            )
        }
    }

    private val primaryReportTranslatorModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL_NAME,
            generationConfig = reportConfig(ThinkingLevel.LOW),
            systemInstruction = translatorSystemPrompt
        )
    }

    private val fallbackReportTranslatorModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL_NAME,
            generationConfig = reportConfig(ThinkingLevel.MINIMAL),
            systemInstruction = translatorSystemPrompt
        )
    }

    private val primaryPlainTranslatorModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL_NAME,
            generationConfig = chatConfig(ThinkingLevel.LOW),
            systemInstruction = translatorSystemPrompt
        )
    }

    private val fallbackPlainTranslatorModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL_NAME,
            generationConfig = chatConfig(ThinkingLevel.MINIMAL),
            systemInstruction = translatorSystemPrompt
        )
    }

    private val fifteenMarketSchema = Schema.obj(
        properties = mapOf(
            "overview" to Schema.string(description = "Brief tactical overview of the match grounded in provided data, strictly in the locked system language"),
            "markets" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "marketName" to Schema.string(description = "Market category strictly in the locked system language"),
                        "selection" to Schema.string(description = "Recommended analytical selection strictly in the locked system language"),
                        "modelProbPercent" to Schema.double(description = "Model probability from 0 to 100 based strictly on stats"),
                        "fairOdds" to Schema.double(description = "Fair decimal odds = 100 / modelProbPercent"),
                        "confidence" to Schema.integer(description = "Confidence score 1 to 100"),
                        "riskLevel" to Schema.string(description = "LOW, MEDIUM, or HIGH"),
                        "reasoning" to Schema.string(description = "Concise stat-grounded rationale strictly in the locked system language")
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
        val langName = languageLabel(language)
        val f = analysis.fixture
        val topMarkets = analysis.markets.take(8).joinToString("\n") { m ->
            val evStr = m.expectedValue?.let { String.format(Locale.US, "%+.1f%%", it * 100) } ?: "N/A (no book odds)"
            "- ${m.marketName}: ${m.selectionLabel} | ModelProb=${pct(m.estimatedProbability)} | FairOdds=${d2(m.fairOdds)} | BookOdds=${m.bookmakerOdds?.let(::d2) ?: "Unavailable"} | EV=$evStr | ValueScore=${m.valueScore}/100 | PredConf=${m.predictionConfidence}/100"
        }
        val rejectedStr = analysis.rejectedMarkets.take(4).joinToString("\n") { (m, reason) ->
            "- ${m.marketName} (${m.selectionLabel}): Rejected — $reason"
        }
        val coverageStr = if (analysis.dataCoverageNotes.isEmpty()) "All core inputs present." else analysis.dataCoverageNotes.joinToString("; ")
        val tierSummary = listOfNotNull(
            analysis.lowestRiskRec?.let { "LOWEST RISK" to it },
            analysis.balancedRiskRec?.let { "BALANCED RISK" to it },
            analysis.slightlyRiskyRec?.let { "SLIGHTLY RISKY" to it }
        ).joinToString("\n") { (label, rec) ->
            if (rec.isNoBet || rec.market == null) {
                "- $label: NO BET (${rec.noBetReason ?: "Insufficient evidence"})"
            } else {
                val m = rec.market
                "- $label: ${m.marketName} -> ${m.selectionLabel} | Prob=${pct(m.estimatedProbability)} | Odds=${m.bookmakerOdds?.let(::d2) ?: "Unavailable (Fair ${d2(m.fairOdds)})"} | Conf=${rec.confidenceScore1to10}/10 | Source=${rec.provenance.name}"
            }
        }
        val unavailStr = analysis.unavailableMarkets.joinToString("; ") { "${it.first} (${it.second})" }.ifBlank { "None" }

        val prompt = """
OUTPUT LANGUAGE: $langName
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

THREE-TIER MODEL RECOMMENDATIONS (mention all three tiers or NO BET in recommendation/summary):
${tierSummary.ifBlank { "No qualifying tier picks." }}

TOP EVALUATED MARKETS:
$topMarkets

REJECTED / LOW-QUALITY MARKETS:
$rejectedStr

UNAVAILABLE / NOT FABRICATED MARKETS & DATA:
$unavailStr

MISSING DATA / COVERAGE NOTES:
$coverageStr

Do NOT invent any missing facts, odds, injuries, lineups, weather, referee stats, or player props. Write every JSON field strictly in $langName.
OUTPUT LANGUAGE: $langName
        """.trimIndent()

        val (rawJson, modelUsed) = runWithFallback(
            reportModel(language, fallback = false),
            reportModel(language, fallback = true)
        ) { model, modelName ->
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
        val langName = languageLabel(language)
        val f = analysis.fixture
        val evaluatedSummary = analysis.markets.take(15).joinToString("\n") { m ->
            "- ${m.marketName}: ${m.selectionLabel} | ModelProb=${pct(m.estimatedProbability)} | FairOdds=${d2(m.fairOdds)} | BookOdds=${m.bookmakerOdds?.let(::d2) ?: "N/A"} | Conf=${m.predictionConfidence}/100"
        }

        val prompt = """
OUTPUT LANGUAGE: $langName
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
OUTPUT LANGUAGE: $langName
        """.trimIndent()

        val (rawJson, modelUsed) = runWithFallback(
            fifteenMarketModel(language, fallback = false),
            fifteenMarketModel(language, fallback = true)
        ) { model, modelName ->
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
        val langName = languageLabel(language)
        val fixtureContext = fixtures.take(15).joinToString("\n") { f ->
            "- [${f.status.name}] ${f.leagueName}: ${f.homeTeam.name} vs ${f.awayTeam.name} " +
                "(${f.homeScore?.toString() ?: "-"}-${f.awayScore?.toString() ?: "-"}) | Form H:${f.homeTeam.form ?: "?"} A:${f.awayTeam.form ?: "?"} | Odds H:${f.homeBookOdds?.let(::d2) ?: "N/A"} D:${f.drawBookOdds?.let(::d2) ?: "N/A"} A:${f.awayBookOdds?.let(::d2) ?: "N/A"}"
        }.ifBlank { "No fixtures currently loaded in local cache." }

        val oppsContext = topOpportunities.take(8).joinToString("\n") { o ->
            "- ${o.homeTeam} vs ${o.awayTeam}: ${o.marketName} -> ${o.selectionLabel} | Prob=${pct(o.estimatedProbability)} | Fair=${d2(o.fairOdds)} | Book=${o.bookmakerOdds?.let(::d2) ?: "N/A"} | ValScore=${o.valueScore} | DataConf=${o.dataConfidence}"
        }.ifBlank { "No qualifying top opportunities found yet." }

        val fullPrompt = """
OUTPUT LANGUAGE: $langName
Respond strictly in $langName. Ground your answer ONLY in the following real application data:

CURRENT FIXTURES:
$fixtureContext

TOP RANKED OPPORTUNITIES:
$oppsContext

USER QUESTION: $userQuestion
OUTPUT LANGUAGE: $langName
        """.trimIndent()

        return runWithFallback(
            chatModel(language, fallback = false),
            chatModel(language, fallback = true)
        ) { model, _ ->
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

    private val fallbackTranslationModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = translationSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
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

    private fun extractJsonObject(raw: String): JSONObject {
        val cleaned = raw.trim()
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        val jsonStr = if (start >= 0 && end > start) cleaned.substring(start, end + 1) else cleaned
        return JSONObject(jsonStr)
    }

    private fun countArabicScript(text: String): Int =
        text.count {
            it in '\u0600'..'\u06FF' ||
                it in '\u0750'..'\u077F' ||
                it in '\uFB50'..'\uFDFF' ||
                it in '\uFE70'..'\uFEFF'
        }

    private fun countLatinLetters(text: String): Int =
        text.count { it in 'a'..'z' || it in 'A'..'Z' }

    private fun isLikelyInTargetLanguage(
        source: String,
        translated: String,
        target: AppLanguage
    ): Boolean {
        val dst = translated.trim()
        if (dst.isBlank()) return false
        val src = source.trim()
        val srcArabic = countArabicScript(src)
        val dstArabic = countArabicScript(dst)
        val srcLatin = countLatinLetters(src)
        val dstLatin = countLatinLetters(dst)

        return when (target) {
            AppLanguage.PERSIAN, AppLanguage.SORANI -> {
                when {
                    // Short acronyms / numbers only (e.g. "xG", "BTTS", "1X2")
                    srcLatin < 5 && srcArabic == 0 -> true
                    // Source is English/Latin prose -> must actually produce Persian/Arabic script
                    srcLatin >= 10 && srcArabic < 4 -> dstArabic >= 4 && dstLatin < srcLatin
                    // Mixed/short Latin -> require at least some Arabic/Persian script
                    srcLatin >= 5 && srcArabic == 0 -> dstArabic >= 2
                    // Source already contains Arabic/Persian script -> accept if script is still Arabic/Persian
                    else -> dstArabic > 0
                }
            }
            AppLanguage.ENGLISH -> {
                when {
                    srcArabic >= 8 -> dstLatin >= 6 && dstArabic <= (srcArabic / 2)
                    srcArabic >= 3 -> dstLatin >= 2 && dstArabic < srcArabic
                    else -> dstLatin > 0 || srcLatin == 0
                }
            }
        }
    }

    private fun targetLanguageLabel(targetLanguage: AppLanguage): String = when (targetLanguage) {
        AppLanguage.PERSIAN -> "Persian (Farsi, using Persian/Arabic script)"
        AppLanguage.SORANI -> "Kurdish Sorani (using standard Sorani Arabic script)"
        AppLanguage.ENGLISH -> "English (Latin script)"
    }

    private suspend fun streamText(model: GenerativeModel, prompt: String): String {
        val sb = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            sb.append(chunk.text.orEmpty())
        }
        return sb.toString().trim()
    }

    suspend fun translatePlainText(
        text: String,
        targetLanguage: AppLanguage,
        allowGemini: Boolean = true
    ): String {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return ""
        val langName = targetLanguageLabel(targetLanguage)
        var lastError: Exception? = null

        if (allowGemini) {
            val prompt = """
TARGET LANGUAGE: $langName
Translate the text below strictly into $langName.
Preserve team names, numbers, percentages, decimal odds, and standard acronyms (xG, BTTS, 1X2, DNB, EV).
Do NOT leave English sentences when translating to Persian or Kurdish Sorani.
Return ONLY the translated text without quotes, labels, or commentary.

TEXT:
$trimmed

OUTPUT LANGUAGE: $langName
            """.trimIndent()

            val candidates = listOf(
                primaryPlainTranslatorModel to PRIMARY_MODEL_NAME,
                fallbackPlainTranslatorModel to FALLBACK_MODEL_NAME
            )
            for ((index, pair) in candidates.withIndex()) {
                val (model, modelName) = pair
                val timeoutMs = if (index == 0) PRIMARY_TIMEOUT_MS else FALLBACK_TIMEOUT_MS
                try {
                    val result = withTimeout(timeoutMs) { streamText(model, prompt) }
                    if (PublicTranslator.isInTargetScript(trimmed, result, targetLanguage)) {
                        return result
                    }
                    Log.w(TAG, "Plain translation from $modelName was not in ${targetLanguage.code}; retrying next")
                } catch (e: TimeoutCancellationException) {
                    currentCoroutineContext().ensureActive()
                    lastError = e
                    Log.w(TAG, "Plain translation timed out on $modelName", e)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    lastError = e
                    Log.w(TAG, "Plain translation failed on $modelName: ${e.message}")
                    if (!isTransientFailure(e)) break
                }
            }
        }

        // Real public HTTP fallback (Google Translate GTX -> MyMemory)
        val fallbackResult = PublicTranslator.translateText(trimmed, targetLanguage)
        if (!fallbackResult.isNullOrBlank() && PublicTranslator.isInTargetScript(trimmed, fallbackResult, targetLanguage)) {
            return fallbackResult
        }
        throw lastError ?: IllegalStateException("Translation did not produce $langName text.")
    }

    suspend fun translateTexts(
        items: Map<String, String>,
        targetLanguage: AppLanguage,
        allowGemini: Boolean = true
    ): Map<String, String> {
        if (items.isEmpty()) return emptyMap()
        val langName = targetLanguageLabel(targetLanguage)
        val batchItems = items.entries.take(24).associate { it.key to it.value }

        suspend fun runBatch(
            model: GenerativeModel,
            modelName: String,
            timeoutMs: Long,
            subset: Map<String, String>
        ): Map<String, String> {
            val payload = org.json.JSONArray()
            subset.forEach { (id, text) ->
                payload.put(
                    JSONObject()
                        .put("id", id)
                        .put("text", text)
                )
            }
            val prompt = """
TARGET LANGUAGE: $langName
Translate every item's "text" field strictly into $langName.
Return the exact same "id" for each item.
NEVER copy the source English text untranslated when target is Persian or Kurdish Sorani.

INPUT:
$payload

OUTPUT LANGUAGE: $langName
            """.trimIndent()
            val rawJson = withTimeout(timeoutMs) { streamText(model, prompt) }
            if (rawJson.isBlank()) return emptyMap()
            val arr = extractJsonObject(rawJson).optJSONArray("translations") ?: return emptyMap()
            return buildMap {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val txt = obj.optString("text").trim()
                    val src = subset[id] ?: continue
                    if (id.isNotBlank() && PublicTranslator.isInTargetScript(src, txt, targetLanguage)) {
                        put(id, txt)
                    } else if (id.isNotBlank() && txt.isNotBlank()) {
                        Log.w(TAG, "Batch translation ($modelName) rejected untranslated item id=$id for ${targetLanguage.code}")
                    }
                }
            }
        }

        val collected = mutableMapOf<String, String>()
        if (allowGemini) {
            var shouldTryFallbackGemini = true
            try {
                collected.putAll(runBatch(translationModel, FALLBACK_MODEL_NAME, 12_000L, batchItems))
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(TAG, "Primary batch translation timed out", e)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Primary batch translation failed: ${e.message}")
                shouldTryFallbackGemini = isTransientFailure(e)
            }

            val remainingAfterPrimary = batchItems.filterKeys { !collected.containsKey(it) }
            if (shouldTryFallbackGemini && remainingAfterPrimary.isNotEmpty()) {
                try {
                    collected.putAll(runBatch(fallbackTranslationModel, PRIMARY_MODEL_NAME, 15_000L, remainingAfterPrimary))
                } catch (e: TimeoutCancellationException) {
                    currentCoroutineContext().ensureActive()
                    Log.w(TAG, "Fallback Gemini batch translation timed out", e)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Fallback Gemini batch translation failed: ${e.message}")
                }
            }
        }

        // Real public HTTP fallback for ANY items still untranslated (works even if Firebase AI / App Check fails)
        val remainingForHttp = batchItems.filterKeys { !collected.containsKey(it) }
        if (remainingForHttp.isNotEmpty()) {
            val httpTranslated = PublicTranslator.translateBatch(remainingForHttp, targetLanguage)
            collected.putAll(httpTranslated)
        }
        return collected
    }

    suspend fun translateAiReport(
        report: AiReportOutput,
        targetLanguage: AppLanguage,
        force: Boolean = false,
        allowGemini: Boolean = true
    ): AiReportOutput {
        if (!force && report.languageCode == targetLanguage.code) return report
        val langName = targetLanguageLabel(targetLanguage)
        val sourceProse = buildString {
            append(report.recommendation).append(' ')
            append(report.summary).append(' ')
            append(report.tacticalAnalysis).append(' ')
            append(report.conclusion)
        }

        var lastError: Exception? = null
        if (allowGemini) {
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
TARGET LANGUAGE: $langName
Translate ALL text values inside this structured football analytics JSON report accurately and naturally into $langName.
Keep the exact same JSON keys.
Preserve every number, percentage, decimal odds, team name, player name, and standard acronym (xG, BTTS, 1X2, DNB, EV).
NEVER leave sentences untranslated in the original language.

SOURCE REPORT JSON:
$sourceJson

OUTPUT LANGUAGE: $langName
            """.trimIndent()

            fun parseTranslated(rawJson: String, modelUsed: String): AiReportOutput? {
                if (rawJson.isBlank()) return null
                val json = extractJsonObject(rawJson)
                fun arrList(key: String, fallback: List<String>): List<String> {
                    val arr = json.optJSONArray(key) ?: return fallback
                    val out = (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }
                    return if (out.isNotEmpty()) out else fallback
                }
                val rec = json.optString("recommendation").trim()
                val sum = json.optString("summary").trim()
                val tac = json.optString("tacticalAnalysis").trim()
                val conc = json.optString("conclusion").trim()
                val translatedProse = "$rec $sum $tac $conc"
                if (!PublicTranslator.isInTargetScript(sourceProse, translatedProse, targetLanguage)) {
                    Log.w(TAG, "Report translation from $modelUsed did not pass script check for ${targetLanguage.code}")
                    return null
                }
                return report.copy(
                    recommendation = rec.ifBlank { report.recommendation },
                    summary = sum.ifBlank { report.summary },
                    tacticalAnalysis = tac.ifBlank { report.tacticalAnalysis },
                    supportingArguments = arrList("supportingArguments", report.supportingArguments),
                    counterArguments = arrList("counterArguments", report.counterArguments),
                    missingInformation = arrList("missingInformation", report.missingInformation),
                    confidenceExplanation = json.optString("confidenceExplanation").trim().ifBlank { report.confidenceExplanation },
                    riskClassification = json.optString("riskClassification").trim().ifBlank { report.riskClassification },
                    marketsToAvoid = arrList("marketsToAvoid", report.marketsToAvoid),
                    conclusion = conc.ifBlank { report.conclusion },
                    languageCode = targetLanguage.code,
                    modelUsed = if (report.modelUsed.contains("→")) "${report.modelUsed.substringBefore("→").trim()} → $modelUsed" else "${report.modelUsed} → $modelUsed"
                )
            }

            val candidates = listOf(
                primaryReportTranslatorModel to PRIMARY_MODEL_NAME,
                fallbackReportTranslatorModel to FALLBACK_MODEL_NAME
            )
            for ((index, pair) in candidates.withIndex()) {
                val (model, modelName) = pair
                val timeoutMs = if (index == 0) PRIMARY_TIMEOUT_MS else FALLBACK_TIMEOUT_MS
                try {
                    val rawJson = withTimeout(timeoutMs) { streamText(model, prompt) }
                    val parsed = parseTranslated(rawJson, modelName)
                    if (parsed != null) return parsed
                } catch (e: TimeoutCancellationException) {
                    currentCoroutineContext().ensureActive()
                    lastError = e
                    Log.w(TAG, "Report translation timed out on $modelName", e)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    lastError = e
                    Log.w(TAG, "Report translation failed on $modelName: ${e.message}")
                    if (!isTransientFailure(e)) break
                }
            }
        }

        // Field-by-field HTTP fallback so the report translates reliably even without Gemini/App Check
        val fieldMap = linkedMapOf<String, String>()
        if (report.recommendation.isNotBlank()) fieldMap["rec"] = report.recommendation
        if (report.summary.isNotBlank()) fieldMap["sum"] = report.summary
        if (report.tacticalAnalysis.isNotBlank()) fieldMap["tac"] = report.tacticalAnalysis
        if (report.confidenceExplanation.isNotBlank()) fieldMap["conf"] = report.confidenceExplanation
        if (report.riskClassification.isNotBlank()) fieldMap["risk"] = report.riskClassification
        if (report.conclusion.isNotBlank()) fieldMap["conc"] = report.conclusion
        report.supportingArguments.forEachIndexed { i, v -> if (v.isNotBlank()) fieldMap["sup_$i"] = v }
        report.counterArguments.forEachIndexed { i, v -> if (v.isNotBlank()) fieldMap["cnt_$i"] = v }
        report.missingInformation.forEachIndexed { i, v -> if (v.isNotBlank()) fieldMap["mis_$i"] = v }
        report.marketsToAvoid.forEachIndexed { i, v -> if (v.isNotBlank()) fieldMap["av_$i"] = v }

        val tr = PublicTranslator.translateBatch(fieldMap, targetLanguage)
        val combinedTranslated = listOfNotNull(tr["rec"], tr["sum"], tr["tac"], tr["conc"]).joinToString(" ")
        if (tr.isEmpty() || !PublicTranslator.isInTargetScript(sourceProse, combinedTranslated, targetLanguage)) {
            throw lastError ?: IllegalStateException("Translation did not return valid $langName text.")
        }
        return report.copy(
            recommendation = tr["rec"] ?: report.recommendation,
            summary = tr["sum"] ?: report.summary,
            tacticalAnalysis = tr["tac"] ?: report.tacticalAnalysis,
            supportingArguments = report.supportingArguments.mapIndexed { i, v -> tr["sup_$i"] ?: v },
            counterArguments = report.counterArguments.mapIndexed { i, v -> tr["cnt_$i"] ?: v },
            missingInformation = report.missingInformation.mapIndexed { i, v -> tr["mis_$i"] ?: v },
            confidenceExplanation = tr["conf"] ?: report.confidenceExplanation,
            riskClassification = tr["risk"] ?: report.riskClassification,
            marketsToAvoid = report.marketsToAvoid.mapIndexed { i, v -> tr["av_$i"] ?: v },
            conclusion = tr["conc"] ?: report.conclusion,
            languageCode = targetLanguage.code,
            modelUsed = if (report.modelUsed.contains("→")) "${report.modelUsed.substringBefore("→").trim()} → Translated" else "${report.modelUsed} → Translated"
        )
    }

    suspend fun translate15MarketOutput(
        output: AiFifteenMarketOutput,
        targetLanguage: AppLanguage,
        force: Boolean = false,
        allowGemini: Boolean = true
    ): AiFifteenMarketOutput {
        if (!force && output.languageCode == targetLanguage.code) return output
        val langName = targetLanguageLabel(targetLanguage)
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
            val res = translateTexts(map, targetLanguage, allowGemini = allowGemini)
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
        val langName = languageLabel(language)
        val f = analysis.fixture
        fun fmtTier(list: List<EvaluatedMarket>) = list.take(3).joinToString("; ") {
            "${it.marketName}: ${it.selectionLabel} (${pct(it.estimatedProbability)}, fair ${d2(it.fairOdds)})"
        }.ifBlank { "None" }

        val prompt = """
OUTPUT LANGUAGE: $langName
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
OUTPUT LANGUAGE: $langName
        """.trimIndent()

        return runWithFallback(
            chatModel(language, fallback = false),
            chatModel(language, fallback = true)
        ) { model, _ ->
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
