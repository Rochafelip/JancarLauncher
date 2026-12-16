package com.rocha.jancarlauncher.ui.dash

/**
 * Tamanho da velocidade no Painel conforme a altura que sobra à faixa do meio ([areaDp]; sobra pouco no Tamanho Extra
 * com a faixa de aviso/SHIFT acesa). Com folga: 156 sp e "km/h" + marcha embaixo (como sempre foi). Sem folga para
 * os dois empilhados ([gearBeside]): o número encolhe até 56 sp e "km/h" + marcha ficam ao lado dele, para a faixa
 * não cobri-los. [cards] = modo de cartões (tema claro dos pacotes D e F), que soma 20 dp de margem vertical.
 */
class SpeedArea private constructor(val speedSp: Int, val gearBeside: Boolean) {
    companion object {
        private const val GEAR_DP = 64f
        private const val CARD_MARGIN_DP = 20f
        private const val FLOOR_STACKED_SP = 72f
        /** Folga entre o número e a marcha: medido no Grande a faixa tem ~219 dp, e sem ela a marcha saía cortada embaixo. */
        private const val STACK_SLACK_DP = 8f

        fun of(areaDp: Float, cards: Boolean): SpeedArea {
            val margin = if (cards) CARD_MARGIN_DP else 0f
            val beside = areaDp < FLOOR_STACKED_SP + GEAR_DP + margin
            val sp = if (beside) (areaDp - 8f - margin).coerceIn(56f, 156f) else (areaDp - GEAR_DP - margin - STACK_SLACK_DP).coerceIn(FLOOR_STACKED_SP, 156f)
            return SpeedArea(sp.toInt(), beside)
        }
    }
}

/**
 * Tamanho do giro: o menor entre o que a altura da faixa do meio permite e o que a largura da coluna aguenta para 4
 * algarismos sem quebrar a linha (no Extra, "2400" virava "240" / "0"). [colWidthDp] = largura da coluna do giro.
 */
object RpmArea {
    private const val MIN_SP = 32

    fun sp(areaDp: Float, colWidthDp: Float, cards: Boolean): Int {
        val byHeight = (areaDp - 44f - (if (cards) 20f else 0f)).coerceIn(40f, 84f)
        val byWidth = colWidthDp / 2.75f
        return minOf(byHeight, byWidth).toInt().coerceAtLeast(MIN_SP)
    }
}

/** Com a faixa do meio baixa (aviso/SHIFT ligado, Tamanho Extra) o bloco de consumo usa a versão compacta. */
object ConsumptionSize {
    fun compact(areaDp: Float): Boolean = areaDp < 200f
}
