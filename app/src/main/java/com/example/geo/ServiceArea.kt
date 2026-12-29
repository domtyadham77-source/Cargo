package com.example.geo

import android.content.Context
import org.json.JSONArray
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.Locale

/**
 * Irregular service-area geofence covering Cargo's active operating zone:
 *   - El-Mostakbal City / El-Hikestep (primary hub, Cairo–Ismailia Rd)
 *   - El Shorouk City
 *   - Obour City
 *   - Madinaty (New Cairo, Cairo–Suez Rd corridor)
 *
 * Uses ray-casting point-in-polygon so non-rectangular boundaries are enforced accurately.
 */
object ServiceArea {
    /** Outer bounding box used for Nominatim biasing, map scroll clamping, and Firestore rules. */
    const val MIN_LAT = 30.045
    const val MAX_LAT = 30.285
    const val MIN_LNG = 31.400
    const val MAX_LNG = 31.710

    /** Comfortable scroll buffer around the active polygon so borders remain easily visible. */
    const val MAP_SCROLL_MIN_LAT = 30.015
    const val MAP_SCROLL_MAX_LAT = 30.325
    const val MAP_SCROLL_MIN_LNG = 31.355
    const val MAP_SCROLL_MAX_LNG = 31.750

    /** Primary operational hub: El-Mostakbal City (El-Hikestep). */
    val PRIMARY_HUB = LatLng(30.1656, 31.5511)

    /** Closed irregular polygon vertices (clockwise) enclosing Obour, El-Mostakbal, El Shorouk, and Madinaty. */
    val POLYGON: List<LatLng> = listOf(
        LatLng(30.2680, 31.4100), // NW Obour City
        LatLng(30.2850, 31.5150), // N Obour / New Obour
        LatLng(30.2150, 31.6100), // NE Ismailia Rd corridor
        LatLng(30.1950, 31.6920), // NE El Shorouk City
        LatLng(30.1300, 31.6950), // E El Shorouk City
        LatLng(30.1050, 31.7080), // E Madinaty / New Cairo east perimeter
        LatLng(30.0520, 31.6950), // SE Madinaty / Craft Zone & B12
        LatLng(30.0480, 31.6020), // SW Madinaty / Gate 1 Suez Rd
        LatLng(30.1020, 31.5650), // S El Shorouk / Mostakbal border
        LatLng(30.1380, 31.4700), // SW El-Mostakbal / Hikestep
        LatLng(30.1800, 31.4020)  // W Obour Market / Salam border
    )

    enum class LandmarkType {
        HUB_TRANSIT,
        EDUCATION,
        MALL_MARKET,
        HEALTH_CLUB
    }

