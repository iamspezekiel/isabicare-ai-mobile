package com.example.domain.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val dateOfBirth: String = "",
    val gender: String = "",
    val height: String = "",
    val weight: String = "",
    val bloodType: String = "",
    val genotype: String = "",
    val organDonor: String = "",
    val allergies: String = "",
    val medicalConditions: String = "",
    val currentMedications: String = "",
    val primaryDoctorContact: String = "",
    val insuranceProvider: String = "",
    val policyNumber: String = "",
    val additionalMedicalNotes: String = "",
    val primaryHospitalName: String = "",
    val primaryHospitalNumber: String = "",
    val otherMedicalInfo: String = "",
    val emergencyContactName: String = "",
    val emergencyContactPhone: String = "",
    val emergencyContactRelation: String = "",
    val shareLocationInSos: Boolean = true,
    val subscriptionTier: String = "free",
    val biometricUnlockEnabled: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class AccountInfoUpdate(
    val fullName: String,
    val phone: String,
    val dateOfBirth: String,
    val gender: String,
    val height: String = "",
    val weight: String = "",
    val bloodType: String,
    val genotype: String = "",
    val organDonor: String = "",
    val allergies: String = "",
    val medicalConditions: String = "",
    val currentMedications: String = "",
    val primaryDoctorContact: String = "",
    val insuranceProvider: String = "",
    val policyNumber: String = "",
    val additionalMedicalNotes: String = "",
    val primaryHospitalName: String = "",
    val primaryHospitalNumber: String = "",
    val otherMedicalInfo: String = ""
)

@Keep
@IgnoreExtraProperties
data class LoginActivityEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val deviceName: String = "",
    val osVersion: String = "",
    val appVersion: String = "",
    val signInMethod: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class BmiSummary(
    val bmi: Double,
    val category: String,
    val formattedBmi: String
)

object BodyMetricsHelper {
    private val FEET_INCHES_REGEX = Regex("""^\s*(\d+(?:\.\d+)?)\s*(?:'|ft|feet)\s*(\d+(?:\.\d+)?)?\s*(?:"|in|inches)?\s*$""", RegexOption.IGNORE_CASE)
    private val METERS_REGEX = Regex("""^\s*(\d+(?:\.\d+)?)\s*m(?:eters?)?\s*$""", RegexOption.IGNORE_CASE)
    private val CM_REGEX = Regex("""^\s*(\d+(?:\.\d+)?)\s*(?:cm|centimeters?)?\s*$""", RegexOption.IGNORE_CASE)
    private val LBS_REGEX = Regex("""^\s*(\d+(?:\.\d+)?)\s*(?:lb|lbs|pounds?)\s*$""", RegexOption.IGNORE_CASE)
    private val KG_REGEX = Regex("""^\s*(\d+(?:\.\d+)?)\s*(?:kg|kgs|kilograms?)?\s*$""", RegexOption.IGNORE_CASE)

    fun parseHeightCm(raw: String): Double? {
        val text = raw.trim()
        if (text.isEmpty()) return null

        FEET_INCHES_REGEX.matchEntire(text)?.let { match ->
            val feet = match.groupValues[1].toDoubleOrNull() ?: return null
            val inches = match.groupValues[2].toDoubleOrNull() ?: 0.0
            val cm = (feet * 12.0 + inches) * 2.54
            return cm.takeIf { it in 40.0..272.0 }
        }
        METERS_REGEX.matchEntire(text)?.let { match ->
            val meters = match.groupValues[1].toDoubleOrNull() ?: return null
            val cm = meters * 100.0
            return cm.takeIf { it in 40.0..272.0 }
        }
        CM_REGEX.matchEntire(text)?.let { match ->
            val value = match.groupValues[1].toDoubleOrNull() ?: return null
            val cm = if (value in 0.4..2.72) value * 100.0 else value
            return cm.takeIf { it in 40.0..272.0 }
        }
        return null
    }

