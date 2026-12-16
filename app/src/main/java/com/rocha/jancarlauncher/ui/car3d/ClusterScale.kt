package com.rocha.jancarlauncher.ui.car3d

/**
 * Escala dos relógios da tela do carro: giro máximo (em milhares), onde começa a faixa vermelha (em milhares) e a
 * velocidade máxima. O padrão [FOX] é o painel do Fox, então um perfil sem escala fica como era.
 */
data class ClusterScale(val rpmMaxK: Int, val redFromK: Float, val speedMax: Int) {
    /** Passo dos números do velocímetro: 20 até 200, 40 acima. */
    val speedLabelStep: Int get() = if (speedMax <= 200) 20 else 40
    val speedLabels: List<Int> get() = (0..speedMax step speedLabelStep).toList()

    companion object {
        val FOX = ClusterScale(8, 6.5f, 200)

        /** Valores fora da faixa viram o mais próximo válido; zero ou negativo volta ao padrão do Fox. */
        fun sanitized(rpmMaxK: Int, redFromK: Float, speedMax: Int): ClusterScale {
            val rpm = if (rpmMaxK <= 0) FOX.rpmMaxK else rpmMaxK.coerceIn(6, 10)
            var red = if (redFromK.isNaN()) FOX.redFromK else redFromK.coerceAtLeast(3f)
            if (red >= rpm) red = rpm - 1.5f
            val speed = if (speedMax <= 0) FOX.speedMax else (Math.round(speedMax / 20f) * 20).coerceIn(160, 280)
            return ClusterScale(rpm, red, speed)
        }
    }
}
