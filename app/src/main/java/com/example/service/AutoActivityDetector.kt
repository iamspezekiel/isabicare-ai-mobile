package com.example.service

import com.example.domain.model.ActivityConfirmationStatus
import com.example.domain.model.ActivityType
import com.example.domain.model.RoutePoint
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sqrt

enum class LocationPowerProfile {
    NONE,
    BATTERY_SAVER_MONITOR,
    STANDARD_MONITOR,
    ACTIVE_BATTERY_SAVER,
    ACTIVE_HIGH_ACCURACY
}

data class SleepSignalSnapshot(
    val inactiveMs: Long,
    val phoneInSleepMode: Boolean,
    val ambientLux: Float? = null,
    val isProximityNear: Boolean = false,
    val avgAccelDelta: Float = 0f,
    val recentStepCount: Int = 0,
    val hourOfDay: Int = 22
)

data class SleepDetectionAssessment(
    val shouldStartSleep: Boolean,
    val confidenceScore: Double,
    val signalSummary: String
)

data class MovementDetectionAssessment(
    val shouldStartMovement: Boolean,
    val detectedType: ActivityType,
    val confidenceScore: Double,
    val signalSummary: String
)

sealed class AutoTrackingPrompt {
    /**
     * Sleep has ALREADY started recording in the background as UNCONFIRMED.
     * Confirming marks it CONFIRMED; discarding stops and removes it; ignoring keeps recording as UNCONFIRMED.
     */
    data class SleepDetectedRecording(
        val inactiveSeconds: Long,
        val thresholdSeconds: Long = AutoActivityEngine.SLEEP_INACTIVITY_THRESHOLD_MS / 1000L,
        val phoneInSleepMode: Boolean = false,
        val signalSummary: String = "",
        val confidenceScore: Double = 0.75,
        val triggeredAtMs: Long = System.currentTimeMillis()
    ) : AutoTrackingPrompt()

    /**
     * Movement has ALREADY started recording in the background as UNCONFIRMED.
     * Users can confirm/classify as Walking, Running, or Cycling, discard, or ignore (preserved as UNCONFIRMED).
     */
    data class MovementDetectedRecording(
        val suggestedType: ActivityType,
        val distanceMeters: Double,
        val speedKmh: Double,
        val confidenceScore: Double = 0.80,
        val signalSummary: String = "",
        val triggeredAtMs: Long = System.currentTimeMillis()
    ) : AutoTrackingPrompt()

    /**
     * An automatically recorded session finished (e.g., stationary auto-end or wake-up) while still UNCONFIRMED.
     * It is already persisted locally and synced; user can confirm/classify, discard, or review later.
     */
    data class SessionReadyForReview(
        val sessionId: Long,
        val detectedType: ActivityType,
        val distanceMiles: Double,
        val activeDurationSec: Long,
        val isSleep: Boolean,
        val signalSummary: String = "",
        val triggeredAtMs: Long = System.currentTimeMillis()
    ) : AutoTrackingPrompt()
}

data class AutoTrackingLiveState(
    val isServiceRunning: Boolean = false,
    val isAutoMonitorActive: Boolean = false,
    val inactiveSeconds: Long = 0L,
    val sleepThresholdSeconds: Long = AutoActivityEngine.SLEEP_INACTIVITY_THRESHOLD_MS / 1000L,
    val stillnessSeconds: Long = 0L,
    val stationaryEndThresholdSeconds: Long = AutoActivityEngine.DEFAULT_STATIONARY_END_MS / 1000L,
    val currentSpeedKmh: Double = 0.0,
    val liveMovementIntensity: Float = 0f,
    val liveStepCount: Int = 0,
    val detectedDisplacementMeters: Double = 0.0,
    val ambientLux: Float? = null,
    val isProximityNear: Boolean = false,
    val batterySaverEnabled: Boolean = true,
    val locationProfile: LocationPowerProfile = LocationPowerProfile.NONE,
    val activeConfirmationStatus: ActivityConfirmationStatus = ActivityConfirmationStatus.CONFIRMED,
    val activeSignalSummary: String = "",
    val activePrompt: AutoTrackingPrompt? = null,
    val isAlarmRinging: Boolean = false,
    val isPhoneInSleepMode: Boolean = false
)

