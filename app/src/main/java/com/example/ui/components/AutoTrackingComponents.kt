package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.model.ActivityType
import com.example.domain.model.RoutePoint
import com.example.service.AutoActivityEngine
import com.example.service.AutoTrackingLiveState
import com.example.service.AutoTrackingPrompt
import com.example.ui.theme.CyclingStart
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.RunningStart
import com.example.ui.theme.SleepingStart
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TabularNumericStyle
import com.example.ui.theme.WalkingStart
import com.example.ui.theme.WarningAmber
import com.example.util.GeoUtils
import java.util.Locale

@Composable
private fun TelemetryMiniChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = TabularNumericStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
fun LiveRoutePathCanvas(
    routePoints: List<RoutePoint>,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (routePoints.size < 2) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(74.dp)
                        .padding(horizontal = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Route,
                        contentDescription = null,
                        tint = accentColor.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (routePoints.isEmpty()) "No GPS route points saved" else "GPS anchor locked • Move to trace route",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .padding(14.dp)
                ) {
                    val minLat = routePoints.minOf { it.lat }
                    val maxLat = routePoints.maxOf { it.lat }
                    val minLng = routePoints.minOf { it.lng }
                    val maxLng = routePoints.maxOf { it.lng }
                    val latSpan = (maxLat - minLat).coerceAtLeast(0.00015)
                    val lngSpan = (maxLng - minLng).coerceAtLeast(0.00015)

                    fun toOffset(pt: RoutePoint): Offset {
                        val x = ((pt.lng - minLng) / lngSpan).toFloat().coerceIn(0f, 1f) * size.width
                        val y = (1f - ((pt.lat - minLat) / latSpan).toFloat().coerceIn(0f, 1f)) * size.height
                        return Offset(x, y)
                    }

                    val path = Path()
                    val first = toOffset(routePoints.first())
                    path.moveTo(first.x, first.y)
                    for (i in 1 until routePoints.size) {
                        val next = toOffset(routePoints[i])
                        path.lineTo(next.x, next.y)
                    }

                    drawPath(
                        path = path,
                        color = accentColor,
                        style = Stroke(
                            width = 3.5.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )

                    val last = toOffset(routePoints.last())
                    drawCircle(color = SuccessGreen, radius = 5.dp.toPx(), center = first)
                    drawCircle(color = Color.White, radius = 6.dp.toPx(), center = last)
                    drawCircle(color = accentColor, radius = 4.dp.toPx(), center = last)
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    Text(
                        text = "${routePoints.size} GPS pts",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

/**
 * Global flat Material 3 prompt host for non-blocking background activity confirmations
 * and completed session reviews. Ignoring or dismissing keeps the session saved as unconfirmed.
 */
@Composable
fun AutoTrackingPromptHost(
    liveState: AutoTrackingLiveState,
    onConfirmActiveSleep: () -> Unit,
    onClassifyActiveMovement: (ActivityType) -> Unit,
    onDiscardActiveSession: () -> Unit,
    onKeepUnconfirmed: () -> Unit,
    onConfirmReviewedSession: (Long, ActivityType) -> Unit,
    onDiscardReviewedSession: (Long) -> Unit,
    onOpenActivityReview: () -> Unit
) {
    when (val prompt = liveState.activePrompt) {
        is AutoTrackingPrompt.SleepDetectedRecording -> {
            SleepRecordingPromptDialog(
                prompt = prompt,
                isAlarmRinging = liveState.isAlarmRinging,
                onConfirmSleep = onConfirmActiveSleep,
                onDiscard = onDiscardActiveSession,
                onKeepUnconfirmed = onKeepUnconfirmed
            )
        }
        is AutoTrackingPrompt.MovementDetectedRecording -> {
            MovementRecordingPromptDialog(
                prompt = prompt,
                onConfirmType = onClassifyActiveMovement,
                onDiscard = onDiscardActiveSession,
                onKeepUnconfirmed = onKeepUnconfirmed
            )
        }
        is AutoTrackingPrompt.SessionReadyForReview -> {
            SessionReviewPromptDialog(
                prompt = prompt,
                onConfirmType = { type -> onConfirmReviewedSession(prompt.sessionId, type) },
                onDiscard = { onDiscardReviewedSession(prompt.sessionId) },
                onReviewLater = onOpenActivityReview,
                onDismissKeepUnconfirmed = onKeepUnconfirmed
            )
        }
        null -> Unit
    }
}

@Composable
private fun SleepRecordingPromptDialog(
    prompt: AutoTrackingPrompt.SleepDetectedRecording,
    isAlarmRinging: Boolean,
    onConfirmSleep: () -> Unit,
    onDiscard: () -> Unit,
    onKeepUnconfirmed: () -> Unit
) {
    val displayedDuration = AutoActivityEngine.formatInactivityDuration(
        prompt.inactiveSeconds.coerceAtLeast(prompt.thresholdSeconds)
    )
    val pulseScale = if (isAlarmRinging) {
        val transition = rememberInfiniteTransition(label = "sleep_icon_pulse")
        val value by transition.animateFloat(
            initialValue = 1f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "sleep_pulse_scale"
        )
        value
    } else 1f

    Dialog(
        onDismissRequest = onKeepUnconfirmed,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 390.dp)
                .testTag("sleep_alarm_prompt_dialog")
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 22.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = SleepingStart.copy(alpha = 0.12f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (isAlarmRinging) WarningAmber else SleepingStart)
                        )
                        Text(
                            text = if (isAlarmRinging) "RECORDING SLEEP • CHIME" else "RECORDING SLEEP",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            letterSpacing = 0.8.sp,
                            fontWeight = FontWeight.Bold,
                            color = SleepingStart
                        )
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(60.dp)
                        .scale(pulseScale)
                        .clip(RoundedCornerShape(16.dp))
                        .background(SleepingStart.copy(alpha = 0.12f))
                ) {
                    Icon(
                        imageVector = if (isAlarmRinging) Icons.Rounded.Alarm else Icons.Rounded.NightsStay,
                        contentDescription = null,
                        tint = SleepingStart,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Text(
                    text = "Possible Sleep Detected",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp)
                        ) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = SleepingStart, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Still $displayedDuration",
                                style = TabularNumericStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp)
                        ) {
                            Icon(
                                imageVector = if (prompt.phoneInSleepMode) Icons.Rounded.Bedtime else Icons.Rounded.PhoneAndroid,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${(prompt.confidenceScore * 100).toInt()}% match",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (prompt.signalSummary.isNotBlank()) {
                    Text(
                        text = prompt.signalSummary,
                        style = MaterialTheme.typography.labelSmall,
                        color = SleepingStart,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Medium
                    )
                }

                Text(
                    text = "Recording already started in the background with GPS off. Confirm now, discard if awake, or ignore to review later.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp
                )

                Button(
                    onClick = onConfirmSleep,
                    colors = ButtonDefaults.buttonColors(containerColor = SleepingStart, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("sleep_prompt_accept_button")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Confirm Sleep", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onDiscard,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sleep_prompt_reject_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("I'm Awake • Discard", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                }

                TextButton(
                    onClick = onKeepUnconfirmed,
                    modifier = Modifier.testTag("sleep_prompt_keep_unconfirmed_button")
                ) {
                    Text("Keep Recording (Review Later)", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun MovementRecordingPromptDialog(
    prompt: AutoTrackingPrompt.MovementDetectedRecording,
    onConfirmType: (ActivityType) -> Unit,
    onDiscard: () -> Unit,
    onKeepUnconfirmed: () -> Unit
) {
    var selectedType by remember(prompt.suggestedType) { mutableStateOf(prompt.suggestedType) }
    val activeAccent = activityAccentColor(selectedType)

    Dialog(
        onDismissRequest = onKeepUnconfirmed,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 390.dp)
                .testTag("activity_detected_prompt_dialog")
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 22.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = activeAccent.copy(alpha = 0.12f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(activeAccent)
                        )
                        Text(
                            text = "RECORDING IN BACKGROUND",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            letterSpacing = 0.8.sp,
                            fontWeight = FontWeight.Bold,
                            color = activeAccent
                        )
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(60.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(activeAccent.copy(alpha = 0.12f))
                ) {
                    Icon(activityIcon(selectedType), contentDescription = null, tint = activeAccent, modifier = Modifier.size(30.dp))
                }

                Text(
                    text = "Recording ${selectedType.displayName}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp)
                        ) {
                            Icon(Icons.Rounded.Route, contentDescription = null, tint = activeAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (prompt.distanceMeters >= 1.0) "~${"%.0f".format(Locale.US, prompt.distanceMeters)}m" else "Cadence lock",
                                style = TabularNumericStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                maxLines = 1
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp)
                        ) {
                            Icon(Icons.Rounded.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${"%.1f".format(Locale.US, prompt.speedKmh)} km/h",
                                style = TabularNumericStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                maxLines = 1
                            )
                        }
                    }
                }

                Text(
                    text = "Your route, distance, and duration are already being recorded. Confirm the activity type or ignore to review later.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp
                )

                MovementTypeSelectorRow(
                    selectedType = selectedType,
                    onSelect = { selectedType = it }
                )

                Button(
                    onClick = { onConfirmType(selectedType) },
                    colors = ButtonDefaults.buttonColors(containerColor = activeAccent, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("activity_detected_confirm_button")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Confirm ${selectedType.displayName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onDiscard,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("activity_detected_dismiss_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Not an Activity • Discard", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                }

                TextButton(
                    onClick = onKeepUnconfirmed,
                    modifier = Modifier.testTag("activity_detected_keep_unconfirmed_button")
                ) {
                    Text("Keep Recording (Review Later)", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun SessionReviewPromptDialog(
    prompt: AutoTrackingPrompt.SessionReadyForReview,
    onConfirmType: (ActivityType) -> Unit,
    onDiscard: () -> Unit,
    onReviewLater: () -> Unit,
    onDismissKeepUnconfirmed: () -> Unit
) {
    var selectedType by remember(prompt.detectedType) { mutableStateOf(prompt.detectedType) }
    val activeAccent = activityAccentColor(selectedType)

    Dialog(
        onDismissRequest = onDismissKeepUnconfirmed,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 390.dp)
                .testTag("session_ready_review_dialog")
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 22.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = WarningAmber.copy(alpha = 0.14f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Icon(Icons.Rounded.FactCheck, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(14.dp))
                        Text(
                            text = "SESSION SAVED • UNCONFIRMED",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            letterSpacing = 0.8.sp,
                            fontWeight = FontWeight.Bold,
                            color = WarningAmber
                        )
                    }
                }

                Text(
                    text = if (prompt.isSleep) "Confirm Recorded Sleep" else "Classify Recorded Movement",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    TelemetryMiniChip(
                        label = "Duration",
                        value = GeoUtils.formatDurationHms(prompt.activeDurationSec),
                        modifier = Modifier.weight(1f)
                    )
                    if (!prompt.isSleep) {
                        TelemetryMiniChip(
                            label = "Distance",
                            value = "${"%.2f".format(Locale.US, prompt.distanceMiles)} mi",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text(
                    text = if (prompt.isSleep) {
                        "Your sleep session ended automatically and was preserved as unconfirmed."
                    } else {
                        "Movement ended after a stationary period and was preserved as unconfirmed."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp
                )

                if (!prompt.isSleep) {
                    MovementTypeSelectorRow(
                        selectedType = selectedType,
                        onSelect = { selectedType = it }
                    )
                }

                Button(
                    onClick = { onConfirmType(if (prompt.isSleep) ActivityType.SLEEPING else selectedType) },
                    colors = ButtonDefaults.buttonColors(containerColor = activeAccent, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("review_prompt_confirm_button")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (prompt.isSleep) "Confirm Sleep" else "Confirm as ${selectedType.displayName}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onDiscard,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, EmergencyRed.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("review_prompt_discard_button")
                    ) {
                        Text("Discard", color = EmergencyRed, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = onReviewLater,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("review_prompt_open_review_button")
                    ) {
                        Text("Open Review", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
internal fun MovementTypeSelectorRow(
    selectedType: ActivityType,
    onSelect: (ActivityType) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        listOf(ActivityType.WALKING, ActivityType.RUNNING, ActivityType.CYCLING).forEach { choice ->
            val isSelected = selectedType == choice
            val accent = activityAccentColor(choice)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isSelected) accent.copy(alpha = 0.13f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 60.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelect(choice) }
                    .testTag("detected_choice_${choice.firestoreValue.lowercase()}")
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
                ) {
                    Icon(
                        imageVector = activityIcon(choice),
                        contentDescription = null,
                        tint = if (isSelected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = choice.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) accent else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

internal fun activityIcon(type: ActivityType) = when (type) {
    ActivityType.RUNNING -> Icons.AutoMirrored.Rounded.DirectionsRun
    ActivityType.WALKING -> Icons.AutoMirrored.Rounded.DirectionsWalk
    ActivityType.CYCLING -> Icons.AutoMirrored.Rounded.DirectionsBike
    ActivityType.SLEEPING -> Icons.Rounded.Bedtime
    ActivityType.NONE -> Icons.Rounded.Sensors
}

internal fun activityAccentColor(type: ActivityType): Color = when (type) {
    ActivityType.RUNNING -> RunningStart
    ActivityType.WALKING -> WalkingStart
    ActivityType.CYCLING -> CyclingStart
    ActivityType.SLEEPING -> SleepingStart
    ActivityType.NONE -> IndigoPrimary
}
