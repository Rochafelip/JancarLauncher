package com.rocha.jancarlauncher.system

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RingLogTest {
    @Test fun keepsOnlyNewest200() {
        val log = RingLog()
        repeat(205) { log.add("obd", "msg$it", wallMs = 0L) }
        val lines = log.lines()
        assertEquals(200, lines.size)
        assertTrue(lines.first(), lines.first().endsWith("obd: msg5"))
        assertTrue(lines.last().endsWith("obd: msg204"))
    }
}

class RingLogLevelTest {
    @Test fun lineCarriesLevel() {
        val log = RingLog()
        log.add("obd", "x", wallMs = 0L)
        log.add("obd", "y", wallMs = 0L, level = LogLevel.E)
        assertTrue(log.lines()[0].endsWith(" I obd: x"))
        assertTrue(log.lines()[1].endsWith(" E obd: y"))
    }

    @Test fun sinkGetsSameLine() {
        val got = mutableListOf<String>()
        val log = RingLog(sink = { got += it })
        log.add("aa", "z", wallMs = 0L, level = LogLevel.W)
        assertEquals(log.lines(), got)
    }

    @Test fun throwingSinkDoesNotPropagate() {
        val log = RingLog(sink = { throw RuntimeException("disco cheio") })
        log.add("aa", "z", wallMs = 0L)
        assertEquals(1, log.lines().size)
    }
}
