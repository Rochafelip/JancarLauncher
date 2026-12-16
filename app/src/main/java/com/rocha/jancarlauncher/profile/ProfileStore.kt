package com.rocha.jancarlauncher.profile

import androidx.compose.ui.geometry.Offset
import com.rocha.jancarlauncher.ui.car3d.CarMarkers
import com.rocha.jancarlauncher.ui.car3d.CarPhoto
import com.rocha.jancarlauncher.ui.car3d.ClusterScale
import org.json.JSONObject
import java.io.File

/** Perfis em `dir/profile-<id>.json`. Arquivo estragado, vazio ou de versão futura = ignorado, nunca lança. */
class ProfileStore(private val dir: File) {

    @Synchronized
    fun save(p: CarProfile) {
        dir.mkdirs()
        file(p.id).writeText(toJson(p).toString())
    }

    @Synchronized
    fun load(id: String): CarProfile? = read(file(id))

    @Synchronized
    fun list(): List<CarProfile> =
        dir.listFiles { f -> f.name.startsWith("profile-") && f.name.endsWith(".json") }
            ?.sortedBy { it.name }?.mapNotNull(::read).orEmpty()

    /** O id vira nome de arquivo: tudo fora de [A-Za-z0-9_-] é trocado por `_`, então `../` não escapa da pasta. */
    private fun file(id: String) = File(dir, "profile-" + id.replace(Regex("[^A-Za-z0-9_-]"), "_") + ".json")

    private fun read(f: File): CarProfile? = runCatching { parse(f.readText()) }.getOrNull()

    /** Texto JSON de um perfil; `null` se estragado, vazio ou de versão futura. */
    fun parse(text: String): CarProfile? = runCatching {
        val o = JSONObject(text)
        if (o.getInt("version") > KNOWN_VERSION) return null
        fromJson(o)
    }.getOrNull()

    fun toText(p: CarProfile): String = toJson(p).toString()

    private fun toJson(p: CarProfile) = JSONObject().apply {
        put("version", p.version)
        put("id", p.id); put("name", p.name)
        p.brand?.let { put("brand", it) }; p.model?.let { put("model", it) }
        p.year?.let { put("year", it) }; p.photo?.let { put("photo", it) }
        p.palette?.let { put("palette", JSONObject().put("p", it.primary).put("b", it.background).put("a", it.accent)) }
        p.tankLiters?.let { put("tank", it.toDouble()) }; p.displacementL?.let { put("disp", it.toDouble()) }
        put("flex", p.flex); put("source", p.source.name); put("mask", p.hasPaintMask)
        put("cluster", JSONObject().put("r", p.cluster.rpmMaxK).put("f", p.cluster.redFromK.toDouble()).put("s", p.cluster.speedMax))
        p.markers?.let { put("markers", markersJson(it)) }
    }

    private fun fromJson(o: JSONObject) = CarProfile(
        id = o.getString("id"), name = o.getString("name"),
        brand = o.optString("brand").ifEmpty { null }, model = o.optString("model").ifEmpty { null },
        year = if (o.has("year")) o.getInt("year") else null,
        photo = o.optString("photo").ifEmpty { null },
        palette = o.optJSONObject("palette")?.let { Palette(it.getInt("p"), it.getInt("b"), it.getInt("a")) },
        tankLiters = if (o.has("tank")) o.getDouble("tank").toFloat() else null,
        displacementL = if (o.has("disp")) o.getDouble("disp").toFloat() else null,
        flex = o.optBoolean("flex", false),
        source = DataSource.valueOf(o.getString("source")),
        hasPaintMask = o.optBoolean("mask", false),
        version = o.optInt("version", 1),
        cluster = runCatching {
            o.optJSONObject("cluster")?.let { ClusterScale.sanitized(it.getInt("r"), it.getDouble("f").toFloat(), it.getInt("s")) }
        }.getOrNull() ?: ClusterScale.FOX,
        markers = runCatching { o.optJSONObject("markers")?.let(::markersFrom) }.getOrNull(),
    )

    private fun pt(o: Offset) = org.json.JSONArray().put(o.x.toDouble()).put(o.y.toDouble())
    private fun pt(a: org.json.JSONArray?): Offset? = a?.let { Offset(it.getDouble(0).toFloat(), it.getDouble(1).toFloat()) }

    private fun markersJson(m: CarMarkers) = JSONObject().apply {
        m.head?.let { put("head", pt(it)) }; m.fog?.let { put("fog", pt(it)) }
        m.turnLeft?.let { put("tl", pt(it)) }; m.turnRight?.let { put("tr", pt(it)) }
        put("doors", JSONObject().also { d -> m.doors.forEach { (k, v) -> d.put(k.name, pt(v)) } })
    }

    private fun markersFrom(o: JSONObject) = CarMarkers(
        head = pt(o.optJSONArray("head")), fog = pt(o.optJSONArray("fog")),
        turnLeft = pt(o.optJSONArray("tl")), turnRight = pt(o.optJSONArray("tr")),
        doors = buildMap {
            o.optJSONObject("doors")?.let { d ->
                d.keys().forEach { k ->
                    val door = CarPhoto.Door.values().firstOrNull { it.name == k } ?: return@forEach
                    pt(d.optJSONArray(k))?.let { put(door, it) }
                }
            }
        },
    )

    private companion object { const val KNOWN_VERSION = 1 }
}
