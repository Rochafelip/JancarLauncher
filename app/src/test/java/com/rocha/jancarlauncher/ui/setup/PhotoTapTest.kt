package com.rocha.jancarlauncher.ui.setup

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import org.junit.Assert.*
import org.junit.Test

class PhotoTapTest {
    private val box = Size(400f, 400f)

    @Test fun tap_insideLetterboxed_mapsToImage() {
        // Imagem 200×100 numa caixa 400×400: ocupa 400×200, de y=100 a y=300.
        val f = PhotoTap.toFraction(Offset(200f, 200f), 200, 100, box)!!
        assertEquals(0.5f, f.x, 0.001f); assertEquals(0.5f, f.y, 0.001f)
    }

    @Test fun tap_inBorder_isNull() = assertNull(PhotoTap.toFraction(Offset(200f, 10f), 200, 100, box))

    @Test fun tap_exactCorner_isZeroZero() {
        val f = PhotoTap.toFraction(Offset(0f, 100f), 200, 100, box)!!
        assertEquals(0f, f.x, 0f); assertEquals(0f, f.y, 0f)
    }

    @Test fun invalidImage_isNull() = assertNull(PhotoTap.toFraction(Offset(10f, 10f), 0, 0, box))
}
