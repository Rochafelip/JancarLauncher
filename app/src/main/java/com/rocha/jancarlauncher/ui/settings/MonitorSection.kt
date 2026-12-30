package com.rocha.jancarlauncher.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocha.jancarlauncher.JancarApp
import kotlinx.coroutines.launch
import com.rocha.jancarlauncher.system.SysSample
import com.rocha.jancarlauncher.system.SystemMonitor
import com.rocha.jancarlauncher.ui.theme.JTheme
import com.rocha.jancarlauncher.ui.theme.JancarType

/** Texto do diagnóstico: aponta a causa mais provável da trava com base nos últimos minutos. Regra pura. */
object MonitorVerdict {
    fun of(h: List<SysSample>): String {
        if (h.isEmpty()) return "Coletando… (uma leitura a cada 2 s)"
        val s = h.last()
        val maxTemp = h.mapNotNull { it.tempC }.maxOrNull()
        val minRam = h.minOf { it.ramAvailMb }
        val maxLag = h.maxOf { it.lagMs }
        val causes = buildList {
            if (maxTemp != null && maxTemp >= SystemMonitor.HOT_C) add("calor (${maxTemp.toInt()}°C)")
            if (minRam < SystemMonitor.LOW_MB || h.any { it.lowMemory }) add("pouca RAM livre (mín. $minRam MB)")
            if (h.any { (it.cpuPct ?: 0f) >= 90f }) add("CPU no máximo")
            if (s.storageFreeMb < 300) add("armazenamento quase cheio (${s.storageFreeMb} MB)")
        }
        val stalls = h.filter { it.lagMs >= 500 }
        val lag = if (maxLag >= 500) " Travadas medidas: ${stalls.size}, a maior de $maxLag ms" + (if (stalls.any { it.projection }) " (${stalls.count { it.projection }} com o Android Auto/CarPlay na frente)." else ".") else ""
        return if (causes.isEmpty()) "Nada fora do normal nos últimos ${h.size * 2 / 60 + 1} min.$lag"
        else "Suspeito: ${causes.joinToString(" + ")}.$lag"
    }

    /** Pior faixa entre as medidas atuais: pinta a bolinha do título. */
    fun level(h: List<SysSample>): MonitorLevel {
        val s = h.lastOrNull() ?: return MonitorLevel.None
        val all = listOf(MonitorLevel.temp(s.tempC), MonitorLevel.ram(s.ramUsedPct), MonitorLevel.cpu(s.cpuPct), MonitorLevel.lag(h.takeLast(15).maxOf { it.lagMs }.toFloat()))
        return all.filter { it != MonitorLevel.None }.maxByOrNull { it.ordinal.coerceAtMost(MonitorLevel.Bad.ordinal) } ?: MonitorLevel.Ok
    }
}

/** Ajustes › Sistema › Monitor da central (pedido do dono, 2026-12-25: entender porque a central trava no uso). */
@Composable
fun MonitorSection() {
    val app = LocalContext.current.applicationContext as JancarApp
    val c = JTheme.colors
    val h by app.systemMonitor.samples.collectAsState()
    val s = h.lastOrNull()
    SettingsCard("Monitor da central") {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Dot(levelColor(MonitorVerdict.level(h)))
            BasicText(
                when (MonitorVerdict.level(h)) { MonitorLevel.Bad -> "Crítico: "; MonitorLevel.Warn -> "Atenção: "; else -> "" } + MonitorVerdict.of(h),
                style = JancarType.body.copy(color = c.fg),
            )
        }
        if (s != null) {
            val lag15 = h.takeLast(15).maxOf { it.lagMs }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                RingGauge(s.tempC?.let { ((it - 20f) / 75f) }, MonitorLevel.temp(s.tempC), s.tempC?.let { "%.0f°".format(it) } ?: "—", "Temperatura")
                RingGauge(s.ramUsedPct / 100f, MonitorLevel.ram(s.ramUsedPct), "%.0f%%".format(s.ramUsedPct), "RAM")
                RingGauge(s.cpuPct?.let { it / 100f }, MonitorLevel.cpu(s.cpuPct), s.cpuPct?.let { "%.0f%%".format(it) } ?: "—", "CPU")
                RingGauge((lag15 / 2000f), MonitorLevel.lag(lag15.toFloat()), "${lag15}ms", "Atraso (30 s)")
            }
            Chart("RAM usada", "livre ${s.ramAvailMb} de ${s.ramTotalMb} MB", h.map { it.ramUsedPct }, 0f..100f, MonitorLevel.ram(s.ramUsedPct), threshold = 90f, unit = "%")
            RamCleanRow(app, s.ramAvailMb)
            if (h.any { it.tempC != null }) {
                Chart("Temperatura" + (s.tempZone?.let { " ($it)" } ?: ""), s.cpuMhz?.let { "CPU a $it MHz" } ?: "", h.mapNotNull { it.tempC }, 20f..95f, MonitorLevel.temp(s.tempC), threshold = SystemMonitor.HOT_C, unit = "°C")
            }
            if (h.any { it.cpuPct != null }) {
                Chart("CPU", s.load1?.let { "carga %.1f".format(it) } ?: "", h.mapNotNull { it.cpuPct }, 0f..100f, MonitorLevel.cpu(s.cpuPct), threshold = 90f, unit = "%")
            }
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ChartTitle("Atraso do sistema", "barra vermelha = travada (acima de 500 ms)")
                LagBars(h.map { it.lagMs.toFloat() }, 2000f, 300f, 500f, Modifier.fillMaxWidth().height(48.dp))
                TimeAxis(h.size)
            }
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ChartTitle("Para onde vai a memória", "total ${s.ramTotalMb} MB")
                MemoryBar(s.ramTotalMb, s.appPssMb, s.ramAvailMb, Modifier.fillMaxWidth().height(22.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    Legend(c.muted.copy(alpha = 0.55f), "sistema e outros apps ${s.ramTotalMb - s.ramAvailMb - s.appPssMb} MB")
                    Legend(c.accent, "este app ${s.appPssMb} MB")
                    Legend(levelColor(MonitorLevel.Ok).copy(alpha = 0.55f), "livre ${s.ramAvailMb} MB")
                }
            }
            SystemSensorsBlock()
            PhoneBlock(com.rocha.jancarlauncher.system.projectionLabel(app.autoOverlay.foregroundPackage))
            BasicText(
                "Este app: ${"%.0f".format(s.appCpuPct)} % de CPU  ·  Swap: ${s.swapUsedMb?.let { "$it MB" } ?: "—"}  ·  Armazenamento livre: ${s.storageFreeMb} MB",
                style = JancarType.body.copy(color = c.muted),
            )
        }
        com.rocha.jancarlauncher.ui.components.HelpNote(com.rocha.jancarlauncher.ui.components.Glossary.Monitor)
        BasicText("Mede a cada 2 s o tempo todo (últimos 10 min); alertas vão para Relatório de erros › Registro agora.", style = JancarType.body.copy(color = c.faint))
    }
}

