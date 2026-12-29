package com.rocha.jancarlauncher.ui.settings

/** Toque num gráfico do Monitor (U5): qual leitura fica sob o dedo e há quanto tempo foi medida. */
object ChartPick {
    /** Índice da leitura mais próxima de [x] numa largura [width] com [n] pontos (primeiro à esquerda, último à direita). */
    fun indexAt(x: Float, width: Float, n: Int): Int? {
        if (n <= 0 || width <= 0f) return null
        if (n == 1) return 0
        return Math.round((x / width).coerceIn(0f, 1f) * (n - 1))
    }

    /** "agora" ou "há 40 s" / "há 3 min" para a leitura [index] de [n], medidas a cada [periodMs]. */
    fun agoLabel(index: Int, n: Int, periodMs: Long): String {
        val s = ((n - 1 - index) * periodMs / 1000).toInt()
        return when {
            s <= 0 -> "agora"
            s >= 90 -> "há ${s / 60} min"
            else -> "há $s s"
        }
    }
}
