package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class SnackbarTone {
    SUCCESS,
    ERROR,
    WARNING,
    INFO
}

private data class SnackbarVisualStyle(
    val tone: SnackbarTone,
    val label: String,
    val icon: ImageVector,
    val accent: Color
)

private fun classifySnackbarTone(message: String): SnackbarTone {
    val lower = message.lowercase()
    val errorKeywords = listOf(
        "failed", "error", "unable", "couldn't", "could not", "invalid",
        "incorrect", "blocked", "denied", "expired", "missing", "unavailable",
        "wrong", "cannot", "can't", "insufficient", "not found", "declined",
        "rejected", "timed out", "timeout"
    )
    if (errorKeywords.any { lower.contains(it) }) return SnackbarTone.ERROR

    val warningKeywords = listOf(
        "offline", "cancelled", "canceled", "pending", "warning",
        "permission", "not set", "not configured", "please ", "required",
        "enter ", "select ", "limit"
    )
    if (warningKeywords.any { lower.contains(it) }) return SnackbarTone.WARNING

    val successKeywords = listOf(
        "saved", "copied", "created", "updated", "deleted", "cleared",
        "sent", "credited", "confirmed", "verified", "completed", "downloaded",
        "exported", "enabled", "unlocked", "reset", "synced", "submitted",
        "added", "logged", "success", "ready", "thank you", "connected",
        "active", "activated", "restored", "backed up", "signed in"
    )
    if (successKeywords.any { lower.contains(it) }) return SnackbarTone.SUCCESS

    return SnackbarTone.INFO
}

@Composable
fun IsabiSnackbarHost(
    hostState: SnackbarHostState,
    bottomBarVisible: Boolean,
    modifier: Modifier = Modifier
) {
    val hostModifier = modifier
        .fillMaxWidth()
        .imePadding()
        .let { mod -> if (!bottomBarVisible) mod.navigationBarsPadding() else mod }

    SnackbarHost(
        hostState = hostState,
        modifier = hostModifier
    ) { snackbarData ->
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            IsabiNotificationBanner(snackbarData = snackbarData)
        }
    }
}

@Composable
private fun IsabiNotificationBanner(
    snackbarData: SnackbarData
) {
    val message = snackbarData.visuals.message
    val actionLabel = snackbarData.visuals.actionLabel
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val style = remember(message, isDark) {
        when (classifySnackbarTone(message)) {
            SnackbarTone.SUCCESS -> SnackbarVisualStyle(
                tone = SnackbarTone.SUCCESS,
                label = "Success",
                icon = Icons.Rounded.CheckCircle,
                accent = SuccessGreen
            )
            SnackbarTone.ERROR -> SnackbarVisualStyle(
                tone = SnackbarTone.ERROR,
                label = "Error",
                icon = Icons.Rounded.ErrorOutline,
                accent = EmergencyRed
            )
            SnackbarTone.WARNING -> SnackbarVisualStyle(
                tone = SnackbarTone.WARNING,
                label = "Notice",
                icon = Icons.Rounded.WarningAmber,
                accent = WarningAmber
            )
            SnackbarTone.INFO -> SnackbarVisualStyle(
                tone = SnackbarTone.INFO,
                label = "Info",
                icon = Icons.Rounded.Info,
                accent = InfoBlue
            )
        }
    }

    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val dismissThresholdPx = remember(density) { with(density) { 88.dp.toPx() } }

    val dragOffsetX = remember(snackbarData) { Animatable(0f) }
    val enterProgress = remember(snackbarData) { Animatable(0f) }

    LaunchedEffect(snackbarData) {
        enterProgress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium
            )
        )
    }

    val dragAlpha = (1f - (abs(dragOffsetX.value) / (dismissThresholdPx * 2.4f))).coerceIn(0.35f, 1f)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.35f else 0.25f)
        ),
        tonalElevation = 2.dp,
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 460.dp)
            .offset { IntOffset(dragOffsetX.value.roundToInt(), 0) }
            .graphicsLayer {
                val p = enterProgress.value.coerceIn(0f, 1f)
                translationY = (1f - p) * 20f
                alpha = p * dragAlpha
            }
            .draggable(
                orientation = Orientation.Horizontal,
                state = rememberDraggableState { delta ->
                    scope.launch {
                        dragOffsetX.snapTo(dragOffsetX.value + delta)
                    }
                },
                onDragStopped = { velocity ->
                    scope.launch {
                        if (abs(dragOffsetX.value) > dismissThresholdPx || abs(velocity) > 900f) {
                            snackbarData.dismiss()
                        } else {
                            dragOffsetX.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )
                        }
                    }
                }
            )
            .testTag("isabi_snackbar_banner")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(style.accent.copy(alpha = if (isDark) 0.18f else 0.12f))
            ) {
                Icon(
                    imageVector = style.icon,
                    contentDescription = style.label,
                    tint = style.accent,
                    modifier = Modifier.size(19.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                lineHeight = 19.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            if (!actionLabel.isNullOrBlank()) {
                Spacer(modifier = Modifier.width(4.dp))
                TextButton(
                    onClick = { snackbarData.performAction() },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("isabi_snackbar_action_button")
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = style.accent,
                        maxLines = 1
                    )
                }
            }

            IconButton(
                onClick = { snackbarData.dismiss() },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("isabi_snackbar_dismiss_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss notification",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
