package com.example

import android.graphics.Bitmap
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CandlestickChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.NetworkMonitor
import com.example.core.PreferencesStore
import com.example.core.configureAppCheck
import com.example.core.signOutUser
import com.example.data.local.AppDatabase
import com.example.data.model.MarketInstrument
import com.example.data.model.UiState
import com.example.data.remote.GeminiAiRepository
import com.example.data.remote.MarketDataService
import com.example.data.repository.FirestoreRepository
import com.example.ui.components.OfflineBanner
import com.example.ui.screens.AcademyScreen
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.KnowledgeLibraryScreen
import com.example.ui.screens.MacroCalendarScreen
import com.example.ui.screens.MarketDetailScreen
import com.example.ui.screens.MarketsScreen
import com.example.ui.screens.NotificationCenterScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QuantLabScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.ResearchJournalScreen
import com.example.ui.screens.ScannerScreen
import com.example.ui.screens.SetupGeneratorScreen
import com.example.ui.screens.SetupReviewScreen
import com.example.ui.screens.SystemHealthScreen
import com.example.ui.theme.AboyTraderTheme
import com.example.ui.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    MARKETS("Markets", Icons.Rounded.CandlestickChart, Icons.Outlined.CandlestickChart, "nav_markets"),
    ASSISTANT("AI", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_assistant"),
    ACADEMY("Academy", Icons.Rounded.School, Icons.Outlined.School, "nav_academy"),
    PROFILE("Profile", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile")
}

private sealed interface SecondaryScreen {
    data class MarketDetail(val instrumentSymbol: String) : SecondaryScreen
    data object Scanner : SecondaryScreen
    data class MacroCalendar(val initialTab: Int) : SecondaryScreen
    data object QuantLab : SecondaryScreen
    data object Reports : SecondaryScreen
    data object SetupGenerator : SecondaryScreen
    data object SetupReview : SecondaryScreen
    data object KnowledgeLibrary : SecondaryScreen
    data object ResearchJournal : SecondaryScreen
    data object NotificationCenter : SecondaryScreen
    data object SystemHealth : SecondaryScreen
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI, ViewModels, or Firebase ops
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
            DisposableEffect(Unit) {
                val listener = FirebaseAuth.AuthStateListener { auth ->
                    currentUser = auth.currentUser
                }
                Firebase.auth.addAuthStateListener(listener)
                onDispose { Firebase.auth.removeAuthStateListener(listener) }
            }

            if (currentUser == null) {
                AboyTraderTheme(darkTheme = true) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
                    }
                }
            } else {
                val uid = currentUser!!.uid
                val displayName = currentUser?.displayName ?: "Junior Trader"
                val email = currentUser?.email.orEmpty()
                key(uid) {
                    MainAppShell(
                        userId = uid,
                        displayName = displayName,
                        email = email
                    )
                }
            }
        }
    }
}

