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

/** Ajustes › Aparência › Clique sonoro: um "tic" a cada toque, para saber que o botão pegou sem olhar para a tela. */
@Composable
fun ClickSoundSection() {
    val app = LocalContext.current.applicationContext as JancarApp
    val c = JTheme.colors
    val on by app.settings.clickSound.collectAsState(initial = false)
    val scope = rememberCoroutineScope()
    SettingsCard("Clique sonoro") {
        BasicText(
            "Um clique a cada toque. Precisa dos sons de toque do Android ligados.",
            style = JancarType.body.copy(color = c.muted),
        )
        SettingsToggle(on, onChange = { scope.launch { app.settings.setClickSound(it) } })
    }
}
