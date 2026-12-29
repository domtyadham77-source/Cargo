package com.example.geo

import com.example.data.PricingConfig
import com.example.data.VehicleType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.round
import kotlin.math.roundToInt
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
 * Spatial partitioning engine for Cargo using an H3-style Pointy-Top Metric Hexagonal Grid.
 * Replaces rectangular geohash squares with uniform 6-neighbor hexagons (radius = 850 m),
 * giving accurate radial driver-to-pickup matching (7-hex ring-1 cluster) without corner distortion.
 */
object GeoHash {
    private const val SQRT3 = 1.7320508075688772
    private const val METERS_PER_DEG_LAT = 111_320.0
    private const val REF_LAT = 30.1656
    private const val REF_LNG = 31.5511
    private val METERS_PER_DEG_LNG = 111_320.0 * cos(Math.toRadians(REF_LAT))

    /** Radius from hex center to each vertex (~1.47 km across flat-to-flat; ~2.2 km 1-ring matching radius). */
    const val HEX_RADIUS_METERS = 850.0
    private const val HEX_CODE_OFFSET = 839_808 // 36^4 / 2 for 4-char base36 axial encoding

    data class HexCell(val q: Int, val r: Int) {
        fun encode(): String {
            val qCode = (q + HEX_CODE_OFFSET).coerceIn(0, 1_679_615).toString(36).padStart(4, '0')
            val rCode = (r + HEX_CODE_OFFSET).coerceIn(0, 1_679_615).toString(36).padStart(4, '0')
            return "hx$qCode$rCode"
        }
    }

    /**
     * Converts geographic coordinates to the enclosing axial hexagonal cell using cube-rounding.
     * Encodes to a deterministic 10-character alphanumeric cell ID (`hxQQQQRRRR`).
     */
    fun encode(lat: Double, lng: Double, @Suppress("UNUSED_PARAMETER") precision: Int = 6): String =
        latLngToHex(lat, lng).encode()

    fun latLngToHex(lat: Double, lng: Double): HexCell {
        val xMeters = (lng.coerceIn(-179.9999, 179.9999) - REF_LNG) * METERS_PER_DEG_LNG
        val yMeters = (lat.coerceIn(-89.9999, 89.9999) - REF_LAT) * METERS_PER_DEG_LAT

        val qFrac = ((SQRT3 / 3.0) * xMeters - (1.0 / 3.0) * yMeters) / HEX_RADIUS_METERS
        val rFrac = ((2.0 / 3.0) * yMeters) / HEX_RADIUS_METERS
        val sFrac = -qFrac - rFrac

        var rq = round(qFrac)
        var rr = round(rFrac)
        val rs = round(sFrac)

        val qDiff = abs(rq - qFrac)
        val rDiff = abs(rr - rFrac)
        val sDiff = abs(rs - sFrac)

        if (qDiff > rDiff && qDiff > sDiff) {
            rq = -rr - rs
        } else if (rDiff > sDiff) {
            rr = -rq - rs
        }
        return HexCell(rq.toInt(), rr.toInt())
    }

    fun decodeHex(hexId: String): HexCell? {
        if (!hexId.startsWith("hx") || hexId.length != 10) return null
        val q = hexId.substring(2, 6).toIntOrNull(36)?.minus(HEX_CODE_OFFSET) ?: return null
        val r = hexId.substring(6, 10).toIntOrNull(36)?.minus(HEX_CODE_OFFSET) ?: return null
        return HexCell(q, r)
    }

    private fun hexCenterMeters(cell: HexCell): Pair<Double, Double> {
        val x = HEX_RADIUS_METERS * SQRT3 * (cell.q + cell.r / 2.0)
        val y = HEX_RADIUS_METERS * 1.5 * cell.r
        return x to y
    }

    fun hexVertices(cell: HexCell): List<LatLng> {
        val (cx, cy) = hexCenterMeters(cell)
        return (0 until 6).map { i ->
            val angleRad = Math.toRadians(60.0 * i - 30.0)
            val vx = cx + HEX_RADIUS_METERS * cos(angleRad)
            val vy = cy + HEX_RADIUS_METERS * sin(angleRad)
            LatLng(
                lat = REF_LAT + vy / METERS_PER_DEG_LAT,
                lng = REF_LNG + vx / METERS_PER_DEG_LNG
            )
        }
    }

    private val AXIAL_DIRECTIONS = listOf(
        HexCell(0, 0),
        HexCell(1, 0),
        HexCell(1, -1),
        HexCell(0, -1),
        HexCell(-1, 0),
        HexCell(-1, 1),
        HexCell(0, 1)
    )

    /**
     * Returns center hexagon + its 6 equidistant Ring-1 hexagonal neighbors (7 hex cells total).
     * Guaranteed <= 7 entries for fast Firestore `whereIn` spatial matching.
     */
    fun neighborWindow(lat: Double, lng: Double, @Suppress("UNUSED_PARAMETER") precision: Int = 6): List<String> {
        val center = latLngToHex(lat, lng)
        return AXIAL_DIRECTIONS.map { d ->
            HexCell(center.q + d.q, center.r + d.r).encode()
        }.distinct()
    }

