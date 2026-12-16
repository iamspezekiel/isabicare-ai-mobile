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
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: String = "guest",
    val toolId: String,
    val role: String,
    val content: String,
    val attachmentName: String? = null,
    val timestampMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "local_facilities")
data class LocalFacilityEntity(
    @PrimaryKey val id: String,
    val name: String,
    val typeName: String,
    val address: String,
    val state: String,
    val latitude: Double,
    val longitude: Double,
    val phone: String,
    val openingHours: String,
    val servicesCsv: String
)

@Entity(tableName = "active_workout")
data class ActiveWorkoutEntity(
    @PrimaryKey val userId: String = "guest",
    val activeType: String = "NONE",
    val startedAtMs: Long = 0L,
    val sessionDistanceMiles: Double = 0.0,
    val lastLat: Double? = null,
    val lastLng: Double? = null,
    val isPaused: Boolean = false,
    val pausedAtMs: Long = 0L,
    val totalPausedMs: Long = 0L,
    val currentSpeedMps: Double = 0.0,
    val maxSpeedMps: Double = 0.0,
    val stepCount: Int = 0,
    val movementScore: Double = 0.0,
    val routePointsJson: String = "[]",
    val autoDetected: Boolean = false,
    val confirmationStatus: String = "CONFIRMED",
    val detectedType: String = "NONE",
    val confidenceScore: Double = 1.0,
    val signalSummary: String = "",
    val totalRunningMiles: Double = 0.0,
    val totalWalkingMiles: Double = 0.0,
    val totalCyclingMiles: Double = 0.0,
    val totalSleepMinutes: Long = 0L,
    val lastAiSummary: String = "",
    val lastAiTip: String = ""
)

@Entity(tableName = "recorded_activity_sessions")
data class RecordedActivitySessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: String = "guest",
    val remoteId: String = "",
    val activityType: String,
    val detectedType: String = "NONE",
    val confirmationStatus: String = "CONFIRMED",
    val startedAtMs: Long,
    val endedAtMs: Long,
    val activeDurationSec: Long,
    val pausedDurationSec: Long = 0L,
    val distanceMiles: Double,
    val avgSpeedMps: Double,
    val maxSpeedMps: Double,
    val stepCount: Int,
    val movementScore: Double,
    val routePointsJson: String = "[]",
    val autoDetected: Boolean = false,
    val confidenceScore: Double = 1.0,
    val signalSummary: String = "",
    val syncedToCloud: Boolean = false
)

@Entity(
    tableName = "daily_activities",
    primaryKeys = ["userId", "dateKey"]
)
data class DailyActivityEntity(
    val userId: String = "guest",
    val dateKey: String,
    val runningMiles: Double = 0.0,
    val walkingMiles: Double = 0.0,
    val cyclingMiles: Double = 0.0,
    val sleepMinutes: Long = 0L
)

@Entity(tableName = "pending_sync_actions")
data class PendingSyncActionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: String,
    val actionType: String,
    val payloadJson: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages WHERE userId = :userId ORDER BY timestampMs ASC, id ASC")
    fun observeForUser(userId: String): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM chat_messages WHERE userId = :userId")
    suspend fun clearForUser(userId: String)

    @Query("DELETE FROM chat_messages")
    suspend fun clearAll()
}

@Dao
interface LocalFacilityDao {
    @Query("SELECT * FROM local_facilities ORDER BY name ASC")
    fun observeAll(): Flow<List<LocalFacilityEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<LocalFacilityEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: LocalFacilityEntity)

    @Query("SELECT COUNT(*) FROM local_facilities")
    suspend fun count(): Int

    @Query("DELETE FROM local_facilities WHERE id LIKE 'local_%'")
    suspend fun clearUserSubmissions()

    @Query("DELETE FROM local_facilities WHERE id NOT LIKE 'local_%'")
    suspend fun clearBundledFacilities()

    @Transaction
    suspend fun replaceBundledFacilities(items: List<LocalFacilityEntity>) {
        clearBundledFacilities()
        insertAll(items)
    }

    @Query("DELETE FROM local_facilities")
    suspend fun clearAll()
}

