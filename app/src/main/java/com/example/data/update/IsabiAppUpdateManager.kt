package com.example.data.update

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import com.example.BuildConfig
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallException
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallErrorCode
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class AppUpdateStatus {
    IDLE,
    CHECKING,
    UP_TO_DATE,
    UPDATE_AVAILABLE,
    DOWNLOADING,
    DOWNLOADED,
    INSTALLING,
    FAILED,
    STORE_UNAVAILABLE
}

data class AppUpdateUiState(
    val currentVersionName: String = BuildConfig.VERSION_NAME,
    val currentVersionCode: Int = BuildConfig.VERSION_CODE,
    val status: AppUpdateStatus = AppUpdateStatus.IDLE,
    val availableVersionCode: Int? = null,
    val updatePriority: Int = 0,
    val isImmediateRecommended: Boolean = false,
    val bytesDownloaded: Long = 0L,
    val totalBytesToDownload: Long = 0L,
    val lastCheckedMs: Long = 0L,
    val statusMessage: String? = null,
    val promptDismissedForSession: Boolean = false
) {
    val downloadProgress: Float?
        get() = if (totalBytesToDownload > 0L) {
            (bytesDownloaded.toFloat() / totalBytesToDownload.toFloat()).coerceIn(0f, 1f)
        } else null

    val shouldShowGlobalPrompt: Boolean
        get() = status == AppUpdateStatus.UPDATE_AVAILABLE && (!promptDismissedForSession || isImmediateRecommended)
}

