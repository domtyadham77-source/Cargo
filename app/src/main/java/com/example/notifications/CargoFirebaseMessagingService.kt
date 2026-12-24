package com.example.notifications

import com.example.data.EmberRepository
import com.example.data.RolePreferences
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Receives Firebase Cloud Messaging (FCM) push notifications even when Cargo is closed,
 * and keeps the user's FCM token synchronized in Firestore.
 */
class CargoFirebaseMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val cleanToken = token.trim().take(512)
        if (cleanToken.isBlank()) return
        serviceScope.launch {
            runCatching {
                RolePreferences(applicationContext).savePendingFcmToken(cleanToken)
                if (Firebase.auth.currentUser != null) {
                    EmberRepository(applicationContext).updateFcmToken(cleanToken)
                }
            }
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        CargoNotifier.ensureChannels(applicationContext)

        val data = remoteMessage.data
        val type = data["type"].orEmpty().uppercase()

        if (type == "SILENT_SYNC") {
            CargoBackgroundSyncWorker.runOnceNow(applicationContext)
            return
        }

        val isAr = resources.configuration.locales[0]?.language == "ar"
        val title = data["title"]?.takeIf { it.isNotBlank() }
            ?: remoteMessage.notification?.title
            ?: if (isAr) "كار جو" else "Cargo"
        val body = data["body"]?.takeIf { it.isNotBlank() }
            ?: remoteMessage.notification?.body
            ?: ""

        if (body.isBlank() && type.isBlank()) return

        when (type) {
            "OFFER" -> CargoNotifier.notifyNewOffer(
                context = applicationContext,
                driverName = data["driverName"].orEmpty().ifBlank { if (isAr) "كابتن" else "Captain" },
                priceText = data["priceText"].orEmpty().ifBlank { "EGP" },
                etaMinutes = data["etaMinutes"]?.toLongOrNull() ?: 3L,
                isArabic = isAr
            )
            "NEW_RIDE" -> CargoNotifier.notifyNewNearbyRide(
                context = applicationContext,
                pickup = data["pickup"].orEmpty().ifBlank { if (isAr) "نقطة الركوب" else "Pickup" },
                dropoff = data["dropoff"].orEmpty().ifBlank { if (isAr) "الوجهة" else "Dropoff" },
                priceText = data["priceText"].orEmpty(),
                isArabic = isAr
            )
            "CHAT" -> CargoNotifier.notifyChatMessage(
                context = applicationContext,
                senderName = data["senderName"].orEmpty().ifBlank { "Cargo" },
                messageText = body,
                isArabic = isAr
            )
            "ADMIN_ALERT" -> {
                val idHash = (data["notifId"] ?: title + body).hashCode()
                CargoNotifier.notifyAdminMessage(
                    context = applicationContext,
                    title = title,
                    body = body,
                    notificationIdOffset = idHash
                )
            }
            "RIDE_STATUS" -> CargoNotifier.notifyRideStatus(
                context = applicationContext,
                title = title,
                body = body
            )
            else -> CargoNotifier.notifyGenericPush(
                context = applicationContext,
                title = title,
                body = body,
                tagOffset = (remoteMessage.messageId ?: (title + body)).hashCode()
            )
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
