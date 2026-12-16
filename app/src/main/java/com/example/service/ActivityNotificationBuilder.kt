package com.example.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.ActiveWorkoutEntity
import com.example.domain.model.ActivityConfirmationStatus
import com.example.domain.model.ActivityType
import com.example.domain.model.RecordedActivitySession
import com.example.util.GeoUtils
import java.util.Locale

/**
 * Builds clean, flat Material 3 notifications for ongoing activity tracking,
 * non-blocking confirmation/classification prompts, and completed session reviews.
 */
object ActivityNotificationBuilder {
    const val CHANNEL_ID = "isabicare_activity_tracking"
    const val LEGACY_ALARM_CHANNEL_ID = "isabicare_activity_alarm"
    const val PROMPT_CHANNEL_ID = "isabicare_activity_prompts"
    const val NOTIFICATION_ID = 4102
    const val PROMPT_NOTIFICATION_ID = 4103

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            val trackingChannel = NotificationChannel(
                CHANNEL_ID,
                "Activity Tracking",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Ongoing background activity monitoring and session recording."
            }
            nm.createNotificationChannel(trackingChannel)

            runCatching { nm.deleteNotificationChannel(LEGACY_ALARM_CHANNEL_ID) }

            val promptChannel = NotificationChannel(
                PROMPT_CHANNEL_ID,
                "Activity Confirmations & Reviews",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Non-blocking alerts to confirm or classify automatically recorded sleep and movement sessions."
                setSound(null, null)
                enableVibration(false)
            }
            nm.createNotificationChannel(promptChannel)
        }
    }

    fun notifySafely(context: Context, id: Int, notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        runCatching {
            context.getSystemService(NotificationManager::class.java)?.notify(id, notification)
        }
    }

    fun cancelPromptNotification(context: Context) {
        runCatching {
            context.getSystemService(NotificationManager::class.java)?.cancel(PROMPT_NOTIFICATION_ID)
        }
    }

    fun buildMonitorNotification(
        context: Context,
        isPhoneInSleepMode: Boolean,
        batterySaverEnabled: Boolean
    ): Notification {
        val modeLabel = if (isPhoneInSleepMode) "Sleep Mode" else "Active Mode"
        val powerLabel = if (batterySaverEnabled) "Battery Saver" else "Standard"
        return buildOngoingNotification(
            context = context,
            title = "IsabiCare Auto-Tracking",
            text = "$modeLabel • $powerLabel • Recording automatically",
            showEndAction = false,
            showPauseAction = false
        )
    }

    fun buildActiveSessionNotification(context: Context, state: ActiveWorkoutEntity): Notification {
        val type = ActivityType.fromRaw(state.activeType)
        val status = ActivityConfirmationStatus.fromRaw(state.confirmationStatus)
        val now = System.currentTimeMillis()
        val activeSec = AutoActivityEngine.computeActiveDurationSeconds(
            startedAtMs = state.startedAtMs,
            nowMs = now,
            isPaused = state.isPaused,
            pausedAtMs = state.pausedAtMs,
            totalPausedMs = state.totalPausedMs
        )
        val statusSuffix = if (status == ActivityConfirmationStatus.UNCONFIRMED) " (Unconfirmed)" else ""
        val title = when {
            type == ActivityType.NONE -> "IsabiCare Auto-Tracking"
            state.isPaused && type != ActivityType.SLEEPING -> "Paused • ${type.displayName}$statusSuffix"
            else -> "Recording ${type.displayName}$statusSuffix"
        }
        val subtitle = when (type) {
            ActivityType.NONE -> "Monitoring sleep & movement in background"
            ActivityType.SLEEPING -> "Duration ${GeoUtils.formatDurationHms(activeSec)}"
            else -> {
                val speedKmh = state.currentSpeedMps * 3.6
                "${"%.2f".format(Locale.US, state.sessionDistanceMiles)} mi • ${GeoUtils.formatDurationHms(activeSec)} • ${"%.1f".format(Locale.US, speedKmh)} km/h"
            }
        }
        return buildOngoingNotification(
            context = context,
            title = title,
            text = subtitle,
            showEndAction = type != ActivityType.NONE,
            showPauseAction = type != ActivityType.NONE && type != ActivityType.SLEEPING,
            isPaused = state.isPaused
        )
    }

    fun buildOngoingNotification(
        context: Context,
        title: String,
        text: String,
        showEndAction: Boolean,
        showPauseAction: Boolean,
        isPaused: Boolean = false
    ): Notification {
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentIntent(buildOpenAppIntent(context, "ongoing_tracking", "activities"))
            .setOnlyAlertOnce(true)
            .setOngoing(true)

        if (showPauseAction) {
            if (isPaused) {
                builder.addAction(0, "Resume", buildActionIntent(context, ActivityTrackingService.ACTION_CONTINUE_ACTIVITY, 2))
            } else {
                builder.addAction(0, "Pause", buildActionIntent(context, ActivityTrackingService.ACTION_PAUSE_ACTIVITY, 3))
            }
        }
        if (showEndAction) {
            builder.addAction(0, "End", buildActionIntent(context, ActivityTrackingService.ACTION_END_ACTIVITY, 1))
        }
        return builder.build()
    }

    fun buildSleepRecordingPromptNotification(
        context: Context,
        thresholdSeconds: Long,
        phoneInSleepMode: Boolean,
        signalSummary: String
    ): Notification {
        val durationLabel = AutoActivityEngine.formatInactivityDuration(thresholdSeconds)
        val title = if (phoneInSleepMode) {
            "Recording Sleep • Phone in Sleep Mode"
        } else {
            "Recording Sleep Automatically"
        }
        val shortText = "Sleep recording started after $durationLabel. Confirm or discard."
        val bigText = buildString {
            append("Sleep tracking started automatically in the background")
            if (signalSummary.isNotBlank()) append(" ($signalSummary)")
            append(". Confirm Sleep, tap Not Sleeping to discard, or ignore to keep it saved for later review.")
        }

        return NotificationCompat.Builder(context, PROMPT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(shortText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSilent(true)
            .setAutoCancel(true)
            .setDeleteIntent(buildActionIntent(context, ActivityTrackingService.ACTION_SILENCE_ALARM, 205))
            .setContentIntent(buildOpenAppIntent(context, "sleep_recording", "auto_tracking"))
            .addAction(0, "Confirm Sleep", buildActionIntent(context, ActivityTrackingService.ACTION_CONFIRM_ACTIVE_SLEEP, 201))
            .addAction(0, "Not Sleeping", buildActionIntent(context, ActivityTrackingService.ACTION_DISCARD_ACTIVE_SESSION, 202))
            .addAction(0, "Stop Sound", buildActionIntent(context, ActivityTrackingService.ACTION_SILENCE_ALARM, 206))
            .build()
    }

    fun buildMovementRecordingPromptNotification(
        context: Context,
        suggestedType: ActivityType,
        distanceMeters: Double,
        speedKmh: Double,
        signalSummary: String
    ): Notification {
        val title = "Recording ${suggestedType.displayName}"
        val shortText = "Tracking started automatically. Confirm type or discard."
        val bigText = buildString {
            append("Movement detected (${"%.0f".format(Locale.US, distanceMeters)}m, ${"%.1f".format(Locale.US, speedKmh)} km/h)")
            if (signalSummary.isNotBlank()) append(" • $signalSummary")
            append(". Recording is already active. Confirm ${suggestedType.displayName}, open app to reclassify, or ignore to review later.")
        }

        val confirmIntent = PendingIntent.getBroadcast(
            context,
            203,
            Intent(context, ActivityTrackingActionReceiver::class.java).apply {
                action = ActivityTrackingService.ACTION_CLASSIFY_ACTIVE_MOVEMENT
                putExtra(ActivityTrackingService.EXTRA_ACTIVITY_TYPE, suggestedType.firestoreValue)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val discardIntent = buildActionIntent(context, ActivityTrackingService.ACTION_DISCARD_ACTIVE_SESSION, 204)

        return NotificationCompat.Builder(context, PROMPT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(shortText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSilent(true)
            .setAutoCancel(true)
            .setDeleteIntent(buildActionIntent(context, ActivityTrackingService.ACTION_SILENCE_ALARM, 205))
            .setContentIntent(buildOpenAppIntent(context, "movement_recording", "auto_tracking"))
            .addAction(0, "Confirm ${suggestedType.displayName}", confirmIntent)
            .addAction(0, "Discard", discardIntent)
            .addAction(0, "Stop Sound", buildActionIntent(context, ActivityTrackingService.ACTION_SILENCE_ALARM, 207))
            .build()
    }

    fun buildSessionReviewNotification(
        context: Context,
        session: RecordedActivitySession
    ): Notification {
        val isSleep = session.activityType == ActivityType.SLEEPING
        val durationText = GeoUtils.formatDurationHms(session.activeDurationSec)
        val title = if (session.confirmationStatus == ActivityConfirmationStatus.UNCONFIRMED) {
            if (isSleep) "Sleep Session Needs Review" else "${session.activityType.displayName} Session Needs Review"
        } else {
            "${session.activityType.displayName} Session Saved"
        }
        val body = if (isSleep) {
            "Recorded $durationText of sleep. Confirm to add to your totals or discard."
        } else {
            "Ended after stationary period: ${"%.2f".format(Locale.US, session.distanceMiles)} mi in $durationText. Confirm as Walking, Running, or Cycling."
        }

        val builder = NotificationCompat.Builder(context, PROMPT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSilent(true)
            .setAutoCancel(true)
            .setDeleteIntent(buildActionIntent(context, ActivityTrackingService.ACTION_SILENCE_ALARM, 205))
            .setContentIntent(buildOpenAppIntent(context, "session_review", "activity_review"))

        if (session.confirmationStatus == ActivityConfirmationStatus.UNCONFIRMED && session.id > 0L) {
            if (isSleep) {
                builder.addAction(
                    0,
                    "Confirm Sleep",
                    buildReviewConfirmIntent(context, session.id, ActivityType.SLEEPING, 210)
                )
                builder.addAction(
                    0,
                    "Discard",
                    buildReviewDiscardIntent(context, session.id, 211)
                )
            } else {
                builder.addAction(
                    0,
                    "Walking",
                    buildReviewConfirmIntent(context, session.id, ActivityType.WALKING, 212)
                )
                builder.addAction(
                    0,
                    "Running",
                    buildReviewConfirmIntent(context, session.id, ActivityType.RUNNING, 213)
                )
                builder.addAction(
                    0,
                    "Cycling",
                    buildReviewConfirmIntent(context, session.id, ActivityType.CYCLING, 214)
                )
            }
        }
        return builder.build()
    }

    private fun buildOpenAppIntent(context: Context, source: String, navRoute: String): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(ActivityTrackingService.EXTRA_FROM_TRACKING_NOTIFICATION, source)
            putExtra(IsabiNotificationHelper.EXTRA_NAV_ROUTE, navRoute)
        }
        return PendingIntent.getActivity(
            context,
            source.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildActionIntent(context: Context, actionName: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, ActivityTrackingActionReceiver::class.java).apply {
            action = actionName
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildReviewConfirmIntent(
        context: Context,
        sessionId: Long,
        type: ActivityType,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, ActivityTrackingActionReceiver::class.java).apply {
            action = ActivityTrackingService.ACTION_REVIEW_CONFIRM_SESSION
            putExtra(ActivityTrackingService.EXTRA_SESSION_ID, sessionId)
            putExtra(ActivityTrackingService.EXTRA_ACTIVITY_TYPE, type.firestoreValue)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildReviewDiscardIntent(
        context: Context,
        sessionId: Long,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, ActivityTrackingActionReceiver::class.java).apply {
            action = ActivityTrackingService.ACTION_REVIEW_DISCARD_SESSION
            putExtra(ActivityTrackingService.EXTRA_SESSION_ID, sessionId)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
