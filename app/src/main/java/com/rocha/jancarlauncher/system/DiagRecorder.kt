package com.rocha.jancarlauncher.system

import com.rocha.jancarlauncher.JancarApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.launch

/** Liga os fluxos do CAN e do OBD à gravação de diagnóstico, só enquanto o respectivo interruptor está ligado. */
@OptIn(ExperimentalCoroutinesApi::class, kotlinx.coroutines.FlowPreview::class)
class DiagRecorder(private val app: JancarApp, private val scope: CoroutineScope) {
    private val diag get() = app.diag

    fun start() {
        scope.launch {
            diag.enabled.map { DiagKind.Can in it }.distinctUntilChanged().collectLatest { on ->
                if (!on) return@collectLatest
                // Conexão contada: mantém o CAN aberto enquanto grava (senão só chega dado com o Painel ou o Carro abertos).
                app.canBus.connect()
                try {
                    coroutineScope {
                        val can = app.canBus
                        fun l(s: String) = diag.log(DiagKind.Can, s)
                        can.rawSink = { l(it) }
                        app.carService.rawSink = { l(it) }
                        launch { can.connected.collect { l("conexão CAN: ${if (it) "conectado" else "desconectado"}") } }
                        launch { can.dashboard.sample(1_000).distinctUntilChanged().collect { it?.let { d -> l("painel $d") } } }
                        launch { can.cabin.collect { it?.let { d -> l("cabine $d") } } }
                        launch { can.lights.collect { it?.let { d -> l("luzes $d") } } }
                        launch { can.steering.collect { it?.let { d -> l("volante-can $d") } } }
                        launch { can.radar.sample(1_000).distinctUntilChanged().collect { it?.let { d -> l("radar $d") } } }
                        launch { app.carService.state.sample(500).distinctUntilChanged().collect { l("icar luzes=[${DiagFormat.lights(it.lightMask)}] fio-farol=${it.headlightOn} ré=${it.reverseOn} portas=[${DiagFormat.doors(it.doorMask)}] $it") } }
                        awaitCancellation()
                    }
                } finally {
                    app.canBus.rawSink = null
                    app.carService.rawSink = null
                    app.canBus.disconnect()
                }
            }
        }
        scope.launch {
            diag.enabled.map { DiagKind.Obd in it }.distinctUntilChanged().collectLatest { on ->
                if (!on) return@collectLatest
                app.obd.trace.reset()
                var lastSupported: Set<Int>? = null
                app.obd.live.sample(1_000).distinctUntilChanged().collect { v ->
                    if (v.supported != lastSupported) {
                        lastSupported = v.supported
                        diag.log(DiagKind.Obd, "PIDs suportados: ${v.supported.sorted().joinToString(" ") { "%02X".format(it) }}")
                    }
                    diag.log(
                        DiagKind.Obd,
                        "status=${v.status} problema=${v.problem} vel=${v.speedKmh} giro=${v.rpm} água=${v.coolantC} óleo=${v.oilC} " +
                            "bateria=${v.batteryV} pedal=${v.throttlePct} L/h=${v.litersPerHour} km/L=${v.kmPerLiter} etanol=${v.ethanolPercent}",
                    )
                }
            }
        }
    }
}
