package com.rocha.jancarlauncher.system

import com.rocha.jancarlauncher.ui.nav.Screen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DrivingModeTest {
    @Test fun `entra a 8 e sai abaixo de 3`() {
        val m = DrivingMode()
        assertFalse(m.update(7.9f))
        assertTrue(m.update(8f))
        assertTrue(m.update(5f))
        assertTrue(m.update(3f))
        assertFalse(m.update(2.9f))
        assertFalse(m.update(5f))
    }

    @Test fun `sem velocidade nao trava`() {
        val m = DrivingMode()
        m.update(50f)
        assertFalse(m.update(null))
    }

    @Test fun `trava so configuracao e diagnostico`() {
        assertEquals(
            setOf(Screen.Settings, Screen.Obd, Screen.Wallpaper),
            Screen.values().filter { DrivingMode.locks(it) }.toSet(),
        )
    }
}
