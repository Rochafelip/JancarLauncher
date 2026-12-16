package com.rocha.jancarlauncher.ui.drawer

import com.rocha.jancarlauncher.launch.Kind
import org.junit.Assert.assertEquals
import org.junit.Test

class DrawerTagTest {
    @Test fun ausenteDizNaoInstalado() = assertEquals("Não instalado", DrawerTag.of(false, Kind.App))
    @Test fun ausenteIgnoraOTipo() = assertEquals("Não instalado", DrawerTag.of(false, Kind.System))
    @Test fun appInstalado() = assertEquals("App", DrawerTag.of(true, Kind.App))
    @Test fun sistemaInstalado() = assertEquals("Sistema", DrawerTag.of(true, Kind.System))
}
