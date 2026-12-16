package com.rocha.jancarlauncher.obd

import org.junit.Assert.*
import org.junit.Test

class TripTipsTest {
    private fun rec(km: Double, kml: Double, stoppedS: Double = 0.0, moving: Double = 1800.0) = TripRecord(
        startWallMs = 0, endWallMs = 0, movingS = moving, km = km, liters = km / kml, ethanolLiters = 0.0, maxKmh = 80f, stoppedS = stoppedS,
    )

    @Test fun stopped_tipWhenMuchWorse() {
        val rs = listOf(rec(20.0, 9.0, 900.0), rec(20.0, 9.2, 900.0), rec(20.0, 13.0), rec(20.0, 13.4))
        val t = TripTips.tips(rs, null)
        assertTrue(t.first().contains("parado"))
        assertTrue(t.first().contains("9,1") && t.first().contains("13,2"))
    }

    @Test fun stopped_noTipWhenSimilarOrFewTrips() {
        assertTrue(TripTips.tips(listOf(rec(20.0, 12.0, 900.0), rec(20.0, 12.5), rec(20.0, 12.4)), null).none { it.contains("parado") })
        val similar = listOf(rec(20.0, 12.0, 900.0), rec(20.0, 12.2, 900.0), rec(20.0, 12.5), rec(20.0, 12.6))
        assertTrue(TripTips.tips(similar, null).none { it.contains("parado") })
    }

    @Test fun short_tipWhenShortTripsWorse() {
        val rs = listOf(rec(3.0, 8.0), rec(4.0, 8.4), rec(30.0, 13.0), rec(25.0, 13.4))
        assertTrue(TripTips.tips(rs, null).any { it.contains("curtas") })
    }

    @Test fun oneKml_tipFromMonthSpent() {
        val rs = listOf(rec(30.0, 12.0))
        val t = TripTips.tips(rs, 130.0)
        assertTrue(t.single().contains("1 km/L") && t.single().contains("R$ 10"))
    }

    @Test fun nothing_whenNoData() = assertTrue(TripTips.tips(emptyList(), null).isEmpty())

    @Test fun cappedAtThree() {
        val rs = listOf(rec(3.0, 7.0, 900.0), rec(4.0, 7.2, 900.0), rec(30.0, 13.0), rec(25.0, 13.4))
        assertTrue(TripTips.tips(rs, 200.0).size <= 3)
    }
}
