package com.rocha.jancarlauncher.ui.nav

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocha.jancarlauncher.ui.settings.SettingsButton
import com.rocha.jancarlauncher.ui.theme.JTheme
import com.rocha.jancarlauncher.ui.theme.JancarType

/** Tela mostrada no lugar de Ajustes, OBD e Papel de parede enquanto o carro anda (ver [com.rocha.jancarlauncher.system.DrivingMode]). */
@Composable
fun DrivingLockScreen(onHome: () -> Unit, onPassenger: () -> Unit) {
    val c = JTheme.colors
    Box(Modifier.fillMaxSize().background(c.bg), contentAlignment = Alignment.Center) {
        Column(Modifier.widthIn(max = 560.dp), verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            BasicText("Disponível com o carro parado", style = JancarType.tileLabel.copy(color = c.fg, fontSize = 28.sp))
            BasicText(
                "Ajustes, OBD e papel de parede pedem atenção demais para usar andando.",
                style = JancarType.body.copy(color = c.muted, textAlign = androidx.compose.ui.text.style.TextAlign.Center),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SettingsButton("Voltar à Home", onHome, accent = true)
                SettingsButton("Sou passageiro", onPassenger)
            }
        }
    }
}
