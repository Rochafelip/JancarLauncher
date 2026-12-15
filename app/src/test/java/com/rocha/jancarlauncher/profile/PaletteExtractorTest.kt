package com.rocha.jancarlauncher.profile

import org.junit.Assert.*
import org.junit.Test

class PaletteExtractorTest {
    private fun solid(c: Int, w: Int = 40, h: Int = 30) = IntArray(w * h) { c }
    private fun r(c: Int) = (c shr 16) and 255
    private fun g(c: Int) = (c shr 8) and 255
    private fun b(c: Int) = c and 255

    @Test fun red_givesRedAccentWithContrast() {
        val p = PaletteExtractor.extract(solid(0xFFC8141D.toInt()), 40, 30)
        assertTrue(r(p.accent) > g(p.accent) && r(p.accent) > b(p.accent))
        assertTrue(ColorContrast.ratio(p.accent, p.background) >= 3.0)
    }

    @Test fun gray_fallsBackToDefaultSteelBlue() {
        val p = PaletteExtractor.extract(solid(0xFF808080.toInt()), 40, 30)
        assertEquals(0xFF5E9FE0.toInt(), p.accent)
    }

    @Test fun black_and_white_dontThrow_andKeepTextContrast() {
        for (c in listOf(0xFF000000.toInt(), 0xFFFFFFFF.toInt())) {
            val p = PaletteExtractor.extract(solid(c), 40, 30)
            assertTrue(ColorContrast.ratio(p.primary, p.background) >= 4.5)
        }
    }

    @Test fun badSizes_giveDefaultPalette() {
        val d = PaletteExtractor.DEFAULT
        assertEquals(d, PaletteExtractor.extract(IntArray(0), 0, 0))
        assertEquals(d, PaletteExtractor.extract(solid(0xFFC8141D.toInt()), 10, 10))
        assertEquals(d, PaletteExtractor.extract(IntArray(5), -1, -5))
    }

    @Test fun hugeImage_isSampled_notScannedWhole() {
        val p = PaletteExtractor.extract(solid(0xFFC8141D.toInt(), 2000, 1500), 2000, 1500)
        assertTrue(r(p.accent) > b(p.accent))
    }

    @Test fun ratio_blackWhite_is21() {
        assertEquals(21.0, ColorContrast.ratio(0xFF000000.toInt(), 0xFFFFFFFF.toInt()), 0.01)
    }
}
