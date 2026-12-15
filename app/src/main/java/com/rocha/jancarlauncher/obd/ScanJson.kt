package com.rocha.jancarlauncher.obd

import org.json.JSONArray
import org.json.JSONObject

/** Formato em JSON de uma leitura de falhas, usado pelo histórico de leituras e pelo de apagamentos. */
internal object ScanJson {
    fun to(r: ScanResult): JSONObject = JSONObject().apply {
        put("t", r.wallMs)
        r.mil?.let { put("mil", it.milOn); put("n", it.count) }
        put("c", JSONArray(r.confirmed))
        put("p", JSONArray(r.pending))
        r.permanent?.let { put("x", JSONArray(it)) }
        r.error?.let { put("e", it) }
    }

    fun from(o: JSONObject) = ScanResult(
        wallMs = o.getLong("t"),
        mil = if (o.has("mil")) MilStatus(o.getBoolean("mil"), o.getInt("n")) else null,
        confirmed = strings(o.getJSONArray("c")),
        pending = strings(o.getJSONArray("p")),
        permanent = o.optJSONArray("x")?.let(::strings),
        error = if (o.has("e")) o.getString("e") else null,
    )

    fun strings(a: JSONArray) = List(a.length()) { a.getString(it) }
}
