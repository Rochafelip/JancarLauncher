package com.rocha.jancarlauncher.profile

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.rocha.jancarlauncher.R
import com.rocha.jancarlauncher.ui.theme.JTheme
import java.io.File

/** Fundo das telas: o papel de parede escolhido nos Ajustes (ou, sem escolha, a foto do carro do perfil ativo). */
@Composable
fun wallpaperPainter(): Painter = wallpaperPainterFor(LocalWallpaperChoice.current)

/**
 * Fundo de uma [choice] (ver [WallpaperChoice]); null = foto do perfil ativo (Home, Boas-vindas, Painel, Gaveta, galeria); sem foto
 * ou com falha cai num fundo genérico (só o perfil Fox usa a foto embutida). Foto do usuário que sumiu cai na do carro.
 */
@Composable
fun wallpaperPainterFor(choice: String?): Painter {
    val ctx = LocalContext.current
    val profile = LocalActiveProfile.current
    val dir = File(ctx.filesDir, "profile")
    val preset = WallpaperChoice.preset(choice)
    val solidBg = JTheme.colors.bg
    val userFile = WallpaperChoice.userFileName(choice)?.takeIf { File(dir, it).exists() }
    val src = userFile?.let { WallpaperChoice.fileChoice(it) }
        ?: ActiveProfile.wallpaperSource(profile) { File(dir, it.removePrefix("file:")).exists() }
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
        preset != null -> remember(preset) { gradientPainter(preset.top.toInt(), preset.bottom.toInt()) }
        WallpaperChoice.isSolid(choice) -> remember(solidBg) { val a = solidBg.toArgb(); gradientPainter(a, a) }
        bmp != null -> BitmapPainter(bmp)
        src == ActiveProfile.GENERIC -> remember { gradientPainter(0xFF232B3A.toInt(), 0xFF0A0B0F.toInt()) }
        else -> painterResource(R.drawable.home_wallpaper)
    }
}


/**
 * Degradê vertical como imagem de 2×256 px. Não usa `BrushPainter`: com `ContentScale.Crop` ele derrubava o app
 * ("Width and height must be greater than or equal to zero"), então o painter é sempre um bitmap.
 */
private fun gradientPainter(top: Int, bottom: Int): Painter {
    val h = 256
    val bmp = Bitmap.createBitmap(2, h, Bitmap.Config.ARGB_8888)
    fun mix(a: Int, b: Int, t: Float) = (a + (b - a) * t).toInt().coerceIn(0, 255)
    for (y in 0 until h) {
        val t = y / (h - 1f)
        val argb = AColor.argb(mix(AColor.alpha(top), AColor.alpha(bottom), t), mix(AColor.red(top), AColor.red(bottom), t), mix(AColor.green(top), AColor.green(bottom), t), mix(AColor.blue(top), AColor.blue(bottom), t))
        bmp.setPixel(0, y, argb); bmp.setPixel(1, y, argb)
    }
    return BitmapPainter(bmp.asImageBitmap())
}
