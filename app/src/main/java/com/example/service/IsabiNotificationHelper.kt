package com.example.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import java.util.concurrent.atomic.AtomicInteger

enum class IsabiNotificationChannel(
    val id: String,
    val legacyId: String,
    val title: String,
    val description: String,
    val importance: Int,
    val defaultRoute: String
) {
    EMERGENCY(
        id = "isabicare_emergency_alerts_loud_v2",
        legacyId = "isabicare_emergency_alerts",
        title = "Emergency & SOS Alerts",
        description = "Urgent emergency guidance, SOS readiness reminders, and critical health alerts.",
        importance = NotificationManager.IMPORTANCE_HIGH,
        defaultRoute = "sos"
    ),
    WALLET(
        id = "isabicare_wallet_alerts_loud_v2",
        legacyId = "isabicare_wallet_alerts",
        title = "Wallet & Transactions",
        description = "Instant notifications for NGN deposits, transfers, withdrawals, and Solana activity.",
        importance = NotificationManager.IMPORTANCE_HIGH,
        defaultRoute = "wallet"
    ),
    HEALTH(
        id = "isabicare_health_updates_loud_v2",
        legacyId = "isabicare_health_updates",
        title = "Health Tips & AI Insights",
        description = "Personalized wellness tips, activity reminders, and IsabiCare AI updates.",
        importance = NotificationManager.IMPORTANCE_HIGH,
        defaultRoute = "ai"
    ),
    UPDATES(
        id = "isabicare_app_updates_loud_v2",
        legacyId = "isabicare_app_updates",
        title = "App Updates & Releases",
        description = "Notifications when a new version of IsabiCare is available or ready to install.",
        importance = NotificationManager.IMPORTANCE_HIGH,
        defaultRoute = "settings"
    );

    companion object {
        fun fromPayloadType(raw: String?): IsabiNotificationChannel {
            return when (raw?.trim()?.lowercase()) {
                "emergency", "sos", "alert",
                "isabicare_emergency_alerts", "isabicare_emergency_alerts_loud_v2" -> EMERGENCY
                "wallet", "payment", "deposit", "transfer", "crypto",
                "isabicare_wallet_alerts", "isabicare_wallet_alerts_loud_v2" -> WALLET
                "update", "app_update", "release",
                "isabicare_app_updates", "isabicare_app_updates_loud_v2" -> UPDATES
                else -> HEALTH
            }
        }
    }
}

object IsabiNotificationHelper {

    const val EXTRA_NAV_ROUTE = "extra_isabicare_nav_route"
    private val notificationIdCounter = AtomicInteger(5100)

    private val STANDARD_VIBRATION_PATTERN = longArrayOf(0, 600, 220, 600, 220, 700, 220, 700)
    private val EMERGENCY_VIBRATION_PATTERN = longArrayOf(0, 750, 200, 750, 200, 800, 200, 800, 200, 900)

    fun loudNotificationSoundUri(context: Context): Uri {
        return Uri.parse("android.resource://${context.packageName}/${R.raw.isabicare_loud_notification}")
    }

    private fun vibrationPatternFor(channel: IsabiNotificationChannel): LongArray {
        return if (channel == IsabiNotificationChannel.EMERGENCY) {
            EMERGENCY_VIBRATION_PATTERN
        } else {
            STANDARD_VIBRATION_PATTERN
        }
    }

    fun createAllChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val soundUri = loudNotificationSoundUri(context)

        IsabiNotificationChannel.entries.forEach { ch ->
            // Remove legacy channel IDs so Android applies the new loud sound and vibration pattern
            runCatching { manager.deleteNotificationChannel(ch.legacyId) }

            val audioAttributes = AudioAttributes.Builder()
                .setUsage(
                    if (ch == IsabiNotificationChannel.EMERGENCY) {
                        AudioAttributes.USAGE_ALARM
                    } else {
                        AudioAttributes.USAGE_NOTIFICATION
                    }
                )
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val channel = NotificationChannel(ch.id, ch.title, ch.importance).apply {
                description = ch.description
                setSound(soundUri, audioAttributes)
                enableVibration(true)
                vibrationPattern = vibrationPatternFor(ch)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        val runtimeGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return runtimeGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun isRuntimePermissionGranted(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun openSystemNotificationSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = android.net.Uri.fromParts("package", context.packageName, null)
            }
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun showNotification(
        context: Context,
        channel: IsabiNotificationChannel,
        title: String,
        body: String,
        targetRoute: String? = null,
        notificationId: Int = notificationIdCounter.incrementAndGet()
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        createAllChannels(context)

        val resolvedRoute = targetRoute?.takeIf { it.isNotBlank() } ?: channel.defaultRoute
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_NAV_ROUTE, resolvedRoute)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val priority = when (channel.importance) {
            NotificationManager.IMPORTANCE_HIGH -> NotificationCompat.PRIORITY_HIGH
            else -> NotificationCompat.PRIORITY_DEFAULT
        }
        val soundUri = loudNotificationSoundUri(context)
        val vibPattern = vibrationPatternFor(channel)

        val notification = NotificationCompat.Builder(context, channel.id)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title.ifBlank { context.getString(R.string.app_name) })
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(priority)
            .setSound(soundUri)
            .setVibrate(vibPattern)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setCategory(
                when (channel) {
                    IsabiNotificationChannel.EMERGENCY -> NotificationCompat.CATEGORY_ALARM
                    IsabiNotificationChannel.WALLET -> NotificationCompat.CATEGORY_STATUS
                    else -> NotificationCompat.CATEGORY_RECOMMENDATION
                }
            )
            .build()
            .apply {
                flags = flags or Notification.FLAG_INSISTENT
            }

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
