package com.rocha.jancarlauncher.ui.obd

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocha.jancarlauncher.obd.ClearGate
import com.rocha.jancarlauncher.obd.ClearRecord
import com.rocha.jancarlauncher.obd.ClearText
import com.rocha.jancarlauncher.obd.DtcCatalog
import com.rocha.jancarlauncher.obd.FaultEntry
import com.rocha.jancarlauncher.obd.FaultLog
import com.rocha.jancarlauncher.obd.ScanResult
import com.rocha.jancarlauncher.obd.Severity
import com.rocha.jancarlauncher.obd.Tone
import com.rocha.jancarlauncher.obd.Urgency
import com.rocha.jancarlauncher.ui.components.focusRing
import com.rocha.jancarlauncher.ui.theme.Dimens
import com.rocha.jancarlauncher.ui.theme.JTheme
import com.rocha.jancarlauncher.ui.theme.JancarType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val SevHigh = Color(0xFFEF4444)
private val SevMid = Color(0xFFF2A93B)
private val Ok = Color(0xFF22C55E)

@Composable
private fun tone(t: Tone): Color = when (t) {
    Tone.Good -> Ok
    Tone.Warn -> SevMid
    Tone.Bad -> SevHigh
    Tone.Neutral -> JTheme.colors.muted
}

/**
 * Aba Falhas: veredito da última leitura, ler e apagar lado a lado, cada código com gravidade e recorrência, e o
 * registro (leituras e apagamentos, com o quadro congelado guardado antes de apagar).
 */