/**
 * Shared in-process state bus connecting [ActivityTrackingService], [ActivitiesViewModel],
 * and top-level Compose prompt dialogs in [com.example.MainActivity].
 */
object AutoTrackingStateHolder {
    private val _state = MutableStateFlow(AutoTrackingLiveState())
    val state: StateFlow<AutoTrackingLiveState> = _state.asStateFlow()

    fun update(transform: (AutoTrackingLiveState) -> AutoTrackingLiveState) {
        _state.update(transform)
    }

    fun clearPrompt() {
        _state.update { it.copy(activePrompt = null, isAlarmRinging = false) }
    }

    fun reset() {
        _state.value = AutoTrackingLiveState()
    }
}

/**
 * Pure Kotlin decision engine for automatic background sleep & movement detection,
 * immediate recording triggers, configurable stationary auto-end, wake-up detection,
 * adaptive battery-optimized location profiles, and GPS route serialization.
 */
object AutoActivityEngine {
    const val MIN_SLEEP_INACTIVITY_MS = 30_000L // 30 seconds minimum
    const val MAX_SLEEP_INACTIVITY_MS = 3_600_000L // 60 minutes maximum
    const val SLEEP_INACTIVITY_THRESHOLD_MS = 60_000L // Default 1 minute of inactivity
    const val MIN_STATIONARY_END_MS = 30_000L // 30 seconds minimum stationary auto-end
    const val MAX_STATIONARY_END_MS = 900_000L // 15 minutes maximum stationary auto-end
    const val DEFAULT_STATIONARY_END_MS = 120_000L // Default 2 minutes stationary -> auto-end movement session
    const val SLEEP_REJECT_COOLDOWN_MS = 15 * 60_000L // 15 min before re-detecting sleep after Discard
    const val ACTIVITY_DISMISS_COOLDOWN_MS = 3 * 60_000L // 3 min cooldown after discarding detected movement
    const val MOVEMENT_DISPLACEMENT_TRIGGER_METERS = 25.0 // Point-to-point movement trigger
    const val CADENCE_MOVEMENT_TRIGGER_SPM = 55.0 // Sustained walking/running cadence trigger without GPS lock
    const val STILLNESS_PAUSE_THRESHOLD_MS = 30_000L // Legacy stillness pause helper
    const val SIGNIFICANT_MOVEMENT_METERS = 6.0 // Minimum GPS delta while recording to count as moving
    const val LINEAR_ACCEL_MOTION_THRESHOLD = 0.45f // m/s^2 deviation from Earth gravity (9.81)
    const val SLEEP_WAKE_MIN_SESSION_MS = 30_000L // Avoid ending sleep immediately upon starting
    const val SLEEP_WAKE_STEP_THRESHOLD = 12 // Sustained steps indicating user woke up
    const val SLEEP_WAKE_SUSTAINED_MOTION_MS = 15_000L // Sustained screen-on + motion -> wake up
    const val MAX_ROUTE_POINTS = 320 // Bounded for Room & Firestore 24KB route rule
    private const val EARTH_GRAVITY = 9.80665f

    private val moshi = Moshi.Builder().build()
    private val listOfMapsAdapter = moshi.adapter<List<Map<String, Any?>>>(
        Types.newParameterizedType(
            List::class.java,
            Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
        )
    )

    fun computeLinearAccelerationDelta(ax: Float, ay: Float, az: Float): Float {
        val magnitude = sqrt((ax * ax + ay * ay + az * az).toDouble()).toFloat()
        return abs(magnitude - EARTH_GRAVITY)
    }

    fun formatInactivityDuration(seconds: Long): String {
        val safeSec = seconds.coerceAtLeast(0L)
        if (safeSec < 60L) return "${safeSec}s"
        val mins = safeSec / 60L
        val rem = safeSec % 60L
        return when {
            rem == 0L && mins == 1L -> "1 min"
            rem == 0L -> "$mins mins"
            else -> "${mins}m ${rem}s"
        }
    }

