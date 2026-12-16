package com.rocha.jancarlauncher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.rocha.jancarlauncher.obd.AdapterFinder
import com.rocha.jancarlauncher.obd.Found
import com.rocha.jancarlauncher.obd.ObdClient
import com.rocha.jancarlauncher.obd.Limit
import com.rocha.jancarlauncher.obd.ObdProblem
import com.rocha.jancarlauncher.obd.PidCatalog
import com.rocha.jancarlauncher.obd.SampleRing
import com.rocha.jancarlauncher.obd.TripRecord
import com.rocha.jancarlauncher.ui.obd.TripsTab
import com.rocha.jancarlauncher.ui.obd.ObdScreen
import com.rocha.jancarlauncher.ui.obd.ObdTab
import com.rocha.jancarlauncher.ui.obdclient.ObdConnectionBody
import com.rocha.jancarlauncher.ui.obdclient.ObdSensorsBody
import com.rocha.jancarlauncher.ui.theme.JancarTheme

/**
 * Só debug: tela OBD Cliente com estados falsos (sem Bluetooth).
 * `adb shell am start -f 0x10008000 -n com.rocha.jancarlauncher/.ObdClientPreviewActivity
 *  [--es state connected|connecting|notpaired|btoff|noperm] [--ez found true] [--ez light true]
 *  [--ez mock true]` (mock: 30 sensores com valores, gráficos e um alerta, para ver a aba Sensores cheia)
 */
class ObdClientPreviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val mock = intent.getBooleanExtra("mock", false)
        val state = intent.getStringExtra("state") ?: "connected"
        val light = intent.getBooleanExtra("light", false)
        val vlink = Found("V-LINK", "00:1D:A5:68:98:8B", true)
        val phone = Found("Celular do Felipe", "A4:50:46:11:22:33", true)
        val live = when (state) {
            "connecting" -> ObdClient.Live(ObdClient.Status.Connecting, "V-LINK", problem = ObdProblem.Unreachable)
            "notpaired" -> ObdClient.Live(ObdClient.Status.NoAdapter, problem = ObdProblem.NotPaired)
            "btoff" -> ObdClient.Live(ObdClient.Status.NoAdapter, problem = ObdProblem.BluetoothOff)
            "noperm" -> ObdClient.Live(ObdClient.Status.NoAdapter, problem = ObdProblem.NoPermission)
            else -> ObdClient.Live(
                ObdClient.Status.Connected, "V-LINK", batteryV = 14.1f, speedKmh = 0f,
                supported = if (mock) MOCK_VALUES.keys + setOf(0x20, 0x40, 0x4F, 0x5B, 0x70) else setOf(0x0C, 0x0D, 0x10, 0x05),
            )
        }
        val bonded = if (state == "notpaired" || state == "btoff") listOf(phone) else listOf(vlink, phone)
        val found = if (intent.getBooleanExtra("found", false)) {
            listOf(Found("ELM327", "00:0D:18:AA:BB:CC", false), Found(null, "5C:AA:11:22:33:44", false))
        } else emptyList()
        val log = listOf(
            "20:41:02 obd: conectado em V-LINK",
            "20:41:30 obd: tensão 14.1 V",
            "20:52:11 obd: caiu: IOException: read failed (Adaptador fora de alcance (carro desligado?))",
            "20:52:21 obd: reconectar agora",
        )
        setContent {
            com.rocha.jancarlauncher.ui.theme.UiScaleProvider(com.rocha.jancarlauncher.ui.theme.UiScale.Size.fromName(intent.getStringExtra("size"))) {
            JancarTheme(dark = !light) {
                ObdScreen(
                    onBack = { finish() },
                    initialTab = ObdTab.entries.firstOrNull { it.name == intent.getStringExtra("tab") } ?: ObdTab.Conexao,
                    connectionTab = {
                        ObdConnectionBody(
                            live = live,
                            chosenAddress = if (state == "connected") vlink.address else null,
                            bonded = bonded,
                            finder = AdapterFinder.State(found = found, message = if (state == "noperm") "Sem permissão de localização: veja docs/INSTALL.md §5.1" else null),
                            canSearch = true,
                            logLines = if (state == "connected" || state == "connecting") log else emptyList(),
                            onReconnect = {}, onForget = {}, onChoose = {}, onSearch = {},
                            onPair = {}, onBluetoothSettings = {},
                        )
                    },
                    sensorsTab = {
                        val connected = live.status == ObdClient.Status.Connected || live.status == ObdClient.Status.NoFuelData
                        if (mock) {
                            val (known, other) = PidCatalog.split(live.supported)
                            val rings = known.associate { p ->
                                p.pid to SampleRing().also { r ->
                                    val base = MOCK_VALUES.getValue(p.pid)
                                    repeat(120) { i -> r.add(base * (1f + 0.12f * kotlin.math.sin(i / 9f + p.pid)) + (i % 7) * 0.01f) }
                                }
                            }
                            // Temperatura da água com limite acima de 85 °C: este sensor aparece em alerta.
                            ObdSensorsBody(live, connected, known, other, MOCK_VALUES, rings, mapOf(0x05 to Limit(null, 85f)))
                        } else ObdSensorsBody(live, connected, emptyList(), emptyList(), emptyMap())
                    },
                    tripsTab = { if (mock) MockTrips.show() },
                    faultsTab = { if (mock) MockFaults.show(assets, intent.getStringExtra("faults") ?: "some") },
                )
            }
            }
        }
    }
}

