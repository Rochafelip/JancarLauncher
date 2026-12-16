package com.rocha.jancarlauncher.obd

import kotlin.math.abs

enum class Efficiency { Good, Normal, Low, Unknown }

/** Regras visuais da aba Viagens (cor, barra, variação, selos). Puras, testáveis. */
object TripVisual {
    /** Boa = 5% acima da média das viagens do usuário; baixa = 8% abaixo. */
    fun level(kml: Double?, avg: Double?): Efficiency {
        if (kml == null || avg == null || avg <= 0.0) return Efficiency.Unknown
        return when {
            kml >= avg * 1.05 -> Efficiency.Good
            kml < avg * 0.92 -> Efficiency.Low
            else -> Efficiency.Normal
        }
    }

    /** Comprimento da barra (0..1) em relação à melhor viagem; nunca some (mínimo 6%) quando há dado. */
    fun barFraction(kml: Double?, all: List<TripRecord>): Float {
        val best = all.mapNotNull { it.kmPerLiter }.maxOrNull() ?: return 0f
        if (kml == null || best <= 0.0) return 0f
        return (kml / best).toFloat().coerceIn(0.06f, 1f)
    }

    /** km/L do período menos o da média geral; só em Hoje/Semana e se a diferença for maior que 0,05. */
    fun delta(s: TripSummary, baseline: TripSummary, p: TripPeriod): Double? {
        if (p == TripPeriod.Tudo) return null
        val a = s.kmPerLiter ?: return null
        val b = baseline.kmPerLiter ?: return null
        return (a - b).takeIf { abs(it) >= 0.05 }
    }

    /** Selos do detalhe: parado, giro médio, água máxima, bateria mínima (os que não têm dado saem). */
    fun chips(r: TripRecord): List<String> =
        TripText.stopsAndEngine(r)?.split(" · ")?.filter { it.isNotBlank() }.orEmpty()

    /** As últimas [n] viagens em ordem do mais antigo para o mais novo, para o mini-gráfico de barras. */
    fun lastBars(newestFirst: List<TripRecord>, n: Int): List<TripRecord> = newestFirst.take(n).sortedBy { it.startWallMs }
}
