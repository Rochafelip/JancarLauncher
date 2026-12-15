package com.rocha.jancarlauncher.ui.settings

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import com.rocha.jancarlauncher.ui.theme.JTheme
import com.rocha.jancarlauncher.ui.theme.JancarType

/** Ajustes › Carro › Refazer o assistente (nome, foto, cor, tanque). */
@Composable
fun SetupSection(onOpen: () -> Unit) {
    val c = JTheme.colors
    SettingsCard("Seu carro") {
        BasicText("Nome, foto de fundo, cor de destaque, tanque e motor.", style = JancarType.body.copy(color = c.muted))
        SettingsButton("Refazer o assistente", onClick = onOpen)
    }
}
