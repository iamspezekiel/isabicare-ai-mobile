package com.example.service

import android.util.Log
import com.example.data.local.PreferencesManager
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

class IsabiFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        if (token.isBlank()) return
        Log.d(TAG, "FCM device registration token refreshed")
        runCatching {
            PreferencesManager(applicationContext).saveFcmToken(token)
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val data = message.data
        val channel = IsabiNotificationChannel.fromPayloadType(
            data["channel"] ?: data["type"] ?: data["category"]
        )
        val title = message.notification?.title
            ?: data["title"]
            ?: "IsabiCare"
        val body = message.notification?.body
            ?: data["body"]
            ?: data["message"]
            ?: return
        val targetRoute = data["route"] ?: data["screen"]

        // onMessageReceived runs on an FCM worker thread; finish preference checks synchronously
        // so Android does not destroy the service before the notification is posted.
        val shouldNotify = runBlocking(Dispatchers.IO) {
            withTimeoutOrNull(4_000L) {
                val prefs = PreferencesManager(applicationContext)
                val masterEnabled = runCatching { prefs.notificationsEnabled.first() }.getOrDefault(true)
                if (!masterEnabled) return@withTimeoutOrNull false

                when (channel) {
                    IsabiNotificationChannel.EMERGENCY ->
                        runCatching { prefs.pushEmergencyEnabled.first() }.getOrDefault(true)
                    IsabiNotificationChannel.WALLET ->
                        runCatching { prefs.pushWalletEnabled.first() }.getOrDefault(true)
                    IsabiNotificationChannel.HEALTH ->
                        runCatching { prefs.pushHealthEnabled.first() }.getOrDefault(true)
                    IsabiNotificationChannel.UPDATES ->
                        runCatching { prefs.pushUpdatesEnabled.first() }.getOrDefault(true)
                }
            } ?: true
        }
        if (!shouldNotify) return

        IsabiNotificationHelper.showNotification(
            context = applicationContext,
            channel = channel,
            title = title,
            body = body,
            targetRoute = targetRoute
        )
    }

    companion object {
        private const val TAG = "IsabiFcmService"
    }
}
