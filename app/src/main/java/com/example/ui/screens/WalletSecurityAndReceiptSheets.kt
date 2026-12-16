package com.example.ui.screens

import android.content.Context
import android.content.Intent
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.domain.model.WalletTransaction
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.SolanaPurple
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TabularNumericStyle
import com.example.util.ReceiptImageData
import com.example.util.ReceiptImageExporter
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale

internal sealed class PendingTransactionAuth {
    data class BankWithdraw(
        val bankCode: String,
        val bankName: String,
        val accountNumber: String,
        val accountName: String?,
        val amountNgn: Double
    ) : PendingTransactionAuth()

    data class P2pSend(
        val recipient: String,
        val amountNgn: Double,
        val note: String
    ) : PendingTransactionAuth()

    data class CryptoSend(
        val currency: String,
        val recipientAddress: String,
        val amount: Double
    ) : PendingTransactionAuth()
}

internal fun canAuthenticateWithBiometrics(context: Context): Boolean {
    val manager = BiometricManager.from(context)
    val result = manager.canAuthenticate(
        BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.BIOMETRIC_WEAK
    )
    return result == BiometricManager.BIOMETRIC_SUCCESS
}

internal fun triggerTransactionBiometricPrompt(
    context: Context,
    title: String,
    subtitle: String,
    negativeButtonText: String = "Use Secure PIN",
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    val activity = context as? FragmentActivity
    if (activity == null) {
        onError("Biometric approval is unavailable on this screen.")
        return
    }
    if (!canAuthenticateWithBiometrics(context)) {
        onError("No biometrics enrolled on this device. Use your 4-digit PIN.")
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
                if (errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                    errorCode != BiometricPrompt.ERROR_USER_CANCELED
                ) {
                    onError(errString.toString())
                }
            }
        }
    )
    val info = BiometricPrompt.PromptInfo.Builder()
        .setTitle(title)
        .setSubtitle(subtitle)
        .setNegativeButtonText(negativeButtonText)
        .build()
    prompt.authenticate(info)
}

