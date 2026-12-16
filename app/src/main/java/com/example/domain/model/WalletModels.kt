package com.example.domain.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class WalletAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ngnBalanceKobo: Long = 0L,
    val totalInKobo: Long = 0L,
    val totalOutKobo: Long = 0L,
    val pinConfigured: Boolean = false,
    val pinHash: String = "",
    val virtualAccountBank: String = "",
    val virtualAccountNumber: String = "",
    val virtualAccountName: String = "",
    val handle: String = "",
    val solanaAddress: String = "",
    val solBalance: Double = 0.0,
    val usdcBalance: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val txType: String = "deposit",
    val currency: String = "NGN",
    val amountMinor: Long = 0L,
    val displayAmount: Double = 0.0,
    val description: String = "",
    val counterparty: String = "",
    val reference: String = "",
    val status: String = "completed",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class BankInfo(
    val code: String,
    val name: String
)

enum class WalletSegment {
    CRYPTO,
    NGN
}
