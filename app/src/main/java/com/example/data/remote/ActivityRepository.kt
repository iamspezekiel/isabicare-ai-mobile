package com.example.data.remote

import com.example.data.local.ActiveWorkoutEntity
import com.example.data.local.ActivityDao
import com.example.data.local.DailyActivityEntity
import com.example.data.local.PendingSyncActionEntity
import com.example.data.local.PendingSyncDao
import com.example.data.local.RecordedActivitySessionEntity
import com.example.domain.model.ActivityConfirmationStatus
import com.example.domain.model.ActivitySummary
import com.example.domain.model.ActivityType
import com.example.domain.model.DailyActivityLog
import com.example.domain.model.RecordedActivitySession
import com.example.domain.model.RemoteActivitySession
import com.example.domain.model.RoutePoint
import com.example.service.AutoActivityEngine
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class ActivityRepository(
    private val activityDao: ActivityDao,
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val pendingSyncDao: PendingSyncDao? = null,
    private val isOnlineProvider: () -> Boolean = { true }
) {
    private fun formatDateKey(date: Date): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)

    private fun activeUserKey(): String = auth.currentUser?.uid ?: "guest"

    fun todayDateKey(): String = formatDateKey(Date())

    fun last7DateKeys(): List<String> {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -6)
        return (0 until 7).map {
            val key = formatDateKey(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, 1)
            key
        }
    }

    private fun RecordedActivitySessionEntity.toDomain(): RecordedActivitySession {
        val primaryType = ActivityType.fromRaw(activityType)
        val rawDetected = ActivityType.fromRaw(detectedType)
        return RecordedActivitySession(
            id = id,
            remoteId = remoteId,
            activityType = primaryType,
            detectedType = if (rawDetected == ActivityType.NONE) primaryType else rawDetected,
            confirmationStatus = ActivityConfirmationStatus.fromRaw(confirmationStatus),
            startedAtMs = startedAtMs,
            endedAtMs = endedAtMs,
            activeDurationSec = activeDurationSec,
            pausedDurationSec = pausedDurationSec,
            distanceMiles = distanceMiles,
            avgSpeedMps = avgSpeedMps,
            maxSpeedMps = maxSpeedMps,
            stepCount = stepCount,
            movementScore = movementScore,
            routePoints = AutoActivityEngine.parseRoutePoints(routePointsJson),
            autoDetected = autoDetected,
            confidenceScore = confidenceScore,
            signalSummary = signalSummary,
            syncedToCloud = syncedToCloud
        )
    }

    fun observeLocalSummary(userId: String = activeUserKey()): Flow<ActivitySummary> =
        activityDao.observeActiveState(userId).map { entity ->
            if (entity == null) {
                ActivitySummary()
            } else {
                ActivitySummary(
                    totalRunningMiles = entity.totalRunningMiles,
                    totalWalkingMiles = entity.totalWalkingMiles,
                    totalCyclingMiles = entity.totalCyclingMiles,
                    totalSleepMinutes = entity.totalSleepMinutes,
                    activeType = entity.activeType,
                    activeStartedAtMs = entity.startedAtMs,
                    activeDistanceMiles = entity.sessionDistanceMiles,
                    isPaused = entity.isPaused,
                    pausedAtMs = entity.pausedAtMs,
                    totalPausedMs = entity.totalPausedMs,
                    currentSpeedMps = entity.currentSpeedMps,
                    maxSpeedMps = entity.maxSpeedMps,
                    stepCount = entity.stepCount,
                    movementScore = entity.movementScore,
                    routePoints = AutoActivityEngine.parseRoutePoints(entity.routePointsJson),
                    autoDetected = entity.autoDetected,
                    confirmationStatus = ActivityConfirmationStatus.fromRaw(entity.confirmationStatus),
                    detectedType = ActivityType.fromRaw(entity.detectedType),
                    confidenceScore = entity.confidenceScore,
                    signalSummary = entity.signalSummary,
                    lastSummary = entity.lastAiSummary,
                    lastTip = entity.lastAiTip
                )
            }
        }

    fun observeRecordedSessions(userId: String = activeUserKey()): Flow<List<RecordedActivitySession>> =
        activityDao.observeRecordedSessions(userId).map { entities ->
            entities.map { it.toDomain() }
        }

    fun observeUnconfirmedSessions(userId: String = activeUserKey()): Flow<List<RecordedActivitySession>> =
        activityDao.observeUnconfirmedSessions(userId).map { entities ->
            entities.map { it.toDomain() }
        }

    fun observeLocalDailyLogs(userId: String = activeUserKey()): Flow<List<DailyActivityLog>> =
        activityDao.observeDailyLogs(userId).map { entities ->
            val byKey = entities.associateBy { it.dateKey }
            last7DateKeys().map { key ->
                val item = byKey[key]
                DailyActivityLog(
                    dateKey = key,
                    runningMiles = item?.runningMiles ?: 0.0,
                    walkingMiles = item?.walkingMiles ?: 0.0,
                    cyclingMiles = item?.cyclingMiles ?: 0.0,
                    sleepMinutes = item?.sleepMinutes ?: 0L
                )
            }
        }

    fun observeRemoteDailyLogs(userId: String): Flow<List<DailyActivityLog>> {
        val colRef = db.collection("activities").document(userId).collection("daily")
        return colRef.snapshots()
            .map { snapshot ->
                snapshot.toObjects(DailyActivityLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, colRef.path)
                }
                throw error
            }
    }

    suspend fun syncDownFromFirestore(userId: String, allowCloudSync: Boolean = true) {
        if (!allowCloudSync) return
        if (auth.currentUser?.uid != userId) return
        if (!isOnlineProvider()) return
        val docPath = "activities/$userId"
        try {
            val docRef = db.collection("activities").document(userId)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val remote = snap.toObject(ActivitySummary::class.java)
                if (remote != null) {
                    val local = activityDao.getActiveState(userId)
                    val keepLocalSession = local != null &&
                        local.activeType != ActivityType.NONE.firestoreValue &&
                        local.startedAtMs >= remote.activeStartedAtMs
                    val merged = ActiveWorkoutEntity(
                        userId = userId,
                        activeType = if (keepLocalSession) local!!.activeType else remote.activeType,
                        startedAtMs = if (keepLocalSession) local!!.startedAtMs else remote.activeStartedAtMs,
                        sessionDistanceMiles = if (keepLocalSession) local!!.sessionDistanceMiles else remote.activeDistanceMiles,
                        lastLat = if (keepLocalSession) local!!.lastLat else null,
                        lastLng = if (keepLocalSession) local!!.lastLng else null,
                        isPaused = if (keepLocalSession) local!!.isPaused else false,
                        pausedAtMs = if (keepLocalSession) local!!.pausedAtMs else 0L,
                        totalPausedMs = if (keepLocalSession) local!!.totalPausedMs else 0L,
                        currentSpeedMps = if (keepLocalSession) local!!.currentSpeedMps else 0.0,
                        maxSpeedMps = if (keepLocalSession) local!!.maxSpeedMps else 0.0,
                        stepCount = if (keepLocalSession) local!!.stepCount else 0,
                        movementScore = if (keepLocalSession) local!!.movementScore else 0.0,
                        routePointsJson = if (keepLocalSession) local!!.routePointsJson else "[]",
                        autoDetected = if (keepLocalSession) local!!.autoDetected else false,
                        confirmationStatus = if (keepLocalSession) local!!.confirmationStatus else ActivityConfirmationStatus.CONFIRMED.firestoreValue,
                        detectedType = if (keepLocalSession) local!!.detectedType else ActivityType.NONE.firestoreValue,
                        confidenceScore = if (keepLocalSession) local!!.confidenceScore else 1.0,
                        signalSummary = if (keepLocalSession) local!!.signalSummary else "",
                        totalRunningMiles = maxOf(remote.totalRunningMiles, local?.totalRunningMiles ?: 0.0),
                        totalWalkingMiles = maxOf(remote.totalWalkingMiles, local?.totalWalkingMiles ?: 0.0),
                        totalCyclingMiles = maxOf(remote.totalCyclingMiles, local?.totalCyclingMiles ?: 0.0),
                        totalSleepMinutes = maxOf(remote.totalSleepMinutes, local?.totalSleepMinutes ?: 0L),
                        lastAiSummary = remote.lastSummary.ifBlank { local?.lastAiSummary.orEmpty() },
                        lastAiTip = remote.lastTip.ifBlank { local?.lastAiTip.orEmpty() }
                    )
                    activityDao.upsertActiveState(merged)
                }
            }

            val dailySnap = docRef.collection("daily").get().await()
            for (doc in dailySnap.documents) {
                val log = doc.toObject(DailyActivityLog::class.java) ?: continue
                if (log.dateKey.isNotBlank()) {
                    val existing = activityDao.getDailyLog(userId, log.dateKey)
                    activityDao.upsertDailyLog(
                        DailyActivityEntity(
                            userId = userId,
                            dateKey = log.dateKey,
                            runningMiles = maxOf(log.runningMiles, existing?.runningMiles ?: 0.0),
                            walkingMiles = maxOf(log.walkingMiles, existing?.walkingMiles ?: 0.0),
                            cyclingMiles = maxOf(log.cyclingMiles, existing?.cyclingMiles ?: 0.0),
                            sleepMinutes = maxOf(log.sleepMinutes, existing?.sleepMinutes ?: 0L)
                        )
                    )
                }
            }

            // Pull recorded activity sessions (including UNCONFIRMED background captures from other devices)
            val pendingDeletedIds = pendingSyncDao?.getByType(ACTION_SESSION_DELETE)
                ?.filter { it.userId == userId }
                ?.map { it.payloadJson }
                ?.toSet()
                .orEmpty()
            val sessionsSnap = docRef.collection("sessions").get().await()
            for (doc in sessionsSnap.documents) {
                val remoteSess = doc.toObject(
                    RemoteActivitySession::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: continue
                val remoteId = doc.id
                if (remoteId.isBlank() || remoteId in pendingDeletedIds) continue
                val existingLocal = activityDao.getSessionByRemoteId(userId, remoteId)
                // Preserve unsynced local edits until uploaded
                if (existingLocal != null && !existingLocal.syncedToCloud) continue
                val avgMps = (remoteSess.averageSpeedKmh / 3.6).coerceAtLeast(0.0)
                val entity = RecordedActivitySessionEntity(
                    id = existingLocal?.id ?: 0L,
                    userId = userId,
                    remoteId = remoteId,
                    activityType = ActivityType.fromRaw(remoteSess.activityType).firestoreValue,
                    detectedType = ActivityType.fromRaw(remoteSess.detectedType).firestoreValue,
                    confirmationStatus = ActivityConfirmationStatus.fromRaw(remoteSess.confirmationStatus).firestoreValue,
                    startedAtMs = remoteSess.startedAtMs,
                    endedAtMs = remoteSess.endedAtMs,
                    activeDurationSec = remoteSess.activeDurationSeconds,
                    pausedDurationSec = remoteSess.pausedDurationSeconds,
                    distanceMiles = remoteSess.distanceMiles,
                    avgSpeedMps = avgMps,
                    maxSpeedMps = maxOf(existingLocal?.maxSpeedMps ?: 0.0, avgMps),
                    stepCount = remoteSess.stepCount,
                    movementScore = existingLocal?.movementScore ?: 0.0,
                    routePointsJson = remoteSess.routePointsJson.ifBlank { "[]" },
                    autoDetected = remoteSess.autoDetected,
                    confidenceScore = remoteSess.confidenceScore.coerceIn(0.0, 1.0),
                    signalSummary = remoteSess.signalSummary,
                    syncedToCloud = true
                )
                activityDao.insertRecordedSession(entity)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
        }
    }

    suspend fun startActivity(
        type: ActivityType,
        allowCloudSync: Boolean = true,
        autoDetected: Boolean = false,
        confirmationStatus: ActivityConfirmationStatus = if (autoDetected) {
            ActivityConfirmationStatus.UNCONFIRMED
        } else {
            ActivityConfirmationStatus.CONFIRMED
        },
        detectedType: ActivityType = type,
        confidenceScore: Double = 1.0,
        signalSummary: String = "",
        initialRoutePoints: List<RoutePoint> = emptyList(),
        initialDistanceMiles: Double = 0.0,
        startedAtOverrideMs: Long? = null
    ) {
        val userKey = activeUserKey()
        val current = activityDao.getActiveState(userKey) ?: ActiveWorkoutEntity(userId = userKey)
        if (current.activeType != ActivityType.NONE.firestoreValue) return
        val startMs = startedAtOverrideMs ?: System.currentTimeMillis()
        val lastPoint = initialRoutePoints.lastOrNull()
        val updated = current.copy(
            userId = userKey,
            activeType = type.firestoreValue,
            startedAtMs = startMs,
            sessionDistanceMiles = initialDistanceMiles.coerceAtLeast(0.0),
            lastLat = lastPoint?.lat,
            lastLng = lastPoint?.lng,
            isPaused = false,
            pausedAtMs = 0L,
            totalPausedMs = 0L,
            currentSpeedMps = lastPoint?.speedMps ?: 0.0,
            maxSpeedMps = lastPoint?.speedMps ?: 0.0,
            stepCount = 0,
            movementScore = 0.0,
            routePointsJson = AutoActivityEngine.serializeRoutePoints(initialRoutePoints),
            autoDetected = autoDetected,
            confirmationStatus = confirmationStatus.firestoreValue,
            detectedType = detectedType.firestoreValue,
            confidenceScore = confidenceScore.coerceIn(0.0, 1.0),
            signalSummary = signalSummary.take(280)
        )
        activityDao.upsertActiveState(updated)
        syncToFirestoreIfSignedIn(updated, todayLog = null, allowCloudSync = allowCloudSync)
    }

    /**
     * Confirms and optionally reclassifies the currently active background session without stopping it.
     */
    suspend fun confirmActiveSession(
        classifiedType: ActivityType,
        allowCloudSync: Boolean = true
    ) {
        val current = activityDao.getActiveState(activeUserKey())
            ?: activityDao.getAnyActiveSession()
            ?: return
        val currentType = ActivityType.fromRaw(current.activeType)
        if (currentType == ActivityType.NONE) return
        val targetType = if (classifiedType == ActivityType.NONE) currentType else classifiedType
        val updated = current.copy(
            activeType = targetType.firestoreValue,
            confirmationStatus = ActivityConfirmationStatus.CONFIRMED.firestoreValue
        )
        activityDao.upsertActiveState(updated)
        syncToFirestoreIfSignedIn(updated, todayLog = null, allowCloudSync = allowCloudSync)
    }

    /**
     * Discards an active session (e.g., user tapped "I'm Awake" or "Not an Activity") without logging it.
     */
    suspend fun discardActiveSession(allowCloudSync: Boolean = true) {
        val current = activityDao.getActiveState(activeUserKey())
            ?: activityDao.getAnyActiveSession()
            ?: return
        if (ActivityType.fromRaw(current.activeType) == ActivityType.NONE) return
        val resetActive = clearActiveFields(current)
        activityDao.upsertActiveState(resetActive)
        syncToFirestoreIfSignedIn(resetActive, todayLog = null, allowCloudSync = allowCloudSync)
    }

    suspend fun pauseActivity() {
        val current = activityDao.getActiveState(activeUserKey())
            ?: activityDao.getAnyActiveSession()
            ?: return
        val type = ActivityType.fromRaw(current.activeType)
        if (type == ActivityType.NONE || type == ActivityType.SLEEPING || current.isPaused) return
        activityDao.upsertActiveState(
            current.copy(
                isPaused = true,
                pausedAtMs = System.currentTimeMillis(),
                currentSpeedMps = 0.0
            )
        )
    }

    suspend fun resumeActivity() {
        val current = activityDao.getActiveState(activeUserKey())
            ?: activityDao.getAnyActiveSession()
            ?: return
        val type = ActivityType.fromRaw(current.activeType)
        if (type == ActivityType.NONE || !current.isPaused) return
        val now = System.currentTimeMillis()
        val pauseDelta = if (current.pausedAtMs > 0L) (now - current.pausedAtMs).coerceAtLeast(0L) else 0L
        activityDao.upsertActiveState(
            current.copy(
                isPaused = false,
                pausedAtMs = 0L,
                totalPausedMs = current.totalPausedMs + pauseDelta,
                lastLat = null,
                lastLng = null
            )
        )
    }

    /**
     * Ends the active workout or sleep session and persists it locally and to Firestore.
     * - CONFIRMED sessions immediately update cumulative & daily totals.
     * - UNCONFIRMED sessions are preserved intact in `recorded_activity_sessions` (and Firestore)
     *   until the user confirms/classifies them in Activity Review or from the notification.
     */
    suspend fun stopActivity(
        allowCloudSync: Boolean = true,
        recordGpsRoutes: Boolean = true,
        overrideConfirmationStatus: ActivityConfirmationStatus? = null
    ): RecordedActivitySession? {
        val current = activityDao.getActiveState(activeUserKey())
            ?: activityDao.getAnyActiveSession()
            ?: return null
        val userKey = current.userId
        val type = ActivityType.fromRaw(current.activeType)
        if (type == ActivityType.NONE) return null

        val nowMs = System.currentTimeMillis()
        val startedMs = current.startedAtMs.takeIf { it > 0L && it <= nowMs } ?: nowMs
        val activeDurationSec = AutoActivityEngine.computeActiveDurationSeconds(
            startedAtMs = startedMs,
            nowMs = nowMs,
            isPaused = current.isPaused,
            pausedAtMs = current.pausedAtMs,
            totalPausedMs = current.totalPausedMs
        ).coerceAtLeast(1L)

        val extraPauseMs = if (current.isPaused && current.pausedAtMs > 0L) {
            (nowMs - current.pausedAtMs).coerceAtLeast(0L)
        } else 0L
        val pausedDurationSec = ((current.totalPausedMs + extraPauseMs) / 1000L).coerceAtLeast(0L)

        val finalStatus = overrideConfirmationStatus
            ?: ActivityConfirmationStatus.fromRaw(current.confirmationStatus)
        val detected = ActivityType.fromRaw(current.detectedType).takeIf { it != ActivityType.NONE } ?: type
        val routeJsonToPersist = if (recordGpsRoutes && type != ActivityType.SLEEPING) {
            current.routePointsJson.ifBlank { "[]" }
        } else {
            "[]"
        }
        val remoteId = "sess_${startedMs}_${type.firestoreValue.lowercase(Locale.US)}"

        val distanceMeters = current.sessionDistanceMiles * 1609.344
        val avgSpeedMps = if (activeDurationSec > 0L && type != ActivityType.SLEEPING) {
            (distanceMeters / activeDurationSec.toDouble()).coerceIn(0.0, 80.0)
        } else {
            0.0
        }

        val sessionEntity = RecordedActivitySessionEntity(
            userId = userKey,
            remoteId = remoteId,
            activityType = type.firestoreValue,
            detectedType = detected.firestoreValue,
            confirmationStatus = finalStatus.firestoreValue,
            startedAtMs = startedMs,
            endedAtMs = nowMs,
            activeDurationSec = activeDurationSec,
            pausedDurationSec = pausedDurationSec,
            distanceMiles = current.sessionDistanceMiles.coerceAtLeast(0.0),
            avgSpeedMps = avgSpeedMps,
            maxSpeedMps = maxOf(current.maxSpeedMps, avgSpeedMps),
            stepCount = current.stepCount.coerceAtLeast(0),
            movementScore = current.movementScore.coerceAtLeast(0.0),
            routePointsJson = routeJsonToPersist,
            autoDetected = current.autoDetected,
            confidenceScore = current.confidenceScore.coerceIn(0.0, 1.0),
            signalSummary = current.signalSummary.take(280),
            syncedToCloud = false
        )
        val insertedId = activityDao.insertRecordedSession(sessionEntity)
        val savedEntity = sessionEntity.copy(id = insertedId)

        var updatedDay: DailyActivityEntity? = null
        var resetActive = clearActiveFields(current)

        if (finalStatus == ActivityConfirmationStatus.CONFIRMED) {
            val dateKey = formatDateKey(Date(nowMs))
            val existingDay = activityDao.getDailyLog(userKey, dateKey)
                ?: DailyActivityEntity(userId = userKey, dateKey = dateKey)
            val (nextSummary, nextDay) = applySessionDelta(
                summary = resetActive,
                day = existingDay,
                type = type,
                distanceMiles = savedEntity.distanceMiles,
                activeDurationSec = savedEntity.activeDurationSec,
                sign = +1
            )
            resetActive = nextSummary
            updatedDay = nextDay
            activityDao.upsertDailyLog(nextDay)
        }

        activityDao.upsertActiveState(resetActive)
        syncToFirestoreIfSignedIn(
            state = resetActive,
            todayLog = updatedDay,
            sessionToSync = savedEntity,
            allowCloudSync = allowCloudSync
        )
        return savedEntity.toDomain()
    }

    /**
     * Confirms an UNCONFIRMED session or reclassifies an existing session (e.g., Walking -> Cycling).
     * Atomically reconciles local cumulative totals, daily log, and syncs to Firestore.
     */
    suspend fun confirmOrReclassifySession(
        sessionId: Long,
        newType: ActivityType,
        allowCloudSync: Boolean = true
    ): Result<RecordedActivitySession> {
        if (newType == ActivityType.NONE) {
            return Result.failure(IllegalArgumentException("Select a valid activity type."))
        }
        val existing = activityDao.getSessionById(sessionId)
            ?: return Result.failure(IllegalStateException("Activity session not found."))
        val userKey = existing.userId
        val oldType = ActivityType.fromRaw(existing.activityType)
        val oldStatus = ActivityConfirmationStatus.fromRaw(existing.confirmationStatus)

        val dateKey = formatDateKey(Date(existing.endedAtMs))
        var summary = activityDao.getActiveState(userKey) ?: ActiveWorkoutEntity(userId = userKey)
        var day = activityDao.getDailyLog(userKey, dateKey)
            ?: DailyActivityEntity(userId = userKey, dateKey = dateKey)

        // Reverse old contribution if previously confirmed
        if (oldStatus == ActivityConfirmationStatus.CONFIRMED) {
            val (afterRemoveSum, afterRemoveDay) = applySessionDelta(
                summary = summary,
                day = day,
                type = oldType,
                distanceMiles = existing.distanceMiles,
                activeDurationSec = existing.activeDurationSec,
                sign = -1
            )
            summary = afterRemoveSum
            day = afterRemoveDay
        }

        // Apply new confirmed contribution
        val (finalSum, finalDay) = applySessionDelta(
            summary = summary,
            day = day,
            type = newType,
            distanceMiles = existing.distanceMiles,
            activeDurationSec = existing.activeDurationSec,
            sign = +1
        )

        val ensuredRemoteId = existing.remoteId.ifBlank {
            "sess_${existing.startedAtMs}_${existing.id}"
        }
        val updatedSession = existing.copy(
            remoteId = ensuredRemoteId,
            activityType = newType.firestoreValue,
            confirmationStatus = ActivityConfirmationStatus.CONFIRMED.firestoreValue,
            syncedToCloud = false
        )
        activityDao.insertRecordedSession(updatedSession)
        activityDao.upsertActiveState(finalSum)
        activityDao.upsertDailyLog(finalDay)

        syncToFirestoreIfSignedIn(
            state = finalSum,
            todayLog = finalDay,
            sessionToSync = updatedSession,
            allowCloudSync = allowCloudSync
        )
        return Result.success(updatedSession.toDomain())
    }

    /**
     * Discards / deletes a recorded session (unconfirmed or confirmed) and updates totals + Firestore.
     */
    suspend fun discardOrDeleteSession(
        sessionId: Long,
        allowCloudSync: Boolean = true
    ): Result<Unit> {
        val existing = activityDao.getSessionById(sessionId)
            ?: return Result.success(Unit)
        val userKey = existing.userId
        val oldType = ActivityType.fromRaw(existing.activityType)
        val oldStatus = ActivityConfirmationStatus.fromRaw(existing.confirmationStatus)

        activityDao.deleteRecordedSessionById(sessionId)

        var updatedDay: DailyActivityEntity? = null
        var summary = activityDao.getActiveState(userKey) ?: ActiveWorkoutEntity(userId = userKey)
        if (oldStatus == ActivityConfirmationStatus.CONFIRMED) {
            val dateKey = formatDateKey(Date(existing.endedAtMs))
            val day = activityDao.getDailyLog(userKey, dateKey)
                ?: DailyActivityEntity(userId = userKey, dateKey = dateKey)
            val (nextSum, nextDay) = applySessionDelta(
                summary = summary,
                day = day,
                type = oldType,
                distanceMiles = existing.distanceMiles,
                activeDurationSec = existing.activeDurationSec,
                sign = -1
            )
            summary = nextSum
            updatedDay = nextDay
            activityDao.upsertActiveState(nextSum)
            activityDao.upsertDailyLog(nextDay)
        }

        val uid = auth.currentUser?.uid
        if (uid != null && uid == userKey && existing.remoteId.isNotBlank()) {
            val deletedRemotely = if (allowCloudSync && isOnlineProvider()) {
                deleteSingleRemoteSession(uid, existing.remoteId)
            } else {
                false
            }
            if (!deletedRemotely) {
                markPendingSessionDelete(uid, existing.remoteId)
            }
        }
        syncToFirestoreIfSignedIn(summary, updatedDay, allowCloudSync = allowCloudSync)
        return Result.success(Unit)
    }

    /**
     * Privacy Control: strips all stored GPS route points locally and in cloud session docs
     * while preserving distance, duration, and health totals.
     */
    suspend fun clearStoredGpsRoutes(allowCloudSync: Boolean = true): Result<Int> {
        val userKey = activeUserKey()
        val current = activityDao.getActiveState(userKey)
        if (current != null && current.routePointsJson != "[]") {
            activityDao.upsertActiveState(current.copy(routePointsJson = "[]"))
        }
        val allSessions = activityDao.getAllRecordedSessions(userKey)
        activityDao.clearRoutePointsForUser(userKey)
        val clearedCount = allSessions.count { it.routePointsJson.length > 2 }

        val uid = auth.currentUser?.uid
        if (uid != null && uid == userKey) {
            if (allowCloudSync && isOnlineProvider()) {
                val updatedSessions = activityDao.getUnsyncedSessions(uid)
                for (sess in updatedSessions) {
                    val resolvedRemoteId = syncSingleSessionToFirestore(uid, sess)
                    if (resolvedRemoteId != null) {
                        activityDao.insertRecordedSession(
                            sess.copy(remoteId = resolvedRemoteId, syncedToCloud = true)
                        )
                    } else {
                        markPendingActivitySync(uid)
                    }
                }
            } else {
                markPendingActivitySync(uid)
            }
        }
        return Result.success(clearedCount)
    }

    /**
     * Privacy Control: deletes all unconfirmed background sessions locally and remotely.
     */
    suspend fun clearUnconfirmedSessions(allowCloudSync: Boolean = true): Result<Int> {
        val userKey = activeUserKey()
        val unconfirmed = activityDao.getAllRecordedSessions(userKey)
            .filter { it.confirmationStatus == ActivityConfirmationStatus.UNCONFIRMED.firestoreValue }
        activityDao.deleteUnconfirmedSessionsForUser(userKey)

        val uid = auth.currentUser?.uid
        if (uid != null && uid == userKey) {
            for (sess in unconfirmed) {
                if (sess.remoteId.isNotBlank()) {
                    val deleted = if (allowCloudSync && isOnlineProvider()) {
                        deleteSingleRemoteSession(uid, sess.remoteId)
                    } else {
                        false
                    }
                    if (!deleted) {
                        markPendingSessionDelete(uid, sess.remoteId)
                    }
                }
            }
        }
        return Result.success(unconfirmed.size)
    }

    suspend fun saveAiAnalysis(summary: String, tip: String, allowCloudSync: Boolean = true) {
        val userKey = activeUserKey()
        val current = activityDao.getActiveState(userKey) ?: ActiveWorkoutEntity(userId = userKey)
        val updated = current.copy(
            lastAiSummary = summary.take(2000),
            lastAiTip = tip.take(1000)
        )
        activityDao.upsertActiveState(updated)
        syncToFirestoreIfSignedIn(updated, todayLog = null, allowCloudSync = allowCloudSync)
    }

    suspend fun resetAllActivityData(allowCloudSync: Boolean = true): Boolean {
        val userKey = activeUserKey()
        val current = activityDao.getActiveState(userKey) ?: ActiveWorkoutEntity(userId = userKey)
        if (current.activeType != ActivityType.NONE.firestoreValue) return false
        val cleared = ActiveWorkoutEntity(userId = userKey)
        activityDao.upsertActiveState(cleared)
        activityDao.clearDailyLogsForUser(userKey)
        activityDao.clearRecordedSessionsForUser(userKey)

        val uid = auth.currentUser?.uid
        if (uid != null && uid == userKey) {
            pendingSyncDao?.deleteByUserAndType(uid, ACTION_ACTIVITY_SYNC)
            pendingSyncDao?.deleteByUserAndType(uid, ACTION_SESSION_DELETE)
            if (allowCloudSync && isOnlineProvider()) {
                val dailyDeleted = deleteRemoteSubcollection(uid, "daily")
                val sessionsDeleted = deleteRemoteSubcollection(uid, "sessions")
                val summarySynced = performFirestoreSync(uid, cleared, dailyLogs = emptyList())
                if (!dailyDeleted || !sessionsDeleted || !summarySynced) {
                    markPendingActivityReset(uid)
                } else {
                    pendingSyncDao?.deleteByUserAndType(uid, ACTION_ACTIVITY_RESET)
                }
            } else {
                markPendingActivityReset(uid)
            }
        }
        return true
    }

    suspend fun clearAllLocalCache() {
        activityDao.clearAllActiveStates()
        activityDao.clearAllDailyLogs()
        activityDao.clearAllRecordedSessions()
        pendingSyncDao?.clearAll()
    }

    private fun clearActiveFields(current: ActiveWorkoutEntity): ActiveWorkoutEntity =
        current.copy(
            activeType = ActivityType.NONE.firestoreValue,
            startedAtMs = 0L,
            sessionDistanceMiles = 0.0,
            lastLat = null,
            lastLng = null,
            isPaused = false,
            pausedAtMs = 0L,
            totalPausedMs = 0L,
            currentSpeedMps = 0.0,
            maxSpeedMps = 0.0,
            stepCount = 0,
            movementScore = 0.0,
            routePointsJson = "[]",
            autoDetected = false,
            confirmationStatus = ActivityConfirmationStatus.CONFIRMED.firestoreValue,
            detectedType = ActivityType.NONE.firestoreValue,
            confidenceScore = 1.0,
            signalSummary = ""
        )

    private fun applySessionDelta(
        summary: ActiveWorkoutEntity,
        day: DailyActivityEntity,
        type: ActivityType,
        distanceMiles: Double,
        activeDurationSec: Long,
        sign: Int
    ): Pair<ActiveWorkoutEntity, DailyActivityEntity> {
        val factor = if (sign >= 0) 1.0 else -1.0
        val sleepMinsDelta = ((activeDurationSec / 60L).coerceAtLeast(1L)) * (if (sign >= 0) 1L else -1L)
        return when (type) {
            ActivityType.RUNNING -> Pair(
                summary.copy(totalRunningMiles = (summary.totalRunningMiles + distanceMiles * factor).coerceAtLeast(0.0)),
                day.copy(runningMiles = (day.runningMiles + distanceMiles * factor).coerceAtLeast(0.0))
            )
            ActivityType.WALKING -> Pair(
                summary.copy(totalWalkingMiles = (summary.totalWalkingMiles + distanceMiles * factor).coerceAtLeast(0.0)),
                day.copy(walkingMiles = (day.walkingMiles + distanceMiles * factor).coerceAtLeast(0.0))
            )
            ActivityType.CYCLING -> Pair(
                summary.copy(totalCyclingMiles = (summary.totalCyclingMiles + distanceMiles * factor).coerceAtLeast(0.0)),
                day.copy(cyclingMiles = (day.cyclingMiles + distanceMiles * factor).coerceAtLeast(0.0))
            )
            ActivityType.SLEEPING -> Pair(
                summary.copy(totalSleepMinutes = (summary.totalSleepMinutes + sleepMinsDelta).coerceAtLeast(0L)),
                day.copy(sleepMinutes = (day.sleepMinutes + sleepMinsDelta).coerceIn(0L, 1440L))
            )
            ActivityType.NONE -> Pair(summary, day)
        }
    }

    private suspend fun markPendingActivitySync(uid: String) {
        val dao = pendingSyncDao ?: return
        dao.deleteByUserAndType(uid, ACTION_ACTIVITY_SYNC)
        dao.insert(
            PendingSyncActionEntity(
                userId = uid,
                actionType = ACTION_ACTIVITY_SYNC,
                payloadJson = """{"dateKey":"${todayDateKey()}"}"""
            )
        )
    }

    private suspend fun markPendingActivityReset(uid: String) {
        val dao = pendingSyncDao ?: return
        dao.deleteByUserAndType(uid, ACTION_ACTIVITY_RESET)
        dao.insert(
            PendingSyncActionEntity(
                userId = uid,
                actionType = ACTION_ACTIVITY_RESET,
                payloadJson = """{"resetAtMs":${System.currentTimeMillis()}}"""
            )
        )
    }

    private suspend fun markPendingSessionDelete(uid: String, remoteId: String) {
        val dao = pendingSyncDao ?: return
        val cleanId = remoteId.trim()
        if (cleanId.isBlank()) return
        val alreadyQueued = dao.getByType(ACTION_SESSION_DELETE)
            .any { it.userId == uid && it.payloadJson == cleanId }
        if (!alreadyQueued) {
            dao.insert(
                PendingSyncActionEntity(
                    userId = uid,
                    actionType = ACTION_SESSION_DELETE,
                    payloadJson = cleanId
                )
            )
        }
    }

    suspend fun syncPendingActivities(allowCloudSync: Boolean = true): Int {
        if (!allowCloudSync) return 0
        val dao = pendingSyncDao ?: return 0
        val uid = auth.currentUser?.uid ?: return 0
        if (!isOnlineProvider()) return 0

        var syncedCount = 0
        val pendingResets = dao.getByType(ACTION_ACTIVITY_RESET).filter { it.userId == uid }
        if (pendingResets.isNotEmpty()) {
            val dailyDeleted = deleteRemoteSubcollection(uid, "daily")
            val sessionsDeleted = deleteRemoteSubcollection(uid, "sessions")
            val localState = activityDao.getActiveState(uid) ?: ActiveWorkoutEntity(userId = uid)
            val summaryOk = performFirestoreSync(uid, localState, dailyLogs = emptyList())
            if (dailyDeleted && sessionsDeleted && summaryOk) {
                dao.deleteByUserAndType(uid, ACTION_ACTIVITY_RESET)
                syncedCount += pendingResets.size
            }
        }

        val pendingDeletes = dao.getByType(ACTION_SESSION_DELETE).filter { it.userId == uid }
        for (delItem in pendingDeletes) {
            val remoteId = delItem.payloadJson.trim()
            if (remoteId.isBlank() || deleteSingleRemoteSession(uid, remoteId)) {
                dao.deleteById(delItem.id)
                syncedCount += 1
            }
        }

        val unsyncedSessions = activityDao.getUnsyncedSessions(uid)
        var allSessionsSynced = true
        for (sess in unsyncedSessions) {
            val resolvedRemoteId = syncSingleSessionToFirestore(uid, sess)
            if (resolvedRemoteId != null) {
                activityDao.insertRecordedSession(
                    sess.copy(remoteId = resolvedRemoteId, syncedToCloud = true)
                )
                syncedCount += 1
            } else {
                allSessionsSynced = false
            }
        }

        val pending = dao.getByType(ACTION_ACTIVITY_SYNC).filter { it.userId == uid }
        if (pending.isEmpty()) return syncedCount

        val localState = activityDao.getActiveState(uid)
        val allLocalDailyLogs = activityDao.getAllDailyLogs(uid)
        if (localState != null) {
            val synced = performFirestoreSync(uid, localState, dailyLogs = allLocalDailyLogs)
            if (synced && allSessionsSynced) {
                dao.deleteByUserAndType(uid, ACTION_ACTIVITY_SYNC)
                syncedCount += pending.size
            }
        } else if (allSessionsSynced) {
            dao.deleteByUserAndType(uid, ACTION_ACTIVITY_SYNC)
        }
        return syncedCount
    }

    suspend fun syncToFirestoreIfSignedIn(
        state: ActiveWorkoutEntity,
        todayLog: DailyActivityEntity?,
        sessionToSync: RecordedActivitySessionEntity? = null,
        allowCloudSync: Boolean = true
    ) {
        val uid = auth.currentUser?.uid ?: return
        if (state.userId != uid) return
        if (!allowCloudSync || !isOnlineProvider()) {
            markPendingActivitySync(uid)
            return
        }
        val summaryOk = performFirestoreSync(uid, state, dailyLogs = listOfNotNull(todayLog))
        var sessionOk = true
        if (sessionToSync != null) {
            val resolvedRemoteId = syncSingleSessionToFirestore(uid, sessionToSync)
            sessionOk = resolvedRemoteId != null
            if (resolvedRemoteId != null) {
                activityDao.insertRecordedSession(
                    sessionToSync.copy(remoteId = resolvedRemoteId, syncedToCloud = true)
                )
            }
        }
        if (!summaryOk || !sessionOk) {
            markPendingActivitySync(uid)
        }
    }

    private suspend fun syncSingleSessionToFirestore(
        uid: String,
        session: RecordedActivitySessionEntity
    ): String? {
        val remoteId = session.remoteId.ifBlank { "sess_${session.startedAtMs}_${session.id}" }
            .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            .take(120)
        val docPath = "activities/$uid/sessions/$remoteId"
        val validActivityType = ActivityType.fromRaw(session.activityType)
            .takeIf { it != ActivityType.NONE }?.firestoreValue ?: ActivityType.WALKING.firestoreValue
        val validDetectedType = ActivityType.fromRaw(session.detectedType).firestoreValue
        val validStatus = ActivityConfirmationStatus.fromRaw(session.confirmationStatus).firestoreValue
        val safeStarted = session.startedAtMs.coerceAtLeast(0L)
        val safeEnded = session.endedAtMs.coerceAtLeast(safeStarted)
        val safeAvgKmh = (session.avgSpeedMps * 3.6).coerceIn(0.0, 300.0)
        val safeRoute = session.routePointsJson.ifBlank { "[]" }.take(23_500)

        return try {
            val ref = db.collection("activities").document(uid).collection("sessions").document(remoteId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val createPayload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "activityType" to validActivityType,
                    "detectedType" to validDetectedType,
                    "confirmationStatus" to validStatus,
                    "startedAtMs" to safeStarted,
                    "endedAtMs" to safeEnded,
                    "activeDurationSeconds" to session.activeDurationSec.coerceIn(0L, 604_800L),
                    "pausedDurationSeconds" to session.pausedDurationSec.coerceIn(0L, 604_800L),
                    "distanceMiles" to session.distanceMiles.coerceIn(0.0, 10_000.0),
                    "stepCount" to session.stepCount.coerceIn(0, 500_000),
                    "averageSpeedKmh" to safeAvgKmh,
                    "autoDetected" to session.autoDetected,
                    "confidenceScore" to session.confidenceScore.coerceIn(0.0, 1.0),
                    "signalSummary" to session.signalSummary.take(280),
                    "routePointsJson" to safeRoute,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(createPayload).await()
            } else {
                val updatePayload = mutableMapOf<String, Any>(
                    "activityType" to validActivityType,
                    "confirmationStatus" to validStatus,
                    "routePointsJson" to safeRoute,
                    "signalSummary" to session.signalSummary.take(280),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.update(updatePayload).await()
            }
            remoteId
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            null
        }
    }

    private suspend fun deleteSingleRemoteSession(uid: String, remoteId: String): Boolean {
        val docPath = "activities/$uid/sessions/$remoteId"
        return try {
            db.collection("activities").document(uid).collection("sessions").document(remoteId)
                .delete().await()
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            false
        }
    }

    private suspend fun deleteRemoteSubcollection(uid: String, subcollection: String): Boolean {
        val colPath = "activities/$uid/$subcollection"
        return try {
            val snap = db.collection("activities").document(uid).collection(subcollection).get().await()
            if (snap.isEmpty) return true
            for (chunk in snap.documents.chunked(400)) {
                val batch = db.batch()
                for (doc in chunk) {
                    batch.delete(doc.reference)
                }
                batch.commit().await()
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, colPath)
            false
        }
    }

    private suspend fun performFirestoreSync(
        uid: String,
        state: ActiveWorkoutEntity,
        dailyLogs: List<DailyActivityEntity>
    ): Boolean {
        val docPath = "activities/$uid"
        return try {
            val docRef = db.collection("activities").document(uid)
            val snap = docRef.get().await()
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "totalRunningMiles" to state.totalRunningMiles,
                "totalWalkingMiles" to state.totalWalkingMiles,
                "totalCyclingMiles" to state.totalCyclingMiles,
                "totalSleepMinutes" to state.totalSleepMinutes,
                "activeType" to state.activeType,
                "activeStartedAtMs" to state.startedAtMs,
                "activeDistanceMiles" to state.sessionDistanceMiles,
                "lastSummary" to state.lastAiSummary,
                "lastTip" to state.lastAiTip,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!snap.exists()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                payload.remove("userId")
                docRef.update(payload).await()
            }

            for (dailyLog in dailyLogs) {
                if (dailyLog.userId != uid) continue
                val dailyRef = docRef.collection("daily").document(dailyLog.dateKey)
                val dailySnap = dailyRef.get().await()
                val dailyPayload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "dateKey" to dailyLog.dateKey,
                    "runningMiles" to dailyLog.runningMiles,
                    "walkingMiles" to dailyLog.walkingMiles,
                    "cyclingMiles" to dailyLog.cyclingMiles,
                    "sleepMinutes" to dailyLog.sleepMinutes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!dailySnap.exists()) {
                    dailyPayload["createdAt"] = FieldValue.serverTimestamp()
                    dailyRef.set(dailyPayload).await()
                } else {
                    dailyPayload.remove("userId")
                    dailyPayload.remove("dateKey")
                    dailyRef.update(dailyPayload).await()
                }
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            false
        }
    }

    companion object {
        const val ACTION_ACTIVITY_SYNC = "ACTIVITY_SYNC"
        const val ACTION_ACTIVITY_RESET = "ACTIVITY_RESET"
        const val ACTION_SESSION_DELETE = "ACTIVITY_SESSION_DELETE"
    }
}
