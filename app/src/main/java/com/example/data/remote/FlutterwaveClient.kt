package com.example.data.remote

import com.example.BuildConfig
import com.example.domain.model.BankInfo
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URI
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

/**
 * Centralizes BuildConfig access, validation, checkout URL allowlisting, and log redaction
 * for Flutterwave v3 NGN wallet operations.
 */
object FlutterwaveConfig {
    const val BASE_URL = "https://api.flutterwave.com/v3"
    const val REDIRECT_URL = "isabicare://wallet"

    private val ALLOWED_CHECKOUT_HOSTS = setOf(
        "checkout.flutterwave.com",
        "checkout-v2.flutterwave.com",
        "checkout-v3-ui-prod.f4b-flutterwave.com",
        "ravemodal-dev.herokuapp.com"
    )

    val publicKey: String
        get() = BuildConfig.FLUTTERWAVE_PUBLIC_KEY.trim()

    val secretKey: String
        get() = BuildConfig.FLUTTERWAVE_SECRET_KEY.trim()

    val proxyUrl: String
        get() = BuildConfig.FLUTTERWAVE_PROXY_URL.trim()

    val proxySecret: String
        get() = BuildConfig.FLUTTERWAVE_PROXY_SECRET.trim()

    fun isValidPublicKey(value: String?): Boolean {
        val trimmed = value?.trim().orEmpty()
        if (trimmed.length < 20 || trimmed.any { it.isWhitespace() }) return false
        if (trimmed.contains("YOUR_FLUTTERWAVE", ignoreCase = true)) return false
        return trimmed.startsWith("FLWPUBK_TEST-") || trimmed.startsWith("FLWPUBK-")
    }

    fun isValidSecretKey(value: String?): Boolean {
        val trimmed = value?.trim().orEmpty()
        if (trimmed.length < 20 || trimmed.any { it.isWhitespace() }) return false
        if (trimmed.contains("YOUR_FLUTTERWAVE", ignoreCase = true)) return false
        return trimmed.startsWith("FLWSECK_TEST-") || trimmed.startsWith("FLWSECK-")
    }

    fun isPhpProxyUrl(normalizedProxyUrl: String?): Boolean =
        normalizedProxyUrl?.lowercase(Locale.US)?.endsWith(".php") == true

