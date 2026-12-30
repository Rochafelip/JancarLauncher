package com.rocha.jancarlauncher.system

import org.junit.Assert.assertEquals
import org.junit.Test

class RamCleanerTest {
    @Test fun `nao mexe em sistema, no proprio app, no da frente nem na projecao`() {
        val apps = listOf(
            "com.jancar.music" to true,
            "com.rocha.jancarlauncher" to false,
            "org.videolan.vlc" to false,
            "com.google.android.projection.sink" to false,
            "org.schabi.newpipe" to false,
            "com.autochips.carplayapp" to false,
        )
        assertEquals(listOf("org.schabi.newpipe"), RamCleaner.targets(apps, "com.rocha.jancarlauncher", "org.videolan.vlc"))
    }
}
