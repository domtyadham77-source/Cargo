package com.example.service

import android.Manifest
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.data.EmberRepository
import com.example.data.LocationTracker
import com.example.data.UserProfile
import com.example.data.VehicleType
import com.example.geo.GeoHash
import com.example.geo.LatLng
import com.example.notifications.CargoNotifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

/**
 * Play-compliant location Foreground Service keeping GPS tracking alive when the app
 * is minimized, screen is locked, or the Captain switches to Google Maps navigation.
 * Does NOT require ACCESS_BACKGROUND_LOCATION since it is started in the foreground
 * while the user is actively online or on a trip.
 */
class TripTrackingService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var gpsJob: Job? = null
    private lateinit var locationTracker: LocationTracker
    private lateinit var repository: EmberRepository

    private var activeRideId: String? = null
    private var isDriverRole: Boolean = false
    private var publishBeacon: Boolean = false
    private var driverName: String = "Cargo Driver"
    private var vehicleSummary: String = "City Sedan"
    private var vehicleTypeName: String = VehicleType.CAR.name
    private var ratingAvg: Double = 5.0
    private var lastPublishMs: Long = 0L
    private var lastPublishLoc: LatLng? = null

    override fun onCreate() {
        super.onCreate()
        locationTracker = LocationTracker(applicationContext)
        repository = EmberRepository(applicationContext)
        CargoNotifier.ensureChannels(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopTracking()
                return START_NOT_STICKY
            }

            ACTION_START_OR_UPDATE -> {
                if (!hasForegroundLocationPermission(this)) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                val title = intent.getStringExtra(EXTRA_TITLE) ?: "Cargo"
                val body = intent.getStringExtra(EXTRA_BODY) ?: "Live GPS tracking active"
                val stopLabel = intent.getStringExtra(EXTRA_STOP_LABEL) ?: "Stop"
                val showStopAction = intent.getBooleanExtra(EXTRA_SHOW_STOP, false)

                activeRideId = intent.getStringExtra(EXTRA_RIDE_ID)?.takeIf { it.isNotBlank() }
                isDriverRole = intent.getBooleanExtra(EXTRA_IS_DRIVER, false)
                publishBeacon = intent.getBooleanExtra(EXTRA_PUBLISH_BEACON, false)
                driverName = intent.getStringExtra(EXTRA_DRIVER_NAME) ?: driverName
                vehicleSummary = intent.getStringExtra(EXTRA_VEHICLE_SUMMARY) ?: vehicleSummary
                vehicleTypeName = intent.getStringExtra(EXTRA_VEHICLE_TYPE) ?: vehicleTypeName
                ratingAvg = intent.getDoubleExtra(EXTRA_RATING_AVG, ratingAvg)

                val stopIntent = if (showStopAction) {
                    val i = Intent(this, TripTrackingService::class.java).apply { action = ACTION_STOP }
                    PendingIntent.getService(
                        this,
                        201,
                        i,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                } else null

                val notification = CargoNotifier.buildTrackingNotification(
                    context = this,
                    title = title,
                    body = body,
                    stopPendingIntent = stopIntent,
                    stopLabel = stopLabel
                )

                val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                } else {
                    0
                }
                try {
                    ServiceCompat.startForeground(
                        this,
                        CargoNotifier.NOTIFICATION_ID_TRACKING,
                        notification,
                        fgsType
                    )
                } catch (_: SecurityException) {
                    stopSelf()
                    return START_NOT_STICKY
                } catch (_: IllegalStateException) {
                    stopSelf()
                    return START_NOT_STICKY
                }

                ensureGpsStream()
            }
        }
        return START_STICKY
    }

    private fun ensureGpsStream() {
        if (!isDriverRole && activeRideId == null) {
            gpsJob?.cancel()
            gpsJob = null
            return
        }
        if (gpsJob?.isActive == true) return
        gpsJob = serviceScope.launch {
            locationTracker.observeLocation()
                .catch { /* Keep service alive safely */ }
                .collect { loc ->
                    if (!isDriverRole) return@collect
                    val now = System.currentTimeMillis()
                    val elapsedMs = if (lastPublishMs == 0L) Long.MAX_VALUE else (now - lastPublishMs)
                    val movedKm = lastPublishLoc?.let { GeoHash.haversineKm(it, loc) } ?: 999.0
                    if (!com.example.data.GpsPublishPolicy.shouldPublish(elapsedMs, movedKm, forceImmediate = lastPublishLoc == null)) {
                        return@collect
                    }

                    val prev = lastPublishLoc ?: loc
                    val bearing = if (GeoHash.haversineKm(prev, loc) >= 0.005) {
                        GeoHash.bearingDegrees(prev, loc)
                    } else 0.0
                    lastPublishMs = now
                    lastPublishLoc = loc

                    val rideId = activeRideId
                    if (rideId != null) {
                        repository.updateDriverGps(rideId, loc, bearing)
                    }
                    if (publishBeacon) {
                        val profileSnapshot = UserProfile(
                            displayName = driverName,
                            vehicleType = vehicleTypeName,
                            vehicleMakeModel = vehicleSummary,
                            vehicleColor = "",
                            ratingAvg = ratingAvg
                        )
                        repository.publishDriverBeacon(true, loc, bearing, profileSnapshot)
                    }
                }
        }
    }

    private fun stopTracking() {
        gpsJob?.cancel()
        gpsJob = null
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        gpsJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START_OR_UPDATE = "com.example.action.TRACKING_START_OR_UPDATE"
        const val ACTION_STOP = "com.example.action.TRACKING_STOP"

        private const val EXTRA_TITLE = "extra_title"
        private const val EXTRA_BODY = "extra_body"
        private const val EXTRA_STOP_LABEL = "extra_stop_label"
        private const val EXTRA_SHOW_STOP = "extra_show_stop"
        private const val EXTRA_RIDE_ID = "extra_ride_id"
        private const val EXTRA_IS_DRIVER = "extra_is_driver"
        private const val EXTRA_PUBLISH_BEACON = "extra_publish_beacon"
        private const val EXTRA_DRIVER_NAME = "extra_driver_name"
        private const val EXTRA_VEHICLE_SUMMARY = "extra_vehicle_summary"
        private const val EXTRA_VEHICLE_TYPE = "extra_vehicle_type"
        private const val EXTRA_RATING_AVG = "extra_rating_avg"

        fun hasForegroundLocationPermission(context: Context): Boolean =
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

        fun startOrUpdate(
            context: Context,
            title: String,
            body: String,
            rideId: String?,
            isDriverRole: Boolean,
            publishBeacon: Boolean,
            profile: UserProfile,
            showStopAction: Boolean,
            stopLabel: String
        ) {
            if (!hasForegroundLocationPermission(context)) return
            val intent = Intent(context, TripTrackingService::class.java).apply {
                action = ACTION_START_OR_UPDATE
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_BODY, body)
                putExtra(EXTRA_RIDE_ID, rideId.orEmpty())
                putExtra(EXTRA_IS_DRIVER, isDriverRole)
                putExtra(EXTRA_PUBLISH_BEACON, publishBeacon)
                putExtra(EXTRA_DRIVER_NAME, profile.displayName)
                putExtra(EXTRA_VEHICLE_SUMMARY, profile.vehicleSummary)
                putExtra(EXTRA_VEHICLE_TYPE, profile.vehicleTypeEnum.name)
                putExtra(EXTRA_RATING_AVG, profile.ratingAvg)
                putExtra(EXTRA_SHOW_STOP, showStopAction)
                putExtra(EXTRA_STOP_LABEL, stopLabel)
            }
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (_: Exception) {
                // On Android 12+, starting FGS may fail if app is already backgrounded
            }
        }

        fun stop(context: Context) {
            try {
                context.stopService(Intent(context, TripTrackingService::class.java))
            } catch (_: Exception) {
                // Ignore safely if not running
            }
        }
    }
}
