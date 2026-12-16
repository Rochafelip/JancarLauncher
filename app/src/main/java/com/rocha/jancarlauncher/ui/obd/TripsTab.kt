package com.rocha.jancarlauncher.ui.obd

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import com.rocha.jancarlauncher.obd.Efficiency
import com.rocha.jancarlauncher.obd.BudgetLevel
import com.rocha.jancarlauncher.obd.TripBudget
import com.rocha.jancarlauncher.obd.TripTips
import com.rocha.jancarlauncher.obd.TripCost
import com.rocha.jancarlauncher.obd.TripVisual
import com.rocha.jancarlauncher.obd.TripCsv
import com.rocha.jancarlauncher.obd.TripReport
import com.rocha.jancarlauncher.system.UsbExport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.rocha.jancarlauncher.obd.TripPeriod
import com.rocha.jancarlauncher.obd.TripRecord
import com.rocha.jancarlauncher.obd.TripStats
import com.rocha.jancarlauncher.obd.TripSummary
import com.rocha.jancarlauncher.obd.TripText
import com.rocha.jancarlauncher.ui.components.focusRing
import com.rocha.jancarlauncher.ui.theme.Dimens
import com.rocha.jancarlauncher.ui.theme.JTheme
import com.rocha.jancarlauncher.ui.theme.JancarType
import kotlinx.coroutines.delay

private val Good = Color(0xFF22C55E)
private val Warn = Color(0xFFF59E0B)
private val Bad = Color(0xFFEF4444)
private val ptBr = java.util.Locale.forLanguageTag("pt-BR")

@Composable
private fun effColor(e: Efficiency): Color = when (e) {
    Efficiency.Good -> Good
    Efficiency.Low -> Bad
    Efficiency.Normal -> JTheme.colors.fg
    Efficiency.Unknown -> JTheme.colors.faint
}

private fun kml(v: Double?): String = v?.let { String.format(ptBr, "%.1f", it.coerceAtMost(99.9)) } ?: "—"

/**
 * Aba Viagens: resumo do período em números grandes com o gráfico das últimas viagens, a viagem de agora em destaque
 * e as anteriores com o km/L colorido (verde acima da sua média, vermelho abaixo) e uma barra de comparação.
 * Toque num cartão antigo abre os detalhes.
 */
