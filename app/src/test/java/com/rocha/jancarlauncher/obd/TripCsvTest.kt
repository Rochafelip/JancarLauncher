package com.rocha.jancarlauncher.obd

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TripCsvTest {
    private val header = "inicio;fim;km;litros;km_por_litro;vel_max;vel_media;parado_s;custo"
    private fun rec(km: Double, liters: Double, ethanolLiters: Double = 0.0) = TripRecord(
        1_700_000_000_000, 1_700_000_600_000, movingS = 600.0, km = km, liters = liters, ethanolLiters = ethanolLiters,
        maxKmh = 98f, stoppedS = 30.0,
    )

    @Test fun emptyListIsOnlyHeader() = assertEquals(header + "\n", TripCsv.build(emptyList(), null, null))

    @Test fun oneTripUsesCommaDecimals() {
        val lines = TripCsv.build(listOf(rec(10.0, 1.0)), null, null).trim().split("\n")
        assertEquals(2, lines.size)
        val f = lines[1].split(";")
        assertEquals(9, f.size)
        assertEquals("10,0", f[2])
        assertEquals("1,00", f[3])
        assertEquals("10,0", f[4])
        assertEquals("98", f[5])
        assertEquals("30", f[7])
        assertEquals("", f[8]) // sem preço, sem custo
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
