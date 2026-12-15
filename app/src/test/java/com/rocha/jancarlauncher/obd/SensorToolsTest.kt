package com.rocha.jancarlauncher.obd

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SampleRingTest {
    @Test fun emptyHasNoMinMax() {
        val r = SampleRing()
        assertNull(r.min); assertNull(r.max)
        assertEquals(emptyList<Float>(), r.values())
    }

    @Test fun dropsOldestButKeepsSessionMinMax() {
        val r = SampleRing(capacity = 3)
        listOf(1f, 50f, 20f, 30f, 40f).forEach(r::add)
        assertEquals(listOf(20f, 30f, 40f), r.values())
        assertEquals(1f, r.min)   // mínimo da sessão, mesmo já fora do buffer
        assertEquals(50f, r.max)
    }
}

class SensorAlertRuleTest {
    @Test fun outsideLimitsIsAlert() {
        assertTrue(SensorAlertRule.check(5f, min = 6f, max = null))
        assertTrue(SensorAlertRule.check(10f, min = null, max = 9f))
        assertFalse(SensorAlertRule.check(7f, min = 6f, max = 9f))
        assertFalse(SensorAlertRule.check(7f, null, null))
    }

    @Test fun noReadingNeverAlerts() = assertFalse(SensorAlertRule.check(null, 6f, 9f))
}

class SensorLimitsTest {
    @Test fun roundTrip() {
        val m = mapOf(0x42 to Limit(11.5f, null), 0x05 to Limit(null, 110f))
        assertEquals(m, SensorLimits.decode(SensorLimits.encode(m)))
    }

    @Test fun garbageIsEmpty() {
        assertEquals(emptyMap<Int, Limit>(), SensorLimits.decode("lixo;;1:a:b;:"))
        assertEquals(emptyMap<Int, Limit>(), SensorLimits.decode(""))
    }

    @Test fun limitWithBothNullIsDropped() {
        assertEquals("", SensorLimits.encode(mapOf(5 to Limit(null, null))))
    }
}