@Composable
internal fun SecurePinKeypad(
    onDigitClick: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    showBiometricButton: Boolean,
    onBiometricClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var shuffleEnabled by remember { mutableStateOf(false) }
    var digits by remember { mutableStateOf(listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")) }

    LaunchedEffect(shuffleEnabled) {
        digits = if (shuffleEnabled) {
            listOf("0", "1", "2", "3", "4", "5", "6", "7", "8", "9").shuffled()
        } else {
            listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .testTag("secure_pin_keypad")
    ) {
        // Security header strip with shuffle toggle
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "IsabiCare Secure Keypad",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (shuffleEnabled) NgnHeroNavy else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        shuffleEnabled = !shuffleEnabled
                    }
                    .testTag("secure_keypad_shuffle_toggle")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = if (shuffleEnabled) "Disable shuffled keypad" else "Shuffle keypad digits",
                        tint = if (shuffleEnabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (shuffleEnabled) "Shuffled" else "Shuffle",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (shuffleEnabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // First 3 rows (digits 0..8)
        for (rowIndex in 0 until 3) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                for (colIndex in 0 until 3) {
                    val digit = digits[rowIndex * 3 + colIndex]
                    SecureKeypadButton(
                        label = digit,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDigitClick(digit)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pin_key_$digit")
                    )
                }
            }
        }

        // Bottom row: Biometric (or Clear), last digit, Backspace
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (showBiometricButton) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onBiometricClick()
                        }
                        .testTag("secure_keypad_biometric_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = "Approve with biometrics",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onClear()
                        }
                        .testTag("secure_keypad_clear_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "Clear",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            val lastDigit = digits[9]
            SecureKeypadButton(
                label = lastDigit,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDigitClick(lastDigit)
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("pin_key_$lastDigit")
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onBackspace()
                    }
                    .testTag("secure_keypad_backspace_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                        contentDescription = "Delete digit",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SecureKeypadButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = TabularNumericStyle.copy(fontSize = 22.sp, fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TransactionAuthSheet(
    pendingAuth: PendingTransactionAuth,
    biometricEnabled: Boolean = true,
    onVerifyPin: (String) -> Boolean,
    onApprovedWithPin: (String) -> Unit,
    onApprovedWithBiometric: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val biometricAvailable = remember(context, biometricEnabled) {
        biometricEnabled && canAuthenticateWithBiometrics(context)
    }

    var enteredPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val (actionTitle, amountDisplay, destinationSummary) = remember(pendingAuth) {
        when (pendingAuth) {
            is PendingTransactionAuth.BankWithdraw -> Triple(
                "Withdraw to ${pendingAuth.bankName}",
                formatReceiptNgn(pendingAuth.amountNgn),
                buildString {
                    if (!pendingAuth.accountName.isNullOrBlank()) {
                        append(pendingAuth.accountName)
                        append(" · ")
                    }
                    append(pendingAuth.accountNumber)
                }
            )
            is PendingTransactionAuth.P2pSend -> Triple(
                "Send NGN Transfer",
                formatReceiptNgn(pendingAuth.amountNgn),
                if (pendingAuth.note.isNotBlank()) "${pendingAuth.recipient} · ${pendingAuth.note}" else pendingAuth.recipient
            )
            is PendingTransactionAuth.CryptoSend -> Triple(
                "Send ${pendingAuth.currency} (Solana)",
                "${formatReceiptCrypto(pendingAuth.amount)} ${pendingAuth.currency}",
                "${pendingAuth.recipientAddress.take(8)}...${pendingAuth.recipientAddress.takeLast(6)}"
            )
        }
    }

    fun launchBiometricApproval() {
        errorMessage = null
        triggerTransactionBiometricPrompt(
            context = context,
            title = "Approve Transaction",
            subtitle = "$actionTitle · $amountDisplay",
            onSuccess = { onApprovedWithBiometric() },
            onError = { err -> errorMessage = err }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
                .testTag("transaction_auth_sheet")
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(NgnHeroNavy)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Authorize Transaction",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (biometricAvailable) "Enter 4-digit PIN or use Biometrics" else "Enter your 4-digit Wallet PIN",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cancel authorization",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Transaction Summary Banner
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = NgnHeroNavy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = actionTitle,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = destinationSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFCBD5E1),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = amountDisplay,
                        style = TabularNumericStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }

            // 4 Animated PIN Dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                val hasError = !errorMessage.isNullOrBlank()
                repeat(4) { idx ->
                    val filled = idx < enteredPin.length
                    val dotScale by animateFloatAsState(
                        targetValue = if (filled) 1.2f else 1.0f,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "auth_pin_dot_scale_$idx"
                    )
                    val dotColor by animateColorAsState(
                        targetValue = when {
                            filled -> MaterialTheme.colorScheme.primary
                            else -> Color.Transparent
                        },
                        label = "auth_pin_dot_color_$idx"
                    )
                    Box(
                        modifier = Modifier
                            .scale(dotScale)
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                            .border(
                                width = 2.dp,
                                color = when {
                                    hasError && !filled -> EmergencyRed
                                    filled -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.outline
                                },
                                shape = CircleShape
                            )
                    )
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage!!,
                    color = EmergencyRed,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
            }

            if (biometricAvailable) {
                OutlinedButton(
                    onClick = { launchBiometricApproval() },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.50f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("transaction_biometric_approve_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Fingerprint,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Approve with Biometrics", fontWeight = FontWeight.SemiBold)
                }
            }

            SecurePinKeypad(
                onDigitClick = { digit ->
                    if (enteredPin.length < 4) {
                        errorMessage = null
                        val next = enteredPin + digit
                        enteredPin = next
                        if (next.length == 4) {
                            if (onVerifyPin(next)) {
                                onApprovedWithPin(next)
                            } else {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                errorMessage = "Incorrect Transaction PIN. Please try again."
                                enteredPin = ""
                            }
                        }
                    }
                },
                onBackspace = {
                    if (enteredPin.isNotEmpty()) {
                        enteredPin = enteredPin.dropLast(1)
                    }
                },
                onClear = {
                    enteredPin = ""
                    errorMessage = null
                },
                showBiometricButton = biometricAvailable,
                onBiometricClick = { launchBiometricApproval() }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TransactionReceiptSheet(
    tx: WalletTransaction,
    onCopyRef: (String) -> Unit,
    onNotify: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var isSavingImage by remember { mutableStateOf(false) }
    var imageSaved by remember { mutableStateOf(false) }
    var refCopied by remember { mutableStateOf(false) }

    val isCrypto = !tx.currency.equals("NGN", ignoreCase = true)
    val isMoneyIn = tx.txType == "deposit" || tx.txType == "transfer_in" || tx.txType == "crypto_receive"
    val normalizedStatus = tx.status.ifBlank { "completed" }.lowercase(Locale.US)
    val statusColor = when (normalizedStatus) {
        "completed", "successful", "success", "finalized" -> SuccessGreen
        "pending", "processing" -> FlutterwaveAmber
        else -> EmergencyRed
    }
    val statusIcon = when (normalizedStatus) {
        "completed", "successful", "success", "finalized" -> Icons.Rounded.CheckCircle
        "pending", "processing" -> Icons.Rounded.Schedule
        else -> Icons.Rounded.ErrorOutline
    }
    val statusLabel = when (normalizedStatus) {
        "completed", "successful", "success", "finalized" -> "Completed"
        "pending", "processing" -> "Pending"
        else -> normalizedStatus.replaceFirstChar { it.uppercase() }
    }

    val formattedAmount = if (isCrypto) {
        "${if (isMoneyIn) "+" else "-"}${formatReceiptCrypto(tx.displayAmount)} ${tx.currency.uppercase(Locale.US)}"
    } else {
        "${if (isMoneyIn) "+" else "-"}${formatReceiptNgn(tx.displayAmount)}"
    }

    val typeLabel = when (tx.txType.lowercase(Locale.US)) {
        "deposit" -> "Wallet Deposit"
        "withdraw" -> "Bank Withdrawal"
        "transfer_out" -> "NGN Transfer Sent"
        "transfer_in" -> "NGN Transfer Received"
        "crypto_send" -> "Crypto Send"
        "crypto_receive" -> "Crypto Receive"
        else -> tx.txType.replace('_', ' ').replaceFirstChar { it.uppercase() }
    }

    val dateLabel = tx.createdAt?.toDate()?.let { d ->
        SimpleDateFormat("dd MMM yyyy · h:mm a", Locale.getDefault()).format(d)
    } ?: "Just now"

    val railLabel = if (isCrypto) "Solana Mainnet" else "IsabiCare NGN Wallet"
    val counterpartyLabel = tx.counterparty.ifBlank { "IsabiCare Wallet" }
    val displayCounterparty = remember(counterpartyLabel, isCrypto) {
        if (isCrypto && counterpartyLabel.length > 20) {
            "${counterpartyLabel.take(8)}…${counterpartyLabel.takeLast(6)}"
        } else {
            counterpartyLabel
        }
    }
    val referenceValue = tx.reference.ifBlank { tx.id.ifBlank { "N/A" } }

    val sheetBgColor = MaterialTheme.colorScheme.surface
    val ticketCardBg = MaterialTheme.colorScheme.surfaceContainerLow
    val ticketBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
    val heroAccent = if (isCrypto) SolanaPurple else statusColor

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = sheetBgColor
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
                .testTag("transaction_receipt_sheet")
        ) {
            // Top Brand Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IsabiWalletShieldLogo(size = 34.dp)
                    Column {
                        Text(
                            text = "Transaction Receipt",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "IsabiCare Wallet",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.size(40.dp)
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close receipt",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Elevated Ticket-Style Receipt Card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = ticketCardBg,
                border = BorderStroke(1.dp, ticketBorderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Clean Flat Hero Header (No Gradient)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp)
                    ) {
                        // Layered Hero Icon Halo
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(66.dp)
                                .clip(CircleShape)
                                .background(heroAccent.copy(alpha = 0.12f))
                        ) {
                            if (isCrypto) {
                                Box(modifier = Modifier.size(48.dp)) {
                                    Box(modifier = Modifier.align(Alignment.Center)) {
                                        if (tx.currency.equals("USDC", ignoreCase = true)) {
                                            UsdcLogoBadge(size = 46.dp)
                                        } else {
                                            SolanaLogoBadge(size = 46.dp)
                                        }
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .align(Alignment.BottomEnd)
                                            .clip(CircleShape)
                                            .background(if (isMoneyIn) SuccessGreen else SolanaPurple)
                                            .border(2.dp, ticketCardBg, CircleShape)
                                    ) {
                                        Icon(
                                            imageVector = if (isMoneyIn) Icons.Rounded.SouthWest else Icons.Rounded.NorthEast,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            } else {
                                val icon = when (tx.txType) {
                                    "withdraw" -> Icons.Rounded.AccountBalance
                                    "transfer_out" -> Icons.Rounded.SwapHoriz
                                    else -> if (isMoneyIn) Icons.Rounded.SouthWest else Icons.Rounded.NorthEast
                                }
                                val badgeBg = when {
                                    isMoneyIn -> SuccessGreen
                                    tx.txType == "withdraw" -> NgnHeroNavy
                                    else -> MaterialTheme.colorScheme.primary
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(badgeBg)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = typeLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formattedAmount,
                            style = TabularNumericStyle.copy(
                                fontSize = 32.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.5).sp
                            ),
                            color = if (isMoneyIn) SuccessGreen else MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = statusColor.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.30f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = statusIcon,
                                    contentDescription = null,
                                    tint = statusColor,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = statusColor
                                )
                            }
                        }
                    }

                    // Ticket Tear Perforation with Carved Side Cutouts
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp)
                    ) {
                        val centerY = size.height / 2f
                        val notchRadius = 10.dp.toPx()
                        val strokePx = 1.dp.toPx()
                        drawLine(
                            color = ticketBorderColor,
                            start = Offset(notchRadius + 8.dp.toPx(), centerY),
                            end = Offset(size.width - notchRadius - 8.dp.toPx(), centerY),
                            strokeWidth = 1.2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                        )
                        drawCircle(
                            color = sheetBgColor,
                            radius = notchRadius,
                            center = Offset(0f, centerY)
                        )
                        drawArc(
                            color = ticketBorderColor,
                            startAngle = -90f,
                            sweepAngle = 180f,
                            useCenter = false,
                            topLeft = Offset(-notchRadius, centerY - notchRadius),
                            size = Size(notchRadius * 2f, notchRadius * 2f),
                            style = Stroke(width = strokePx)
                        )
                        drawCircle(
                            color = sheetBgColor,
                            radius = notchRadius,
                            center = Offset(size.width, centerY)
                        )
                        drawArc(
                            color = ticketBorderColor,
                            startAngle = 90f,
                            sweepAngle = 180f,
                            useCenter = false,
                            topLeft = Offset(size.width - notchRadius, centerY - notchRadius),
                            size = Size(notchRadius * 2f, notchRadius * 2f),
                            style = Stroke(width = strokePx)
                        )
                    }

                    // Metadata Breakdown Rows
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp)
                    ) {
                        ReceiptDetailRow(label = "Description", value = tx.description.ifBlank { typeLabel })
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        ReceiptDetailRow(label = "Counterparty", value = displayCounterparty)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        ReceiptDetailRow(
                            label = "Network / Rail",
                            value = railLabel,
                            isPill = true
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        ReceiptDetailRow(label = "Date & Time", value = dateLabel)

                        // Dedicated Interactive Reference Box
                        Spacer(modifier = Modifier.height(2.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "TRANSACTION REFERENCE",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            letterSpacing = 0.6.sp,
                                            fontSize = 10.sp
                                        ),
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = referenceValue,
                                        style = TabularNumericStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (tx.reference.isNotBlank()) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    IconButton(
                                        onClick = {
                                            refCopied = true
                                            onCopyRef(tx.reference)
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("receipt_copy_ref_button")
                                    ) {
                                        Icon(
                                            imageVector = if (refCopied) Icons.Rounded.CheckCircle else Icons.Rounded.ContentCopy,
                                            contentDescription = "Copy reference",
                                            tint = if (refCopied) SuccessGreen else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Subtle Verification Footer inside Ticket
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = SuccessGreen,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Verified by IsabiCare Wallet",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Clean 2-Button Action Dock (Save Image + Share)
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = {
                        if (isSavingImage) return@Button
                        isSavingImage = true
                        scope.launch {
                            val exportResult = ReceiptImageExporter.saveReceiptPng(
                                context = context,
                                data = ReceiptImageData(
                                    typeLabel = typeLabel,
                                    formattedAmount = formattedAmount,
                                    isMoneyIn = isMoneyIn,
                                    statusLabel = statusLabel,
                                    statusAccentColor = statusColor.toArgb(),
                                    description = tx.description.ifBlank { typeLabel },
                                    counterparty = counterpartyLabel,
                                    railLabel = railLabel,
                                    dateLabel = dateLabel,
                                    reference = referenceValue
                                )
                            )
                            isSavingImage = false
                            exportResult.onSuccess { saved ->
                                imageSaved = true
                                onNotify("Receipt saved to ${saved.savedLocationLabel}.")
                            }.onFailure { err ->
                                onNotify(err.localizedMessage ?: "Unable to save receipt image.")
                            }
                        }
                    },
                    enabled = !isSavingImage,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (imageSaved) SuccessGreen else NgnHeroNavy,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("receipt_download_image_button")
                ) {
                    if (isSavingImage) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Saving...", fontWeight = FontWeight.SemiBold, maxLines = 1)
                    } else {
                        Icon(
                            imageVector = if (imageSaved) Icons.Rounded.CheckCircle else Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (imageSaved) "Saved" else "Save Image",
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        val shareText = buildString {
                            appendLine("IsabiCare Wallet Receipt")
                            appendLine("------------------------")
                            appendLine("Type: $typeLabel")
                            appendLine("Amount: $formattedAmount")
                            appendLine("Status: $statusLabel")
                            appendLine("Description: ${tx.description.ifBlank { typeLabel }}")
                            appendLine("Counterparty: $counterpartyLabel")
                            appendLine("Network: $railLabel")
                            appendLine("Date: $dateLabel")
                            appendLine("Reference: $referenceValue")
                        }
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "IsabiCare Transaction Receipt")
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        context.startActivity(Intent.createChooser(intent, "Share Receipt"))
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("receipt_share_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share receipt", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share", fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun ReceiptDetailRow(
    label: String,
    value: String,
    isPill: Boolean = false
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 12.dp)
        )
        if (isPill) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        } else {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.End,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
        }
    }
}

private fun formatReceiptNgn(amount: Double): String {
    val ngLocale = Locale.Builder().setLanguage("en").setRegion("NG").build()
    val formatter = NumberFormat.getNumberInstance(ngLocale).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }
    return "₦${formatter.format(amount)}"
}

private fun formatReceiptCrypto(value: Double): String {
    val pattern = if (value > 0.0 && value < 0.001) "%.6f" else "%.4f"
    val formatted = String.format(Locale.US, pattern, value)
    return formatted.trimEnd('0').trimEnd('.').ifBlank { "0" }
}
