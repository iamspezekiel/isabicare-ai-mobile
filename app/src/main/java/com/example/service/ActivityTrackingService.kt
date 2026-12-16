package com.example.service

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.IsabiCareDatabase
import com.example.data.local.PreferencesManager
import com.example.data.remote.ActivityRepository
import com.example.domain.model.ActivityConfirmationStatus
import com.example.domain.model.ActivityType
import com.example.domain.model.RoutePoint
import com.example.util.GeoUtils
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.ArrayDeque
import java.util.Calendar

class ActivityTrackingService : Service(), SensorEventListener {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var repository: ActivityRepository
    private lateinit var preferencesManager: PreferencesManager
    private var sensorManager: SensorManager? = null

    private var supervisorJob: Job? = null
    private var alarmAutoStopJob: Job? = null
    private var activeRingtone: Ringtone? = null
    private var activeVibrator: Vibrator? = null
    private val sleepChimePlayer = SleepChimePlayer()
    private var alarmWakeLock: PowerManager.WakeLock? = null
    private val wakeLockMutex = Any()

    private var activeLocationProfile: LocationPowerProfile = LocationPowerProfile.NONE
    private var isLocationRegistered = false

    @Volatile private var isPhoneInSleepMode = false
    @Volatile private var isAutoMonitorEnabled = false
    @Volatile private var autoSleepDetectionEnabled = true
    @Volatile private var autoMovementDetectionEnabled = true
    @Volatile private var recordGpsRoutesEnabled = true
    @Volatile private var cloudActivitySyncEnabled = true
    @Volatile private var batterySaverTrackingEnabled = true
    @Volatile private var isManualOfflineMode = false
    @Volatile private var sleepInactivityThresholdMs: Long = AutoActivityEngine.SLEEP_INACTIVITY_THRESHOLD_MS
    @Volatile private var stationaryAutoEndMs: Long = AutoActivityEngine.DEFAULT_STATIONARY_END_MS
    @Volatile private var sleepAlarmSoundEnabled: Boolean = true
    @Volatile private var isStepSensorRegistered = false
    private var hasLoadedInitialSleepDelay = false
    private var lastSyncMs = 0L
    private var lastNotifUpdateMs = 0L

    // In-memory mirrors for zero-race supervisor checks
    private val sessionTransitionMutex = Mutex()
    @Volatile private var sessionStartGraceUntilMs: Long = 0L
    @Volatile private var cachedActiveType: ActivityType = ActivityType.NONE
    @Volatile private var cachedIsPaused: Boolean = false
    @Volatile private var cachedAutoDetected: Boolean = false
    @Volatile private var cachedStartedAtMs: Long = 0L
    @Volatile private var stepsHydratedForStartedAtMs: Long = 0L
    @Volatile private var lastActiveLat: Double? = null
    @Volatile private var lastActiveLng: Double? = null

    // Motion, inactivity, sleep wake-up & ambient sensor telemetry
    @Volatile private var lastInteractionOrMotionMs: Long = 0L
    @Volatile private var lastSignificantMovementMs: Long = 0L
    @Volatile private var sleepRejectCooldownUntilMs: Long = 0L
    @Volatile private var activityDismissCooldownUntilMs: Long = 0L
    @Volatile private var wakeMotionStartedMs: Long = 0L
    @Volatile private var sleepWakeSteps: Int = 0
    @Volatile private var latestAmbientLux: Float? = null
    @Volatile private var isProximityNear: Boolean = false
    @Volatile private var latestAccelDelta: Float = 0f
    @Volatile private var sessionSteps: Int = 0
    @Volatile private var currentSpeedMps: Double = 0.0

    private val sensorLock = Any()
    private val recentAccelDeltas = ArrayDeque<Float>(24)
    private val recentStepTimestamps = ArrayDeque<Long>(60)

    // Idle displacement anchor
    private var monitorAnchorLat: Double? = null
    private var monitorAnchorLng: Double? = null
    private var monitorAnchorMs: Long = 0L
    private var lastLocationFixMs: Long = 0L

