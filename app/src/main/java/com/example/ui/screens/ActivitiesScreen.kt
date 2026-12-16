package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.domain.model.ActivityConfirmationStatus
import com.example.domain.model.ActivitySummary
import com.example.domain.model.ActivityType
import com.example.service.AutoTrackingLiveState
import com.example.ui.components.IsabiModalDialog
import com.example.ui.components.LiveRoutePathCanvas
import com.example.ui.components.activityAccentColor
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.CyclingEnd
import com.example.ui.theme.CyclingStart
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.RunningEnd
import com.example.ui.theme.RunningStart
import com.example.ui.theme.SleepingEnd
import com.example.ui.theme.SleepingStart
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TabularNumericStyle
import com.example.ui.theme.WalkingEnd
import com.example.ui.theme.WalkingStart
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.ActivitiesUiState
import com.example.util.GeoUtils
import java.util.Locale

@Composable
fun ActivitiesScreen(
    summary: ActivitySummary,
    uiState: ActivitiesUiState,
    autoTrackingLive: AutoTrackingLiveState = AutoTrackingLiveState(),
    unconfirmedCount: Int = 0,
    onToggleActivity: (ActivityType) -> Unit,
    onOpenAutoTracking: () -> Unit = {},
    onOpenActivityReview: () -> Unit = {},
    onPauseActivity: () -> Unit = {},
    onContinueActivity: () -> Unit = {},
    onEndActivity: () -> Unit = {},
    onOpenCoach: () -> Unit,
    onOpenHistory: () -> Unit,
    onResetAll: () -> Unit,
    onPermissionDenied: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    var pendingActivityType by remember { mutableStateOf<ActivityType?>(null) }
    var showResetDialog by remember { mutableStateOf(false) }

    val trackingPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val locGranted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

        val pending = pendingActivityType
        pendingActivityType = null
        if (pending != null) {
            val locationGranted = pending == ActivityType.SLEEPING || locGranted
            if (locationGranted) {
                onToggleActivity(pending)
            } else {
                onPermissionDenied("Location permission is required to track ${pending.displayName.lowercase()} distance.")
            }
        }
    }

    fun collectMissingPermissions(needsLocation: Boolean, needsMotion: Boolean): List<String> {
        val required = mutableListOf<String>()
        if (needsLocation) {
            val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
            if (!hasFine && !hasCoarse) {
                required += Manifest.permission.ACCESS_FINE_LOCATION
                required += Manifest.permission.ACCESS_COARSE_LOCATION
            }
        }
        if (needsMotion && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val hasAct = ContextCompat.checkSelfPermission(context, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED
            if (!hasAct) {
                required += Manifest.permission.ACTIVITY_RECOGNITION
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasNotif = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            if (!hasNotif) {
                required += Manifest.permission.POST_NOTIFICATIONS
            }
        }
        return required
    }

    fun requestAndToggle(type: ActivityType) {
        val currentActive = ActivityType.fromRaw(summary.activeType)
        if (currentActive == type) {
            onToggleActivity(type)
            return
        }
        val missing = collectMissingPermissions(
            needsLocation = type != ActivityType.SLEEPING,
            needsMotion = type != ActivityType.SLEEPING
        )
        if (missing.isEmpty()) {
            onToggleActivity(type)
        } else {
            pendingActivityType = type
            trackingPermissionLauncher.launch(missing.toTypedArray())
        }
    }

    val activeType = ActivityType.fromRaw(summary.activeType)
    val livePulse = rememberInfiniteTransition(label = "active_session_pulse")
    val liveDotAlpha by livePulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "live_dot"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Clean Webapp Header Row: "Activities" + AI Analysis & History Square Icon Buttons
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.activitiesTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val isAutoOn = uiState.autoTrackingEnabled
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isAutoOn) SuccessGreen.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (isAutoOn) SuccessGreen.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onOpenAutoTracking() }
                                .testTag("activities_auto_tracking_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Sensors,
                                    contentDescription = "Automatic Activity Tracking",
                                    tint = if (isAutoOn) SuccessGreen else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(22.dp)
                                )
                                if (isAutoOn) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(7.dp)
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(SuccessGreen)
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onOpenCoach() }
                                .testTag("activities_ai_analysis_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = strings.aiCoachTitle,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onOpenHistory() }
                                .testTag("activities_history_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = "Activity History",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Flat Material 3 Unconfirmed Sessions Review Banner
            if (unconfirmedCount > 0) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = WarningAmber.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onOpenActivityReview() }
                            .testTag("activities_unconfirmed_review_banner")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(WarningAmber.copy(alpha = 0.18f))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FactCheck,
                                    contentDescription = "Review Unconfirmed Activities",
                                    tint = WarningAmber,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "$unconfirmedCount unconfirmed session${if (unconfirmedCount == 1) "" else "s"} ready to review",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Confirm or reclassify auto-recorded activities",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Live Active Session Strip with GPS Route, Speed, Duration, Steps & Pause/Resume Controls
            item {
                AnimatedVisibility(
                    visible = activeType != ActivityType.NONE,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    val accentColor = if (summary.isPaused) WarningAmber else activityAccentColor(activeType)
                    val speedKmh = summary.currentSpeedMps * 3.6
                    val avgSpeedKmh = if (uiState.activeElapsedSeconds > 0L && activeType != ActivityType.SLEEPING) {
                        (summary.activeDistanceMiles * 1.609344) / (uiState.activeElapsedSeconds / 3600.0)
                    } else 0.0

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = accentColor.copy(alpha = 0.12f),
                        border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("active_session_live_card")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .alpha(if (summary.isPaused) 1f else liveDotAlpha)
                                            .clip(CircleShape)
                                            .background(accentColor)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = if (summary.isPaused) {
                                                    "${strings.activityTypeLabel(activeType)} • Paused"
                                                } else {
                                                    "${strings.activityTypeLabel(activeType)} ${strings.inProgressSuffix}"
                                                },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            if (summary.confirmationStatus == ActivityConfirmationStatus.UNCONFIRMED) {
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = WarningAmber.copy(alpha = 0.18f)
                                                ) {
                                                    Text(
                                                        text = "Unconfirmed",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = WarningAmber,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = GeoUtils.formatDurationHms(uiState.activeElapsedSeconds),
                                            style = TabularNumericStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                                            color = accentColor
                                        )
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (activeType != ActivityType.SLEEPING) {
                                        OutlinedButton(
                                            onClick = {
                                                if (summary.isPaused) onContinueActivity() else onPauseActivity()
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("active_session_pause_resume_button")
                                        ) {
                                            Icon(
                                                imageVector = if (summary.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                                contentDescription = if (summary.isPaused) "Continue" else "Pause",
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(if (summary.isPaused) "Continue" else "Pause", fontSize = 12.sp)
                                        }
                                    }
                                    Button(
                                        onClick = { onEndActivity() },
                                        colors = ButtonDefaults.buttonColors(containerColor = EmergencyRed, contentColor = Color.White),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("active_session_stop_button")
                                    ) {
                                        Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(strings.stopLabel, fontSize = 12.sp)
                                    }
                                }
                            }

                            if (activeType != ActivityType.SLEEPING) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    LiveMetricTile(
                                        label = "Distance",
                                        value = "${"%.2f".format(Locale.US, summary.activeDistanceMiles)} mi",
                                        modifier = Modifier.weight(1f)
                                    )
                                    LiveMetricTile(
                                        label = "Speed",
                                        value = "${"%.1f".format(Locale.US, speedKmh)} km/h",
                                        modifier = Modifier.weight(1f)
                                    )
                                    LiveMetricTile(
                                        label = "Avg Speed",
                                        value = "${"%.1f".format(Locale.US, avgSpeedKmh)} km/h",
                                        modifier = Modifier.weight(1f)
                                    )
                                    LiveMetricTile(
                                        label = "Steps",
                                        value = "${maxOf(summary.stepCount, autoTrackingLive.liveStepCount)}",
                                        modifier = Modifier.weight(0.9f)
                                    )
                                }

                                LiveRoutePathCanvas(
                                    routePoints = summary.routePoints,
                                    accentColor = accentColor
                                )
                            }
                        }
                    }
                }
            }

            // 4 Split 50/50 Photographic Activity Cards matching care.isabi.cloud/activities
            item {
                val runningActive = activeType == ActivityType.RUNNING
                val walkingActive = activeType == ActivityType.WALKING
                val cyclingActive = activeType == ActivityType.CYCLING
                val sleepingActive = activeType == ActivityType.SLEEPING

                val sleepDisplay = if (sleepingActive) {
                    GeoUtils.formatDurationHms(uiState.sleepElapsedSeconds)
                } else {
                    val hrs = summary.totalSleepMinutes / 60
                    val mins = summary.totalSleepMinutes % 60
                    if (hrs > 0) "${hrs}h ${mins}m" else "${mins}m"
                }

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val isWide = maxWidth >= 680.dp
                    if (isWide) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                SplitActivityCard(
                                    title = strings.runningLabel,
                                    primaryMetric = "%.1f".format(if (runningActive) summary.activeDistanceMiles else summary.totalRunningMiles),
                                    totalLabel = "${strings.runningLabel}: ${"%.1f".format(summary.totalRunningMiles)} mi",
                                    isActive = runningActive,
                                    startColor = RunningStart,
                                    endColor = RunningEnd,
                                    imageRes = R.drawable.img_activity_running,
                                    onToggle = { requestAndToggle(ActivityType.RUNNING) },
                                    onTotalClick = onOpenHistory,
                                    modifier = Modifier.weight(1f),
                                    testTag = "activity_card_running"
                                )
                                SplitActivityCard(
                                    title = strings.walkingLabel,
                                    primaryMetric = "%.1f".format(if (walkingActive) summary.activeDistanceMiles else summary.totalWalkingMiles),
                                    totalLabel = "${strings.walkingLabel}: ${"%.1f".format(summary.totalWalkingMiles)} mi",
                                    isActive = walkingActive,
                                    startColor = WalkingStart,
                                    endColor = WalkingEnd,
                                    imageRes = R.drawable.img_activity_walking,
                                    onToggle = { requestAndToggle(ActivityType.WALKING) },
                                    onTotalClick = onOpenHistory,
                                    modifier = Modifier.weight(1f),
                                    testTag = "activity_card_walking"
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                SplitActivityCard(
                                    title = strings.cyclingLabel,
                                    primaryMetric = "%.1f".format(if (cyclingActive) summary.activeDistanceMiles else summary.totalCyclingMiles),
                                    totalLabel = "${strings.cyclingLabel}: ${"%.1f".format(summary.totalCyclingMiles)} mi",
                                    isActive = cyclingActive,
                                    startColor = CyclingStart,
                                    endColor = CyclingEnd,
                                    imageRes = R.drawable.img_activity_cycling,
                                    onToggle = { requestAndToggle(ActivityType.CYCLING) },
                                    onTotalClick = onOpenHistory,
                                    modifier = Modifier.weight(1f),
                                    testTag = "activity_card_cycling"
                                )
                                SplitActivityCard(
                                    title = strings.sleepingLabel,
                                    primaryMetric = sleepDisplay,
                                    totalLabel = "${strings.sleepingLabel}: ${summary.totalSleepMinutes} mins",
                                    isActive = sleepingActive,
                                    startColor = SleepingStart,
                                    endColor = SleepingEnd,
                                    imageRes = R.drawable.img_activity_sleeping,
                                    onToggle = { requestAndToggle(ActivityType.SLEEPING) },
                                    onTotalClick = onOpenHistory,
                                    modifier = Modifier.weight(1f),
                                    testTag = "activity_card_sleeping"
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            SplitActivityCard(
                                title = strings.runningLabel,
                                primaryMetric = "%.1f".format(if (runningActive) summary.activeDistanceMiles else summary.totalRunningMiles),
                                totalLabel = "${strings.runningLabel}: ${"%.1f".format(summary.totalRunningMiles)} mi",
                                isActive = runningActive,
                                startColor = RunningStart,
                                endColor = RunningEnd,
                                imageRes = R.drawable.img_activity_running,
                                onToggle = { requestAndToggle(ActivityType.RUNNING) },
                                onTotalClick = onOpenHistory,
                                testTag = "activity_card_running"
                            )
                            SplitActivityCard(
                                title = strings.walkingLabel,
                                primaryMetric = "%.1f".format(if (walkingActive) summary.activeDistanceMiles else summary.totalWalkingMiles),
                                totalLabel = "${strings.walkingLabel}: ${"%.1f".format(summary.totalWalkingMiles)} mi",
                                isActive = walkingActive,
                                startColor = WalkingStart,
                                endColor = WalkingEnd,
                                imageRes = R.drawable.img_activity_walking,
                                onToggle = { requestAndToggle(ActivityType.WALKING) },
                                onTotalClick = onOpenHistory,
                                testTag = "activity_card_walking"
                            )
                            SplitActivityCard(
                                title = strings.cyclingLabel,
                                primaryMetric = "%.1f".format(if (cyclingActive) summary.activeDistanceMiles else summary.totalCyclingMiles),
                                totalLabel = "${strings.cyclingLabel}: ${"%.1f".format(summary.totalCyclingMiles)} mi",
                                isActive = cyclingActive,
                                startColor = CyclingStart,
                                endColor = CyclingEnd,
                                imageRes = R.drawable.img_activity_cycling,
                                onToggle = { requestAndToggle(ActivityType.CYCLING) },
                                onTotalClick = onOpenHistory,
                                testTag = "activity_card_cycling"
                            )
                            SplitActivityCard(
                                title = strings.sleepingLabel,
                                primaryMetric = sleepDisplay,
                                totalLabel = "${strings.sleepingLabel}: ${summary.totalSleepMinutes} mins",
                                isActive = sleepingActive,
                                startColor = SleepingStart,
                                endColor = SleepingEnd,
                                imageRes = R.drawable.img_activity_sleeping,
                                onToggle = { requestAndToggle(ActivityType.SLEEPING) },
                                onTotalClick = onOpenHistory,
                                testTag = "activity_card_sleeping"
                            )
                        }
                    }
                }
            }
        }

        // Bottom-right Circular Red Trash/Reset FAB matching care.isabi.cloud/activities
        FloatingActionButton(
            onClick = { showResetDialog = true },
            shape = CircleShape,
            containerColor = EmergencyRed,
            contentColor = Color.White,
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 22.dp)
                .size(54.dp)
                .testTag("activities_reset_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Reset All Activity Data",
                modifier = Modifier.size(24.dp)
            )
        }
    }

    if (showResetDialog) {
        IsabiModalDialog(
            onDismissRequest = { showResetDialog = false },
            title = strings.resetActivitiesTitle,
            icon = Icons.Rounded.DeleteOutline,
            accentColor = EmergencyRed,
            body = strings.resetActivitiesBody,
            confirmText = strings.resetLabel,
            onConfirm = {
                showResetDialog = false
                onResetAll()
            },
            dismissText = strings.cancelLabel,
            onDismissAction = { showResetDialog = false }
        )
    }
}

