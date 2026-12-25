package com.rocha.jancarlauncher.system

import com.rocha.jancarlauncher.ui.settings.MonitorLevel
import org.junit.Assert.assertEquals
import org.junit.Test

class MonitorLevelTest {
    @Test fun faixas() {
        assertEquals(MonitorLevel.None, MonitorLevel.temp(null))
        assertEquals(MonitorLevel.Ok, MonitorLevel.temp(50f))
        assertEquals(MonitorLevel.Warn, MonitorLevel.temp(65f))
        assertEquals(MonitorLevel.Bad, MonitorLevel.temp(75f))
        assertEquals(MonitorLevel.Bad, MonitorLevel.lag(500f))
        assertEquals(MonitorLevel.Warn, MonitorLevel.ram(80f))
    }
}
