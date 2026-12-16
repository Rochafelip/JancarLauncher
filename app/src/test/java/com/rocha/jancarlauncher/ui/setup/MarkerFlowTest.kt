package com.rocha.jancarlauncher.ui.setup

import androidx.compose.ui.geometry.Offset
import com.rocha.jancarlauncher.ui.car3d.CarPhoto
import org.junit.Assert.*
import org.junit.Test

class MarkerFlowTest {
    @Test fun startsAtHead() = assertEquals(MarkerKind.Head, MarkerFlow().current)

    @Test fun place_advancesAndStores() {
        val f = MarkerFlow()
        f.place(Offset(0.2f, 0.5f))
        assertEquals(MarkerKind.Fog, f.current)
        assertEquals(Offset(0.2f, 0.5f), f.result().head)
    }

    @Test fun skip_leavesNull() {
        val f = MarkerFlow()
        f.skip()
        assertEquals(MarkerKind.Fog, f.current)
        assertNull(f.result().head)
    }

    @Test fun undo_returnsToPreviousAndClears() {
        val f = MarkerFlow()
        f.place(Offset(0.1f, 0.1f))
        assertTrue(f.undo())
        assertEquals(MarkerKind.Head, f.current)
        assertNull(f.result().head)
    }

    @Test fun undo_atStart_isFalse() = assertFalse(MarkerFlow().undo())

    @Test fun incompleteFlow_resultKeepsWhatWasPlaced() {
        val f = MarkerFlow()
        MarkerKind.values().forEach { k ->
            if (k == MarkerKind.FrontLeft) f.place(Offset(0.6f, 0.5f)) else if (f.current == k) f.skip()
        }
        val r = f.result()
        assertEquals(Offset(0.6f, 0.5f), r.doors[CarPhoto.Door.FrontLeft])
    }

    @Test fun done_afterLast() {
        val f = MarkerFlow()
        repeat(MarkerKind.values().size) { assertFalse(f.done); f.skip() }
        assertTrue(f.done); assertNull(f.current)
        assertTrue(f.result().doors.isEmpty())
    }

    @Test fun skipAfterDone_isIgnored() {
        val f = MarkerFlow()
        repeat(MarkerKind.values().size + 3) { f.skip() }
        assertTrue(f.done)
    }
}
