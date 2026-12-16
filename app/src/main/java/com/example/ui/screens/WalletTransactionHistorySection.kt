package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.WalletTransaction
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.SolanaPurple
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TabularNumericStyle
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class TransactionHistoryFilter(val tag: String) {
    ALL("tx_filter_all"),
    INCOMING("tx_filter_in"),
    OUTGOING("tx_filter_out")
}

private fun WalletTransaction.isIncomingTx(): Boolean =
    txType == "deposit" || txType == "transfer_in" || txType == "crypto_receive"

@Composable
internal fun WalletTransactionHistorySection(
    title: String,
    transactions: List<WalletTransaction>,
    isCrypto: Boolean,
    onTransactionClick: (WalletTransaction) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember(isCrypto) { mutableStateOf(TransactionHistoryFilter.ALL) }
    val activeAccent = if (isCrypto) SolanaPurple else MaterialTheme.colorScheme.primary

    val filteredTransactions = remember(transactions, selectedFilter) {
        when (selectedFilter) {
            TransactionHistoryFilter.ALL -> transactions
            TransactionHistoryFilter.INCOMING -> transactions.filter { it.isIncomingTx() }
            TransactionHistoryFilter.OUTGOING -> transactions.filter { !it.isIncomingTx() }
        }
    }

    val groupedByDay = remember(filteredTransactions) {
        val nowCal = Calendar.getInstance()
        val groups = LinkedHashMap<String, MutableList<WalletTransaction>>()
        filteredTransactions.forEach { tx ->
            val label = formatTransactionDayHeader(tx.createdAt?.toDate(), nowCal)
            groups.getOrPut(label) { mutableListOf() }.add(tx)
        }
        groups.entries.map { it.key to it.value.toList() }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("wallet_transaction_history_section")
    ) {
        // Section Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(activeAccent.copy(alpha = 0.12f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ReceiptLong,
                        contentDescription = null,
                        tint = activeAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (transactions.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)
                ) {
                    Text(
                        text = "${transactions.size}",
                        style = TabularNumericStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Filter Chips (shown whenever there is activity)
        if (transactions.isNotEmpty()) {
            val filterOptions = listOf(
                TransactionHistoryFilter.ALL to "All",
                TransactionHistoryFilter.INCOMING to if (isCrypto) "Received" else "Money In",
                TransactionHistoryFilter.OUTGOING to if (isCrypto) "Sent" else "Money Out"
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                filterOptions.forEach { (filter, label) ->
                    val isSelected = selectedFilter == filter
                    val chipBg by animateColorAsState(
                        targetValue = if (isSelected) activeAccent else MaterialTheme.colorScheme.surface,
                        label = "tx_filter_bg"
                    )
                    val chipText by animateColorAsState(
                        targetValue = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        label = "tx_filter_text"
                    )
                    val chipBorder by animateColorAsState(
                        targetValue = if (isSelected) {
                            activeAccent
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.30f)
                        },
                        label = "tx_filter_border"
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = chipBg,
                        border = BorderStroke(1.dp, chipBorder),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .height(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selectedFilter = filter }
                            .testTag(filter.tag)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = chipText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Body: Empty State or Grouped Daily Ledger Cards
        if (filteredTransactions.isEmpty()) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 28.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(activeAccent.copy(alpha = 0.08f))
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(activeAccent.copy(alpha = 0.14f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ReceiptLong,
                                contentDescription = null,
                                tint = activeAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Text(
                        text = if (transactions.isEmpty()) "No transactions yet" else "No matching activity",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = when {
                            transactions.isNotEmpty() -> "No transactions match this filter yet."
                            isCrypto -> "Pull down to refresh or transfer SOL/USDC to see activity here."
                            else -> "Pull down to refresh or make a deposit to see activity here."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    if (transactions.isNotEmpty() && selectedFilter != TransactionHistoryFilter.ALL) {
                        TextButton(onClick = { selectedFilter = TransactionHistoryFilter.ALL }) {
                            Text("Show all activity", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                groupedByDay.forEach { (dayLabel, dayTransactions) ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = dayLabel.uppercase(Locale.US),
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 0.7.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                dayTransactions.forEachIndexed { index, tx ->
                                    TransactionLedgerRow(
                                        tx = tx,
                                        isCrypto = isCrypto,
                                        onClick = { onTransactionClick(tx) }
                                    )
                                    if (index < dayTransactions.lastIndex) {
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                            modifier = Modifier.padding(start = 70.dp, end = 16.dp)
                                        )
                                    }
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
private fun TransactionLedgerRow(
    tx: WalletTransaction,
    isCrypto: Boolean,
    onClick: () -> Unit
) {
    val isMoneyIn = tx.isIncomingTx()
    val timeLabel = remember(tx.createdAt) {
        tx.createdAt?.toDate()?.let { d ->
            SimpleDateFormat("h:mm a", Locale.getDefault()).format(d)
        } ?: "Just now"
    }
    val normalizedStatus = tx.status.ifBlank { "completed" }.lowercase(Locale.US)
    val statusColor = when (normalizedStatus) {
        "completed", "successful", "success", "finalized" -> SuccessGreen
        "pending", "processing" -> FlutterwaveAmber
        else -> EmergencyRed
    }
    val statusLabel = when (normalizedStatus) {
        "completed", "successful", "success", "finalized" -> "Completed"
        "pending", "processing" -> "Pending"
        else -> normalizedStatus.replaceFirstChar { it.uppercase() }
    }
    val subtitleMeta = remember(tx.counterparty, tx.txType, isCrypto) {
        val cleanCounterparty = tx.counterparty.trim()
        when {
            isCrypto && cleanCounterparty.length > 14 ->
                "${cleanCounterparty.take(5)}…${cleanCounterparty.takeLast(4)}"
            cleanCounterparty.isNotBlank() -> cleanCounterparty.take(24)
            tx.txType == "deposit" -> "Wallet Deposit"
            tx.txType == "withdraw" -> "Bank Payout"
            tx.txType == "transfer_in" -> "Received"
            tx.txType == "transfer_out" -> "Transfer"
            tx.txType == "crypto_receive" -> "Solana Mainnet"
            tx.txType == "crypto_send" -> "Solana Mainnet"
            else -> ""
        }
    }
    val titleText = tx.description.ifBlank {
        when (tx.txType) {
            "deposit" -> "NGN Deposit"
            "withdraw" -> "Bank Withdrawal"
            "transfer_in" -> "Transfer Received"
            "transfer_out" -> "Transfer Sent"
            "crypto_receive" -> "Received ${tx.currency}"
            "crypto_send" -> "Sent ${tx.currency}"
            else -> "Transaction"
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 68.dp)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 13.dp)
            .testTag("wallet_tx_row_${tx.id}")
    ) {
        // Leading Badge
        if (isCrypto) {
            Box(modifier = Modifier.size(44.dp)) {
                Box(modifier = Modifier.align(Alignment.Center)) {
                    if (tx.currency.equals("USDC", ignoreCase = true)) {
                        UsdcLogoBadge(size = 40.dp)
                    } else {
                        SolanaLogoBadge(size = 40.dp)
                    }
                }
                val dirBg = if (isMoneyIn) SuccessGreen else SolanaPurple
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(18.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(dirBg)
                        .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                ) {
                    Icon(
                        imageVector = if (isMoneyIn) Icons.Rounded.SouthWest else Icons.Rounded.NorthEast,
                        contentDescription = if (isMoneyIn) "Received crypto" else "Sent crypto",
                        tint = Color.White,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        } else {
            val (txIcon, iconTint, iconBg) = when {
                tx.txType == "withdraw" -> Triple(
                    Icons.Rounded.AccountBalance,
                    MaterialTheme.colorScheme.primary,
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                )
                tx.txType == "transfer_out" -> Triple(
                    Icons.Rounded.SwapHoriz,
                    MaterialTheme.colorScheme.onSurfaceVariant,
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
                )
                isMoneyIn -> Triple(
                    Icons.Rounded.SouthWest,
                    SuccessGreen,
                    SuccessGreen.copy(alpha = 0.13f)
                )
                else -> Triple(
                    Icons.Rounded.NorthEast,
                    EmergencyRed,
                    EmergencyRed.copy(alpha = 0.11f)
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(iconBg)
            ) {
                Icon(
                    imageVector = txIcon,
                    contentDescription = if (isMoneyIn) "Money in" else "Money out",
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Center Title & Time/Counterparty Metadata
        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = titleText,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (subtitleMeta.isNotBlank()) "$timeLabel · $subtitleMeta" else timeLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        // Right Amount & Compact Status Dot
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            val formattedAmount = if (isCrypto) {
                (if (isMoneyIn) "+" else "-") + "${formatHistoryCrypto(tx.displayAmount)} ${tx.currency}"
            } else {
                (if (isMoneyIn) "+" else "-") + formatHistoryNgn(tx.displayAmount)
            }
            Text(
                text = formattedAmount,
                style = TabularNumericStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                color = if (isMoneyIn) SuccessGreen else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(statusColor)
                )
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

internal fun formatTransactionDayHeader(date: Date?, now: Calendar): String {
    if (date == null) return "Today"
    val txCal = Calendar.getInstance(now.timeZone).apply { time = date }
    val isSameDay = txCal.get(Calendar.YEAR) == now.get(Calendar.YEAR) &&
        txCal.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR)
    if (isSameDay) return "Today"

    val yesterdayCal = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
    val isYesterday = txCal.get(Calendar.YEAR) == yesterdayCal.get(Calendar.YEAR) &&
        txCal.get(Calendar.DAY_OF_YEAR) == yesterdayCal.get(Calendar.DAY_OF_YEAR)
    if (isYesterday) return "Yesterday"

    val sameYear = txCal.get(Calendar.YEAR) == now.get(Calendar.YEAR)
    return if (sameYear) {
        SimpleDateFormat("EEE, dd MMM", Locale.getDefault()).format(date)
    } else {
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(date)
    }
}

private fun formatHistoryCrypto(value: Double): String {
    val pattern = if (value > 0.0 && value < 0.001) "%.6f" else "%.4f"
    val formatted = String.format(Locale.US, pattern, value)
    return formatted.trimEnd('0').trimEnd('.').ifBlank { "0" }
}

private fun formatHistoryNgn(amount: Double): String {
    val ngLocale = Locale.Builder().setLanguage("en").setRegion("NG").build()
    val formatter = NumberFormat.getNumberInstance(ngLocale).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }
    return "₦${formatter.format(amount)}"
}
