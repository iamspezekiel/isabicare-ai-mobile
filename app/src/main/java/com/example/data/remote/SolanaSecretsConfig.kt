package com.example.data.remote

import com.example.BuildConfig
import java.net.URI
import java.util.concurrent.TimeUnit
import kotlin.math.roundToLong
import okhttp3.OkHttpClient

/**
 * Centralizes BuildConfig access, validation, and log redaction for Solana Mainnet RPC secrets.
 * Never log [solanaRpcUrl] directly; always pass URLs/messages through [sanitizeUrlForLogs]
 * or [redactSecretsFromMessage].
 */
object SolanaSecretsConfig {
    const val USDC_MAINNET_MINT = "EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1v"
    const val SOL_WRAPPED_MINT = "So11111111111111111111111111111111111111112"
    const val SOLANA_MAINNET_CHAIN = "solana:mainnet"
    const val LAMPORTS_PER_SOL = 1_000_000_000L
    const val USDC_MICRO_PER_UNIT = 1_000_000L
    const val USDC_DECIMALS = 6

    val solanaRpcUrl: String
        get() = BuildConfig.SOLANA_RPC_URL.trim()

    fun isValidRpcUrl(value: String): Boolean {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return false
        if (trimmed.contains("YOUR_SOLANA_RPC_URL", ignoreCase = true)) return false
        return try {
            val uri = URI(trimmed)
            uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }

    fun isRpcConfigured(): Boolean = isValidRpcUrl(solanaRpcUrl)

    fun sanitizeUrlForLogs(url: String): String {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return "<empty>"
        return try {
            val uri = URI(trimmed)
            val host = uri.host ?: return "<invalid-url>"
            val scheme = uri.scheme ?: "https"
            val hasQuery = !uri.rawQuery.isNullOrBlank()
            if (hasQuery) "$scheme://$host/?[redacted]" else "$scheme://$host${uri.rawPath ?: ""}"
        } catch (_: Exception) {
            "<redacted-url>"
        }
    }

    fun redactSecretsFromMessage(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        var cleaned = raw
        val rpc = solanaRpcUrl
        if (rpc.isNotBlank()) {
            cleaned = cleaned.replace(rpc, sanitizeUrlForLogs(rpc))
        }
        cleaned = cleaned.replace(Regex("(?i)(api[-_]?key|token|secret|authorization)=[^&\\s]+"), "$1=[redacted]")
        cleaned = cleaned.replace(Regex("(?i)Bearer\\s+[A-Za-z0-9._\\-]+"), "Bearer [redacted]")
        return cleaned
    }

    fun solToLamports(amountSol: Double): Long {
        require(amountSol.isFinite() && amountSol > 0.0) { "Enter a valid positive SOL amount." }
        val lamports = (amountSol * LAMPORTS_PER_SOL.toDouble()).roundToLong()
        require(lamports > 0L) { "Amount is below 1 lamport." }
        return lamports
    }

    fun lamportsToSol(lamports: Long): Double {
        if (lamports <= 0L) return 0.0
        return lamports.toDouble() / LAMPORTS_PER_SOL.toDouble()
    }

    fun usdcToMicroUnits(amountUsdc: Double): Long {
        require(amountUsdc.isFinite() && amountUsdc > 0.0) { "Enter a valid positive USDC amount." }
        val micro = (amountUsdc * USDC_MICRO_PER_UNIT.toDouble()).roundToLong()
        require(micro > 0L) { "Amount is below 0.000001 USDC." }
        return micro
    }

    fun microUnitsToUsdc(microUnits: Long): Double {
        if (microUnits <= 0L) return 0.0
        return microUnits.toDouble() / USDC_MICRO_PER_UNIT.toDouble()
    }

    /**
     * Dedicated OkHttpClient with NO body/header logging interceptors so Helius API keys
     * and Dynamic Bearer JWTs are never written to Logcat.
     */
    val secureHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .build()
    }
}
