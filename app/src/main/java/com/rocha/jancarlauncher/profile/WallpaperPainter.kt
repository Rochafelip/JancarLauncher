package com.rocha.jancarlauncher.profile

import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.rocha.jancarlauncher.R
import java.io.File

/** Foto de fundo do perfil ativo (Home, Boas-vindas, Painel, Gaveta, galeria); qualquer falha cai na foto embutida. */
@Composable
fun wallpaperPainter(): Painter {
    val ctx = LocalContext.current
    val profile = LocalActiveProfile.current
    val dir = File(ctx.filesDir, "profile")
    val src = ActiveProfile.wallpaperSource(profile) { File(dir, it.removePrefix("file:")).exists() }
    val bmp = remember(src) {
        runCatching {
            when {
                src.startsWith("file:") -> BitmapFactory.decodeFile(File(dir, src.removePrefix("file:")).path)
                src == ActiveProfile.BUILT_IN_WALLPAPER -> null
                src.startsWith("asset:") -> ctx.assets.open("profiles/" + src.removePrefix("asset:")).use { BitmapFactory.decodeStream(it) }
                else -> null
            }?.asImageBitmap()
        }.getOrNull()
    }
    return if (bmp != null) BitmapPainter(bmp) else painterResource(R.drawable.home_wallpaper)
}
