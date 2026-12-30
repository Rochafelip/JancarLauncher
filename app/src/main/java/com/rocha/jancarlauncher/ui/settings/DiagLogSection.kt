package com.rocha.jancarlauncher.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.rocha.jancarlauncher.JancarApp
import com.rocha.jancarlauncher.system.DiagKind
import com.rocha.jancarlauncher.ui.theme.JTheme
import com.rocha.jancarlauncher.ui.theme.JancarType
import kotlinx.coroutines.delay

/**
 * Ajustes › Carro › Gravação de logs: um interruptor por tipo (volante, CAN, OBD). Ligado, o app grava na pasta de
 * logs o que chega do carro; depois, no computador, `adb pull` da pasta para analisar o que foi apertado/recebido.
 */
@Composable
fun DiagLogSection() {
    val app = LocalContext.current.applicationContext as JancarApp
    val c = JTheme.colors
    val on by app.diag.enabled.collectAsState()
    // O tamanho muda sozinho enquanto grava.
    var tick by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) { while (true) { delay(3_000); tick++ } }
    SettingsCard("Gravação de logs") {
        BasicText(
            "Ligue antes de andar com o carro. Depois leve a central ao computador: a pasta abaixo tem tudo o que foi gravado.",
            style = JancarType.body.copy(color = c.muted),
        )
        DiagKind.entries.forEach { k ->
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    BasicText(k.label, style = JancarType.panelTitle.copy(color = c.fg), modifier = Modifier.weight(1f))
                    SettingsToggle(on = k in on, onChange = { app.diag.set(k, it) })
                }
                BasicText(k.hint, style = JancarType.body.copy(color = c.faint))
                val kb = remember(tick, on) { app.diag.sizeKb(k) }
                if (kb > 0) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        BasicText("Gravado: $kb KB", style = JancarType.body.copy(color = c.muted), modifier = Modifier.weight(1f))
                        SettingsButton("Apagar", onClick = { app.diag.clear(k); tick++ })
                    }
                }
            }
        }
        BasicText("Pasta: ${app.diag.folder().path}", style = JancarType.body.copy(color = c.muted))
    }
}
