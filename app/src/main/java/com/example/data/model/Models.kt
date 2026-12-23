package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val darkTheme: Boolean = true,
    val experienceLevel: String = "BEGINNER",
    val notificationsEnabled: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiConversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val lastMessagePreview: String = "",
    val messageCount: Long = 0L,
    val saved: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user",
    val text: String = "",
    val attachmentSummary: String = "",
    val ocrText: String = "",
    val feedback: String = "NONE",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ResearchReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val symbol: String = "",
    val reportType: String = "DAILY",
    val conclusion: String = "DEVELOPING SCENARIO",
    val executiveSummary: String = "",
    val content: String = "",
    val dataTimestamp: String = "",
    val sources: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WatchlistItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val symbol: String = "",
    val name: String = "",
    val category: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChapterProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val volumeNumber: Long = 1L,
    val chapterNumber: Long = 1L,
    val chapterTitle: String = "",
    val completed: Boolean = false,
    val bookmarked: Boolean = false,
    val quizScore: Long = 0L,
    val quizTotal: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// Domain Models for Markets, Macro, Academy, and Quantitative Tools

enum class MarketCategory(val label: String) {
    FOREX_MAJOR("FX Major"),
    FOREX_MINOR("FX Minor"),
    FOREX_EXOTIC("FX Exotic"),
    METALS("Metals"),
    ENERGY("Energy"),
    AGRICULTURE("Agri"),
    INDICES("Indices"),
    EQUITIES("Equities"),
    BONDS("Bonds"),
    CRYPTO("Crypto")
}

enum class DataAvailability {
    LIVE_PUBLIC,
    DELAYED_PUBLIC,
    REQUIRES_LICENSED_FEED
}

data class MarketInstrument(
    val symbol: String,
    val name: String,
    val category: MarketCategory,
    val baseCurrency: String = "",
    val quoteCurrency: String = "",
    val coinGeckoId: String? = null,
    val availability: DataAvailability = DataAvailability.REQUIRES_LICENSED_FEED,
    val price: Double? = null,
    val change24h: Double? = null,
    val changePercent24h: Double? = null,
    val high24h: Double? = null,
    val low24h: Double? = null,
    val volume24h: Double? = null,
    val provider: String = "",
    val timestampUtc: String = "",
    val delayInfo: String = "",
    val marketStatus: String = "Reference Only",
    val historicalPoints: List<Double> = emptyList(),
    val summaryNote: String = ""
) {
    val docKey: String
        get() = symbol.replace(Regex("[^a-zA-Z0-9_-]"), "_")
}

data class EconomicEvent(
    val id: String,
    val name: String,
    val country: String,
    val currency: String,
    val category: String,
    val schedulePattern: String,
    val importance: String, // HIGH, MEDIUM, LOW
    val typicalSource: String,
    val previousExample: String,
    val forecastNote: String,
    val actualStatus: String,
    val revisionNote: String,
    val marketImpactExplanation: String
)

data class NewsBrief(
    val id: String,
    val title: String,
    val category: String,
    val source: String,
    val publishedLabel: String,
    val status: String, // CONFIRMED, PRELIMINARY, EDUCATIONAL ANALYSIS
    val summary: String,
    val marketsAffected: List<String>
)

data class CaseStudy(
    val id: String,
    val title: String,
    val period: String,
    val assetClasses: String,
    val triggerSummary: String,
    val timeline: List<String>,
    val marketImpact: String,
    val quantitativeLesson: String,
    val sources: String
)

data class QuizQuestion(
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class AcademyChapter(
    val chapterNumber: Int,
    val volumeNumber: Int,
    val title: String,
    val readingMinutes: Int,
    val beginnerSummary: String,
    val advancedExplanation: String,
    val keyFormula: String,
    val formulaDerivation: String,
    val workedExample: String,
    val historicalExample: String,
    val tableRows: List<Pair<String, String>>,
    val exercisePrompt: String,
    val quiz: List<QuizQuestion>
)

data class AcademyVolume(
    val volumeNumber: Int,
    val title: String,
    val subtitle: String,
    val chapterRange: String,
    val chapters: List<AcademyChapter>
)

data class GlossaryEntry(
    val term: String,
    val category: String,
    val definition: String,
    val formula: String = ""
)

data class ScenarioAnalysisResult(
    val symbol: String,
    val conclusion: String,
    val executiveSummary: String,
    val bullishScenario: String,
    val bearishScenario: String,
    val relativeStrength: String,
    val higherTimeframe: String,
    val lowerTimeframe: String,
    val fundamentalDrivers: String,
    val technicalDrivers: String,
    val newsAndEventRisks: String,
    val volatilityAssessment: String,
    val missingInformation: String,
    val confirmationConditions: String,
    val invalidationConditions: String,
    val researchTips: String,
    val dataTimestamp: String,
    val sources: String
)

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
