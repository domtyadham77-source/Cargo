package com.example.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

/**
 * Real Android system notifications for trip tracking, driver offers,
 * nearby ride requests, status updates, and chat messages.
 */
object CargoNotifier {
    const val CHANNEL_TRACKING = "cargo_trip_tracking"
    const val CHANNEL_ALERTS = "cargo_alerts"

    const val NOTIFICATION_ID_TRACKING = 4101
    private const val NOTIFICATION_ID_OFFER = 4102
    private const val NOTIFICATION_ID_RIDE_REQUEST = 4103
    private const val NOTIFICATION_ID_STATUS = 4104
    private const val NOTIFICATION_ID_CHAT = 4105

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val trackingChannel = NotificationChannel(
            CHANNEL_TRACKING,
            "Live Trip Tracking",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Persistent GPS tracking while online or during an active ride"
            setShowBadge(false)
        }

        val alertsChannel = NotificationChannel(
            CHANNEL_ALERTS,
            "Ride & Chat Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts for new offers, nearby rides, trip status updates, and chat messages"
            enableVibration(true)
        }

        manager.createNotificationChannel(trackingChannel)
        manager.createNotificationChannel(alertsChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        val managerEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (!managerEnabled) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun openAppPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun buildTrackingNotification(
        context: Context,
        title: String,
        body: String,
        stopPendingIntent: PendingIntent? = null,
        stopLabel: String = "Stop"
    ): Notification {
        ensureChannels(context)
        val builder = NotificationCompat.Builder(context, CHANNEL_TRACKING)
            .setSmallIcon(R.drawable.ic_stat_cargo)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openAppPendingIntent(context, 100))

        if (stopPendingIntent != null) {
            builder.addAction(0, stopLabel, stopPendingIntent)
        }
        return builder.build()
    }

    fun notifyNewOffer(context: Context, driverName: String, priceText: String, etaMinutes: Long, isArabic: Boolean) {
        val title = if (isArabic) "عرض جديد من $driverName" else "New offer from $driverName"
        val body = if (isArabic) "$priceText · على بُعد $etaMinutes دقيقة" else "$priceText · $etaMinutes min away"
        postAlert(context, NOTIFICATION_ID_OFFER, title, body)
    }

    fun notifyNewNearbyRide(context: Context, pickup: String, dropoff: String, priceText: String, isArabic: Boolean) {
        val title = if (isArabic) "طلب رحلة جديد قريب منك" else "New ride request nearby"
        val body = "$pickup → $dropoff · $priceText"
        postAlert(context, NOTIFICATION_ID_RIDE_REQUEST, title, body)
    }

    fun notifyRideStatus(context: Context, title: String, body: String) {
        postAlert(context, NOTIFICATION_ID_STATUS, title, body)
    }

    fun notifyChatMessage(context: Context, senderName: String, messageText: String, isArabic: Boolean) {
        val title = if (isArabic) "رسالة جديدة من $senderName" else "New message from $senderName"
        postAlert(context, NOTIFICATION_ID_CHAT, title, messageText.take(140))
    }

    fun notifyAdminMessage(context: Context, title: String, body: String, notificationIdOffset: Int = 0) {
        val id = 4200 + (notificationIdOffset and 0xFF)
        postAlert(context, id, title.take(80), body.take(300))
    }

    fun notifyGenericPush(context: Context, title: String, body: String, tagOffset: Int = 0) {
        val id = 4500 + (tagOffset and 0xFF)
        postAlert(
            context = context,
            notificationId = id,
            title = title.ifBlank { "Cargo" }.take(80),
            body = body.take(300)
        )
    }

    private fun postAlert(context: Context, notificationId: Int, title: String, body: String) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_stat_cargo)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(openAppPendingIntent(context, notificationId))
            .build()
        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Permission revoked concurrently
        }
    }
}
