package com.rocha.jancarlauncher.obd

import kotlin.math.abs
import kotlin.math.roundToInt

/** Variação de uma viagem sobre a anterior; `null` = sem como comparar. */
data class TripDelta(val kmPerLiterPct: Double?)

/** Comparações entre viagens (puras). A velocidade média já vem de [TripRecord.avgKmh]. */
object TripStats {
    /** Melhor e pior km/L entre as viagens com média honesta; precisa de pelo menos 2. */
    fun bestWorst(records: List<TripRecord>): Pair<TripRecord, TripRecord>? {
        val valid = records.filter { it.kmPerLiter != null }
        if (valid.size < 2) return null
        return valid.maxBy { it.kmPerLiter!! } to valid.minBy { it.kmPerLiter!! }
    }

    fun compare(prev: TripRecord, cur: TripRecord): TripDelta {
        val p = prev.kmPerLiter
        val c = cur.kmPerLiter
        return TripDelta(if (p != null && c != null && p > 0.0) (c - p) / p * 100.0 else null)
    }

    /** "+20% km/L vs. a anterior"; `null` se não dá para comparar ou a diferença é menor que 1%. */
    fun deltaText(d: TripDelta): String? {
        val pct = d.kmPerLiterPct ?: return null
        if (abs(pct) < 1.0) return null
        val n = pct.roundToInt()
        return (if (n > 0) "+" else "−") + abs(n) + "% km/L vs. a anterior"
    }
}
