package com.example.core

data class KnowledgeDocumentRecord(
    val id: String,
    val title: String,
    val fileType: String, // PDF, TXT, MD, IMAGE
    val sha256: String,
    val pageCount: Int,
    val fullText: String,
    val tags: String = "",
    val allowAiAssistant: Boolean = true,
    val allowSetupGenerator: Boolean = true,
    val allowSetupReview: Boolean = true,
    val allowTradingAcademy: Boolean = true,
    val allowResearchIntelligence: Boolean = true,
    val createdAtUtc: String = ""
) {
    fun isAllowedFor(feature: KnowledgeFeature): Boolean = when (feature) {
        KnowledgeFeature.AI_ASSISTANT -> allowAiAssistant
        KnowledgeFeature.SETUP_GENERATOR -> allowSetupGenerator
        KnowledgeFeature.SETUP_REVIEW -> allowSetupReview
        KnowledgeFeature.TRADING_ACADEMY -> allowTradingAcademy
        KnowledgeFeature.RESEARCH_INTELLIGENCE -> allowResearchIntelligence
    }
}

data class KnowledgeChunk(
    val docId: String,
    val docTitle: String,
    val pageNumber: Int,
    val text: String,
    val score: Int
)

data class DerivedCacheItem(
    val cacheKey: String,
    val feature: KnowledgeFeature,
    val sourceDocIds: List<String>,
    val content: String
)

data class KnowledgeGapItem(
    val domain: String,
    val status: String, // COVERED, PARTIAL, GAP
    val matchingDocs: Int,
    val recommendation: String
)

data class DocumentContradiction(
    val topic: String,
    val docATitle: String,
    val docBTitle: String,
    val note: String
)

data class FileCapabilityResult(
    val extension: String,
    val supportedNatively: Boolean,
    val extractionMethod: String,
    val disclosure: String
)

/**
 * Enforces per-document feature ACLs BEFORE retrieval and invalidates any cached
 * derived summaries/quizzes whenever permissions change or a document is removed.
 */
object KnowledgeRetrievalService {
    val REQUIRED_KNOWLEDGE_DOMAINS = listOf(
        "Monetary Policy & Central Banks",
        "Inflation & Employment Macro",
        "Foreign Exchange Mechanics",
        "Market Microstructure & Liquidity",
        "Technical Structure & Timeframes",
        "Risk Management & Position Sizing",
        "Statistical Validation & Backtesting",
        "Options & Derivatives Pricing",
        "Commodities & Fundamental Valuation",
        "Trading Psychology & Bias Control"
    )

    private val domainKeywords = mapOf(
        "Monetary Policy & Central Banks" to listOf("fed", "ecb", "boe", "boj", "rate", "monetary", "central bank", "qe", "qt"),
        "Inflation & Employment Macro" to listOf("cpi", "pce", "nfp", "inflation", "unemployment", "payroll", "gdp"),
        "Foreign Exchange Mechanics" to listOf("fx", "forex", "eur/usd", "pip", "carry", "swap", "currency"),
        "Market Microstructure & Liquidity" to listOf("order book", "spread", "slippage", "liquidity", "bid-ask", "vwap", "microstructure"),
        "Technical Structure & Timeframes" to listOf("support", "resistance", "trend", "d1", "h4", "m15", "breakout", "candle"),
        "Risk Management & Position Sizing" to listOf("risk", "drawdown", "var", "kelly", "position sizing", "sharpe", "sortino"),
        "Statistical Validation & Backtesting" to listOf("backtest", "out-of-sample", "walk-forward", "p-value", "overfitting", "sharpe"),
        "Options & Derivatives Pricing" to listOf("option", "delta", "gamma", "vega", "theta", "implied volatility", "black-scholes"),
        "Commodities & Fundamental Valuation" to listOf("gold", "oil", "valuation", "pe", "discount", "inventory", "yield"),
        "Trading Psychology & Bias Control" to listOf("bias", "fomo", "confirmation", "discipline", "journal", "emotion", "revenge")
    )

    fun extractIndexedPages(fullText: String, charsPerPage: Int = 1400): List<Pair<Int, String>> {
        if (fullText.isBlank()) return emptyList()
        val markerRegex = Regex("---\\s*Page\\s*(\\d+)\\s*---", RegexOption.IGNORE_CASE)
        if (markerRegex.containsMatchIn(fullText)) {
            val matches = markerRegex.findAll(fullText).toList()
            val out = mutableListOf<Pair<Int, String>>()
            for (i in matches.indices) {
                val pageNum = matches[i].groupValues[1].toIntOrNull() ?: (i + 1)
                val start = matches[i].range.last + 1
                val end = if (i + 1 < matches.size) matches[i + 1].range.first else fullText.length
                val slice = fullText.substring(start, end).trim()
                if (slice.isNotBlank()) out.add(pageNum to slice)
            }
            if (out.isNotEmpty()) return out
        }
        val safeChunk = charsPerPage.coerceAtLeast(300)
        return fullText.chunked(safeChunk).mapIndexed { idx, chunk -> (idx + 1) to chunk.trim() }
    }

