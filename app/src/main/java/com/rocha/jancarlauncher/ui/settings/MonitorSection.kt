package com.rocha.jancarlauncher.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.rocha.jancarlauncher.JancarApp
import com.rocha.jancarlauncher.system.SysSample
import com.rocha.jancarlauncher.system.SystemMonitor
import com.rocha.jancarlauncher.ui.components.Sparkline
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
        val lag = if (maxLag >= 500) " Travadas medidas: o relógio chegou a atrasar $maxLag ms." else ""
        return if (causes.isEmpty()) "Nada fora do normal nos últimos ${h.size * 2 / 60 + 1} min.$lag"
        else "Suspeito: ${causes.joinToString(" + ")}.$lag"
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
        BasicText(MonitorVerdict.of(h), style = JancarType.body.copy(color = c.fg))
        if (s != null) {
            Metric("Temperatura", s.tempC?.let { "%.0f °C".format(it) + (s.tempZone?.let { z -> " ($z)" } ?: "") } ?: "— (a central não informa)",
                h.mapNotNull { it.tempC }, 20f..95f)
            Metric("RAM usada", "%.0f %%  ·  livre ${s.ramAvailMb} de ${s.ramTotalMb} MB".format(s.ramUsedPct),
                h.map { it.ramUsedPct }, 0f..100f)
            Metric("CPU", (s.cpuPct?.let { "%.0f %%".format(it) } ?: "— (bloqueada nesta central)") +
                (s.cpuMhz?.let { "  ·  $it MHz" } ?: "") + (s.load1?.let { "  ·  carga %.1f".format(it) } ?: ""),
                h.mapNotNull { it.cpuPct }, 0f..100f)
            Metric("Atraso do sistema", "${s.lagMs} ms (acima de 500 = travada)", h.map { it.lagMs.toFloat() }, 0f..2000f)
            BasicText(
                "Este app: ${s.appPssMb} MB de RAM · ${"%.0f".format(s.appCpuPct)} % de CPU  ·  Swap: ${s.swapUsedMb?.let { "$it MB" } ?: "—"}  ·  Armazenamento livre: ${s.storageFreeMb} MB",
                style = JancarType.body.copy(color = c.muted),
            )
        }
        BasicText("Mede a cada 2 s o tempo todo (últimos 10 min); alertas vão para Relatório de erros › Registro agora.", style = JancarType.body.copy(color = c.faint))
    }
}

@Composable
private fun Metric(label: String, value: String, history: List<Float>, range: ClosedFloatingPointRange<Float>) {
    val c = JTheme.colors
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BasicText(label, style = JancarType.chip.copy(color = c.muted))
            BasicText(value, style = JancarType.body.copy(color = c.fg))
        }
        if (history.size >= 2) Sparkline(history, c.accent, Modifier.fillMaxWidth().height(36.dp), range)
    }
}
