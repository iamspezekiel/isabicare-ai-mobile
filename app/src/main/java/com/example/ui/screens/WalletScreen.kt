package com.example.ui.screens

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.data.remote.FlutterwaveConfig
import com.example.domain.model.BankInfo
import com.example.domain.model.WalletAccount
import com.example.domain.model.WalletSegment
import com.example.domain.model.WalletTransaction
import com.example.ui.components.FlutterwaveInAppCheckoutDialog
import com.example.ui.components.SubScreenTopBar
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.SolanaPurple
import com.example.ui.theme.SolanaTeal
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TabularNumericStyle
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.WalletUiControls
import com.example.util.InputSanitizers
import com.example.util.NigerianBanks
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WalletScreen(
    walletState: UiState<WalletAccount?>,
    transactionsState: UiState<List<WalletTransaction>>,
    controls: WalletUiControls,
    userFullName: String,
    userPhone: String,
    biometricEnabled: Boolean,
    onBack: () -> Unit,
    onSelectSegment: (WalletSegment) -> Unit,
    onCreateInitialPin: (String, String) -> Unit,
    onUnlockWithPin: (String) -> Unit,
    onUnlockWithBiometric: () -> Unit,
    onLockWallet: () -> Unit,
    onVerifyGoogleForPinReset: ((Boolean, String?) -> Unit) -> Unit,
    onResetPinAfterReauth: (String, String) -> Unit,
    onStartFlutterwaveDeposit: (Double) -> Unit,
    onConsumePendingCheckoutUrl: () -> Unit,
    onVerifyFlutterwaveDeposit: (String?, String?) -> Unit,
    onSetShowCreateVirtualAccountDialog: (Boolean) -> Unit,
    onCreateVirtualAccount: (String, String, String, Boolean, String?, Double?) -> Unit,
    onSyncVirtualAccountDeposits: () -> Unit,
    onExpireDynamicAccount: () -> Unit = {},
    onEnsureBanksLoaded: () -> Unit = {},
    onResolveBankAccount: (String, String) -> Unit,
    onClearResolvedAccount: () -> Unit,
    onVerifyPin: (String) -> Boolean,
    onWithdrawToBank: (String, String, String, Double, String, Boolean, String?) -> Unit,
    onSendP2p: (String, Double, String, String, Boolean) -> Unit,
    onSendCrypto: (String, String, Double, String, Boolean) -> Unit,
    onSetShowCryptoConnectSheet: (Boolean) -> Unit,
    onConnectWithMwa: () -> Unit,
    onCreateNewSolanaKeypair: () -> Unit,
    onImportSolanaSecretKey: (String) -> Unit,
    onConnectWatchSolanaAddress: (String) -> Unit,
    onDisconnectCryptoWallet: () -> Unit,
    onGetEncryptedSecretKeyBackup: () -> String?,
    onGetPrivateKeyFailedAttempts: () -> Int = { 0 },
    onGetPrivateKeyLockoutUntilMs: () -> Long = { 0L },
    onRecordPrivateKeyFailedAttempt: () -> Pair<Int, Long> = { 1 to 0L },
    onResetPrivateKeyLockout: () -> Unit = {},
    onRefreshWallet: () -> Unit,
    onSyncSolanaSilent: () -> Unit = {},
    onSetShowResetDialog: (Boolean) -> Unit,
    onNotify: (String) -> Unit,
    isOfflineMode: Boolean = false
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current

    var activeCheckoutUrl by remember { mutableStateOf<String?>(null) }
    var activeCheckoutTxRef by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(controls.pendingCheckoutUrl) {
        val checkoutUrl = controls.pendingCheckoutUrl ?: return@LaunchedEffect
        onConsumePendingCheckoutUrl()
        if (!FlutterwaveConfig.isAllowedCheckoutUrl(checkoutUrl)) {
            onNotify("Blocked unrecognized checkout URL.")
            return@LaunchedEffect
        }
        activeCheckoutTxRef = controls.lastCheckoutTxRef
        activeCheckoutUrl = checkoutUrl
    }

    Scaffold(
        topBar = {
            SubScreenTopBar(
                title = strings.emergencyWalletTitle,
                onBack = onBack,
                actions = {
                    if (controls.isUnlocked) {
                        IconButton(
                            onClick = onLockWallet,
                            modifier = Modifier.testTag("wallet_lock_button")
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = "Lock wallet")
                        }
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (walletState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(walletState.message, color = EmergencyRed, textAlign = TextAlign.Center)
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(onClick = onRefreshWallet) { Text("Retry") }
                        }
                    }
                }
                is UiState.Success -> {
                    val wallet = walletState.data
                    if (wallet == null) {
                        if (controls.walletInitError != null) {
                            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(controls.walletInitError, color = EmergencyRed, textAlign = TextAlign.Center)
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Button(onClick = onRefreshWallet) { Text("Retry") }
                                }
                            }
                        } else {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                    } else if (!wallet.pinConfigured) {
                        OnboardingCreatePinView(
                            isProcessing = controls.isProcessing,
                            errorMessage = controls.pinError,
                            onCreatePin = onCreateInitialPin
                        )
                    } else if (!controls.isUnlocked) {
                        PinUnlockKeypadView(
                            pinError = controls.pinError,
                            biometricEnabled = biometricEnabled,
                            onPinComplete = onUnlockWithPin,
                            onBiometricPrompt = {
                                triggerBiometricUnlock(
                                    context = context,
                                    onSuccess = onUnlockWithBiometric,
                                    onError = onNotify
                                )
                            },
                            onForgotPin = { onSetShowResetDialog(true) }
                        )
                    } else {
                        val transactions = (transactionsState as? UiState.Success)?.data ?: emptyList()
                        UnlockedWalletContent(
                            wallet = wallet,
                            transactions = transactions,
                            controls = controls,
                            userFullName = userFullName,
                            userPhone = userPhone,
                            biometricEnabled = biometricEnabled,
                            activeSegment = controls.activeSegment,
                            isProcessing = controls.isProcessing,
                            isOfflineMode = isOfflineMode,
                            hasActiveCheckout = activeCheckoutUrl != null,
                            onSelectSegment = onSelectSegment,
                            onStartFlutterwaveDeposit = onStartFlutterwaveDeposit,
                            onVerifyFlutterwaveDeposit = onVerifyFlutterwaveDeposit,
                            onSetShowCreateVirtualAccountDialog = onSetShowCreateVirtualAccountDialog,
                            onCreateVirtualAccount = onCreateVirtualAccount,
                            onSyncVirtualAccountDeposits = onSyncVirtualAccountDeposits,
                            onExpireDynamicAccount = onExpireDynamicAccount,
                            onEnsureBanksLoaded = onEnsureBanksLoaded,
                            onResolveBankAccount = onResolveBankAccount,
                            onClearResolvedAccount = onClearResolvedAccount,
                            onVerifyPin = onVerifyPin,
                            onWithdrawToBank = onWithdrawToBank,
                            onSendP2p = onSendP2p,
                            onSendCrypto = onSendCrypto,
                            onSetShowCryptoConnectSheet = onSetShowCryptoConnectSheet,
                            onConnectWithMwa = onConnectWithMwa,
                            onCreateNewSolanaKeypair = onCreateNewSolanaKeypair,
                            onImportSolanaSecretKey = onImportSolanaSecretKey,
                            onConnectWatchSolanaAddress = onConnectWatchSolanaAddress,
                            onDisconnectCryptoWallet = onDisconnectCryptoWallet,
                            onGetEncryptedSecretKeyBackup = onGetEncryptedSecretKeyBackup,
                            onGetPrivateKeyFailedAttempts = onGetPrivateKeyFailedAttempts,
                            onGetPrivateKeyLockoutUntilMs = onGetPrivateKeyLockoutUntilMs,
                            onRecordPrivateKeyFailedAttempt = onRecordPrivateKeyFailedAttempt,
                            onResetPrivateKeyLockout = onResetPrivateKeyLockout,
                            onRefreshWallet = onRefreshWallet,
                            onSyncSolanaSilent = onSyncSolanaSilent,
                            onNotify = onNotify
                        )
                    }
                }
            }
        }
    }

    val checkoutUrlToRender = activeCheckoutUrl
    if (!checkoutUrlToRender.isNullOrBlank()) {
        FlutterwaveInAppCheckoutDialog(
            checkoutUrl = checkoutUrlToRender,
            title = "Flutterwave Card Deposit",
            expectedTxRef = activeCheckoutTxRef,
            onRedirectCompleted = { status, txRef, transactionId ->
                activeCheckoutUrl = null
                activeCheckoutTxRef = null
                when (status) {
                    "successful", "completed", "success" -> {
                        onVerifyFlutterwaveDeposit(transactionId, txRef)
                    }
                    "cancelled", "canceled" -> {
                        onNotify("Card payment was cancelled.")
                    }
                    else -> {
                        onNotify("Payment ended with status: ${status.ifBlank { "incomplete" }}")
                    }
                }
            },
            onBlockedUrl = { msg -> onNotify(msg) },
            onDismiss = {
                activeCheckoutUrl = null
                activeCheckoutTxRef = null
            }
        )
    }

    if (controls.showPinResetDialog) {
        ResetWalletPinSheet(
            pinResetVerified = controls.pinResetVerified,
            isProcessing = controls.isProcessing,
            pinError = controls.pinError,
            onVerifyGoogleForPinReset = onVerifyGoogleForPinReset,
            onSubmitNewPin = { newPin, confirmPin ->
                onResetPinAfterReauth(newPin, confirmPin)
            },
            onDismiss = { onSetShowResetDialog(false) }
        )
    }
}

