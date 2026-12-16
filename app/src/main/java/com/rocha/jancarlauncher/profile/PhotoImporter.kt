package com.rocha.jancarlauncher.profile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import java.io.File

/** Traz a foto do carro do cliente para dentro do app, já reduzida para a tela da central. */
object PhotoImporter {

    /** Cabe em [maxW]×[maxH] mantendo a proporção; nunca amplia; entrada inválida = 1×1. */
    fun targetSize(w: Int, h: Int, maxW: Int = 1024, maxH: Int = 600): Pair<Int, Int> {
        if (w <= 0 || h <= 0) return 1 to 1
        val f = minOf(1.0, maxW.toDouble() / w, maxH.toDouble() / h)
        return maxOf(1, (w * f).toInt()) to maxOf(1, (h * f).toInt())
    }

    /** Graus a girar para a foto ficar em pé, pela etiqueta EXIF de orientação (3 = 180°, 6 = 90°, 8 = 270°; o resto = 0). */
    fun rotationDegrees(exifOrientation: Int): Int = when (exifOrientation) { 3 -> 180; 6 -> 90; 8 -> 270; else -> 0 }

    /**
     * Verdade se a foto tem fundo transparente de verdade: pelo menos 2% dos pixels da amostra com alfa < 250
     * (cantos transparentes sem querer não contam).
     */
    fun hasTransparency(pixels: IntArray): Boolean {
        if (pixels.isEmpty()) return false
        val clear = pixels.count { (it ushr 24) < 250 }
        return clear * 50 >= pixels.size
    }

    /** Amostra de até ~4096 pixels numa grade, para [hasTransparency]. */
    private fun sample(b: Bitmap): IntArray {
        if (!b.hasAlpha()) return IntArray(0)
        val step = maxOf(1, Math.sqrt(b.width.toDouble() * b.height / 4096).toInt())
        val out = ArrayList<Int>()
        var y = 0
        while (y < b.height) { var x = 0; while (x < b.width) { out += b.getPixel(x, y); x += step }; y += step }
        return out.toIntArray()
    }

    /** Grava JPEG q85 (ou PNG, se a foto tem fundo transparente) em `filesDir/profile/photo-<id>.jpg`; `null` em qualquer falha (arquivo ruim, sem memória). */
    fun import(context: Context, uri: Uri, id: String): File? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val degrees = rotationDegrees(
            context.contentResolver.openInputStream(uri)?.use {
                runCatching { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1) }.getOrDefault(1)
            } ?: 1,
        )
        // Tamanho final já com a foto em pé (girada 90/270 troca largura e altura).
        val swap = degrees == 90 || degrees == 270
        val (tw, th) = if (swap) targetSize(bounds.outHeight, bounds.outWidth) else targetSize(bounds.outWidth, bounds.outHeight)
        val bw = if (swap) bounds.outHeight else bounds.outWidth
        val bh = if (swap) bounds.outWidth else bounds.outHeight
        var sample = 1
        while (bw / (sample * 2) >= tw && bh / (sample * 2) >= th) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val raw = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return null
        val decoded = if (degrees == 0) raw else Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, Matrix().apply { postRotate(degrees.toFloat()) }, true)
        val scaled = if (decoded.width > tw || decoded.height > th) Bitmap.createScaledBitmap(decoded, tw, th, true) else decoded
        val dir = File(context.filesDir, "profile").apply { mkdirs() }
        val png = hasTransparency(sample(scaled))
        val base = "photo-" + id.replace(Regex("[^A-Za-z0-9_-]"), "_")
        File(dir, base + (if (png) ".jpg" else ".png")).delete() // troca de formato: não deixa a foto antiga
        val out = File(dir, base + (if (png) ".png" else ".jpg"))
        out.outputStream().use { if (png) scaled.compress(Bitmap.CompressFormat.PNG, 100, it) else scaled.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        out
    }.getOrNull()

    /** Imagens em `Android/data/<app>/files/fotos` (o cliente copia por pendrive: a central pode não ter Galeria). */
    fun listLocal(context: Context): List<File> =
        context.getExternalFilesDir("fotos")?.listFiles { f ->
            f.isFile && f.extension.lowercase() in setOf("jpg", "jpeg", "png", "webp")
        }?.sortedBy { it.name }.orEmpty()
}
