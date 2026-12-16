package com.rocha.jancarlauncher.ui.car3d

import org.junit.Assert.*
import org.junit.Test

class ClusterScaleTest {
    @Test fun fox_isEightSixPointFiveTwoHundred() {
        val f = ClusterScale.FOX
        assertEquals(8, f.rpmMaxK); assertEquals(6.5f, f.redFromK, 0f); assertEquals(200, f.speedMax)
        assertEquals((0..200 step 20).toList(), f.speedLabels)
    }

    @Test fun speedLabels_stepFortyAbove200() {
        assertEquals((0..240 step 40).toList(), ClusterScale(8, 6.5f, 240).speedLabels)
    }

    @Test fun tickLabels_followScale() {
        assertEquals(280, ClusterScale(10, 8f, 280).speedLabels.last())
    }

    @Test fun sanitized_fixesInvalid() {
        assertEquals(8, ClusterScale.sanitized(0, 6.5f, 200).rpmMaxK)
        assertEquals(10, ClusterScale.sanitized(12, 6.5f, 200).rpmMaxK)
        assertEquals(6.5f, ClusterScale.sanitized(8, 9f, 200).redFromK, 0f)
        assertEquals(200, ClusterScale.sanitized(8, 6.5f, 0).speedMax)
        assertEquals(280, ClusterScale.sanitized(8, 6.5f, 300).speedMax)
        assertEquals(200, ClusterScale.sanitized(8, 6.5f, 195).speedMax)
    }
}