    /** Verified real-world POIs strictly inside ServiceArea.POLYGON (El-Mostakbal, El Shorouk, Obour, Madinaty). */
    val SERVICE_AREA_LANDMARKS: List<CityPlace> = listOf(
        // --- Hubs, LRT Stations, Gates & Compounds ---
        CityPlace("mostakbal_center", "مدينة المستقبل (الهايكستب)", "El-Mostakbal Center · مركز الخدمة الرئيسي", 30.16560, 31.55110),
        CityPlace("mostakbal_gate", "بوابة مدينة المستقبل", "طريق الإسماعيلية الصحراوي", 30.17250, 31.54450),
        CityPlace("mostakbal_services", "منطقة الخدمات والسوق", "مدينة المستقبل", 30.16180, 31.55680),
        CityPlace("mostakbal_a1_gas", "محطة بنزين A1 مدينة المستقبل", "A1 Future City · A1 Gas Station", 30.16485, 31.56250),
        CityPlace("lrt_future", "محطة القطار الكهربائي - المستقبل (LRT)", "محطة المستقبل · طريق الإسماعيلية", 30.17312, 31.55410),
        CityPlace("lrt_obour", "محطة القطار الكهربائي - العبور (LRT)", "محطة العبور · طريق الإسماعيلية", 30.16293, 31.48161),
        CityPlace("lrt_shorouk", "محطة القطار الكهربائي - الشروق (LRT)", "محطة الشروق · طريق الإسماعيلية", 30.17963, 31.60580),
        CityPlace("lrt_new_heliopolis", "محطة هليوبوليس الجديدة (LRT)", "القطار الكهربائي · شرق الشروق", 30.18373, 31.65267),
        CityPlace("shorouk_center", "مدينة الشروق", "El Shorouk Center · وسط الشروق", 30.14450, 31.63990),
        CityPlace("dar_misr_shorouk", "كمبوند دار مصر الشروق", "مدينة الشروق", 30.16044, 31.63819),
        CityPlace("paradise_shorouk", "كمبوند باراديس الشروق", "مدينة الشروق", 30.15610, 31.65696),
        CityPlace("madinaty_center", "مدينتي - المنطقة المركزية", "Madinaty Central · القاهرة الجديدة", 30.09560, 31.63490),
        CityPlace("madinaty_gate_1", "بوابة مدينتي ١ (Gate 1)", "مدينتي · طريق القاهرة السويس", 30.08990, 31.61910),
        CityPlace("madinaty_gate_2", "بوابة مدينتي ٢ (Gate 2)", "مدخل مدينتي · أوبن إير مول", 30.10883, 31.63307),
        CityPlace("madinaty_gate_3", "بوابة مدينتي ٣ (Gate 3)", "مدينتي · البوابة الوسطى", 30.09160, 31.62380),
        CityPlace("madinaty_gate_5", "بوابة مدينتي ٥ (Gate 5)", "مدينتي · المدخل الشرقي وإيست هاب", 30.09150, 31.64400),
        CityPlace("madinaty_craft_zone", "كرافت زون مدينتي (Craft Zone)", "مدينتي · المنطقة الحرفية والخدمية", 30.06500, 31.66800),
        CityPlace("obour_center", "مدينة العبور", "Obour Center · وسط العبور", 30.22830, 31.47500),
        CityPlace("high_city_obour", "كمبوند هاي سيتي العبور", "مدينة العبور", 30.22550, 31.46174),
        CityPlace("amoun_obour", "الحي الترفيهي وميدان آمون", "مدينة العبور", 30.18627, 31.46860),
        CityPlace("obour_shabab", "إسكان الشباب العبور", "طريق بلبيس · العبور", 30.27276, 31.48439),
        CityPlace("obour_new", "العبور الجديدة", "شمال مدينة العبور", 30.26100, 31.50150),
        CityPlace("nahda_city", "مدينة النهضة", "السلام · النهضة", 30.16069, 31.43364),

        // --- Universities & Schools ---
        CityPlace("edu_east_capital", "جامعة شرق العاصمة (UEC)", "University Of East Capital · مدينة المستقبل", 30.16655, 31.53810),
        CityPlace("edu_bue", "الجامعة البريطانية في مصر (BUE)", "طريق السويس / الشروق · الحي الجامعي", 30.11874, 31.61143),
        CityPlace("edu_miu", "جامعة مصر الدولية (MIU)", "طريق مصر الإسماعيلية · العبور", 30.16943, 31.49299),
        CityPlace("edu_aou", "الجامعة العربية المفتوحة (AOU)", "مدينة الشروق", 30.15500, 31.61247),
        CityPlace("edu_shorouk_academy", "أكاديمية الشروق", "مدينة الشروق · طريق السويس", 30.11956, 31.60685),
        CityPlace("edu_bism_madinaty", "المدرسة البريطانية الدولية بمدينتي (BISM)", "مدينتي · الحي التعليمي", 30.10770, 31.64390),
        CityPlace("edu_nis_shorouk", "مدارس NIS الدولية الشروق", "مدينة الشروق", 30.15922, 31.59357),
        CityPlace("edu_falcon_shorouk", "مدرسة فالكون الشروق", "شارع جمال عبد الناصر · الشروق", 30.13576, 31.66375),
        CityPlace("edu_stem_obour", "مدرسة STEM القليوبية العبور", "مدينة العبور", 30.22648, 31.44861),
        CityPlace("edu_japanese_obour", "المدرسة اليابانية بالعبور", "مدينة العبور", 30.19368, 31.48053),
        CityPlace("edu_oxford_obour", "أكسفورد مودرن سكول العبور", "مدينة العبور", 30.20962, 31.44813),

        // --- Malls, Hypermarkets & Markets ---
        CityPlace("mall_carrefour_obour", "كارفور العبور (جولف سيتي)", "طريق مصر الإسماعيلية · العبور", 30.17446, 31.47597),
        CityPlace("obour_golf", "جولف سيتي مول العبور", "طريق مصر الإسماعيلية · العبور", 30.17428, 31.47614),
        CityPlace("mall_carrefour_shorouk", "كارفور الشروق (طريق الشهداء)", "مدخل الشروق · طريق الشهداء", 30.17449, 31.59360),
        CityPlace("shorouk_panoramic", "بانوراما مول الشروق", "مدخل الشروق · طريق الإسماعيلية", 30.13260, 31.61220),
        CityPlace("mall_terrace", "تيراس مول الشروق", "مدينة الشروق", 30.15074, 31.62709),
        CityPlace("mall_sky", "سكاي مول الشروق", "طريق الشهداء · الشروق", 30.17098, 31.59619),
        CityPlace("mall_value", "فاليو مول الشروق", "مدينة الشروق", 30.15580, 31.64045),
        CityPlace("mall_town_center_shorouk", "تاون سنتر مول الشروق", "وسط مدينة الشروق", 30.16381, 31.63831),
        CityPlace("mall_future_shorouk", "فيوتشر مول الشروق", "مدينة الشروق", 30.16444, 31.65153),
        CityPlace("mall_country", "كانتري مول الشروق", "مدينة الشروق", 30.16378, 31.61203),
        CityPlace("mall_the_gate", "مول البوابة ومون يارد", "مدينة الشروق", 30.16288, 31.64044),
        CityPlace("mall_marbella", "ماربيلا مول الشروق", "مدينة الشروق", 30.13911, 31.63318),
        CityPlace("mall_high_city", "هاي سيتي مول العبور", "العبور", 30.22404, 31.46046),
        CityPlace("mall_open_air", "أوبن إير مول مدينتي (Open Air Mall)", "مدينتي · بوابة ٢", 30.10778, 31.62718),
        CityPlace("mall_carrefour_madinaty", "كارفور مدينتي (Carrefour)", "مدينتي · أوبن إير مول", 30.10600, 31.62950),
        CityPlace("mall_arabesque", "أرابيسك مول مدينتي (Arabesque)", "مدينتي · منطقة الخدمات", 30.08350, 31.64500),
        CityPlace("mall_south_park", "ساوث بارك مدينتي (South Park)", "مدينتي · مجمع المطاعم والحدائق", 30.07920, 31.64150),
        CityPlace("mall_east_hub", "إيست هاب مدينتي (East Hub)", "مدينتي · المركز التجاري الشرقي", 30.08950, 31.65200),
        CityPlace("obour_market", "سوق العبور للجملة", "طريق الإسماعيلية · العبور", 30.16565, 31.47064),

        // --- Hospitals, Medical Centers, Clubs & Entertainment ---
        CityPlace("med_imc", "المركز الطبي العالمي (IMC)", "طريق مصر الإسماعيلية · الشروق", 30.19418, 31.65666),
        CityPlace("med_farid_habib", "مستشفى فريد حبيب العبور", "مدينة العبور", 30.22214, 31.48269),
        CityPlace("med_almashfa", "مستشفى المشفى الشروق", "طريق الإسماعيلية · الشروق", 30.19826, 31.65535),
        CityPlace("club_yasmin_1", "نادي الياسمين", "Al-Yasmin Club · مكتبة فكرة · مدينة المستقبل", 30.16335, 31.56315),
        CityPlace("club_yasmin_2", "نادي ياسمين ٢", "Al-Yasmin Club 2 · مدينة المستقبل", 30.16700, 31.56940),
        CityPlace("club_yasmin_3", "نادي الياسمين ٣", "Al-Yasmin Club 3 · مدينة المستقبل", 30.16265, 31.54760),
        CityPlace("club_heliopolis", "نادي هليوبوليس الرياضي الشروق", "مدينة الشروق", 30.12982, 31.61562),
        CityPlace("shorouk_club", "نادي الشروق الرياضي", "حي النادي · مدينة الشروق", 30.12890, 31.61550),
        CityPlace("club_madinaty", "نادي مدينتي الرياضي", "مدينتي · الملاعب والمنطقة الرياضية", 30.08800, 31.63500),
        CityPlace("club_obour", "نادي العبور الرياضي", "مدينة العبور", 30.23399, 31.45413),
        CityPlace("club_autovroom", "أوتو فروم العبور (AutoVroom)", "الحي الترفيهي · العبور", 30.20138, 31.45528),
        CityPlace("club_aqua_park", "أكوا بارك طريق الإسماعيلية", "طريق الإسماعيلية · المستقبل", 30.17582, 31.53800),
        CityPlace("club_salam_stadium", "ستاد السلام", "طريق السلام · العبور", 30.17442, 31.43509)
    )

