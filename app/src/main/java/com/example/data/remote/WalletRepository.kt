package com.example.data.remote

import com.example.data.local.CryptoWalletConnection
import com.example.data.local.CryptoWalletProvider
import com.example.data.local.PendingWithdrawalMeta
import com.example.data.local.PreferencesManager
import com.example.data.local.VirtualAccountMeta
import com.example.domain.model.BankInfo
import com.example.domain.model.WalletAccount
import com.example.domain.model.WalletTransaction
import com.example.util.InputSanitizers
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.util.Locale
import kotlin.math.roundToLong
import kotlin.random.Random

class WalletRepository(
    private val db: FirebaseFirestore,
    private val prefs: PreferencesManager,
    private val auth: FirebaseAuth = Firebase.auth,
    private val solanaRpcClient: SolanaMainnetRpcClient = SolanaMainnetRpcClient(),
    private val flutterwaveClient: FlutterwaveClient = FlutterwaveClient()
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in with Google.")

    fun observeWallet(userId: String): Flow<WalletAccount?> {
        val docRef = db.collection("wallets").document(userId)
        return docRef.snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(WalletAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(firestoreError ?: error, OperationType.GET, docRef.path)
                }
                throw error
            }
    }

    fun observeTransactions(userId: String): Flow<List<WalletTransaction>> {
        val query = db.collection("wallet_transactions").whereEqualTo("userId", userId)
        return query.snapshots()
            .map { snapshot ->
                snapshot.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, "wallet_transactions")
                }
                throw error
            }
    }

    suspend fun ensureWalletExists(userId: String, fullName: String?, email: String?): Result<Unit> {
        val path = "wallets/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("wallets").document(userId)
            val existing = docRef.get().await()
            val safeName = fullName?.trim()?.ifBlank { null } ?: "IsabiCare Member"
            val handleBase = (email?.substringBefore("@") ?: safeName.lowercase().replace(" ", ""))
                .replace(Regex("[^a-zA-Z0-9_]"), "")
                .lowercase(Locale.US)
                .take(18)
                .ifBlank { "member" }
            var walletHandle: String
            if (!existing.exists()) {
                val candidateKey = "handle_$handleBase"
                val existingHandle = runCatching {
                    db.collection("wallet_handles").document(candidateKey).get().await()
                }.getOrNull()
                val finalHandleBase = if (existingHandle != null && existingHandle.exists() && existingHandle.getString("userId") != uid) {
                    "${handleBase.take(13)}_${uid.take(4).lowercase(Locale.US)}"
                } else {
                    handleBase
                }
                walletHandle = "@$finalHandleBase"
                val connectedSol = prefs.getConnectedSolanaAddress(userId)
                    ?.takeIf { solanaRpcClient.isValidSolanaAddress(it) }
                    .orEmpty()
                val payload = mapOf(
                    "userId" to uid,
                    "ngnBalanceKobo" to 0L,
                    "totalInKobo" to 0L,
                    "totalOutKobo" to 0L,
                    "pinConfigured" to false,
                    "pinHash" to "",
                    "virtualAccountBank" to "",
                    "virtualAccountNumber" to "",
                    "virtualAccountName" to "",
                    "handle" to walletHandle,
                    "solanaAddress" to connectedSol,
                    "solBalance" to 0.0,
                    "usdcBalance" to 0.0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                walletHandle = existing.getString("handle")?.trim()?.takeIf { it.length >= 2 } ?: "@$handleBase"
            }
            registerWalletDirectoryEntries(
                uid = uid,
                handle = walletHandle,
                displayName = safeName,
                email = email
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun registerWalletDirectoryEntries(
        uid: String,
        handle: String,
        displayName: String,
        email: String?
    ) {
        val cleanHandle = handle.trim().let { if (it.startsWith("@")) it else "@$it" }.take(40)
        val cleanName = displayName.trim().ifBlank { "IsabiCare Member" }.take(120)
        val keys = mutableListOf<String>()
        normalizeHandleKey(cleanHandle)?.let { keys.add(it) }
        email?.trim()?.takeIf { it.contains("@") && it.contains(".") }?.let {
            keys.add(emailLookupKey(it))
        }
        for (docKey in keys) {
            runCatching {
                val ref = db.collection("wallet_handles").document(docKey)
                val snap = ref.get().await()
                if (!snap.exists()) {
                    ref.set(
                        mapOf(
                            "userId" to uid,
                            "handle" to cleanHandle,
                            "displayName" to cleanName,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else if (snap.getString("userId") == uid) {
                    ref.update(
                        mapOf(
                            "handle" to cleanHandle,
                            "displayName" to cleanName,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
        }
    }

    suspend fun setWalletPin(userId: String, pin: String): Result<Unit> {
        val path = "wallets/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(InputSanitizers.isValidPin(pin)) { "PIN must be 4 digits." }
            db.collection("wallets").document(userId).update(
                mapOf(
                    "pinConfigured" to true,
                    "pinHash" to hashPin(userId, pin),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            prefs.recordWalletUnlockActivity(userId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun changeWalletPin(userId: String, currentPin: String, newPin: String, expectedHash: String): Result<Unit> {
        if (hashPin(userId, currentPin) != expectedHash) {
            return Result.failure(IllegalArgumentException("Current PIN is incorrect."))
        }
        return setWalletPin(userId, newPin)
    }

    fun verifyPin(userId: String, enteredPin: String, expectedHash: String): Boolean {
        val valid = hashPin(userId, enteredPin) == expectedHash
        if (valid) {
            prefs.recordWalletUnlockActivity(userId)
        }
        return valid
    }

    suspend fun startFlutterwaveCheckout(
        userId: String,
        amountNgn: Double,
        email: String?,
        fullName: String?,
        phone: String? = null
    ): Result<FlutterwaveCheckoutSession> {
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val txRef = "FLW-ISABI-${System.currentTimeMillis()}-${Random.nextInt(1000, 9999)}"
            flutterwaveClient.initializeStandardCheckout(
                amountNgn = amountNgn,
                email = email.orEmpty(),
                fullName = fullName.orEmpty(),
                phone = phone,
                txRef = txRef
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    FlutterwaveConfig.redactSecretsFromMessage(e.message)
                        .ifBlank { "Unable to initialize Flutterwave checkout." }
                )
            )
        }
    }

    suspend fun verifyAndCreditFlutterwaveDeposit(
        userId: String,
        transactionId: String?,
        txRef: String?
    ): Result<FlutterwaveVerifiedTransaction> {
        val path = "wallets/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)

            val verifyRes = flutterwaveClient.verifyTransaction(transactionId = transactionId, txRef = txRef)
            if (verifyRes.isFailure) {
                return Result.failure(verifyRes.exceptionOrNull()!!)
            }
            val verified = verifyRes.getOrThrow()
            val amountKobo = InputSanitizers.ngnToKobo(verified.amountNgn)
            require(amountKobo in 10_000L..MAX_KOBO_VALUE) {
                "Verified deposit amount is outside allowed NGN limits."
            }
            val safeRef = FlutterwaveConfig.sanitizeTxRef(verified.txRef)
                ?: throw IllegalArgumentException("Invalid Flutterwave transaction reference.")
            if (isDonationReference(safeRef)) {
                return Result.failure(
                    IllegalArgumentException("Donation payments cannot be credited to your wallet.")
                )
            }

            // Fast-path duplicate check before running the atomic Firestore transaction
            val existingTxs = db.collection("wallet_transactions")
                .whereEqualTo("userId", uid)
                .get()
                .await()
            val alreadyCredited = existingTxs.documents.any { doc ->
                doc.getString("reference").equals(safeRef, ignoreCase = true)
            }
            if (alreadyCredited) {
                return Result.failure(
                    IllegalStateException("This Flutterwave payment ($safeRef) has already been credited to your wallet.")
                )
            }

            val normalizedNgn = amountKobo / 100.0
            val deterministicTxId = "flw_${deterministicTxKey(uid, safeRef)}"
            val channelLabel = "Flutterwave (${verified.paymentType.replace('_', ' ').replaceFirstChar { it.uppercase() }})"
            val walletRef = db.collection("wallets").document(userId)
            val txDocRef = db.collection("wallet_transactions").document(deterministicTxId)
            val currentVaMeta = prefs.getVirtualAccountMeta(userId)
            val shouldResetDynamicAccount = currentVaMeta != null && !currentVaMeta.isPermanent

            db.runTransaction { tx ->
                // Atomic idempotency guard inside the Firestore transaction prevents double-credit races
                val existingTxSnap = tx.get(txDocRef)
                if (existingTxSnap.exists()) {
                    throw IllegalStateException("This Flutterwave payment ($safeRef) has already been credited to your wallet.")
                }
                val snap = tx.get(walletRef)
                check(snap.exists()) { "Wallet not initialized yet. Please try again." }
                val currentBalance = snap.getLong("ngnBalanceKobo") ?: 0L
                val currentIn = snap.getLong("totalInKobo") ?: 0L
                val newBalance = currentBalance + amountKobo
                val newIn = currentIn + amountKobo
                require(newBalance <= MAX_KOBO_VALUE && newIn <= MAX_KOBO_VALUE) {
                    "Maximum NGN wallet limit exceeded."
                }
                val walletUpdates = mutableMapOf<String, Any>(
                    "ngnBalanceKobo" to newBalance,
                    "totalInKobo" to newIn,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (shouldResetDynamicAccount) {
                    walletUpdates["virtualAccountBank"] = ""
                    walletUpdates["virtualAccountNumber"] = ""
                    walletUpdates["virtualAccountName"] = ""
                }
                tx.update(walletRef, walletUpdates)
                tx.set(
                    txDocRef,
                    mapOf(
                        "userId" to uid,
                        "txType" to "deposit",
                        "currency" to "NGN",
                        "amountMinor" to amountKobo,
                        "displayAmount" to normalizedNgn,
                        "description" to "Wallet Deposit — $channelLabel".take(240),
                        "counterparty" to channelLabel.take(160),
                        "reference" to safeRef,
                        "status" to "completed",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            if (shouldResetDynamicAccount) {
                prefs.clearVirtualAccountMeta(userId)
            }
            prefs.recordWalletUnlockActivity(userId)
            Result.success(verified)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(
                IllegalStateException(
                    FlutterwaveConfig.redactSecretsFromMessage(e.message)
                        .ifBlank { "Unable to verify and credit Flutterwave deposit." }
                )
            )
        }
    }

    fun getVirtualAccountMeta(userId: String): VirtualAccountMeta? {
        val meta = prefs.getVirtualAccountMeta(userId) ?: return null
        if (!meta.isPermanent && meta.expiresAtMs <= 0L) {
            val computed = FlutterwaveConfig.parseVirtualAccountExpiryMs(meta.expiryDate)
            val updated = meta.copy(expiresAtMs = computed)
            prefs.saveVirtualAccountMeta(userId, updated)
            return updated
        }
        return meta
    }

    suspend fun expireDynamicVirtualAccount(userId: String): Result<Unit> {
        val path = "wallets/$userId"
        prefs.clearVirtualAccountMeta(userId)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("wallets").document(userId).update(
                mapOf(
                    "virtualAccountBank" to "",
                    "virtualAccountNumber" to "",
                    "virtualAccountName" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(
                IllegalStateException(
                    FlutterwaveConfig.redactSecretsFromMessage(e.message)
                        .ifBlank { "Unable to clear expired virtual account." }
                )
            )
        }
    }

    suspend fun provisionFlutterwaveVirtualAccount(
        userId: String,
        email: String?,
        firstName: String,
        lastName: String,
        phoneNumber: String,
        isPermanent: Boolean,
        bvn: String?,
        amountNgn: Double?
    ): Result<FlutterwaveVirtualAccount> {
        val path = "wallets/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val txRef = "FLW-VA-${System.currentTimeMillis()}-${Random.nextInt(1000, 9999)}"
            val res = flutterwaveClient.createVirtualAccount(
                email = email.orEmpty(),
                firstName = firstName,
                lastName = lastName,
                phoneNumber = phoneNumber,
                isPermanent = isPermanent,
                bvn = bvn,
                amountNgn = amountNgn,
                txRef = txRef
            )
            if (res.isFailure) return res
            val va = res.getOrThrow()
            db.collection("wallets").document(userId).update(
                mapOf(
                    "virtualAccountBank" to va.bankName.take(80),
                    "virtualAccountNumber" to va.accountNumber.take(20),
                    "virtualAccountName" to va.accountName.take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val expiresAtMs = if (va.isPermanent) {
                0L
            } else {
                FlutterwaveConfig.parseVirtualAccountExpiryMs(va.expiryDate)
            }
            prefs.saveVirtualAccountMeta(
                userId,
                VirtualAccountMeta(
                    orderRef = va.orderRef.ifBlank { txRef },
                    flwRef = va.flwRef,
                    isPermanent = va.isPermanent,
                    expectedAmountNgn = va.expectedAmountNgn,
                    expiryDate = va.expiryDate,
                    expiresAtMs = expiresAtMs
                )
            )
            prefs.recordWalletUnlockActivity(userId)
            Result.success(va)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(
                IllegalStateException(
                    FlutterwaveConfig.redactSecretsFromMessage(e.message)
                        .ifBlank { "Unable to create Flutterwave virtual account." }
                )
            )
        }
    }

    suspend fun syncIncomingVirtualAccountDeposits(
        userId: String,
        email: String?
    ): Result<VirtualAccountSyncResult> {
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val customerEmail = email?.trim().orEmpty()
            if (!customerEmail.contains("@")) {
                return Result.failure(IllegalStateException("Account email is missing for transfer sync."))
            }

            val listRes = flutterwaveClient.fetchSuccessfulNgnTransactionsForEmail(customerEmail)
            if (listRes.isFailure) return Result.failure(listRes.exceptionOrNull()!!)
            val candidates = listRes.getOrThrow().take(20)
            if (candidates.isEmpty()) {
                return Result.success(VirtualAccountSyncResult(creditedCount = 0, totalCreditedNgn = 0.0))
            }

            val existingTxs = db.collection("wallet_transactions")
                .whereEqualTo("userId", uid)
                .get()
                .await()
            val knownRefs = existingTxs.documents
                .mapNotNull { it.getString("reference")?.trim()?.lowercase() }
                .toHashSet()

            var creditedCount = 0
            var totalCreditedNgn = 0.0
            for (candidate in candidates) {
                if (isDonationReference(candidate.txRef)) continue
                val refKey = candidate.txRef.trim().lowercase()
                if (refKey in knownRefs) continue
                val creditRes = verifyAndCreditFlutterwaveDeposit(
                    userId = userId,
                    transactionId = candidate.transactionId,
                    txRef = candidate.txRef
                )
                if (creditRes.isSuccess) {
                    val verified = creditRes.getOrThrow()
                    knownRefs.add(verified.txRef.trim().lowercase())
                    creditedCount += 1
                    totalCreditedNgn += verified.amountNgn
                }
            }
            Result.success(VirtualAccountSyncResult(creditedCount = creditedCount, totalCreditedNgn = totalCreditedNgn))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    FlutterwaveConfig.redactSecretsFromMessage(e.message)
                        .ifBlank { "Unable to sync incoming Flutterwave transfers." }
                )
            )
        }
    }

    suspend fun fetchFlutterwaveNigerianBanks(): Result<List<BankInfo>> =
        flutterwaveClient.fetchNigerianBanks()

    suspend fun resolveNigerianBankAccount(
        accountNumber: String,
        bankCode: String
    ): Result<FlutterwaveAccountResolution> =
        flutterwaveClient.resolveBankAccount(accountNumber = accountNumber, bankCode = bankCode)

    suspend fun withdrawToBank(
        userId: String,
        bankCode: String,
        bankName: String,
        accountNumber: String,
        amountNgn: Double,
        resolvedAccountName: String? = null
    ): Result<FlutterwaveTransferReceipt> {
        val path = "wallets/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val amountKobo = InputSanitizers.ngnToKobo(amountNgn)
            require(amountKobo in 10_000L..MAX_KOBO_VALUE) { "Minimum withdrawal is ₦100." }
            require(bankCode.isNotBlank()) { "Select a valid Nigerian bank." }
            require(accountNumber.length == 10 && accountNumber.all { it.isDigit() }) {
                "Enter a valid 10-digit NUBAN account."
            }

            val normalizedNgn = amountKobo / 100.0
            val transferRef = "FLW-WD-${System.currentTimeMillis()}-${Random.nextInt(100, 999)}"
            val txId = "wd_${deterministicTxKey(uid, transferRef)}"
            val walletRef = db.collection("wallets").document(userId)
            val txDocRef = db.collection("wallet_transactions").document(txId)
            val cleanAccountName = resolvedAccountName?.trim()?.takeIf { it.isNotBlank() }
            val resolvedPrefix = cleanAccountName?.let { "$it · " }.orEmpty()

            // Step 1: Atomically debit wallet and record pending withdrawal BEFORE calling Flutterwave payout API
            db.runTransaction { tx ->
                val snap = tx.get(walletRef)
                check(snap.exists()) { "Wallet not initialized yet." }
                val existingTx = tx.get(txDocRef)
                check(!existingTx.exists()) { "Duplicate withdrawal reference." }
                val currentBalance = snap.getLong("ngnBalanceKobo") ?: 0L
                val currentOut = snap.getLong("totalOutKobo") ?: 0L
                require(currentBalance >= amountKobo) { "Insufficient NGN balance." }
                val newBalance = currentBalance - amountKobo
                val newOut = currentOut + amountKobo
                require(newOut <= MAX_KOBO_VALUE) { "Maximum outbound volume exceeded." }

                tx.update(
                    walletRef,
                    mapOf(
                        "ngnBalanceKobo" to newBalance,
                        "totalOutKobo" to newOut,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    txDocRef,
                    mapOf(
                        "userId" to uid,
                        "txType" to "withdraw",
                        "currency" to "NGN",
                        "amountMinor" to amountKobo,
                        "displayAmount" to normalizedNgn,
                        "description" to "Flutterwave Payout to $bankName".take(240),
                        "counterparty" to "${resolvedPrefix}$bankName ••••${accountNumber.takeLast(4)}".take(160),
                        "reference" to transferRef.take(128),
                        "status" to "pending",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            // Step 2: Execute real Flutterwave payout now that funds are safely reserved
            val transferRes = try {
                flutterwaveClient.initiateBankTransfer(
                    bankCode = bankCode,
                    bankName = bankName,
                    accountNumber = accountNumber,
                    amountNgn = normalizedNgn,
                    narration = "IsabiCare Emergency Wallet Withdrawal",
                    reference = transferRef,
                    beneficiaryName = cleanAccountName
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }

            if (transferRes.isFailure) {
                val refunded = refundPendingWithdrawal(userId, txId, amountKobo)
                val baseErr = FlutterwaveConfig.redactSecretsFromMessage(transferRes.exceptionOrNull()?.message)
                    .ifBlank { "Flutterwave payout could not be completed." }
                val finalErr = if (refunded) "$baseErr Your NGN balance was refunded." else baseErr
                return Result.failure(IllegalStateException(finalErr))
            }

            // Step 3: Check immediate transfer settlement/failure since Flutterwave often flips NEW -> FAILED/SUCCESSFUL within 1-2s
            var receipt = transferRes.getOrThrow()
            if (receipt.status == "pending" && receipt.transferId.isNotBlank()) {
                delay(2_000L)
                val statusCheck = runCatching {
                    flutterwaveClient.fetchTransferStatus(receipt.transferId)
                }.getOrNull()?.getOrNull()
                if (statusCheck != null) {
                    when (statusCheck.status) {
                        "failed" -> {
                            val refunded = refundPendingWithdrawal(userId, txId, amountKobo)
                            val reason = statusCheck.completeMessage.ifBlank {
                                "Flutterwave bank payout was rejected."
                            }
                            val finalErr = if (refunded) "$reason Your NGN balance was refunded." else reason
                            return Result.failure(IllegalStateException(finalErr))
                        }
                        "completed" -> {
                            receipt = receipt.copy(
                                status = "completed",
                                completeMessage = statusCheck.completeMessage
                            )
                        }
                    }
                }
            }

            if (receipt.status == "completed") {
                runCatching {
                    txDocRef.update(
                        mapOf(
                            "status" to "completed",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else if (receipt.transferId.isNotBlank()) {
                prefs.addPendingWithdrawal(
                    userId,
                    PendingWithdrawalMeta(
                        txId = txId,
                        transferId = receipt.transferId,
                        reference = receipt.reference.ifBlank { transferRef },
                        amountKobo = amountKobo,
                        bankName = receipt.bankName.ifBlank { bankName }
                    )
                )
            }

            prefs.recordWalletUnlockActivity(userId)
            Result.success(receipt)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(
                IllegalStateException(
                    FlutterwaveConfig.redactSecretsFromMessage(e.message)
                        .ifBlank { "Withdrawal failed." }
                )
            )
        }
    }

    private suspend fun refundPendingWithdrawal(
        userId: String,
        txId: String,
        amountKobo: Long
    ): Boolean {
        val walletRef = db.collection("wallets").document(userId)
        val txDocRef = db.collection("wallet_transactions").document(txId)
        return runCatching {
            db.runTransaction { tx ->
                val walletSnap = tx.get(walletRef)
                val txSnap = tx.get(txDocRef)
                if (walletSnap.exists() && txSnap.exists() && txSnap.getString("status") == "pending") {
                    val currentBalance = walletSnap.getLong("ngnBalanceKobo") ?: 0L
                    val currentOut = walletSnap.getLong("totalOutKobo") ?: 0L
                    tx.update(
                        walletRef,
                        mapOf(
                            "ngnBalanceKobo" to (currentBalance + amountKobo).coerceAtMost(MAX_KOBO_VALUE),
                            "totalOutKobo" to (currentOut - amountKobo).coerceAtLeast(0L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.update(
                        txDocRef,
                        mapOf(
                            "status" to "refunded",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
        }.isSuccess
    }

    suspend fun reconcilePendingWithdrawals(userId: String): Result<PendingWithdrawalSyncResult> {
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val pendingList = prefs.getPendingWithdrawals(userId)
            if (pendingList.isEmpty()) {
                return Result.success(PendingWithdrawalSyncResult())
            }
            var completedCount = 0
            var refundedCount = 0
            var totalRefundedNgn = 0.0
            var lastFailureReason: String? = null

            for (meta in pendingList) {
                val txDocRef = db.collection("wallet_transactions").document(meta.txId)
                val currentTxSnap = runCatching { txDocRef.get().await() }.getOrNull()
                val currentStatus = currentTxSnap?.getString("status")
                if (currentTxSnap == null || !currentTxSnap.exists() || currentStatus != "pending") {
                    prefs.removePendingWithdrawal(userId, meta.txId)
                    continue
                }

                val statusRes = flutterwaveClient.fetchTransferStatus(meta.transferId)
                val remote = statusRes.getOrNull() ?: continue
                when (remote.status) {
                    "completed" -> {
                        val updated = runCatching {
                            txDocRef.update(
                                mapOf(
                                    "status" to "completed",
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }.isSuccess
                        if (updated) {
                            completedCount += 1
                            prefs.removePendingWithdrawal(userId, meta.txId)
                        }
                    }
                    "failed" -> {
                        val refunded = refundPendingWithdrawal(userId, meta.txId, meta.amountKobo)
                        if (refunded) {
                            refundedCount += 1
                            totalRefundedNgn += (meta.amountKobo / 100.0)
                            lastFailureReason = remote.completeMessage.ifBlank { null }
                            prefs.removePendingWithdrawal(userId, meta.txId)
                        }
                    }
                }
            }
            Result.success(
                PendingWithdrawalSyncResult(
                    completedCount = completedCount,
                    refundedCount = refundedCount,
                    totalRefundedNgn = totalRefundedNgn,
                    lastFailureReason = lastFailureReason
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendP2pTransfer(
        userId: String,
        recipient: String,
        amountNgn: Double,
        note: String
    ): Result<String> {
        val path = "wallets/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val amountKobo = InputSanitizers.ngnToKobo(amountNgn)
            require(amountKobo in 5_000L..MAX_KOBO_VALUE) { "Minimum transfer is ₦50." }
            val cleanRecipient = recipient.trim()
            require(cleanRecipient.length >= 3) { "Enter a valid @username or email." }

            val lookupKey = resolveRecipientLookupKey(cleanRecipient)
                ?: throw IllegalArgumentException("Enter a valid @handle or email address.")

            val handleSnap = db.collection("wallet_handles").document(lookupKey).get().await()
            if (!handleSnap.exists()) {
                return Result.failure(
                    IllegalArgumentException(
                        "No IsabiCare wallet found for '$cleanRecipient'. Ask them to open their IsabiCare Wallet first."
                    )
                )
            }
            val recipientUid = handleSnap.getString("userId")?.trim().orEmpty()
            val recipientHandle = handleSnap.getString("handle")?.trim().orEmpty().ifBlank { cleanRecipient }
            val recipientName = handleSnap.getString("displayName")?.trim().orEmpty()
            if (recipientUid.isBlank()) {
                return Result.failure(IllegalArgumentException("Recipient wallet record is incomplete."))
            }
            if (recipientUid == uid) {
                return Result.failure(IllegalArgumentException("You cannot send a P2P transfer to your own wallet."))
            }

            val normalizedNgn = amountKobo / 100.0
            val p2pReference = "P2P-${System.currentTimeMillis()}-${Random.nextInt(100, 999)}"
            val transferId = "p2p_${deterministicTxKey(uid, p2pReference)}"
            val txId = "p2p_out_${deterministicTxKey(uid, p2pReference)}"
            val walletRef = db.collection("wallets").document(userId)
            val txRef = db.collection("wallet_transactions").document(txId)
            val p2pDocRef = db.collection("p2p_transfers").document(transferId)
            val recipientDisplay = if (recipientName.isNotBlank()) "$recipientName ($recipientHandle)" else recipientHandle
            val desc = if (note.isNotBlank()) {
                "Transfer to $recipientHandle — ${note.trim()}"
            } else {
                "Transfer to $recipientDisplay"
            }

            db.runTransaction { tx ->
                val snap = tx.get(walletRef)
                check(snap.exists()) { "Wallet not initialized yet." }
                val currentBalance = snap.getLong("ngnBalanceKobo") ?: 0L
                val currentOut = snap.getLong("totalOutKobo") ?: 0L
                val senderHandle = snap.getString("handle")?.trim().orEmpty().ifBlank { "@member" }
                require(currentBalance >= amountKobo) { "Insufficient NGN balance." }
                val newBalance = currentBalance - amountKobo
                val newOut = currentOut + amountKobo
                require(newOut <= MAX_KOBO_VALUE) { "Maximum outbound volume exceeded." }

                tx.update(
                    walletRef,
                    mapOf(
                        "ngnBalanceKobo" to newBalance,
                        "totalOutKobo" to newOut,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "txType" to "transfer_out",
                        "currency" to "NGN",
                        "amountMinor" to amountKobo,
                        "displayAmount" to normalizedNgn,
                        "description" to desc.take(240),
                        "counterparty" to recipientDisplay.take(160),
                        "reference" to p2pReference,
                        "status" to "completed",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    p2pDocRef,
                    mapOf(
                        "senderUid" to uid,
                        "recipientUid" to recipientUid,
                        "senderHandle" to senderHandle.take(60),
                        "recipientHandle" to recipientHandle.take(60),
                        "amountKobo" to amountKobo,
                        "note" to note.trim().take(120),
                        "reference" to p2pReference,
                        "status" to "pending",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            prefs.recordWalletUnlockActivity(userId)
            Result.success(recipientHandle)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun claimIncomingP2pTransfers(userId: String): Result<P2pClaimResult> {
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val pendingSnap = db.collection("p2p_transfers")
                .whereEqualTo("recipientUid", uid)
                .whereEqualTo("status", "pending")
                .get()
                .await()
            if (pendingSnap.isEmpty) {
                return Result.success(P2pClaimResult(claimedCount = 0, totalClaimedNgn = 0.0))
            }

            val walletRef = db.collection("wallets").document(userId)
            var claimedCount = 0
            var totalClaimedKobo = 0L

            for (doc in pendingSnap.documents) {
                val transferId = doc.id
                val p2pDocRef = doc.reference
                val txDocRef = db.collection("wallet_transactions").document("p2p_in_$transferId")
                val claimedAmount = runCatching {
                    db.runTransaction { tx ->
                        val p2pSnap = tx.get(p2pDocRef)
                        if (!p2pSnap.exists() || p2pSnap.getString("status") != "pending") return@runTransaction 0L
                        val existingTx = tx.get(txDocRef)
                        if (existingTx.exists()) return@runTransaction 0L
                        val walletSnap = tx.get(walletRef)
                        check(walletSnap.exists()) { "Wallet not initialized yet." }

                        val amountKobo = p2pSnap.getLong("amountKobo") ?: 0L
                        if (amountKobo < 5_000L) return@runTransaction 0L
                        val senderHandle = p2pSnap.getString("senderHandle")?.trim().orEmpty().ifBlank { "IsabiCare Member" }
                        val note = p2pSnap.getString("note")?.trim().orEmpty()
                        val reference = p2pSnap.getString("reference")?.trim().orEmpty().ifBlank { "P2P-$transferId" }

                        val currentBalance = walletSnap.getLong("ngnBalanceKobo") ?: 0L
                        val currentIn = walletSnap.getLong("totalInKobo") ?: 0L
                        val newBalance = currentBalance + amountKobo
                        val newIn = currentIn + amountKobo
                        require(newBalance <= MAX_KOBO_VALUE && newIn <= MAX_KOBO_VALUE) {
                            "Maximum NGN wallet limit exceeded."
                        }

                        val desc = if (note.isNotBlank()) {
                            "Received from $senderHandle — $note"
                        } else {
                            "Received P2P transfer from $senderHandle"
                        }

                        tx.update(
                            p2pDocRef,
                            mapOf(
                                "status" to "claimed",
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        tx.update(
                            walletRef,
                            mapOf(
                                "ngnBalanceKobo" to newBalance,
                                "totalInKobo" to newIn,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        tx.set(
                            txDocRef,
                            mapOf(
                                "userId" to uid,
                                "txType" to "transfer_in",
                                "currency" to "NGN",
                                "amountMinor" to amountKobo,
                                "displayAmount" to (amountKobo / 100.0),
                                "description" to desc.take(240),
                                "counterparty" to senderHandle.take(160),
                                "reference" to reference.take(128),
                                "status" to "completed",
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        amountKobo
                    }.await()
                }.getOrDefault(0L)

                if (claimedAmount > 0L) {
                    claimedCount += 1
                    totalClaimedKobo += claimedAmount
                }
            }

            Result.success(P2pClaimResult(claimedCount = claimedCount, totalClaimedNgn = totalClaimedKobo / 100.0))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // =========================================================================
    // Solana Mainnet-Beta Operations (MWA & Encrypted Key / Address)
    // =========================================================================

    fun getCryptoConnection(userId: String): CryptoWalletConnection? = prefs.getCryptoWalletConnection(userId)

    fun getEncryptedSolanaSecretKey(userId: String): String? = prefs.getEncryptedSolanaSecretKey(userId)

    fun isValidSolanaAddress(address: String): Boolean = solanaRpcClient.isValidSolanaAddress(address)

    suspend fun generateAndConnectEd25519Wallet(userId: String): Result<String> {
        val kp = solanaRpcClient.generateNewKeypair()
        return saveAndSyncKeypairWallet(userId, kp, "Solana Keypair (Self-Custody)")
    }

    suspend fun importAndConnectEd25519Wallet(userId: String, rawSecret: String): Result<String> {
        val imported = solanaRpcClient.importKeypair(rawSecret)
        if (imported.isFailure) return Result.failure(imported.exceptionOrNull()!!)
        return saveAndSyncKeypairWallet(userId, imported.getOrThrow(), "Imported Solana Signer")
    }

    private suspend fun saveAndSyncKeypairWallet(
        userId: String,
        kp: GeneratedSolanaKeypair,
        label: String
    ): Result<String> {
        return try {
            val uid = requireUserId()
            check(uid == userId)
            prefs.saveEncryptedSolanaSecretKey(userId, kp.secretKeyBase58)
            prefs.saveCryptoWalletConnection(
                uid = userId,
                address = kp.publicKeyBase58,
                provider = CryptoWalletProvider.LOCAL_KEYPAIR,
                label = label
            )
            persistSolanaAddress(userId, kp.publicKeyBase58)
            syncMainnetBalances(userId, kp.publicKeyBase58)
            prefs.recordWalletUnlockActivity(userId)
            Result.success(kp.publicKeyBase58)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun connectExternalMwaWallet(
        userId: String,
        addressBase58: String,
        mwaAuthToken: String?,
        walletLabel: String
    ): Result<String> {
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(solanaRpcClient.isValidSolanaAddress(addressBase58)) { "Invalid Solana public key from wallet app." }
            prefs.saveCryptoWalletConnection(
                uid = userId,
                address = addressBase58,
                provider = CryptoWalletProvider.MWA,
                label = walletLabel.ifBlank { "Solana Mobile Wallet" },
                mwaAuthToken = mwaAuthToken
            )
            persistSolanaAddress(userId, addressBase58)
            syncMainnetBalances(userId, addressBase58)
            prefs.recordWalletUnlockActivity(userId)
            Result.success(addressBase58)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun connectWatchSolanaAddress(userId: String, addressBase58: String, label: String = "Solana Watch"): Result<String> {
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val clean = addressBase58.trim()
            require(solanaRpcClient.isValidSolanaAddress(clean)) { "Enter a valid Solana Mainnet address." }
            prefs.saveCryptoWalletConnection(
                uid = userId,
                address = clean,
                provider = CryptoWalletProvider.WATCH_ONLY,
                label = label
            )
            persistSolanaAddress(userId, clean)
            syncMainnetBalances(userId, clean)
            Result.success(clean)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun disconnectCryptoWallet(userId: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            check(uid == userId)
            prefs.clearCryptoWalletSession(userId)
            db.collection("wallets").document(userId).update(
                mapOf(
                    "solanaAddress" to "",
                    "solBalance" to 0.0,
                    "usdcBalance" to 0.0,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "wallets/$userId")
            Result.failure(e)
        }
    }

    suspend fun syncMainnetBalances(userId: String, addressOverride: String? = null): Result<SolanaSyncResult> {
        val address = addressOverride?.takeIf { it.isNotBlank() }
            ?: prefs.getConnectedSolanaAddress(userId)
            ?: return Result.failure(IllegalStateException("Connect a Solana wallet first."))

        val liveRes = solanaRpcClient.fetchLiveBalances(address)
        if (liveRes.isFailure) return Result.failure(liveRes.exceptionOrNull()!!)

        val live = liveRes.getOrThrow()
        var newlyRecordedCount = 0
        val newlyRecordedDeposits = mutableListOf<SolanaParsedTransfer>()

        try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("wallets").document(userId).update(
                mapOf(
                    "solanaAddress" to live.address,
                    "solBalance" to live.solBalance,
                    "usdcBalance" to live.usdcBalance,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Reconcile confirmed on-chain SOL/USDC deposits & sends into wallet_transactions
            val syncTxResult = syncOnChainSolanaTransactions(uid, live)
            newlyRecordedCount = syncTxResult.first
            newlyRecordedDeposits.addAll(syncTxResult.second)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Balance data is still valid even if Firestore write encounters a transient issue
        }

        return Result.success(
            SolanaSyncResult(
                balances = live,
                newlyRecordedCount = newlyRecordedCount,
                newlyRecordedDeposits = newlyRecordedDeposits
            )
        )
    }

    private suspend fun syncOnChainSolanaTransactions(
        uid: String,
        live: SolanaLiveBalances
    ): Pair<Int, List<SolanaParsedTransfer>> {
        if (live.recentSignatures.isEmpty()) return 0 to emptyList()

        val existingDocs = db.collection("wallet_transactions")
            .whereEqualTo("userId", uid)
            .get()
            .await()
        val existingReferences = existingDocs.documents
            .mapNotNull { it.getString("reference")?.trim() }
            .filter { it.isNotBlank() }
            .toSet()

        val unseenSignatures = live.recentSignatures.filter { summary ->
            summary.succeeded && summary.signature.trim() !in existingReferences
        }
        if (unseenSignatures.isEmpty()) return 0 to emptyList()

        val parsedTransfers = solanaRpcClient.fetchParsedTransfers(
            ownerAddress = live.address,
            signatures = unseenSignatures,
            usdcTokenAccounts = live.usdcTokenAccounts.toSet(),
            maxToInspect = 12
        )
        if (parsedTransfers.isEmpty()) return 0 to emptyList()

        var recordedCount = 0
        val newDeposits = mutableListOf<SolanaParsedTransfer>()
        val nowSec = System.currentTimeMillis() / 1000L

        for (transfer in parsedTransfers) {
            val cleanSig = transfer.signature.trim().take(128)
            if (cleanSig.length < 3 || cleanSig in existingReferences) continue

            val txId = "sol_${deterministicSolanaTxKey(uid, cleanSig)}"
            val docRef = db.collection("wallet_transactions").document(txId)
            val alreadyExists = runCatching { docRef.get().await().exists() }.getOrDefault(false)
            if (alreadyExists) continue

            val safeAmount = transfer.amount.coerceIn(0.0, 1_000_000_000.0)
            val amountMicro = (safeAmount * 1_000_000.0).roundToLong().coerceIn(0L, MAX_KOBO_VALUE)
            val formattedAmt = formatCryptoAmount(safeAmount, transfer.currency)
            val isReceive = transfer.txType == "crypto_receive"
            val description = if (isReceive) {
                "Received $formattedAmt ${transfer.currency} (Solana Mainnet)"
            } else {
                "Sent $formattedAmt ${transfer.currency} (Solana Mainnet)"
            }.take(240)

            // Use exact on-chain blockTime for older txs; use serverTimestamp for brand-new txs to avoid device clock skew
            val createdAtValue: Any = if (transfer.blockTimeSec != null &&
                transfer.blockTimeSec in 1_577_836_800L..(nowSec - 120L)
            ) {
                Timestamp(transfer.blockTimeSec, 0)
            } else {
                FieldValue.serverTimestamp()
            }

            val payload = mapOf(
                "userId" to uid,
                "txType" to transfer.txType,
                "currency" to transfer.currency,
                "amountMinor" to amountMicro,
                "displayAmount" to safeAmount,
                "description" to description,
                "counterparty" to transfer.counterparty.trim().ifBlank { "Solana Mainnet" }.take(160),
                "reference" to cleanSig,
                "status" to "completed",
                "createdAt" to createdAtValue,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val saved = runCatching { docRef.set(payload).await() }.isSuccess
            if (saved) {
                recordedCount++
                if (isReceive) {
                    newDeposits.add(transfer)
                }
            }
        }
        return recordedCount to newDeposits
    }

    fun updateMwaAuthToken(userId: String, authToken: String?) {
        val clean = authToken?.trim()?.takeIf { it.isNotBlank() } ?: return
        val existing = prefs.getCryptoWalletConnection(userId) ?: return
        if (existing.provider != CryptoWalletProvider.MWA || existing.mwaAuthToken == clean) return
        prefs.saveCryptoWalletConnection(
            uid = userId,
            address = existing.address,
            provider = existing.provider,
            label = existing.label,
            mwaAuthToken = clean
        )
    }

    suspend fun waitForSolanaConfirmation(signature: String): Result<Unit> =
        solanaRpcClient.waitForConfirmation(signature)

    suspend fun buildUnsignedMainnetTransfer(
        senderAddress: String,
        recipientAddress: String,
        currency: String,
        amount: Double
    ): Result<ByteArray> = solanaRpcClient.buildUnsignedTransferTransaction(
        senderAddress = senderAddress,
        recipientAddress = recipientAddress,
        currency = currency,
        amount = amount
    )

    /**
     * Broadcasts a live SOL or USDC Mainnet transfer signed by the locally encrypted Ed25519 keypair,
     * awaits on-chain confirmation, and records the Mainnet Base58 signature in `wallet_transactions`.
     */
    suspend fun sendSolanaMainnetWithKeypair(
        userId: String,
        currency: String,
        recipientAddress: String,
        amount: Double
    ): Result<String> {
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(currency == "SOL" || currency == "USDC") { "Unsupported asset." }
            val secretKey = prefs.getEncryptedSolanaSecretKey(userId)
                ?: return Result.failure(IllegalStateException("No encrypted signing key attached. Connect via Phantom/MWA or import/create a signing keypair."))

            val broadcastRes = solanaRpcClient.signAndBroadcastTransfer(
                secretKeyBase58 = secretKey,
                recipientAddress = recipientAddress,
                currency = currency,
                amount = amount
            )
            if (broadcastRes.isFailure) {
                return Result.failure(broadcastRes.exceptionOrNull()!!)
            }

            val signature = broadcastRes.getOrThrow()
            recordVerifiedMainnetSend(userId, currency, recipientAddress, amount, signature)
            Result.success(signature)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(SolanaSecretsConfig.redactSecretsFromMessage(e.message)))
        }
    }

    suspend fun recordVerifiedMainnetSend(
        userId: String,
        currency: String,
        recipientAddress: String,
        amount: Double,
        txSignature: String
    ): Result<Unit> {
        val path = "wallet_transactions"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanSig = txSignature.trim().take(128)
            val amountMicro = (amount * 1_000_000.0).roundToLong().coerceIn(0L, MAX_KOBO_VALUE)
            val txId = "sol_${deterministicSolanaTxKey(uid, cleanSig)}"
            val formattedAmt = formatCryptoAmount(amount, currency)
            db.collection("wallet_transactions").document(txId).set(
                mapOf(
                    "userId" to uid,
                    "txType" to "crypto_send",
                    "currency" to currency,
                    "amountMinor" to amountMicro,
                    "displayAmount" to amount,
                    "description" to "Sent $formattedAmt $currency (Solana Mainnet)".take(240),
                    "counterparty" to recipientAddress.trim().take(160),
                    "reference" to cleanSig,
                    "status" to "completed",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            prefs.recordWalletUnlockActivity(userId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun persistSolanaAddress(userId: String, address: String) {
        db.collection("wallets").document(userId).update(
            mapOf(
                "solanaAddress" to address.take(64),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    private fun hashPin(uid: String, pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("isabicare:$uid:$pin".toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun deterministicTxKey(uid: String, reference: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("flw:$uid:${reference.lowercase()}".toByteArray())
        return digest.joinToString("") { "%02x".format(it) }.take(24)
    }

    private fun deterministicSolanaTxKey(uid: String, signature: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("sol:$uid:${signature.trim()}".toByteArray())
        return digest.joinToString("") { "%02x".format(it) }.take(24)
    }

    private fun formatCryptoAmount(amount: Double, currency: String): String {
        val pattern = if (currency.equals("USDC", ignoreCase = true)) "%.2f" else "%.4f"
        return String.format(Locale.US, pattern, amount)
            .trimEnd('0')
            .trimEnd('.')
            .ifBlank { "0" }
    }

    companion object {
        private const val MAX_KOBO_VALUE = 100_000_000_000L

        internal fun isDonationReference(txRef: String?): Boolean =
            txRef?.trim()?.startsWith("FLW-DON-", ignoreCase = true) == true

        internal fun normalizeHandleKey(handle: String): String? {
            val cleaned = handle.trim().removePrefix("@").lowercase(Locale.US)
                .replace(Regex("[^a-z0-9_]"), "")
                .take(32)
            return if (cleaned.length >= 2) "handle_$cleaned" else null
        }

        internal fun emailLookupKey(email: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest("email:${email.trim().lowercase(Locale.US)}".toByteArray())
            return "email_" + digest.joinToString("") { "%02x".format(it) }.take(32)
        }

        internal fun resolveRecipientLookupKey(recipientInput: String): String? {
            val trimmed = recipientInput.trim()
            if (trimmed.length < 3) return null
            val looksLikeEmail = !trimmed.startsWith("@") && trimmed.contains("@") && trimmed.substringAfter("@").contains(".")
            return if (looksLikeEmail) emailLookupKey(trimmed) else normalizeHandleKey(trimmed)
        }
    }
}

data class VirtualAccountSyncResult(
    val creditedCount: Int,
    val totalCreditedNgn: Double
)

data class P2pClaimResult(
    val claimedCount: Int,
    val totalClaimedNgn: Double
)

data class SolanaSyncResult(
    val balances: SolanaLiveBalances,
    val newlyRecordedCount: Int,
    val newlyRecordedDeposits: List<SolanaParsedTransfer> = emptyList()
)

data class PendingWithdrawalSyncResult(
    val completedCount: Int = 0,
    val refundedCount: Int = 0,
    val totalRefundedNgn: Double = 0.0,
    val lastFailureReason: String? = null
)

