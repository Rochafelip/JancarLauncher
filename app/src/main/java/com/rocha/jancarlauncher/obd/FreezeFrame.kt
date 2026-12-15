package com.rocha.jancarlauncher.obd

/**
 * Quadro congelado (modo 02 da SAE J1979): o que o motor media quando a falha foi gravada. [dtc] = o código que
 * disparou o quadro; [values] = leituras já formatadas (rótulo → texto). Guardado no relatório antes de apagar.
 */
data class FreezeFrame(val dtc: String?, val values: Map<String, String>) {
    companion object {
        private val PIDS = listOf(
            Triple(0x04, "carga") { d: IntArray -> "%.0f %%".format(d[0] * 100f / 255f) },
            Triple(0x05, "água") { d: IntArray -> "%.0f °C".format(d[0] - 40f) },
            Triple(0x0C, "rpm") { d: IntArray -> if (d.size < 2) null else "%.0f rpm".format((256 * d[0] + d[1]) / 4f) },
            Triple(0x0D, "velocidade") { d: IntArray -> "${d[0]} km/h" },
        )

        /** `null` = o carro não responde ao modo 02 ou não há quadro gravado (código 0000). */
        fun read(link: ElmLink): FreezeFrame? = try {
            val d = data(link, 0x02, 2)
            val dtc = d?.let { Dtc.code(it[0], it[1]) }
            if (dtc == null || dtc == "P0000") null else {
                val values = buildMap {
                    PIDS.forEach { (pid, label, fmt) ->
                        data(link, pid, if (pid == 0x0C) 2 else 1)?.let { v -> fmt(v)?.let { put(label, it) } }
                    }
                }
                FreezeFrame(dtc, values)
            }
        } catch (_: Exception) {
            null
        }

        /** Resposta `42 <pid> <quadro 00> <dados>`; o pedido, sem espaços (ATS0), é `02 <pid> 00`. */
        private fun data(link: ElmLink, pid: Int, bytes: Int): IntArray? {
            val raw = link.send("02%02X00".format(pid))
            val hex = raw.uppercase().filter { it in '0'..'9' || it in 'A'..'F' }
            val tag = "42%02X00".format(pid)
            val i = hex.indexOf(tag).takeIf { it >= 0 } ?: return null
            val start = i + tag.length
            if (hex.length < start + 2 * bytes) return null
            return IntArray(bytes) { k -> hex.substring(start + 2 * k, start + 2 * k + 2).toInt(16) }
        }
    }
}