@Composable
private fun OnboardingCreatePinView(
    isProcessing: Boolean,
    errorMessage: String?,
    onCreatePin: (String, String) -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(24.dp)
            ) {
                IsabiWalletShieldLogo(size = 64.dp)
                Text(LocalAppStrings.current.createPinTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    text = "Set a 4-digit PIN to protect your Emergency Medical Wallet transfers and bank withdrawals.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 4) pin = it.filter(Char::isDigit) },
                    label = { Text("4-digit PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("wallet_create_pin_input")
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { if (it.length <= 4) confirmPin = it.filter(Char::isDigit) },
                    label = { Text("Confirm 4-digit PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("wallet_confirm_pin_input")
                )
                if (!errorMessage.isNullOrBlank()) {
                    Text(errorMessage, color = EmergencyRed, style = MaterialTheme.typography.bodySmall)
                }
                Button(
                    onClick = { onCreatePin(pin, confirmPin) },
                    enabled = !isProcessing && pin.length == 4 && confirmPin.length == 4,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("wallet_create_pin_submit")
                ) {
                    Text(if (isProcessing) "Setting up..." else "Save PIN & Open Wallet")
                }
            }
        }
    }
}

@Composable
private fun PinUnlockKeypadView(
    pinError: String?,
    biometricEnabled: Boolean,
    onPinComplete: (String) -> Unit,
    onBiometricPrompt: () -> Unit,
    onForgotPin: () -> Unit
) {
    var entered by remember { mutableStateOf("") }
    val context = LocalContext.current
    val canBiometric = remember(biometricEnabled) {
        biometricEnabled && BiometricManager.from(context).canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK
        ) == BiometricManager.BIOMETRIC_SUCCESS
    }

    LaunchedEffect(pinError) {
        if (pinError != null) {
            entered = ""
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(modifier = Modifier.height(16.dp))
            IsabiWalletShieldLogo(size = 64.dp)
            Spacer(modifier = Modifier.height(14.dp))
            Text(LocalAppStrings.current.unlockWalletTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(6.dp))
            Text(LocalAppStrings.current.enterPinSubtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(22.dp))

            // 4 Animated PIN Dots
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                repeat(4) { idx ->
                    val filled = idx < entered.length
                    val dotScale by animateFloatAsState(
                        targetValue = if (filled) 1.2f else 1.0f,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "pin_dot_scale_$idx"
                    )
                    val dotColor by animateColorAsState(
                        targetValue = if (filled) MaterialTheme.colorScheme.primary else Color.Transparent,
                        label = "pin_dot_color_$idx"
                    )
                    Box(
                        modifier = Modifier
                            .scale(dotScale)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                            .border(2.dp, if (filled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
                    )
                }
            }

            if (!pinError.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(pinError, color = EmergencyRed, style = MaterialTheme.typography.bodySmall)
            }
        }

        // In-App Secure Numeric Keypad (0-9 + Shuffle + Biometric + Backspace)
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            SecurePinKeypad(
                onDigitClick = { digit ->
                    if (entered.length < 4) {
                        val next = entered + digit
                        entered = next
                        if (next.length == 4) {
                            onPinComplete(next)
                        }
                    }
                },
                onBackspace = {
                    if (entered.isNotEmpty()) {
                        entered = entered.dropLast(1)
                    }
                },
                onClear = { entered = "" },
                showBiometricButton = canBiometric,
                onBiometricClick = onBiometricPrompt
            )

            TextButton(onClick = onForgotPin) {
                Text(LocalAppStrings.current.forgotPinQuestion)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UnlockedWalletContent(
    wallet: WalletAccount,
    transactions: List<WalletTransaction>,
    controls: WalletUiControls,
    userFullName: String,
    userPhone: String,
    biometricEnabled: Boolean,
    activeSegment: WalletSegment,
    isProcessing: Boolean,
    isOfflineMode: Boolean,
    hasActiveCheckout: Boolean = false,
    onSelectSegment: (WalletSegment) -> Unit,
    onStartFlutterwaveDeposit: (Double) -> Unit,
    onVerifyFlutterwaveDeposit: (String?, String?) -> Unit,
    onSetShowCreateVirtualAccountDialog: (Boolean) -> Unit,
    onCreateVirtualAccount: (String, String, String, Boolean, String?, Double?) -> Unit,
    onSyncVirtualAccountDeposits: () -> Unit,
    onExpireDynamicAccount: () -> Unit = {},
    onEnsureBanksLoaded: () -> Unit = {},
    onResolveBankAccount: (String, String) -> Unit,
    onClearResolvedAccount: () -> Unit,
    onVerifyPin: (String) -> Boolean,
    onWithdrawToBank: (String, String, String, Double, String, Boolean, String?) -> Unit,
    onSendP2p: (String, Double, String, String, Boolean) -> Unit,
    onSendCrypto: (String, String, Double, String, Boolean) -> Unit,
    onSetShowCryptoConnectSheet: (Boolean) -> Unit,
    onConnectWithMwa: () -> Unit,
    onCreateNewSolanaKeypair: () -> Unit,
    onImportSolanaSecretKey: (String) -> Unit,
    onConnectWatchSolanaAddress: (String) -> Unit,
    onDisconnectCryptoWallet: () -> Unit,
    onGetEncryptedSecretKeyBackup: () -> String?,
    onGetPrivateKeyFailedAttempts: () -> Int = { 0 },
    onGetPrivateKeyLockoutUntilMs: () -> Long = { 0L },
    onRecordPrivateKeyFailedAttempt: () -> Pair<Int, Long> = { 1 to 0L },
    onResetPrivateKeyLockout: () -> Unit = {},
    onRefreshWallet: () -> Unit,
    onSyncSolanaSilent: () -> Unit = {},
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showDepositDialog by remember { mutableStateOf(false) }
    var depositInitialTab by remember { mutableStateOf(0) }
    var reopenBankTransferAfterVaCreate by remember { mutableStateOf(false) }
    var showSendChooser by remember { mutableStateOf(false) }
    var showBankWithdrawDialog by remember { mutableStateOf(false) }
    var showP2pDialog by remember { mutableStateOf(false) }
    var showCryptoSendDialog by remember { mutableStateOf(false) }
    var showManageSolanaDialog by remember { mutableStateOf(false) }
    var pendingTxAuth by remember { mutableStateOf<PendingTransactionAuth?>(null) }
    var receiptTransaction by remember { mutableStateOf<WalletTransaction?>(null) }

    var showCryptoDepositDialog by remember { mutableStateOf(false) }
    var hideNgnBalance by remember { mutableStateOf(false) }

    LaunchedEffect(controls.showCreateVirtualAccountDialog, controls.isProvisioningVirtualAccount, wallet.virtualAccountNumber) {
        if (reopenBankTransferAfterVaCreate &&
            !controls.showCreateVirtualAccountDialog &&
            !controls.isProvisioningVirtualAccount &&
            wallet.virtualAccountNumber.isNotBlank()
        ) {
            reopenBankTransferAfterVaCreate = false
            depositInitialTab = 1
            showDepositDialog = true
        }
    }

    val connectedCryptoAddress = controls.cryptoConnection?.address?.takeIf { it.isNotBlank() }
    val isCryptoConnected = !connectedCryptoAddress.isNullOrBlank()

    LaunchedEffect(isCryptoConnected) {
        if (!isCryptoConnected) {
            showCryptoDepositDialog = false
            showCryptoSendDialog = false
            showManageSolanaDialog = false
            if (receiptTransaction?.currency?.equals("NGN", ignoreCase = true) == false) {
                receiptTransaction = null
            }
        }
    }

    // Automatically refresh Solana balances & on-chain deposits when returning from an external MWA/wallet app
    DisposableEffect(lifecycleOwner, activeSegment, isOfflineMode, connectedCryptoAddress) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME &&
                activeSegment == WalletSegment.CRYPTO &&
                !isOfflineMode &&
                !connectedCryptoAddress.isNullOrBlank()
            ) {
                onSyncSolanaSilent()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(hasActiveCheckout) {
        if (hasActiveCheckout) {
            showDepositDialog = false
        }
    }

    val ngnBalance = wallet.ngnBalanceKobo / 100.0

    val segmentTxs = remember(transactions, activeSegment, isCryptoConnected) {
        filterSegmentTransactions(
            transactions = transactions,
            activeSegment = activeSegment,
            isCryptoConnected = isCryptoConnected
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (isOfflineMode) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFFFFF4E5),
                border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("wallet_offline_notice")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudOff,
                        contentDescription = null,
                        tint = Color(0xFF92400E),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.walletOfflineNotice,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF7A4100)
                    )
                }
            }
        }

        if (isProcessing) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("wallet_processing_banner")
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = controls.processingLabel ?: "Processing wallet transaction...",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }
        }

        // Branded Segmented Tab Switcher (Crypto / NGN) — flat solid pills with currency emblems
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(4.dp)
            ) {
                val cryptoSelected = activeSegment == WalletSegment.CRYPTO
                val ngnSelected = activeSegment == WalletSegment.NGN
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (cryptoSelected) MaterialTheme.colorScheme.surface else Color.Transparent,
                    border = if (cryptoSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)) else null,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectSegment(WalletSegment.CRYPTO) }
                        .testTag("wallet_tab_crypto")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        SolanaLogoBadge(size = 20.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.cryptoWalletTab,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (cryptoSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (cryptoSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (ngnSelected) MaterialTheme.colorScheme.surface else Color.Transparent,
                    border = if (ngnSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)) else null,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectSegment(WalletSegment.NGN) }
                        .testTag("wallet_tab_ngn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        NgnMonogramBadge(
                            size = 20.dp,
                            containerColor = if (ngnSelected) NgnHeroNavy else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                            contentColor = if (ngnSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.ngnWalletTab,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (ngnSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (ngnSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        val isPullRefreshing = controls.isRefreshing || controls.isSyncingSolana || controls.isSyncingVirtualAccountDeposits
        PullToRefreshBox(
            isRefreshing = isPullRefreshing,
            onRefresh = {
                if (isOfflineMode) {
                    onNotify("Connect to the internet to refresh your wallet.")
                } else {
                    onRefreshWallet()
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .testTag("wallet_pull_to_refresh")
        ) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (activeSegment == WalletSegment.NGN) {
                    // Clean Flat NGN Wallet Hero Card (No Gradients, No Flags, No Sync)
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = NgnHeroNavy,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        NgnMonogramBadge(size = 34.dp)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = "NGN Wallet",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White
                                        )
                                    }
                                    IconButton(
                                        onClick = { hideNgnBalance = !hideNgnBalance },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("ngn_balance_visibility_toggle")
                                    ) {
                                        Icon(
                                            imageVector = if (hideNgnBalance) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = if (hideNgnBalance) "Show NGN balance" else "Hide NGN balance",
                                            tint = Color(0xFFE2E8F0),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = strings.currentNgnBalance,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFFCBD5E1)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (hideNgnBalance) "₦••••••" else formatNgn(ngnBalance),
                                        style = TabularNumericStyle.copy(fontSize = 34.sp, fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .weight(1f, fill = false)
                                            .testTag("wallet_ngn_balance")
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = NgnHeroTileBg
                                    ) {
                                        Text(
                                            text = "NGN",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFE2E8F0),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(18.dp))
                                // 3 Clean Primary Actions: Deposit, Withdraw, Send
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    HeroQuickActionTile(
                                        icon = Icons.Rounded.SouthWest,
                                        label = strings.depositLabel,
                                        containerColor = Color.White,
                                        contentColor = NgnHeroNavy,
                                        onClick = {
                                            if (isOfflineMode) {
                                                onNotify("Connect to the internet and exit Offline Mode to deposit funds.")
                                            } else {
                                                depositInitialTab = 0
                                                showDepositDialog = true
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("wallet_ngn_deposit_button")
                                    )
                                    HeroQuickActionTile(
                                        icon = Icons.Rounded.AccountBalance,
                                        label = "Withdraw",
                                        containerColor = NgnHeroTileBg,
                                        contentColor = Color.White,
                                        onClick = {
                                            if (isOfflineMode) {
                                                onNotify("Connect to the internet and exit Offline Mode to withdraw to a bank.")
                                            } else if (isProcessing) {
                                                onNotify("Please wait for the current wallet transaction to finish.")
                                            } else {
                                                onClearResolvedAccount()
                                                onEnsureBanksLoaded()
                                                showBankWithdrawDialog = true
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("wallet_ngn_withdraw_button")
                                    )
                                    HeroQuickActionTile(
                                        icon = Icons.AutoMirrored.Rounded.Send,
                                        label = strings.sendLabel,
                                        containerColor = NgnHeroTileBg,
                                        contentColor = Color.White,
                                        onClick = {
                                            if (isOfflineMode) {
                                                onNotify("Connect to the internet and exit Offline Mode to send funds.")
                                            } else {
                                                showP2pDialog = true
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("wallet_ngn_send_button")
                                    )
                                }
                            }
                        }
                    }
                    if (!controls.flutterwaveConfigured) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("wallet_flutterwave_setup_banner")
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    Text(
                                        text = "Configure Flutterwave to Enable NGN Payments",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Add FLUTTERWAVE_SECRET_KEY (or FLUTTERWAVE_PROXY_URL & FLUTTERWAVE_PROXY_SECRET) in the AI Studio Secrets panel to activate deposits, virtual accounts, and bank payouts.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Separate Dynamic & Solana Mainnet Crypto Wallet Section
                    item {
                        DynamicCryptoHeroCard(
                            wallet = wallet,
                            controls = controls,
                            isOfflineMode = isOfflineMode,
                            onOpenConnectSheet = { onSetShowCryptoConnectSheet(true) },
                            onOpenDeposit = { showCryptoDepositDialog = true },
                            onOpenSend = { showCryptoSendDialog = true },
                            onOpenKeyManage = { showManageSolanaDialog = true },
                            onCopyAddress = { addr ->
                                copyToClipboard(context, "Solana Mainnet Address", addr)
                                onNotify("Solana address copied!")
                            },
                            onNotify = onNotify
                        )
                    }
                }

                // Elevated Grouped Transaction History Section (hidden on Crypto tab when wallet is disconnected)
                if (activeSegment == WalletSegment.NGN || isCryptoConnected) {
                    item {
                        WalletTransactionHistorySection(
                            title = if (activeSegment == WalletSegment.NGN) {
                                strings.ngnTransactionHistoryTitle
                            } else {
                                strings.transactionHistoryTitle
                            },
                            transactions = segmentTxs,
                            isCrypto = activeSegment == WalletSegment.CRYPTO,
                            onTransactionClick = { tx -> receiptTransaction = tx }
                        )
                    }
                }
            }
        }
    }

    if (showCryptoDepositDialog) {
        val depositAddr = controls.cryptoConnection?.address?.takeIf { it.isNotBlank() } ?: wallet.solanaAddress
        CryptoReceiveSheet(
            solanaAddress = depositAddr,
            onDismiss = {
                showCryptoDepositDialog = false
                if (!isOfflineMode && depositAddr.isNotBlank()) {
                    onSyncSolanaSilent()
                }
            },
            onCopyAddress = { addr ->
                copyToClipboard(context, "Solana Mainnet Address", addr)
                onNotify("Solana Mainnet address copied!")
            }
        )
    }

    if (showDepositDialog) {
        NgnDepositSheet(
            wallet = wallet,
            controls = controls,
            isProcessing = isProcessing,
            initialTab = depositInitialTab,
            onDismiss = { showDepositDialog = false },
            onCopy = { label, value ->
                copyToClipboard(context, label, value)
                onNotify("$label copied!")
            },
            onLaunchFlutterwaveCheckout = { amount ->
                onStartFlutterwaveDeposit(amount)
            },
            onVerifyFlutterwaveReference = { txRef ->
                onVerifyFlutterwaveDeposit(null, txRef)
            },
            onOpenCreateVirtualAccount = {
                showDepositDialog = false
                reopenBankTransferAfterVaCreate = true
                onSetShowCreateVirtualAccountDialog(true)
            },
            onCheckVirtualAccountTransfers = {
                onSyncVirtualAccountDeposits()
            },
            onExpireDynamicAccount = onExpireDynamicAccount
        )
    }

    if (controls.showCreateVirtualAccountDialog) {
        CreateVirtualAccountDialog(
            defaultFullName = userFullName,
            defaultPhone = userPhone,
            controls = controls,
            onDismiss = {
                reopenBankTransferAfterVaCreate = false
                onSetShowCreateVirtualAccountDialog(false)
            },
            onCreate = onCreateVirtualAccount
        )
    }

    if (showBankWithdrawDialog) {
        NgnWithdrawSheet(
            availableBalanceNgn = ngnBalance,
            controls = controls,
            isProcessing = isProcessing,
            onDismiss = {
                onClearResolvedAccount()
                showBankWithdrawDialog = false
            },
            onEnsureBanksLoaded = onEnsureBanksLoaded,
            onResolveAccount = onResolveBankAccount,
            onClearResolvedAccount = onClearResolvedAccount,
            onProceedToAuthorize = { bankCode, bankName, acct, acctName, amt ->
                showBankWithdrawDialog = false
                pendingTxAuth = PendingTransactionAuth.BankWithdraw(
                    bankCode = bankCode,
                    bankName = bankName,
                    accountNumber = acct,
                    accountName = acctName,
                    amountNgn = amt
                )
            }
        )
    }

    if (showP2pDialog) {
        NgnSendSheet(
            availableBalanceNgn = ngnBalance,
            isProcessing = isProcessing,
            onDismiss = { showP2pDialog = false },
            onProceedToAuthorize = { recipient, amt, note ->
                showP2pDialog = false
                pendingTxAuth = PendingTransactionAuth.P2pSend(
                    recipient = recipient,
                    amountNgn = amt,
                    note = note
                )
            }
        )
    }

    if (showCryptoSendDialog) {
        CryptoSendSheet(
            solBalance = wallet.solBalance,
            usdcBalance = wallet.usdcBalance,
            isProcessing = isProcessing,
            onDismiss = { showCryptoSendDialog = false },
            onProceedToAuthorize = { currency, address, amount ->
                showCryptoSendDialog = false
                pendingTxAuth = PendingTransactionAuth.CryptoSend(
                    currency = currency,
                    recipientAddress = address,
                    amount = amount
                )
            }
        )
    }

    pendingTxAuth?.let { pending ->
        TransactionAuthSheet(
            pendingAuth = pending,
            biometricEnabled = biometricEnabled,
            onVerifyPin = onVerifyPin,
            onApprovedWithPin = { pin ->
                when (pending) {
                    is PendingTransactionAuth.BankWithdraw -> {
                        onWithdrawToBank(
                            pending.bankCode,
                            pending.bankName,
                            pending.accountNumber,
                            pending.amountNgn,
                            pin,
                            false,
                            pending.accountName
                        )
                    }
                    is PendingTransactionAuth.P2pSend -> {
                        onSendP2p(pending.recipient, pending.amountNgn, pending.note, pin, false)
                    }
                    is PendingTransactionAuth.CryptoSend -> {
                        onSendCrypto(pending.currency, pending.recipientAddress, pending.amount, pin, false)
                    }
                }
                pendingTxAuth = null
            },
            onApprovedWithBiometric = {
                when (pending) {
                    is PendingTransactionAuth.BankWithdraw -> {
                        onWithdrawToBank(
                            pending.bankCode,
                            pending.bankName,
                            pending.accountNumber,
                            pending.amountNgn,
                            "",
                            true,
                            pending.accountName
                        )
                    }
                    is PendingTransactionAuth.P2pSend -> {
                        onSendP2p(pending.recipient, pending.amountNgn, pending.note, "", true)
                    }
                    is PendingTransactionAuth.CryptoSend -> {
                        onSendCrypto(pending.currency, pending.recipientAddress, pending.amount, "", true)
                    }
                }
                pendingTxAuth = null
            },
            onDismiss = { pendingTxAuth = null }
        )
    }

    if (controls.showCryptoConnectSheet) {
        DynamicSolanaConnectDialog(
            controls = controls,
            onDismiss = { onSetShowCryptoConnectSheet(false) },
            onConnectWithMwa = onConnectWithMwa,
            onCreateNewKeypair = onCreateNewSolanaKeypair,
            onImportSecretKey = onImportSolanaSecretKey,
            onConnectWatchAddress = onConnectWatchSolanaAddress
        )
    }

    if (showManageSolanaDialog) {
        val currentAddr = controls.cryptoConnection?.address?.takeIf { it.isNotBlank() } ?: wallet.solanaAddress
        val currentLabel = controls.cryptoConnection?.label ?: "Solana Mainnet Wallet"
        ManageSolanaWalletDialog(
            address = currentAddr,
            providerLabel = currentLabel,
            hasLocalKey = controls.hasLocalSigningKey,
            biometricEnabled = biometricEnabled,
            onVerifyPin = onVerifyPin,
            onGetSecretKey = onGetEncryptedSecretKeyBackup,
            onGetPrivateKeyFailedAttempts = onGetPrivateKeyFailedAttempts,
            onGetPrivateKeyLockoutUntilMs = onGetPrivateKeyLockoutUntilMs,
            onRecordPrivateKeyFailedAttempt = onRecordPrivateKeyFailedAttempt,
            onResetPrivateKeyLockout = onResetPrivateKeyLockout,
            onSwitchWallet = {
                showManageSolanaDialog = false
                onSetShowCryptoConnectSheet(true)
            },
            onDisconnect = {
                showManageSolanaDialog = false
                onDisconnectCryptoWallet()
            },
            onCopySecret = { secret ->
                copyToClipboard(context, "Solana Private Key", secret, isSensitive = true)
                onNotify("Private key copied securely. Store it offline and clear your clipboard after saving.")
            },
            onDismiss = { showManageSolanaDialog = false }
        )
    }

    receiptTransaction?.let { tx ->
        TransactionReceiptSheet(
            tx = tx,
            onCopyRef = { ref ->
                copyToClipboard(context, "Transaction Reference", ref)
                onNotify("Transaction reference copied!")
            },
            onNotify = onNotify,
            onDismiss = { receiptTransaction = null }
        )
    }
}

private fun formatNgn(amount: Double): String {
    val ngLocale = Locale.Builder().setLanguage("en").setRegion("NG").build()
    val formatter = NumberFormat.getNumberInstance(ngLocale).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }
    return "₦${formatter.format(amount)}"
}

private fun copyToClipboard(
    context: Context,
    label: String,
    text: String,
    isSensitive: Boolean = false
) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText(label, text)
    if (isSensitive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        clip.description.extras = PersistableBundle().apply {
            putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
        }
    }
    clipboard.setPrimaryClip(clip)
}

private fun triggerBiometricUnlock(
    context: Context,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    val activity = context as? FragmentActivity
    if (activity == null) {
        onError("Biometric prompt requires FragmentActivity host.")
        return
    }
    val executor = ContextCompat.getMainExecutor(activity)
    val prompt = BiometricPrompt(
        activity,
        executor,
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                onError(errString.toString())
            }
        }
    )
    val info = BiometricPrompt.PromptInfo.Builder()
        .setTitle("Unlock IsabiCare Wallet")
        .setSubtitle("Verify your identity to access your Emergency Wallet")
        .setNegativeButtonText("Use PIN")
        .build()
    prompt.authenticate(info)
}

internal fun filterSegmentTransactions(
    transactions: List<WalletTransaction>,
    activeSegment: WalletSegment,
    isCryptoConnected: Boolean
): List<WalletTransaction> = when (activeSegment) {
    WalletSegment.NGN -> transactions.filter { it.currency.equals("NGN", ignoreCase = true) }
    WalletSegment.CRYPTO -> if (isCryptoConnected) {
        transactions.filter { !it.currency.equals("NGN", ignoreCase = true) }
    } else {
        emptyList()
    }
}

