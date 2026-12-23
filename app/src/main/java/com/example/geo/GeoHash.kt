package com.example.geo

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt

data class LatLng(val lat: Double, val lng: Double)

data class CityPlace(
    val id: String,
    val name: String,
    val subtitle: String,
    val lat: Double,
    val lng: Double
)

/**
 * Spatial partitioning engine for Cargo's 200k-user matching architecture.
 * Encodes coordinates to precision-6 geohashes (~1.2 km x 0.6 km cells) and
 * computes the 3x3 surrounding neighbor window (9 cells) so drivers only listen
 * to nearby ride requests instead of broadcasting city-wide.
 */
object GeoHash {
    private const val BASE32 = "0123456789bcdefghjkmnpqrstuvwxyz"

    fun encode(lat: Double, lng: Double, precision: Int = 6): String {
        val clampedLat = lat.coerceIn(-89.9999, 89.9999)
        val clampedLng = lng.coerceIn(-179.9999, 179.9999)
        var latMin = -90.0
        var latMax = 90.0
        var lngMin = -180.0
        var lngMax = 180.0
        var isEven = true
        var bit = 0
        var ch = 0
        val hash = StringBuilder()

        while (hash.length < precision) {
            if (isEven) {
                val mid = (lngMin + lngMax) / 2.0
                if (clampedLng >= mid) {
                    ch = ch or (1 shl (4 - bit))
                    lngMin = mid
                } else {
                    lngMax = mid
                }
            } else {
                val mid = (latMin + latMax) / 2.0
                if (clampedLat >= mid) {
                    ch = ch or (1 shl (4 - bit))
                    latMin = mid
                } else {
                    latMax = mid
                }
            }
            isEven = !isEven
            if (bit < 4) {
                bit++
            } else {
                hash.append(BASE32[ch])
                bit = 0
                ch = 0
            }
        }
        return hash.toString()
    }

    /**
     * Returns center cell + 8 surrounding cells (~3.6 km x 1.8 km search box).
     * Guaranteed <= 9 unique entries so Firestore `whereIn` queries stay fast.
     */
    fun neighborWindow(lat: Double, lng: Double, precision: Int = 6): List<String> {
        // Approximate precision-6 step deltas (in degrees)
        val latStep = 0.0055
        val lngStep = 0.0110
        val cells = LinkedHashSet<String>()
        for (dLat in -1..1) {
            for (dLng in -1..1) {
                cells.add(encode(lat + dLat * latStep, lng + dLng * lngStep, precision))
            }
        }
        return cells.toList().take(10)
    }

    fun haversineKm(a: LatLng, b: LatLng): Double {
        val r = 6371.0
        val dLat = Math.toRadians(b.lat - a.lat)
        val dLng = Math.toRadians(b.lng - a.lng)
        val sinLat = sin(dLat / 2.0)
        val sinLng = sin(dLng / 2.0)
        val h = sinLat * sinLat +
            cos(Math.toRadians(a.lat)) * cos(Math.toRadians(b.lat)) * sinLng * sinLng
        val c = 2.0 * atan2(sqrt(h), sqrt(max(0.0, 1.0 - h)))
        return (r * c).coerceAtLeast(0.1)
    }

    fun bearingDegrees(from: LatLng, to: LatLng): Double {
        val lat1 = Math.toRadians(from.lat)
        val lat2 = Math.toRadians(to.lat)
        val dLng = Math.toRadians(to.lng - from.lng)
        val y = sin(dLng) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLng)
        val deg = atan2(y, x) * 180.0 / PI
        return (deg + 360.0) % 360.0
    }

    fun estimateMinutes(distanceKm: Double): Int {
        // Urban average speed ~24 km/h + 2 min pickup/traffic buffer
        val mins = round((distanceKm / 24.0) * 60.0 + 2.0).toInt()
        return mins.coerceIn(2, 180)
    }

    fun calculateSuggestedFare(
        distanceKm: Double,
        etaMinutes: Int,
        pricing: com.example.data.PricingConfig = com.example.data.PricingConfig(),
        vehicleType: com.example.data.VehicleType = com.example.data.VehicleType.CAR
    ): Double {
        val base = if (vehicleType == com.example.data.VehicleType.MOTORCYCLE) pricing.motoBaseFare else pricing.baseFare
        val perKm = if (vehicleType == com.example.data.VehicleType.MOTORCYCLE) pricing.motoPerKmRate else pricing.perKmRate
        val perMin = if (vehicleType == com.example.data.VehicleType.MOTORCYCLE) pricing.motoPerMinRate else pricing.perMinRate
        val minF = pricing.minFareFor(vehicleType)
        val maxF = pricing.maxFareFor(vehicleType)
        val raw = (base + (distanceKm * perKm) + (etaMinutes * perMin)) * pricing.surgeMultiplier
        val rounded = round(raw)
        return rounded.coerceIn(minF, maxF)
    }

    data class GeoBounds(
        val minLat: Double,
        val maxLat: Double,
        val minLng: Double,
        val maxLng: Double
    )

    /**
     * Exact lat/lng bounding box of the precision-6 geohash cell enclosing (lat, lng).
     */
    fun cellBounds(lat: Double, lng: Double, precision: Int = 6): GeoBounds {
        val clampedLat = lat.coerceIn(-89.9999, 89.9999)
        val clampedLng = lng.coerceIn(-179.9999, 179.9999)
        var latMin = -90.0
        var latMax = 90.0
        var lngMin = -180.0
        var lngMax = 180.0
        var isEven = true
        var count = 0
        val totalBits = precision * 5
        while (count < totalBits) {
            if (isEven) {
                val mid = (lngMin + lngMax) / 2.0
                if (clampedLng >= mid) lngMin = mid else lngMax = mid
            } else {
                val mid = (latMin + latMax) / 2.0
                if (clampedLat >= mid) latMin = mid else latMax = mid
            }
            isEven = !isEven
            count++
        }
        return GeoBounds(latMin, latMax, lngMin, lngMax)
    }

    // Center fallback & curated Cairo landmarks shown before GPS arrives or while offline.
    val DEFAULT_CITY_CENTER = LatLng(30.0444, 31.2357)

    val CITY_LANDMARKS = listOf(
        CityPlace("tahrir_sq", "Tahrir Square", "Downtown Cairo", 30.0444, 31.2357),
        CityPlace("citystars", "Citystars Mall", "Nasr City, Cairo", 30.0729, 31.3456),
        CityPlace("zamalek_club", "Zamalek Island", "26th of July Corridor", 30.0609, 31.2197),
        CityPlace("cairo_airport", "Cairo Airport T3", "International Terminal", 30.1127, 31.4000),
        CityPlace("maadi_degla", "Maadi Degla", "Road 9 & Degla Square", 29.9602, 31.2569),
        CityPlace("new_cairo_5th", "Fifth Settlement", "90th Street, New Cairo", 30.0258, 31.4748),
        CityPlace("mohandessin", "Mohandessin", "Gameat El Dewal St", 30.0561, 31.2010),
        CityPlace("heliopolis_korba", "Korba, Heliopolis", "Baghdad St Plaza", 30.0908, 31.3249),
        CityPlace("giza_pyramids", "Giza Pyramids", "Al Haram Entrance", 29.9792, 31.1342),
        CityPlace("dokki_sq", "Dokki Square", "Tahrir St, Giza", 30.0383, 31.2121)
    )
}
