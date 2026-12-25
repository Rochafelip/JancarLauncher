package com.rocha.jancarlauncher.ui.settings

/** Faixa de cada medida do monitor (verde/âmbar/vermelho). Regra pura, testada na JVM; as cores ficam na tela. */
enum class MonitorLevel {
    Ok, Warn, Bad, None;

    companion object {
        /** [v] null = sem dado. Valor maior = pior (temperatura, RAM usada, CPU, atraso). */
        fun high(v: Float?, warn: Float, bad: Float): MonitorLevel = when {
            v == null -> None
            v >= bad -> Bad
            v >= warn -> Warn
            else -> Ok
        }

        fun temp(c: Float?) = high(c, 65f, 75f)
        fun ram(usedPct: Float?) = high(usedPct, 75f, 90f)
        fun cpu(pct: Float?) = high(pct, 70f, 90f)
        fun lag(ms: Float?) = high(ms, 300f, 500f)
    }
}
