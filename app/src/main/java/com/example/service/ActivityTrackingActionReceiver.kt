package com.example.service

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.R
import com.example.data.local.IsabiCareDatabase
import com.example.data.local.PreferencesManager
import com.example.data.remote.ActivityRepository
import com.example.domain.model.ActivityType
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Non-exported receiver for background notification actions (Confirm Sleep, Classify Movement,
 * Discard Active Session, Confirm/Discard Completed Unconfirmed Session, Pause/Resume/End,
 * and Doze-safe sleep inactivity alarm checks).
 */
class ActivityTrackingActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val appContext = context.applicationContext

        if (action == ActivityTrackingService.ACTION_SLEEP_INACTIVITY_CHECK) {
            if (AutoTrackingStateHolder.state.value.isServiceRunning) {
                runCatching {
                    appContext.startService(Intent(appContext, ActivityTrackingService::class.java).apply {
                        this.action = ActivityTrackingService.ACTION_SLEEP_INACTIVITY_CHECK
                    })
                }
            }
            return
        }

        // Dismiss the prompt/review notification immediately on tap
        runCatching {
            appContext.getSystemService(NotificationManager::class.java)
                ?.cancel(ActivityTrackingService.PROMPT_NOTIFICATION_ID)
        }

        val sessionId = intent.getLongExtra(ActivityTrackingService.EXTRA_SESSION_ID, -1L)
        val rawType = intent.getStringExtra(ActivityTrackingService.EXTRA_ACTIVITY_TYPE)

        val serviceIntent = Intent(appContext, ActivityTrackingService::class.java).apply {
            this.action = action
            if (rawType != null) putExtra(ActivityTrackingService.EXTRA_ACTIVITY_TYPE, rawType)
            if (sessionId > 0L) putExtra(ActivityTrackingService.EXTRA_SESSION_ID, sessionId)
        }

        // Forward directly if foreground service is running
        if (AutoTrackingStateHolder.state.value.isServiceRunning) {
            val forwarded = runCatching {
                appContext.startService(serviceIntent)
                true
            }.getOrDefault(false)
            if (forwarded) return
        }

        // Resilient background fallback if the OS reclaimed the service
        when (action) {
            ActivityTrackingService.ACTION_CONFIRM_ACTIVE_SLEEP -> {
                AutoTrackingStateHolder.clearPrompt()
                runInBackground(appContext) { repo, canCloudSync, _ ->
                    repo.confirmActiveSession(ActivityType.SLEEPING, allowCloudSync = canCloudSync)
                }
            }

            ActivityTrackingService.ACTION_CLASSIFY_ACTIVE_MOVEMENT -> {
                AutoTrackingStateHolder.clearPrompt()
                val targetType = ActivityType.fromRaw(rawType).takeIf {
                    it != ActivityType.NONE && it != ActivityType.SLEEPING
                } ?: ActivityType.WALKING
                runInBackground(appContext) { repo, canCloudSync, _ ->
                    repo.confirmActiveSession(targetType, allowCloudSync = canCloudSync)
                }
            }

            ActivityTrackingService.ACTION_DISCARD_ACTIVE_SESSION -> {
                AutoTrackingStateHolder.clearPrompt()
                runInBackground(appContext) { repo, canCloudSync, _ ->
                    repo.discardActiveSession(allowCloudSync = canCloudSync)
                }
            }

            ActivityTrackingService.ACTION_REVIEW_CONFIRM_SESSION -> {
                AutoTrackingStateHolder.clearPrompt()
                val targetType = ActivityType.fromRaw(rawType)
                if (sessionId > 0L && targetType != ActivityType.NONE) {
                    runInBackground(appContext) { repo, canCloudSync, _ ->
                        repo.confirmOrReclassifySession(sessionId, targetType, allowCloudSync = canCloudSync)
                    }
                }
            }

            ActivityTrackingService.ACTION_REVIEW_DISCARD_SESSION -> {
                AutoTrackingStateHolder.clearPrompt()
                if (sessionId > 0L) {
                    runInBackground(appContext) { repo, canCloudSync, _ ->
                        repo.discardOrDeleteSession(sessionId, allowCloudSync = canCloudSync)
                    }
                }
            }

            ActivityTrackingService.ACTION_PAUSE_ACTIVITY -> {
                AutoTrackingStateHolder.clearPrompt()
                runInBackground(appContext) { repo, _, _ -> repo.pauseActivity() }
            }

            ActivityTrackingService.ACTION_CONTINUE_ACTIVITY -> {
                AutoTrackingStateHolder.clearPrompt()
                runInBackground(appContext) { repo, _, _ ->
                    repo.resumeActivity()
                    val active = IsabiCareDatabase.getInstance(appContext).activityDao().getAnyActiveSession()
                    val activeType = ActivityType.fromRaw(active?.activeType)
                    if (activeType != ActivityType.NONE && activeType != ActivityType.SLEEPING) {
                        ActivityTrackingService.start(appContext, activeType)
                    }
                }
            }

            ActivityTrackingService.ACTION_SILENCE_ALARM -> {
                AutoTrackingStateHolder.update { it.copy(isAlarmRinging = false) }
            }

            ActivityTrackingService.ACTION_END_ACTIVITY -> {
                AutoTrackingStateHolder.clearPrompt()
                runInBackground(appContext) { repo, canCloudSync, recordRoutes ->
                    repo.stopActivity(allowCloudSync = canCloudSync, recordGpsRoutes = recordRoutes)
                    val autoEnabled = PreferencesManager(appContext).autoActivityTrackingEnabled.first()
                    if (autoEnabled && ActivityTrackingService.hasLocationPermission(appContext)) {
                        ActivityTrackingService.startAutoMonitor(appContext)
                    }
                }
            }
        }
    }

    private fun runInBackground(
        appContext: Context,
        block: suspend (ActivityRepository, Boolean, Boolean) -> Unit
    ) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val prefs = PreferencesManager(appContext)
                val offline = prefs.manualOfflineMode.first()
                val cloudSync = prefs.cloudActivitySyncEnabled.first()
                val recordRoutes = prefs.recordGpsRoutesEnabled.first()
                val localDb = IsabiCareDatabase.getInstance(appContext)
                val firestore = FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
                val repo = ActivityRepository(
                    activityDao = localDb.activityDao(),
                    db = firestore,
                    pendingSyncDao = localDb.pendingSyncDao(),
                    isOnlineProvider = { isNetworkConnected(appContext) && !offline }
                )
                block(repo, !offline && cloudSync, recordRoutes)
            } catch (_: Exception) {
                // Keep receiver resilient against transient IO errors
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun isNetworkConnected(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val activeNetwork = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
}
