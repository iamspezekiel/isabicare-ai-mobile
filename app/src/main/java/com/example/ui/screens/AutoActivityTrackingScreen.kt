package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.model.ActivityConfirmationStatus
import com.example.domain.model.ActivitySummary
import com.example.domain.model.ActivityType
import com.example.domain.model.RecordedActivitySession
import com.example.service.ActivityTrackingService
import com.example.service.AutoActivityEngine
import com.example.service.AutoTrackingLiveState
import com.example.service.SleepChimePlayer
import com.example.ui.components.ActivityPrivacyControlsCard
import com.example.ui.components.AutoTrackingSectionHeader
import com.example.ui.components.BatteryOptimizationCard
import com.example.ui.components.DurationPresetOption
import com.example.ui.components.LiveRoutePathCanvas
import com.example.ui.components.SegmentedDurationBar
import com.example.ui.components.StationaryAutoEndCard
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.TrackingPermissionsCard
import com.example.ui.components.activityAccentColor
import com.example.ui.components.activityIcon
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.SleepingStart
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TabularNumericStyle
import com.example.ui.theme.WalkingStart
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.ActivitiesUiState
import com.example.util.GeoUtils
import java.util.Locale

private val SleepAlarmPresets = listOf(
    DurationPresetOption(30L, "30s", 0.78f, "sleep_alarm_preset_30s"),
    DurationPresetOption(60L, "1 min", 0.96f, "sleep_alarm_preset_60s"),
    DurationPresetOption(120L, "2 mins", 1.04f, "sleep_alarm_preset_120s"),
    DurationPresetOption(300L, "5 mins", 1.04f, "sleep_alarm_preset_300s"),
    DurationPresetOption(600L, "10 mins", 1.18f, "sleep_alarm_preset_600s")
)

