package com.rocha.jancarlauncher.obd

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClearTextTest {
    private val after = ScanResult(0L, MilStatus(false, 0), emptyList(), emptyList(), null)

    @Test fun confirmBodyWarnsAboutLightAndMonitors() {
        val t = ClearText.confirmBody(2, 1, 1)
        assertTrue(t.contains("luz de injeção"))
        assertTrue(t.contains("monitores de emissões"))
        assertTrue(t.contains("permanentes"))
    }

    @Test fun confirmBodyWithoutPermanentDoesNotMentionThem() {
        assertFalse(ClearText.confirmBody(1, 0, 0).contains("permanentes"))
    }

    @Test fun outcomeLines() {
        assertTrue(ClearText.outcomeLine(ClearOutcome.Cleared(after)) == "Códigos apagados. Releitura sem códigos.")
        val still = ClearText.outcomeLine(ClearOutcome.StillThere(listOf("P0301"), after))
        assertTrue(still.contains("P0301") && still.contains("voltou"))
        assertTrue(ClearText.outcomeLine(ClearOutcome.NotAccepted).contains("recusou"))
        val none = ClearText.outcomeLine(ClearOutcome.NoAnswer)
        assertTrue(none.contains("não respondeu"))
        assertFalse(none.contains("apagados"))
    }
}