@Composable
fun TripsTab(
    current: TripRecord?, trips: List<TripRecord>, gasCents: Int?, ethCents: Int?,
    goalCents: Int? = null, onGoal: (Int) -> Unit = {},
) {
    val c = JTheme.colors
    // O "há N min" da viagem atual anda sozinho, mesmo sem dado novo do OBD.
    val now by produceState(System.currentTimeMillis()) {
        while (true) { delay(30_000); value = System.currentTimeMillis() }
    }
    val all = listOfNotNull(current) + trips
    if (all.isEmpty()) {
        BasicText(
            "Nenhuma viagem ainda. Cada vez que o carro liga e anda com o OBD conectado, começa uma viagem nova.",
            style = JancarType.body.copy(color = c.muted),
        )
        return
    }
    val avg = TripSummary.of(all, TripPeriod.Tudo, now).kmPerLiter
    SummaryCard(all, avg, gasCents, ethCents, now)
    BudgetCard(all, gasCents, ethCents, goalCents, onGoal, now)
    current?.let { LiveCard(it, all, avg, gasCents, ethCents, now) }
    TipsCard(TripTips.tips(all, TripBudget.spent(all, now, gasCents, ethCents)))
    if (trips.isNotEmpty()) {
        BasicText("ANTERIORES", style = JancarType.caption.copy(color = c.muted), modifier = Modifier.padding(top = 4.dp))
        trips.forEachIndexed { i, t ->
            TripCard(t, all, avg, all.filter { o -> o !== t }, gasCents, ethCents, now, previous = trips.getOrNull(i + 1))
        }
        val ctx = androidx.compose.ui.platform.LocalContext.current
        val scope = androidx.compose.runtime.rememberCoroutineScope()
        var exported by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
        /** Grava no pendrive (raiz ou pasta do app no pendrive); sem ele, na memória do app. */
        fun export(name: String, content: () -> String) {
            scope.launch {
                exported = withContext(Dispatchers.IO) {
                    runCatching {
                        val vols = UsbExport.volumes()
                        val onStick = ctx.getExternalFilesDirs(null).drop(1).filterNotNull().map { java.io.File(it, "viagens") }
                        val targets = vols.map { java.io.File(it, UsbExport.DIR) } + onStick
                        val appDir = java.io.File(ctx.getExternalFilesDir(null) ?: ctx.filesDir, "viagens")
                        UsbExport.message(UsbExport.save(targets, appDir, name, content()), targets.isNotEmpty())
                    }.getOrElse { "Não foi possível salvar: ${it.message}" }
                }
            }
        }
        val stamp = java.text.SimpleDateFormat("yyyyMMdd-HHmm", java.util.Locale.US).format(java.util.Date())
        val carName = (ctx.applicationContext as? com.rocha.jancarlauncher.JancarApp)?.activeProfile?.value?.name
        BasicText("EXPORTAR", style = JancarType.caption.copy(color = c.muted), modifier = Modifier.padding(top = 4.dp))
        BasicText("Grava no pendrive, se houver um conectado; senão, na memória do app.", style = JancarType.body.copy(color = c.muted, fontSize = 14.sp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            com.rocha.jancarlauncher.ui.settings.SettingsButton("Relatório do mês (HTML)", {
                export(TripReport.fileName(now)) { TripReport.build(all, now, gasCents, ethCents, goalCents, carName) }
            })
            com.rocha.jancarlauncher.ui.settings.SettingsButton("Todas as viagens (CSV)", {
                export("viagens-$stamp.csv") { TripCsv.build(trips, gasCents, ethCents) }
            })
        }
        exported?.let { BasicText(it, style = JancarType.body.copy(color = c.muted, fontSize = 15.sp)) }
    }
}

@Composable
private fun Stat(label: String, value: String, unit: String? = null, color: Color = JTheme.colors.fg, note: String? = null, noteColor: Color = JTheme.colors.muted, size: Int = 34, modifier: Modifier = Modifier) {
    val c = JTheme.colors
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        BasicText(label, style = JancarType.appTag.copy(color = c.faint, fontSize = 12.sp))
        Row(verticalAlignment = Alignment.Bottom) {
            BasicText(value, style = JancarType.clockLarge.copy(color = color, fontSize = size.sp, lineHeight = (size + 2).sp, fontWeight = FontWeight.W500, letterSpacing = 0.sp, fontFeatureSettings = "tnum"), maxLines = 1, softWrap = false)
            if (unit != null) {
                Spacer(Modifier.width(4.dp))
                BasicText(unit, style = JancarType.tileLabel.copy(color = c.muted, fontSize = 15.sp), maxLines = 1, softWrap = false, modifier = Modifier.padding(bottom = 4.dp))
            }
        }
        if (note != null) BasicText(note, style = JancarType.appTag.copy(color = noteColor, fontSize = 13.sp), maxLines = 1, softWrap = false)
    }
}