@Composable
fun AutoActivityTrackingScreen(
    summary: ActivitySummary,
    uiState: ActivitiesUiState,
    autoTrackingLive: AutoTrackingLiveState,
    recordedSessions: List<RecordedActivitySession>,
    unconfirmedCount: Int,
    onBack: () -> Unit,
    onToggleAutoTracking: (Boolean) -> Unit,
    onToggleAutoSleep: (Boolean) -> Unit,
    onToggleAutoMovement: (Boolean) -> Unit,
    onUpdateSleepAlarmDelay: (Long) -> Unit,
    onUpdateStationaryAutoEnd: (Long) -> Unit,
    onToggleSleepAlarmSound: (Boolean) -> Unit,
    onToggleRecordGpsRoutes: (Boolean) -> Unit,
    onToggleCloudSync: (Boolean) -> Unit,
    onToggleBatterySaver: (Boolean) -> Unit,
    onClearGpsRoutes: () -> Unit,
    onClearUnconfirmedSessions: () -> Unit,
    onConfirmActiveSession: (ActivityType) -> Unit,
    onPauseActivity: () -> Unit,
    onContinueActivity: () -> Unit,
    onEndActivity: () -> Unit,
    onOpenActivityReview: () -> Unit,
    onOpenHistory: () -> Unit,
    onPermissionDenied: (String) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val activeType = ActivityType.fromRaw(summary.activeType)
    val enabled = uiState.autoTrackingEnabled
    val configuredSleepSec = uiState.sleepAlarmDelaySeconds.coerceIn(30L, 3600L)
    val configuredSleepLabel = AutoActivityEngine.formatInactivityDuration(configuredSleepSec)
    val configuredStationaryLabel = AutoActivityEngine.formatInactivityDuration(uiState.stationaryAutoEndSeconds)
    val lifecycleOwner = LocalLifecycleOwner.current
    var permissionRefreshTick by remember { mutableIntStateOf(0) }
    var pendingEnableToggle by remember { mutableStateOf(false) }

    val testChimePlayer = remember { SleepChimePlayer() }
    var isTestingChime by remember { mutableStateOf(false) }
    val testVibrator = remember(context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    fun stopSoundTest() {
        testChimePlayer.stop()
        runCatching { testVibrator?.cancel() }
        isTestingChime = false
    }

    fun toggleSoundTest() {
        if (isTestingChime) {
            stopSoundTest()
            return
        }
        isTestingChime = true
        testChimePlayer.play(context)
        runCatching {
            if (testVibrator?.hasVibrator() == true) {
                val timings = longArrayOf(0, 600, 220, 600, 220, 750, 300)
                val amplitudes = intArrayOf(0, 255, 0, 255, 0, 255, 0)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val effect = if (testVibrator.hasAmplitudeControl()) {
                        VibrationEffect.createWaveform(timings, amplitudes, 0)
                    } else {
                        VibrationEffect.createWaveform(timings, 0)
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val vibAttrs = VibrationAttributes.Builder()
                            .setUsage(VibrationAttributes.USAGE_ALARM)
                            .build()
                        testVibrator.vibrate(effect, vibAttrs)
                    } else {
                        val audioAttrs = AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                        @Suppress("DEPRECATION")
                        testVibrator.vibrate(effect, audioAttrs)
                    }
                } else {
                    @Suppress("DEPRECATION")
                    testVibrator.vibrate(timings, 0)
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { stopSoundTest() }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionRefreshTick += 1
            } else if (event == Lifecycle.Event.ON_STOP) {
                stopSoundTest()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val hasLocationPermission = remember(permissionRefreshTick) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }
    val hasMotionPermission = remember(permissionRefreshTick) {
        Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED
    }
    val hasNotificationPermission = remember(permissionRefreshTick) {
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    }
    val isIgnoringBatteryOpt = remember(permissionRefreshTick) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.isIgnoringBatteryOptimizations(context.packageName) == true
        } else true
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        permissionRefreshTick += 1
        val locGranted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

        if (pendingEnableToggle) {
            pendingEnableToggle = false
            if (locGranted) {
                onToggleAutoTracking(true)
            } else {
                onPermissionDenied("Location permission is required for automatic background activity tracking.")
            }
        }
    }

    fun collectMissingPermissions(): List<String> {
        val missing = mutableListOf<String>()
        if (!hasLocationPermission) {
            missing += Manifest.permission.ACCESS_FINE_LOCATION
            missing += Manifest.permission.ACCESS_COARSE_LOCATION
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !hasMotionPermission) {
            missing += Manifest.permission.ACTIVITY_RECOGNITION
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
            missing += Manifest.permission.POST_NOTIFICATIONS
        }
        return missing
    }

    fun handleToggle(enable: Boolean) {
        if (!enable) {
            onToggleAutoTracking(false)
            return
        }
        val missing = collectMissingPermissions()
        if (missing.isEmpty()) {
            onToggleAutoTracking(true)
        } else {
            pendingEnableToggle = true
            permissionLauncher.launch(missing.toTypedArray())
        }
    }

    fun openBatteryOptimizationSettings() {
        runCatching {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            } else {
                Intent(Settings.ACTION_SETTINGS)
            }
            context.startActivity(intent)
        }.onFailure {
            runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
        }
    }

    fun openAppSettings() {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
            context.startActivity(intent)
        }.onFailure {
            runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
        }
    }

    val pulse = rememberInfiniteTransition(label = "auto_page_pulse")
    val beaconScale by pulse.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(tween(1150), RepeatMode.Reverse),
        label = "beacon_scale"
    )
    val beaconAlpha by pulse.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.06f,
        animationSpec = infiniteRepeatable(tween(1150), RepeatMode.Reverse),
        label = "beacon_alpha"
    )

    val statusColor by animateColorAsState(
        targetValue = when {
            !enabled -> MaterialTheme.colorScheme.onSurfaceVariant
            summary.isPaused -> WarningAmber
            activeType == ActivityType.SLEEPING -> SleepingStart
            activeType != ActivityType.NONE -> activityAccentColor(activeType)
            else -> SuccessGreen
        },
        animationSpec = tween(250),
        label = "status_color"
    )
    val statusHeadline = when {
        !enabled -> "Background Tracking Off"
        activeType == ActivityType.SLEEPING -> "Recording Sleep"
        activeType != ActivityType.NONE && summary.isPaused -> "${activeType.displayName} Paused"
        activeType != ActivityType.NONE -> "Recording ${activeType.displayName}"
        autoTrackingLive.isServiceRunning -> "Auto-Recording Armed"
        else -> "Starting Sensors..."
    }
    val statusChipLabel = when {
        !enabled -> "OFF"
        summary.isPaused -> "PAUSED"
        activeType != ActivityType.NONE -> "RECORDING"
        autoTrackingLive.isServiceRunning -> "LIVE"
        else -> "STARTING"
    }

    Scaffold(
        topBar = {
            SubScreenTopBar(
                title = "Automatic Activity Tracking",
                onBack = onBack
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .navigationBarsPadding()
                    .testTag("auto_tracking_screen")
            ) {
                // 0. Active Alert Silence Banner (when background alert sound is ringing)
                if (autoTrackingLive.isAlarmRinging) {
                    item {
                        Button(
                            onClick = { ActivityTrackingService.silenceAlarm(context) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmergencyRed,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("auto_tracking_stop_alarm_button")
                        ) {
                            Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Stop Alert Sound & Vibration", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // 1. Live Status Console & Master Toggle
                item {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = if (enabled) 2.dp else 1.dp,
                        border = BorderStroke(
                            width = if (enabled) 1.5.dp else 1.dp,
                            color = if (enabled) statusColor.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auto_tracking_control_card")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.padding(18.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.size(52.dp)
                                    ) {
                                        if (enabled && !summary.isPaused) {
                                            Box(
                                                modifier = Modifier
                                                    .size(50.dp)
                                                    .scale(beaconScale)
                                                    .clip(CircleShape)
                                                    .background(statusColor.copy(alpha = beaconAlpha))
                                            )
                                        }
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(
                                                    if (enabled) statusColor.copy(alpha = 0.14f)
                                                    else MaterialTheme.colorScheme.surfaceVariant
                                                )
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Sensors,
                                                contentDescription = null,
                                                tint = if (enabled) statusColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(end = 8.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = statusColor.copy(alpha = 0.13f)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .clip(CircleShape)
                                                        .background(statusColor)
                                                )
                                                Text(
                                                    text = statusChipLabel,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 10.sp,
                                                        letterSpacing = 0.8.sp,
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = statusColor
                                                )
                                            }
                                        }
                                        Text(
                                            text = statusHeadline,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Switch(
                                    checked = enabled,
                                    onCheckedChange = { handleToggle(it) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = SuccessGreen
                                    ),
                                    modifier = Modifier.testTag("auto_tracking_toggle")
                                )
                            }

                            AnimatedVisibility(
                                visible = enabled && autoTrackingLive.isServiceRunning,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically()
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                                    val phoneModeColor = if (autoTrackingLive.isPhoneInSleepMode) SleepingStart else SuccessGreen
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = phoneModeColor.copy(alpha = 0.12f),
                                            border = BorderStroke(1.dp, phoneModeColor.copy(alpha = 0.28f)),
                                            modifier = Modifier.testTag("auto_tracking_phone_mode_badge")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (autoTrackingLive.isPhoneInSleepMode) Icons.Rounded.Bedtime else Icons.Rounded.PhoneAndroid,
                                                    contentDescription = null,
                                                    tint = phoneModeColor,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = if (autoTrackingLive.isPhoneInSleepMode) "Phone Sleep Mode" else "Phone Active Mode",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = phoneModeColor
                                                )
                                            }
                                        }

                                        Text(
                                            text = autoTrackingLive.ambientLux?.let { "${it.toInt()} lx" } ?: "Sensors Live",
                                            style = TabularNumericStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    // Unified 3-column recessed telemetry bar
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 11.dp, horizontal = 6.dp)
                                        ) {
                                            TelemetryMetricCell(
                                                label = if (activeType == ActivityType.NONE) "Inactivity" else "Stationary",
                                                value = if (activeType == ActivityType.NONE) {
                                                    "${AutoActivityEngine.formatInactivityDuration(autoTrackingLive.inactiveSeconds)}/$configuredSleepLabel"
                                                } else {
                                                    "${AutoActivityEngine.formatInactivityDuration(autoTrackingLive.stillnessSeconds)}/$configuredStationaryLabel"
                                                },
                                                modifier = Modifier.weight(1.15f)
                                            )
                                            VerticalDivider(
                                                modifier = Modifier.height(26.dp),
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                            )
                                            TelemetryMetricCell(
                                                label = "Motion",
                                                value = "${"%.2f".format(Locale.US, autoTrackingLive.liveMovementIntensity)} m/s²",
                                                modifier = Modifier.weight(1f)
                                            )
                                            VerticalDivider(
                                                modifier = Modifier.height(26.dp),
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                            )
                                            TelemetryMetricCell(
                                                label = "Speed",
                                                value = "${"%.1f".format(Locale.US, autoTrackingLive.currentSpeedKmh)} km/h",
                                                modifier = Modifier.weight(0.95f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Quick Actions Row: Activity Review + 7-Day History
                item {
                    val reviewAccent = if (unconfirmedCount > 0) WarningAmber else IndigoPrimary
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (unconfirmedCount > 0) reviewAccent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
                            tonalElevation = if (unconfirmedCount > 0) 0.dp else 1.dp,
                            border = BorderStroke(
                                1.dp,
                                if (unconfirmedCount > 0) reviewAccent.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier
                                .weight(1.15f)
                                .heightIn(min = 72.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { onOpenActivityReview() }
                                .testTag("auto_open_activity_review_card")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(reviewAccent.copy(alpha = 0.15f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.FactCheck,
                                            contentDescription = null,
                                            tint = reviewAccent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "Review",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = if (unconfirmedCount > 0) "$unconfirmedCount pending" else "${recordedSessions.size} saved",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (unconfirmedCount > 0) reviewAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = if (unconfirmedCount > 0) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = "Open Activity Review",
                                    tint = reviewAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 72.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { onOpenHistory() }
                                .testTag("auto_tracking_open_history_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(IndigoPrimary.copy(alpha = 0.13f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.History,
                                            contentDescription = null,
                                            tint = IndigoPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "History",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "7-day log",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = "Open 7-Day Activity History",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // 3. Live Active Session Console
                item {
                    AnimatedVisibility(
                        visible = activeType != ActivityType.NONE,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        val accentColor = if (summary.isPaused) WarningAmber else activityAccentColor(activeType)
                        val speedKmh = summary.currentSpeedMps * 3.6
                        val isUnconfirmed = summary.confirmationStatus == ActivityConfirmationStatus.UNCONFIRMED

                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp,
                            border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auto_page_active_session_card")
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.padding(18.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(13.dp))
                                                .background(accentColor.copy(alpha = 0.16f))
                                        ) {
                                            Icon(activityIcon(activeType), contentDescription = null, tint = accentColor, modifier = Modifier.size(24.dp))
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = buildString {
                                                    append(strings.activityTypeLabel(activeType))
                                                    if (summary.isPaused) append(" • Paused")
                                                    else if (isUnconfirmed) append(" • Unconfirmed")
                                                },
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = GeoUtils.formatDurationHms(uiState.activeElapsedSeconds),
                                                style = TabularNumericStyle.copy(fontSize = 24.sp, fontWeight = FontWeight.Bold),
                                                color = accentColor
                                            )
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (activeType != ActivityType.SLEEPING) {
                                            OutlinedButton(
                                                onClick = { if (summary.isPaused) onContinueActivity() else onPauseActivity() },
                                                shape = RoundedCornerShape(12.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("auto_page_pause_resume_button")
                                            ) {
                                                Icon(
                                                    imageVector = if (summary.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                                    contentDescription = if (summary.isPaused) "Resume" else "Pause",
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Button(
                                            onClick = onEndActivity,
                                            colors = ButtonDefaults.buttonColors(containerColor = EmergencyRed, contentColor = Color.White),
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("auto_page_end_button")
                                        ) {
                                            Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(strings.stopLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                if (isUnconfirmed) {
                                    Button(
                                        onClick = { onConfirmActiveSession(activeType) },
                                        colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color.White),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("auto_page_confirm_active_button")
                                    ) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Confirm ${activeType.displayName} Now", fontWeight = FontWeight.Bold)
                                    }
                                }

                                if (activeType != ActivityType.SLEEPING) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = accentColor.copy(alpha = 0.08f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 11.dp, horizontal = 8.dp)
                                        ) {
                                            TelemetryMetricCell(
                                                label = "Distance",
                                                value = "${"%.2f".format(Locale.US, summary.activeDistanceMiles)} mi",
                                                modifier = Modifier.weight(1f)
                                            )
                                            VerticalDivider(
                                                modifier = Modifier.height(26.dp),
                                                color = accentColor.copy(alpha = 0.25f)
                                            )
                                            TelemetryMetricCell(
                                                label = "Speed",
                                                value = "${"%.1f".format(Locale.US, speedKmh)} km/h",
                                                modifier = Modifier.weight(1f)
                                            )
                                            VerticalDivider(
                                                modifier = Modifier.height(26.dp),
                                                color = accentColor.copy(alpha = 0.25f)
                                            )
                                            TelemetryMetricCell(
                                                label = "Steps",
                                                value = "${maxOf(summary.stepCount, autoTrackingLive.liveStepCount)}",
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                    if (uiState.recordGpsRoutesEnabled) {
                                        LiveRoutePathCanvas(
                                            routePoints = summary.routePoints,
                                            accentColor = accentColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Section: Detection Timing
                item { AutoTrackingSectionHeader("Detection Timing") }

                // 4. Sleep Inactivity Threshold & Sound Test Card
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sleep_alarm_settings_card")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.padding(18.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(SleepingStart.copy(alpha = 0.13f))
                                    ) {
                                        Icon(Icons.Rounded.Alarm, contentDescription = null, tint = SleepingStart, modifier = Modifier.size(21.dp))
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = "Sleep Inactivity",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = SleepingStart.copy(alpha = 0.13f)
                                ) {
                                    Text(
                                        text = configuredSleepLabel,
                                        style = TabularNumericStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                        color = SleepingStart,
                                        modifier = Modifier
                                            .padding(horizontal = 11.dp, vertical = 5.dp)
                                            .testTag("sleep_alarm_selected_value")
                                    )
                                }
                            }

                            SegmentedDurationBar(
                                options = SleepAlarmPresets,
                                selectedSeconds = configuredSleepSec,
                                accentColor = SleepingStart,
                                onSelect = onUpdateSleepAlarmDelay
                            )

                            // Sleek Custom Delay Stepper
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(11.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .clickable(enabled = configuredSleepSec > 30L) {
                                                val next = if (configuredSleepSec <= 60L) 30L else (configuredSleepSec - 60L).coerceAtLeast(60L)
                                                onUpdateSleepAlarmDelay(next)
                                            }
                                            .testTag("sleep_alarm_decrease_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Remove,
                                                contentDescription = "Decrease inactivity time",
                                                tint = if (configuredSleepSec > 30L) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "CUSTOM",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.8.sp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = configuredSleepLabel,
                                            style = TabularNumericStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(11.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .clickable(enabled = configuredSleepSec < 3600L) {
                                                val next = if (configuredSleepSec < 60L) 60L else (configuredSleepSec + 60L).coerceAtMost(3600L)
                                                onUpdateSleepAlarmDelay(next)
                                            }
                                            .testTag("sleep_alarm_increase_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Add,
                                                contentDescription = "Increase inactivity time",
                                                tint = if (configuredSleepSec < 3600L) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Surface(
                                        shape = RoundedCornerShape(13.dp),
                                        color = if (isTestingChime) SleepingStart else SleepingStart.copy(alpha = 0.13f),
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = SleepingStart.copy(alpha = if (isTestingChime) 0.9f else 0.35f)
                                        ),
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(13.dp))
                                            .clickable { toggleSoundTest() }
                                            .testTag("sleep_chime_sound_test_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (isTestingChime) {
                                                    Icons.Rounded.Stop
                                                } else if (uiState.sleepAlarmSoundEnabled) {
                                                    Icons.Rounded.VolumeUp
                                                } else {
                                                    Icons.Rounded.VolumeOff
                                                },
                                                contentDescription = if (isTestingChime) {
                                                    "Stop twilight chime test"
                                                } else {
                                                    "Test twilight chime sound"
                                                },
                                                tint = if (isTestingChime) {
                                                    Color.White
                                                } else if (uiState.sleepAlarmSoundEnabled) {
                                                    SleepingStart
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = "Twilight Chime & Vibration",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(end = 8.dp)
                                    )
                                }
                                Switch(
                                    checked = uiState.sleepAlarmSoundEnabled,
                                    onCheckedChange = onToggleSleepAlarmSound,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = SleepingStart
                                    ),
                                    modifier = Modifier.testTag("sleep_alarm_sound_toggle")
                                )
                            }
                        }
                    }
                }

                // 5. Stationary Movement Auto-End Card
                item {
                    StationaryAutoEndCard(
                        stationaryAutoEndSeconds = uiState.stationaryAutoEndSeconds,
                        onUpdateStationarySeconds = onUpdateStationaryAutoEnd
                    )
                }

                // Section: System & Reliability
                item { AutoTrackingSectionHeader("System & Reliability") }

                // 6. Permissions Grid Card
                item {
                    TrackingPermissionsCard(
                        hasLocationPermission = hasLocationPermission,
                        hasMotionPermission = hasMotionPermission,
                        hasNotificationPermission = hasNotificationPermission,
                        onRequestMissingPermissions = {
                            val missing = collectMissingPermissions()
                            if (missing.isNotEmpty()) {
                                permissionLauncher.launch(missing.toTypedArray())
                            }
                        },
                        onOpenAppSettings = { openAppSettings() }
                    )
                }

                // 7. Battery & Reliability Card
                item {
                    BatteryOptimizationCard(
                        isIgnoringBatteryOptimizations = isIgnoringBatteryOpt,
                        batterySaverEnabled = uiState.batterySaverTrackingEnabled,
                        onToggleBatterySaver = onToggleBatterySaver,
                        onOpenBatterySettings = { openBatteryOptimizationSettings() }
                    )
                }

                // Section: Privacy & Controls
                item { AutoTrackingSectionHeader("Privacy & Detection") }

                // 8. Privacy & Detection Controls Card
                item {
                    ActivityPrivacyControlsCard(
                        autoSleepEnabled = uiState.autoSleepDetectionEnabled,
                        autoMovementEnabled = uiState.autoMovementDetectionEnabled,
                        recordGpsRoutesEnabled = uiState.recordGpsRoutesEnabled,
                        cloudSyncEnabled = uiState.cloudActivitySyncEnabled,
                        onToggleAutoSleep = onToggleAutoSleep,
                        onToggleAutoMovement = onToggleAutoMovement,
                        onToggleRecordGpsRoutes = onToggleRecordGpsRoutes,
                        onToggleCloudSync = onToggleCloudSync,
                        onClearGpsRoutes = onClearGpsRoutes,
                        onClearUnconfirmedSessions = onClearUnconfirmedSessions
                    )
                }

                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }
}

@Composable
private fun TelemetryMetricCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier.padding(horizontal = 4.dp)
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.sp,
                letterSpacing = 0.6.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Text(
            text = value,
            style = TabularNumericStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
