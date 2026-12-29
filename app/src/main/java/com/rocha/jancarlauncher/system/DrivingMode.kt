package com.rocha.jancarlauncher.system

import com.rocha.jancarlauncher.ui.nav.Screen

/**
 * Modo "Dirigindo" (A8 da auditoria): com o carro andando, as telas de configuração e diagnóstico ficam travadas.
 * Entra a [ENTER_KMH] e só sai abaixo de [EXIT_KMH] (histerese: a leitura oscila perto do limite). Sem velocidade
 * (OBD desconectado) não se sabe, então não trava.
 */
class DrivingMode {
    var driving = false
        private set

    fun update(speedKmh: Float?): Boolean {
        driving = when {
            speedKmh == null -> false
            driving -> speedKmh >= EXIT_KMH
            else -> speedKmh >= ENTER_KMH
        }
        return driving
    }

    companion object {
        const val ENTER_KMH = 8f
        const val EXIT_KMH = 3f
        private val LOCKED = setOf(Screen.Settings, Screen.Obd, Screen.Wallpaper)
        fun locks(screen: Screen): Boolean = screen in LOCKED
    }
}
