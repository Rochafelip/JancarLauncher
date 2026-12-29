package com.rocha.jancarlauncher.ui.obdclient

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocha.jancarlauncher.JancarApp
import com.rocha.jancarlauncher.obd.ObdClient
import com.rocha.jancarlauncher.obd.PidCatalog
import com.rocha.jancarlauncher.obd.PidInfo
import com.rocha.jancarlauncher.ui.components.JIconButton
import com.rocha.jancarlauncher.ui.components.OnPhotoSurfaces
import com.rocha.jancarlauncher.ui.components.PhotoBackdrop
import com.rocha.jancarlauncher.ui.icons.JIcons
import com.rocha.jancarlauncher.ui.theme.Dimens
import com.rocha.jancarlauncher.ui.theme.JTheme
import com.rocha.jancarlauncher.ui.theme.JancarType
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.semantics.Role
import com.rocha.jancarlauncher.obd.Limit
import com.rocha.jancarlauncher.obd.SampleRing
import com.rocha.jancarlauncher.obd.SensorAlertRule
import com.rocha.jancarlauncher.obd.SensorLimits
import com.rocha.jancarlauncher.ui.components.Sparkline
import com.rocha.jancarlauncher.ui.components.focusRing
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.graphics.Color
import com.rocha.jancarlauncher.obd.Mark
import com.rocha.jancarlauncher.obd.SensorChecklist
import com.rocha.jancarlauncher.obd.SensorDisplay
import com.rocha.jancarlauncher.obd.SensorFilter
import com.rocha.jancarlauncher.obd.SensorGroup
import com.rocha.jancarlauncher.obd.SensorGroups
import com.rocha.jancarlauncher.obd.SensorSummary
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/**
 * Aba Sensores da tela OBD (pedido do dono, 2026-12-05: "traga todos os sensores que consegue ler"): o que o app usa
 * (✓/✗) e todos os PIDs padrão do modo 01 que o carro disse suportar e que a norma permite mostrar em número
 * ([PidCatalog]), lidos um de cada vez pela porta do [ObdClient] (o Painel continua atualizando entre uma leitura e
 * outra). A leitura só roda enquanto a aba está aberta. Só leitura. Cada sensor guarda mínimo/máximo da sessão e um
 * mini-gráfico ([SampleRing]); tocar num sensor abre os limites de alerta dele (guardados em `SettingsStore.sensorLimits`).
 */
