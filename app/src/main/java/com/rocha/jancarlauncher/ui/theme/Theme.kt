package com.rocha.jancarlauncher.ui.theme

import androidx.compose.ui.graphics.toArgb

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp

object JTheme {
    val colors: JancarColors
        @Composable get() = LocalJancarColors.current
}

object Dimens {
    /** Toque mínimo (spec: ≥ 44 dp; usamos 48). */
    val MinTouch = 48.dp
    /** Altura dos chips de atalho da Home: alvo de toque para uso dirigindo (56–64 dp). */
    val ChipHeight = 60.dp
    /** Botões do canto superior direito da Home (tema, brilho, gaveta, Painel, apagar tela): mesmo alvo dos chips. */
    val TopButton = 60.dp
    val TopButtonIcon = 30.dp
    /** Card "Tocando agora" da Home (pedido do usuário, 2026-11-07: "muito pequeno"). */
    val NowPlayingArt = 76.dp
    val TransportButton = 60.dp
    val TransportIcon = 30.dp
    val TransportAccent = 64.dp
    val TransportAccentIcon = 32.dp
    val RadiusButton = 14.dp
    val RadiusTile = 22.dp
    val RadiusAppTile = 18.dp
    val RadiusCard = 20.dp
    val RadiusPanel = 16.dp
}

@Composable
fun JancarTheme(dark: Boolean, content: @Composable () -> Unit) {
    val profile = com.rocha.jancarlauncher.profile.LocalActiveProfile.current
    val base = if (dark) DarkColors else LightColors
    // Só o acento vem do perfil (ajustado ao contraste com o fundo do tema); fundo e superfícies seguem os tokens.
    val colors = androidx.compose.runtime.remember(dark, profile) {
        com.rocha.jancarlauncher.profile.ActiveProfile.accentFor(profile, base.bg.toArgb())
            ?.let { base.copy(accent = androidx.compose.ui.graphics.Color(it)) } ?: base
    }
    CompositionLocalProvider(
        LocalJancarColors provides colors,
        content = content,
    )
}