@Composable
private fun MainAppShell(
    userId: String,
    displayName: String,
    email: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val vm: MainViewModel = viewModel(
        key = userId,
        factory = viewModelFactory {
            initializer {
                MainViewModel(
                    appContext = context.applicationContext,
                    currentUserId = userId,
                    firestoreRepo = FirestoreRepository(context.applicationContext),
                    aiRepo = GeminiAiRepository(),
                    marketService = MarketDataService(),
                    prefsStore = PreferencesStore(context.applicationContext),
                    networkMonitor = NetworkMonitor(context.applicationContext),
                    offlineDb = AppDatabase.getInstance(context.applicationContext)
                )
            }
        }
    )

    val isOnline by vm.isOnline.collectAsStateWithLifecycle()
    val localPrefs by vm.localPrefs.collectAsStateWithLifecycle()
    val markets by vm.markets.collectAsStateWithLifecycle()
    val marketsRefreshing by vm.marketsRefreshing.collectAsStateWithLifecycle()
    val syncStatus by vm.marketsSyncStatus.collectAsStateWithLifecycle()
    val watchlistState by vm.watchlistState.collectAsStateWithLifecycle()
    val conversationsState by vm.conversationsState.collectAsStateWithLifecycle()
    val activeConvId by vm.activeConversationId.collectAsStateWithLifecycle()
    val activeMessagesState by vm.activeMessagesState.collectAsStateWithLifecycle()
    val aiStreaming by vm.aiStreamingText.collectAsStateWithLifecycle()
    val aiLoading by vm.aiLoading.collectAsStateWithLifecycle()
    val aiError by vm.aiError.collectAsStateWithLifecycle()
    val reportsState by vm.reportsState.collectAsStateWithLifecycle()
    val cachedReports by vm.cachedReports.collectAsStateWithLifecycle()
    val cachedLessons by vm.cachedLessons.collectAsStateWithLifecycle()
    val progressState by vm.academyProgressState.collectAsStateWithLifecycle()
    val scenarioState by vm.scenarioState.collectAsStateWithLifecycle()
    val scannerState by vm.scannerAnalysisState.collectAsStateWithLifecycle()
    val statusMessage by vm.statusMessage.collectAsStateWithLifecycle()
    val setupGenState by vm.setupGenState.collectAsStateWithLifecycle()
    val setupReviewState by vm.setupReviewState.collectAsStateWithLifecycle()
    val setupRecordsState by vm.setupRecordsState.collectAsStateWithLifecycle()
    val experimentsState by vm.experimentsState.collectAsStateWithLifecycle()
    val journalState by vm.journalEntriesState.collectAsStateWithLifecycle()
    val notificationsState by vm.notificationsState.collectAsStateWithLifecycle()
    val knowledgeDocs by vm.knowledgeDocs.collectAsStateWithLifecycle()
    val auditEvents by vm.auditEvents.collectAsStateWithLifecycle()

    val watchlist = (watchlistState as? UiState.Success)?.data.orEmpty()
    val conversations = (conversationsState as? UiState.Success)?.data.orEmpty()
    val messages = (activeMessagesState as? UiState.Success)?.data.orEmpty()
    val reports = (reportsState as? UiState.Success)?.data.orEmpty()
    val progressList = (progressState as? UiState.Success)?.data.orEmpty()
    val setupRecords = (setupRecordsState as? UiState.Success)?.data.orEmpty()
    val experiments = (experimentsState as? UiState.Success)?.data.orEmpty()
    val journalEntries = (journalState as? UiState.Success)?.data.orEmpty()
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()

    var currentTab by remember { mutableIntStateOf(0) }
    var secondary by remember { mutableStateOf<SecondaryScreen?>(null) }
    var pendingAiPrompt by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            vm.clearStatusMessage()
        }
    }

    fun openAssistantWithPrompt(prompt: String, images: List<Bitmap> = emptyList(), ocr: String = "") {
        secondary = null
        currentTab = MainTab.ASSISTANT.ordinal
        if (images.isNotEmpty() || ocr.isNotBlank()) {
            vm.sendChatMessage(prompt = prompt, images = images, ocrText = ocr, attachmentSummary = "Forwarded from Scanner")
        } else {
            pendingAiPrompt = prompt
        }
    }

    AboyTraderTheme(darkTheme = localPrefs.darkTheme) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (secondary == null) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        MainTab.entries.forEachIndexed { idx, tab ->
                            val selected = currentTab == idx
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = idx },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                OfflineBanner(isOnline = isOnline)
                Box(modifier = Modifier.weight(1f)) {
                    when (val sub = secondary) {
                        is SecondaryScreen.MarketDetail -> {
                            val inst: MarketInstrument = markets.firstOrNull { it.symbol == sub.instrumentSymbol }
                                ?: markets.first()
                            val saved = watchlist.any { it.id == inst.docKey }
                            MarketDetailScreen(
                                instrument = inst,
                                isWatchlisted = saved,
                                scenarioState = scenarioState,
                                onBack = { secondary = null },
                                onToggleWatchlist = { vm.toggleWatchlist(inst) },
                                onGenerateScenario = { rt -> vm.generateScenarioReport(inst, rt) },
                                onSaveReport = { res, rt -> vm.saveScenarioAsReport(res, rt) },
                                onAskAi = { prompt -> openAssistantWithPrompt(prompt) }
                            )
                        }
                        SecondaryScreen.Scanner -> ScannerScreen(
                            analysisState = scannerState,
                            onAnalyzeMedia = { imgs, ocr, instruction -> vm.analyzeScannedMedia(imgs, ocr, instruction) },
                            onClearAnalysis = { vm.clearScannerAnalysis() },
                            onSendToChat = { prompt, imgs, ocr -> openAssistantWithPrompt(prompt, imgs, ocr) },
                            onBack = { secondary = null }
                        )
                        is SecondaryScreen.MacroCalendar -> MacroCalendarScreen(
                            initialTab = sub.initialTab,
                            onBack = { secondary = null },
                            onAskAi = { prompt -> openAssistantWithPrompt(prompt) }
                        )
                        SecondaryScreen.QuantLab -> QuantLabScreen(onBack = { secondary = null })
                        SecondaryScreen.Reports -> ReportsScreen(
                            onlineReports = reports,
                            cachedReports = cachedReports,
                            isOnline = isOnline,
                            onDeleteReport = { vm.deleteReport(it) },
                            onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                            onBack = { secondary = null }
                        )
                        SecondaryScreen.SetupGenerator -> SetupGeneratorScreen(
                            analysisState = setupGenState,
                            onGenerateSetup = { sym, imgs, hashes, note -> vm.generateSetup7Timeframes(sym, imgs, hashes, note) },
                            onSaveSetup = { res, hashes, path ->
                                vm.saveSetupRecord(
                                    result = res,
                                    mode = "SETUP_GENERATOR",
                                    parentSetupId = "",
                                    originalSnapshot = "",
                                    attachedTfs = com.example.core.REQUIRED_SETUP_TIMEFRAMES,
                                    missingTfs = emptyList(),
                                    screenshotHashes = hashes,
                                    infographicPath = path
                                )
                            },
                            onClearResult = { vm.clearSetupGenResult() },
                            onBack = { secondary = null }
                        )
                        SecondaryScreen.SetupReview -> SetupReviewScreen(
                            savedSetups = setupRecords,
                            analysisState = setupReviewState,
                            onRunReview = { sym, mode, parentId, orig, imgs, note ->
                                vm.runSetupReview(sym, mode, parentId, orig, imgs, note)
                            },
                            onSaveReview = { res, mode, parentId, orig, attached, missing, path ->
                                val modeName = when (mode) {
                                    com.example.core.ReviewMode.ORIGINAL_ONLY -> "REVIEW_MODE_A"
                                    com.example.core.ReviewMode.ORIGINAL_WITH_SCREENSHOTS -> "REVIEW_MODE_B"
                                    else -> "REVIEW_MODE_C"
                                }
                                vm.saveSetupRecord(res, modeName, parentId, orig, attached, missing, emptyList(), path)
                            },
                            onBack = { secondary = null }
                        )
                        SecondaryScreen.KnowledgeLibrary -> KnowledgeLibraryScreen(
                            documents = knowledgeDocs,
                            completedChaptersCount = progressList.count { it.completed },
                            onAddDocument = { vm.addKnowledgeDocument(it) },
                            onUpdateAcl = { vm.updateKnowledgeDocAcl(it) },
                            onDeleteDocument = { vm.deleteKnowledgeDoc(it) },
                            onBack = { secondary = null }
                        )
                        SecondaryScreen.ResearchJournal -> ResearchJournalScreen(
                            journalEntries = journalEntries,
                            experiments = experiments,
                            onAddJournal = { vm.addJournalEntry(it) },
                            onAddExPostAnnotation = { id, ann, lesson, ok -> vm.addJournalExPostAnnotation(id, ann, lesson, ok) },
                            onDeleteJournal = { vm.deleteJournalEntry(it) },
                            onAddExperiment = { vm.addExperiment(it) },
                            onDeleteExperiment = { vm.deleteExperiment(it) },
                            onOpenQuantLab = { secondary = SecondaryScreen.QuantLab },
                            onBack = { secondary = null }
                        )
                        SecondaryScreen.NotificationCenter -> NotificationCenterScreen(
                            notifications = notifications,
                            onMarkRead = { id, r -> vm.markNotificationRead(id, r) },
                            onDelete = { vm.deleteNotification(it) },
                            onOpenRoute = { route ->
                                secondary = when (route) {
                                    "SETUP_GENERATOR" -> SecondaryScreen.SetupGenerator
                                    "SETUP_REVIEW" -> SecondaryScreen.SetupReview
                                    "LIBRARY" -> SecondaryScreen.KnowledgeLibrary
                                    "JOURNAL" -> SecondaryScreen.ResearchJournal
                                    "REPORTS" -> SecondaryScreen.Reports
                                    "HEALTH" -> SecondaryScreen.SystemHealth
                                    else -> null
                                }
                            },
                            onBack = { secondary = null }
                        )
                        SecondaryScreen.SystemHealth -> SystemHealthScreen(
                            markets = markets,
                            auditEvents = auditEvents,
                            knowledgeDocCount = knowledgeDocs.size,
                            setupCount = setupRecords.size,
                            onBack = { secondary = null }
                        )
                        null -> when (MainTab.entries[currentTab]) {
                            MainTab.HOME -> HomeScreen(
                                displayName = displayName,
                                markets = markets,
                                isRefreshing = marketsRefreshing,
                                syncStatus = syncStatus,
                                watchlist = watchlist,
                                progressList = progressList,
                                recentReports = reports,
                                onRefreshMarkets = { vm.refreshMarkets() },
                                onOpenMarkets = { currentTab = MainTab.MARKETS.ordinal },
                                onOpenInstrument = { secondary = SecondaryScreen.MarketDetail(it.symbol) },
                                onOpenAssistantCommand = { _, prompt -> openAssistantWithPrompt(prompt) },
                                onOpenScanner = { secondary = SecondaryScreen.Scanner },
                                onOpenMacroCalendar = { tab -> secondary = SecondaryScreen.MacroCalendar(tab) },
                                onOpenQuantLab = { secondary = SecondaryScreen.QuantLab },
                                onOpenAcademy = { currentTab = MainTab.ACADEMY.ordinal },
                                onOpenReports = { secondary = SecondaryScreen.Reports },
                                onOpenSetupGenerator = { secondary = SecondaryScreen.SetupGenerator },
                                onOpenSetupReview = { secondary = SecondaryScreen.SetupReview },
                                onOpenKnowledgeLibrary = { secondary = SecondaryScreen.KnowledgeLibrary },
                                onOpenResearchJournal = { secondary = SecondaryScreen.ResearchJournal },
                                onOpenNotifications = { secondary = SecondaryScreen.NotificationCenter },
                                onOpenSystemHealth = { secondary = SecondaryScreen.SystemHealth }
                            )
                            MainTab.MARKETS -> MarketsScreen(
                                markets = markets,
                                watchlist = watchlist,
                                isRefreshing = marketsRefreshing,
                                syncStatus = syncStatus,
                                onRefresh = { vm.refreshMarkets() },
                                onToggleWatchlist = { vm.toggleWatchlist(it) },
                                onSelectInstrument = { secondary = SecondaryScreen.MarketDetail(it.symbol) },
                                onCompareWithAi = { a, b ->
                                    openAssistantWithPrompt(
                                        "Compare ${a.symbol} (${a.name}, latest: ${a.price ?: "unavailable"}) and ${b.symbol} (${b.name}, latest: ${b.price ?: "unavailable"}): correlation regime, macro drivers, volatility characteristics, and key divergences."
                                    )
                                }
                            )
                            MainTab.ASSISTANT -> AiAssistantScreen(
                                conversations = conversations,
                                activeConversationId = activeConvId,
                                messages = messages,
                                streamingText = aiStreaming,
                                isLoading = aiLoading,
                                errorMessage = aiError,
                                initialPendingPrompt = pendingAiPrompt,
                                onConsumeInitialPrompt = { pendingAiPrompt = null },
                                onSelectConversation = { vm.selectConversation(it) },
                                onNewConversation = { vm.startNewConversation() },
                                onToggleSaveConversation = { vm.toggleConversationSaved(it) },
                                onDeleteConversation = { vm.deleteConversation(it) },
                                onSetFeedback = { msgId, fb -> vm.setMessageFeedback(msgId, fb) },
                                onSendMessage = { p, imgs, note, ocr -> vm.sendChatMessage(p, imgs, note, ocr) },
                                onClearError = { vm.clearAiError() }
                            )
                            MainTab.ACADEMY -> AcademyScreen(
                                progressList = progressList,
                                downloadedVolumes = localPrefs.downloadedVolumes,
                                onToggleDownloadVolume = { vm.toggleDownloadedVolume(it) },
                                onSaveChapterProgress = { vol, ch, title, comp, bm, score, total ->
                                    vm.saveChapterProgress(vol, ch, title, comp, bm, score, total)
                                },
                                onAskAi = { prompt -> openAssistantWithPrompt(prompt) }
                            )
                            MainTab.PROFILE -> ProfileScreen(
                                displayName = displayName,
                                email = email,
                                localPrefs = localPrefs,
                                watchlistCount = watchlist.size,
                                reportsCount = reports.size,
                                completedChaptersCount = progressList.count { it.completed },
                                conversationsCount = conversations.size,
                                cachedLessonsCount = cachedLessons.size,
                                onSetDarkTheme = { vm.setDarkTheme(it) },
                                onSetExperienceLevel = { vm.setExperienceLevel(it) },
                                onSetNotificationPrefs = { en, ec, rp, ls -> vm.setNotificationPrefs(en, ec, rp, ls) },
                                onOpenReports = { secondary = SecondaryScreen.Reports },
                                onOpenNotifications = { secondary = SecondaryScreen.NotificationCenter },
                                onOpenSystemHealth = { secondary = SecondaryScreen.SystemHealth },
                                onSignOut = { signOutUser(credentialManager, scope) },
                                onDeleteAccountData = {
                                    vm.deleteAllUserData {
                                        signOutUser(credentialManager, scope)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
