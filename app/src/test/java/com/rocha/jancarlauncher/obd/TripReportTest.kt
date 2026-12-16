package com.rocha.jancarlauncher.obd

import org.junit.Assert.*
import org.junit.Test
import java.util.Calendar

class TripReportTest {
    private fun at(m: Int, d: Int) = Calendar.getInstance().apply { set(2026, m, d, 12, 0, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
    private val now = at(Calendar.DECEMBER, 15)
    private fun rec(start: Long, km: Double, kml: Double) = TripRecord(
        startWallMs = start, endWallMs = start + 1000, movingS = 1800.0, km = km, liters = km / kml, ethanolLiters = 0.0, maxKmh = 90f,
    )
    private val month = listOf(rec(at(Calendar.DECEMBER, 10), 100.0, 10.0), rec(at(Calendar.DECEMBER, 12), 60.0, 15.0))
    private val oldOne = rec(at(Calendar.NOVEMBER, 20), 500.0, 10.0)

    @Test fun fileNameByMonth() = assertEquals("relatorio-2026-12.html", TripReport.fileName(now))

    @Test fun title_hasMonthNameInPortuguese() {
        assertTrue(TripReport.build(month, now, 600, 400, null, null).contains("dezembro de 2026"))
    }

    @Test fun onlyThisMonthTrips() {
        val html = TripReport.build(month + oldOne, now, 600, 400, null, null)
        assertEquals(2, Regex("<tr class=\"trip\">").findAll(html).count())
        assertTrue(html.contains("160,0 km"))
        assertFalse(html.contains("660,0"))
    }

    @Test fun totalsAndBestWorst() {
        val html = TripReport.build(month, now, 600, 400, null, null)
        assertTrue(html.contains("R$ 84,00"))          // 14 L de gasolina a 6,00
        assertTrue(html.contains("Melhor viagem") && html.contains("15,0 km/L"))
        assertTrue(html.contains("Pior viagem") && html.contains("10,0 km/L"))
    }

    @Test fun goalShownOnlyWhenSet() {
        assertTrue(TripReport.build(month, now, 600, 400, 30000, null).contains("Meta do mês"))
        assertFalse(TripReport.build(month, now, 600, 400, null, null).contains("Meta do mês"))
    }

    @Test fun noPrices_saysSoInsteadOfWrongMoney() {
        val html = TripReport.build(month, now, null, null, null, null)
        assertFalse(html.contains("R$ 84"))
        assertTrue(html.contains("preço do litro"))
    }

    @Test fun emptyMonth() {
        assertTrue(TripReport.build(listOf(oldOne), now, 600, 400, null, null).contains("Nenhuma viagem neste mês"))
    }

    @Test fun carNameIsEscaped() {
        val html = TripReport.build(month, now, 600, 400, null, "Fox <b>&")
        assertTrue(html.contains("Fox &lt;b&gt;&amp;"))
        assertFalse(html.contains("Fox <b>"))
    }
}
