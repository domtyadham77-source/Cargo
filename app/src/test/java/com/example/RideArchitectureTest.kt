package com.example

import com.example.data.BackgroundTaskQueue
import com.example.data.GpsPublishPolicy
import com.example.data.RideStateMachine
import com.example.data.RideStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Edge-case verification suite matching distributed ride-hailing invariants:
 * 1) Strict RideStateMachine transitions & late cancellation rejection
 * 2) Zero double-booking under simultaneous dual-captain accept race condition
 * 3) Adaptive GPS throttling reducing idle database writes
 * 4) Non-blocking post-trip background task queue isolation
 */
class RideArchitectureTest {

    @Test
    fun strictStateMachineRejectsInvalidTransitionsAndLateCancellations() {
        // Valid happy path
        assertTrue(RideStateMachine.canAccept(RideStatus.OPEN, null))
        assertTrue(RideStateMachine.canAdvanceDriver(RideStatus.MATCHED, RideStatus.ARRIVED))
        assertTrue(RideStateMachine.canAdvanceDriver(RideStatus.ARRIVED, RideStatus.IN_PROGRESS))
        assertTrue(RideStateMachine.canAdvanceDriver(RideStatus.IN_PROGRESS, RideStatus.COMPLETED))

        // Invalid skips or regressions
        assertFalse(RideStateMachine.canAdvanceDriver(RideStatus.OPEN, RideStatus.IN_PROGRESS))
        assertFalse(RideStateMachine.canAdvanceDriver(RideStatus.MATCHED, RideStatus.COMPLETED))
        assertFalse(RideStateMachine.canAdvanceDriver(RideStatus.COMPLETED, RideStatus.OPEN))
        assertFalse(RideStateMachine.canAdvanceDriver(RideStatus.CANCELLED, RideStatus.MATCHED))

        // Cancellation rules: allowed only before trip starts
        assertTrue(RideStateMachine.canCancel(RideStatus.OPEN))
        assertTrue(RideStateMachine.canCancel(RideStatus.MATCHED))
        assertTrue(RideStateMachine.canCancel(RideStatus.ARRIVED))
        assertFalse(RideStateMachine.canCancel(RideStatus.IN_PROGRESS))
        assertFalse(RideStateMachine.canCancel(RideStatus.COMPLETED))
        assertFalse(RideStateMachine.canCancel(RideStatus.CANCELLED))
    }

    @Test
    fun concurrentDoubleAcceptAllowsOnlySingleCaptain() = runBlocking {
        // Atomic ride store protected identically to EmberRepository Firestore transaction + RideStateMachine
        val mutex = Mutex()
        var currentStatus = RideStatus.OPEN
        var assignedDriverId: String? = null
        val startGate = CountDownLatch(1)

        suspend fun tryAccept(captainId: String): Boolean = mutex.withLock {
            if (!RideStateMachine.canAccept(currentStatus, assignedDriverId)) {
                return@withLock false
            }
            currentStatus = RideStatus.MATCHED
            assignedDriverId = captainId
            true
        }

        val c7 = async(Dispatchers.Default) {
            startGate.await()
            tryAccept("captain_7")
        }
        val c9 = async(Dispatchers.Default) {
            startGate.await()
            tryAccept("captain_9")
        }

        startGate.countDown()
        val r7 = c7.await()
        val r9 = c9.await()

        val acceptedCount = listOf(r7, r9).count { it }
        val rejectedCount = listOf(r7, r9).count { !it }

        assertEquals("Exactly 1 captain must win the ride", 1, acceptedCount)
        assertEquals("Second simultaneous captain must be rejected", 1, rejectedCount)
        assertEquals(RideStatus.MATCHED, currentStatus)
        assertTrue(assignedDriverId == "captain_7" || assignedDriverId == "captain_9")
    }

    @Test
    fun gpsPublishPolicyReducesIdleWritesWhileKeepingMovingTrackingSmooth() {
        // Moving > 25m after 4 seconds -> publishes immediately
        assertTrue(GpsPublishPolicy.shouldPublish(elapsedMs = 4_500L, movedKm = 0.040))

        // Moving < 25m or too frequent -> skipped to protect Firestore quota
        assertFalse(GpsPublishPolicy.shouldPublish(elapsedMs = 2_000L, movedKm = 0.050))
        assertFalse(GpsPublishPolicy.shouldPublish(elapsedMs = 6_000L, movedKm = 0.002))

        // Parked idle captain -> only heartbeat every 45s
        assertFalse(GpsPublishPolicy.shouldPublish(elapsedMs = 44_000L, movedKm = 0.0))
        assertTrue(GpsPublishPolicy.shouldPublish(elapsedMs = 45_000L, movedKm = 0.0))
    }

    @Test
    fun backgroundTaskQueueExecutesFifoWithoutBlockingAndIsolatesFailures() {
        val queue = BackgroundTaskQueue(dispatcher = Dispatchers.Default)
        val completed = CopyOnWriteArrayList<String>()
        val doneLatch = CountDownLatch(2)

        assertTrue(queue.enqueue {
            Thread.sleep(20)
            completed.add("sync_rating")
            doneLatch.countDown()
        })
        assertTrue(queue.enqueue {
            throw IllegalStateException("Transient background error")
        })
        assertTrue(queue.enqueue {
            completed.add("increment_trips")
            doneLatch.countDown()
        })

        // Queue returns immediately (non-blocking), then drains FIFO despite mid-job failure
        assertTrue("Background queue did not finish in time", doneLatch.await(2, TimeUnit.SECONDS))
        assertEquals(listOf("sync_rating", "increment_trips"), completed)
        queue.close()
    }
}
