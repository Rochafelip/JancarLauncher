package com.rocha.jancarlauncher.obd

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class ClearStoreTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun rec(t: Long, freeze: FreezeFrame? = null) = ClearRecord(
        t, "VW Fox", ScanResult(t, MilStatus(true, 1), listOf("P0301"), listOf("P0420"), listOf("P0420")), freeze, "Cleared",
    )

    @Test fun roundTripNewestFirst() {
        val s = ClearStore(tmp.root)
        val ff = FreezeFrame("P0301", mapOf("rpm" to "2100"))
        s.add(rec(1L)); s.add(rec(2L, ff))
        assertEquals(listOf(2L, 1L), s.list().map { it.wallMs })
        assertEquals(rec(2L, ff), s.list().first())
    }

    @Test fun respectsKeep() {
        val s = ClearStore(tmp.root, keep = 2)
        (1L..5L).forEach { s.add(rec(it)) }
        assertEquals(listOf(5L, 4L), s.list().map { it.wallMs })
    }

    @Test fun brokenFileIsEmpty() {
        File(tmp.root, "clears.json").writeText("{não é json")
        assertEquals(emptyList<ClearRecord>(), ClearStore(tmp.root).list())
    }
}

class FreezeFrameTest {
    private class Link(val answers: Map<String, String>) : ElmLink {
        override fun send(cmd: String, timeoutMs: Long) = answers[cmd] ?: "NO DATA"
    }

    @Test fun readsDtcAndValues() {
        val ff = FreezeFrame.read(Link(mapOf("020200" to "4202000301", "020500" to "4205007B", "020C00" to "420C001AF8")))!!
        assertEquals("P0301", ff.dtc)
        assertEquals("83 °C", ff.values["água"])
        assertEquals("1726 rpm", ff.values["rpm"])
    }

    @Test fun noAnswerIsNull() {
        assertNull(FreezeFrame.read(Link(emptyMap())))
    }

    @Test fun noStoredFrameIsNull() {
        assertNull(FreezeFrame.read(Link(mapOf("020200" to "4202000000"))))
    }

    @Test fun linkThatThrowsIsNull() {
        val link = object : ElmLink { override fun send(cmd: String, timeoutMs: Long): String = throw IOException("caiu") }
        assertNull(FreezeFrame.read(link))
    }
}
