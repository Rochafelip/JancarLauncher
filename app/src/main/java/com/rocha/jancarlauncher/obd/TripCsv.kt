package com.rocha.jancarlauncher.obd

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/** Viagens em CSV para planilha brasileira: separador `;`, decimais com vírgula, uma linha por viagem. */
object TripCsv {
    private val ptBr = Locale("pt", "BR")
    const val HEADER = "inicio;fim;km;litros;km_por_litro;vel_max;vel_media;parado_s;custo"

    fun build(records: List<TripRecord>, gasCents: Int?, ethCents: Int?): String = buildString {
        val fmt = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US)
        append(HEADER).append('\n')
        records.forEach { r ->
            val cost = TripCost.reais(r.liters, r.ethanolLiters, gasCents, ethCents)?.let { String.format(ptBr, "%.2f", it) }.orEmpty()
            listOf(
                fmt.format(Date(r.startWallMs)),
                fmt.format(Date(r.endWallMs)),
                String.format(ptBr, "%.1f", r.km),
                String.format(ptBr, "%.2f", r.liters),
                r.kmPerLiter?.let { String.format(ptBr, "%.1f", it) }.orEmpty(),
                r.maxKmh.roundToInt().toString(),
                r.avgKmh?.roundToInt()?.toString().orEmpty(),
                r.stoppedS.roundToInt().toString(),
                cost,
            ).joinToString(";").let { append(it).append('\n') }
        }
    }
}
