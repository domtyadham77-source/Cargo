package com.example.data

import android.content.Context
import com.example.R
import com.example.geo.CityPlace
import com.example.geo.GeoHash
import com.example.geo.LatLng
import com.example.geo.ServiceArea
import com.example.ui.theme.AppThemeId
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.TransactionOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom

class EmberRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private val strictOnlineTxOptions: TransactionOptions =
        TransactionOptions.Builder().setMaxAttempts(1).build()

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun <T> Flow<T>.guardFirestoreFlow(
        uid: String,
        operation: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        val toLog = fsError ?: (error as? Exception)
        if (toLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(toLog, operation, path)
        }
        throw error
    }

    // --- User Profile ---

    fun observeProfile(uid: String): Flow<UserProfile?> = flow {
        if (uid.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .guardFirestoreFlow(uid, OperationType.GET, path)
        )
    }

    suspend fun ensureUserProfile(
        displayName: String,
        photoUrl: String,
        initialRole: UserRole,
        mobileNumber: String = "",
        vehicleMakeModel: String = "",
        vehicleColor: String = "",
        vehiclePlate: String = "",
        docsUploadedCount: Int = 0,
        vehicleType: VehicleType = VehicleType.CAR,
        walletNumber: String = "",
        vehiclePhotoData: String = ""
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val cleanEmail = auth.currentUser?.email.orEmpty().trim().take(120)
            val cleanName = displayName.trim().take(80).ifBlank { "Cargo User" }
            val cleanMobile = mobileNumber.trim().take(24)
            val cleanWallet = walletNumber.trim().take(40)
            val cleanMake = vehicleMakeModel.trim().take(60)
            val cleanColor = vehicleColor.trim().take(30)
            val cleanPlate = vehiclePlate.trim().uppercase().take(20)
            val cleanVehiclePhoto = vehiclePhotoData.trim().take(40_000)
            val safeDocs = docsUploadedCount.coerceIn(0, 5)
            val nextStatus = if (safeDocs > 0) "PENDING_REVIEW" else "NONE"
            if (!snap.exists()) {
                val payload = buildMap<String, Any?> {
                    put("userId", uid)
                    put("displayName", cleanName)
                    if (cleanEmail.isNotEmpty()) put("email", cleanEmail)
                    put("photoUrl", photoUrl.trim().take(600))
                    if (cleanMobile.isNotEmpty()) put("mobileNumber", cleanMobile)
                    if (cleanWallet.isNotEmpty()) put("walletNumber", cleanWallet)
                    put("preferredRole", initialRole.name)
                    put("vehicleType", vehicleType.name)
                    put("vehicleMakeModel", cleanMake.ifBlank { if (vehicleType == VehicleType.MOTORCYCLE) "Motorcycle" else "Toyota Camry" })
                    put("vehicleColor", cleanColor.ifBlank { "Black" })
                    put("vehiclePlate", cleanPlate.ifBlank { "EMB-${uid.take(3).uppercase()}" })
                    if (cleanVehiclePhoto.isNotEmpty()) put("vehiclePhotoData", cleanVehiclePhoto)
                    put("ratingAvg", 5.0)
                    put("ratingCount", 0L)
                    put("totalTrips", 0L)
                    put("cancellationCount", 0L)
                    put("verificationStatus", nextStatus)
                    put("docsUploadedCount", safeDocs.toLong())
                    put("hasRiderAccount", initialRole == UserRole.RIDER)
                    put("hasCaptainAccount", initialRole == UserRole.DRIVER || safeDocs > 0)
                    put("bannedUntilMillis", 0L)
                    put("accountDisabled", false)
                    put("subscriptionActiveUntilMillis", 0L)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }.filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val hasPendingUpdates = cleanMobile.isNotEmpty() || cleanWallet.isNotEmpty() || cleanMake.isNotEmpty() || cleanVehiclePhoto.isNotEmpty() || safeDocs > 0
                val needsEmailSync = cleanEmail.isNotEmpty() && snap.getString("email").orEmpty() != cleanEmail
                if (hasPendingUpdates || needsEmailSync) {
                    val existingStatus = snap.getString("verificationStatus").orEmpty()
                    val alreadyVerified = existingStatus == "VERIFIED"
                    val updates = buildMap<String, Any?> {
                        if (needsEmailSync) put("email", cleanEmail)
                        if (hasPendingUpdates) {
                            if (cleanName.isNotBlank() && cleanName != "Cargo User") put("displayName", cleanName)
                            if (cleanMobile.isNotEmpty()) put("mobileNumber", cleanMobile)
                            if (cleanWallet.isNotEmpty()) put("walletNumber", cleanWallet)
                            put("preferredRole", initialRole.name)
                            put("vehicleType", vehicleType.name)
                            if (initialRole == UserRole.RIDER) put("hasRiderAccount", true)
                            if (initialRole == UserRole.DRIVER || safeDocs > 0) put("hasCaptainAccount", true)
                            if (cleanMake.isNotEmpty()) put("vehicleMakeModel", cleanMake)
                            if (cleanColor.isNotEmpty()) put("vehicleColor", cleanColor)
                            if (cleanPlate.isNotEmpty()) put("vehiclePlate", cleanPlate)
                            if (cleanVehiclePhoto.isNotEmpty()) put("vehiclePhotoData", cleanVehiclePhoto)
                            if (safeDocs > 0) {
                                if (!alreadyVerified) {
                                    put("verificationStatus", "PENDING_REVIEW")
                                }
                                put("docsUploadedCount", safeDocs.toLong())
                            }
                        }
                        put("updatedAt", FieldValue.serverTimestamp())
                    }.filterValues { it != null }
                    docRef.update(updates).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateVerificationMetadata(docsCount: Int): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val safeDocs = docsCount.coerceIn(0, 5)
            val docRef = db.collection("users").document(uid)
            val existingStatus = runCatching { docRef.get().await().getString("verificationStatus").orEmpty() }.getOrDefault("")
            val nextStatus = if (existingStatus == "VERIFIED") "VERIFIED" else if (safeDocs > 0) "PENDING_REVIEW" else "NONE"
            docRef.update(
                mapOf(
                    "docsUploadedCount" to safeDocs.toLong(),
                    "verificationStatus" to nextStatus,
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

    suspend fun updatePreferredRole(role: UserRole): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val updates = buildMap<String, Any> {
                put("preferredRole", role.name)
                if (role == UserRole.RIDER) put("hasRiderAccount", true)
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun activateLinkedRiderAccount(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "hasRiderAccount" to true,
                    "hasCaptainAccount" to true,
                    "preferredRole" to UserRole.RIDER.name,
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

    suspend fun submitLinkedCaptainApplication(
        vehicleType: VehicleType,
        makeModel: String,
        color: String,
        plate: String,
        docsCount: Int,
        walletNumber: String = "",
        vehiclePhotoData: String = ""
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        val cleanMake = makeModel.trim().take(60)
        val cleanColor = color.trim().take(30)
        val cleanPlate = plate.trim().uppercase().take(20)
        val cleanWallet = walletNumber.trim().take(40)
        val cleanPhoto = vehiclePhotoData.trim().take(40_000)
        val safeDocs = docsCount.coerceIn(0, 5)
        if (cleanMake.length < 3 || cleanColor.length < 2 || cleanPlate.length < 3 || safeDocs < 5) {
            return Result.failure(IllegalArgumentException("Complete vehicle details and all 5 required documents first."))
        }
        return try {
            val docRef = db.collection("users").document(uid)
            val existingStatus = runCatching { docRef.get().await().getString("verificationStatus").orEmpty() }.getOrDefault("")
            val updates = buildMap<String, Any> {
                put("hasRiderAccount", true)
                put("hasCaptainAccount", true)
                put("vehicleType", vehicleType.name)
                put("vehicleMakeModel", cleanMake)
                put("vehicleColor", cleanColor)
                put("vehiclePlate", cleanPlate)
                if (cleanWallet.isNotEmpty()) put("walletNumber", cleanWallet)
                if (cleanPhoto.isNotEmpty()) put("vehiclePhotoData", cleanPhoto)
                put("docsUploadedCount", safeDocs.toLong())
                if (existingStatus != "VERIFIED") {
                    put("verificationStatus", "PENDING_REVIEW")
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun completeOnboardingProfile(
        displayName: String,
        mobileNumber: String,
        selectedRole: UserRole,
        vehicleType: VehicleType = VehicleType.CAR,
        makeModel: String = "",
        color: String = "",
        plate: String = "",
        walletNumber: String = "",
        vehiclePhotoData: String = "",
        docsCount: Int = 0
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        val cleanName = displayName.trim().take(80)
        val cleanMobile = mobileNumber.trim().take(24)
        val cleanEmail = auth.currentUser?.email.orEmpty().trim().take(120)
        if (cleanName.length < 3 || cleanMobile.count { it.isDigit() } < 10) {
            return Result.failure(IllegalArgumentException("Please enter your full name and a valid mobile number."))
        }
        val cleanMake = makeModel.trim().take(60)
        val cleanColor = color.trim().take(30)
        val cleanPlate = plate.trim().uppercase().take(20)
        val cleanWallet = walletNumber.trim().take(40)
        val cleanPhoto = vehiclePhotoData.trim().take(40_000)
        val safeDocs = docsCount.coerceIn(0, 5)
        if (selectedRole == UserRole.DRIVER) {
            if (cleanMake.length < 3 || cleanColor.length < 2 || cleanPlate.length < 3 || safeDocs < 5) {
                return Result.failure(IllegalArgumentException("Please complete all vehicle details and upload all 5 required documents."))
            }
        }
        return try {
            val docRef = db.collection("users").document(uid)
            val existingStatus = runCatching { docRef.get().await().getString("verificationStatus").orEmpty() }.getOrDefault("")
            val updates = buildMap<String, Any> {
                put("displayName", cleanName)
                put("mobileNumber", cleanMobile)
                if (cleanEmail.isNotEmpty()) put("email", cleanEmail)
                put("preferredRole", selectedRole.name)
                if (selectedRole == UserRole.RIDER) {
                    put("hasRiderAccount", true)
                    if (existingStatus != "VERIFIED") {
                        put("hasCaptainAccount", false)
                    }
                } else {
                    put("hasCaptainAccount", true)
                    put("vehicleType", vehicleType.name)
                    put("vehicleMakeModel", cleanMake)
                    put("vehicleColor", cleanColor)
                    put("vehiclePlate", cleanPlate)
                    if (cleanWallet.isNotEmpty()) put("walletNumber", cleanWallet)
                    if (cleanPhoto.isNotEmpty()) put("vehiclePhotoData", cleanPhoto)
                    put("docsUploadedCount", safeDocs.toLong())
                    if (existingStatus != "VERIFIED") {
                        put("verificationStatus", "PENDING_REVIEW")
                    }
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateVehicleDetails(
        makeModel: String,
        color: String,
        plate: String,
        displayName: String,
        mobileNumber: String = "",
        vehicleType: VehicleType = VehicleType.CAR,
        walletNumber: String = "",
        vehiclePhotoData: String = ""
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val cleanName = displayName.trim().take(80).ifBlank { "Cargo Driver" }
            val cleanMake = makeModel.trim().take(60).ifBlank { if (vehicleType == VehicleType.MOTORCYCLE) "Motorcycle" else "City Sedan" }
            val cleanColor = color.trim().take(30).ifBlank { "Black" }
            val cleanPlate = plate.trim().uppercase().take(20).ifBlank { "EMB-100" }
            val cleanMobile = mobileNumber.trim().take(24)
            val cleanWallet = walletNumber.trim().take(40)
            val cleanPhoto = vehiclePhotoData.trim().take(40_000)
            val updates = buildMap<String, Any?> {
                put("displayName", cleanName)
                put("vehicleType", vehicleType.name)
                put("vehicleMakeModel", cleanMake)
                put("vehicleColor", cleanColor)
                put("vehiclePlate", cleanPlate)
                if (cleanMobile.isNotEmpty()) put("mobileNumber", cleanMobile)
                if (cleanWallet.isNotEmpty()) put("walletNumber", cleanWallet)
                if (cleanPhoto.isNotEmpty()) put("vehiclePhotoData", cleanPhoto)
                put("updatedAt", FieldValue.serverTimestamp())
            }.filterValues { it != null }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Geohash-Partitioned Active Drivers ---

    fun observeNearbyDrivers(center: LatLng): Flow<List<ActiveDriver>> = flow {
        val uid = requireUserId()
        val cells = GeoHash.neighborWindow(center.lat, center.lng, precision = 6)
        val path = "active_drivers"
        emitAll(
            db.collection(path)
                .whereEqualTo("online", true)
                .whereIn("geohash6", cells)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ActiveDriver::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .guardFirestoreFlow(uid, OperationType.LIST, path)
        )
    }

    suspend fun publishDriverBeacon(
        online: Boolean,
        location: LatLng,
        bearing: Double,
        profile: UserProfile
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "active_drivers/$uid"
        return try {
            if (!online) {
                db.collection("active_drivers").document(uid).delete().await()
                return Result.success(Unit)
            }
            val payload = mapOf(
                "driverId" to uid,
                "online" to true,
                "vehicleType" to profile.vehicleTypeEnum.name,
                "geohash6" to GeoHash.encode(location.lat, location.lng, precision = 6),
                "lat" to location.lat.coerceIn(-90.0, 90.0),
                "lng" to location.lng.coerceIn(-180.0, 180.0),
                "bearing" to ((bearing % 360.0) + 360.0) % 360.0,
                "driverName" to profile.displayName.trim().take(60).ifBlank { "Driver" },
                "vehicleSummary" to profile.vehicleSummary.trim().take(80).ifBlank { "City Sedan" },
                "ratingAvg" to profile.ratingAvg.coerceIn(0.0, 5.0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("active_drivers").document(uid).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Rides ---

    fun observeRiderRides(uid: String): Flow<List<Ride>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "rides"
        emitAll(
            db.collection(path)
                .whereEqualTo("riderId", uid)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Ride::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .guardFirestoreFlow(uid, OperationType.LIST, path)
        )
    }

    fun observeDriverRides(uid: String): Flow<List<Ride>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "rides"
        emitAll(
            db.collection(path)
                .whereEqualTo("driverId", uid)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Ride::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .guardFirestoreFlow(uid, OperationType.LIST, path)
        )
    }

    fun observeOpenRidesInGeohashWindow(center: LatLng): Flow<List<Ride>> = flow {
        val uid = requireUserId()
        val cells = GeoHash.neighborWindow(center.lat, center.lng, precision = 6)
        val path = "rides"
        emitAll(
            db.collection(path)
                .whereEqualTo("status", RideStatus.OPEN.name)
                .whereIn("pickupGeohash", cells)
                .limit(40)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Ride::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .guardFirestoreFlow(uid, OperationType.LIST, path)
        )
    }

    suspend fun createRideRequest(
        profile: UserProfile,
        pickup: CityPlace,
        dropoff: CityPlace,
        riderOfferFare: Double,
        note: String,
        routeDistanceKm: Double? = null,
        routeEtaMinutes: Int? = null,
        pricing: PricingConfig = PricingConfig(),
        vehicleType: VehicleType = VehicleType.CAR,
        paymentMethod: PaymentMethod = PaymentMethod.CASH,
        roundTrip: Boolean = false
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("rides").document()
        val path = docRef.path
        return try {
            val oneWayDist = (routeDistanceKm ?: GeoHash.haversineKm(LatLng(pickup.lat, pickup.lng), LatLng(dropoff.lat, dropoff.lng)))
                .coerceIn(0.1, 200.0)
            val oneWayEta = (routeEtaMinutes ?: GeoHash.estimateMinutes(oneWayDist, vehicleType)).coerceIn(1, 300)
            val insideMostakbal = ServiceArea.isTripInsideMostakbalCity(pickup, dropoff)
            val multiplier = if (roundTrip) 2.0 else 1.0
            val distKm = (oneWayDist * multiplier).coerceIn(0.1, 200.0)
            val etaMins = (oneWayEta * (if (roundTrip) 2L else 1L)).coerceIn(1L, 300L)
            val oneWaySuggested = GeoHash.calculateSuggestedFare(oneWayDist, oneWayEta, pricing, vehicleType, insideMostakbal)
            val suggested = (oneWaySuggested * multiplier).coerceIn(1.0, 10000.0)
            val minAllowed = (pricing.minFareFor(vehicleType, insideMostakbal) * multiplier).coerceIn(1.0, 10000.0)
            val maxAllowed = (pricing.maxFareFor(vehicleType, insideMostakbal) * multiplier).coerceIn(minAllowed, 10000.0)
            val safeOffer = riderOfferFare.coerceIn(minAllowed, maxAllowed)
            val cleanNote = note.trim().take(200)
            val payload = buildMap<String, Any?> {
                put("riderId", uid)
                put("riderName", profile.displayName.trim().take(80).ifBlank { "Passenger" })
                if (profile.photoUrl.isNotBlank()) put("riderPhotoUrl", profile.photoUrl.take(600))
                put("status", RideStatus.OPEN.name)
                put("vehicleType", vehicleType.name)
                put("paymentMethod", paymentMethod.name)
                put("pickupName", pickup.name.trim().take(100))
                put("pickupLat", pickup.lat)
                put("pickupLng", pickup.lng)
                put("pickupGeohash", GeoHash.encode(pickup.lat, pickup.lng, precision = 6))
                put("dropoffName", dropoff.name.trim().take(100))
                put("dropoffLat", dropoff.lat)
                put("dropoffLng", dropoff.lng)
                put("distanceKm", kotlin.math.round(distKm * 100.0) / 100.0)
                put("etaMinutes", etaMins)
                put("suggestedFare", suggested)
                put("riderOfferFare", safeOffer)
                put("roundTrip", roundTrip)
                put("tripLeg", "OUTBOUND")
                if (cleanNote.isNotEmpty()) put("note", cleanNote)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }.filterValues { it != null }

            db.runTransaction(strictOnlineTxOptions) { txn ->
                txn.set(docRef, payload)
                docRef.id
            }.await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOpenRideFare(rideId: String, newFare: Double): Result<Unit> {
        requireUserId()
        val path = "rides/$rideId"
        val rideRef = db.collection("rides").document(rideId)
        return try {
            db.runTransaction(strictOnlineTxOptions) { txn ->
                val snap = txn.get(rideRef)
                val currentStatus = RideStatus.fromRaw(snap.getString("status"))
                if (!snap.exists() || !RideStateMachine.canEditFare(currentStatus)) {
                    throw IllegalStateException("This ride is no longer open for fare updates.")
                }
                txn.update(
                    rideRef,
                    mapOf(
                        "riderOfferFare" to newFare.coerceIn(1.0, 10000.0),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelRide(
        rideId: String,
        reason: String = "",
        cancelledByName: String = "",
        cancelledByRole: UserRole = UserRole.RIDER
    ): Result<Unit> {
        val uid = requireUserId()
        val path = "rides/$rideId"
        val rideRef = db.collection("rides").document(rideId)
        val cleanReason = reason.trim().take(240).ifBlank { "Cancelled by user" }
        val cleanName = cancelledByName.trim().take(80).ifBlank { "User" }
        return try {
            db.runTransaction(strictOnlineTxOptions) { txn ->
                val snap = txn.get(rideRef)
                val currentStatus = RideStatus.fromRaw(snap.getString("status"))
                if (!snap.exists() || !RideStateMachine.canCancel(currentStatus)) {
                    throw IllegalStateException("This ride cannot be cancelled at stage: ${currentStatus.label}.")
                }
                txn.update(
                    rideRef,
                    mapOf(
                        "status" to RideStatus.CANCELLED.name,
                        "cancelReason" to cleanReason,
                        "cancelledByName" to cleanName,
                        "cancelledByRole" to cancelledByRole.name,
                        "cancelledById" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementOwnCancellationCount(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val userRef = db.collection("users").document(uid)
        return try {
            db.runTransaction(strictOnlineTxOptions) { txn ->
                val snap = txn.get(userRef)
                if (!snap.exists()) return@runTransaction
                val prev = (snap.get("cancellationCount") as? Number)?.toLong() ?: 0L
                txn.update(
                    userRef,
                    mapOf(
                        "cancellationCount" to prev + 1L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun hideRideFromHistory(ride: Ride, asRole: UserRole): Result<Unit> {
        val uid = requireUserId()
        val status = ride.statusEnum
        if (status != RideStatus.COMPLETED && status != RideStatus.CANCELLED) {
            return Result.failure(IllegalStateException("Only finished or cancelled trips can be removed from history."))
        }
        val field = when {
            asRole == UserRole.RIDER && ride.riderId == uid -> "hiddenByRider"
            asRole == UserRole.DRIVER && ride.driverId == uid -> "hiddenByDriver"
            else -> return Result.failure(IllegalStateException("You cannot remove this trip."))
        }
        val path = "rides/${ride.id}"
        return try {
            db.collection("rides").document(ride.id).update(
                mapOf(
                    field to true,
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

    suspend fun advanceRideStatus(
        rideId: String,
        nextStatus: RideStatus,
        driverLocation: LatLng?,
        bearing: Double?
    ): Result<Unit> {
        requireUserId()
        val path = "rides/$rideId"
        return try {
            val updates = buildMap<String, Any?> {
                put("status", nextStatus.name)
                if (driverLocation != null) {
                    put("driverLat", driverLocation.lat.coerceIn(-90.0, 90.0))
                    put("driverLng", driverLocation.lng.coerceIn(-180.0, 180.0))
                }
                if (bearing != null) {
                    put("driverBearing", ((bearing % 360.0) + 360.0) % 360.0)
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }.filterValues { it != null }
            val rideRef = db.collection("rides").document(rideId)
            db.runTransaction(strictOnlineTxOptions) { txn ->
                val snap = txn.get(rideRef)
                val currentStatus = RideStatus.fromRaw(snap.getString("status"))
                val isRoundTrip = snap.getBoolean("roundTrip") == true
                val currentLeg = snap.getString("tripLeg") ?: "OUTBOUND"
                if (!snap.exists() || !RideStateMachine.canAdvanceDriver(currentStatus, nextStatus)) {
                    throw IllegalStateException("Invalid trip state transition: ${currentStatus.label} -> ${nextStatus.label}")
                }
                if (isRoundTrip && currentLeg == "OUTBOUND" && nextStatus == RideStatus.COMPLETED) {
                    throw IllegalStateException("Start the return leg before completing a round trip.")
                }
                txn.update(rideRef, updates)
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun startReturnLeg(
        rideId: String,
        driverLocation: LatLng?,
        bearing: Double?
    ): Result<Unit> {
        requireUserId()
        val path = "rides/$rideId"
        return try {
            val updates = buildMap<String, Any?> {
                put("tripLeg", "RETURN")
                if (driverLocation != null) {
                    put("driverLat", driverLocation.lat.coerceIn(-90.0, 90.0))
                    put("driverLng", driverLocation.lng.coerceIn(-180.0, 180.0))
                }
                if (bearing != null) {
                    put("driverBearing", ((bearing % 360.0) + 360.0) % 360.0)
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }.filterValues { it != null }
            val rideRef = db.collection("rides").document(rideId)
            db.runTransaction(strictOnlineTxOptions) { txn ->
                val snap = txn.get(rideRef)
                val currentStatus = RideStatus.fromRaw(snap.getString("status"))
                val isRoundTrip = snap.getBoolean("roundTrip") == true
                val currentLeg = snap.getString("tripLeg") ?: "OUTBOUND"
                if (!snap.exists() || currentStatus != RideStatus.IN_PROGRESS || !isRoundTrip || currentLeg == "RETURN") {
                    throw IllegalStateException("Cannot start return leg for this trip state.")
                }
                txn.update(rideRef, updates)
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDriverGps(rideId: String, location: LatLng, bearing: Double): Result<Unit> {
        requireUserId()
        val path = "rides/$rideId"
        return try {
            db.collection("rides").document(rideId).update(
                mapOf(
                    "driverLat" to location.lat.coerceIn(-90.0, 90.0),
                    "driverLng" to location.lng.coerceIn(-180.0, 180.0),
                    "driverBearing" to ((bearing % 360.0) + 360.0) % 360.0,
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

    // --- Offers (inDrive-Style Bidding & Atomic Acceptance) ---

    fun observeRideOffers(rideId: String, riderId: String): Flow<List<RideOffer>> = flow {
        val uid = requireUserId()
        val path = "rides/$rideId/offers"
        val query = if (uid == riderId) {
            db.collection("rides").document(rideId).collection("offers")
                .whereEqualTo("riderId", riderId)
                .limit(30)
        } else {
            db.collection("rides").document(rideId).collection("offers")
                .whereEqualTo("driverId", uid)
                .limit(10)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(RideOffer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .guardFirestoreFlow(uid, OperationType.LIST, path)
        )
    }

    fun observeCaptainOffersForRides(rideIds: List<String>): Flow<Map<String, RideOffer>> {
        val ids = rideIds.distinct().take(8)
        if (ids.isEmpty()) return flowOf(emptyMap())
        val perRideFlows = ids.map { rId ->
            observeRideOffers(rId, "")
                .map { list -> rId to list.firstOrNull() }
                .catch { emit(rId to null) }
        }
        return combine(perRideFlows) { entries: Array<Pair<String, RideOffer?>> ->
            buildMap<String, RideOffer> {
                entries.forEach { (rId, offer) ->
                    if (offer != null) put(rId, offer)
                }
            }
        }
    }

    suspend fun submitDriverOffer(
        ride: Ride,
        profile: UserProfile,
        offerPrice: Double,
        driverLocation: LatLng
    ): Result<Long> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val offerRef = db.collection("rides").document(ride.id).collection("offers").document(uid)
        val path = offerRef.path
        return try {
            if (ride.vehicleTypeEnum != profile.vehicleTypeEnum) {
                return Result.failure(
                    IllegalStateException("This ride requires a ${ride.vehicleTypeEnum.labelEn} captain.")
                )
            }
            val straightDist = GeoHash.haversineKm(driverLocation, LatLng(ride.pickupLat, ride.pickupLng))
                .coerceIn(0.0, 100.0)
            val distToPickup = GeoHash.estimateRoadKm(straightDist)
            val etaMins = GeoHash.estimateMinutes(distToPickup, profile.vehicleTypeEnum).toLong().coerceIn(1L, 180L)
            val safePrice = offerPrice.coerceIn(1.0, 10000.0)
            val expiresAt = System.currentTimeMillis() + OFFER_DURATION_MS

            val safeSummary = profile.vehicleSummary.trim()
                .ifBlank { profile.vehicleTypeEnum.labelEn }
                .take(80)
            val updates = buildMap<String, Any?> {
                put("driverName", profile.displayName.trim().take(80).ifBlank { "Driver" })
                if (profile.photoUrl.isNotBlank()) put("driverPhotoUrl", profile.photoUrl.take(600))
                if (profile.mobileNumber.isNotBlank()) put("driverPhone", profile.mobileNumber.trim().take(24))
                if (profile.walletNumber.isNotBlank()) put("driverWalletNumber", profile.walletNumber.trim().take(40))
                put("vehicleType", profile.vehicleTypeEnum.name)
                put("vehicleSummary", safeSummary)
                put("vehicleColor", profile.vehicleColor.trim().take(30))
                put("vehiclePlate", profile.vehiclePlate.trim().uppercase().take(20).ifBlank { "EMB-100" })
                if (profile.vehiclePhotoData.isNotBlank()) put("vehiclePhotoData", profile.vehiclePhotoData.take(40_000))
                put("driverRating", profile.ratingAvg.coerceIn(0.0, 5.0))
                put("driverRatingCount", profile.ratingCount.coerceAtLeast(0L))
                put("driverTripsCount", profile.totalTrips.coerceAtLeast(0L))
                put("offerPrice", safePrice)
                put("etaMinutes", etaMins)
                put("distanceToPickupKm", kotlin.math.round(distToPickup * 10.0) / 10.0)
                put("expiresAtMillis", expiresAt)
                put("status", OfferStatus.PENDING.name)
                put("updatedAt", FieldValue.serverTimestamp())
            }.filterValues { it != null }

            val payload = buildMap<String, Any?> {
                put("rideId", ride.id)
                put("riderId", ride.riderId)
                put("driverId", uid)
                putAll(updates)
                put("createdAt", FieldValue.serverTimestamp())
            }.filterValues { it != null }

            db.runTransaction(strictOnlineTxOptions) { txn ->
                val existing = txn.get(offerRef)
                if (existing.exists()) {
                    txn.update(offerRef, updates)
                } else {
                    txn.set(offerRef, payload)
                }
            }.await()
            Result.success(expiresAt)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun declineOffer(rideId: String, offerId: String): Result<Unit> {
        requireUserId()
        val path = "rides/$rideId/offers/$offerId"
        val offerRef = db.collection("rides").document(rideId).collection("offers").document(offerId)
        return try {
            db.runTransaction(strictOnlineTxOptions) { txn ->
                txn.update(
                    offerRef,
                    mapOf(
                        "status" to OfferStatus.DECLINED.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Atomic transaction locking the OPEN ride to a single accepted driver offer,
     * eliminating double-booking race conditions under high city load.
     */
    suspend fun acceptOfferAtomically(ride: Ride, offer: RideOffer): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val rideRef = db.collection("rides").document(ride.id)
        val offerRef = rideRef.collection("offers").document(offer.id)
        val driverBeacon = try {
            db.collection("active_drivers").document(offer.driverId).get().await()
        } catch (_: Exception) {
            null
        }
        val initialDriverLat = (driverBeacon?.get("lat") as? Number)?.toDouble()
            ?: (ride.pickupLat - 0.0045)
        val initialDriverLng = (driverBeacon?.get("lng") as? Number)?.toDouble()
            ?: (ride.pickupLng - 0.0045)
        val initialBearing = (driverBeacon?.get("bearing") as? Number)?.toDouble()
            ?: GeoHash.bearingDegrees(LatLng(initialDriverLat, initialDriverLng), LatLng(ride.pickupLat, ride.pickupLng))

        return try {
            db.runTransaction(strictOnlineTxOptions) { txn ->
                val rideSnap = txn.get(rideRef)
                val offerSnap = txn.get(offerRef)
                val currentStatus = RideStatus.fromRaw(rideSnap.getString("status"))
                if (!rideSnap.exists() || !RideStateMachine.canAccept(currentStatus, rideSnap.getString("driverId"))) {
                    throw IllegalStateException("This ride is no longer open.")
                }
                if (rideSnap.getString("riderId") != uid) {
                    throw IllegalStateException("Only the rider can accept an offer.")
                }
                if (!offerSnap.exists() || offerSnap.getString("status") != OfferStatus.PENDING.name) {
                    throw IllegalStateException("This offer is no longer available.")
                }

                val rideUpdate = buildMap<String, Any?> {
                    put("status", RideStatus.MATCHED.name)
                    put("driverId", offer.driverId)
                    put("driverName", offer.driverName.take(80))
                    if (offer.driverPhotoUrl.isNotBlank()) put("driverPhotoUrl", offer.driverPhotoUrl.take(600))
                    if (offer.driverPhone.isNotBlank()) put("driverPhone", offer.driverPhone.take(24))
                    if (offer.driverWalletNumber.isNotBlank()) put("driverWalletNumber", offer.driverWalletNumber.take(40))
                    put("vehicleSummary", offer.vehicleSummary.take(80))
                    if (offer.vehicleColor.isNotBlank()) put("driverVehicleColor", offer.vehicleColor.take(30))
                    put("vehiclePlate", offer.vehiclePlate.take(20))
                    if (offer.vehiclePhotoData.isNotBlank()) put("driverVehiclePhotoData", offer.vehiclePhotoData.take(40_000))
                    put("driverRatingAvg", offer.driverRating.coerceIn(0.0, 5.0))
                    put("driverRatingCount", offer.driverRatingCount.coerceAtLeast(0L))
                    put("driverTripsCount", offer.driverTripsCount.coerceAtLeast(0L))
                    put("acceptedOfferId", offer.id)
                    put("agreedFare", offer.offerPrice)
                    put("driverLat", initialDriverLat.coerceIn(-90.0, 90.0))
                    put("driverLng", initialDriverLng.coerceIn(-180.0, 180.0))
                    put("driverBearing", ((initialBearing % 360.0) + 360.0) % 360.0)
                    put("updatedAt", FieldValue.serverTimestamp())
                }.filterValues { it != null }

                txn.update(rideRef, rideUpdate)
                txn.update(
                    offerRef,
                    mapOf(
                        "status" to OfferStatus.ACCEPTED.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, rideRef.path)
            Result.failure(e)
        }
    }

    // --- Real-Time In-App Chat ---

    fun observeRideMessages(ride: Ride): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        val path = "rides/${ride.id}/messages"
        val query = if (uid == ride.riderId) {
            db.collection("rides").document(ride.id).collection("messages")
                .whereEqualTo("riderId", ride.riderId)
                .limit(100)
        } else {
            db.collection("rides").document(ride.id).collection("messages")
                .whereEqualTo("driverId", ride.driverId)
                .limit(100)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .guardFirestoreFlow(uid, OperationType.LIST, path)
        )
    }

    suspend fun sendMessage(
        ride: Ride,
        senderName: String,
        text: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanText = text.trim().take(500)
        if (cleanText.isEmpty()) return Result.success(Unit)
        val msgRef = db.collection("rides").document(ride.id).collection("messages").document()
        val rideRef = db.collection("rides").document(ride.id)
        return try {
            msgRef.set(
                mapOf(
                    "rideId" to ride.id,
                    "riderId" to ride.riderId,
                    "driverId" to ride.driverId,
                    "senderId" to uid,
                    "senderName" to senderName.trim().take(80).ifBlank { "User" },
                    "text" to cleanText,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (ride.statusEnum.isActiveForDriver) {
                rideRef.update(
                    mapOf(
                        "lastMessagePreview" to cleanText.take(120),
                        "lastMessageSenderId" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, msgRef.path)
            Result.failure(e)
        }
    }

    /**
     * Atomic first-captain-wins acceptance at the Rider's offered price.
     * Guarantees two captains tapping Accept simultaneously can NEVER claim the same ride.
     */
    suspend fun acceptRideAtRiderFareAtomically(
        ride: Ride,
        profile: UserProfile,
        driverLocation: LatLng
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val rideRef = db.collection("rides").document(ride.id)
        val bearing = GeoHash.bearingDegrees(driverLocation, LatLng(ride.pickupLat, ride.pickupLng))
        return try {
            db.runTransaction(strictOnlineTxOptions) { txn ->
                val snap = txn.get(rideRef)
                val currentStatus = RideStatus.fromRaw(snap.getString("status"))
                if (!snap.exists() || !RideStateMachine.canAccept(currentStatus, snap.getString("driverId"))) {
                    throw IllegalStateException("This ride was already taken by another captain.")
                }
                val rideVehicle = VehicleType.fromRaw(snap.getString("vehicleType"))
                if (rideVehicle != profile.vehicleTypeEnum) {
                    throw IllegalStateException("This ride requires a ${rideVehicle.labelEn} captain.")
                }
                val riderFare = (snap.get("riderOfferFare") as? Number)?.toDouble() ?: ride.riderOfferFare
                val rideUpdate = buildMap<String, Any?> {
                    put("status", RideStatus.MATCHED.name)
                    put("driverId", uid)
                    put("driverName", profile.displayName.trim().take(80).ifBlank { "Captain" })
                    if (profile.photoUrl.isNotBlank()) put("driverPhotoUrl", profile.photoUrl.take(600))
                    if (profile.mobileNumber.isNotBlank()) put("driverPhone", profile.mobileNumber.trim().take(24))
                    if (profile.walletNumber.isNotBlank()) put("driverWalletNumber", profile.walletNumber.trim().take(40))
                    put("vehicleSummary", profile.vehicleSummary.trim().take(80))
                    if (profile.vehicleColor.isNotBlank()) put("driverVehicleColor", profile.vehicleColor.trim().take(30))
                    put("vehiclePlate", profile.vehiclePlate.trim().uppercase().take(20).ifBlank { "EMB-100" })
                    if (profile.vehiclePhotoData.isNotBlank()) put("driverVehiclePhotoData", profile.vehiclePhotoData.take(40_000))
                    put("driverRatingAvg", profile.ratingAvg.coerceIn(0.0, 5.0))
                    put("driverRatingCount", profile.ratingCount.coerceAtLeast(0L))
                    put("driverTripsCount", profile.totalTrips.coerceAtLeast(0L))
                    put("agreedFare", riderFare)
                    put("driverLat", driverLocation.lat.coerceIn(-90.0, 90.0))
                    put("driverLng", driverLocation.lng.coerceIn(-180.0, 180.0))
                    put("driverBearing", ((bearing % 360.0) + 360.0) % 360.0)
                    put("updatedAt", FieldValue.serverTimestamp())
                }.filterValues { it != null }
                txn.update(rideRef, rideUpdate)
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, rideRef.path)
            Result.failure(e)
        }
    }

    suspend fun markRiderComing(rideId: String): Result<Unit> {
        requireUserId()
        val path = "rides/$rideId"
        return try {
            db.collection("rides").document(rideId).update(
                mapOf(
                    "riderIsComing" to true,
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

    /**
     * Anonymous mutual post-trip rating: writes the exact star score to a private
     * Admin-only subcollection (/rides/{rideId}/ratings/{raterId}), marks the ride
     * flag (riderRated / driverRated) without revealing stars, and updates the target's
     * aggregate ratingAvg/ratingCount atomically.
     */
    suspend fun submitAnonymousRating(
        ride: Ride,
        asRole: UserRole,
        stars: Int
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeStars = stars.coerceIn(1, 5)
        val targetUserId = if (asRole == UserRole.RIDER) ride.driverId else ride.riderId
        if (targetUserId.isBlank()) return Result.failure(IllegalStateException("Missing target user"))

        val rideRef = db.collection("rides").document(ride.id)
        val ratingRef = rideRef.collection("ratings").document(uid)

        return try {
            // Primary fast writes: save private rating + mark ride rated so UI closes immediately
            ratingRef.set(
                mapOf(
                    "rideId" to ride.id,
                    "raterId" to uid,
                    "targetUserId" to targetUserId,
                    "stars" to safeStars.toLong(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val flagField = if (asRole == UserRole.RIDER) "riderRated" else "driverRated"
            rideRef.update(
                mapOf(
                    flagField to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ratingRef.path)
            Result.failure(e)
        }
    }

    /** Executed off the UI path via BackgroundTaskQueue after trip/rating finishes. */
    suspend fun syncTargetAggregateRating(targetUserId: String, stars: Int): Result<Unit> {
        requireUserId()
        if (targetUserId.isBlank()) return Result.failure(IllegalArgumentException("Missing target user"))
        val safeStars = stars.coerceIn(1, 5)
        val targetRef = db.collection("users").document(targetUserId)
        return try {
            db.runTransaction(strictOnlineTxOptions) { txn ->
                val targetSnap = txn.get(targetRef)
                if (!targetSnap.exists()) return@runTransaction
                val oldAvg = (targetSnap.get("ratingAvg") as? Number)?.toDouble() ?: 5.0
                val oldCount = (targetSnap.get("ratingCount") as? Number)?.toLong() ?: 0L
                val newCount = oldCount + 1L
                val newAvg = (((oldAvg * oldCount) + safeStars) / newCount).coerceIn(1.0, 5.0)
                txn.update(
                    targetRef,
                    mapOf(
                        "ratingAvg" to (kotlin.math.round(newAvg * 100.0) / 100.0),
                        "ratingCount" to newCount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun incrementOwnCompletedTrips(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val ref = db.collection("users").document(uid)
        return try {
            db.runTransaction { txn ->
                val snap = txn.get(ref)
                if (!snap.exists()) return@runTransaction
                val prev = (snap.get("totalTrips") as? Number)?.toLong() ?: 0L
                txn.update(ref, mapOf("totalTrips" to prev + 1L, "updatedAt" to FieldValue.serverTimestamp()))
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- 5-Trip Customer App Reviews ---

    suspend fun submitAppReview(
        profile: UserProfile,
        role: UserRole,
        stars: Int,
        comment: String,
        ratedOnPlay: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val ref = db.collection("app_reviews").document()
        return try {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "userName" to profile.displayName.trim().take(80).ifBlank { "Cargo User" },
                    "userRole" to role.name,
                    "stars" to stars.coerceIn(1, 5).toLong(),
                    "comment" to comment.trim().take(500),
                    "ratedOnPlay" to ratedOnPlay,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    fun observeAppReviewsForAdmin(): Flow<List<AppReview>> = flow {
        val uid = auth.currentUser?.uid.orEmpty()
        val path = "app_reviews"
        emitAll(
            db.collection(path)
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AppReview::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .guardFirestoreFlow(uid, OperationType.LIST, path)
        )
    }

    // --- Admin Broadcast & Direct Notifications ---

    fun observeMyAdminNotifications(uid: String): Flow<List<AdminNotification>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "admin_notifications"
        emitAll(
            db.collection(path)
                .whereIn("targetUserId", listOf("ALL", uid))
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AdminNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .guardFirestoreFlow(uid, OperationType.LIST, path)
        )
    }

    suspend fun sendAdminNotification(
        targetUserId: String,
        targetName: String,
        title: String,
        body: String
    ): Result<Unit> {
        val ref = db.collection("admin_notifications").document()
        val cleanTitle = title.trim().take(80)
        val cleanBody = body.trim().take(300)
        if (cleanTitle.isEmpty() || cleanBody.isEmpty()) {
            return Result.failure(IllegalArgumentException("Title and message are required."))
        }
        return try {
            ref.set(
                mapOf(
                    "targetUserId" to targetUserId.trim().take(128).ifBlank { "ALL" },
                    "targetName" to targetName.trim().take(80),
                    "title" to cleanTitle,
                    "body" to cleanBody,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    fun observeAllAdminNotificationsForAdmin(): Flow<List<AdminNotification>> = flow {
        val uid = auth.currentUser?.uid.orEmpty()
        val path = "admin_notifications"
        emitAll(
            db.collection(path)
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AdminNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .guardFirestoreFlow(uid, OperationType.LIST, path)
        )
    }

    suspend fun deleteAdminNotification(notifId: String): Result<Unit> {
        val cleanId = notifId.trim()
        if (cleanId.isBlank()) return Result.failure(IllegalArgumentException("Invalid notification id."))
        val path = "admin_notifications/$cleanId"
        return try {
            db.collection("admin_notifications").document(cleanId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun markBroadcastNotificationsSeen(notifIds: Collection<String>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanNew = notifIds.map { it.trim() }.filter { it.isNotBlank() }
        if (cleanNew.isEmpty()) return Result.success(Unit)
        val path = "users/$uid"
        val ref = db.collection("users").document(uid)
        return try {
            db.runTransaction { txn ->
                val snap = txn.get(ref)
                if (!snap.exists()) return@runTransaction
                val current = (snap.get("seenNotificationIds") as? List<*>)
                    ?.mapNotNull { it as? String }
                    .orEmpty()
                val merged = (current + cleanNew).distinct().takeLast(150)
                txn.update(
                    ref,
                    mapOf(
                        "seenNotificationIds" to merged,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Global Pricing, Subscription Config & Admin Moderation ---

    fun observePricingConfig(): Flow<PricingConfig> = flow {
        val uid = auth.currentUser?.uid.orEmpty()
        val path = "config/pricing"
        emitAll(
            db.collection("config").document("pricing")
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) PricingConfig()
                    else snap.toObject(PricingConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: PricingConfig()
                }
                .guardFirestoreFlow(uid, OperationType.GET, path)
        )
    }

    suspend fun savePricingConfig(config: PricingConfig): Result<Unit> {
        val path = "config/pricing"
        return try {
            val carMin = config.minFare.coerceIn(1.0, 500.0)
            val carMax = config.maxFare.coerceIn(carMin, 10000.0)
            val mostakbalMin = config.mostakbalMinFare.coerceIn(1.0, 500.0)
            val mostakbalMax = config.mostakbalMaxFare.coerceIn(mostakbalMin, 10000.0)
            val motoMin = config.motoMinFare.coerceIn(1.0, 500.0)
            val motoMax = config.motoMaxFare.coerceIn(motoMin, 10000.0)
            val payload = mapOf(
                "baseFare" to config.baseFare.coerceIn(0.0, 500.0),
                "perKmRate" to config.perKmRate.coerceIn(0.1, 100.0),
                "perMinRate" to config.perMinRate.coerceIn(0.0, 50.0),
                "minFare" to carMin,
                "maxFare" to carMax,
                "mostakbalMinFare" to mostakbalMin,
                "mostakbalMaxFare" to mostakbalMax,
                "surgeMultiplier" to config.surgeMultiplier.coerceIn(0.5, 5.0),
                "currencyLabel" to config.currencyLabel.trim().take(8).ifBlank { "EGP" },
                "motoBaseFare" to config.motoBaseFare.coerceIn(0.0, 500.0),
                "motoPerKmRate" to config.motoPerKmRate.coerceIn(0.1, 100.0),
                "motoPerMinRate" to config.motoPerMinRate.coerceIn(0.0, 50.0),
                "motoMinFare" to motoMin,
                "motoMaxFare" to motoMax,
                "monthlySubscriptionFee" to config.monthlySubscriptionFee.coerceIn(0.0, 10000.0),
                "enforceSubscription" to config.enforceSubscription,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("config").document("pricing").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeAllUsersForAdmin(): Flow<List<UserProfile>> = flow {
        val uid = auth.currentUser?.uid.orEmpty()
        val path = "users"
        emitAll(
            db.collection("users")
                .limit(200)
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending {
                            when (it.verificationStatus) {
                                "PENDING_REVIEW" -> 3
                                "NONE" -> 2
                                "REJECTED" -> 1
                                else -> 0
                            }
                        }
                }
                .guardFirestoreFlow(uid, OperationType.LIST, path)
        )
    }

    fun observeAllRidesForAdmin(): Flow<List<Ride>> = flow {
        val uid = auth.currentUser?.uid.orEmpty()
        val path = "rides"
        emitAll(
            db.collection("rides")
                .limit(150)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Ride::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .guardFirestoreFlow(uid, OperationType.LIST, path)
        )
    }

    suspend fun updateCaptainVerificationStatus(targetUserId: String, status: String): Result<Unit> {
        val path = "users/$targetUserId"
        val safeStatus = status.takeIf { it in setOf("NONE", "PENDING_REVIEW", "VERIFIED", "REJECTED") }
            ?: return Result.failure(IllegalArgumentException("Invalid status"))
        return try {
            db.collection("users").document(targetUserId).update(
                mapOf(
                    "verificationStatus" to safeStatus,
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

    suspend fun updateUserBan(targetUserId: String, bannedUntilMillis: Long, reason: String = ""): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            db.collection("users").document(targetUserId).update(
                mapOf(
                    "bannedUntilMillis" to bannedUntilMillis.coerceAtLeast(0L),
                    "banReason" to reason.trim().take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (bannedUntilMillis > System.currentTimeMillis()) {
                runCatching { db.collection("active_drivers").document(targetUserId).delete().await() }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setUserDisabled(targetUserId: String, disabled: Boolean): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            db.collection("users").document(targetUserId).update(
                mapOf(
                    "accountDisabled" to disabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (disabled) {
                runCatching { db.collection("active_drivers").document(targetUserId).delete().await() }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteUserProfile(targetUserId: String): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            runCatching { db.collection("active_drivers").document(targetUserId).delete().await() }
            db.collection("users").document(targetUserId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCaptainSubscription(targetUserId: String, activeUntilMillis: Long): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            db.collection("users").document(targetUserId).update(
                mapOf(
                    "subscriptionActiveUntilMillis" to activeUntilMillis.coerceAtLeast(0L),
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

    suspend fun updateCaptainSubscriptionExempt(targetUserId: String, exempt: Boolean): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            db.collection("users").document(targetUserId).update(
                mapOf(
                    "subscriptionExempt" to exempt,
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

    // --- Admin-Issued 15-Character Short-Lived Single-Use Recovery Codes ---

    fun observeRecoveryCodesForAdmin(): Flow<List<RecoveryCode>> = flow {
        val uid = auth.currentUser?.uid.orEmpty()
        val path = "recovery_codes"
        emitAll(
            db.collection(path)
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(RecoveryCode::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.expiresAtMillis }
                }
                .guardFirestoreFlow(uid, OperationType.LIST, path)
        )
    }

    suspend fun generateRecoveryCode(
        targetContact: String,
        targetUserId: String = "",
        ttlMinutes: Int = 30
    ): Result<RecoveryCode> {
        val cleanContact = targetContact.trim().take(100)
        if (cleanContact.length < 3) {
            return Result.failure(IllegalArgumentException("Enter a valid phone number or email."))
        }
        val safeTtl = ttlMinutes.coerceIn(5, 180)
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val rng = SecureRandom()
        val code = buildString(15) {
            repeat(15) { append(alphabet[rng.nextInt(alphabet.length)]) }
        }
        val expiresAtMillis = System.currentTimeMillis() + safeTtl * 60_000L
        val path = "recovery_codes/$code"
        return try {
            val payload = buildMap<String, Any?> {
                put("code", code)
                put("targetContact", cleanContact)
                if (targetUserId.isNotBlank()) put("targetUserId", targetUserId.trim().take(128))
                put("expiresAtMillis", expiresAtMillis)
                put("used", false)
                put("usedAtMillis", 0L)
                put("createdAt", FieldValue.serverTimestamp())
            }.filterValues { it != null }
            db.collection("recovery_codes").document(code).set(payload).await()
            Result.success(
                RecoveryCode(
                    id = code,
                    code = code,
                    targetContact = cleanContact,
                    targetUserId = targetUserId.trim(),
                    expiresAtMillis = expiresAtMillis,
                    used = false
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun revokeRecoveryCode(code: String): Result<Unit> {
        val cleanCode = code.trim().uppercase()
        if (cleanCode.length != 15) return Result.failure(IllegalArgumentException("Invalid code."))
        val path = "recovery_codes/$cleanCode"
        return try {
            db.collection("recovery_codes").document(cleanCode).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun redeemRecoveryCode(
        code: String,
        contactHint: String
    ): Result<RecoveryCode> {
        val cleanCode = code.trim().uppercase().filter { it.isLetterOrDigit() }
        if (cleanCode.length != 15) {
            return Result.failure(IllegalArgumentException("Recovery code must be exactly 15 characters."))
        }
        val ref = db.collection("recovery_codes").document(cleanCode)
        val cleanHint = contactHint.trim()
        return try {
            val redeemed = db.runTransaction { txn ->
                val snap = txn.get(ref)
                if (!snap.exists()) {
                    throw IllegalStateException("Recovery code not found.")
                }
                val used = snap.getBoolean("used") ?: true
                val expiresAt = (snap.get("expiresAtMillis") as? Number)?.toLong() ?: 0L
                val targetContact = snap.getString("targetContact").orEmpty()
                if (used) {
                    throw IllegalStateException("This recovery code has already been used.")
                }
                if (System.currentTimeMillis() >= expiresAt) {
                    throw IllegalStateException("This recovery code has expired. Contact Admin on $ADMIN_SUPPORT_PHONE.")
                }
                if (cleanHint.isNotEmpty() &&
                    !targetContact.equals(cleanHint, ignoreCase = true) &&
                    targetContact.filter { it.isDigit() }.takeLast(8) != cleanHint.filter { it.isDigit() }.takeLast(8).ifEmpty { "__no_match__" }
                ) {
                    throw IllegalStateException("This code does not match the entered phone/email.")
                }
                val now = System.currentTimeMillis()
                txn.update(
                    ref,
                    mapOf(
                        "used" to true,
                        "usedAtMillis" to now
                    )
                )
                RecoveryCode(
                    id = cleanCode,
                    code = cleanCode,
                    targetContact = targetContact,
                    targetUserId = snap.getString("targetUserId").orEmpty(),
                    expiresAtMillis = expiresAt,
                    used = true,
                    usedAtMillis = now
                )
            }.await()
            Result.success(redeemed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- In-App Password Reset Code Requests (User -> Admin) ---

    suspend fun submitPasswordResetRequest(
        userName: String,
        contact: String
    ): Result<String> {
        val cleanName = userName.trim().ifBlank { "Cargo User" }.take(80)
        val cleanContact = contact.trim().take(100)
        if (cleanContact.length < 3) {
            return Result.failure(IllegalArgumentException("أدخل رقم موبايل أو إيميل صحيح."))
        }
        val path = "password_reset_requests"
        return try {
            val uid = requireUserId()
            val docRef = db.collection(path).document()
            val payload = mapOf(
                "userId" to uid,
                "userName" to cleanName,
                "contact" to cleanContact,
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observePasswordResetRequestsForAdmin(): Flow<List<PasswordResetRequest>> = flow {
        val uid = auth.currentUser?.uid.orEmpty()
        val path = "password_reset_requests"
        emitAll(
            db.collection(path)
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PasswordResetRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareBy<PasswordResetRequest> { if (it.status == "PENDING") 0 else 1 }
                                .thenByDescending { it.createdAt?.toDate()?.time ?: 0L }
                        )
                }
                .guardFirestoreFlow(uid, OperationType.LIST, path)
        )
    }

    suspend fun markPasswordResetRequestFulfilled(requestId: String): Result<Unit> {
        val cleanId = requestId.trim()
        if (cleanId.isBlank()) return Result.failure(IllegalArgumentException("Invalid request id."))
        val path = "password_reset_requests/$cleanId"
        return try {
            db.collection("password_reset_requests")
                .document(cleanId)
                .update("status", "FULFILLED")
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- FCM Token & Background Worker Fetch Helpers ---

    suspend fun updateFcmToken(token: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val clean = token.trim().take(512)
        if (clean.isBlank()) return Result.success(Unit)
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) return Result.success(Unit)
            if (snap.getString("fcmToken") == clean) return Result.success(Unit)
            docRef.update(
                mapOf(
                    "fcmToken" to clean,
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

    suspend fun fetchProfileOnce(uid: String): UserProfile? = runCatching {
        if (uid.isBlank()) return@runCatching null
        db.collection("users").document(uid).get().await()
            .takeIf { it.exists() }
            ?.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    }.getOrNull()

    suspend fun fetchAdminNotificationsOnce(uid: String): List<AdminNotification> = runCatching {
        if (uid.isBlank()) return@runCatching emptyList()
        db.collection("admin_notifications")
            .whereIn("targetUserId", listOf("ALL", uid))
            .limit(30)
            .get()
            .await()
            .toObjects(AdminNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }.getOrDefault(emptyList())

    suspend fun fetchActiveRiderRideOnce(uid: String): Ride? = runCatching {
        if (uid.isBlank()) return@runCatching null
        db.collection("rides")
            .whereEqualTo("riderId", uid)
            .limit(20)
            .get()
            .await()
            .toObjects(Ride::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .filter { it.statusEnum.isActiveForRider }
            .maxByOrNull { it.createdAt?.toDate()?.time ?: 0L }
    }.getOrNull()

    suspend fun fetchPendingOffersOnce(rideId: String): List<RideOffer> = runCatching {
        if (rideId.isBlank()) return@runCatching emptyList()
        val now = System.currentTimeMillis()
        db.collection("rides").document(rideId).collection("offers")
            .limit(30)
            .get()
            .await()
            .toObjects(RideOffer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .filter {
                it.statusEnum == OfferStatus.PENDING &&
                    (it.expiresAtMillis <= 0L || it.expiresAtMillis > now)
            }
    }.getOrDefault(emptyList())

    suspend fun fetchActiveDriverRideOnce(uid: String): Ride? = runCatching {
        if (uid.isBlank()) return@runCatching null
        db.collection("rides")
            .whereEqualTo("driverId", uid)
            .limit(20)
            .get()
            .await()
            .toObjects(Ride::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .filter { it.statusEnum.isActiveForDriver }
            .maxByOrNull { it.createdAt?.toDate()?.time ?: 0L }
    }.getOrNull()

    suspend fun fetchOpenRidesOnce(): List<Ride> = runCatching {
        db.collection("rides")
            .whereEqualTo("status", RideStatus.OPEN.name)
            .limit(40)
            .get()
            .await()
            .toObjects(Ride::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }.getOrDefault(emptyList())

    // --- App Release & Update Control ---

    fun observeAppReleaseConfig(): Flow<AppReleaseConfig> = flow {
        val uid = auth.currentUser?.uid.orEmpty()
        val path = "config/release"
        emitAll(
            db.collection("config").document("release")
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) AppReleaseConfig()
                    else snap.toObject(AppReleaseConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: AppReleaseConfig()
                }
                .guardFirestoreFlow(uid, OperationType.GET, path)
        )
    }

    suspend fun saveAppReleaseConfig(config: AppReleaseConfig): Result<Unit> {
        val path = "config/release"
        val latestCode = config.latestVersionCode.coerceIn(1L, 100_000L)
        val minCode = config.minSupportedVersionCode.coerceIn(1L, latestCode)
        val cleanName = config.latestVersionName.trim().take(24).ifBlank { "1.5" }
        val cleanUrl = config.updateUrl.trim().take(400)
        if (cleanUrl.isNotEmpty() && !cleanUrl.startsWith("https://")) {
            return Result.failure(IllegalArgumentException("Update URL must start with https:// or be empty."))
        }
        return try {
            val payload = mapOf(
                "latestVersionCode" to latestCode,
                "latestVersionName" to cleanName,
                "minSupportedVersionCode" to minCode,
                "updateUrl" to cleanUrl,
                "releaseNotes" to config.releaseNotes.trim().take(400),
                "maintenanceMode" to config.maintenanceMode,
                "maintenanceMessage" to config.maintenanceMessage.trim().take(240),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("config").document("release").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Seasonal App Theme Control (Admin Write, Signed-In Read) ---

    fun observeThemeConfig(): Flow<AppThemeId> = flow {
        val uid = auth.currentUser?.uid.orEmpty()
        val path = "config/theme"
        emitAll(
            db.collection("config").document("theme")
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) {
                        AppThemeId.STANDARD
                    } else {
                        AppThemeId.fromWire(snap.getString("activeTheme"))
                    }
                }
                .guardFirestoreFlow(uid, OperationType.GET, path)
        )
    }

    suspend fun saveThemeConfig(theme: AppThemeId): Result<Unit> {
        val path = "config/theme"
        return try {
            val payload = mapOf(
                "activeTheme" to theme.wireId,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("config").document("theme").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
