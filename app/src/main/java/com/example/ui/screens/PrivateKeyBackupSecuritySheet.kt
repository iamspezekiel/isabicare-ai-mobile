package com.example.ui.screens

import android.app.Activity
import android.view.WindowManager
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TabularNumericStyle
import kotlinx.coroutines.delay

private enum class PrivateKeySecurityStage(val index: Int, val label: String) {
    RISK_WARNING(0, "Warning"),
    VERIFY_IDENTITY(1, "Verify"),
    REVEALED_VAULT(2, "Backup Key")
}

private const val PRIVATE_KEY_AUTO_HIDE_SECONDS = 30
private const val MAX_PIN_ATTEMPTS = 5

/**
 * Multi-layer security gate for revealing the user's encrypted Solana private key backup:
 * 1. Explicit risk warning & privacy acknowledgment.
 * 2. Mandatory fresh re-authentication via Biometrics or 4-digit Wallet PIN (using SecurePinKeypad).
 * 3. Lazy key decryption only after auth passes, screen-capture protection (FLAG_SECURE),
 *    and a 30-second auto-hide countdown that wipes the secret from memory on expiry or dismissal.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PrivateKeyBackupSecuritySheet(
    biometricEnabled: Boolean = true,
    onVerifyPin: (String) -> Boolean,
    onDecryptSecretKey: () -> String?,
    onCopySecret: (String) -> Unit,
    onGetFailedAttempts: () -> Int = { 0 },
    onGetLockoutUntilMs: () -> Long = { 0L },
    onRecordFailedAttempt: () -> Pair<Int, Long> = { 1 to 0L },
    onResetLockout: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val biometricsAvailable = remember(context, biometricEnabled) {
        biometricEnabled && canAuthenticateWithBiometrics(context)
    }

    var stage by remember { mutableStateOf(PrivateKeySecurityStage.RISK_WARNING) }
    var acknowledgedRisk by remember { mutableStateOf(false) }

    var pinInput by remember { mutableStateOf("") }
    var authError by remember { mutableStateOf<String?>(null) }
    var failedAttempts by remember { mutableIntStateOf(onGetFailedAttempts()) }
    var lockoutUntilMs by remember { mutableLongStateOf(onGetLockoutUntilMs()) }
    var lockoutRemainingSec by remember {
        val rem = ((lockoutUntilMs - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L).toInt()
        mutableIntStateOf(rem)
    }

    var decryptedKey by remember { mutableStateOf<String?>(null) }
    var secondsRemaining by remember { mutableIntStateOf(PRIVATE_KEY_AUTO_HIDE_SECONDS) }

    fun unlockAndRevealKey() {
        val secret = onDecryptSecretKey()?.trim()
        if (secret.isNullOrBlank()) {
            authError = "Encrypted backup key is unavailable on this device."
            pinInput = ""
            return
        }
        onResetLockout()
        failedAttempts = 0
        lockoutUntilMs = 0L
        lockoutRemainingSec = 0
        decryptedKey = secret
        secondsRemaining = PRIVATE_KEY_AUTO_HIDE_SECONDS
        authError = null
        pinInput = ""
        stage = PrivateKeySecurityStage.REVEALED_VAULT
    }

    fun lockAndClose() {
        decryptedKey = null
        pinInput = ""
        onDismiss()
    }

    // Protect screen against screenshots & screen recording while decrypted key is visible
    DisposableEffect(stage) {
        val window = (context as? Activity)?.window
        val hadFlagSecure = window != null &&
            (window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE) != 0
        if (stage == PrivateKeySecurityStage.REVEALED_VAULT && window != null) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        onDispose {
            if (stage == PrivateKeySecurityStage.REVEALED_VAULT && window != null && !hadFlagSecure) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }

    // Always clear sensitive key reference on sheet disposal
    DisposableEffect(Unit) {
        onDispose {
            decryptedKey = null
            pinInput = ""
        }
    }

    // Persistent lockout cooldown ticker
    LaunchedEffect(lockoutUntilMs) {
        if (lockoutUntilMs > 0L) {
            while (true) {
                val remMs = lockoutUntilMs - System.currentTimeMillis()
                if (remMs <= 0L) {
                    lockoutRemainingSec = 0
                    lockoutUntilMs = 0L
                    failedAttempts = 0
                    onResetLockout()
                    authError = null
                    break
                }
                lockoutRemainingSec = ((remMs + 999L) / 1000L).toInt()
                val mins = lockoutRemainingSec / 60
                val secs = lockoutRemainingSec % 60
                authError = "Too many incorrect attempts. Try again in ${mins}m ${secs.toString().padStart(2, '0')}s."
                delay(1_000L)
            }
        } else {
            lockoutRemainingSec = 0
        }
    }

    // 30-second auto-hide countdown when revealed
    LaunchedEffect(stage, decryptedKey) {
        if (stage == PrivateKeySecurityStage.REVEALED_VAULT && !decryptedKey.isNullOrBlank()) {
            var remaining = PRIVATE_KEY_AUTO_HIDE_SECONDS
            secondsRemaining = remaining
            while (remaining > 0) {
                delay(1_000L)
                remaining -= 1
                secondsRemaining = remaining
            }
            decryptedKey = null
            onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = { lockAndClose() },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("private_key_security_sheet")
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
            // Sheet Header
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
                            .background(
                                if (stage == PrivateKeySecurityStage.RISK_WARNING) EmergencyRed
                                else NgnHeroNavy
                            )
                    ) {
                        Icon(
                            imageVector = when (stage) {
                                PrivateKeySecurityStage.RISK_WARNING -> Icons.Rounded.WarningAmber
                                PrivateKeySecurityStage.VERIFY_IDENTITY -> Icons.Rounded.Shield
                                PrivateKeySecurityStage.REVEALED_VAULT -> Icons.Rounded.Key
                            },
                            contentDescription = "Private key security",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Private Key Vault",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when (stage) {
                                PrivateKeySecurityStage.RISK_WARNING -> "Step 1 of 3 • Security acknowledgement"
                                PrivateKeySecurityStage.VERIFY_IDENTITY -> "Step 2 of 3 • Confirm PIN or biometrics"
                                PrivateKeySecurityStage.REVEALED_VAULT -> "Step 3 of 3 • Screen capture blocked"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = { lockAndClose() },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("private_key_security_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close private key vault",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 3-Step Progress Strip
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                PrivateKeySecurityStage.entries.forEach { step ->
                    val isDone = step.index < stage.index
                    val isActive = step.index == stage.index
                    val color by animateColorAsState(
                        targetValue = when {
                            isDone -> SuccessGreen
                            isActive -> if (stage == PrivateKeySecurityStage.RISK_WARNING) EmergencyRed else MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        },
                        label = "keyVaultStepColor"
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
                                .background(color)
                        )
                        Text(
                            text = step.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isActive || isDone) FontWeight.SemiBold else FontWeight.Normal,
                            color = when {
                                isDone -> SuccessGreen
                                isActive -> MaterialTheme.colorScheme.onSurface
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = stage,
                label = "privateKeySecurityStage"
            ) { activeStage ->
                when (activeStage) {
                    PrivateKeySecurityStage.RISK_WARNING -> {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = EmergencyRed.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, EmergencyRed.copy(alpha = 0.32f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(16.dp)
                                ) {
                                    Text(
                                        text = "Protect Your Encrypted Backup Key",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = EmergencyRed
                                    )
                                    SecurityBulletLine("Anyone with this private key gains full, irreversible access to your SOL and USDC funds.")
                                    SecurityBulletLine("IsabiCare support will never ask for your private key or Wallet PIN.")
                                    SecurityBulletLine("Make sure no one is looking at your screen or recording your device.")
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (acknowledgedRisk) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { acknowledgedRisk = !acknowledgedRisk }
                                    .testTag("private_key_ack_row")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Checkbox(
                                        checked = acknowledgedRisk,
                                        onCheckedChange = { acknowledgedRisk = it },
                                        colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary),
                                        modifier = Modifier.testTag("private_key_ack_checkbox")
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "I understand the risks and I am in a private space.",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    authError = null
                                    pinInput = ""
                                    stage = PrivateKeySecurityStage.VERIFY_IDENTITY
                                },
                                enabled = acknowledgedRisk,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NgnHeroNavy,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("private_key_continue_to_auth_button")
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Continue to Identity Check", fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = { lockAndClose() },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text("Cancel", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    PrivateKeySecurityStage.VERIFY_IDENTITY -> {
                        val lockedOut = lockoutRemainingSec > 0 || failedAttempts >= MAX_PIN_ATTEMPTS
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Authenticate to Reveal Key",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = if (biometricsAvailable) {
                                        "Enter your 4-digit Wallet PIN or approve with device biometrics."
                                    } else {
                                        "Enter your 4-digit Wallet PIN to reveal your backup key."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }

                            if (biometricsAvailable && !lockedOut) {
                                Button(
                                    onClick = {
                                        authError = null
                                        triggerTransactionBiometricPrompt(
                                            context = context,
                                            title = "Reveal Solana Private Key",
                                            subtitle = "Verify your identity to view your encrypted key backup",
                                            negativeButtonText = "Use Wallet PIN",
                                            onSuccess = { unlockAndRevealKey() },
                                            onError = { err -> authError = err }
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = NgnHeroNavy,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("private_key_biometric_verify_button")
                                ) {
                                    Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Verify with Biometrics", fontWeight = FontWeight.Bold)
                                }
                            }

                            // 4 Animated PIN Dots
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .padding(vertical = 4.dp)
                                    .testTag("private_key_pin_dots")
                            ) {
                                repeat(4) { index ->
                                    val filled = index < pinInput.length
                                    val dotScale by animateFloatAsState(
                                        targetValue = if (filled) 1f else 0f,
                                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                        label = "keyAuthDotScale"
                                    )
                                    val hasErr = !authError.isNullOrBlank()
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(
                                                if (hasErr) EmergencyRed.copy(alpha = 0.07f)
                                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                            )
                                            .border(
                                                width = if (filled || hasErr) 1.8.dp else 1.dp,
                                                color = when {
                                                    hasErr -> EmergencyRed
                                                    filled -> MaterialTheme.colorScheme.primary
                                                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                                },
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(13.dp)
                                                .scale(dotScale)
                                                .clip(CircleShape)
                                                .background(if (hasErr) EmergencyRed else MaterialTheme.colorScheme.primary)
                                        )
                                    }
                                }
                            }

                            if (!authError.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = EmergencyRed.copy(alpha = 0.10f),
                                    border = BorderStroke(1.dp, EmergencyRed.copy(alpha = 0.3f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ErrorOutline,
                                            contentDescription = "Authentication error",
                                            tint = EmergencyRed,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = authError.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = EmergencyRed,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            if (!lockedOut) {
                                SecurePinKeypad(
                                    onDigitClick = { digit ->
                                        if (pinInput.length < 4) {
                                            authError = null
                                            val updated = pinInput + digit
                                            pinInput = updated
                                            if (updated.length == 4) {
                                                if (onVerifyPin(updated)) {
                                                    unlockAndRevealKey()
                                                } else {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    val (updatedAttempts, newLockoutUntil) = onRecordFailedAttempt()
                                                    failedAttempts = updatedAttempts
                                                    if (newLockoutUntil > System.currentTimeMillis()) {
                                                        lockoutUntilMs = newLockoutUntil
                                                        val secs = (((newLockoutUntil - System.currentTimeMillis()) + 999L) / 1000L).toInt()
                                                        lockoutRemainingSec = secs
                                                        authError = "Too many incorrect attempts. Try again in ${secs / 60}m ${(secs % 60).toString().padStart(2, '0')}s."
                                                    } else {
                                                        val remaining = (MAX_PIN_ATTEMPTS - updatedAttempts).coerceAtLeast(0)
                                                        authError = "Incorrect Wallet PIN. $remaining ${if (remaining == 1) "attempt" else "attempts"} remaining."
                                                    }
                                                    pinInput = ""
                                                }
                                            }
                                        }
                                    },
                                    onBackspace = {
                                        if (pinInput.isNotEmpty()) {
                                            pinInput = pinInput.dropLast(1)
                                            authError = null
                                        }
                                    },
                                    onClear = {
                                        pinInput = ""
                                        authError = null
                                    },
                                    showBiometricButton = biometricsAvailable,
                                    onBiometricClick = {
                                        triggerTransactionBiometricPrompt(
                                            context = context,
                                            title = "Reveal Solana Private Key",
                                            subtitle = "Verify your identity to view your encrypted key backup",
                                            negativeButtonText = "Use Wallet PIN",
                                            onSuccess = { unlockAndRevealKey() },
                                            onError = { err -> authError = err }
                                        )
                                    }
                                )
                            } else {
                                OutlinedButton(
                                    onClick = { lockAndClose() },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    Text("Close Vault")
                                }
                            }
                        }
                    }

                    PrivateKeySecurityStage.REVEALED_VAULT -> {
                        val visibleSecret = decryptedKey.orEmpty()
                        Column(
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // Auto-Hide Countdown Pill
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (secondsRemaining <= 10) {
                                    EmergencyRed.copy(alpha = 0.12f)
                                } else {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (secondsRemaining <= 10) EmergencyRed.copy(alpha = 0.35f)
                                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Timer,
                                            contentDescription = null,
                                            tint = if (secondsRemaining <= 10) EmergencyRed else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Auto-hiding in ${secondsRemaining}s",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (secondsRemaining <= 10) EmergencyRed else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text(
                                        text = "Screenshots blocked",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            // Revealed Private Key Container
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.40f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("revealed_private_key_card")
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(16.dp)
                                ) {
                                    Text(
                                        text = "SOLANA PRIVATE KEY (BASE58)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = visibleSecret,
                                        style = TabularNumericStyle.copy(
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            lineHeight = 20.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    if (visibleSecret.isNotBlank()) {
                                        onCopySecret(visibleSecret)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NgnHeroNavy,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("revealed_private_key_copy_button")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Copy Key Securely", fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = { lockAndClose() },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("revealed_private_key_hide_button")
                            ) {
                                Icon(Icons.Rounded.VisibilityOff, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Hide & Lock Now", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SecurityBulletLine(text: String) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .padding(top = 6.dp)
                .size(6.dp)
                .clip(CircleShape)
                .background(EmergencyRed)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}
