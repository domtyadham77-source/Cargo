package com.example

import com.example.data.PaymentMethod
import com.example.data.Ride
import com.example.data.RideStatus
import com.example.data.VehicleType
import com.example.geo.GeoHash
import com.example.geo.LatLng
import com.example.geo.ServiceArea
import com.example.ui.CaptainEarningsCalculator
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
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
}
