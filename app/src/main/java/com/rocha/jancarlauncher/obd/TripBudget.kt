package com.rocha.jancarlauncher.obd

import java.util.Calendar

enum class BudgetLevel { None, Ok, Warn, Over }

/** Gasto do mês corrente contra a meta do dono. [projected] = ritmo até o fim do mês. */
data class MonthStatus(
    val spent: Double, val km: Double, val projected: Double, val daysLeft: Int,
    val costPerKm: Double?, val goal: Double?, val level: BudgetLevel,
)

/** Meta de gasto mensal (regra pura; o dia corrente conta inteiro na projeção). */
object TripBudget {
    const val MAX_CENTS = 2_000_000

    private fun sameMonth(a: Long, b: Long): Boolean {
        val x = Calendar.getInstance().apply { timeInMillis = a }
        val y = Calendar.getInstance().apply { timeInMillis = b }
        return x.get(Calendar.YEAR) == y.get(Calendar.YEAR) && x.get(Calendar.MONTH) == y.get(Calendar.MONTH)
    }

    fun monthRecords(records: List<TripRecord>, nowWallMs: Long): List<TripRecord> = records.filter { sameMonth(it.startWallMs, nowWallMs) }

    /** R$ gasto no mês; `null` sem os dois preços do litro. */
    fun spent(records: List<TripRecord>, nowWallMs: Long, gasCents: Int?, ethCents: Int?): Double? {
        val m = monthRecords(records, nowWallMs)
        return TripCost.reais(m.sumOf { it.liters }, m.sumOf { it.ethanolLiters }, gasCents, ethCents)
    }

    fun status(records: List<TripRecord>, nowWallMs: Long, gasCents: Int?, ethCents: Int?, goalCents: Int?): MonthStatus? {
        val spent = spent(records, nowWallMs, gasCents, ethCents) ?: return null
        val km = monthRecords(records, nowWallMs).sumOf { it.km }
        val cal = Calendar.getInstance().apply { timeInMillis = nowWallMs }
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val days = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val projected = spent / day * days
        val goal = goalCents?.takeIf { it > 0 }?.let { it / 100.0 }
        val level = when {
            goal == null -> BudgetLevel.None
            spent >= goal -> BudgetLevel.Over
            projected > goal -> BudgetLevel.Warn
            else -> BudgetLevel.Ok
        }
        return MonthStatus(spent, km, projected, days - day, if (km >= 1.0) spent / km else null, goal, level)
    }

    /** Botões −/+ da meta: de R$ 0 (desligada) a R$ 20.000. */
    fun step(cents: Int, delta: Int): Int = (cents + delta).coerceIn(0, MAX_CENTS)
}
