package com.rocha.jancarlauncher.obd

/** `true` = o valor está fora do limite escolhido pelo usuário. Sem leitura nunca alerta. */
object SensorAlertRule {
    fun check(value: Float?, min: Float?, max: Float?): Boolean {
        if (value == null) return false
        return (min != null && value < min) || (max != null && value > max)
    }
}

/** Limites de um sensor; `null` = sem limite desse lado. */
data class Limit(val min: Float?, val max: Float?)

/** Limites por PID guardados num texto só: `pid:min:max;pid:min:max` (lado vazio = sem limite). */
object SensorLimits {
    fun encode(m: Map<Int, Limit>): String = m.filterValues { it.min != null || it.max != null }
        .entries.joinToString(";") { (pid, l) -> "$pid:${l.min ?: ""}:${l.max ?: ""}" }

    fun decode(s: String): Map<Int, Limit> = buildMap {
        for (part in s.split(';')) {
            val f = part.split(':')
            if (f.size != 3) continue
            val pid = f[0].toIntOrNull() ?: continue
            val min = f[1].takeIf { it.isNotEmpty() }?.let { it.toFloatOrNull() ?: return@let null }
            val max = f[2].takeIf { it.isNotEmpty() }?.let { it.toFloatOrNull() ?: return@let null }
            if (f[1].isNotEmpty() && min == null || f[2].isNotEmpty() && max == null) continue
            if (min != null || max != null) put(pid, Limit(min, max))
        }
    }
}