    fun landmarkTypeOf(placeId: String): LandmarkType = when {
        placeId.startsWith("edu_") -> LandmarkType.EDUCATION
        placeId.startsWith("mall_") || placeId == "obour_golf" || placeId == "shorouk_panoramic" || placeId == "obour_market" -> LandmarkType.MALL_MARKET
        placeId.startsWith("med_") || placeId.startsWith("club_") || placeId == "shorouk_club" -> LandmarkType.HEALTH_CLUB
        else -> LandmarkType.HUB_TRANSIT
    }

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

    enum class BuildingSector(
        val id: String,
        val titleAr: String,
        val titleEn: String,
        val subtitleAr: String,
        val subtitleEn: String,
        val badgeText: String
    ) {
        MADINATY("madinaty_zones", "مدينتي والمناطق", "Madinaty & Zones", "B1–B12 · أوبن إير · ساوث بارك · كرافت زون", "B1–B12 · Open Air · South Park · Craft Zone", "M"),
        BLOCK_900("block_900", "بلوك 900", "Block 900", "عمارات 900 – 938", "Buildings 900 – 938", "900"),
        BLOCK_800("block_800", "بلوك 800", "Block 800", "عمارات 800 – 898", "Buildings 800 – 898", "800"),
        BLOCK_700("block_700", "بلوك 700", "Block 700", "عمارات 701 – 799", "Buildings 701 – 799", "700"),
        BLOCK_T("block_t", "بلوك T", "Block T (Old T)", "عماير Old T", "Old T buildings", "T"),
        BLOCK_U("block_u", "بلوك U", "Block U (Old U)", "عماير Old U والامتداد", "Old U & Extension", "U"),
        BLOCK_S("block_s", "بلوك S", "Block S", "عماير قطاع S", "Sector S buildings", "S"),
        BLOCK_600("block_600", "بلوك 600", "Block 600", "عمارات 601 – 618", "Buildings 601 – 618", "600"),
        BLOCK_500("block_500", "بلوك 500", "Block 500", "عمارات 501 – 576", "Buildings 501 – 576", "500"),
        BLOCK_400("block_400", "بلوك 400", "Block 400", "عمارات 402 – 468", "Buildings 402 – 468", "400"),
        BLOCK_100_200("block_100_200", "بلوك 100 – 200", "Block 100–200", "عمارات 101 – 208", "Buildings 101 – 208", "100+"),
        BLOCK_UNDER_100("block_50", "عمارات 53 – 58", "Buildings 53–58", "قطاع 50 · مدينة المستقبل", "Sector 50 · Mostakbal", "50"),
        LANDMARKS_MALLS("landmarks_malls", "المولات والأسواق", "Malls & Markets", "كارفور · أوبن إير · جولف سيتي · الأسواق", "Carrefour · Open Air · Golf City · Malls", "🛍"),
        LANDMARKS_EDU("landmarks_edu", "الجامعات والمدارس", "Universities & Schools", "البريطانية · MIU · الشروق · BISM", "BUE · MIU · AOU · BISM", "🎓"),
        LANDMARKS_HEALTH_CLUBS("landmarks_health", "المستشفيات والنوادي", "Hospitals & Clubs", "الطبي العالمي · فريد حبيب · نادي مدينتي", "IMC · Hospitals · Madinaty Club", "🏥"),
        HUBS("hubs", "المحطات والبوابات", "Hubs, Gates & LRT", "القطار الكهربائي · بوابات مدينتي · كمبوندات", "LRT · Madinaty Gates · Hubs", "★")
    }