@Composable
private fun SummaryCard(all: List<TripRecord>, avg: Double?, gasCents: Int?, ethCents: Int?, now: Long) {
    val c = JTheme.colors
    var period by rememberSaveable { mutableStateOf(TripPeriod.Hoje) }
    val summary = TripSummary.of(all, period, now)
    val baseline = TripSummary.of(all, TripPeriod.Tudo, now)
    CardBox(highlight = false) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TripPeriod.entries.forEach { p -> PeriodChip(p.label, p == period) { period = p } }
            }
            Spacer(Modifier.weight(1f))
            BasicText(
                when (summary.count) { 0 -> "nenhuma viagem"; 1 -> "1 viagem"; else -> "${summary.count} viagens" },
                style = JancarType.appTag.copy(color = c.muted, fontSize = 14.sp),
            )
        }
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.padding(top = 10.dp)) {
            val wide = maxWidth >= 860.dp
            if (summary.count == 0) {
                BasicText("Sem viagens neste período.", style = JancarType.body.copy(color = c.muted))
            } else {
                val cost = TripCost.reais(summary.liters, summary.ethanolLiters, gasCents, ethCents)
                val delta = TripVisual.delta(summary, baseline, period)
                val lvl = TripVisual.level(summary.kmPerLiter, avg)
                val bars = TripVisual.lastBars(all.sortedByDescending { it.startWallMs }, 10)
                val stats: @Composable (Modifier) -> Unit = { m ->
                    Row(m, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Stat("DISTÂNCIA", String.format(ptBr, "%.1f", summary.km), "km", size = 28)
                        Stat("TEMPO", TripText.duration(summary.driveS), size = 28)
                        if (cost != null) Stat("GASTO", TripCost.text(cost), size = 28)
                        Stat(
                            "MÉDIA", kml(summary.kmPerLiter), "km/L", effColor(lvl),
                            note = delta?.let { String.format(ptBr, "%s %.1f vs. média", if (it > 0) "▲" else "▼", abs(it)) },
                            noteColor = if ((delta ?: 0.0) > 0) Good else Bad, size = 28,
                        )
                    }
                }
                if (wide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        stats(Modifier.weight(2.3f))
                        if (bars.size >= 2) BarChart(bars, all, avg, Modifier.weight(1f))
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        stats(Modifier)
                        if (bars.size >= 2) BarChart(bars, all, avg, Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

private fun abs(d: Double) = if (d < 0) -d else d

/** Barras do km/L das últimas viagens (a mais nova à direita), na cor do nível de cada uma. */
@Composable
private fun BarChart(bars: List<TripRecord>, all: List<TripRecord>, avg: Double?, modifier: Modifier) {
    val c = JTheme.colors
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        BasicText("ÚLTIMAS VIAGENS · km/L", style = JancarType.appTag.copy(color = c.faint, fontSize = 12.sp))
        Row(Modifier.fillMaxWidth().height(56.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom) {
            bars.forEachIndexed { i, r ->
                val lv = TripVisual.level(r.kmPerLiter, avg)
                val col = if (lv == Efficiency.Normal) c.accent else effColor(lv)
                val last = i == bars.lastIndex
                Box(
                    Modifier.weight(1f).fillMaxHeight(TripVisual.barFraction(r.kmPerLiter, all).coerceAtLeast(0.06f))
                        .clip(RoundedCornerShape(3.dp)).background(col.copy(alpha = if (last) 1f else 0.55f)),
                )
            }
        }
    }
}

@Composable
private fun PeriodChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val c = JTheme.colors
    Box(
        Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(Dimens.RadiusButton))
            .background(if (selected) c.accent.copy(alpha = 0.25f) else c.surfaceHover)
            .focusRing().clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(label, style = JancarType.chip.copy(color = if (selected) c.fg else c.muted, letterSpacing = 1.sp))
    }
}

@Composable
private fun CardBox(highlight: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val c = JTheme.colors
    val shape = RoundedCornerShape(Dimens.RadiusCard)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.surface)
            .border(if (highlight) 1.5.dp else 1.dp, if (highlight) c.accent.copy(alpha = 0.7f) else c.surfaceBorder, shape)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) { content() }
}

@Composable
private fun ChipRow(items: List<String>, color: Color = JTheme.colors.muted) {
    val c = JTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach {
            BasicText(
                it, style = JancarType.appTag.copy(color = color, fontSize = 13.sp), maxLines = 1,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(c.surfaceHover).padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
}

/** A viagem de agora: tudo aberto, km/L grande e o "agora" ao lado. */
@Composable
private fun LiveCard(r: TripRecord, all: List<TripRecord>, avg: Double?, gasCents: Int?, ethCents: Int?, now: Long) {
    val c = JTheme.colors
    val lvl = TripVisual.level(r.kmPerLiter, avg)
    val cost = TripCost.reais(r.liters, r.ethanolLiters, gasCents, ethCents)?.let { TripCost.text(it) }
    CardBox(highlight = true) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(9.dp).clip(RoundedCornerShape(50)).background(Good))
            BasicText("VIAGEM ATUAL", style = JancarType.appTag.copy(color = c.accent))
            BasicText("${TripText.whenText(r, now)} · ${TripText.elapsed(r, now)}", style = JancarType.appTag.copy(color = c.muted))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.Bottom) {
            Stat("MÉDIA DA VIAGEM", kml(r.kmPerLiter), "km/L", effColor(lvl), modifier = Modifier.weight(1.1f))
            Stat("AGORA", kml(r.recentKmPerLiter), "km/L", c.accent, note = "últimos 5 min", modifier = Modifier.weight(1f))
            Stat("DISTÂNCIA", String.format(ptBr, "%.1f", r.km), "km", size = 28, modifier = Modifier.weight(1f))
            Stat("TEMPO", TripText.duration(r.movingS), size = 28, modifier = Modifier.weight(1f))
            if (cost != null) Stat("GASTO", cost, size = 28, modifier = Modifier.weight(1f))
        }
        BasicText(TripText.speeds(r), style = JancarType.body.copy(color = c.muted, fontSize = 15.sp))
        val chips = TripVisual.chips(r)
        if (chips.isNotEmpty()) ChipRow(chips)
        TripText.segments(r)?.let { BasicText(it, style = JancarType.body.copy(color = c.muted, fontSize = 15.sp)) }
    }
}

