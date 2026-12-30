package com.rocha.jancarlauncher.system

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import java.io.File

/** Um núcleo da CPU: ligado?, frequência atual e máxima (MHz). */
data class CoreInfo(val index: Int, val online: Boolean, val curMhz: Int?, val maxMhz: Int?) {
    /** Frequência atual sobre a máxima (aproximação de carga quando o /proc/stat está bloqueado). */
    val freqPct: Int? get() = if (curMhz != null && maxMhz != null && maxMhz > 0) (100 * curMhz / maxMhz).coerceIn(0, 100) else null
}

/** Tudo o que o aparelho deixa ler: zonas térmicas, núcleos, sensores do Android e se o /proc/stat abre. */
data class SensorsSnapshot(
    val zones: List<Pair<String, Float>>,
    val cores: List<CoreInfo>,
    val androidSensors: List<String>,
    val procStatReadable: Boolean,
    val cpuPct: Float?,
)

/** Leitura de diagnóstico, só para a tela do Monitor (não é chamada fora dela). */
object SystemSensors {
    private var prevStat: String? = null

    fun read(ctx: Context): SensorsSnapshot {
        val zones = File("/sys/class/thermal").listFiles { f -> f.name.startsWith("thermal_zone") }
            ?.sortedBy { it.name.removePrefix("thermal_zone").toIntOrNull() ?: 0 }
            ?.mapNotNull { z ->
                val t = text(File(z, "temp"))?.let { SysReadings.thermalC(it) } ?: return@mapNotNull null
                (text(File(z, "type"))?.trim() ?: z.name) to t
            }.orEmpty()
        val cores = (0 until Runtime.getRuntime().availableProcessors().coerceAtLeast(1)).map { i ->
            val base = "/sys/devices/system/cpu/cpu$i"
            val online = text(File("$base/online"))?.trim()?.let { it != "0" } ?: true
            CoreInfo(
                i, online,
                text(File("$base/cpufreq/scaling_cur_freq"))?.trim()?.toIntOrNull()?.div(1000),
                text(File("$base/cpufreq/cpuinfo_max_freq"))?.trim()?.toIntOrNull()?.div(1000),
            )
        }
        val stat = text(File("/proc/stat"))
        val cpu = if (stat != null && prevStat != null) SysReadings.cpuPercent(prevStat!!, stat) else null
        prevStat = stat
        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensors = sm?.getSensorList(Sensor.TYPE_ALL).orEmpty().map { it.name }.distinct()
        return SensorsSnapshot(zones, cores, sensors, stat != null, cpu)
    }

    private fun text(f: File): String? = runCatching { f.readText() }.getOrNull()
}
