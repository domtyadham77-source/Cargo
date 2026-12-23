package com.example.geo

import android.content.Context
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.Locale

/**
 * Irregular service-area geofence covering Cargo's active operating zone:
 *   - El-Mostakbal City / El-Hikestep (primary hub, Cairo–Ismailia Rd)
 *   - El Shorouk City
 *   - Obour City
 *
 * Uses ray-casting point-in-polygon so non-rectangular boundaries are enforced accurately.
 * Replace or extend [SERVICE_AREA_LANDMARKS] with exact building coordinates inside
 * El-Mostakbal City as they are added.
 */
object ServiceArea {
    /** Outer bounding box used for Nominatim biasing, map scroll clamping, and Firestore rules. */
    const val MIN_LAT = 30.100
    const val MAX_LAT = 30.285
    const val MIN_LNG = 31.400
    const val MAX_LNG = 31.695

    /** Comfortable scroll buffer around the active polygon so borders remain easily visible. */
    const val MAP_SCROLL_MIN_LAT = 30.060
    const val MAP_SCROLL_MAX_LAT = 30.325
    const val MAP_SCROLL_MIN_LNG = 31.355
    const val MAP_SCROLL_MAX_LNG = 31.740

    /** Primary operational hub: El-Mostakbal City (El-Hikestep). */
    val PRIMARY_HUB = LatLng(30.1656, 31.5511)

    /** Closed irregular polygon vertices (clockwise) enclosing Obour, El-Mostakbal, and El Shorouk. */
    val POLYGON: List<LatLng> = listOf(
        LatLng(30.2680, 31.4100), // NW Obour City
        LatLng(30.2850, 31.5150), // N Obour / New Obour
        LatLng(30.2150, 31.6100), // NE Ismailia Rd corridor
        LatLng(30.1950, 31.6920), // NE El Shorouk City
        LatLng(30.1300, 31.6950), // E El Shorouk City
        LatLng(30.1000, 31.6500), // SE El Shorouk City
        LatLng(30.1020, 31.5650), // S El Shorouk / Mostakbal border
        LatLng(30.1380, 31.4700), // SW El-Mostakbal / Hikestep
        LatLng(30.1800, 31.4020)  // W Obour Market / Salam border
    )

    /** Curated landmarks inside the operating zone (El-Mostakbal buildings first). */
    val SERVICE_AREA_LANDMARKS: List<CityPlace> = listOf(
        CityPlace("mostakbal_center", "مدينة المستقبل (الهايكستب)", "El-Mostakbal Center · مركز الخدمة الرئيسي", 30.1656, 31.5511),
        CityPlace("mostakbal_gate", "بوابة مدينة المستقبل", "طريق الإسماعيلية الصحراوي", 30.1725, 31.5445),
        CityPlace("mostakbal_services", "منطقة الخدمات والسوق", "مدينة المستقبل", 30.1618, 31.5568),
        CityPlace("shorouk_center", "مدينة الشروق", "El Shorouk Center · وسط الشروق", 30.1445, 31.6399),
        CityPlace("shorouk_panoramic", "بانوراما مول الشروق", "مدخل الشروق · طريق الإسماعيلية", 30.1552, 31.6310),
        CityPlace("shorouk_club", "نادي الشروق الرياضي", "مدينة الشروق", 30.1398, 31.6480),
        CityPlace("obour_center", "مدينة العبور", "Obour Center · وسط العبور", 30.2283, 31.4750),
        CityPlace("obour_golf", "جولف سيتي العبور", "مدخل العبور الرئيسي", 30.2050, 31.4770),
        CityPlace("obour_market", "سوق العبور", "طريق الإسماعيلية · العبور", 30.1835, 31.4690),
        CityPlace("obour_new", "العبور الجديدة", "شمال مدينة العبور", 30.2610, 31.5015)
    )

    fun contains(point: LatLng): Boolean = contains(point.lat, point.lng)

    /** Ray-casting point-in-polygon check with fast bounding-box reject. */
    fun contains(lat: Double, lng: Double): Boolean {
        if (lat < MIN_LAT || lat > MAX_LAT || lng < MIN_LNG || lng > MAX_LNG) {
            return false
        }
        var inside = false
        val n = POLYGON.size
        var j = n - 1
        for (i in 0 until n) {
            val pi = POLYGON[i]
            val pj = POLYGON[j]
            val intersects = ((pi.lat > lat) != (pj.lat > lat)) &&
                (lng < (pj.lng - pi.lng) * (lat - pi.lat) / ((pj.lat - pi.lat).takeIf { it != 0.0 } ?: 1e-12) + pi.lng)
            if (intersects) inside = !inside
            j = i
        }
        return inside
    }

    @Volatile
    private var loadedBuildings: List<CityPlace> = emptyList()

