package com.rocha.jancarlauncher.overlay

import com.rocha.jancarlauncher.boot.RestartLog
import com.rocha.jancarlauncher.boot.RestartPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AaGuardTest {
    private val aa = "com.google.android.projection.sink"

    private class MemLog : RestartLog {
        private var t = emptyList<Long>()
        override fun read() = t
        override fun write(times: List<Long>) { t = times }
    }

    @Test fun projectionDetected() {
        assertFalse(AaGuard.isProjection(null))
        assertTrue(AaGuard.isProjection(aa))
        assertFalse(AaGuard.isProjection("outro.app"))
    }

    @Test fun pollIsSlowOnlyInSafeModeWithAaInFront() {
        assertEquals(5_000L, AaGuard.pollMs(true, aa))
        assertEquals(1_000L, AaGuard.pollMs(true, null)) // sem permissão de uso: não quebra
        assertEquals(1_000L, AaGuard.pollMs(false, aa))
    }

    @Test fun overlayBlockedOnlyInSafeModeOverAa() {
        assertFalse(AaGuard.overlayAllowed(true, aa))
        assertTrue(AaGuard.overlayAllowed(true, "outro.app"))
        assertTrue(AaGuard.overlayAllowed(true, null))
        assertTrue(AaGuard.overlayAllowed(false, aa))
    }

    @Test fun crashOverAaDoesNotReopenNorSpendBudget() {
        val policy = RestartPolicy(MemLog())
        repeat(5) { assertFalse(AaGuard.shouldReopenAfterCrash(aa, policy, 1_000L)) }
        assertTrue(policy.allow(1_000L))
    }

    @Test fun crashElsewhereFollowsPolicy() {
        val policy = RestartPolicy(MemLog())
        repeat(3) { assertTrue(AaGuard.shouldReopenAfterCrash("outro.app", policy, 1_000L)) }
        assertFalse(AaGuard.shouldReopenAfterCrash("outro.app", policy, 1_000L))
    }
}
