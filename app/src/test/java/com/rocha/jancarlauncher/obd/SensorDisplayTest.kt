package com.rocha.jancarlauncher.obd

import org.junit.Assert.*
import org.junit.Test

class SensorDisplayTest {
    @Test fun shortNames_neverExceed28() {
        PidCatalog.all.forEach { assertTrue("${it.pid}: ${SensorDisplay.shortName(it)}", SensorDisplay.shortName(it).length <= 28) }
    }

    @Test fun shortName_keepsAlreadyShort() = assertEquals("Giro do motor", SensorDisplay.shortName(PidCatalog.find(0x0C)!!))

    @Test fun shortName_shrinksTrims() = assertEquals("Ajuste curto (banco 1)", SensorDisplay.shortName(PidCatalog.find(0x06)!!))

    @Test fun counters_haveNoGraph() {
        listOf(0x1F, 0x21, 0x30, 0x31, 0x4D, 0x4E).forEach { assertFalse(SensorDisplay.hasGraph(it)) }
    }

    @Test fun rpm_hasGraph() = assertTrue(SensorDisplay.hasGraph(0x0C))

    @Test fun columns_threeAt900_twoBelow() {
        assertEquals(3, SensorDisplay.columns(900f)); assertEquals(2, SensorDisplay.columns(899f))
        assertEquals(2, SensorDisplay.columns(780f)); assertEquals(2, SensorDisplay.columns(0f))
    }

    @Test fun keyColumns_threeAt600() {
        assertEquals(3, SensorDisplay.keyColumns(600f)); assertEquals(2, SensorDisplay.keyColumns(599f))
    }

    @Test fun range_flatSeries_hasFloorWidth() {
        val r = SensorDisplay.range(List(10) { 0f }, "km/h")!!
        assertEquals(1f, r.endInclusive - r.start, 0.0001f)
    }

    @Test fun range_noise_isNotAmplified() {
        val r = SensorDisplay.range(listOf(0.45f, 0.46f, 0.45f), "V")!!
        assertTrue(r.endInclusive - r.start >= 0.2f - 0.0001f)
        assertTrue(0.45f in r && 0.46f in r)
    }

    @Test fun range_bigSwing_usesRealSpan() {
        val r = SensorDisplay.range(listOf(700f, 1500f), "rpm")!!
        assertEquals(700f, r.start, 0.001f); assertEquals(1500f, r.endInclusive, 0.001f)
    }

    @Test fun range_ignoresNaN() {
        val r = SensorDisplay.range(listOf(10f, Float.NaN, 30f, Float.POSITIVE_INFINITY), "°C")!!
        assertEquals(10f, r.start, 0.001f); assertEquals(30f, r.endInclusive, 0.001f)
    }

    @Test fun range_lessThanTwoValues_isNull() {
        assertNull(SensorDisplay.range(emptyList(), "%"))
        assertNull(SensorDisplay.range(listOf(5f), "%"))
        assertNull(SensorDisplay.range(listOf(5f, Float.NaN), "%"))
    }

    @Test fun showMinMax_falseWhenFlat() {
        assertFalse(SensorDisplay.showMinMax(0f, 0f, "km/h"))
        assertFalse(SensorDisplay.showMinMax(null, null, "km/h"))
        assertTrue(SensorDisplay.showMinMax(748f, 952f, "rpm"))
    }

    @Test fun floors() {
        assertEquals(50f, SensorDisplay.floor("rpm"), 0f); assertEquals(0.2f, SensorDisplay.floor("V"), 0f)
        assertEquals(1f, SensorDisplay.floor("%"), 0f); assertEquals(1f, SensorDisplay.floor("qualquer"), 0f)
    }
}
