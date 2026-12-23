package com.example

import com.example.core.ChartQuoteDiscrepancyAuditor
import com.example.core.DataIntegrityMonitor
import com.example.core.DerivedCacheItem
import com.example.core.DeterministicGate
import com.example.core.EconomicSurpriseEngine
import com.example.core.EconomicSurpriseInput
import com.example.core.EvidenceItem
import com.example.core.GateVerdict
import com.example.core.KnowledgeDocumentRecord
import com.example.core.KnowledgeFeature
import com.example.core.KnowledgeRetrievalService
import com.example.core.MediaQualityValidator
import com.example.core.PiiRedactor
import com.example.core.REQUIRED_SETUP_TIMEFRAMES
import com.example.core.ReplayLeakageGuard
import com.example.core.ReviewMode
import com.example.core.SetupSlotValidationInput
import com.example.core.VerificationState
import com.example.util.QuantMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreReliabilityTests {

    private fun validSlot(tf: String, hash: String = "hash_$tf"): SetupSlotValidationInput =
        SetupSlotValidationInput(
            timeframe = tf,
            hasImage = true,
            sha256 = hash,
            widthPx = 1080,
            heightPx = 720,
            blurVariance = 120.0,
            meanBrightness = 110.0,
            expectedSymbol = "EUR/USD"
        )

    // --- 1. Setup Generator Strict 7-Timeframe Tests ---

    @Test
    fun setupGenerator_passesWithAllSevenUniqueValidTimeframes() {
        val slots = REQUIRED_SETUP_TIMEFRAMES.map { validSlot(it) }
        val report = MediaQualityValidator.validateSetupGeneratorSlots(slots)
        assertTrue(report.allSevenValid)
        assertEquals(7, report.validCount)
        assertTrue(report.missingTimeframes.isEmpty())
        assertTrue(report.duplicateTimeframes.isEmpty())
    }

    @Test
    fun setupGenerator_blocksWhenOneTimeframeMissing() {
        val slots = REQUIRED_SETUP_TIMEFRAMES.filter { it != "M1" }.map { validSlot(it) }
        val report = MediaQualityValidator.validateSetupGeneratorSlots(slots)
        assertFalse(report.allSevenValid)
        assertEquals(listOf("M1"), report.missingTimeframes)
        assertEquals(6, report.validCount)
    }

    @Test
    fun setupGenerator_blocksDuplicateImageHashesAcrossSlots() {
        val slots = REQUIRED_SETUP_TIMEFRAMES.map { tf ->
            val hash = if (tf == "M5" || tf == "M1") "SAME_HASH" else "hash_$tf"
            validSlot(tf, hash)
        }
        val report = MediaQualityValidator.validateSetupGeneratorSlots(slots)
        assertFalse(report.allSevenValid)
        assertTrue(report.duplicateTimeframes.containsAll(listOf("M5", "M1")))
    }

    @Test
    fun setupGenerator_blocksLowResolutionScreenshot() {
        val slots = REQUIRED_SETUP_TIMEFRAMES.map { tf ->
            if (tf == "H4") validSlot(tf).copy(widthPx = 200, heightPx = 150) else validSlot(tf)
        }
        val report = MediaQualityValidator.validateSetupGeneratorSlots(slots)
        assertFalse(report.allSevenValid)
        assertTrue(report.blockingIssues.any { it.contains("H4") })
    }

    // --- 2. Setup Review Flexible Mode A / B / C Tests ---

    @Test
    fun setupReview_allowsModeAWithNoScreenshots() {
        val res = MediaQualityValidator.validateSetupReviewInput(hasOriginalSetup = true, attachedTimeframes = emptyList())
        assertTrue(res.canRunReview)
        assertEquals(ReviewMode.ORIGINAL_ONLY, res.mode)
        assertTrue(res.limitationsDisclosure.contains("cannot verify", ignoreCase = true))
        assertEquals(7, res.missingTimeframes.size)
    }

    @Test
    fun setupReview_allowsModeBPartialScreenshots() {
        val res = MediaQualityValidator.validateSetupReviewInput(hasOriginalSetup = true, attachedTimeframes = listOf("D1", "H4"))
        assertTrue(res.canRunReview)
        assertEquals(ReviewMode.ORIGINAL_WITH_SCREENSHOTS, res.mode)
        assertEquals(5, res.missingTimeframes.size)
    }

    @Test
    fun setupReview_allowsModeCScreenshotsOnly() {
        val res = MediaQualityValidator.validateSetupReviewInput(hasOriginalSetup = false, attachedTimeframes = listOf("H1"))
        assertTrue(res.canRunReview)
        assertEquals(ReviewMode.SCREENSHOTS_ONLY, res.mode)
        assertTrue(res.limitationsDisclosure.contains("New Chart Review", ignoreCase = true))
    }

    @Test
    fun setupReview_rejectsCompletelyEmptyInput() {
        val res = MediaQualityValidator.validateSetupReviewInput(hasOriginalSetup = false, attachedTimeframes = emptyList())
        assertFalse(res.canRunReview)
        assertEquals(ReviewMode.INVALID_EMPTY, res.mode)
    }

    // --- 3. Deterministic Pre-Render & Math Gate Tests ---

    @Test
    fun deterministicGate_abstainsOnOrderOrGuaranteeLanguage() {
        val result = DeterministicGate.evaluateAnalysis(
            proposedConclusion = "BULLISH SCENARIO",
            bodyText = "Buy now for a guaranteed profit with 100% win rate!",
            evidenceItems = listOf(EvidenceItem("1", "ECB", "PUBLIC_FEED", "Ref", "1.08", "2026-12-23", VerificationState.VERIFIED)),
            missingInformationText = "None"
        )
        assertEquals(GateVerdict.ABSTAIN, result.verdict)
        assertEquals("NO ESTABLISHED SETUP", result.effectiveConclusion)
        assertFalse(result.passedSafetyChecks)
    }

    @Test
    fun deterministicGate_abstainsOnInvertedHighLow() {
        val result = DeterministicGate.evaluateAnalysis(
            proposedConclusion = "BEARISH SCENARIO",
            bodyText = "Technical breakdown check.",
            evidenceItems = listOf(EvidenceItem("1", "Feed", "PUBLIC_FEED", "Ref", "1.08", "2026-12-23", VerificationState.VERIFIED)),
            missingInformationText = "",
            priceHigh = 1.05,
            priceLow = 1.10
        )
        assertEquals(GateVerdict.ABSTAIN, result.verdict)
        assertFalse(result.passedMathChecks)
    }

    @Test
    fun deterministicGate_downgradesOnConflictedEvidence() {
        val result = DeterministicGate.evaluateAnalysis(
            proposedConclusion = "BULLISH SCENARIO",
            bodyText = "Macro and chart diverge.",
            evidenceItems = listOf(EvidenceItem("1", "Chart", "USER_CHART", "Mismatch", "", "2026-12-23", VerificationState.CONFLICTED)),
            missingInformationText = ""
        )
        assertEquals(GateVerdict.DOWNGRADE, result.verdict)
        assertEquals("DEVELOPING SCENARIO", result.effectiveConclusion)
    }

    @Test
    fun deterministicGate_passesCleanVerifiedEducationalAnalysis() {
        val result = DeterministicGate.evaluateAnalysis(
            proposedConclusion = "BULLISH SCENARIO",
            bodyText = "Educational analysis citing public ECB reference data.",
            evidenceItems = listOf(EvidenceItem("1", "ECB", "PUBLIC_FEED", "EUR/USD ref", "1.0850", "2026-12-23", VerificationState.VERIFIED)),
            missingInformationText = "",
            priceHigh = 1.09,
            priceLow = 1.07,
            priceLatest = 1.085
        )
        assertEquals(GateVerdict.PASS, result.verdict)
        assertTrue(result.passedMathChecks)
        assertTrue(result.passedSafetyChecks)
    }

    // --- 4. Knowledge Library Per-Document ACL & Revocation Tests ---

    @Test
    fun knowledgeAcl_filtersBeforeRetrievalAndBlocksRevokedFeature() {
        val docs = listOf(
            KnowledgeDocumentRecord(
                id = "d1", title = "Fed Policy Note", fileType = "MD", sha256 = "h1", pageCount = 1,
                fullText = "Inflation and Fed rate expectations shape EUR/USD.",
                allowAiAssistant = true, allowSetupGenerator = false
            )
        )
        val forAi = KnowledgeRetrievalService.retrieveForFeature(docs, KnowledgeFeature.AI_ASSISTANT, "inflation fed")
        val forGen = KnowledgeRetrievalService.retrieveForFeature(docs, KnowledgeFeature.SETUP_GENERATOR, "inflation fed")
        assertEquals(1, forAi.size)
        assertTrue(forGen.isEmpty())
    }

    @Test
    fun knowledgeAcl_invalidatesDerivedCacheOnRevocation() {
        val docs = listOf(
            KnowledgeDocumentRecord(
                id = "d1", title = "Private Strategy", fileType = "TXT", sha256 = "h1", pageCount = 1,
                fullText = "Momentum notes.",
                allowAiAssistant = false, allowTradingAcademy = true
            )
        )
        val cache = listOf(
            DerivedCacheItem("c_ai", KnowledgeFeature.AI_ASSISTANT, listOf("d1"), "cached AI summary"),
            DerivedCacheItem("c_ac", KnowledgeFeature.TRADING_ACADEMY, listOf("d1"), "cached quiz draft")
        )
        val (kept, invalidated) = KnowledgeRetrievalService.invalidateRevokedCache(cache, docs)
        assertEquals(1, invalidated)
        assertEquals(listOf("c_ac"), kept.map { it.cacheKey })
    }

    @Test
    fun knowledgeCapability_honestlyFlagsUnsupportedOfficeBinary() {
        val cap = KnowledgeRetrievalService.capabilityForExtension("docx")
        assertFalse(cap.supportedNatively)
        assertTrue(cap.disclosure.contains("PDF", ignoreCase = true))
        assertTrue(KnowledgeRetrievalService.capabilityForExtension("pdf").supportedNatively)
    }

    // --- 5. Replay Guard, Surprise Engine, Integrity, Discrepancy & QuantMath ---

    @Test
    fun replayLeakageGuard_blocksPostCutoffItems() {
        val res = ReplayLeakageGuard.filterExAnteItems(
            cutoffEpochMs = 1_000L,
            itemTimestampsMs = listOf(500L, 1_000L, 1_001L, 2_000L)
        )
        assertFalse(res.allowed)
        assertEquals(2, res.filteredCount)
        assertEquals(2, res.blockedCount)
    }

    @Test
    fun economicSurpriseEngine_calculatesRevisionAndOmitsFakeZScore() {
        val res = EconomicSurpriseEngine.compute(
            EconomicSurpriseInput(
                indicator = "US CPI", unit = "%", actual = 0.4, forecast = 0.3,
                previous = 0.2, revisedPrevious = 0.3, historicalSurpriseStdDev = null
            )
        )
        assertEquals(0.1, res.surpriseDelta, 1e-6)
        assertEquals(0.1, res.vsPreviousDelta, 1e-6)
        assertEquals(0.1, res.revisionDelta!!, 1e-6)
        assertNull(res.standardizedZScore)
        assertEquals("ABOVE FORECAST", res.classification)
    }

    @Test
    fun discrepancyAuditor_flagsDivergentChartVsQuote() {
        val report = ChartQuoteDiscrepancyAuditor.compare("EUR/USD", 1.1500, 1.0800, "ECB daily", tolerancePercent = 1.5)
        assertEquals(VerificationState.CONFLICTED, report.verificationState)
        assertNotNull(report.percentDiff)
    }

    @Test
    fun dataIntegrityMonitor_flagsDuplicateAndStaleQuotes() {
        val issues = DataIntegrityMonitor.auditQuotes(
            listOf(Triple("EUR/USD", 1.08, 400L), Triple("EUR/USD", -1.0, 5L)),
            staleThresholdMinutes = 180L
        )
        assertTrue(issues.any { it.code == "STALE_FEED" })
        assertTrue(issues.any { it.code == "DUPLICATE_SYMBOL" })
        assertTrue(issues.any { it.code == "INVALID_VALUE" })
    }

    @Test
    fun piiRedactor_removesEmailAndToken() {
        val cleaned = PiiRedactor.redact("Contact alice@example.com with sk-1234567890abcdefghij")
        assertFalse(cleaned.contains("alice@example.com"))
        assertFalse(cleaned.contains("sk-1234567890"))
        assertTrue(cleaned.contains("[REDACTED_EMAIL]"))
    }

    @Test
    fun quantMath_normalCdfAndMaxDrawdownMatchExpectations() {
        assertEquals(0.5, QuantMath.normalCdf(0.0), 1e-4)
        assertEquals(0.8413, QuantMath.normalCdf(1.0), 1e-3)
        val dd = QuantMath.maxDrawdown(listOf(100.0, 120.0, 90.0, 110.0))
        assertNotNull(dd)
        assertEquals(25.0, dd!!.maxDrawdownPct, 1e-4)
    }
}
