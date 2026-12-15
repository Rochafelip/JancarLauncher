package com.rocha.jancarlauncher.overlay

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AaEventsTest {
    @Test fun foregroundChange() {
        assertNull(AaEvents.foregroundChange("a", "a"))
        assertEquals("na frente: b (era a)", AaEvents.foregroundChange("a", "b"))
        assertEquals("na frente: b (era ?)", AaEvents.foregroundChange(null, "b"))
    }

    @Test fun otherLines() {
        assertEquals("faixa mostrada", AaEvents.overlay(true))
        assertEquals("faixa escondida", AaEvents.overlay(false))
        assertEquals("tela ligou", AaEvents.screen(true))
        assertEquals("tela apagou", AaEvents.screen(false))
        assertEquals("Home aberta: boas-vindas", AaEvents.homeOpened("boas-vindas"))
    }
}
