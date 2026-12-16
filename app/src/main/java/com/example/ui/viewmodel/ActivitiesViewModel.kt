package com.example.ui.viewmodel

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PreferencesManager
import com.example.data.remote.ActivityRepository
import com.example.data.remote.AiRepository
import com.example.data.remote.AuthRepository
import com.example.domain.model.ActivitySummary
import com.example.domain.model.ActivityType
import com.example.domain.model.DailyActivityLog
import com.example.domain.model.RecordedActivitySession
import com.example.domain.model.WeeklyAnalysisResult
import com.example.service.ActivityTrackingService
import com.example.service.AutoActivityEngine
import com.example.service.AutoTrackingLiveState
import com.example.service.AutoTrackingStateHolder
import com.example.util.NetworkMonitor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class ActivitiesUiState(
    val sleepElapsedSeconds: Long = 0L,
    val activeElapsedSeconds: Long = 0L,
    val autoTrackingEnabled: Boolean = false,
    val autoSleepDetectionEnabled: Boolean = true,
    val autoMovementDetectionEnabled: Boolean = true,
    val sleepAlarmDelaySeconds: Long = 60L,
    val stationaryAutoEndSeconds: Long = 120L,
    val sleepAlarmSoundEnabled: Boolean = true,
    val recordGpsRoutesEnabled: Boolean = true,
    val cloudActivitySyncEnabled: Boolean = true,
    val batterySaverTrackingEnabled: Boolean = true,
    val isSyncingSessions: Boolean = false,
    val isAnalyzing: Boolean = false,
    val analysisError: String? = null,
    val transientMessage: String? = null,
    val isOfflineMode: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class ActivitiesViewModel(
    private val activityRepository: ActivityRepository,
    private val aiRepository: AiRepository,
    private val authRepository: AuthRepository,
    private val preferencesManager: PreferencesManager? = null,
    private val networkMonitor: NetworkMonitor? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ActivitiesUiState(isOfflineMode = !(networkMonitor?.isCurrentlyConnected() ?: true))
    )
    val uiState: StateFlow<ActivitiesUiState> = _uiState.asStateFlow()

    val autoTrackingLive: StateFlow<AutoTrackingLiveState> = AutoTrackingStateHolder.state

    private val userKeyFlow = authRepository.authStateFlow()
        .map { it?.uid ?: "guest" }
        .distinctUntilChanged()

    val summary: StateFlow<ActivitySummary> = userKeyFlow
        .flatMapLatest { userKey -> activityRepository.observeLocalSummary(userKey) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ActivitySummary())

    val dailyLogs: StateFlow<List<DailyActivityLog>> = userKeyFlow
        .flatMapLatest { userKey -> activityRepository.observeLocalDailyLogs(userKey) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val recordedSessions: StateFlow<List<RecordedActivitySession>> = userKeyFlow
        .flatMapLatest { userKey -> activityRepository.observeRecordedSessions(userKey) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val unconfirmedSessions: StateFlow<List<RecordedActivitySession>> = userKeyFlow
        .flatMapLatest { userKey -> activityRepository.observeUnconfirmedSessions(userKey) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        viewModelScope.launch {
            val onlineFlow = networkMonitor?.isOnline ?: flowOf(true)
            val manualFlow = preferencesManager?.manualOfflineMode ?: flowOf(false)
            combine(onlineFlow, manualFlow) { online, manualOffline ->
                !online || manualOffline
            }.collect { offline ->
                _uiState.update { it.copy(isOfflineMode = offline) }
            }
        }
        viewModelScope.launch {
            (preferencesManager?.autoActivityTrackingEnabled ?: flowOf(false)).collect { enabled ->
                _uiState.update { it.copy(autoTrackingEnabled = enabled) }
            }
        }
        viewModelScope.launch {
            (preferencesManager?.autoSleepDetectionEnabled ?: flowOf(true)).collect { enabled ->
                _uiState.update { it.copy(autoSleepDetectionEnabled = enabled) }
            }
        }
        viewModelScope.launch {
            (preferencesManager?.autoMovementDetectionEnabled ?: flowOf(true)).collect { enabled ->
                _uiState.update { it.copy(autoMovementDetectionEnabled = enabled) }
            }
        }
        viewModelScope.launch {
            (preferencesManager?.sleepAlarmDelaySeconds ?: flowOf(60L)).collect { seconds ->
                _uiState.update { it.copy(sleepAlarmDelaySeconds = seconds) }
            }
        }
        viewModelScope.launch {
            (preferencesManager?.stationaryAutoEndSeconds ?: flowOf(120L)).collect { seconds ->
                _uiState.update { it.copy(stationaryAutoEndSeconds = seconds) }
            }
        }
        viewModelScope.launch {
            (preferencesManager?.sleepAlarmSoundEnabled ?: flowOf(true)).collect { soundEnabled ->
                _uiState.update { it.copy(sleepAlarmSoundEnabled = soundEnabled) }
            }
        }
        viewModelScope.launch {
            (preferencesManager?.recordGpsRoutesEnabled ?: flowOf(true)).collect { enabled ->
                _uiState.update { it.copy(recordGpsRoutesEnabled = enabled) }
            }
        }
        viewModelScope.launch {
            (preferencesManager?.cloudActivitySyncEnabled ?: flowOf(true)).collect { enabled ->
                _uiState.update { it.copy(cloudActivitySyncEnabled = enabled) }
            }
        }
        viewModelScope.launch {
            (preferencesManager?.batterySaverTrackingEnabled ?: flowOf(true)).collect { enabled ->
                _uiState.update { it.copy(batterySaverTrackingEnabled = enabled) }
            }
        }
        viewModelScope.launch {
            userKeyFlow.collect { userKey ->
                val manualOffline = preferencesManager?.manualOfflineMode?.first() ?: false
                val cloudSyncPref = preferencesManager?.cloudActivitySyncEnabled?.first() ?: true
                val connected = networkMonitor?.isCurrentlyConnected() ?: true
                if (userKey != "guest" && !manualOffline && connected && cloudSyncPref) {
                    activityRepository.syncPendingActivities(allowCloudSync = true)
                    activityRepository.syncDownFromFirestore(userKey, allowCloudSync = true)
                }
            }
        }
        viewModelScope.launch {
            while (isActive) {
                val active = summary.value
                val type = ActivityType.fromRaw(active.activeType)
                if (type != ActivityType.NONE && active.activeStartedAtMs > 0L) {
                    val secs = AutoActivityEngine.computeActiveDurationSeconds(
                        startedAtMs = active.activeStartedAtMs,
                        nowMs = System.currentTimeMillis(),
                        isPaused = active.isPaused,
                        pausedAtMs = active.pausedAtMs,
                        totalPausedMs = active.totalPausedMs
                    )
                    _uiState.update {
                        it.copy(
                            activeElapsedSeconds = secs,
                            sleepElapsedSeconds = if (type == ActivityType.SLEEPING) secs else 0L
                        )
                    }
                } else {
                    _uiState.update { it.copy(activeElapsedSeconds = 0L, sleepElapsedSeconds = 0L) }
                }
                delay(1000L)
            }
        }
    }

    private fun canSyncCloud(): Boolean =
        !_uiState.value.isOfflineMode && _uiState.value.cloudActivitySyncEnabled

    fun syncAutoMonitorOnLaunch(context: Context) {
        viewModelScope.launch {
            val enabled = preferencesManager?.autoActivityTrackingEnabled?.first() ?: false
            if (enabled) {
                val hasLoc = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                if (hasLoc) {
                    ActivityTrackingService.startAutoMonitor(context)
                }
            }
        }
    }

    fun setAutoTrackingEnabled(context: Context, enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager?.setAutoActivityTrackingEnabled(enabled)
            _uiState.update { it.copy(autoTrackingEnabled = enabled) }
            if (enabled) {
                val started = ActivityTrackingService.startAutoMonitor(context)
                if (started) {
                    _uiState.update {
                        it.copy(transientMessage = "Background auto-tracking enabled. Sleep and movement will record automatically.")
                    }
                } else {
                    preferencesManager?.setAutoActivityTrackingEnabled(false)
                    _uiState.update {
                        it.copy(
                            autoTrackingEnabled = false,
                            transientMessage = "Location permission is required for background automatic activity tracking."
                        )
                    }
                }
            } else {
                ActivityTrackingService.stopAutoMonitor(context)
                _uiState.update { it.copy(transientMessage = "Background auto-tracking turned off.") }
            }
        }
    }

    fun setAutoSleepDetectionEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager?.setAutoSleepDetectionEnabled(enabled)
            _uiState.update { it.copy(autoSleepDetectionEnabled = enabled) }
        }
    }

    fun setAutoMovementDetectionEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager?.setAutoMovementDetectionEnabled(enabled)
            _uiState.update { it.copy(autoMovementDetectionEnabled = enabled) }
        }
    }

    fun setSleepAlarmDelaySeconds(seconds: Long) {
        val clamped = seconds.coerceIn(30L, 3600L)
        viewModelScope.launch {
            preferencesManager?.setSleepAlarmDelaySeconds(clamped)
            _uiState.update { it.copy(sleepAlarmDelaySeconds = clamped) }
        }
    }

    fun setStationaryAutoEndSeconds(seconds: Long) {
        val clamped = seconds.coerceIn(30L, 900L)
        viewModelScope.launch {
            preferencesManager?.setStationaryAutoEndSeconds(clamped)
            _uiState.update { it.copy(stationaryAutoEndSeconds = clamped) }
        }
    }

    fun setSleepAlarmSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager?.setSleepAlarmSoundEnabled(enabled)
            _uiState.update { it.copy(sleepAlarmSoundEnabled = enabled) }
        }
    }

    fun setRecordGpsRoutesEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager?.setRecordGpsRoutesEnabled(enabled)
            _uiState.update {
                it.copy(
                    recordGpsRoutesEnabled = enabled,
                    transientMessage = if (enabled) {
                        "GPS route paths will be saved for movement sessions."
                    } else {
                        "GPS route paths disabled. Only distance and duration will be stored."
                    }
                )
            }
        }
    }

    fun setCloudActivitySyncEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager?.setCloudActivitySyncEnabled(enabled)
            _uiState.update { it.copy(cloudActivitySyncEnabled = enabled) }
            if (enabled && !_uiState.value.isOfflineMode) {
                activityRepository.syncPendingActivities(allowCloudSync = true)
            }
        }
    }

    fun setBatterySaverTrackingEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager?.setBatterySaverTrackingEnabled(enabled)
            _uiState.update { it.copy(batterySaverTrackingEnabled = enabled) }
        }
    }

    fun confirmActiveSleep(context: Context) {
        AutoTrackingStateHolder.clearPrompt()
        if (autoTrackingLive.value.isServiceRunning) {
            ActivityTrackingService.confirmActiveSleep(context)
        } else {
            viewModelScope.launch {
                activityRepository.confirmActiveSession(ActivityType.SLEEPING, allowCloudSync = canSyncCloud())
            }
        }
        _uiState.update { it.copy(transientMessage = "Sleep session confirmed.") }
    }

    fun classifyActiveMovement(context: Context, type: ActivityType) {
        AutoTrackingStateHolder.clearPrompt()
        if (autoTrackingLive.value.isServiceRunning) {
            ActivityTrackingService.classifyActiveMovement(context, type)
        } else {
            viewModelScope.launch {
                activityRepository.confirmActiveSession(type, allowCloudSync = canSyncCloud())
            }
        }
        _uiState.update { it.copy(transientMessage = "Confirmed as ${type.displayName}.") }
    }

    fun discardActiveSession(context: Context) {
        AutoTrackingStateHolder.clearPrompt()
        if (autoTrackingLive.value.isServiceRunning) {
            ActivityTrackingService.discardActiveSession(context)
        } else {
            viewModelScope.launch {
                activityRepository.discardActiveSession(allowCloudSync = canSyncCloud())
            }
        }
        _uiState.update { it.copy(transientMessage = "Auto-recorded session discarded.") }
    }

    fun keepRecordingUnconfirmed(context: Context) {
        ActivityTrackingService.silenceAlarm(context)
        _uiState.update { it.copy(transientMessage = "Keeping session saved as unconfirmed for later review.") }
    }

    fun dismissPromptSilently(context: Context) {
        ActivityTrackingService.silenceAlarm(context)
    }

    fun confirmOrReclassifySession(sessionId: Long, newType: ActivityType) {
        AutoTrackingStateHolder.clearPrompt()
        viewModelScope.launch {
            val res = activityRepository.confirmOrReclassifySession(
                sessionId = sessionId,
                newType = newType,
                allowCloudSync = canSyncCloud()
            )
            res.onSuccess {
                _uiState.update {
                    it.copy(transientMessage = "Session confirmed as ${newType.displayName} and added to totals.")
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(transientMessage = err.localizedMessage ?: "Could not update session.")
                }
            }
        }
    }

    fun discardRecordedSession(sessionId: Long) {
        AutoTrackingStateHolder.clearPrompt()
        viewModelScope.launch {
            activityRepository.discardOrDeleteSession(sessionId, allowCloudSync = canSyncCloud())
            _uiState.update { it.copy(transientMessage = "Session removed.") }
        }
    }

    fun clearStoredGpsRoutes() {
        viewModelScope.launch {
            val res = activityRepository.clearStoredGpsRoutes(allowCloudSync = canSyncCloud())
            val count = res.getOrDefault(0)
            _uiState.update {
                it.copy(
                    transientMessage = if (count > 0) {
                        "Cleared GPS route paths from $count session(s)."
                    } else {
                        "No stored GPS route paths to clear."
                    }
                )
            }
        }
    }

    fun clearUnconfirmedSessions() {
        viewModelScope.launch {
            val res = activityRepository.clearUnconfirmedSessions(allowCloudSync = canSyncCloud())
            val count = res.getOrDefault(0)
            _uiState.update {
                it.copy(
                    transientMessage = if (count > 0) {
                        "Removed $count unconfirmed session(s)."
                    } else {
                        "No unconfirmed sessions to clear."
                    }
                )
            }
        }
    }

    fun syncActivitiesNow() {
        if (_uiState.value.isSyncingSessions) return
        viewModelScope.launch {
            if (!canSyncCloud()) {
                _uiState.update {
                    it.copy(transientMessage = "Enable Cloud Activity Sync and go online to sync sessions.")
                }
                return@launch
            }
            _uiState.update { it.copy(isSyncingSessions = true) }
            try {
                val uid = userKeyFlow.first()
                val pushed = activityRepository.syncPendingActivities(allowCloudSync = true)
                if (uid != "guest") {
                    activityRepository.syncDownFromFirestore(uid, allowCloudSync = true)
                }
                _uiState.update {
                    it.copy(
                        transientMessage = if (pushed > 0) "Synced $pushed activity update(s)." else "Activity sessions are up to date."
                    )
                }
            } finally {
                _uiState.update { it.copy(isSyncingSessions = false) }
            }
        }
    }

    fun pauseActiveActivity(context: Context) {
        if (autoTrackingLive.value.isServiceRunning) {
            ActivityTrackingService.pauseActiveSession(context)
        } else {
            viewModelScope.launch { activityRepository.pauseActivity() }
        }
        _uiState.update { it.copy(transientMessage = "Activity paused.") }
    }

    fun continueActiveActivity(context: Context) {
        AutoTrackingStateHolder.clearPrompt()
        if (autoTrackingLive.value.isServiceRunning) {
            ActivityTrackingService.continueActiveSession(context)
        } else {
            viewModelScope.launch { activityRepository.resumeActivity() }
        }
        _uiState.update { it.copy(transientMessage = "Activity resumed.") }
    }

    fun endActiveActivity(context: Context) {
        AutoTrackingStateHolder.clearPrompt()
        viewModelScope.launch {
            val allowCloud = canSyncCloud()
            if (_uiState.value.autoTrackingEnabled && autoTrackingLive.value.isServiceRunning) {
                ActivityTrackingService.endActiveSession(context)
            } else {
                ActivityTrackingService.stop(context)
                activityRepository.stopActivity(
                    allowCloudSync = allowCloud,
                    recordGpsRoutes = _uiState.value.recordGpsRoutesEnabled
                )
            }
            _uiState.update { it.copy(transientMessage = "Activity saved.") }
        }
    }

    fun toggleActivity(context: Context, type: ActivityType) {
        viewModelScope.launch {
            val currentType = ActivityType.fromRaw(summary.value.activeType)
            val allowCloud = canSyncCloud()
            if (currentType == type) {
                if (_uiState.value.autoTrackingEnabled && autoTrackingLive.value.isServiceRunning) {
                    ActivityTrackingService.endActiveSession(context)
                } else {
                    ActivityTrackingService.stop(context)
                    activityRepository.stopActivity(
                        allowCloudSync = allowCloud,
                        recordGpsRoutes = _uiState.value.recordGpsRoutesEnabled
                    )
                }
            } else if (currentType == ActivityType.NONE) {
                activityRepository.startActivity(type, allowCloudSync = allowCloud)
                if (type != ActivityType.SLEEPING) {
                    ActivityTrackingService.start(context, type)
                } else if (autoTrackingLive.value.isServiceRunning) {
                    ActivityTrackingService.notifyStateChanged(context)
                }
            } else {
                _uiState.update {
                    it.copy(transientMessage = "Stop ${currentType.displayName} before starting ${type.displayName}.")
                }
            }
        }
    }

    fun showMessage(message: String) {
        _uiState.update { it.copy(transientMessage = message) }
    }

    fun resetAll(context: Context) {
        viewModelScope.launch {
            val ok = activityRepository.resetAllActivityData(allowCloudSync = canSyncCloud())
            if (!ok) {
                _uiState.update { it.copy(transientMessage = "Stop the active activity before resetting.") }
            } else {
                if (!_uiState.value.autoTrackingEnabled) {
                    ActivityTrackingService.stop(context)
                }
                _uiState.update { it.copy(transientMessage = "All activity data reset.") }
            }
        }
    }

    fun analyzeWeeklyActivity() {
        if (_uiState.value.isAnalyzing) return
        viewModelScope.launch {
            val manualOffline = preferencesManager?.manualOfflineMode?.first() ?: false
            val isConnected = networkMonitor?.isCurrentlyConnected() ?: true
            if (manualOffline || !isConnected) {
                _uiState.update {
                    it.copy(
                        isOfflineMode = true,
                        analysisError = "Offline Mode active: your workout and sleep totals are saved on-device. Connect to the internet to generate AI insights."
                    )
                }
                return@launch
            }

            _uiState.update { it.copy(isAnalyzing = true, analysisError = null) }
            try {
                val result = aiRepository.analyzeWeeklyActivity(dailyLogs.value)
                result.onSuccess { analysis: WeeklyAnalysisResult ->
                    activityRepository.saveAiAnalysis(
                        analysis.summary,
                        analysis.tip,
                        allowCloudSync = canSyncCloud()
                    )
                }.onFailure { err ->
                    _uiState.update {
                        it.copy(analysisError = err.localizedMessage ?: "Failed to analyze activity.")
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _uiState.update { it.copy(isAnalyzing = false) }
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(transientMessage = null, analysisError = null) }
    }
}
