package com.example.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

/**
 * Zero-cost strict State Machine mirroring Firestore rules so invalid jumps or late cancellations
 * are rejected inside atomic transactions before committing.
 */
object RideStateMachine {
    fun canAdvanceDriver(current: RideStatus, next: RideStatus): Boolean =
        when (current) {
            RideStatus.MATCHED -> next == RideStatus.ARRIVED
            RideStatus.ARRIVED -> next == RideStatus.IN_PROGRESS
            RideStatus.IN_PROGRESS -> next == RideStatus.COMPLETED
            RideStatus.OPEN,
            RideStatus.COMPLETED,
            RideStatus.CANCELLED -> false
        }

    fun canCancel(current: RideStatus): Boolean =
        current == RideStatus.OPEN ||
            current == RideStatus.MATCHED ||
            current == RideStatus.ARRIVED

    fun canAccept(current: RideStatus, existingDriverId: String?): Boolean =
        current == RideStatus.OPEN && existingDriverId.isNullOrBlank()

    fun canEditFare(current: RideStatus): Boolean =
        current == RideStatus.OPEN
}

/**
 * Zero-cost adaptive GPS throttle: smooth 4s/25m updates when driving,
 * and 45s keep-alive heartbeats when parked to reduce Firestore write load (~85% savings).
 */
object GpsPublishPolicy {
    const val MIN_MOVE_INTERVAL_MS = 4_000L
    const val MOVE_THRESHOLD_KM = 0.025
    const val IDLE_HEARTBEAT_INTERVAL_MS = 45_000L

    fun shouldPublish(
        elapsedMs: Long,
        movedKm: Double,
        forceImmediate: Boolean = false
    ): Boolean {
        if (forceImmediate) return true
        if (movedKm >= MOVE_THRESHOLD_KM && elapsedMs >= MIN_MOVE_INTERVAL_MS) return true
        return elapsedMs >= IDLE_HEARTBEAT_INTERVAL_MS
    }
}

/**
 * Lightweight in-app FIFO background task queue (Coroutines Channel) so post-trip
 * aggregate counters and milestones run asynchronously without blocking UI interactions.
 */
class BackgroundTaskQueue(
    dispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val queueScope = CoroutineScope(SupervisorJob() + dispatcher)
    private val channel = Channel<suspend () -> Unit>(capacity = 32)

    init {
        queueScope.launch {
            for (task in channel) {
                try {
                    task()
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                    // Isolate non-critical background job failures so queue keeps draining
                }
            }
        }
    }

    fun enqueue(task: suspend () -> Unit): Boolean =
        channel.trySend(task).isSuccess

    fun close() {
        channel.close()
        queueScope.cancel()
    }
}