@Composable
fun ObdSensorsTab() {
    val app = LocalContext.current.applicationContext as JancarApp
    val live by app.obd.live.collectAsState()
    val connected = live.status == ObdClient.Status.Connected || live.status == ObdClient.Status.NoFuelData
    val (known, other) = remember(live.supported) { PidCatalog.split(live.supported) }
    val values = remember { mutableStateMapOf<Int, Float?>() }
    val rings = remember { mutableMapOf<Int, SampleRing>() }
    val limitsText by app.settings.sensorLimits.collectAsState(initial = "")
    val limits = remember(limitsText) { SensorLimits.decode(limitsText) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(known, connected) {
        if (!connected) return@LaunchedEffect
        while (isActive) {
            for (p in known) {
                val v = app.obd.readPid(p)
                v?.let { rings.getOrPut(p.pid) { SampleRing() }.add(it) }
                values[p.pid] = v
            }
            delay(200)
        }
    }
    ObdSensorsBody(
        live, connected, known, other, values, rings, limits,
        onLimit = { pid, l ->
            scope.launch { app.settings.setSensorLimits(SensorLimits.encode(limits + (pid to l))) }
        },
    )
}

/** O desenho da aba, sem dependência do app. */
@Composable
fun ObdSensorsBody(
    live: ObdClient.Live,
    connected: Boolean,
    known: List<PidInfo>,
    other: List<Int>,
    values: Map<Int, Float?>,
    rings: Map<Int, SampleRing> = emptyMap(),
    limits: Map<Int, Limit> = emptyMap(),
    onLimit: (Int, Limit) -> Unit = { _, _ -> },
) {
    val c = JTheme.colors
    val plan = remember(known) { SensorGroups.plan(known) }
    val alerts = SensorSummary.alertPids(values, limits)
    val available = remember(known) { known.map { SensorGroups.groupOf(it.pid) }.toSet() }
    var rawFilter by remember { mutableStateOf<SensorFilter>(SensorFilter.All) }
    val filter = rawFilter.valid(available, alerts.size)
    var editing by rememberSaveable { mutableStateOf<Int?>(null) }

    com.rocha.jancarlauncher.ui.components.HelpNote(com.rocha.jancarlauncher.ui.components.Glossary.Obd)
    val line = SensorSummary.statusLine(connected, known.size, alerts.size)
    Row(verticalAlignment = Alignment.CenterVertically) {
        val parts = line.split(" · ")
        parts.forEachIndexed { i, p ->
            if (i > 0) BasicText("  ·  ", style = JancarType.body.copy(color = c.faint, fontSize = 16.sp))
            val red = alerts.isNotEmpty() && p.endsWith("em alerta")
            BasicText(p, style = JancarType.body.copy(color = if (red) AlertRed else c.fg, fontSize = 16.sp, fontWeight = if (red) FontWeight.W600 else FontWeight.W400))
        }
    }
    ChecklistLine(live, connected)
    if (!connected) {
        BasicText("Conecte o adaptador na aba Conexão.", style = JancarType.appTag.copy(color = c.muted, fontSize = 14.sp))
        return
    }
    if (known.isEmpty()) {
        BasicText("O carro não informou nenhum sensor com leitura numérica.", style = JancarType.appTag.copy(color = c.muted, fontSize = 14.sp))
        return
    }

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val cols = SensorDisplay.columns(maxWidth.value)
        val keyCols = SensorDisplay.keyColumns(maxWidth.value)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FilterRow(filter, alerts.size, SensorGroup.values().filter { it in available }) { rawFilter = it }
            when (filter) {
                SensorFilter.All -> {
                    if (plan.keys.isNotEmpty()) {
                        SensorGrid(plan.keys, keyCols, values, rings, limits, alerts, editing, { editing = if (editing == it) null else it }, onLimit, big = true)
                    }
                    val flagged = plan.groups.values.flatten().filter { it.pid in alerts }
                    if (flagged.isNotEmpty()) {
                        Section("Em alerta", AlertRed)
                        SensorGrid(flagged, cols, values, rings, limits, alerts, editing, { editing = if (editing == it) null else it }, onLimit)
                    }
                    plan.groups.forEach { (g, items) ->
                        val rest = items.filter { it.pid !in alerts }
                        if (rest.isNotEmpty()) {
                            Section(g.title)
                            SensorGrid(rest, cols, values, rings, limits, alerts, editing, { editing = if (editing == it) null else it }, onLimit)
                        }
                    }
                }
                SensorFilter.Alerts -> SensorGrid(known.filter { it.pid in alerts }, cols, values, rings, limits, alerts, editing, { editing = if (editing == it) null else it }, onLimit)
                is SensorFilter.Group -> SensorGrid(
                    known.filter { SensorGroups.groupOf(it.pid) == filter.g }, cols, values, rings, limits, alerts, editing,
                    { editing = if (editing == it) null else it }, onLimit,
                )
            }
            if (other.isNotEmpty() && filter == SensorFilter.All) {
                BasicText(
                    "Também informados, sem leitura numérica aqui: " + other.joinToString(", ") { "%02X".format(it) },
                    style = JancarType.appTag.copy(color = c.faint, fontSize = 14.sp),
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}

private val AlertRed = Color(0xFFEF4444)
private val OkGreen = Color(0xFF22C55E)

/** Linha de selos do checklist "o que o app usa"; toque abre a lista completa. Abre sozinha se algo falta. */
@Composable
private fun ChecklistLine(live: ObdClient.Live, connected: Boolean) {
    val c = JTheme.colors
    val rows = remember(live.supported, connected, live.batteryV) { SensorChecklist.rows(live.supported, connected, live.batteryV) }
    val auto = SensorSummary.checklistExpanded(rows.map { it.mark })
    var open by rememberSaveable(auto) { mutableStateOf(auto) }
    val shape = RoundedCornerShape(Dimens.RadiusButton)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(c.surface).focusRing().clickable(role = Role.Button) { open = !open }
            .horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText("O que o app usa", style = JancarType.appTag.copy(color = c.faint, fontSize = 14.sp))
        rows.forEach { r ->
            val (sym, col) = when (r.mark) { Mark.Yes -> "✓" to OkGreen; Mark.No -> "✗" to AlertRed; Mark.Unknown -> "—" to c.faint }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                BasicText(r.label, style = JancarType.body.copy(color = c.fg, fontSize = 14.sp), maxLines = 1)
                BasicText(sym, style = JancarType.body.copy(color = col, fontSize = 14.sp))
            }
        }
        BasicText(if (open) "ocultar" else "detalhes", style = JancarType.appTag.copy(color = c.accent, fontSize = 14.sp))
    }
    if (open) SensorsCard(live, connected)
}

@Composable
private fun FilterRow(current: SensorFilter, alerts: Int, groups: List<SensorGroup>, onPick: (SensorFilter) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterPill("Todos", current == SensorFilter.All, null) { onPick(SensorFilter.All) }
        if (alerts > 0) FilterPill("Alertas ($alerts)", current == SensorFilter.Alerts, AlertRed) { onPick(SensorFilter.Alerts) }
        groups.forEach { g -> FilterPill(g.title, (current as? SensorFilter.Group)?.g == g, null) { onPick(SensorFilter.Group(g)) } }
    }
}

