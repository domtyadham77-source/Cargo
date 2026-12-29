package com.example.geo

import com.example.data.VehicleType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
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
    val isStreetRoute: Boolean,
    val alternativePoints: List<LatLng> = emptyList(),
    val alternativeDistanceKm: Double? = null,
    val alternativeEtaMinutes: Int? = null,
    val providerName: String = "Valhalla"
)

/**
 * Centralized endpoint configuration so Cargo can seamlessly switch from free public OSM/Valhalla/Photon
 * endpoints to self-hosted Docker/Btrfs instances in production with zero UI changes.
 */
object GeoEndpointConfig {
    const val USER_AGENT = "CargoApp/1.3 (com.aistudio.embergo.qwkzmp)"
    const val CLIENT_ID = "cargo-ride-eg"

    var valhallaRouteUrl: String = "https://valhalla1.openstreetmap.de/route"
    var osrmPrimaryBaseUrl: String = "https://router.project-osrm.org/route/v1/driving"
    var osrmMirrorBaseUrl: String = "https://routing.openstreetmap.de/routed-car/route/v1/driving"
    var photonSearchBaseUrl: String = "https://photon.komoot.io/api/"
    var nominatimBaseUrl: String = "https://nominatim.openstreetmap.org"
}

interface RoutingProvider {
    suspend fun route(from: LatLng, to: LatLng, vehicleType: VehicleType): RouteResult?
}

interface GeocodingProvider {
    suspend fun search(query: String, biasLocation: LatLng?, languageCode: String): List<CityPlace>
}

/**
 * Dual free road-routing engine (Valhalla auto/motorcycle primary + OSRM/FOSSGIS backup + offline Haversine)
 * and bilingual Arabic/English geocoding (Photon + rate-limited Nominatim + local smart fallback).
 */
object RoutingAndGeocoding {
    private const val CONNECT_TIMEOUT_MS = 6500
    private const val READ_TIMEOUT_MS = 7500

    private const val MAX_ROUTE_CACHE = 80
    private const val MAX_REVERSE_CACHE = 60
    private const val MAX_SEARCH_CACHE = 150
    private const val SEARCH_CACHE_TTL_MS = 10L * 60L * 1000L
    private const val NOMINATIM_MIN_INTERVAL_MS = 1100L

    private data class CachedSearchEntry(
        val results: List<CityPlace>,
        val timestampMs: Long
    )

