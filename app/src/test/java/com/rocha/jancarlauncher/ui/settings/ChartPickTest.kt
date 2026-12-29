package com.rocha.jancarlauncher.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChartPickTest {
    @Test fun `indice nas pontas e no meio`() {
        assertEquals(0, ChartPick.indexAt(0f, 100f, 11))
        assertEquals(10, ChartPick.indexAt(100f, 100f, 11))
        assertEquals(5, ChartPick.indexAt(50f, 100f, 11))
    }
    @Test fun `fora da area fica na ponta`() {
        assertEquals(0, ChartPick.indexAt(-30f, 100f, 11))
        assertEquals(10, ChartPick.indexAt(300f, 100f, 11))
    }
    @Test fun `sem pontos nao ha leitura`() {
        assertNull(ChartPick.indexAt(10f, 100f, 0))
        assertEquals(0, ChartPick.indexAt(10f, 100f, 1))
    }
    @Test fun `texto do tempo`() {
        assertEquals("agora", ChartPick.agoLabel(9, 10, 2000))
        assertEquals("há 18 s", ChartPick.agoLabel(0, 10, 2000))
        assertEquals("há 10 min", ChartPick.agoLabel(0, 301, 2000))
    }
}
