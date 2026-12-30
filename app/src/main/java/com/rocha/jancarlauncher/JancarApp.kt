package com.rocha.jancarlauncher

import android.app.Application
import android.content.Context
import android.os.SystemClock
import androidx.datastore.preferences.preferencesDataStore
import com.rocha.jancarlauncher.boot.CrashRestarter
import com.rocha.jancarlauncher.can.CanBusClient
import com.rocha.jancarlauncher.can.JancarCarClient
import com.rocha.jancarlauncher.media.JancarMediaClient
import com.rocha.jancarlauncher.obd.DtcCatalog
import com.rocha.jancarlauncher.obd.HealthMonitor
import com.rocha.jancarlauncher.obd.ScanHistory
import com.rocha.jancarlauncher.obd.TripStore
import com.rocha.jancarlauncher.obd.ObdClient
import com.rocha.jancarlauncher.overlay.AutoOverlay
import com.rocha.jancarlauncher.launch.LaunchController
import com.rocha.jancarlauncher.power.ScreenStateTracker
import com.rocha.jancarlauncher.power.SharedPrefsScreenOffStore
import com.rocha.jancarlauncher.power.WakeWelcomeTracker
import com.rocha.jancarlauncher.settings.SettingsStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.rocha.jancarlauncher.system.CrashStore
import com.rocha.jancarlauncher.system.RingLog
import com.rocha.jancarlauncher.system.SpeedAlarm
import java.io.File

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

class JancarApp : Application() {
    /** Eventos importantes (OBD/CAN, atualização, avisos), para o relatório de erros. */
    // O arquivo só é aberto no primeiro registro (filesDir ainda não existe quando a Application é construída).
    val fileLog: com.rocha.jancarlauncher.system.FileLog by lazy { com.rocha.jancarlauncher.system.FileLog(File(filesDir, "log")) }
    val log = RingLog(sink = { fileLog.append(it) })

    /** Crashes gravados no aparelho, lidos em Ajustes › Relatório de erros. */
    val crashes: CrashStore by lazy { CrashStore(File(filesDir, "crash")) }

    val settings: SettingsStore by lazy { SettingsStore(settingsDataStore) }

    /** Gravações de diagnóstico (volante, CAN, OBD) em `Android/data/<pacote>/files/logs`, lidas pelo adb. */
    val diag: com.rocha.jancarlauncher.system.DiagLog by lazy {
        com.rocha.jancarlauncher.system.DiagLog({ File(getExternalFilesDir(null) ?: filesDir, "logs") }, getSharedPreferences("diag_log", MODE_PRIVATE))
    }
    val launchController: LaunchController by lazy { LaunchController.create(this) }

    val wakeTracker: WakeWelcomeTracker by lazy {
        WakeWelcomeTracker(SharedPrefsScreenOffStore(this), SystemClock::elapsedRealtime)
    }

    // Instância única por processo (fase de calibração do CAN bus, ver can/VehicleInfoCard.kt).
    val canBus: CanBusClient by lazy { CanBusClient(this, log) }

    // Via principal (servico ICar da Jancar, somente leitura); instancia unica, ver can/CarStateCard.kt.
    val carService: JancarCarClient by lazy { JancarCarClient(this, log) }

    // Serviço de mídia da Jancar (faixa do app Música); instância única, conectada pelo AppRoot.
    val media: JancarMediaClient by lazy { JancarMediaClient(this, log) }

    // O que a Home sabe da mídia, para o cartão sobre o Android Auto (que não é Compose).
    val mediaBridge = com.rocha.jancarlauncher.media.MediaBridge()

    // Leitor OBD-II (ELM327 Bluetooth): consumo para o Painel; ligado pelo AppRoot o tempo todo.
    val obd: ObdClient by lazy {
        ObdClient(this, settings, log).also { c -> c.diag = diag; c.onTripFinished = { tripStore.add(it) } }
    }

    /** Escopo do app (vida do processo) para monitores que não pertencem a uma tela. */
    val appScope = com.rocha.jancarlauncher.system.appScope(log)

    // Bateria e água pelo OBD (avisos do Painel, da tela Fox e do cartão sobre o AA).
    val health: HealthMonitor by lazy { HealthMonitor(obd.live, appScope, log) }

    // Aviso sonoro acima do limite de velocidade (CAN quando aberto, senão OBD).
    val speedAlarm: SpeedAlarm by lazy { SpeedAlarm(this) }

    // Viagens anteriores (uma por ligada do carro), gravadas quando o ObdClient fecha uma.
    val tripStore: TripStore by lazy { TripStore(File(filesDir, "obd")) }

