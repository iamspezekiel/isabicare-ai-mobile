package com.example.ui.screens

import android.content.ClipData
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.FlutterwaveClient
import com.example.data.remote.FlutterwaveConfig
import com.example.ui.components.FlutterwaveInAppCheckoutDialog
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TabularNumericStyle
import com.example.util.InputSanitizers
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

private data class DonationCause(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector
)

private data class VerifiedDonationReceipt(
    val amountNgn: Double,
    val causeTitle: String,
    val txRef: String,
    val donorName: String
)

private val DonationCauses = listOf(
    DonationCause(
        id = "emergency_care",
        title = "Emergency Care Fund",
        subtitle = "Helps cover urgent ambulance dispatch and ER stabilization",
        icon = Icons.Rounded.LocalHospital
    ),
    DonationCause(
        id = "maternal_health",
        title = "Maternal & Child Health",
        subtitle = "Supports safe delivery kits and prenatal checkups",
        icon = Icons.Rounded.Favorite
    ),
    DonationCause(
        id = "rural_clinics",
        title = "Rural Clinic Supplies",
        subtitle = "Funds essential medicines, bandages, and diagnostic kits",
        icon = Icons.Rounded.MedicalServices
    )
)

@Composable
fun DonationScreen(
    flutterwaveClient: FlutterwaveClient,
    defaultName: String,
    defaultEmail: String,
    defaultPhone: String,
    onBack: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isFlutterwaveConfigured = remember { FlutterwaveConfig.isConfigured() }

    var selectedCause by remember { mutableStateOf(DonationCauses.first()) }
    var amountText by remember { mutableStateOf("2500") }
    var donationNote by remember { mutableStateOf("") }

    var formError by remember { mutableStateOf<String?>(null) }
    var isProcessing by remember { mutableStateOf(false) }
    var activeCheckoutUrl by remember { mutableStateOf<String?>(null) }
    var activeCheckoutTxRef by remember { mutableStateOf<String?>(null) }
    var verifiedReceipt by remember { mutableStateOf<VerifiedDonationReceipt?>(null) }

    val presets = remember { listOf(1000.0, 2500.0, 5000.0, 10000.0, 25000.0, 50000.0) }
    val parsedAmount = amountText.toDoubleOrNull()

    fun formatDonationNgn(amount: Double): String {
        val formatter = NumberFormat.getNumberInstance(Locale("en", "NG")).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 2
        }
        return "₦${formatter.format(amount)}"
    }

    fun startDonationCheckout() {
        val amount = amountText.toDoubleOrNull()
        if (amount == null || !amount.isFinite() || amount !in 100.0..10_000_000.0) {
            formError = "Enter a valid donation between ₦100 and ₦10,000,000."
            return
        }
        if (!isFlutterwaveConfigured) {
            formError = "Flutterwave is not configured yet. Add FLUTTERWAVE_SECRET_KEY (or FLUTTERWAVE_PROXY_URL and FLUTTERWAVE_PROXY_SECRET) in AI Studio Secrets."
            return
        }
        formError = null
        isProcessing = true
        val txRef = "FLW-DON-${System.currentTimeMillis()}-${(1000..9999).random()}"
        val cleanName = defaultName.trim().ifBlank { "Community Supporter" }
        val cleanEmail = defaultEmail.trim().ifBlank { "donor@isabicare.app" }
        val cleanNote = donationNote.trim().take(80)
        val description = buildString {
            append("Donation: ${selectedCause.title}")
            if (cleanNote.isNotBlank()) append(" — $cleanNote")
        }

        scope.launch {
            val result = flutterwaveClient.initializeStandardCheckout(
                amountNgn = amount,
                email = cleanEmail,
                fullName = cleanName,
                phone = defaultPhone.ifBlank { null },
                txRef = txRef,
                customTitle = "IsabiCare Donation",
                customDescription = description
            )
            isProcessing = false
            result.onSuccess { session ->
                activeCheckoutTxRef = session.txRef
                activeCheckoutUrl = session.checkoutUrl
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Unable to start donation checkout."
                formError = msg
                onNotify(msg)
            }
        }
    }

    Scaffold(
        topBar = { SubScreenTopBar("Donate", onBack = onBack) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
            ) {
                // Hero Support Banner (flat solid Surface — no gradient)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = NgnHeroNavy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(NgnHeroTileBg)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VolunteerActivism,
                                    contentDescription = "Community Donation",
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Support Community Care",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "100% voluntary health relief across Nigeria",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                            }
                        }
                        Text(
                            text = "Every contribution helps families access urgent emergency response, maternal care kits, and verified rural clinic supplies.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }

                // Verified Thank-You Receipt Card after successful payment
                val receipt = verifiedReceipt
                if (receipt != null) {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = SuccessGreen.copy(alpha = 0.08f)),
                        border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("donation_receipt_card")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(18.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Donation confirmed",
                                    tint = SuccessGreen,
                                    modifier = Modifier.size(26.dp)
                                )
                                Column {
                                    Text(
                                        text = "Thank You for Donating!",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = SuccessGreen
                                    )
                                    Text(
                                        text = "${formatDonationNgn(receipt.amountNgn)} • ${receipt.causeTitle}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            HorizontalDivider(color = SuccessGreen.copy(alpha = 0.25f))
                            Text(
                                text = "Reference: ${receipt.txRef}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("Donation Reference", receipt.txRef))
                                        onNotify("Donation reference copied.")
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("donation_copy_ref_button")
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Copy Ref")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val shareText = buildString {
                                            appendLine("IsabiCare Donation Receipt")
                                            appendLine("Cause: ${receipt.causeTitle}")
                                            appendLine("Amount: ${formatDonationNgn(receipt.amountNgn)}")
                                            appendLine("Donor: ${receipt.donorName}")
                                            append("Reference: ${receipt.txRef}")
                                        }
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "IsabiCare Donation Receipt")
                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Share Donation Receipt"))
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("donation_share_receipt_button")
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Share")
                                }
                            }
                        }
                    }
                }

                // Cause Selector Card
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "Choose a Cause",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        DonationCauses.forEach { cause ->
                            val isSelected = selectedCause.id == cause.id
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { selectedCause = cause }
                                    .testTag("donation_cause_${cause.id}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.surface
                                            )
                                    ) {
                                        Icon(
                                            imageVector = cause.icon,
                                            contentDescription = cause.title,
                                            tint = if (isSelected) Color.White else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = cause.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = cause.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Donation Amount & Donor Info Card
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "Donation Amount (NGN)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            presets.take(3).forEach { preset ->
                                val selected = parsedAmount == preset
                                DonationPresetPill(
                                    label = formatDonationNgn(preset),
                                    selected = selected,
                                    onClick = {
                                        amountText = preset.toInt().toString()
                                        formError = null
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("donation_preset_${preset.toInt()}")
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            presets.drop(3).forEach { preset ->
                                val selected = parsedAmount == preset
                                DonationPresetPill(
                                    label = formatDonationNgn(preset),
                                    selected = selected,
                                    onClick = {
                                        amountText = preset.toInt().toString()
                                        formError = null
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("donation_preset_${preset.toInt()}")
                                )
                            }
                        }

                        OutlinedTextField(
                            value = amountText,
                            onValueChange = {
                                amountText = InputSanitizers.sanitizeDecimalInput(it, 2)
                                formError = null
                            },
                            label = { Text("Custom Amount") },
                            prefix = { Text("₦ ", fontWeight = FontWeight.Bold) },
                            textStyle = TabularNumericStyle.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("donation_amount_input")
                        )

                        OutlinedTextField(
                            value = donationNote,
                            onValueChange = { donationNote = it.take(120) },
                            label = { Text("Dedication or Note (Optional)") },
                            placeholder = { Text("e.g., Supporting rural maternal clinics") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("donation_note_input")
                        )

                        if (!isFlutterwaveConfigured) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Add FLUTTERWAVE_SECRET_KEY (or FLUTTERWAVE_PROXY_URL and FLUTTERWAVE_PROXY_SECRET) in AI Studio Secrets to enable live in-app donations.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        if (!formError.isNullOrBlank()) {
                            Text(
                                text = formError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = EmergencyRed
                            )
                        }

                        val buttonLabel = if (parsedAmount != null && parsedAmount >= 100.0) {
                            "Donate ${formatDonationNgn(parsedAmount)} In-App"
                        } else {
                            "Continue to Donation"
                        }

                        Button(
                            onClick = { startDonationCheckout() },
                            enabled = !isProcessing && isFlutterwaveConfigured,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NgnHeroNavy,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("donation_submit_button")
                        ) {
                            if (isProcessing) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Opening Secure Checkout...", fontWeight = FontWeight.SemiBold)
                            } else {
                                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(buttonLabel, fontWeight = FontWeight.Bold)
                            }
                        }

                        Text(
                            text = "Payments are processed securely inside IsabiCare via Flutterwave. Donations are voluntary and do not unlock paid app features.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    val checkoutUrlToRender = activeCheckoutUrl
    if (!checkoutUrlToRender.isNullOrBlank()) {
        FlutterwaveInAppCheckoutDialog(
            checkoutUrl = checkoutUrlToRender,
            title = "Donation Checkout",
            expectedTxRef = activeCheckoutTxRef,
            onRedirectCompleted = { status, txRef, transactionId ->
                activeCheckoutUrl = null
                val resolvedRef = txRef ?: activeCheckoutTxRef
                activeCheckoutTxRef = null
                when (status) {
                    "successful", "completed", "success" -> {
                        isProcessing = true
                        scope.launch {
                            val verification = flutterwaveClient.verifyTransaction(
                                transactionId = transactionId,
                                txRef = resolvedRef
                            )
                            isProcessing = false
                            verification.onSuccess { verified ->
                                verifiedReceipt = VerifiedDonationReceipt(
                                    amountNgn = verified.amountNgn,
                                    causeTitle = selectedCause.title,
                                    txRef = verified.txRef,
                                    donorName = defaultName.trim().ifBlank { "Community Supporter" }
                                )
                                onNotify("Thank you! Your ${formatDonationNgn(verified.amountNgn)} donation was confirmed.")
                            }.onFailure { err ->
                                val msg = err.localizedMessage ?: "Could not verify donation yet."
                                formError = msg
                                onNotify(msg)
                            }
                        }
                    }
                    "cancelled", "canceled" -> {
                        onNotify("Donation checkout was cancelled.")
                    }
                    else -> {
                        onNotify("Donation returned with status: ${status.ifBlank { "incomplete" }}")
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
}

@Composable
private fun DonationPresetPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) NgnHeroNavy else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