    private val screenInteractionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            val now = System.currentTimeMillis()
            when (action) {
                Intent.ACTION_SCREEN_OFF -> {
                    isPhoneInSleepMode = true
                    if (lastInteractionOrMotionMs <= 0L) lastInteractionOrMotionMs = now
                    AutoTrackingStateHolder.update { it.copy(isPhoneInSleepMode = true) }
                    if (isAutoMonitorEnabled && autoSleepDetectionEnabled && cachedActiveType == ActivityType.NONE) {
                        scheduleSleepInactivityAlarm()
                        refreshLocationProfile()
                        updateMonitorNotification()
                    }
                }
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                    isPhoneInSleepMode = false
                    if (cachedActiveType == ActivityType.NONE) {
                        lastInteractionOrMotionMs = now
                    }
                    cancelSleepInactivityAlarm()
                    AutoTrackingStateHolder.update { it.copy(isPhoneInSleepMode = false) }
                    if (isAutoMonitorEnabled && cachedActiveType == ActivityType.NONE) {
                        refreshLocationProfile()
                        updateMonitorNotification()
                    }
                }
            }
        }
    }

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val loc = result.lastLocation ?: return
            if (loc.hasAccuracy() && loc.accuracy > 65f) return

            serviceScope.launch {
                val now = System.currentTimeMillis()
                val dao = IsabiCareDatabase.getInstance(applicationContext).activityDao()
                val current = dao.getAnyActiveSession()
                val activeType = ActivityType.fromRaw(current?.activeType)
                cachedActiveType = activeType
                cachedIsPaused = current?.isPaused == true
                cachedAutoDetected = current?.autoDetected == true
                cachedStartedAtMs = current?.startedAtMs ?: 0L

                if (activeType == ActivityType.NONE) {
                    handleMonitorLocation(
                        lat = loc.latitude,
                        lng = loc.longitude,
                        gpsSpeedMps = if (loc.hasSpeed()) loc.speed.toDouble() else 0.0,
                        nowMs = now
                    )
                    return@launch
                }

                if (activeType == ActivityType.SLEEPING || current == null) {
                    applyLocationProfile(LocationPowerProfile.NONE)
                    return@launch
                }

                if (current.startedAtMs > 0L && stepsHydratedForStartedAtMs != current.startedAtMs) {
                    sessionSteps = maxOf(sessionSteps, current.stepCount)
                    stepsHydratedForStartedAtMs = current.startedAtMs
                }

                if (current.isPaused) {
                    currentSpeedMps = 0.0
                    return@launch
                }

                val dtSec = if (lastLocationFixMs > 0L) {
                    ((now - lastLocationFixMs) / 1000.0).coerceAtLeast(1.0)
                } else 3.0
                lastLocationFixMs = now

                val prevLat = lastActiveLat ?: current.lastLat
                val prevLng = lastActiveLng ?: current.lastLng
                val rawDistMiles = if (prevLat != null && prevLng != null) {
                    GeoUtils.haversineMiles(prevLat, prevLng, loc.latitude, loc.longitude)
                } else 0.0
                val validDistMiles = if (rawDistMiles in 0.002..0.5) rawDistMiles else 0.0
                val distMeters = validDistMiles * 1609.344

                lastActiveLat = loc.latitude
                lastActiveLng = loc.longitude

                val speedMps = when {
                    loc.hasSpeed() && loc.speed >= 0.3f && loc.speed <= 30f -> loc.speed.toDouble()
                    validDistMiles > 0.0 -> (distMeters / dtSec).coerceIn(0.0, 30.0)
                    else -> 0.0
                }
                currentSpeedMps = speedMps

                if (distMeters >= AutoActivityEngine.SIGNIFICANT_MOVEMENT_METERS || speedMps >= 0.7) {
                    lastSignificantMovementMs = now
                    lastInteractionOrMotionMs = now
                }

                val routeJson = if (recordGpsRoutesEnabled) {
                    val existingRoute = AutoActivityEngine.parseRoutePoints(current.routePointsJson)
                    val shouldAddPoint = existingRoute.isEmpty() || distMeters >= 4.0
                    val updatedRoute = if (shouldAddPoint) {
                        AutoActivityEngine.appendRoutePoint(
                            existingRoute,
                            RoutePoint(lat = loc.latitude, lng = loc.longitude, timestampMs = now, speedMps = speedMps)
                        )
                    } else existingRoute
                    AutoActivityEngine.serializeRoutePoints(updatedRoute)
                } else {
                    "[]"
                }

                val avgMovement = computeAverageAccelDelta().toDouble()
                val updated = current.copy(
                    sessionDistanceMiles = current.sessionDistanceMiles + validDistMiles,
                    lastLat = if (recordGpsRoutesEnabled) loc.latitude else null,
                    lastLng = if (recordGpsRoutesEnabled) loc.longitude else null,
                    currentSpeedMps = speedMps,
                    maxSpeedMps = maxOf(current.maxSpeedMps, speedMps),
                    stepCount = maxOf(current.stepCount, sessionSteps),
                    movementScore = avgMovement,
                    routePointsJson = routeJson
                )
                dao.upsertActiveState(updated)
                ActivityNotificationBuilder.notifySafely(
                    this@ActivityTrackingService,
                    ActivityNotificationBuilder.NOTIFICATION_ID,
                    ActivityNotificationBuilder.buildActiveSessionNotification(this@ActivityTrackingService, updated)
                )

                if (now - lastSyncMs >= 20_000L) {
                    lastSyncMs = now
                    repository.syncToFirestoreIfSignedIn(
                        state = updated,
                        todayLog = null,
                        allowCloudSync = canSyncCloud()
                    )
                }
            }
        }
    }

    private suspend fun handleMonitorLocation(lat: Double, lng: Double, gpsSpeedMps: Double, nowMs: Long) {
        if (!isAutoMonitorEnabled || !autoMovementDetectionEnabled) return
        val anchorLat = monitorAnchorLat
        val anchorLng = monitorAnchorLng
        if (anchorLat == null || anchorLng == null) {
            monitorAnchorLat = lat
            monitorAnchorLng = lng
            monitorAnchorMs = nowMs
            return
        }

        val displacementMeters = GeoUtils.haversineKm(anchorLat, anchorLng, lat, lng) * 1000.0
        AutoTrackingStateHolder.update {
            it.copy(
                detectedDisplacementMeters = displacementMeters,
                currentSpeedKmh = gpsSpeedMps * 3.6
            )
        }

        val elapsedSec = ((nowMs - monitorAnchorMs) / 1000.0).coerceAtLeast(1.0)
        if (displacementMeters > 1500.0 && elapsedSec < 20.0) {
            monitorAnchorLat = lat
            monitorAnchorLng = lng
            monitorAnchorMs = nowMs
            return
        }

        val estimatedSpeedMps = if (gpsSpeedMps >= 0.5) gpsSpeedMps else (displacementMeters / elapsedSec)
        val assessment = AutoActivityEngine.evaluateMovementDetection(
            displacementMeters = displacementMeters,
            speedMps = estimatedSpeedMps,
            avgAccelDelta = computeAverageAccelDelta(),
            stepsPerMinute = computeStepsPerMinute(nowMs),
            nowMs = nowMs,
            dismissCooldownUntilMs = activityDismissCooldownUntilMs,
            activeType = cachedActiveType
        )

        if (assessment.shouldStartMovement) {
            lastInteractionOrMotionMs = nowMs
            val seedPoints = if (recordGpsRoutesEnabled) {
                listOf(
                    RoutePoint(anchorLat, anchorLng, monitorAnchorMs, estimatedSpeedMps),
                    RoutePoint(lat, lng, nowMs, estimatedSpeedMps)
                )
            } else emptyList()
            lastActiveLat = lat
            lastActiveLng = lng
            monitorAnchorLat = null
            monitorAnchorLng = null
            beginImmediateMovementRecording(
                assessment = assessment,
                displacementMeters = displacementMeters,
                speedMps = estimatedSpeedMps,
                initialRoutePoints = seedPoints,
                startedAtMs = monitorAnchorMs.takeIf { it in 1L..nowMs } ?: nowMs
            )
        } else if (elapsedSec > 90.0 && displacementMeters < 10.0) {
            monitorAnchorLat = lat
            monitorAnchorLng = lng
            monitorAnchorMs = nowMs
        }
    }

    override fun onCreate() {
        super.onCreate()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        preferencesManager = PreferencesManager(applicationContext)
        val db = FirebaseFirestore.getInstance(getString(R.string.firestore_database_id))
        val localDb = IsabiCareDatabase.getInstance(this)
        repository = ActivityRepository(
            activityDao = localDb.activityDao(),
            db = db,
            pendingSyncDao = localDb.pendingSyncDao(),
            isOnlineProvider = { isNetworkConnected() && !isManualOfflineMode }
        )
        val now = System.currentTimeMillis()
        lastInteractionOrMotionMs = now
        lastSignificantMovementMs = now
        isPhoneInSleepMode = isDeviceInSleepMode()
        AutoTrackingStateHolder.update { it.copy(isPhoneInSleepMode = isPhoneInSleepMode) }

        observePreferences()
        ActivityNotificationBuilder.ensureChannels(this)
        registerScreenReceiver()
        registerSensors()
        startSupervisorLoop()
    }

    private fun observePreferences() {
        serviceScope.launch {
            preferencesManager.autoActivityTrackingEnabled.collect { enabled ->
                isAutoMonitorEnabled = enabled
                if (!enabled) {
                    cancelSleepInactivityAlarm()
                } else if (isPhoneInSleepMode && autoSleepDetectionEnabled && cachedActiveType == ActivityType.NONE) {
                    scheduleSleepInactivityAlarm()
                }
            }
        }
        serviceScope.launch {
            preferencesManager.autoSleepDetectionEnabled.collect { enabled ->
                autoSleepDetectionEnabled = enabled
                if (!enabled) cancelSleepInactivityAlarm()
            }
        }
        serviceScope.launch {
            preferencesManager.autoMovementDetectionEnabled.collect { autoMovementDetectionEnabled = it }
        }
        serviceScope.launch {
            preferencesManager.recordGpsRoutesEnabled.collect { recordGpsRoutesEnabled = it }
        }
        serviceScope.launch {
            preferencesManager.cloudActivitySyncEnabled.collect { cloudActivitySyncEnabled = it }
        }
        serviceScope.launch {
            preferencesManager.batterySaverTrackingEnabled.collect { enabled ->
                batterySaverTrackingEnabled = enabled
                AutoTrackingStateHolder.update { it.copy(batterySaverEnabled = enabled) }
                refreshLocationProfile()
            }
        }
        serviceScope.launch {
            preferencesManager.manualOfflineMode.collect { isManualOfflineMode = it }
        }
        serviceScope.launch {
            preferencesManager.sleepAlarmDelaySeconds.collect { seconds ->
                val clamped = seconds.coerceIn(30L, 3600L)
                val newThresholdMs = clamped * 1000L
                val changedByUser = hasLoadedInitialSleepDelay && newThresholdMs != sleepInactivityThresholdMs
                sleepInactivityThresholdMs = newThresholdMs
                hasLoadedInitialSleepDelay = true
                if (changedByUser) {
                    lastInteractionOrMotionMs = System.currentTimeMillis()
                    sleepRejectCooldownUntilMs = 0L
                    if (isPhoneInSleepMode && isAutoMonitorEnabled && autoSleepDetectionEnabled && cachedActiveType == ActivityType.NONE) {
                        scheduleSleepInactivityAlarm()
                    }
                }
                AutoTrackingStateHolder.update {
                    it.copy(
                        sleepThresholdSeconds = clamped,
                        inactiveSeconds = if (changedByUser) 0L else it.inactiveSeconds
                    )
                }
            }
        }
        serviceScope.launch {
            preferencesManager.stationaryAutoEndSeconds.collect { seconds ->
                val clamped = seconds.coerceIn(30L, 900L)
                stationaryAutoEndMs = clamped * 1000L
                AutoTrackingStateHolder.update { it.copy(stationaryEndThresholdSeconds = clamped) }
            }
        }
        serviceScope.launch {
            preferencesManager.sleepAlarmSoundEnabled.collect { sleepAlarmSoundEnabled = it }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureStepSensorRegistered()
        when (intent?.action) {
            ACTION_SLEEP_INACTIVITY_CHECK -> {
                isPhoneInSleepMode = isDeviceInSleepMode()
                AutoTrackingStateHolder.update { it.copy(isPhoneInSleepMode = isPhoneInSleepMode) }
                acquireAlarmWakeLock(20_000L)
                serviceScope.launch {
                    evaluateAndStartSleepIfNeeded(System.currentTimeMillis())
                }
                return START_STICKY
            }

            ACTION_SYNC_ACTIVE_STATE -> {
                lastInteractionOrMotionMs = System.currentTimeMillis()
                serviceScope.launch {
                    val active = IsabiCareDatabase.getInstance(applicationContext).activityDao().getAnyActiveSession()
                    val activeType = ActivityType.fromRaw(active?.activeType)
                    cachedActiveType = activeType
                    cachedIsPaused = active?.isPaused == true
                    cachedAutoDetected = active?.autoDetected == true
                    cachedStartedAtMs = active?.startedAtMs ?: 0L
                    refreshLocationProfile()
                    when (activeType) {
                        ActivityType.NONE -> {
                            if (isAutoMonitorEnabled) {
                                updateMonitorNotification()
                                if (isPhoneInSleepMode && autoSleepDetectionEnabled) scheduleSleepInactivityAlarm()
                            }
                        }
                        else -> {
                            cancelSleepInactivityAlarm()
                            if (active != null) {
                                ActivityNotificationBuilder.notifySafely(
                                    this@ActivityTrackingService,
                                    ActivityNotificationBuilder.NOTIFICATION_ID,
                                    ActivityNotificationBuilder.buildActiveSessionNotification(this@ActivityTrackingService, active)
                                )
                            }
                        }
                    }
                }
                return START_STICKY
            }

            ACTION_STOP_MONITOR -> {
                cancelSleepInactivityAlarm()
                stopAlarmFeedback()
                ActivityNotificationBuilder.cancelPromptNotification(this)
                isAutoMonitorEnabled = false
                AutoTrackingStateHolder.update {
                    it.copy(isAutoMonitorActive = false, activePrompt = null, isAlarmRinging = false)
                }
                serviceScope.launch {
                    val active = IsabiCareDatabase.getInstance(applicationContext).activityDao().getAnyActiveSession()
                    val activeType = ActivityType.fromRaw(active?.activeType)
                    cachedActiveType = activeType
                    cachedIsPaused = active?.isPaused == true
                    if (activeType == ActivityType.NONE || activeType == ActivityType.SLEEPING) {
                        applyLocationProfile(LocationPowerProfile.NONE)
                        AutoTrackingStateHolder.reset()
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    } else if (active != null) {
                        ActivityNotificationBuilder.notifySafely(
                            this@ActivityTrackingService,
                            ActivityNotificationBuilder.NOTIFICATION_ID,
                            ActivityNotificationBuilder.buildActiveSessionNotification(this@ActivityTrackingService, active)
                        )
                    }
                }
                return START_NOT_STICKY
            }

            ACTION_SILENCE_ALARM -> {
                stopAlarmFeedback()
                AutoTrackingStateHolder.clearPrompt()
                return START_STICKY
            }

            ACTION_CONFIRM_ACTIVE_SLEEP -> {
                stopAlarmFeedback()
                ActivityNotificationBuilder.cancelPromptNotification(this)
                AutoTrackingStateHolder.clearPrompt()
                serviceScope.launch {
                    repository.confirmActiveSession(ActivityType.SLEEPING, allowCloudSync = canSyncCloud())
                    val active = IsabiCareDatabase.getInstance(applicationContext).activityDao().getAnyActiveSession()
                    if (active != null) {
                        ActivityNotificationBuilder.notifySafely(
                            this@ActivityTrackingService,
                            ActivityNotificationBuilder.NOTIFICATION_ID,
                            ActivityNotificationBuilder.buildActiveSessionNotification(this@ActivityTrackingService, active)
                        )
                    }
                }
                return START_STICKY
            }

            ACTION_CLASSIFY_ACTIVE_MOVEMENT -> {
                stopAlarmFeedback()
                ActivityNotificationBuilder.cancelPromptNotification(this)
                AutoTrackingStateHolder.clearPrompt()
                val rawType = ActivityType.fromRaw(intent.getStringExtra(EXTRA_ACTIVITY_TYPE))
                val targetType = if (rawType == ActivityType.NONE || rawType == ActivityType.SLEEPING) {
                    ActivityType.WALKING
                } else rawType
                cachedActiveType = targetType
                serviceScope.launch {
                    repository.confirmActiveSession(targetType, allowCloudSync = canSyncCloud())
                    val active = IsabiCareDatabase.getInstance(applicationContext).activityDao().getAnyActiveSession()
                    if (active != null) {
                        ActivityNotificationBuilder.notifySafely(
                            this@ActivityTrackingService,
                            ActivityNotificationBuilder.NOTIFICATION_ID,
                            ActivityNotificationBuilder.buildActiveSessionNotification(this@ActivityTrackingService, active)
                        )
                    }
                }
                return START_STICKY
            }

            ACTION_DISCARD_ACTIVE_SESSION -> {
                stopAlarmFeedback()
                ActivityNotificationBuilder.cancelPromptNotification(this)
                AutoTrackingStateHolder.clearPrompt()
                val now = System.currentTimeMillis()
                val wasSleep = cachedActiveType == ActivityType.SLEEPING
                if (wasSleep) {
                    sleepRejectCooldownUntilMs = now + AutoActivityEngine.SLEEP_REJECT_COOLDOWN_MS
                } else {
                    activityDismissCooldownUntilMs = now + AutoActivityEngine.ACTIVITY_DISMISS_COOLDOWN_MS
                }
                resetInMemorySessionState(now)
                serviceScope.launch {
                    repository.discardActiveSession(allowCloudSync = canSyncCloud())
                    restoreMonitorOrStop()
                }
                return START_STICKY
            }

            ACTION_REVIEW_CONFIRM_SESSION -> {
                stopAlarmFeedback()
                ActivityNotificationBuilder.cancelPromptNotification(this)
                AutoTrackingStateHolder.clearPrompt()
                val sessionId = intent.getLongExtra(EXTRA_SESSION_ID, -1L)
                val targetType = ActivityType.fromRaw(intent.getStringExtra(EXTRA_ACTIVITY_TYPE))
                if (sessionId > 0L && targetType != ActivityType.NONE) {
                    serviceScope.launch {
                        repository.confirmOrReclassifySession(sessionId, targetType, allowCloudSync = canSyncCloud())
                    }
                }
                return START_STICKY
            }

            ACTION_REVIEW_DISCARD_SESSION -> {
                stopAlarmFeedback()
                ActivityNotificationBuilder.cancelPromptNotification(this)
                AutoTrackingStateHolder.clearPrompt()
                val sessionId = intent.getLongExtra(EXTRA_SESSION_ID, -1L)
                if (sessionId > 0L) {
                    serviceScope.launch {
                        repository.discardOrDeleteSession(sessionId, allowCloudSync = canSyncCloud())
                    }
                }
                return START_STICKY
            }

            ACTION_PAUSE_ACTIVITY -> {
                stopAlarmFeedback()
                ActivityNotificationBuilder.cancelPromptNotification(this)
                AutoTrackingStateHolder.clearPrompt()
                if (cachedActiveType == ActivityType.SLEEPING) return START_STICKY
                cachedIsPaused = true
                currentSpeedMps = 0.0
                refreshLocationProfile()
                serviceScope.launch {
                    repository.pauseActivity()
                    val active = IsabiCareDatabase.getInstance(applicationContext).activityDao().getAnyActiveSession()
                    if (active != null) {
                        ActivityNotificationBuilder.notifySafely(
                            this@ActivityTrackingService,
                            ActivityNotificationBuilder.NOTIFICATION_ID,
                            ActivityNotificationBuilder.buildActiveSessionNotification(this@ActivityTrackingService, active)
                        )
                    }
                }
                return START_STICKY
            }

            ACTION_CONTINUE_ACTIVITY -> {
                stopAlarmFeedback()
                ActivityNotificationBuilder.cancelPromptNotification(this)
                AutoTrackingStateHolder.clearPrompt()
                val now = System.currentTimeMillis()
                lastSignificantMovementMs = now
                lastInteractionOrMotionMs = now
                lastLocationFixMs = 0L
                lastActiveLat = null
                lastActiveLng = null
                cachedIsPaused = false
                serviceScope.launch {
                    repository.resumeActivity()
                    val active = IsabiCareDatabase.getInstance(applicationContext).activityDao().getAnyActiveSession()
                    cachedActiveType = ActivityType.fromRaw(active?.activeType)
                    cachedIsPaused = active?.isPaused == true
                    refreshLocationProfile()
                    if (active != null && cachedActiveType != ActivityType.NONE) {
                        ActivityNotificationBuilder.notifySafely(
                            this@ActivityTrackingService,
                            ActivityNotificationBuilder.NOTIFICATION_ID,
                            ActivityNotificationBuilder.buildActiveSessionNotification(this@ActivityTrackingService, active)
                        )
                    }
                }
                return START_STICKY
            }

            ACTION_END_ACTIVITY -> {
                stopAlarmFeedback()
                ActivityNotificationBuilder.cancelPromptNotification(this)
                AutoTrackingStateHolder.clearPrompt()
                val now = System.currentTimeMillis()
                resetInMemorySessionState(now)
                serviceScope.launch {
                    repository.stopActivity(
                        allowCloudSync = canSyncCloud(),
                        recordGpsRoutes = recordGpsRoutesEnabled
                    )
                    restoreMonitorOrStop()
                }
                return START_STICKY
            }

            ACTION_START_AUTO_MONITOR -> {
                if (!hasLocationPermission()) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                isAutoMonitorEnabled = true
                val now = System.currentTimeMillis()
                lastInteractionOrMotionMs = now
                lastSignificantMovementMs = now
                if (!promoteToForeground("IsabiCare Auto-Tracking", "Monitoring sleep & movement automatically")) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                AutoTrackingStateHolder.update { it.copy(isServiceRunning = true, isAutoMonitorActive = true) }
                serviceScope.launch {
                    hydrateFromRoomAndConfigure()
                }
                return START_STICKY
            }
        }

        // Default: manual workout start OR sticky OS restart
        if (!hasLocationPermission()) {
            stopSelf()
            return START_NOT_STICKY
        }
        val explicitType = intent?.getStringExtra(EXTRA_ACTIVITY_TYPE)?.let { ActivityType.fromRaw(it) }
        val initTitle = if (explicitType != null && explicitType != ActivityType.NONE && explicitType != ActivityType.SLEEPING) {
            "Recording ${explicitType.displayName}"
        } else "IsabiCare Activity Tracking"
        if (!promoteToForeground(initTitle, "Restoring background tracking...")) {
            stopSelf()
            return START_NOT_STICKY
        }
        serviceScope.launch {
            hydrateFromRoomAndConfigure(explicitType)
        }
        return START_STICKY
    }

    private suspend fun hydrateFromRoomAndConfigure(explicitType: ActivityType? = null) {
        val autoEnabled = preferencesManager.autoActivityTrackingEnabled.first()
        isAutoMonitorEnabled = autoEnabled
        val active = IsabiCareDatabase.getInstance(applicationContext).activityDao().getAnyActiveSession()
        val resolvedType = explicitType?.takeIf { it != ActivityType.NONE }
            ?: ActivityType.fromRaw(active?.activeType)

        cachedActiveType = resolvedType
        cachedIsPaused = active?.isPaused == true
        cachedAutoDetected = active?.autoDetected == true
        cachedStartedAtMs = active?.startedAtMs ?: 0L

        if (resolvedType == ActivityType.NONE) {
            if (autoEnabled) {
                AutoTrackingStateHolder.update { it.copy(isServiceRunning = true, isAutoMonitorActive = true) }
                refreshLocationProfile()
                updateMonitorNotification()
                if (isPhoneInSleepMode && autoSleepDetectionEnabled) scheduleSleepInactivityAlarm()
            } else {
                applyLocationProfile(LocationPowerProfile.NONE)
                AutoTrackingStateHolder.reset()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
            return
        }

        val now = System.currentTimeMillis()
        lastSignificantMovementMs = now
        lastInteractionOrMotionMs = now
        lastLocationFixMs = 0L
        if (active != null && active.startedAtMs > 0L && stepsHydratedForStartedAtMs != active.startedAtMs) {
            sessionSteps = active.stepCount
            stepsHydratedForStartedAtMs = active.startedAtMs
        }
        AutoTrackingStateHolder.update { it.copy(isServiceRunning = true, isAutoMonitorActive = autoEnabled) }
        refreshLocationProfile()
        if (active != null) {
            ActivityNotificationBuilder.notifySafely(
                this,
                ActivityNotificationBuilder.NOTIFICATION_ID,
                ActivityNotificationBuilder.buildActiveSessionNotification(this, active)
            )
        }
    }

    private fun startSupervisorLoop() {
        supervisorJob?.cancel()
        supervisorJob = serviceScope.launch {
            while (isActive) {
                delay(1_000L)
                val now = System.currentTimeMillis()
                val dao = IsabiCareDatabase.getInstance(applicationContext).activityDao()
                val current = dao.getAnyActiveSession()
                val dbType = ActivityType.fromRaw(current?.activeType)
                val activeType = if (dbType == ActivityType.NONE && cachedActiveType != ActivityType.NONE && now < sessionStartGraceUntilMs) {
                    cachedActiveType
                } else {
                    cachedActiveType = dbType
                    dbType
                }
                cachedIsPaused = current?.isPaused == true
                cachedAutoDetected = current?.autoDetected == true
                cachedStartedAtMs = current?.startedAtMs ?: 0L

                val inactiveSec = if (lastInteractionOrMotionMs > 0L) ((now - lastInteractionOrMotionMs) / 1000L).coerceAtLeast(0L) else 0L
                val stillnessSec = if (lastSignificantMovementMs > 0L && activeType != ActivityType.NONE && activeType != ActivityType.SLEEPING) {
                    ((now - lastSignificantMovementMs) / 1000L).coerceAtLeast(0L)
                } else 0L

                val sleepModeNow = isDeviceInSleepMode()
                isPhoneInSleepMode = sleepModeNow
                AutoTrackingStateHolder.update {
                    it.copy(
                        isServiceRunning = true,
                        isAutoMonitorActive = isAutoMonitorEnabled,
                        inactiveSeconds = if (activeType == ActivityType.NONE) inactiveSec else 0L,
                        sleepThresholdSeconds = sleepInactivityThresholdMs / 1000L,
                        stillnessSeconds = stillnessSec,
                        stationaryEndThresholdSeconds = stationaryAutoEndMs / 1000L,
                        currentSpeedKmh = currentSpeedMps * 3.6,
                        liveMovementIntensity = latestAccelDelta,
                        liveStepCount = sessionSteps,
                        ambientLux = latestAmbientLux,
                        isProximityNear = isProximityNear,
                        batterySaverEnabled = batterySaverTrackingEnabled,
                        locationProfile = activeLocationProfile,
                        activeConfirmationStatus = ActivityConfirmationStatus.fromRaw(current?.confirmationStatus),
                        activeSignalSummary = current?.signalSummary.orEmpty(),
                        isPhoneInSleepMode = sleepModeNow
                    )
                }

                // 1. Immediate Automatic Sleep Recording on Inactivity + Sensor Signals
                if (isAutoMonitorEnabled && autoSleepDetectionEnabled && activeType == ActivityType.NONE) {
                    evaluateAndStartSleepIfNeeded(now)
                }

                // 2. Immediate Automatic Movement Recording via Cadence (even indoors / before GPS fix)
                if (isAutoMonitorEnabled && autoMovementDetectionEnabled && activeType == ActivityType.NONE) {
                    val spm = computeStepsPerMinute(now)
                    val avgAccel = computeAverageAccelDelta()
                    val assessment = AutoActivityEngine.evaluateMovementDetection(
                        displacementMeters = 0.0,
                        speedMps = 0.0,
                        avgAccelDelta = avgAccel,
                        stepsPerMinute = spm,
                        nowMs = now,
                        dismissCooldownUntilMs = activityDismissCooldownUntilMs,
                        activeType = activeType
                    )
                    if (assessment.shouldStartMovement) {
                        beginImmediateMovementRecording(
                            assessment = assessment,
                            displacementMeters = 0.0,
                            speedMps = if (spm >= 135.0) 2.4 else 1.25,
                            initialRoutePoints = emptyList(),
                            startedAtMs = now
                        )
                    }
                }

                // 3. Automatic Movement Session Ending after configurable stationary threshold
                if (current != null && (current.autoDetected || isAutoMonitorEnabled) && AutoActivityEngine.shouldAutoEndMovementSession(
                        nowMs = now,
                        lastSignificantMovementMs = lastSignificantMovementMs,
                        activeType = activeType,
                        isPaused = current.isPaused,
                        stationaryThresholdMs = stationaryAutoEndMs
                    )
                ) {
                    finalizeAutoEndedSession(now)
                }

                // 4. Automatic Sleep Session Wake-Up Ending (only for auto-detected sleep)
                if (current != null && activeType == ActivityType.SLEEPING && current.autoDetected) {
                    val sustainedWakeMs = if (wakeMotionStartedMs > 0L) (now - wakeMotionStartedMs).coerceAtLeast(0L) else 0L
                    if (AutoActivityEngine.shouldAutoEndSleepSession(
                            nowMs = now,
                            sleepStartedAtMs = current.startedAtMs,
                            sustainedActiveMotionMs = sustainedWakeMs,
                            recentSteps = sleepWakeSteps,
                            phoneAwake = !sleepModeNow
                        )
                    ) {
                        finalizeAutoEndedSession(now)
                    }
                }

                // 5. Periodic ongoing notification refresh
                if (now - lastNotifUpdateMs >= 10_000L) {
                    lastNotifUpdateMs = now
                    if (current != null && activeType != ActivityType.NONE) {
                        ActivityNotificationBuilder.notifySafely(
                            this@ActivityTrackingService,
                            ActivityNotificationBuilder.NOTIFICATION_ID,
                            ActivityNotificationBuilder.buildActiveSessionNotification(this@ActivityTrackingService, current)
                        )
                    } else if (isAutoMonitorEnabled) {
                        updateMonitorNotification()
                    }
                }
            }
        }
    }

    private suspend fun evaluateAndStartSleepIfNeeded(nowMs: Long) = sessionTransitionMutex.withLock {
        if (!isAutoMonitorEnabled || !autoSleepDetectionEnabled) {
            releaseAlarmWakeLock()
            return@withLock
        }
        val active = IsabiCareDatabase.getInstance(applicationContext).activityDao().getAnyActiveSession()
        val activeType = ActivityType.fromRaw(active?.activeType)
        if (activeType != ActivityType.NONE) {
            releaseAlarmWakeLock()
            return@withLock
        }
        val inactiveMs = if (lastInteractionOrMotionMs > 0L) (nowMs - lastInteractionOrMotionMs).coerceAtLeast(0L) else 0L
        val snapshot = SleepSignalSnapshot(
            inactiveMs = inactiveMs,
            phoneInSleepMode = isPhoneInSleepMode || isDeviceInSleepMode(),
            ambientLux = latestAmbientLux,
            isProximityNear = isProximityNear,
            avgAccelDelta = computeAverageAccelDelta(),
            recentStepCount = countRecentSteps(nowMs),
            hourOfDay = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        )
        val assessment = AutoActivityEngine.evaluateSleepDetection(
            nowMs = nowMs,
            lastInteractionOrMotionMs = lastInteractionOrMotionMs,
            sleepCooldownUntilMs = sleepRejectCooldownUntilMs,
            activeType = activeType,
            thresholdMs = sleepInactivityThresholdMs,
            snapshot = snapshot
        )
        if (!assessment.shouldStartSleep) {
            releaseAlarmWakeLock()
            if (isPhoneInSleepMode) scheduleSleepInactivityAlarm()
            return@withLock
        }

        // Immediately start recording SLEEPING in the background as UNCONFIRMED
        cancelSleepInactivityAlarm()
        sessionStartGraceUntilMs = nowMs + 4_000L
        cachedActiveType = ActivityType.SLEEPING
        cachedIsPaused = false
        cachedAutoDetected = true
        wakeMotionStartedMs = 0L
        sleepWakeSteps = 0
        val sleepStartMs = lastInteractionOrMotionMs.takeIf { it in 1L..nowMs } ?: nowMs
        cachedStartedAtMs = sleepStartMs
        applyLocationProfile(LocationPowerProfile.NONE)

        repository.startActivity(
            type = ActivityType.SLEEPING,
            allowCloudSync = canSyncCloud(),
            autoDetected = true,
            confirmationStatus = ActivityConfirmationStatus.UNCONFIRMED,
            detectedType = ActivityType.SLEEPING,
            confidenceScore = assessment.confidenceScore,
            signalSummary = assessment.signalSummary,
            startedAtOverrideMs = sleepStartMs
        )

        val updatedActive = IsabiCareDatabase.getInstance(applicationContext).activityDao().getAnyActiveSession()
        if (updatedActive != null) {
            ActivityNotificationBuilder.notifySafely(
                this,
                ActivityNotificationBuilder.NOTIFICATION_ID,
                ActivityNotificationBuilder.buildActiveSessionNotification(this, updatedActive)
            )
        }

        val thresholdSec = sleepInactivityThresholdMs / 1000L
        val inSleepMode = snapshot.phoneInSleepMode
        AutoTrackingStateHolder.update {
            it.copy(
                activePrompt = AutoTrackingPrompt.SleepDetectedRecording(
                    inactiveSeconds = (inactiveMs / 1000L).coerceAtLeast(thresholdSec),
                    thresholdSeconds = thresholdSec,
                    phoneInSleepMode = inSleepMode,
                    signalSummary = assessment.signalSummary,
                    confidenceScore = assessment.confidenceScore
                ),
                isAlarmRinging = sleepAlarmSoundEnabled,
                isPhoneInSleepMode = inSleepMode
            )
        }
        if (sleepAlarmSoundEnabled) {
            if (inSleepMode) acquireAlarmWakeLock(300_000L)
            startAlarmFeedback(isSleepAlarm = true)
        } else {
            releaseAlarmWakeLock()
        }
        ActivityNotificationBuilder.notifySafely(
            this,
            ActivityNotificationBuilder.PROMPT_NOTIFICATION_ID,
            ActivityNotificationBuilder.buildSleepRecordingPromptNotification(
                context = this,
                thresholdSeconds = thresholdSec,
                phoneInSleepMode = inSleepMode,
                signalSummary = assessment.signalSummary
            )
        )
    }

    private suspend fun beginImmediateMovementRecording(
        assessment: MovementDetectionAssessment,
        displacementMeters: Double,
        speedMps: Double,
        initialRoutePoints: List<RoutePoint>,
        startedAtMs: Long
    ) = sessionTransitionMutex.withLock {
        val existingActive = IsabiCareDatabase.getInstance(applicationContext).activityDao().getAnyActiveSession()
        if (ActivityType.fromRaw(existingActive?.activeType) != ActivityType.NONE) {
            return@withLock
        }
        cancelSleepInactivityAlarm()
        val now = System.currentTimeMillis()
        sessionStartGraceUntilMs = now + 4_000L
        cachedActiveType = assessment.detectedType
        cachedIsPaused = false
        cachedAutoDetected = true
        cachedStartedAtMs = startedAtMs
        lastSignificantMovementMs = now
        lastInteractionOrMotionMs = now
        sessionSteps = countRecentSteps(now)
        stepsHydratedForStartedAtMs = startedAtMs
        lastLocationFixMs = now
        currentSpeedMps = speedMps

        repository.startActivity(
            type = assessment.detectedType,
            allowCloudSync = canSyncCloud(),
            autoDetected = true,
            confirmationStatus = ActivityConfirmationStatus.UNCONFIRMED,
            detectedType = assessment.detectedType,
            confidenceScore = assessment.confidenceScore,
            signalSummary = assessment.signalSummary,
            initialRoutePoints = initialRoutePoints,
            initialDistanceMiles = (displacementMeters / 1609.344).coerceIn(0.0, 0.5),
            startedAtOverrideMs = startedAtMs
        )

        refreshLocationProfile()
        val active = IsabiCareDatabase.getInstance(applicationContext).activityDao().getAnyActiveSession()
        if (active != null) {
            ActivityNotificationBuilder.notifySafely(
                this,
                ActivityNotificationBuilder.NOTIFICATION_ID,
                ActivityNotificationBuilder.buildActiveSessionNotification(this, active)
            )
        }

        val speedKmh = speedMps * 3.6
        AutoTrackingStateHolder.update {
            it.copy(
                activePrompt = AutoTrackingPrompt.MovementDetectedRecording(
                    suggestedType = assessment.detectedType,
                    distanceMeters = displacementMeters,
                    speedKmh = speedKmh,
                    confidenceScore = assessment.confidenceScore,
                    signalSummary = assessment.signalSummary
                ),
                isAlarmRinging = true
            )
        }
        startAlarmFeedback(isSleepAlarm = false)
        ActivityNotificationBuilder.notifySafely(
            this,
            ActivityNotificationBuilder.PROMPT_NOTIFICATION_ID,
            ActivityNotificationBuilder.buildMovementRecordingPromptNotification(
                context = this,
                suggestedType = assessment.detectedType,
                distanceMeters = displacementMeters,
                speedKmh = speedKmh,
                signalSummary = assessment.signalSummary
            )
        )
    }

    private suspend fun finalizeAutoEndedSession(nowMs: Long) = sessionTransitionMutex.withLock {
        val existingActive = IsabiCareDatabase.getInstance(applicationContext).activityDao().getAnyActiveSession()
        if (ActivityType.fromRaw(existingActive?.activeType) == ActivityType.NONE) {
            return@withLock
        }
        stopAlarmFeedback()
        resetInMemorySessionState(nowMs)
        val saved = repository.stopActivity(
            allowCloudSync = canSyncCloud(),
            recordGpsRoutes = recordGpsRoutesEnabled
        )
        restoreMonitorOrStop()

        if (saved != null) {
            if (saved.confirmationStatus == ActivityConfirmationStatus.UNCONFIRMED) {
                AutoTrackingStateHolder.update {
                    it.copy(
                        activePrompt = AutoTrackingPrompt.SessionReadyForReview(
                            sessionId = saved.id,
                            detectedType = saved.activityType,
                            distanceMiles = saved.distanceMiles,
                            activeDurationSec = saved.activeDurationSec,
                            isSleep = saved.activityType == ActivityType.SLEEPING,
                            signalSummary = saved.signalSummary
                        ),
                        isAlarmRinging = true
                    )
                }
                startAlarmFeedback(isSleepAlarm = false)
            }
            ActivityNotificationBuilder.notifySafely(
                this,
                ActivityNotificationBuilder.PROMPT_NOTIFICATION_ID,
                ActivityNotificationBuilder.buildSessionReviewNotification(this, saved)
            )
        }
    }

    private fun resetInMemorySessionState(nowMs: Long) {
        lastInteractionOrMotionMs = nowMs
        lastSignificantMovementMs = nowMs
        monitorAnchorLat = null
        monitorAnchorLng = null
        lastActiveLat = null
        lastActiveLng = null
        sessionSteps = 0
        sleepWakeSteps = 0
        wakeMotionStartedMs = 0L
        stepsHydratedForStartedAtMs = 0L
        currentSpeedMps = 0.0
        cachedActiveType = ActivityType.NONE
        cachedIsPaused = false
        cachedAutoDetected = false
        cachedStartedAtMs = 0L
    }

    private suspend fun restoreMonitorOrStop() {
        val autoEnabled = preferencesManager.autoActivityTrackingEnabled.first()
        isAutoMonitorEnabled = autoEnabled
        if (autoEnabled && hasLocationPermission()) {
            refreshLocationProfile()
            updateMonitorNotification()
            if (isPhoneInSleepMode && autoSleepDetectionEnabled) scheduleSleepInactivityAlarm()
        } else {
            applyLocationProfile(LocationPowerProfile.NONE)
            AutoTrackingStateHolder.reset()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun canSyncCloud(): Boolean = !isManualOfflineMode && cloudActivitySyncEnabled

    private fun refreshLocationProfile() {
        val desired = if (!isAutoMonitorEnabled && cachedActiveType == ActivityType.NONE) {
            LocationPowerProfile.NONE
        } else {
            AutoActivityEngine.computeAdaptiveLocationProfile(
                activeType = cachedActiveType,
                isPaused = cachedIsPaused,
                isPhoneInSleepMode = isPhoneInSleepMode,
                batterySaverEnabled = batterySaverTrackingEnabled
            )
        }
        applyLocationProfile(desired)
    }

    private fun applyLocationProfile(profile: LocationPowerProfile) {
        if (profile == LocationPowerProfile.NONE) {
            if (isLocationRegistered) {
                runCatching { fusedLocationClient.removeLocationUpdates(locationCallback) }
                isLocationRegistered = false
            }
            activeLocationProfile = LocationPowerProfile.NONE
            AutoTrackingStateHolder.update { it.copy(locationProfile = LocationPowerProfile.NONE) }
            return
        }
        if (!hasLocationPermission()) return
        if (isLocationRegistered && activeLocationProfile == profile) return

        if (isLocationRegistered) {
            runCatching { fusedLocationClient.removeLocationUpdates(locationCallback) }
            isLocationRegistered = false
        }

        val request = when (profile) {
            LocationPowerProfile.BATTERY_SAVER_MONITOR -> LocationRequest.Builder(
                Priority.PRIORITY_BALANCED_POWER_ACCURACY, 15_000L
            ).setMinUpdateIntervalMillis(10_000L).setMinUpdateDistanceMeters(8f).build()

            LocationPowerProfile.STANDARD_MONITOR -> LocationRequest.Builder(
                Priority.PRIORITY_BALANCED_POWER_ACCURACY, 7_000L
            ).setMinUpdateIntervalMillis(4_000L).build()

            LocationPowerProfile.ACTIVE_BATTERY_SAVER -> LocationRequest.Builder(
                Priority.PRIORITY_HIGH_ACCURACY, 5_000L
            ).setMinUpdateIntervalMillis(3_000L).setMinUpdateDistanceMeters(4f).build()

            LocationPowerProfile.ACTIVE_HIGH_ACCURACY -> LocationRequest.Builder(
                Priority.PRIORITY_HIGH_ACCURACY, 3_000L
            ).setMinUpdateIntervalMillis(2_000L).build()

            LocationPowerProfile.NONE -> return
        }

        try {
            fusedLocationClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper())
            isLocationRegistered = true
            activeLocationProfile = profile
            AutoTrackingStateHolder.update { it.copy(locationProfile = profile) }
        } catch (_: SecurityException) {
            isLocationRegistered = false
            activeLocationProfile = LocationPowerProfile.NONE
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return
        val now = System.currentTimeMillis()
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                val delta = AutoActivityEngine.computeLinearAccelerationDelta(
                    event.values[0], event.values[1], event.values[2]
                )
                latestAccelDelta = delta
                synchronized(sensorLock) {
                    if (recentAccelDeltas.size >= 24) recentAccelDeltas.removeFirst()
                    recentAccelDeltas.addLast(delta)
                }
                if (delta >= AutoActivityEngine.LINEAR_ACCEL_MOTION_THRESHOLD) {
                    if (cachedActiveType == ActivityType.NONE) {
                        lastInteractionOrMotionMs = now
                    }
                    if (cachedActiveType == ActivityType.SLEEPING && cachedAutoDetected) {
                        if (delta >= 1.5f && wakeMotionStartedMs == 0L) {
                            wakeMotionStartedMs = now
                        }
                    }
                } else if (cachedActiveType == ActivityType.SLEEPING && delta < 0.35f) {
                    wakeMotionStartedMs = 0L
                }
                if (delta >= 1.8f && cachedActiveType != ActivityType.NONE && cachedActiveType != ActivityType.SLEEPING && !cachedIsPaused) {
                    lastSignificantMovementMs = now
                }
            }
            Sensor.TYPE_STEP_DETECTOR -> {
                if (cachedActiveType == ActivityType.NONE) {
                    lastInteractionOrMotionMs = now
                } else if (cachedActiveType == ActivityType.SLEEPING && cachedAutoDetected) {
                    sleepWakeSteps += 1
                } else if (!cachedIsPaused) {
                    sessionSteps += 1
                    lastSignificantMovementMs = now
                }
                synchronized(sensorLock) {
                    recentStepTimestamps.addLast(now)
                    while (recentStepTimestamps.isNotEmpty() && now - recentStepTimestamps.first() > 30_000L) {
                        recentStepTimestamps.removeFirst()
                    }
                }
            }
            Sensor.TYPE_LIGHT -> {
                latestAmbientLux = event.values.firstOrNull()
            }
            Sensor.TYPE_PROXIMITY -> {
                val maxRange = event.sensor.maximumRange.takeIf { it > 0f } ?: 5f
                val dist = event.values.firstOrNull() ?: maxRange
                isProximityNear = dist < minOf(maxRange, 4f)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun computeAverageAccelDelta(): Float = synchronized(sensorLock) {
        if (recentAccelDeltas.isEmpty()) 0f else recentAccelDeltas.sum() / recentAccelDeltas.size
    }

    private fun countRecentSteps(nowMs: Long): Int = synchronized(sensorLock) {
        while (recentStepTimestamps.isNotEmpty() && nowMs - recentStepTimestamps.first() > 30_000L) {
            recentStepTimestamps.removeFirst()
        }
        recentStepTimestamps.size
    }

    private fun computeStepsPerMinute(nowMs: Long): Double = countRecentSteps(nowMs) * 2.0

    private fun registerSensors() {
        val sm = sensorManager ?: return
        // Use 500ms hardware FIFO batching to conserve battery
        val batchLatencyUs = 500_000
        sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
            sm.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL, batchLatencyUs)
        }
        sm.getDefaultSensor(Sensor.TYPE_LIGHT)?.let {
            sm.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL, batchLatencyUs)
        }
        sm.getDefaultSensor(Sensor.TYPE_PROXIMITY)?.let {
            sm.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL, batchLatencyUs)
        }
        ensureStepSensorRegistered()
    }

    private fun ensureStepSensorRegistered() {
        if (isStepSensorRegistered) return
        val sm = sensorManager ?: return
        val canUseStep = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED
        if (canUseStep) {
            sm.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)?.let {
                isStepSensorRegistered = sm.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL, 500_000)
            }
        }
    }

    private fun registerScreenReceiver() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(this, screenInteractionReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    private fun isDeviceInSleepMode(): Boolean {
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
        return !pm.isInteractive
    }

    private fun buildSleepCheckPendingIntent(): PendingIntent {
        val intent = Intent(this, ActivityTrackingActionReceiver::class.java).apply {
            action = ACTION_SLEEP_INACTIVITY_CHECK
        }
        return PendingIntent.getBroadcast(
            this,
            SLEEP_CHECK_ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun scheduleSleepInactivityAlarm() {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val remainingMs = AutoActivityEngine.computeRemainingSleepCheckMs(
            nowMs = System.currentTimeMillis(),
            lastInteractionOrMotionMs = lastInteractionOrMotionMs,
            sleepCooldownUntilMs = sleepRejectCooldownUntilMs,
            thresholdMs = sleepInactivityThresholdMs
        ).coerceAtLeast(1_000L)
        val triggerAtElapsed = SystemClock.elapsedRealtime() + remainingMs
        runCatching {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                triggerAtElapsed,
                buildSleepCheckPendingIntent()
            )
        }
    }

    private fun cancelSleepInactivityAlarm() {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        runCatching { alarmManager.cancel(buildSleepCheckPendingIntent()) }
    }

    private fun acquireAlarmWakeLock(timeoutMs: Long) {
        synchronized(wakeLockMutex) {
            runCatching {
                alarmWakeLock?.let { if (it.isHeld) it.release() }
                val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
                alarmWakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "IsabiCare:SleepInactivityCheck").apply {
                    setReferenceCounted(false)
                    acquire(timeoutMs.coerceIn(2_000L, 300_000L))
                }
            }
        }
    }

    private fun releaseAlarmWakeLock() {
        synchronized(wakeLockMutex) {
            runCatching { alarmWakeLock?.let { if (it.isHeld) it.release() } }
            alarmWakeLock = null
        }
    }

    private fun startAlarmFeedback(isSleepAlarm: Boolean) {
        stopAlarmFeedback()
        if (isSleepAlarm) {
            sleepChimePlayer.play(applicationContext)
        } else {
            sleepChimePlayer.playNotificationAlert(applicationContext)
        }
        AutoTrackingStateHolder.update { it.copy(isAlarmRinging = true) }

        runCatching {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                activeVibrator = vibrator
                val timings = if (isSleepAlarm) {
                    longArrayOf(0, 700, 240, 700, 240, 850, 350)
                } else {
                    longArrayOf(0, 600, 220, 600, 220, 750, 300)
                }
                val amplitudes = intArrayOf(0, 255, 0, 255, 0, 255, 0)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val effect = if (vibrator.hasAmplitudeControl()) {
                        VibrationEffect.createWaveform(timings, amplitudes, 0)
                    } else {
                        VibrationEffect.createWaveform(timings, 0)
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val vibAttrs = VibrationAttributes.Builder()
                            .setUsage(VibrationAttributes.USAGE_ALARM)
                            .build()
                        vibrator.vibrate(effect, vibAttrs)
                    } else {
                        val audioAttrs = AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                        @Suppress("DEPRECATION")
                        vibrator.vibrate(effect, audioAttrs)
                    }
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(timings, 0)
                }
            }
        }
        // Continues sound and vibration indefinitely until explicitly stopped/dismissed
    }

    private fun stopAlarmFeedback() {
        alarmAutoStopJob?.cancel()
        alarmAutoStopJob = null
        sleepChimePlayer.stop()
        runCatching { activeRingtone?.stop() }
        activeRingtone = null
        runCatching { activeVibrator?.cancel() }
        activeVibrator = null
        releaseAlarmWakeLock()
        AutoTrackingStateHolder.update { it.copy(isAlarmRinging = false) }
    }

    private fun promoteToForeground(title: String, text: String): Boolean {
        if (!hasLocationPermission()) return false
        return try {
            val notif = ActivityNotificationBuilder.buildOngoingNotification(
                context = this,
                title = title,
                text = text,
                showEndAction = false,
                showPauseAction = false
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceCompat.startForeground(
                    this,
                    ActivityNotificationBuilder.NOTIFICATION_ID,
                    notif,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                )
            } else {
                startForeground(ActivityNotificationBuilder.NOTIFICATION_ID, notif)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun updateMonitorNotification() {
        ActivityNotificationBuilder.notifySafely(
            this,
            ActivityNotificationBuilder.NOTIFICATION_ID,
            ActivityNotificationBuilder.buildMonitorNotification(this, isPhoneInSleepMode, batterySaverTrackingEnabled)
        )
    }

    private fun isNetworkConnected(): Boolean {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val activeNetwork = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    private fun hasLocationPermission(): Boolean = hasLocationPermission(this)

    override fun onDestroy() {
        super.onDestroy()
        cancelSleepInactivityAlarm()
        stopAlarmFeedback()
        ActivityNotificationBuilder.cancelPromptNotification(this)
        supervisorJob?.cancel()
        runCatching { unregisterReceiver(screenInteractionReceiver) }
        runCatching { sensorManager?.unregisterListener(this) }
        isStepSensorRegistered = false
        applyLocationProfile(LocationPowerProfile.NONE)
        AutoTrackingStateHolder.reset()
        serviceScope.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        internal const val PROMPT_NOTIFICATION_ID = ActivityNotificationBuilder.PROMPT_NOTIFICATION_ID
        private const val SLEEP_CHECK_ALARM_REQUEST_CODE = 4199

        const val EXTRA_ACTIVITY_TYPE = "extra_activity_type"
        const val EXTRA_SESSION_ID = "extra_session_id"
        const val EXTRA_FROM_TRACKING_NOTIFICATION = "extra_from_tracking_notification"

        private const val ACTION_START_AUTO_MONITOR = "com.example.action.START_AUTO_MONITOR"
        private const val ACTION_STOP_MONITOR = "com.example.action.STOP_AUTO_MONITOR"
        private const val ACTION_SYNC_ACTIVE_STATE = "com.example.action.SYNC_ACTIVE_STATE"
        internal const val ACTION_SILENCE_ALARM = "com.example.action.SILENCE_ALARM"
        internal const val ACTION_SLEEP_INACTIVITY_CHECK = "com.example.action.SLEEP_INACTIVITY_CHECK"
        internal const val ACTION_CONFIRM_ACTIVE_SLEEP = "com.example.action.CONFIRM_ACTIVE_SLEEP"
        internal const val ACTION_CLASSIFY_ACTIVE_MOVEMENT = "com.example.action.CLASSIFY_ACTIVE_MOVEMENT"
        internal const val ACTION_DISCARD_ACTIVE_SESSION = "com.example.action.DISCARD_ACTIVE_SESSION"
        internal const val ACTION_REVIEW_CONFIRM_SESSION = "com.example.action.REVIEW_CONFIRM_SESSION"
        internal const val ACTION_REVIEW_DISCARD_SESSION = "com.example.action.REVIEW_DISCARD_SESSION"
        internal const val ACTION_PAUSE_ACTIVITY = "com.example.action.PAUSE_ACTIVITY"
        internal const val ACTION_CONTINUE_ACTIVITY = "com.example.action.CONTINUE_ACTIVITY"
        internal const val ACTION_END_ACTIVITY = "com.example.action.END_ACTIVITY"

        internal fun hasLocationPermission(context: Context): Boolean {
            val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
            return hasFine || hasCoarse
        }

        fun start(context: Context, type: ActivityType) {
            if (type == ActivityType.NONE || type == ActivityType.SLEEPING) return
            if (!hasLocationPermission(context)) return
            val intent = Intent(context, ActivityTrackingService::class.java).apply {
                putExtra(EXTRA_ACTIVITY_TYPE, type.firestoreValue)
            }
            runCatching { ContextCompat.startForegroundService(context, intent) }
        }

        fun startAutoMonitor(context: Context): Boolean {
            if (!hasLocationPermission(context)) return false
            val intent = Intent(context, ActivityTrackingService::class.java).apply {
                action = ACTION_START_AUTO_MONITOR
            }
            return runCatching {
                ContextCompat.startForegroundService(context, intent)
                true
            }.getOrDefault(false)
        }

        fun silenceAlarm(context: Context) {
            AutoTrackingStateHolder.clearPrompt()
            if (!AutoTrackingStateHolder.state.value.isServiceRunning) return
            runCatching {
                context.startService(Intent(context, ActivityTrackingService::class.java).apply {
                    action = ACTION_SILENCE_ALARM
                })
            }
        }

        fun notifyStateChanged(context: Context) {
            if (!AutoTrackingStateHolder.state.value.isServiceRunning) return
            runCatching {
                context.startService(Intent(context, ActivityTrackingService::class.java).apply {
                    action = ACTION_SYNC_ACTIVE_STATE
                })
            }
        }

        fun stopAutoMonitor(context: Context) {
            if (!AutoTrackingStateHolder.state.value.isServiceRunning) return
            runCatching {
                context.startService(Intent(context, ActivityTrackingService::class.java).apply {
                    action = ACTION_STOP_MONITOR
                })
            }
        }

        fun confirmActiveSleep(context: Context) {
            AutoTrackingStateHolder.clearPrompt()
            if (AutoTrackingStateHolder.state.value.isServiceRunning) {
                runCatching {
                    context.startService(Intent(context, ActivityTrackingService::class.java).apply {
                        action = ACTION_CONFIRM_ACTIVE_SLEEP
                    })
                }
            }
        }

        fun classifyActiveMovement(context: Context, type: ActivityType) {
            AutoTrackingStateHolder.clearPrompt()
            if (AutoTrackingStateHolder.state.value.isServiceRunning) {
                runCatching {
                    context.startService(Intent(context, ActivityTrackingService::class.java).apply {
                        action = ACTION_CLASSIFY_ACTIVE_MOVEMENT
                        putExtra(EXTRA_ACTIVITY_TYPE, type.firestoreValue)
                    })
                }
            }
        }

        fun discardActiveSession(context: Context) {
            AutoTrackingStateHolder.clearPrompt()
            if (AutoTrackingStateHolder.state.value.isServiceRunning) {
                runCatching {
                    context.startService(Intent(context, ActivityTrackingService::class.java).apply {
                        action = ACTION_DISCARD_ACTIVE_SESSION
                    })
                }
            }
        }

        fun pauseActiveSession(context: Context) {
            if (!AutoTrackingStateHolder.state.value.isServiceRunning) return
            runCatching {
                context.startService(Intent(context, ActivityTrackingService::class.java).apply {
                    action = ACTION_PAUSE_ACTIVITY
                })
            }
        }

        fun continueActiveSession(context: Context) {
            if (!AutoTrackingStateHolder.state.value.isServiceRunning) return
            runCatching {
                context.startService(Intent(context, ActivityTrackingService::class.java).apply {
                    action = ACTION_CONTINUE_ACTIVITY
                })
            }
        }

        fun endActiveSession(context: Context) {
            if (!AutoTrackingStateHolder.state.value.isServiceRunning) return
            runCatching {
                context.startService(Intent(context, ActivityTrackingService::class.java).apply {
                    action = ACTION_END_ACTIVITY
                })
            }
        }

        fun stop(context: Context) {
            if (AutoTrackingStateHolder.state.value.isAutoMonitorActive) {
                notifyStateChanged(context)
            } else {
                context.stopService(Intent(context, ActivityTrackingService::class.java))
            }
        }
    }
}
