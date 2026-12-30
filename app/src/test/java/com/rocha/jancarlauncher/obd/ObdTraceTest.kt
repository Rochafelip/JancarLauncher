package com.rocha.jancarlauncher.obd

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ObdTraceTest {
    @Test fun `comandos que nao sao leitura de PID sempre vao`() {
        val t = ObdTrace({}, { true })
        repeat(200) { assertTrue(t.shouldLog("ATZ", "ELM327")) }
        assertTrue(t.shouldLog("03", "43 00"))
    }

    @Test fun `leituras de PID so as primeiras e depois as que falham`() {
        val t = ObdTrace({}, { true })
        repeat(ObdTrace.FIRST) { assertTrue(t.shouldLog("010C", "41 0C 0F A0")) }
        assertFalse(t.shouldLog("010C", "41 0C 0F A0"))
        assertTrue(t.shouldLog("0105", "NO DATA"))
        assertTrue(t.shouldLog("0105", ""))
    }

    @Test fun `reset recomeca a contagem e o envolvido so grava ligado`() {
        val lines = mutableListOf<String>()
        var on = false
        val link = ObdTrace({ lines += it }, { on }).wrap(object : ElmLink { override fun send(cmd: String, timeoutMs: Long) = "OK\r" })
        link.send("ATE0"); assertEquals(0, lines.size)
        on = true
        link.send("ATE0"); assertEquals(1, lines.size)
        assertTrue(lines[0].startsWith("> ATE0"))
    }
}