    data class SectorGroup(
        val sector: BuildingSector,
        val places: List<CityPlace>
    )

    private data class IndexedBuilding(
        val place: CityPlace,
        val sector: BuildingSector,
        val sortNum: Int,
        val rawName: String
    )

    @Volatile
    private var loadedBuildings: List<CityPlace> = emptyList()

    @Volatile
    private var loadedMadinatyPlaces: List<CityPlace> = emptyList()

    @Volatile
    private var loadedBySector: Map<BuildingSector, List<CityPlace>> = emptyMap()

    private fun resolveSector(category: String, rawName: String): BuildingSector = when (category) {
        "Old T" -> BuildingSector.BLOCK_T
        "Old U", "Old U Ext" -> BuildingSector.BLOCK_U
        "S" -> BuildingSector.BLOCK_S
        else -> {
            val num = rawName.takeWhile { it.isDigit() }.toIntOrNull()
            when {
                num == null -> BuildingSector.BLOCK_UNDER_100
                num >= 900 -> BuildingSector.BLOCK_900
                num >= 800 -> BuildingSector.BLOCK_800
                num >= 700 -> BuildingSector.BLOCK_700
                num >= 600 -> BuildingSector.BLOCK_600
                num >= 500 -> BuildingSector.BLOCK_500
                num >= 400 -> BuildingSector.BLOCK_400
                num >= 100 -> BuildingSector.BLOCK_100_200
                else -> BuildingSector.BLOCK_UNDER_100
            }
        }
    }

