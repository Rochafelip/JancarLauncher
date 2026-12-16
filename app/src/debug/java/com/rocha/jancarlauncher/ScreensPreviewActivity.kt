package com.rocha.jancarlauncher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.rocha.jancarlauncher.profile.LocalActiveProfile
import com.rocha.jancarlauncher.profile.ProfileMigration
import com.rocha.jancarlauncher.ui.components.PhotoBackdrop
import com.rocha.jancarlauncher.ui.dash.PricePanel
import com.rocha.jancarlauncher.ui.dash.SpeedLimitPanel
import com.rocha.jancarlauncher.ui.home.BrightnessPanel
import com.rocha.jancarlauncher.ui.home.ClockInfo
import com.rocha.jancarlauncher.ui.home.HomeLayout
import com.rocha.jancarlauncher.ui.home.ThemePicker
import com.rocha.jancarlauncher.ui.home.ThemePreset
import com.rocha.jancarlauncher.ui.settings.CrashReportSection
import com.rocha.jancarlauncher.ui.theme.JTheme
import com.rocha.jancarlauncher.ui.theme.JancarTheme
import com.rocha.jancarlauncher.ui.theme.UiScale
import com.rocha.jancarlauncher.ui.theme.UiScaleProvider
import com.rocha.jancarlauncher.ui.welcome.WelcomeScreen

/**
 * Prévia só de debug das telas pequenas, com estado falso (nada vai para as preferências reais).
 * `adb shell am start -f 0x10008000 -n com.rocha.jancarlauncher/.ScreensPreviewActivity --es screen
 *  brilho|limite|preco|erros|galeria|boasvindas [--es size Normal|Grande|Extra] [--ez light true] [--ei top 66]`
 * (`erros` grava 3 falhas falsas no registro do app: só no emulador). A tela apagada é preta e não tem o que ver.
 */
class ScreensPreviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as JancarApp
        val screen = intent.getStringExtra("screen").orEmpty()
        val light = intent.getBooleanExtra("light", false)
        val top = intent.getIntExtra("top", 0)
        if (screen == "erros" && app.crashes.list().isEmpty()) {
            val now = System.currentTimeMillis()
            listOf(
                "java.lang.IllegalStateException: cursor fechado ao rolar a lista de viagens",
                "java.lang.NullPointerException: perfil ativo nulo ao abrir a tela do carro",
                "android.os.DeadObjectException",
            ).forEachIndexed { i, msg ->
                app.crashes.write(now - i * 3_600_000L, "2.12.0", RuntimeException(msg), listOf("obd: conectado", "aa: Home aberta"))
            }
        }
        setContent {
            Box(Modifier.padding(top = top.dp)) {
                UiScaleProvider(UiScale.Size.fromName(intent.getStringExtra("size"))) {
                    CompositionLocalProvider(LocalActiveProfile provides ProfileMigration.foxProfile()) {
                        JancarTheme(dark = !light) {
                            Box(Modifier.fillMaxSize().background(JTheme.colors.bg)) {
                                when (screen) {
                                    "brilho" -> {
                                        PhotoBackdrop(dim = 0.84f)
                                        var pct by remember { mutableIntStateOf(60) }
                                        BrightnessPanel(pct, { pct = it }, {}, Modifier.align(Alignment.TopEnd).padding(top = 146.dp, end = 64.dp))
                                    }
                                    "limite" -> {
                                        PhotoBackdrop(dim = 0.86f)
                                        SpeedLimitPanel(110, {}, {})
                                    }
                                    "preco" -> {
                                        PhotoBackdrop(dim = 0.86f)
                                        PricePanel(589, 389, { _, _ -> }, {})
                                    }
                                    "erros" -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(32.dp)) { CrashReportSection() }
                                    "galeria" -> ThemePicker(ThemePreset.of(HomeLayout.Atual), {}, {})
                                    "boasvindas" -> WelcomeScreen(ClockInfo("19:37", "Quarta-feira, 16 de dezembro"), {})
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
