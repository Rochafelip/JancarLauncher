package com.rocha.jancarlauncher.system

/** Leituras de /proc e /sys em texto puro (testadas na JVM). Tudo que não der para ler vira null, nunca exceção. */
object SysReadings {
    /** Valor em kB de uma linha "Chave:   1234 kB" do /proc/meminfo; null se a chave não existir. */
    fun meminfoKb(text: String, key: String): Long? =
        text.lineSequence().firstOrNull { it.startsWith("$key:") }
            ?.substringAfter(':')?.trim()?.substringBefore(' ')?.toLongOrNull()

    /** Temperatura em °C de um arquivo thermal_zone: a maioria grava em milésimos (45000), alguns em décimos (450) ou graus (45). */
    fun thermalC(raw: String): Float? {
        val v = raw.trim().toFloatOrNull() ?: return null
        val c = when {
            v >= 1000f || v <= -1000f -> v / 1000f
            v >= 150f -> v / 10f
            else -> v
        }
        return c.takeIf { it in -40f..150f }
    }

    /** Zona que representa a CPU/SoC: entre as de nome conhecido (cpu, soc, tsens, mtktscpu…) vale a mais quente; sem nenhuma, a mais quente que não seja bateria/carregador/pele. */
    fun pickZone(zones: List<Pair<String, Float>>): Pair<String, Float>? {
        val cpu = zones.filter { (n, _) -> n.lowercase().let { l -> listOf("cpu", "soc", "tsens", "cluster", "core").any { it in l } } }
        val pool = cpu.ifEmpty { zones.filter { (n, _) -> n.lowercase().let { l -> listOf("batt", "charg", "skin", "pmic", "usb", "xo", "wifi", "modem").none { it in l } } } }
        return pool.maxByOrNull { it.second }
    }

    /** Carga média de 1 minuto do /proc/loadavg ("1.52 1.10 0.80 2/345 6789"). */
    fun load1(text: String): Float? = text.trim().substringBefore(' ').toFloatOrNull()

    /** Percentual de uso da CPU entre duas leituras da linha "cpu ..." do /proc/stat; null se não houver intervalo. */
    fun cpuPercent(prev: String, now: String): Float? {
        val a = cpuTimes(prev) ?: return null
        val b = cpuTimes(now) ?: return null
        val total = b.first - a.first
        val idle = b.second - a.second
        if (total <= 0L) return null
        return (100f * (total - idle) / total).coerceIn(0f, 100f)
    }

    /** (total, ocioso) em jiffies da primeira linha "cpu". */
    private fun cpuTimes(text: String): Pair<Long, Long>? {
        val line = text.lineSequence().firstOrNull { it.startsWith("cpu ") } ?: return null
        val n = line.trim().split(Regex("\\s+")).drop(1).mapNotNull { it.toLongOrNull() }
        if (n.size < 5) return null
        return n.sum() to (n[3] + n[4])
    }
}
