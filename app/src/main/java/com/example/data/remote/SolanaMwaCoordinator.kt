package com.example.data.remote

import android.net.Uri
import com.solana.mobilewalletadapter.clientlib.ActivityResultSender
import com.solana.mobilewalletadapter.clientlib.ConnectionIdentity
import com.solana.mobilewalletadapter.clientlib.MobileWalletAdapter
import com.solana.mobilewalletadapter.clientlib.Solana
import com.solana.mobilewalletadapter.clientlib.TransactionResult
import org.sol4k.Base58

data class MwaConnectResult(
    val addressBase58: String,
    val authToken: String?,
    val walletLabel: String
)

data class MwaSignAndSendResult(
    val signatureBase58: String,
    val refreshedAuthToken: String?
)

/**
 * Coordinates Solana Mobile Wallet Adapter (Phantom, Solflare, Backpack, Seed Vault)
 * authorization and live Mainnet-Beta transaction signing on Android.
 */
class SolanaMwaCoordinator {

    private val adapter: MobileWalletAdapter by lazy {
        MobileWalletAdapter(
            connectionIdentity = ConnectionIdentity(
                identityUri = Uri.parse("https://care.isabi.cloud"),
                iconUri = Uri.parse("favicon.ico"),
                identityName = "IsabiCare"
            )
        ).apply {
            blockchain = Solana.Mainnet
        }
    }

    fun clearCachedAuthToken() {
        runCatching { adapter.authToken = null }
    }

    suspend fun connectWallet(sender: ActivityResultSender): Result<MwaConnectResult> {
        return try {
            // Clear any previous wallet's cached token so connecting a new wallet always re-authorizes cleanly.
            adapter.authToken = null
            when (val result = adapter.connect(sender)) {
                is TransactionResult.Success -> {
                    val account = result.authResult.accounts.firstOrNull()
                        ?: return Result.failure(IllegalStateException("No Solana account was authorized by the wallet app."))
                    val pubkeyBase58 = Base58.encode(account.publicKey)
                    val label = result.authResult.walletUriBase?.host?.replaceFirstChar { it.uppercase() }
                        ?: account.accountLabel?.takeIf { it.isNotBlank() }
                        ?: "Solana Mobile Wallet"
                    Result.success(
                        MwaConnectResult(
                            addressBase58 = pubkeyBase58,
                            authToken = result.authResult.authToken,
                            walletLabel = label
                        )
                    )
                }
                is TransactionResult.NoWalletFound -> {
                    Result.failure(
                        IllegalStateException("No Solana Mobile Wallet (Phantom, Solflare, or Backpack) found on this device.")
                    )
                }
                is TransactionResult.Failure -> {
                    Result.failure(
                        IllegalStateException(
                            SolanaSecretsConfig.redactSecretsFromMessage(result.e.message)
                                .ifBlank { "Wallet connection was cancelled." }
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    SolanaSecretsConfig.redactSecretsFromMessage(e.message)
                        .ifBlank { "Unable to connect external Solana wallet." }
                )
            )
        }
    }

    suspend fun signAndSendTransaction(
        sender: ActivityResultSender,
        serializedTransactionBytes: ByteArray,
        savedAuthToken: String? = null
    ): Result<MwaSignAndSendResult> {
        return try {
            // Restore persisted session token so the wallet app recognizes our existing authorization across restarts.
            val cleanToken = savedAuthToken?.takeIf { it.isNotBlank() }
            if (cleanToken != null) {
                adapter.authToken = cleanToken
            }
            val result = adapter.transact(sender) {
                signAndSendTransactions(arrayOf(serializedTransactionBytes))
            }
            when (result) {
                is TransactionResult.Success -> {
                    val sigBytes = result.payload.signatures.firstOrNull()
                        ?: return Result.failure(IllegalStateException("Wallet did not return a transaction signature."))
                    val rawToken: String? = result.authResult.authToken
                    Result.success(
                        MwaSignAndSendResult(
                            signatureBase58 = Base58.encode(sigBytes),
                            refreshedAuthToken = rawToken?.takeIf { it.isNotBlank() }
                        )
                    )
                }
                is TransactionResult.NoWalletFound -> {
                    Result.failure(
                        IllegalStateException("No Solana Mobile Wallet app found to sign this transaction.")
                    )
                }
                is TransactionResult.Failure -> {
                    Result.failure(
                        IllegalStateException(
                            SolanaSecretsConfig.redactSecretsFromMessage(result.e.message)
                                .ifBlank { "Transaction signing cancelled in wallet app." }
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    SolanaSecretsConfig.redactSecretsFromMessage(e.message)
                        .ifBlank { "Solana wallet signing failed." }
                )
            )
        }
    }
}