    /** Loads all 692 El-Mostakbal City buildings bundled in assets/mostakbal_buildings.csv. */
    fun loadBuildings(context: Context) {
        if (loadedBuildings.isNotEmpty()) return
        try {
            val parsed = ArrayList<CityPlace>(700)
            context.assets.open("mostakbal_buildings.csv").use { stream ->
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
                    reader.readLine() // skip header
                    while (true) {
                        val line = reader.readLine() ?: break
                        val cols = line.split(',')
                        if (cols.size < 5) continue
                        val id = cols[0].trim()
                        val rawName = cols[1].trim()
                        val category = cols[2].trim()
                        val lat = cols[3].trim().toDoubleOrNull() ?: continue
                        val lng = cols[4].trim().toDoubleOrNull() ?: continue
                        val tag = cols.getOrNull(5)?.trim().orEmpty()
                        if (!contains(lat, lng)) continue
                        val suffix = when (tag) {
                            "S" -> " (جنوب)"
                            "N" -> " (شمال)"
                            else -> ""
                        }
                        val displayName = "عمارة $rawName$suffix"
                        val sectorLabel = when (category) {
                            "Old T" -> "مدينة المستقبل · قطاع Old T"
                            "Old U" -> "مدينة المستقبل · قطاع Old U"
                            "Old U Ext" -> "مدينة المستقبل · امتداد Old U"
                            "S" -> "مدينة المستقبل · قطاع S"
                            else -> "مدينة المستقبل · عمارات مرقمة"
                        }
                        parsed.add(
                            CityPlace(
                                id = "bldg_$id",
                                name = displayName,
                                subtitle = sectorLabel,
                                lat = lat,
                                lng = lng
                            )
                        )
                    }
                }
            }
            loadedBuildings = parsed
        } catch (_: Exception) {
            // Keep curated hubs if asset read fails unexpectedly
        }
    }

    /** Returns count of loaded El-Mostakbal City buildings. */
    fun buildingCount(): Int = loadedBuildings.size

    /**
     * Fast ranked search across main hubs + all 692 El-Mostakbal City buildings.
     * Strips Arabic/English "building" prefixes so typing "عمارة 438" or "438" both match instantly.
     */
    fun matchingLandmarks(query: String): List<CityPlace> {
        val raw = query.trim().lowercase(Locale.ROOT)
        if (raw.isEmpty()) return SERVICE_AREA_LANDMARKS
        val normalized = raw
            .replace("عمارة", "")
            .replace("عماره", "")
            .replace("مبنى", "")
            .replace("مبني", "")
            .replace("building", "")
            .replace("bldg", "")
            .trim()
            .ifEmpty { raw }

        val landmarkMatches = SERVICE_AREA_LANDMARKS.filter { place ->
            place.name.lowercase(Locale.ROOT).contains(raw) ||
                place.subtitle.lowercase(Locale.ROOT).contains(raw)
        }

        val scoredBuildings = loadedBuildings.mapNotNull { place ->
            val lowerName = place.name.lowercase(Locale.ROOT)
            val bareName = lowerName.removePrefix("عمارة ").trim()
            val lowerSub = place.subtitle.lowercase(Locale.ROOT)
            val score = when {
                bareName == normalized -> 0
                bareName.startsWith("$normalized ") -> 1
                bareName.startsWith(normalized) -> 2
                bareName.contains(normalized) -> 3
                lowerName.contains(raw) -> 4
                lowerSub.contains(normalized) -> 5
                else -> return@mapNotNull null
            }
            score to place
        }.sortedWith(compareBy({ it.first }, { it.second.name.length }, { it.second.name }))
            .map { it.second }
            .take(30)

        return (landmarkMatches + scoredBuildings).take(35)
    }

    fun zoneNameFor(lat: Double, lng: Double, isArabic: Boolean): String {
        return when {
            !contains(lat, lng) -> if (isArabic) "خارج نطاق الخدمة" else "Outside service area"
            lng >= 31.595 -> if (isArabic) "مدينة الشروق" else "El Shorouk City"
            lat >= 30.180 && lng <= 31.540 -> if (isArabic) "مدينة العبور" else "Obour City"
            else -> if (isArabic) "مدينة المستقبل" else "El-Mostakbal City"
        }
    }

    fun outsideZoneMessage(isArabic: Boolean): String = if (isArabic) {
        "الموقع ده خارج نطاق الخدمة. كار جو شغال حالياً جوا مدينة المستقبل والشروق والعبور فقط."
    } else {
        "Outside service area. Cargo operates inside El-Mostakbal, El Shorouk, and Obour only."
    }

    fun nominatimViewboxParam(): String = String.format(
        Locale.US,
        "&bounded=1&viewbox=%.4f,%.4f,%.4f,%.4f",
        MIN_LNG,
        MAX_LAT,
        MAX_LNG,
        MIN_LAT
    )
}
