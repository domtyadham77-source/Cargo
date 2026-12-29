package com.example.geo

import java.util.Locale
import kotlin.math.abs
import kotlin.math.min

/**
 * Arabic & English smart text normalizer for Cargo place search.
 * Handles diacritics (tashkeel), tatweel, alef/teh-marbuta/alef-maksura unification,
 * Arabic-Indic digits, and noisy building/street prefixes.
 */
object ArabicTextNormalizer {
    private val NOISE_TOKENS = setOf(
        "عماره", "مبني", "بلوك", "قطاع", "منطقه", "شارع", "طريق", "محطه",
        "building", "bldg", "block", "district", "street", "st", "rd", "road"
    )

    fun normalize(input: String): String {
        if (input.isBlank()) return ""
        val sb = StringBuilder(input.length)
        var lastWasSpace = true
        for (rawCh in input) {
            val code = rawCh.code
            // Skip Arabic diacritics & tatweel
            if (code in 0x064B..0x065F || code == 0x0670 || code in 0x06D6..0x06ED || code == 0x0640) {
                continue
            }
            val ch = when (rawCh) {
                'أ', 'إ', 'آ', 'ٱ' -> 'ا'
                'ة' -> 'ه'
                'ى' -> 'ي'
                'ؤ' -> 'و'
                'ئ' -> 'ي'
                in '٠'..'٩' -> ('0'.code + (rawCh.code - '٠'.code)).toChar()
                in '۰'..'۹' -> ('0'.code + (rawCh.code - '۰'.code)).toChar()
                '-', '_', '/', '\\', '.', '·', ',', '،', '(', ')', '[', ']', ':', '!' -> ' '
                else -> rawCh.lowercaseChar()
            }
            if (ch.isWhitespace()) {
                if (!lastWasSpace) {
                    sb.append(' ')
                    lastWasSpace = true
                }
            } else {
                sb.append(ch)
                lastWasSpace = false
            }
        }
        return sb.toString().trim()
    }

    fun tokenize(normalized: String): List<String> =
        normalized.split(' ').filter { it.isNotBlank() }

    fun stripNoiseTokens(normalized: String): String {
        val kept = tokenize(normalized).filterNot { it in NOISE_TOKENS }
        return if (kept.isEmpty()) normalized else kept.joinToString(" ")
    }

    fun levenshtein(a: String, b: String, maxCap: Int = 3): Int {
        if (a == b) return 0
        if (abs(a.length - b.length) > maxCap) return maxCap + 1
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length

        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            var rowMin = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = min(
                    min(curr[j - 1] + 1, prev[j] + 1),
                    prev[j - 1] + cost
                )
                if (curr[j] < rowMin) rowMin = curr[j]
            }
            if (rowMin > maxCap) return maxCap + 1
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[b.length]
    }
}

/**
 * Bilingual Arabic <-> English smart search & ranking engine with synonym expansion,
 * typo tolerance, distance bias, and spatial deduplication.
 */
