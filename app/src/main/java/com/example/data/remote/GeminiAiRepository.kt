package com.example.data.remote

import android.graphics.Bitmap
import android.util.Log
import com.example.core.AiRoleName
import com.example.core.DeterministicGate
import com.example.core.EvidenceItem
import com.example.core.GateVerdict
import com.example.core.Sha256Util
import com.example.core.VerificationState
import com.example.data.model.FourRoleAnalysisResult
import com.example.data.model.FourRoleStageOutput
import com.example.data.model.ScenarioAnalysisResult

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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private const val TAG = "GeminiAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private const val SYSTEM_INSTRUCTION_TEXT = """
You are ABOY JUNIOR TRADER AI, a rigorous institutional-grade financial education, market research, and quantitative analysis assistant.

Strict analytical standards:
1. Clearly distinguish verified facts, mathematical calculations, interpretations, and uncertainty.
2. Never fabricate live market prices, candles, economic actuals, news headlines, or numerical confidence scores.
3. State transparently when live licensed exchange data is unavailable and explain what data would be required.
4. For every market research request, evaluate BOTH bullish and bearish scenarios, relative evidence strength, multi-timeframe alignment (D1, H4, H1, M30, M15, M5, M1), macro/fundamental drivers, technical/structure concepts (including subjectivity limits), news/event risks, volatility, missing info, confirmation conditions, invalidation conditions, and practical research tips.
5. Never provide personalized executable buy/sell orders, real-money entry instructions, stop-loss/take-profit orders, leverage instructions, or automated trading advice. Frame all price concepts as hypothetical educational scenarios and risk calculations.
6. When reading charts, documents, or OCR output, explicitly warn that OCR and image recognition can miss subtle labels or handwritten figures.
7. Format responses cleanly with clear headings, concise bullet points, and readable math steps.
"""

class GeminiAiRepository {

    private fun chatConfig(level: ThinkingLevel) = generationConfig {
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
        maxOutputTokens = 4096
    }

    private val primaryChatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = chatConfig(ThinkingLevel.LOW),
            systemInstruction = content { text(SYSTEM_INSTRUCTION_TEXT) }
        )
    }

    private val fallbackChatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = chatConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content { text(SYSTEM_INSTRUCTION_TEXT) }
        )
    }

    private val scenarioSchema = Schema.obj(
        properties = mapOf(
            "symbol" to Schema.string(description = "Market instrument symbol or scope"),
            "conclusion" to Schema.enumeration(
                values = listOf(
                    "BULLISH SCENARIO",
                    "BEARISH SCENARIO",
                    "DEVELOPING SCENARIO",
                    "NO ESTABLISHED SETUP"
                ),
                description = "Scenario classification based on available evidence"
            ),
            "executiveSummary" to Schema.string(description = "Concise synthesis separating facts from uncertainty"),
            "bullishScenario" to Schema.string(description = "Detailed bullish case and hypothetical drivers"),
            "bearishScenario" to Schema.string(description = "Detailed bearish case and hypothetical drivers"),
            "relativeStrength" to Schema.string(description = "Qualitative comparison of bullish vs bearish evidence without fake percentage scores"),
            "higherTimeframe" to Schema.string(description = "D1 and H4 structural/macro context"),
            "lowerTimeframe" to Schema.string(description = "H1, M30, M15, M5, M1 alignment considerations and data gaps"),
            "fundamentalDrivers" to Schema.string(description = "Macro, inflation, rates, supply/demand, central bank influences"),
            "technicalDrivers" to Schema.string(description = "Trend, support/resistance, indicators, market structure and limitations"),
            "newsAndEventRisks" to Schema.string(description = "Relevant economic calendar events and geopolitical/policy risks"),
            "volatilityAssessment" to Schema.string(description = "Volatility regime and tail-risk considerations"),
            "missingInformation" to Schema.string(description = "Explicitly list missing live data, candles, or unverified inputs"),
            "confirmationConditions" to Schema.string(description = "Educational conditions researchers monitor to confirm either scenario"),
            "invalidationConditions" to Schema.string(description = "Educational invalidation concepts that would weaken each hypothesis"),
            "researchTips" to Schema.string(description = "Practical next steps for objective financial research"),
            "sources" to Schema.string(description = "Source types referenced and explicit data transparency note")
        )
    )

    private fun scenarioConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = scenarioSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryScenarioModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = scenarioConfig(ThinkingLevel.LOW),
            systemInstruction = content { text(SYSTEM_INSTRUCTION_TEXT) }
        )
    }

    private val fallbackScenarioModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = scenarioConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content { text(SYSTEM_INSTRUCTION_TEXT) }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamChatReply(
        history: List<Pair<String, String>>,
        userPrompt: String,
        images: List<Bitmap> = emptyList(),
        ocrContext: String = "",
        onChunk: (String) -> Unit
    ): String {
        val chatHistory: List<Content> = history.takeLast(12).map { (role, text) ->
            content(role = role) { text(text) }
        }

        val combinedText = buildString {
            append(userPrompt)
            if (ocrContext.isNotBlank()) {
                append("\n\n[Extracted On-Device OCR Text — verify carefully]\n")
                append(ocrContext.take(6000))
            }
        }

        val messageContent = content("user") {
            images.take(4).forEach { bmp -> image(bmp) }
            text(combinedText)
        }

        return runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val chat = model.startChat(history = chatHistory)
            val sb = StringBuilder()
            chat.sendMessageStream(messageContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                    onChunk(sb.toString())
                }
            }
            sb.toString().ifBlank {
                throw IllegalStateException("AI returned an empty response.")
            }
        }
    }

    suspend fun generateScenarioReport(
        symbol: String,
        reportType: String,
        marketContext: String,
        userQuestion: String = ""
    ): ScenarioAnalysisResult {
        val utcFmt = SimpleDateFormat("yyyy-MM-dd HH:mm 'UTC'", Locale.US)
        utcFmt.timeZone = TimeZone.getTimeZone("UTC")
        val nowStamp = utcFmt.format(Date())

        val prompt = """
            Generate a structured $reportType educational market intelligence scenario report for: $symbol.
            Provided verified app context (never invent missing figures beyond this):
            $marketContext
            Additional user focus: ${userQuestion.ifBlank { "Full multi-timeframe bullish vs bearish scenario evaluation." }}
            Current UTC Timestamp: $nowStamp

            Remember: Do not invent missing live prices, intraday candles, or percentage confidence scores.
            Never give personalized buy/sell orders or stop-loss/take-profit instructions.
        """.trimIndent()

        val jsonStr = runWithFallback(primaryScenarioModel, fallbackScenarioModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) sb.append(delta)
            }
            sb.toString()
        }

        if (jsonStr.isBlank()) throw IllegalStateException("Model returned empty JSON scenario report.")
        val json = JSONObject(jsonStr)
        return ScenarioAnalysisResult(
            symbol = json.optString("symbol", symbol),
            conclusion = json.optString("conclusion", "DEVELOPING SCENARIO"),
            executiveSummary = json.optString("executiveSummary", ""),
            bullishScenario = json.optString("bullishScenario", ""),
            bearishScenario = json.optString("bearishScenario", ""),
            relativeStrength = json.optString("relativeStrength", ""),
            higherTimeframe = json.optString("higherTimeframe", ""),
            lowerTimeframe = json.optString("lowerTimeframe", ""),
            fundamentalDrivers = json.optString("fundamentalDrivers", ""),
            technicalDrivers = json.optString("technicalDrivers", ""),
            newsAndEventRisks = json.optString("newsAndEventRisks", ""),
            volatilityAssessment = json.optString("volatilityAssessment", ""),
            missingInformation = json.optString("missingInformation", ""),
            confirmationConditions = json.optString("confirmationConditions", ""),
            invalidationConditions = json.optString("invalidationConditions", ""),
            researchTips = json.optString("researchTips", ""),
            dataTimestamp = nowStamp,
            sources = json.optString("sources", "Verified in-app feed + educational macro/technical framework")
        )
    }

    suspend fun analyzeDocumentOrImages(
        images: List<Bitmap>,
        ocrText: String,
        instruction: String,
        onChunk: (String) -> Unit
    ): String {
        val promptContent = content("user") {
            images.take(4).forEach { bmp -> image(bmp) }
            text(
                buildString {
                    append(instruction)
                    if (ocrText.isNotBlank()) {
                        append("\n\nExtracted On-Device OCR Text (may contain errors):\n")
                        append(ocrText.take(8000))
                    }
                    append("\n\nClearly separate visible facts, interpretations, extracted formulas/tables, and limitations.")
                }
            )
        }
        return runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                    onChunk(sb.toString())
                }
            }
            sb.toString().ifBlank {
                throw IllegalStateException("Vision analysis returned empty output.")
            }
        }
    }

    private val fourRoleSchema = Schema.obj(
        properties = mapOf(
            "symbol" to Schema.string(description = "Instrument symbol"),
            "conclusion" to Schema.enumeration(
                values = listOf(
                    "BULLISH SCENARIO",
                    "BEARISH SCENARIO",
                    "DEVELOPING SCENARIO",
                    "NO ESTABLISHED SETUP"
                ),
                description = "Supervisor scenario classification"
            ),
            "executiveSummary" to Schema.string(description = "Concise synthesis separating facts from uncertainty"),
            "evidenceSpecialist" to Schema.string(description = "Role 1: Objective inventory of visible chart facts, OCR caveats, feed timestamps, missing info, and discrepancies"),
            "bullishAnalyst" to Schema.string(description = "Role 2: Strongest educational bullish thesis supported by provided evidence only"),
            "bearishAnalyst" to Schema.string(description = "Role 3: Strongest educational bearish thesis supported by provided evidence only"),
            "verificationSupervisor" to Schema.string(description = "Role 4: Audit of both theses, conflicts, limits, and final PASS/DOWNGRADE/ABSTAIN rationale"),
            "timeframesSummary" to Schema.string(description = "D1, H4, H1, M30, M15, M5, M1 alignment and missing timeframe notes"),
            "confirmationConditions" to Schema.string(description = "Objective educational conditions that would reinforce either thesis"),
            "invalidationConditions" to Schema.string(description = "Objective educational conditions that would invalidate either thesis"),
            "missingInformation" to Schema.string(description = "Explicit disclosure of missing live feeds, candles, or unverified claims"),
            "sourcesAndClaims" to Schema.string(description = "Provenance summary separating verified feed data, chart OCR, library citations, and frameworks")
        )
    )

    private fun fourRoleConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = fourRoleSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryFourRoleModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = fourRoleConfig(ThinkingLevel.LOW),
            systemInstruction = content { text(SYSTEM_INSTRUCTION_TEXT) }
        )
    }

    private val fallbackFourRoleModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = fourRoleConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content { text(SYSTEM_INSTRUCTION_TEXT) }
        )
    }

    /**
     * Lean 4-Role Bounded Architecture:
     * (1) Evidence & Ingestion Specialist
     * (2) Bullish Thesis Analyst
     * (3) Bearish Thesis Analyst
     * (4) Synthesis & Verification Supervisor
     * Output is deterministically checked by [DeterministicGate].
     */
    suspend fun runFourRoleAnalysis(
        symbol: String,
        workflowLabel: String,
        attachedTimeframes: List<String>,
        missingTimeframes: List<String>,
        images: List<Pair<String, Bitmap>>,
        evidenceItems: List<EvidenceItem>,
        authorizedLibraryContext: String,
        originalSetupText: String = "",
        marketContext: String = "",
        userNote: String = ""
    ): FourRoleAnalysisResult {
        val utcFmt = SimpleDateFormat("yyyy-MM-dd HH:mm 'UTC'", Locale.US)
        utcFmt.timeZone = TimeZone.getTimeZone("UTC")
        val nowStamp = utcFmt.format(Date())

        val promptText = buildString {
            appendLine("Execute the 4-Role Institutional Research Pipeline for $symbol ($workflowLabel).")
            appendLine("Attached timeframe screenshots: ${if (attachedTimeframes.isEmpty()) "NONE (Zero-screenshot mode)" else attachedTimeframes.joinToString(", ")}")
            appendLine("Missing timeframes: ${if (missingTimeframes.isEmpty()) "NONE (Full 7/7 provided)" else missingTimeframes.joinToString(", ")}")
            appendLine("UTC Timestamp: $nowStamp")
            if (originalSetupText.isNotBlank()) {
                appendLine("\n[IMMUTABLE ORIGINAL SETUP — DO NOT REWRITE, AUDIT IT SEPARATELY]")
                appendLine(originalSetupText.take(6000))
            }
            if (marketContext.isNotBlank()) {
                appendLine("\n[VERIFIED PUBLIC MARKET CONTEXT]")
                appendLine(marketContext.take(2500))
            }
            if (authorizedLibraryContext.isNotBlank()) {
                appendLine("\n$authorizedLibraryContext")
            }
            if (userNote.isNotBlank()) {
                appendLine("\n[USER RESEARCH NOTE]\n${userNote.take(1500)}")
            }
            appendLine("\nStrict Rules:")
            appendLine("1. Separate Role 1 (Evidence), Role 2 (Bullish), Role 3 (Bearish), Role 4 (Supervisor Audit).")
            appendLine("2. Never invent prices, candle highs/lows, live news, or percentage confidence scores.")
            appendLine("3. Never output executable buy/sell/SL/TP/leverage instructions.")
            appendLine("4. If this is a Review without screenshots, explicitly state live chart conditions cannot be verified.")
            appendLine("5. In Setup Review Mode B, explicitly separate original analytical error from later market movement.")
        }

        val inputContent = content("user") {
            images.take(7).forEach { (tfLabel, bmp) ->
                text("Chart Screenshot Slot: $tfLabel")
                image(bmp)
            }
            text(promptText)
        }

        var usedModel = "gemini-4-hydrogen"
        val jsonStr = runWithFallback(primaryFourRoleModel, fallbackFourRoleModel) { model ->
            usedModel = if (model === fallbackFourRoleModel) "gemini-3.5-flash-lite" else "gemini-4-hydrogen"
            val sb = StringBuilder()
            model.generateContentStream(inputContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) sb.append(delta)
            }
            sb.toString()
        }
        if (jsonStr.isBlank()) throw IllegalStateException("4-Role AI pipeline returned empty output.")

        val json = JSONObject(jsonStr)
        val rawConclusion = json.optString("conclusion", "DEVELOPING SCENARIO")
        val execSummary = json.optString("executiveSummary", "")
        val evidenceTxt = json.optString("evidenceSpecialist", "")
        val bullishTxt = json.optString("bullishAnalyst", "")
        val bearishTxt = json.optString("bearishAnalyst", "")
        val supervisorTxt = json.optString("verificationSupervisor", "")
        val tfSummary = json.optString("timeframesSummary", "")
        val confirmation = json.optString("confirmationConditions", "")
        val invalidation = json.optString("invalidationConditions", "")
        val missingInfo = json.optString("missingInformation", "")
        val sourcesTxt = json.optString("sourcesAndClaims", "")

        val gate = DeterministicGate.evaluateAnalysis(
            proposedConclusion = rawConclusion,
            bodyText = "$execSummary\n$evidenceTxt\n$bullishTxt\n$bearishTxt\n$supervisorTxt",
            evidenceItems = evidenceItems,
            missingInformationText = missingInfo,
            requireAllVerifiedForStrongBias = missingTimeframes.isNotEmpty()
        )

        val effectiveVerifState = when {
            gate.verdict == GateVerdict.ABSTAIN -> VerificationState.UNVERIFIED
            evidenceItems.any { it.verificationState == VerificationState.CONFLICTED } -> VerificationState.CONFLICTED
            missingTimeframes.isNotEmpty() -> VerificationState.PARTIALLY_VERIFIED
            evidenceItems.any { it.verificationState == VerificationState.VERIFIED } -> VerificationState.VERIFIED
            else -> VerificationState.PARTIALLY_VERIFIED
        }

        val hashInput = "$symbol|$workflowLabel|${gate.effectiveConclusion}|$execSummary|$evidenceTxt|$bullishTxt|$bearishTxt|$supervisorTxt|$nowStamp"

        return FourRoleAnalysisResult(
            symbol = json.optString("symbol", symbol),
            conclusion = gate.effectiveConclusion,
            executiveSummary = execSummary,
            evidenceStage = FourRoleStageOutput(AiRoleName.EVIDENCE_INGESTION.displayName, evidenceTxt, effectiveVerifState.label),
            bullishStage = FourRoleStageOutput(AiRoleName.BULLISH_ANALYST.displayName, bullishTxt, "Hypothetical Upside Thesis"),
            bearishStage = FourRoleStageOutput(AiRoleName.BEARISH_ANALYST.displayName, bearishTxt, "Hypothetical Downside Thesis"),
            supervisorStage = FourRoleStageOutput(AiRoleName.VERIFICATION_SUPERVISOR.displayName, supervisorTxt, "Gate: ${gate.verdict.label}"),
            timeframesSummary = tfSummary,
            confirmationConditions = confirmation,
            invalidationConditions = invalidation,
            missingInformation = missingInfo.ifBlank {
                if (missingTimeframes.isNotEmpty()) "Missing timeframes: ${missingTimeframes.joinToString(", ")}" else "None flagged beyond live feed licensing limits."
            },
            sourcesAndClaims = sourcesTxt,
            gateVerdict = gate.verdict,
            gateSummary = gate.summary,
            gateIssues = gate.issues.map { "[${it.severity}] ${it.message}" },
            verificationState = effectiveVerifState,
            dataTimestamp = nowStamp,
            contentHash = Sha256Util.hex(hashInput).take(24),
            modelUsed = usedModel
        )
    }
}
