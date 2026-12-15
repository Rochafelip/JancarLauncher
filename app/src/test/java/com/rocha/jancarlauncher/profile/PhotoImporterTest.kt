package com.rocha.jancarlauncher.profile

import org.junit.Assert.assertEquals
import org.junit.Test

class PhotoImporterTest {
    @Test fun huge_fitsKeepingRatio() = assertEquals(900 to 600, PhotoImporter.targetSize(12000, 8000))
    @Test fun small_isNeverEnlarged() = assertEquals(800 to 400, PhotoImporter.targetSize(800, 400))
    @Test fun zeroOrNegative_isOneByOne() {
        assertEquals(1 to 1, PhotoImporter.targetSize(0, 0))
        assertEquals(1 to 1, PhotoImporter.targetSize(-5, 100))
        assertEquals(1 to 1, PhotoImporter.targetSize(100, -1))
    }
    @Test fun extremeRatio_neverBelowOne() {
        val (w, h) = PhotoImporter.targetSize(100000, 10)
        assertEquals(1024, w); assertEquals(1, h)
    }
}
