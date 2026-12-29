package com.rocha.jancarlauncher.profile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WallpaperLegibilityTest {
    private val darkBg = WallpaperLegibility.luminance(0xFF0A0B0F.toInt())
    private val darkFg = WallpaperLegibility.luminance(0xFFEEF0F2.toInt())

    @Test fun `preto e branco nas pontas`() {
        assertEquals(0.0, WallpaperLegibility.luminance(0xFF000000.toInt()), 1e-9)
        assertEquals(1.0, WallpaperLegibility.luminance(0xFFFFFFFF.toInt()), 1e-9)
    }
    @Test fun `foto escura e boa para texto claro`() {
        assertFalse(WallpaperLegibility.isWeak(0.05, darkBg, darkFg))
    }
    @Test fun `foto muito clara enfraquece texto claro`() {
        assertTrue(WallpaperLegibility.isWeak(0.9, darkBg, darkFg))
    }
    @Test fun `media de pixels e vazio`() {
        assertEquals(null, WallpaperLegibility.meanLuminance(IntArray(0)))
        assertEquals(0.5, WallpaperLegibility.meanLuminance(intArrayOf(0xFF000000.toInt(), 0xFFFFFFFF.toInt()))!!, 1e-9)
    }
}
