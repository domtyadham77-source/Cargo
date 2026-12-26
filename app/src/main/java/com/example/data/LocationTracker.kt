package com.example.data

import android.annotation.SuppressLint
import android.content.Context
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.geo.CityPlace
import com.example.geo.GeoHash
import com.example.geo.LatLng
import org.json.JSONObject
import com.google.android.gms.location.LocationAvailability
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch

private val Context.emberDataStore by preferencesDataStore(name = "embergo_prefs")

data class LastRideSnapshot(
    val pickup: CityPlace,
    val dropoff: CityPlace,
    val vehicleType: VehicleType = VehicleType.CAR,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH
)

data class PendingProfileDraft(
    val fullName: String = "",
    val mobileNumber: String = "",
    val walletNumber: String = "",
    val preferredRole: UserRole = UserRole.RIDER,
    val vehicleType: VehicleType = VehicleType.CAR,
    val vehicleMakeModel: String = "",
    val vehicleColor: String = "",
    val vehiclePlate: String = "",
    val vehiclePhotoData: String = "",
    val docsUploadedCount: Int = 0
)

class RolePreferences(private val context: Context) {
    private val roleKey = stringPreferencesKey("last_role")
    private val pendingNameKey = stringPreferencesKey("pending_full_name")
    private val pendingMobileKey = stringPreferencesKey("pending_mobile")
    private val pendingWalletKey = stringPreferencesKey("pending_wallet")
    private val pendingMakeKey = stringPreferencesKey("pending_vehicle_make")
    private val pendingColorKey = stringPreferencesKey("pending_vehicle_color")
    private val pendingPlateKey = stringPreferencesKey("pending_vehicle_plate")
    private val pendingVehiclePhotoKey = stringPreferencesKey("pending_vehicle_photo")
    private val pendingDocsKey = stringPreferencesKey("pending_docs_count")
    private val pendingVehicleTypeKey = stringPreferencesKey("pending_vehicle_type")
    private val languageKey = stringPreferencesKey("app_language")
    private val lastReviewMilestoneKey = stringPreferencesKey("last_app_review_milestone")
    private val homePlaceKey = stringPreferencesKey("saved_home_place")
    private val workPlaceKey = stringPreferencesKey("saved_work_place")
    private val lastRideKey = stringPreferencesKey("last_ride_snapshot")

    private val pendingFcmTokenKey = stringPreferencesKey("pending_fcm_token")

    private fun seenAdminNotifsKey(uid: String) =
        stringSetPreferencesKey("seen_admin_notifs_${uid.ifBlank { "anon" }}")

    private fun seenBgEventsKey(uid: String) =
        stringSetPreferencesKey("seen_bg_events_${uid.ifBlank { "anon" }}")

    private fun bgDriverOnlineKey(uid: String) =
        stringPreferencesKey("bg_driver_online_${uid.ifBlank { "anon" }}")

    fun seenAdminNotificationIdsFlow(uid: String): Flow<Set<String>> =
        context.emberDataStore.data.map { prefs ->
            prefs[seenAdminNotifsKey(uid)].orEmpty()
        }

    suspend fun markAdminNotificationsSeen(uid: String, ids: Collection<String>) {
        val cleanIds = ids.map { it.trim() }.filter { it.isNotBlank() }
        if (cleanIds.isEmpty()) return
        context.emberDataStore.edit { prefs ->
            val key = seenAdminNotifsKey(uid)
            val updated = (prefs[key].orEmpty() + cleanIds).toList().takeLast(200).toSet()
            prefs[key] = updated
        }
    }

    fun seenBgEventIdsFlow(uid: String): Flow<Set<String>> =
        context.emberDataStore.data.map { prefs ->
            prefs[seenBgEventsKey(uid)].orEmpty()
        }

    suspend fun markBgEventsSeen(uid: String, ids: Collection<String>) {
        val cleanIds = ids.map { it.trim() }.filter { it.isNotBlank() }
        if (cleanIds.isEmpty()) return
        context.emberDataStore.edit { prefs ->
            val key = seenBgEventsKey(uid)
            val updated = (prefs[key].orEmpty() + cleanIds).toList().takeLast(200).toSet()
            prefs[key] = updated
        }
    }

    fun bgDriverOnlineFlow(uid: String): Flow<Boolean> =
        context.emberDataStore.data.map { prefs ->
            prefs[bgDriverOnlineKey(uid)] == "true"
        }