@Composable
private fun Dot(color: Color) = androidx.compose.foundation.layout.Box(Modifier.size(14.dp).clip(CircleShape).background(color))

@Composable
private fun ChartTitle(title: String, detail: String) {
    val c = JTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        BasicText(title, style = JancarType.chip.copy(color = c.fg))
        if (detail.isNotEmpty()) BasicText(detail, style = JancarType.body.copy(color = c.muted, fontSize = 16.sp))
    }
}

@Composable
private fun TimeAxis(points: Int) {
    val c = JTheme.colors
    val span = (points * SystemMonitor.PERIOD_MS / 1000).toInt()
    val left = ago(points)
    Row(Modifier.fillMaxWidth()) {
        BasicText(left, style = JancarType.body.copy(color = c.faint, fontSize = 14.sp))
        androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
        BasicText("agora", style = JancarType.body.copy(color = c.faint, fontSize = 14.sp))
    }
}

@Composable
private fun Legend(color: Color, text: String) {
    val c = JTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Dot(color)
        BasicText(text, style = JancarType.body.copy(color = c.muted, fontSize = 14.sp))
    }
}

/** Gráfico de área com título, mínimo/média/máximo da janela e eixo de tempo. */
@Composable
private fun Chart(title: String, detail: String, values: List<Float>, range: ClosedFloatingPointRange<Float>, level: MonitorLevel, threshold: Float, unit: String) {
    val c = JTheme.colors
    var selected by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<Int?>(null) }
    val sel = selected?.takeIf { it in values.indices }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        ChartTitle(title, if (sel != null) "%s: %.0f %s".format(ChartPick.agoLabel(sel, values.size, SystemMonitor.PERIOD_MS), values[sel], unit) else detail)
        AreaChart(values, range, levelColor(level), Modifier.fillMaxWidth().height(64.dp), threshold, sel) { selected = it }
        Row(Modifier.fillMaxWidth()) {
            BasicText(ago(values.size), style = JancarType.body.copy(color = c.faint, fontSize = 14.sp))
            androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
            if (values.isNotEmpty()) BasicText(
                "mín %.0f  ·  média %.0f  ·  máx %.0f %s  ·  alerta em %.0f".format(values.min(), values.average(), values.max(), unit, threshold),
                style = JancarType.body.copy(color = c.muted, fontSize = 14.sp),
            )
        }
    }
}

private fun ago(points: Int): String {
    val span = (points * SystemMonitor.PERIOD_MS / 1000).toInt()
    return if (span >= 90) "há ${span / 60} min" else "há $span s"
}

