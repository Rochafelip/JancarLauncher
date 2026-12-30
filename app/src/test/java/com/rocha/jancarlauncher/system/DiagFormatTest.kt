package com.rocha.jancarlauncher.system

import org.junit.Assert.assertEquals
import org.junit.Test

class DiagFormatTest {
    @Test fun `luzes por bit`() {
        assertEquals("seta esq., farol BAIXO (máscara 129)", DiagFormat.lights(129))
        assertEquals("farol ALTO, farol BAIXO (máscara 192)", DiagFormat.lights(0xC0))
        assertEquals("nenhuma (máscara 0)", DiagFormat.lights(0))
        assertEquals("sem dado", DiagFormat.lights(-1))
        assertEquals("sem dado", DiagFormat.lights(null))
    }
    @Test fun `portas por bit`() {
        assertEquals("porta motorista, porta-malas (máscara 65)", DiagFormat.doors(65))
    }
    @Test fun `hex`() { assertEquals("0A FF", DiagFormat.hex(byteArrayOf(10, -1))) }
}
