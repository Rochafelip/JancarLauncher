package com.rocha.jancarlauncher.obd

/** Filtro da aba Sensores. */
sealed interface SensorFilter {
    data object All : SensorFilter
    data object Alerts : SensorFilter
    data class Group(val g: SensorGroup) : SensorFilter

    /** Grupo que sumiu (reconexão com outra lista) ou "Alertas" sem alerta voltam para [All]. */
    fun valid(groupsAvailable: Set<SensorGroup>, alerts: Int): SensorFilter = when (this) {
        All -> All
        Alerts -> if (alerts > 0) Alerts else All
        is Group -> if (g in groupsAvailable) this else All
    }
}

/** Texto e contas do topo da aba Sensores. Regra pura. */
object SensorSummary {
    /** PIDs com valor fora do limite salvo; sem leitura ou sem limite não é alerta. */
    fun alertPids(values: Map<Int, Float?>, limits: Map<Int, Limit>): Set<Int> =
        values.filter { (pid, v) -> limits[pid]?.let { SensorAlertRule.check(v, it.min, it.max) } == true }.keys

    fun statusLine(connected: Boolean, total: Int, alerts: Int): String {
        if (!connected) return "Adaptador desconectado"
        if (total == 0) return "Conectado · nenhum sensor numérico"
        val base = "Conectado · $total ${if (total == 1) "sensor" else "sensores"}"
        return if (alerts > 0) "$base · $alerts em alerta" else base
    }

    /** O checklist abre sozinho quando falta algo que o app usa. */
    fun checklistExpanded(marks: List<Mark>): Boolean = marks.any { it == Mark.No }
}
