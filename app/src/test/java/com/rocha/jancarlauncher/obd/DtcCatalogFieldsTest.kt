package com.rocha.jancarlauncher.obd

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DtcCatalogFieldsTest {
    @Test fun systemAndUrgencyAreRead() {
        val c = DtcCatalog("""{"P0301":{"t":"x","s":"alta","c":["a"],"v":["b"],"sy":"Motor","u":"evite"},
            "P0302":{"t":"y","s":"baixa","c":["a"],"v":["b"],"sy":"Motor","u":"ok"}}""")
        val i = c.describe("P0301")
        assertEquals("Motor", i.system)
        assertEquals(Urgency.EviteRodar, i.urgency)
        assertEquals(Urgency.PodeRodar, c.describe("P0302").urgency)
    }

    @Test fun fieldsAreOptional() {
        val i = DtcCatalog("""{"P0301":{"t":"x","s":"alta","c":["a"],"v":["b"]}}""").describe("P0301")
        assertNull(i.system)
        assertNull(i.urgency)
    }
}
