package com.rocha.jancarlauncher.obd

import org.junit.Assert.*
import org.junit.Test
import java.util.Calendar

class TripBudgetTest {
    private fun at(y: Int, m: Int, d: Int, h: Int = 12) = Calendar.getInstance().apply { set(y, m, d, h, 0, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
    private val now = at(2026, Calendar.DECEMBER, 15)
    private fun rec(start: Long, km: Double, liters: Double) = TripRecord(
        startWallMs = start, endWallMs = start + 1000, movingS = 1800.0, km = km, liters = liters, ethanolLiters = 0.0, maxKmh = 80f,
    )

    @Test fun spent_onlyThisMonth() {
        val rs = listOf(rec(at(2026, Calendar.DECEMBER, 10), 100.0, 10.0), rec(at(2026, Calendar.NOVEMBER, 28), 100.0, 10.0))
        assertEquals(60.0, TripBudget.spent(rs, now, 600, 400)!!, 0.001)
    }

    @Test fun spent_withoutPricesIsNull() = assertNull(TripBudget.spent(listOf(rec(now, 10.0, 1.0)), now, null, 400))

    @Test fun status_projectionAndDays() {
        val rs = listOf(rec(at(2026, Calendar.DECEMBER, 5), 100.0, 10.0))          // R$ 60 em 15 dias de 31
        val s = TripBudget.status(rs, now, 600, 400, 30000)!!
        assertEquals(60.0, s.spent, 0.001)
        assertEquals(124.0, s.projected, 0.001)
        assertEquals(16, s.daysLeft)
        assertEquals(0.60, s.costPerKm!!, 0.001)
        assertEquals(BudgetLevel.Ok, s.level)
    }

    @Test fun status_levels() {
        val rs = listOf(rec(at(2026, Calendar.DECEMBER, 5), 100.0, 10.0))
        assertEquals(BudgetLevel.Warn, TripBudget.status(rs, now, 600, 400, 10000)!!.level)    // projeta 124 > 100
        assertEquals(BudgetLevel.Over, TripBudget.status(rs, now, 600, 400, 5000)!!.level)     // já gastou 60 > 50
        assertEquals(BudgetLevel.None, TripBudget.status(rs, now, 600, 400, null)!!.level)
    }

    @Test fun status_noPricesIsNull() = assertNull(TripBudget.status(emptyList(), now, null, null, 30000))

    @Test fun costPerKm_needsOneKm() {
        val s = TripBudget.status(listOf(rec(now, 0.5, 0.1)), now, 600, 400, null)!!
        assertNull(s.costPerKm)
    }

    @Test fun step_clamps() {
        assertEquals(0, TripBudget.step(1000, -5000))
        assertEquals(2_000_000, TripBudget.step(1_999_000, 5000))
        assertEquals(6000, TripBudget.step(1000, 5000))
    }
}
