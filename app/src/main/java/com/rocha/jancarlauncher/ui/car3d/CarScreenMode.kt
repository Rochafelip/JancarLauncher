package com.rocha.jancarlauncher.ui.car3d

import com.rocha.jancarlauncher.profile.CarProfile

/** Qual tela do carro abrir: a do Fox do dono (intocada) ou a genérica, com a foto e a escala do perfil. */
enum class CarScreenMode {
    Fox, Generic;

    companion object {
        fun of(p: CarProfile?): CarScreenMode = if (p?.id == "fox") Fox else Generic

        fun title(p: CarProfile?): String = when {
            p == null -> "CARRO"
            p.id == "fox" -> "FOX"
            else -> p.name.uppercase()
        }
    }
}
