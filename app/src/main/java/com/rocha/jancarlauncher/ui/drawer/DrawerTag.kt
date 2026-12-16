package com.rocha.jancarlauncher.ui.drawer

import com.rocha.jancarlauncher.launch.Kind

/** Etiqueta de cada app da Gaveta: escrita normal (não em caixa-alta, que ocupava o dobro da largura). */
object DrawerTag {
    fun of(installed: Boolean, kind: Kind): String = when {
        !installed -> "Não instalado"
        kind == Kind.App -> "App"
        else -> "Sistema"
    }
}