    fun normalizeProxyBaseUrl(raw: String?): String? {
        val trimmed = raw?.trim()?.trimEnd('/').orEmpty()
        if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() }) return null
        if (trimmed.contains("YOUR_FLUTTERWAVE", ignoreCase = true)) return null
        return try {
            val uri = URI(trimmed)
            val host = uri.host?.lowercase(Locale.US).orEmpty()
            if (!uri.scheme.equals("https", ignoreCase = true) || host.isBlank()) return null
            if (!uri.rawQuery.isNullOrBlank() || !uri.rawFragment.isNullOrBlank()) return null
            val path = uri.rawPath.orEmpty().trimEnd('/')
            val normalizedPath = when {
                path.lowercase(Locale.US).endsWith(".php") -> path
                path.isEmpty() -> "/v3"
                path.endsWith("/v3", ignoreCase = true) -> path
                else -> "$path/v3"
            }
            val portPart = if (uri.port != -1 && uri.port != 443) ":${uri.port}" else ""
            "https://$host$portPart$normalizedPath"
        } catch (_: Exception) {
            null
        }
    }

    fun buildRequestUrl(proxyBaseUrl: String?, pathAndQuery: String): String {
        val cleanPath = if (pathAndQuery.startsWith("/")) pathAndQuery else "/$pathAndQuery"
        if (proxyBaseUrl == null) {
            return "$BASE_URL$cleanPath"
        }
        if (isPhpProxyUrl(proxyBaseUrl)) {
            val endpointPath = cleanPath.substringBefore("?")
            val existingQuery = cleanPath.substringAfter("?", "")
            val encodedEndpoint = URLEncoder.encode(endpointPath, "UTF-8")
            return if (existingQuery.isNotEmpty()) {
                "$proxyBaseUrl?endpoint=$encodedEndpoint&$existingQuery"
            } else {
                "$proxyBaseUrl?endpoint=$encodedEndpoint"
            }
        }
        return "$proxyBaseUrl$cleanPath"
    }

    fun isValidProxySecret(value: String?): Boolean {
        val trimmed = value?.trim().orEmpty()
        if (trimmed.length < 8 || trimmed.any { it.isWhitespace() }) return false
        if (trimmed.contains("YOUR_FLUTTERWAVE", ignoreCase = true)) return false
        return true
    }

    fun isProxyConfigured(): Boolean = normalizeProxyBaseUrl(proxyUrl) != null

    fun activeApiBaseUrl(): String = normalizeProxyBaseUrl(proxyUrl) ?: BASE_URL

    fun isConfigured(): Boolean = isProxyConfigured() || isValidSecretKey(secretKey)

    fun isTestMode(): Boolean =
        secretKey.startsWith("FLWSECK_TEST-") || publicKey.startsWith("FLWPUBK_TEST-")

    fun isAllowedCheckoutUrl(url: String?): Boolean {
        val trimmed = url?.trim().orEmpty()
        if (trimmed.isEmpty()) return false
        return try {
            val uri = URI(trimmed)
            val host = uri.host?.lowercase().orEmpty()
            if (!uri.scheme.equals("https", ignoreCase = true) || host.isBlank()) return false
            host in ALLOWED_CHECKOUT_HOSTS ||
                host.endsWith(".flutterwave.com") ||
                host.endsWith(".f4b-flutterwave.com") ||
                host.endsWith(".ravepay.co")
        } catch (_: Exception) {
            false
        }
    }

    fun sanitizeTxRef(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.length !in 3..80) return null
        if (!trimmed.all { it.isLetterOrDigit() || it == '-' || it == '_' || it == '.' }) return null
        return trimmed
    }

    fun sanitizeTransactionId(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.length !in 4..24 || !trimmed.all { it.isDigit() }) return null
        return trimmed
    }

    fun redactSecretsFromMessage(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        var cleaned = raw
        val sec = secretKey
        if (sec.isNotBlank()) cleaned = cleaned.replace(sec, "[redacted-secret]")
        val pub = publicKey
        if (pub.isNotBlank()) cleaned = cleaned.replace(pub, "[redacted-public]")
        val pSec = proxySecret
        if (isValidProxySecret(pSec)) cleaned = cleaned.replace(pSec, "[redacted-proxy-secret]")
        cleaned = cleaned.replace(Regex("FLWSECK(?:_TEST)?-[A-Za-z0-9_\\-]+"), "[redacted-secret]")
        cleaned = cleaned.replace(Regex("FLWPUBK(?:_TEST)?-[A-Za-z0-9_\\-]+"), "[redacted-public]")
        cleaned = cleaned.replace(Regex("(?i)Bearer\\s+[A-Za-z0-9._\\-]+"), "Bearer [redacted]")
        return cleaned
    }

    const val DEFAULT_DYNAMIC_VA_TTL_MS = 60L * 60L * 1000L

    /**
     * Parses Flutterwave's dynamic virtual account expiry_date string into epoch millis.
     * Falls back to [nowMs] + [fallbackTtlMs] (default 1 hour) when expiry_date is missing,
     * "N/A", unparseable, or already expired/skewed beyond a 24-hour dynamic window.
     */
    fun parseVirtualAccountExpiryMs(
        expiryDate: String?,
        nowMs: Long = System.currentTimeMillis(),
        fallbackTtlMs: Long = DEFAULT_DYNAMIC_VA_TTL_MS
    ): Long {
        val raw = expiryDate?.trim().orEmpty()
        if (raw.isBlank() || raw.equals("N/A", ignoreCase = true) || raw.equals("null", ignoreCase = true)) {
            return nowMs + fallbackTtlMs
        }
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd HH:mm:ss",
            "yyyy/MM/dd HH:mm:ss"
        )
        for (pattern in patterns) {
            try {
                val fmt = SimpleDateFormat(pattern, Locale.US).apply {
                    isLenient = false
                    if (!pattern.contains("XXX")) {
                        timeZone = TimeZone.getTimeZone("UTC")
                    }
                }
                val parsed = fmt.parse(raw)?.time ?: continue
                val delta = parsed - nowMs
                if (delta in 30_000L..(24L * 60L * 60L * 1000L)) {
                    return parsed
                }
            } catch (_: Exception) {
                // Try next pattern
            }
        }
        return nowMs + fallbackTtlMs
    }

    /**
     * Formats remaining milliseconds as MM:SS (or HH:MM:SS when >= 1 hour).
     */
    fun formatVirtualAccountCountdown(remainingMs: Long): String {
        val totalSeconds = (remainingMs.coerceAtLeast(0L) + 999L) / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    /**
     * Dedicated OkHttpClient with NO body/header logging interceptors so Flutterwave
     * Authorization headers and customer BVN fields are never written to Logcat.
     */
    val secureHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .build()
    }
}

data class FlutterwaveCheckoutSession(
    val checkoutUrl: String,
    val txRef: String,
    val amountNgn: Double
)

data class FlutterwaveVerifiedTransaction(
    val transactionId: String,
    val txRef: String,
    val amountNgn: Double,
    val currency: String,
    val status: String,
    val paymentType: String,
    val flwRef: String
)