@Composable
fun FaultsTab(
    canScan: Boolean,
    scanning: Boolean,
    result: ScanResult?,
    history: List<ScanResult>,
    catalog: DtcCatalog,
    onScan: () -> Unit,
    clearGate: ClearGate = ClearGate.Blocked(""),
    clearing: Boolean = false,
    clearMessage: String? = null,
    onClear: () -> Unit = {},
    clears: List<ClearRecord> = emptyList(),
    onExport: () -> Unit = {},
    exportMessage: String? = null,
) {
    val c = JTheme.colors
    var open by remember { mutableStateOf<String?>(null) }
    var confirming by remember { mutableStateOf(false) }
    val fmt = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }

    // Se o carro passa a andar (ou o adaptador cai) com a confirmação aberta, ela fecha sozinha.
    LaunchedEffect(clearGate is ClearGate.Blocked) { if (clearGate is ClearGate.Blocked) confirming = false }

    val hasCodes = result?.let { it.error == null && (it.confirmed.isNotEmpty() || it.pending.isNotEmpty() || it.mil?.milOn == true) } == true
    val verdictColor = when {
        result == null -> c.faint
        result.confirmed.isNotEmpty() -> SevHigh
        result.pending.isNotEmpty() || result.mil?.milOn == true -> SevMid
        result.error != null -> SevMid
        else -> Ok
    }

    Card {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(Modifier.size(18.dp).clip(CircleShape).background(verdictColor))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                BasicText(
                    if (scanning) "Lendo a central do motor…" else FaultLog.headline(result),
                    style = JancarType.h1.copy(color = c.fg, fontSize = 26.sp),
                )
                BasicText(
                    when {
                        scanning -> "Deixe a ignição ligada."
                        result == null -> if (canScan) "Deixe a ignição ligada; o motor pode estar ligado ou desligado." else "Disponível com o carro parado e o OBD conectado."
                        else -> (result.mil?.let { if (it.milOn) "Luz de injeção ACESA" else "Luz de injeção apagada" }?.plus(" · ") ?: "") +
                            "lida em ${fmt.format(Date(result.wallMs))}"
                    },
                    style = JancarType.body.copy(color = c.muted, fontSize = 15.sp),
                )
            }
            ActionButton("LER FALHAS", canScan && !scanning && !clearing) { onScan() }
            if (hasCodes) ActionButton("APAGAR CÓDIGOS", clearGate !is ClearGate.Blocked && !clearing && !scanning, danger = true) { confirming = true }
        }
        result?.takeIf { it.error == null || it.confirmed.isNotEmpty() || it.pending.isNotEmpty() }?.let { r ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Kpi("CONFIRMADAS", r.confirmed.size, if (r.confirmed.isNotEmpty()) SevHigh else c.fg, Modifier.weight(1f))
                Kpi("PENDENTES", r.pending.size, if (r.pending.isNotEmpty()) SevMid else c.fg, Modifier.weight(1f))
                Kpi("PERMANENTES", r.permanent?.size ?: 0, c.fg, Modifier.weight(1f))
            }
        }
        result?.error?.let { Small("Leitura interrompida: $it", color = SevHigh) }
        if (hasCodes && !confirming && !clearing) {
            (clearGate as? ClearGate.Blocked)?.text?.takeIf { it.isNotEmpty() }?.let { Small(it, color = SevMid) }
            (clearGate as? ClearGate.Warn)?.let { Small(it.text, color = SevMid) }
        }
        if (clearing) Small("Apagando e conferindo…")
        if (confirming && result != null) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(Dimens.RadiusButton)).background(SevHigh.copy(alpha = 0.12f))
                    .border(1.dp, SevHigh.copy(alpha = 0.5f), RoundedCornerShape(Dimens.RadiusButton)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BasicText(ClearText.confirmBody(result.confirmed.size, result.pending.size, result.permanent?.size ?: 0), style = JancarType.body.copy(color = c.fg, fontSize = 15.sp))
                BasicText("O modo de apagar limpa todos os códigos de uma vez; não dá para apagar só um.", style = JancarType.appTag.copy(color = c.muted, fontSize = 13.sp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ActionButton("CANCELAR", true) { confirming = false }
                    ActionButton("APAGAR", true, danger = true) { confirming = false; onClear() }
                }
            }
        }
        clearMessage?.let { m ->
            val good = m.startsWith("Códigos apagados")
            BasicText(
                m, style = JancarType.body.copy(color = if (good) Ok else SevMid, fontSize = 16.sp, fontWeight = FontWeight.W600),
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(Dimens.RadiusButton)).background((if (good) Ok else SevMid).copy(alpha = 0.12f)).padding(14.dp),
            )
        }
    }

    result?.let { r ->
        val all = r.confirmed.map { it to "CONFIRMADO" } + r.pending.map { it to "PENDENTE" } + r.permanent.orEmpty().map { it to "PERMANENTE" }
        if (all.isNotEmpty()) {
            BasicText("CÓDIGOS", style = JancarType.caption.copy(color = c.muted), modifier = Modifier.padding(top = 2.dp))
            all.forEach { (code, kind) ->
                val info = catalog.describe(code)
                val seen = FaultLog.seenCount(code, history)
                CodeCard(code, kind, info.title, info.severity, info.urgency, seen, history.size, open == code) { open = if (open == code) null else code }
                if (open == code) {
                    Column(Modifier.padding(start = 20.dp, bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (kind == "PENDENTE") Small("Pendente: a central notou a condição, mas ainda não confirmou. Pode sumir sozinho se não se repetir.")
                        info.system?.let { Small("Sistema: $it") }
                        info.urgency?.let { Small(if (it == Urgency.EviteRodar) "Evite rodar até verificar." else "Em geral dá para rodar, mas confira.", strong = true) }
                        Small("Possíveis causas", strong = true)
                        info.causes.forEach { Small("• $it") }
                        Small("O que conferir", strong = true)
                        info.checks.forEach { Small("• $it") }
                    }
                }
            }
            Small("Um código indica a condição que a central detectou; não confirma que uma peça está com defeito.")
        }
    }

    val timeline = FaultLog.timeline(history, clears)
    Card {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicText("REGISTRO DE FALHAS", style = JancarType.caption.copy(color = c.muted), modifier = Modifier.weight(1f))
            if (timeline.isNotEmpty() || result != null) ActionButton("EXPORTAR PARA O PENDRIVE", true) { onExport() }
        }
        exportMessage?.let { Small(it) }
        if (timeline.isEmpty()) Small("Sem registros ainda. Cada leitura e cada apagamento aparecem aqui.")
        var openLog by remember { mutableStateOf<Long?>(null) }
        timeline.forEach { e ->
            when (e) {
                is FaultEntry.Scan -> LogRow(
                    dot = if (e.r.confirmed.isNotEmpty() || e.r.pending.isNotEmpty()) SevMid else if (e.r.error != null) c.faint else Ok,
                    title = "Leitura · " + FaultLog.scanLine(e.r), tag = if (e.r.mil?.milOn == true) "luz acesa" else null, tagColor = SevMid,
                    time = fmt.format(Date(e.wallMs)), expandable = false, open = false, onClick = {},
                ) {}
                is FaultEntry.Clear -> {
                    val (label, t) = FaultLog.clearOutcome(e.r.outcome)
                    val n = e.r.before.confirmed.size + e.r.before.pending.size
                    LogRow(
                        dot = tone(t), title = "Apagou $n ${if (n == 1) "código" else "códigos"}", tag = label, tagColor = tone(t),
                        time = fmt.format(Date(e.wallMs)), expandable = true, open = openLog == e.wallMs,
                        onClick = { openLog = if (openLog == e.wallMs) null else e.wallMs },
                    ) {
                        Small("Antes: " + FaultLog.scanLine(e.r.before) + (e.r.profileName?.let { " · $it" } ?: ""))
                        val ff = e.r.freeze
                        if (ff != null && ff.values.isNotEmpty()) {
                            Small("Quadro congelado" + (ff.dtc?.let { " ($it)" } ?: "") + ": " + ff.values.entries.joinToString(" · ") { "${it.key} ${it.value}" }, strong = true)
                        } else Small("Sem quadro congelado: o carro não informou.")
                        Small("O relatório foi guardado antes de apagar.")
                    }
                }
            }
        }
    }
}

