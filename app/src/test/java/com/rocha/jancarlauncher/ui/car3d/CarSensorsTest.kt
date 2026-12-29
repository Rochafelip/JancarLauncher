package com.rocha.jancarlauncher.ui.car3d

import com.rocha.jancarlauncher.ui.car3d.CarSensors.Level
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CarSensorsTest {
    @Test fun `agua`() {
        assertEquals(Level.None, CarSensors.water(null))
        assertEquals(Level.Ok, CarSensors.water(90f))
        assertEquals(Level.Warn, CarSensors.water(105f))
        assertEquals(Level.Bad, CarSensors.water(110f))
        assertEquals(Level.Bad, CarSensors.water(80f, overheat = true))
    }
    @Test fun `oleo`() {
        assertEquals(Level.Ok, CarSensors.oil(110f))
        assertEquals(Level.Warn, CarSensors.oil(125f))
        assertEquals(Level.Bad, CarSensors.oil(140f))
    }
    @Test fun `bateria depende do motor`() {
        assertEquals(Level.Ok, CarSensors.battery(12.6f, engineOn = false))
        assertEquals(Level.Warn, CarSensors.battery(12.6f, engineOn = true))
        assertEquals(Level.Ok, CarSensors.battery(14.2f, engineOn = true))
        assertEquals(Level.Bad, CarSensors.battery(11.5f, engineOn = false))
    }
    @Test fun `combustivel`() {
        assertEquals(Level.Ok, CarSensors.fuel(20f))
        assertEquals(Level.Warn, CarSensors.fuel(7f))
        assertEquals(Level.Bad, CarSensors.fuel(2f))
    }
    @Test fun `palavra so quando ha problema`() {
        assertNull(CarSensors.word(Level.Ok))
        assertEquals("reserva", CarSensors.word(Level.Warn, reserve = true))
        assertEquals("crítico", CarSensors.word(Level.Bad))
    }
}
