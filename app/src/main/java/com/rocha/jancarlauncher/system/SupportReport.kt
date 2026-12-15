package com.rocha.jancarlauncher.system

import com.rocha.jancarlauncher.obd.ScanResult
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Texto único para mandar ao suporte: versão, perfil, adaptador, log, erros e leituras de falhas. Sem nome, e-mail ou localização; traz o endereço do adaptador OBD e o registro de eventos (inclui títulos de músicas/estações), então confira antes de enviar. */
object SupportReport {
    fun build(
        version: String,
        profileName: String?,
        adapter: String?,
        log: List<String>,
        crashes: List<String>,
        scans: List<ScanResult>,
        nowMs: Long,
    ): String = buildString {
        val fmt = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.US)
        append("JancarLauncher · relatório para o suporte\n")
        append("gerado em ").append(fmt.format(Date(nowMs))).append('\n')
        append("versão ").append(version).append('\n')
        append("perfil: ").append(profileName ?: "nenhum").append('\n')
        append("adaptador: ").append(adapter ?: "nenhum").append("\n\n")
        append("--- registro ---\n")
        log.forEach { append(it).append('\n') }
        append("\n--- erros ---\n")
        crashes.forEach { append(it).append("\n\n") }
        append("--- leituras de falhas ---\n")
        scans.forEach { s ->
            append(fmt.format(Date(s.wallMs))).append(": luz=").append(s.mil?.milOn)
                .append(" confirmados=").append(s.confirmed)
                .append(" pendentes=").append(s.pending)
                .append(" permanentes=").append(s.permanent)
                .append(s.error?.let { " erro=$it" } ?: "").append('\n')
        }
    }
}
