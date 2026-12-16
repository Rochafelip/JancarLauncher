package com.rocha.jancarlauncher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.rocha.jancarlauncher.ui.setup.SetupScreen
import com.rocha.jancarlauncher.ui.setup.SetupStep
import com.rocha.jancarlauncher.ui.theme.JancarTheme
import com.rocha.jancarlauncher.ui.theme.UiScale
import com.rocha.jancarlauncher.ui.theme.UiScaleProvider
import java.io.File

/**
 * Prévia do assistente de configuração (só debug), num passo à escolha e com uma foto de exemplo (a do Fox, sem fundo).
 * `adb shell am start -f 0x10008000 -n com.rocha.jancarlauncher/.SetupPreviewActivity [--es step Nome|Foto|Marcas|Paleta|Combustivel|Adaptador|Permissoes] [--ez nophoto true] [--es size Extra] [--ez light true]`
 * "Concluir" grava um perfil de verdade: use só no emulador.
 */
class SetupPreviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val light = intent.getBooleanExtra("light", false)
        val step = SetupStep.entries.firstOrNull { it.name == intent.getStringExtra("step") } ?: SetupStep.Nome
        val photo = if (intent.getBooleanExtra("nophoto", false)) null else File(cacheDir, "setup-preview.png").also { f ->
            if (!f.exists()) assets.open("car/photo.png").use { i -> f.outputStream().use { o -> i.copyTo(o) } }
        }
        setContent {
            UiScaleProvider(UiScale.Size.fromName(intent.getStringExtra("size"))) {
                JancarTheme(dark = !light) { SetupScreen(onDone = { finish() }, onSkip = { finish() }, startStep = step, startPhoto = photo) }
            }
        }
    }
}