@Dao
interface ActivityDao {
    @Query("SELECT * FROM active_workout WHERE userId = :userId")
    fun observeActiveState(userId: String): Flow<ActiveWorkoutEntity?>

    @Query("SELECT * FROM active_workout WHERE userId = :userId")
    suspend fun getActiveState(userId: String): ActiveWorkoutEntity?

    @Query("SELECT * FROM active_workout WHERE activeType != 'NONE' LIMIT 1")
    suspend fun getAnyActiveSession(): ActiveWorkoutEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertActiveState(state: ActiveWorkoutEntity)

    @Query("DELETE FROM active_workout")
    suspend fun clearAllActiveStates()

    @Query("SELECT * FROM daily_activities WHERE userId = :userId ORDER BY dateKey ASC")
    fun observeDailyLogs(userId: String): Flow<List<DailyActivityEntity>>

    @Query("SELECT * FROM daily_activities WHERE userId = :userId AND dateKey = :dateKey")
    suspend fun getDailyLog(userId: String, dateKey: String): DailyActivityEntity?

    @Query("SELECT * FROM daily_activities WHERE userId = :userId ORDER BY dateKey ASC")
    suspend fun getAllDailyLogs(userId: String): List<DailyActivityEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyLog(log: DailyActivityEntity)

    @Query("DELETE FROM daily_activities WHERE userId = :userId")
    suspend fun clearDailyLogsForUser(userId: String)

    @Query("DELETE FROM daily_activities")
    suspend fun clearAllDailyLogs()

    @Query("SELECT * FROM recorded_activity_sessions WHERE userId = :userId ORDER BY endedAtMs DESC LIMIT 100")
    fun observeRecordedSessions(userId: String): Flow<List<RecordedActivitySessionEntity>>

    @Query("SELECT * FROM recorded_activity_sessions WHERE userId = :userId AND confirmationStatus = 'UNCONFIRMED' ORDER BY endedAtMs DESC")
    fun observeUnconfirmedSessions(userId: String): Flow<List<RecordedActivitySessionEntity>>

    @Query("SELECT * FROM recorded_activity_sessions WHERE userId = :userId ORDER BY endedAtMs DESC")
    suspend fun getAllRecordedSessions(userId: String): List<RecordedActivitySessionEntity>

    @Query("SELECT * FROM recorded_activity_sessions WHERE userId = :userId AND syncedToCloud = 0 ORDER BY endedAtMs ASC")
    suspend fun getUnsyncedSessions(userId: String): List<RecordedActivitySessionEntity>

    @Query("SELECT * FROM recorded_activity_sessions WHERE id = :id LIMIT 1")
    suspend fun getSessionById(id: Long): RecordedActivitySessionEntity?

    @Query("SELECT * FROM recorded_activity_sessions WHERE userId = :userId AND remoteId = :remoteId LIMIT 1")
    suspend fun getSessionByRemoteId(userId: String, remoteId: String): RecordedActivitySessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecordedSession(session: RecordedActivitySessionEntity): Long

    @Query("DELETE FROM recorded_activity_sessions WHERE id = :id")
    suspend fun deleteRecordedSessionById(id: Long)

    @Query("UPDATE recorded_activity_sessions SET routePointsJson = '[]', syncedToCloud = 0 WHERE userId = :userId")
    suspend fun clearRoutePointsForUser(userId: String)

    @Query("DELETE FROM recorded_activity_sessions WHERE userId = :userId AND confirmationStatus = 'UNCONFIRMED'")
    suspend fun deleteUnconfirmedSessionsForUser(userId: String)

    @Query("DELETE FROM recorded_activity_sessions WHERE userId = :userId")
    suspend fun clearRecordedSessionsForUser(userId: String)

    @Query("DELETE FROM recorded_activity_sessions")
    suspend fun clearAllRecordedSessions()
}

@Dao
interface PendingSyncDao {
    @Query("SELECT COUNT(*) FROM pending_sync_actions")
    fun observeCount(): Flow<Int>

