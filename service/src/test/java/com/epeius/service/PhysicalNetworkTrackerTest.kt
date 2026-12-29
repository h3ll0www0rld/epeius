package com.epeius.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhysicalNetworkTrackerTest {

    private fun score(
        notSuspended: Boolean = true,
        validated: Boolean = true,
        notCaptivePortal: Boolean = true,
        transportRank: Int = PhysicalNetworkScore.TRANSPORT_WIFI
    ) = PhysicalNetworkScore(
        notSuspended = notSuspended,
        validated = validated,
        notCaptivePortal = notCaptivePortal,
        transportRank = transportRank
    )

    @Test
    fun coldStartDoesNotNotifyCore() {
        val tracker = PhysicalNetworkTracker<String>()
        val change = tracker.onAvailableOrUpdated("wifi", score())
        assertNull(change.previous)
        assertEquals("wifi", change.current)
        assertTrue(change.primaryChanged)
        assertFalse(change.shouldNotifyCore)
        assertEquals("wifi", tracker.currentPrimary())
    }

    @Test
    fun wifiLossFallsBackToAlreadyAvailableCellularAndNotifiesCore() {
        val tracker = PhysicalNetworkTracker<String>()
        val wifiScore = score(transportRank = PhysicalNetworkScore.TRANSPORT_WIFI)
        val cellScore = score(transportRank = PhysicalNetworkScore.TRANSPORT_CELLULAR)

        tracker.onAvailableOrUpdated("wifi", wifiScore)

        val cellJoin = tracker.onAvailableOrUpdated("cellular", cellScore)
        assertEquals("wifi", cellJoin.current)
        assertFalse(cellJoin.primaryChanged)
        assertFalse(cellJoin.shouldNotifyCore)

        val wifiLost = tracker.onLost("wifi")
        assertEquals("wifi", wifiLost.previous)
        assertEquals("cellular", wifiLost.current)
        assertTrue(wifiLost.primaryChanged)
        assertTrue(wifiLost.shouldNotifyCore)
        assertEquals("cellular", tracker.currentPrimary())
    }

    @Test
    fun makeBeforeBreakReturnToWifiWaitsForValidation() {
        val tracker = PhysicalNetworkTracker<String>()
        val cellScore = score(
            validated = true,
            transportRank = PhysicalNetworkScore.TRANSPORT_CELLULAR
        )
        val wifiUnvalidated = score(
            validated = false,
            transportRank = PhysicalNetworkScore.TRANSPORT_WIFI
        )
        val wifiValidated = score(
            validated = true,
            transportRank = PhysicalNetworkScore.TRANSPORT_WIFI
        )

        tracker.onAvailableOrUpdated("cellular", cellScore)

        val join = tracker.onAvailableOrUpdated("wifi", wifiUnvalidated)
        assertEquals("cellular", join.current)
        assertFalse(join.primaryChanged)
        assertFalse(join.shouldNotifyCore)

        val validated = tracker.onAvailableOrUpdated("wifi", wifiValidated)
        assertEquals("cellular", validated.previous)
        assertEquals("wifi", validated.current)
        assertTrue(validated.primaryChanged)
        assertTrue(validated.shouldNotifyCore)
    }

    @Test
    fun priorityOrderingPrefersNotSuspendedValidatedNotCaptiveThenTransport() {
        val eth = score(transportRank = PhysicalNetworkScore.TRANSPORT_ETHERNET)
        val wifi = score(transportRank = PhysicalNetworkScore.TRANSPORT_WIFI)
        val cell = score(transportRank = PhysicalNetworkScore.TRANSPORT_CELLULAR)
        val other = score(transportRank = PhysicalNetworkScore.TRANSPORT_OTHER)
        val captiveCell = score(
            notCaptivePortal = false,
            transportRank = PhysicalNetworkScore.TRANSPORT_CELLULAR
        )
        val unvalidatedEth = score(
            validated = false,
            transportRank = PhysicalNetworkScore.TRANSPORT_ETHERNET
        )
        val suspendedEth = score(
            notSuspended = false,
            validated = true,
            transportRank = PhysicalNetworkScore.TRANSPORT_ETHERNET
        )

        assertTrue(eth > wifi)
        assertTrue(wifi > cell)
        assertTrue(cell > other)
        assertTrue(other > captiveCell)
        assertTrue(captiveCell > unvalidatedEth)
        assertTrue(unvalidatedEth > suspendedEth)
    }

    @Test
    fun totalLossAndRecoveryBothNotifyCore() {
        val tracker = PhysicalNetworkTracker<String>()
        tracker.onAvailableOrUpdated("wifi", score())

        val lost = tracker.onLost("wifi")
        assertEquals("wifi", lost.previous)
        assertNull(lost.current)
        assertTrue(lost.primaryChanged)
        assertTrue(lost.shouldNotifyCore)

        val recovered = tracker.onAvailableOrUpdated(
            "cellular",
            score(transportRank = PhysicalNetworkScore.TRANSPORT_CELLULAR)
        )
        assertNull(recovered.previous)
        assertEquals("cellular", recovered.current)
        assertTrue(recovered.primaryChanged)
        assertTrue(recovered.shouldNotifyCore)
    }

    @Test
    fun equalScoreTieKeepsCurrentPrimary() {
        val tracker = PhysicalNetworkTracker<String>()
        val wifiScore = score(transportRank = PhysicalNetworkScore.TRANSPORT_WIFI)

        tracker.onAvailableOrUpdated("wifi-1", wifiScore)
        val second = tracker.onAvailableOrUpdated("wifi-2", wifiScore)

        assertEquals("wifi-1", second.current)
        assertFalse(second.primaryChanged)
        assertFalse(second.shouldNotifyCore)
    }

    @Test
    fun clearResetsPrimaryHistoryForNextColdStart() {
        val tracker = PhysicalNetworkTracker<String>()
        tracker.onAvailableOrUpdated("wifi", score())
        tracker.clear()

        assertNull(tracker.currentPrimary())
        val next = tracker.onAvailableOrUpdated("cellular", score(transportRank = PhysicalNetworkScore.TRANSPORT_CELLULAR))
        assertNull(next.previous)
        assertEquals("cellular", next.current)
        assertTrue(next.primaryChanged)
        assertFalse(next.shouldNotifyCore)
    }

    @Test
    fun seededDualNetworkColdStartIgnoresCallbackArrivalOrder() {
        val tracker = PhysicalNetworkTracker<String>()
        val cellScore = score(transportRank = PhysicalNetworkScore.TRANSPORT_CELLULAR)
        val wifiScore = score(transportRank = PhysicalNetworkScore.TRANSPORT_WIFI)

        val initial = tracker.seedInitialSnapshot(listOf("cellular" to cellScore, "wifi" to wifiScore))
        assertEquals("wifi", initial)
        assertEquals("wifi", tracker.currentPrimary())

        val cellCb = tracker.onAvailableOrUpdated("cellular", cellScore)
        assertFalse(cellCb.primaryChanged)
        assertFalse(cellCb.shouldNotifyCore)

        val wifiCb = tracker.onAvailableOrUpdated("wifi", wifiScore)
        assertFalse(wifiCb.primaryChanged)
        assertFalse(wifiCb.shouldNotifyCore)
        assertEquals("wifi", tracker.currentPrimary())
    }

    @Test
    fun pruneUnconfirmedMissingDropsGhostSeededNetworkWithoutNotifyingCore() {
        val tracker = PhysicalNetworkTracker<String>()
        val cellScore = score(transportRank = PhysicalNetworkScore.TRANSPORT_CELLULAR)
        val wifiScore = score(transportRank = PhysicalNetworkScore.TRANSPORT_WIFI)

        tracker.seedInitialSnapshot(listOf("wifi" to wifiScore, "cellular" to cellScore))
        val reconciled = tracker.pruneUnconfirmedMissing(setOf("cellular"))
        assertTrue(reconciled.primaryChanged)
        assertEquals("wifi", reconciled.previous)
        assertEquals("cellular", reconciled.current)
        assertFalse(reconciled.shouldNotifyCore)
        assertEquals("cellular", tracker.currentPrimary())
    }

    @Test
    fun pruneUnconfirmedMissingKeepsCallbackConfirmedNetwork() {
        val tracker = PhysicalNetworkTracker<String>()
        val cellScore = score(transportRank = PhysicalNetworkScore.TRANSPORT_CELLULAR)
        val wifiScore = score(transportRank = PhysicalNetworkScore.TRANSPORT_WIFI)

        tracker.seedInitialSnapshot(listOf("cellular" to cellScore))
        tracker.onAvailableOrUpdated("wifi", wifiScore)

        val reconciled = tracker.pruneUnconfirmedMissing(setOf("cellular"))
        assertFalse(reconciled.primaryChanged)
        assertEquals("wifi", reconciled.current)
        assertFalse(reconciled.shouldNotifyCore)
        assertEquals("wifi", tracker.currentPrimary())
    }
}
