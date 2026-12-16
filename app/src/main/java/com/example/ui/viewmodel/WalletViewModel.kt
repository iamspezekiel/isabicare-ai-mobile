package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CryptoWalletConnection
import com.example.data.local.CryptoWalletProvider
import com.example.data.local.PreferencesManager
import com.example.data.local.VirtualAccountMeta
import com.example.data.remote.FlutterwaveConfig
import com.example.data.remote.SolanaMwaCoordinator
import com.example.data.remote.SolanaOnChainTxSummary
import com.example.data.remote.SolanaSecretsConfig
import com.example.data.remote.WalletRepository
import com.example.domain.model.BankInfo
import com.example.domain.model.WalletAccount
import com.example.domain.model.WalletSegment
import com.example.domain.model.WalletTransaction
import com.example.util.InputSanitizers
import com.example.util.NigerianBanks
import com.google.firebase.firestore.FirebaseFirestoreException
import com.solana.mobilewalletadapter.clientlib.ActivityResultSender
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class WalletUiControls(
    val activeSegment: WalletSegment = WalletSegment.NGN,
    val isUnlocked: Boolean = false,
    val pinError: String? = null,
    val actionMessage: String? = null,
    val walletInitError: String? = null,
    val isProcessing: Boolean = false,
    val processingLabel: String? = null,
    val isRefreshing: Boolean = false,
    val showPinResetDialog: Boolean = false,
    val pinResetVerified: Boolean = false,
    // Flutterwave NGN Wallet state
    val flutterwaveConfigured: Boolean = FlutterwaveConfig.isConfigured(),
    val flutterwaveTestMode: Boolean = FlutterwaveConfig.isTestMode(),
    val pendingCheckoutUrl: String? = null,
    val lastCheckoutTxRef: String? = null,
    val virtualAccountMeta: VirtualAccountMeta? = null,
    val showCreateVirtualAccountDialog: Boolean = false,
    val isProvisioningVirtualAccount: Boolean = false,
    val virtualAccountError: String? = null,
    val isSyncingVirtualAccountDeposits: Boolean = false,
    val nigerianBanks: List<BankInfo> = NigerianBanks.all,
    val banksLoadedFromFlutterwave: Boolean = false,
    val isLoadingBanks: Boolean = false,
    val resolvedAccountName: String? = null,
    val isResolvingAccount: Boolean = false,
    val accountResolveError: String? = null,
    // Solana Mainnet state
    val rpcConfigured: Boolean = SolanaSecretsConfig.isRpcConfigured(),
    val cryptoConnection: CryptoWalletConnection? = null,
    val hasLocalSigningKey: Boolean = false,
    val isSyncingSolana: Boolean = false,
    val solanaSyncError: String? = null,
    val liveSolUsdPrice: Double? = null,
    val recentOnChainTxs: List<SolanaOnChainTxSummary> = emptyList(),
    // Crypto wallet connection modal state
    val showCryptoConnectSheet: Boolean = false,
    val isCryptoConnectLoading: Boolean = false,
    val cryptoConnectError: String? = null
)