    @Query("SELECT * FROM pending_sync_actions ORDER BY createdAtMs ASC, id ASC")
    suspend fun getAll(): List<PendingSyncActionEntity>

    @Query("SELECT * FROM pending_sync_actions WHERE actionType = :actionType ORDER BY createdAtMs ASC, id ASC")
    suspend fun getByType(actionType: String): List<PendingSyncActionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(action: PendingSyncActionEntity): Long

    @Query("DELETE FROM pending_sync_actions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM pending_sync_actions WHERE userId = :userId AND actionType = :actionType")
    suspend fun deleteByUserAndType(userId: String, actionType: String)

    @Query("DELETE FROM pending_sync_actions")
    suspend fun clearAll()
}

@Database(
    entities = [
        ChatMessageEntity::class,
        LocalFacilityEntity::class,
        ActiveWorkoutEntity::class,
        RecordedActivitySessionEntity::class,
        DailyActivityEntity::class,
        PendingSyncActionEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class IsabiCareDatabase : RoomDatabase() {
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun localFacilityDao(): LocalFacilityDao
    abstract fun activityDao(): ActivityDao
    abstract fun pendingSyncDao(): PendingSyncDao

    companion object {
        @Volatile
        private var INSTANCE: IsabiCareDatabase? = null

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pending_sync_actions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `actionType` TEXT NOT NULL,
                        `payloadJson` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `active_workout` ADD COLUMN `isPaused` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `active_workout` ADD COLUMN `pausedAtMs` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `active_workout` ADD COLUMN `totalPausedMs` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `active_workout` ADD COLUMN `currentSpeedMps` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `active_workout` ADD COLUMN `maxSpeedMps` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `active_workout` ADD COLUMN `stepCount` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `active_workout` ADD COLUMN `movementScore` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `active_workout` ADD COLUMN `routePointsJson` TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE `active_workout` ADD COLUMN `autoDetected` INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recorded_activity_sessions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `activityType` TEXT NOT NULL,
                        `startedAtMs` INTEGER NOT NULL,
                        `endedAtMs` INTEGER NOT NULL,
                        `activeDurationSec` INTEGER NOT NULL,
                        `distanceMiles` REAL NOT NULL,
                        `avgSpeedMps` REAL NOT NULL,
                        `maxSpeedMps` REAL NOT NULL,
                        `stepCount` INTEGER NOT NULL,
                        `movementScore` REAL NOT NULL,
                        `routePointsJson` TEXT NOT NULL,
                        `autoDetected` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `active_workout` ADD COLUMN `confirmationStatus` TEXT NOT NULL DEFAULT 'CONFIRMED'")
                db.execSQL("ALTER TABLE `active_workout` ADD COLUMN `detectedType` TEXT NOT NULL DEFAULT 'NONE'")
                db.execSQL("ALTER TABLE `active_workout` ADD COLUMN `confidenceScore` REAL NOT NULL DEFAULT 1.0")
                db.execSQL("ALTER TABLE `active_workout` ADD COLUMN `signalSummary` TEXT NOT NULL DEFAULT ''")

                db.execSQL("ALTER TABLE `recorded_activity_sessions` ADD COLUMN `remoteId` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `recorded_activity_sessions` ADD COLUMN `detectedType` TEXT NOT NULL DEFAULT 'NONE'")
                db.execSQL("ALTER TABLE `recorded_activity_sessions` ADD COLUMN `confirmationStatus` TEXT NOT NULL DEFAULT 'CONFIRMED'")
                db.execSQL("ALTER TABLE `recorded_activity_sessions` ADD COLUMN `pausedDurationSec` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `recorded_activity_sessions` ADD COLUMN `confidenceScore` REAL NOT NULL DEFAULT 1.0")
                db.execSQL("ALTER TABLE `recorded_activity_sessions` ADD COLUMN `signalSummary` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `recorded_activity_sessions` ADD COLUMN `syncedToCloud` INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): IsabiCareDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    IsabiCareDatabase::class.java,
                    "isabicare_local.db"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