@Composable
private fun Card(content: @Composable ColumnScope.() -> Unit) {
    val c = JTheme.colors
    val shape = RoundedCornerShape(Dimens.RadiusCard)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(c.surface).border(1.dp, c.surfaceBorder, shape).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

@Composable
private fun Kpi(label: String, n: Int, color: Color, modifier: Modifier) {
    val c = JTheme.colors
    Column(modifier.clip(RoundedCornerShape(Dimens.RadiusButton)).background(c.surfaceHover).padding(horizontal = 14.dp, vertical = 8.dp)) {
        BasicText(label, style = JancarType.appTag.copy(color = c.faint, fontSize = 12.sp))
        BasicText(n.toString(), style = JancarType.clockLarge.copy(color = color, fontSize = 30.sp, lineHeight = 32.sp, fontWeight = FontWeight.W500, letterSpacing = 0.sp))
    }
}

@Composable
private fun CodeCard(
    code: String, kind: String, title: String, severity: Severity, urgency: Urgency?, seen: Int, readings: Int, open: Boolean, onClick: () -> Unit,
) {
    val c = JTheme.colors
    val tone = when (severity) { Severity.Alta -> SevHigh; Severity.Media -> SevMid; Severity.Baixa -> c.muted }
    val sev = when (severity) { Severity.Alta -> "GRAVIDADE ALTA"; Severity.Media -> "GRAVIDADE MÉDIA"; Severity.Baixa -> "GRAVIDADE BAIXA" }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 72.dp).clip(RoundedCornerShape(Dimens.RadiusCard)).background(c.surface)
            .border(1.dp, c.surfaceBorder, RoundedCornerShape(Dimens.RadiusCard))
            .focusRing().clickable(role = Role.Button, onClickLabel = "Ver explicação", onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(6.dp).fillMaxHeight().heightIn(min = 52.dp).clip(RoundedCornerShape(3.dp)).background(tone))
        Spacer(Modifier.width(14.dp))
        BasicText(code, style = JancarType.panelTitle.copy(color = c.fg, fontWeight = FontWeight.W600, fontSize = 22.sp))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            BasicText(title, style = JancarType.body.copy(color = c.fg, fontSize = 16.sp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip(kind, tone)
                Chip(sev, tone)
                if (urgency == Urgency.EviteRodar) Chip("EVITE RODAR", SevHigh)
                if (seen >= 2) Chip("VISTO EM $seen DE $readings LEITURAS", c.muted)
            }
        }
        Spacer(Modifier.width(10.dp))
        BasicText("›", style = JancarType.panelTitle.copy(color = c.faint, fontSize = 28.sp), modifier = Modifier.graphicsLayer { rotationZ = if (open) 90f else 0f })
    }
}

@Composable
private fun Chip(text: String, color: Color) {
    BasicText(
        text, style = JancarType.appTag.copy(color = color, fontSize = 11.sp), maxLines = 1,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(color.copy(alpha = 0.14f)).padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
private fun LogRow(
    dot: Color, title: String, tag: String?, tagColor: Color, time: String, expandable: Boolean, open: Boolean, onClick: () -> Unit,
    details: @Composable ColumnScope.() -> Unit,
) {
    val c = JTheme.colors
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(Dimens.RadiusButton)).background(c.surfaceHover)
            .then(if (expandable) Modifier.focusRing().clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(dot))
            BasicText(title, style = JancarType.body.copy(color = c.fg, fontSize = 16.sp), modifier = Modifier.weight(1f), maxLines = 1)
            if (tag != null) Chip(tag.uppercase(), tagColor)
            BasicText(time, style = JancarType.appTag.copy(color = c.faint, fontSize = 13.sp))
            if (expandable) BasicText("›", style = JancarType.panelTitle.copy(color = c.faint, fontSize = 24.sp), modifier = Modifier.graphicsLayer { rotationZ = if (open) 90f else 0f })
        }
        if (open) Column(Modifier.padding(start = 22.dp), verticalArrangement = Arrangement.spacedBy(4.dp), content = details)
    }
}

@Composable
private fun Small(text: String, strong: Boolean = false, color: Color? = null) {
    val c = JTheme.colors
    BasicText(
        text,
        style = JancarType.body.copy(
            color = color ?: if (strong) c.fg else c.muted, fontSize = 15.sp,
            fontWeight = if (strong) FontWeight.W600 else FontWeight.W400,
        ),
    )
}

@Composable
private fun ActionButton(label: String, enabled: Boolean, danger: Boolean = false, onClick: () -> Unit) {
    val c = JTheme.colors
    Box(
        Modifier
            .heightIn(min = 60.dp)
            .clip(RoundedCornerShape(Dimens.RadiusButton))
            .background(if (!enabled) c.surfaceHover else if (danger) SevHigh.copy(alpha = 0.35f) else c.accent.copy(alpha = 0.28f))
            .focusRing().clickable(enabled = enabled, role = Role.Button, onClickLabel = label, onClick = onClick)
            .padding(horizontal = 22.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(label, style = JancarType.chip.copy(color = if (enabled) c.fg else c.faint, letterSpacing = 1.sp))
    }
}
