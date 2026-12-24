package com.example.geo

import com.example.data.VehicleType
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
import kotlin.math.round

data class RouteResult(
    val points: List<LatLng>,
    val distanceKm: Double,
    val etaMinutes: Int,
    val motoEtaMinutes: Int = etaMinutes,
    val isStreetRoute: Boolean
)

/**
 * Real road routing (OSRM + OpenStreetMap FOSSGIS backup mirror) and address search/reverse-geocoding.
 * Picks the true shortest driving route among returned alternatives and calibrates ETA for Egypt urban roads.
 */
object RoutingAndGeocoding {
    private const val USER_AGENT = "CargoRideApp/1.1 (com.aistudio.embergo.qwkzmp)"
    private const val CONNECT_TIMEOUT_MS = 6500
    private const val READ_TIMEOUT_MS = 7500

    private const val MAX_ROUTE_CACHE = 50
    private const val MAX_REVERSE_CACHE = 40

    private val routeCache = object : LinkedHashMap<String, RouteResult>(MAX_ROUTE_CACHE, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, RouteResult>?): Boolean =
            size > MAX_ROUTE_CACHE
    }

    private val reverseCache = object : LinkedHashMap<String, CityPlace>(MAX_REVERSE_CACHE, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CityPlace>?): Boolean =
            size > MAX_REVERSE_CACHE
    }

    suspend fun fetchDrivingRoute(from: LatLng, to: LatLng): RouteResult = withContext(Dispatchers.IO) {
        val straightDist = GeoHash.haversineKm(from, to)
        val estRoadDist = GeoHash.estimateRoadKm(straightDist)
        val fallbackCarEta = GeoHash.estimateMinutes(estRoadDist, VehicleType.CAR)
        val fallbackMotoEta = GeoHash.estimateMinutes(estRoadDist, VehicleType.MOTORCYCLE)
        val fallback = RouteResult(
            points = listOf(from, to),
            distanceKm = estRoadDist,
            etaMinutes = fallbackCarEta,
            motoEtaMinutes = fallbackMotoEta,
            isStreetRoute = false
        )

        if (straightDist < 0.05) {
            return@withContext RouteResult(
                points = listOf(from, to),
                distanceKm = 0.1,
                etaMinutes = 2,
                motoEtaMinutes = 2,
                isStreetRoute = false
            )
        }

        val cacheKey = String.format(Locale.US, "%.4f,%.4f->%.4f,%.4f", from.lat, from.lng, to.lat, to.lng)
        synchronized(routeCache) {
            routeCache[cacheKey]?.let { return@withContext it }
        }

        val coords = String.format(
            Locale.US,
            "%.6f,%.6f;%.6f,%.6f",
            from.lng,
            from.lat,
            to.lng,
            to.lat
        )
        val endpoints = listOf(
            "https://router.project-osrm.org/route/v1/driving/$coords?alternatives=true&overview=full&geometries=geojson&steps=false",
            "https://routing.openstreetmap.de/routed-car/route/v1/driving/$coords?alternatives=true&overview=full&geometries=geojson&steps=false"
        )

        for (endpoint in endpoints) {
            val result = queryOsrmEndpoint(endpoint, from, to)
            if (result != null) {
                synchronized(routeCache) {
                    routeCache[cacheKey] = result
                }
                return@withContext result
            }
        }
        fallback
    }

    private fun queryOsrmEndpoint(endpointUrl: String, from: LatLng, to: LatLng): RouteResult? {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL(endpointUrl)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/json")
            }
            if (conn.responseCode !in 200..299) return null

            val body = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
            val json = JSONObject(body)
            val routes = json.optJSONArray("routes") ?: return null
            if (routes.length() == 0) return null

            // Select the true shortest real driving route among alternatives
            var bestRoute: JSONObject? = null
            var bestDistanceMeters = Double.MAX_VALUE
            var bestDurationSeconds = Double.MAX_VALUE
            for (i in 0 until routes.length()) {
                val candidate = routes.optJSONObject(i) ?: continue
                val d = candidate.optDouble("distance", Double.MAX_VALUE)
                val t = candidate.optDouble("duration", Double.MAX_VALUE)
                if (d <= 0.0) continue
                val noticeablyShorter = d + 250.0 < bestDistanceMeters
                val tieLengthButFaster = kotlin.math.abs(d - bestDistanceMeters) <= 250.0 && t < bestDurationSeconds
                if (bestRoute == null || noticeablyShorter || tieLengthButFaster) {
                    bestRoute = candidate
                    bestDistanceMeters = d
                    bestDurationSeconds = t
                }
            }
            val chosen = bestRoute ?: return null
            val geometry = chosen.optJSONObject("geometry") ?: return null
            val coordArray = geometry.optJSONArray("coordinates") ?: return null

            val pts = ArrayList<LatLng>(coordArray.length())
            for (i in 0 until coordArray.length()) {
                val pair = coordArray.optJSONArray(i) ?: continue
                if (pair.length() >= 2) {
                    val lng = pair.getDouble(0)
                    val lat = pair.getDouble(1)
                    pts.add(LatLng(lat, lng))
                }
            }
            if (pts.size < 2) return null

            // Include user endpoints if road snapping shifted > 35m so polyline connects cleanly to pins
            if (GeoHash.haversineKm(from, pts.first()) > 0.035) pts.add(0, from)
            if (GeoHash.haversineKm(pts.last(), to) > 0.035) pts.add(to)

            val distKm = (round((bestDistanceMeters / 1000.0) * 10.0) / 10.0).coerceAtLeast(0.1)
            val carEta = GeoHash.calibrateOsrmMinutes(distKm, bestDurationSeconds, VehicleType.CAR)
            val motoEta = GeoHash.calibrateOsrmMinutes(distKm, bestDurationSeconds, VehicleType.MOTORCYCLE)

            RouteResult(
                points = pts,
                distanceKm = distKm,
                etaMinutes = carEta,
                motoEtaMinutes = motoEta,
                isStreetRoute = true
            )
        } catch (_: Exception) {
            null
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

        val combined = LinkedHashMap<String, CityPlace>()
        searchNominatim(clean, languageCode).forEach { combined[it.id] = it }

        if (combined.size < 6) {
            val center = biasLocation ?: ServiceArea.PRIMARY_HUB
            searchPhoton(clean, center, languageCode).forEach { p ->
                val duplicateNear = combined.values.any {
                    it.name.equals(p.name, ignoreCase = true) ||
                        GeoHash.haversineKm(LatLng(it.lat, it.lng), LatLng(p.lat, p.lng)) < 0.08
                }
                if (!duplicateNear) combined[p.id] = p
            }
        }
        combined.values.toList()
    }

    private fun searchNominatim(clean: String, languageCode: String): List<CityPlace> {
        var conn: HttpURLConnection? = null
        return try {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val biasParam = ServiceArea.nominatimViewboxParam()
            val url = URL(
                "https://nominatim.openstreetmap.org/search?q=$encoded&format=jsonv2&limit=12&addressdetails=1&accept-language=$languageCode$biasParam"
            )
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/json")
            }
            if (conn.responseCode !in 200..299) return emptyList()

            val body = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
            val array = JSONArray(body)
            val results = ArrayList<CityPlace>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val lat = obj.optString("lat").toDoubleOrNull() ?: continue
                val lng = obj.optString("lon").toDoubleOrNull() ?: continue
                if (!ServiceArea.contains(lat, lng)) continue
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
                    .ifBlank { ServiceArea.zoneNameFor(lat, lng, languageCode == "ar") }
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

    private fun searchPhoton(clean: String, bias: LatLng, languageCode: String): List<CityPlace> {
        var conn: HttpURLConnection? = null
        return try {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val lang = if (languageCode == "ar") "ar" else "en"
            val url = URL(
                String.format(
                    Locale.US,
                    "https://photon.komoot.io/api/?q=%s&lat=%.4f&lon=%.4f&limit=10&lang=%s",
                    encoded,
                    bias.lat,
                    bias.lng,
                    lang
                )
            )
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/json")
            }
            if (conn.responseCode !in 200..299) return emptyList()

            val body = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
            val features = JSONObject(body).optJSONArray("features") ?: return emptyList()
            val results = ArrayList<CityPlace>(features.length())
            for (i in 0 until features.length()) {
                val feat = features.optJSONObject(i) ?: continue
                val coords = feat.optJSONObject("geometry")?.optJSONArray("coordinates") ?: continue
                if (coords.length() < 2) continue
                val lng = coords.getDouble(0)
                val lat = coords.getDouble(1)
                if (!ServiceArea.contains(lat, lng)) continue
                val props = feat.optJSONObject("properties") ?: continue
                val name = props.optString("name").trim()
                    .ifBlank { props.optString("street").trim() }
                    .ifBlank { continue }
                val subParts = listOfNotNull(
                    props.optString("district").takeIf { it.isNotBlank() },
                    props.optString("city").takeIf { it.isNotBlank() },
                    ServiceArea.zoneNameFor(lat, lng, languageCode == "ar")
                ).distinct().take(2)
                val placeId = "ph_${props.optString("osm_id").ifBlank { "${lat}_${lng}" }}"
                results.add(
                    CityPlace(
                        id = placeId,
                        name = name.take(80),
                        subtitle = subParts.joinToString(" · ").take(100),
                        lat = lat,
                        lng = lng
                    )
                )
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
        val revKey = String.format(Locale.US, "%s:%.4f,%.4f", languageCode, latLng.lat, latLng.lng)
        synchronized(reverseCache) {
            reverseCache[revKey]?.let { return@withContext it }
        }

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

            val place = CityPlace(
                id = "pin_${String.format(Locale.US, "%.5f_%.5f", latLng.lat, latLng.lng)}",
                name = primary.take(80),
                subtitle = secondary.take(100),
                lat = latLng.lat,
                lng = latLng.lng
            )
            synchronized(reverseCache) {
                reverseCache[revKey] = place
            }
            place
        } catch (_: Exception) {
            fallback
        } finally {
            conn?.disconnect()
        }
    }
}