    /**
     * Evaluates multi-sensor signals to decide whether to immediately start recording a
     * background sleep session (UNCONFIRMED until user confirms).
     */
    fun evaluateSleepDetection(
        nowMs: Long,
        lastInteractionOrMotionMs: Long,
        sleepCooldownUntilMs: Long,
        activeType: ActivityType,
        thresholdMs: Long = SLEEP_INACTIVITY_THRESHOLD_MS,
        snapshot: SleepSignalSnapshot
    ): SleepDetectionAssessment {
        if (activeType != ActivityType.NONE || lastInteractionOrMotionMs <= 0L || nowMs < sleepCooldownUntilMs) {
            return SleepDetectionAssessment(false, 0.0, "")
        }
        val safeThreshold = thresholdMs.coerceIn(MIN_SLEEP_INACTIVITY_MS, MAX_SLEEP_INACTIVITY_MS)
        val elapsedMs = (nowMs - lastInteractionOrMotionMs).coerceAtLeast(snapshot.inactiveMs)
        if (elapsedMs < safeThreshold) {
            return SleepDetectionAssessment(false, 0.0, "")
        }

        var confidence = 0.45
        val signals = mutableListOf<String>()
        val durationLabel = formatInactivityDuration(elapsedMs / 1000L)
        signals += "Still $durationLabel"

        if (snapshot.avgAccelDelta < 0.25f && snapshot.recentStepCount == 0) {
            confidence += 0.15
        } else if (snapshot.recentStepCount == 0) {
            confidence += 0.05
        }

        if (snapshot.phoneInSleepMode) {
            confidence += 0.20
            signals += "Screen off"
        }
        if (snapshot.ambientLux != null && snapshot.ambientLux <= 15f) {
            confidence += 0.10
            signals += "Dim light (${snapshot.ambientLux.toInt()} lx)"
        }
        if (snapshot.isProximityNear) {
            confidence += 0.05
            signals += "Face-down / covered"
        }
        if (snapshot.hourOfDay >= 21 || snapshot.hourOfDay <= 6) {
            confidence += 0.08
            signals += "Night hours"
        }

        return SleepDetectionAssessment(
            shouldStartSleep = true,
            confidenceScore = confidence.coerceIn(0.45, 0.98),
            signalSummary = signals.joinToString(" • ").take(280)
        )
    }

    /**
     * Evaluates GPS displacement, speed, accelerometer motion, and step cadence to decide
     * whether to immediately start recording a background movement session.
     */
    fun evaluateMovementDetection(
        displacementMeters: Double,
        speedMps: Double,
        avgAccelDelta: Float,
        stepsPerMinute: Double,
        nowMs: Long,
        dismissCooldownUntilMs: Long,
        activeType: ActivityType
    ): MovementDetectionAssessment {
        if (activeType != ActivityType.NONE || nowMs < dismissCooldownUntilMs) {
            return MovementDetectionAssessment(false, ActivityType.NONE, 0.0, "")
        }
        val gpsTriggered = displacementMeters >= MOVEMENT_DISPLACEMENT_TRIGGER_METERS
        val cadenceTriggered = stepsPerMinute >= CADENCE_MOVEMENT_TRIGGER_SPM && avgAccelDelta >= 1.0f
        if (!gpsTriggered && !cadenceTriggered) {
            return MovementDetectionAssessment(false, ActivityType.NONE, 0.0, "")
        }

        val effectiveSpeedMps = when {
            speedMps >= 0.4 -> speedMps
            stepsPerMinute >= 135.0 -> 2.4
            stepsPerMinute >= 55.0 -> 1.25
            else -> 1.0
        }
        val detected = classifyMovementActivity(
            speedMps = effectiveSpeedMps,
            avgAccelDelta = avgAccelDelta,
            stepsPerMinute = stepsPerMinute
        )

        var confidence = 0.55
        if (gpsTriggered) confidence += 0.20
        if (cadenceTriggered) confidence += 0.15
        if (effectiveSpeedMps >= 1.2) confidence += 0.07

        val signals = mutableListOf<String>()
        if (gpsTriggered) {
            signals += "GPS ${"%.0f".format(Locale.US, displacementMeters)}m"
        }
        if (effectiveSpeedMps > 0.3) {
            signals += "${"%.1f".format(Locale.US, effectiveSpeedMps * 3.6)} km/h"
        }
        if (stepsPerMinute >= 20.0) {
            signals += "${stepsPerMinute.toInt()} spm"
        }
        if (signals.isEmpty()) {
            signals += "Motion ${"%.1f".format(Locale.US, avgAccelDelta)} m/s²"
        }

        return MovementDetectionAssessment(
            shouldStartMovement = true,
            detectedType = detected,
            confidenceScore = confidence.coerceIn(0.55, 0.97),
            signalSummary = signals.joinToString(" • ").take(280)
        )
    }

