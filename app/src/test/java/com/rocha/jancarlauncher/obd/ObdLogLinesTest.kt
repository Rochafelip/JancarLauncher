package com.rocha.jancarlauncher.obd

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ObdLogLinesTest {
    @Test fun recent_keepsOnlyObdTagAndLastN() {
        val lines = listOf("08:00:01 obd: conectado em X", "08:00:02 can: algo") +
            (3..12).map { "08:00:%02d obd: evento $it".format(it) }
        val out = ObdLogLines.recent(lines, 8)
        assertEquals(8, out.size)
        assertEquals("08:00:05 obd: evento 5", out.first())
        assertEquals("08:00:12 obd: evento 12", out.last())
    }

    @Test fun recent_noObdLines_isEmpty() {
        assertEquals(emptyList<String>(), ObdLogLines.recent(listOf("08:00:02 can: algo")))
    }
}

class ObdLogPrettyTest {
    private fun p(msg: String) = ObdLogLines.pretty("20:52:11 I obd: $msg")!!

    @Test fun connectedAndDropped() {
        assertEquals("Conectou em V-LINK" to Tone.Good, p("conectado em V-LINK").let { it.text to it.tone })
        val d = p("caiu: IOException: read failed (Adaptador fora de alcance (carro desligado?))")
        assertEquals("Conexão caiu — Adaptador fora de alcance (carro desligado?)", d.text)
        assertEquals(Tone.Bad, d.tone)
        assertEquals("20:52:11", d.time)
    }

    @Test fun batteryAndRequests() {
        assertEquals("Bateria 14,1 V", p("tensão 14.1 V").text)
        assertEquals(Tone.Warn, p("tensão sumiu").tone)
        assertEquals("Reconexão pedida", p("reconectar agora").text)
    }

    @Test fun faultsAndClears() {
        assertEquals("Leitura de falhas: nenhum código", p("falhas: luz=false c=[] p=[] x=null erro=null").text)
        assertEquals(Tone.Warn, p("falhas: luz=true c=[P0301] p=[P0171] x=null erro=null").tone)
        assertEquals("Códigos apagados", p("apagar códigos: Cleared").text)
    }

    @Test fun fallbackAndOldFormatAndForeign() {
        assertEquals("Viagem fechada: 3.0 km", p("viagem fechada: 3.0 km").text)
        assertEquals("Reconexão pedida", ObdLogLines.pretty("20:52:21 obd: reconectar agora")!!.text)
        assertNull(ObdLogLines.pretty("20:52:21 I aa: outra coisa"))
    }
}
