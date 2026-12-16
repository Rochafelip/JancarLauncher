package com.rocha.jancarlauncher.profile

import org.junit.Assert.*
import org.junit.Test

class ActiveProfileTest {
    private fun p(photo: String?, palette: Palette? = null) =
        CarProfile("x", "X", null, null, null, photo, palette, null, null, false, DataSource.Obd, false)
    private val asset = "asset:home_wallpaper"

    @Test fun nullProfile_isGeneric() = assertEquals(ActiveProfile.GENERIC, ActiveProfile.wallpaperSource(null) { true })
    @Test fun noPhoto_isGeneric() = assertEquals(ActiveProfile.GENERIC, ActiveProfile.wallpaperSource(p(null)) { true })
    @Test fun missingFile_fallsBackWithoutCrash() = assertEquals(ActiveProfile.GENERIC, ActiveProfile.wallpaperSource(p("file:x.jpg")) { false })
    @Test fun existingFile_isUsed() = assertEquals("file:x.jpg", ActiveProfile.wallpaperSource(p("file:x.jpg")) { it == "file:x.jpg" })
    @Test fun assetPhoto_isItself() = assertEquals(asset, ActiveProfile.wallpaperSource(p(asset)) { false })

    @Test fun accent_nullWithoutPalette() = assertNull(ActiveProfile.accentFor(p(null), 0xFF0A0B0F.toInt()))

    @Test fun accent_liftedToContrastAgainstThemeBackground() {
        val dark = Palette(0, 0, 0xFF200000.toInt())
        val a = ActiveProfile.accentFor(p(null, dark), 0xFF0A0B0F.toInt())!!
        assertTrue(ColorContrast.ratio(a, 0xFF0A0B0F.toInt()) >= 3.0)
        val light = Palette(0, 0, 0xFFFFE0E0.toInt())
        val b = ActiveProfile.accentFor(p(null, light), 0xFFF1F2F4.toInt())!!
        assertTrue(ColorContrast.ratio(b, 0xFFF1F2F4.toInt()) >= 3.0)
    }
}
