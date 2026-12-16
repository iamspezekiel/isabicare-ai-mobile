package com.example.data.remote

import com.example.domain.model.AccountInfoUpdate
import com.example.domain.model.LoginActivityEntry
import com.example.domain.model.SubscriptionTier
import com.example.domain.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class UserRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in with Google.")

    fun observeUserProfile(userId: String): Flow<UserProfile?> {
        val docRef = db.collection("users").document(userId)
        return docRef.snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    suspend fun ensureProfileExists(userId: String, displayName: String?, email: String?): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val docRef = db.collection("users").document(userId)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val safeName = displayName?.trim()?.take(120)?.ifBlank { null } ?: "IsabiCare Member"
                val safeEmail = email?.trim()?.take(200)?.ifBlank { null } ?: "member@isabicare.app"
                val payload = mapOf(
                    "userId" to uid,
                    "fullName" to safeName,
                    "email" to safeEmail,
                    "shareLocationInSos" to true,
                    "subscriptionTier" to SubscriptionTier.FREE.id,
                    "biometricUnlockEnabled" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAccountInfo(
        userId: String,
        update: AccountInfoUpdate
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val trimmedName = update.fullName.trim()
            require(trimmedName.length in 1..120) { "Full name must be 1 to 120 characters." }
            val payload = mapOf(
                "fullName" to trimmedName.take(120),
                "phone" to update.phone.trim().take(40),
                "dateOfBirth" to update.dateOfBirth.trim().take(32),
                "gender" to update.gender.trim().take(40),
                "height" to update.height.trim().take(32),
                "weight" to update.weight.trim().take(32),
                "bloodType" to update.bloodType.trim().take(16),
                "genotype" to update.genotype.trim().take(16),
                "organDonor" to update.organDonor.trim().take(32),
                "allergies" to update.allergies.trim().take(500),
                "medicalConditions" to update.medicalConditions.trim().take(500),
                "currentMedications" to update.currentMedications.trim().take(500),
                "primaryDoctorContact" to update.primaryDoctorContact.trim().take(160),
                "insuranceProvider" to update.insuranceProvider.trim().take(160),
                "policyNumber" to update.policyNumber.trim().take(80),
                "additionalMedicalNotes" to update.additionalMedicalNotes.trim().take(1000),
                "primaryHospitalName" to update.primaryHospitalName.trim().take(160),
                "primaryHospitalNumber" to update.primaryHospitalNumber.trim().take(40),
                "otherMedicalInfo" to update.otherMedicalInfo.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(userId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateEmergencySetup(
        userId: String,
        contactName: String,
        contactPhone: String,
        contactRelation: String,
        shareLocationInSos: Boolean,
        primaryDoctorContact: String,
        primaryHospitalName: String,
        primaryHospitalNumber: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val payload = mapOf(
                "emergencyContactName" to contactName.trim().take(120),
                "emergencyContactPhone" to contactPhone.trim().take(40),
                "emergencyContactRelation" to contactRelation.trim().take(60),
                "shareLocationInSos" to shareLocationInSos,
                "primaryDoctorContact" to primaryDoctorContact.trim().take(120),
                "primaryHospitalName" to primaryHospitalName.trim().take(120),
                "primaryHospitalNumber" to primaryHospitalNumber.trim().take(40),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(userId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSubscriptionTier(userId: String, tier: SubscriptionTier): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(userId).update(
                mapOf(
                    "subscriptionTier" to tier.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateBiometricEnabled(userId: String, enabled: Boolean): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(userId).update(
                mapOf(
                    "biometricUnlockEnabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeLoginActivity(userId: String): Flow<List<LoginActivityEntry>> {
        val collectionRef = db.collection("users").document(userId).collection("login_activity")
        return collectionRef
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(30)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(LoginActivityEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, collectionRef.path)
                }
                throw error
            }
    }

    suspend fun recordLoginActivity(
        userId: String,
        deviceName: String,
        osVersion: String,
        appVersion: String,
        signInMethod: String
    ): Result<Unit> {
        val sessionId = "sess_${System.currentTimeMillis()}_${Random.nextInt(1000, 9999)}"
        val path = "users/$userId/login_activity/$sessionId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user login log." }
            val payload = mapOf(
                "userId" to uid,
                "deviceName" to deviceName.trim().ifBlank { "Android Device" }.take(120),
                "osVersion" to osVersion.trim().ifBlank { "Android" }.take(40),
                "appVersion" to appVersion.trim().ifBlank { "1.0" }.take(40),
                "signInMethod" to signInMethod.trim().ifBlank { "Google Sign-In" }.take(60),
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("users")
                .document(userId)
                .collection("login_activity")
                .document(sessionId)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearLoginActivity(userId: String): Result<Unit> {
        val path = "users/$userId/login_activity"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val snap = db.collection("users")
                .document(userId)
                .collection("login_activity")
                .get()
                .await()
            snap.documents.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { doc -> batch.delete(doc.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAllUserCloudData(
        userId: String,
        email: String?,
        walletHandle: String?
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch during account deletion." }

            // 1. Guard: never delete a wallet that still holds a positive NGN balance
            val walletRef = db.collection("wallets").document(userId)
            val walletSnap = walletRef.get().await()
            var resolvedHandle = walletHandle
            if (walletSnap.exists()) {
                val ngnKobo = walletSnap.getLong("ngnBalanceKobo") ?: 0L
                if (ngnKobo > 0L) {
                    return Result.failure(
                        IllegalStateException(
                            "Please withdraw your remaining NGN wallet balance before deleting your account."
                        )
                    )
                }
                if (resolvedHandle.isNullOrBlank()) {
                    resolvedHandle = walletSnap.getString("handle")
                }
            }

            // 2. Delete login_activity subcollection
            val loginSnap = db.collection("users")
                .document(userId)
                .collection("login_activity")
                .get()
                .await()
            loginSnap.documents.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { doc -> batch.delete(doc.reference) }
                batch.commit().await()
            }

            // 3. Delete activities/{uid}/daily/* and activities/{uid}
            val dailySnap = db.collection("activities")
                .document(userId)
                .collection("daily")
                .get()
                .await()
            dailySnap.documents.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { doc -> batch.delete(doc.reference) }
                batch.commit().await()
            }
            val activityRef = db.collection("activities").document(userId)
            if (activityRef.get().await().exists()) {
                activityRef.delete().await()
            }

            // 4. Delete owned wallet_handles lookup entries
            val handleKeys = mutableListOf<String>()
            resolvedHandle?.let { WalletRepository.normalizeHandleKey(it)?.let(handleKeys::add) }
            email?.trim()?.takeIf { it.contains("@") && it.contains(".") }?.let {
                handleKeys.add(WalletRepository.emailLookupKey(it))
            }
            for (docKey in handleKeys.distinct()) {
                runCatching {
                    val handleRef = db.collection("wallet_handles").document(docKey)
                    val snap = handleRef.get().await()
                    if (snap.exists() && snap.getString("userId") == uid) {
                        handleRef.delete().await()
                    }
                }
            }

            // 5. Delete zero-balance wallet document if present
            if (walletSnap.exists()) {
                walletRef.delete().await()
            }

            // 6. Delete user profile document
            val userRef = db.collection("users").document(userId)
            if (userRef.get().await().exists()) {
                userRef.delete().await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
