package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "cached_reports")
data class CachedReportEntity(
    @PrimaryKey val id: String,
    val title: String,
    val symbol: String,
    val reportType: String,
    val conclusion: String,
    val executiveSummary: String,
    val content: String,
    val dataTimestamp: String,
    val sources: String,
    val cachedAtMs: Long
)

@Entity(tableName = "cached_lessons")
data class CachedLessonEntity(
    @PrimaryKey val chapterKey: String,
    val volumeNumber: Int,
    val chapterNumber: Int,
    val title: String,
    val beginnerSummary: String,
    val advancedExplanation: String,
    val keyFormula: String,
    val workedExample: String,
    val cachedAtMs: Long
)

@Entity(tableName = "cached_market_quotes")
data class CachedMarketQuoteEntity(
    @PrimaryKey val symbol: String,
    val price: Double,
    val changePercent24h: Double?,
    val provider: String,
    val timestampUtc: String,
    val cachedAtMs: Long
)

@Entity(tableName = "knowledge_docs")
data class KnowledgeDocEntity(
    @PrimaryKey val id: String,
    val title: String,
    val fileType: String,
    val sha256: String,
    val pageCount: Int,
    val fullText: String,
    val tags: String,
    val allowAiAssistant: Boolean,
    val allowSetupGenerator: Boolean,
    val allowSetupReview: Boolean,
    val allowTradingAcademy: Boolean,
    val allowResearchIntelligence: Boolean,
    val createdAtUtc: String,
    val updatedAtMs: Long
)

@Entity(tableName = "derived_cache")
data class DerivedCacheEntity(
    @PrimaryKey val cacheKey: String,
    val featureKey: String,
    val sourceDocIdsCsv: String,
    val content: String,
    val createdAtMs: Long
)

@Entity(tableName = "audit_events")
data class AuditEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val eventType: String, // GATE_PASS, GATE_DOWNGRADE, GATE_ABSTAIN, ACL_CHANGED, DOC_INGESTED, SETUP_GENERATED, SETUP_REVIEWED
    val feature: String,
    val summary: String,
    val latencyMs: Long,
    val timestampUtc: String,
    val createdAtMs: Long
)

@Entity(tableName = "local_setup_records")
data class LocalSetupRecordEntity(
    @PrimaryKey val id: String,
    val symbol: String,
    val mode: String,
    val parentSetupId: String,
    val versionNumber: Int,
    val timeframesIncluded: String,
    val missingTimeframes: String,
    val conclusion: String,
    val gateVerdict: String,
    val verificationState: String,
    val executiveSummary: String,
    val reportContent: String,
    val originalImmutableSnapshot: String,
    val exAnteVsExPostNote: String,
    val screenshotHashes: String,
    val contentHash: String,
    val infographicPath: String,
    val rubricVersion: String,
    val dataTimestamp: String,
    val createdAtMs: Long
)

@Dao
interface CachedReportDao {
    @Query("SELECT * FROM cached_reports ORDER BY cachedAtMs DESC")
    fun observeAll(): Flow<List<CachedReportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<CachedReportEntity>)

    @Query("DELETE FROM cached_reports WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM cached_reports")
    suspend fun clearAll()
}

@Dao
interface CachedLessonDao {
    @Query("SELECT * FROM cached_lessons ORDER BY volumeNumber ASC, chapterNumber ASC")
    fun observeAll(): Flow<List<CachedLessonEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<CachedLessonEntity>)

    @Query("DELETE FROM cached_lessons WHERE volumeNumber = :volumeNumber")
    suspend fun deleteVolume(volumeNumber: Int)
}

@Dao
interface CachedMarketQuoteDao {
    @Query("SELECT * FROM cached_market_quotes")
    suspend fun getAll(): List<CachedMarketQuoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<CachedMarketQuoteEntity>)
}

@Dao
interface KnowledgeDocDao {
    @Query("SELECT * FROM knowledge_docs ORDER BY updatedAtMs DESC")
    fun observeAll(): Flow<List<KnowledgeDocEntity>>

    @Query("SELECT * FROM knowledge_docs ORDER BY updatedAtMs DESC")
    suspend fun getAll(): List<KnowledgeDocEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(doc: KnowledgeDocEntity)

    @Query("DELETE FROM knowledge_docs WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM knowledge_docs")
    suspend fun clearAll()
}