@Composable
private fun SplitActivityCard(
    title: String,
    primaryMetric: String,
    totalLabel: String,
    isActive: Boolean,
    startColor: Color,
    endColor: Color,
    @DrawableRes imageRes: Int,
    onToggle: () -> Unit,
    onTotalClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(176.dp)
            .shadow(elevation = 4.dp, shape = RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .then(
                if (isActive) {
                    Modifier.border(2.5.dp, Color.White, RoundedCornerShape(18.dp))
                } else {
                    Modifier
                }
            )
            .testTag(testTag)
    ) {
        // Left 50% Solid/Gradient Metrics & Controls Panel
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(Brush.linearGradient(listOf(startColor, endColor)))
                .padding(16.dp)
        ) {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = primaryMetric,
                    style = TabularNumericStyle.copy(fontSize = 32.sp, fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onTotalClick() }
                        .padding(vertical = 2.dp)
                ) {
                    Text(
                        text = totalLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.94f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.94f),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            // Crisp White Circular Play / Stop Button
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .shadow(3.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable { onToggle() }
                    .testTag("${testTag}_toggle")
            ) {
                Icon(
                    imageVector = if (isActive) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    contentDescription = if (isActive) "Stop $title" else "Start $title",
                    tint = endColor,
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        // Right 50% Photographic Lifestyle Image
        Image(
            painter = painterResource(id = imageRes),
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )
    }
}

@Composable
private fun LiveMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp,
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
}