    /**
     * Returns true when an active movement session has been stationary for at least
     * [stationaryThresholdMs] and should automatically end & persist.
     */
    fun shouldAutoEndMovementSession(
        nowMs: Long,
        lastSignificantMovementMs: Long,
        activeType: ActivityType,
        isPaused: Boolean,
        stationaryThresholdMs: Long = DEFAULT_STATIONARY_END_MS
    ): Boolean {
        if (activeType == ActivityType.NONE || activeType == ActivityType.SLEEPING) return false
        if (isPaused || lastSignificantMovementMs <= 0L) return false
        val safeThreshold = stationaryThresholdMs.coerceIn(MIN_STATIONARY_END_MS, MAX_STATIONARY_END_MS)
        return (nowMs - lastSignificantMovementMs) >= safeThreshold
    }

    /**
     * Returns true when an automatically recorded sleep session detects sustained wake-up
     * signals (walking steps or prolonged screen-on movement) and should automatically finish.
     */
    fun shouldAutoEndSleepSession(
        nowMs: Long,
        sleepStartedAtMs: Long,
        sustainedActiveMotionMs: Long,
        recentSteps: Int,
        phoneAwake: Boolean
    ): Boolean {
        if (sleepStartedAtMs <= 0L) return false
        if ((nowMs - sleepStartedAtMs) < SLEEP_WAKE_MIN_SESSION_MS) return false
        if (recentSteps >= SLEEP_WAKE_STEP_THRESHOLD) return true
        return phoneAwake && sustainedActiveMotionMs >= SLEEP_WAKE_SUSTAINED_MOTION_MS
    }

    /**
     * Battery-aware adaptive location profile selector:
     * - Zero GPS during sleep or paused sessions.
     * - Balanced low-frequency polling during idle monitoring or battery saver.
     * - High-accuracy route tracking only while actively moving.
     */
    fun computeAdaptiveLocationProfile(
        activeType: ActivityType,
        isPaused: Boolean,
        isPhoneInSleepMode: Boolean,
        batterySaverEnabled: Boolean
    ): LocationPowerProfile {
        if (activeType == ActivityType.SLEEPING || isPaused) {
            return LocationPowerProfile.NONE
        }
        return when (activeType) {
            ActivityType.NONE -> {
                if (batterySaverEnabled || isPhoneInSleepMode) {
                    LocationPowerProfile.BATTERY_SAVER_MONITOR
                } else {
                    LocationPowerProfile.STANDARD_MONITOR
                }
            }
            ActivityType.WALKING, ActivityType.RUNNING, ActivityType.CYCLING -> {
                if (batterySaverEnabled) {
                    LocationPowerProfile.ACTIVE_BATTERY_SAVER
                } else {
                    LocationPowerProfile.ACTIVE_HIGH_ACCURACY
                }
            }
            ActivityType.SLEEPING -> LocationPowerProfile.NONE
        }
    }

    fun shouldTriggerSleepPrompt(
        nowMs: Long,
        lastInteractionOrMotionMs: Long,
        sleepCooldownUntilMs: Long,
        activeType: ActivityType,
        hasPendingPrompt: Boolean,
        thresholdMs: Long = SLEEP_INACTIVITY_THRESHOLD_MS
    ): Boolean {
        if (activeType != ActivityType.NONE || hasPendingPrompt) return false
        if (lastInteractionOrMotionMs <= 0L) return false
        if (nowMs < sleepCooldownUntilMs) return false
        val safeThreshold = thresholdMs.coerceIn(MIN_SLEEP_INACTIVITY_MS, MAX_SLEEP_INACTIVITY_MS)
        return (nowMs - lastInteractionOrMotionMs) >= safeThreshold
    }

    fun computeRemainingSleepCheckMs(
        nowMs: Long,
        lastInteractionOrMotionMs: Long,
        sleepCooldownUntilMs: Long,
        thresholdMs: Long = SLEEP_INACTIVITY_THRESHOLD_MS
    ): Long {
        val safeThreshold = thresholdMs.coerceIn(MIN_SLEEP_INACTIVITY_MS, MAX_SLEEP_INACTIVITY_MS)
        val inactivityTargetMs = if (lastInteractionOrMotionMs > 0L) {
            lastInteractionOrMotionMs + safeThreshold
        } else {
            nowMs + safeThreshold
        }
        val effectiveTargetMs = maxOf(inactivityTargetMs, sleepCooldownUntilMs)
        return (effectiveTargetMs - nowMs).coerceAtLeast(0L)
    }