/** Celular ligado à central: Bluetooth (nome), cabo USB e se o Android Auto/CarPlay está na frente. */
@Composable
private fun PhoneBlock(projection: String?) {
    val c = JTheme.colors
    val ctx = LocalContext.current
    val phones by androidx.compose.runtime.produceState(emptyList<String>(), ctx) {
        while (true) {
            com.rocha.jancarlauncher.system.readConnectedPhones(ctx) { value = it }
            kotlinx.coroutines.delay(5_000)
        }
    }
    val usb = com.rocha.jancarlauncher.launch.usbPhoneAttached(ctx)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ChartTitle("Celular ligado à central", "")
        Legend(if (phones.isNotEmpty()) levelColor(MonitorLevel.Ok) else c.faint,
            if (phones.isNotEmpty()) "Bluetooth: ${phones.joinToString()}" else "Bluetooth: nenhum celular conectado")
        Legend(if (usb) levelColor(MonitorLevel.Ok) else c.faint, if (usb) "Cabo USB: aparelho ligado" else "Cabo USB: nada ligado")
        Legend(if (projection != null) c.accent else c.faint, if (projection != null) "$projection na frente agora" else "Android Auto/CarPlay: não está na frente")
        BasicText("O Android só informa o nome do celular; bateria e sinal dele não chegam à central.", style = JancarType.body.copy(color = c.faint, fontSize = 14.sp))
    }
}

/** Botão "Limpar RAM": encerra apps em segundo plano (só os instalados, ver [com.rocha.jancarlauncher.system.RamCleaner]). */
@Composable
private fun RamCleanRow(app: JancarApp, availMb: Int) {
    val c = JTheme.colors
    val ctx = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var busy by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var result by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<com.rocha.jancarlauncher.system.CleanResult?>(null) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        com.rocha.jancarlauncher.ui.settings.SettingsButton(
            if (busy) "Limpando…" else "Limpar RAM", enabled = !busy, accent = true,
            onClick = {
                busy = true
                scope.launch {
                    result = com.rocha.jancarlauncher.system.RamCleaner.clean(ctx, app.autoOverlay.foregroundPackage)
                    busy = false
                }
            },
        )
        BasicText(
            result?.let { if (it.apps == 0) "Nada para encerrar em segundo plano." else "${it.apps} apps encerrados · ${it.freedMb} MB liberados" }
                ?: "Encerra apps em segundo plano. Música, Rádio, Android Auto e o app da frente não são tocados.",
            style = JancarType.body.copy(color = c.muted),
            modifier = Modifier.weight(1f),
        )
    }
}

/** Diagnóstico: o que o aparelho realmente expõe (zonas térmicas, núcleos da CPU, sensores do Android). */
@Composable
private fun SystemSensorsBlock() {
    val ctx = LocalContext.current
    val c = JTheme.colors
    var snap by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<com.rocha.jancarlauncher.system.SensorsSnapshot?>(null) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        while (true) {
            snap = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { com.rocha.jancarlauncher.system.SystemSensors.read(ctx) }
            kotlinx.coroutines.delay(2_000)
        }
    }
    val s = snap ?: return
    @Composable fun line(name: String, value: String, color: Color = c.fg) = Row(Modifier.fillMaxWidth()) {
        BasicText(name, style = JancarType.body.copy(color = c.muted), modifier = Modifier.weight(1f))
        BasicText(value, style = JancarType.body.copy(color = color))
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        BasicText("Sensores do sistema", style = JancarType.panelTitle.copy(color = c.fg))
        BasicText("Tudo o que este aparelho deixa o app ler (atualiza a cada 2 s).", style = JancarType.body.copy(color = c.faint))
        Spacer(Modifier.height(4.dp))
        BasicText("Temperatura (${s.zones.size} zonas)", style = JancarType.body.copy(color = c.fg, fontSize = 16.sp))
        if (s.zones.isEmpty()) line("Nenhuma zona térmica legível", "—")
        s.zones.forEach { (n, t) -> line(n, "%.1f °C".format(t), levelColor(MonitorLevel.temp(t))) }
        Spacer(Modifier.height(6.dp))
        BasicText(
            "CPU: " + (s.cpuPct?.let { "%.0f %% de uso".format(it) } ?: if (s.procStatReadable) "medindo…" else "uso bloqueado pelo Android; abaixo, frequência de cada núcleo"),
            style = JancarType.body.copy(color = c.fg, fontSize = 16.sp),
        )
        s.cores.forEach { k ->
            line(
                "Núcleo ${k.index}",
                if (!k.online) "desligado" else listOfNotNull(k.curMhz?.let { "$it MHz" }, k.freqPct?.let { "$it % da máx." }).joinToString(" · ").ifEmpty { "—" },
            )
        }
        Spacer(Modifier.height(6.dp))
        BasicText("Sensores do Android (${s.androidSensors.size})", style = JancarType.body.copy(color = c.fg, fontSize = 16.sp))
        BasicText(if (s.androidSensors.isEmpty()) "Nenhum (a central não tem acelerômetro, luz etc.)" else s.androidSensors.joinToString(" · "), style = JancarType.body.copy(color = c.muted))
    }
}
