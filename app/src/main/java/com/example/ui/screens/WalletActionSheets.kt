package com.example.ui.screens

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.BankInfo
import com.example.domain.model.WalletAccount
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TabularNumericStyle
import com.example.ui.viewmodel.WalletUiControls
import com.example.util.InputSanitizers
import com.example.util.NigerianBanks
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.floor

@Composable
private fun WalletSheetHeader(
    badge: @Composable () -> Unit,
    title: String,
    subtitle: String,
    onDismiss: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            badge()
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Close",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun QuickAmountChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) NgnHeroNavy else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 10.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NgnDepositSheet(
    wallet: WalletAccount,
    controls: WalletUiControls,
    isProcessing: Boolean,
    initialTab: Int = 0,
    onDismiss: () -> Unit,
    onCopy: (String, String) -> Unit,
    onLaunchFlutterwaveCheckout: (Double) -> Unit,
    onVerifyFlutterwaveReference: (String) -> Unit,
    onOpenCreateVirtualAccount: () -> Unit,
    onCheckVirtualAccountTransfers: () -> Unit,
    onExpireDynamicAccount: () -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var modeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var amountText by remember { mutableStateOf("5000") }
    var amountError by remember { mutableStateOf<String?>(null) }
    var verifyRefInput by remember(controls.lastCheckoutTxRef) {
        mutableStateOf(controls.lastCheckoutTxRef.orEmpty())
    }
    var showVerifySection by remember(controls.lastCheckoutTxRef) {
        mutableStateOf(!controls.lastCheckoutTxRef.isNullOrBlank())
    }
    val presets = listOf(2000.0, 5000.0, 10000.0, 25000.0)

    fun validatedAmountOrNull(): Double? {
        val parsed = amountText.toDoubleOrNull()
        return if (parsed != null && parsed.isFinite() && parsed in 100.0..10_000_000.0) {
            amountError = null
            parsed
        } else {
            amountError = "Enter a valid amount between ₦100 and ₦10,000,000."
            null
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface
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
            WalletSheetHeader(
                badge = { NgnMonogramBadge(size = 40.dp, containerColor = NgnHeroNavy) },
                title = "Deposit NGN",
                subtitle = "Fund your emergency wallet",
                onDismiss = onDismiss
            )

            // Clean flat segmented toggle
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(4.dp)
                ) {
                    listOf("Card / USSD" to 0, "Bank Transfer" to 1).forEach { (label, idx) ->
                        val selected = modeTab == idx
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                            border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)) else null,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .clickable { modeTab = idx }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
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
                        text = "Add FLUTTERWAVE_SECRET_KEY (or FLUTTERWAVE_PROXY_URL & FLUTTERWAVE_PROXY_SECRET) in AI Studio Secrets to activate live checkout and virtual accounts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (modeTab == 0) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = InputSanitizers.sanitizeDecimalInput(it, 2)
                        amountError = null
                    },
                    label = { Text("Deposit Amount") },
                    prefix = { Text("₦ ", fontWeight = FontWeight.Bold) },
                    textStyle = TabularNumericStyle.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("flutterwave_deposit_amount_input")
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    presets.forEach { preset ->
                        QuickAmountChip(
                            label = "₦${preset.toInt() / 1000}k",
                            selected = amountText.toDoubleOrNull() == preset,
                            onClick = {
                                amountText = preset.toInt().toString()
                                amountError = null
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (!amountError.isNullOrBlank()) {
                    Text(amountError!!, color = EmergencyRed, style = MaterialTheme.typography.bodySmall)
                }

                Button(
                    onClick = { validatedAmountOrNull()?.let { onLaunchFlutterwaveCheckout(it) } },
                    enabled = !isProcessing && controls.flutterwaveConfigured,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NgnHeroNavy,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("flutterwave_pay_button")
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Opening Checkout...", fontWeight = FontWeight.SemiBold)
                    } else {
                        Text("Continue to Payment", fontWeight = FontWeight.SemiBold)
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showVerifySection = !showVerifySection }
                        .padding(vertical = 6.dp)
                ) {
                    Text(
                        text = "Already paid? Verify payment reference",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Icon(
                        imageVector = if (showVerifySection) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Toggle payment verification",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (showVerifySection) {
                    OutlinedTextField(
                        value = verifyRefInput,
                        onValueChange = { verifyRefInput = it.trim().take(80) },
                        label = { Text("Payment Reference (tx_ref)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("flutterwave_verify_ref_input")
                    )
                    OutlinedButton(
                        onClick = { onVerifyFlutterwaveReference(verifyRefInput) },
                        enabled = !isProcessing && controls.flutterwaveConfigured && verifyRefInput.length >= 3,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("flutterwave_verify_button")
                    ) {
                        Text(if (isProcessing) "Verifying..." else "Verify Payment")
                    }
                }
            } else {
                if (wallet.virtualAccountNumber.isNotBlank()) {
                    val vaMeta = controls.virtualAccountMeta
                    val isDynamicAccount = vaMeta != null && !vaMeta.isPermanent
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = wallet.virtualAccountBank.ifBlank { "Partner Bank" },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                val badgeContainer = if (isDynamicAccount) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    SuccessGreen.copy(alpha = 0.14f)
                                }
                                val badgeContent = if (isDynamicAccount) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    SuccessGreen
                                }
                                val badgeBorder = if (isDynamicAccount) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                                } else {
                                    SuccessGreen.copy(alpha = 0.32f)
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = badgeContainer,
                                    border = BorderStroke(1.dp, badgeBorder),
                                    modifier = Modifier.testTag("va_account_type_badge")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isDynamicAccount) {
                                                Icons.Rounded.Bolt
                                            } else {
                                                Icons.Rounded.VerifiedUser
                                            },
                                            contentDescription = null,
                                            tint = badgeContent,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = if (isDynamicAccount) "One-Time Account" else "Permanent",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                letterSpacing = 0.2.sp
                                            ),
                                            fontWeight = FontWeight.Bold,
                                            color = badgeContent,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = wallet.virtualAccountNumber,
                                    style = TabularNumericStyle.copy(fontSize = 24.sp, fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                IconButton(
                                    onClick = { onCopy("Account Number", wallet.virtualAccountNumber) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy account number",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            if (wallet.virtualAccountName.isNotBlank()) {
                                Text(
                                    text = wallet.virtualAccountName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isDynamicAccount) {
                                val amtNote = if (vaMeta != null && vaMeta.expectedAmountNgn >= 100.0) {
                                    "Transfer exact amount: ${formatSheetNgn(vaMeta.expectedAmountNgn)}. "
                                } else {
                                    ""
                                }
                                Text(
                                    text = "${amtNote}Resets automatically once deposit is confirmed or timer expires.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (vaMeta != null && vaMeta.expiresAtMs > 0L) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    DynamicAccountCountdownBanner(
                                        expiresAtMs = vaMeta.expiresAtMs,
                                        onExpired = onExpireDynamicAccount
                                    )
                                }
                            } else if (wallet.handle.isNotBlank()) {
                                Text(
                                    text = "Handle: ${wallet.handle}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Button(
                        onClick = onCheckVirtualAccountTransfers,
                        enabled = !controls.isSyncingVirtualAccountDeposits && controls.flutterwaveConfigured,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NgnHeroNavy,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        if (controls.isSyncingVirtualAccountDeposits) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Checking Transfers...", fontWeight = FontWeight.SemiBold)
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("I've Transferred — Check & Credit", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenCreateVirtualAccount,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("Generate New Virtual Account")
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalance,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = "Create a dedicated Nigerian bank account number to transfer directly from any Nigerian bank app.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Button(
                        onClick = onOpenCreateVirtualAccount,
                        enabled = controls.flutterwaveConfigured,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NgnHeroNavy,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("flutterwave_create_va_button")
                    ) {
                        Text("Create Virtual Account", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NgnWithdrawSheet(
    availableBalanceNgn: Double,
    controls: WalletUiControls,
    isProcessing: Boolean,
    onDismiss: () -> Unit,
    onEnsureBanksLoaded: () -> Unit,
    onResolveAccount: (bankCode: String, accountNumber: String) -> Unit,
    onClearResolvedAccount: () -> Unit,
    onProceedToAuthorize: (bankCode: String, bankName: String, accountNumber: String, accountName: String?, amount: Double) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val banks = controls.nigerianBanks.ifEmpty { NigerianBanks.all }
    var bankQuery by remember { mutableStateOf("") }
    var selectedBankCode by remember { mutableStateOf(banks.first().code) }
    val selectedBank = remember(banks, selectedBankCode) {
        banks.firstOrNull { it.code == selectedBankCode } ?: banks.first()
    }
    var showBankPicker by remember { mutableStateOf(false) }
    var accountNumber by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }

    LaunchedEffect(controls.flutterwaveConfigured, controls.banksLoadedFromFlutterwave) {
        if (controls.flutterwaveConfigured && !controls.banksLoadedFromFlutterwave) {
            onEnsureBanksLoaded()
        }
    }

    LaunchedEffect(selectedBank.code, accountNumber, controls.flutterwaveConfigured) {
        if (controls.flutterwaveConfigured && accountNumber.length == 10) {
            delay(300L)
            onResolveAccount(selectedBank.code, accountNumber)
        }
    }

    val parsedAmount = amount.toDoubleOrNull() ?: 0.0
    val exceedsBalance = parsedAmount > availableBalanceNgn + 0.0001
    val filteredBanks = remember(banks, bankQuery) {
        if (bankQuery.isBlank()) banks else banks.filter { it.name.contains(bankQuery, ignoreCase = true) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
                .imePadding()
        ) {
            WalletSheetHeader(
                badge = {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(NgnHeroNavy)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalance,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                },
                title = "Withdraw to Bank",
                subtitle = "Available: ${formatSheetNgn(availableBalanceNgn)}",
                onDismiss = onDismiss
            )

            if (!controls.flutterwaveConfigured) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Add FLUTTERWAVE_SECRET_KEY (or FLUTTERWAVE_PROXY_URL & FLUTTERWAVE_PROXY_SECRET) in AI Studio Secrets to enable Nigerian bank payouts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Bank Picker Trigger
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showBankPicker = !showBankPicker }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Destination Bank",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = selectedBank.name,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (controls.isLoadingBanks) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Icon(
                        imageVector = if (showBankPicker) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Select bank",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (showBankPicker) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        OutlinedTextField(
                            value = bankQuery,
                            onValueChange = { bankQuery = it },
                            placeholder = { Text("Search Nigerian banks...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Column(
                            modifier = Modifier
                                .height(160.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            filteredBanks.forEach { bank ->
                                val isCurrent = bank.code == selectedBank.code
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else Color.Transparent)
                                        .clickable {
                                            selectedBankCode = bank.code
                                            showBankPicker = false
                                            bankQuery = ""
                                            onClearResolvedAccount()
                                        }
                                        .padding(horizontal = 10.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = bank.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isCurrent) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = accountNumber,
                onValueChange = { raw ->
                    val digits = raw.filter(Char::isDigit).take(10)
                    if (digits != accountNumber) {
                        accountNumber = digits
                        onClearResolvedAccount()
                    }
                },
                label = { Text("10-digit Account Number") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                trailingIcon = {
                    TextButton(
                        onClick = { onResolveAccount(selectedBank.code, accountNumber) },
                        enabled = controls.flutterwaveConfigured && accountNumber.length == 10 && !controls.isResolvingAccount,
                        modifier = Modifier.testTag("flutterwave_resolve_account_button")
                    ) {
                        Text(
                            text = if (controls.isResolvingAccount) "Checking..." else "Verify",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            if (!controls.resolvedAccountName.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SuccessGreen.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = SuccessGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = controls.resolvedAccountName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = SuccessGreen
                        )
                    }
                }
            } else if (!controls.accountResolveError.isNullOrBlank()) {
                Text(
                    text = controls.accountResolveError,
                    style = MaterialTheme.typography.bodySmall,
                    color = EmergencyRed
                )
            }

            OutlinedTextField(
                value = amount,
                onValueChange = { amount = InputSanitizers.sanitizeDecimalInput(it, 2) },
                label = { Text("Amount") },
                prefix = { Text("₦ ", fontWeight = FontWeight.Bold) },
                isError = exceedsBalance,
                supportingText = if (exceedsBalance) {
                    { Text("Insufficient balance. Available: ${formatSheetNgn(availableBalanceNgn)}", color = EmergencyRed) }
                } else {
                    null
                },
                textStyle = TabularNumericStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (availableBalanceNgn >= 100.0) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf("25%" to 0.25, "50%" to 0.50, "75%" to 0.75, "Max" to 1.0).forEach { (label, pct) ->
                        val computed = floor(availableBalanceNgn * pct * 100.0) / 100.0
                        QuickAmountChip(
                            label = label,
                            selected = false,
                            onClick = { amount = "%.2f".format(Locale.US, computed).trimEnd('0').trimEnd('.') },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = {
                    onProceedToAuthorize(
                        selectedBank.code,
                        selectedBank.name,
                        accountNumber,
                        controls.resolvedAccountName,
                        parsedAmount
                    )
                },
                enabled = !isProcessing &&
                    controls.flutterwaveConfigured &&
                    accountNumber.length == 10 &&
                    parsedAmount >= 100.0 &&
                    !exceedsBalance,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NgnHeroNavy,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(strokeWidth = 2.dp, color = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Processing...", fontWeight = FontWeight.SemiBold)
                } else {
                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Continue to Authorize", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NgnSendSheet(
    availableBalanceNgn: Double,
    isProcessing: Boolean,
    onDismiss: () -> Unit,
    onProceedToAuthorize: (recipient: String, amount: Double, note: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var recipient by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val presets = listOf(1000.0, 2000.0, 5000.0, 10000.0)
    val parsedAmount = amount.toDoubleOrNull() ?: 0.0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
                .imePadding()
        ) {
            WalletSheetHeader(
                badge = {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(NgnHeroNavy)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                },
                title = "Send NGN",
                subtitle = "Available: ${formatSheetNgn(availableBalanceNgn)}",
                onDismiss = onDismiss
            )

            OutlinedTextField(
                value = recipient,
                onValueChange = { recipient = it.trim() },
                label = { Text("@username or Email") },
                leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            val exceedsNgnBalance = parsedAmount > availableBalanceNgn + 0.0001
            OutlinedTextField(
                value = amount,
                onValueChange = { amount = InputSanitizers.sanitizeDecimalInput(it, 2) },
                label = { Text("Amount") },
                prefix = { Text("₦ ", fontWeight = FontWeight.Bold) },
                isError = exceedsNgnBalance,
                supportingText = if (exceedsNgnBalance) {
                    { Text("Insufficient balance. Available: ${formatSheetNgn(availableBalanceNgn)}", color = EmergencyRed) }
                } else {
                    null
                },
                textStyle = TabularNumericStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                presets.forEach { preset ->
                    QuickAmountChip(
                        label = "₦${preset.toInt() / 1000}k",
                        selected = parsedAmount == preset,
                        onClick = { amount = preset.toInt().toString() },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(80) },
                label = { Text("Note (optional)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = { onProceedToAuthorize(recipient, parsedAmount, note) },
                enabled = !isProcessing && recipient.trim().length >= 3 && parsedAmount >= 50.0 && !exceedsNgnBalance,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NgnHeroNavy,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(strokeWidth = 2.dp, color = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sending...", fontWeight = FontWeight.SemiBold)
                } else {
                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Continue to Authorize", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CryptoReceiveSheet(
    solanaAddress: String,
    onDismiss: () -> Unit,
    onCopyAddress: (String) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
        ) {
            WalletSheetHeader(
                badge = { SolanaLogoBadge(size = 40.dp, containerColor = NgnHeroNavy) },
                title = "Receive Crypto",
                subtitle = "Solana Mainnet Network",
                onDismiss = onDismiss
            )

            // Supported tokens strip
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp)
                    ) {
                        SolanaLogoBadge(size = 22.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("SOL", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp)
                    ) {
                        UsdcLogoBadge(size = 22.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("USDC (SPL)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Wallet Address Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Your Solana Mainnet Address",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = solanaAddress,
                        style = TabularNumericStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Only send SOL or SPL USDC on the Solana Mainnet network to this address. Sending assets on another network may result in permanent loss.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = { onCopyAddress(solanaAddress) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NgnHeroNavy,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("crypto_deposit_copy_button")
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Copy Address", fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, solanaAddress)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share Solana Address"))
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .size(width = 56.dp, height = 52.dp)
                        .testTag("crypto_deposit_share_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share address", modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

internal fun computeCryptoQuickAmount(
    available: Double,
    currency: String,
    percentage: Double
): Double {
    if (!available.isFinite() || available <= 0.0 || !percentage.isFinite() || percentage <= 0.0) return 0.0
    val raw = if (currency.equals("SOL", ignoreCase = true) && percentage >= 0.999) {
        when {
            available > 0.001 -> available - 0.001 // Reserve rent-exempt minimum (~0.000891 SOL) + tx fee
            available > 0.000005 -> available - 0.000005 // Full sweep leaving 0 lamports after base tx fee
            else -> 0.0
        }
    } else {
        available * percentage.coerceIn(0.0, 1.0)
    }
    return kotlin.math.floor(raw.coerceAtLeast(0.0) * 1_000_000.0) / 1_000_000.0
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CryptoSendSheet(
    solBalance: Double,
    usdcBalance: Double,
    isProcessing: Boolean,
    onDismiss: () -> Unit,
    onProceedToAuthorize: (currency: String, recipientAddress: String, amount: Double) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var currency by remember {
        mutableStateOf(if (usdcBalance <= 0.0 && solBalance > 0.0) "SOL" else "USDC")
    }
    var address by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    val available = if (currency == "SOL") solBalance else usdcBalance
    val parsedAmount = amount.toDoubleOrNull() ?: 0.0
    val trimmedAddress = address.trim()
    val isAddressValid = remember(trimmedAddress) {
        trimmedAddress.isNotEmpty() &&
            com.example.data.remote.SolanaMainnetRpcClient.isValidSolanaAddress(trimmedAddress)
    }
    val showAddressError = trimmedAddress.isNotEmpty() && !isAddressValid
    val solNetworkFee = 0.000005
    val exceedsCryptoBalance = if (currency == "SOL") {
        parsedAmount > 0.0 && (parsedAmount > available + 1e-9 || (available - parsedAmount) < solNetworkFee - 1e-9)
    } else {
        parsedAmount > available + 1e-9
    }
    val lowSolForUsdcGas = currency == "USDC" && solBalance < 0.00001

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
                .imePadding()
        ) {
            WalletSheetHeader(
                badge = {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(NgnHeroNavy)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                },
                title = "Send Crypto",
                subtitle = "Solana Mainnet Transfer",
                onDismiss = onDismiss
            )

            // Token selector cards
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CryptoTokenChoiceCard(
                    logo = { UsdcLogoBadge(size = 28.dp) },
                    symbol = "USDC",
                    balanceLabel = "${formatSheetCrypto(usdcBalance)} USDC",
                    selected = currency == "USDC",
                    onClick = {
                        currency = "USDC"
                        amount = ""
                    },
                    modifier = Modifier.weight(1f)
                )
                CryptoTokenChoiceCard(
                    logo = { SolanaLogoBadge(size = 28.dp) },
                    symbol = "SOL",
                    balanceLabel = "${formatSheetCrypto(solBalance)} SOL",
                    selected = currency == "SOL",
                    onClick = {
                        currency = "SOL"
                        amount = ""
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = address,
                onValueChange = { address = it.trim() },
                label = { Text("Recipient Solana Address") },
                isError = showAddressError,
                supportingText = if (showAddressError) {
                    { Text("Enter a valid Solana Mainnet Base58 wallet address.", color = EmergencyRed) }
                } else {
                    null
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                trailingIcon = {
                    IconButton(
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val pasted = cb.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim()
                            if (!pasted.isNullOrBlank()) {
                                address = pasted
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = "Paste address",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("crypto_send_address_input")
            )

            OutlinedTextField(
                value = amount,
                onValueChange = { amount = InputSanitizers.sanitizeDecimalInput(it, 6) },
                label = { Text("Amount") },
                suffix = { Text(currency, fontWeight = FontWeight.Bold) },
                isError = exceedsCryptoBalance,
                supportingText = when {
                    exceedsCryptoBalance && currency == "SOL" && parsedAmount <= available + 1e-9 -> {
                        {
                            Text(
                                "Leave at least ~0.000005 SOL for Solana network fees (tap Max to auto-reserve).",
                                color = EmergencyRed
                            )
                        }
                    }
                    exceedsCryptoBalance -> {
                        {
                            Text(
                                "Insufficient $currency balance. Available: ${formatSheetCrypto(available)} $currency",
                                color = EmergencyRed
                            )
                        }
                    }
                    lowSolForUsdcGas -> {
                        {
                            Text(
                                "Low SOL (${formatSheetCrypto(solBalance)} SOL): Solana requires SOL to pay gas fees (~0.00001–0.0021 SOL) for USDC transfers.",
                                color = EmergencyRed
                            )
                        }
                    }
                    else -> null
                },
                textStyle = TabularNumericStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("crypto_send_amount_input")
            )

            if (available > 0.0) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf("25%" to 0.25, "50%" to 0.50, "75%" to 0.75, "Max" to 1.0).forEach { (label, pct) ->
                        val computed = computeCryptoQuickAmount(available, currency, pct)
                        QuickAmountChip(
                            label = label,
                            selected = false,
                            onClick = {
                                amount = if (computed > 0.0) {
                                    "%.6f".format(Locale.US, computed).trimEnd('0').trimEnd('.')
                                } else {
                                    ""
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = { onProceedToAuthorize(currency, trimmedAddress, parsedAmount) },
                enabled = !isProcessing && isAddressValid && parsedAmount > 0.0 && !exceedsCryptoBalance,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NgnHeroNavy,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("crypto_send_submit_button")
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(strokeWidth = 2.dp, color = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sending...", fontWeight = FontWeight.SemiBold)
                } else {
                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Authorize & Send $currency", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun CryptoTokenChoiceCard(
    logo: @Composable () -> Unit,
    symbol: String,
    balanceLabel: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
        ),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            logo()
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = symbol,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = balanceLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun formatSheetNgn(amount: Double): String {
    val ngLocale = Locale.Builder().setLanguage("en").setRegion("NG").build()
    val formatter = NumberFormat.getNumberInstance(ngLocale).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }
    return "₦${formatter.format(amount)}"
}

private fun formatSheetCrypto(value: Double): String {
    val formatted = "%.4f".format(Locale.US, value)
    return formatted.trimEnd('0').trimEnd('.')
}
