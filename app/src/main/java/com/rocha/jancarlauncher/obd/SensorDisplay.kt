package com.rocha.jancarlauncher.obd

/** Regras de desenho da aba Sensores: nome curto, quem tem gráfico, colunas e a escala do gráfico. */
object SensorDisplay {
    private const val MAX_NAME = 28

    private val SHORT: Map<Int, String> = mapOf(
        0x06 to "Ajuste curto (banco 1)", 0x07 to "Ajuste longo (banco 1)",
        0x08 to "Ajuste curto (banco 2)", 0x09 to "Ajuste longo (banco 2)",
        0x21 to "Distância com injeção acesa", 0x30 to "Partidas após apagar falhas",
        0x31 to "Distância após apagar falhas", 0x44 to "Lambda comandada", 0x4D to "Tempo com injeção acesa",
    )

    /** Nome de até 28 caracteres: tabela, depois a regra do catalisador, depois corte com reticências. */
    fun shortName(info: PidInfo): String {
        SHORT[info.pid]?.let { return it }
        val n = info.name
        if (n.startsWith("Temperatura do catalisador ")) return "Catalisador " + n.removePrefix("Temperatura do catalisador ") + " (temp.)"
        return if (n.length <= MAX_NAME) n else n.take(MAX_NAME - 1).trimEnd() + "…"
    }

    private val COUNTERS = setOf(0x1F, 0x21, 0x30, 0x31, 0x4D, 0x4E)

    /** Contadores só sobem ou ficam parados: gráfico não diz nada. */
    fun hasGraph(pid: Int): Boolean = pid !in COUNTERS

    /** 3 colunas a partir de 900 dp de largura útil, senão 2. */
    fun columns(widthDp: Float): Int = if (widthDp >= 900f) 3 else 2

    /** Cartões dos principais são mais compactos: 3 por fileira a partir de 600 dp. */
    fun keyColumns(widthDp: Float): Int = if (widthDp >= 600f) 3 else 2

    /** Menor largura do eixo do gráfico, para ruído pequeno não virar onda. */
    fun floor(unit: String): Float = when (unit) {
        "rpm" -> 50f
        "kPa" -> 2f
        "V", "g/s", "L/h" -> 0.2f
        else -> 1f
    }

    /** Eixo do gráfico: do menor ao maior valor finito, alargado em volta do centro até o piso; `null` com menos de 2 valores. */
    fun range(values: List<Float>, unit: String): ClosedFloatingPointRange<Float>? {
        val v = values.filter { it.isFinite() }
        if (v.size < 2) return null
        val lo = v.min(); val hi = v.max()
        val f = floor(unit)
        if (hi - lo >= f) return lo..hi
        val mid = (lo + hi) / 2f
        return (mid - f / 2f)..(mid + f / 2f)
    }

    /** "mín · máx" só diz algo se o sensor variou pelo menos o piso. */
    fun showMinMax(min: Float?, max: Float?, unit: String): Boolean =
        min != null && max != null && max - min >= floor(unit)
}
