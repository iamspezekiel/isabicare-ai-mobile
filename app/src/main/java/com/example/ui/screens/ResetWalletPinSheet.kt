package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.GoogleLogoIcon
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.SuccessGreen
import com.example.util.InputSanitizers

private enum class PinResetStep(val index: Int, val label: String) {
    VERIFY_GOOGLE(0, "Verify"),
    ENTER_NEW_PIN(1, "New PIN"),
    CONFIRM_NEW_PIN(2, "Confirm")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ResetWalletPinSheet(
    pinResetVerified: Boolean,
    isProcessing: Boolean,
    pinError: String?,
    onVerifyGoogleForPinReset: ((Boolean, String?) -> Unit) -> Unit,
    onSubmitNewPin: (newPin: String, confirmPin: String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptic = LocalHapticFeedback.current

    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var isConfirmStage by remember { mutableStateOf(false) }
    var isVerifyingGoogle by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val currentStep = when {
        !pinResetVerified -> PinResetStep.VERIFY_GOOGLE
        !isConfirmStage -> PinResetStep.ENTER_NEW_PIN
        else -> PinResetStep.CONFIRM_NEW_PIN
    }

    // Reset local PIN state if verification status drops back to unverified
    LaunchedEffect(pinResetVerified) {
        if (!pinResetVerified) {
            newPin = ""
            confirmPin = ""
            isConfirmStage = false
        }
    }

    val displayError = localError ?: pinError
    val activePin = if (isConfirmStage) confirmPin else newPin
    val pinsMatch = isConfirmStage && newPin.length == 4 && confirmPin.length == 4 && newPin == confirmPin

    ModalBottomSheet(
        onDismissRequest = { if (!isProcessing) onDismiss() },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("reset_wallet_pin_sheet")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
                .imePadding()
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
                            .size(44.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(NgnHeroNavy)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LockReset,
                            contentDescription = "Reset Wallet PIN",
                            tint = Color.White,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Reset Wallet PIN",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Step ${currentStep.index + 1} of 3 • ${
                                when (currentStep) {
                                    PinResetStep.VERIFY_GOOGLE -> "Verify Google account"
                                    PinResetStep.ENTER_NEW_PIN -> "Create a new 4-digit PIN"
                                    PinResetStep.CONFIRM_NEW_PIN -> "Confirm your new PIN"
                                }
                            }",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = { if (!isProcessing) onDismiss() },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("reset_pin_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close Reset Wallet PIN",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 3-Step Flat Progress Pills
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                PinResetStep.entries.forEach { step ->
                    val isDone = step.index < currentStep.index || (step == PinResetStep.CONFIRM_NEW_PIN && pinsMatch)
                    val isActive = step.index == currentStep.index
                    val barColor by animateColorAsState(
                        targetValue = when {
                            isDone -> SuccessGreen
                            isActive -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        },
                        label = "resetStepColor"
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(barColor)
                        )
                        Text(
                            text = step.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isActive || isDone) FontWeight.SemiBold else FontWeight.Normal,
                            color = when {
                                isDone -> SuccessGreen
                                isActive -> MaterialTheme.colorScheme.onSurface
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Step Content
            AnimatedContent(
                targetState = currentStep,
                label = "resetPinStepTransition"
            ) { step ->
                when (step) {
                    PinResetStep.VERIFY_GOOGLE -> {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.padding(16.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Shield,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = "Identity Check Required",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Confirm your signed-in Google account before setting a new 4-digit wallet PIN. Your wallet balance and transaction history remain safe.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            if (!displayError.isNullOrBlank()) {
                                ResetPinErrorBanner(message = displayError)
                            }

                            Button(
                                onClick = {
                                    isVerifyingGoogle = true
                                    localError = null
                                    onVerifyGoogleForPinReset { ok, err ->
                                        isVerifyingGoogle = false
                                        if (!ok) {
                                            localError = err ?: "Google verification was cancelled."
                                        }
                                    }
                                },
                                enabled = !isVerifyingGoogle,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NgnHeroNavy,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("reset_pin_verify_google_button")
                            ) {
                                if (isVerifyingGoogle) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        color = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("Verifying Google Account...", fontWeight = FontWeight.SemiBold)
                                } else {
                                    GoogleLogoIcon(badgeSize = 22.dp, withWhiteBadge = true)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("Verify with Google", fontWeight = FontWeight.Bold)
                                }
                            }

                            OutlinedButton(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("reset_pin_cancel_button")
                            ) {
                                Text("Cancel", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    PinResetStep.ENTER_NEW_PIN, PinResetStep.CONFIRM_NEW_PIN -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // Verified Identity Badge
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = SuccessGreen.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        tint = SuccessGreen,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Google identity verified",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SuccessGreen
                                    )
                                }
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (isConfirmStage) "Confirm New 4-Digit PIN" else "Choose New 4-Digit PIN",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = if (isConfirmStage) {
                                        "Re-enter your 4-digit PIN to make sure it matches."
                                    } else {
                                        "Use the secure keypad below to enter your new wallet PIN."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }

                            // 4 Animated PIN Slots
                            ResetPinDigitBoxes(
                                filledCount = activePin.length,
                                isError = !displayError.isNullOrBlank(),
                                isSuccess = pinsMatch
                            )

                            if (pinsMatch) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = SuccessGreen,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "PINs match — ready to save",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SuccessGreen
                                    )
                                }
                            }

                            if (!displayError.isNullOrBlank()) {
                                ResetPinErrorBanner(message = displayError)
                            }

                            // Reuse SecurePinKeypad
                            SecurePinKeypad(
                                onDigitClick = { digit ->
                                    if (isProcessing) return@SecurePinKeypad
                                    localError = null
                                    if (!isConfirmStage) {
                                        if (newPin.length < 4) {
                                            val updated = newPin + digit
                                            newPin = updated
                                            if (updated.length == 4) {
                                                isConfirmStage = true
                                                confirmPin = ""
                                            }
                                        }
                                    } else {
                                        if (confirmPin.length < 4) {
                                            val updated = confirmPin + digit
                                            confirmPin = updated
                                            if (updated.length == 4 && updated != newPin) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                localError = "PINs do not match. Try entering it again."
                                                confirmPin = ""
                                            }
                                        }
                                    }
                                },
                                onBackspace = {
                                    if (isProcessing) return@SecurePinKeypad
                                    localError = null
                                    if (!isConfirmStage) {
                                        if (newPin.isNotEmpty()) newPin = newPin.dropLast(1)
                                    } else {
                                        if (confirmPin.isNotEmpty()) confirmPin = confirmPin.dropLast(1)
                                    }
                                },
                                onClear = {
                                    if (isProcessing) return@SecurePinKeypad
                                    localError = null
                                    if (!isConfirmStage) {
                                        newPin = ""
                                    } else {
                                        confirmPin = ""
                                    }
                                },
                                showBiometricButton = false,
                                onBiometricClick = {}
                            )

                            if (isConfirmStage) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            if (!isProcessing) {
                                                isConfirmStage = false
                                                newPin = ""
                                                confirmPin = ""
                                                localError = null
                                            }
                                        },
                                        enabled = !isProcessing,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(0.42f)
                                            .height(50.dp)
                                            .testTag("reset_pin_back_step_button")
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Back")
                                    }
                                    Button(
                                        onClick = {
                                            if (!InputSanitizers.isValidPin(newPin)) {
                                                localError = "PIN must be 4 digits."
                                            } else if (newPin != confirmPin) {
                                                localError = "PINs do not match."
                                            } else {
                                                onSubmitNewPin(newPin, confirmPin)
                                            }
                                        },
                                        enabled = !isProcessing && pinsMatch,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = NgnHeroNavy,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(0.58f)
                                            .height(50.dp)
                                            .testTag("reset_pin_confirm_button")
                                    ) {
                                        if (isProcessing) {
                                            CircularProgressIndicator(
                                                strokeWidth = 2.dp,
                                                color = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Saving...", fontWeight = FontWeight.SemiBold)
                                        } else {
                                            Text("Save New PIN", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            } else {
                                TextButton(
                                    onClick = { if (!isProcessing) onDismiss() },
                                    modifier = Modifier.testTag("reset_pin_cancel_step2_button")
                                ) {
                                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResetPinDigitBoxes(
    filledCount: Int,
    isError: Boolean,
    isSuccess: Boolean
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(vertical = 4.dp)
            .testTag("reset_pin_digit_boxes")
    ) {
        repeat(4) { index ->
            val filled = index < filledCount
            val isNextSlot = index == filledCount && !isSuccess
            val borderColor by animateColorAsState(
                targetValue = when {
                    isError -> EmergencyRed
                    isSuccess -> SuccessGreen
                    filled -> MaterialTheme.colorScheme.primary
                    isNextSlot -> MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                },
                label = "resetPinBoxBorder"
            )
            val bgColor by animateColorAsState(
                targetValue = when {
                    isError -> EmergencyRed.copy(alpha = 0.07f)
                    isSuccess -> SuccessGreen.copy(alpha = 0.08f)
                    filled -> MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                },
                label = "resetPinBoxBg"
            )
            val dotScale by animateFloatAsState(
                targetValue = if (filled) 1f else 0f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "resetPinDotScale"
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(bgColor)
                    .border(
                        width = if (isNextSlot || filled || isError || isSuccess) 1.8.dp else 1.dp,
                        color = borderColor,
                        shape = RoundedCornerShape(14.dp)
                    )
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .scale(dotScale)
                        .clip(CircleShape)
                        .background(
                            when {
                                isError -> EmergencyRed
                                isSuccess -> SuccessGreen
                                else -> MaterialTheme.colorScheme.primary
                            }
                        )
                )
            }
        }
    }
}

@Composable
private fun ResetPinErrorBanner(message: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = EmergencyRed.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, EmergencyRed.copy(alpha = 0.3f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reset_pin_error_banner")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = "Error",
                tint = EmergencyRed,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = EmergencyRed,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
