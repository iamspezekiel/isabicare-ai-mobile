package com.example.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okio.ByteString.Companion.toByteString
import org.json.JSONArray
import org.json.JSONObject
import org.sol4k.Base58
import org.sol4k.Keypair
import org.sol4k.PublicKey
import org.sol4k.TransactionMessage
import org.sol4k.VersionedTransaction
import org.sol4k.instruction.CreateAssociatedTokenAccountInstruction
import org.sol4k.instruction.Instruction
import org.sol4k.instruction.SplTransferInstruction
import org.sol4k.instruction.TransferInstruction
import java.util.Locale

data class SolanaLiveBalances(
    val address: String,
    val solBalance: Double,
    val usdcBalance: Double,
    val solUsdPrice: Double?,
    val recentSignatures: List<SolanaOnChainTxSummary>,
    val usdcTokenAccounts: List<String> = emptyList()
)

data class SolanaOnChainTxSummary(
    val signature: String,
    val blockTimeSec: Long?,
    val succeeded: Boolean
)

data class SolanaParsedTransfer(
    val signature: String,
    val blockTimeSec: Long?,
    val txType: String,
    val currency: String,
    val amount: Double,
    val counterparty: String
)

data class GeneratedSolanaKeypair(
    val publicKeyBase58: String,
    val secretKeyBase58: String
)

/**
 * Live Solana Mainnet-Beta JSON-RPC + transaction builder backed by `org.sol4k`
 * and [SolanaSecretsConfig.solanaRpcUrl].
 */
class SolanaMainnetRpcClient {

    private val client = SolanaSecretsConfig.secureHttpClient
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private fun requireRpcUrl(): String {
        val url = SolanaSecretsConfig.solanaRpcUrl
        require(SolanaSecretsConfig.isValidRpcUrl(url)) {
            "SOLANA_RPC_URL is not configured. Add your Solana Mainnet RPC URL in AI Studio Secrets."
        }
        return url
    }

    fun isValidSolanaAddress(address: String): Boolean = Companion.isValidSolanaAddress(address)

    fun generateNewKeypair(): GeneratedSolanaKeypair {
        val kp = Keypair.generate()
        return GeneratedSolanaKeypair(
            publicKeyBase58 = kp.publicKey.toBase58(),
            secretKeyBase58 = Base58.encode(kp.secret)
        )
    }

