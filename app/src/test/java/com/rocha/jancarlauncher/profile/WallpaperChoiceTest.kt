package com.rocha.jancarlauncher.profile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WallpaperChoiceTest {
    @Test fun degrade() {
        assertEquals("Grafite", WallpaperChoice.preset(WallpaperChoice.gradient("grafite"))?.label)
        assertNull(WallpaperChoice.preset("grad:inexistente"))
        assertNull(WallpaperChoice.preset(null))
    }

    @Test fun lisoEFoto() {
        assertTrue(WallpaperChoice.isSolid("solid"))
        assertEquals("wallpaper-5.JPG".lowercase(), WallpaperChoice.newFileName("JPG", 5))
        assertEquals("wallpaper-5.jpg", WallpaperChoice.userFileName(WallpaperChoice.fileChoice("wallpaper-5.jpg")))
        assertNull(WallpaperChoice.userFileName("file:photo-fox.jpg"))
        assertNull(WallpaperChoice.userFileName(null))
    }

    @Test fun idsUnicos() = assertEquals(WallpaperChoice.presets.size, WallpaperChoice.presets.map { it.id }.toSet().size)
}
