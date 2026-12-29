package com.rocha.jancarlauncher.ui.components

import android.view.SoundEffectConstants
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

/** Liga o clique sonoro dos botões (Ajustes › Aparência); entregue pelo AppRoot. */
val LocalClickSound = compositionLocalOf { false }

/** Devolve [onClick] tocando o som de clique do Android antes, se a opção estiver ligada. */
@Composable
internal fun withClickSound(onClick: () -> Unit): () -> Unit {
    val on = LocalClickSound.current
    val view = LocalView.current
    return remember(on, view, onClick) {
        if (!on) onClick else { { view.playSoundEffect(SoundEffectConstants.CLICK); onClick() } }
    }
}