    suspend fun saveBgDriverOnline(uid: String, online: Boolean) {
        context.emberDataStore.edit { prefs ->
            prefs[bgDriverOnlineKey(uid)] = if (online) "true" else "false"
        }
    }

    val pendingFcmTokenFlow: Flow<String> =
        context.emberDataStore.data.map { prefs -> prefs[pendingFcmTokenKey].orEmpty() }

    suspend fun savePendingFcmToken(token: String) {
        val clean = token.trim().take(512)
        if (clean.isBlank()) return
        context.emberDataStore.edit { prefs ->
            prefs[pendingFcmTokenKey] = clean
        }
    }

    val roleFlow: Flow<UserRole> = context.emberDataStore.data.map { prefs ->
        UserRole.fromRaw(prefs[roleKey])
    }

    val languageFlow: Flow<com.example.ui.i18n.AppLanguage> = context.emberDataStore.data.map { prefs ->
        com.example.ui.i18n.AppLanguage.fromCode(prefs[languageKey])
    }

    val lastReviewMilestoneFlow: Flow<Int> = context.emberDataStore.data.map { prefs ->
        prefs[lastReviewMilestoneKey]?.toIntOrNull() ?: 0
    }

    val homePlaceFlow: Flow<CityPlace?> = context.emberDataStore.data.map { prefs ->
        decodeCityPlace(prefs[homePlaceKey])
    }

    val workPlaceFlow: Flow<CityPlace?> = context.emberDataStore.data.map { prefs ->
        decodeCityPlace(prefs[workPlaceKey])
    }

    val lastRideFlow: Flow<LastRideSnapshot?> = context.emberDataStore.data.map { prefs ->
        decodeLastRide(prefs[lastRideKey])
    }

    suspend fun saveHomePlace(place: CityPlace?) {
        context.emberDataStore.edit { prefs ->
            if (place == null) prefs.remove(homePlaceKey) else prefs[homePlaceKey] = encodeCityPlace(place)
        }
    }

    suspend fun saveWorkPlace(place: CityPlace?) {
        context.emberDataStore.edit { prefs ->
            if (place == null) prefs.remove(workPlaceKey) else prefs[workPlaceKey] = encodeCityPlace(place)
        }
    }

    suspend fun saveLastRide(snapshot: LastRideSnapshot) {
        context.emberDataStore.edit { prefs ->
            val obj = JSONObject().apply {
                put("pickup", JSONObject(encodeCityPlace(snapshot.pickup)))
                put("dropoff", JSONObject(encodeCityPlace(snapshot.dropoff)))
                put("vehicleType", snapshot.vehicleType.name)
                put("paymentMethod", snapshot.paymentMethod.name)
            }
            prefs[lastRideKey] = obj.toString()
        }
    }

    private fun encodeCityPlace(place: CityPlace): String = JSONObject().apply {
        put("id", place.id)
        put("name", place.name.take(100))
        put("subtitle", place.subtitle.take(120))
        put("lat", place.lat)
        put("lng", place.lng)
    }.toString()