/** Valores falsos plausíveis de um carro flex 1.0 parado em marcha lenta quente (só debug). */
private val MOCK_VALUES: Map<Int, Float> = mapOf(
    0x04 to 24f, 0x05 to 88f, 0x06 to 2.3f, 0x07 to -1.6f, 0x0B to 36f, 0x0C to 850f, 0x0D to 0f, 0x0E to 14.5f,
    0x0F to 31f, 0x10 to 3.2f, 0x11 to 15f, 0x14 to 0.45f, 0x15 to 0.74f, 0x1F to 1260f, 0x21 to 0f, 0x2F to 54f,
    0x33 to 93f, 0x42 to 14.1f, 0x43 to 31f, 0x44 to 1.0f, 0x45 to 12f, 0x46 to 29f, 0x47 to 16f, 0x49 to 15f,
    0x4A to 15f, 0x4C to 15f, 0x4D to 0f, 0x52 to 27f, 0x5C to 92f, 0x5E to 0.9f,
)

/** Viagens falsas (só debug): uma ao vivo e 8 nos últimos 10 dias, com economia, paradas, água quente e bateria baixa. */
private object MockTrips {
    private const val H = 3_600_000L
    private fun trip(ago: Long, minutes: Int, km: Double, kml: Double, maxKmh: Float, stoppedMin: Int = 3, water: Float? = 91f, batt: Float? = 13.8f): TripRecord {
        val start = System.currentTimeMillis() - ago
        val liters = km / kml
        return TripRecord(
            startWallMs = start, endWallMs = start + minutes * 60_000L, movingS = minutes * 60.0, km = km, liters = liters,
            ethanolLiters = liters * 0.27, maxKmh = maxKmh, stoppedS = stoppedMin * 60.0, rpmSum = 2300.0 * minutes * 60, rpmS = minutes * 60.0,
            maxCoolantC = water, minBatteryV = batt, bestKml = kml * 1.4, worstKml = kml * 0.6,
        )
    }

    @androidx.compose.runtime.Composable
    fun show() {
        val live = trip(23 * 60_000L, 23, 9.4, 12.6, 78f).copy(recentKmPerLiter = 14.1)
        val old = listOf(
            trip(3 * H, 41, 28.4, 13.9, 104f, 6),
            trip(9 * H, 18, 7.2, 9.1, 62f, 7),
            trip(26 * H, 55, 44.0, 14.8, 112f, 4),
            trip(30 * H, 22, 9.8, 10.5, 70f, 9, water = 108f),
            trip(50 * H, 37, 21.5, 12.3, 95f, 5, batt = 11.8f),
            trip(75 * H, 64, 52.0, 15.2, 118f, 3),
            trip(150 * H, 28, 12.0, 11.0, 84f, 6),
            trip(220 * H, 47, 31.6, 13.1, 99f, 5),
        )
        val goal = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<Int?>(30000) }
        TripsTab(live, old, 589, 419, goal.value) { goal.value = it.takeIf { g -> g > 0 } }
    }
}

/** Falhas falsas (só debug): `--es faults some|none`. Uma leitura com 3 códigos, 4 leituras antigas e 3 apagamentos salvos. */
private object MockFaults {
    private const val H = 3_600_000L
    private fun scan(ago: Long, c: List<String>, p: List<String> = emptyList(), perm: List<String>? = null, mil: Boolean = c.isNotEmpty(), err: String? = null) =
        com.rocha.jancarlauncher.obd.ScanResult(System.currentTimeMillis() - ago, com.rocha.jancarlauncher.obd.MilStatus(mil, c.size), c, p, perm, err)

    @androidx.compose.runtime.Composable
    fun show(assets: android.content.res.AssetManager, mode: String) {
        val catalog = androidx.compose.runtime.remember { com.rocha.jancarlauncher.obd.DtcCatalog(assets.open("obd/dtc_pt.json").bufferedReader().readText()) }
        val result = if (mode == "none") scan(0, emptyList()) else scan(0, listOf("P0301", "P0420"), listOf("P0171"), listOf("P0420"))
        val history = listOf(
            scan(26 * H, listOf("P0301"), listOf("P0171")),
            scan(50 * H, listOf("P0171")),
            scan(120 * H, emptyList()),
            scan(200 * H, emptyList(), err = "o carro não respondeu"),
        )
        val before = scan(25 * H, listOf("P0301", "P0420"))
        val clears = listOf(
            com.rocha.jancarlauncher.obd.ClearRecord(System.currentTimeMillis() - 25 * H, "Fox", before, com.rocha.jancarlauncher.obd.FreezeFrame("P0301", mapOf("carga" to "24 %", "temperatura" to "88 °C", "rotação" to "2150 rpm", "velocidade" to "52 km/h")), "StillThere"),
            com.rocha.jancarlauncher.obd.ClearRecord(System.currentTimeMillis() - 150 * H, "Fox", scan(151 * H, listOf("P0171")), null, "Cleared"),
            com.rocha.jancarlauncher.obd.ClearRecord(System.currentTimeMillis() - 210 * H, "Fox", scan(211 * H, listOf("P0420")), null, "NotAccepted"),
        )
        val ctx = androidx.compose.ui.platform.LocalContext.current
        val msg = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
        com.rocha.jancarlauncher.ui.obd.FaultsTab(
            exportMessage = msg.value,
            onExport = {
                val now = System.currentTimeMillis()
                msg.value = com.rocha.jancarlauncher.system.saveForUser(
                    ctx, com.rocha.jancarlauncher.obd.FaultReport.fileName(now),
                    com.rocha.jancarlauncher.obd.FaultReport.build(result, history, clears, catalog::describe, now, "Fox"),
                )
            },
            canScan = true, scanning = false, result = result, history = history, catalog = catalog, onScan = {}, clears = clears,
            clearGate = com.rocha.jancarlauncher.obd.ClearGate.check(true, true, 0f, 0f),
        )
    }
}
