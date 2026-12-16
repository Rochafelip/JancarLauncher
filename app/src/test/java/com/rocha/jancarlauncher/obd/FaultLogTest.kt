package com.rocha.jancarlauncher.obd

import org.junit.Assert.*
import org.junit.Test

class FaultLogTest {
    private fun scan(t: Long, c: List<String> = emptyList(), p: List<String> = emptyList(), err: String? = null) =
        ScanResult(t, MilStatus(c.isNotEmpty(), c.size), c, p, null, err)
    private fun clear(t: Long, before: ScanResult, outcome: String) = ClearRecord(t, null, before, null, outcome)

    @Test fun timeline_mergesNewestFirstAndCaps() {
        val s = listOf(scan(300), scan(100))
        val c = listOf(clear(200, scan(150, listOf("P0301")), "Cleared"))
        val t = FaultLog.timeline(s, c, 12)
        assertEquals(listOf(300L, 200L, 100L), t.map { it.wallMs })
        assertEquals(2, FaultLog.timeline(s, c, 2).size)
    }

    @Test fun timeline_dropsIniciadoWhenFinalExists_keepsWhenAlone() {
        val before = scan(150, listOf("P0301"))
        val both = FaultLog.timeline(emptyList(), listOf(clear(160, before, "Iniciado"), clear(170, before, "Cleared")))
        assertEquals(1, both.size)
        assertEquals("Cleared", (both.single() as FaultEntry.Clear).r.outcome)
        val alone = FaultLog.timeline(emptyList(), listOf(clear(160, before, "Iniciado")))
        assertEquals(1, alone.size)
    }

    @Test fun seenCount_countsConfirmedOrPending() {
        val s = listOf(scan(1, listOf("P0301")), scan(2, p = listOf("P0301")), scan(3), scan(4, listOf("P0420")))
        assertEquals(2, FaultLog.seenCount("P0301", s))
        assertEquals(0, FaultLog.seenCount("P9999", s))
    }

    @Test fun headline_variants() {
        assertEquals("Nenhuma leitura ainda", FaultLog.headline(null))
        assertEquals("Nenhuma falha encontrada", FaultLog.headline(scan(1)))
        assertEquals("2 confirmadas · 1 pendente", FaultLog.headline(scan(1, listOf("A", "B"), listOf("C"))))
        assertEquals("1 confirmada", FaultLog.headline(scan(1, listOf("A"))))
        assertEquals("3 pendentes", FaultLog.headline(scan(1, p = listOf("A", "B", "C"))))
        assertEquals("Leitura incompleta", FaultLog.headline(scan(1, err = "sem resposta")))
    }

    @Test fun clearOutcome_labelsAndTones() {
        assertEquals("Apagado" to Tone.Good, FaultLog.clearOutcome("Cleared"))
        assertEquals("Voltou" to Tone.Bad, FaultLog.clearOutcome("StillThere"))
        assertEquals("Carro recusou" to Tone.Warn, FaultLog.clearOutcome("NotAccepted"))
        assertEquals("Sem resposta" to Tone.Warn, FaultLog.clearOutcome("NoAnswer"))
        assertEquals("Interrompido" to Tone.Warn, FaultLog.clearOutcome("Iniciado"))
        assertEquals("Algo" to Tone.Neutral, FaultLog.clearOutcome("Algo"))
    }

    @Test fun scanLine_codesOrNone() {
        assertEquals("nenhum código", FaultLog.scanLine(scan(1)))
        assertEquals("P0301, P0171", FaultLog.scanLine(scan(1, listOf("P0301"), listOf("P0171"))))
        assertEquals("o carro não respondeu", FaultLog.scanLine(scan(1, err = "o carro não respondeu")))
    }
}
