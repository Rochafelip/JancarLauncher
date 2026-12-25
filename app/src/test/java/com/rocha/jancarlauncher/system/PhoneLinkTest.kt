package com.rocha.jancarlauncher.system

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PhoneLinkTest {
    @Test fun rotulo() {
        assertEquals("Android Auto", projectionLabel("com.google.android.projection.sink"))
        assertEquals("CarPlay", projectionLabel("com.autochips.carplayapp"))
        assertNull(projectionLabel("com.android.chrome"))
        assertNull(projectionLabel(null))
    }
}
