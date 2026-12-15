package com.rocha.jancarlauncher.overlay

import com.rocha.jancarlauncher.boot.RestartPolicy

/**
 * Regras para o launcher não atrapalhar o Android Auto/CarPlay (relato do dono, 2026-12-15: o Waze no AA saía depois
 * de ~2 min). Puras, testáveis. Quem está na frente vem do [AutoOverlay.foregroundPackage] (`null` = sem permissão de uso).
 */
object AaGuard {
    private const val SLOW_POLL_MS = 5_000L
    private const val NORMAL_POLL_MS = 1_000L

    fun isProjection(pkg: String?): Boolean = pkg != null && pkg in OverlayPolicy.TARGETS

    /** Modo seguro com a projeção na frente consulta devagar; nos outros casos, o ritmo normal. */
    fun pollMs(safeMode: Boolean, foreground: String?): Long =
        if (safeMode && isProjection(foreground)) SLOW_POLL_MS else NORMAL_POLL_MS

    /** Modo seguro: nada de faixa por cima da projeção. */
    fun overlayAllowed(safeMode: Boolean, foreground: String?): Boolean = !(safeMode && isProjection(foreground))

    /**
     * Depois de um crash: com a projeção na frente a Home não é reaberta (seria puxada por cima e derrubaria a sessão),
     * e a tentativa nem entra no limite do [RestartPolicy]. Fora da projeção vale o limite de sempre.
     */
    fun shouldReopenAfterCrash(foreground: String?, policy: RestartPolicy, nowMs: Long): Boolean =
        !isProjection(foreground) && policy.allow(nowMs)
}