    // Scanner de falhas: últimas leituras e a tabela própria de códigos em português.
    val scanHistory: ScanHistory by lazy { ScanHistory(File(filesDir, "obd")) }
    val clearStore: com.rocha.jancarlauncher.obd.ClearStore by lazy { com.rocha.jancarlauncher.obd.ClearStore(File(filesDir, "obd")) }
    val profiles: com.rocha.jancarlauncher.profile.ProfileStore by lazy { com.rocha.jancarlauncher.profile.ProfileStore(File(filesDir, "profile")) }

    private val _activeProfile = kotlinx.coroutines.flow.MutableStateFlow<com.rocha.jancarlauncher.profile.CarProfile?>(null)

    /** Perfil do carro em uso (null = ainda sem perfil: o visual e os dados de sempre). */
    val activeProfile: kotlinx.coroutines.flow.StateFlow<com.rocha.jancarlauncher.profile.CarProfile?> get() = _activeProfile

    /** Grava o perfil, marca como ativo e aplica na hora o que não é tela (tanque, cilindrada, uso do CAN). */
    suspend fun activateProfile(p: com.rocha.jancarlauncher.profile.CarProfile) {
        profiles.save(p)
        settings.setActiveProfileId(p.id)
        applyProfile(p)
    }

    private fun applyProfile(p: com.rocha.jancarlauncher.profile.CarProfile?) {
        com.rocha.jancarlauncher.obd.FuelModel.displacementL = p?.displacementL ?: com.rocha.jancarlauncher.obd.FuelModel.DISPLACEMENT_L
        com.rocha.jancarlauncher.ui.car3d.FoxCluster.tankL = p?.tankLiters ?: com.rocha.jancarlauncher.ui.car3d.FoxCluster.FUEL_TANK_L
        canBus.enabled = p?.source != com.rocha.jancarlauncher.profile.DataSource.Obd
        _activeProfile.value = p
    }
    val dtcCatalog: DtcCatalog by lazy {
        DtcCatalog(runCatching { assets.open("obd/dtc_pt.json").bufferedReader().use { it.readText() } }.getOrDefault("{}"))
    }

    // Temperatura, RAM e CPU da central o tempo todo (Ajustes › Sistema › Monitor da central).
    val systemMonitor: com.rocha.jancarlauncher.system.SystemMonitor by lazy { com.rocha.jancarlauncher.system.SystemMonitor(this, appScope, log) { autoOverlay.foregroundPackage } }

    // Faixa do Painel por cima do Android Auto/CarPlay; ligada pelo AppRoot.
    val autoOverlay: AutoOverlay by lazy { AutoOverlay(this) }

    // Teclas do volante (aviso da central), só leitura; Ajustes › Teclas do volante.
    val wheelKeys: com.rocha.jancarlauncher.wheel.WheelKeyMonitor by lazy { com.rocha.jancarlauncher.wheel.WheelKeyMonitor(this, log, diag) }

    override fun onCreate() {
        super.onCreate()
        CrashRestarter.install(this)
        ScreenStateTracker(this, wakeTracker).register()
        speedAlarm.start()
        systemMonitor.start()
        // Ponto de troca de cada modo (ajustado no Painel): vale em todo o app, inclusive na faixa sobre o Android Auto.
        appScope.launch { settings.shiftDaily.collect { com.rocha.jancarlauncher.ui.dash.ShiftPoints.set(com.rocha.jancarlauncher.ui.dash.DashModel.DriveMode.Daily, it ?: com.rocha.jancarlauncher.ui.dash.DashModel.DriveMode.Daily.defaultShiftRpm) } }
        appScope.launch { settings.shiftSport.collect { com.rocha.jancarlauncher.ui.dash.ShiftPoints.set(com.rocha.jancarlauncher.ui.dash.DashModel.DriveMode.Sport, it ?: com.rocha.jancarlauncher.ui.dash.DashModel.DriveMode.Sport.defaultShiftRpm) } }
        wheelKeys.register()
        com.rocha.jancarlauncher.system.DiagRecorder(this, appScope).start()
        // Antes de qualquer tela: o AppRoot grava o pacote de tema na 1ª abertura e isso já contaria como "instalação antiga".
        runCatching {
            kotlinx.coroutines.runBlocking {
                com.rocha.jancarlauncher.profile.ProfileMigration.runOnce(profiles, settings)
                applyProfile(settings.activeProfileId.first()?.let { profiles.load(it) })
            }
        }
    }
}