    /**
     * Strictly checks document ACL for [feature] BEFORE scoring or returning content.
     */
    fun retrieveForFeature(
        documents: List<KnowledgeDocumentRecord>,
        feature: KnowledgeFeature,
        query: String,
        maxChunks: Int = 4
    ): List<KnowledgeChunk> {
        val authorizedDocs = documents.filter { it.isAllowedFor(feature) }
        if (authorizedDocs.isEmpty()) return emptyList()

        val tokens = query.lowercase()
            .split(Regex("[^a-z0-9/]+"))
            .filter { it.length >= 3 }
            .distinct()

        val ranked = mutableListOf<KnowledgeChunk>()
        for (doc in authorizedDocs) {
            val pages = extractIndexedPages(doc.fullText)
            for ((pageNum, pageText) in pages) {
                val lower = "${doc.title} ${doc.tags} $pageText".lowercase()
                val score = if (tokens.isEmpty()) 1 else tokens.count { lower.contains(it) }
                if (score > 0 || tokens.isEmpty()) {
                    ranked.add(
                        KnowledgeChunk(
                            docId = doc.id,
                            docTitle = doc.title,
                            pageNumber = pageNum,
                            text = pageText.take(650),
                            score = score
                        )
                    )
                }
            }
        }
        return ranked.sortedByDescending { it.score }.take(maxChunks)
    }

    fun formatChunksForPrompt(chunks: List<KnowledgeChunk>, feature: KnowledgeFeature): String {
        if (chunks.isEmpty()) return ""
        return buildString {
            appendLine("[Authorized Knowledge Library Context — ACL: ${feature.label}]")
            chunks.forEach { ch ->
                appendLine("• [${ch.docTitle} — p.${ch.pageNumber}]: ${ch.text}")
            }
        }
    }

    /**
     * Invalidates derived caches whenever ANY referenced source doc was deleted
     * or revoked for the cache item's target [KnowledgeFeature].
     */
    fun invalidateRevokedCache(
        cache: List<DerivedCacheItem>,
        currentDocuments: List<KnowledgeDocumentRecord>
    ): Pair<List<DerivedCacheItem>, Int> {
        val byId = currentDocuments.associateBy { it.id }
        val kept = mutableListOf<DerivedCacheItem>()
        var invalidatedCount = 0
        for (item in cache) {
            val allStillAllowed = item.sourceDocIds.all { docId ->
                val doc = byId[docId]
                doc != null && doc.isAllowedFor(item.feature)
            }
            if (allStillAllowed) kept.add(item) else invalidatedCount++
        }
        return kept to invalidatedCount
    }

    fun detectKnowledgeGaps(
        documents: List<KnowledgeDocumentRecord>,
        completedAcademyChapters: Int
    ): List<KnowledgeGapItem> {
        return REQUIRED_KNOWLEDGE_DOMAINS.map { domain ->
            val keywords = domainKeywords[domain].orEmpty()
            val matches = documents.count { doc ->
                val blob = "${doc.title} ${doc.tags} ${doc.fullText}".lowercase()
                keywords.any { blob.contains(it) }
            }
            val status = when {
                matches >= 2 -> "COVERED"
                matches == 1 || completedAcademyChapters >= 15 -> "PARTIAL"
                else -> "GAP"
            }
            val rec = when (status) {
                "COVERED" -> "Multiple user documents cover this domain. Keep ACLs reviewed."
                "PARTIAL" -> "Supplement with primary-source research PDFs or Academy chapters."
                else -> "No matching library documents uploaded yet. Upload notes or study the matching Academy volume."
            }
            KnowledgeGapItem(domain, status, matches, rec)
        }
    }

    fun detectContradictions(
        documents: List<KnowledgeDocumentRecord>,
        feature: KnowledgeFeature
    ): List<DocumentContradiction> {
        val allowed = documents.filter { it.isAllowedFor(feature) }
        val bullWords = listOf("bullish", "upside", "expansion", "hawkish", "tightening", "overvalued")
        val bearWords = listOf("bearish", "downside", "contraction", "dovish", "easing", "undervalued")
        val results = mutableListOf<DocumentContradiction>()

        val checkPairs = listOf(
            "hawkish" to "dovish",
            "bullish" to "bearish",
            "overvalued" to "undervalued",
            "expansion" to "contraction"
        )

        for (i in allowed.indices) {
            for (j in i + 1 until allowed.size) {
                val a = allowed[i]
                val b = allowed[j]
                val aLower = a.fullText.lowercase()
                val bLower = b.fullText.lowercase()
                for ((pos, neg) in checkPairs) {
                    if ((aLower.contains(pos) && !aLower.contains(neg) && bLower.contains(neg) && !bLower.contains(pos)) ||
                        (aLower.contains(neg) && !aLower.contains(pos) && bLower.contains(pos) && !bLower.contains(neg))
                    ) {
                        results.add(
                            DocumentContradiction(
                                topic = "$pos vs $neg",
                                docATitle = a.title,
                                docBTitle = b.title,
                                note = "Documents appear to carry opposing framing ($pos vs $neg). Verify dates, regimes, and asset scope."
                            )
                        )
                        break
                    }
                }
            }
        }
        return results.take(8)
    }

    fun capabilityForExtension(extension: String): FileCapabilityResult {
        val ext = extension.lowercase().trimStart('.')
        return when (ext) {
            "txt", "md", "markdown", "csv", "json" -> FileCapabilityResult(
                ext, true, "Direct UTF-8 text parser", "Full indexing and page citation supported on-device."
            )
            "pdf" -> FileCapabilityResult(
                ext, true, "Android PdfRenderer + ML Kit OCR", "Extracts up to 4 rendered pages on-device; dense tables/handwriting require manual check."
            )
            "png", "jpg", "jpeg", "webp" -> FileCapabilityResult(
                ext, true, "On-device ML Kit Vision OCR", "Image text extracted locally; EXIF stripped on re-encode."
            )
            "doc", "docx", "xls", "xlsx", "ppt", "pptx" -> FileCapabilityResult(
                ext, false, "Unsupported native binary parser", "Android does not include native parsers for .$ext without heavy external libraries. Export as PDF, TXT, or Markdown for full OCR/indexing."
            )
            else -> FileCapabilityResult(
                ext, false, "Unsupported format", "Supported formats: PDF, TXT, MD, PNG, JPG, WEBP."
            )
        }
    }
}
