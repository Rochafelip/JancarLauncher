package com.rocha.jancarlauncher.ui.home

/** Medidas dos botões do topo da Home: nunca menores que [MIN_DP] (alvo de toque para uso dirigindo). */
object TopButtonMetrics {
    const val MIN_DP = 56f
    private const val IN_GROUP_DP = 5f
    private const val BETWEEN_GROUPS_DP = 13f

    fun clamp(sizeDp: Float): Float = maxOf(sizeDp, MIN_DP)

    /** Largura da fileira horizontal: 6 botões em 4 grupos [1,2,2,1]. */
    fun rowWidthDp(sizeDp: Float): Float = 6 * sizeDp + 2 * IN_GROUP_DP + 3 * BETWEEN_GROUPS_DP
}
