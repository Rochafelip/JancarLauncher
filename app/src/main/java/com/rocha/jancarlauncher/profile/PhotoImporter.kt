package com.rocha.jancarlauncher.profile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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

    /** Grava JPEG q85 em `filesDir/profile/photo-<id>.jpg`; `null` em qualquer falha (arquivo ruim, sem memória). */
    fun import(context: Context, uri: Uri, id: String): File? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val (tw, th) = targetSize(bounds.outWidth, bounds.outHeight)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= tw && bounds.outHeight / (sample * 2) >= th) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return null
        val scaled = if (decoded.width > tw || decoded.height > th) Bitmap.createScaledBitmap(decoded, tw, th, true) else decoded
        val dir = File(context.filesDir, "profile").apply { mkdirs() }
        val out = File(dir, "photo-" + id.replace(Regex("[^A-Za-z0-9_-]"), "_") + ".jpg")
        out.outputStream().use { scaled.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        out
    }.getOrNull()

    /** Imagens em `Android/data/<app>/files/fotos` (o cliente copia por pendrive: a central pode não ter Galeria). */
    fun listLocal(context: Context): List<File> =
        context.getExternalFilesDir("fotos")?.listFiles { f ->
            f.isFile && f.extension.lowercase() in setOf("jpg", "jpeg", "png", "webp")
        }?.sortedBy { it.name }.orEmpty()
}
