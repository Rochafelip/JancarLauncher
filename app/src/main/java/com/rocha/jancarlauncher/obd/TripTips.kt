package com.rocha.jancarlauncher.obd

import java.util.Locale

/** Dicas de economia tiradas das próprias viagens do dono (regras puras; no máximo 3). */
object TripTips {
    private val ptBr = Locale("pt", "BR")
    private const val MIN_EACH = 2
    private const val WORSE_BY = 0.85
    private const val STOPPED_SHARE = 0.25
    private const val SHORT_KM = 5.0

    private fun mean(l: List<Double>) = l.sum() / l.size
    private fun f(v: Double) = String.format(ptBr, "%.1f", v)

    /** [monthSpent] = R$ gasto no mês (para "quanto vale 1 km/L"); `null` se não se sabe. */
    fun tips(records: List<TripRecord>, monthSpent: Double?): List<String> {
        val out = mutableListOf<String>()
        val withKml = records.filter { it.kmPerLiter != null }

        val long = withKml.filter { it.driveS >= 600.0 }
        val (stopped, moving) = long.partition { (it.stoppedShare ?: 0.0) >= STOPPED_SHARE }
        if (stopped.size >= MIN_EACH && moving.size >= MIN_EACH) {
            val a = mean(stopped.map { it.kmPerLiter!! }); val b = mean(moving.map { it.kmPerLiter!! })
            if (a <= b * WORSE_BY) out += "Nas viagens com muito tempo parado você faz ${f(a)} km/L; nas outras, ${f(b)} km/L. Desligar o motor em paradas longas ajuda."
        }

        val (short, far) = withKml.partition { it.km < SHORT_KM }
        if (short.size >= MIN_EACH && far.size >= MIN_EACH) {
            val a = mean(short.map { it.kmPerLiter!! }); val b = mean(far.map { it.kmPerLiter!! })
            if (a <= b * WORSE_BY) out += "Viagens curtas (menos de 5 km) rendem ${f(a)} km/L; as mais longas, ${f(b)} km/L. Juntar trajetos curtos em uma saída economiza."
        }

        val avg = TripSummary.of(records, TripPeriod.Tudo, 0L).kmPerLiter
        if (monthSpent != null && monthSpent >= 1.0 && avg != null) {
            out += "Subir a sua média em 1 km/L economizaria cerca de R$ ${String.format(ptBr, "%.0f", monthSpent / (avg + 1.0))} por mês nesse ritmo."
        }
        return out.take(3)
    }
}
