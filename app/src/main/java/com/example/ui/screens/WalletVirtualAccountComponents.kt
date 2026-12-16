package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.FlutterwaveConfig
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TabularNumericStyle
import com.example.ui.viewmodel.WalletUiControls
import com.example.util.InputSanitizers
import kotlinx.coroutines.delay

private val TimerWarningAmber = Color(0xFFD97706)

@Composable
internal fun DynamicAccountCountdownBanner(
    expiresAtMs: Long,
    onExpired: () -> Unit,
    modifier: Modifier = Modifier
) {
    val latestOnExpired by rememberUpdatedState(onExpired)
    var remainingMs by remember(expiresAtMs) {
        mutableLongStateOf((expiresAtMs - System.currentTimeMillis()).coerceAtLeast(0L))
    }

    LaunchedEffect(expiresAtMs) {
        if (expiresAtMs <= 0L) return@LaunchedEffect
        var fired = false
        while (true) {
            val left = (expiresAtMs - System.currentTimeMillis()).coerceAtLeast(0L)
            remainingMs = left
            if (left == 0L) {
                if (!fired) {
                    fired = true
                    latestOnExpired()
                }
                break
            }
            delay(1_000L)
        }
    }

    val isCritical = remainingMs in 1L..60_000L || remainingMs == 0L
    val isWarning = remainingMs in 60_001L..300_000L

    val accentColor by animateColorAsState(
        targetValue = when {
            isCritical -> EmergencyRed
            isWarning -> TimerWarningAmber
            else -> MaterialTheme.colorScheme.primary
        },
        label = "dynamic_va_timer_accent"
    )
    val containerColor by animateColorAsState(
        targetValue = when {
            isCritical -> EmergencyRed.copy(alpha = 0.11f)
            isWarning -> TimerWarningAmber.copy(alpha = 0.12f)
            else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        },
        label = "dynamic_va_timer_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = accentColor.copy(alpha = if (isCritical || isWarning) 0.38f else 0.22f),
        label = "dynamic_va_timer_border"
    )

    val countdownText = remember(remainingMs) {
        if (remainingMs == 0L) "Expired" else FlutterwaveConfig.formatVirtualAccountCountdown(remainingMs)
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .testTag("dynamic_va_countdown_banner")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = "Account expiration timer",
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (remainingMs == 0L) "Account expired" else "Account expires in",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = accentColor.copy(alpha = 0.16f)
            ) {
                Text(
                    text = countdownText,
                    style = TabularNumericStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                    color = accentColor,
                    modifier = Modifier
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                        .testTag("dynamic_va_countdown_timer")
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CreateVirtualAccountDialog(
    defaultFullName: String,
    defaultPhone: String,
    controls: WalletUiControls,
    onDismiss: () -> Unit,
    onCreate: (
        firstName: String,
        lastName: String,
        phoneNumber: String,
        isPermanent: Boolean,
        bvn: String?,
        amountNgn: Double?
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val nameParts = remember(defaultFullName) {
        defaultFullName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    }
    var isPermanent by remember { mutableStateOf(true) }
    var firstName by remember(defaultFullName) { mutableStateOf(nameParts.firstOrNull().orEmpty()) }
    var lastName by remember(defaultFullName) {
        mutableStateOf(if (nameParts.size > 1) nameParts.drop(1).joinToString(" ") else "")
    }
    var phoneNumber by remember(defaultPhone) { mutableStateOf(defaultPhone.trim()) }
    var bvnInput by remember { mutableStateOf("") }
    var amountInput by remember { mutableStateOf("5000") }
    var localError by remember { mutableStateOf<String?>(null) }
    val presets = listOf(2000.0, 5000.0, 10000.0, 25000.0)

    ModalBottomSheet(
        onDismissRequest = { if (!controls.isProvisioningVirtualAccount) onDismiss() },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("create_virtual_account_sheet")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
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
                    NgnMonogramBadge(size = 44.dp, containerColor = NgnHeroNavy)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Create NGN Account",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Flutterwave virtual bank transfer account",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = { if (!controls.isProvisioningVirtualAccount) onDismiss() },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("va_sheet_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Flat Segmented Mode Selector (Permanent vs Dynamic)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(4.dp)
                ) {
                    listOf(
                        Triple("Permanent (BVN)", true, "va_mode_permanent"),
                        Triple("Dynamic (No BVN)", false, "va_mode_dynamic")
                    ).forEach { (label, permanentOption, tag) ->
                        val selected = isPermanent == permanentOption
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                            border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)) else null,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    isPermanent = permanentOption
                                    localError = null
                                }
                                .testTag(tag)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            if (!controls.flutterwaveConfigured) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Add FLUTTERWAVE_SECRET_KEY (or FLUTTERWAVE_PROXY_URL & FLUTTERWAVE_PROXY_SECRET) in the AI Studio Secrets panel to create live Flutterwave virtual accounts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Contextual Info Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(12.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                    ) {
                        Icon(
                            imageVector = if (isPermanent) Icons.Rounded.VerifiedUser else Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = if (isPermanent) {
                            "Creates a dedicated, reusable NGN bank account tied to your wallet. Your 11-digit BVN is verified directly with Flutterwave and never stored."
                        } else {
                            "Generates an instant one-time NGN account number for a single transfer amount — no BVN needed. The account expires automatically when the countdown ends."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (isPermanent) {
                // First & Last Name side-by-side (required for Permanent BVN accounts only)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = firstName,
                        onValueChange = {
                            firstName = it.take(50)
                            localError = null
                        },
                        label = { Text("First Name") },
                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("va_first_name_input")
                    )
                    OutlinedTextField(
                        value = lastName,
                        onValueChange = {
                            lastName = it.take(50)
                            localError = null
                        },
                        label = { Text("Last Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("va_last_name_input")
                    )
                }

                OutlinedTextField(
                    value = phoneNumber,
                    onValueChange = {
                        phoneNumber = it.filter { ch -> ch.isDigit() || ch == '+' }.take(20)
                        localError = null
                    },
                    label = { Text("Nigerian Phone Number") },
                    placeholder = { Text("08012345678") },
                    leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("va_phone_input")
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = bvnInput,
                        onValueChange = {
                            if (it.length <= 11) bvnInput = it.filter(Char::isDigit)
                            localError = null
                        },
                        label = { Text("11-digit BVN") },
                        placeholder = { Text("22200000000") },
                        leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        trailingIcon = {
                            Text(
                                text = "${bvnInput.length}/11",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (bvnInput.length == 11) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(end = 12.dp)
                            )
                        },
                        textStyle = TabularNumericStyle.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("va_bvn_input")
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(start = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = SuccessGreen,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Encrypted in transit • required by CBN, never stored by IsabiCare",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = {
                            amountInput = InputSanitizers.sanitizeDecimalInput(it, 2)
                            localError = null
                        },
                        label = { Text("Transfer Amount") },
                        prefix = { Text("₦ ", fontWeight = FontWeight.Bold) },
                        textStyle = TabularNumericStyle.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("va_dynamic_amount_input")
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        presets.forEach { preset ->
                            val selected = amountInput.toDoubleOrNull() == preset
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) NgnHeroNavy else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        amountInput = preset.toInt().toString()
                                        localError = null
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "₦${preset.toInt() / 1000}k",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "One-time account automatically expires after 60 minutes.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            val displayError = localError ?: controls.virtualAccountError
            if (!displayError.isNullOrBlank()) {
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
                            contentDescription = "Error",
                            tint = EmergencyRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = displayError,
                            style = MaterialTheme.typography.bodySmall,
                            color = EmergencyRed,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Button(
                onClick = {
                    if (isPermanent) {
                        val cleanFirst = firstName.trim()
                        val cleanLast = lastName.trim()
                        val cleanPhoneDigits = phoneNumber.filter(Char::isDigit)
                        when {
                            cleanFirst.isBlank() || cleanLast.isBlank() -> {
                                localError = "Enter both your first name and last name."
                            }
                            cleanPhoneDigits.length !in 10..15 -> {
                                localError = "Enter a valid phone number (e.g. 08012345678)."
                            }
                            bvnInput.length != 11 -> {
                                localError = "Enter your 11-digit BVN for a permanent account, or switch to Dynamic (No BVN)."
                            }
                            else -> {
                                localError = null
                                onCreate(
                                    cleanFirst,
                                    cleanLast,
                                    phoneNumber.trim(),
                                    true,
                                    bvnInput,
                                    null
                                )
                            }
                        }
                    } else {
                        val parsedAmount = amountInput.toDoubleOrNull()
                        if (parsedAmount == null || parsedAmount !in 100.0..10_000_000.0) {
                            localError = "Enter a deposit amount between ₦100 and ₦10,000,000."
                        } else {
                            localError = null
                            onCreate(
                                "",
                                "",
                                "",
                                false,
                                null,
                                parsedAmount
                            )
                        }
                    }
                },
                enabled = !controls.isProvisioningVirtualAccount && controls.flutterwaveConfigured,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NgnHeroNavy,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("va_create_submit_button")
            ) {
                if (controls.isProvisioningVirtualAccount) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Generating NGN Account...", fontWeight = FontWeight.SemiBold)
                } else {
                    Icon(Icons.Rounded.AccountBalance, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isPermanent) "Generate Permanent Account" else "Generate One-Time Account",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            TextButton(
                onClick = { if (!controls.isProvisioningVirtualAccount) onDismiss() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
