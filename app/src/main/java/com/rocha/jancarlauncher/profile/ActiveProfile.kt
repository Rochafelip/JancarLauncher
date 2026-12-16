package com.rocha.jancarlauncher.profile

import androidx.compose.runtime.staticCompositionLocalOf

/** Perfil ativo para a árvore de telas (null = ainda sem perfil: o visual de sempre). Fornecido pelo `AppRoot`. */
val LocalActiveProfile = staticCompositionLocalOf<CarProfile?> { null }

object ActiveProfile {
    const val BUILT_IN_WALLPAPER = "asset:home_wallpaper"

    /** Fundo sem foto de carro: instalação nova, perfil sem foto ou arquivo sumido. */
    const val GENERIC = "generic"

    /** Foto do fundo: a do perfil; sem perfil, sem foto ou com o arquivo `file:` sumido vale o fundo genérico (nunca o carro do dono). */
    fun wallpaperSource(p: CarProfile?, fileExists: (String) -> Boolean): String {
        val photo = p?.photo ?: return GENERIC
        return if (photo.startsWith("file:") && !fileExists(photo)) GENERIC else photo
    }

    /**
     * Acento do perfil, ajustado para ter contraste ≥ 3 com o fundo real do tema ([themeBg], ARGB):
     * clareia no tema escuro, escurece no claro. `null` = o perfil não tem paleta (vale o azul-aço de sempre).
     */
    fun accentFor(p: CarProfile?, themeBg: Int): Int? {
        var a = p?.palette?.accent ?: return null
        val darken = ColorContrast.luminance(themeBg) > 0.5
        var n = 0
        while (ColorContrast.ratio(a, themeBg) < 3.0 && n++ < 40) a = if (darken) scale(a, 0.9) else mixWhite(a, 0.1)
        return a
    }

    private fun scale(c: Int, f: Double) = (0xFF shl 24) or
        ((((c shr 16) and 255) * f).toInt() shl 16) or ((((c shr 8) and 255) * f).toInt() shl 8) or (((c and 255) * f).toInt())

    private fun mixWhite(c: Int, t: Double): Int {
        fun m(v: Int) = (v + (255 - v) * t).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (m((c shr 16) and 255) shl 16) or (m((c shr 8) and 255) shl 8) or m(c and 255)
    }
}
