package com.rocha.jancarlauncher.system

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SysReadingsTest {
    @Test fun meminfo() {
        val t = "MemTotal:        2048000 kB\nMemAvailable:     512000 kB\n"
        assertEquals(512000L, SysReadings.meminfoKb(t, "MemAvailable"))
        assertNull(SysReadings.meminfoKb(t, "SwapTotal"))
    }

    @Test fun thermalUnits() {
        assertEquals(45f, SysReadings.thermalC("45000\n")!!, 0.01f)
        assertEquals(45f, SysReadings.thermalC("450")!!, 0.01f)
        assertEquals(45f, SysReadings.thermalC("45")!!, 0.01f)
        assertNull(SysReadings.thermalC("abc"))
        assertNull(SysReadings.thermalC("-274000"))
    }

    @Test fun loadavg() = assertEquals(1.52f, SysReadings.load1("1.52 1.10 0.80 2/345 6789")!!, 0.001f)

    @Test fun cpuPercent() {
        val a = "cpu  100 0 100 800 0 0 0 0\ncpu0 1 1 1 1 1"
        val b = "cpu  200 0 200 1000 0 0 0 0\ncpu0 1 1 1 1 1"
        assertEquals(50f, SysReadings.cpuPercent(a, b)!!, 0.01f)
        assertNull(SysReadings.cpuPercent(a, a))
        assertNull(SysReadings.cpuPercent("", b))
    }
}