    private fun decodeCityPlace(raw: String?): CityPlace? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val obj = JSONObject(raw)
            val lat = obj.optDouble("lat", Double.NaN)
            val lng = obj.optDouble("lng", Double.NaN)
            if (lat.isNaN() || lng.isNaN()) return null
            CityPlace(
                id = obj.optString("id", "saved_${lat}_$lng"),
                name = obj.optString("name", "Saved Place"),
                subtitle = obj.optString("subtitle", ""),
                lat = lat,
                lng = lng
            )
        }.getOrNull()
    }

    private fun decodeLastRide(raw: String?): LastRideSnapshot? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val obj = JSONObject(raw)
            val pickup = decodeCityPlace(obj.optJSONObject("pickup")?.toString()) ?: return null
            val dropoff = decodeCityPlace(obj.optJSONObject("dropoff")?.toString()) ?: return null
            LastRideSnapshot(
                pickup = pickup,
                dropoff = dropoff,
                vehicleType = VehicleType.fromRaw(obj.optString("vehicleType")),
                paymentMethod = PaymentMethod.fromRaw(obj.optString("paymentMethod"))
            )
        }.getOrNull()
    }

    suspend fun saveLastReviewMilestone(count: Int) {
        context.emberDataStore.edit { prefs ->
            prefs[lastReviewMilestoneKey] = count.toString()
        }
    }

    suspend fun saveLanguage(language: com.example.ui.i18n.AppLanguage) {
        context.emberDataStore.edit { prefs ->
            prefs[languageKey] = language.code
        }
    }

    val pendingDraftFlow: Flow<PendingProfileDraft> = context.emberDataStore.data.map { prefs ->
        PendingProfileDraft(
            fullName = prefs[pendingNameKey].orEmpty(),
            mobileNumber = prefs[pendingMobileKey].orEmpty(),
            walletNumber = prefs[pendingWalletKey].orEmpty(),
            preferredRole = UserRole.fromRaw(prefs[roleKey]),
            vehicleType = VehicleType.fromRaw(prefs[pendingVehicleTypeKey]),
            vehicleMakeModel = prefs[pendingMakeKey].orEmpty(),
            vehicleColor = prefs[pendingColorKey].orEmpty(),
            vehiclePlate = prefs[pendingPlateKey].orEmpty(),
            vehiclePhotoData = prefs[pendingVehiclePhotoKey].orEmpty(),
            docsUploadedCount = prefs[pendingDocsKey]?.toIntOrNull() ?: 0
        )
    }

    suspend fun saveRole(role: UserRole) {
        context.emberDataStore.edit { prefs ->
            prefs[roleKey] = role.name
        }
    }

    suspend fun savePendingProfile(
        fullName: String,
        mobileNumber: String,
        role: UserRole = UserRole.RIDER,
        vehicleMakeModel: String = "",
        vehicleColor: String = "",
        vehiclePlate: String = "",
        docsUploadedCount: Int = 0,
        vehicleType: VehicleType = VehicleType.CAR,
        walletNumber: String = "",
        vehiclePhotoData: String = ""
    ) {
        context.emberDataStore.edit { prefs ->
            prefs[roleKey] = role.name
            prefs[pendingNameKey] = fullName.trim().take(80)
            prefs[pendingMobileKey] = mobileNumber.trim().take(24)
            prefs[pendingWalletKey] = walletNumber.trim().take(40)
            prefs[pendingVehicleTypeKey] = vehicleType.name
            prefs[pendingMakeKey] = vehicleMakeModel.trim().take(60)
            prefs[pendingColorKey] = vehicleColor.trim().take(30)
            prefs[pendingPlateKey] = vehiclePlate.trim().uppercase().take(20)
            if (vehiclePhotoData.isNotBlank()) prefs[pendingVehiclePhotoKey] = vehiclePhotoData.take(40_000)
            else prefs.remove(pendingVehiclePhotoKey)
            prefs[pendingDocsKey] = docsUploadedCount.coerceIn(0, 5).toString()
        }
    }

    suspend fun clearPendingProfile() {
        context.emberDataStore.edit { prefs ->
            prefs.remove(pendingNameKey)
            prefs.remove(pendingMobileKey)
            prefs.remove(pendingWalletKey)
            prefs.remove(pendingVehicleTypeKey)
            prefs.remove(pendingMakeKey)
            prefs.remove(pendingColorKey)
            prefs.remove(pendingPlateKey)
            prefs.remove(pendingVehiclePhotoKey)
            prefs.remove(pendingDocsKey)
        }
    }
}

sealed interface GpsSignalStatus {
    data object Idle : GpsSignalStatus
    data object Searching : GpsSignalStatus
    data object Locked : GpsSignalStatus
    data class WeakSignal(val accuracyMeters: Float? = null) : GpsSignalStatus
    data object LocationServicesOff : GpsSignalStatus
}

data class GpsTelemetryEvent(
    val location: LatLng? = null,
    val status: GpsSignalStatus
)

/**
 * Foreground-only GPS telemetry stream via FusedLocationProviderClient with accuracy,
 * staleness, stationary jitter filtering, and weak-signal detection so the UI can warn
 * users when GPS/network signal is unable to determine their location.
 */
class LocationTracker(private val context: Context) {
    private val fusedClient = LocationServices.getFusedLocationProviderClient(context)

