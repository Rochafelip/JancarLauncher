package com.rocha.jancarlauncher.system

import android.content.Context
import java.io.File

/**
 * Grava um arquivo exportado no pendrive (raiz ou pasta do app no pendrive) e, sem ele, na memória do app;
 * devolve a mensagem para mostrar (onde o arquivo ficou). Faz E/S: chamar fora da thread principal.
 */
fun saveForUser(ctx: Context, name: String, content: String): String = runCatching {
    val vols = UsbExport.volumes()
    val onStick = ctx.getExternalFilesDirs(null).drop(1).filterNotNull().map { File(it, "viagens") }
    val targets = vols.map { File(it, UsbExport.DIR) } + onStick
    val appDir = File(ctx.getExternalFilesDir(null) ?: ctx.filesDir, "viagens")
    UsbExport.message(UsbExport.save(targets, appDir, name, content), targets.isNotEmpty())
}.getOrElse { "Não foi possível salvar: ${it.message}" }