    /**
     * Returns the 7 honeycomb hexagons around (lat, lng) with `first == true` for the center hex.
     */
    fun neighborHexPolygons(lat: Double, lng: Double): List<Pair<Boolean, List<LatLng>>> {
        val center = latLngToHex(lat, lng)
        return AXIAL_DIRECTIONS.mapIndexed { idx, d ->
            val cell = HexCell(center.q + d.q, center.r + d.r)
            (idx == 0) to hexVertices(cell)
        }
    }

    fun exactHaversineMeters(a: LatLng, b: LatLng): Double {
        val rMeters = 6_371_000.0
        val dLat = Math.toRadians(b.lat - a.lat)
        val dLng = Math.toRadians(b.lng - a.lng)
        val sinLat = sin(dLat / 2.0)
        val sinLng = sin(dLng / 2.0)
        val h = sinLat * sinLat +
            cos(Math.toRadians(a.lat)) * cos(Math.toRadians(b.lat)) * sinLng * sinLng
        val c = 2.0 * atan2(sqrt(h), sqrt(max(0.0, 1.0 - h)))
        return rMeters * c
    }

    fun haversineKm(a: LatLng, b: LatLng): Double =
        (exactHaversineMeters(a, b) / 1000.0).coerceAtLeast(0.1)

    /** Realistic suburban Cairo/Mostakbal road distance estimate when offline (~1.30x straight-line). */
    fun estimateRoadKm(straightLineKm: Double): Double =
        (round(straightLineKm * 1.30 * 10.0) / 10.0).coerceAtLeast(0.2)

    fun bearingDegrees(from: LatLng, to: LatLng): Double {
        val lat1 = Math.toRadians(from.lat)
        val lat2 = Math.toRadians(to.lat)
        val dLng = Math.toRadians(to.lng - from.lng)
        val y = sin(dLng) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLng)
        val deg = atan2(y, x) * 180.0 / PI
        return (deg + 360.0) % 360.0
    }

    fun estimateMinutes(distanceKm: Double, vehicleType: VehicleType = VehicleType.CAR): Int {
        // Calibrated to realistic car driving times in Mostakbal/Obour/Shorouk (~32 km/h car -> 3.6 km ≈ 7 min)
        val speedKmh = if (vehicleType == VehicleType.MOTORCYCLE) 38.0 else 32.0
        val buffer = 0.5
        val mins = round((distanceKm / speedKmh) * 60.0 + buffer).toInt()
        return mins.coerceIn(2, 180)
    }

    /**
     * Calibrates raw routing API duration (OSRM/Valhalla) to realistic Egyptian car/motorcycle driving time.
     * Uncalibrated OSM residential streets in Mostakbal City report ~11 km/h, so we cap slow durations
     * at realistic urban car speed (~32 km/h + 0.5 min) while preserving faster highway/desert-road ETAs.
     */
    fun calibrateOsrmMinutes(
        distanceKm: Double,
        osrmDurationSeconds: Double,
        vehicleType: VehicleType = VehicleType.CAR
    ): Int {
        val rawMins = osrmDurationSeconds / 60.0
        val isMoto = vehicleType == VehicleType.MOTORCYCLE
        val adjustedRaw = if (isMoto) (rawMins * 0.85).roundToInt() else rawMins.roundToInt()
        val urbanCapSpeed = if (isMoto) 38.0 else 32.0
        val urbanMaxMins = round((distanceKm / urbanCapSpeed) * 60.0 + 0.5).toInt().coerceAtLeast(2)
        val minSpeed = if (isMoto) 75.0 else 65.0
        val minPhysical = ((distanceKm / minSpeed) * 60.0).roundToInt().coerceAtLeast(2)
        return minOf(adjustedRaw, urbanMaxMins).coerceAtLeast(minPhysical).coerceIn(2, 240)
    }

    fun calculateSuggestedFare(
        distanceKm: Double,
        etaMinutes: Int,
        pricing: PricingConfig = PricingConfig(),
        vehicleType: VehicleType = VehicleType.CAR,
        insideMostakbal: Boolean = false
    ): Double {
        val base = if (vehicleType == VehicleType.MOTORCYCLE) pricing.motoBaseFare else pricing.baseFare
        val perKm = if (vehicleType == VehicleType.MOTORCYCLE) pricing.motoPerKmRate else pricing.perKmRate
        val perMin = if (vehicleType == VehicleType.MOTORCYCLE) pricing.motoPerMinRate else pricing.perMinRate
        val minF = pricing.minFareFor(vehicleType, insideMostakbal)
        val maxF = pricing.maxFareFor(vehicleType, insideMostakbal)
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

    fun cellBounds(lat: Double, lng: Double, @Suppress("UNUSED_PARAMETER") precision: Int = 6): GeoBounds {
        val verts = hexVertices(latLngToHex(lat, lng))
        return GeoBounds(
            minLat = verts.minOf { it.lat },
            maxLat = verts.maxOf { it.lat },
            minLng = verts.minOf { it.lng },
            maxLng = verts.maxOf { it.lng }
        )
    }

    val DEFAULT_CITY_CENTER = ServiceArea.PRIMARY_HUB

    val CITY_LANDMARKS: List<CityPlace> = ServiceArea.SERVICE_AREA_LANDMARKS
}