object ArabicSearchEngine {
    // Each set is an equivalence class of normalized Arabic & English aliases.
    private val BILINGUAL_GROUPS: List<Set<String>> = listOf(
        setOf("مدينتي", "madinaty", "madinty", "mdinaty"),
        setOf("المستقبل", "مستقبل", "mostakbal", "mustakbal", "future", "الهايكستب", "hikestep"),
        setOf("الشروق", "شروق", "shorouk", "shorok", "sherouk", "elshorouk"),
        setOf("العبور", "عبور", "obour", "obor", "abour"),
        setOf("مول", "سنتر", "سوق", "mall", "center", "centre", "plaza", "market"),
        setOf("اوبن اير", "open air", "openair"),
        setOf("كرافت زون", "الحرفيه", "craft zone", "craftzone", "craft"),
        setOf("ساوث بارك", "south park", "southpark"),
        setOf("ايست هاب", "east hub", "easthub"),
        setOf("ارابيسك", "arabesque"),
        setOf("كارفور", "carrefour"),
        setOf("مستشفي", "طبي", "عياده", "hospital", "medical", "clinic", "imc"),
        setOf("صيدليه", "pharmacy"),
        setOf("مدرسه", "اكاديميه", "دوليه", "school", "academy", "international", "bism", "nis", "stem"),
        setOf("جامعه", "كليه", "university", "college", "bue", "miu", "aou", "uec"),
        setOf("شرق العاصمه", "east capital", "eastcapital", "uec"),
        setOf("مسجد", "جامع", "mosque", "masjid"),
        setOf("كنيسه", "church"),
        setOf("بنزينه", "وقود", "محطه وقود", "gas", "petrol", "fuel", "chillout", "total", "mobil", "a1"),
        setOf("بنزينه a1", "محطه a1", "a1 future city", "a1 gas station", "future city"),
        setOf("بوابه", "مدخل", "gate", "entrance"),
        setOf("نادي", "رياضي", "club", "sport", "sporting"),
        setOf("الياسمين", "ياسمين", "yasmin", "yasmine", "al yasmin", "alyasmin"),
        setOf("مكتبه فكره", "فكره", "fikra"),
        setOf("القطار الكهربائي", "مترو", "محطه", "lrt", "metro", "train", "station"),
        setOf("حديقه", "بارك", "park", "garden"),
        setOf("مطعم", "كافيه", "قهوه", "restaurant", "cafe", "coffee", "food"),
        setOf("بنك", "البنوك", "bank", "banks", "atm"),
        setOf("فيلا", "فيلات", "villa", "villas", "vg"),
        setOf("مجموعه", "منطقه", "group", "zone", "district")
    )

    private val TOKEN_TO_ALIASES: Map<String, Set<String>> by lazy {
        val map = HashMap<String, MutableSet<String>>()
        BILINGUAL_GROUPS.forEach { group ->
            group.forEach { phrase ->
                val normPhrase = ArabicTextNormalizer.normalize(phrase)
                val tokens = ArabicTextNormalizer.tokenize(normPhrase)
                tokens.forEach { tok ->
                    if (tok.length >= 2) {
                        val set = map.getOrPut(tok) { LinkedHashSet() }
                        group.forEach { alt ->
                            set.add(ArabicTextNormalizer.normalize(alt))
                        }
                    }
                }
                val fullSet = map.getOrPut(normPhrase) { LinkedHashSet() }
                group.forEach { alt -> fullSet.add(ArabicTextNormalizer.normalize(alt)) }
            }
        }
        map
    }

    /**
     * Generates expanded bilingual variants of a user query so remote OSM/Photon lookups
     * still find English-tagged POIs when the user types Arabic (and vice versa).
     */
    fun remoteQueryVariants(rawQuery: String): List<String> {
        val norm = ArabicTextNormalizer.normalize(rawQuery)
        if (norm.isBlank()) return emptyList()
        val out = LinkedHashSet<String>()
        out.add(rawQuery.trim())
        if (norm != rawQuery.trim().lowercase(Locale.ROOT)) out.add(norm)

        val tokens = ArabicTextNormalizer.tokenize(norm)
        val hasArabic = norm.any { it in '\u0600'..'\u06FF' }
        val translatedTokens = tokens.map { tok ->
            val aliases = TOKEN_TO_ALIASES[tok].orEmpty()
            val opposite = if (hasArabic) {
                aliases.firstOrNull { a -> a.all { it.code < 128 } }
            } else {
                aliases.firstOrNull { a -> a.any { it in '\u0600'..'\u06FF' } }
            }
            opposite ?: tok
        }
        val translated = translatedTokens.joinToString(" ").trim()
        if (translated.isNotBlank() && translated != norm) {
            out.add(translated)
        }
        return out.toList().take(3)
    }

