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
    val answering = known.count { values[it.pid] != null }
    SensorsCard(live, connected)
    BasicText(
        when {
            !connected -> "Adaptador desconectado. Conecte na aba Conexão."
            known.isEmpty() -> "O carro não informou nenhum sensor com leitura numérica."
            else -> "$answering respondendo de ${known.size} que o carro informa. Toque num sensor para definir alertas."
        },
        style = JancarType.appTag.copy(color = c.muted, fontSize = 14.sp),
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        known.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach {
                    SensorCell(it, values[it.pid], rings[it.pid], limits[it.pid], { l -> onLimit(it.pid, l) }, Modifier.weight(1f))
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        if (other.isNotEmpty()) {
            BasicText(
                "Também informados, sem leitura numérica aqui: " + other.joinToString(", ") { "%02X".format(it) },
                style = JancarType.appTag.copy(color = c.faint, fontSize = 13.sp),
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

private val AlertRed = androidx.compose.ui.graphics.Color(0xFFEF4444)

@Composable
private fun SensorCell(
    info: PidInfo, value: Float?, ring: SampleRing?, limit: Limit?, onLimit: (Limit) -> Unit, modifier: Modifier,
) {
    val c = JTheme.colors
    var editing by rememberSaveable(info.pid) { mutableStateOf(false) }
    val alert = SensorAlertRule.check(value, limit?.min, limit?.max)
    val shape = RoundedCornerShape(Dimens.RadiusButton)
    Column(
        modifier.clip(shape).background(c.surface)
            .then(if (alert) Modifier.border(2.dp, AlertRed, shape) else Modifier)
            .focusRing().clickable(role = Role.Button) { editing = !editing }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(Modifier.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                BasicText(info.name, style = JancarType.body.copy(color = c.fg, fontSize = 17.sp), maxLines = 2)
                BasicText("PID %02X".format(info.pid), style = JancarType.appTag.copy(color = c.faint, fontSize = 12.sp))
            }
            Spacer(Modifier.width(10.dp))
            BasicText(
                info.format(value),
                style = JancarType.clockLarge.copy(
                    color = if (alert) AlertRed else if (value == null) c.faint else c.fg, fontSize = 30.sp, lineHeight = 32.sp,
                    fontWeight = FontWeight.W500, letterSpacing = 0.sp, fontFeatureSettings = "tnum",
                ),
            )
            if (info.unit.isNotEmpty()) {
                Spacer(Modifier.width(6.dp))
                BasicText(info.unit, style = JancarType.tileLabel.copy(color = c.muted))
            }
        }
        if (ring != null && ring.min != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Sparkline(ring.values(), c.accent, Modifier.weight(1f).height(22.dp))
                Spacer(Modifier.width(10.dp))
                BasicText(
                    "mín ${info.format(ring.min)} · máx ${info.format(ring.max)}",
                    style = JancarType.appTag.copy(color = c.muted, fontSize = 12.sp),
                )
            }
        }
        if (editing) {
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
