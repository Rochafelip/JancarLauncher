package com.rocha.jancarlauncher.obd

/** Grupos da aba Sensores. */
enum class SensorGroup(val title: String) {
    Motor("Motor"), Acelerador("Acelerador"), Combustivel("Combustível"), Ar("Ar e admissão"),
    Escape("Escapamento"), Eletrica("Elétrica"), Contadores("Contadores"),
}

/** Quais sensores vão na faixa dos principais e como o resto se agrupa. Regra pura. */
object SensorGroups {
    /** Giro, velocidade, água, tensão do módulo, carga do motor e pedal (a borboleta entra se não houver pedal). */
    val KEY_PIDS: List<Int> = listOf(0x0C, 0x0D, 0x05, 0x42, 0x04, 0x49)

    private val BY_PID: Map<Int, SensorGroup> = buildMap {
        listOf(0x04, 0x05, 0x0C, 0x0D, 0x0E, 0x43, 0x5C).forEach { put(it, SensorGroup.Motor) }
        listOf(0x11, 0x45, 0x47, 0x49, 0x4A, 0x4C).forEach { put(it, SensorGroup.Acelerador) }
        listOf(0x06, 0x07, 0x08, 0x09, 0x0A, 0x2F, 0x52, 0x5E).forEach { put(it, SensorGroup.Combustivel) }
        listOf(0x0B, 0x0F, 0x10, 0x33, 0x46).forEach { put(it, SensorGroup.Ar) }
        (0x14..0x1B).toList().plus(listOf(0x2C, 0x2D, 0x2E, 0x3C, 0x3D, 0x3E, 0x3F, 0x44)).forEach { put(it, SensorGroup.Escape) }
        put(0x42, SensorGroup.Eletrica)
        listOf(0x1F, 0x21, 0x30, 0x31, 0x4D, 0x4E).forEach { put(it, SensorGroup.Contadores) }
    }

    /** Pid fora da tabela cai em Motor (nunca lança). */
    fun groupOf(pid: Int): SensorGroup = BY_PID[pid] ?: SensorGroup.Motor

    class Plan(val keys: List<PidInfo>, val groups: Map<SensorGroup, List<PidInfo>>)

    fun plan(known: List<PidInfo>): Plan {
        val have = known.associateBy { it.pid }
        val keyPids = KEY_PIDS.map { if (it == 0x49 && 0x49 !in have && 0x11 in have) 0x11 else it }
        val keys = keyPids.mapNotNull { have[it] }
        val keySet = keys.map { it.pid }.toSet()
        val groups = known.filter { it.pid !in keySet }.sortedBy { it.pid }.groupBy { groupOf(it.pid) }
        return Plan(keys, SensorGroup.values().filter { it in groups }.associateWith { groups.getValue(it) })
    }
}
