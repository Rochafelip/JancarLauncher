package com.rocha.jancarlauncher.ui.setup

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.rocha.jancarlauncher.ui.car3d.CarPhoto

/** Converte um toque na caixa onde a foto é mostrada (ajustada, com bordas) em fração 0..1 da imagem. */
object PhotoTap {
    /** `null` se o toque cai fora da imagem (nas bordas) ou a imagem é inválida. */
    fun toFraction(tap: Offset, imageW: Int, imageH: Int, box: Size): Offset? {
        if (imageW <= 0 || imageH <= 0 || box.width <= 0f || box.height <= 0f) return null
        val (origin, size) = CarPhoto.fit(imageW, imageH, box)
        val x = (tap.x - origin.x) / size.width
        val y = (tap.y - origin.y) / size.height
        if (x < 0f || x > 1f || y < 0f || y > 1f) return null
        return Offset(x, y)
    }
}
