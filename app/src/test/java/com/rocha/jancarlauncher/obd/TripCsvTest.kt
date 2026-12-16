package com.rocha.jancarlauncher.obd

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TripCsvTest {
    private val header = "inicio;fim;km;litros;km_por_litro;vel_max;vel_media;parado_s;custo;agua_max_c;bateria_min_v;rpm_medio;melhor_trecho;pior_trecho"
    private fun rec(km: Double, liters: Double, ethanolLiters: Double = 0.0) = TripRecord(
        1_700_000_000_000, 1_700_000_600_000, movingS = 600.0, km = km, liters = liters, ethanolLiters = ethanolLiters,
        maxKmh = 98f, stoppedS = 30.0,
    )

    @Test fun emptyListIsOnlyHeader() = assertEquals(header + "\n", TripCsv.build(emptyList(), null, null))

    @Test fun oneTripUsesCommaDecimals() {
        val lines = TripCsv.build(listOf(rec(10.0, 1.0)), null, null).trim().split("\n")
        assertEquals(2, lines.size)
        val f = lines[1].split(";")
        assertEquals(14, f.size)
        assertEquals("10,0", f[2])
        assertEquals("1,00", f[3])
        assertEquals("10,0", f[4])
        assertEquals("98", f[5])
        assertEquals("30", f[7])
        assertEquals("", f[8]) // sem preço, sem custo
    }

    @Test fun extraColumnsFilledOrEmpty() {
        val full = rec(10.0, 1.0).copy(maxCoolantC = 91f, minBatteryV = 13.8f, rpmSum = 2300.0 * 600, rpmS = 600.0, bestKml = 17.6, worstKml = 7.6)
        val f = TripCsv.build(listOf(full), null, null).trim().split("\n")[1].split(";")
        assertEquals(listOf("91", "13,8", "2300", "17,6", "7,6"), f.drop(9))
        val e = TripCsv.build(listOf(rec(10.0, 1.0)), null, null).trim().split("\n")[1].split(";")
        assertEquals(listOf("", "", "", "", ""), e.drop(9))
    }

    @Test fun costFilledWhenBothPricesGiven() {
        val f = TripCsv.build(listOf(rec(10.0, 1.0, ethanolLiters = 0.0)), 600, 400).trim().split("\n")[1].split(";")
        assertTrue(f[8].isNotBlank())
    }

    @Test fun noQuotesNorEmbeddedNewlines() {
        val out = TripCsv.build(listOf(rec(10.0, 1.0), rec(0.2, 0.01)), 600, 400)
        assertFalse(out.contains('"'))
        assertEquals(3, out.trim().split("\n").size)
    }
}