class IsabiAppUpdateManager(
    context: Context,
    private val onUpdateDownloadedNotification: (String?) -> Unit = {}
) {
    private val appContext = context.applicationContext
    private val playUpdateManager: AppUpdateManager = AppUpdateManagerFactory.create(appContext)
    private var latestUpdateInfo: AppUpdateInfo? = null
    private var listenerRegistered: Boolean = false

    private val _state = MutableStateFlow(AppUpdateUiState())
    val state: StateFlow<AppUpdateUiState> = _state.asStateFlow()

    private val installStateListener = InstallStateUpdatedListener { installState ->
        when (installState.installStatus()) {
            InstallStatus.PENDING -> {
                _state.update {
                    it.copy(
                        status = AppUpdateStatus.DOWNLOADING,
                        statusMessage = "Preparing update download..."
                    )
                }
            }
            InstallStatus.DOWNLOADING -> {
                val downloaded = installState.bytesDownloaded()
                val total = installState.totalBytesToDownload()
                _state.update {
                    it.copy(
                        status = AppUpdateStatus.DOWNLOADING,
                        bytesDownloaded = downloaded,
                        totalBytesToDownload = total,
                        statusMessage = "Downloading IsabiCare update..."
                    )
                }
            }
            InstallStatus.DOWNLOADED -> {
                val versionHint = _state.value.availableVersionCode?.let { "Build $it" }
                _state.update {
                    it.copy(
                        status = AppUpdateStatus.DOWNLOADED,
                        statusMessage = "Update downloaded and ready to install."
                    )
                }
                onUpdateDownloadedNotification(versionHint)
            }
            InstallStatus.INSTALLING -> {
                _state.update {
                    it.copy(
                        status = AppUpdateStatus.INSTALLING,
                        statusMessage = "Installing update..."
                    )
                }
            }
            InstallStatus.INSTALLED -> {
                unregisterListener()
                _state.update {
                    it.copy(
                        status = AppUpdateStatus.UP_TO_DATE,
                        statusMessage = "IsabiCare is up to date."
                    )
                }
            }
            InstallStatus.CANCELED -> {
                _state.update {
                    it.copy(
                        status = AppUpdateStatus.UPDATE_AVAILABLE,
                        statusMessage = "Update download cancelled."
                    )
                }
            }
            InstallStatus.FAILED -> {
                _state.update {
                    it.copy(
                        status = AppUpdateStatus.FAILED,
                        statusMessage = "Update failed. You can retry or update from Google Play."
                    )
                }
            }
            else -> Unit
        }
    }

    fun checkForUpdates(userInitiated: Boolean = false) {
        if (userInitiated) {
            _state.update {
                it.copy(
                    status = AppUpdateStatus.CHECKING,
                    statusMessage = "Checking Google Play for updates...",
                    promptDismissedForSession = false
                )
            }
        }

        playUpdateManager.appUpdateInfo
            .addOnSuccessListener { info ->
                latestUpdateInfo = info
                val now = System.currentTimeMillis()
                when {
                    info.installStatus() == InstallStatus.DOWNLOADED -> {
                        _state.update {
                            it.copy(
                                status = AppUpdateStatus.DOWNLOADED,
                                availableVersionCode = info.availableVersionCode(),
                                lastCheckedMs = now,
                                statusMessage = "Update downloaded and ready to install."
                            )
                        }
                    }
                    info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE -> {
                        val priority = info.updatePriority()
                        val stalenessDays = info.clientVersionStalenessDays() ?: 0
                        val preferImmediate = (priority >= IMMEDIATE_PRIORITY_THRESHOLD ||
                            stalenessDays >= IMMEDIATE_STALENESS_DAYS) &&
                            info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)
                        val flexibleAllowed = info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)
                        val immediateAllowed = info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)

                        if (flexibleAllowed || immediateAllowed) {
                            _state.update {
                                it.copy(
                                    status = AppUpdateStatus.UPDATE_AVAILABLE,
                                    availableVersionCode = info.availableVersionCode(),
                                    updatePriority = priority,
                                    isImmediateRecommended = preferImmediate || !flexibleAllowed,
                                    lastCheckedMs = now,
                                    statusMessage = "New update available (Build ${info.availableVersionCode()})."
                                )
                            }
                        } else {
                            _state.update {
                                it.copy(
                                    status = AppUpdateStatus.UP_TO_DATE,
                                    lastCheckedMs = now,
                                    statusMessage = null
                                )
                            }
                        }
                    }
                    info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS -> {
                        _state.update {
                            it.copy(
                                status = AppUpdateStatus.UPDATE_AVAILABLE,
                                availableVersionCode = info.availableVersionCode(),
                                isImmediateRecommended = true,
                                lastCheckedMs = now,
                                statusMessage = "Update in progress. Resume to finish installing."
                            )
                        }
                    }
                    else -> {
                        _state.update {
                            it.copy(
                                status = AppUpdateStatus.UP_TO_DATE,
                                availableVersionCode = null,
                                lastCheckedMs = now,
                                statusMessage = null
                            )
                        }
                    }
                }
            }
            .addOnFailureListener { error ->
                Log.w(TAG, "In-app update check failed", error)
                val now = System.currentTimeMillis()
                val errorCode = (error as? InstallException)?.errorCode
                val isStoreUnavailable = errorCode == InstallErrorCode.ERROR_APP_NOT_OWNED ||
                    errorCode == InstallErrorCode.ERROR_PLAY_STORE_NOT_FOUND ||
                    errorCode == InstallErrorCode.ERROR_API_NOT_AVAILABLE

                if (userInitiated) {
                    _state.update {
                        it.copy(
                            status = if (isStoreUnavailable) AppUpdateStatus.STORE_UNAVAILABLE else AppUpdateStatus.FAILED,
                            lastCheckedMs = now,
                            statusMessage = if (isStoreUnavailable) {
                                "Installed outside Google Play. Check Google Play Store for public releases."
                            } else {
                                "Could not check for updates right now. Please verify your internet connection."
                            }
                        )
                    }
                } else {
                    _state.update { it.copy(lastCheckedMs = now) }
                }
            }
    }

    fun checkResumeState(launcher: ActivityResultLauncher<IntentSenderRequest>) {
        playUpdateManager.appUpdateInfo.addOnSuccessListener { info ->
            latestUpdateInfo = info
            if (info.installStatus() == InstallStatus.DOWNLOADED) {
                _state.update {
                    it.copy(
                        status = AppUpdateStatus.DOWNLOADED,
                        availableVersionCode = info.availableVersionCode(),
                        statusMessage = "Update downloaded and ready to install."
                    )
                }
            } else if (info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS) {
                runCatching {
                    playUpdateManager.startUpdateFlowForResult(
                        info,
                        launcher,
                        AppUpdateOptions.newBuilder(AppUpdateType.IMMEDIATE).build()
                    )
                }
            }
        }
    }

    fun startInAppUpdate(
        launcher: ActivityResultLauncher<IntentSenderRequest>,
        preferImmediate: Boolean = _state.value.isImmediateRecommended
    ): Boolean {
        val info = latestUpdateInfo ?: return false
        val updateType = when {
            preferImmediate && info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) -> AppUpdateType.IMMEDIATE
            info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) -> AppUpdateType.FLEXIBLE
            info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) -> AppUpdateType.IMMEDIATE
            else -> return false
        }

        if (updateType == AppUpdateType.FLEXIBLE) {
            registerListener()
        }

        return try {
            playUpdateManager.startUpdateFlowForResult(
                info,
                launcher,
                AppUpdateOptions.newBuilder(updateType).build()
            )
            true
        } catch (e: Exception) {
            Log.w(TAG, "Failed to launch Play in-app update flow", e)
            _state.update {
                it.copy(
                    status = AppUpdateStatus.FAILED,
                    statusMessage = "Unable to launch in-app update. Try opening Google Play."
                )
            }
            false
        }
    }

    fun onActivityUpdateFlowResult(resultCode: Int) {
        when (resultCode) {
            Activity.RESULT_OK -> {
                _state.update {
                    it.copy(statusMessage = "Update accepted.")
                }
            }
            Activity.RESULT_CANCELED -> {
                _state.update {
                    it.copy(
                        promptDismissedForSession = !it.isImmediateRecommended,
                        statusMessage = if (it.isImmediateRecommended) {
                            "This update is recommended for safety and security."
                        } else {
                            "Update postponed. You can update anytime in Settings."
                        }
                    )
                }
            }
            else -> {
                _state.update {
                    it.copy(
                        status = AppUpdateStatus.FAILED,
                        statusMessage = "Update flow interrupted. Try again or open Google Play."
                    )
                }
            }
        }
    }

    fun completeFlexibleUpdate() {
        runCatching {
            playUpdateManager.completeUpdate()
        }.onFailure { error ->
            Log.w(TAG, "Failed to complete flexible update", error)
            _state.update {
                it.copy(statusMessage = "Could not restart to apply update. Try reopening the app.")
            }
        }
    }

    fun dismissPromptForSession() {
        _state.update { it.copy(promptDismissedForSession = true) }
    }

    fun openPlayStoreListing(context: Context = appContext) {
        val packageName = context.packageName
        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val webIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(marketIntent) }
            .onFailure { runCatching { context.startActivity(webIntent) } }
    }

    fun registerListener() {
        if (!listenerRegistered) {
            playUpdateManager.registerListener(installStateListener)
            listenerRegistered = true
        }
    }

    fun unregisterListener() {
        if (listenerRegistered) {
            runCatching { playUpdateManager.unregisterListener(installStateListener) }
            listenerRegistered = false
        }
    }

    companion object {
        private const val TAG = "IsabiAppUpdateMgr"
        private const val IMMEDIATE_PRIORITY_THRESHOLD = 4
        private const val IMMEDIATE_STALENESS_DAYS = 7
    }
}
