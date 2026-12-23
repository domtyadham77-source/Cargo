package com.example.geo

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.roundToInt

data class RouteResult(
    val points: List<LatLng>,
    val distanceKm: Double,
    val etaMinutes: Int,
    val isStreetRoute: Boolean
)

/**
 * Real road routing (OSRM) and address search/reverse-geocoding (OpenStreetMap Nominatim).
 * Requires zero API keys and degrades gracefully to Haversine direct line when offline.
 */
object RoutingAndGeocoding {
    private const val USER_AGENT = "CargoRideApp/1.0 (com.aistudio.embergo.qwkzmp)"
    private const val CONNECT_TIMEOUT_MS = 5000
    private const val READ_TIMEOUT_MS = 6500

    suspend fun fetchDrivingRoute(from: LatLng, to: LatLng): RouteResult = withContext(Dispatchers.IO) {
        val fallbackDist = GeoHash.haversineKm(from, to)
        val fallbackEta = GeoHash.estimateMinutes(fallbackDist)
        val fallback = RouteResult(
            points = listOf(from, to),
            distanceKm = fallbackDist,
            etaMinutes = fallbackEta,
            isStreetRoute = false
        )

        if (fallbackDist < 0.05) return@withContext fallback

        var conn: HttpURLConnection? = null
        try {
            val coords = String.format(
                Locale.US,
                "%.6f,%.6f;%.6f,%.6f",
                from.lng,
                from.lat,
                to.lng,
                to.lat
            )
            val url = URL("https://router.project-osrm.org/route/v1/driving/$coords?overview=full&geometries=geojson")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/json")
            }

            if (conn.responseCode !in 200..299) return@withContext fallback

            val body = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
            val json = JSONObject(body)
            val routes = json.optJSONArray("routes") ?: return@withContext fallback
            if (routes.length() == 0) return@withContext fallback

            val route = routes.getJSONObject(0)
            val distanceMeters = route.optDouble("distance", fallbackDist * 1000.0)
            val durationSeconds = route.optDouble("duration", fallbackEta * 60.0)
            val geometry = route.optJSONObject("geometry") ?: return@withContext fallback
            val coordArray = geometry.optJSONArray("coordinates") ?: return@withContext fallback

            val pts = ArrayList<LatLng>(coordArray.length())
            for (i in 0 until coordArray.length()) {
                val pair = coordArray.optJSONArray(i) ?: continue
                if (pair.length() >= 2) {
                    val lng = pair.getDouble(0)
                    val lat = pair.getDouble(1)
                    pts.add(LatLng(lat, lng))
                }
            }
            if (pts.size < 2) return@withContext fallback

            RouteResult(
                points = pts,
                distanceKm = (distanceMeters / 1000.0).coerceAtLeast(0.1),
                etaMinutes = (durationSeconds / 60.0).roundToInt().coerceIn(1, 300),
                isStreetRoute = true
            )
        } catch (_: Exception) {
            fallback
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun searchPlaces(
        query: String,
        biasLocation: LatLng?,
        languageCode: String = "en"
    ): List<CityPlace> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()

        var conn: HttpURLConnection? = null
        try {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val biasParam = if (biasLocation != null) {
                val left = biasLocation.lng - 0.35
                val right = biasLocation.lng + 0.35
                val top = biasLocation.lat + 0.25
                val bottom = biasLocation.lat - 0.25
                String.format(Locale.US, "&viewbox=%.4f,%.4f,%.4f,%.4f", left, top, right, bottom)
            } else ""
            val url = URL(
                "https://nominatim.openstreetmap.org/search?q=$encoded&format=jsonv2&limit=6&addressdetails=1&accept-language=$languageCode$biasParam"
            )
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/json")
            }
            if (conn.responseCode !in 200..299) return@withContext emptyList()

            val body = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
            val array = JSONArray(body)
            val results = ArrayList<CityPlace>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val lat = obj.optString("lat").toDoubleOrNull() ?: continue
                val lng = obj.optString("lon").toDoubleOrNull() ?: continue
                val displayName = obj.optString("display_name").trim()
                val shortName = obj.optString("name").trim()
                    .ifBlank { displayName.substringBefore(",").trim() }
                    .ifBlank { clean }
                val subtitle = displayName
                    .split(",")
                    .drop(1)
                    .take(2)
                    .joinToString(",")
                    .trim()
                    .ifBlank { String.format(Locale.US, "%.4f, %.4f", lat, lng) }
                val placeId = "osm_${obj.optString("place_id").ifBlank { "${lat}_${lng}" }}"
                results.add(CityPlace(placeId, shortName.take(80), subtitle.take(100), lat, lng))
            }
            results
        } catch (_: Exception) {
            emptyList()
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun reverseGeocode(
        latLng: LatLng,
        languageCode: String = "en"
    ): CityPlace = withContext(Dispatchers.IO) {
        val fallback = CityPlace(
            id = "pin_${String.format(Locale.US, "%.5f_%.5f", latLng.lat, latLng.lng)}",
            name = if (languageCode == "ar") "موقع محدد على الخريطة" else "Pinned Location",
            subtitle = String.format(Locale.US, "%.5f, %.5f", latLng.lat, latLng.lng),
            lat = latLng.lat,
            lng = latLng.lng
        )

        var conn: HttpURLConnection? = null
        try {
            val url = URL(
                String.format(
                    Locale.US,
                    "https://nominatim.openstreetmap.org/reverse?lat=%.6f&lon=%.6f&format=jsonv2&zoom=17&accept-language=%s",
                    latLng.lat,
                    latLng.lng,
                    languageCode
                )
            )
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/json")
            }
            if (conn.responseCode !in 200..299) return@withContext fallback

            val body = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
            val json = JSONObject(body)
            val address = json.optJSONObject("address")
            val primary = json.optString("name").trim()
                .ifBlank { address?.optString("road")?.trim().orEmpty() }
                .ifBlank { address?.optString("neighbourhood")?.trim().orEmpty() }
                .ifBlank { address?.optString("suburb")?.trim().orEmpty() }
                .ifBlank { json.optString("display_name").substringBefore(",").trim() }
                .ifBlank { fallback.name }
            val secondary = listOfNotNull(
                address?.optString("suburb")?.takeIf { it.isNotBlank() && it != primary },
                address?.optString("city")?.takeIf { it.isNotBlank() },
                address?.optString("state")?.takeIf { it.isNotBlank() }
            ).distinct().take(2).joinToString(", ").ifBlank { fallback.subtitle }

            CityPlace(
                id = "pin_${String.format(Locale.US, "%.5f_%.5f", latLng.lat, latLng.lng)}",
                name = primary.take(80),
                subtitle = secondary.take(100),
                lat = latLng.lat,
                lng = latLng.lng
            )
        } catch (_: Exception) {
            fallback
        } finally {
            conn?.disconnect()
        }
    }
}
