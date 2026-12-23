package com.example.data

import android.annotation.SuppressLint
import android.content.Context
import android.os.Looper
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.geo.GeoHash
import com.example.geo.LatLng
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map

private val Context.emberDataStore by preferencesDataStore(name = "embergo_prefs")

data class PendingProfileDraft(
    val fullName: String = "",
    val mobileNumber: String = "",
    val preferredRole: UserRole = UserRole.RIDER,
    val vehicleMakeModel: String = "",
    val vehicleColor: String = "",
    val vehiclePlate: String = "",
    val docsUploadedCount: Int = 0
)

class RolePreferences(private val context: Context) {
    private val roleKey = stringPreferencesKey("last_role")
    private val pendingNameKey = stringPreferencesKey("pending_full_name")
    private val pendingMobileKey = stringPreferencesKey("pending_mobile")
    private val pendingMakeKey = stringPreferencesKey("pending_vehicle_make")
    private val pendingColorKey = stringPreferencesKey("pending_vehicle_color")
    private val pendingPlateKey = stringPreferencesKey("pending_vehicle_plate")
    private val pendingDocsKey = stringPreferencesKey("pending_docs_count")
    private val languageKey = stringPreferencesKey("app_language")

    val roleFlow: Flow<UserRole> = context.emberDataStore.data.map { prefs ->
        UserRole.fromRaw(prefs[roleKey])
    }

    val languageFlow: Flow<com.example.ui.i18n.AppLanguage> = context.emberDataStore.data.map { prefs ->
        com.example.ui.i18n.AppLanguage.fromCode(prefs[languageKey])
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
            preferredRole = UserRole.fromRaw(prefs[roleKey]),
            vehicleMakeModel = prefs[pendingMakeKey].orEmpty(),
            vehicleColor = prefs[pendingColorKey].orEmpty(),
            vehiclePlate = prefs[pendingPlateKey].orEmpty(),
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
        docsUploadedCount: Int = 0
    ) {
        context.emberDataStore.edit { prefs ->
            prefs[roleKey] = role.name
            prefs[pendingNameKey] = fullName.trim().take(80)
            prefs[pendingMobileKey] = mobileNumber.trim().take(24)
            prefs[pendingMakeKey] = vehicleMakeModel.trim().take(60)
            prefs[pendingColorKey] = vehicleColor.trim().take(30)
            prefs[pendingPlateKey] = vehiclePlate.trim().uppercase().take(20)
            prefs[pendingDocsKey] = docsUploadedCount.coerceIn(0, 5).toString()
        }
    }

    suspend fun clearPendingProfile() {
        context.emberDataStore.edit { prefs ->
            prefs.remove(pendingNameKey)
            prefs.remove(pendingMobileKey)
            prefs.remove(pendingMakeKey)
            prefs.remove(pendingColorKey)
            prefs.remove(pendingPlateKey)
            prefs.remove(pendingDocsKey)
        }
    }
}

/**
 * Foreground-only GPS telemetry stream via FusedLocationProviderClient.
 * Throttled to 4s interval / 15m displacement to protect battery and Firestore write quota.
 */
class LocationTracker(private val context: Context) {
    private val fusedClient = LocationServices.getFusedLocationProviderClient(context)

    @SuppressLint("MissingPermission")
    fun observeLocation(): Flow<LatLng> = callbackFlow {
        // Seed quickly from last known location if available
        fusedClient.lastLocation
            .addOnSuccessListener { location ->
                if (location != null) {
                    trySend(LatLng(location.latitude, location.longitude))
                }
            }

        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 4000L)
            .setMinUpdateIntervalMillis(2500L)
            .setMinUpdateDistanceMeters(15f)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                trySend(LatLng(loc.latitude, loc.longitude))
            }
        }

        try {
            fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
        } catch (e: SecurityException) {
            close(e)
        }

        awaitClose {
            fusedClient.removeLocationUpdates(callback)
        }
    }

    fun fallbackLocation(): LatLng = GeoHash.DEFAULT_CITY_CENTER
}
