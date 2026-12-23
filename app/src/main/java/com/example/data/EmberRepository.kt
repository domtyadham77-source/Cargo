package com.example.data

import android.content.Context
import com.example.R
import com.example.geo.CityPlace
import com.example.geo.GeoHash
import com.example.geo.LatLng
import com.google.firebase.Firebase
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

class EmberRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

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
        docsUploadedCount: Int = 0
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val cleanName = displayName.trim().take(80).ifBlank { "Cargo User" }
            val cleanMobile = mobileNumber.trim().take(24)
            val cleanMake = vehicleMakeModel.trim().take(60)
            val cleanColor = vehicleColor.trim().take(30)
            val cleanPlate = vehiclePlate.trim().uppercase().take(20)
            val safeDocs = docsUploadedCount.coerceIn(0, 5)
            val nextStatus = if (safeDocs > 0) "PENDING_REVIEW" else "NONE"
            if (!snap.exists()) {
                val payload = buildMap<String, Any?> {
                    put("userId", uid)
                    put("displayName", cleanName)
                    put("photoUrl", photoUrl.trim().take(600))
                    if (cleanMobile.isNotEmpty()) put("mobileNumber", cleanMobile)
                    put("preferredRole", initialRole.name)
                    put("vehicleMakeModel", cleanMake.ifBlank { "Toyota Camry" })
                    put("vehicleColor", cleanColor.ifBlank { "Black" })
                    put("vehiclePlate", cleanPlate.ifBlank { "EMB-${uid.take(3).uppercase()}" })
                    put("ratingAvg", 5.0)
                    put("ratingCount", 0L)
                    put("totalTrips", 0L)
                    put("verificationStatus", nextStatus)
                    put("docsUploadedCount", safeDocs.toLong())
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }.filterValues { it != null }
                docRef.set(payload).await()
            } else if (cleanMobile.isNotEmpty() || cleanMake.isNotEmpty() || safeDocs > 0) {
                val updates = buildMap<String, Any?> {
                    if (cleanName.isNotBlank() && cleanName != "Cargo User") put("displayName", cleanName)
                    if (cleanMobile.isNotEmpty()) put("mobileNumber", cleanMobile)
                    put("preferredRole", initialRole.name)
                    if (cleanMake.isNotEmpty()) put("vehicleMakeModel", cleanMake)
                    if (cleanColor.isNotEmpty()) put("vehicleColor", cleanColor)
                    if (cleanPlate.isNotEmpty()) put("vehiclePlate", cleanPlate)
                    if (safeDocs > 0) {
                        put("verificationStatus", "PENDING_REVIEW")
                        put("docsUploadedCount", safeDocs.toLong())
                    }
                    put("updatedAt", FieldValue.serverTimestamp())
                }.filterValues { it != null }
                docRef.update(updates).await()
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
            db.collection("users").document(uid).update(
                mapOf(
                    "docsUploadedCount" to safeDocs.toLong(),
                    "verificationStatus" to if (safeDocs > 0) "PENDING_REVIEW" else "NONE",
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
            db.collection("users").document(uid).update(
                mapOf(
                    "preferredRole" to role.name,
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

    suspend fun updateVehicleDetails(
        makeModel: String,
        color: String,
        plate: String,
        displayName: String,
        mobileNumber: String = ""
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val cleanName = displayName.trim().take(80).ifBlank { "Cargo Driver" }
            val cleanMake = makeModel.trim().take(60).ifBlank { "City Sedan" }
            val cleanColor = color.trim().take(30).ifBlank { "Black" }
            val cleanPlate = plate.trim().uppercase().take(20).ifBlank { "EMB-100" }
            val cleanMobile = mobileNumber.trim().take(24)
            val updates = buildMap<String, Any?> {
                put("displayName", cleanName)
                put("vehicleMakeModel", cleanMake)
                put("vehicleColor", cleanColor)
                put("vehiclePlate", cleanPlate)
                if (cleanMobile.isNotEmpty()) put("mobileNumber", cleanMobile)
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
        note: String
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("rides").document()
        val path = docRef.path
        return try {
            val distKm = GeoHash.haversineKm(LatLng(pickup.lat, pickup.lng), LatLng(dropoff.lat, dropoff.lng))
                .coerceIn(0.1, 200.0)
            val etaMins = GeoHash.estimateMinutes(distKm).toLong().coerceIn(1L, 300L)
            val suggested = GeoHash.calculateSuggestedFare(distKm, etaMins.toInt()).coerceIn(1.0, 10000.0)
            val safeOffer = riderOfferFare.coerceIn(1.0, 10000.0)
            val cleanNote = note.trim().take(200)
            val payload = buildMap<String, Any?> {
                put("riderId", uid)
                put("riderName", profile.displayName.trim().take(80).ifBlank { "Passenger" })
                if (profile.photoUrl.isNotBlank()) put("riderPhotoUrl", profile.photoUrl.take(600))
                put("status", RideStatus.OPEN.name)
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
                if (cleanNote.isNotEmpty()) put("note", cleanNote)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }.filterValues { it != null }

            docRef.set(payload).await()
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
        return try {
            db.collection("rides").document(rideId).update(
                mapOf(
                    "riderOfferFare" to newFare.coerceIn(1.0, 10000.0),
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

    suspend fun cancelRide(rideId: String): Result<Unit> {
        requireUserId()
        val path = "rides/$rideId"
        return try {
            db.collection("rides").document(rideId).update(
                mapOf(
                    "status" to RideStatus.CANCELLED.name,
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
            db.collection("rides").document(rideId).update(updates).await()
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

    suspend fun submitRiderRating(rideId: String, stars: Int): Result<Unit> {
        requireUserId()
        val path = "rides/$rideId"
        return try {
            db.collection("rides").document(rideId).update(
                mapOf(
                    "riderRatingGiven" to stars.coerceIn(1, 5).toLong(),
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
        } else {
            db.collection("rides").document(rideId).collection("offers")
                .whereEqualTo("driverId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(RideOffer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .guardFirestoreFlow(uid, OperationType.LIST, path)
        )
    }

    suspend fun submitDriverOffer(
        ride: Ride,
        profile: UserProfile,
        offerPrice: Double,
        driverLocation: LatLng
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val offerRef = db.collection("rides").document(ride.id).collection("offers").document(uid)
        val path = offerRef.path
        return try {
            val existing = offerRef.get().await()
            val distToPickup = GeoHash.haversineKm(driverLocation, LatLng(ride.pickupLat, ride.pickupLng))
                .coerceIn(0.0, 100.0)
            val etaMins = GeoHash.estimateMinutes(distToPickup).toLong().coerceIn(1L, 180L)
            val safePrice = offerPrice.coerceIn(1.0, 10000.0)

            if (existing.exists() && existing.getString("status") == OfferStatus.PENDING.name) {
                offerRef.update(
                    mapOf(
                        "offerPrice" to safePrice,
                        "etaMinutes" to etaMins,
                        "distanceToPickupKm" to kotlin.math.round(distToPickup * 10.0) / 10.0,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = buildMap<String, Any?> {
                    put("rideId", ride.id)
                    put("riderId", ride.riderId)
                    put("driverId", uid)
                    put("driverName", profile.displayName.trim().take(80).ifBlank { "Driver" })
                    if (profile.photoUrl.isNotBlank()) put("driverPhotoUrl", profile.photoUrl.take(600))
                    put("vehicleSummary", profile.vehicleSummary.trim().take(80))
                    put("vehiclePlate", profile.vehiclePlate.trim().uppercase().take(20).ifBlank { "EMB-100" })
                    put("driverRating", profile.ratingAvg.coerceIn(0.0, 5.0))
                    put("offerPrice", safePrice)
                    put("etaMinutes", etaMins)
                    put("distanceToPickupKm", kotlin.math.round(distToPickup * 10.0) / 10.0)
                    put("status", OfferStatus.PENDING.name)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }.filterValues { it != null }
                offerRef.set(payload).await()
            }
            Result.success(Unit)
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
        return try {
            db.collection("rides").document(rideId).collection("offers").document(offerId).update(
                mapOf(
                    "status" to OfferStatus.DECLINED.name,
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
            db.runTransaction { txn ->
                val rideSnap = txn.get(rideRef)
                val offerSnap = txn.get(offerRef)
                if (!rideSnap.exists() || rideSnap.getString("status") != RideStatus.OPEN.name) {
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
                    put("vehicleSummary", offer.vehicleSummary.take(80))
                    put("vehiclePlate", offer.vehiclePlate.take(20))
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
        } else {
            db.collection("rides").document(ride.id).collection("messages")
                .whereEqualTo("driverId", ride.driverId)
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

    // --- Global Pricing Config & Admin Operations ---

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
            val payload = mapOf(
                "baseFare" to config.baseFare.coerceIn(0.0, 500.0),
                "perKmRate" to config.perKmRate.coerceIn(0.1, 100.0),
                "perMinRate" to config.perMinRate.coerceIn(0.0, 50.0),
                "minFare" to config.minFare.coerceIn(1.0, 500.0),
                "surgeMultiplier" to config.surgeMultiplier.coerceIn(0.5, 5.0),
                "currencyLabel" to config.currencyLabel.trim().take(8).ifBlank { "$" },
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
}
