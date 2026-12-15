package com.rocha.jancarlauncher.obd

/** Textos do fluxo de apagar códigos (puros, testáveis). */
object ClearText {
    fun confirmBody(confirmed: Int, pending: Int, permanent: Int): String = buildString {
        append("Vai apagar $confirmed código(s) confirmado(s) e $pending pendente(s) da central do motor. ")
        append("Antes, o app salva um relatório com os códigos e o quadro congelado.\n\n")
        append("• A luz de injeção apaga, mas volta se o defeito continuar.\n")
        append("• Os monitores de emissões são zerados: pode ser preciso rodar alguns ciclos de condução antes de uma inspeção.\n")
        if (permanent > 0) {
            append("• Os $permanent código(s) permanentes não se apagam: só saem quando o carro conclui o teste.\n")
        }
        append("\nApagar não conserta o carro. Anote ou fotografe os códigos antes.")
    }

    fun outcomeLine(o: ClearOutcome): String = when (o) {
        is ClearOutcome.Cleared -> "Códigos apagados. Releitura sem códigos."
        is ClearOutcome.StillThere -> "A releitura ainda mostra ${o.codes.joinToString(", ")}: o defeito continua ou voltou."
        ClearOutcome.NotAccepted -> "O carro recusou o pedido. Tente com a ignição ligada e o motor desligado."
        is ClearOutcome.Refused -> "Nada foi apagado. " + o.text
        ClearOutcome.NotSaved -> "Não consegui gravar o relatório antes de apagar, então nada foi apagado. Verifique o espaço na memória."
        ClearOutcome.NoAnswer -> "O carro não respondeu. Não dá para afirmar que os códigos saíram; leia as falhas de novo."
    }
}
