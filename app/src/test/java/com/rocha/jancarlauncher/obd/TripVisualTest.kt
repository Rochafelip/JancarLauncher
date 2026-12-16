package com.rocha.jancarlauncher.obd

import org.junit.Assert.*
import org.junit.Test

class TripVisualTest {
    private fun rec(km: Double, kml: Double, stopped: Double = 0.0) = TripRecord(
        startWallMs = 0, endWallMs = 0, movingS = 1800.0, km = km, liters = km / kml, ethanolLiters = 0.0, maxKmh = 80f, stoppedS = stopped,
    )

    @Test fun level_relativeToAverage() {
        assertEquals(Efficiency.Good, TripVisual.level(14.0, 12.0))
        assertEquals(Efficiency.Normal, TripVisual.level(12.0, 12.0))
        assertEquals(Efficiency.Low, TripVisual.level(10.0, 12.0))
    }

    @Test fun level_withoutDataIsUnknown() {
        assertEquals(Efficiency.Unknown, TripVisual.level(null, 12.0))
        assertEquals(Efficiency.Unknown, TripVisual.level(12.0, null))
    }

    @Test fun barFraction_relativeToBestTrip() {
        val all = listOf(rec(20.0, 10.0), rec(20.0, 15.0))
        assertEquals(1f, TripVisual.barFraction(15.0, all), 0.001f)
        assertEquals(0.667f, TripVisual.barFraction(10.0, all), 0.01f)
    }

    @Test fun barFraction_neverInvisibleAndNullIsZeroBar() {
        val all = listOf(rec(20.0, 15.0))
        assertEquals(0.06f, TripVisual.barFraction(0.1, all), 0.001f)
        assertEquals(0f, TripVisual.barFraction(null, all), 0.001f)
        assertEquals(0f, TripVisual.barFraction(10.0, emptyList()), 0.001f)
    }

    @Test fun delta_vsBaseline_onlyInHojeSemana() {
        val s = TripSummary(1, 10.0, 1000.0, 1.0, 0.0)       // 10 km/L
        val base = TripSummary(5, 100.0, 9000.0, 8.0, 0.0)    // 12,5 km/L
        assertEquals(-2.5, TripVisual.delta(s, base, TripPeriod.Hoje)!!, 0.001)
        assertNull(TripVisual.delta(s, base, TripPeriod.Tudo))
        assertNull(TripVisual.delta(s.copy(liters = 0.0), base, TripPeriod.Hoje))
    }

    @Test fun delta_tinyIsNull() {
        val s = TripSummary(1, 12.0, 1000.0, 1.0, 0.0)
        val base = TripSummary(5, 120.04, 9000.0, 10.0, 0.0)
        assertNull(TripVisual.delta(s, base, TripPeriod.Semana))
    }

    @Test fun chips_splitStopsAndEngine_dropEmpty() {
        val r = rec(10.0, 10.0, stopped = 300.0).copy(maxCoolantC = 91f, minBatteryV = 13.8f)
        val c = TripVisual.chips(r)
        assertTrue(c.any { it.startsWith("parado") })
        assertTrue(c.contains("água máx 91 °C"))
        assertTrue(TripVisual.chips(rec(10.0, 10.0)).none { it.isBlank() })
    }

    @Test fun lastBars_chronologicalAndCapped() {
        val a = (1..12).map { rec(10.0, 10.0 + it).copy(startWallMs = it * 1000L) }   // do mais novo para o mais antigo
        val bars = TripVisual.lastBars(a.reversed(), 10)
        assertEquals(10, bars.size)
        assertTrue(bars.zipWithNext().all { (x, y) -> x.startWallMs <= y.startWallMs })
    }
}
