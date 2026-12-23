package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val ADMIN_EMAIL = "domtyadham77@gmail.com"

fun isAdminEmail(email: String?): Boolean =
    email?.trim()?.equals(ADMIN_EMAIL, ignoreCase = true) == true

enum class UserRole {
    RIDER,
    DRIVER;

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: RIDER
    }
}

enum class RideStatus(val label: String) {
    OPEN("Finding Drivers"),
    MATCHED("Driver On The Way"),
    ARRIVED("Driver Arrived"),
    IN_PROGRESS("On Trip"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    val isActiveForRider: Boolean
        get() = this == OPEN || this == MATCHED || this == ARRIVED || this == IN_PROGRESS

    val isActiveForDriver: Boolean
        get() = this == MATCHED || this == ARRIVED || this == IN_PROGRESS

    val isChatAvailable: Boolean
        get() = this == MATCHED || this == ARRIVED || this == IN_PROGRESS || this == COMPLETED

    companion object {
        fun fromRaw(raw: String?): RideStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

enum class OfferStatus {
    PENDING,
    ACCEPTED,
    DECLINED;

    companion object {
        fun fromRaw(raw: String?): OfferStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class OfferSortMode(val label: String) {
    BEST("Best Match"),
    PRICE("Lowest Fare"),
    ETA("Fastest ETA")
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Cargo Rider",
    val photoUrl: String = "",
    val mobileNumber: String = "",
    val preferredRole: String = UserRole.RIDER.name,
    val vehicleMakeModel: String = "Toyota Camry",
    val vehicleColor: String = "Black",
    val vehiclePlate: String = "EMB-204",
    val ratingAvg: Double = 5.0,
    val ratingCount: Long = 0L,
    val totalTrips: Long = 0L,
    val verificationStatus: String = "NONE",
    val docsUploadedCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val roleEnum: UserRole get() = UserRole.fromRaw(preferredRole)
    val vehicleSummary: String
        get() = listOf(vehicleColor, vehicleMakeModel)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { "City Sedan" }
}

@Keep
@IgnoreExtraProperties
data class ActiveDriver(
    @DocumentId val id: String = "",
    val driverId: String = "",
    val online: Boolean = false,
    val geohash6: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val bearing: Double = 0.0,
    val driverName: String = "",
    val vehicleSummary: String = "",
    val ratingAvg: Double = 5.0,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Ride(
    @DocumentId val id: String = "",
    val riderId: String = "",
    val riderName: String = "",
    val riderPhotoUrl: String = "",
    val driverId: String = "",
    val driverName: String = "",
    val driverPhotoUrl: String = "",
    val vehicleSummary: String = "",
    val vehiclePlate: String = "",
    val acceptedOfferId: String = "",
    val status: String = RideStatus.OPEN.name,
    val pickupName: String = "",
    val pickupLat: Double = 0.0,
    val pickupLng: Double = 0.0,
    val pickupGeohash: String = "",
    val dropoffName: String = "",
    val dropoffLat: Double = 0.0,
    val dropoffLng: Double = 0.0,
    val distanceKm: Double = 0.0,
    val etaMinutes: Long = 0L,
    val suggestedFare: Double = 0.0,
    val riderOfferFare: Double = 0.0,
    val agreedFare: Double? = null,
    val note: String = "",
    val driverLat: Double? = null,
    val driverLng: Double? = null,
    val driverBearing: Double? = null,
    val riderRatingGiven: Long? = null,
    val lastMessagePreview: String = "",
    val lastMessageSenderId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: RideStatus get() = RideStatus.fromRaw(status)
    val displayFare: Double get() = agreedFare ?: riderOfferFare
}

@Keep
@IgnoreExtraProperties
data class RideOffer(
    @DocumentId val id: String = "",
    val rideId: String = "",
    val riderId: String = "",
    val driverId: String = "",
    val driverName: String = "",
    val driverPhotoUrl: String = "",
    val vehicleSummary: String = "",
    val vehiclePlate: String = "",
    val driverRating: Double = 5.0,
    val offerPrice: Double = 0.0,
    val etaMinutes: Long = 1L,
    val distanceToPickupKm: Double = 0.0,
    val status: String = OfferStatus.PENDING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: OfferStatus get() = OfferStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val rideId: String = "",
    val riderId: String = "",
    val driverId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PricingConfig(
    val baseFare: Double = 3.25,
    val perKmRate: Double = 1.65,
    val perMinRate: Double = 0.22,
    val minFare: Double = 4.0,
    val surgeMultiplier: Double = 1.0,
    val currencyLabel: String = "$",
    @ServerTimestamp val updatedAt: Timestamp? = null
)
