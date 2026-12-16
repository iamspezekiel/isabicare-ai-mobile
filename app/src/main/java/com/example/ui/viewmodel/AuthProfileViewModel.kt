package com.example.ui.viewmodel

import android.app.Activity
import android.os.Build
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.billing.PlayBillingManager
import com.example.data.billing.PlayBillingUiState
import com.example.data.remote.AuthRepository
import com.example.data.remote.AuthResult
import com.example.data.remote.UserRepository
import com.example.domain.model.AccountInfoUpdate
import com.example.domain.model.LoginActivityEntry
import com.example.domain.model.SubscriptionTier
import com.example.domain.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class AuthProfileViewModel(
    private val userRepository: UserRepository,
    private val authRepository: AuthRepository,
    private val playBillingManager: PlayBillingManager,
    private val currentUserId: String,
    private val displayName: String?,
    private val email: String?
) : ViewModel() {

    val billingState: StateFlow<PlayBillingUiState> = playBillingManager.state

    val profileState: StateFlow<UiState<UserProfile?>> = userRepository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing user profile", root)
            emit(UiState.Error(root.message ?: "Failed to load user profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val loginActivityState: StateFlow<UiState<List<LoginActivityEntry>>> =
        userRepository.observeLoginActivity(currentUserId)
            .map<List<LoginActivityEntry>, UiState<List<LoginActivityEntry>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing login activity", root)
                emit(UiState.Error(root.message ?: "Failed to load login activity"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _isClearingLoginHistory = MutableStateFlow(false)
    val isClearingLoginHistory: StateFlow<Boolean> = _isClearingLoginHistory.asStateFlow()

    private val _isDeletingAccount = MutableStateFlow(false)
    val isDeletingAccount: StateFlow<Boolean> = _isDeletingAccount.asStateFlow()

    private val _deleteAccountError = MutableStateFlow<String?>(null)
    val deleteAccountError: StateFlow<String?> = _deleteAccountError.asStateFlow()

    private val profileInitialized = CompletableDeferred<Unit>()
    private var loginSessionRecorded = false

    init {
        playBillingManager.startConnection()

        viewModelScope.launch {
            try {
                val res = userRepository.ensureProfileExists(currentUserId, displayName, email)
                if (res.isFailure) {
                    _statusMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Unable to initialize user profile."
                } else {
                    recordLoginSessionOnce("Google Sign-In")
                }
            } finally {
                profileInitialized.complete(Unit)
            }
        }

        viewModelScope.launch {
            profileInitialized.await()
            playBillingManager.verifiedEntitledTier.collect { entitledTier ->
                val res = userRepository.updateSubscriptionTier(currentUserId, entitledTier)
                if (res.isFailure) {
                    Log.w(TAG, "Failed syncing Google Play tier ${entitledTier.id} to Firestore", res.exceptionOrNull())
                }
            }
        }
    }

    private fun recordLoginSessionOnce(signInMethod: String) {
        if (loginSessionRecorded) return
        loginSessionRecorded = true
        val manufacturer = Build.MANUFACTURER.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()
        val deviceName = when {
            manufacturer.isNotBlank() && model.startsWith(manufacturer, ignoreCase = true) -> model
            manufacturer.isNotBlank() && model.isNotBlank() ->
                "${manufacturer.replaceFirstChar { it.uppercaseChar() }} $model"
            model.isNotBlank() -> model
            else -> "Android Device"
        }
        val osVersion = "Android ${Build.VERSION.RELEASE ?: Build.VERSION.SDK_INT}"
        val appVersion = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
        viewModelScope.launch {
            val res = userRepository.recordLoginActivity(
                userId = currentUserId,
                deviceName = deviceName,
                osVersion = osVersion,
                appVersion = appVersion,
                signInMethod = signInMethod
            )
            if (res.isFailure) {
                Log.w(TAG, "Failed to record login session", res.exceptionOrNull())
            }
        }
    }

    fun clearLoginHistory() {
        viewModelScope.launch {
            _isClearingLoginHistory.value = true
            val res = userRepository.clearLoginActivity(currentUserId)
            _isClearingLoginHistory.value = false
            _statusMessage.value = if (res.isSuccess) {
                "Login activity history cleared."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to clear login history."
            }
        }
    }

    fun saveAccountInfo(update: AccountInfoUpdate) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = userRepository.updateAccountInfo(
                userId = currentUserId,
                update = update
            )
            _isSaving.value = false
            _statusMessage.value = if (res.isSuccess) {
                "Account information updated."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to update account info."
            }
        }
    }

    fun saveEmergencySetup(
        contactName: String,
        contactPhone: String,
        contactRelation: String,
        shareLocationInSos: Boolean,
        primaryDoctorContact: String,
        primaryHospitalName: String,
        primaryHospitalNumber: String
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = userRepository.updateEmergencySetup(
                userId = currentUserId,
                contactName = contactName,
                contactPhone = contactPhone,
                contactRelation = contactRelation,
                shareLocationInSos = shareLocationInSos,
                primaryDoctorContact = primaryDoctorContact,
                primaryHospitalName = primaryHospitalName,
                primaryHospitalNumber = primaryHospitalNumber
            )
            _isSaving.value = false
            _statusMessage.value = if (res.isSuccess) {
                "Emergency settings saved."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to save emergency settings."
            }
        }
    }

    fun purchaseSubscription(activity: Activity, tier: SubscriptionTier) {
        if (tier.isPaid) {
            playBillingManager.launchSubscriptionPurchase(
                activity = activity,
                tier = tier,
                obfuscatedAccountId = currentUserId
            )
        } else {
            val activePlayProductId = playBillingManager.state.value.activePlayProductId
            if (activePlayProductId != null) {
                playBillingManager.openPlaySubscriptionsManagement(activity, activePlayProductId)
                _statusMessage.value = "Manage or cancel your subscription in Google Play."
            } else {
                syncFreeTier()
            }
        }
    }

    fun restorePurchases() {
        playBillingManager.refreshPurchases(userInitiated = true)
    }

    fun clearBillingStatusMessage() {
        playBillingManager.clearStatusMessage()
    }

    private fun syncFreeTier() {
        viewModelScope.launch {
            _isSaving.value = true
            val res = userRepository.updateSubscriptionTier(currentUserId, SubscriptionTier.FREE)
            _isSaving.value = false
            _statusMessage.value = if (res.isSuccess) {
                "You are on the ${SubscriptionTier.FREE.title} plan."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to update subscription."
            }
        }
    }

    fun setBiometricUnlock(enabled: Boolean) {
        viewModelScope.launch {
            val res = userRepository.updateBiometricEnabled(currentUserId, enabled)
            if (res.isFailure) {
                _statusMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to update biometric preference."
            }
        }
    }

    fun deleteAccount(
        activity: Activity,
        walletHandle: String?,
        onClearLocalData: suspend () -> Unit,
        onAccountDeleted: () -> Unit
    ) {
        if (_isDeletingAccount.value) return
        viewModelScope.launch {
            _isDeletingAccount.value = true
            _deleteAccountError.value = null
            try {
                // 1. Fresh Google re-authentication required before permanent deletion
                when (val reauth = authRepository.reauthenticateWithGoogle(activity)) {
                    is AuthResult.Success -> Unit
                    AuthResult.Cancelled -> {
                        _deleteAccountError.value = "Google verification cancelled. Account was not deleted."
                        return@launch
                    }
                    is AuthResult.Error -> {
                        _deleteAccountError.value = reauth.message
                        return@launch
                    }
                }

                // 2. Delete user cloud records (blocks safely if NGN wallet balance > 0)
                val cloudDelete = userRepository.deleteAllUserCloudData(
                    userId = currentUserId,
                    email = email,
                    walletHandle = walletHandle
                )
                if (cloudDelete.isFailure) {
                    _deleteAccountError.value = cloudDelete.exceptionOrNull()?.localizedMessage
                        ?: "Could not delete cloud account data. Check your internet connection and try again."
                    return@launch
                }

                // 3. Delete Firebase Authentication account and clear Credential Manager state
                val authDelete = authRepository.deleteCurrentUserAccount(activity)
                if (authDelete.isFailure) {
                    _deleteAccountError.value = authDelete.exceptionOrNull()?.localizedMessage
                        ?: "Unable to delete Google login record. Please re-verify and try again."
                    return@launch
                }

                // 4. Clear all local caches, Room databases, preferences, and encrypted keys
                onClearLocalData()
                onAccountDeleted()
            } finally {
                _isDeletingAccount.value = false
            }
        }
    }

    fun clearDeleteAccountError() {
        _deleteAccountError.value = null
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    private companion object {
        const val TAG = "AuthProfileVM"
    }
}
