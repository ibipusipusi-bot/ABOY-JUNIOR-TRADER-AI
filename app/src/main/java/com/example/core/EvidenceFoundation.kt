package com.example.core

import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

const val SCHEMA_VERSION = "2.0.0"
const val RUBRIC_VERSION = "aboy-rubric-v2"

enum class VerificationState(val label: String) {
    VERIFIED("Verified"),
    PARTIALLY_VERIFIED("Partially Verified"),
    UNVERIFIED("Unverified"),
    CONFLICTED("Conflicted"),
    STALE("Stale"),
    MISSING("Missing"),
    UNKNOWN("Unknown")
}

enum class GateVerdict(val label: String) {
    PASS("PASS"),
    DOWNGRADE("DOWNGRADE"),
    ABSTAIN("ABSTAIN")
}

enum class KnowledgeFeature(val label: String, val key: String) {
    AI_ASSISTANT("AI Assistant", "ai_assistant"),
    SETUP_GENERATOR("Setup Generator", "setup_generator"),
    SETUP_REVIEW("Setup Review", "setup_review"),
    TRADING_ACADEMY("Trading Academy", "trading_academy"),
    RESEARCH_INTELLIGENCE("Research Intelligence", "research_intelligence")
}

enum class DataEntitlementStatus(val label: String) {
    LIVE_PUBLIC("Public Delayed/Ref"),
    DELAYED_PUBLIC("Delayed Public"),
    LICENSED_REQUIRED("Licensed Feed Required"),
    DEMO_EDUCATIONAL("Educational Framework"),
    UNAVAILABLE("Not Configured")
}

enum class AiRoleName(val displayName: String) {
    EVIDENCE_INGESTION("Evidence & Ingestion Specialist"),
    BULLISH_ANALYST("Bullish Thesis Analyst"),
    BEARISH_ANALYST("Bearish Thesis Analyst"),
    VERIFICATION_SUPERVISOR("Synthesis & Verification Supervisor")
}

data class EvidenceItem(
    val id: String,
    val source: String,
    val sourceType: String, // PUBLIC_FEED, USER_CHART, OCR, LIBRARY_DOC, CALCULATION, EDUCATIONAL
    val statement: String,
    val observedValue: String = "",
    val timestampUtc: String,
    val verificationState: VerificationState,
    val notes: String = ""
)

data class ClaimLedgerEntry(
    val claimId: String,
    val text: String,
    val evidenceIds: List<String>,
    val category: String, // FACT, CALCULATION, INTERPRETATION, HYPOTHESIS, LIMITATION
    val verificationState: VerificationState
)

data class DataEntitlementEntry(
    val providerId: String,
    val name: String,
    val scope: String,
    val status: DataEntitlementStatus,
    val latencyNote: String,
    val licenseNote: String
)

data class InstrumentMetadata(
    val symbol: String,
    val venue: String,
    val sessionHoursNote: String,
    val quoteConvention: String,
    val entitlementStatus: DataEntitlementStatus,
    val tickPrecision: Int
)

object DataEntitlementRegistry {
    val entries: List<DataEntitlementEntry> = listOf(
        DataEntitlementEntry(
            providerId = "ecb_frankfurter",
            name = "European Central Bank (via Frankfurter)",
            scope = "FX spot reference rates & 21-day history",
            status = DataEntitlementStatus.DELAYED_PUBLIC,
            latencyNote = "Daily ECB fixing (~16:00 CET), not intraday tick data",
            licenseNote = "Public central bank reference feed"
        ),
        DataEntitlementEntry(
            providerId = "coingecko_public",
            name = "CoinGecko Public API",
            scope = "Crypto spot reference prices & 7-day sparklines",
            status = DataEntitlementStatus.DELAYED_PUBLIC,
            latencyNote = "Aggregated spot, rate-limited public tier",
            licenseNote = "Public free tier (not exchange execution book)"
        ),
        DataEntitlementEntry(
            providerId = "licensed_intraday_ohlc",
            name = "Intraday OHLCV / Level-2 Order Book",
            scope = "Metals, Energy, Agriculture, Indices, Equities, Bonds, Intraday FX",
            status = DataEntitlementStatus.LICENSED_REQUIRED,
            latencyNote = "Requires exchange/vendor license & server proxy",
            licenseNote = "Not embedded in APK; external configuration required"
        ),
        DataEntitlementEntry(
            providerId = "live_econ_calendar",
            name = "Live Economic Calendar API",
            scope = "Real-time consensus forecasts, actuals, and revisions",
            status = DataEntitlementStatus.LICENSED_REQUIRED,
            latencyNote = "Guide & manual surprise calculator available offline",
            licenseNote = "Requires licensed calendar feed for auto-ingestion"
        ),
        DataEntitlementEntry(
            providerId = "licensed_news_wire",
            name = "Institutional News Wires",
            scope = "Real-time headlines & central bank transcripts",
            status = DataEntitlementStatus.LICENSED_REQUIRED,
            latencyNote = "Source frameworks built-in; no live wire configured",
            licenseNote = "External API / licensing required"
        ),
        DataEntitlementEntry(
            providerId = "firebase_ai_logic",
            name = "Firebase AI Logic (Gemini)",
            scope = "4-role educational analysis & multimodal chart review",
            status = DataEntitlementStatus.LIVE_PUBLIC,
            latencyNote = "Server-side via App Check (no API key in APK)",
            licenseNote = "Primary: gemini-4-hydrogen, Fallback: gemini-3.5-flash-lite"
        ),
        DataEntitlementEntry(
            providerId = "fcm_push",
            name = "Server-Side Push Delivery (FCM)",
            scope = "Remote background alerts & market triggers",
            status = DataEntitlementStatus.UNAVAILABLE,
            latencyNote = "In-app Alert Centre & local preferences are active",
            licenseNote = "Requires Firebase Console / Cloud Functions trigger setup"
        )
    )
}

