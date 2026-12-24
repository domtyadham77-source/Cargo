package com.example.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.EmberRepository
import com.example.data.RideStatus
import com.example.data.RolePreferences
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

/**
 * Play-compliant WorkManager background sync checking for unseen Admin alerts,
 * active ride status updates, offers, and nearby rides even when the app is closed.
 */
class CargoBackgroundSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val uid = Firebase.auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: return Result.success()
        if (!CargoNotifier.hasNotificationPermission(applicationContext)) return Result.success()

        CargoNotifier.ensureChannels(applicationContext)
        val repository = EmberRepository(applicationContext)
        val prefs = RolePreferences(applicationContext)
        val isAr = applicationContext.resources.configuration.locales[0]?.language == "ar"

        return try {
            val profile = repository.fetchProfileOnce(uid)
            val seenAdminIds = prefs.seenAdminNotificationIdsFlow(uid).first() +
                profile?.seenNotificationIds.orEmpty()
            val seenBgIds = prefs.seenBgEventIdsFlow(uid).first()
            val newlySeenBg = mutableListOf<String>()

            // 1. Admin alerts (direct messages auto-delete immediately; broadcasts persist per user)
            val adminAlerts = repository.fetchAdminNotificationsOnce(uid)
            val unseenAlerts = adminAlerts.filter { it.id.isNotBlank() && it.id !in seenAdminIds }
            if (unseenAlerts.isNotEmpty()) {
                val allIds = unseenAlerts.map { it.id }
                prefs.markAdminNotificationsSeen(uid, allIds)
                val broadcastIds = unseenAlerts.filter { it.targetUserId == "ALL" }.map { it.id }
                if (broadcastIds.isNotEmpty()) {
                    repository.markBroadcastNotificationsSeen(broadcastIds)
                }
                unseenAlerts.forEach { alert ->
                    CargoNotifier.notifyAdminMessage(
                        context = applicationContext,
                        title = alert.title,
                        body = alert.body,
                        notificationIdOffset = alert.id.hashCode()
                    )
                    if (alert.targetUserId == uid) {
                        repository.deleteAdminNotification(alert.id)
                    }
                }
            }

            // 2. Active rider ride status + pending offers
            val riderRide = repository.fetchActiveRiderRideOnce(uid)
            if (riderRide != null) {
                val statusKey = "rider_${riderRide.id}_${riderRide.status}"
                if (statusKey !in seenBgIds && riderRide.statusEnum != RideStatus.OPEN) {
                    newlySeenBg += statusKey
                    val statusBody = when (riderRide.statusEnum) {
                        RideStatus.MATCHED -> if (isAr) "تم قبول رحلتك! الكابتن في الطريق إليك" else "Captain accepted! On the way to you"
                        RideStatus.ARRIVED -> if (isAr) "الكابتن وصل لنقطة الركوب" else "Your Captain has arrived"
                        RideStatus.IN_PROGRESS -> if (isAr) "الرحلة بدأت — رحلة سعيدة" else "Trip is in progress"
                        RideStatus.COMPLETED -> if (isAr) "وصلت بالسلامة! قيّم الكابتن" else "Trip completed! Rate your captain"
                        else -> ""
                    }
                    if (statusBody.isNotBlank()) {
                        CargoNotifier.notifyRideStatus(
                            context = applicationContext,
                            title = if (isAr) "كار جو" else "Cargo",
                            body = statusBody
                        )
                    }
                }
                if (riderRide.statusEnum == RideStatus.OPEN) {
                    val offers = repository.fetchPendingOffersOnce(riderRide.id)
                    offers.forEach { offer ->
                        val offerKey = "offer_${offer.id}_${offer.expiresAtMillis}"
                        if (offerKey !in seenBgIds) {
                            newlySeenBg += offerKey
                            CargoNotifier.notifyNewOffer(
                                context = applicationContext,
                                driverName = offer.driverName.ifBlank { if (isAr) "كابتن" else "Captain" },
                                priceText = "EGP ${offer.offerPrice.toInt()}",
                                etaMinutes = offer.etaMinutes,
                                isArabic = isAr
                            )
                        }
                    }
                }
            }

            // 3. Captain active match or nearby open rides if online
            val driverRide = repository.fetchActiveDriverRideOnce(uid)
            if (driverRide != null && driverRide.statusEnum == RideStatus.MATCHED) {
                val matchKey = "driver_match_${driverRide.id}"
                if (matchKey !in seenBgIds) {
                    newlySeenBg += matchKey
                    CargoNotifier.notifyRideStatus(
                        context = applicationContext,
                        title = if (isAr) "تم قبول عرضك!" else "Offer accepted!",
                        body = "${driverRide.pickupName} → ${driverRide.dropoffName}"
                    )
                }
            } else if (prefs.bgDriverOnlineFlow(uid).first() && profile?.isVerifiedCaptain == true) {
                val openRides = repository.fetchOpenRidesOnce()
                    .filter { it.riderId != uid }
                    .take(2)
                openRides.forEach { ride ->
                    val rideKey = "open_ride_${ride.id}"
                    if (rideKey !in seenBgIds) {
                        newlySeenBg += rideKey
                        CargoNotifier.notifyNewNearbyRide(
                            context = applicationContext,
                            pickup = ride.pickupName,
                            dropoff = ride.dropoffName,
                            priceText = "EGP ${ride.riderOfferFare.toInt()}",
                            isArabic = isAr
                        )
                    }
                }
            }

            if (newlySeenBg.isNotEmpty()) {
                prefs.markBgEventsSeen(uid, newlySeenBg)
            }
            Result.success()
        } catch (_: Exception) {
            Result.success()
        }
    }

    companion object {
        private const val PERIODIC_WORK_NAME = "cargo_bg_alerts_periodic"
        private const val ONETIME_WORK_NAME = "cargo_bg_alerts_once"

        fun schedulePeriodic(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val req = PeriodicWorkRequestBuilder<CargoBackgroundSyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniquePeriodicWork(
                    PERIODIC_WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    req
                )
        }

        fun runOnceNow(context: Context, delaySeconds: Long = 0L) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val builder = OneTimeWorkRequestBuilder<CargoBackgroundSyncWorker>()
                .setConstraints(constraints)
            if (delaySeconds > 0L) {
                builder.setInitialDelay(delaySeconds, TimeUnit.SECONDS)
            }
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniqueWork(
                    ONETIME_WORK_NAME,
                    ExistingWorkPolicy.REPLACE,
                    builder.build()
                )
        }

        fun cancel(context: Context) {
            val wm = WorkManager.getInstance(context.applicationContext)
            wm.cancelUniqueWork(PERIODIC_WORK_NAME)
            wm.cancelUniqueWork(ONETIME_WORK_NAME)
        }
    }
}
