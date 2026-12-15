package com.rocha.jancarlauncher.obd

import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** O que foi lido antes de apagar e o desfecho ([outcome] = nome do `ClearOutcome`). */
data class ClearRecord(
    val wallMs: Long,
    val profileName: String?,
    val before: ScanResult,
    val freeze: FreezeFrame?,
    val outcome: String,
)

/** Últimos [keep] apagamentos em `dir/clears.json`, o mais novo primeiro. Arquivo estragado = lista vazia. */
class ClearStore(private val dir: File, private val keep: Int = 20) {
    private val file get() = File(dir, "clears.json")

    @Synchronized
    fun add(r: ClearRecord) {
        val all = (listOf(r) + list()).take(keep)
        dir.mkdirs()
        file.writeText(JSONArray(all.map(::toJson)).toString())
    }

    @Synchronized
    fun list(): List<ClearRecord> = runCatching {
        val a = JSONArray(file.readText())
        List(a.length()) { fromJson(a.getJSONObject(it)) }
    }.getOrDefault(emptyList())

    private fun toJson(r: ClearRecord) = JSONObject().apply {
        put("t", r.wallMs)
        r.profileName?.let { put("pf", it) }
        put("b", ScanJson.to(r.before))
        r.freeze?.let { f ->
            put("ff", JSONObject().apply {
                f.dtc?.let { put("d", it) }
                put("v", JSONObject(f.values))
            })
        }
        put("o", r.outcome)
    }

    private fun fromJson(o: JSONObject) = ClearRecord(
        wallMs = o.getLong("t"),
        profileName = if (o.has("pf")) o.getString("pf") else null,
        before = ScanJson.from(o.getJSONObject("b")),
        freeze = o.optJSONObject("ff")?.let { f ->
            val v = f.getJSONObject("v")
            FreezeFrame(if (f.has("d")) f.getString("d") else null, v.keys().asSequence().associateWith { v.getString(it) })
        },
        outcome = o.getString("o"),
    )
}