    fun isLocationEnabled(): Boolean {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            lm.isLocationEnabled
        } else {
            @Suppress("DEPRECATION")
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }
    }

    fun observeLocation(): Flow<LatLng> =
        observeLocationWithStatus().mapNotNull { it.location }

    @SuppressLint("MissingPermission")
    fun observeLocationWithStatus(): Flow<GpsTelemetryEvent> = callbackFlow {
        var lastAcceptedLoc: LatLng? = null
        var lastAcceptedAccuracy = Float.MAX_VALUE
        var lastValidFixMs = 0L
        var availabilityOk = true

        trySend(
            GpsTelemetryEvent(
                status = if (isLocationEnabled()) GpsSignalStatus.Searching else GpsSignalStatus.LocationServicesOff
            )
        )

        fun tryEmitFiltered(location: android.location.Location, maxAgeMs: Long, fromLiveStream: Boolean) {
            if (!isLocationEnabled()) {
                trySend(GpsTelemetryEvent(status = GpsSignalStatus.LocationServicesOff))
                return
            }
            val ageMs = (android.os.SystemClock.elapsedRealtimeNanos() - location.elapsedRealtimeNanos) / 1_000_000L
            if (ageMs < 0L || ageMs > maxAgeMs) return
            val accuracy = if (location.hasAccuracy()) location.accuracy else 25f
            if (accuracy > MAX_ACCEPTABLE_ACCURACY_METERS) {
                if (fromLiveStream) {
                    trySend(GpsTelemetryEvent(status = GpsSignalStatus.WeakSignal(accuracyMeters = accuracy)))
                }
                return
            }

            val next = LatLng(location.latitude, location.longitude)
            val prev = lastAcceptedLoc
            lastValidFixMs = android.os.SystemClock.elapsedRealtime()
            if (prev != null) {
                val movedMeters = GeoHash.exactHaversineMeters(prev, next)
                val speed = if (location.hasSpeed()) location.speed else 1f
                val improvedAccuracy = accuracy < lastAcceptedAccuracy * 0.7f
                if (movedMeters < JITTER_FILTER_METERS && speed < 0.6f && !improvedAccuracy) {
                    trySend(GpsTelemetryEvent(location = null, status = GpsSignalStatus.Locked))
                    return
                }
            }
            lastAcceptedLoc = next
            lastAcceptedAccuracy = accuracy
            trySend(GpsTelemetryEvent(location = next, status = GpsSignalStatus.Locked))
        }

        val watchdogJob = launch {
            delay(INITIAL_LOCK_TIMEOUT_MS)
            while (true) {
                if (!isLocationEnabled()) {
                    trySend(GpsTelemetryEvent(status = GpsSignalStatus.LocationServicesOff))
                } else {
                    val now = android.os.SystemClock.elapsedRealtime()
                    val timedOutInitial = lastValidFixMs == 0L
                    val staleLock = lastValidFixMs > 0L && (now - lastValidFixMs > STALE_LOCK_TIMEOUT_MS) && !availabilityOk
                    if (timedOutInitial || staleLock) {
                        trySend(GpsTelemetryEvent(status = GpsSignalStatus.WeakSignal()))
                    }
                }
                delay(WATCHDOG_POLL_MS)
            }
        }

        // Seed quickly from last known location only if fresh and reasonably accurate
        fusedClient.lastLocation
            .addOnSuccessListener { location ->
                if (location != null) {
                    tryEmitFiltered(location, maxAgeMs = 25_000L, fromLiveStream = false)
                }
            }

        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5000L)
            .setMinUpdateIntervalMillis(3500L)
            .setMinUpdateDistanceMeters(15f)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                tryEmitFiltered(loc, maxAgeMs = 30_000L, fromLiveStream = true)
            }

            override fun onLocationAvailability(availability: LocationAvailability) {
                availabilityOk = availability.isLocationAvailable
                if (!isLocationEnabled()) {
                    trySend(GpsTelemetryEvent(status = GpsSignalStatus.LocationServicesOff))
                } else if (!availability.isLocationAvailable) {
                    val now = android.os.SystemClock.elapsedRealtime()
                    if (lastValidFixMs == 0L || now - lastValidFixMs > 6_000L) {
                        trySend(GpsTelemetryEvent(status = GpsSignalStatus.WeakSignal()))
                    }
                }
            }
        }

        try {
            fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
        } catch (e: SecurityException) {
            watchdogJob.cancel()
            close(e)
        }

        awaitClose {
            watchdogJob.cancel()
            fusedClient.removeLocationUpdates(callback)
        }
    }

    fun fallbackLocation(): LatLng = GeoHash.DEFAULT_CITY_CENTER

    private companion object {
        const val MAX_ACCEPTABLE_ACCURACY_METERS = 65f
        const val JITTER_FILTER_METERS = 4.0
        const val INITIAL_LOCK_TIMEOUT_MS = 9_000L
        const val STALE_LOCK_TIMEOUT_MS = 24_000L
        const val WATCHDOG_POLL_MS = 8_000L
    }
}
