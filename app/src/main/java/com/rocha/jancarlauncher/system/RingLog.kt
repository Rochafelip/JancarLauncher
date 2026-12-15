package com.rocha.jancarlauncher.system

import java.text.SimpleDateFormat
import java.util.ArrayDeque
import java.util.Date
import java.util.Locale

enum class LogLevel { I, W, E }

/**
 * Registro curto, em memória, dos eventos importantes (OBD/CAN conectou ou caiu, atualização, avisos). Vai junto
 * no relatório de crash e aparece em Ajustes › Relatório de erros ("Registro agora"): o ADB sem fio cai muito, então
 * dá para ver o que aconteceu direto na central. [sink] recebe cada linha pronta (o `FileLog` guarda em arquivo);
 * se ele falhar, o registro continua e nada propaga.
 */
class RingLog(private val capacity: Int = 200, private val sink: ((String) -> Unit)? = null) {
    private val lines = ArrayDeque<String>(capacity)
    private val fmt = SimpleDateFormat("HH:mm:ss", Locale.US)

    fun add(tag: String, msg: String, wallMs: Long = System.currentTimeMillis(), level: LogLevel = LogLevel.I) {
        val line = "${synchronized(fmt) { fmt.format(Date(wallMs)) }} ${level.name} $tag: $msg"
        synchronized(lines) {
            if (lines.size == capacity) lines.removeFirst()
            lines.addLast(line)
        }
        sink?.let { runCatching { it(line) } }
    }

    fun lines(): List<String> = synchronized(lines) { lines.toList() }
}
