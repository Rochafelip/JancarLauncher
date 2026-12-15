package com.rocha.jancarlauncher.ui.settings

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.rocha.jancarlauncher.JancarApp
import com.rocha.jancarlauncher.ui.theme.JTheme
import com.rocha.jancarlauncher.ui.theme.JancarType
import kotlinx.coroutines.launch

/** Ajustes › Modo seguro do Android Auto (ligado por padrão). */
@Composable
fun AaSafeModeSection() {
    val app = LocalContext.current.applicationContext as JancarApp
    val c = JTheme.colors
    val on by app.settings.aaSafeMode.collectAsState(initial = true)
    val scope = rememberCoroutineScope()
    SettingsCard("Modo seguro do Android Auto") {
        BasicText(
            "Sem faixa por cima do Android Auto e consulta mais lenta, para ele não reiniciar. Desligue só para testar.",
            style = JancarType.body.copy(color = c.muted),
        )
        SettingsButton(if (on) "Ligado · toque para desligar" else "Desligado · toque para ligar", accent = on, onClick = {
            scope.launch { app.settings.setAaSafeMode(!on) }
        })
    }
}
