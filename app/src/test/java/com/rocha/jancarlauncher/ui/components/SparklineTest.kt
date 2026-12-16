package com.rocha.jancarlauncher.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class SparklineTest {
    @Test fun sparkY_maxIsTop_minIsBottom() {
        assertEquals(0f, sparkY(10f, 0f..10f, 20f), 0.001f)
        assertEquals(20f, sparkY(0f, 0f..10f, 20f), 0.001f)
    }

    @Test fun sparkY_clampsOutOfRange() {
        assertEquals(0f, sparkY(99f, 0f..10f, 20f), 0.001f)
        assertEquals(20f, sparkY(-5f, 0f..10f, 20f), 0.001f)
    }

    @Test fun sparkY_flatRangeMiddle() {
        assertEquals(10f, sparkY(3f, 3f..3f, 20f), 0.001f)
    }
}