class WalletViewModel(
    private val walletRepository: WalletRepository,
    private val preferencesManager: PreferencesManager,
    private val mwaCoordinator: SolanaMwaCoordinator,
    private val currentUserId: String,
    private val displayName: String?,
    private val email: String?
) : ViewModel() {

    val walletState: StateFlow<UiState<WalletAccount?>> = walletRepository.observeWallet(currentUserId)
        .map<WalletAccount?, UiState<WalletAccount?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing wallet", root)
            emit(UiState.Error(root.message ?: "Failed to load wallet"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val transactionsState: StateFlow<UiState<List<WalletTransaction>>> = walletRepository.observeTransactions(currentUserId)
        .map<List<WalletTransaction>, UiState<List<WalletTransaction>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing transactions", root)
            emit(UiState.Error(root.message ?: "Failed to load transactions"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _controls = MutableStateFlow(
        WalletUiControls(
            isUnlocked = preferencesManager.isWalletSessionActive(currentUserId),
            virtualAccountMeta = walletRepository.getVirtualAccountMeta(currentUserId),
            cryptoConnection = walletRepository.getCryptoConnection(currentUserId),
            hasLocalSigningKey = walletRepository.getEncryptedSolanaSecretKey(currentUserId) != null
        )
    )
    val controls: StateFlow<WalletUiControls> = _controls.asStateFlow()

    private var dynamicExpiryJob: Job? = null
    private var resolveAccountJob: Job? = null

    init {
        viewModelScope.launch {
            val res = walletRepository.ensureWalletExists(currentUserId, displayName, email)
            if (res.isFailure) {
                _controls.update {
                    it.copy(walletInitError = res.exceptionOrNull()?.localizedMessage ?: "Failed to initialize wallet.")
                }
            } else {
                scheduleDynamicAccountExpiration(_controls.value.virtualAccountMeta, notifyOnImmediateExpiry = false)
                // Automatically claim any incoming P2P transfers waiting for this user
                claimIncomingP2pTransfersInternal(notifyOnCredit = true)
                // If user already has a connected Solana Mainnet wallet & RPC is configured, refresh live balances
                val connectedAddr = walletRepository.getCryptoConnection(currentUserId)?.address
                if (!connectedAddr.isNullOrBlank() && SolanaSecretsConfig.isRpcConfigured()) {
                    syncSolanaMainnet(connectedAddr, notifyOnSuccess = false)
                }
                if (FlutterwaveConfig.isConfigured()) {
                    loadFlutterwaveBanks()
                    reconcilePendingWithdrawalsInternal(notifyOnUpdate = true)
                }
            }
        }
        // Monitor 5-minute sliding inactivity lock window
        viewModelScope.launch {
            while (isActive) {
                delay(15_000L)
                if (_controls.value.isUnlocked && !preferencesManager.isWalletSessionActive(currentUserId)) {
                    _controls.update { it.copy(isUnlocked = false) }
                }
            }
        }
    }

    private fun scheduleDynamicAccountExpiration(
        meta: VirtualAccountMeta?,
        notifyOnImmediateExpiry: Boolean = true
    ) {
        dynamicExpiryJob?.cancel()
        dynamicExpiryJob = null
        if (meta == null || meta.isPermanent || meta.expiresAtMs <= 0L) return
        val remainingMs = meta.expiresAtMs - System.currentTimeMillis()
        if (remainingMs <= 0L) {
            expireDynamicVirtualAccount(notifyUser = notifyOnImmediateExpiry)
            return
        }
        dynamicExpiryJob = viewModelScope.launch {
            delay(remainingMs)
            expireDynamicVirtualAccount(notifyUser = true)
        }
    }

    fun expireDynamicVirtualAccount(notifyUser: Boolean = true) {
        val currentMeta = _controls.value.virtualAccountMeta
        val walletHasAcct = (walletState.value as? UiState.Success)?.data?.virtualAccountNumber?.isNotBlank() == true
        if (currentMeta?.isPermanent == true) return
        if (currentMeta == null && !walletHasAcct) return

        dynamicExpiryJob?.cancel()
        dynamicExpiryJob = null
        _controls.update {
            it.copy(
                virtualAccountMeta = null,
                actionMessage = if (notifyUser) {
                    "Your one-time NGN account expired. Generate a new one to deposit."
                } else {
                    it.actionMessage
                }
            )
        }
        viewModelScope.launch {
            walletRepository.expireDynamicVirtualAccount(currentUserId)
        }
    }

    private fun refreshLocalCryptoState() {
        _controls.update {
            it.copy(
                cryptoConnection = walletRepository.getCryptoConnection(currentUserId),
                hasLocalSigningKey = walletRepository.getEncryptedSolanaSecretKey(currentUserId) != null,
                rpcConfigured = SolanaSecretsConfig.isRpcConfigured()
            )
        }
    }

    fun selectSegment(segment: WalletSegment) {
        touchSessionIfUnlocked()
        _controls.update { it.copy(activeSegment = segment) }
        if (segment == WalletSegment.CRYPTO) {
            val addr = _controls.value.cryptoConnection?.address
                ?: (walletState.value as? UiState.Success)?.data?.solanaAddress
            if (!addr.isNullOrBlank() && SolanaSecretsConfig.isRpcConfigured()) {
                syncSolanaMainnet(addr, notifyOnSuccess = false)
            }
        }
    }

    fun createInitialPin(pin: String, confirmPin: String, onSuccess: () -> Unit = {}) {
        if (_controls.value.isProcessing) return
        if (!InputSanitizers.isValidPin(pin)) {
            _controls.update { it.copy(pinError = "Enter a valid 4-digit PIN.") }
            return
        }
        if (pin != confirmPin) {
            _controls.update { it.copy(pinError = "PINs do not match.") }
            return
        }
        viewModelScope.launch {
            _controls.update { it.copy(isProcessing = true, pinError = null) }
            val res = walletRepository.setWalletPin(currentUserId, pin)
            _controls.update {
                if (res.isSuccess) {
                    it.copy(isProcessing = false, isUnlocked = true, actionMessage = "Transaction PIN created.")
                } else {
                    it.copy(isProcessing = false, pinError = res.exceptionOrNull()?.localizedMessage ?: "Failed to save PIN.")
                }
            }
            if (res.isSuccess) onSuccess()
        }
    }

    fun unlockWithPin(enteredPin: String) {
        val wallet = (walletState.value as? UiState.Success)?.data ?: return
        if (walletRepository.verifyPin(currentUserId, enteredPin, wallet.pinHash)) {
            _controls.update { it.copy(isUnlocked = true, pinError = null) }
        } else {
            _controls.update { it.copy(pinError = "Incorrect 4-digit PIN.") }
        }
    }

    fun unlockWithBiometric() {
        preferencesManager.recordWalletUnlockActivity(currentUserId)
        _controls.update { it.copy(isUnlocked = true, pinError = null) }
    }

    fun lockWallet() {
        preferencesManager.lockWalletSession(currentUserId)
        _controls.update { it.copy(isUnlocked = false) }
    }

    fun changePin(currentPin: String, newPin: String, confirmPin: String, onSuccess: () -> Unit = {}) {
        if (_controls.value.isProcessing) return
        val wallet = (walletState.value as? UiState.Success)?.data ?: return
        if (!InputSanitizers.isValidPin(currentPin)) {
            _controls.update { it.copy(pinError = "Enter your current 4-digit PIN.") }
            return
        }
        if (!InputSanitizers.isValidPin(newPin)) {
            _controls.update { it.copy(pinError = "New PIN must be 4 digits.") }
            return
        }
        if (newPin != confirmPin) {
            _controls.update { it.copy(pinError = "New PINs do not match.") }
            return
        }
        viewModelScope.launch {
            _controls.update { it.copy(isProcessing = true, pinError = null) }
            val res = walletRepository.changeWalletPin(currentUserId, currentPin, newPin, wallet.pinHash)
            _controls.update {
                if (res.isSuccess) {
                    it.copy(isProcessing = false, pinError = null, actionMessage = "Wallet PIN updated.")
                } else {
                    it.copy(
                        isProcessing = false,
                        pinError = res.exceptionOrNull()?.localizedMessage ?: "Failed to update PIN."
                    )
                }
            }
            if (res.isSuccess) onSuccess()
        }
    }

    fun setPinResetVerified(verified: Boolean) {
        _controls.update { it.copy(pinResetVerified = verified, pinError = null) }
    }

    fun resetPinAfterReauth(newPin: String, confirmPin: String, onSuccess: () -> Unit = {}) {
        if (_controls.value.isProcessing) return
        if (!_controls.value.pinResetVerified) {
            _controls.update { it.copy(pinError = "Please verify your Google account first.") }
            return
        }
        if (!InputSanitizers.isValidPin(newPin)) {
            _controls.update { it.copy(pinError = "New PIN must be 4 digits.") }
            return
        }
        if (newPin != confirmPin) {
            _controls.update { it.copy(pinError = "PINs do not match.") }
            return
        }
        viewModelScope.launch {
            _controls.update { it.copy(isProcessing = true, pinError = null) }
            val res = walletRepository.setWalletPin(currentUserId, newPin)
            _controls.update {
                if (res.isSuccess) {
                    it.copy(
                        isProcessing = false,
                        showPinResetDialog = false,
                        pinResetVerified = false,
                        isUnlocked = true,
                        actionMessage = "Wallet PIN reset successfully."
                    )
                } else {
                    it.copy(
                        isProcessing = false,
                        pinError = res.exceptionOrNull()?.localizedMessage ?: "Failed to reset PIN."
                    )
                }
            }
            if (res.isSuccess) onSuccess()
        }
    }

    // =========================================================================
    // Flutterwave NGN Wallet Operations (Checkout, Verification, VA, Payouts)
    // =========================================================================

    fun startFlutterwaveDeposit(amountNgn: Double) {
        if (_controls.value.isProcessing) return
        if (!FlutterwaveConfig.isConfigured()) {
            _controls.update {
                it.copy(
                    flutterwaveConfigured = false,
                    actionMessage = FLW_SETUP_MESSAGE
                )
            }
            return
        }
        viewModelScope.launch {
            _controls.update { it.copy(isProcessing = true) }
            val res = walletRepository.startFlutterwaveCheckout(
                userId = currentUserId,
                amountNgn = amountNgn,
                email = email,
                fullName = displayName
            )
            _controls.update {
                if (res.isSuccess) {
                    val session = res.getOrThrow()
                    it.copy(
                        isProcessing = false,
                        pendingCheckoutUrl = session.checkoutUrl,
                        lastCheckoutTxRef = session.txRef
                    )
                } else {
                    it.copy(
                        isProcessing = false,
                        actionMessage = res.exceptionOrNull()?.localizedMessage
                            ?: "Unable to start Flutterwave checkout."
                    )
                }
            }
        }
    }

    fun consumePendingCheckoutUrl() {
        _controls.update { it.copy(pendingCheckoutUrl = null) }
    }

    fun verifyFlutterwaveDeposit(transactionId: String?, txRef: String?) {
        if (_controls.value.isProcessing) return
        if (!FlutterwaveConfig.isConfigured()) {
            _controls.update {
                it.copy(
                    flutterwaveConfigured = false,
                    actionMessage = FLW_SETUP_MESSAGE
                )
            }
            return
        }
        viewModelScope.launch {
            _controls.update { it.copy(isProcessing = true) }
            val res = walletRepository.verifyAndCreditFlutterwaveDeposit(
                userId = currentUserId,
                transactionId = transactionId,
                txRef = txRef
            )
            var refreshedMeta: VirtualAccountMeta? = null
            var shouldReschedule = false
            _controls.update {
                if (res.isSuccess) {
                    val verified = res.getOrThrow()
                    val updatedMeta = walletRepository.getVirtualAccountMeta(currentUserId)
                    refreshedMeta = updatedMeta
                    shouldReschedule = true
                    it.copy(
                        isProcessing = false,
                        lastCheckoutTxRef = null,
                        virtualAccountMeta = updatedMeta,
                        actionMessage = "Verified! ₦${"%,.2f".format(verified.amountNgn)} credited via Flutterwave."
                    )
                } else {
                    it.copy(
                        isProcessing = false,
                        actionMessage = res.exceptionOrNull()?.localizedMessage
                            ?: "Flutterwave verification failed."
                    )
                }
            }
            if (shouldReschedule) {
                scheduleDynamicAccountExpiration(refreshedMeta)
            }
        }
    }

    fun setShowCreateVirtualAccountDialog(show: Boolean) {
        _controls.update { it.copy(showCreateVirtualAccountDialog = show, virtualAccountError = null) }
    }

    fun createFlutterwaveVirtualAccount(
        firstName: String,
        lastName: String,
        phoneNumber: String,
        isPermanent: Boolean,
        bvn: String?,
        amountNgn: Double?
    ) {
        if (_controls.value.isProvisioningVirtualAccount) return
        if (!FlutterwaveConfig.isConfigured()) {
            _controls.update {
                it.copy(
                    flutterwaveConfigured = false,
                    virtualAccountError = FLW_SETUP_MESSAGE
                )
            }
            return
        }
        viewModelScope.launch {
            _controls.update { it.copy(isProvisioningVirtualAccount = true, virtualAccountError = null) }
            val res = walletRepository.provisionFlutterwaveVirtualAccount(
                userId = currentUserId,
                email = email,
                firstName = if (isPermanent) firstName else "",
                lastName = if (isPermanent) lastName else "",
                phoneNumber = if (isPermanent) phoneNumber else "",
                isPermanent = isPermanent,
                bvn = bvn,
                amountNgn = amountNgn
            )
            var createdMeta: VirtualAccountMeta? = null
            var createdOk = false
            _controls.update {
                if (res.isSuccess) {
                    val va = res.getOrThrow()
                    val updatedMeta = walletRepository.getVirtualAccountMeta(currentUserId)
                    createdMeta = updatedMeta
                    createdOk = true
                    val modeLabel = if (va.isPermanent) "Permanent" else "One-time"
                    it.copy(
                        isProvisioningVirtualAccount = false,
                        showCreateVirtualAccountDialog = false,
                        virtualAccountError = null,
                        virtualAccountMeta = updatedMeta,
                        actionMessage = "$modeLabel NGN account ready: ${va.bankName} (${va.accountNumber})."
                    )
                } else {
                    val msg = res.exceptionOrNull()?.localizedMessage
                        ?: "Could not generate Flutterwave virtual account."
                    it.copy(
                        isProvisioningVirtualAccount = false,
                        virtualAccountError = msg,
                        actionMessage = msg
                    )
                }
            }
            if (createdOk) {
                scheduleDynamicAccountExpiration(createdMeta)
            }
        }
    }

    fun syncVirtualAccountDeposits(notifyWhenNoneFound: Boolean = true) {
        if (_controls.value.isSyncingVirtualAccountDeposits) return
        if (!FlutterwaveConfig.isConfigured()) {
            if (notifyWhenNoneFound) {
                _controls.update {
                    it.copy(
                        flutterwaveConfigured = false,
                        actionMessage = FLW_SETUP_MESSAGE
                    )
                }
            }
            return
        }
        viewModelScope.launch {
            _controls.update { it.copy(isSyncingVirtualAccountDeposits = true) }
            val res = walletRepository.syncIncomingVirtualAccountDeposits(
                userId = currentUserId,
                email = email
            )
            var syncedMeta: VirtualAccountMeta? = null
            var syncedOk = false
            _controls.update {
                if (res.isSuccess) {
                    val sync = res.getOrThrow()
                    val updatedMeta = walletRepository.getVirtualAccountMeta(currentUserId)
                    syncedMeta = updatedMeta
                    syncedOk = true
                    val msg = when {
                        sync.creditedCount > 0 -> "Credited ${sync.creditedCount} incoming Flutterwave transfer(s) totaling ₦${"%,.2f".format(sync.totalCreditedNgn)}!"
                        notifyWhenNoneFound -> "No new settled Flutterwave transfers found yet."
                        else -> it.actionMessage
                    }
                    it.copy(
                        isSyncingVirtualAccountDeposits = false,
                        virtualAccountMeta = updatedMeta,
                        actionMessage = msg
                    )
                } else {
                    val err = res.exceptionOrNull()?.localizedMessage ?: "Unable to check Flutterwave transfers."
                    it.copy(
                        isSyncingVirtualAccountDeposits = false,
                        actionMessage = if (notifyWhenNoneFound) err else it.actionMessage
                    )
                }
            }
            if (syncedOk) {
                scheduleDynamicAccountExpiration(syncedMeta)
            }
        }
    }

    fun loadFlutterwaveBanks(force: Boolean = false) {
        if (_controls.value.isLoadingBanks || !FlutterwaveConfig.isConfigured()) return
        if (!force && _controls.value.banksLoadedFromFlutterwave) return
        viewModelScope.launch {
            _controls.update { it.copy(isLoadingBanks = true) }
            val res = walletRepository.fetchFlutterwaveNigerianBanks()
            _controls.update {
                val fetched = res.getOrNull()?.takeIf { list -> list.isNotEmpty() }
                it.copy(
                    isLoadingBanks = false,
                    nigerianBanks = fetched ?: it.nigerianBanks,
                    banksLoadedFromFlutterwave = it.banksLoadedFromFlutterwave || fetched != null
                )
            }
        }
    }

    fun resolveWithdrawalAccount(bankCode: String, accountNumber: String) {
        resolveAccountJob?.cancel()
        if (!FlutterwaveConfig.isConfigured()) {
            _controls.update {
                it.copy(
                    isResolvingAccount = false,
                    resolvedAccountName = null,
                    accountResolveError = FLW_SETUP_MESSAGE
                )
            }
            return
        }
        resolveAccountJob = viewModelScope.launch {
            _controls.update {
                it.copy(isResolvingAccount = true, resolvedAccountName = null, accountResolveError = null)
            }
            val res = walletRepository.resolveNigerianBankAccount(
                accountNumber = accountNumber,
                bankCode = bankCode
            )
            _controls.update {
                if (res.isSuccess) {
                    it.copy(
                        isResolvingAccount = false,
                        resolvedAccountName = res.getOrThrow().accountName,
                        accountResolveError = null
                    )
                } else {
                    it.copy(
                        isResolvingAccount = false,
                        resolvedAccountName = null,
                        accountResolveError = res.exceptionOrNull()?.localizedMessage ?: "Account lookup failed."
                    )
                }
            }
        }
    }

    fun clearResolvedAccount() {
        resolveAccountJob?.cancel()
        resolveAccountJob = null
        _controls.update {
            it.copy(resolvedAccountName = null, accountResolveError = null, isResolvingAccount = false)
        }
    }

    fun verifyWalletPin(pin: String): Boolean {
        val wallet = (walletState.value as? UiState.Success)?.data ?: return false
        return walletRepository.verifyPin(currentUserId, pin, wallet.pinHash)
    }

    fun withdrawToBank(
        bankCode: String,
        bankName: String,
        accountNumber: String,
        amountNgn: Double,
        pin: String,
        biometricApproved: Boolean = false,
        accountName: String? = null
    ) {
        if (_controls.value.isProcessing) return
        val wallet = (walletState.value as? UiState.Success)?.data ?: return
        if (!biometricApproved && !walletRepository.verifyPin(currentUserId, pin, wallet.pinHash)) {
            _controls.update { it.copy(actionMessage = "Incorrect Transaction PIN.") }
            return
        }
        if (biometricApproved && !wallet.pinConfigured) {
            _controls.update { it.copy(actionMessage = "Set up a wallet PIN before authorizing transactions.") }
            return
        }
        if (!FlutterwaveConfig.isConfigured()) {
            _controls.update {
                it.copy(
                    flutterwaveConfigured = false,
                    actionMessage = FLW_SETUP_MESSAGE
                )
            }
            return
        }
        val resolvedName = accountName?.takeIf { it.isNotBlank() } ?: _controls.value.resolvedAccountName
        viewModelScope.launch {
            _controls.update {
                it.copy(
                    isProcessing = true,
                    processingLabel = "Submitting ₦${"%,.2f".format(amountNgn)} payout to $bankName..."
                )
            }
            val res = walletRepository.withdrawToBank(
                userId = currentUserId,
                bankCode = bankCode,
                bankName = bankName,
                accountNumber = accountNumber,
                amountNgn = amountNgn,
                resolvedAccountName = resolvedName
            )
            _controls.update {
                if (res.isSuccess) {
                    val receipt = res.getOrThrow()
                    val statusSummary = if (receipt.status == "completed") {
                        "completed"
                    } else {
                        "queued for settlement"
                    }
                    it.copy(
                        isProcessing = false,
                        processingLabel = null,
                        resolvedAccountName = null,
                        accountResolveError = null,
                        actionMessage = "Withdrawal of ₦${"%,.2f".format(amountNgn)} to ${receipt.bankName} $statusSummary."
                    )
                } else {
                    it.copy(
                        isProcessing = false,
                        processingLabel = null,
                        actionMessage = res.exceptionOrNull()?.localizedMessage ?: "Withdrawal failed."
                    )
                }
            }
        }
    }

    private suspend fun reconcilePendingWithdrawalsInternal(notifyOnUpdate: Boolean) {
        val syncRes = walletRepository.reconcilePendingWithdrawals(currentUserId)
        val sync = syncRes.getOrNull() ?: return
        if (!notifyOnUpdate) return
        val msg = when {
            sync.refundedCount > 0 -> {
                val reasonSuffix = sync.lastFailureReason?.let { " ($it)" }.orEmpty()
                "Bank withdrawal failed$reasonSuffix. Refunded ₦${"%,.2f".format(sync.totalRefundedNgn)} to your NGN wallet."
            }
            sync.completedCount > 0 -> {
                "${sync.completedCount} pending bank withdrawal(s) settled successfully."
            }
            else -> null
        }
        if (msg != null) {
            _controls.update { it.copy(actionMessage = msg) }
        }
    }

    fun sendP2pTransfer(
        recipient: String,
        amountNgn: Double,
        note: String,
        pin: String,
        biometricApproved: Boolean = false
    ) {
        if (_controls.value.isProcessing) return
        val wallet = (walletState.value as? UiState.Success)?.data ?: return
        if (!biometricApproved && !walletRepository.verifyPin(currentUserId, pin, wallet.pinHash)) {
            _controls.update { it.copy(actionMessage = "Incorrect Transaction PIN.") }
            return
        }
        if (biometricApproved && !wallet.pinConfigured) {
            _controls.update { it.copy(actionMessage = "Set up a wallet PIN before authorizing transactions.") }
            return
        }
        viewModelScope.launch {
            _controls.update { it.copy(isProcessing = true) }
            val res = walletRepository.sendP2pTransfer(
                userId = currentUserId,
                recipient = recipient,
                amountNgn = amountNgn,
                note = note
            )
            _controls.update {
                if (res.isSuccess) {
                    val resolvedRecipient = res.getOrThrow()
                    it.copy(
                        isProcessing = false,
                        actionMessage = "Sent ₦${"%,.2f".format(amountNgn)} to $resolvedRecipient."
                    )
                } else {
                    it.copy(
                        isProcessing = false,
                        actionMessage = res.exceptionOrNull()?.localizedMessage ?: "Transfer failed."
                    )
                }
            }
        }
    }

    private suspend fun claimIncomingP2pTransfersInternal(notifyOnCredit: Boolean) {
        val claimRes = walletRepository.claimIncomingP2pTransfers(currentUserId)
        val claimed = claimRes.getOrNull() ?: return
        if (claimed.claimedCount > 0 && notifyOnCredit) {
            _controls.update {
                it.copy(
                    actionMessage = "Received ${claimed.claimedCount} P2P transfer(s) totaling ₦${"%,.2f".format(claimed.totalClaimedNgn)}!"
                )
            }
        }
    }

    // =========================================================================
    // Solana Mainnet Wallet Connect Flows (Phantom / MWA & Key / Address)
    // =========================================================================

    fun setShowCryptoConnectSheet(show: Boolean) {
        _controls.update {
            it.copy(
                showCryptoConnectSheet = show,
                cryptoConnectError = null
            )
        }
    }

    fun connectWithMwa(activityResultSender: ActivityResultSender) {
        if (_controls.value.isCryptoConnectLoading) return
        viewModelScope.launch {
            _controls.update { it.copy(isCryptoConnectLoading = true, cryptoConnectError = null) }
            val mwaRes = mwaCoordinator.connectWallet(activityResultSender)
            if (mwaRes.isFailure) {
                _controls.update {
                    it.copy(
                        isCryptoConnectLoading = false,
                        cryptoConnectError = mwaRes.exceptionOrNull()?.localizedMessage ?: "Wallet connection failed."
                    )
                }
                return@launch
            }
            val connected = mwaRes.getOrThrow()
            val saveRes = walletRepository.connectExternalMwaWallet(
                userId = currentUserId,
                addressBase58 = connected.addressBase58,
                mwaAuthToken = connected.authToken,
                walletLabel = connected.walletLabel
            )
            refreshLocalCryptoState()
            _controls.update {
                it.copy(
                    isCryptoConnectLoading = false,
                    showCryptoConnectSheet = saveRes.isFailure,
                    cryptoConnectError = saveRes.exceptionOrNull()?.localizedMessage,
                    actionMessage = if (saveRes.isSuccess) {
                        "Connected ${connected.walletLabel} (${connected.addressBase58.take(6)}...)"
                    } else null
                )
            }
            if (saveRes.isSuccess) {
                syncSolanaMainnet(connected.addressBase58, notifyOnSuccess = false)
            }
        }
    }

    fun createNewSolanaKeypairWallet() {
        if (_controls.value.isCryptoConnectLoading) return
        viewModelScope.launch {
            _controls.update { it.copy(isCryptoConnectLoading = true, cryptoConnectError = null) }
            val res = walletRepository.generateAndConnectEd25519Wallet(currentUserId)
            refreshLocalCryptoState()
            _controls.update {
                it.copy(
                    isCryptoConnectLoading = false,
                    showCryptoConnectSheet = res.isFailure,
                    cryptoConnectError = res.exceptionOrNull()?.localizedMessage,
                    actionMessage = if (res.isSuccess) {
                        "Solana Mainnet wallet created: ${res.getOrNull()?.take(8)}..."
                    } else null
                )
            }
            res.getOrNull()?.let { syncSolanaMainnet(it, notifyOnSuccess = false) }
        }
    }

    fun importSolanaSecretKey(rawSecret: String) {
        if (_controls.value.isCryptoConnectLoading) return
        viewModelScope.launch {
            _controls.update { it.copy(isCryptoConnectLoading = true, cryptoConnectError = null) }
            val res = walletRepository.importAndConnectEd25519Wallet(currentUserId, rawSecret)
            refreshLocalCryptoState()
            _controls.update {
                it.copy(
                    isCryptoConnectLoading = false,
                    showCryptoConnectSheet = res.isFailure,
                    cryptoConnectError = res.exceptionOrNull()?.localizedMessage,
                    actionMessage = if (res.isSuccess) {
                        "Solana Mainnet wallet imported: ${res.getOrNull()?.take(8)}..."
                    } else null
                )
            }
            res.getOrNull()?.let { syncSolanaMainnet(it, notifyOnSuccess = false) }
        }
    }

    fun connectWatchSolanaAddress(address: String) {
        if (_controls.value.isCryptoConnectLoading) return
        viewModelScope.launch {
            _controls.update { it.copy(isCryptoConnectLoading = true, cryptoConnectError = null) }
            val res = walletRepository.connectWatchSolanaAddress(currentUserId, address)
            refreshLocalCryptoState()
            _controls.update {
                it.copy(
                    isCryptoConnectLoading = false,
                    showCryptoConnectSheet = res.isFailure,
                    cryptoConnectError = res.exceptionOrNull()?.localizedMessage,
                    actionMessage = if (res.isSuccess) {
                        "Tracking Solana address ${res.getOrNull()?.take(8)}..."
                    } else null
                )
            }
            res.getOrNull()?.let { syncSolanaMainnet(it, notifyOnSuccess = false) }
        }
    }

    fun disconnectCryptoWallet() {
        if (_controls.value.isProcessing) return
        viewModelScope.launch {
            _controls.update { it.copy(isProcessing = true, processingLabel = "Disconnecting Solana wallet...") }
            mwaCoordinator.clearCachedAuthToken()
            val res = walletRepository.disconnectCryptoWallet(currentUserId)
            refreshLocalCryptoState()
            _controls.update {
                it.copy(
                    isProcessing = false,
                    processingLabel = null,
                    liveSolUsdPrice = null,
                    recentOnChainTxs = emptyList(),
                    solanaSyncError = null,
                    actionMessage = if (res.isSuccess) "Crypto wallet disconnected." else res.exceptionOrNull()?.localizedMessage
                )
            }
        }
    }

    fun getEncryptedSecretKeyBackup(): String? =
        walletRepository.getEncryptedSolanaSecretKey(currentUserId)

    fun getPrivateKeyFailedAttempts(): Int =
        preferencesManager.getPrivateKeyFailedAttempts(currentUserId)

    fun getPrivateKeyLockoutUntilMs(): Long =
        preferencesManager.getPrivateKeyLockoutUntilMs(currentUserId)

    fun recordPrivateKeyFailedAttempt(): Pair<Int, Long> =
        preferencesManager.recordPrivateKeyFailedAttempt(currentUserId)

    fun resetPrivateKeyLockout() {
        preferencesManager.resetPrivateKeyLockout(currentUserId)
    }

    /**
     * Executes a live Solana Mainnet-Beta SOL or USDC transfer.
     * Requires 4-digit Wallet PIN or Biometric verification before signing & broadcasting.
     */
    fun sendLiveSolanaAsset(
        currency: String,
        recipientAddress: String,
        amount: Double,
        pin: String,
        mwaSender: ActivityResultSender?,
        biometricApproved: Boolean = false
    ) {
        if (_controls.value.isProcessing) return
        val wallet = (walletState.value as? UiState.Success)?.data ?: return
        if (!biometricApproved && !walletRepository.verifyPin(currentUserId, pin, wallet.pinHash)) {
            _controls.update { it.copy(actionMessage = "Incorrect Transaction PIN.") }
            return
        }
        if (biometricApproved && !wallet.pinConfigured) {
            _controls.update { it.copy(actionMessage = "Set up a wallet PIN before authorizing transactions.") }
            return
        }
        val conn = _controls.value.cryptoConnection
        if (conn == null || conn.address.isBlank()) {
            _controls.update {
                it.copy(
                    showCryptoConnectSheet = true,
                    actionMessage = "Connect a Solana wallet first."
                )
            }
            return
        }
        if (!SolanaSecretsConfig.isRpcConfigured()) {
            _controls.update { it.copy(actionMessage = "SOLANA_RPC_URL is missing. Add it in AI Studio Secrets.") }
            return
        }

        val amountDisplay = "%.6f".format(java.util.Locale.US, amount)
            .trimEnd('0')
            .trimEnd('.')
            .ifBlank { "0" }

        viewModelScope.launch {
            _controls.update {
                it.copy(
                    isProcessing = true,
                    processingLabel = "Sending $amountDisplay $currency on Solana Mainnet..."
                )
            }
            val res: Result<String> = when (conn.provider) {
                CryptoWalletProvider.LOCAL_KEYPAIR -> {
                    walletRepository.sendSolanaMainnetWithKeypair(
                        userId = currentUserId,
                        currency = currency,
                        recipientAddress = recipientAddress,
                        amount = amount
                    )
                }
                CryptoWalletProvider.MWA -> {
                    if (mwaSender == null) {
                        Result.failure(IllegalStateException("Mobile Wallet Adapter launcher unavailable."))
                    } else {
                        val txBytesRes = walletRepository.buildUnsignedMainnetTransfer(
                            senderAddress = conn.address,
                            recipientAddress = recipientAddress,
                            currency = currency,
                            amount = amount
                        )
                        if (txBytesRes.isFailure) {
                            Result.failure(txBytesRes.exceptionOrNull()!!)
                        } else {
                            val sendRes = mwaCoordinator.signAndSendTransaction(
                                sender = mwaSender,
                                serializedTransactionBytes = txBytesRes.getOrThrow(),
                                savedAuthToken = conn.mwaAuthToken
                            )
                            if (sendRes.isSuccess) {
                                val mwaOut = sendRes.getOrThrow()
                                val sig = mwaOut.signatureBase58
                                if (!mwaOut.refreshedAuthToken.isNullOrBlank()) {
                                    walletRepository.updateMwaAuthToken(currentUserId, mwaOut.refreshedAuthToken)
                                    refreshLocalCryptoState()
                                }
                                val confRes = walletRepository.waitForSolanaConfirmation(sig)
                                if (confRes.isFailure) {
                                    Result.failure(confRes.exceptionOrNull()!!)
                                } else {
                                    walletRepository.recordVerifiedMainnetSend(
                                        userId = currentUserId,
                                        currency = currency,
                                        recipientAddress = recipientAddress,
                                        amount = amount,
                                        txSignature = sig
                                    )
                                    Result.success(sig)
                                }
                            } else {
                                Result.failure(sendRes.exceptionOrNull()!!)
                            }
                        }
                    }
                }
                CryptoWalletProvider.WATCH_ONLY, CryptoWalletProvider.NONE -> {
                    Result.failure(
                        IllegalStateException(
                            "Watch-only wallet cannot sign transfers. Connect Phantom/Solflare (MWA) or attach an encrypted signing keypair."
                        )
                    )
                }
            }

            _controls.update {
                if (res.isSuccess) {
                    val sig = res.getOrThrow()
                    it.copy(
                        isProcessing = false,
                        processingLabel = null,
                        actionMessage = "Sent $amountDisplay $currency on Solana Mainnet! Sig: ${sig.take(10)}..."
                    )
                } else {
                    it.copy(
                        isProcessing = false,
                        processingLabel = null,
                        actionMessage = res.exceptionOrNull()?.localizedMessage ?: "Solana Mainnet transfer failed."
                    )
                }
            }
            if (res.isSuccess) {
                syncSolanaMainnet(conn.address, notifyOnSuccess = false)
            }
        }
    }

    fun syncSolanaMainnet(addressOverride: String? = null, notifyOnSuccess: Boolean = true) {
        if (_controls.value.isSyncingSolana) return
        val addr = addressOverride
            ?: _controls.value.cryptoConnection?.address
            ?: (walletState.value as? UiState.Success)?.data?.solanaAddress
        if (addr.isNullOrBlank()) return

        viewModelScope.launch {
            _controls.update { it.copy(isSyncingSolana = true, solanaSyncError = null) }
            val res = walletRepository.syncMainnetBalances(currentUserId, addr)
            _controls.update {
                if (res.isSuccess) {
                    val syncRes = res.getOrThrow()
                    val live = syncRes.balances
                    val nowSec = System.currentTimeMillis() / 1000L
                    val recentDeposits = syncRes.newlyRecordedDeposits.filter { dep ->
                        dep.blockTimeSec == null || (nowSec - dep.blockTimeSec) <= 900L
                    }
                    val syncMessage = when {
                        syncRes.newlyRecordedDeposits.size == 1 && (notifyOnSuccess || recentDeposits.isNotEmpty()) -> {
                            val dep = syncRes.newlyRecordedDeposits.first()
                            val amtText = "%.4f".format(java.util.Locale.US, dep.amount)
                                .trimEnd('0')
                                .trimEnd('.')
                                .ifBlank { "0" }
                            "Received $amtText ${dep.currency} deposit — added to transaction history!"
                        }
                        syncRes.newlyRecordedDeposits.size > 1 && (notifyOnSuccess || recentDeposits.isNotEmpty()) -> {
                            "Synced ${syncRes.newlyRecordedDeposits.size} new Solana deposits to transaction history!"
                        }
                        notifyOnSuccess && syncRes.newlyRecordedCount > 0 -> {
                            "Synced ${syncRes.newlyRecordedCount} Solana transaction(s) to history."
                        }
                        notifyOnSuccess -> {
                            "Solana Mainnet balances & history synced."
                        }
                        else -> it.actionMessage
                    }
                    it.copy(
                        isSyncingSolana = false,
                        solanaSyncError = null,
                        liveSolUsdPrice = live.solUsdPrice ?: it.liveSolUsdPrice,
                        recentOnChainTxs = live.recentSignatures,
                        actionMessage = syncMessage
                    )
                } else {
                    val errMsg = res.exceptionOrNull()?.localizedMessage ?: "Unable to sync Solana Mainnet."
                    it.copy(
                        isSyncingSolana = false,
                        solanaSyncError = errMsg,
                        actionMessage = if (notifyOnSuccess) errMsg else it.actionMessage
                    )
                }
            }
        }
    }

    fun refreshWallet() {
        touchSessionIfUnlocked()
        if (_controls.value.isRefreshing) return
        viewModelScope.launch {
            _controls.update { it.copy(isRefreshing = true) }
            try {
                val res = walletRepository.ensureWalletExists(currentUserId, displayName, email)
                if (res.isFailure) {
                    val msg = res.exceptionOrNull()?.localizedMessage ?: "Unable to reach wallet."
                    _controls.update { it.copy(walletInitError = msg, actionMessage = msg) }
                    return@launch
                }
                scheduleDynamicAccountExpiration(_controls.value.virtualAccountMeta, notifyOnImmediateExpiry = false)
                claimIncomingP2pTransfersInternal(notifyOnCredit = true)
                if (_controls.value.activeSegment == WalletSegment.CRYPTO) {
                    val addr = _controls.value.cryptoConnection?.address
                        ?: (walletState.value as? UiState.Success)?.data?.solanaAddress
                    if (!addr.isNullOrBlank() && SolanaSecretsConfig.isRpcConfigured()) {
                        syncSolanaMainnet(addr, notifyOnSuccess = true)
                        return@launch
                    }
                } else if (FlutterwaveConfig.isConfigured()) {
                    if (!_controls.value.banksLoadedFromFlutterwave) {
                        loadFlutterwaveBanks()
                    }
                    reconcilePendingWithdrawalsInternal(notifyOnUpdate = true)
                    syncVirtualAccountDeposits(notifyWhenNoneFound = true)
                    return@launch
                }
                _controls.update {
                    it.copy(walletInitError = null, actionMessage = "Wallet balance refreshed.")
                }
            } finally {
                _controls.update { it.copy(isRefreshing = false) }
            }
        }
    }

    fun setShowPinResetDialog(show: Boolean) {
        _controls.update { it.copy(showPinResetDialog = show, pinResetVerified = false, pinError = null) }
    }

    fun clearPinError() {
        _controls.update { it.copy(pinError = null) }
    }

    fun clearActionMessage() {
        _controls.update { it.copy(actionMessage = null, pinError = null) }
    }

    fun touchSessionIfUnlocked() {
        if (_controls.value.isUnlocked) {
            preferencesManager.recordWalletUnlockActivity(currentUserId)
        }
    }

    private companion object {
        const val TAG = "WalletVM"
        const val FLW_SETUP_MESSAGE =
            "Flutterwave is not configured yet. Add FLUTTERWAVE_SECRET_KEY (or FLUTTERWAVE_PROXY_URL and FLUTTERWAVE_PROXY_SECRET) in AI Studio Secrets."
    }
}
