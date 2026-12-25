package com.rocha.jancarlauncher.ui.settings

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import com.rocha.jancarlauncher.ui.theme.JTheme
import com.rocha.jancarlauncher.ui.theme.JancarType

/** Ajustes › Aparência › Papel de parede: abre a tela para trocar o fundo de todas as telas. */
@Composable
fun WallpaperSection(onOpen: () -> Unit) {
    val c = JTheme.colors
    SettingsCard("Papel de parede") {
        BasicText("Troque o fundo de todas as telas: a foto do carro, uma foto sua, um degradê ou um fundo liso.", style = JancarType.body.copy(color = c.muted))
        SettingsButton("Escolher papel de parede", accent = true, onClick = onOpen)
    }
}
