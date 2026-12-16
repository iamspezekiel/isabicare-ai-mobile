package com.example.domain.model

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R

enum class FacilityType(
    val displayName: String,
    @DrawableRes val illustrationRes: Int,
    val markerColor: Color
) {
    HOSPITAL("Hospital", R.drawable.facility_hospital, Color(0xFFEF4444)),
    CLINIC("Clinic", R.drawable.facility_clinic, Color(0xFF3B82F6)),
    PHARMACY("Pharmacy", R.drawable.facility_pharmacy, Color(0xFF10B981)),
    DIAGNOSTIC_CENTER("Diagnostic Center", R.drawable.facility_diagnostic, Color(0xFF9333EA)),
    DENTAL_CLINIC("Dental Clinic", R.drawable.facility_dental, Color(0xFF06B6D4)),
    OPTICAL_CENTER("Optical Center", R.drawable.facility_optical, Color(0xFF4F46E5)),
    GYM("Gym", R.drawable.facility_gym, Color(0xFFF97316)),
    SPA("Spa", R.drawable.facility_spa, Color(0xFFEC4899)),
    SPECIALIST_CENTER("Specialist Center", R.drawable.facility_specialist, Color(0xFFDC2626)),
    PHYSIOTHERAPY_CLINIC("Physiotherapy Clinic", R.drawable.facility_physiotherapy, Color(0xFF0D9488));

    companion object {
        fun fromRaw(raw: String?): FacilityType {
            if (raw.isNullOrBlank()) return CLINIC
            return entries.firstOrNull {
                it.displayName.equals(raw.trim(), ignoreCase = true) ||
                    it.name.equals(raw.trim(), ignoreCase = true)
            } ?: CLINIC
        }
    }
}

data class Facility(
    val id: String,
    val name: String,
    val type: FacilityType,
    val address: String,
    val state: String,
    val latitude: Double,
    val longitude: Double,
    val phone: String = "",
    val openingHours: String = "24/7",
    val services: List<String> = emptyList()
)

data class FacilitySubmissionInput(
    val name: String,
    val address: String,
    val facilityType: FacilityType,
    val services: String,
    val phone: String,
    val openingHours: String,
    val submitterName: String,
    val submitterEmail: String
)

enum class EmergencyCategory(val label: String) {
    ACCIDENT_INJURY("Accident / Injury"),
    MATERNITY_LABOUR("Maternity / Labour"),
    OTHER_MEDICAL("Other Medical Emergency")
}

enum class MapViewMode(val label: String) {
    STANDARD_2D("2D Map"),
    SATELLITE("Satellite"),
    EARTH_3D("3D Earth")
}
