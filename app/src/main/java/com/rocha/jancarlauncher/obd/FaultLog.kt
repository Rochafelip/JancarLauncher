package com.rocha.jancarlauncher.obd

/** Tom de um item do registro (vira cor na tela). */
enum class Tone { Good, Warn, Bad, Neutral }

sealed interface FaultEntry {
    val wallMs: Long
    data class Scan(val r: ScanResult) : FaultEntry { override val wallMs get() = r.wallMs }
    data class Clear(val r: ClearRecord) : FaultEntry { override val wallMs get() = r.wallMs }
}

/** Registro de falhas: leituras e apagamentos numa linha do tempo, e os textos curtos da aba Falhas. Regra pura. */
object FaultLog {
    /**
     * Leituras e apagamentos juntos, do mais novo para o mais antigo. O apagamento grava "Iniciado" antes de enviar e o
     * desfecho depois; quando o desfecho existe a linha "Iniciado" da mesma leitura sai (sozinha, vira "Interrompido").
     */
    fun timeline(scans: List<ScanResult>, clears: List<ClearRecord>, max: Int = 12): List<FaultEntry> {
        val done = clears.filter { it.outcome != "Iniciado" }.map { it.before.wallMs }.toSet()
        val kept = clears.filter { it.outcome != "Iniciado" || it.before.wallMs !in done }
        return (scans.map { FaultEntry.Scan(it) } + kept.map { FaultEntry.Clear(it) }).sortedByDescending { it.wallMs }.take(max)
    }

    /** Em quantas leituras [code] apareceu (confirmado ou pendente). */
    fun seenCount(code: String, scans: List<ScanResult>): Int = scans.count { code in it.confirmed || code in it.pending }

    fun headline(r: ScanResult?): String {
        if (r == null) return "Nenhuma leitura ainda"
        val c = r.confirmed.size
        val p = r.pending.size
        if (c == 0 && p == 0) return if (r.error != null) "Leitura incompleta" else "Nenhuma falha encontrada"
        return listOfNotNull(
            if (c > 0) "$c ${if (c == 1) "confirmada" else "confirmadas"}" else null,
            if (p > 0) "$p ${if (p == 1) "pendente" else "pendentes"}" else null,
        ).joinToString(" · ")
    }

    fun scanLine(r: ScanResult): String {
        val codes = (r.confirmed + r.pending).distinct()
        return when {
            codes.isNotEmpty() -> codes.joinToString(", ")
            r.error != null -> r.error
            else -> "nenhum código"
        }
    }

    /** Desfecho gravado (nome do `ClearOutcome`) → rótulo e tom. */
    fun clearOutcome(outcome: String): Pair<String, Tone> = when (outcome) {
        "Cleared" -> "Apagado" to Tone.Good
        "StillThere" -> "Voltou" to Tone.Bad
        "NotAccepted" -> "Carro recusou" to Tone.Warn
        "NoAnswer" -> "Sem resposta" to Tone.Warn
        "Refused" -> "Recusado" to Tone.Warn
        "NotSaved" -> "Não gravou" to Tone.Warn
        "Iniciado" -> "Interrompido" to Tone.Warn
        else -> outcome to Tone.Neutral
    }
}
