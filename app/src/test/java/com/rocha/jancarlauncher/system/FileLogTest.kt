package com.rocha.jancarlauncher.system

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class FileLogTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test fun keepsOrder() {
        val log = FileLog(File(tmp.root, "log"))
        listOf("a", "b", "c").forEach(log::append)
        assertEquals(listOf("a", "b", "c"), log.readAll())
    }

    @Test fun rotatesAndKeepsNewest() {
        val dir = File(tmp.root, "log")
        val log = FileLog(dir, maxFileBytes = 100, files = 3)
        repeat(100) { log.append("linha-%03d".format(it)) } // 10 bytes + \n
        assertTrue(dir.listFiles()!!.size <= 3)
        assertTrue(dir.listFiles()!!.sumOf { it.length() } <= 300)
        val all = log.readAll()
        assertEquals("linha-099", all.last())
        assertEquals(all.sorted(), all) // ordem preservada
    }

    @Test fun survivesRestart() {
        val dir = File(tmp.root, "log")
        FileLog(dir).append("antes")
        assertEquals(listOf("antes"), FileLog(dir).readAll())
    }

    @Test fun unwritableDirDoesNotThrow() {
        val notADir = tmp.newFile("arquivo")
        val log = FileLog(notADir)
        log.append("x")
        assertEquals(emptyList<String>(), log.readAll())
    }

    @Test fun garbageBytesDoNotThrow() {
        val dir = tmp.newFolder("log")
        File(dir, "log-0.txt").writeBytes(byteArrayOf(0xFF.toByte(), 0xFE.toByte(), 0, 10, 0x80.toByte()))
        FileLog(dir).readAll()
    }
}
