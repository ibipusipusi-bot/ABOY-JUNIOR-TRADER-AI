package com.example.data.model

import androidx.annotation.Keep
import com.example.core.GateVerdict
import com.example.core.VerificationState
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class SetupRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val symbol: String = "",
    val mode: String = "SETUP_GENERATOR", // SETUP_GENERATOR, REVIEW_MODE_A, REVIEW_MODE_B, REVIEW_MODE_C
    val parentSetupId: String = "",
    val versionNumber: Long = 1L,
    val timeframesIncluded: String = "",
    val missingTimeframes: String = "",
    val conclusion: String = "DEVELOPING SCENARIO",
    val gateVerdict: String = "DOWNGRADE",
    val verificationState: String = "PARTIALLY_VERIFIED",
    val executiveSummary: String = "",
    val reportContent: String = "",
    val originalImmutableSnapshot: String = "",
    val exAnteVsExPostNote: String = "",
    val screenshotHashes: String = "",
    val contentHash: String = "",
    val infographicPath: String = "",
    val rubricVersion: String = "aboy-rubric-v2",
    val dataTimestamp: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class KnowledgeDocMeta(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val fileType: String = "TXT",
    val sha256: String = "",
    val pageCount: Long = 1L,
    val tags: String = "",
    val textExcerpt: String = "",
    val allowAiAssistant: Boolean = true,
    val allowSetupGenerator: Boolean = true,
    val allowSetupReview: Boolean = true,
    val allowTradingAcademy: Boolean = true,
    val allowResearchIntelligence: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ResearchExperiment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val symbol: String = "",
    val hypothesis: String = "",
    val assumptions: String = "",
    val samplePeriod: String = "",
    val walkForwardNote: String = "",
    val status: String = "HYPOTHESIS", // HYPOTHESIS, TESTING, VALIDATED_REF, INCONCLUSIVE, REJECTED
    val metricSummary: String = "",
    val riskLimits: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class JournalEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val symbol: String = "",
    val entryType: String = "IDEA", // IDEA, REPLAY, POST_MORTEM, RESEARCH_NOTE
    val thesis: String = "",
    val exAnteCutoffUtc: String = "",
    val exPostAnnotation: String = "",
    val emotionTag: String = "NEUTRAL", // NEUTRAL, CONFIDENT, HESITANT, FOMO_RISK, FATIGUED, DISCIPLINED
    val ruleFollowed: Boolean = true,
    val lessonLearned: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "SYSTEM", // MARKET, ECONOMIC, RESEARCH, LIBRARY, ACADEMY, SECURITY
    val title: String = "",
    val preview: String = "",
    val deepLinkRoute: String = "HOME",
    val dedupeKey: String = "",
    val read: Boolean = false,
    val expiresAtUtc: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

// Domain results for Lean 4-Role AI Architecture & Global Intelligence

data class FourRoleStageOutput(
    val roleTitle: String,
    val content: String,
    val verificationNote: String
)

data class FourRoleAnalysisResult(
    val symbol: String,
    val conclusion: String,
    val executiveSummary: String,
    val evidenceStage: FourRoleStageOutput,
    val bullishStage: FourRoleStageOutput,
    val bearishStage: FourRoleStageOutput,
    val supervisorStage: FourRoleStageOutput,
    val timeframesSummary: String,
    val confirmationConditions: String,
    val invalidationConditions: String,
    val missingInformation: String,
    val sourcesAndClaims: String,
    val gateVerdict: GateVerdict,
    val gateSummary: String,
    val gateIssues: List<String>,
    val verificationState: VerificationState,
    val dataTimestamp: String,
    val contentHash: String,
    val modelUsed: String
)

data class CentralBankProfile(
    val code: String,
    val name: String,
    val currency: String,
    val mandate: String,
    val meetingCadence: String,
    val keyInstruments: String,
    val primarySourceUrl: String,
    val watchPoints: String
)

data class CorrelationMatrixRow(
    val pairLabel: String,
    val pearsonR: Double,
    val sampleSize: Int,
    val interpretation: String
)

data class BiasObservation(
    val patternName: String,
    val occurrences: Int,
    val neutralObservation: String,
    val reflectivePrompt: String
)

data class IntelligenceGraphNode(
    val id: String,
    val label: String,
    val nodeType: String, // BANK, MACRO, CURRENCY, COMMODITY, INDEX, CRYPTO
    val verificationState: VerificationState,
    val note: String
)

data class IntelligenceGraphEdge(
    val fromId: String,
    val toId: String,
    val relationship: String, // CORRELATED_REF, POLICY_TRANSMISSION, RISK_CHANNEL, VALUATION_INPUT
    val caveat: String
)
