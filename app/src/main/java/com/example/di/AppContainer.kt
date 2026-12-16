package com.example.di

import android.content.Context
import com.example.R
import com.example.data.billing.PlayBillingManager
import com.example.data.local.IsabiCareDatabase
import com.example.data.local.PreferencesManager
import com.example.data.notifications.PushNotificationManager
import com.example.data.update.IsabiAppUpdateManager
import com.example.data.remote.ActivityRepository
import com.example.data.remote.AiRepository
import com.example.data.remote.AuthRepository
import com.example.data.remote.FacilityRepository
import com.example.data.remote.FlutterwaveClient
import com.example.data.remote.SolanaMainnetRpcClient
import com.example.data.remote.SolanaMwaCoordinator
import com.example.data.remote.UserRepository
import com.example.data.remote.WalletRepository
import com.example.util.NetworkMonitor
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: IsabiCareDatabase by lazy {
        IsabiCareDatabase.getInstance(appContext)
    }

    val preferencesManager: PreferencesManager by lazy {
        PreferencesManager(appContext)
    }

    val networkMonitor: NetworkMonitor by lazy {
        NetworkMonitor(appContext)
    }

    val firestore: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id)).apply {
            try {
                firestoreSettings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(
                        PersistentCacheSettings.newBuilder()
                            .setSizeBytes(100L * 1024L * 1024L)
                            .build()
                    )
                    .build()
            } catch (_: Exception) {
                // Ignore if Firestore instance already configured
            }
        }
    }

    val authRepository: AuthRepository by lazy {
        AuthRepository()
    }

    val facilityRepository: FacilityRepository by lazy {
        FacilityRepository(
            context = appContext,
            facilityDao = database.localFacilityDao(),
            db = firestore,
            pendingSyncDao = database.pendingSyncDao(),
            isOnlineProvider = { networkMonitor.isCurrentlyConnected() }
        )
    }

    val aiRepository: AiRepository by lazy {
        AiRepository(
            context = appContext,
            chatDao = database.chatMessageDao()
        )
    }

    val activityRepository: ActivityRepository by lazy {
        ActivityRepository(
            activityDao = database.activityDao(),
            db = firestore,
            pendingSyncDao = database.pendingSyncDao(),
            isOnlineProvider = { networkMonitor.isCurrentlyConnected() }
        )
    }

    val userRepository: UserRepository by lazy {
        UserRepository(db = firestore)
    }

    val solanaMainnetRpcClient: SolanaMainnetRpcClient by lazy {
        SolanaMainnetRpcClient()
    }

    val solanaMwaCoordinator: SolanaMwaCoordinator by lazy {
        SolanaMwaCoordinator()
    }

    val flutterwaveClient: FlutterwaveClient by lazy {
        FlutterwaveClient()
    }

    val walletRepository: WalletRepository by lazy {
        WalletRepository(
            db = firestore,
            prefs = preferencesManager,
            solanaRpcClient = solanaMainnetRpcClient,
            flutterwaveClient = flutterwaveClient
        )
    }

    val playBillingManager: PlayBillingManager by lazy {
        PlayBillingManager(appContext)
    }

    val pushNotificationManager: PushNotificationManager by lazy {
        PushNotificationManager(
            context = appContext,
            preferencesManager = preferencesManager
        )
    }

    val appUpdateManager: IsabiAppUpdateManager by lazy {
        IsabiAppUpdateManager(
            context = appContext,
            onUpdateDownloadedNotification = { versionHint ->
                pushNotificationManager.notifyAppUpdateReady(versionHint)
            }
        )
    }
}
