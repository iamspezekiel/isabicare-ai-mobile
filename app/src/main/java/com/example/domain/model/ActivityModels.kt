package com.example.domain.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ActivityType(val firestoreValue: String, val displayName: String) {
    NONE("NONE", "None"),
    RUNNING("RUNNING", "Running"),
    WALKING("WALKING", "Walking"),
    CYCLING("CYCLING", "Cycling"),
    SLEEPING("SLEEPING", "Sleeping");

    companion object {
        fun fromRaw(raw: String?): ActivityType =
            entries.firstOrNull { it.firestoreValue.equals(raw, ignoreCase = true) } ?: NONE
    }
}

enum class ActivityConfirmationStatus(val firestoreValue: String, val displayName: String) {
    CONFIRMED("CONFIRMED", "Confirmed"),
    UNCONFIRMED("UNCONFIRMED", "Needs Review"),
    DISMISSED("DISMISSED", "Dismissed");

    companion object {
        fun fromRaw(raw: String?): ActivityConfirmationStatus =
            entries.firstOrNull { it.firestoreValue.equals(raw, ignoreCase = true) } ?: CONFIRMED
    }
}

data class RoutePoint(
    val lat: Double,
    val lng: Double,
    val timestampMs: Long,
    val speedMps: Double = 0.0
)

@Keep
@IgnoreExtraProperties
data class ActivitySummary(
    @DocumentId val id: String = "",
    val userId: String = "",
    val totalRunningMiles: Double = 0.0,
    val totalWalkingMiles: Double = 0.0,
    val totalCyclingMiles: Double = 0.0,
    val totalSleepMinutes: Long = 0L,
    val activeType: String = ActivityType.NONE.firestoreValue,
    val activeStartedAtMs: Long = 0L,
    val activeDistanceMiles: Double = 0.0,
    val isPaused: Boolean = false,
    val pausedAtMs: Long = 0L,
    val totalPausedMs: Long = 0L,
    val currentSpeedMps: Double = 0.0,
    val maxSpeedMps: Double = 0.0,
    val stepCount: Int = 0,
    val movementScore: Double = 0.0,
    val routePoints: List<RoutePoint> = emptyList(),
    val autoDetected: Boolean = false,
    val confirmationStatus: ActivityConfirmationStatus = ActivityConfirmationStatus.CONFIRMED,
    val detectedType: ActivityType = ActivityType.NONE,
    val confidenceScore: Double = 1.0,
    val signalSummary: String = "",
    val lastSummary: String = "",
    val lastTip: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class RecordedActivitySession(
    val id: Long = 0L,
    val remoteId: String = "",
    val activityType: ActivityType,
    val detectedType: ActivityType = activityType,
    val confirmationStatus: ActivityConfirmationStatus = ActivityConfirmationStatus.CONFIRMED,
    val startedAtMs: Long,
    val endedAtMs: Long,
    val activeDurationSec: Long,
    val pausedDurationSec: Long = 0L,
    val distanceMiles: Double,
    val avgSpeedMps: Double,
    val maxSpeedMps: Double,
    val stepCount: Int,
    val movementScore: Double,
    val routePoints: List<RoutePoint> = emptyList(),
    val autoDetected: Boolean = false,
    val confidenceScore: Double = 1.0,
    val signalSummary: String = "",
    val syncedToCloud: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class RemoteActivitySession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val activityType: String = ActivityType.WALKING.firestoreValue,
    val detectedType: String = ActivityType.NONE.firestoreValue,
    val confirmationStatus: String = ActivityConfirmationStatus.CONFIRMED.firestoreValue,
    val startedAtMs: Long = 0L,
    val endedAtMs: Long = 0L,
    val activeDurationSeconds: Long = 0L,
    val pausedDurationSeconds: Long = 0L,
    val distanceMiles: Double = 0.0,
    val stepCount: Int = 0,
    val averageSpeedKmh: Double = 0.0,
    val autoDetected: Boolean = false,
    val confidenceScore: Double = 1.0,
    val signalSummary: String = "",
    val routePointsJson: String = "[]",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyActivityLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val runningMiles: Double = 0.0,
    val walkingMiles: Double = 0.0,
    val cyclingMiles: Double = 0.0,
    val sleepMinutes: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class WeeklyAnalysisResult(
    val summary: String,
    val tip: String
)
