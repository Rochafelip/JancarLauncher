package com.rocha.jancarlauncher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.rocha.jancarlauncher.launch.ContextSettingsStarter
import com.rocha.jancarlauncher.launch.PackageGateway
import com.rocha.jancarlauncher.launch.SystemSettingsOpener
import com.rocha.jancarlauncher.profile.LocalActiveProfile
import com.rocha.jancarlauncher.profile.ProfileMigration
import com.rocha.jancarlauncher.ui.UiActions
import com.rocha.jancarlauncher.ui.drawer.DrawerCatalog
import com.rocha.jancarlauncher.ui.drawer.DrawerScreen
import com.rocha.jancarlauncher.ui.theme.JancarTheme
import com.rocha.jancarlauncher.ui.theme.UiScale
import com.rocha.jancarlauncher.ui.theme.UiScaleProvider

/**
 * Prévia só de debug da Gaveta, com apps instalados de mentira. O estilo (Atual|Grade) vem das preferências:
 * `ThemeSetActivity --es style drawer=Grade` antes.
 * `adb shell am start -f 0x10008000 -n com.rocha.jancarlauncher/.DrawerPreviewActivity [--es apps none|some|all]
 *  [--es size Normal|Grande|Extra] [--ez light true] [--ei top 66]`
 */
class DrawerPreviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as JancarApp
        val light = intent.getBooleanExtra("light", false)
        val top = intent.getIntExtra("top", 0)
        val pkgs = DrawerCatalog.entries.mapNotNull { it.target?.pkg }
        val installed: Set<String> = when (intent.getStringExtra("apps")) {
            "all" -> pkgs.toSet()
            "some" -> pkgs.filterIndexed { i, _ -> i % 3 == 0 }.toSet()
            else -> emptySet()
        }
        val gateway = object : PackageGateway {
            override fun isInstalled(pkg: String) = pkg in installed
            override fun isEnabled(pkg: String) = pkg in installed
        }
        val actions = UiActions(this, app.launchController, SystemSettingsOpener(ContextSettingsStarter(this)))
        setContent {
            Box(Modifier.padding(top = top.dp)) {
                UiScaleProvider(UiScale.Size.fromName(intent.getStringExtra("size"))) {
                    androidx.compose.runtime.CompositionLocalProvider(LocalActiveProfile provides ProfileMigration.foxProfile()) {
                        JancarTheme(dark = !light) {
                            DrawerScreen(isDark = !light, gateway = gateway, actions = actions, onBack = {})
                        }
                    }
                }
            }
        }
    }
}