/** Viagem anterior: km e tempo à esquerda, km/L colorido com barra à direita; toque abre os detalhes. */
@Composable
private fun TripCard(
    r: TripRecord, all: List<TripRecord>, avg: Double?, others: List<TripRecord>, gasCents: Int?, ethCents: Int?, now: Long,
    previous: TripRecord? = null,
) {
    val c = JTheme.colors
    var open by rememberSaveable(r.startWallMs) { mutableStateOf(false) }
    val extra = listOfNotNull(TripText.segments(r))
    val hints = TripText.hints(r, others) + listOfNotNull(previous?.let { TripStats.deltaText(TripStats.compare(it, r)) })
    val chips = TripVisual.chips(r)
    val canOpen = extra.isNotEmpty() || hints.isNotEmpty() || chips.isNotEmpty()
    val lvl = TripVisual.level(r.kmPerLiter, avg)
    val col = if (lvl == Efficiency.Normal) c.accent else effColor(lvl)
    val cost = TripCost.reais(r.liters, r.ethanolLiters, gasCents, ethCents)?.let { TripCost.text(it) }
    val modifier = if (canOpen) Modifier.focusRing().clickable(role = Role.Button) { open = !open } else Modifier
    CardBox(highlight = false, modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                BasicText(TripText.whenText(r, now).uppercase(), style = JancarType.appTag.copy(color = c.faint, fontSize = 12.sp))
                BasicText(
                    listOfNotNull(String.format(ptBr, "%.1f km", r.km), TripText.duration(r.movingS), cost).joinToString("  ·  "),
                    style = JancarType.panelTitle.copy(color = c.fg, fontWeight = FontWeight.W500, fontSize = 20.sp),
                )
                BasicText(TripText.speeds(r), style = JancarType.body.copy(color = c.muted, fontSize = 14.sp))
            }
            Column(Modifier.width(230.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    BasicText(kml(r.kmPerLiter), style = JancarType.clockLarge.copy(color = col, fontSize = 34.sp, lineHeight = 36.sp, fontWeight = FontWeight.W500, letterSpacing = 0.sp, fontFeatureSettings = "tnum"))
                    Spacer(Modifier.width(4.dp))
                    BasicText("km/L", style = JancarType.tileLabel.copy(color = c.muted, fontSize = 15.sp), modifier = Modifier.padding(bottom = 4.dp))
                }
                Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)).background(c.surfaceHover)) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(TripVisual.barFraction(r.kmPerLiter, all)).clip(RoundedCornerShape(50)).background(col))
                }
            }
            if (canOpen) BasicText("›", style = JancarType.panelTitle.copy(color = c.faint, fontSize = 26.sp), modifier = Modifier.graphicsLayer { rotationZ = if (open) 90f else 0f })
        }
        if (open) {
            if (chips.isNotEmpty()) ChipRow(chips)
            extra.forEach { BasicText(it, style = JancarType.body.copy(color = c.muted, fontSize = 15.sp)) }
            if (hints.isNotEmpty()) BasicText(hints.joinToString(" · "), style = JancarType.body.copy(color = c.accent, fontSize = 15.sp))
        } else if (hints.isNotEmpty()) {
            BasicText(hints.first(), style = JancarType.appTag.copy(color = c.accent, fontSize = 13.sp))
        }
    }
}

private fun reaisWhole(v: Double) = "R$ " + String.format(ptBr, "%,.0f", v)

@Composable
private fun PillBtn(label: String, onClick: () -> Unit) {
    val c = JTheme.colors
    Box(
        Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(Dimens.RadiusButton)).background(c.surfaceHover)
            .focusRing().clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) { BasicText(label, style = JancarType.chip.copy(color = c.fg)) }
}

