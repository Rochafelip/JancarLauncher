package com.rocha.jancarlauncher.system

import com.rocha.jancarlauncher.obd.MilStatus
import com.rocha.jancarlauncher.obd.ScanResult
import org.junit.Assert.assertTrue
import org.junit.Test

class SupportReportTest {
    private val scan = ScanResult(0L, MilStatus(true, 1), listOf("P0301"), listOf("P0420"), null)

    @Test fun containsEverything() {
        val r = SupportReport.build(
            "1.18.0", "VW Fox", "OBDII (AA:BB)", listOf("l1", "l2"), listOf("crash-um\nlinha2"), listOf(scan), 0L,
        )
        assertTrue(r.contains("versão 1.18.0"))
        assertTrue(r.contains("perfil: VW Fox"))
        assertTrue(r.contains("adaptador: OBDII (AA:BB)"))
        assertTrue(r.indexOf("l1") < r.indexOf("l2"))
        assertTrue(r.contains("crash-um"))
        assertTrue(r.contains("P0301") && r.contains("P0420"))
    }

    @Test fun emptyInputsDoNotThrow() {
        val r = SupportReport.build("1.18.0", null, null, emptyList(), emptyList(), emptyList(), 0L)
        assertTrue(r.contains("adaptador: nenhum"))
        assertTrue(r.contains("perfil: nenhum"))
        assertTrue(r.contains("--- registro ---"))
        assertTrue(r.contains("--- erros ---"))
        assertTrue(r.contains("--- leituras de falhas ---"))
    }
}
