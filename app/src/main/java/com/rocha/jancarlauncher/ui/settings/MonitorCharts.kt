package com.rocha.jancarlauncher.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocha.jancarlauncher.ui.components.sparkY
import com.rocha.jancarlauncher.ui.theme.JTheme
import com.rocha.jancarlauncher.ui.theme.isLight
import com.rocha.jancarlauncher.ui.theme.JancarType

@Composable
internal fun levelColor(l: MonitorLevel): Color {
    val light = JTheme.colors.isLight
    return when (l) {
        // Tema claro: versões escuras (contraste ≥ 4,9:1 com o cartão; o âmbar e o verde de antes davam 2,2 e 2,6).
        MonitorLevel.Ok -> if (light) Color(0xFF1E7A4C) else Color(0xFF4CAF7A)
        MonitorLevel.Warn -> if (light) Color(0xFF9A6200) else Color(0xFFE0A030)
        MonitorLevel.Bad -> if (light) Color(0xFFC0392B) else Color(0xFFE05050)
        MonitorLevel.None -> JTheme.colors.faint
    }
}

/** Medidor em arco (270°): [fraction] 0..1 (null = sem dado, arco vazio), valor grande no meio e o nome embaixo. */
@Composable
fun RingGauge(fraction: Float?, level: MonitorLevel, value: String, label: String, modifier: Modifier = Modifier) {
    val c = JTheme.colors
    val color = levelColor(level)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(96.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(96.dp)) {
                val w = 10.dp.toPx()
                val inset = w / 2
                val arcSize = Size(size.width - w, size.height - w)
                val tl = Offset(inset, inset)
                drawArc(c.surfaceHover, 135f, 270f, false, tl, arcSize, style = Stroke(w, cap = StrokeCap.Round))
                if (fraction != null) drawArc(color, 135f, 270f * fraction.coerceIn(0.02f, 1f), false, tl, arcSize, style = Stroke(w, cap = StrokeCap.Round))
            }
            BasicText(value, style = JancarType.panelTitle.copy(color = c.fg, fontSize = 20.sp, textAlign = TextAlign.Center))
        }
        BasicText(label, style = JancarType.chip.copy(color = c.muted, fontSize = 14.sp))
        // A3: o estado não depende só da cor.
        if (level == MonitorLevel.Warn || level == MonitorLevel.Bad) BasicText(
            if (level == MonitorLevel.Bad) "crítico" else "atenção",
            style = JancarType.chip.copy(color = color, fontSize = 14.sp),
        )
    }
}

/**
 * Gráfico de área do histórico: preenchimento em degradê, linha, bolinha na leitura atual e, se houver, uma linha
 * tracejada no limite de alerta ([threshold]). Eixo fixo em [range].
 */
@Composable
fun AreaChart(
    values: List<Float>, range: ClosedFloatingPointRange<Float>, color: Color, modifier: Modifier = Modifier, threshold: Float? = null,
    /** Leitura marcada (toque/arraste); `null` = nenhuma. */ selected: Int? = null, onSelect: ((Int?) -> Unit)? = null,
) {
    val c = JTheme.colors
    val pick = if (onSelect == null) Modifier else Modifier.pointerInput(values.size) {
        awaitEachGesture {
            val down = awaitFirstDown()
            onSelect(ChartPick.indexAt(down.position.x, size.width.toFloat(), values.size))
            do {
                val ev = awaitPointerEvent()
                ev.changes.firstOrNull()?.let { ch -> if (ch.pressed) { onSelect(ChartPick.indexAt(ch.position.x, size.width.toFloat(), values.size)); if (kotlin.math.abs(ch.position.x - down.position.x) > kotlin.math.abs(ch.position.y - down.position.y)) ch.consume() } }
            } while (ev.changes.any { it.pressed })
        }
    }
    Canvas(modifier.then(pick)) {
        val h = size.height
        drawLine(c.surfaceHover, Offset(0f, h - 1f), Offset(size.width, h - 1f), 2f)
        if (threshold != null) {
            val y = sparkY(threshold, range, h)
            drawLine(color.copy(alpha = 0.55f), Offset(0f, y), Offset(size.width, y), 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
        }
        if (values.size < 2) return@Canvas
        val line = Path()
        values.forEachIndexed { i, v ->
            val x = size.width * i / (values.size - 1)
            val y = sparkY(v, range, h)
            if (i == 0) line.moveTo(x, y) else line.lineTo(x, y)
        }
        val fill = Path().apply { addPath(line); lineTo(size.width, h); lineTo(0f, h); close() }
        drawPath(fill, androidx.compose.ui.graphics.Brush.verticalGradient(listOf(color.copy(alpha = 0.40f), color.copy(alpha = 0.02f))))
        drawPath(line, color, style = Stroke(3f, cap = StrokeCap.Round))
        drawCircle(color, 5.dp.toPx(), Offset(size.width, sparkY(values.last(), range, h)))
        if (selected != null && selected in values.indices) {
            val sx = size.width * selected / (values.size - 1)
            drawLine(c.fg.copy(alpha = 0.7f), Offset(sx, 0f), Offset(sx, h), 2f)
            drawCircle(c.fg, 6.dp.toPx(), Offset(sx, sparkY(values[selected], range, h)))
        }
    }
}

/** Barras do atraso do sistema: uma por leitura, vermelha acima de [bad] (a travada), âmbar acima de [warn]. */
@Composable
fun LagBars(values: List<Float>, max: Float, warn: Float, bad: Float, modifier: Modifier = Modifier) {
    val c = JTheme.colors
    val ok = levelColor(MonitorLevel.Ok); val wn = levelColor(MonitorLevel.Warn); val bd = levelColor(MonitorLevel.Bad)
    Canvas(modifier) {
        if (values.isEmpty()) return@Canvas
        val slot = size.width / values.size
        val bw = (slot * 0.7f).coerceAtLeast(1f)
        values.forEachIndexed { i, v ->
            val barH = (size.height * (v / max).coerceIn(0f, 1f)).coerceAtLeast(3f)
            val col = if (v >= bad) bd else if (v >= warn) wn else ok.copy(alpha = 0.55f)
            drawRect(col, Offset(i * slot + (slot - bw) / 2, size.height - barH), Size(bw, barH))
        }
        drawLine(c.faint, Offset(0f, size.height - (size.height * warn / max)), Offset(size.width, size.height - (size.height * warn / max)), 1f)
    }
}

/** Barra empilhada da memória: sistema + apps, este app, livre. */
@Composable
fun MemoryBar(totalMb: Int, appMb: Int, freeMb: Int, modifier: Modifier = Modifier) {
    val freeColor = levelColor(MonitorLevel.Ok).copy(alpha = 0.55f)
    val c = JTheme.colors
    Canvas(modifier) {
        val total = totalMb.coerceAtLeast(1).toFloat()
        val app = (appMb / total).coerceIn(0f, 1f) * size.width
        val free = (freeMb / total).coerceIn(0f, 1f) * size.width
        val other = (size.width - app - free).coerceAtLeast(0f)
        val r = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx())
        drawRoundRect(c.surfaceHover, size = size, cornerRadius = r)
        drawRoundRect(c.muted.copy(alpha = 0.55f), Offset.Zero, Size(other, size.height), r)
        drawRect(c.accent, Offset(other, 0f), Size(app, size.height))
        drawRoundRect(freeColor, Offset(other + app, 0f), Size(free, size.height), r)
    }
}
