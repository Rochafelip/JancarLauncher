package com.rocha.jancarlauncher.system

import android.content.SharedPreferences
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Tipos de gravação de diagnóstico; cada um liga e desliga sozinho e grava no próprio arquivo. */
enum class DiagKind(val key: String, val label: String, val hint: String) {
    Volante("volante", "Comandos do volante", "Cada tecla que a central manda (número, tipo, dados crus) e cada tecla que chega ao launcher."),
    Can("can", "CAN bus", "Painel, portas, luzes, setas, volante e radar do CAN, mais o estado do serviço da central (ICar). Mantém o CAN conectado enquanto grava."),
    Obd("obd", "OBD (adaptador)", "Conexão, PIDs suportados, valores a cada segundo e as mensagens cruas trocadas com o ELM327."),
}

/**
 * Pasta de gravações de diagnóstico para levar o carro ao computador e ver o que foi apertado/recebido:
 * `Android/data/<pacote>/files/logs/<tipo>/<tipo>-N.txt` (`adb pull` lê sem root). Cada tipo gira em até
 * [FILES] arquivos de [FILE_BYTES]. Os interruptores ficam salvos (valem depois de desligar o carro).
 * Nunca lança: gravar log não pode derrubar o app.
 */
class DiagLog(private val root: () -> File, private val prefs: SharedPreferences) {
    private val _enabled = MutableStateFlow(DiagKind.entries.filter { prefs.getBoolean(it.key, false) }.toSet())
    val enabled: StateFlow<Set<DiagKind>> = _enabled.asStateFlow()

    private val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)
    private val files = mutableMapOf<DiagKind, FileLog>()

    fun isOn(kind: DiagKind) = kind in _enabled.value

    fun set(kind: DiagKind, on: Boolean) {
        if (on == isOn(kind)) return
        prefs.edit().putBoolean(kind.key, on).apply()
        _enabled.value = if (on) _enabled.value + kind else _enabled.value - kind
        write(kind, if (on) "--- gravação iniciada ---" else "--- gravação parada ---")
    }

    /** Uma linha com data e hora. Não faz nada se a gravação do tipo está desligada. */
    fun log(kind: DiagKind, line: String) {
        if (isOn(kind)) write(kind, line)
    }

    private fun write(kind: DiagKind, line: String) {
        runCatching { file(kind).append("${synchronized(stamp) { stamp.format(Date()) }} $line") }
    }

    @Synchronized private fun file(kind: DiagKind) =
        files.getOrPut(kind) { FileLog(File(folder(), kind.key), FILE_BYTES, FILES, kind.key) }

    fun folder(): File = root()

    /** Tamanho gravado do tipo, em KB. */
    fun sizeKb(kind: DiagKind): Long =
        File(folder(), kind.key).listFiles()?.sumOf { it.length() }?.div(1024) ?: 0L

    /** Apaga as gravações do tipo. */
    fun clear(kind: DiagKind) {
        runCatching { File(folder(), kind.key).listFiles()?.forEach { it.delete() } }
    }

    companion object {
        const val FILE_BYTES = 1024L * 1024
        const val FILES = 4
    }
}
