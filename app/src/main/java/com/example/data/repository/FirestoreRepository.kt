package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.AiConversation
import com.example.data.model.AiMessage
import com.example.data.model.AppNotification
import com.example.data.model.ChapterProgress
import com.example.data.model.JournalEntry
import com.example.data.model.KnowledgeDocMeta
import com.example.data.model.ResearchExperiment
import com.example.data.model.ResearchReport
import com.example.data.model.SetupRecord
import com.example.data.model.UserProfile
import com.example.data.model.WatchlistItem
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreRepository(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing cloud data.")

    private fun <T> safeSnapshotFlow(
        uid: String,
        path: String,
        upstream: Flow<T>
    ): Flow<T> = upstream.catch { error ->
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        if (auth.currentUser?.uid == uid) {
            handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
        }
        throw error
    }

    // --- Profile ---
    suspend fun ensureUserProfile(displayName: String, email: String?): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to displayName.ifBlank { "Trader" }.take(80),
                    "email" to email?.take(160),
                    "darkTheme" to true,
                    "experienceLevel" to "BEGINNER",
                    "notificationsEnabled" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfilePreferences(
        darkTheme: Boolean? = null,
        experienceLevel: String? = null,
        notificationsEnabled: Boolean? = null,
        displayName: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            darkTheme?.let { updates["darkTheme"] = it }
            experienceLevel?.let {
                if (it in listOf("BEGINNER", "INTERMEDIATE", "ADVANCED")) updates["experienceLevel"] = it
            }
            notificationsEnabled?.let { updates["notificationsEnabled"] = it }
            displayName?.takeIf { it.isNotBlank() }?.let { updates["displayName"] = it.take(80) }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            safeSnapshotFlow(
                uid,
                path,
                db.collection("users").document(uid).snapshots().map { snap ->
                    if (snap.exists()) snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    else null
                }
            )
        )
    }

    // --- Watchlist ---
    fun observeWatchlist(): Flow<List<WatchlistItem>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/watchlist"
        emitAll(
            safeSnapshotFlow(
                uid,
                path,
                db.collection("users").document(uid).collection("watchlist")
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(WatchlistItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedBy { it.symbol }
                    }
            )
        )
    }

    suspend fun toggleWatchlist(symbolKey: String, symbol: String, name: String, category: String, currentlySaved: Boolean): Result<Boolean> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanKey = symbolKey.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(128)
        val path = "users/$uid/watchlist/$cleanKey"
        return try {
            val docRef = db.collection("users").document(uid).collection("watchlist").document(cleanKey)
            if (currentlySaved) {
                docRef.delete().await()
                Result.success(false)
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "symbol" to symbol.take(24),
                    "name" to name.take(80),
                    "category" to category.take(40),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Conversations & Messages ---
    fun observeConversations(): Flow<List<AiConversation>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/conversations"
        emitAll(
            safeSnapshotFlow(
                uid,
                path,
                db.collection("users").document(uid).collection("conversations")
                    .orderBy("updatedAt", Query.Direction.DESCENDING)
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(AiConversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }
            )
        )
    }

    fun observeMessages(conversationId: String): Flow<List<AiMessage>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/conversations/$conversationId/messages"
        emitAll(
            safeSnapshotFlow(
                uid,
                path,
                db.collection("users").document(uid)
                    .collection("conversations").document(conversationId)
                    .collection("messages")
                    .orderBy("createdAt", Query.Direction.ASCENDING)
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(AiMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }
            )
        )
    }

    suspend fun createConversation(title: String, firstPreview: String): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/conversations"
        return try {
            val docRef = db.collection("users").document(uid).collection("conversations").document()
            val payload = mapOf(
                "userId" to uid,
                "title" to title.ifBlank { "Market Research" }.take(120),
                "lastMessagePreview" to firstPreview.take(400),
                "messageCount" to 0L,
                "saved" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleConversationSaved(conversationId: String, saved: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/conversations/$conversationId"
        return try {
            db.collection("users").document(uid).collection("conversations").document(conversationId)
                .update(mapOf("saved" to saved, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun appendMessage(
        conversationId: String,
        role: String,
        text: String,
        attachmentSummary: String? = null,
        ocrText: String? = null
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val convRef = db.collection("users").document(uid).collection("conversations").document(conversationId)
        val msgRef = convRef.collection("messages").document()
        return try {
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "role" to if (role == "model") "model" else "user",
                "text" to text.take(24000),
                "attachmentSummary" to attachmentSummary?.takeIf { it.isNotBlank() }?.take(500),
                "ocrText" to ocrText?.takeIf { it.isNotBlank() }?.take(12000),
                "feedback" to "NONE",
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            msgRef.set(payload).await()
            convRef.update(
                mapOf(
                    "lastMessagePreview" to text.replace("\n", " ").take(400),
                    "messageCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(msgRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, msgRef.path)
            Result.failure(e)
        }
    }

    suspend fun setMessageFeedback(conversationId: String, messageId: String, feedback: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeFeedback = if (feedback in listOf("NONE", "HELPFUL", "NEEDS_WORK")) feedback else "NONE"
        val path = "users/$uid/conversations/$conversationId/messages/$messageId"
        return try {
            db.document(path).update("feedback", safeFeedback).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteConversation(conversationId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val convRef = db.collection("users").document(uid).collection("conversations").document(conversationId)
        return try {
            val msgs = convRef.collection("messages").get().await()
            msgs.documents.forEach { it.reference.delete().await() }
            convRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, convRef.path)
            Result.failure(e)
        }
    }

    // --- Reports ---
    fun observeReports(): Flow<List<ResearchReport>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/reports"
        emitAll(
            safeSnapshotFlow(
                uid,
                path,
                db.collection("users").document(uid).collection("reports")
                    .orderBy("updatedAt", Query.Direction.DESCENDING)
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(ResearchReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }
            )
        )
    }

    suspend fun saveReport(
        title: String,
        symbol: String,
        reportType: String,
        conclusion: String,
        executiveSummary: String,
        content: String,
        dataTimestamp: String,
        sources: String
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid).collection("reports").document()
        val validConclusion = if (conclusion in listOf(
                "BULLISH SCENARIO", "BEARISH SCENARIO", "DEVELOPING SCENARIO", "NO ESTABLISHED SETUP"
            )
        ) conclusion else "DEVELOPING SCENARIO"
        val validType = if (reportType in listOf(
                "DAILY", "WEEKLY", "MONTHLY", "ASSET", "EVENT", "MULTI_MARKET", "CASE_STUDY"
            )
        ) reportType else "ASSET"
        return try {
            val payload = mapOf(
                "userId" to uid,
                "title" to title.ifBlank { "$symbol Research Report" }.take(160),
                "symbol" to symbol.ifBlank { "GLOBAL" }.take(32),
                "reportType" to validType,
                "conclusion" to validConclusion,
                "executiveSummary" to executiveSummary.take(2000),
                "content" to content.ifBlank { executiveSummary }.take(40000),
                "dataTimestamp" to dataTimestamp.take(80),
                "sources" to sources.take(1000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteReport(reportId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/reports/$reportId"
        return try {
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Academy Progress ---
    fun observeAcademyProgress(): Flow<List<ChapterProgress>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/academy_progress"
        emitAll(
            safeSnapshotFlow(
                uid,
                path,
                db.collection("users").document(uid).collection("academy_progress")
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(ChapterProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }
            )
        )
    }

    suspend fun saveChapterProgress(
        volumeNumber: Int,
        chapterNumber: Int,
        chapterTitle: String,
        completed: Boolean,
        bookmarked: Boolean,
        quizScore: Int,
        quizTotal: Int
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val key = "vol_${volumeNumber}_ch_${chapterNumber}"
        val path = "users/$uid/academy_progress/$key"
        return try {
            val docRef = db.document(path)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "completed" to completed,
                        "bookmarked" to bookmarked,
                        "quizScore" to quizScore.coerceIn(0, 100).toLong(),
                        "quizTotal" to quizTotal.coerceIn(0, 100).toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "volumeNumber" to volumeNumber.coerceIn(1, 18).toLong(),
                        "chapterNumber" to chapterNumber.coerceIn(1, 74).toLong(),
                        "chapterTitle" to chapterTitle.take(160),
                        "completed" to completed,
                        "bookmarked" to bookmarked,
                        "quizScore" to quizScore.coerceIn(0, 100).toLong(),
                        "quizTotal" to quizTotal.coerceIn(0, 100).toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Setup Generator / Review Records (Immutable Versioned) ---
    fun observeSetupRecords(): Flow<List<SetupRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/setup_records"
        emitAll(
            safeSnapshotFlow(
                uid, path,
                db.collection("users").document(uid).collection("setup_records")
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .snapshots()
                    .map { snap -> snap.toObjects(SetupRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            )
        )
    }

    suspend fun saveSetupRecord(record: SetupRecord): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid).collection("setup_records").document()
        val validMode = if (record.mode in listOf("SETUP_GENERATOR", "REVIEW_MODE_A", "REVIEW_MODE_B", "REVIEW_MODE_C")) record.mode else "SETUP_GENERATOR"
        val validConclusion = if (record.conclusion in listOf("BULLISH SCENARIO", "BEARISH SCENARIO", "DEVELOPING SCENARIO", "NO ESTABLISHED SETUP")) record.conclusion else "DEVELOPING SCENARIO"
        val validGate = if (record.gateVerdict in listOf("PASS", "DOWNGRADE", "ABSTAIN")) record.gateVerdict else "DOWNGRADE"
        val validVerif = if (record.verificationState in listOf("VERIFIED", "PARTIALLY_VERIFIED", "UNVERIFIED", "CONFLICTED", "STALE", "MISSING", "UNKNOWN")) record.verificationState else "PARTIALLY_VERIFIED"
        return try {
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "symbol" to record.symbol.ifBlank { "UNKNOWN" }.take(32),
                "mode" to validMode,
                "parentSetupId" to record.parentSetupId.takeIf { it.isNotBlank() }?.take(128),
                "versionNumber" to record.versionNumber.coerceIn(1L, 500L),
                "timeframesIncluded" to record.timeframesIncluded.take(120),
                "missingTimeframes" to record.missingTimeframes.take(120),
                "conclusion" to validConclusion,
                "gateVerdict" to validGate,
                "verificationState" to validVerif,
                "executiveSummary" to record.executiveSummary.take(2500),
                "reportContent" to record.reportContent.ifBlank { record.executiveSummary }.take(40000),
                "originalImmutableSnapshot" to record.originalImmutableSnapshot.takeIf { it.isNotBlank() }?.take(16000),
                "exAnteVsExPostNote" to record.exAnteVsExPostNote.takeIf { it.isNotBlank() }?.take(4000),
                "screenshotHashes" to record.screenshotHashes.take(2000),
                "contentHash" to record.contentHash.ifBlank { "hash_pending" }.take(128),
                "infographicPath" to record.infographicPath.takeIf { it.isNotBlank() }?.take(500),
                "rubricVersion" to record.rubricVersion.ifBlank { "aboy-rubric-v2" }.take(64),
                "dataTimestamp" to record.dataTimestamp.take(80),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Knowledge Library Metadata & ACLs ---
    fun observeKnowledgeDocs(): Flow<List<KnowledgeDocMeta>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/knowledge_docs"
        emitAll(
            safeSnapshotFlow(
                uid, path,
                db.collection("users").document(uid).collection("knowledge_docs")
                    .orderBy("updatedAt", Query.Direction.DESCENDING)
                    .snapshots()
                    .map { snap -> snap.toObjects(KnowledgeDocMeta::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            )
        )
    }

    suspend fun upsertKnowledgeDocMeta(doc: KnowledgeDocMeta): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanId = doc.id.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(128)
        val docRef = db.collection("users").document(uid).collection("knowledge_docs").document(cleanId)
        val validType = if (doc.fileType in listOf("PDF", "TXT", "MD", "IMAGE")) doc.fileType else "TXT"
        return try {
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "title" to doc.title.ifBlank { "Untitled Document" }.take(180),
                        "tags" to doc.tags.take(400),
                        "allowAiAssistant" to doc.allowAiAssistant,
                        "allowSetupGenerator" to doc.allowSetupGenerator,
                        "allowSetupReview" to doc.allowSetupReview,
                        "allowTradingAcademy" to doc.allowTradingAcademy,
                        "allowResearchIntelligence" to doc.allowResearchIntelligence,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "title" to doc.title.ifBlank { "Untitled Document" }.take(180),
                        "fileType" to validType,
                        "sha256" to doc.sha256.ifBlank { "unknown_hash" }.take(128),
                        "pageCount" to doc.pageCount.coerceIn(1L, 5000L),
                        "tags" to doc.tags.take(400),
                        "textExcerpt" to doc.textExcerpt.take(4000),
                        "allowAiAssistant" to doc.allowAiAssistant,
                        "allowSetupGenerator" to doc.allowSetupGenerator,
                        "allowSetupReview" to doc.allowSetupReview,
                        "allowTradingAcademy" to doc.allowTradingAcademy,
                        "allowResearchIntelligence" to doc.allowResearchIntelligence,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteKnowledgeDocMeta(docId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/knowledge_docs/$docId"
        return try {
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Research Experiments ---
    fun observeExperiments(): Flow<List<ResearchExperiment>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/experiments"
        emitAll(
            safeSnapshotFlow(
                uid, path,
                db.collection("users").document(uid).collection("experiments")
                    .orderBy("updatedAt", Query.Direction.DESCENDING)
                    .snapshots()
                    .map { snap -> snap.toObjects(ResearchExperiment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            )
        )
    }

    suspend fun createExperiment(exp: ResearchExperiment): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid).collection("experiments").document()
        val validStatus = if (exp.status in listOf("HYPOTHESIS", "TESTING", "VALIDATED_REF", "INCONCLUSIVE", "REJECTED")) exp.status else "HYPOTHESIS"
        return try {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to exp.title.ifBlank { "Untitled Experiment" }.take(160),
                    "symbol" to exp.symbol.ifBlank { "GLOBAL" }.take(40),
                    "hypothesis" to exp.hypothesis.ifBlank { "No hypothesis stated" }.take(4000),
                    "assumptions" to exp.assumptions.take(3000),
                    "samplePeriod" to exp.samplePeriod.take(200),
                    "walkForwardNote" to exp.walkForwardNote.take(2000),
                    "status" to validStatus,
                    "metricSummary" to exp.metricSummary.take(2000),
                    "riskLimits" to exp.riskLimits.take(2000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteExperiment(id: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            db.document("users/$uid/experiments/$id").delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid/experiments/$id")
            Result.failure(e)
        }
    }

    // --- Trading Journal & Replay ---
    fun observeJournalEntries(): Flow<List<JournalEntry>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/journal_entries"
        emitAll(
            safeSnapshotFlow(
                uid, path,
                db.collection("users").document(uid).collection("journal_entries")
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .snapshots()
                    .map { snap -> snap.toObjects(JournalEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            )
        )
    }

    suspend fun createJournalEntry(entry: JournalEntry): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid).collection("journal_entries").document()
        val validType = if (entry.entryType in listOf("IDEA", "REPLAY", "POST_MORTEM", "RESEARCH_NOTE")) entry.entryType else "IDEA"
        val validEmotion = if (entry.emotionTag in listOf("NEUTRAL", "CONFIDENT", "HESITANT", "FOMO_RISK", "FATIGUED", "DISCIPLINED")) entry.emotionTag else "NEUTRAL"
        return try {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "symbol" to entry.symbol.ifBlank { "GLOBAL" }.take(40),
                    "entryType" to validType,
                    "thesis" to entry.thesis.ifBlank { "Research note" }.take(6000),
                    "exAnteCutoffUtc" to entry.exAnteCutoffUtc.take(80),
                    "exPostAnnotation" to entry.exPostAnnotation.take(4000),
                    "emotionTag" to validEmotion,
                    "ruleFollowed" to entry.ruleFollowed,
                    "lessonLearned" to entry.lessonLearned.take(2000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun addJournalExPostAnnotation(entryId: String, annotation: String, lesson: String, ruleFollowed: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/journal_entries/$entryId"
        return try {
            db.document(path).update(
                mapOf(
                    "exPostAnnotation" to annotation.take(4000),
                    "lessonLearned" to lesson.take(2000),
                    "ruleFollowed" to ruleFollowed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteJournalEntry(id: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            db.document("users/$uid/journal_entries/$id").delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid/journal_entries/$id")
            Result.failure(e)
        }
    }

    // --- In-App Notifications ---
    fun observeNotifications(): Flow<List<AppNotification>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/notifications"
        emitAll(
            safeSnapshotFlow(
                uid, path,
                db.collection("users").document(uid).collection("notifications")
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .snapshots()
                    .map { snap -> snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            )
        )
    }

    suspend fun createNotification(item: AppNotification): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val validCat = if (item.category in listOf("MARKET", "ECONOMIC", "RESEARCH", "LIBRARY", "ACADEMY", "SECURITY")) item.category else "RESEARCH"
        val docId = item.dedupeKey.takeIf { it.isNotBlank() }?.replace(Regex("[^a-zA-Z0-9_-]"), "_")?.take(128)
        val col = db.collection("users").document(uid).collection("notifications")
        val docRef = if (docId != null) col.document(docId) else col.document()
        return try {
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "category" to validCat,
                        "title" to item.title.ifBlank { "Alert" }.take(160),
                        "preview" to item.preview.take(500),
                        "deepLinkRoute" to item.deepLinkRoute.ifBlank { "HOME" }.take(80),
                        "dedupeKey" to item.dedupeKey.take(160),
                        "read" to false,
                        "expiresAtUtc" to item.expiresAtUtc.take(80),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(id: String, read: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            db.document("users/$uid/notifications/$id").update("read", read).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/notifications/$id")
            Result.failure(e)
        }
    }

    suspend fun deleteNotification(id: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            db.document("users/$uid/notifications/$id").delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid/notifications/$id")
            Result.failure(e)
        }
    }

    // --- Account Deletion (Privacy & Security requirement) ---
    suspend fun deleteAllUserDataAndProfile(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val userDoc = db.collection("users").document(uid)
        return try {
            val convs = userDoc.collection("conversations").get().await()
            for (c in convs.documents) {
                val msgs = c.reference.collection("messages").get().await()
                msgs.documents.forEach { it.reference.delete().await() }
                c.reference.delete().await()
            }
            listOf(
                "reports", "watchlist", "academy_progress",
                "setup_records", "knowledge_docs", "experiments",
                "journal_entries", "notifications"
            ).forEach { col ->
                val docs = userDoc.collection(col).get().await()
                docs.documents.forEach { it.reference.delete().await() }
            }
            userDoc.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, userDoc.path)
            Result.failure(e)
        }
    }
}