    fun parseWeightKg(raw: String): Double? {
        val text = raw.trim()
        if (text.isEmpty()) return null

        LBS_REGEX.matchEntire(text)?.let { match ->
            val lbs = match.groupValues[1].toDoubleOrNull() ?: return null
            val kg = lbs * 0.45359237
            return kg.takeIf { it in 2.0..500.0 }
        }
        KG_REGEX.matchEntire(text)?.let { match ->
            val kg = match.groupValues[1].toDoubleOrNull() ?: return null
            return kg.takeIf { it in 2.0..500.0 }
        }
        return null
    }

    fun normalizeHeightInput(raw: String): String {
        val trimmed = raw.trim().take(32)
        if (trimmed.isEmpty()) return ""
        val bareNumber = trimmed.toDoubleOrNull()
        return if (bareNumber != null && bareNumber in 40.0..272.0) {
            val formatted = if (bareNumber % 1.0 == 0.0) bareNumber.toInt().toString() else "%.1f".format(java.util.Locale.US, bareNumber)
            "$formatted cm"
        } else {
            trimmed
        }
    }

    fun normalizeWeightInput(raw: String): String {
        val trimmed = raw.trim().take(32)
        if (trimmed.isEmpty()) return ""
        val bareNumber = trimmed.toDoubleOrNull()
        return if (bareNumber != null && bareNumber in 2.0..500.0) {
            val formatted = if (bareNumber % 1.0 == 0.0) bareNumber.toInt().toString() else "%.1f".format(java.util.Locale.US, bareNumber)
            "$formatted kg"
        } else {
            trimmed
        }
    }

    fun computeBmiSummary(heightRaw: String, weightRaw: String): BmiSummary? {
        val heightCm = parseHeightCm(heightRaw) ?: return null
        val weightKg = parseWeightKg(weightRaw) ?: return null
        val heightM = heightCm / 100.0
        val bmi = weightKg / (heightM * heightM)
        if (bmi.isNaN() || bmi.isInfinite() || bmi <= 0.0) return null
        val category = when {
            bmi < 18.5 -> "Underweight"
            bmi < 25.0 -> "Healthy"
            bmi < 30.0 -> "Overweight"
            else -> "Obese"
        }
        return BmiSummary(
            bmi = bmi,
            category = category,
            formattedBmi = "%.1f".format(java.util.Locale.US, bmi)
        )
    }
}

enum class SubscriptionTier(
    val id: String,
    val title: String,
    val priceNgn: String,
    val playProductId: String?,
    val perks: List<String>
) {
    FREE(
        id = "free",
        title = "IsabiCare Basic",
        priceNgn = "₦0 / month",
        playProductId = null,
        perks = listOf(
            "Interactive health facility map",
            "Emergency 112 triage & SOS",
            "Basic activity & sleep tracking",
            "NGN Emergency Wallet"
        )
    ),
    PLUS(
        id = "plus",
        title = "IsabiCare Plus",
        priceNgn = "₦2,500 / month",
        playProductId = "isabicare_plus_monthly",
        perks = listOf(
            "Priority AI Health Assistant",
            "Unlimited AI Weekly Activity Insights",
            "Zero fee P2P emergency transfers",
            "Dedicated emergency SOS alerts"
        )
    );

    val isPaid: Boolean
        get() = playProductId != null

    companion object {
        val paidProductIds: List<String>
            get() = entries.mapNotNull { it.playProductId }

        fun fromId(raw: String?): SubscriptionTier =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: FREE

        fun fromPlayProductId(productId: String?): SubscriptionTier? =
            if (productId.isNullOrBlank()) null
            else entries.firstOrNull { it.playProductId.equals(productId, ignoreCase = true) }
    }
}

enum class AppThemeMode(val key: String, val label: String) {
    SYSTEM("system", "System Default"),
    LIGHT("light", "Light Mode"),
    DARK("dark", "Dark Mode");

    companion object {
        fun fromKey(key: String?): AppThemeMode = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class AppLanguage(val key: String, val label: String) {
    ENGLISH("en", "English"),
    PIDGIN("pcm", "Nigerian Pidgin"),
    YORUBA("yo", "Yorùbá"),
    IGBO("ig", "Igbo"),
    HAUSA("ha", "Hausa");

    companion object {
        fun fromKey(key: String?): AppLanguage = entries.firstOrNull { it.key == key } ?: ENGLISH
    }
}
