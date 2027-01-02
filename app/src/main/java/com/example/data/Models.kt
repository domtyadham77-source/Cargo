package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val ADMIN_EMAIL = "domtyadham77@gmail.com"
const val ADMIN_SUPPORT_PHONE = "01031730512"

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

enum class VehicleType(val labelEn: String, val labelAr: String, val seats: Int) {
    CAR("Car", "عربية", 4),
    MOTORCYCLE("Motorcycle", "موتوسيكل", 1);

    companion object {
        fun fromRaw(raw: String?): VehicleType =
            entries.firstOrNull { it.name == raw } ?: CAR
    }
}

enum class PaymentMethod(val labelEn: String, val labelAr: String) {
    CASH("Cash", "كاش"),
    INSTAPAY("InstaPay", "إنستاباي"),
    VODAFONE_CASH("Vodafone Cash", "فودافون كاش");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: CASH
    }
}

const val OFFER_DURATION_MS: Long = 30_000L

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
    val email: String = "",
    val photoUrl: String = "",
    val mobileNumber: String = "",
    val walletNumber: String = "",
    val preferredRole: String = UserRole.RIDER.name,
    val vehicleType: String = VehicleType.CAR.name,
    val vehicleMakeModel: String = "Toyota Camry",
    val vehicleColor: String = "Black",
    val vehiclePlate: String = "EMB-204",
    val vehiclePhotoData: String = "",
    val ratingAvg: Double = 5.0,
    val ratingCount: Long = 0L,
    val totalTrips: Long = 0L,
    val cancellationCount: Long = 0L,
    val verificationStatus: String = "NONE",
    val docsUploadedCount: Long = 0L,
    val hasRiderAccount: Boolean = false,
    val hasCaptainAccount: Boolean = false,
    val bannedUntilMillis: Long = 0L,
    val banReason: String = "",
    val accountDisabled: Boolean = false,
    val subscriptionActiveUntilMillis: Long = 0L,
    val subscriptionExempt: Boolean = false,
    val seenNotificationIds: List<String> = emptyList(),
    val fcmToken: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val roleEnum: UserRole get() = UserRole.fromRaw(preferredRole)
    val vehicleTypeEnum: VehicleType get() = VehicleType.fromRaw(vehicleType)
    val isCurrentlyBanned: Boolean get() = bannedUntilMillis > System.currentTimeMillis()
    val hasActiveSubscription: Boolean get() = subscriptionActiveUntilMillis > System.currentTimeMillis()
    val subscriptionDaysLeft: Long
        get() = if (!hasActiveSubscription) 0L
        else ((subscriptionActiveUntilMillis - System.currentTimeMillis()) / (24L * 3600L * 1000L) + 1L).coerceAtLeast(1L)
    val subscriptionExpiresSoon: Boolean
        get() = hasActiveSubscription && (subscriptionActiveUntilMillis - System.currentTimeMillis()) <= 3L * 24L * 3600L * 1000L
    val isVerifiedCaptain: Boolean get() = verificationStatus == "VERIFIED"
    val riderAccountEnabled: Boolean
        get() = hasRiderAccount || roleEnum == UserRole.RIDER
    val captainAccountEnabled: Boolean
        get() = hasCaptainAccount || roleEnum == UserRole.DRIVER || verificationStatus == "VERIFIED" || (!hasRiderAccount && (verificationStatus != "NONE" || docsUploadedCount > 0L))
    val canSwitchDualAccounts: Boolean
        get() = riderAccountEnabled && captainAccountEnabled && isVerifiedCaptain
    val hasValidDisplayName: Boolean
        get() {
            val clean = displayName.trim()
            return clean.length >= 3 && clean != "Cargo User" && clean != "Cargo Rider"
        }
    val hasValidMobile: Boolean
        get() = mobileNumber.count { it.isDigit() } >= 10
    val hasCompleteVehicleDetails: Boolean
        get() {
            val plateClean = vehiclePlate.trim().uppercase()
            val makeClean = vehicleMakeModel.trim()
            val colorClean = vehicleColor.trim()
            val isAutoPlate = plateClean.isBlank() || (plateClean.startsWith("EMB-") && plateClean.length <= 7)
            return makeClean.length >= 3 && colorClean.length >= 2 && plateClean.length >= 3 && !isAutoPlate
        }
    fun requiresProfileCompletion(isAdmin: Boolean): Boolean {
        if (isAdmin) return false
        if (!hasValidDisplayName || !hasValidMobile) return true
        val needsCaptainDetails = (roleEnum == UserRole.DRIVER || (captainAccountEnabled && !riderAccountEnabled)) &&
            verificationStatus != "VERIFIED"
        if (needsCaptainDetails && (!hasCompleteVehicleDetails || docsUploadedCount < 5L)) {
            return true
        }
        return false
    }
    val vehicleSummary: String
        get() = listOf(vehicleColor, vehicleMakeModel)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { if (vehicleTypeEnum == VehicleType.MOTORCYCLE) "Motorcycle" else "City Sedan" }
}

