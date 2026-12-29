package com.rocha.jancarlauncher.ui.dash

import androidx.compose.runtime.mutableIntStateOf

/**
 * Ponto de troca de marcha de cada modo, ajustável no Painel (segurar o botão do modo). Guardado em estado do Compose,
 * então as telas que leem [DashModel.DriveMode.shiftRpm] redesenham quando muda; quem não é Compose (faixa sobre o AA)
 * lê o valor atual. Salvo em `SettingsStore` e carregado no `JancarApp`.
 */
object ShiftPoints {
    const val MIN_RPM = 2000
    const val MAX_RPM = 6500
    const val STEP_RPM = 100

    private val daily = mutableIntStateOf(3000)
    private val sport = mutableIntStateOf(3850)

    fun of(mode: DashModel.DriveMode): Int = (if (mode == DashModel.DriveMode.Sport) sport else daily).intValue

    fun set(mode: DashModel.DriveMode, rpm: Int) {
        (if (mode == DashModel.DriveMode.Sport) sport else daily).intValue = clamp(rpm)
    }

    fun reset(mode: DashModel.DriveMode) = set(mode, mode.defaultShiftRpm)

    /** Limita à faixa permitida (o padrão do Bravo, 3850, não é múltiplo de 100: não arredonda). */
    fun clamp(rpm: Int): Int = rpm.coerceIn(MIN_RPM, MAX_RPM)

    fun step(rpm: Int, delta: Int): Int = clamp(rpm + delta)
}