object InstrumentMetadataRegistry {
    fun lookup(symbol: String, categoryName: String): InstrumentMetadata {
        val upper = symbol.uppercase()
        return when {
            categoryName.startsWith("FOREX") -> InstrumentMetadata(
                symbol = symbol,
                venue = "OTC Interbank / ECB Daily Ref",
                sessionHoursNote = "Sun 22:00 – Fri 22:00 UTC (reference rate 1x daily)",
                quoteConvention = if (upper.contains("JPY") || upper.contains("HUF")) "0.001 (3 dec)" else "0.0001 (4-5 dec)",
                entitlementStatus = if (categoryName == "FOREX_MAJOR" || categoryName == "FOREX_MINOR") {
                    DataEntitlementStatus.DELAYED_PUBLIC
                } else DataEntitlementStatus.LICENSED_REQUIRED,
                tickPrecision = if (upper.contains("JPY") || upper.contains("HUF")) 3 else 5
            )
            categoryName == "CRYPTO" -> InstrumentMetadata(
                symbol = symbol,
                venue = "Aggregated Spot Exchanges (CoinGecko)",
                sessionHoursNote = "24/7/365 continuous market",
                quoteConvention = "USD quoted spot aggregate",
                entitlementStatus = DataEntitlementStatus.DELAYED_PUBLIC,
                tickPrecision = 2
            )
            categoryName == "METALS" || categoryName == "ENERGY" || categoryName == "AGRICULTURE" -> InstrumentMetadata(
                symbol = symbol,
                venue = "CME / ICE / LME Futures (Ref Catalog)",
                sessionHoursNote = "Exchange hours vary; holidays apply",
                quoteConvention = "Contract notional USD",
                entitlementStatus = DataEntitlementStatus.LICENSED_REQUIRED,
                tickPrecision = 2
            )
            categoryName == "BONDS" -> InstrumentMetadata(
                symbol = symbol,
                venue = "Sovereign Yield Benchmark",
                sessionHoursNote = "Primary regional fixed-income hours",
                quoteConvention = "Annualized yield (%)",
                entitlementStatus = DataEntitlementStatus.LICENSED_REQUIRED,
                tickPrecision = 3
            )
            else -> InstrumentMetadata(
                symbol = symbol,
                venue = "Equity / Index Exchange (Ref Catalog)",
                sessionHoursNote = "Regional cash market hours + extended",
                quoteConvention = "Index points / local currency",
                entitlementStatus = DataEntitlementStatus.LICENSED_REQUIRED,
                tickPrecision = 2
            )
        }
    }
}

object Sha256Util {
    fun hex(bytes: ByteArray): String {
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest(bytes)
        return buildString(digest.size * 2) {
            for (b in digest) {
                append(String.format("%02x", b))
            }
        }
    }

    fun hex(text: String): String = hex(text.toByteArray(Charsets.UTF_8))
}

object PiiRedactor {
    private val emailRegex = Regex("[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}")
    private val phoneRegex = Regex("(\\+?\\d{1,3}[\\s.-]?)?\\(?\\d{3}\\)?[\\s.-]\\d{3}[\\s.-]\\d{4}")
    private val apiKeyRegex = Regex("(AIza[0-9A-Za-z_\\-]{20,}|sk-[0-9A-Za-z]{16,})")

    fun redact(input: String): String = input
        .replace(emailRegex, "[REDACTED_EMAIL]")
        .replace(phoneRegex, "[REDACTED_PHONE]")
        .replace(apiKeyRegex, "[REDACTED_TOKEN]")
}

object TimestampUtil {
    fun nowUtc(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date())
    }

    fun nowIsoUtc(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date())
    }
}
