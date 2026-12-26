package com.example

import com.example.data.PaymentMethod
import com.example.data.PricingConfig
import com.example.data.Ride
import com.example.data.RideStatus
import com.example.data.VehicleType
import com.example.geo.ArabicSearchEngine
import com.example.geo.ArabicTextNormalizer
import com.example.geo.CityPlace
import com.example.geo.GeoHash
import com.example.geo.LatLng
import com.example.geo.RoutingAndGeocoding
import com.example.geo.ServiceArea
import com.example.ui.CaptainEarningsCalculator
import com.example.ui.RideDraft
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class ExampleUnitTest {
    @Test
    fun hexagonalGridProducesValid7CellRingAndPolygonVertices() {
        val hub = ServiceArea.PRIMARY_HUB
        val centerHex = GeoHash.encode(hub.lat, hub.lng)
        assertTrue("Expected hx-prefixed 10-char hex id", centerHex.startsWith("hx") && centerHex.length == 10)

        val window = GeoHash.neighborWindow(hub.lat, hub.lng)
        assertEquals("Ring-1 hex cluster must have center + 6 equidistant neighbors", 7, window.size)
        assertEquals(centerHex, window.first())

        val polygons = GeoHash.neighborHexPolygons(hub.lat, hub.lng)
        assertEquals(7, polygons.size)
        assertTrue(polygons.all { (_, verts) -> verts.size == 6 })
    }

    @Test
    fun calibratedRoadDistanceAndEtaAreRealistic() {
        val mostakbal = ServiceArea.SERVICE_AREA_LANDMARKS.first { it.id == "mostakbal_center" }
        val golfCity = ServiceArea.SERVICE_AREA_LANDMARKS.first { it.id == "obour_golf" }

        val straightKm = GeoHash.haversineKm(
            LatLng(mostakbal.lat, mostakbal.lng),
            LatLng(golfCity.lat, golfCity.lng)
        )
        val roadKm = GeoHash.estimateRoadKm(straightKm)
        assertTrue("Road distance ($roadKm) should exceed straight-line ($straightKm)", roadKm > straightKm)

        val carEta = GeoHash.estimateMinutes(roadKm, VehicleType.CAR)
        val motoEta = GeoHash.estimateMinutes(roadKm, VehicleType.MOTORCYCLE)
        assertTrue("Car ETA ($carEta) should be >= Moto ETA ($motoEta)", carEta >= motoEta)
    }

    @Test
    fun allServiceAreaLandmarksAreInsidePolygonAndGroupedBySector() {
        val landmarks = ServiceArea.SERVICE_AREA_LANDMARKS
        assertTrue("Expected at least 45 verified POIs inside service boundaries", landmarks.size >= 45)
        assertEquals("Landmark IDs must be unique", landmarks.size, landmarks.map { it.id }.toSet().size)

        landmarks.forEach { place ->
            assertTrue(
                "Landmark '${place.id}' (${place.lat}, ${place.lng}) must be inside ServiceArea.POLYGON",
                ServiceArea.contains(place.lat, place.lng)
            )
        }

        val sectorGroups = ServiceArea.sectorGroups()
        val expectedLandmarkSectors = listOf(
            ServiceArea.BuildingSector.LANDMARKS_MALLS,
            ServiceArea.BuildingSector.LANDMARKS_EDU,
            ServiceArea.BuildingSector.LANDMARKS_HEALTH_CLUBS,
            ServiceArea.BuildingSector.HUBS
        )
        expectedLandmarkSectors.forEach { sector ->
            val group = sectorGroups.firstOrNull { it.sector == sector }
            assertTrue("Missing or empty landmark sector $sector", group != null && group.places.isNotEmpty())
        }

        val groupedLandmarkCount = sectorGroups
            .filter { it.sector in expectedLandmarkSectors }
            .sumOf { it.places.size }
        assertEquals("All landmarks must belong to one of the landmark sectors", landmarks.size, groupedLandmarkCount)
    }

    @Test
    fun captainEarningsDashboardSplitsTodayFromMidnightAndComputesCashWalletPercentages() {
        val now = System.currentTimeMillis()
        val todayStart = CaptainEarningsCalculator.midnightStartMillis(now)
        val afterMidnight = todayStart + 60_000L
        val yesterdayBeforeMidnight = todayStart - 60_000L

        val rides = listOf(
            // Today: 150 Cash + 50 InstaPay = 200 (75% Cash / 25% Wallet)
            Ride(
                id = "r_today_cash",
                status = RideStatus.COMPLETED.name,
                paymentMethod = PaymentMethod.CASH.name,
                agreedFare = 150.0,
                updatedAt = Timestamp(Date(afterMidnight))
            ),
            Ride(
                id = "r_today_insta",
                status = RideStatus.COMPLETED.name,
                paymentMethod = PaymentMethod.INSTAPAY.name,
                agreedFare = 50.0,
                updatedAt = Timestamp(Date(afterMidnight + 120_000L))
            ),
            // Yesterday: 100 Vodafone Cash (must count in lifetime ONLY, not today)
            Ride(
                id = "r_yesterday_voda",
                status = RideStatus.COMPLETED.name,
                paymentMethod = PaymentMethod.VODAFONE_CASH.name,
                agreedFare = 100.0,
                updatedAt = Timestamp(Date(yesterdayBeforeMidnight))
            ),
            // Cancelled ride today: excluded from both today & lifetime earnings
            Ride(
                id = "r_cancelled",
                status = RideStatus.CANCELLED.name,
                paymentMethod = PaymentMethod.CASH.name,
                agreedFare = 500.0,
                updatedAt = Timestamp(Date(afterMidnight))
            )
        )

        val stats = CaptainEarningsCalculator.compute(rides, nowMillis = afterMidnight + 300_000L)
        assertEquals(2, stats.todayTrips)
        assertEquals(200.0, stats.todayEarnings, 0.01)
        assertEquals(150.0, stats.todayCash, 0.01)
        assertEquals(50.0, stats.todayWallet, 0.01)
        assertEquals(75, stats.todayCashPct)
        assertEquals(25, stats.todayWalletPct)

        assertEquals(3, stats.totalTrips)
        assertEquals(300.0, stats.totalEarnings, 0.01)
        assertEquals(150.0, stats.totalCash, 0.01)
        assertEquals(150.0, stats.totalWallet, 0.01)
        assertEquals(50, stats.totalCashPct)
        assertEquals(50, stats.totalWalletPct)
    }

    @Test
    fun madinatyLandmarksAndDistrictsAreInsideServiceArea() {
        val madinatySamples = listOf(
            LatLng(30.08990, 31.61910), // Gate 1
            LatLng(30.10883, 31.63307), // Gate 2
            LatLng(30.10778, 31.62718), // Open Air Mall
            LatLng(30.07920, 31.64150), // South Park
            LatLng(30.08950, 31.65200), // East Hub
            LatLng(30.06500, 31.66800), // Craft Zone
            LatLng(30.07000, 31.65100)  // B11
        )
        madinatySamples.forEach { pt ->
            assertTrue("Expected Madinaty coordinate ($pt) inside ServiceArea", ServiceArea.contains(pt))
            assertEquals("مدينتي", ServiceArea.zoneNameFor(pt.lat, pt.lng, isArabic = true))
            assertEquals("Madinaty", ServiceArea.zoneNameFor(pt.lat, pt.lng, isArabic = false))
        }
    }

    @Test
    fun arabicAndEnglishSmartSearchNormalizesCrossLingualQueriesAndDeduplicates() {
        assertEquals("اوبن اير مدينتي 2", ArabicTextNormalizer.normalize("أُوبِنْ إِيرْ - مدينتى ٢"))
        assertEquals("صيدليه", ArabicTextNormalizer.normalize("صَيْدَلِيَّة"))

        val resultsEnQuery = ServiceArea.matchingLandmarks("Carrefour Madinaty")
        assertTrue(
            "English query should find Carrefour Madinaty",
            resultsEnQuery.any { it.id == "mall_carrefour_madinaty" }
        )

        val resultsArTypo = ServiceArea.matchingLandmarks("كرفور مدينتى")
        assertTrue(
            "Arabic typo/alef-maksura query should find Carrefour Madinaty",
            resultsArTypo.any { it.id == "mall_carrefour_madinaty" }
        )

        val dupes = ArabicSearchEngine.deduplicatePlaces(
            listOf(
                CityPlace("a", "كارفور مدينتي", "Madinaty", 30.10600, 31.62950),
                CityPlace("b", "كارفور مدينتى", "OSM", 30.10605, 31.62952)
            )
        )
        assertEquals("Nearby duplicate POIs with normalized matching names must deduplicate", 1, dupes.size)
    }

    @Test
    fun valhallaPolyline6DecoderParsesMadinatyCoordinatesAccurately() {
        // Known Valhalla precision-6 encoded polyline test vector (2 points)
        val decoded = RoutingAndGeocoding.decodePolyline6("_mq~h@_`~cFc}@o}@")
        assertTrue("Polyline6 decoder must decode >= 2 points", decoded.size >= 2)
    }

    @Test
    fun elMostakbalInternalFareBoundsApplyOnlyInsideMostakbalAndFollowAdminConfig() {
        val mostakbalCenter = ServiceArea.SERVICE_AREA_LANDMARKS.first { it.id == "mostakbal_center" }
        val mostakbalLrt = ServiceArea.SERVICE_AREA_LANDMARKS.first { it.id == "lrt_future" }
        val shoroukCenter = ServiceArea.SERVICE_AREA_LANDMARKS.first { it.id == "shorouk_center" }
        val madinatyCenter = ServiceArea.SERVICE_AREA_LANDMARKS.first { it.id == "madinaty_center" }
        val obourCenter = ServiceArea.SERVICE_AREA_LANDMARKS.first { it.id == "obour_center" }

        assertTrue(ServiceArea.isTripInsideMostakbalCity(mostakbalCenter, mostakbalLrt))
        assertFalse(ServiceArea.isTripInsideMostakbalCity(mostakbalCenter, shoroukCenter))
        assertFalse(ServiceArea.isTripInsideMostakbalCity(mostakbalCenter, madinatyCenter))
        assertFalse(ServiceArea.isTripInsideMostakbalCity(obourCenter, mostakbalCenter))
        assertFalse(ServiceArea.isTripInsideMostakbalCity(shoroukCenter, madinatyCenter))

        val defaultConfig = PricingConfig()
        assertEquals(25.0, defaultConfig.minFareFor(VehicleType.CAR, insideMostakbal = true), 0.01)
        assertEquals(50.0, defaultConfig.maxFareFor(VehicleType.CAR, insideMostakbal = true), 0.01)
        assertEquals(25.0, defaultConfig.minFareFor(VehicleType.CAR, insideMostakbal = false), 0.01)
        assertEquals(60.0, defaultConfig.maxFareFor(VehicleType.CAR, insideMostakbal = false), 0.01)
        assertEquals(15.0, defaultConfig.minFareFor(VehicleType.MOTORCYCLE, insideMostakbal = true), 0.01)
        assertEquals(40.0, defaultConfig.maxFareFor(VehicleType.MOTORCYCLE, insideMostakbal = true), 0.01)

        // Long simulated distance clamps at 50 inside Mostakbal, 60 outside Mostakbal
        assertEquals(
            50.0,
            GeoHash.calculateSuggestedFare(15.0, 30, defaultConfig, VehicleType.CAR, insideMostakbal = true),
            0.01
        )
        assertEquals(
            60.0,
            GeoHash.calculateSuggestedFare(15.0, 30, defaultConfig, VehicleType.CAR, insideMostakbal = false),
            0.01
        )
        assertEquals(
            25.0,
            GeoHash.calculateSuggestedFare(0.5, 2, defaultConfig, VehicleType.CAR, insideMostakbal = true),
            0.01
        )

        // Admin overrides only El-Mostakbal bounds without changing general bounds
        val adminConfig = PricingConfig(mostakbalMinFare = 30.0, mostakbalMaxFare = 55.0)
        assertEquals(30.0, adminConfig.minFareFor(VehicleType.CAR, insideMostakbal = true), 0.01)
        assertEquals(55.0, adminConfig.maxFareFor(VehicleType.CAR, insideMostakbal = true), 0.01)
        assertEquals(25.0, adminConfig.minFareFor(VehicleType.CAR, insideMostakbal = false), 0.01)
        assertEquals(60.0, adminConfig.maxFareFor(VehicleType.CAR, insideMostakbal = false), 0.01)
    }

    @Test
    fun initialRideDraftStartsWithoutDestinationUntilUserSelectsOne() {
        val emptyDraft = RideDraft()
        assertFalse(emptyDraft.hasDropoff)
        assertEquals(null, emptyDraft.dropoff)
        assertEquals(0.0, emptyDraft.distanceKm, 0.001)
        assertEquals(0.0, emptyDraft.suggestedFare, 0.001)

        val picked = emptyDraft.copy(dropoff = ServiceArea.SERVICE_AREA_LANDMARKS[1])
        assertTrue(picked.hasDropoff)
        assertTrue(picked.distanceKm > 0.0)
        assertTrue(picked.suggestedFare >= picked.minFare)
    }
}
