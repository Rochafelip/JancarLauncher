package com.rocha.jancarlauncher.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay

/** Segundos que um botão de confirmação em duas etapas fica armado (auditoria 2026-12-25, A9: 3 s era curto para o carro andando). */
const val ARM_SECONDS = 5

/**
 * Contagem regressiva de um botão armado: devolve os segundos que faltam (mostrados no próprio botão, ex. "ZERAR? 4") e chama
 * [onExpire] ao zerar, para desarmar. Fora do estado armado a contagem fica parada em [ARM_SECONDS].
 */
@Composable
fun armSecondsLeft(armed: Boolean, onExpire: () -> Unit): Int {
    var left by remember { mutableIntStateOf(ARM_SECONDS) }
    val expire by rememberUpdatedState(onExpire)
    LaunchedEffect(armed) {
        if (armed) {
            left = ARM_SECONDS
            while (left > 0) { delay(1_000); left-- }
            expire()
        }
    }
    return left
}
