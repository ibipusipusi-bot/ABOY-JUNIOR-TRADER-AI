package com.example.core

import kotlin.math.abs
import kotlin.math.roundToInt

data class GateIssue(
    val code: String,
    val severity: String, // INFO, WARNING, CRITICAL
    val message: String
)

data class GateResult(
    val verdict: GateVerdict,
    val issues: List<GateIssue>,
    val effectiveConclusion: String,
    val summary: String,
    val passedMathChecks: Boolean,
    val passedSafetyChecks: Boolean
)

/**
 * Deterministic pre-render & mathematical verification gate.
 * Never invents missing figures; downgrades or abstains when unsupported claims,
 * conflicting evidence, or invalid numbers are detected.
 */
object DeterministicGate {
    private val prohibitedOrderPatterns = listOf(
        Regex("\\b(buy now|sell now|guaranteed profit|100% win|risk[- ]?free trade|sure shot)\\b", RegexOption.IGNORE_CASE),
        Regex("\\b(execute market order|place buy limit at|place sell stop at|use \\d+x leverage now)\\b", RegexOption.IGNORE_CASE)
    )
    private val fakeConfidenceRegex = Regex("\\b(9\\d|100)%\\s*(confidence|accuracy|win rate|certainty)\\b", RegexOption.IGNORE_CASE)

    fun evaluateAnalysis(
        proposedConclusion: String,
        bodyText: String,
        evidenceItems: List<EvidenceItem>,
        missingInformationText: String,
        priceHigh: Double? = null,
        priceLow: Double? = null,
        priceLatest: Double? = null,
        requireAllVerifiedForStrongBias: Boolean = true
    ): GateResult {
        val issues = mutableListOf<GateIssue>()
        var mathOk = true
        var safetyOk = true

        // 1. Price / math integrity checks
        listOfNotNull(priceHigh, priceLow, priceLatest).forEach { v ->
            if (v.isNaN() || v.isInfinite() || v <= 0.0) {
                mathOk = false
                issues.add(GateIssue("INVALID_PRICE", "CRITICAL", "Detected non-finite or non-positive numerical price ($v)."))
            }
        }
        if (priceHigh != null && priceLow != null && priceHigh < priceLow) {
            mathOk = false
            issues.add(GateIssue("INVERTED_RANGE", "CRITICAL", "Reported high ($priceHigh) is lower than low ($priceLow)."))
        }
        if (priceLatest != null && priceHigh != null && priceLow != null && priceHigh > priceLow) {
            if (priceLatest > priceHigh * 1.25 || priceLatest < priceLow * 0.75) {
                issues.add(GateIssue("OUTLIER_PRICE", "WARNING", "Latest price deviates >25% outside the stated high/low range."))
            }
        }

        // 2. Evidence state checks
        val hasConflict = evidenceItems.any { it.verificationState == VerificationState.CONFLICTED }
        val hasStale = evidenceItems.any { it.verificationState == VerificationState.STALE }
        val hasMissing = evidenceItems.any { it.verificationState == VerificationState.MISSING } ||
            missingInformationText.contains("unavailable", ignoreCase = true) ||
            missingInformationText.contains("missing", ignoreCase = true)
        val verifiedCount = evidenceItems.count { it.verificationState == VerificationState.VERIFIED }

        if (hasConflict) {
            issues.add(GateIssue("CONFLICTED_EVIDENCE", "WARNING", "Conflicting evidence sources detected; thesis downgraded until reconciled."))
        }
        if (hasStale) {
            issues.add(GateIssue("STALE_INPUT", "WARNING", "One or more inputs are stale or cached reference snapshots."))
        }
        if (hasMissing) {
            issues.add(GateIssue("MISSING_DATA", "INFO", "Analysis discloses missing or licensed-only data inputs."))
        }
        if (evidenceItems.isEmpty()) {
            issues.add(GateIssue("NO_EVIDENCE_ITEMS", "WARNING", "No structured evidence items attached to claim ledger."))
        }

        // 3. Prohibited order-execution / hype-confidence language checks
        val combined = "$proposedConclusion\n$bodyText"
        for (pattern in prohibitedOrderPatterns) {
            val match = pattern.find(combined)
            if (match != null) {
                safetyOk = false
                issues.add(
                    GateIssue(
                        "ORDER_OR_GUARANTEE_LANGUAGE",
                        "CRITICAL",
                        "Flagged prohibited execution/guarantee wording: '${match.value}'."
                    )
                )
            }
        }
        val confMatch = fakeConfidenceRegex.find(combined)
        if (confMatch != null) {
            safetyOk = false
            issues.add(
                GateIssue(
                    "UNSUPPORTED_CONFIDENCE_PCT",
                    "WARNING",
                    "Flagged unsupported numerical certainty statement: '${confMatch.value}'."
                )
            )
        }

        // 4. Verdict synthesis
        val criticalMath = issues.any { it.severity == "CRITICAL" && it.code in setOf("INVALID_PRICE", "INVERTED_RANGE") }
        val criticalSafety = issues.any { it.severity == "CRITICAL" && it.code == "ORDER_OR_GUARANTEE_LANGUAGE" }
        val strongDirectional = proposedConclusion in setOf("BULLISH SCENARIO", "BEARISH SCENARIO")

        val verdict: GateVerdict
        val effectiveConclusion: String
        when {
            criticalMath || criticalSafety -> {
                verdict = GateVerdict.ABSTAIN
                effectiveConclusion = "NO ESTABLISHED SETUP"
            }
            hasConflict -> {
                verdict = GateVerdict.DOWNGRADE
                effectiveConclusion = if (strongDirectional) "DEVELOPING SCENARIO" else proposedConclusion
            }
            requireAllVerifiedForStrongBias && strongDirectional && (verifiedCount == 0 || hasStale) -> {
                verdict = GateVerdict.DOWNGRADE
                effectiveConclusion = "DEVELOPING SCENARIO"
            }
            issues.any { it.severity == "WARNING" } -> {
                verdict = GateVerdict.DOWNGRADE
                effectiveConclusion = proposedConclusion
            }
            else -> {
                verdict = GateVerdict.PASS
                effectiveConclusion = proposedConclusion
            }
        }

        val summary = when (verdict) {
            GateVerdict.PASS -> "Passed deterministic math, safety, and evidence-consistency checks."
            GateVerdict.DOWNGRADE -> "Downgraded (${issues.count { it.severity != "INFO" }} warning(s)): interpret as developing/conditional scenario."
            GateVerdict.ABSTAIN -> "Abstained from directional conclusion due to critical integrity or safety rule violations."
        }

        return GateResult(
            verdict = verdict,
            issues = issues,
            effectiveConclusion = effectiveConclusion,
            summary = summary,
            passedMathChecks = mathOk,
            passedSafetyChecks = safetyOk
        )
    }

