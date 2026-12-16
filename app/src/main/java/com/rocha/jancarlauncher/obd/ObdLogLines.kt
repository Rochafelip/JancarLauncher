package com.rocha.jancarlauncher.obd

/** Últimas linhas do registro do app com a tag `obd` (formato do `RingLog`: "HH:mm:ss tag: msg"). */
object ObdLogLines {
    fun recent(lines: List<String>, max: Int = 8): List<String> =
        lines.filter { it.contains(" obd: ") }.takeLast(max)

    /** Uma linha do registro já legível: hora, frase e tom. */
    data class Pretty(val time: String, val text: String, val tone: Tone)

    private val LINE = Regex("""^(\d\d:\d\d:\d\d)(?: [IWE])? obd: (.*)$""")

    /** Traduz uma linha do registro com a tag `obd`; `null` se não for dela. */
    fun pretty(line: String): Pretty? {
        val m = LINE.find(line) ?: return null
        val time = m.groupValues[1]
        val msg = m.groupValues[2]
        fun p(text: String, tone: Tone = Tone.Neutral) = Pretty(time, text, tone)
        return when {
            msg.startsWith("conectado em ") -> p("Conectou em " + msg.removePrefix("conectado em "), Tone.Good)
            msg.startsWith("caiu") -> {
                val reason = Regex("""\((.*)\)$""").find(msg)?.groupValues?.get(1)
                p(if (reason != null) "Conexão caiu — $reason" else "Conexão caiu", Tone.Bad)
            }
            msg.startsWith("tentando conectar em ") -> p("Tentando conectar em " + msg.removePrefix("tentando conectar em "), Tone.Warn)
            msg == "reconectar agora" || msg == "reconectando" -> p("Reconexão pedida")
            msg == "tensão sumiu" -> p("A tensão da bateria deixou de chegar", Tone.Warn)
            msg.startsWith("tensão ") -> p("Bateria " + msg.removePrefix("tensão ").replace('.', ','))
            msg.startsWith("adaptador escolhido: ") -> p("Adaptador escolhido: " + msg.removePrefix("adaptador escolhido: "))
            msg == "escolha do adaptador apagada" -> p("Escolha do adaptador apagada")
            msg == "apagar códigos: Cleared" -> p("Códigos apagados", Tone.Good)
            msg.startsWith("apagar códigos: ") -> p("Apagar códigos: " + msg.removePrefix("apagar códigos: "), Tone.Warn)
            msg.startsWith("falhas: ") -> {
                val f = Regex("""c=\[(.*?)\] p=\[(.*?)\]""").find(msg)
                val codes = f?.let { listOf(it.groupValues[1], it.groupValues[2]).filter { s -> s.isNotBlank() }.joinToString(", ") }.orEmpty()
                if (codes.isEmpty()) p("Leitura de falhas: nenhum código", Tone.Good) else p("Leitura de falhas: $codes", Tone.Warn)
            }
            else -> p(msg.replaceFirstChar { it.uppercase() })
        }
    }
}
