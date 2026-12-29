package com.rocha.jancarlauncher.profile

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import com.rocha.jancarlauncher.R
import com.rocha.jancarlauncher.ui.theme.JTheme
import java.io.File

/** U2 da auditoria: o papel de parede escolhido deixa o relógio e os rótulos legíveis? (contraste WCAG, mínimo 4,5). */
object WallpaperLegibility {
    const val MIN_CONTRAST = 4.5
    /** Opacidade do véu na cor de fundo do tema que a Home põe por cima (a mesma da prévia). */
    const val VEIL = 0.45

    /** Luminância relativa (0..1) de um pixel ARGB. */
    fun luminance(argb: Int): Double {
        fun ch(v: Int): Double { val s = v / 255.0; return if (s <= 0.03928) s / 12.92 else Math.pow((s + 0.055) / 1.055, 2.4) }
        return 0.2126 * ch((argb shr 16) and 0xFF) + 0.7152 * ch((argb shr 8) and 0xFF) + 0.0722 * ch(argb and 0xFF)
    }

    fun meanLuminance(pixels: IntArray): Double? = if (pixels.isEmpty()) null else pixels.map { luminance(it) }.average()

    fun contrast(a: Double, b: Double): Double = (maxOf(a, b) + 0.05) / (minOf(a, b) + 0.05)

    /** `true` se o texto de luminância [fg] fica abaixo de 4,5:1 sobre o fundo [photo] coberto pelo véu na cor [bg]. */
    fun isWeak(photo: Double, bg: Double, fg: Double): Boolean =
        contrast(fg, photo * (1 - VEIL) + bg * VEIL) < MIN_CONTRAST
}

private fun Bitmap.meanLuminance(): Double? {
    val w = width; val h = height
    if (w <= 0 || h <= 0) return null
    val px = IntArray(w * h)
    getPixels(px, 0, w, 0, 0, w, h)
    return WallpaperLegibility.meanLuminance(px)
}

/** `true` se o papel de parede [choice] deixa o texto do tema fraco; `null` enquanto não dá para medir. */
@Composable
fun rememberWallpaperWeak(choice: String?): Boolean {
    val ctx = LocalContext.current
    val c = JTheme.colors
    val bg = c.bg.luminance().toDouble(); val fg = c.fg.luminance().toDouble()
    val dir = File(ctx.filesDir, "profile")
    val photo = remember(choice) {
        val preset = WallpaperChoice.preset(choice)
        when {
            preset != null -> (WallpaperLegibility.luminance(preset.top.toInt()) + WallpaperLegibility.luminance(preset.bottom.toInt())) / 2
            WallpaperChoice.isSolid(choice) -> null
            else -> runCatching {
                val opts = BitmapFactory.Options().apply { inSampleSize = 16 }
                val user = WallpaperChoice.userFileName(choice)?.let { File(dir, it) }?.takeIf { it.exists() }
                val bmp = if (user != null) BitmapFactory.decodeFile(user.path, opts)
                else BitmapFactory.decodeResource(ctx.resources, R.drawable.home_wallpaper, opts)
                bmp?.meanLuminance()
            }.getOrNull()
        }
    }
    return photo != null && WallpaperLegibility.isWeak(photo, bg, fg)
}