@Dao
interface DerivedCacheDao {
    @Query("SELECT * FROM derived_cache")
    suspend fun getAll(): List<DerivedCacheEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: DerivedCacheEntity)

    @Query("DELETE FROM derived_cache WHERE cacheKey IN (:keys)")
    suspend fun deleteByKeys(keys: List<String>)

    @Query("DELETE FROM derived_cache")
    suspend fun clearAll()
}

@Dao
interface AuditEventDao {
    @Query("SELECT * FROM audit_events ORDER BY createdAtMs DESC LIMIT 200")
    fun observeRecent(): Flow<List<AuditEventEntity>>

    @Insert
    suspend fun insert(event: AuditEventEntity)

    @Query("DELETE FROM audit_events")
    suspend fun clearAll()
}

@Dao
interface LocalSetupRecordDao {
    @Query("SELECT * FROM local_setup_records ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<LocalSetupRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: LocalSetupRecordEntity)

    @Query("DELETE FROM local_setup_records WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM local_setup_records")
    suspend fun clearAll()
}

val MIGRATION_1_2: Migration = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `knowledge_docs` (
                `id` TEXT NOT NULL,
                `title` TEXT NOT NULL,
                `fileType` TEXT NOT NULL,
                `sha256` TEXT NOT NULL,
                `pageCount` INTEGER NOT NULL,
                `fullText` TEXT NOT NULL,
                `tags` TEXT NOT NULL,
                `allowAiAssistant` INTEGER NOT NULL,
                `allowSetupGenerator` INTEGER NOT NULL,
                `allowSetupReview` INTEGER NOT NULL,
                `allowTradingAcademy` INTEGER NOT NULL,
                `allowResearchIntelligence` INTEGER NOT NULL,
                `createdAtUtc` TEXT NOT NULL,
                `updatedAtMs` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `derived_cache` (
                `cacheKey` TEXT NOT NULL,
                `featureKey` TEXT NOT NULL,
                `sourceDocIdsCsv` TEXT NOT NULL,
                `content` TEXT NOT NULL,
                `createdAtMs` INTEGER NOT NULL,
                PRIMARY KEY(`cacheKey`)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `audit_events` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `eventType` TEXT NOT NULL,
                `feature` TEXT NOT NULL,
                `summary` TEXT NOT NULL,
                `latencyMs` INTEGER NOT NULL,
                `timestampUtc` TEXT NOT NULL,
                `createdAtMs` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `local_setup_records` (
                `id` TEXT NOT NULL,
                `symbol` TEXT NOT NULL,
                `mode` TEXT NOT NULL,
                `parentSetupId` TEXT NOT NULL,
                `versionNumber` INTEGER NOT NULL,
                `timeframesIncluded` TEXT NOT NULL,
                `missingTimeframes` TEXT NOT NULL,
                `conclusion` TEXT NOT NULL,
                `gateVerdict` TEXT NOT NULL,
                `verificationState` TEXT NOT NULL,
                `executiveSummary` TEXT NOT NULL,
                `reportContent` TEXT NOT NULL,
                `originalImmutableSnapshot` TEXT NOT NULL,
                `exAnteVsExPostNote` TEXT NOT NULL,
                `screenshotHashes` TEXT NOT NULL,
                `contentHash` TEXT NOT NULL,
                `infographicPath` TEXT NOT NULL,
                `rubricVersion` TEXT NOT NULL,
                `dataTimestamp` TEXT NOT NULL,
                `createdAtMs` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
    }
}

@Database(
    entities = [
        CachedReportEntity::class,
        CachedLessonEntity::class,
        CachedMarketQuoteEntity::class,
        KnowledgeDocEntity::class,
        DerivedCacheEntity::class,
        AuditEventEntity::class,
        LocalSetupRecordEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun reportDao(): CachedReportDao
    abstract fun lessonDao(): CachedLessonDao
    abstract fun marketQuoteDao(): CachedMarketQuoteDao
    abstract fun knowledgeDocDao(): KnowledgeDocDao
    abstract fun derivedCacheDao(): DerivedCacheDao
    abstract fun auditEventDao(): AuditEventDao
    abstract fun localSetupRecordDao(): LocalSetupRecordDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "aboy_trader_offline.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
