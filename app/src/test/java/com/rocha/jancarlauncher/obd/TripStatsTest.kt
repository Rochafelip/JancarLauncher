package com.rocha.jancarlauncher.obd

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TripStatsTest {
    private fun rec(start: Long, km: Double, liters: Double) =
        TripRecord(start, start + 1_000, movingS = 600.0, km = km, liters = liters, ethanolLiters = 0.0, maxKmh = 80f)

    @Test fun bestWorstIgnoresTripsWithoutValidKmPerLiter() {
        val a = rec(1, 10.0, 1.0)        // 10 km/L
        val b = rec(2, 12.0, 1.0)        // 12 km/L
        val short = rec(3, 0.1, 0.01)    // sem média honesta
        val (best, worst) = TripStats.bestWorst(listOf(a, short, b))!!
        assertEquals(b, best)
        assertEquals(a, worst)
    }

    @Test fun bestWorstNeedsTwoValidTrips() {
        assertNull(TripStats.bestWorst(listOf(rec(1, 10.0, 1.0), rec(2, 0.1, 0.01))))
        assertNull(TripStats.bestWorst(emptyList()))
    }

    @Test fun compareGivesPercentChange() {
        val d = TripStats.compare(prev = rec(1, 10.0, 1.0), cur = rec(2, 12.0, 1.0))
        assertEquals(20.0, d.kmPerLiterPct!!, 1e-9)
    }

    @Test fun compareWithoutPreviousKmPerLiterIsNull() {
        assertNull(TripStats.compare(prev = rec(1, 0.1, 0.01), cur = rec(2, 12.0, 1.0)).kmPerLiterPct)
    }

    @Test fun deltaText() {
        assertEquals("+20% km/L vs. a anterior", TripStats.deltaText(TripDelta(20.0)))
        assertEquals("−8% km/L vs. a anterior", TripStats.deltaText(TripDelta(-8.0)))
        assertNull(TripStats.deltaText(TripDelta(null)))
        assertNull(TripStats.deltaText(TripDelta(0.4))) // dentro do ruído
    }
}