    fun safeDivide(numerator: Double, denominator: Double): Double? {
        if (!numerator.isFinite() || !denominator.isFinite() || abs(denominator) < 1e-12) return null
        val r = numerator / denominator
        return if (r.isFinite()) r else null
    }
}

data class IntegrityIssue(
    val symbol: String,
    val code: String,
    val message: String,
    val severity: String // WARNING, CRITICAL
)

object DataIntegrityMonitor {
    fun auditQuotes(
        quotes: List<Triple<String, Double?, Long>>, // symbol, price, fetchedAgeMinutes
        staleThresholdMinutes: Long = 180L
    ): List<IntegrityIssue> {
        val issues = mutableListOf<IntegrityIssue>()
        val seen = mutableSetOf<String>()
        for ((symbol, price, ageMin) in quotes) {
            if (!seen.add(symbol.uppercase())) {
                issues.add(IntegrityIssue(symbol, "DUPLICATE_SYMBOL", "Duplicate quote entry for $symbol.", "WARNING"))
            }
            if (price == null) {
                continue
            }
            if (price.isNaN() || price.isInfinite() || price <= 0.0) {
                issues.add(IntegrityIssue(symbol, "INVALID_VALUE", "Invalid price value ($price) for $symbol.", "CRITICAL"))
            }
            if (ageMin < -5L) {
                issues.add(IntegrityIssue(symbol, "CLOCK_SKEW", "Future timestamp skew (${ageMin}m) detected for $symbol.", "WARNING"))
            } else if (ageMin > staleThresholdMinutes) {
                issues.add(IntegrityIssue(symbol, "STALE_FEED", "Quote is ${ageMin}m old (threshold ${staleThresholdMinutes}m).", "WARNING"))
            }
        }
        return issues
    }
}

data class DiscrepancyReport(
    val symbol: String,
    val chartPrice: Double?,
    val quotePrice: Double?,
    val percentDiff: Double?,
    val verificationState: VerificationState,
    val explanation: String
)

