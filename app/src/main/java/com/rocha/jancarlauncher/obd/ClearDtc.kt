package com.rocha.jancarlauncher.obd

sealed interface ClearOutcome {
    /** O 04 foi aceito e a releitura veio sem códigos confirmados nem pendentes. */
    data class Cleared(val after: ScanResult) : ClearOutcome

    /** O 04 foi aceito, mas a releitura ainda tem [codes] (confirmados ou pendentes): o defeito continua ou voltou. */
    data class StillThere(val codes: List<String>, val after: ScanResult) : ClearOutcome

    /** O carro respondeu que não aceita apagar (`7F04..`). */
    object NotAccepted : ClearOutcome

    /** Sem resposta útil ao 04 ou à releitura: não se sabe se apagou. Nunca tratado como apagado. */
    object NoAnswer : ClearOutcome

    /** A barreira (carro andando, adaptador caiu…) fechou antes de enviar o 04: nada foi apagado. */
    data class Refused(val text: String) : ClearOutcome

    /** O relatório de antes não pôde ser gravado (disco cheio…): o 04 não foi enviado. */
    object NotSaved : ClearOutcome
}

/**
 * Apagar códigos de falha (modo 04 da SAE J1979), pela porta exclusiva do OBD. Só declara "apagado" depois de ler o
 * carro de novo. Códigos permanentes (0A) não entram na comparação: só somem quando o carro conclui o teste.
 */
object ClearDtc {
    private const val TIMEOUT_MS = 6_000L

    /**
     * Fluxo completo com as barreiras: confere [gate] antes de tudo e de novo logo antes do 04, lê o quadro congelado e
     * entrega a [onBefore] (grava o relatório); se ela falhar, o 04 não vai. O 04 só sai com o relatório gravado.
     */
    fun runGuarded(
        link: ElmLink,
        nowMs: Long,
        gate: () -> ClearGate,
        onBefore: (FreezeFrame?) -> Unit,
        settleMs: Long = 1_500,
        sleep: (Long) -> Unit = Thread::sleep,
    ): ClearOutcome {
        (gate() as? ClearGate.Blocked)?.let { return ClearOutcome.Refused(it.text) }
        val freeze = FreezeFrame.read(link)
        try { onBefore(freeze) } catch (_: Exception) { return ClearOutcome.NotSaved }
        (gate() as? ClearGate.Blocked)?.let { return ClearOutcome.Refused(it.text) }
        return run(link, nowMs, settleMs, sleep)
    }

    fun run(link: ElmLink, nowMs: Long, settleMs: Long = 1_500, sleep: (Long) -> Unit = Thread::sleep): ClearOutcome {
        val accepted = try {
            Dtc.parseClear(link.send("04", TIMEOUT_MS))
        } catch (_: Exception) {
            null
        }
        when (accepted) {
            null -> return ClearOutcome.NoAnswer
            false -> return ClearOutcome.NotAccepted
            true -> Unit
        }
        sleep(settleMs)
        val after = Scanner.run(link, nowMs)
        if (after.error != null) return ClearOutcome.NoAnswer
        val remaining = (after.confirmed + after.pending).distinct()
        return if (remaining.isEmpty()) ClearOutcome.Cleared(after) else ClearOutcome.StillThere(remaining, after)
    }
}

/** Quando o botão de apagar pode ser usado. Velocidade ou giro desconhecidos (`null`) não bloqueiam. */
sealed interface ClearGate {
    object Ok : ClearGate
    data class Warn(val text: String) : ClearGate
    data class Blocked(val text: String) : ClearGate

    companion object {
        private const val ENGINE_RUNNING_RPM = 400f

        fun check(connected: Boolean, milAnswered: Boolean, speedKmh: Float?, rpm: Float?): ClearGate = when {
            !connected -> Blocked("Conecte o adaptador OBD para apagar os códigos.")
            !milAnswered -> Blocked("O carro não respondeu. Ligue a ignição e leia as falhas de novo.")
            speedKmh != null && speedKmh > 0f -> Blocked("Só é possível apagar com o carro parado.")
            rpm != null && rpm > ENGINE_RUNNING_RPM ->
                Warn("O motor está ligado. É mais seguro apagar com a ignição ligada e o motor desligado.")
            else -> Ok
        }
    }
}
