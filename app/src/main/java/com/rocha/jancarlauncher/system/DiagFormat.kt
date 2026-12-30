package com.rocha.jancarlauncher.system

/** Textos legíveis para as gravações de diagnóstico (regra pura, testada na JVM). */
object DiagFormat {
    private val LIGHTS = listOf("seta esq.", "seta dir.", "lanterna", "pisca-alerta", "milha diant.", "milha tras.", "farol ALTO", "farol BAIXO")
    private val DOORS = listOf("porta motorista", "porta passageiro", "traseira esq.", "traseira dir.", "capô", "tampa combustível", "porta-malas")

    /** Máscara de luzes do ICar (bits do `DashModel`) em nomes; `null` = sem dado; vazio = tudo apagado. */
    fun lights(mask: Int?): String = mask?.takeIf { it >= 0 }?.let { m ->
        LIGHTS.filterIndexed { i, _ -> (m shr i) and 1 == 1 }.joinToString(", ").ifEmpty { "nenhuma" } + " (máscara %d)".format(m)
    } ?: "sem dado"

    fun doors(mask: Int?): String = mask?.takeIf { it >= 0 }?.let { m ->
        DOORS.filterIndexed { i, _ -> (m shr i) and 1 == 1 }.joinToString(", ").ifEmpty { "todas fechadas" } + " (máscara %d)".format(m)
    } ?: "sem dado"

    fun hex(bytes: ByteArray): String = bytes.joinToString(" ") { "%02X".format(it) }
}