    /** Loads all 692 El-Mostakbal City buildings + verified Madinaty districts & hubs from assets. */
    fun loadBuildings(context: Context) {
        loadMadinatyPlaces(context)
        if (loadedBuildings.isNotEmpty()) return
        try {
            val indexed = ArrayList<IndexedBuilding>(700)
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
                        val addressCol = cols.getOrNull(5)?.trim().orEmpty()
                        val isDuplicate = cols.getOrNull(6)?.trim().equals("yes", ignoreCase = true)
                        if (!contains(lat, lng)) continue

                        val sector = resolveSector(category, rawName)
                        val sortNum = rawName.takeWhile { it.isDigit() }.toIntOrNull() ?: Int.MAX_VALUE
                        val displayName = "عمارة $rawName"
                        val addressLabel = buildString {
                            append("مدينة المستقبل · ")
                            append(sector.titleAr)
                            if (category == "Old U Ext") append(" (الامتداد)")
                            if (addressCol.isNotEmpty()) append(" · $addressCol")
                            if (isDuplicate) append(" · نقطة #$id")
                        }
                        val place = CityPlace(
                            id = "bldg_$id",
                            name = displayName,
                            subtitle = addressLabel,
                            lat = lat,
                            lng = lng
                        )
                        indexed.add(IndexedBuilding(place, sector, sortNum, rawName))
                    }
                }
            }
            val grouped = indexed
                .groupBy { it.sector }
                .mapValues { (_, items) ->
                    items.sortedWith(
                        compareBy<IndexedBuilding>({ it.sortNum }, { it.rawName }, { it.place.id })
                    ).map { it.place }
                }
            loadedBySector = grouped
            loadedBuildings = indexed.map { it.place }
        } catch (_: Exception) {
            // Keep curated hubs if asset read fails unexpectedly
        }
    }

    private fun loadMadinatyPlaces(context: Context) {
        if (loadedMadinatyPlaces.isNotEmpty()) return
        try {
            val rawJson = context.assets.open("madinaty_places.json").use { stream ->
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
            }
            val array = JSONArray(rawJson)
            val list = ArrayList<CityPlace>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                val lat = obj.optDouble("lat", Double.NaN)
                val lng = obj.optDouble("lng", Double.NaN)
                if (id.isBlank() || lat.isNaN() || lng.isNaN() || !contains(lat, lng)) continue
                val nameAr = obj.optString("nameAr").trim()
                val nameEn = obj.optString("nameEn").trim()
                val subAr = obj.optString("subtitleAr").trim()
                val subEn = obj.optString("subtitleEn").trim()
                val primaryName = if (nameAr.isNotBlank()) nameAr else nameEn
                val subtitle = listOfNotNull(
                    subAr.takeIf { it.isNotBlank() },
                    nameEn.takeIf { it.isNotBlank() && !primaryName.contains(it, ignoreCase = true) },
                    subEn.takeIf { it.isNotBlank() && it != subAr }
                ).take(2).joinToString(" · ")
                list.add(
                    CityPlace(
                        id = id,
                        name = primaryName,
                        subtitle = subtitle,
                        lat = lat,
                        lng = lng
                    )
                )
            }
            loadedMadinatyPlaces = list
        } catch (_: Exception) {
            // Fallback gracefully to SERVICE_AREA_LANDMARKS
        }
    }

    /** Returns ordered sector cards with their sorted buildings & verified city landmarks. */
    fun sectorGroups(): List<SectorGroup> {
        val groups = ArrayList<SectorGroup>(BuildingSector.entries.size)
        val madinatyFallback = lazy {
            SERVICE_AREA_LANDMARKS.filter { isMadinatyCoord(it.lat, it.lng) || it.id.contains("madinaty") }
        }
        BuildingSector.entries.forEach { sector ->
            val places = when (sector) {
                BuildingSector.MADINATY -> loadedMadinatyPlaces.ifEmpty { madinatyFallback.value }
                BuildingSector.HUBS -> SERVICE_AREA_LANDMARKS.filter { landmarkTypeOf(it.id) == LandmarkType.HUB_TRANSIT }
                BuildingSector.LANDMARKS_EDU -> SERVICE_AREA_LANDMARKS.filter { landmarkTypeOf(it.id) == LandmarkType.EDUCATION }
                BuildingSector.LANDMARKS_MALLS -> SERVICE_AREA_LANDMARKS.filter { landmarkTypeOf(it.id) == LandmarkType.MALL_MARKET }
                BuildingSector.LANDMARKS_HEALTH_CLUBS -> SERVICE_AREA_LANDMARKS.filter { landmarkTypeOf(it.id) == LandmarkType.HEALTH_CLUB }
                else -> loadedBySector[sector].orEmpty()
            }
            if (places.isNotEmpty()) {
                groups.add(SectorGroup(sector, places))
            }
        }
        return groups
    }

    /** Returns count of loaded El-Mostakbal City buildings. */
    fun buildingCount(): Int = loadedBuildings.size

    fun allKnownPlaces(): List<CityPlace> =
        ArabicSearchEngine.deduplicatePlaces(SERVICE_AREA_LANDMARKS + loadedMadinatyPlaces + loadedBuildings)

    /**
     * Fast bilingual Arabic/English ranked search across landmarks, Madinaty zones/hubs,
     * and all 692 El-Mostakbal City buildings.
     */
    fun matchingLandmarks(query: String, biasLocation: LatLng? = null): List<CityPlace> {
        if (query.isBlank()) {
            return ArabicSearchEngine.deduplicatePlaces(SERVICE_AREA_LANDMARKS + loadedMadinatyPlaces)
        }
        val pool = allKnownPlaces()
        return ArabicSearchEngine.searchAndRank(
            rawQuery = query,
            candidates = pool,
            biasLocation = biasLocation,
            limit = 60
        )
    }

    private fun isMadinatyCoord(lat: Double, lng: Double): Boolean =
        lat < 30.111 && lng >= 31.595

    /**
     * True when the coordinate lies strictly within El-Mostakbal City boundaries
     * (all 692 El-Mostakbal residential buildings + Mostakbal gates, center, services & LRT station),
     * excluding El Shorouk (lng >= 31.593), Obour/MIU/Nahda (lng <= 31.529), and Madinaty (lat < 30.111).
     */
    fun isMostakbalCity(lat: Double, lng: Double): Boolean =
        contains(lat, lng) && lat in 30.140..30.185 && lng in 31.530..31.592

    fun isTripInsideMostakbalCity(pickupLat: Double, pickupLng: Double, dropoffLat: Double, dropoffLng: Double): Boolean =
        isMostakbalCity(pickupLat, pickupLng) && isMostakbalCity(dropoffLat, dropoffLng)

    fun isTripInsideMostakbalCity(pickup: LatLng, dropoff: LatLng): Boolean =
        isTripInsideMostakbalCity(pickup.lat, pickup.lng, dropoff.lat, dropoff.lng)

    fun isTripInsideMostakbalCity(pickup: CityPlace, dropoff: CityPlace): Boolean =
        isTripInsideMostakbalCity(pickup.lat, pickup.lng, dropoff.lat, dropoff.lng)

    fun zoneNameFor(lat: Double, lng: Double, isArabic: Boolean): String {
        return when {
            !contains(lat, lng) -> if (isArabic) "خارج نطاق الخدمة" else "Outside service area"
            isMadinatyCoord(lat, lng) -> if (isArabic) "مدينتي" else "Madinaty"
            lng >= 31.595 -> if (isArabic) "مدينة الشروق" else "El Shorouk City"
            lat >= 30.180 && lng <= 31.540 -> if (isArabic) "مدينة العبور" else "Obour City"
            else -> if (isArabic) "مدينة المستقبل" else "El-Mostakbal City"
        }
    }

    fun outsideZoneMessage(isArabic: Boolean): String = if (isArabic) {
        "الموقع ده خارج نطاق الخدمة. كار جو شغال حالياً جوا مدينة المستقبل والشروق والعبور ومدينتي فقط."
    } else {
        "Outside service area. Cargo operates inside El-Mostakbal, El Shorouk, Obour, and Madinaty only."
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
