package com.rocha.jancarlauncher.profile

import org.junit.Assert.assertEquals
import org.junit.Test

class ExifRotationTest {
    @Test fun mapsOrientationTagToDegrees() {
        assertEquals(0, PhotoImporter.rotationDegrees(1))
        assertEquals(90, PhotoImporter.rotationDegrees(6))
        assertEquals(180, PhotoImporter.rotationDegrees(3))
        assertEquals(270, PhotoImporter.rotationDegrees(8))
    }

    @Test fun unknownOrUndefinedIsZero() {
        assertEquals(0, PhotoImporter.rotationDegrees(0))
        assertEquals(0, PhotoImporter.rotationDegrees(-1))
        assertEquals(0, PhotoImporter.rotationDegrees(99))
    }
}
