package com.example.data.notifications

import android.content.Context
import android.util.Log
import com.example.data.local.PreferencesManager
import com.example.service.IsabiNotificationChannel
import com.example.service.IsabiNotificationHelper
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PushNotificationUiState(
    val masterEnabled: Boolean = true,
    val systemPermissionGranted: Boolean = true,
    val emergencyAlertsEnabled: Boolean = true,
    val walletAlertsEnabled: Boolean = true,
    val healthTipsEnabled: Boolean = true,
    val appUpdatesAlertsEnabled: Boolean = true,
    val fcmToken: String? = null,
    val isFetchingToken: Boolean = false,
    val tokenStatusMessage: String? = null
) {
    val isFullyActive: Boolean
        get() = masterEnabled && systemPermissionGranted
}

class PushNotificationManager(
    context: Context,
    private val preferencesManager: PreferencesManager
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow(
        PushNotificationUiState(
            systemPermissionGranted = IsabiNotificationHelper.hasNotificationPermission(appContext),
            fcmToken = preferencesManager.getFcmToken()
        )
    )
    val state: StateFlow<PushNotificationUiState> = _state.asStateFlow()

    init {
        IsabiNotificationHelper.createAllChannels(appContext)
        observePreferences()
    }

    private fun observePreferences() {
        scope.launch {
            combine(
                preferencesManager.notificationsEnabled,
                preferencesManager.pushEmergencyEnabled,
                preferencesManager.pushWalletEnabled,
                preferencesManager.pushHealthEnabled,
                preferencesManager.pushUpdatesEnabled
            ) { master, emergency, wallet, health, updates ->
                NotificationPrefsSnapshot(
                    master = master,
                    emergency = emergency,
                    wallet = wallet,
                    health = health,
                    updates = updates
                )
            }.collect { prefs ->
                _state.update {
                    it.copy(
                        masterEnabled = prefs.master,
                        emergencyAlertsEnabled = prefs.emergency,
                        walletAlertsEnabled = prefs.wallet,
                        healthTipsEnabled = prefs.health,
                        appUpdatesAlertsEnabled = prefs.updates,
                        systemPermissionGranted = IsabiNotificationHelper.hasNotificationPermission(appContext)
                    )
                }
                syncFcmTopicSubscriptions(prefs)
            }
        }
    }

    fun refreshPermissionStatus() {
        val granted = IsabiNotificationHelper.hasNotificationPermission(appContext)
        _state.update { it.copy(systemPermissionGranted = granted) }
        if (granted && _state.value.masterEnabled && _state.value.fcmToken.isNullOrBlank()) {
            refreshFcmToken(userInitiated = false)
        }
    }

    fun refreshFcmToken(userInitiated: Boolean = false) {
        _state.update {
            it.copy(
                isFetchingToken = true,
                tokenStatusMessage = if (userInitiated) "Refreshing push token..." else it.tokenStatusMessage
            )
        }
        try {
            val messaging = FirebaseMessaging.getInstance()
            messaging.isAutoInitEnabled = _state.value.masterEnabled
            messaging.token.addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val token = task.result?.trim().orEmpty()
                    if (token.isNotBlank()) {
                        preferencesManager.saveFcmToken(token)
                        _state.update {
                            it.copy(
                                fcmToken = token,
                                isFetchingToken = false,
                                tokenStatusMessage = if (userInitiated) "Push notifications connected." else null
                            )
                        }
                        syncCurrentTopics()
                    } else {
                        _state.update {
                            it.copy(
                                isFetchingToken = false,
                                tokenStatusMessage = if (userInitiated) "Push token unavailable right now." else null
                            )
                        }
                    }
                } else {
                    Log.w(TAG, "Failed to fetch FCM token", task.exception)
                    _state.update {
                        it.copy(
                            isFetchingToken = false,
                            tokenStatusMessage = if (userInitiated) {
                                "Could not connect to Firebase Cloud Messaging. Check internet & Google Play Services."
                            } else null
                        )
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "FCM unavailable on this device", e)
            _state.update {
                it.copy(
                    isFetchingToken = false,
                    tokenStatusMessage = if (userInitiated) {
                        "Push service unavailable on this device."
                    } else null
                )
            }
        }
    }

    fun setMasterEnabled(enabled: Boolean) {
        scope.launch {
            preferencesManager.setNotificationsEnabled(enabled)
        }
        runCatching {
            FirebaseMessaging.getInstance().isAutoInitEnabled = enabled
        }
        if (enabled) {
            refreshFcmToken(userInitiated = false)
        }
    }

    fun setEmergencyAlertsEnabled(enabled: Boolean) {
        scope.launch { preferencesManager.setPushEmergencyEnabled(enabled) }
    }

    fun setWalletAlertsEnabled(enabled: Boolean) {
        scope.launch { preferencesManager.setPushWalletEnabled(enabled) }
    }

    fun setHealthTipsEnabled(enabled: Boolean) {
        scope.launch { preferencesManager.setPushHealthEnabled(enabled) }
    }

    fun setAppUpdatesAlertsEnabled(enabled: Boolean) {
        scope.launch { preferencesManager.setPushUpdatesEnabled(enabled) }
    }

    fun sendTestNotification(): Boolean {
        refreshPermissionStatus()
        if (!_state.value.systemPermissionGranted) return false
        return IsabiNotificationHelper.showNotification(
            context = appContext,
            channel = IsabiNotificationChannel.HEALTH,
            title = "IsabiCare Push Notifications Active",
            body = "You are all set to receive emergency alerts, wallet confirmations, health tips, and app update notices.",
            targetRoute = "settings"
        )
    }

    fun notifyWalletEvent(title: String, body: String) {
        val s = _state.value
        if (!s.masterEnabled || !s.walletAlertsEnabled || !s.systemPermissionGranted) return
        IsabiNotificationHelper.showNotification(
            context = appContext,
            channel = IsabiNotificationChannel.WALLET,
            title = title,
            body = body,
            targetRoute = "wallet"
        )
    }

    fun notifyAppUpdateReady(versionHint: String? = null) {
        val s = _state.value
        if (!s.masterEnabled || !s.appUpdatesAlertsEnabled || !s.systemPermissionGranted) return
        val body = if (!versionHint.isNullOrBlank()) {
            "IsabiCare $versionHint has downloaded. Open the app and tap Restart to finish installing."
        } else {
            "A new IsabiCare update is ready to install. Tap here to restart and update."
        }
        IsabiNotificationHelper.showNotification(
            context = appContext,
            channel = IsabiNotificationChannel.UPDATES,
            title = "Update Ready to Install",
            body = body,
            targetRoute = "settings",
            notificationId = UPDATE_READY_NOTIFICATION_ID
        )
    }

    fun clearTokenStatusMessage() {
        _state.update { it.copy(tokenStatusMessage = null) }
    }

    private fun syncCurrentTopics() {
        val current = _state.value
        syncFcmTopicSubscriptions(
            NotificationPrefsSnapshot(
                master = current.masterEnabled,
                emergency = current.emergencyAlertsEnabled,
                wallet = current.walletAlertsEnabled,
                health = current.healthTipsEnabled,
                updates = current.appUpdatesAlertsEnabled
            )
        )
    }

    private fun syncFcmTopicSubscriptions(prefs: NotificationPrefsSnapshot) {
        try {
            val messaging = FirebaseMessaging.getInstance()
            toggleTopic(messaging, TOPIC_ALL, prefs.master)
            toggleTopic(messaging, TOPIC_EMERGENCY, prefs.master && prefs.emergency)
            toggleTopic(messaging, TOPIC_WALLET, prefs.master && prefs.wallet)
            toggleTopic(messaging, TOPIC_HEALTH, prefs.master && prefs.health)
            toggleTopic(messaging, TOPIC_UPDATES, prefs.master && prefs.updates)
        } catch (e: Exception) {
            Log.d(TAG, "Skipping FCM topic sync: ${e.localizedMessage}")
        }
    }

    private fun toggleTopic(messaging: FirebaseMessaging, topic: String, subscribe: Boolean) {
        if (subscribe) {
            messaging.subscribeToTopic(topic)
        } else {
            messaging.unsubscribeFromTopic(topic)
        }
    }

    private data class NotificationPrefsSnapshot(
        val master: Boolean,
        val emergency: Boolean,
        val wallet: Boolean,
        val health: Boolean,
        val updates: Boolean
    )

    companion object {
        private const val TAG = "PushNotificationMgr"
        private const val UPDATE_READY_NOTIFICATION_ID = 5099
        const val TOPIC_ALL = "isabicare_all"
        const val TOPIC_EMERGENCY = "isabicare_emergency"
        const val TOPIC_WALLET = "isabicare_wallet"
        const val TOPIC_HEALTH = "isabicare_health"
        const val TOPIC_UPDATES = "isabicare_updates"
    }
}
