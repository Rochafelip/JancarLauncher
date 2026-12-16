package com.rocha.jancarlauncher.profile

import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BrushPainter
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.rocha.jancarlauncher.R
import java.io.File

/** Foto de fundo do perfil ativo (Home, Boas-vindas, Painel, Gaveta, galeria); sem foto ou com falha cai num fundo genérico (só o perfil Fox usa a foto embutida). */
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
                src == ActiveProfile.BUILT_IN_WALLPAPER || src == ActiveProfile.GENERIC -> null
                src.startsWith("asset:") -> ctx.assets.open("profiles/" + src.removePrefix("asset:")).use { BitmapFactory.decodeStream(it) }
                else -> null
            }?.asImageBitmap()
        }.getOrNull()
    }
    return when {
        bmp != null -> BitmapPainter(bmp)
        src == ActiveProfile.GENERIC -> GENERIC_PAINTER
        else -> painterResource(R.drawable.home_wallpaper)
    }
}

private val GENERIC_PAINTER = BrushPainter(Brush.linearGradient(listOf(Color(0xFF232B3A), Color(0xFF0A0B0F))))