    private val routeCache = object : LinkedHashMap<String, RouteResult>(MAX_ROUTE_CACHE, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, RouteResult>?): Boolean =
            size > MAX_ROUTE_CACHE
    }

    private val reverseCache = object : LinkedHashMap<String, CityPlace>(MAX_REVERSE_CACHE, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CityPlace>?): Boolean =
            size > MAX_REVERSE_CACHE
    }

    private val searchCache = object : LinkedHashMap<String, CachedSearchEntry>(MAX_SEARCH_CACHE, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CachedSearchEntry>?): Boolean =
            size > MAX_SEARCH_CACHE
    }

    private val nominatimMutex = Mutex()
    @Volatile
    private var lastNominatimCallMs: Long = 0L

    private val inFlightRoutes = java.util.concurrent.ConcurrentHashMap<String, kotlinx.coroutines.Deferred<RouteResult>>()

    private val valhallaProvider = object : RoutingProvider {
        override suspend fun route(from: LatLng, to: LatLng, vehicleType: VehicleType): RouteResult? =
            queryValhalla(from, to, vehicleType)
    }

    private val osrmProvider = object : RoutingProvider {
        override suspend fun route(from: LatLng, to: LatLng, vehicleType: VehicleType): RouteResult? {
            val coords = String.format(Locale.US, "%.6f,%.6f;%.6f,%.6f", from.lng, from.lat, to.lng, to.lat)
            val endpoints = listOf(
                "${GeoEndpointConfig.osrmPrimaryBaseUrl}/$coords?alternatives=true&overview=simplified&geometries=geojson&steps=false",
                "${GeoEndpointConfig.osrmMirrorBaseUrl}/$coords?alternatives=true&overview=simplified&geometries=geojson&steps=false"
            )
            for (endpoint in endpoints) {
                val res = queryOsrmEndpoint(endpoint, from, to)
                if (res != null) return res
            }
            return null
        }
    }

    suspend fun fetchDrivingRoute(
        from: LatLng,
        to: LatLng,
        vehicleType: VehicleType = VehicleType.CAR
    ): RouteResult = withContext(Dispatchers.IO) {
        val straightDist = GeoHash.haversineKm(from, to)
        val estRoadDist = GeoHash.estimateRoadKm(straightDist)
        val fallbackCarEta = GeoHash.estimateMinutes(estRoadDist, VehicleType.CAR)
        val fallbackMotoEta = GeoHash.estimateMinutes(estRoadDist, VehicleType.MOTORCYCLE)
        val fallback = RouteResult(
            points = listOf(from, to),
            distanceKm = estRoadDist,
            etaMinutes = fallbackCarEta,
            motoEtaMinutes = fallbackMotoEta,
            isStreetRoute = false,
            providerName = "OfflineEstimate"
        )

        if (straightDist < 0.05) {
            return@withContext RouteResult(
                points = listOf(from, to),
                distanceKm = 0.1,
                etaMinutes = 2,
                motoEtaMinutes = 2,
                isStreetRoute = false,
                providerName = "LocalSnap"
            )
        }

        val cacheKey = String.format(
            Locale.US,
            "%s:%.4f,%.4f->%.4f,%.4f",
            vehicleType.name,
            from.lat,
            from.lng,
            to.lat,
            to.lng
        )
        synchronized(routeCache) {
            routeCache[cacheKey]?.let { return@withContext it }
        }

        val existing = inFlightRoutes[cacheKey]
        if (existing != null) {
            return@withContext existing.await()
        }

        val deferred = kotlinx.coroutines.CompletableDeferred<RouteResult>()
        val winner = inFlightRoutes.putIfAbsent(cacheKey, deferred)
        if (winner != null) {
            return@withContext winner.await()
        }

        try {
            val providers = listOf(valhallaProvider, osrmProvider)
            var resolved: RouteResult? = null
            for (provider in providers) {
                val result = provider.route(from, to, vehicleType)
                if (result != null) {
                    synchronized(routeCache) {
                        routeCache[cacheKey] = result
                    }
                    resolved = result
                    break
                }
            }
            val finalResult = resolved ?: fallback
            deferred.complete(finalResult)
            finalResult
        } catch (t: Throwable) {
            deferred.complete(fallback)
            throw t
        } finally {
            inFlightRoutes.remove(cacheKey, deferred)
        }
    }

    private fun queryValhalla(from: LatLng, to: LatLng, vehicleType: VehicleType): RouteResult? {
        var conn: HttpURLConnection? = null
        return try {
            val costing = if (vehicleType == VehicleType.MOTORCYCLE) "motorcycle" else "auto"
            val bodyJson = JSONObject().apply {
                put(
                    "locations",
                    JSONArray().apply {
                        put(JSONObject().apply {
                            put("lat", from.lat)
                            put("lon", from.lng)
                        })
                        put(JSONObject().apply {
                            put("lat", to.lat)
                            put("lon", to.lng)
                        })
                    }
                )
                put("costing", costing)
                put("alternates", 1)
                put("directions_options", JSONObject().apply {
                    put("units", "kilometers")
                    put("directions_type", "none")
                })
            }.toString()

            val url = URL(GeoEndpointConfig.valhallaRouteUrl)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("User-Agent", GeoEndpointConfig.USER_AGENT)
                setRequestProperty("X-Client-Id", GeoEndpointConfig.CLIENT_ID)
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "application/json")
            }
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(bodyJson)
                writer.flush()
            }
            if (conn.responseCode !in 200..299) return null

            val responseBody = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
            val root = JSONObject(responseBody)
            val mainTrip = root.optJSONObject("trip") ?: return null
            val parsedMain = parseValhallaTrip(mainTrip, from, to) ?: return null

            var altPoints: List<LatLng> = emptyList()
            var altDistKm: Double? = null
            var altEtaMins: Int? = null
            val alternates = root.optJSONArray("alternates")
            if (alternates != null && alternates.length() > 0) {
                val altTrip = alternates.optJSONObject(0)?.optJSONObject("trip")
                val parsedAlt = if (altTrip != null) parseValhallaTrip(altTrip, from, to) else null
                if (parsedAlt != null && parsedAlt.points.size >= 2) {
                    altPoints = parsedAlt.points
                    altDistKm = parsedAlt.distanceKm
                    altEtaMins = parsedAlt.etaMinutes
                }
            }

            parsedMain.copy(
                alternativePoints = altPoints,
                alternativeDistanceKm = altDistKm,
                alternativeEtaMinutes = altEtaMins,
                providerName = "Valhalla"
            )
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun parseValhallaTrip(trip: JSONObject, from: LatLng, to: LatLng): RouteResult? {
        val legs = trip.optJSONArray("legs") ?: return null
        if (legs.length() == 0) return null
        val summary = trip.optJSONObject("summary") ?: return null
        val totalKmRaw = summary.optDouble("length", -1.0)
        val totalSec = summary.optDouble("time", -1.0)
        if (totalKmRaw <= 0.0 || totalSec <= 0.0) return null

        val pts = ArrayList<LatLng>()
        for (i in 0 until legs.length()) {
            val shape = legs.optJSONObject(i)?.optString("shape").orEmpty()
            if (shape.isNotBlank()) {
                val decoded = decodePolyline6(shape)
                if (pts.isEmpty()) pts.addAll(decoded)
                else if (decoded.size > 1) pts.addAll(decoded.drop(1))
            }
        }
        if (pts.size < 2) return null

        if (GeoHash.exactHaversineMeters(from, pts.first()) > 35.0) pts.add(0, from)
        if (GeoHash.exactHaversineMeters(pts.last(), to) > 35.0) pts.add(to)

        val distKm = (round(totalKmRaw * 10.0) / 10.0).coerceAtLeast(0.1)
        val carEta = GeoHash.calibrateOsrmMinutes(distKm, totalSec, VehicleType.CAR)
        val motoEta = GeoHash.calibrateOsrmMinutes(distKm, totalSec, VehicleType.MOTORCYCLE)
        return RouteResult(
            points = pts,
            distanceKm = distKm,
            etaMinutes = carEta,
            motoEtaMinutes = motoEta,
            isStreetRoute = true,
            providerName = "Valhalla"
        )
    }

    /** Decodes Google/Valhalla encoded polyline with 1e6 precision. */
    fun decodePolyline6(encoded: String): List<LatLng> {
        val poly = ArrayList<LatLng>()
        var index = 0
        val len = encoded.length
        var lat = 0
        var lng = 0
        while (index < len) {
            var b: Int
            var shift = 0
            var result = 0
            do {
                if (index >= len) return poly
                b = encoded[index++].code - 63
                result = result or ((b and 0x1f) shl shift)
                shift += 5
            } while (b >= 0x20)
            val dLat = if ((result and 1) != 0) (result shr 1).inv() else (result shr 1)
            lat += dLat

            shift = 0
            result = 0
            do {
                if (index >= len) return poly
                b = encoded[index++].code - 63
                result = result or ((b and 0x1f) shl shift)
                shift += 5
            } while (b >= 0x20)
            val dLng = if ((result and 1) != 0) (result shr 1).inv() else (result shr 1)
            lng += dLng

            poly.add(LatLng(lat / 1_000_000.0, lng / 1_000_000.0))
        }
        return poly
    }

    private fun queryOsrmEndpoint(endpointUrl: String, from: LatLng, to: LatLng): RouteResult? {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL(endpointUrl)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("User-Agent", GeoEndpointConfig.USER_AGENT)
                setRequestProperty("Accept", "application/json")
            }
            if (conn.responseCode !in 200..299) return null

            val body = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
            val json = JSONObject(body)
            val routes = json.optJSONArray("routes") ?: return null
            if (routes.length() == 0) return null

            var bestIdx = -1
            var bestDistanceMeters = Double.MAX_VALUE
            var bestDurationSeconds = Double.MAX_VALUE
            for (i in 0 until routes.length()) {
                val candidate = routes.optJSONObject(i) ?: continue
                val d = candidate.optDouble("distance", Double.MAX_VALUE)
                val t = candidate.optDouble("duration", Double.MAX_VALUE)
                if (d <= 0.0) continue
                val noticeablyShorter = d + 250.0 < bestDistanceMeters
                val tieLengthButFaster = kotlin.math.abs(d - bestDistanceMeters) <= 250.0 && t < bestDurationSeconds
                if (bestIdx == -1 || noticeablyShorter || tieLengthButFaster) {
                    bestIdx = i
                    bestDistanceMeters = d
                    bestDurationSeconds = t
                }
            }
            if (bestIdx == -1) return null
            val chosen = routes.getJSONObject(bestIdx)
            val pts = extractGeoJsonLine(chosen, from, to) ?: return null

            var altPoints: List<LatLng> = emptyList()
            var altDistKm: Double? = null
            var altEtaMins: Int? = null
            for (i in 0 until routes.length()) {
                if (i == bestIdx) continue
                val alt = routes.optJSONObject(i) ?: continue
                val altLine = extractGeoJsonLine(alt, from, to)
                val altDist = alt.optDouble("distance", -1.0)
                val altDur = alt.optDouble("duration", -1.0)
                if (altLine != null && altDist > 0.0 && altDur > 0.0) {
                    altPoints = altLine
                    altDistKm = (round((altDist / 1000.0) * 10.0) / 10.0).coerceAtLeast(0.1)
                    altEtaMins = GeoHash.calibrateOsrmMinutes(altDistKm, altDur, VehicleType.CAR)
                    break
                }
            }

            val distKm = (round((bestDistanceMeters / 1000.0) * 10.0) / 10.0).coerceAtLeast(0.1)
            val carEta = GeoHash.calibrateOsrmMinutes(distKm, bestDurationSeconds, VehicleType.CAR)
            val motoEta = GeoHash.calibrateOsrmMinutes(distKm, bestDurationSeconds, VehicleType.MOTORCYCLE)

            RouteResult(
                points = pts,
                distanceKm = distKm,
                etaMinutes = carEta,
                motoEtaMinutes = motoEta,
                isStreetRoute = true,
                alternativePoints = altPoints,
                alternativeDistanceKm = altDistKm,
                alternativeEtaMinutes = altEtaMins,
                providerName = "OSRM"
            )
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun extractGeoJsonLine(routeObj: JSONObject, from: LatLng, to: LatLng): List<LatLng>? {
        val coordArray = routeObj.optJSONObject("geometry")?.optJSONArray("coordinates") ?: return null
        val pts = ArrayList<LatLng>(coordArray.length())
        for (i in 0 until coordArray.length()) {
            val pair = coordArray.optJSONArray(i) ?: continue
            if (pair.length() >= 2) {
                pts.add(LatLng(pair.getDouble(1), pair.getDouble(0)))
            }
        }
        if (pts.size < 2) return null
        if (GeoHash.exactHaversineMeters(from, pts.first()) > 35.0) pts.add(0, from)
        if (GeoHash.exactHaversineMeters(pts.last(), to) > 35.0) pts.add(to)
        return pts
    }

    /**
     * Bilingual smart place lookup:
     *   1. Checks 10-minute LRU query cache first.
     *   2. Queries Photon using normalized + bilingual variants (supports Arabic & English OSM tags).
     *   3. Falls back to rate-limited Nominatim (<= 1 req/sec) only when Photon returns too few hits.
     *   4. Filters inside ServiceArea, deduplicates, and ranks with ArabicSearchEngine.
     */
    suspend fun searchPlaces(
        query: String,
        biasLocation: LatLng?,
        languageCode: String = "en"
    ): List<CityPlace> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()

        val normKey = ArabicTextNormalizer.normalize(clean)
        val center = biasLocation ?: ServiceArea.PRIMARY_HUB
        val cacheKey = String.format(
            Locale.US,
            "%s:%s:%.2f,%.2f",
            languageCode,
            normKey,
            center.lat,
            center.lng
        )
        val now = System.currentTimeMillis()
        synchronized(searchCache) {
            searchCache[cacheKey]?.let { entry ->
                if (now - entry.timestampMs < SEARCH_CACHE_TTL_MS) {
                    return@withContext entry.results
                }
            }
        }

        val collected = ArrayList<CityPlace>(24)
        val queryVariants = ArabicSearchEngine.remoteQueryVariants(clean)
        for (variant in queryVariants.take(2)) {
            collected.addAll(searchPhoton(variant, center, languageCode))
            if (collected.size >= 8) break
        }

        if (collected.size < 4) {
            collected.addAll(searchNominatimRateLimited(clean, languageCode))
        }

        val ranked = ArabicSearchEngine.searchAndRank(
            rawQuery = clean,
            candidates = collected.filter { ServiceArea.contains(it.lat, it.lng) },
            biasLocation = center,
            limit = 20
        )

        if (ranked.isNotEmpty()) {
            synchronized(searchCache) {
                searchCache[cacheKey] = CachedSearchEntry(ranked, now)
            }
        }
        ranked
    }

    private suspend fun searchNominatimRateLimited(clean: String, languageCode: String): List<CityPlace> {
        awaitNominatimSlot()
        var conn: HttpURLConnection? = null
        return try {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val biasParam = ServiceArea.nominatimViewboxParam()
            val url = URL(
                "${GeoEndpointConfig.nominatimBaseUrl}/search?q=$encoded&format=jsonv2&limit=10&addressdetails=1&accept-language=$languageCode,en,ar$biasParam"
            )
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("User-Agent", GeoEndpointConfig.USER_AGENT)
                setRequestProperty("Accept", "application/json")
            }
            if (conn.responseCode !in 200..299) return emptyList()

            val body = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
            val array = JSONArray(body)
            val results = ArrayList<CityPlace>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val lat = obj.optString("lat").toDoubleOrNull() ?: continue
                val lng = obj.optString("lon").toDoubleOrNull() ?: continue
                if (!ServiceArea.contains(lat, lng)) continue
                val displayName = obj.optString("display_name").trim()
                val categoryTag = obj.optString("type").trim().replace('_', ' ')
                val shortName = obj.optString("name").trim()
                    .ifBlank { displayName.substringBefore(",").trim() }
                    .ifBlank { clean }
                val area = displayName.split(",").drop(1).take(2).joinToString(",").trim()
                val zone = ServiceArea.zoneNameFor(lat, lng, languageCode == "ar")
                val subtitle = listOfNotNull(
                    zone,
                    area.takeIf { it.isNotBlank() },
                    categoryTag.takeIf { it.isNotBlank() && it != "yes" }
                ).distinct().take(2).joinToString(" · ")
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
            val bbox = String.format(
                Locale.US,
                "%.4f,%.4f,%.4f,%.4f",
                ServiceArea.MIN_LNG,
                ServiceArea.MIN_LAT,
                ServiceArea.MAX_LNG,
                ServiceArea.MAX_LAT
            )
            // Omit hard lang lock so Photon matches both Arabic & English OSM name tags
            val url = URL(
                String.format(
                    Locale.US,
                    "%s?q=%s&lat=%.4f&lon=%.4f&bbox=%s&limit=12",
                    GeoEndpointConfig.photonSearchBaseUrl,
                    encoded,
                    bias.lat,
                    bias.lng,
                    bbox
                )
            )
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("User-Agent", GeoEndpointConfig.USER_AGENT)
                setRequestProperty("Accept", "application/json")
            }
            if (conn.responseCode !in 200..299) return emptyList()

            val body = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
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
                val osmValue = props.optString("osm_value").trim().replace('_', ' ')
                val subParts = listOfNotNull(
                    ServiceArea.zoneNameFor(lat, lng, languageCode == "ar"),
                    props.optString("street").takeIf { it.isNotBlank() && it != name },
                    props.optString("district").takeIf { it.isNotBlank() },
                    osmValue.takeIf { it.isNotBlank() && it != "yes" }
                ).distinct().take(3)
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

        val nearestLocal = findNearestLocalFallback(latLng, languageCode)
        awaitNominatimSlot()
        var conn: HttpURLConnection? = null
        try {
            val url = URL(
                String.format(
                    Locale.US,
                    "%s/reverse?lat=%.6f&lon=%.6f&format=jsonv2&zoom=17&accept-language=%s",
                    GeoEndpointConfig.nominatimBaseUrl,
                    latLng.lat,
                    latLng.lng,
                    languageCode
                )
            )
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("User-Agent", GeoEndpointConfig.USER_AGENT)
                setRequestProperty("Accept", "application/json")
            }
            if (conn.responseCode !in 200..299) return@withContext nearestLocal

            val body = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
            val json = JSONObject(body)
            val address = json.optJSONObject("address")
            val primary = json.optString("name").trim()
                .ifBlank { address?.optString("road")?.trim().orEmpty() }
                .ifBlank { address?.optString("neighbourhood")?.trim().orEmpty() }
                .ifBlank { address?.optString("suburb")?.trim().orEmpty() }
                .ifBlank { json.optString("display_name").substringBefore(",").trim() }
                .ifBlank { nearestLocal.name }
            val secondary = listOfNotNull(
                ServiceArea.zoneNameFor(latLng.lat, latLng.lng, languageCode == "ar"),
                address?.optString("suburb")?.takeIf { it.isNotBlank() && it != primary },
                address?.optString("city")?.takeIf { it.isNotBlank() }
            ).distinct().take(2).joinToString(" · ").ifBlank { nearestLocal.subtitle }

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
            nearestLocal
        } finally {
            conn?.disconnect()
        }
    }

    private suspend fun awaitNominatimSlot() {
        nominatimMutex.withLock {
            val now = System.currentTimeMillis()
            val waitMs = (lastNominatimCallMs + NOMINATIM_MIN_INTERVAL_MS) - now
            if (waitMs > 0L) {
                delay(waitMs)
            }
            lastNominatimCallMs = System.currentTimeMillis()
        }
    }

    private fun findNearestLocalFallback(latLng: LatLng, languageCode: String): CityPlace {
        val isAr = languageCode == "ar"
        val zone = ServiceArea.zoneNameFor(latLng.lat, latLng.lng, isAr)
        val nearest = ServiceArea.allKnownPlaces()
            .minByOrNull { GeoHash.haversineKm(latLng, LatLng(it.lat, it.lng)) }
        val distKm = nearest?.let { GeoHash.haversineKm(latLng, LatLng(it.lat, it.lng)) } ?: 99.0
        val title = if (nearest != null && distKm <= 0.55) {
            if (isAr) "بالقرب من ${nearest.name}" else "Near ${nearest.name}"
        } else {
            if (isAr) "موقع محدد · $zone" else "Pinned Location · $zone"
        }
        return CityPlace(
            id = "pin_${String.format(Locale.US, "%.5f_%.5f", latLng.lat, latLng.lng)}",
            name = title.take(80),
            subtitle = "$zone · ${String.format(Locale.US, "%.5f, %.5f", latLng.lat, latLng.lng)}",
            lat = latLng.lat,
            lng = latLng.lng
        )
    }
}
