package com.rocha.jancarlauncher.ui.car3d

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.*
import org.junit.Test

class CarMarkersTest {
    private val none = CarMarkers(null, null, null, null, emptyMap())

    @Test fun unmarkedDoor_getsFallbackAnchor() {
        val d = none.toSpec().doors
        assertEquals(CarPhoto.Door.values().toSet(), d.keys)
        assertTrue(d.values.all { it.y == 0.08f })
    }

    @Test fun markedDoor_keepsPoint() {
        val m = none.copy(doors = mapOf(CarPhoto.Door.Trunk to Offset(0.9f, 0.4f)))
        assertEquals(Offset(0.9f, 0.4f), m.toSpec().doors[CarPhoto.Door.Trunk])
    }

    @Test fun noHead_meansNoGlow() {
        assertTrue(none.toSpec().head.isEmpty())
        assertTrue(none.toSpec().fog.isEmpty())
    }

    @Test fun points_areClampedToPhoto() {
        val g = none.copy(head = Offset(1.4f, -0.2f)).toSpec().head.single()
        assertEquals(1f, g.x, 0f); assertEquals(0f, g.y, 0f)
    }

    @Test fun oneHead_oneGlowRadius002() {
        val g = none.copy(head = Offset(0.3f, 0.5f)).toSpec().head.single()
        assertEquals(0.020f, g.r, 0f)
        assertFalse(none.toSpec().provisional)
    }
}
