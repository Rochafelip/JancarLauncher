package com.rocha.jancarlauncher

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.rocha.jancarlauncher.ui.settings.*
import com.rocha.jancarlauncher.ui.theme.JancarTheme
import com.rocha.jancarlauncher.ui.theme.UiScale
import com.rocha.jancarlauncher.ui.theme.UiScaleProvider

/**
 * Prévia dos Ajustes (só debug) com as mesmas seções do AppRoot.
 * `adb shell am start -f 0x10008000 -n com.rocha.jancarlauncher/.SettingsPreviewActivity [--es size Normal|Grande|Extra] [--ez light true]`
 */
class SettingsPreviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val light = intent.getBooleanExtra("light", false)
        setContent {
            UiScaleProvider(UiScale.Size.fromName(intent.getStringExtra("size"))) {
                JancarTheme(dark = !light) {
                    var tab by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(intent.getIntExtra("tab", 0)) }
                    SettingsScreen(
                        tab = tab, onTabChange = { tab = it },
                        onBack = { finish() },
                        sections = listOf(
                            SettingsEntry.Group("Aparência"),
                            SettingsEntry.Card { ThemeSection(themeLabel = "A · Atual", onOpenThemes = {}) },
                            SettingsEntry.Card { UiSizeSection() },
                            SettingsEntry.Group("Carro"),
                            SettingsEntry.Card { ObdSection(onOpen = {}) },
                            SettingsEntry.Card { MusicResumeSection() },
                            SettingsEntry.Card { AaSafeModeSection() },
                            SettingsEntry.Card { SetupSection(onOpen = {}) },
                            SettingsEntry.Card { WheelKeysSection() },
                            SettingsEntry.Card { DiagLogSection() },
                            SettingsEntry.Group("Sistema"),
                            SettingsEntry.Card { AndroidSettingsSection(onOpen = {}) },
                            SettingsEntry.Card { UpdateSection() },
                            SettingsEntry.Card { CrashReportSection() },
                            SettingsEntry.Group("Monitor"),
                            SettingsEntry.Card { MonitorSection() },
                        ),
                    )
                }
            }
        }
    }
}
