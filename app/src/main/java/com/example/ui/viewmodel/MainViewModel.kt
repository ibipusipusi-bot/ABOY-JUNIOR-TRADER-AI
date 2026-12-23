package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.DerivedCacheItem
import com.example.core.EvidenceItem
import com.example.core.KnowledgeDocumentRecord
import com.example.core.KnowledgeFeature
import com.example.core.KnowledgeRetrievalService
import com.example.core.LocalPreferences
import com.example.core.NetworkMonitor
import com.example.core.PreferencesStore
import com.example.core.REQUIRED_SETUP_TIMEFRAMES
import com.example.core.RUBRIC_VERSION
import com.example.core.ReviewMode
import com.example.core.TimestampUtil
import com.example.core.VerificationState
import com.example.data.content.AcademyCurriculum
import com.example.data.content.GlobalMarketsCatalog
import com.example.data.local.AppDatabase
import com.example.data.local.AuditEventEntity
import com.example.data.local.CachedLessonEntity
import com.example.data.local.CachedMarketQuoteEntity
import com.example.data.local.CachedReportEntity
import com.example.data.local.KnowledgeDocEntity
import com.example.data.model.AiConversation
import com.example.data.model.AiMessage
import com.example.data.model.AppNotification
import com.example.data.model.ChapterProgress
import com.example.data.model.DataAvailability
import com.example.data.model.FourRoleAnalysisResult
import com.example.data.model.JournalEntry
import com.example.data.model.KnowledgeDocMeta
import com.example.data.model.MarketInstrument
import com.example.data.model.ResearchExperiment
import com.example.data.model.ResearchReport
import com.example.data.model.ScenarioAnalysisResult
import com.example.data.model.SetupRecord
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WatchlistItem
import com.example.data.remote.GeminiAiRepository
import com.example.data.remote.MarketDataService
import com.example.data.repository.FirestoreRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "MainViewModel"

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val appContext: Context,
    private val currentUserId: String,
    private val firestoreRepo: FirestoreRepository,
    private val aiRepo: GeminiAiRepository,
    private val marketService: MarketDataService,
    private val prefsStore: PreferencesStore,
    private val networkMonitor: NetworkMonitor,
    private val offlineDb: AppDatabase
) : ViewModel() {

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), networkMonitor.isCurrentlyOnline())

    val localPrefs: StateFlow<LocalPreferences> = prefsStore.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), LocalPreferences())

    private val _markets = MutableStateFlow<List<MarketInstrument>>(GlobalMarketsCatalog.allInstruments)
    val markets: StateFlow<List<MarketInstrument>> = _markets.asStateFlow()

    private val _marketsRefreshing = MutableStateFlow(false)
    val marketsRefreshing: StateFlow<Boolean> = _marketsRefreshing.asStateFlow()

    private val _marketsSyncStatus = MutableStateFlow("Tap refresh to load public ECB FX & CoinGecko spot quotes.")
    val marketsSyncStatus: StateFlow<String> = _marketsSyncStatus.asStateFlow()

    private val _lastSyncTimestamp = MutableStateFlow("")
    val lastSyncTimestamp: StateFlow<String> = _lastSyncTimestamp.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    // Firestore streams with two-tier CancellationException / FirebaseFirestoreException unwrapping
    private fun <T> unwrapFirestoreError(streamName: String, flow: kotlinx.coroutines.flow.Flow<T>): StateFlow<UiState<T>> =
        flow.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                val root = fsErr ?: error
                Log.e(TAG, "Stream $streamName failed", root)
                emit(UiState.Error(root.localizedMessage ?: "Failed to load $streamName"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val profileState: StateFlow<UiState<UserProfile?>> =
        unwrapFirestoreError("profile", firestoreRepo.observeProfile())

    val watchlistState: StateFlow<UiState<List<WatchlistItem>>> =
        unwrapFirestoreError("watchlist", firestoreRepo.observeWatchlist())

    val conversationsState: StateFlow<UiState<List<AiConversation>>> =
        unwrapFirestoreError("conversations", firestoreRepo.observeConversations())

    val reportsState: StateFlow<UiState<List<ResearchReport>>> =
        unwrapFirestoreError("reports", firestoreRepo.observeReports())

    val academyProgressState: StateFlow<UiState<List<ChapterProgress>>> =
        unwrapFirestoreError("academy progress", firestoreRepo.observeAcademyProgress())

    val cachedReports: StateFlow<List<CachedReportEntity>> = offlineDb.reportDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val cachedLessons: StateFlow<List<CachedLessonEntity>> = offlineDb.lessonDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // --- Improvement Suite State Flows ---
    val setupRecordsState: StateFlow<UiState<List<SetupRecord>>> =
        unwrapFirestoreError("setup records", firestoreRepo.observeSetupRecords())

    val experimentsState: StateFlow<UiState<List<ResearchExperiment>>> =
        unwrapFirestoreError("experiments", firestoreRepo.observeExperiments())

    val journalEntriesState: StateFlow<UiState<List<JournalEntry>>> =
        unwrapFirestoreError("journal entries", firestoreRepo.observeJournalEntries())

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        unwrapFirestoreError("notifications", firestoreRepo.observeNotifications())

    val knowledgeDocs: StateFlow<List<KnowledgeDocumentRecord>> = offlineDb.knowledgeDocDao().observeAll()
        .map { entities ->
            entities.map { e ->
                KnowledgeDocumentRecord(
                    id = e.id,
                    title = e.title,
                    fileType = e.fileType,
                    sha256 = e.sha256,
                    pageCount = e.pageCount,
                    fullText = e.fullText,
                    tags = e.tags,
                    allowAiAssistant = e.allowAiAssistant,
                    allowSetupGenerator = e.allowSetupGenerator,
                    allowSetupReview = e.allowSetupReview,
                    allowTradingAcademy = e.allowTradingAcademy,
                    allowResearchIntelligence = e.allowResearchIntelligence,
                    createdAtUtc = e.createdAtUtc
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val auditEvents: StateFlow<List<AuditEventEntity>> = offlineDb.auditEventDao().observeRecent()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Active AI conversation state
    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    val activeMessagesState: StateFlow<UiState<List<AiMessage>>> = _activeConversationId
        .flatMapLatest { convId ->
            if (convId.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else firestoreRepo.observeMessages(convId)
                .map<List<AiMessage>, UiState<List<AiMessage>>> { UiState.Success(it) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    emit(UiState.Error((fsErr ?: error).localizedMessage ?: "Failed to load messages"))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    private val _aiStreamingText = MutableStateFlow<String?>(null)
    val aiStreamingText: StateFlow<String?> = _aiStreamingText.asStateFlow()

    private val _aiLoading = MutableStateFlow(false)
    val aiLoading: StateFlow<Boolean> = _aiLoading.asStateFlow()

    private val _aiError = MutableStateFlow<String?>(null)
    val aiError: StateFlow<String?> = _aiError.asStateFlow()

    // Scenario engine state
    private val _scenarioState = MutableStateFlow<UiState<ScenarioAnalysisResult>>(UiState.Idle)
    val scenarioState: StateFlow<UiState<ScenarioAnalysisResult>> = _scenarioState.asStateFlow()

    // Document / Scanner analysis state
    private val _scannerAnalysisState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val scannerAnalysisState: StateFlow<UiState<String>> = _scannerAnalysisState.asStateFlow()

    // 4-Role Setup Generator & Review States
    private val _setupGenState = MutableStateFlow<UiState<FourRoleAnalysisResult>>(UiState.Idle)
    val setupGenState: StateFlow<UiState<FourRoleAnalysisResult>> = _setupGenState.asStateFlow()

    private val _setupReviewState = MutableStateFlow<UiState<FourRoleAnalysisResult>>(UiState.Idle)
    val setupReviewState: StateFlow<UiState<FourRoleAnalysisResult>> = _setupReviewState.asStateFlow()

    init {
        val user = Firebase.auth.currentUser
        viewModelScope.launch {
            firestoreRepo.ensureUserProfile(
                displayName = user?.displayName ?: "Junior Trader",
                email = user?.email
            )
            // Pre-cache Volume 1 offline
            cacheVolumeLessons(1)
            // Mirror online reports to Room offline cache
            launch {
                reportsState.collect { st ->
                    if (st is UiState.Success) {
                        val entities = st.data.map { r ->
                            CachedReportEntity(
                                id = r.id,
                                title = r.title,
                                symbol = r.symbol,
                                reportType = r.reportType,
                                conclusion = r.conclusion,
                                executiveSummary = r.executiveSummary,
                                content = r.content,
                                dataTimestamp = r.dataTimestamp,
                                sources = r.sources,
                                cachedAtMs = System.currentTimeMillis()
                            )
                        }
                        if (entities.isNotEmpty()) {
                            offlineDb.reportDao().upsertAll(entities)
                        }
                    }
                }
            }
            // Load cached market quotes first, then attempt live public fetch
            loadCachedMarketQuotes()
            refreshMarkets()
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun clearAiError() {
        _aiError.value = null
    }

    private suspend fun loadCachedMarketQuotes() {
        val cached = offlineDb.marketQuoteDao().getAll()
        if (cached.isNotEmpty()) {
            val map = cached.associateBy { it.symbol }
            _markets.value = _markets.value.map { inst ->
                val c = map[inst.symbol]
                if (c != null) {
                    inst.copy(
                        price = c.price,
                        changePercent24h = c.changePercent24h,
                        provider = "CACHED: ${c.provider}",
                        timestampUtc = c.timestampUtc,
                        delayInfo = "Cached snapshot (not live)",
                        marketStatus = "Offline Cache"
                    )
                } else inst
            }
            _lastSyncTimestamp.value = cached.first().timestampUtc
            _marketsSyncStatus.value = "Showing cached quotes from ${cached.first().timestampUtc} (not live)."
        }
    }

    fun refreshMarkets() {
        if (_marketsRefreshing.value) return
        viewModelScope.launch {
            _marketsRefreshing.value = true
            try {
                if (!networkMonitor.isCurrentlyOnline()) {
                    _marketsSyncStatus.value = "Offline — displaying cached or reference data only."
                    return@launch
                }
                val snap = marketService.fetchLiveQuotes()
                val updated = marketService.applySnapshot(GlobalMarketsCatalog.allInstruments, snap)
                _markets.value = updated
                _lastSyncTimestamp.value = snap.fetchedAtUtc

                // Cache live fetched quotes locally
                val toCache = updated.mapNotNull { inst ->
                    inst.price?.let { p ->
                        CachedMarketQuoteEntity(
                            symbol = inst.symbol,
                            price = p,
                            changePercent24h = inst.changePercent24h,
                            provider = inst.provider,
                            timestampUtc = inst.timestampUtc,
                            cachedAtMs = System.currentTimeMillis()
                        )
                    }
                }
                if (toCache.isNotEmpty()) {
                    offlineDb.marketQuoteDao().upsertAll(toCache)
                }
                val liveCount = toCache.size
                _marketsSyncStatus.value = buildString {
                    append("Updated $liveCount public instruments · ${snap.fetchedAtUtc}")
                    if (!snap.errorSummary.isNullOrBlank()) append(" (${snap.errorSummary})")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Market refresh failed", e)
                _marketsSyncStatus.value = "Market sync unavailable: ${e.localizedMessage ?: "network error"}"
            } finally {
                _marketsRefreshing.value = false
            }
        }
    }

    fun toggleWatchlist(instrument: MarketInstrument) {
        val currentList = (watchlistState.value as? UiState.Success)?.data.orEmpty()
        val saved = currentList.any { it.id == instrument.docKey }
        viewModelScope.launch {
            val res = firestoreRepo.toggleWatchlist(
                symbolKey = instrument.docKey,
                symbol = instrument.symbol,
                name = instrument.name,
                category = instrument.category.name,
                currentlySaved = saved
            )
            res.onSuccess { nowSaved ->
                _statusMessage.value = if (nowSaved) "Added ${instrument.symbol} to watchlist"
                else "Removed ${instrument.symbol} from watchlist"
            }.onFailure {
                _statusMessage.value = "Watchlist update failed: ${it.localizedMessage}"
            }
        }
    }

    // --- AI Chat ---
    fun selectConversation(conversationId: String?) {
        _activeConversationId.value = conversationId
        _aiError.value = null
        _aiStreamingText.value = null
    }

    fun startNewConversation() {
        _activeConversationId.value = null
        _aiError.value = null
        _aiStreamingText.value = null
    }

    fun sendChatMessage(
        prompt: String,
        images: List<Bitmap> = emptyList(),
        attachmentSummary: String = "",
        ocrText: String = "",
        conversationTitleHint: String? = null
    ) {
        if (prompt.isBlank() && images.isEmpty() && ocrText.isBlank()) return
        if (_aiLoading.value) return

        val existingHistory = (activeMessagesState.value as? UiState.Success)?.data.orEmpty()
            .map { it.role to it.text }

        viewModelScope.launch {
            _aiLoading.value = true
            _aiError.value = null
            _aiStreamingText.value = null
            try {
                var convId = _activeConversationId.value
                if (convId.isNullOrBlank()) {
                    val title = (conversationTitleHint ?: prompt.ifBlank { "Chart & Document Analysis" })
                        .replace("\n", " ").take(64)
                    val created = firestoreRepo.createConversation(title, prompt.take(200))
                    convId = created.getOrElse { throw it }
                    _activeConversationId.value = convId
                }

                firestoreRepo.appendMessage(
                    conversationId = convId,
                    role = "user",
                    text = prompt.ifBlank { "Analyze attached media." },
                    attachmentSummary = attachmentSummary.ifBlank { null },
                    ocrText = ocrText.ifBlank { null }
                )

                val marketSnippet = buildVerifiedMarketContextSnippet(prompt)
                val aclContext = buildAuthorizedLibraryContext(KnowledgeFeature.AI_ASSISTANT, prompt)
                val fullUserPrompt = buildString {
                    append(prompt)
                    if (marketSnippet.isNotBlank()) append("\n\n[Verified In-App Feed Snapshot]\n").append(marketSnippet)
                    if (aclContext.isNotBlank()) append("\n\n").append(aclContext)
                }

                val reply = aiRepo.streamChatReply(
                    history = existingHistory,
                    userPrompt = fullUserPrompt,
                    images = images,
                    ocrContext = ocrText
                ) { partial ->
                    _aiStreamingText.value = partial
                }

                firestoreRepo.appendMessage(
                    conversationId = convId,
                    role = "model",
                    text = reply
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI chat timed out", e)
                _aiError.value = "AI request timed out. Please try a shorter prompt or retry."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI chat error", e)
                _aiError.value = e.localizedMessage ?: "AI Assistant encountered an error."
            } finally {
                _aiStreamingText.value = null
                _aiLoading.value = false
            }
        }
    }

    private fun buildVerifiedMarketContextSnippet(query: String): String {
        val q = query.uppercase()
        val matched = _markets.value.filter { inst ->
            q.contains(inst.symbol.uppercase()) ||
                q.contains(inst.symbol.replace("/", "").uppercase()) ||
                (inst.name.length > 4 && q.contains(inst.name.uppercase()))
        }.take(5)
        val sourceList = if (matched.isNotEmpty()) matched else _markets.value.filter { it.price != null }.take(6)
        return sourceList.joinToString("\n") { inst ->
            val pStr = inst.price?.let { formatSmartPrice(it, inst.symbol) } ?: "Unavailable (Licensed feed required)"
            "${inst.symbol}: $pStr | Provider: ${inst.provider} | Timestamp: ${inst.timestampUtc.ifBlank { "N/A" }} | Delay: ${inst.delayInfo}"
        }
    }

    fun toggleConversationSaved(conversation: AiConversation) {
        viewModelScope.launch {
            firestoreRepo.toggleConversationSaved(conversation.id, !conversation.saved)
                .onFailure { _statusMessage.value = "Could not update saved state." }
        }
    }

    fun deleteConversation(conversationId: String) {
        viewModelScope.launch {
            if (_activeConversationId.value == conversationId) {
                _activeConversationId.value = null
            }
            firestoreRepo.deleteConversation(conversationId)
                .onSuccess { _statusMessage.value = "Conversation deleted" }
                .onFailure { _statusMessage.value = "Failed to delete conversation" }
        }
    }

    fun setMessageFeedback(messageId: String, feedback: String) {
        val convId = _activeConversationId.value ?: return
        viewModelScope.launch {
            firestoreRepo.setMessageFeedback(convId, messageId, feedback)
        }
    }

    // --- Scanner / Document AI ---
    fun analyzeScannedMedia(images: List<Bitmap>, ocrText: String, instruction: String) {
        viewModelScope.launch {
            _scannerAnalysisState.value = UiState.Loading
            try {
                val result = aiRepo.analyzeDocumentOrImages(
                    images = images,
                    ocrText = ocrText,
                    instruction = instruction
                ) { partial ->
                    _scannerAnalysisState.value = UiState.Success(partial)
                }
                _scannerAnalysisState.value = UiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                _scannerAnalysisState.value = UiState.Error("Analysis timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Scanner analysis error", e)
                _scannerAnalysisState.value = UiState.Error(e.localizedMessage ?: "Vision analysis failed.")
            }
        }
    }

    fun clearScannerAnalysis() {
        _scannerAnalysisState.value = UiState.Idle
    }

    // --- Scenario Engine & Reports ---
    fun generateScenarioReport(instrument: MarketInstrument, reportType: String = "ASSET", userQuestion: String = "") {
        viewModelScope.launch {
            _scenarioState.value = UiState.Loading
            try {
                val ctx = buildString {
                    appendLine("Instrument: ${instrument.symbol} (${instrument.name})")
                    appendLine("Category: ${instrument.category.label}")
                    appendLine("Latest Available Price: ${instrument.price?.let { formatSmartPrice(it, instrument.symbol) } ?: "Not available — licensed exchange feed required"}")
                    instrument.changePercent24h?.let { appendLine("24h/Recent Change: ${String.format("%.2f%%", it)}") }
                    instrument.high24h?.let { appendLine("24h High: $it") }
                    instrument.low24h?.let { appendLine("24h Low: $it") }
                    instrument.volume24h?.let { appendLine("24h Volume: $it") }
                    appendLine("Provider: ${instrument.provider}")
                    appendLine("Timestamp: ${instrument.timestampUtc.ifBlank { "No live timestamp" }}")
                    appendLine("Delay Info: ${instrument.delayInfo}")
                    appendLine("Background: ${instrument.summaryNote}")
                }
                val result = aiRepo.generateScenarioReport(
                    symbol = instrument.symbol,
                    reportType = reportType,
                    marketContext = ctx,
                    userQuestion = userQuestion
                )
                _scenarioState.value = UiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                _scenarioState.value = UiState.Error("Report generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Scenario report failed", e)
                _scenarioState.value = UiState.Error(e.localizedMessage ?: "Failed to generate scenario report.")
            }
        }
    }

    fun saveScenarioAsReport(result: ScenarioAnalysisResult, reportType: String = "ASSET") {
        val fullText = buildString {
            appendLine("BULLISH SCENARIO:\n${result.bullishScenario}\n")
            appendLine("BEARISH SCENARIO:\n${result.bearishScenario}\n")
            appendLine("RELATIVE EVIDENCE STRENGTH:\n${result.relativeStrength}\n")
            appendLine("HIGHER-TIMEFRAME CONDITIONS (D1/H4):\n${result.higherTimeframe}\n")
            appendLine("LOWER-TIMEFRAME EVIDENCE (H1/M30/M15/M5/M1):\n${result.lowerTimeframe}\n")
            appendLine("FUNDAMENTAL DRIVERS:\n${result.fundamentalDrivers}\n")
            appendLine("TECHNICAL DRIVERS & LIMITS:\n${result.technicalDrivers}\n")
            appendLine("NEWS & ECONOMIC-EVENT RISKS:\n${result.newsAndEventRisks}\n")
            appendLine("VOLATILITY ASSESSMENT:\n${result.volatilityAssessment}\n")
            appendLine("MISSING INFORMATION:\n${result.missingInformation}\n")
            appendLine("CONFIRMATION CONDITIONS:\n${result.confirmationConditions}\n")
            appendLine("INVALIDATION CONDITIONS:\n${result.invalidationConditions}\n")
            appendLine("RESEARCH TIPS:\n${result.researchTips}")
        }
        viewModelScope.launch {
            val res = firestoreRepo.saveReport(
                title = "${result.symbol} — $reportType Research Report",
                symbol = result.symbol,
                reportType = reportType,
                conclusion = result.conclusion,
                executiveSummary = result.executiveSummary,
                content = fullText,
                dataTimestamp = result.dataTimestamp,
                sources = result.sources
            )
            res.onSuccess {
                _statusMessage.value = "Report saved to cloud & offline library"
            }.onFailure {
                _statusMessage.value = "Could not save report: ${it.localizedMessage}"
            }
        }
    }

    fun deleteReport(reportId: String) {
        viewModelScope.launch {
            firestoreRepo.deleteReport(reportId).onSuccess {
                offlineDb.reportDao().deleteById(reportId)
                _statusMessage.value = "Report deleted"
            }.onFailure {
                _statusMessage.value = "Failed to delete report"
            }
        }
    }

    // --- Academy ---
    fun saveChapterProgress(
        volumeNumber: Int,
        chapterNumber: Int,
        chapterTitle: String,
        completed: Boolean,
        bookmarked: Boolean,
        quizScore: Int,
        quizTotal: Int
    ) {
        viewModelScope.launch {
            firestoreRepo.saveChapterProgress(
                volumeNumber, chapterNumber, chapterTitle, completed, bookmarked, quizScore, quizTotal
            ).onSuccess {
                _statusMessage.value = "Progress synced"
            }.onFailure {
                _statusMessage.value = "Failed to sync progress"
            }
        }
    }

    fun toggleDownloadedVolume(volumeNumber: Int) {
        viewModelScope.launch {
            val currentlyDownloaded = localPrefs.value.downloadedVolumes.contains(volumeNumber.toString())
            prefsStore.toggleDownloadedVolume(volumeNumber)
            if (currentlyDownloaded) {
                offlineDb.lessonDao().deleteVolume(volumeNumber)
                _statusMessage.value = "Removed Volume $volumeNumber offline cache"
            } else {
                cacheVolumeLessons(volumeNumber)
                _statusMessage.value = "Volume $volumeNumber downloaded for offline reading"
            }
        }
    }

    private suspend fun cacheVolumeLessons(volumeNumber: Int) {
        val vol = AcademyCurriculum.volumes.firstOrNull { it.volumeNumber == volumeNumber } ?: return
        val entities = vol.chapters.map { ch ->
            CachedLessonEntity(
                chapterKey = "vol_${ch.volumeNumber}_ch_${ch.chapterNumber}",
                volumeNumber = ch.volumeNumber,
                chapterNumber = ch.chapterNumber,
                title = ch.title,
                beginnerSummary = ch.beginnerSummary,
                advancedExplanation = ch.advancedExplanation,
                keyFormula = ch.keyFormula,
                workedExample = ch.workedExample,
                cachedAtMs = System.currentTimeMillis()
            )
        }
        offlineDb.lessonDao().upsertAll(entities)
    }

    // --- Preferences & Security ---
    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setDarkTheme(enabled)
            firestoreRepo.updateProfilePreferences(darkTheme = enabled)
        }
    }

    fun setExperienceLevel(level: String) {
        viewModelScope.launch {
            prefsStore.setExperienceLevel(level)
            firestoreRepo.updateProfilePreferences(experienceLevel = level)
        }
    }

    fun setNotificationPrefs(
        enabled: Boolean? = null,
        econ: Boolean? = null,
        reports: Boolean? = null,
        lessons: Boolean? = null
    ) {
        viewModelScope.launch {
            enabled?.let {
                prefsStore.setNotificationsEnabled(it)
                firestoreRepo.updateProfilePreferences(notificationsEnabled = it)
            }
            econ?.let { prefsStore.setNotifyEconomicEvents(it) }
            reports?.let { prefsStore.setNotifyResearchReports(it) }
            lessons?.let { prefsStore.setNotifyLessonReminders(it) }
        }
    }

    // --- Helper: Strict Pre-Retrieval ACL Context ---
    private suspend fun buildAuthorizedLibraryContext(feature: KnowledgeFeature, query: String): String {
        val allDocs = offlineDb.knowledgeDocDao().getAll().map { e ->
            KnowledgeDocumentRecord(
                id = e.id, title = e.title, fileType = e.fileType, sha256 = e.sha256,
                pageCount = e.pageCount, fullText = e.fullText, tags = e.tags,
                allowAiAssistant = e.allowAiAssistant, allowSetupGenerator = e.allowSetupGenerator,
                allowSetupReview = e.allowSetupReview, allowTradingAcademy = e.allowTradingAcademy,
                allowResearchIntelligence = e.allowResearchIntelligence, createdAtUtc = e.createdAtUtc
            )
        }
        val chunks = KnowledgeRetrievalService.retrieveForFeature(allDocs, feature, query, maxChunks = 4)
        return KnowledgeRetrievalService.formatChunksForPrompt(chunks, feature)
    }

    private suspend fun logAuditEvent(eventType: String, feature: String, summary: String, latencyMs: Long = 0L) {
        offlineDb.auditEventDao().insert(
            AuditEventEntity(
                eventType = eventType,
                feature = feature,
                summary = summary.take(300),
                latencyMs = latencyMs,
                timestampUtc = TimestampUtil.nowUtc(),
                createdAtMs = System.currentTimeMillis()
            )
        )
    }

    // --- Setup Generator (STRICT 7/7) & Setup Review (FLEXIBLE A/B/C) ---
    fun clearSetupGenResult() {
        _setupGenState.value = UiState.Idle
    }

    fun generateSetup7Timeframes(
        symbol: String,
        imagesByTf: List<Pair<String, Bitmap>>,
        hashes: List<String>,
        userNote: String
    ) {
        if (imagesByTf.size != REQUIRED_SETUP_TIMEFRAMES.size) {
            _setupGenState.value = UiState.Error("Setup Generator strictly requires all 7 timeframe screenshots (D1, H4, H1, M30, M15, M5, M1).")
            return
        }
        viewModelScope.launch {
            _setupGenState.value = UiState.Loading
            val startMs = System.currentTimeMillis()
            try {
                val marketSnippet = buildVerifiedMarketContextSnippet(symbol)
                val aclContext = buildAuthorizedLibraryContext(KnowledgeFeature.SETUP_GENERATOR, "$symbol $userNote")
                val evidence = mutableListOf(
                    EvidenceItem("ev_charts", "User Upload (7/7)", "USER_CHART", "Attached all 7 timeframe screenshots (${hashes.joinToString(", ")})", "", TimestampUtil.nowUtc(), VerificationState.PARTIALLY_VERIFIED)
                )
                if (marketSnippet.isNotBlank()) {
                    evidence.add(EvidenceItem("ev_feed", "In-App Public Feed", "PUBLIC_FEED", marketSnippet.take(200), "", TimestampUtil.nowUtc(), VerificationState.VERIFIED))
                }
                val result = aiRepo.runFourRoleAnalysis(
                    symbol = symbol,
                    workflowLabel = "SETUP GENERATOR — 7/7 TIMEFRAMES",
                    attachedTimeframes = REQUIRED_SETUP_TIMEFRAMES,
                    missingTimeframes = emptyList(),
                    images = imagesByTf,
                    evidenceItems = evidence,
                    authorizedLibraryContext = aclContext,
                    marketContext = marketSnippet,
                    userNote = userNote
                )
                _setupGenState.value = UiState.Success(result)
                logAuditEvent("GATE_${result.gateVerdict.label}", "SetupGenerator", "$symbol → ${result.conclusion}", System.currentTimeMillis() - startMs)
                firestoreRepo.createNotification(
                    AppNotification(
                        category = "RESEARCH",
                        title = "Setup Generated: $symbol",
                        preview = "${result.conclusion} (Gate ${result.gateVerdict.label}) • 7/7 charts analyzed.",
                        deepLinkRoute = "SETUP_GENERATOR",
                        dedupeKey = "setup_gen_${symbol}_${result.contentHash.take(12)}"
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _setupGenState.value = UiState.Error(e.localizedMessage ?: "Setup generation failed.")
            }
        }
    }

    fun runSetupReview(
        symbol: String,
        reviewMode: ReviewMode,
        parentSetupId: String,
        originalSetupText: String,
        imagesByTf: List<Pair<String, Bitmap>>,
        userNote: String
    ) {
        viewModelScope.launch {
            _setupReviewState.value = UiState.Loading
            val startMs = System.currentTimeMillis()
            try {
                val attached = imagesByTf.map { it.first }
                val missing = REQUIRED_SETUP_TIMEFRAMES.filterNot { it in attached }
                val marketSnippet = buildVerifiedMarketContextSnippet(symbol)
                val aclContext = buildAuthorizedLibraryContext(KnowledgeFeature.SETUP_REVIEW, "$symbol $userNote $originalSetupText")
                val evidence = mutableListOf<EvidenceItem>()
                if (originalSetupText.isNotBlank()) {
                    evidence.add(EvidenceItem("ev_orig", "Immutable Original Setup", "USER_DOC", "Original setup provided for audit.", "", TimestampUtil.nowUtc(), VerificationState.PARTIALLY_VERIFIED))
                }
                if (attached.isNotEmpty()) {
                    evidence.add(EvidenceItem("ev_imgs", "Review Screenshots", "USER_CHART", "${attached.size}/7 timeframes attached.", "", TimestampUtil.nowUtc(), VerificationState.PARTIALLY_VERIFIED))
                } else {
                    evidence.add(EvidenceItem("ev_no_img", "Zero-Screenshot Mode", "MISSING", "Cannot verify live chart conditions.", "", TimestampUtil.nowUtc(), VerificationState.MISSING))
                }
                val result = aiRepo.runFourRoleAnalysis(
                    symbol = symbol,
                    workflowLabel = reviewMode.label,
                    attachedTimeframes = attached,
                    missingTimeframes = missing,
                    images = imagesByTf,
                    evidenceItems = evidence,
                    authorizedLibraryContext = aclContext,
                    originalSetupText = originalSetupText,
                    marketContext = marketSnippet,
                    userNote = userNote
                )
                _setupReviewState.value = UiState.Success(result)
                logAuditEvent("GATE_${result.gateVerdict.label}", "SetupReview", "$symbol (${reviewMode.name}) → ${result.conclusion}", System.currentTimeMillis() - startMs)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _setupReviewState.value = UiState.Error(e.localizedMessage ?: "Setup review failed.")
            }
        }
    }

    fun saveSetupRecord(
        result: FourRoleAnalysisResult,
        mode: String,
        parentSetupId: String,
        originalSnapshot: String,
        attachedTfs: List<String>,
        missingTfs: List<String>,
        screenshotHashes: List<String>,
        infographicPath: String
    ) {
        viewModelScope.launch {
            val existing = (setupRecordsState.value as? UiState.Success)?.data.orEmpty()
            val version = if (parentSetupId.isBlank()) 1L else {
                (existing.filter { it.id == parentSetupId || it.parentSetupId == parentSetupId }.maxOfOrNull { it.versionNumber } ?: 1L) + 1L
            }
            val fullContent = buildString {
                appendLine("=== ROLE 1: EVIDENCE & INGESTION ===\n${result.evidenceStage.content}\n")
                appendLine("=== ROLE 2: BULLISH THESIS ===\n${result.bullishStage.content}\n")
                appendLine("=== ROLE 3: BEARISH THESIS ===\n${result.bearishStage.content}\n")
                appendLine("=== ROLE 4: SUPERVISOR AUDIT ===\n${result.supervisorStage.content}\n")
                appendLine("=== TIMEFRAMES ===\n${result.timeframesSummary}\n")
                appendLine("=== CONFIRMATION ===\n${result.confirmationConditions}\n")
                appendLine("=== INVALIDATION ===\n${result.invalidationConditions}\n")
                appendLine("=== MISSING INFO & LIMITS ===\n${result.missingInformation}\n")
                appendLine("=== SOURCES & CLAIMS ===\n${result.sourcesAndClaims}")
            }
            val rec = SetupRecord(
                symbol = result.symbol,
                mode = mode,
                parentSetupId = parentSetupId,
                versionNumber = version,
                timeframesIncluded = attachedTfs.joinToString(","),
                missingTimeframes = missingTfs.joinToString(","),
                conclusion = result.conclusion,
                gateVerdict = result.gateVerdict.label,
                verificationState = result.verificationState.name,
                executiveSummary = result.executiveSummary,
                reportContent = fullContent,
                originalImmutableSnapshot = originalSnapshot,
                exAnteVsExPostNote = if (mode.startsWith("REVIEW")) "Original record preserved separately; revision v$version generated at ${result.dataTimestamp}." else "",
                screenshotHashes = screenshotHashes.joinToString(","),
                contentHash = result.contentHash,
                infographicPath = infographicPath,
                rubricVersion = RUBRIC_VERSION,
                dataTimestamp = result.dataTimestamp
            )
            firestoreRepo.saveSetupRecord(rec)
                .onSuccess {
                    _statusMessage.value = "Saved ${result.symbol} v$version (immutable versioned record)"
                    logAuditEvent("SETUP_SAVED", mode, "Saved ${result.symbol} v$version hash=${result.contentHash}")
                }
                .onFailure { _statusMessage.value = "Could not save setup record: ${it.localizedMessage}" }
        }
    }

    // --- Knowledge Library (ACL + Cache Revocation) ---
    fun addKnowledgeDocument(doc: KnowledgeDocumentRecord) {
        viewModelScope.launch {
            offlineDb.knowledgeDocDao().upsert(
                KnowledgeDocEntity(
                    id = doc.id,
                    title = doc.title,
                    fileType = doc.fileType,
                    sha256 = doc.sha256,
                    pageCount = doc.pageCount,
                    fullText = doc.fullText,
                    tags = doc.tags,
                    allowAiAssistant = doc.allowAiAssistant,
                    allowSetupGenerator = doc.allowSetupGenerator,
                    allowSetupReview = doc.allowSetupReview,
                    allowTradingAcademy = doc.allowTradingAcademy,
                    allowResearchIntelligence = doc.allowResearchIntelligence,
                    createdAtUtc = doc.createdAtUtc,
                    updatedAtMs = System.currentTimeMillis()
                )
            )
            firestoreRepo.upsertKnowledgeDocMeta(
                KnowledgeDocMeta(
                    id = doc.id,
                    title = doc.title,
                    fileType = doc.fileType,
                    sha256 = doc.sha256,
                    pageCount = doc.pageCount.toLong(),
                    tags = doc.tags,
                    textExcerpt = doc.fullText.take(1200),
                    allowAiAssistant = doc.allowAiAssistant,
                    allowSetupGenerator = doc.allowSetupGenerator,
                    allowSetupReview = doc.allowSetupReview,
                    allowTradingAcademy = doc.allowTradingAcademy,
                    allowResearchIntelligence = doc.allowResearchIntelligence
                )
            )
            logAuditEvent("DOC_INGESTED", "KnowledgeLibrary", "Indexed '${doc.title}' (${doc.fileType}, ${doc.pageCount}p)")
            _statusMessage.value = "Indexed '${doc.title}' in Knowledge Library"
        }
    }

    fun updateKnowledgeDocAcl(updated: KnowledgeDocumentRecord) {
        viewModelScope.launch {
            offlineDb.knowledgeDocDao().upsert(
                KnowledgeDocEntity(
                    id = updated.id,
                    title = updated.title,
                    fileType = updated.fileType,
                    sha256 = updated.sha256,
                    pageCount = updated.pageCount,
                    fullText = updated.fullText,
                    tags = updated.tags,
                    allowAiAssistant = updated.allowAiAssistant,
                    allowSetupGenerator = updated.allowSetupGenerator,
                    allowSetupReview = updated.allowSetupReview,
                    allowTradingAcademy = updated.allowTradingAcademy,
                    allowResearchIntelligence = updated.allowResearchIntelligence,
                    createdAtUtc = updated.createdAtUtc,
                    updatedAtMs = System.currentTimeMillis()
                )
            )
            // Enforce immediate derived-cache invalidation upon revocation
            val allDocs = offlineDb.knowledgeDocDao().getAll().map { e ->
                KnowledgeDocumentRecord(
                    id = e.id, title = e.title, fileType = e.fileType, sha256 = e.sha256,
                    pageCount = e.pageCount, fullText = e.fullText, tags = e.tags,
                    allowAiAssistant = e.allowAiAssistant, allowSetupGenerator = e.allowSetupGenerator,
                    allowSetupReview = e.allowSetupReview, allowTradingAcademy = e.allowTradingAcademy,
                    allowResearchIntelligence = e.allowResearchIntelligence, createdAtUtc = e.createdAtUtc
                )
            }
            val currentCache = offlineDb.derivedCacheDao().getAll().mapNotNull { c ->
                val feat = KnowledgeFeature.entries.firstOrNull { it.key == c.featureKey } ?: return@mapNotNull null
                DerivedCacheItem(c.cacheKey, feat, c.sourceDocIdsCsv.split(",").filter { it.isNotBlank() }, c.content)
            }
            val (kept, invalidated) = KnowledgeRetrievalService.invalidateRevokedCache(currentCache, allDocs)
            if (invalidated > 0) {
                val keptKeys = kept.map { it.cacheKey }.toSet()
                val dropKeys = currentCache.map { it.cacheKey }.filterNot { it in keptKeys }
                if (dropKeys.isNotEmpty()) offlineDb.derivedCacheDao().deleteByKeys(dropKeys)
            }
            firestoreRepo.upsertKnowledgeDocMeta(
                KnowledgeDocMeta(
                    id = updated.id,
                    title = updated.title,
                    fileType = updated.fileType,
                    sha256 = updated.sha256,
                    pageCount = updated.pageCount.toLong(),
                    tags = updated.tags,
                    allowAiAssistant = updated.allowAiAssistant,
                    allowSetupGenerator = updated.allowSetupGenerator,
                    allowSetupReview = updated.allowSetupReview,
                    allowTradingAcademy = updated.allowTradingAcademy,
                    allowResearchIntelligence = updated.allowResearchIntelligence
                )
            )
            logAuditEvent("ACL_CHANGED", "KnowledgeLibrary", "Updated ACL for '${updated.title}' (purged $invalidated derived cache entries)")
            _statusMessage.value = "Updated ACL permissions for '${updated.title}'"
        }
    }

    fun deleteKnowledgeDoc(docId: String) {
        viewModelScope.launch {
            offlineDb.knowledgeDocDao().deleteById(docId)
            firestoreRepo.deleteKnowledgeDocMeta(docId)
            val currentCache = offlineDb.derivedCacheDao().getAll()
            val dropKeys = currentCache.filter { it.sourceDocIdsCsv.split(",").contains(docId) }.map { it.cacheKey }
            if (dropKeys.isNotEmpty()) offlineDb.derivedCacheDao().deleteByKeys(dropKeys)
            logAuditEvent("DOC_DELETED", "KnowledgeLibrary", "Deleted doc $docId & purged ${dropKeys.size} cache entries")
            _statusMessage.value = "Document removed from library & derived caches"
        }
    }

    // --- Experiments & Journal ---
    fun addExperiment(exp: ResearchExperiment) {
        viewModelScope.launch {
            firestoreRepo.createExperiment(exp)
                .onSuccess { _statusMessage.value = "Experiment card saved" }
                .onFailure { _statusMessage.value = "Failed to save experiment" }
        }
    }

    fun deleteExperiment(id: String) {
        viewModelScope.launch {
            firestoreRepo.deleteExperiment(id)
        }
    }

    fun addJournalEntry(entry: JournalEntry) {
        viewModelScope.launch {
            firestoreRepo.createJournalEntry(entry)
                .onSuccess { _statusMessage.value = "Immutable journal entry saved" }
                .onFailure { _statusMessage.value = "Failed to save journal entry" }
        }
    }

    fun addJournalExPostAnnotation(entryId: String, annotation: String, lesson: String, ruleFollowed: Boolean) {
        viewModelScope.launch {
            firestoreRepo.addJournalExPostAnnotation(entryId, annotation, lesson, ruleFollowed)
                .onSuccess { _statusMessage.value = "Ex-post annotation saved (original thesis unchanged)" }
        }
    }

    fun deleteJournalEntry(id: String) {
        viewModelScope.launch {
            firestoreRepo.deleteJournalEntry(id)
        }
    }

    // --- Notifications ---
    fun markNotificationRead(id: String, read: Boolean) {
        viewModelScope.launch {
            firestoreRepo.markNotificationRead(id, read)
        }
    }

    fun deleteNotification(id: String) {
        viewModelScope.launch {
            firestoreRepo.deleteNotification(id)
        }
    }

    fun deleteAllUserData(onComplete: () -> Unit) {
        viewModelScope.launch {
            val res = firestoreRepo.deleteAllUserDataAndProfile()
            offlineDb.reportDao().clearAll()
            offlineDb.knowledgeDocDao().clearAll()
            offlineDb.derivedCacheDao().clearAll()
            offlineDb.localSetupRecordDao().clearAll()
            offlineDb.auditEventDao().clearAll()
            res.onSuccess {
                _statusMessage.value = "Cloud & local data deleted."
                onComplete()
            }.onFailure {
                _statusMessage.value = "Deletion failed: ${it.localizedMessage}"
            }
        }
    }
}

fun formatSmartPrice(price: Double, symbol: String): String = when {
    symbol.contains("JPY") || symbol.contains("HUF") -> String.format("%.3f", price)
    price >= 1000.0 -> String.format("%,.2f", price)
    price >= 10.0 -> String.format("%.3f", price)
    price >= 0.5 -> String.format("%.4f", price)
    else -> String.format("%.5f", price)
}