object ChartQuoteDiscrepancyAuditor {
    fun compare(
        symbol: String,
        chartObservedPrice: Double?,
        publicQuotePrice: Double?,
        quoteDelayNote: String,
        tolerancePercent: Double = 1.5
    ): DiscrepancyReport {
        if (chartObservedPrice == null || publicQuotePrice == null || publicQuotePrice <= 0.0) {
            return DiscrepancyReport(
                symbol = symbol,
                chartPrice = chartObservedPrice,
                quotePrice = publicQuotePrice,
                percentDiff = null,
                verificationState = VerificationState.MISSING,
                explanation = "Cannot cross-check chart price vs public feed because one side is missing."
            )
        }
        val diffPct = abs(chartObservedPrice - publicQuotePrice) / publicQuotePrice * 100.0
        val rounded = (diffPct * 100.0).roundToInt() / 100.0
        return if (diffPct <= tolerancePercent) {
            DiscrepancyReport(
                symbol = symbol,
                chartPrice = chartObservedPrice,
                quotePrice = publicQuotePrice,
                percentDiff = rounded,
                verificationState = VerificationState.PARTIALLY_VERIFIED,
                explanation = "Within ${rounded}% of public reference ($quoteDelayNote). Acceptable tolerance (<= $tolerancePercent%)."
            )
        } else {
            DiscrepancyReport(
                symbol = symbol,
                chartPrice = chartObservedPrice,
                quotePrice = publicQuotePrice,
                percentDiff = rounded,
                verificationState = VerificationState.CONFLICTED,
                explanation = "Diverges by ${rounded}% from public reference ($quoteDelayNote). Check chart date, symbol, broker CFD spread, or stale feed."
            )
        }
    }
}

data class ReplayGuardResult(
    val allowed: Boolean,
    val filteredCount: Int,
    val blockedCount: Int,
    val reason: String
)

/**
 * Prevents look-ahead / future-data leakage during historical replay research.
 */
object ReplayLeakageGuard {
    fun filterExAnteItems(
        cutoffEpochMs: Long,
        itemTimestampsMs: List<Long>
    ): ReplayGuardResult {
        val allowedItems = itemTimestampsMs.count { it <= cutoffEpochMs }
        val blockedItems = itemTimestampsMs.size - allowedItems
        return ReplayGuardResult(
            allowed = blockedItems == 0,
            filteredCount = allowedItems,
            blockedCount = blockedItems,
            reason = if (blockedItems == 0) {
                "Ex-ante integrity verified: all $allowedItems items precede cutoff."
            } else {
                "Blocked $blockedItems future-dated item(s) beyond cutoff to prevent look-ahead leakage."
            }
        )
    }
}

data class EconomicSurpriseInput(
    val indicator: String,
    val unit: String, // %, K, B, index
    val actual: Double,
    val forecast: Double,
    val previous: Double,
    val revisedPrevious: Double? = null,
    val historicalSurpriseStdDev: Double? = null
)

data class EconomicSurpriseResult(
    val indicator: String,
    val unit: String,
    val surpriseDelta: Double,
    val vsPreviousDelta: Double,
    val revisionDelta: Double?,
    val standardizedZScore: Double?,
    val classification: String,
    val disclosure: String
)

object EconomicSurpriseEngine {
    fun compute(input: EconomicSurpriseInput): EconomicSurpriseResult {
        val surprise = input.actual - input.forecast
        val effectivePrev = input.revisedPrevious ?: input.previous
        val vsPrev = input.actual - effectivePrev
        val revDelta = input.revisedPrevious?.let { it - input.previous }
        val z = input.historicalSurpriseStdDev?.takeIf { it > 1e-9 }?.let { surprise / it }

        val classification = when {
            z != null && z >= 1.5 -> "LARGE POSITIVE SURPRISE"
            z != null && z <= -1.5 -> "LARGE NEGATIVE SURPRISE"
            abs(surprise) < 1e-6 -> "IN LINE WITH FORECAST"
            surprise > 0 -> "ABOVE FORECAST"
            else -> "BELOW FORECAST"
        }

        val disclosure = buildString {
            append("Calculated deterministically from user/API inputs in ${input.unit}. ")
            if (revDelta != null && abs(revDelta) > 1e-9) {
                append("Prior release was revised by ${formatSigned(revDelta)} ${input.unit}. ")
            }
            if (z == null) {
                append("No historical std-dev supplied; standardized z-score omitted (never fabricated).")
            }
        }

        return EconomicSurpriseResult(
            indicator = input.indicator,
            unit = input.unit,
            surpriseDelta = surprise,
            vsPreviousDelta = vsPrev,
            revisionDelta = revDelta,
            standardizedZScore = z,
            classification = classification,
            disclosure = disclosure
        )
    }

    private fun formatSigned(v: Double): String = if (v >= 0) "+${String.format("%.3f", v)}" else String.format("%.3f", v)
}
