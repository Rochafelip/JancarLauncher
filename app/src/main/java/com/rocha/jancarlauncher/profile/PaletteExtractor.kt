package com.rocha.jancarlauncher.profile

import kotlin.math.ceil
import kotlin.math.sqrt

/** Tira três cores de uma foto de carro. Puro (sem Bitmap): quem chama entrega os pixels ARGB. */
object PaletteExtractor {
    val DEFAULT = Palette(primary = 0xFFEEF0F2.toInt(), background = 0xFF0A0B0F.toInt(), accent = 0xFF5E9FE0.toInt())
    private const val MAX_SAMPLES = 4096

    /**
     * Amostra em grade (~4.096 pixels), histograma de 4 bits por canal. `accent` = faixa mais frequente com
     * saturação ≥ 0,35 e brilho entre 0,25 e 0,8 (senão o azul-aço padrão), clareada até contraste ≥ 3 com o fundo;
     * `background` = cor predominante escurecida; `primary` = branco ou preto com contraste ≥ 4,5 sobre o fundo.
     */
    fun extract(pixels: IntArray, width: Int, height: Int): Palette {
        if (width <= 0 || height <= 0 || pixels.size != width * height) return DEFAULT
        val step = maxOf(1, ceil(sqrt(width.toDouble() * height / MAX_SAMPLES)).toInt())
        val counts = IntArray(4096)
        var y = 0
        while (y < height) {
            var x = 0
            while (x < width) {
                val c = pixels[y * width + x]
                if ((c ushr 24) >= 128) counts[(((c shr 20) and 15) shl 8) or (((c shr 12) and 15) shl 4) or ((c shr 4) and 15)]++
                x += step
            }
            y += step
        }
        var domBin = -1; var accBin = -1
        for (i in counts.indices) {
            if (counts[i] == 0) continue
            if (domBin < 0 || counts[i] > counts[domBin]) domBin = i
            val (sat, luma) = satLuma(binColor(i))
            if (sat >= 0.35 && luma in 0.25..0.8 && (accBin < 0 || counts[i] > counts[accBin])) accBin = i
        }
        if (domBin < 0) return DEFAULT

        val dom = binColor(domBin)
        val background = scale(dom, 0.25)
        var accent = if (accBin >= 0) binColor(accBin) else DEFAULT.accent
        var n = 0
        while (ColorContrast.ratio(accent, background) < 3.0 && n++ < 30) accent = mixWhite(accent, 0.1)
        val primary = if (ColorContrast.ratio(WHITE, background) >= 4.5) WHITE else BLACK
        return Palette(primary, background, accent)
    }

    private const val WHITE = 0xFFFFFFFF.toInt()
    private const val BLACK = 0xFF000000.toInt()

    private fun binColor(i: Int) =
        (0xFF shl 24) or ((((i shr 8) and 15) * 16 + 8) shl 16) or ((((i shr 4) and 15) * 16 + 8) shl 8) or ((i and 15) * 16 + 8)

    private fun satLuma(c: Int): Pair<Double, Double> {
        val r = ((c shr 16) and 255) / 255.0; val g = ((c shr 8) and 255) / 255.0; val b = (c and 255) / 255.0
        val mx = maxOf(r, g, b); val mn = minOf(r, g, b)
        return (if (mx == 0.0) 0.0 else (mx - mn) / mx) to (0.299 * r + 0.587 * g + 0.114 * b)
    }

    private fun scale(c: Int, f: Double) = (0xFF shl 24) or
        (((((c shr 16) and 255) * f).toInt()) shl 16) or (((((c shr 8) and 255) * f).toInt()) shl 8) or ((c and 255) * f).toInt()

    private fun mixWhite(c: Int, t: Double): Int {
        fun m(v: Int) = (v + (255 - v) * t).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (m((c shr 16) and 255) shl 16) or (m((c shr 8) and 255) shl 8) or m(c and 255)
    }
}