data class FlutterwaveVirtualAccount(
    val bankName: String,
    val accountNumber: String,
    val accountName: String,
    val orderRef: String,
    val flwRef: String,
    val isPermanent: Boolean,
    val expectedAmountNgn: Double = 0.0,
    val expiryDate: String = "",
    val note: String = ""
)

data class FlutterwaveAccountResolution(
    val accountNumber: String,
    val accountName: String
)

data class FlutterwaveTransferReceipt(
    val transferId: String,
    val reference: String,
    val status: String,
    val amountNgn: Double,
    val bankName: String,
    val accountNumber: String,
    val accountName: String,
    val completeMessage: String = ""
)

class FlutterwaveClient(
    private val httpClient: OkHttpClient = FlutterwaveConfig.secureHttpClient
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val moshi: Moshi = Moshi.Builder().build()
    private val mapAdapter = moshi.adapter<Map<String, Any?>>(
        Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
    )

    private fun buildApiRequest(pathAndQuery: String): Request.Builder {
        val proxyBase = FlutterwaveConfig.normalizeProxyBaseUrl(FlutterwaveConfig.proxyUrl)
        val secret = FlutterwaveConfig.secretKey
        val hasValidSecret = FlutterwaveConfig.isValidSecretKey(secret)

        if (proxyBase == null && !hasValidSecret) {
            throw IllegalStateException(
                "Flutterwave is not configured yet. Add FLUTTERWAVE_PROXY_URL or FLUTTERWAVE_SECRET_KEY in the AI Studio Secrets panel."
            )
        }

        val url = FlutterwaveConfig.buildRequestUrl(proxyBase, pathAndQuery)
        return Request.Builder()
            .url(url)
            .addHeader("Accept", "application/json")
            .apply {
                if (proxyBase != null) {
                    val pSecret = FlutterwaveConfig.proxySecret
                    if (FlutterwaveConfig.isValidProxySecret(pSecret)) {
                        addHeader("X-Proxy-Secret", pSecret)
                    }
                    if (!FlutterwaveConfig.isPhpProxyUrl(proxyBase) && hasValidSecret) {
                        addHeader("Authorization", "Bearer $secret")
                    }
                } else {
                    addHeader("Authorization", "Bearer $secret")
                }
            }
    }

    suspend fun initializeStandardCheckout(
        amountNgn: Double,
        email: String,
        fullName: String,
        phone: String?,
        txRef: String,
        customTitle: String = "IsabiCare Emergency Wallet",
        customDescription: String = "Fund your NGN Emergency Medical Wallet"
    ): Result<FlutterwaveCheckoutSession> = withContext(Dispatchers.IO) {
        try {
            require(amountNgn.isFinite() && amountNgn in 100.0..10_000_000.0) {
                "Amount must be between ₦100 and ₦10,000,000."
            }
            val safeRef = FlutterwaveConfig.sanitizeTxRef(txRef)
                ?: throw IllegalArgumentException("Invalid transaction reference.")
            val safeEmail = email.trim().ifBlank { "member@isabicare.app" }
            val safeName = fullName.trim().ifBlank { "IsabiCare Member" }

            val customer = buildMap<String, Any> {
                put("email", safeEmail)
                put("name", safeName)
                if (!phone.isNullOrBlank()) {
                    put("phonenumber", phone.trim().take(24))
                }
            }
            val payload = mapOf(
                "tx_ref" to safeRef,
                "amount" to "%.2f".format(Locale.US, amountNgn).toDouble(),
                "currency" to "NGN",
                "redirect_url" to FlutterwaveConfig.REDIRECT_URL,
                "payment_options" to "card,banktransfer,ussd",
                "customer" to customer,
                "customizations" to mapOf(
                    "title" to customTitle.trim().take(60).ifBlank { "IsabiCare" },
                    "description" to customDescription.trim().take(120).ifBlank { "IsabiCare Payment" }
                )
            )

            val req = buildApiRequest("/payments")
                .post(mapAdapter.toJson(payload).toRequestBody(jsonMediaType))
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                val json = parseJsonMapOrNull(body)
                if (!resp.isSuccessful || json.str("status") != "success") {
                    val msg = extractErrorMessage(json, resp.code)
                    return@withContext Result.failure(IllegalStateException(msg))
                }
                val link = json.obj("data").str("link")
                if (!FlutterwaveConfig.isAllowedCheckoutUrl(link)) {
                    return@withContext Result.failure(
                        IllegalStateException("Received an unrecognized Flutterwave checkout URL.")
                    )
                }
                Result.success(
                    FlutterwaveCheckoutSession(
                        checkoutUrl = link,
                        txRef = safeRef,
                        amountNgn = amountNgn
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    FlutterwaveConfig.redactSecretsFromMessage(e.message)
                        .ifBlank { "Unable to start Flutterwave checkout." }
                )
            )
        }
    }

    suspend fun verifyTransaction(
        transactionId: String?,
        txRef: String?
    ): Result<FlutterwaveVerifiedTransaction> = withContext(Dispatchers.IO) {
        try {
            val cleanId = FlutterwaveConfig.sanitizeTransactionId(transactionId)
            val cleanRef = FlutterwaveConfig.sanitizeTxRef(txRef)
            val path = when {
                cleanId != null -> "/transactions/$cleanId/verify"
                cleanRef != null -> {
                    val encoded = URLEncoder.encode(cleanRef, "UTF-8")
                    "/transactions/verify_by_reference?tx_ref=$encoded"
                }
                else -> return@withContext Result.failure(
                    IllegalArgumentException("Provide a valid Flutterwave transaction ID or payment reference.")
                )
            }

            val req = buildApiRequest(path)
                .get()
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val msg = extractErrorMessage(parseJsonMapOrNull(body), resp.code, isTransactionLookup = true)
                    return@withContext Result.failure(IllegalStateException(msg))
                }
                parseVerificationResponse(body)
            }
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    FlutterwaveConfig.redactSecretsFromMessage(e.message)
                        .ifBlank { "Unable to verify Flutterwave transaction." }
                )
            )
        }
    }

    suspend fun createVirtualAccount(
        email: String,
        firstName: String,
        lastName: String,
        phoneNumber: String,
        isPermanent: Boolean,
        bvn: String?,
        amountNgn: Double?,
        txRef: String
    ): Result<FlutterwaveVirtualAccount> = withContext(Dispatchers.IO) {
        try {
            val safeRef = FlutterwaveConfig.sanitizeTxRef(txRef)
                ?: throw IllegalArgumentException("Invalid virtual account reference.")
            val safeEmail = email.trim()
            require(safeEmail.contains("@") && safeEmail.length >= 5) {
                "A valid email address is required to create a Flutterwave virtual account."
            }
            val cleanFirst = firstName.trim().take(50)
            val cleanLast = lastName.trim().take(50)
            val cleanPhone = phoneNumber.trim().filter { it.isDigit() || it == '+' }.take(20)
            val cleanBvn = bvn?.trim()?.filter(Char::isDigit).orEmpty()
            if (isPermanent) {
                require(cleanFirst.isNotBlank() && cleanLast.isNotBlank()) {
                    "Enter both your first name and last name."
                }
                require(cleanPhone.filter(Char::isDigit).length in 10..15) {
                    "Enter a valid phone number (e.g. 08012345678)."
                }
                require(cleanBvn.length == 11) {
                    "An 11-digit BVN is required by Flutterwave and CBN for a permanent NGN virtual account."
                }
            } else {
                val amt = amountNgn ?: Double.NaN
                require(amt.isFinite() && amt in 100.0..10_000_000.0) {
                    "Enter a deposit amount between ₦100 and ₦10,000,000 for a dynamic virtual account."
                }
            }

            val fullName = "$cleanFirst $cleanLast".trim()
                .ifBlank { safeEmail.substringBefore("@").replace('.', ' ').replace('_', ' ').trim() }
                .ifBlank { "Wallet User" }
            val effectiveAmount = if (isPermanent) 0 else "%.2f".format(Locale.US, amountNgn!!).toDouble()
            val payload = buildMap<String, Any> {
                put("email", safeEmail)
                put("is_permanent", isPermanent)
                put("tx_ref", safeRef)
                put("currency", "NGN")
                if (cleanFirst.isNotBlank()) put("firstname", cleanFirst)
                if (cleanLast.isNotBlank()) put("lastname", cleanLast)
                if (cleanPhone.filter(Char::isDigit).length in 10..15) put("phonenumber", cleanPhone)
                put("narration", "IsabiCare - $fullName".take(80))
                put("amount", effectiveAmount)
                if (isPermanent) {
                    put("bvn", cleanBvn)
                }
            }

            val req = buildApiRequest("/virtual-account-numbers")
                .post(mapAdapter.toJson(payload).toRequestBody(jsonMediaType))
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val msg = extractErrorMessage(parseJsonMapOrNull(body), resp.code)
                    return@withContext Result.failure(IllegalStateException(msg))
                }
                parseVirtualAccountResponse(
                    jsonBody = body,
                    fallbackAccountName = "IsabiCare - $fullName".take(120),
                    isPermanent = isPermanent,
                    expectedAmountNgn = if (isPermanent) 0.0 else (amountNgn ?: 0.0)
                )
            }
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    FlutterwaveConfig.redactSecretsFromMessage(e.message)
                        .ifBlank { "Unable to create Flutterwave virtual account." }
                )
            )
        }
    }

    suspend fun fetchVirtualAccountByOrderRef(
        orderRef: String,
        fallbackAccountName: String,
        isPermanent: Boolean
    ): Result<FlutterwaveVirtualAccount> = withContext(Dispatchers.IO) {
        try {
            val cleanOrderRef = FlutterwaveConfig.sanitizeTxRef(orderRef)
                ?: return@withContext Result.failure(IllegalArgumentException("Invalid virtual account order reference."))
            val encoded = URLEncoder.encode(cleanOrderRef, "UTF-8")
            val req = buildApiRequest("/virtual-account-numbers/$encoded")
                .get()
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val msg = extractErrorMessage(parseJsonMapOrNull(body), resp.code)
                    return@withContext Result.failure(IllegalStateException(msg))
                }
                parseVirtualAccountResponse(
                    jsonBody = body,
                    fallbackAccountName = fallbackAccountName,
                    isPermanent = isPermanent,
                    expectedAmountNgn = 0.0
                )
            }
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    FlutterwaveConfig.redactSecretsFromMessage(e.message)
                        .ifBlank { "Unable to fetch Flutterwave virtual account details." }
                )
            )
        }
    }

    suspend fun fetchSuccessfulNgnTransactionsForEmail(
        email: String
    ): Result<List<FlutterwaveVerifiedTransaction>> = withContext(Dispatchers.IO) {
        try {
            val cleanEmail = email.trim()
            require(cleanEmail.contains("@")) { "A valid account email is required to sync transfers." }
            val encodedEmail = URLEncoder.encode(cleanEmail, "UTF-8")
            val req = buildApiRequest("/transactions?customer_email=$encodedEmail&currency=NGN&status=successful")
                .get()
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val msg = extractErrorMessage(parseJsonMapOrNull(body), resp.code)
                    return@withContext Result.failure(IllegalStateException(msg))
                }
                parseCustomerTransactionsResponse(body)
            }
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    FlutterwaveConfig.redactSecretsFromMessage(e.message)
                        .ifBlank { "Unable to check incoming Flutterwave transfers." }
                )
            )
        }
    }

    suspend fun fetchNigerianBanks(): Result<List<BankInfo>> = withContext(Dispatchers.IO) {
        try {
            val req = buildApiRequest("/banks/NG")
                .get()
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                val json = parseJsonMapOrNull(body)
                if (!resp.isSuccessful || json.str("status") != "success") {
                    val msg = extractErrorMessage(json, resp.code)
                    return@withContext Result.failure(IllegalStateException(msg))
                }
                val rawList = json?.get("data") as? List<*>
                    ?: return@withContext Result.success(emptyList())
                val banks = mutableListOf<BankInfo>()
                for (entry in rawList) {
                    @Suppress("UNCHECKED_CAST")
                    val item = entry as? Map<String, Any?> ?: continue
                    val code = item.str("code")
                    val name = item.str("name")
                    if (code.isNotBlank() && name.isNotBlank()) {
                        banks.add(BankInfo(code = code, name = name))
                    }
                }
                Result.success(banks.distinctBy { it.code }.sortedBy { it.name.lowercase() })
            }
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    FlutterwaveConfig.redactSecretsFromMessage(e.message)
                        .ifBlank { "Unable to load Nigerian banks from Flutterwave." }
                )
            )
        }
    }

    suspend fun resolveBankAccount(
        accountNumber: String,
        bankCode: String
    ): Result<FlutterwaveAccountResolution> = withContext(Dispatchers.IO) {
        try {
            require(accountNumber.length == 10 && accountNumber.all { it.isDigit() }) {
                "Enter a valid 10-digit NUBAN account number."
            }
            require(bankCode.isNotBlank()) { "Select a Nigerian bank first." }

            val payload = mapOf(
                "account_number" to accountNumber,
                "account_bank" to bankCode.trim()
            )
            val req = buildApiRequest("/accounts/resolve")
                .post(mapAdapter.toJson(payload).toRequestBody(jsonMediaType))
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                val json = parseJsonMapOrNull(body)
                if (!resp.isSuccessful || json.str("status") != "success") {
                    val msg = extractErrorMessage(json, resp.code)
                    return@withContext Result.failure(IllegalStateException(msg))
                }
                val data = json.obj("data")
                val acctName = data.str("account_name")
                if (acctName.isBlank()) {
                    return@withContext Result.failure(IllegalStateException("Could not verify recipient account name."))
                }
                Result.success(
                    FlutterwaveAccountResolution(
                        accountNumber = data.str("account_number").ifBlank { accountNumber },
                        accountName = acctName
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    FlutterwaveConfig.redactSecretsFromMessage(e.message)
                        .ifBlank { "Unable to verify bank account details." }
                )
            )
        }
    }

    suspend fun initiateBankTransfer(
        bankCode: String,
        bankName: String,
        accountNumber: String,
        amountNgn: Double,
        narration: String,
        reference: String,
        beneficiaryName: String? = null
    ): Result<FlutterwaveTransferReceipt> = withContext(Dispatchers.IO) {
        try {
            require(bankCode.isNotBlank()) { "Select a valid Nigerian bank." }
            require(accountNumber.length == 10 && accountNumber.all { it.isDigit() }) {
                "Enter a valid 10-digit NUBAN account number."
            }
            require(amountNgn.isFinite() && amountNgn in 100.0..10_000_000.0) {
                "Withdrawal amount must be between ₦100 and ₦10,000,000."
            }
            val safeRef = FlutterwaveConfig.sanitizeTxRef(reference)
                ?: throw IllegalArgumentException("Invalid transfer reference.")

            val roundedKobo = kotlin.math.round(amountNgn * 100.0).toLong()
            val formattedAmount: Number = if (roundedKobo % 100L == 0L) {
                roundedKobo / 100L
            } else {
                roundedKobo / 100.0
            }
            val cleanBeneficiary = beneficiaryName?.trim()?.take(120).orEmpty()

            val payload = buildMap<String, Any> {
                put("account_bank", bankCode.trim())
                put("account_number", accountNumber)
                put("amount", formattedAmount)
                put("currency", "NGN")
                put("debit_currency", "NGN")
                put("narration", narration.trim().take(120).ifBlank { "IsabiCare Wallet Withdrawal" })
                put("reference", safeRef)
                if (cleanBeneficiary.isNotBlank()) {
                    put("beneficiary_name", cleanBeneficiary)
                }
            }

            val req = buildApiRequest("/transfers")
                .post(mapAdapter.toJson(payload).toRequestBody(jsonMediaType))
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val msg = extractErrorMessage(parseJsonMapOrNull(body), resp.code)
                    return@withContext Result.failure(IllegalStateException(msg))
                }
                parseTransferResponse(
                    jsonBody = body,
                    fallbackRef = safeRef,
                    fallbackAmountNgn = amountNgn,
                    fallbackBankName = bankName,
                    fallbackAccountNumber = accountNumber,
                    fallbackAccountName = cleanBeneficiary
                )
            }
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    FlutterwaveConfig.redactSecretsFromMessage(e.message)
                        .ifBlank { "Unable to initiate Flutterwave bank transfer." }
                )
            )
        }
    }

    suspend fun fetchTransferStatus(transferId: String): Result<FlutterwaveTransferReceipt> = withContext(Dispatchers.IO) {
        try {
            val cleanId = FlutterwaveConfig.sanitizeTransactionId(transferId)
                ?: return@withContext Result.failure(IllegalArgumentException("Invalid Flutterwave transfer ID."))
            val req = buildApiRequest("/transfers/$cleanId")
                .get()
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val msg = extractErrorMessage(parseJsonMapOrNull(body), resp.code)
                    return@withContext Result.failure(IllegalStateException(msg))
                }
                parseTransferStatusResponse(body)
            }
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    FlutterwaveConfig.redactSecretsFromMessage(e.message)
                        .ifBlank { "Unable to check Flutterwave transfer status." }
                )
            )
        }
    }

    internal fun parseTransferResponse(
        jsonBody: String,
        fallbackRef: String,
        fallbackAmountNgn: Double,
        fallbackBankName: String,
        fallbackAccountNumber: String,
        fallbackAccountName: String = ""
    ): Result<FlutterwaveTransferReceipt> {
        val json = parseJsonMapOrNull(jsonBody)
            ?: return Result.failure(
                IllegalStateException("Invalid response from Flutterwave transfer service. Check your proxy URL and logs.")
            )
        if (json.str("status") != "success") {
            return Result.failure(IllegalStateException(extractErrorMessage(json, 400)))
        }
        val data = json.obj("data")
            ?: return Result.failure(IllegalStateException("Flutterwave transfer response was empty."))
        val rawStatus = data.str("status").uppercase(Locale.US)
        val completeMsg = FlutterwaveConfig.redactSecretsFromMessage(data.str("complete_message"))
        if (rawStatus == "FAILED" || rawStatus == "CANCELLED") {
            val failureReason = completeMsg.ifBlank {
                FlutterwaveConfig.redactSecretsFromMessage(json.str("message"))
                    .ifBlank { "Flutterwave bank transfer failed." }
            }
            return Result.failure(IllegalStateException(failureReason))
        }
        val normalizedStatus = if (rawStatus == "SUCCESSFUL") "completed" else "pending"
        return Result.success(
            FlutterwaveTransferReceipt(
                transferId = data.idString("id"),
                reference = data.str("reference").ifBlank { fallbackRef },
                status = normalizedStatus,
                amountNgn = data.doubleVal("amount") ?: fallbackAmountNgn,
                bankName = data.str("bank_name").ifBlank { fallbackBankName },
                accountNumber = data.str("account_number").ifBlank { fallbackAccountNumber },
                accountName = data.str("full_name").ifBlank { fallbackAccountName },
                completeMessage = completeMsg
            )
        )
    }

    internal fun parseTransferStatusResponse(jsonBody: String): Result<FlutterwaveTransferReceipt> {
        val json = parseJsonMapOrNull(jsonBody)
            ?: return Result.failure(IllegalStateException("Invalid transfer status response from Flutterwave."))
        if (json.str("status") != "success") {
            return Result.failure(IllegalStateException(extractErrorMessage(json, 400)))
        }
        val data = json.obj("data")
            ?: return Result.failure(IllegalStateException("Transfer status details missing in Flutterwave response."))
        val rawStatus = data.str("status").uppercase(Locale.US)
        val normalizedStatus = when (rawStatus) {
            "SUCCESSFUL" -> "completed"
            "FAILED", "CANCELLED" -> "failed"
            else -> "pending"
        }
        return Result.success(
            FlutterwaveTransferReceipt(
                transferId = data.idString("id"),
                reference = data.str("reference"),
                status = normalizedStatus,
                amountNgn = data.doubleVal("amount") ?: 0.0,
                bankName = data.str("bank_name"),
                accountNumber = data.str("account_number"),
                accountName = data.str("full_name"),
                completeMessage = FlutterwaveConfig.redactSecretsFromMessage(data.str("complete_message"))
            )
        )
    }

    internal fun parseVerificationResponse(jsonBody: String): Result<FlutterwaveVerifiedTransaction> {
        val json = parseJsonMapOrNull(jsonBody)
            ?: return Result.failure(IllegalStateException("Invalid response from Flutterwave."))
        if (json.str("status") != "success") {
            return Result.failure(IllegalStateException(extractErrorMessage(json, 400)))
        }
        val data = json.obj("data")
            ?: return Result.failure(IllegalStateException("Transaction details missing in Flutterwave response."))
        val txStatus = data.str("status").lowercase()
        if (txStatus != "successful") {
            return Result.failure(
                IllegalStateException("Flutterwave payment status is '$txStatus'. Only successful payments can be credited.")
            )
        }
        val currency = data.str("currency").uppercase()
        if (currency != "NGN") {
            return Result.failure(
                IllegalStateException("Unsupported payment currency '$currency'. Only NGN deposits are accepted.")
            )
        }
        val amount = data.doubleVal("amount") ?: Double.NaN
        if (!amount.isFinite() || amount < 100.0 || amount > 10_000_000.0) {
            return Result.failure(
                IllegalStateException("Verified Flutterwave amount is outside allowed NGN limits.")
            )
        }
        val txRef = data.str("tx_ref")
        if (txRef.length < 3) {
            return Result.failure(IllegalStateException("Verified Flutterwave transaction reference is missing."))
        }
        val txId = data.idString("id")
        val paymentType = data.str("payment_type").ifBlank { "card/bank" }
        val flwRef = data.str("flw_ref")
        return Result.success(
            FlutterwaveVerifiedTransaction(
                transactionId = txId,
                txRef = txRef,
                amountNgn = amount,
                currency = currency,
                status = txStatus,
                paymentType = paymentType,
                flwRef = flwRef
            )
        )
    }

    internal fun parseVirtualAccountResponse(
        jsonBody: String,
        fallbackAccountName: String,
        isPermanent: Boolean,
        expectedAmountNgn: Double
    ): Result<FlutterwaveVirtualAccount> {
        val json = parseJsonMapOrNull(jsonBody)
            ?: return Result.failure(IllegalStateException("Invalid response from Flutterwave."))
        if (json.str("status") != "success") {
            return Result.failure(IllegalStateException(extractErrorMessage(json, 400)))
        }
        val data = json.obj("data")
            ?: return Result.failure(IllegalStateException("Flutterwave did not return virtual account details."))
        val accountNumber = data.str("account_number")
        if (accountNumber.length < 10) {
            return Result.failure(IllegalStateException("Flutterwave did not return a valid virtual account number."))
        }
        val bankName = data.str("bank_name").ifBlank { "Flutterwave Partner Bank" }
        val returnedAmount = data.doubleVal("amount")?.takeIf { it.isFinite() && it > 0.0 } ?: expectedAmountNgn
        return Result.success(
            FlutterwaveVirtualAccount(
                bankName = bankName,
                accountNumber = accountNumber,
                accountName = fallbackAccountName.take(120),
                orderRef = data.str("order_ref"),
                flwRef = data.str("flw_ref"),
                isPermanent = isPermanent,
                expectedAmountNgn = if (isPermanent) 0.0 else returnedAmount,
                expiryDate = data.str("expiry_date"),
                note = data.str("note")
            )
        )
    }

    internal fun parseCustomerTransactionsResponse(jsonBody: String): Result<List<FlutterwaveVerifiedTransaction>> {
        val json = parseJsonMapOrNull(jsonBody)
            ?: return Result.failure(IllegalStateException("Invalid transaction list from Flutterwave."))
        if (json.str("status") != "success") {
            return Result.failure(IllegalStateException(extractErrorMessage(json, 400)))
        }
        val rawList = json["data"] as? List<*> ?: return Result.success(emptyList())
        val valid = mutableListOf<FlutterwaveVerifiedTransaction>()
        for (entry in rawList) {
            @Suppress("UNCHECKED_CAST")
            val item = entry as? Map<String, Any?> ?: continue
            val txStatus = item.str("status").lowercase()
            val currency = item.str("currency").uppercase()
            val amount = item.doubleVal("amount") ?: continue
            val txRef = item.str("tx_ref")
            val txId = item.idString("id")
            if (txStatus != "successful" || currency != "NGN") continue
            if (!amount.isFinite() || amount < 100.0 || amount > 10_000_000.0) continue
            if (txRef.length < 3 || txId.isBlank()) continue
            valid.add(
                FlutterwaveVerifiedTransaction(
                    transactionId = txId,
                    txRef = txRef,
                    amountNgn = amount,
                    currency = currency,
                    status = txStatus,
                    paymentType = item.str("payment_type").ifBlank { "bank_transfer" },
                    flwRef = item.str("flw_ref")
                )
            )
        }
        return Result.success(valid)
    }

    private fun parseJsonMapOrNull(body: String): Map<String, Any?>? = try {
        if (body.isBlank()) null else mapAdapter.fromJson(body)
    } catch (_: Exception) {
        null
    }

    private fun Map<String, Any?>?.str(key: String): String =
        (this?.get(key) as? String)?.trim().orEmpty()

    private fun Map<String, Any?>?.idString(key: String): String = when (val raw = this?.get(key)) {
        is Number -> raw.toLong().toString()
        is String -> raw.trim()
        else -> ""
    }

    private fun Map<String, Any?>?.doubleVal(key: String): Double? = when (val raw = this?.get(key)) {
        is Number -> raw.toDouble()
        is String -> raw.toDoubleOrNull()
        else -> null
    }

    @Suppress("UNCHECKED_CAST")
    private fun Map<String, Any?>?.obj(key: String): Map<String, Any?>? =
        this?.get(key) as? Map<String, Any?>

    internal fun extractErrorMessage(
        json: Map<String, Any?>?,
        httpCode: Int,
        proxyConfigured: Boolean = FlutterwaveConfig.isProxyConfigured(),
        isTransactionLookup: Boolean = false
    ): String {
        val primaryMsg = FlutterwaveConfig.redactSecretsFromMessage(
            json.str("message").ifBlank { json.str("error") }
        )
        val detailMsg = FlutterwaveConfig.redactSecretsFromMessage(
            json.obj("data").str("complete_message")
        )
        val combinedMsg = when {
            detailMsg.isNotBlank() && primaryMsg.isNotBlank() &&
                !primaryMsg.contains(detailMsg, ignoreCase = true) -> "$primaryMsg: $detailMsg"
            detailMsg.isNotBlank() -> detailMsg
            else -> primaryMsg
        }
        return when {
            combinedMsg.isNotBlank() -> combinedMsg
            httpCode == 401 && proxyConfigured ->
                "Flutterwave proxy rejected the request (HTTP 401). Check FLUTTERWAVE_PROXY_SECRET in AI Studio Secrets and the secret key in your proxy script."
            httpCode == 401 ->
                "Flutterwave rejected the API key. Check FLUTTERWAVE_SECRET_KEY in AI Studio Secrets."
            httpCode == 403 && proxyConfigured ->
                "Flutterwave proxy blocked the request (HTTP 403). Check IP whitelisting on Flutterwave and FLUTTERWAVE_PROXY_SECRET."
            httpCode == 403 ->
                "Flutterwave blocked this payout (HTTP 403). Ensure your server IP is whitelisted for transfers on Flutterwave."
            httpCode == 404 && isTransactionLookup ->
                "Flutterwave transaction not found yet. If you just paid, wait a moment and try again."
            httpCode == 404 && proxyConfigured ->
                "Flutterwave proxy endpoint not found (HTTP 404). Verify FLUTTERWAVE_PROXY_URL in AI Studio Secrets."
            httpCode == 404 ->
                "Requested Flutterwave endpoint was not found (HTTP 404)."
            else -> "Flutterwave request failed (HTTP $httpCode)."
        }
    }
}