@Keep
@IgnoreExtraProperties
data class ActiveDriver(
    @DocumentId val id: String = "",
    val driverId: String = "",
    val online: Boolean = false,
    val vehicleType: String = VehicleType.CAR.name,
    val geohash6: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val bearing: Double = 0.0,
    val driverName: String = "",
    val vehicleSummary: String = "",
    val ratingAvg: Double = 5.0,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val vehicleTypeEnum: VehicleType get() = VehicleType.fromRaw(vehicleType)
}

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
    val driverPhone: String = "",
    val driverWalletNumber: String = "",
    val vehicleType: String = VehicleType.CAR.name,
    val vehicleSummary: String = "",
    val vehiclePlate: String = "",
    val driverVehicleColor: String = "",
    val driverVehiclePhotoData: String = "",
    val driverRatingAvg: Double = 5.0,
    val driverRatingCount: Long = 0L,
    val driverTripsCount: Long = 0L,
    val paymentMethod: String = PaymentMethod.CASH.name,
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
    val riderRated: Boolean = false,
    val driverRated: Boolean = false,
    val riderIsComing: Boolean = false,
    val cancelReason: String = "",
    val cancelledByName: String = "",
    val cancelledByRole: String = "",
    val cancelledById: String = "",
    val lastMessagePreview: String = "",
    val lastMessageSenderId: String = "",
    val hiddenByRider: Boolean = false,
    val hiddenByDriver: Boolean = false,
    val roundTrip: Boolean = false,
    val tripLeg: String = "OUTBOUND",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: RideStatus get() = RideStatus.fromRaw(status)
    val vehicleTypeEnum: VehicleType get() = VehicleType.fromRaw(vehicleType)
    val paymentMethodEnum: PaymentMethod get() = PaymentMethod.fromRaw(paymentMethod)
    val displayFare: Double get() = agreedFare ?: riderOfferFare
    val isReturnLeg: Boolean get() = roundTrip && tripLeg == "RETURN"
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
    val driverPhone: String = "",
    val driverWalletNumber: String = "",
    val vehicleType: String = VehicleType.CAR.name,
    val vehicleSummary: String = "",
    val vehicleColor: String = "",
    val vehiclePlate: String = "",
    val vehiclePhotoData: String = "",
    val driverRating: Double = 5.0,
    val driverRatingCount: Long = 0L,
    val driverTripsCount: Long = 0L,
    val offerPrice: Double = 0.0,
    val etaMinutes: Long = 1L,
    val distanceToPickupKm: Double = 0.0,
    val expiresAtMillis: Long = 0L,
    val status: String = OfferStatus.PENDING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: OfferStatus get() = OfferStatus.fromRaw(status)
    val vehicleTypeEnum: VehicleType get() = VehicleType.fromRaw(vehicleType)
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
    val baseFare: Double = 15.0,
    val perKmRate: Double = 7.0,
    val perMinRate: Double = 1.0,
    val minFare: Double = 25.0,
    val maxFare: Double = 60.0,
    val mostakbalMinFare: Double = 25.0,
    val mostakbalMaxFare: Double = 50.0,
    val surgeMultiplier: Double = 1.0,
    val currencyLabel: String = "EGP",
    val motoBaseFare: Double = 8.0,
    val motoPerKmRate: Double = 3.5,
    val motoPerMinRate: Double = 0.5,
    val motoMinFare: Double = 15.0,
    val motoMaxFare: Double = 40.0,
    val monthlySubscriptionFee: Double = 100.0,
    val enforceSubscription: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun minFareFor(vehicleType: VehicleType, insideMostakbal: Boolean = false): Double {
        if (vehicleType == VehicleType.MOTORCYCLE) {
            return motoMinFare.coerceAtLeast(1.0)
        }
        return (if (insideMostakbal) mostakbalMinFare else minFare).coerceAtLeast(1.0)
    }

    fun maxFareFor(vehicleType: VehicleType, insideMostakbal: Boolean = false): Double {
        val floor = minFareFor(vehicleType, insideMostakbal)
        if (vehicleType == VehicleType.MOTORCYCLE) {
            val rawMax = if (insideMostakbal) minOf(motoMaxFare, mostakbalMaxFare) else motoMaxFare
            return rawMax.coerceAtLeast(floor)
        }
        val rawMax = if (insideMostakbal) mostakbalMaxFare else maxFare
        return rawMax.coerceAtLeast(floor)
    }
}

@Keep
@IgnoreExtraProperties
data class AppReview(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userRole: String = UserRole.RIDER.name,
    val stars: Long = 5L,
    val comment: String = "",
    val ratedOnPlay: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminNotification(
    @DocumentId val id: String = "",
    val targetUserId: String = "ALL",
    val targetName: String = "",
    val title: String = "",
    val body: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RecoveryCode(
    @DocumentId val id: String = "",
    val code: String = "",
    val targetContact: String = "",
    val targetUserId: String = "",
    val expiresAtMillis: Long = 0L,
    val used: Boolean = false,
    val usedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val isExpired: Boolean get() = System.currentTimeMillis() >= expiresAtMillis
    val isActive: Boolean get() = !used && !isExpired
}

@Keep
@IgnoreExtraProperties
data class PasswordResetRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val contact: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppReleaseConfig(
    val latestVersionCode: Long = 20L,
    val latestVersionName: String = "1.5",
    val minSupportedVersionCode: Long = 1L,
    val updateUrl: String = "",
    val releaseNotes: String = "",
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)
