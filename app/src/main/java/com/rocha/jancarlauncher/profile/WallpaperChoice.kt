package com.rocha.jancarlauncher.profile

import androidx.compose.runtime.staticCompositionLocalOf

/** Um fundo pronto em degradê (cores ARGB, de cima para baixo). */
data class WallpaperPreset(val id: String, val label: String, val top: Long, val bottom: Long)

/**
 * Papel de parede escolhido pelo usuário (pedido do dono, 2026-12-25), separado da foto do carro do perfil. Guardado como
 * texto em `SettingsStore.wallpaper`: `null` = a foto do carro (o de sempre), `grad:<id>` = degradê pronto, `solid` = cor lisa do
 * tema, `file:wallpaper-<n>.<ext>` = foto do próprio usuário em `filesDir/profile/`.
 */
object WallpaperChoice {
    const val SOLID = "solid"
    private const val GRAD = "grad:"
    private const val FILE = "file:wallpaper-"

    val presets = listOf(
        WallpaperPreset("grafite", "Grafite", 0xFF2B2F38, 0xFF0A0B0F),
        WallpaperPreset("aco", "Azul-aço", 0xFF2E4A66, 0xFF0A0B0F),
        WallpaperPreset("noite", "Noite", 0xFF142347, 0xFF05060A),
        WallpaperPreset("prata", "Prata", 0xFF70757D, 0xFF1A1C21),
        WallpaperPreset("vinho", "Vinho", 0xFF52222E, 0xFF0A0B0F),
        WallpaperPreset("floresta", "Floresta", 0xFF214034, 0xFF08100C),
    )

    fun gradient(id: String) = GRAD + id

    /** O degradê da escolha; id desconhecido (removido numa versão nova) = null, e a tela cai na foto do carro. */
    fun preset(choice: String?): WallpaperPreset? =
        choice?.takeIf { it.startsWith(GRAD) }?.removePrefix(GRAD)?.let { id -> presets.firstOrNull { it.id == id } }

    fun isSolid(choice: String?) = choice == SOLID

    /** Nome do arquivo da foto do usuário (dentro de `filesDir/profile/`), ou null se a escolha não é uma foto. */
    fun userFileName(choice: String?): String? = choice?.takeIf { it.startsWith(FILE) }?.removePrefix("file:")

    fun fileChoice(name: String) = "file:$name"

    /** Nome novo a cada troca: o painter guarda a imagem pelo nome, e o mesmo nome mostraria a foto antiga. */
    fun newFileName(extension: String, nowMs: Long) = "wallpaper-$nowMs.${extension.lowercase()}"
}

/** Escolha do papel de parede para a árvore de telas (null = a foto do carro). Fornecida pelo `AppRoot`. */
val LocalWallpaperChoice = staticCompositionLocalOf<String?> { null }
