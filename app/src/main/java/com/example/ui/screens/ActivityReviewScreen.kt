package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.ActivityConfirmationStatus
import com.example.domain.model.ActivityType
import com.example.domain.model.RecordedActivitySession
import com.example.ui.components.LiveRoutePathCanvas
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.activityAccentColor
import com.example.ui.components.activityIcon
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.SleepingStart
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TabularNumericStyle
import com.example.ui.theme.WarningAmber
import com.example.util.GeoUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class ActivityReviewFilter(val label: String) {
    NEEDS_REVIEW("Needs Review"),
    ALL("All"),
    CONFIRMED("Confirmed"),
    SLEEP("Sleep"),
    MOVEMENT("Movement")
}

@Composable
fun ActivityReviewScreen(
    sessions: List<RecordedActivitySession>,
    isSyncing: Boolean,
    cloudSyncEnabled: Boolean,
    onBack: () -> Unit,
    onConfirmOrReclassify: (Long, ActivityType) -> Unit,
    onDiscardSession: (Long) -> Unit,
    onSyncNow: () -> Unit
) {
    val unconfirmedCount = remember(sessions) {
        sessions.count { it.confirmationStatus == ActivityConfirmationStatus.UNCONFIRMED }
    }
    var activeFilter by remember {
        mutableStateOf(
            if (unconfirmedCount > 0) ActivityReviewFilter.NEEDS_REVIEW else ActivityReviewFilter.ALL
        )
    }
    LaunchedEffect(unconfirmedCount) {
        if (activeFilter == ActivityReviewFilter.NEEDS_REVIEW && unconfirmedCount == 0 && sessions.isNotEmpty()) {
            activeFilter = ActivityReviewFilter.ALL
        }
    }

    val filtered = remember(sessions, activeFilter) {
        when (activeFilter) {
            ActivityReviewFilter.NEEDS_REVIEW -> sessions.filter { it.confirmationStatus == ActivityConfirmationStatus.UNCONFIRMED }
            ActivityReviewFilter.ALL -> sessions
            ActivityReviewFilter.CONFIRMED -> sessions.filter { it.confirmationStatus == ActivityConfirmationStatus.CONFIRMED }
            ActivityReviewFilter.SLEEP -> sessions.filter { it.activityType == ActivityType.SLEEPING }
            ActivityReviewFilter.MOVEMENT -> sessions.filter { it.activityType != ActivityType.SLEEPING }
        }
    }

    Scaffold(
        topBar = {
            SubScreenTopBar(
                title = "Activity Review",
                onBack = onBack,
                actions = {
                    IconButton(
                        onClick = onSyncNow,
                        enabled = !isSyncing,
                        modifier = Modifier.testTag("activity_review_sync_button")
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Sync sessions"
                            )
                        }
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .testTag("activity_review_screen")
        ) {
            // Summary banner
            item {
                val accent = if (unconfirmedCount > 0) WarningAmber else SuccessGreen
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = accent.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(accent.copy(alpha = 0.16f))
                        ) {
                            Icon(
                                imageVector = if (unconfirmedCount > 0) Icons.Rounded.FactCheck else Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (unconfirmedCount > 0) {
                                    "$unconfirmedCount session(s) awaiting confirmation"
                                } else {
                                    "All recorded sessions reviewed"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (unconfirmedCount > 0) {
                                    "Confirm or reclassify sessions to add them to your daily and weekly totals."
                                } else {
                                    "Auto-recorded sessions you don't answer immediately are preserved here."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Filter Chips Row
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    ActivityReviewFilter.entries.forEach { filter ->
                        val isSelected = activeFilter == filter
                        val label = if (filter == ActivityReviewFilter.NEEDS_REVIEW && unconfirmedCount > 0) {
                            "${filter.label} ($unconfirmedCount)"
                        } else {
                            filter.label
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { activeFilter = filter }
                                .testTag("review_filter_${filter.name.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Sensors,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "No sessions in this view",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "When automatic sleep or movement detection records a session in the background, it appears here for review.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { session ->
                    ActivityReviewSessionCard(
                        session = session,
                        cloudSyncEnabled = cloudSyncEnabled,
                        onConfirmOrReclassify = { newType -> onConfirmOrReclassify(session.id, newType) },
                        onDiscard = { onDiscardSession(session.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ActivityReviewSessionCard(
    session: RecordedActivitySession,
    cloudSyncEnabled: Boolean,
    onConfirmOrReclassify: (ActivityType) -> Unit,
    onDiscard: () -> Unit
) {
    val isUnconfirmed = session.confirmationStatus == ActivityConfirmationStatus.UNCONFIRMED
    var selectedType by remember(session.id, session.activityType) { mutableStateOf(session.activityType) }
    val accent = activityAccentColor(selectedType)
    val dateFormat = remember { SimpleDateFormat("EEE, dd MMM • HH:mm", Locale.US) }
    val timeRangeText = remember(session.startedAtMs, session.endedAtMs) {
        val start = dateFormat.format(Date(session.startedAtMs))
        val endTime = SimpleDateFormat("HH:mm", Locale.US).format(Date(session.endedAtMs))
        "$start – $endTime"
    }
    val avgKmh = session.avgSpeedMps * 3.6
    val choices = listOf(ActivityType.WALKING, ActivityType.RUNNING, ActivityType.CYCLING, ActivityType.SLEEPING)

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (isUnconfirmed) 1.3.dp else 1.dp,
            color = if (isUnconfirmed) WarningAmber.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("review_session_card_${session.id}")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            // Top header: icon + title + status badge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(accent.copy(alpha = 0.14f))
                    ) {
                        Icon(
                            imageVector = activityIcon(selectedType),
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = selectedType.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = timeRangeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isUnconfirmed) WarningAmber.copy(alpha = 0.16f) else SuccessGreen.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = if (isUnconfirmed) "Unconfirmed" else "Confirmed",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isUnconfirmed) WarningAmber else SuccessGreen,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            // Metrics strip
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ReviewMetricPill(
                    label = "Duration",
                    value = GeoUtils.formatDurationHms(session.activeDurationSec),
                    modifier = Modifier.weight(1f)
                )
                if (selectedType != ActivityType.SLEEPING) {
                    ReviewMetricPill(
                        label = "Distance",
                        value = "${"%.2f".format(Locale.US, session.distanceMiles)} mi",
                        modifier = Modifier.weight(1f)
                    )
                    ReviewMetricPill(
                        label = "Avg Speed",
                        value = "${"%.1f".format(Locale.US, avgKmh)} km/h",
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    ReviewMetricPill(
                        label = "Confidence",
                        value = "${(session.confidenceScore * 100).toInt()}%",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Signal summary & sync metadata row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = session.signalSummary.ifBlank {
                        if (session.autoDetected) "Automatically recorded in background" else "Manually recorded"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        imageVector = if (session.syncedToCloud) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                        contentDescription = null,
                        tint = if (session.syncedToCloud) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = when {
                            session.syncedToCloud -> "Synced"
                            !cloudSyncEnabled -> "Local only"
                            else -> "Sync pending"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (session.routePoints.size >= 2) {
                LiveRoutePathCanvas(
                    routePoints = session.routePoints,
                    accentColor = accent
                )
            }

            // Classification chips (Walking, Running, Cycling, Sleep)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                choices.forEach { choice ->
                    val chosen = selectedType == choice
                    val choiceColor = if (choice == ActivityType.SLEEPING) SleepingStart else activityAccentColor(choice)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (chosen) choiceColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(
                            width = if (chosen) 1.4.dp else 1.dp,
                            color = if (chosen) choiceColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedType = choice }
                            .testTag("review_type_${session.id}_${choice.firestoreValue.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)) {
                            Text(
                                text = if (choice == ActivityType.SLEEPING) "Sleep" else choice.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium,
                                color = if (chosen) choiceColor else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Confirm / Update & Discard Action Row
            val hasTypeChange = selectedType != session.activityType
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isUnconfirmed || hasTypeChange) {
                    Button(
                        onClick = { onConfirmOrReclassify(selectedType) },
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(48.dp)
                            .testTag("review_confirm_${session.id}")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isUnconfirmed) "Confirm ${selectedType.displayName}" else "Save as ${selectedType.displayName}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                OutlinedButton(
                    onClick = onDiscard,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, EmergencyRed.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .weight(if (isUnconfirmed || hasTypeChange) 0.9f else 1f)
                        .height(48.dp)
                        .testTag("review_discard_${session.id}")
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = EmergencyRed, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isUnconfirmed) "Discard" else "Delete",
                        color = EmergencyRed,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun ReviewMetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = TabularNumericStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
