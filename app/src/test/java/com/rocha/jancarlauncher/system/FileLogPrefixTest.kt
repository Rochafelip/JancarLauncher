package com.rocha.jancarlauncher.system

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FileLogPrefixTest {
    @Test fun `usa o prefixo no nome e gira`() {
        val dir = kotlin.io.path.createTempDirectory("fl").toFile()
        val log = FileLog(dir, maxFileBytes = 20, files = 2, prefix = "can")
        repeat(6) { log.append("linha numero $it") }
        assertTrue(File(dir, "can-0.txt").isFile)
        assertTrue(File(dir, "can-1.txt").isFile)
        assertEquals(false, File(dir, "can-2.txt").exists())
        dir.deleteRecursively()
    }
}
