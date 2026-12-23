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
        pricing: com.example.data.PricingConfig = com.example.data.PricingConfig()
    ): Double {
        val raw = (pricing.baseFare + (distanceKm * pricing.perKmRate) + (etaMinutes * pricing.perMinRate)) *
            pricing.surgeMultiplier
        val rounded = round(raw * 2.0) / 2.0
        return rounded.coerceIn(pricing.minFare.coerceAtLeast(1.0), 10000.0)
    }

    // Center fallback & curated city landmarks centered near Downtown so the map
    // and bidding flow work cleanly even before real GPS fixes arrive in emulator.
    val DEFAULT_CITY_CENTER = LatLng(37.7785, -122.4125)

    val CITY_LANDMARKS = listOf(
        CityPlace("central_station", "Central Station", "Market & 8th Plaza", 37.7765, -122.4172),
        CityPlace("harbor_market", "Harbor Market", "Waterfront Pier 3", 37.7955, -122.3937),
        CityPlace("civic_tower", "Civic Tower", "Downtown Arts District", 37.7793, -122.4193),
        CityPlace("ember_stadium", "Ember Stadium", "South Bay Gate B", 37.7680, -122.3877),
        CityPlace("westgate_mall", "Westgate Plaza", "Van Ness Promenade", 37.7848, -122.4216),
        CityPlace("grand_hospital", "Metro Medical", "East Entrance Drop-off", 37.7706, -122.4045),
        CityPlace("tech_hub", "Foundry Quarter", "2nd & Howard Hub", 37.7863, -122.3991),
        CityPlace("union_park", "Union Square", "Geary Blvd North", 37.7879, -122.4075),
        CityPlace("sky_terminal", "Express Terminal", "Airport Shuttle Bay", 37.7618, -122.4148),
        CityPlace("sunset_row", "Ember Heights", "Hillside Café Strip", 37.7695, -122.4290)
    )
}
