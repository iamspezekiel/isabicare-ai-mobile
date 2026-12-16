package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.ActivityConfirmationStatus
import com.example.domain.model.ActivitySummary
import com.example.domain.model.ActivityType
import com.example.domain.model.DailyActivityLog
import com.example.domain.model.RecordedActivitySession
import com.example.ui.components.LiveRoutePathCanvas
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.activityAccentColor
import com.example.ui.components.activityIcon
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.CyclingStart
import com.example.ui.theme.RunningStart
import com.example.ui.theme.SleepingStart
import com.example.ui.theme.TabularNumericStyle
import com.example.ui.theme.WalkingStart
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.ActivitiesUiState
import com.example.util.GeoUtils
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun ActivityHistoryScreen(
    summary: ActivitySummary,
    dailyLogs: List<DailyActivityLog>,
    uiState: ActivitiesUiState,
    recordedSessions: List<RecordedActivitySession> = emptyList(),
    unconfirmedCount: Int = 0,
    onBack: () -> Unit,
    onAnalyzeWeekly: () -> Unit,
    onOpenCoach: () -> Unit = {},
    onOpenActivityReview: () -> Unit = {},
    onStartActivityCta: () -> Unit
) {
    val strings = LocalAppStrings.current
    val last7Days = remember(dailyLogs) { buildRolling7Days(dailyLogs) }
    var selectedDayIndex by remember { mutableIntStateOf((last7Days.size - 1).coerceAtLeast(0)) }

    val hasAnyActivity = summary.totalRunningMiles > 0.0 ||
        summary.totalWalkingMiles > 0.0 ||
        summary.totalCyclingMiles > 0.0 ||
        summary.totalSleepMinutes > 0L ||
        recordedSessions.isNotEmpty() ||
        last7Days.any {
            it.runningMiles > 0.0 || it.walkingMiles > 0.0 || it.cyclingMiles > 0.0 || it.sleepMinutes > 0L
        }

    Scaffold(
        topBar = {
            SubScreenTopBar(
                title = strings.activityHistoryTitle,
                onBack = onBack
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
        ) {
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    StatSummaryCard(
                        label = strings.runningLabel,
                        value = "${"%.1f".format(summary.totalRunningMiles)} mi",
                        accent = RunningStart,
                        modifier = Modifier.weight(1f)
                    )
                    StatSummaryCard(
                        label = strings.walkAndCycleLabel,
                        value = "${"%.1f".format(summary.totalWalkingMiles + summary.totalCyclingMiles)} mi",
                        accent = WalkingStart,
                        modifier = Modifier.weight(1f)
                    )
                    StatSummaryCard(
                        label = strings.sleepLabel,
                        value = "${"%.1f".format(summary.totalSleepMinutes / 60.0)} hrs",
                        accent = SleepingStart,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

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
                            .testTag("history_unconfirmed_review_banner")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FactCheck,
                                contentDescription = "Open Activity Review",
                                tint = WarningAmber,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "$unconfirmedCount unconfirmed session${if (unconfirmedCount == 1) "" else "s"} pending",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Open Activity Review to confirm, reclassify, or discard",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (!hasAnyActivity) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.surface)
                    ) {
                        val borderColor = MaterialTheme.colorScheme.outline
                        Canvas(modifier = Modifier.matchParentSize()) {
                            drawRoundRect(
                                color = borderColor,
                                cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
                                style = Stroke(
                                    width = 2.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                                )
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BarChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = strings.noActivityYetTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = strings.noActivityYetBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = onStartActivityCta,
                                modifier = Modifier.height(48.dp).testTag("history_start_activity_cta")
                            ) {
                                Text(strings.startAnActivityLabel)
                            }
                        }
                    }
                }
            } else {
                // Interactive Selected Day Strip
                item {
                    val day = last7Days.getOrNull(selectedDayIndex) ?: last7Days.last()
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "${day.fullLabel} Breakdown (tap any day below)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("Run: ${"%.2f".format(day.runningMiles)} mi", style = MaterialTheme.typography.labelMedium)
                                Text("Walk: ${"%.2f".format(day.walkingMiles)} mi", style = MaterialTheme.typography.labelMedium)
                                Text("Cycle: ${"%.2f".format(day.cyclingMiles)} mi", style = MaterialTheme.typography.labelMedium)
                                Text("Sleep: ${"%.1f".format(day.sleepMinutes / 60.0)}h", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                // Grouped Distance Chart Card
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = "7-Day Distance Breakdown (mi)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                ChartLegendItem(strings.runningLabel, RunningStart)
                                ChartLegendItem(strings.walkingLabel, WalkingStart)
                                ChartLegendItem(strings.cyclingLabel, CyclingStart)
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            GroupedDistanceBarChart(
                                days = last7Days,
                                selectedIndex = selectedDayIndex,
                                onSelectDay = { selectedDayIndex = it }
                            )
                        }
                    }
                }

                // Sleep Chart Card
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = "7-Day Sleep Duration (hrs)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            SleepBarChart(
                                days = last7Days,
                                selectedIndex = selectedDayIndex,
                                onSelectDay = { selectedDayIndex = it }
                            )
                        }
                    }
                }
            }

            if (recordedSessions.isNotEmpty()) {
                item {
                    Text(
                        text = "Recent Recorded Sessions",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(recordedSessions.size) { idx ->
                    val session = recordedSessions[idx]
                    RecordedSessionCard(session = session)
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "AI Weekly Insights",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Button(
                                onClick = onAnalyzeWeekly,
                                enabled = !uiState.isAnalyzing,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("history_analyze_button")
                            ) {
                                if (uiState.isAnalyzing) {
                                    CircularProgressIndicator(
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (uiState.isAnalyzing) "Analyzing..." else "Refresh AI")
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        if (summary.lastSummary.isNotBlank()) {
                            Text(summary.lastSummary, style = MaterialTheme.typography.bodyMedium)
                            if (summary.lastTip.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                ) {
                                    Text(
                                        text = "Coach Tip: ${summary.lastTip}",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "Tap Refresh AI to generate a personalized summary and action tip based on your 7-day logs.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        androidx.compose.material3.OutlinedButton(
                            onClick = onOpenCoach,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("history_open_coach_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.openAiCoachLabel)
                        }
                    }
                }
            }
        }
    }
}

private data class DayChartEntry(
    val shortDay: String,
    val fullLabel: String,
    val runningMiles: Double,
    val walkingMiles: Double,
    val cyclingMiles: Double,
    val sleepMinutes: Long
)

private fun buildRolling7Days(logs: List<DailyActivityLog>): List<DayChartEntry> {
    val keyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val labelFormat = SimpleDateFormat("EEE", Locale.US)
    val fullFormat = SimpleDateFormat("EEE, dd MMM", Locale.US)
    val logMap = logs.associateBy { it.dateKey }
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, -6)
    return (0 until 7).map {
        val key = keyFormat.format(cal.time)
        val dayLabel = labelFormat.format(cal.time)
        val fullLabel = fullFormat.format(cal.time)
        val log = logMap[key]
        cal.add(Calendar.DAY_OF_YEAR, 1)
        DayChartEntry(
            shortDay = dayLabel,
            fullLabel = fullLabel,
            runningMiles = log?.runningMiles ?: 0.0,
            walkingMiles = log?.walkingMiles ?: 0.0,
            cyclingMiles = log?.cyclingMiles ?: 0.0,
            sleepMinutes = log?.sleepMinutes ?: 0L
        )
    }
}

@Composable
private fun StatSummaryCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box(
                modifier = Modifier
                    .width(24.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accent)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = TabularNumericStyle.copy(fontSize = 18.sp),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ChartLegendItem(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun GroupedDistanceBarChart(
    days: List<DayChartEntry>,
    selectedIndex: Int,
    onSelectDay: (Int) -> Unit
) {
    val maxVal = days.maxOfOrNull { maxOf(it.runningMiles, it.walkingMiles, it.cyclingMiles) }?.coerceAtLeast(1.0) ?: 1.0
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val highlightColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)

    Column {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
        ) {
            val h = size.height
            val w = size.width
            val groupWidth = w / days.size.coerceAtLeast(1)

            if (selectedIndex in days.indices) {
                drawRoundRect(
                    color = highlightColor,
                    topLeft = Offset(groupWidth * selectedIndex, 0f),
                    size = Size(groupWidth, h),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )
            }

            for (i in 0..3) {
                val y = h * (i / 3f)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val barWidth = (groupWidth * 0.2f).coerceAtLeast(6.dp.toPx())
            val barGap = barWidth * 0.25f

            days.forEachIndexed { idx, entry ->
                val centerX = groupWidth * idx + groupWidth / 2f
                val values = listOf(
                    entry.runningMiles to RunningStart,
                    entry.walkingMiles to WalkingStart,
                    entry.cyclingMiles to CyclingStart
                )
                val totalBarsW = barWidth * 3 + barGap * 2
                var startX = centerX - totalBarsW / 2f

                values.forEach { (valMiles, barColor) ->
                    val ratio = (valMiles / maxVal).toFloat().coerceIn(0f, 1f)
                    val barH = if (valMiles > 0.0) (ratio * (h - 8.dp.toPx())).coerceAtLeast(4.dp.toPx()) else 2.dp.toPx()
                    drawRoundRect(
                        color = if (valMiles > 0.0) barColor else barColor.copy(alpha = 0.2f),
                        topLeft = Offset(startX, h - barH),
                        size = Size(barWidth, barH),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    startX += barWidth + barGap
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            days.forEachIndexed { idx, day ->
                val isSelected = idx == selectedIndex
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelectDay(idx) }
                ) {
                    Text(
                        text = day.shortDay,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SleepBarChart(
    days: List<DayChartEntry>,
    selectedIndex: Int,
    onSelectDay: (Int) -> Unit
) {
    val maxHrs = days.maxOfOrNull { it.sleepMinutes / 60.0 }?.coerceAtLeast(8.0) ?: 8.0
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val highlightColor = SleepingStart.copy(alpha = 0.09f)

    Column {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(145.dp)
        ) {
            val h = size.height
            val w = size.width
            val groupWidth = w / days.size.coerceAtLeast(1)

            if (selectedIndex in days.indices) {
                drawRoundRect(
                    color = highlightColor,
                    topLeft = Offset(groupWidth * selectedIndex, 0f),
                    size = Size(groupWidth, h),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )
            }

            for (i in 0..2) {
                val y = h * (i / 2f)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val barWidth = (groupWidth * 0.44f).coerceAtLeast(12.dp.toPx())

            days.forEachIndexed { idx, entry ->
                val hrs = entry.sleepMinutes / 60.0
                val ratio = (hrs / maxHrs).toFloat().coerceIn(0f, 1f)
                val barH = if (hrs > 0.0) (ratio * (h - 8.dp.toPx())).coerceAtLeast(4.dp.toPx()) else 2.dp.toPx()
                val left = groupWidth * idx + (groupWidth - barWidth) / 2f
                drawRoundRect(
                    color = if (hrs > 0.0) SleepingStart else SleepingStart.copy(alpha = 0.2f),
                    topLeft = Offset(left, h - barH),
                    size = Size(barWidth, barH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            days.forEachIndexed { idx, day ->
                val isSelected = idx == selectedIndex
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSelected) SleepingStart else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelectDay(idx) }
                ) {
                    Text(
                        text = day.shortDay,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RecordedSessionCard(session: RecordedActivitySession) {
    val accent = activityAccentColor(session.activityType)
    val dateFormat = remember { SimpleDateFormat("EEE, dd MMM • HH:mm", Locale.US) }
    val dateText = remember(session.endedAtMs) { dateFormat.format(Date(session.endedAtMs)) }
    val avgKmh = session.avgSpeedMps * 3.6
    val maxKmh = session.maxSpeedMps * 3.6

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(accent.copy(alpha = 0.14f))
                    ) {
                        Icon(
                            imageVector = activityIcon(session.activityType),
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = session.activityType.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = dateText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (session.confirmationStatus == ActivityConfirmationStatus.UNCONFIRMED) {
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
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (session.autoDetected) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = accent.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "Auto",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Duration: ${GeoUtils.formatDurationHms(session.activeDurationSec)}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (session.activityType != ActivityType.SLEEPING) {
                    Text(
                        text = "${"%.2f".format(Locale.US, session.distanceMiles)} mi",
                        style = TabularNumericStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                        color = accent
                    )
                }
            }

            if (session.activityType != ActivityType.SLEEPING) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Avg ${"%.1f".format(Locale.US, avgKmh)} km/h",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Max ${"%.1f".format(Locale.US, maxKmh)} km/h",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (session.stepCount > 0) {
                        Text(
                            text = "${session.stepCount} steps",
                            style = MaterialTheme.typography.labelSmall,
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
            }
        }
    }
}
