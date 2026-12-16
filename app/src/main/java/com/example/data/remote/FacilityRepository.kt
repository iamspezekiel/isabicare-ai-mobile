package com.example.data.remote

import android.content.Context
import com.example.data.local.LocalFacilityDao
import com.example.data.local.LocalFacilityEntity
import com.example.data.local.PendingSyncActionEntity
import com.example.data.local.PendingSyncDao
import com.example.domain.model.EmergencyCategory
import com.example.domain.model.Facility
import com.example.domain.model.FacilitySubmissionInput
import com.example.domain.model.FacilityType
import com.example.util.GeoUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject

enum class FacilitySubmitOutcome {
    SYNCED_TO_CLOUD,
    QUEUED_FOR_SYNC,
    SAVED_LOCALLY_ONLY
}

class FacilityRepository(
    private val context: Context,
    private val facilityDao: LocalFacilityDao,
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val pendingSyncDao: PendingSyncDao? = null,
    private val isOnlineProvider: () -> Boolean = { true }
) {
    private val assetFiles = listOf(
        "LagosFacilities.json",
        "CrossRiverFacilities.json",
        "AkwaIbomFacilities.json",
        "RiversFacilities.json"
    )

    fun observeFacilities(): Flow<List<Facility>> =
        facilityDao.observeAll().map { entities ->
            entities.map { entity ->
                Facility(
                    id = entity.id,
                    name = entity.name,
                    type = FacilityType.fromRaw(entity.typeName),
                    address = entity.address,
                    state = entity.state,
                    latitude = entity.latitude,
                    longitude = entity.longitude,
                    phone = entity.phone,
                    openingHours = entity.openingHours,
                    services = entity.servicesCsv
                        .split(",")
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                )
            }
        }

    suspend fun ensureBundledFacilitiesLoaded() = withContext(Dispatchers.IO) {
        val seedPrefs = context.getSharedPreferences(SEED_PREFS_NAME, Context.MODE_PRIVATE)
        val seededVersion = seedPrefs.getInt(KEY_BUNDLED_VERSION, 0)
        if (seededVersion >= BUNDLED_DATASET_VERSION && facilityDao.count() > 0) {
            return@withContext
        }
        val parsed = mutableListOf<LocalFacilityEntity>()
        for (fileName in assetFiles) {
            try {
                val jsonText = context.assets.open(fileName).bufferedReader().use { it.readText() }
                parsed += parseFacilitiesJson(jsonText)
            } catch (_: Exception) {
                // Skip malformed asset cleanly
            }
        }
        if (parsed.isNotEmpty()) {
            facilityDao.replaceBundledFacilities(parsed)
            seedPrefs.edit().putInt(KEY_BUNDLED_VERSION, BUNDLED_DATASET_VERSION).apply()
        }
    }

    suspend fun clearLocalUserCache(clearPendingSyncQueue: Boolean = false) = withContext(Dispatchers.IO) {
        facilityDao.clearUserSubmissions()
        if (clearPendingSyncQueue) {
            pendingSyncDao?.clearAll()
        }
    }

    fun findNearestEmergencyFacility(
        facilities: List<Facility>,
        userLat: Double,
        userLng: Double,
        category: EmergencyCategory
    ): Facility? {
        val candidates = facilities.filter { facility ->
            when (category) {
                EmergencyCategory.MATERNITY_LABOUR ->
                    facility.type == FacilityType.HOSPITAL ||
                        facility.type == FacilityType.CLINIC ||
                        facility.services.any {
                            it.contains("maternity", ignoreCase = true) ||
                                it.contains("labour", ignoreCase = true) ||
                                it.contains("antenatal", ignoreCase = true)
                        }
                EmergencyCategory.ACCIDENT_INJURY ->
                    facility.type == FacilityType.HOSPITAL ||
                        facility.type == FacilityType.SPECIALIST_CENTER ||
                        facility.services.any {
                            it.contains("emergency", ignoreCase = true) ||
                                it.contains("trauma", ignoreCase = true)
                        }
                EmergencyCategory.OTHER_MEDICAL ->
                    facility.type == FacilityType.HOSPITAL ||
                        facility.type == FacilityType.CLINIC ||
                        facility.type == FacilityType.SPECIALIST_CENTER
            }
        }
        return candidates.minByOrNull { GeoUtils.haversineKm(userLat, userLng, it.latitude, it.longitude) }
    }

    suspend fun submitFacility(
        input: FacilitySubmissionInput,
        fallbackLat: Double = 6.5244,
        fallbackLng: Double = 3.3792,
        cacheLocally: Boolean = true,
        allowCloudSync: Boolean = true
    ): Result<FacilitySubmitOutcome> {
        val submissionId = "sub_${System.currentTimeMillis()}"
        val docPath = "facility_submissions/$submissionId"
        return try {
            val uid = auth.currentUser?.uid
            val name = input.name.trim().take(140)
            val address = input.address.trim().take(300)
            val services = input.services.trim().take(500)
            val phone = input.phone.trim().take(40)
            val openingHours = input.openingHours.trim().ifBlank { "24/7" }.take(80)
            val submitterName = input.submitterName.trim().take(100)
            val submitterEmail = input.submitterEmail.trim().take(160)

            var outcome = FacilitySubmitOutcome.SAVED_LOCALLY_ONLY

            if (uid != null) {
                if (allowCloudSync && isOnlineProvider()) {
                    try {
                        val payload = mutableMapOf<String, Any>(
                            "userId" to uid,
                            "name" to name,
                            "address" to address,
                            "facilityType" to input.facilityType.displayName.take(60),
                            "services" to services,
                            "openingHours" to openingHours,
                            "submitterName" to submitterName,
                            "submitterEmail" to submitterEmail,
                            "status" to "pending",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        if (phone.isNotBlank()) {
                            payload["phone"] = phone
                        }
                        db.collection("facility_submissions").document(submissionId).set(payload).await()
                        outcome = FacilitySubmitOutcome.SYNCED_TO_CLOUD
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        queueFacilitySubmission(
                            uid = uid,
                            submissionId = submissionId,
                            name = name,
                            address = address,
                            facilityType = input.facilityType.displayName.take(60),
                            services = services,
                            phone = phone,
                            openingHours = openingHours,
                            submitterName = submitterName,
                            submitterEmail = submitterEmail
                        )
                        outcome = FacilitySubmitOutcome.QUEUED_FOR_SYNC
                    }
                } else {
                    queueFacilitySubmission(
                        uid = uid,
                        submissionId = submissionId,
                        name = name,
                        address = address,
                        facilityType = input.facilityType.displayName.take(60),
                        services = services,
                        phone = phone,
                        openingHours = openingHours,
                        submitterName = submitterName,
                        submitterEmail = submitterEmail
                    )
                    outcome = FacilitySubmitOutcome.QUEUED_FOR_SYNC
                }
            }

            if (cacheLocally || outcome == FacilitySubmitOutcome.QUEUED_FOR_SYNC) {
                facilityDao.insert(
                    LocalFacilityEntity(
                        id = "local_$submissionId",
                        name = name,
                        typeName = input.facilityType.displayName,
                        address = address,
                        state = "Community",
                        latitude = fallbackLat,
                        longitude = fallbackLng,
                        phone = phone,
                        openingHours = openingHours,
                        servicesCsv = services
                    )
                )
            }
            Result.success(outcome)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun queueFacilitySubmission(
        uid: String,
        submissionId: String,
        name: String,
        address: String,
        facilityType: String,
        services: String,
        phone: String,
        openingHours: String,
        submitterName: String,
        submitterEmail: String
    ) {
        val dao = pendingSyncDao ?: return
        val json = JSONObject().apply {
            put("submissionId", submissionId)
            put("name", name)
            put("address", address)
            put("facilityType", facilityType)
            put("services", services)
            put("phone", phone)
            put("openingHours", openingHours)
            put("submitterName", submitterName)
            put("submitterEmail", submitterEmail)
        }.toString()
        dao.insert(
            PendingSyncActionEntity(
                userId = uid,
                actionType = ACTION_FACILITY_SUBMISSION,
                payloadJson = json
            )
        )
    }

    suspend fun syncPendingSubmissions(): Int = withContext(Dispatchers.IO) {
        val dao = pendingSyncDao ?: return@withContext 0
        val uid = auth.currentUser?.uid ?: return@withContext 0
        if (!isOnlineProvider()) return@withContext 0

        val pending = dao.getByType(ACTION_FACILITY_SUBMISSION)
        var syncedCount = 0
        for (item in pending) {
            if (item.userId != uid) continue
            try {
                val obj = JSONObject(item.payloadJson)
                val submissionId = obj.getString("submissionId")
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "name" to obj.getString("name"),
                    "address" to obj.getString("address"),
                    "facilityType" to obj.getString("facilityType"),
                    "services" to obj.getString("services"),
                    "openingHours" to obj.optString("openingHours", "24/7"),
                    "submitterName" to obj.getString("submitterName"),
                    "submitterEmail" to obj.getString("submitterEmail"),
                    "status" to "pending",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val phone = obj.optString("phone", "")
                if (phone.isNotBlank()) {
                    payload["phone"] = phone
                }
                db.collection("facility_submissions").document(submissionId).set(payload).await()
                dao.deleteById(item.id)
                syncedCount++
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keep queued for next sync attempt
            }
        }
        syncedCount
    }

    companion object {
        const val ACTION_FACILITY_SUBMISSION = "FACILITY_SUBMISSION"
        private const val SEED_PREFS_NAME = "isabicare_facility_seed"
        private const val KEY_BUNDLED_VERSION = "bundled_version"
        private const val BUNDLED_DATASET_VERSION = 4

        private val facilityListAdapter by lazy {
            val moshi = Moshi.Builder().build()
            val mapType = Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
            val listType = Types.newParameterizedType(List::class.java, mapType)
            moshi.adapter<List<Map<String, Any?>>>(listType)
        }

        internal fun parseFacilitiesJson(jsonText: String): List<LocalFacilityEntity> {
            val rawList = facilityListAdapter.fromJson(jsonText).orEmpty()
            val parsed = ArrayList<LocalFacilityEntity>(rawList.size)
            for (obj in rawList) {
                val id = (obj["id"] as? String)?.trim().orEmpty()
                val name = (obj["name"] as? String)?.trim().orEmpty()
                val typeName = (obj["type"] as? String)?.trim().orEmpty()
                val address = (obj["address"] as? String)?.trim().orEmpty()
                if (id.isEmpty() || name.isEmpty() || typeName.isEmpty() || address.isEmpty()) {
                    continue
                }

                val coordsMap = obj["coordinates"] as? Map<*, *>
                val lat = (obj["latitude"] as? Number)?.toDouble()
                    ?: (coordsMap?.get("lat") as? Number)?.toDouble()
                    ?: Double.NaN
                val lng = (obj["longitude"] as? Number)?.toDouble()
                    ?: (coordsMap?.get("lng") as? Number)?.toDouble()
                    ?: Double.NaN
                if (!lat.isFinite() || !lng.isFinite()) {
                    continue
                }

                val rawServices = obj["services"] as? List<*>
                val servicesList = rawServices
                    ?.mapNotNull { (it as? String)?.trim()?.takeIf { s -> s.isNotEmpty() } }
                    .orEmpty()

                val openingHours = (obj["openingHours"] as? String)?.trim().orEmpty().ifEmpty { "24/7" }
                val state = (obj["state"] as? String)?.trim().orEmpty().ifEmpty { "Nigeria" }
                val phone = (obj["phone"] as? String)?.trim().orEmpty()

                parsed += LocalFacilityEntity(
                    id = id,
                    name = name,
                    typeName = typeName,
                    address = address,
                    state = state,
                    latitude = lat,
                    longitude = lng,
                    phone = phone,
                    openingHours = openingHours,
                    servicesCsv = servicesList.joinToString(",")
                )
            }
            return parsed
        }
    }
}
