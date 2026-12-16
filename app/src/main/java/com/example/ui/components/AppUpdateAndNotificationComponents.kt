package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.notifications.PushNotificationUiState
import com.example.data.update.AppUpdateStatus
import com.example.data.update.AppUpdateUiState
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AppUpdateStatusBanner(
    updateState: AppUpdateUiState,
    onRestartToInstall: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visible = updateState.status == AppUpdateStatus.DOWNLOADING ||
        updateState.status == AppUpdateStatus.DOWNLOADED ||
        updateState.status == AppUpdateStatus.INSTALLING

    AnimatedVisibility(visible = visible, modifier = modifier) {
        Surface(
            color = if (updateState.status == AppUpdateStatus.DOWNLOADED) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.secondaryContainer
            },
            tonalElevation = 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("app_update_banner")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = if (updateState.status == AppUpdateStatus.DOWNLOADED) {
                            Icons.Rounded.RestartAlt
                        } else {
                            Icons.Rounded.SystemUpdate
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (updateState.status) {
                                AppUpdateStatus.DOWNLOADED -> "Update ready to install"
                                AppUpdateStatus.INSTALLING -> "Installing update..."
                                else -> "Downloading IsabiCare update"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        val progressPct = updateState.downloadProgress?.let { "${(it * 100).toInt()}% downloaded" }
                        Text(
                            text = when (updateState.status) {
                                AppUpdateStatus.DOWNLOADED -> "Restart IsabiCare to apply the newest version."
                                AppUpdateStatus.DOWNLOADING -> progressPct ?: "Downloading in background..."
                                else -> "Please wait..."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                    if (updateState.status == AppUpdateStatus.DOWNLOADED) {
                        Button(
                            onClick = onRestartToInstall,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("app_update_banner_restart_button")
                        ) {
                            Text("Restart", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                if (updateState.status == AppUpdateStatus.DOWNLOADING) {
                    Spacer(modifier = Modifier.height(6.dp))
                    val progress = updateState.downloadProgress
                    if (progress != null) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AppUpdateAvailableDialog(
    updateState: AppUpdateUiState,
    onStartUpdate: () -> Unit,
    onDismissLater: () -> Unit,
    onOpenPlayStore: () -> Unit
) {
    val isMandatory = updateState.isImmediateRecommended
    IsabiModalDialog(
        onDismissRequest = { if (!isMandatory) onDismissLater() },
        title = if (isMandatory) "Important Update Required" else "New Update Available",
        icon = Icons.Rounded.SystemUpdate,
        accentColor = MaterialTheme.colorScheme.primary,
        body = if (isMandatory) {
            "A critical IsabiCare update is ready on Google Play with important security and reliability improvements."
        } else {
            "A newer version of IsabiCare is available on Google Play with the latest healthcare features, bug fixes, and security updates."
        },
        confirmText = "Update Now",
        onConfirm = onStartUpdate,
        dismissText = if (!isMandatory) "Later" else "Google Play",
        onDismissAction = if (!isMandatory) onDismissLater else onOpenPlayStore,
        dismissible = !isMandatory,
        dialogTag = "app_update_available_dialog",
        confirmTag = "app_update_now_button",
        dismissTag = if (!isMandatory) "app_update_later_button" else "app_update_playstore_button"
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "Current: v${updateState.currentVersionName} (${updateState.currentVersionCode})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                updateState.availableVersionCode?.let { newCode ->
                    Text(
                        text = "New: Build $newCode",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
fun PushNotificationsSettingsSection(
    pushState: PushNotificationUiState,
    heading: String,
    masterTitle: String,
    masterSubtitle: String,
    onToggleMaster: (Boolean) -> Unit,
    onToggleEmergency: (Boolean) -> Unit,
    onToggleWallet: (Boolean) -> Unit,
    onToggleHealth: (Boolean) -> Unit,
    onToggleUpdates: (Boolean) -> Unit,
    onRequestPermission: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onRefreshToken: () -> Unit,
    onSendTestNotification: () -> Unit,
    onNotify: (String) -> Unit
) {
    val activeCategoryCount = listOf(
        pushState.emergencyAlertsEnabled,
        pushState.walletAlertsEnabled,
        pushState.healthTipsEnabled,
        pushState.appUpdatesAlertsEnabled
    ).count { it }

    val statusColor = when {
        !pushState.systemPermissionGranted -> EmergencyRed
        pushState.masterEnabled -> SuccessGreen
        else -> WarningAmber
    }
    val statusLabel = when {
        !pushState.systemPermissionGranted -> "Permission Off"
        pushState.masterEnabled -> "Active"
        else -> "Paused"
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Section Header with Squircle Badge & Live Status Pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = heading,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = statusColor.copy(alpha = 0.13f),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.28f))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                }
            }
        }

        // System permission card when Android 13+ permission or OS notifications are blocked
        AnimatedVisibility(
            visible = !pushState.systemPermissionGranted,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, EmergencyRed.copy(alpha = 0.30f)),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(EmergencyRed.copy(alpha = 0.14f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsOff,
                                contentDescription = null,
                                tint = EmergencyRed,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Push Notification Permission Needed",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Allow notifications so IsabiCare can alert you about emergency updates, wallet deposits, and app releases.",
                                style = MaterialTheme.typography.bodySmall,
                                lineHeight = 18.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = onRequestPermission,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmergencyRed,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("push_grant_permission_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Allow",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenSystemSettings,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("push_open_system_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Settings",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Unified Master Switch & Alert Categories Card
        val masterAccent by animateColorAsState(
            targetValue = if (pushState.masterEnabled) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            label = "masterAccent"
        )

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = 1.dp,
                color = if (pushState.masterEnabled) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                } else {
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.32f)
                }
            ),
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Master Notification Toggle Header Row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (pushState.masterEnabled) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.06f)
                            } else {
                                Color.Transparent
                            }
                        )
                        .clickable { onToggleMaster(!pushState.masterEnabled) }
                        .padding(horizontal = 16.dp, vertical = 16.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(masterAccent.copy(alpha = 0.14f))
                    ) {
                        Icon(
                            imageVector = if (pushState.masterEnabled) {
                                Icons.Rounded.NotificationsActive
                            } else {
                                Icons.Rounded.NotificationsOff
                            },
                            contentDescription = null,
                            tint = masterAccent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = masterTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = masterSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            lineHeight = 17.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = pushState.masterEnabled,
                        onCheckedChange = onToggleMaster,
                        modifier = Modifier.testTag("settings_push_master_switch")
                    )
                }

                // Granular Alert Categories
                AnimatedVisibility(
                    visible = pushState.masterEnabled,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp)
                        ) {
                            Text(
                                text = "ALERT CATEGORIES",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                            ) {
                                Text(
                                    text = "$activeCategoryCount of 4 on",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }

                        PushCategoryRow(
                            icon = Icons.Rounded.WarningAmber,
                            iconTint = EmergencyRed,
                            title = "Emergency & SOS Alerts",
                            checked = pushState.emergencyAlertsEnabled,
                            onCheckedChange = onToggleEmergency,
                            tag = "push_category_emergency"
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f),
                            modifier = Modifier.padding(start = 66.dp, end = 16.dp)
                        )
                        PushCategoryRow(
                            icon = Icons.Rounded.AccountBalanceWallet,
                            iconTint = MaterialTheme.colorScheme.primary,
                            title = "Wallet & Transactions",
                            checked = pushState.walletAlertsEnabled,
                            onCheckedChange = onToggleWallet,
                            tag = "push_category_wallet"
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f),
                            modifier = Modifier.padding(start = 66.dp, end = 16.dp)
                        )
                        PushCategoryRow(
                            icon = Icons.Rounded.AutoAwesome,
                            iconTint = SuccessGreen,
                            title = "Health Tips & AI Insights",
                            checked = pushState.healthTipsEnabled,
                            onCheckedChange = onToggleHealth,
                            tag = "push_category_health"
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f),
                            modifier = Modifier.padding(start = 66.dp, end = 16.dp)
                        )
                        PushCategoryRow(
                            icon = Icons.Rounded.SystemUpdate,
                            iconTint = MaterialTheme.colorScheme.primary,
                            title = "App Updates & Releases",
                            checked = pushState.appUpdatesAlertsEnabled,
                            onCheckedChange = onToggleUpdates,
                            tag = "push_category_updates"
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun PushCategoryRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    val badgeBg by animateColorAsState(
        targetValue = if (checked) {
            iconTint.copy(alpha = 0.14f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        },
        label = "categoryBadgeBg"
    )
    val resolvedIconTint by animateColorAsState(
        targetValue = if (checked) {
            iconTint
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
        },
        label = "categoryIconTint"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(badgeBg)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = resolvedIconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (checked) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
fun AppUpdatesSettingsSection(
    updateState: AppUpdateUiState,
    onCheckForUpdates: () -> Unit,
    onStartInAppUpdate: () -> Unit,
    onRestartToInstall: () -> Unit,
    onOpenPlayStore: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "App Updates",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
            ) {
                Text(
                    text = "v${updateState.currentVersionName} (${updateState.currentVersionCode})",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = when (updateState.status) {
                            AppUpdateStatus.UP_TO_DATE -> Icons.Rounded.CheckCircle
                            AppUpdateStatus.DOWNLOADED -> Icons.Rounded.RestartAlt
                            else -> Icons.Rounded.SystemUpdate
                        },
                        contentDescription = null,
                        tint = when (updateState.status) {
                            AppUpdateStatus.UP_TO_DATE -> SuccessGreen
                            AppUpdateStatus.FAILED -> EmergencyRed
                            else -> MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (updateState.status) {
                                AppUpdateStatus.CHECKING -> "Checking for updates..."
                                AppUpdateStatus.UP_TO_DATE -> "IsabiCare is up to date"
                                AppUpdateStatus.UPDATE_AVAILABLE -> "Update available (Build ${updateState.availableVersionCode ?: ""})"
                                AppUpdateStatus.DOWNLOADING -> "Downloading update..."
                                AppUpdateStatus.DOWNLOADED -> "Update ready to install"
                                AppUpdateStatus.INSTALLING -> "Installing update..."
                                AppUpdateStatus.STORE_UNAVAILABLE -> "Google Play check unavailable"
                                AppUpdateStatus.FAILED -> "Update check failed"
                                AppUpdateStatus.IDLE -> "Google Play In-App Updates"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val subtitleText = when (updateState.status) {
                            AppUpdateStatus.UP_TO_DATE -> null
                            else -> updateState.statusMessage ?: if (updateState.lastCheckedMs > 0L) {
                                val fmt = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
                                "Last checked: ${fmt.format(Date(updateState.lastCheckedMs))}"
                            } else {
                                "Stay current with the latest healthcare features and security fixes."
                            }
                        }
                        if (!subtitleText.isNullOrBlank()) {
                            Text(
                                text = subtitleText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (updateState.status == AppUpdateStatus.DOWNLOADING) {
                    val progress = updateState.downloadProgress
                    if (progress != null) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(6.dp))
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(6.dp))
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    when (updateState.status) {
                        AppUpdateStatus.DOWNLOADED -> {
                            Button(
                                onClick = onRestartToInstall,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_restart_install_button")
                            ) {
                                Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Restart & Install", fontWeight = FontWeight.SemiBold)
                            }
                        }
                        AppUpdateStatus.UPDATE_AVAILABLE -> {
                            Button(
                                onClick = onStartInAppUpdate,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_install_update_button")
                            ) {
                                Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Update Now", fontWeight = FontWeight.SemiBold)
                            }
                        }
                        else -> {
                            Button(
                                onClick = onCheckForUpdates,
                                enabled = updateState.status != AppUpdateStatus.CHECKING &&
                                    updateState.status != AppUpdateStatus.DOWNLOADING &&
                                    updateState.status != AppUpdateStatus.INSTALLING,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_check_updates_button")
                            ) {
                                if (updateState.status == AppUpdateStatus.CHECKING) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Checking...")
                                } else {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Check Updates", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenPlayStore,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("settings_open_play_store_button")
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Play Store", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