    fun importKeypair(rawSecret: String): Result<GeneratedSolanaKeypair> {
        val trimmed = rawSecret.trim()
        return try {
            val secretBytes: ByteArray = if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
                val arr = JSONArray(trimmed)
                ByteArray(arr.length()) { idx -> (arr.getInt(idx) and 0xFF).toByte() }
            } else {
                Base58.decode(trimmed)
            }
            require(secretBytes.size == 64 || secretBytes.size == 32) {
                "Private key must be a 64-byte Base58 string or JSON byte array."
            }
            val kp = try {
                Keypair.fromSecretKey(secretBytes)
            } finally {
                secretBytes.fill(0)
            }
            Result.success(
                GeneratedSolanaKeypair(
                    publicKeyBase58 = kp.publicKey.toBase58(),
                    secretKeyBase58 = Base58.encode(kp.secret)
                )
            )
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException(e.message ?: "Invalid Solana secret key format."))
        }
    }

    suspend fun fetchLiveBalances(ownerAddress: String): Result<SolanaLiveBalances> = withContext(Dispatchers.IO) {
        if (!isValidSolanaAddress(ownerAddress)) {
            return@withContext Result.failure(IllegalArgumentException("Invalid Solana address."))
        }
        try {
            val rpcUrl = requireRpcUrl()
            val lamports = queryLamportsBalance(rpcUrl, ownerAddress)
            val usdcAccountsInfo = querySplTokenAccountsInfo(rpcUrl, ownerAddress, SolanaSecretsConfig.USDC_MAINNET_MINT)
            val recentTxs = queryMergedRecentSignatures(
                rpcUrl = rpcUrl,
                ownerAddress = ownerAddress,
                extraTokenAccounts = usdcAccountsInfo.tokenAccountPubkeys,
                limitPerAccount = 15
            )
            val solPrice = fetchSolUsdPriceOrNull()

            Result.success(
                SolanaLiveBalances(
                    address = ownerAddress,
                    solBalance = SolanaSecretsConfig.lamportsToSol(lamports),
                    usdcBalance = SolanaSecretsConfig.microUnitsToUsdc(usdcAccountsInfo.totalMicroAmount),
                    solUsdPrice = solPrice,
                    recentSignatures = recentTxs,
                    usdcTokenAccounts = usdcAccountsInfo.tokenAccountPubkeys
                )
            )
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    SolanaSecretsConfig.redactSecretsFromMessage(e.message)
                        .ifBlank { "Unable to fetch Solana Mainnet balance." }
                )
            )
        }
    }

    /**
     * Fetches full parsed SOL/USDC transfers for a set of unseen on-chain transaction signatures
     * via `getTransaction` (with `maxSupportedTransactionVersion = 0` for v0 & legacy txs).
     */
    suspend fun fetchParsedTransfers(
        ownerAddress: String,
        signatures: List<SolanaOnChainTxSummary>,
        usdcTokenAccounts: Set<String> = emptySet(),
        maxToInspect: Int = 12
    ): List<SolanaParsedTransfer> = withContext(Dispatchers.IO) {
        if (!isValidSolanaAddress(ownerAddress) || signatures.isEmpty()) return@withContext emptyList()
        val rpcUrl = runCatching { requireRpcUrl() }.getOrNull() ?: return@withContext emptyList()
        val results = mutableListOf<SolanaParsedTransfer>()

        for (summary in signatures.filter { it.succeeded }.take(maxToInspect)) {
            try {
                val txResult = queryParsedTransaction(rpcUrl, summary.signature) ?: continue
                val parsed = parseSolanaTransferFromRpcResult(
                    resultJson = txResult.toString(),
                    signature = summary.signature,
                    fallbackBlockTimeSec = summary.blockTimeSec,
                    ownerAddress = ownerAddress,
                    usdcTokenAccounts = usdcTokenAccounts
                )
                if (parsed != null) {
                    results.add(parsed)
                }
            } catch (e: Exception) {
                // Stop inspecting further signatures if the RPC rate-limits us (HTTP 429)
                if (e.message?.contains("429") == true) break
            }
        }
        results
    }

    /**
     * Builds an unsigned wire-format Solana transaction (`0x01` + 64-byte zero signature slot
     * + serialized message) for SOL or USDC transfer, suitable for Mobile Wallet Adapter
     * `signAndSendTransactions`.
     */
    suspend fun buildUnsignedTransferTransaction(
        senderAddress: String,
        recipientAddress: String,
        currency: String,
        amount: Double
    ): Result<ByteArray> = withContext(Dispatchers.IO) {
        try {
            val rpcUrl = requireRpcUrl()
            val message = buildTransferMessage(rpcUrl, senderAddress, recipientAddress, currency, amount)
            Result.success(serializeUnsignedSingleSignerTransaction(message))
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    SolanaSecretsConfig.redactSecretsFromMessage(e.message)
                        .ifBlank { "Failed to prepare Solana Mainnet transaction." }
                )
            )
        }
    }

    /**
     * Builds, signs locally with an encrypted Ed25519 keypair, and broadcasts a live SOL or USDC
     * transfer to Solana Mainnet-Beta. Returns the Mainnet Base58 transaction signature.
     */
    suspend fun signAndBroadcastTransfer(
        secretKeyBase58: String,
        recipientAddress: String,
        currency: String,
        amount: Double
    ): Result<String> = withContext(Dispatchers.IO) {
        val secretBytes = runCatching { Base58.decode(secretKeyBase58.trim()) }.getOrNull()
            ?: return@withContext Result.failure(IllegalArgumentException("Stored Solana signing key is invalid."))
        try {
            val rpcUrl = requireRpcUrl()
            val senderKeypair = Keypair.fromSecretKey(secretBytes)
            val message = buildTransferMessage(
                rpcUrl = rpcUrl,
                senderAddress = senderKeypair.publicKey.toBase58(),
                recipientAddress = recipientAddress.trim(),
                currency = currency,
                amount = amount
            )
            val tx = VersionedTransaction(message)
            tx.sign(senderKeypair)
            val signature = broadcastSignedTransaction(rpcUrl, tx.serialize())
            awaitTransactionConfirmation(rpcUrl, signature, maxWaitMs = 8_000L)
            Result.success(signature)
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    SolanaSecretsConfig.redactSecretsFromMessage(e.message)
                        .ifBlank { "Solana Mainnet broadcast failed." }
                )
            )
        } finally {
            secretBytes.fill(0)
        }
    }

    /**
     * Polls Solana RPC briefly until [signature] reaches `confirmed`/`finalized` or fails on-chain.
     * Non-fatal on timeout so already-broadcast transactions are never reported as failed.
     */
    suspend fun waitForConfirmation(signature: String, maxWaitMs: Long = 8_000L): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val rpcUrl = requireRpcUrl()
                awaitTransactionConfirmation(rpcUrl, signature.trim(), maxWaitMs)
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(
                    IllegalStateException(
                        SolanaSecretsConfig.redactSecretsFromMessage(e.message)
                            .ifBlank { "Solana transaction failed on-chain." }
                    )
                )
            }
        }

    private fun buildTransferMessage(
        rpcUrl: String,
        senderAddress: String,
        recipientAddress: String,
        currency: String,
        amount: Double
    ): TransactionMessage {
        val cleanSender = senderAddress.trim()
        val cleanRecipient = recipientAddress.trim()
        require(isValidSolanaAddress(cleanSender)) { "Invalid sender Solana address." }
        require(isValidSolanaAddress(cleanRecipient)) { "Enter a valid recipient Solana address." }
        require(cleanSender != cleanRecipient) { "Sender and recipient Solana addresses cannot be the same." }
        require(amount.isFinite() && amount > 0.0) { "Enter a valid transfer amount greater than 0." }

        val senderPubkey = PublicKey(cleanSender)
        val recipientPubkey = PublicKey(cleanRecipient)
        val blockhash = queryLatestBlockhash(rpcUrl)

        val instructions: List<Instruction> = when (currency.uppercase(Locale.US)) {
            "SOL" -> {
                val lamports = SolanaSecretsConfig.solToLamports(amount)
                val balanceLamports = queryLamportsBalance(rpcUrl, cleanSender)
                val recipientLamports = queryLamportsBalance(rpcUrl, cleanRecipient)
                validateSolTransferBalances(
                    senderBalanceLamports = balanceLamports,
                    sendLamports = lamports,
                    recipientCurrentLamports = recipientLamports
                )
                listOf(
                    TransferInstruction(
                        senderPubkey,
                        recipientPubkey,
                        lamports
                    )
                )
            }
            "USDC" -> {
                val microAmount = SolanaSecretsConfig.usdcToMicroUnits(amount)
                val usdcMint = PublicKey(SolanaSecretsConfig.USDC_MAINNET_MINT)
                val tokenAccountsInfo = querySplTokenAccountsInfo(rpcUrl, cleanSender, SolanaSecretsConfig.USDC_MAINNET_MINT)
                require(tokenAccountsInfo.totalMicroAmount >= microAmount) {
                    "Insufficient Mainnet USDC balance."
                }
                val fundedAccountPubkey = tokenAccountsInfo.accounts
                    .filter { (_, bal) -> bal >= microAmount }
                    .maxByOrNull { (_, bal) -> bal }
                    ?.first
                if (fundedAccountPubkey == null) {
                    val largestSingleUsdc = tokenAccountsInfo.accounts
                        .maxOfOrNull { (_, bal) -> bal }
                        ?.let { SolanaSecretsConfig.microUnitsToUsdc(it) }
                        ?: 0.0
                    throw IllegalArgumentException(
                        "Your USDC balance is split across multiple Solana token accounts. Max single transfer from one account is ${"%.2f".format(Locale.US, largestSingleUsdc)} USDC."
                    )
                }
                val senderTokenAccount = PublicKey(fundedAccountPubkey)
                val recipientAta = PublicKey.findProgramDerivedAddress(recipientPubkey, usdcMint).publicKey
                val recipientAtaExists = accountExists(rpcUrl, recipientAta.toBase58())
                val senderSolLamports = queryLamportsBalance(rpcUrl, cleanSender)
                validateUsdcSolGasBalance(
                    senderSolLamports = senderSolLamports,
                    recipientAtaExists = recipientAtaExists
                )

                buildList {
                    if (!recipientAtaExists) {
                        add(
                            CreateAssociatedTokenAccountInstruction(
                                senderPubkey,
                                recipientAta,
                                recipientPubkey,
                                usdcMint
                            )
                        )
                    }
                    add(
                        SplTransferInstruction(
                            senderTokenAccount,
                            recipientAta,
                            usdcMint,
                            senderPubkey,
                            microAmount,
                            SolanaSecretsConfig.USDC_DECIMALS
                        )
                    )
                }
            }
            else -> throw IllegalArgumentException("Unsupported Solana asset: $currency")
        }

        return TransactionMessage.newMessage(
            senderPubkey,
            blockhash,
            instructions
        )
    }

    private fun queryLatestBlockhash(rpcUrl: String): String {
        val params = JSONArray().put(JSONObject().put("commitment", "confirmed"))
        val res = postRpc(rpcUrl, "getLatestBlockhash", params)
        val blockhash = res.optJSONObject("result")
            ?.optJSONObject("value")
            ?.optString("blockhash")
            ?.trim()
            .orEmpty()
        require(blockhash.isNotBlank()) { "Solana RPC returned an empty recent blockhash." }
        return blockhash
    }

    private fun broadcastSignedTransaction(rpcUrl: String, signedBytes: ByteArray): String {
        val encodedTx = signedBytes.toByteString().base64()
        val options = JSONObject()
            .put("encoding", "base64")
            .put("skipPreflight", false)
            .put("preflightCommitment", "confirmed")
            .put("maxRetries", 3)
        val params = JSONArray()
            .put(encodedTx)
            .put(options)
        val res = postRpc(rpcUrl, "sendTransaction", params)
        val signature = res.optString("result").trim()
        require(signature.isNotBlank()) { "Solana RPC returned an empty transaction signature." }
        return signature
    }

    private suspend fun awaitTransactionConfirmation(
        rpcUrl: String,
        signature: String,
        maxWaitMs: Long
    ) {
        if (signature.isBlank() || maxWaitMs <= 0L) return
        val deadline = System.currentTimeMillis() + maxWaitMs
        while (System.currentTimeMillis() < deadline) {
            delay(1_200L)
            val status = runCatching { querySignatureStatus(rpcUrl, signature) }.getOrNull() ?: continue
            if (status.errorSummary != null) {
                throw IllegalStateException("Solana transaction failed on-chain: ${status.errorSummary}")
            }
            if (status.confirmationStatus == "confirmed" || status.confirmationStatus == "finalized") {
                return
            }
        }
    }

    private data class SignatureStatusInfo(
        val confirmationStatus: String?,
        val errorSummary: String?
    )

    private fun querySignatureStatus(rpcUrl: String, signature: String): SignatureStatusInfo? {
        val params = JSONArray()
            .put(JSONArray().put(signature))
            .put(JSONObject().put("searchTransactionHistory", true))
        val res = postRpc(rpcUrl, "getSignatureStatuses", params)
        val arr = res.optJSONObject("result")?.optJSONArray("value") ?: return null
        if (arr.length() == 0 || arr.isNull(0)) return null
        val entry = arr.optJSONObject(0) ?: return null
        val err = entry.opt("err")
        val errSummary = if (err != null && err != JSONObject.NULL) {
            SolanaSecretsConfig.redactSecretsFromMessage(err.toString())
        } else {
            null
        }
        val confStatus = entry.optString("confirmationStatus").trim().takeIf { it.isNotBlank() }
        return SignatureStatusInfo(confirmationStatus = confStatus, errorSummary = errSummary)
    }

    private fun postRpc(rpcUrl: String, method: String, params: JSONArray): JSONObject {
        val bodyObj = JSONObject()
            .put("jsonrpc", "2.0")
            .put("id", 1)
            .put("method", method)
            .put("params", params)

        val request = Request.Builder()
            .url(rpcUrl)
            .post(bodyObj.toString().toRequestBody(jsonMediaType))
            .header("Accept", "application/json")
            .header("Content-Type", "application/json")
            .build()

        client.newCall(request).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException(parseRpcErrorMessage(raw, resp.code))
            }
            val parsed = JSONObject(raw)
            if (parsed.has("error") && !parsed.isNull("error")) {
                throw IllegalStateException(parseRpcErrorMessage(raw, resp.code))
            }
            return parsed
        }
    }

    private fun queryLamportsBalance(rpcUrl: String, address: String): Long {
        val params = JSONArray()
            .put(address)
            .put(JSONObject().put("commitment", "confirmed"))
        val res = postRpc(rpcUrl, "getBalance", params)
        return res.optJSONObject("result")?.optLong("value", 0L) ?: 0L
    }

    private data class SplTokenAccountsInfo(
        val totalMicroAmount: Long,
        val tokenAccountPubkeys: List<String>,
        val accounts: List<Pair<String, Long>> = emptyList()
    )

    private fun querySplTokenAccountsInfo(rpcUrl: String, ownerAddress: String, mint: String): SplTokenAccountsInfo {
        val params = JSONArray()
            .put(ownerAddress)
            .put(JSONObject().put("mint", mint))
            .put(JSONObject().put("encoding", "jsonParsed").put("commitment", "confirmed"))
        val res = postRpc(rpcUrl, "getTokenAccountsByOwner", params)
        val accounts = res.optJSONObject("result")?.optJSONArray("value")
            ?: return SplTokenAccountsInfo(0L, emptyList(), emptyList())
        var total = 0L
        val pubkeys = mutableListOf<String>()
        val accountBalances = mutableListOf<Pair<String, Long>>()
        for (i in 0 until accounts.length()) {
            val acc = accounts.optJSONObject(i) ?: continue
            val pubkey = acc.optString("pubkey").trim()
            val amountStr = acc.optJSONObject("account")
                ?.optJSONObject("data")
                ?.optJSONObject("parsed")
                ?.optJSONObject("info")
                ?.optJSONObject("tokenAmount")
                ?.optString("amount")
                ?.trim()
            val accMicro = amountStr?.toLongOrNull() ?: 0L
            total += accMicro
            if (pubkey.isNotBlank()) {
                pubkeys.add(pubkey)
                accountBalances.add(pubkey to accMicro)
            }
        }
        return SplTokenAccountsInfo(
            totalMicroAmount = total,
            tokenAccountPubkeys = pubkeys,
            accounts = accountBalances
        )
    }

    private fun accountExists(rpcUrl: String, address: String): Boolean {
        val params = JSONArray()
            .put(address)
            .put(JSONObject().put("encoding", "base64").put("commitment", "confirmed"))
        val res = postRpc(rpcUrl, "getAccountInfo", params)
        val value = res.optJSONObject("result")?.opt("value")
        return value != null && value != JSONObject.NULL
    }

    private fun queryMergedRecentSignatures(
        rpcUrl: String,
        ownerAddress: String,
        extraTokenAccounts: List<String>,
        limitPerAccount: Int
    ): List<SolanaOnChainTxSummary> {
        val bySig = LinkedHashMap<String, SolanaOnChainTxSummary>()
        queryRecentSignatures(rpcUrl, ownerAddress, limitPerAccount).forEach { summary ->
            bySig[summary.signature] = summary
        }
        // Incoming SPL USDC deposits often reference the user's USDC ATA rather than ownerAddress directly
        extraTokenAccounts.take(2).forEach { tokenAccount ->
            runCatching { queryRecentSignatures(rpcUrl, tokenAccount, limitPerAccount) }
                .getOrNull()
                ?.forEach { summary ->
                    bySig.putIfAbsent(summary.signature, summary)
                }
        }
        return bySig.values
            .sortedByDescending { it.blockTimeSec ?: Long.MAX_VALUE }
            .take(20)
    }

    private fun queryRecentSignatures(rpcUrl: String, address: String, limit: Int): List<SolanaOnChainTxSummary> {
        val params = JSONArray()
            .put(address)
            .put(JSONObject().put("limit", limit).put("commitment", "confirmed"))
        val res = postRpc(rpcUrl, "getSignaturesForAddress", params)
        val arr = res.optJSONArray("result") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val sig = item.optString("signature")
                if (sig.isNotBlank()) {
                    val blockTime = if (item.has("blockTime") && !item.isNull("blockTime")) item.optLong("blockTime") else null
                    val err = item.opt("err")
                    add(
                        SolanaOnChainTxSummary(
                            signature = sig,
                            blockTimeSec = blockTime,
                            succeeded = (err == null || err == JSONObject.NULL)
                        )
                    )
                }
            }
        }
    }

    private fun queryParsedTransaction(rpcUrl: String, signature: String): JSONObject? {
        val params = JSONArray()
            .put(signature)
            .put(
                JSONObject()
                    .put("encoding", "jsonParsed")
                    .put("commitment", "confirmed")
                    .put("maxSupportedTransactionVersion", 0)
            )
        val res = postRpc(rpcUrl, "getTransaction", params)
        return res.optJSONObject("result")
    }

    internal companion object {
        const val BASE_TX_FEE_LAMPORTS = 5_000L
        const val MIN_SOL_RENT_EXEMPT_LAMPORTS = 890_880L
        const val ATA_RENT_EXEMPT_LAMPORTS = 2_039_280L

        private val BASE58_ADDRESS_REGEX = Regex("^[1-9A-HJ-NP-Za-km-z]{32,44}$")

        private val moshi = Moshi.Builder().build()
        private val mapAdapter = moshi.adapter<Map<String, Any?>>(
            Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
        )

        private val KNOWN_PROGRAM_IDS = setOf(
            "11111111111111111111111111111111",
            "TokenkegQfeZyiNwAJbNbGKPFXCWuBvf9Ss623VQ5DA",
            "TokenzQdBNbLqP5VEhdkAS6EPFLC1PHnBqCXEpPxuEb",
            "ATokenGPvbdGVxr1b2hvZbsiqW5xWH25efTNsLJA8knL",
            "ComputeBudget111111111111111111111111111111"
        )

        fun isValidSolanaAddress(address: String): Boolean {
            val trimmed = address.trim()
            if (!BASE58_ADDRESS_REGEX.matches(trimmed)) return false
            return try {
                val decoded = Base58.decode(trimmed)
                decoded.size == 32 && PublicKey(trimmed).toBase58() == trimmed
            } catch (_: Exception) {
                false
            }
        }

        /**
         * Serializes an unsigned single-signer Solana transaction into standard wire format:
         * compact-u16 signature count (`0x01`) + 64 zero bytes placeholder signature + serialized message.
         * Required by Solana Mobile Wallet Adapter wallets (Phantom, Solflare, Backpack, Seed Vault).
         */
        fun serializeUnsignedSingleSignerTransaction(message: TransactionMessage): ByteArray {
            val messageBytes = message.serialize()
            val out = ByteArray(1 + 64 + messageBytes.size)
            out[0] = 1
            System.arraycopy(messageBytes, 0, out, 65, messageBytes.size)
            return out
        }

        fun validateSolTransferBalances(
            senderBalanceLamports: Long,
            sendLamports: Long,
            recipientCurrentLamports: Long
        ) {
            require(sendLamports > 0L) { "Transfer amount must be greater than 0 SOL." }
            require(senderBalanceLamports >= sendLamports + BASE_TX_FEE_LAMPORTS) {
                "Insufficient SOL balance for amount + ~0.000005 SOL network fee."
            }
            val remainingSenderLamports = senderBalanceLamports - sendLamports - BASE_TX_FEE_LAMPORTS
            if (remainingSenderLamports in 1L until MIN_SOL_RENT_EXEMPT_LAMPORTS) {
                val remainingSol = SolanaSecretsConfig.lamportsToSol(remainingSenderLamports)
                throw IllegalArgumentException(
                    "Remaining SOL (${"%.6f".format(Locale.US, remainingSol)} SOL) would fall below Solana's ~0.000891 SOL rent-exempt minimum. Send slightly less or tap Max."
                )
            }
            if (recipientCurrentLamports == 0L && sendLamports < MIN_SOL_RENT_EXEMPT_LAMPORTS) {
                throw IllegalArgumentException(
                    "Recipient wallet is brand new and requires at least 0.000891 SOL for Solana rent exemption."
                )
            }
        }

        fun validateUsdcSolGasBalance(
            senderSolLamports: Long,
            recipientAtaExists: Boolean
        ) {
            val requiredLamports = if (recipientAtaExists) {
                BASE_TX_FEE_LAMPORTS
            } else {
                BASE_TX_FEE_LAMPORTS + ATA_RENT_EXEMPT_LAMPORTS
            }
            if (senderSolLamports < requiredLamports) {
                if (!recipientAtaExists) {
                    throw IllegalArgumentException(
                        "Insufficient SOL for USDC transfer gas. Recipient needs a USDC token account created (~0.00205 SOL fee)."
                    )
                } else {
                    throw IllegalArgumentException(
                        "Insufficient SOL for Solana network fee (~0.000005 SOL required to send USDC)."
                    )
                }
            }
            val remainingLamports = senderSolLamports - requiredLamports
            if (remainingLamports in 1L until MIN_SOL_RENT_EXEMPT_LAMPORTS) {
                throw IllegalArgumentException(
                    "Your wallet needs ~0.001 SOL extra so your remaining SOL stays above Solana's rent-exempt minimum after paying USDC gas."
                )
            }
        }

        fun parseRpcErrorMessage(rawBody: String, httpCode: Int): String {
            val parsed = runCatching { mapAdapter.fromJson(rawBody) }.getOrNull()
            val errorObj = parsed?.get("error") as? Map<*, *>
            val rpcMessage = (errorObj?.get("message") as? String)?.trim().orEmpty()
            val dataObj = errorObj?.get("data") as? Map<*, *>
            val errDetail = dataObj?.get("err")?.toString().orEmpty()
            val logs = (dataObj?.get("logs") as? List<*>)
                ?.mapNotNull { it as? String }
                .orEmpty()
            val combined = buildString {
                append(rpcMessage)
                if (errDetail.isNotBlank()) {
                    append(' ')
                    append(errDetail)
                }
                if (logs.isNotEmpty()) {
                    append(' ')
                    append(logs.joinToString(" | "))
                }
            }

            val friendly = when {
                httpCode == 401 || httpCode == 403 ->
                    "Solana RPC authentication failed (HTTP $httpCode). Verify SOLANA_RPC_URL in AI Studio Secrets."
                httpCode == 429 || combined.contains("too many requests", ignoreCase = true) ->
                    "Solana RPC rate limit reached (HTTP 429). Please wait a moment and try again."
                combined.contains("InsufficientFundsForRent", ignoreCase = true) ||
                    combined.contains("insufficient funds for rent", ignoreCase = true) ->
                    "Insufficient SOL to satisfy Solana account rent (~0.000891 SOL minimum). Keep at least 0.0009 SOL or send at least 0.0009 SOL to a new address."
                combined.contains("insufficient lamports", ignoreCase = true) ->
                    "Insufficient SOL balance to cover this transfer and Solana network fees."
                combined.contains("insufficient funds", ignoreCase = true) ->
                    "Insufficient token balance on Solana Mainnet."
                combined.contains("Blockhash not found", ignoreCase = true) ->
                    "Solana transaction blockhash expired before broadcast. Please retry."
                combined.contains("AccountNotFound", ignoreCase = true) ||
                    combined.contains("Attempt to debit an account", ignoreCase = true) ->
                    "Sender wallet has no SOL on Solana Mainnet to pay network fees."
                else -> {
                    val usefulLog = logs.lastOrNull { line ->
                        line.contains("Error", ignoreCase = true) ||
                            line.contains("failed", ignoreCase = true) ||
                            line.contains("insufficient", ignoreCase = true)
                    }
                    when {
                        rpcMessage.isNotBlank() && usefulLog != null && !rpcMessage.contains(usefulLog) ->
                            "$rpcMessage ($usefulLog)"
                        rpcMessage.isNotBlank() -> rpcMessage
                        httpCode !in 200..299 -> "Solana RPC error HTTP $httpCode"
                        else -> "Solana Mainnet RPC request failed."
                    }
                }
            }
            return SolanaSecretsConfig.redactSecretsFromMessage(friendly)
                .ifBlank { "Solana Mainnet RPC request failed." }
        }

        /**
         * Pure Kotlin parser for Solana `getTransaction` (`jsonParsed`) RPC `result` JSON.
         * Extracts incoming (`crypto_receive`) and outgoing (`crypto_send`) SOL and Mainnet USDC transfers.
         */
        fun parseSolanaTransferFromRpcResult(
            resultJson: String,
            signature: String,
            fallbackBlockTimeSec: Long?,
            ownerAddress: String,
            usdcTokenAccounts: Set<String> = emptySet()
        ): SolanaParsedTransfer? {
            val result = runCatching { mapAdapter.fromJson(resultJson) }.getOrNull() ?: return null
            val meta = result["meta"] as? Map<*, *> ?: return null
            if (meta["err"] != null) return null

            val blockTime = asLongOrNull(result["blockTime"]) ?: fallbackBlockTimeSec

            val txMap = result["transaction"] as? Map<*, *>
            val msgMap = txMap?.get("message") as? Map<*, *>
            val accountKeysList = msgMap?.get("accountKeys") as? List<*>
            val accountKeys = buildList {
                accountKeysList?.forEach { elem ->
                    val pubkey = when (elem) {
                        is Map<*, *> -> (elem["pubkey"] as? String)?.trim().orEmpty()
                        is String -> elem.trim()
                        else -> ""
                    }
                    add(pubkey)
                }
            }

            // 1. Check SPL USDC balance delta first (covers deposits/sends via ATA and swaps)
            val usdcDelta = computeTokenDeltaByOwner(
                preBalances = meta["preTokenBalances"] as? List<*>,
                postBalances = meta["postTokenBalances"] as? List<*>,
                mint = SolanaSecretsConfig.USDC_MAINNET_MINT,
                accountKeys = accountKeys,
                ownerAddress = ownerAddress,
                ownerTokenAccounts = usdcTokenAccounts
            )
            if (usdcDelta.ownerDeltaMicro != 0L) {
                val isReceive = usdcDelta.ownerDeltaMicro > 0L
                val amountUsdc = SolanaSecretsConfig.microUnitsToUsdc(kotlin.math.abs(usdcDelta.ownerDeltaMicro))
                if (amountUsdc > 0.0) {
                    val counterparty = usdcDelta.counterparty
                        ?: accountKeys.firstOrNull { it.isNotBlank() && it != ownerAddress && it !in KNOWN_PROGRAM_IDS }
                        ?: "Solana Mainnet"
                    return SolanaParsedTransfer(
                        signature = signature,
                        blockTimeSec = blockTime,
                        txType = if (isReceive) "crypto_receive" else "crypto_send",
                        currency = "USDC",
                        amount = amountUsdc,
                        counterparty = counterparty
                    )
                }
            }

            // 2. Check native SOL balance delta
            val ownerIdx = accountKeys.indexOf(ownerAddress)
            val preSol = meta["preBalances"] as? List<*>
            val postSol = meta["postBalances"] as? List<*>
            if (ownerIdx >= 0 && preSol != null && postSol != null &&
                ownerIdx < preSol.size && ownerIdx < postSol.size
            ) {
                val preLamports = asLongOrNull(preSol[ownerIdx]) ?: 0L
                val postLamports = asLongOrNull(postSol[ownerIdx]) ?: 0L
                val deltaLamports = postLamports - preLamports
                val feeLamports = asLongOrNull(meta["fee"]) ?: 0L

                if (deltaLamports > 0L) {
                    val amountSol = SolanaSecretsConfig.lamportsToSol(deltaLamports)
                    val sender = findSolCounterparty(
                        accountKeys = accountKeys,
                        preSol = preSol,
                        postSol = postSol,
                        ownerAddress = ownerAddress,
                        lookingForDecrease = true
                    ) ?: "Solana Mainnet"
                    return SolanaParsedTransfer(
                        signature = signature,
                        blockTimeSec = blockTime,
                        txType = "crypto_receive",
                        currency = "SOL",
                        amount = amountSol,
                        counterparty = sender
                    )
                } else if (deltaLamports < 0L) {
                    val absDelta = kotlin.math.abs(deltaLamports)
                    val netSentLamports = if (ownerIdx == 0) absDelta - feeLamports else absDelta
                    if (netSentLamports > 0L) {
                        val amountSol = SolanaSecretsConfig.lamportsToSol(netSentLamports)
                        val recipient = findSolCounterparty(
                            accountKeys = accountKeys,
                            preSol = preSol,
                            postSol = postSol,
                            ownerAddress = ownerAddress,
                            lookingForDecrease = false
                        ) ?: "Solana Mainnet"
                        return SolanaParsedTransfer(
                            signature = signature,
                            blockTimeSec = blockTime,
                            txType = "crypto_send",
                            currency = "SOL",
                            amount = amountSol,
                            counterparty = recipient
                        )
                    }
                }
            }

            return null
        }

        private fun asLongOrNull(value: Any?): Long? = when (value) {
            is Long -> value
            is Int -> value.toLong()
            is Double -> value.toLong()
            is Number -> value.toLong()
            is String -> value.trim().toLongOrNull()
            else -> null
        }

        private data class TokenDeltaResult(
            val ownerDeltaMicro: Long,
            val counterparty: String?
        )

        private fun computeTokenDeltaByOwner(
            preBalances: List<*>?,
            postBalances: List<*>?,
            mint: String,
            accountKeys: List<String>,
            ownerAddress: String,
            ownerTokenAccounts: Set<String>
        ): TokenDeltaResult {
            val preByOwner = mutableMapOf<String, Long>()
            val postByOwner = mutableMapOf<String, Long>()

            fun accumulate(arr: List<*>?, target: MutableMap<String, Long>) {
                if (arr == null) return
                arr.forEach { elem ->
                    val entry = elem as? Map<*, *> ?: return@forEach
                    val entryMint = entry["mint"] as? String
                    if (entryMint != mint) return@forEach
                    val rawOwner = (entry["owner"] as? String)?.trim().orEmpty()
                    val accountIdx = asLongOrNull(entry["accountIndex"])?.toInt() ?: -1
                    val accountPubkey = accountKeys.getOrNull(accountIdx).orEmpty()
                    val resolvedOwner = when {
                        rawOwner.isNotBlank() -> rawOwner
                        accountPubkey.isNotBlank() && accountPubkey in ownerTokenAccounts -> ownerAddress
                        accountPubkey.isNotBlank() -> accountPubkey
                        else -> return@forEach
                    }
                    val uiTokenAmount = entry["uiTokenAmount"] as? Map<*, *>
                    val amountMicro = asLongOrNull(uiTokenAmount?.get("amount")) ?: 0L
                    target[resolvedOwner] = (target[resolvedOwner] ?: 0L) + amountMicro
                }
            }

            accumulate(preBalances, preByOwner)
            accumulate(postBalances, postByOwner)

            val allOwners = preByOwner.keys + postByOwner.keys
            val ownerDelta = (postByOwner[ownerAddress] ?: 0L) - (preByOwner[ownerAddress] ?: 0L)
            val counterparty = if (ownerDelta != 0L) {
                allOwners
                    .filter { it != ownerAddress && it.isNotBlank() }
                    .map { other -> other to ((postByOwner[other] ?: 0L) - (preByOwner[other] ?: 0L)) }
                    .filter { (_, d) -> if (ownerDelta > 0L) d < 0L else d > 0L }
                    .maxByOrNull { (_, d) -> kotlin.math.abs(d) }
                    ?.first
            } else {
                null
            }
            return TokenDeltaResult(ownerDeltaMicro = ownerDelta, counterparty = counterparty)
        }

        private fun findSolCounterparty(
            accountKeys: List<String>,
            preSol: List<*>,
            postSol: List<*>,
            ownerAddress: String,
            lookingForDecrease: Boolean
        ): String? {
            var bestKey: String? = null
            var bestMagnitude = 0L
            val count = minOf(accountKeys.size, preSol.size, postSol.size)
            for (i in 0 until count) {
                val key = accountKeys[i]
                if (key.isBlank() || key == ownerAddress || key in KNOWN_PROGRAM_IDS) continue
                val preVal = asLongOrNull(preSol[i]) ?: 0L
                val postVal = asLongOrNull(postSol[i]) ?: 0L
                val delta = postVal - preVal
                val matches = if (lookingForDecrease) delta < 0L else delta > 0L
                val mag = kotlin.math.abs(delta)
                if (matches && mag > bestMagnitude) {
                    bestMagnitude = mag
                    bestKey = key
                }
            }
            return bestKey
        }
    }

    private fun fetchSolUsdPriceOrNull(): Double? {
        return try {
            val req = Request.Builder()
                .url("https://api.jup.ag/price/v2?ids=${SolanaSecretsConfig.SOL_WRAPPED_MINT}")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val raw = resp.body?.string().orEmpty()
                val priceStr = JSONObject(raw)
                    .optJSONObject("data")
                    ?.optJSONObject(SolanaSecretsConfig.SOL_WRAPPED_MINT)
                    ?.optString("price")
                priceStr?.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
            }
        } catch (_: Exception) {
            null
        }
    }
}
