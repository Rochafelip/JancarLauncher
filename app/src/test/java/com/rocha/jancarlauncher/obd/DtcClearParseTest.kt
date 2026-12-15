package com.rocha.jancarlauncher.obd

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DtcClearParseTest {
    @Test fun positive() {
        assertEquals(true, Dtc.parseClear("44"))
        assertEquals(true, Dtc.parseClear("44\r\r"))
        assertEquals(true, Dtc.parseClear("SEARCHING...\r44\r"))
    }

    @Test fun refused() = assertEquals(false, Dtc.parseClear("7F0422"))

    @Test fun noUsefulAnswer() {
        listOf("NO DATA", "?", "", "UNABLE TO CONNECT", "SEARCHING...\rSTOPPED", "CAN ERROR", "BUS BUSY").forEach {
            assertNull(it, Dtc.parseClear(it))
        }
    }
}