@Composable
private fun FilterPill(label: String, selected: Boolean, tint: Color?, onClick: () -> Unit) {
    val c = JTheme.colors
    val shape = RoundedCornerShape(Dimens.RadiusButton)
    BasicText(
        label,
        style = JancarType.chip.copy(color = tint ?: if (selected) c.fg else c.muted, fontSize = 15.sp, fontWeight = if (selected) FontWeight.W600 else FontWeight.W500),
        modifier = Modifier.heightIn(min = 44.dp).clip(shape)
            .background(if (selected) c.surfaceHover else c.surface)
            .then(if (selected) Modifier.border(1.5.dp, tint ?: c.accent, shape) else Modifier)
            .focusRing().clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 11.dp),
    )
}

@Composable
private fun Section(title: String, color: Color? = null) {
    val c = JTheme.colors
    BasicText(title.uppercase(), style = JancarType.appTag.copy(color = color ?: c.faint, fontSize = 14.sp), modifier = Modifier.padding(top = 4.dp))
}

/**
 * Grade de [columns] colunas. A fileira da célula em edição vira: ela sozinha, em largura total, e as vizinhas numa
 * fileira normal logo abaixo — as outras fileiras não mudam de altura.
 */
@Composable
private fun SensorGrid(
    items: List<PidInfo>, columns: Int, values: Map<Int, Float?>, rings: Map<Int, SampleRing>, limits: Map<Int, Limit>,
    alerts: Set<Int>, editing: Int?, onToggle: (Int) -> Unit, onLimit: (Int, Limit) -> Unit, big: Boolean = false,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.chunked(columns).forEach { row ->
            val edited = row.firstOrNull { it.pid == editing }
            val groups = if (edited == null) listOf(row) else listOf(listOf(edited), row - edited)
            groups.filter { it.isNotEmpty() }.forEach { g ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    g.forEach {
                        SensorCell(
                            it, values[it.pid], rings[it.pid], limits[it.pid], it.pid in alerts, it.pid == editing, big,
                            { onToggle(it.pid) }, { l -> onLimit(it.pid, l) }, Modifier.weight(1f),
                        )
                    }
                    if (edited == null) repeat(columns - g.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun SensorCell(
    info: PidInfo, value: Float?, ring: SampleRing?, limit: Limit?, alert: Boolean, editing: Boolean, big: Boolean,
    onToggle: () -> Unit, onLimit: (Limit) -> Unit, modifier: Modifier,
) {
    val c = JTheme.colors
    val shape = RoundedCornerShape(Dimens.RadiusButton)
    val samples = ring?.values().orEmpty()
    val graph = SensorDisplay.hasGraph(info.pid) && samples.size >= 2
    val range = if (graph) SensorDisplay.range(samples, info.unit) else null
    Column(
        modifier.clip(shape).background(c.surface)
            .then(if (alert) Modifier.border(2.dp, AlertRed, shape) else Modifier)
            .focusRing().clickable(role = Role.Button, onClick = onToggle)
            .padding(horizontal = 16.dp, vertical = if (big) 10.dp else 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (big) {
            BasicText(SensorDisplay.shortName(info), style = JancarType.body.copy(color = c.muted, fontSize = 15.sp), maxLines = 1)
            Row(verticalAlignment = Alignment.Bottom) {
                BasicText(
                    info.format(value),
                    style = JancarType.clockLarge.copy(
                        color = if (alert) AlertRed else if (value == null) c.faint else c.fg, fontSize = 40.sp, lineHeight = 42.sp,
                        fontWeight = FontWeight.W500, letterSpacing = 0.sp, fontFeatureSettings = "tnum",
                    ),
                )
                if (info.unit.isNotEmpty()) {
                    Spacer(Modifier.width(6.dp))
                    BasicText(info.unit, style = JancarType.tileLabel.copy(color = c.muted), modifier = Modifier.padding(bottom = 5.dp))
                }
                if (range != null) {
                    Spacer(Modifier.width(12.dp))
                    Sparkline(samples, c.accent, Modifier.weight(1f).height(30.dp).padding(bottom = 4.dp), range)
                }
            }
        } else {
            Row(Modifier.heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicText(SensorDisplay.shortName(info), style = JancarType.body.copy(color = c.fg, fontSize = 16.sp), maxLines = 1, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                BasicText(
                    info.format(value),
                    style = JancarType.clockLarge.copy(
                        color = if (alert) AlertRed else if (value == null) c.faint else c.fg, fontSize = 28.sp, lineHeight = 30.sp,
                        fontWeight = FontWeight.W500, letterSpacing = 0.sp, fontFeatureSettings = "tnum",
                    ),
                )
                if (info.unit.isNotEmpty()) {
                    Spacer(Modifier.width(5.dp))
                    BasicText(info.unit, style = JancarType.tileLabel.copy(color = c.muted, fontSize = 16.sp))
                }
            }
        }
        if (range != null && !big) Sparkline(samples, c.accent, Modifier.fillMaxWidth().height(20.dp), range)
        if (!big && ring != null && SensorDisplay.showMinMax(ring.min, ring.max, info.unit) && graph) {
            BasicText("mín ${info.format(ring.min)} · máx ${info.format(ring.max)}", style = JancarType.appTag.copy(color = c.muted, fontSize = 14.sp))
        }
        if (editing) {
            BasicText("PID %02X · %s".format(info.pid, info.name), style = JancarType.appTag.copy(color = c.faint, fontSize = 14.sp))
            val step = if (info.unit == "V" || info.unit == "g/s") 0.5f else 1f
            val base = value ?: 0f
            LimitRow("Alerta abaixo de", limit?.min, step, base) { onLimit(Limit(it, limit?.max)) }
            LimitRow("Alerta acima de", limit?.max, step, base) { onLimit(Limit(limit?.min, it)) }
        }
    }
}

/** Define um limite com − / +, sem teclado (a central não tem). `null` = sem limite; começa no valor atual. */
@Composable
private fun LimitRow(label: String, current: Float?, step: Float, start: Float, onChange: (Float?) -> Unit) {
    val c = JTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BasicText("$label: ${current?.let { "%.1f".format(it) } ?: "—"}", style = JancarType.body.copy(color = c.muted, fontSize = 14.sp), modifier = Modifier.weight(1f))
        listOf("−" to -step, "+" to step).forEach { (sign, d) ->
            BasicText(
                sign,
                style = JancarType.chip.copy(color = c.fg),
                modifier = Modifier.heightIn(min = 44.dp).widthIn(min = 56.dp).clip(RoundedCornerShape(Dimens.RadiusButton))
                    .background(c.surfaceHover).focusRing().clickable(role = Role.Button) { onChange((current ?: start) + d) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
        BasicText(
            "limpar",
            style = JancarType.appTag.copy(color = c.accent),
            modifier = Modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(Dimens.RadiusButton)).focusRing()
                .clickable(role = Role.Button) { onChange(null) }.padding(horizontal = 10.dp, vertical = 12.dp),
        )
    }
}
