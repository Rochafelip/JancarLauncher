package com.rocha.jancarlauncher.obd

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Relatório de falhas em HTML de um arquivo só (para levar à oficina): última leitura explicada, apagamentos e leituras. */
object FaultReport {
    private val ptBr = Locale("pt", "BR")

    fun fileName(nowWallMs: Long): String = "falhas-" + SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date(nowWallMs)) + ".html"

    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    fun build(
        last: ScanResult?, history: List<ScanResult>, clears: List<ClearRecord>,
        describe: (String) -> DtcInfo, nowWallMs: Long, carName: String?,
    ): String {
        val day = SimpleDateFormat("dd/MM/yyyy HH:mm", ptBr)
        return buildString {
            append("<!DOCTYPE html><html lang=\"pt-BR\"><head><meta charset=\"utf-8\"><meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">")
            append("<title>Registro de falhas</title><style>")
            append("body{font-family:sans-serif;max-width:760px;margin:24px auto;padding:0 16px;color:#16181c}")
            append("h1{font-size:24px;margin:0}h2{font-size:16px;margin:24px 0 8px;color:#555}h3{font-size:16px;margin:16px 0 4px}.sub{color:#777;margin:2px 0 16px}")
            append(".tag{display:inline-block;background:#eee;border-radius:10px;padding:1px 8px;font-size:12px;margin-right:4px}.bad{background:#fbd5d5}.warn{background:#fde9c8}.good{background:#d6f1de}")
            append("table{border-collapse:collapse;width:100%}th,td{text-align:left;padding:6px 8px;border-bottom:1px solid #ddd}ul{margin:4px 0}")
            append("</style></head><body><h1>Registro de falhas</h1><p class=\"sub\">")
            if (!carName.isNullOrBlank()) append(esc(carName)).append(" · ")
            append("gerado em ").append(day.format(Date(nowWallMs))).append(" pelo JancarLauncher</p>")
            val log = FaultLog.timeline(emptyList(), clears, 50)
            if (last == null && history.isEmpty() && log.isEmpty()) {
                append("<p>Nenhum registro de falhas ainda.</p></body></html>")
                return@buildString
            }
            if (last != null) {
                append("<h2>Última leitura</h2><p><b>").append(esc(FaultLog.headline(last))).append("</b> · lida em ").append(day.format(Date(last.wallMs)))
                last.mil?.let { append(" · luz de injeção ").append(if (it.milOn) "ACESA" else "apagada") }
                append("</p>")
                last.error?.let { append("<p>Leitura interrompida: ").append(esc(it)).append("</p>") }
                val all = last.confirmed.map { it to "Confirmado" } + last.pending.map { it to "Pendente" } + last.permanent.orEmpty().map { it to "Permanente" }
                all.forEach { (code, kind) ->
                    val i = describe(code)
                    append("<h3>").append(esc(code)).append(" — ").append(esc(i.title)).append("</h3><p>")
                    val sevClass = when (i.severity) { Severity.Alta -> "bad"; Severity.Media -> "warn"; Severity.Baixa -> "" }
                    append("<span class=\"tag\">").append(kind).append("</span><span class=\"tag ").append(sevClass).append("\">gravidade ")
                    append(i.severity.name.lowercase().replace("media", "média")).append("</span>")
                    if (i.urgency == Urgency.EviteRodar) append("<span class=\"tag bad\">Evite rodar até verificar.</span>")
                    i.system?.let { append("<span class=\"tag\">").append(esc(it)).append("</span>") }
                    append("</p>")
                    if (i.causes.isNotEmpty()) {
                        append("<b>Possíveis causas</b><ul>"); i.causes.forEach { append("<li>").append(esc(it)).append("</li>") }; append("</ul>")
                    }
                    if (i.checks.isNotEmpty()) {
                        append("<b>O que conferir</b><ul>"); i.checks.forEach { append("<li>").append(esc(it)).append("</li>") }; append("</ul>")
                    }
                }
                if (all.isNotEmpty()) append("<p class=\"sub\">Um código indica a condição que a central detectou; não confirma que uma peça está com defeito.</p>")
            }
            if (log.isNotEmpty()) {
                append("<h2>Apagamentos</h2><table><tr><th>Quando</th><th>Resultado</th><th>Antes</th><th>Quadro congelado</th></tr>")
                log.filterIsInstance<FaultEntry.Clear>().forEach { e ->
                    val (label, tone) = FaultLog.clearOutcome(e.r.outcome)
                    val cls = when (tone) { Tone.Good -> "good"; Tone.Bad -> "bad"; Tone.Warn -> "warn"; Tone.Neutral -> "" }
                    append("<tr><td>").append(day.format(Date(e.wallMs))).append("</td><td><span class=\"tag ").append(cls).append("\">").append(esc(label)).append("</span></td><td>")
                    append(esc(FaultLog.scanLine(e.r.before))).append("</td><td>")
                    val ff = e.r.freeze
                    append(if (ff != null && ff.values.isNotEmpty()) esc(ff.values.entries.joinToString(" · ") { "${it.key} ${it.value}" }) else "—")
                    append("</td></tr>")
                }
                append("</table>")
            }
            if (history.isNotEmpty()) {
                append("<h2>Leituras</h2><table><tr><th>Quando</th><th>Resultado</th><th>Luz</th></tr>")
                history.take(20).forEach { r ->
                    append("<tr class=\"reading\"><td>").append(day.format(Date(r.wallMs))).append("</td><td>").append(esc(FaultLog.scanLine(r))).append("</td><td>")
                    append(if (r.mil?.milOn == true) "acesa" else "—").append("</td></tr>")
                }
                append("</table>")
            }
            append("</body></html>")
        }
    }
}