    fun scorePlace(
        rawQuery: String,
        place: CityPlace,
        biasLocation: LatLng? = null
    ): Int? {
        val normQuery = ArabicTextNormalizer.normalize(rawQuery)
        if (normQuery.isBlank()) return 0
        val coreQuery = ArabicTextNormalizer.stripNoiseTokens(normQuery)

        val normName = ArabicTextNormalizer.normalize(place.name)
        val coreName = ArabicTextNormalizer.stripNoiseTokens(normName)
        val normSub = ArabicTextNormalizer.normalize(place.subtitle)
        val combinedDoc = "$normName $normSub"

        val baseScore = when {
            normName == normQuery || coreName == coreQuery -> 0
            coreName.startsWith("$coreQuery ") || normName.startsWith("$normQuery ") -> 10
            coreName.startsWith(coreQuery) || normName.startsWith(normQuery) -> 16
            coreName.contains(coreQuery) || normName.contains(normQuery) -> 28
            combinedDoc.contains(normQuery) || combinedDoc.contains(coreQuery) -> 42
            else -> scoreTokenAndBilingual(coreQuery, normName, normSub, combinedDoc)
        } ?: return null

        val isBuilding = place.id.startsWith("bldg_")
        val numericBuildingQuery = coreQuery.any { it.isDigit() }
        val landmarkBonus = if (!isBuilding && !numericBuildingQuery) -4 else 0
        val distancePenalty = if (biasLocation != null) {
            (GeoHash.haversineKm(biasLocation, LatLng(place.lat, place.lng)) * 0.7).toInt().coerceIn(0, 18)
        } else 0

        return (baseScore + landmarkBonus + distancePenalty).coerceAtLeast(0)
    }

    private fun scoreTokenAndBilingual(
        coreQuery: String,
        normName: String,
        normSub: String,
        combinedDoc: String
    ): Int? {
        val queryTokens = ArabicTextNormalizer.tokenize(coreQuery)
        if (queryTokens.isEmpty()) return null
        val docTokens = ArabicTextNormalizer.tokenize(combinedDoc)

        var exactHits = 0
        var aliasHits = 0
        var fuzzyHits = 0

        for (qt in queryTokens) {
            if (qt.length == 1 && !qt[0].isDigit()) continue
            when {
                docTokens.any { it == qt || it.startsWith(qt) } || combinedDoc.contains(qt) -> {
                    exactHits++
                }
                else -> {
                    val aliases = TOKEN_TO_ALIASES[qt].orEmpty()
                    val matchedAlias = aliases.any { alias ->
                        combinedDoc.contains(alias) || normName.contains(alias) || normSub.contains(alias)
                    }
                    if (matchedAlias) {
                        aliasHits++
                    } else if (qt.length >= 4 && !qt.all { it.isDigit() }) {
                        val maxDist = if (qt.length >= 7) 2 else 1
                        val matchedFuzzy = docTokens.any { dt ->
                            dt.length >= 3 && ArabicTextNormalizer.levenshtein(qt, dt, maxDist) <= maxDist
                        }
                        if (matchedFuzzy) fuzzyHits++ else return null
                    } else {
                        return null
                    }
                }
            }
        }

        val totalMatched = exactHits + aliasHits + fuzzyHits
        if (totalMatched == 0) return null

        return when {
            aliasHits > 0 && fuzzyHits == 0 -> 58 + (aliasHits * 4)
            fuzzyHits > 0 -> 88 + (fuzzyHits * 8)
            else -> 48
        }
    }

    fun searchAndRank(
        rawQuery: String,
        candidates: List<CityPlace>,
        biasLocation: LatLng? = null,
        limit: Int = 60
    ): List<CityPlace> {
        val deduped = deduplicatePlaces(candidates)
        if (rawQuery.isBlank()) return deduped.take(limit)
        return deduped.mapNotNull { place ->
            scorePlace(rawQuery, place, biasLocation)?.let { score -> score to place }
        }
            .sortedWith(compareBy({ it.first }, { it.second.name.length }, { it.second.name }))
            .map { it.second }
            .take(limit)
    }

    fun deduplicatePlaces(places: List<CityPlace>): List<CityPlace> {
        val out = ArrayList<CityPlace>(places.size)
        val seenIds = HashSet<String>(places.size)
        val seenNormGeo = ArrayList<Pair<String, LatLng>>(places.size)

        for (place in places) {
            if (!seenIds.add(place.id)) continue
            val norm = ArabicTextNormalizer.stripNoiseTokens(ArabicTextNormalizer.normalize(place.name))
            val pos = LatLng(place.lat, place.lng)
            val isSpatialDup = seenNormGeo.any { (prevNorm, prevPos) ->
                (prevNorm == norm || (norm.length >= 5 && (prevNorm.contains(norm) || norm.contains(prevNorm)))) &&
                    GeoHash.exactHaversineMeters(prevPos, pos) < 65.0
            }
            if (!isSpatialDup) {
                out.add(place)
                seenNormGeo.add(norm to pos)
            }
        }
        return out
    }
}
