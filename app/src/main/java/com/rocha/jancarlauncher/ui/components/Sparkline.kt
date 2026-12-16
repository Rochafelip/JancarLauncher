package com.rocha.jancarlauncher.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke

/** Posição vertical (0 = topo) de [v] num eixo [range] de altura [height]; fora do eixo corta na borda; eixo sem largura = meio. */
internal fun sparkY(v: Float, range: ClosedFloatingPointRange<Float>, height: Float): Float {
    val span = range.endInclusive - range.start
    if (span <= 0f) return height / 2f
    val t = ((v - range.start) / span).coerceIn(0f, 1f)
    return height * (1f - t)
}

/**
 * Mini-gráfico de linha das últimas leituras. Sem [range], a escala vai do menor ao maior valor mostrado; com [range]
 * (ex.: `SensorDisplay.range`), o eixo é fixo e uma variação pequena não vira onda.
 */
@androidx.compose.runtime.Composable
fun Sparkline(values: List<Float>, color: Color, modifier: Modifier = Modifier, range: ClosedFloatingPointRange<Float>? = null) {
    Canvas(modifier) {
        if (values.size < 2) return@Canvas
        val axis = range ?: run {
            val lo = values.min()
            lo..(lo + ((values.max() - lo).takeIf { it > 0f } ?: 1f))
        }
        val path = Path()
        values.forEachIndexed { i, v ->
            val x = size.width * i / (values.size - 1)
            val y = sparkY(v, axis, size.height)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color, style = Stroke(width = 2f))
    }
}
