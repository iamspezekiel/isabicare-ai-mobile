package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "isabicare_prefs")

enum class CryptoWalletProvider(val key: String) {
    NONE("none"),
    LOCAL_KEYPAIR("local_keypair"),
    MWA("mwa"),
    WATCH_ONLY("watch_only");

    companion object {
        fun fromKey(raw: String?): CryptoWalletProvider = when (raw) {
            "local_keypair", "dynamic_keypair" -> LOCAL_KEYPAIR
            "mwa" -> MWA
            "watch_only", "dynamic_watch" -> WATCH_ONLY
            else -> NONE
        }
    }
}

data class CryptoWalletConnection(
    val address: String,
    val provider: CryptoWalletProvider,
    val label: String,
    val mwaAuthToken: String? = null
)

data class VirtualAccountMeta(
    val orderRef: String,
    val flwRef: String,
    val isPermanent: Boolean,
    val expectedAmountNgn: Double = 0.0,
    val expiryDate: String = "",
    val expiresAtMs: Long = 0L
)

data class PendingWithdrawalMeta(
    val txId: String,
    val transferId: String,
    val reference: String,
    val amountKobo: Long,
    val bankName: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

class PreferencesManager(context: Context) {
    private val appContext = context.applicationContext

    /**
     * Strictly hardware-backed EncryptedSharedPreferences for cryptographic secrets (Solana private keys).
     * Never falls back to plaintext SharedPreferences. If Keystore state was corrupted after backup/restore,
     * attempts a single clean reset of the encrypted prefs file before returning null.
     */
    private val strictEncryptedPrefs: SharedPreferences? by lazy {
        createEncryptedPrefs(SECURE_KEYS_FILE) ?: run {
            runCatching { appContext.deleteSharedPreferences(SECURE_KEYS_FILE) }
            createEncryptedPrefs(SECURE_KEYS_FILE)
        }
    }

    /**
     * Non-secret session metadata (unlock timestamps, virtual account display labels, FCM token).
     * Prefers EncryptedSharedPreferences and falls back only for non-secret session metadata.
     */
    private val encryptedPrefs: SharedPreferences by lazy {
        createEncryptedPrefs(SECURE_SESSION_FILE)
            ?: appContext.getSharedPreferences("isabicare_session_meta", Context.MODE_PRIVATE)
    }

    private fun createEncryptedPrefs(fileName: String): SharedPreferences? = try {
        val masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)
        EncryptedSharedPreferences.create(
            fileName,
            masterKeyAlias,
            appContext,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (_: Exception) {
        null
    }

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val OFFLINE_CACHE_ENABLED = booleanPreferencesKey("offline_cache_enabled")
        val MANUAL_OFFLINE_MODE = booleanPreferencesKey("manual_offline_mode")
        val LAST_SYNC_TIMESTAMP_MS = longPreferencesKey("last_sync_timestamp_ms")
        val SELECTED_AI_TOOL = stringPreferencesKey("selected_ai_tool")
        val PUSH_EMERGENCY_ENABLED = booleanPreferencesKey("push_emergency_enabled")
        val PUSH_WALLET_ENABLED = booleanPreferencesKey("push_wallet_enabled")
        val PUSH_HEALTH_ENABLED = booleanPreferencesKey("push_health_enabled")
        val PUSH_UPDATES_ENABLED = booleanPreferencesKey("push_updates_enabled")
        val AUTO_ACTIVITY_TRACKING_ENABLED = booleanPreferencesKey("auto_activity_tracking_enabled")
        val SLEEP_ALARM_DELAY_SECONDS = longPreferencesKey("sleep_alarm_delay_seconds")
        val SLEEP_ALARM_SOUND_ENABLED = booleanPreferencesKey("sleep_alarm_sound_enabled")
        val AUTO_SLEEP_DETECTION_ENABLED = booleanPreferencesKey("auto_sleep_detection_enabled")
        val AUTO_MOVEMENT_DETECTION_ENABLED = booleanPreferencesKey("auto_movement_detection_enabled")
        val STATIONARY_AUTO_END_SECONDS = longPreferencesKey("stationary_auto_end_seconds")
        val RECORD_GPS_ROUTES_ENABLED = booleanPreferencesKey("record_gps_routes_enabled")
        val CLOUD_ACTIVITY_SYNC_ENABLED = booleanPreferencesKey("cloud_activity_sync_enabled")
        val BATTERY_SAVER_TRACKING_ENABLED = booleanPreferencesKey("battery_saver_tracking_enabled")
    }

    val themeMode: Flow<AppThemeMode> = appContext.dataStore.data.map { prefs ->
        AppThemeMode.fromKey(prefs[Keys.THEME_MODE])
    }

    val language: Flow<AppLanguage> = appContext.dataStore.data.map { prefs ->
        AppLanguage.fromKey(prefs[Keys.LANGUAGE])
    }

    val notificationsEnabled: Flow<Boolean> = appContext.dataStore.data.map { prefs ->
        prefs[Keys.NOTIFICATIONS_ENABLED] ?: true
    }

    val offlineCacheEnabled: Flow<Boolean> = appContext.dataStore.data.map { prefs ->
        prefs[Keys.OFFLINE_CACHE_ENABLED] ?: true
    }

    val manualOfflineMode: Flow<Boolean> = appContext.dataStore.data.map { prefs ->
        prefs[Keys.MANUAL_OFFLINE_MODE] ?: false
    }

    val lastSyncTimestampMs: Flow<Long> = appContext.dataStore.data.map { prefs ->
        prefs[Keys.LAST_SYNC_TIMESTAMP_MS] ?: 0L
    }

    val selectedAiToolId: Flow<String?> = appContext.dataStore.data.map { prefs ->
        prefs[Keys.SELECTED_AI_TOOL]
    }

    val pushEmergencyEnabled: Flow<Boolean> = appContext.dataStore.data.map { prefs ->
        prefs[Keys.PUSH_EMERGENCY_ENABLED] ?: true
    }

    val pushWalletEnabled: Flow<Boolean> = appContext.dataStore.data.map { prefs ->
        prefs[Keys.PUSH_WALLET_ENABLED] ?: true
    }

    val pushHealthEnabled: Flow<Boolean> = appContext.dataStore.data.map { prefs ->
        prefs[Keys.PUSH_HEALTH_ENABLED] ?: true
    }

    val pushUpdatesEnabled: Flow<Boolean> = appContext.dataStore.data.map { prefs ->
        prefs[Keys.PUSH_UPDATES_ENABLED] ?: true
    }

    val autoActivityTrackingEnabled: Flow<Boolean> = appContext.dataStore.data.map { prefs ->
        prefs[Keys.AUTO_ACTIVITY_TRACKING_ENABLED] ?: false
    }

    val sleepAlarmDelaySeconds: Flow<Long> = appContext.dataStore.data.map { prefs ->
        (prefs[Keys.SLEEP_ALARM_DELAY_SECONDS] ?: 60L).coerceIn(30L, 3600L)
    }

    val sleepAlarmSoundEnabled: Flow<Boolean> = appContext.dataStore.data.map { prefs ->
        prefs[Keys.SLEEP_ALARM_SOUND_ENABLED] ?: true
    }

    val autoSleepDetectionEnabled: Flow<Boolean> = appContext.dataStore.data.map { prefs ->
        prefs[Keys.AUTO_SLEEP_DETECTION_ENABLED] ?: true
    }

    val autoMovementDetectionEnabled: Flow<Boolean> = appContext.dataStore.data.map { prefs ->
        prefs[Keys.AUTO_MOVEMENT_DETECTION_ENABLED] ?: true
    }

    val stationaryAutoEndSeconds: Flow<Long> = appContext.dataStore.data.map { prefs ->
        (prefs[Keys.STATIONARY_AUTO_END_SECONDS] ?: 120L).coerceIn(30L, 900L)
    }

    val recordGpsRoutesEnabled: Flow<Boolean> = appContext.dataStore.data.map { prefs ->
        prefs[Keys.RECORD_GPS_ROUTES_ENABLED] ?: true
    }

    val cloudActivitySyncEnabled: Flow<Boolean> = appContext.dataStore.data.map { prefs ->
        prefs[Keys.CLOUD_ACTIVITY_SYNC_ENABLED] ?: true
    }

    val batterySaverTrackingEnabled: Flow<Boolean> = appContext.dataStore.data.map { prefs ->
        prefs[Keys.BATTERY_SAVER_TRACKING_ENABLED] ?: true
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        appContext.dataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun setLanguage(lang: AppLanguage) {
        appContext.dataStore.edit { it[Keys.LANGUAGE] = lang.key }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        appContext.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setOfflineCacheEnabled(enabled: Boolean) {
        appContext.dataStore.edit { it[Keys.OFFLINE_CACHE_ENABLED] = enabled }
    }

    suspend fun setManualOfflineMode(enabled: Boolean) {
        appContext.dataStore.edit { it[Keys.MANUAL_OFFLINE_MODE] = enabled }
    }

    suspend fun setLastSyncTimestampMs(timestampMs: Long) {
        appContext.dataStore.edit { it[Keys.LAST_SYNC_TIMESTAMP_MS] = timestampMs }
    }

    suspend fun setSelectedAiToolId(toolId: String) {
        appContext.dataStore.edit { it[Keys.SELECTED_AI_TOOL] = toolId }
    }

    suspend fun setPushEmergencyEnabled(enabled: Boolean) {
        appContext.dataStore.edit { it[Keys.PUSH_EMERGENCY_ENABLED] = enabled }
    }

    suspend fun setPushWalletEnabled(enabled: Boolean) {
        appContext.dataStore.edit { it[Keys.PUSH_WALLET_ENABLED] = enabled }
    }

    suspend fun setPushHealthEnabled(enabled: Boolean) {
        appContext.dataStore.edit { it[Keys.PUSH_HEALTH_ENABLED] = enabled }
    }

    suspend fun setPushUpdatesEnabled(enabled: Boolean) {
        appContext.dataStore.edit { it[Keys.PUSH_UPDATES_ENABLED] = enabled }
    }

    suspend fun setAutoActivityTrackingEnabled(enabled: Boolean) {
        appContext.dataStore.edit { it[Keys.AUTO_ACTIVITY_TRACKING_ENABLED] = enabled }
    }

    suspend fun setSleepAlarmDelaySeconds(seconds: Long) {
        appContext.dataStore.edit { it[Keys.SLEEP_ALARM_DELAY_SECONDS] = seconds.coerceIn(30L, 3600L) }
    }

    suspend fun setSleepAlarmSoundEnabled(enabled: Boolean) {
        appContext.dataStore.edit { it[Keys.SLEEP_ALARM_SOUND_ENABLED] = enabled }
    }

    suspend fun setAutoSleepDetectionEnabled(enabled: Boolean) {
        appContext.dataStore.edit { it[Keys.AUTO_SLEEP_DETECTION_ENABLED] = enabled }
    }

    suspend fun setAutoMovementDetectionEnabled(enabled: Boolean) {
        appContext.dataStore.edit { it[Keys.AUTO_MOVEMENT_DETECTION_ENABLED] = enabled }
    }

    suspend fun setStationaryAutoEndSeconds(seconds: Long) {
        appContext.dataStore.edit { it[Keys.STATIONARY_AUTO_END_SECONDS] = seconds.coerceIn(30L, 900L) }
    }

    suspend fun setRecordGpsRoutesEnabled(enabled: Boolean) {
        appContext.dataStore.edit { it[Keys.RECORD_GPS_ROUTES_ENABLED] = enabled }
    }

    suspend fun setCloudActivitySyncEnabled(enabled: Boolean) {
        appContext.dataStore.edit { it[Keys.CLOUD_ACTIVITY_SYNC_ENABLED] = enabled }
    }

    suspend fun setBatterySaverTrackingEnabled(enabled: Boolean) {
        appContext.dataStore.edit { it[Keys.BATTERY_SAVER_TRACKING_ENABLED] = enabled }
    }

    fun saveFcmToken(token: String) {
        encryptedPrefs.edit().putString("fcm_device_token", token.trim()).apply()
    }

    fun getFcmToken(): String? =
        encryptedPrefs.getString("fcm_device_token", null)?.takeIf { it.isNotBlank() }

    // Encrypted session state for Wallet 5-minute sliding lock
    fun recordWalletUnlockActivity(uid: String) {
        encryptedPrefs.edit().putLong("wallet_last_active_$uid", System.currentTimeMillis()).apply()
    }

    fun isWalletSessionActive(uid: String, windowMs: Long = 5 * 60 * 1000L): Boolean {
        val lastActive = encryptedPrefs.getLong("wallet_last_active_$uid", 0L)
        if (lastActive == 0L) return false
        return (System.currentTimeMillis() - lastActive) < windowMs
    }

    fun lockWalletSession(uid: String) {
        encryptedPrefs.edit().remove("wallet_last_active_$uid").apply()
    }

    // Encrypted storage for Solana Mainnet wallet connection
    fun saveCryptoWalletConnection(
        uid: String,
        address: String,
        provider: CryptoWalletProvider,
        label: String,
        mwaAuthToken: String? = null
    ) {
        encryptedPrefs.edit()
            .putString("crypto_addr_$uid", address)
            .putString("crypto_provider_$uid", provider.key)
            .putString("crypto_label_$uid", label)
            .putString("crypto_mwa_token_$uid", mwaAuthToken.orEmpty())
            .apply()
    }

    fun getCryptoWalletConnection(uid: String): CryptoWalletConnection? {
        val addr = encryptedPrefs.getString("crypto_addr_$uid", null)?.takeIf { it.isNotBlank() } ?: return null
        val provider = CryptoWalletProvider.fromKey(encryptedPrefs.getString("crypto_provider_$uid", null))
        val label = encryptedPrefs.getString("crypto_label_$uid", null).orEmpty().ifBlank { "Solana Wallet" }
        val token = encryptedPrefs.getString("crypto_mwa_token_$uid", null)?.takeIf { it.isNotBlank() }
        return CryptoWalletConnection(address = addr, provider = provider, label = label, mwaAuthToken = token)
    }

    fun getConnectedSolanaAddress(uid: String): String? =
        getCryptoWalletConnection(uid)?.address

    fun saveEncryptedSolanaSecretKey(uid: String, secretKeyBase58: String) {
        val secureStore = strictEncryptedPrefs
            ?: throw IllegalStateException(
                "Android hardware Keystore encryption is unavailable on this device. Cannot store signing keys safely."
            )
        // Migrate/scrub any legacy key that might have existed in session prefs
        encryptedPrefs.edit().remove("sol_secret_b58_$uid").apply()
        secureStore.edit().putString("sol_secret_b58_$uid", secretKeyBase58).apply()
    }

    fun getEncryptedSolanaSecretKey(uid: String): String? {
        val secureStore = strictEncryptedPrefs ?: return null
        val fromStrict = secureStore.getString("sol_secret_b58_$uid", null)?.takeIf { it.isNotBlank() }
        if (fromStrict != null) return fromStrict
        // One-time migration from legacy encrypted session store if present
        val legacy = encryptedPrefs.getString("sol_secret_b58_$uid", null)?.takeIf { it.isNotBlank() }
        if (legacy != null) {
            secureStore.edit().putString("sol_secret_b58_$uid", legacy).apply()
            encryptedPrefs.edit().remove("sol_secret_b58_$uid").apply()
            return legacy
        }
        return null
    }

    fun getPrivateKeyFailedAttempts(uid: String): Int {
        val lockedUntil = getPrivateKeyLockoutUntilMs(uid)
        val now = System.currentTimeMillis()
        if (lockedUntil in 1..now) {
            resetPrivateKeyLockout(uid)
            return 0
        }
        return encryptedPrefs.getInt("pk_fail_count_$uid", 0)
    }

    fun getPrivateKeyLockoutUntilMs(uid: String): Long =
        encryptedPrefs.getLong("pk_lockout_until_$uid", 0L)

    fun recordPrivateKeyFailedAttempt(uid: String, maxAttempts: Int = 5, lockoutMs: Long = 5 * 60 * 1000L): Pair<Int, Long> {
        val nextCount = getPrivateKeyFailedAttempts(uid) + 1
        val lockUntil = if (nextCount >= maxAttempts) System.currentTimeMillis() + lockoutMs else 0L
        encryptedPrefs.edit()
            .putInt("pk_fail_count_$uid", nextCount)
            .putLong("pk_lockout_until_$uid", lockUntil)
            .apply()
        return nextCount to lockUntil
    }

    fun resetPrivateKeyLockout(uid: String) {
        encryptedPrefs.edit()
            .remove("pk_fail_count_$uid")
            .remove("pk_lockout_until_$uid")
            .apply()
    }

    fun clearCryptoWalletSession(uid: String) {
        strictEncryptedPrefs?.edit()?.remove("sol_secret_b58_$uid")?.apply()
        encryptedPrefs.edit()
            .remove("dyn_email_$uid")
            .remove("dyn_uid_$uid")
            .remove("dyn_jwt_$uid")
            .remove("dyn_sol_addr_$uid")
            .remove("crypto_addr_$uid")
            .remove("crypto_provider_$uid")
            .remove("crypto_label_$uid")
            .remove("crypto_mwa_token_$uid")
            .remove("sol_secret_b58_$uid")
            .apply()
    }

    fun saveVirtualAccountMeta(uid: String, meta: VirtualAccountMeta) {
        encryptedPrefs.edit()
            .putString("flw_va_order_ref_$uid", meta.orderRef)
            .putString("flw_va_flw_ref_$uid", meta.flwRef)
            .putBoolean("flw_va_is_perm_$uid", meta.isPermanent)
            .putString("flw_va_expected_amt_$uid", meta.expectedAmountNgn.toString())
            .putString("flw_va_expiry_$uid", meta.expiryDate)
            .putLong("flw_va_expires_at_ms_$uid", meta.expiresAtMs)
            .apply()
    }

    fun getVirtualAccountMeta(uid: String): VirtualAccountMeta? {
        val orderRef = encryptedPrefs.getString("flw_va_order_ref_$uid", null)?.takeIf { it.isNotBlank() }
            ?: return null
        val flwRef = encryptedPrefs.getString("flw_va_flw_ref_$uid", null).orEmpty()
        val isPerm = encryptedPrefs.getBoolean("flw_va_is_perm_$uid", false)
        val expectedAmt = encryptedPrefs.getString("flw_va_expected_amt_$uid", null)?.toDoubleOrNull() ?: 0.0
        val expiry = encryptedPrefs.getString("flw_va_expiry_$uid", null).orEmpty()
        val storedExpiresAtMs = encryptedPrefs.getLong("flw_va_expires_at_ms_$uid", 0L)
        return VirtualAccountMeta(
            orderRef = orderRef,
            flwRef = flwRef,
            isPermanent = isPerm,
            expectedAmountNgn = expectedAmt,
            expiryDate = expiry,
            expiresAtMs = if (isPerm) 0L else storedExpiresAtMs
        )
    }

    fun clearVirtualAccountMeta(uid: String) {
        encryptedPrefs.edit()
            .remove("flw_va_order_ref_$uid")
            .remove("flw_va_flw_ref_$uid")
            .remove("flw_va_is_perm_$uid")
            .remove("flw_va_expected_amt_$uid")
            .remove("flw_va_expiry_$uid")
            .remove("flw_va_expires_at_ms_$uid")
            .apply()
    }

    fun addPendingWithdrawal(uid: String, meta: PendingWithdrawalMeta) {
        val current = getPendingWithdrawals(uid).filterNot { it.txId == meta.txId } + meta
        savePendingWithdrawals(uid, current.takeLast(15))
    }

    fun getPendingWithdrawals(uid: String): List<PendingWithdrawalMeta> {
        val raw = encryptedPrefs.getString("flw_pending_wd_$uid", null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.lines().mapNotNull { line ->
            val parts = line.split("\t")
            if (parts.size < 6) return@mapNotNull null
            val amountKobo = parts[3].toLongOrNull() ?: return@mapNotNull null
            val createdAtMs = parts[5].toLongOrNull() ?: 0L
            if (parts[0].isBlank() || parts[1].isBlank()) return@mapNotNull null
            PendingWithdrawalMeta(
                txId = parts[0],
                transferId = parts[1],
                reference = parts[2],
                amountKobo = amountKobo,
                bankName = parts[4],
                createdAtMs = createdAtMs
            )
        }
    }

    fun removePendingWithdrawal(uid: String, txId: String) {
        val remaining = getPendingWithdrawals(uid).filterNot { it.txId == txId }
        savePendingWithdrawals(uid, remaining)
    }

    private fun savePendingWithdrawals(uid: String, items: List<PendingWithdrawalMeta>) {
        if (items.isEmpty()) {
            encryptedPrefs.edit().remove("flw_pending_wd_$uid").apply()
            return
        }
        val encoded = items.joinToString("\n") { item ->
            listOf(
                item.txId.replace("\t", "").replace("\n", ""),
                item.transferId.replace("\t", "").replace("\n", ""),
                item.reference.replace("\t", "").replace("\n", ""),
                item.amountKobo.toString(),
                item.bankName.replace("\t", " ").replace("\n", " "),
                item.createdAtMs.toString()
            ).joinToString("\t")
        }
        encryptedPrefs.edit().putString("flw_pending_wd_$uid", encoded).apply()
    }

    suspend fun clearLocalPreferences() {
        appContext.dataStore.edit { it.clear() }
        encryptedPrefs.edit().clear().apply()
        strictEncryptedPrefs?.edit()?.clear()?.apply()
    }

    private companion object {
        const val SECURE_SESSION_FILE = "isabicare_secure_session"
        const val SECURE_KEYS_FILE = "isabicare_secure_keys"
    }
}
