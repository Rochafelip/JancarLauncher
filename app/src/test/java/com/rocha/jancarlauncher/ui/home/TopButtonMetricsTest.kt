package com.rocha.jancarlauncher.ui.home

import org.junit.Assert.assertEquals
import org.junit.Test

class TopButtonMetricsTest {
    @Test fun clampSobeOMinimo() = assertEquals(56f, TopButtonMetrics.clamp(52f), 0f)
    @Test fun clampMantemOMaior() = assertEquals(60f, TopButtonMetrics.clamp(60f), 0f)
    @Test fun larguraDaFileira56() = assertEquals(385f, TopButtonMetrics.rowWidthDp(56f), 0f)
    @Test fun larguraDaFileira60() = assertEquals(409f, TopButtonMetrics.rowWidthDp(60f), 0f)
}
