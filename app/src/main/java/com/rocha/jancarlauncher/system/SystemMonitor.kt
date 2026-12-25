package com.rocha.jancarlauncher.system

import android.app.ActivityManager
import android.content.Context
import android.os.Debug
import android.os.Environment
import android.os.Process
import android.os.StatFs
import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File

/** Uma leitura da central. Campo null = esta central não deixa ler (sem root). */
data class SysSample(
    val wallMs: Long,
    val ramUsedPct: Float,
    val ramAvailMb: Int,
    val ramTotalMb: Int,
    val lowMemory: Boolean,
    val swapUsedMb: Int?,
    val cpuPct: Float?,
    val load1: Float?,
    val cpuMhz: Int?,
    val tempC: Float?,
    val tempZone: String?,
    val appCpuPct: Float,
    val appPssMb: Int,
    val storageFreeMb: Int,
    /** Quanto o relógio atrasou além dos 2 s esperados: CPU/sistema sufocado (a causa mais comum de "travada"). */
    val lagMs: Int,
    /** Android Auto/CarPlay estava na frente nesta leitura (para cruzar com as travadas). */
    val projection: Boolean = false,
)

/**
 * Amostra a central a cada [PERIOD_MS] o tempo todo e guarda ~10 min (a trava costuma acontecer com outro app na frente,
 * então o histórico mostra o que houve antes). Cruzar limite grava uma linha no registro de eventos (Relatório de erros).
 * Só leitura, sem root: o que o Android bloqueia (ex.: /proc/stat) aparece como "—".
 */
class SystemMonitor(
    private val context: Context,
    private val scope: CoroutineScope,
    private val log: RingLog,
    private val foreground: () -> String? = { null },
) {
    private val _samples = MutableStateFlow<List<SysSample>>(emptyList())
    val samples: StateFlow<List<SysSample>> get() = _samples

    private var started = false
    private var prevStat: String? = null
    private var prevAppCpuMs = Process.getElapsedCpuTime()
    private var prevUptime = SystemClock.elapsedRealtime()
    private var hot = false
    private var tight = false

    @Synchronized
    fun start() {
        if (started) return
        started = true
        scope.launch {
            var expected = SystemClock.elapsedRealtime() + PERIOD_MS
            while (true) {
                delay(PERIOD_MS)
                val now = SystemClock.elapsedRealtime()
                val lag = (now - expected).toInt().coerceAtLeast(0)
                expected = now + PERIOD_MS
                val s = runCatching { sample(lag) }.getOrNull() ?: continue
                _samples.value = (_samples.value + s).takeLast(CAPACITY)
                judge(s)
            }
        }
    }

    private fun sample(lag: Int): SysSample {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        val meminfo = read("/proc/meminfo")
        val availKb = meminfo?.let { SysReadings.meminfoKb(it, "MemAvailable") } ?: (mi.availMem / 1024)
        val totalKb = meminfo?.let { SysReadings.meminfoKb(it, "MemTotal") } ?: (mi.totalMem / 1024)
        val swapUsed = meminfo?.let {
            val t = SysReadings.meminfoKb(it, "SwapTotal"); val f = SysReadings.meminfoKb(it, "SwapFree")
            if (t != null && f != null) ((t - f) / 1024).toInt() else null
        }
        val stat = read("/proc/stat")
        val cpu = if (stat != null && prevStat != null) SysReadings.cpuPercent(prevStat!!, stat) else null
        prevStat = stat
        val up = SystemClock.elapsedRealtime()
        val appMs = Process.getElapsedCpuTime()
        val appCpu = ((appMs - prevAppCpuMs) * 100f / (up - prevUptime).coerceAtLeast(1)).coerceIn(0f, 100f)
        prevAppCpuMs = appMs; prevUptime = up
        val (temp, zone) = temperature()
        val pss = Debug.MemoryInfo().also { Debug.getMemoryInfo(it) }.totalPss / 1024
        val sf = runCatching { StatFs(Environment.getDataDirectory().path).let { it.availableBytes / (1024 * 1024) } }.getOrDefault(0L)
        val total = (totalKb / 1024).toInt().coerceAtLeast(1)
        val avail = (availKb / 1024).toInt()
        return SysSample(
            wallMs = System.currentTimeMillis(),
            ramUsedPct = 100f * (total - avail) / total,
            ramAvailMb = avail, ramTotalMb = total, lowMemory = mi.lowMemory,
            swapUsedMb = swapUsed, cpuPct = cpu,
            load1 = read("/proc/loadavg")?.let { SysReadings.load1(it) },
            cpuMhz = cpuMhz(), tempC = temp, tempZone = zone,
            appCpuPct = appCpu, appPssMb = pss, storageFreeMb = sf.toInt(), lagMs = lag,
            projection = projectionLabel(foreground()) != null,
        )
    }

    /** Maior temperatura entre as zonas térmicas legíveis (a quente é a que manda no "esquenta e trava"). */
    private fun temperature(): Pair<Float?, String?> {
        var best: Pair<Float, String>? = null
        File("/sys/class/thermal").listFiles { f -> f.name.startsWith("thermal_zone") }?.forEach { z ->
            val t = read(File(z, "temp").path)?.let { SysReadings.thermalC(it) } ?: return@forEach
            if (best == null || t > best!!.first) best = t to (read(File(z, "type").path)?.trim() ?: z.name)
        }
        return best?.let { it.first to it.second } ?: (null to null)
    }

    /** Maior frequência atual entre os núcleos; cair para o mínimo com a carga alta = a central está se protegendo do calor. */
    private fun cpuMhz(): Int? {
        var best: Int? = null
        for (i in 0 until 8) {
            val khz = read("/sys/devices/system/cpu/cpu$i/cpufreq/scaling_cur_freq")?.trim()?.toIntOrNull() ?: continue
            best = maxOf(best ?: 0, khz / 1000)
        }
        return best
    }

    private fun read(path: String): String? = runCatching { File(path).readText() }.getOrNull()

    /** Uma linha no registro quando cruza o limite (não a cada leitura). */
    private fun judge(s: SysSample) {
        val nowHot = (s.tempC ?: 0f) >= HOT_C
        if (nowHot != hot) { hot = nowHot; log.add("sistema", "temperatura ${if (nowHot) "alta" else "normal"}: ${s.tempC?.toInt()}°C (${s.tempZone}) cpu=${s.cpuMhz}MHz") }
        val nowTight = s.lowMemory || s.ramAvailMb < LOW_MB
        if (nowTight != tight) { tight = nowTight; log.add("sistema", "RAM ${if (nowTight) "no limite" else "folgada"}: livre=${s.ramAvailMb}MB de ${s.ramTotalMb}MB") }
        if (s.lagMs >= LAG_LOG_MS) log.add("sistema", "travada: relógio atrasou ${s.lagMs}ms${if (s.projection) " com o Android Auto/CarPlay na frente" else ""} (cpu=${s.cpuPct?.toInt()}% ram livre=${s.ramAvailMb}MB temp=${s.tempC?.toInt()}°C)")
    }

    companion object {
        const val PERIOD_MS = 2_000L
        const val CAPACITY = 300
        const val HOT_C = 75f
        const val LOW_MB = 150
        const val LAG_LOG_MS = 1_000
    }
}
