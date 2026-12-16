package com.rocha.jancarlauncher.obd

import org.junit.Assert.*
import org.junit.Test
import java.util.Calendar

class FaultReportTest {
    private val now = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 15, 12, 30, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
    private fun scan(t: Long, c: List<String> = emptyList(), p: List<String> = emptyList(), err: String? = null) =
        ScanResult(t, MilStatus(c.isNotEmpty(), c.size), c, p, null, err)
    private val describe: (String) -> DtcInfo = { code ->
        DtcInfo(code, "Falha de $code", Severity.Alta, listOf("vela <ruim>"), listOf("trocar a vela"), true, "Motor", Urgency.EviteRodar)
    }
    private val last = scan(now, listOf("P0301"), listOf("P0171"))

    @Test fun fileName_hasDateAndTime() = assertEquals("falhas-20261215-1230.html", FaultReport.fileName(now))

    @Test fun lastReading_hasHeadlineAndCodeDetails() {
        val html = FaultReport.build(last, listOf(last), emptyList(), describe, now, null)
        assertTrue(html.contains("1 confirmada · 1 pendente"))
        assertTrue(html.contains("P0301") && html.contains("Falha de P0301"))
        assertTrue(html.contains("Evite rodar"))
        assertTrue(html.contains("trocar a vela"))
    }

    @Test fun textIsEscaped_carAndCauses() {
        val html = FaultReport.build(last, listOf(last), emptyList(), describe, now, "Fox <i>&")
        assertTrue(html.contains("Fox &lt;i&gt;&amp;"))
        assertTrue(html.contains("vela &lt;ruim&gt;"))
        assertFalse(html.contains("Fox <i>"))
    }

    @Test fun clears_showOutcomeAndFreezeFrame() {
        val rec = ClearRecord(now - 1000, "Fox", scan(now - 2000, listOf("P0301")), FreezeFrame("P0301", mapOf("rpm" to "2150 rpm")), "StillThere")
        val html = FaultReport.build(last, listOf(last), listOf(rec), describe, now, null)
        assertTrue(html.contains("Apagamentos"))
        assertTrue(html.contains("Voltou"))
        assertTrue(html.contains("rpm 2150 rpm"))
    }

    @Test fun readingsTable_oneRowPerReading() {
        val h = listOf(last, scan(now - 100_000), scan(now - 200_000, err = "o carro não respondeu"))
        val html = FaultReport.build(last, h, emptyList(), describe, now, null)
        assertEquals(3, Regex("<tr class=\"reading\">").findAll(html).count())
        assertTrue(html.contains("nenhum código") && html.contains("o carro não respondeu"))
    }

    @Test fun cleanReading_saysNoFaults() {
        val clean = scan(now)
        val html = FaultReport.build(clean, listOf(clean), emptyList(), describe, now, null)
        assertTrue(html.contains("Nenhuma falha encontrada"))
        assertFalse(html.contains("Possíveis causas"))
    }

    @Test fun noData_saysSo() {
        val html = FaultReport.build(null, emptyList(), emptyList(), describe, now, null)
        assertTrue(html.contains("Nenhum registro de falhas ainda"))
    }
}