/** Meta de gasto do mês: gasto, projeção e custo por km; toque no cartão abre os botões −/+ da meta. */
@Composable
private fun BudgetCard(all: List<TripRecord>, gasCents: Int?, ethCents: Int?, goalCents: Int?, onGoal: (Int) -> Unit, now: Long) {
    val c = JTheme.colors
    var editing by rememberSaveable { mutableStateOf(false) }
    val st = TripBudget.status(all, now, gasCents, ethCents, goalCents)
    val col = when (st?.level) { BudgetLevel.Over -> Bad; BudgetLevel.Warn -> Warn; BudgetLevel.Ok -> Good; else -> c.accent }
    CardBox(highlight = false, modifier = if (st != null) Modifier.focusRing().clickable(role = Role.Button) { editing = !editing } else Modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicText("META DO MÊS", style = JancarType.appTag.copy(color = c.faint, fontSize = 12.sp))
            Spacer(Modifier.weight(1f))
            if (st != null) BasicText(if (st.daysLeft == 1) "resta 1 dia" else "restam ${st.daysLeft} dias", style = JancarType.appTag.copy(color = c.muted, fontSize = 13.sp))
        }
        if (st == null) {
            BasicText("Defina o preço do litro no Painel para acompanhar o gasto do mês.", style = JancarType.body.copy(color = c.muted, fontSize = 15.sp))
            return@CardBox
        }
        Row(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.Bottom) {
            Stat("GASTO NO MÊS", reaisWhole(st.spent), color = col, size = 30)
            if (st.goal != null) Stat("META", reaisWhole(st.goal), size = 30)
            if (st.goal != null) Stat("PROJEÇÃO", reaisWhole(st.projected), color = col, size = 30)
            st.costPerKm?.let { Stat("CUSTO POR KM", "R$ " + String.format(ptBr, "%.2f", it), size = 30) }
        }
        if (st.goal != null) {
            Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)).background(c.surfaceHover)) {
                Box(Modifier.fillMaxHeight().fillMaxWidth((st.spent / st.goal).toFloat().coerceIn(0.02f, 1f)).clip(RoundedCornerShape(50)).background(col))
            }
            BasicText(
                when (st.level) {
                    BudgetLevel.Over -> "Meta estourada em ${reaisWhole(st.spent - st.goal)}."
                    BudgetLevel.Warn -> "No ritmo atual o mês fecha ${reaisWhole(st.projected - st.goal)} acima da meta."
                    else -> "No ritmo atual o mês fecha dentro da meta."
                },
                style = JancarType.body.copy(color = col, fontSize = 15.sp),
            )
        } else {
            BasicText("Toque para definir uma meta de gasto do mês.", style = JancarType.body.copy(color = c.muted, fontSize = 15.sp))
        }
        if (editing) {
            Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                val cur = goalCents ?: 0
                PillBtn("−50") { onGoal(TripBudget.step(cur, -5000)) }
                PillBtn("−10") { onGoal(TripBudget.step(cur, -1000)) }
                BasicText(if (cur > 0) reaisWhole(cur / 100.0) else "sem meta", style = JancarType.panelTitle.copy(color = c.fg, fontSize = 20.sp), modifier = Modifier.padding(horizontal = 10.dp))
                PillBtn("+10") { onGoal(TripBudget.step(cur.coerceAtLeast(0), 1000)) }
                PillBtn("+50") { onGoal(TripBudget.step(cur.coerceAtLeast(0), 5000)) }
                if (cur > 0) PillBtn("desligar") { onGoal(0) }
            }
        }
    }
}

/** Dicas tiradas das viagens do próprio dono. Some se não há nenhuma. */
@Composable
private fun TipsCard(tips: List<String>) {
    val c = JTheme.colors
    if (tips.isEmpty()) return
    CardBox(highlight = false) {
        BasicText("COMO ECONOMIZAR", style = JancarType.appTag.copy(color = c.faint, fontSize = 12.sp))
        tips.forEach {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BasicText("•", style = JancarType.body.copy(color = c.accent, fontSize = 16.sp))
                BasicText(it, style = JancarType.body.copy(color = c.fg, fontSize = 16.sp))
            }
        }
    }
}
