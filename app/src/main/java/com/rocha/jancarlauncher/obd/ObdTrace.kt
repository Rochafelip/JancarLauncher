package com.rocha.jancarlauncher.obd

/**
 * Gravação das mensagens cruas trocadas com o ELM327 (para o diagnóstico). Comandos que não são leitura de PID
 * (AT…, 03/07/0A/04/02) vão sempre; leituras de PID (01xx) só as primeiras [FIRST] de cada conexão e depois só
 * as que falham, senão o arquivo giraria em minutos.
 */
class ObdTrace(private val sink: (String) -> Unit, private val enabled: () -> Boolean) {
    private var pidCount = 0

    fun reset() { pidCount = 0 }

    fun shouldLog(cmd: String, resp: String): Boolean {
        val isPid = cmd.length == 4 && cmd.startsWith("01")
        if (!isPid) return true
        pidCount++
        if (pidCount <= FIRST) return true
        val r = resp.uppercase()
        return resp.isBlank() || "NO DATA" in r || "ERROR" in r || "?" in r || "UNABLE" in r
    }

    fun wrap(inner: ElmLink): ElmLink = object : ElmLink {
        override fun send(cmd: String, timeoutMs: Long): String {
            val resp = inner.send(cmd, timeoutMs)
            if (enabled() && shouldLog(cmd, resp)) sink("> $cmd  < ${resp.trim().replace("\r", " | ").replace("\n", " | ")}")
            return resp
        }
    }

    companion object { const val FIRST = 60 }
}