    fun classifyMovementActivity(
        speedMps: Double,
        avgAccelDelta: Float,
        stepsPerMinute: Double = 0.0
    ): ActivityType {
        val safeSpeed = speedMps.coerceAtLeast(0.0)
        if (safeSpeed >= 5.6) {
            return ActivityType.CYCLING
        }
        if (safeSpeed >= 3.6 && avgAccelDelta < 2.6f && stepsPerMinute < 130.0) {
            return ActivityType.CYCLING
        }
        if (safeSpeed >= 2.15 || (safeSpeed >= 1.7 && (avgAccelDelta >= 2.6f || stepsPerMinute >= 135.0))) {
            return ActivityType.RUNNING
        }
        return ActivityType.WALKING
    }

    fun shouldTriggerStillnessPause(
        nowMs: Long,
        lastSignificantMovementMs: Long,
        activeType: ActivityType,
        isPaused: Boolean,
        hasPendingPrompt: Boolean
    ): Boolean {
        if (activeType == ActivityType.NONE || activeType == ActivityType.SLEEPING) return false
        if (isPaused || hasPendingPrompt || lastSignificantMovementMs <= 0L) return false
        return (nowMs - lastSignificantMovementMs) >= STILLNESS_PAUSE_THRESHOLD_MS
    }

    fun computeActiveDurationSeconds(
        startedAtMs: Long,
        nowMs: Long,
        isPaused: Boolean,
        pausedAtMs: Long,
        totalPausedMs: Long
    ): Long {
        if (startedAtMs <= 0L) return 0L
        val effectiveEnd = if (isPaused && pausedAtMs > 0L) pausedAtMs else nowMs
        val activeMs = (effectiveEnd - startedAtMs - totalPausedMs.coerceAtLeast(0L)).coerceAtLeast(0L)
        return activeMs / 1000L
    }

    fun appendRoutePoint(existing: List<RoutePoint>, next: RoutePoint): List<RoutePoint> {
        val updated = existing + next
        if (updated.size <= MAX_ROUTE_POINTS) return updated
        return buildList {
            add(updated.first())
            for (i in 1 until updated.lastIndex) {
                if (i % 2 == 0) add(updated[i])
            }
            add(updated.last())
        }
    }

    fun serializeRoutePoints(points: List<RoutePoint>): String {
        if (points.isEmpty()) return "[]"
        val payload = points.map { pt ->
            mapOf(
                "lat" to pt.lat,
                "lng" to pt.lng,
                "ts" to pt.timestampMs,
                "spd" to pt.speedMps
            )
        }
        val raw = runCatching { listOfMapsAdapter.toJson(payload) }.getOrDefault("[]")
        if (raw.length <= 22_000) return raw
        // If still oversized for Firestore 24KB cap, keep every 2nd point
        val thinned = points.filterIndexed { idx, _ -> idx == 0 || idx == points.lastIndex || idx % 2 == 0 }
        val compact = thinned.map { pt ->
            mapOf("lat" to pt.lat, "lng" to pt.lng, "ts" to pt.timestampMs, "spd" to pt.speedMps)
        }
        return runCatching { listOfMapsAdapter.toJson(compact) }.getOrDefault("[]").take(23_500)
    }

    fun parseRoutePoints(json: String?): List<RoutePoint> {
        if (json.isNullOrBlank() || json.trim() == "[]") return emptyList()
        val parsed = runCatching { listOfMapsAdapter.fromJson(json) }.getOrNull() ?: return emptyList()
        return parsed.mapNotNull { item ->
            val lat = (item["lat"] as? Number)?.toDouble() ?: return@mapNotNull null
            val lng = (item["lng"] as? Number)?.toDouble() ?: return@mapNotNull null
            val ts = (item["ts"] as? Number)?.toLong() ?: 0L
            val spd = (item["spd"] as? Number)?.toDouble() ?: 0.0
            if (!lat.isFinite() || !lng.isFinite()) return@mapNotNull null
            RoutePoint(lat = lat, lng = lng, timestampMs = ts, speedMps = spd.coerceAtLeast(0.0))
        }
    }
}
