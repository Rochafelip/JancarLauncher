package com.rocha.jancarlauncher.obd

import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Uma leitura de falhas: luz de injeção, códigos confirmados (03), pendentes (07) e permanentes (0A; `null` = o carro
 * não suporta). [error] = a leitura parou no meio (o que já tinha lido fica).
 */
data class ScanResult(
    val wallMs: Long,
    val mil: MilStatus?,
    val confirmed: List<String>,
    val pending: List<String>,
    val permanent: List<String>?,
    val error: String? = null,
)

/** Últimas [keep] leituras em `dir/scans.json`, a mais nova primeiro. Arquivo estragado = lista vazia. */
class ScanHistory(private val dir: File, private val keep: Int = 10) {
    private val file get() = File(dir, "scans.json")

    @Synchronized
    fun add(r: ScanResult) {
        val all = (listOf(r) + list()).take(keep)
        dir.mkdirs()
        file.writeText(JSONArray(all.map(ScanJson::to)).toString())
    }

    @Synchronized
    fun list(): List<ScanResult> = runCatching {
        val a = JSONArray(file.readText())
        List(a.length()) { ScanJson.from(a.getJSONObject(it)) }
    }.getOrDefault(emptyList())

}
