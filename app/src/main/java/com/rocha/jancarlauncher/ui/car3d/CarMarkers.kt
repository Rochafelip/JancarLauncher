package com.rocha.jancarlauncher.ui.car3d

import androidx.compose.ui.geometry.Offset

/**
 * Pontos que o cliente tocou na foto do carro dele, em fração 0..1 da imagem. Qualquer um pode faltar
 * ("não aparece na foto"). [toSpec] vira o desenho de luzes e balões da tela do carro.
 */
data class CarMarkers(
    val head: Offset?,
    val fog: Offset?,
    val turnLeft: Offset?,
    val turnRight: Offset?,
    val doors: Map<CarPhoto.Door, Offset>,
) {
    /** Nada marcado (o cliente pulou tudo). */
    fun isEmpty(): Boolean = head == null && fog == null && turnLeft == null && turnRight == null && doors.isEmpty()

    fun toSpec(): CarPhoto.Spec = CarPhoto.Spec(
        head = listOfNotNull(head?.let { glow(it, HEAD_R) }),
        fog = listOfNotNull(fog?.let { glow(it, FOG_R) }),
        turnLeft = listOfNotNull(turnLeft?.let { glow(it, TURN_R) }),
        turnRight = listOfNotNull(turnRight?.let { glow(it, TURN_R) }),
        doors = CarPhoto.Door.values().associateWith { d -> doors[d]?.let(::clamp) ?: fallbackAnchor(d) },
        provisional = false,
    )

    companion object {
        const val HEAD_R = 0.020f
        const val FOG_R = 0.014f
        const val TURN_R = 0.012f

        /** Porta sem marca: balão no topo da foto, espalhado, para a porta aberta nunca ficar sem aviso. */
        fun fallbackAnchor(d: CarPhoto.Door) = Offset(0.15f + 0.14f * d.ordinal, 0.08f)

        private fun clamp(o: Offset) = Offset(o.x.coerceIn(0f, 1f), o.y.coerceIn(0f, 1f))
        private fun glow(o: Offset, r: Float) = clamp(o).let { CarPhoto.Glow(it.x, it.y, r) }
    }
}
