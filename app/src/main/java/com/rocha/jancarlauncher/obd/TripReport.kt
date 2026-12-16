package com.rocha.jancarlauncher.obd

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/** Relatório do mês em HTML de um arquivo só (abre em qualquer navegador/celular/PC). Regra pura. */
object TripReport {
    private val ptBr = Locale("pt", "BR")

    fun fileName(nowWallMs: Long): String =
        "relatorio-" + SimpleDateFormat("yyyy-MM", Locale.US).format(Date(nowWallMs)) + ".html"

    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
    private fun km(v: Double) = String.format(ptBr, "%.1f km", v)
    private fun kml(v: Double?) = v?.let { String.format(ptBr, "%.1f km/L", it.coerceAtMost(99.9)) } ?: "—"
    private fun reais(v: Double) = "R$ " + String.format(ptBr, "%,.2f", v)

    fun build(records: List<TripRecord>, nowWallMs: Long, gasCents: Int?, ethCents: Int?, goalCents: Int?, carName: String?): String {
        val month = TripBudget.monthRecords(records, nowWallMs).sortedBy { it.startWallMs }
        val monthName = SimpleDateFormat("MMMM 'de' yyyy", ptBr).format(Date(nowWallMs))
        val day = SimpleDateFormat("dd/MM HH:mm", ptBr)
        val sum = TripSummary.of(month, TripPeriod.Tudo, nowWallMs)
        val spent = TripBudget.spent(month, nowWallMs, gasCents, ethCents)
        val status = TripBudget.status(month, nowWallMs, gasCents, ethCents, goalCents)
        val withKml = month.filter { it.kmPerLiter != null }
        return buildString {
            append("<!DOCTYPE html><html lang=\"pt-BR\"><head><meta charset=\"utf-8\"><meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">")
            append("<title>Viagens — ").append(esc(monthName)).append("</title><style>")
            append("body{font-family:sans-serif;max-width:760px;margin:24px auto;padding:0 16px;color:#16181c}")
            append("h1{font-size:24px;margin:0}h2{font-size:16px;margin:24px 0 8px;color:#555}.sub{color:#777;margin:2px 0 16px}")
            append(".kpi{display:flex;flex-wrap:wrap;gap:12px}.kpi div{background:#f1f2f4;border-radius:10px;padding:10px 14px;min-width:130px}")
            append(".kpi b{display:block;font-size:20px}.kpi span{font-size:12px;color:#777}")
            append("table{border-collapse:collapse;width:100%}th,td{text-align:right;padding:6px 8px;border-bottom:1px solid #ddd}th:first-child,td:first-child{text-align:left}")
            append("</style></head><body>")
            append("<h1>Relatório de viagens — ").append(esc(monthName)).append("</h1>")
            append("<p class=\"sub\">").append(if (carName.isNullOrBlank()) "" else esc(carName) + " · ").append("gerado pelo JancarLauncher</p>")
            if (month.isEmpty()) {
                append("<p>Nenhuma viagem neste mês.</p></body></html>")
                return@buildString
            }
            append("<div class=\"kpi\">")
            fun kpi(label: String, value: String) { append("<div><b>").append(esc(value)).append("</b><span>").append(esc(label)).append("</span></div>") }
            kpi("Viagens", month.size.toString())
            kpi("Distância", km(sum.km))
            kpi("Tempo", TripText.duration(sum.driveS))
            kpi("Média", kml(sum.kmPerLiter))
            kpi("Combustível", String.format(ptBr, "%.1f L", sum.liters))
            if (spent != null) kpi("Gasto", reais(spent))
            status?.costPerKm?.let { kpi("Custo por km", "R$ " + String.format(ptBr, "%.2f", it)) }
            append("</div>")
            if (spent == null) append("<p class=\"sub\">Defina o preço do litro no Painel para ver o gasto em R$.</p>")
            if (withKml.size >= 2) {
                val best = withKml.maxByOrNull { it.kmPerLiter!! }!!
                val worst = withKml.minByOrNull { it.kmPerLiter!! }!!
                append("<h2>Destaques</h2><p>Melhor viagem: ").append(day.format(Date(best.startWallMs))).append(" — ").append(kml(best.kmPerLiter))
                append("<br>Pior viagem: ").append(day.format(Date(worst.startWallMs))).append(" — ").append(kml(worst.kmPerLiter)).append("</p>")
            }
            if (status != null && status.goal != null) {
                append("<h2>Meta do mês</h2><p>Meta ").append(reais(status.goal)).append(" · gasto ").append(reais(status.spent))
                append(" · projeção até o fim do mês ").append(reais(status.projected)).append(" — ")
                append(when (status.level) {
                    BudgetLevel.Over -> "meta estourada em " + reais(status.spent - status.goal)
                    BudgetLevel.Warn -> "no ritmo atual passa da meta em " + reais(status.projected - status.goal)
                    else -> "dentro da meta"
                }).append(".</p>")
            }
            val tips = TripTips.tips(month, spent)
            if (tips.isNotEmpty()) {
                append("<h2>Como economizar</h2><ul>")
                tips.forEach { append("<li>").append(esc(it)).append("</li>") }
                append("</ul>")
            }
            append("<h2>Viagens</h2><table><tr><th>Início</th><th>Distância</th><th>Tempo</th><th>km/L</th><th>Vel. máx.</th><th>Custo</th></tr>")
            month.forEach { r ->
                val cost = TripCost.reais(r.liters, r.ethanolLiters, gasCents, ethCents)?.let { reais(it) } ?: "—"
                append("<tr class=\"trip\"><td>").append(day.format(Date(r.startWallMs))).append("</td><td>").append(km(r.km)).append("</td><td>")
                append(TripText.duration(r.movingS)).append("</td><td>").append(kml(r.kmPerLiter)).append("</td><td>")
                append(r.maxKmh.roundToInt()).append(" km/h</td><td>").append(cost).append("</td></tr>")
            }
            append("</table></body></html>")
        }
    }
}
