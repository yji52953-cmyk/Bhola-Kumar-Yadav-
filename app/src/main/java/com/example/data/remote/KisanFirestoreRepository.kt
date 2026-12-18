package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.AiDoctorDiagnosis
import com.example.data.DoctorTargetType
import com.example.data.MarketplaceListing
import com.example.data.ModerationStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class KisanFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeUserProfile(userId: String): Flow<FirestoreUserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user profile observation." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            FirestoreUserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeUserListings(userId: String): Flow<List<FirestoreUserListing>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user listings observation." }
        val path = "users/$uid/listings"
        emitAll(
            db.collection("users").document(uid).collection("listings")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreUserListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSavedListingIds(userId: String): Flow<Set<String>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user saved listings observation." }
        val path = "users/$uid/saved_listings"
        emitAll(
            db.collection("users").document(uid).collection("saved_listings")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreSavedRef::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.listingId }.toSet()
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeDoctorLogs(userId: String): Flow<List<FirestoreDoctorLog>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user doctor logs observation." }
        val path = "users/$uid/doctor_logs"
        emitAll(
            db.collection("users").document(uid).collection("doctor_logs")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreDoctorLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveUserProfile(userId: String, profile: FirestoreUserProfile): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val safeName = profile.farmerName.trim().take(80).ifBlank { "किसान भाई" }
            val safePhone = profile.phone.filter { it.isDigit() }.take(15)
            val safeLang = profile.languageCode.takeIf { it in listOf("hi", "en", "te", "mr") } ?: "hi"
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "farmerName" to safeName,
                        "phone" to safePhone,
                        "languageCode" to safeLang,
                        "state" to profile.state.take(80),
                        "district" to profile.district.take(80),
                        "block" to profile.block.take(80),
                        "panchayat" to profile.panchayat.take(80),
                        "village" to profile.village.take(80),
                        "latitude" to profile.latitude,
                        "longitude" to profile.longitude,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "farmerName" to safeName,
                        "phone" to safePhone,
                        "languageCode" to safeLang,
                        "state" to profile.state.take(80),
                        "district" to profile.district.take(80),
                        "block" to profile.block.take(80),
                        "panchayat" to profile.panchayat.take(80),
                        "village" to profile.village.take(80),
                        "latitude" to profile.latitude,
                        "longitude" to profile.longitude,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createUserListing(userId: String, listing: MarketplaceListing): Result<Unit> {
        val listingId = listing.id.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(128)
        val docPath = "users/$userId/listings/$listingId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            require(listingId.isNotBlank()) { "Listing ID cannot be blank." }
            require(listing.titleHi.isNotBlank() && listing.priceRupees > 0) { "Invalid listing fields." }

            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "titleHi" to listing.titleHi.trim().take(160),
                "titleEn" to listing.titleEn.trim().take(160),
                "categoryId" to listing.category.id,
                "modeId" to listing.mode.id,
                "priceRupees" to listing.priceRupees,
                "priceUnitHi" to listing.priceUnitHi.take(60),
                "quantityHi" to listing.quantityHi.take(100),
                "descriptionHi" to listing.descriptionHi.take(1000),
                "sellerName" to listing.sellerName.take(80),
                "phone" to listing.phone.filter { it.isDigit() }.take(15),
                "state" to listing.state.take(80),
                "district" to listing.district.take(80),
                "block" to listing.block.take(80),
                "panchayat" to listing.panchayat.take(80),
                "village" to listing.village.take(80),
                "latitude" to listing.latitude,
                "longitude" to listing.longitude,
                "photoUris" to listing.photoUris.take(6),
                "sold" to listing.isSold,
                "moderationStatus" to listing.moderationStatus.id,
                "moderationReason" to listing.moderationReason.take(300),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            listing.drawableKey?.let { key ->
                payload["drawableKey"] = key.take(64)
            }

            db.collection("users").document(uid)
                .collection("listings").document(listingId)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateListingSold(userId: String, listingId: String, sold: Boolean): Result<Unit> {
        val docPath = "users/$userId/listings/$listingId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            require(listingId.isNotBlank()) { "Listing ID cannot be blank." }
            db.collection("users").document(uid)
                .collection("listings").document(listingId)
                .update(
                    mapOf(
                        "sold" to sold,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateListingModeration(
        userId: String,
        listingId: String,
        status: ModerationStatus,
        reason: String
    ): Result<Unit> {
        val docPath = "users/$userId/listings/$listingId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            require(listingId.isNotBlank()) { "Listing ID cannot be blank." }
            db.collection("users").document(uid)
                .collection("listings").document(listingId)
                .update(
                    mapOf(
                        "moderationStatus" to status.id,
                        "moderationReason" to reason.take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteUserListing(userId: String, listingId: String): Result<Unit> {
        val docPath = "users/$userId/listings/$listingId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            require(listingId.isNotBlank()) { "Listing ID cannot be blank." }
            db.collection("users").document(uid)
                .collection("listings").document(listingId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setListingSaved(userId: String, listingId: String, saved: Boolean): Result<Unit> {
        val safeId = listingId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(128)
        val docPath = "users/$userId/saved_listings/$safeId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            require(safeId.isNotBlank()) { "Listing ID cannot be blank." }
            val ref = db.collection("users").document(uid)
                .collection("saved_listings").document(safeId)
            if (saved) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "listingId" to safeId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveDoctorLog(
        userId: String,
        targetType: DoctorTargetType,
        diagnosis: AiDoctorDiagnosis
    ): Result<Unit> {
        val logId = "log_${System.currentTimeMillis()}"
        val docPath = "users/$userId/doctor_logs/$logId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            db.collection("users").document(uid)
                .collection("doctor_logs").document(logId)
                .set(
                    mapOf(
                        "userId" to uid,
                        "targetType" to targetType.name,
                        "diseaseName" to diagnosis.diseaseName.take(200),
                        "cause" to diagnosis.cause.take(800),
                        "medicineAndDosage" to diagnosis.medicineAndDosage.take(1000),
                        "preventionTip" to diagnosis.preventionTip.take(800),
                        "urgency" to diagnosis.urgency.take(60),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
