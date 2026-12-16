package com.rocha.jancarlauncher.system

import java.io.File

sealed interface Saved {
    data class Usb(val file: File) : Saved
    data class App(val file: File) : Saved
    data class Failed(val reason: String) : Saved
}

/** Grava arquivos exportados no pendrive (ou, sem ele, na pasta do app). A parte do Android só monta as listas. */
object UsbExport {
    const val DIR = "JancarLauncher"

    /** Raízes de armazenamento removível em `/storage` (pendrive/cartão); fora `self` e `emulated`. */
    fun volumes(storage: File = File("/storage")): List<File> =
        storage.listFiles()?.filter { it.isDirectory && it.name != "self" && it.name != "emulated" }?.sortedBy { it.name }.orEmpty()

    private fun tryWrite(dir: File, name: String, content: String): File? = runCatching {
        if (!dir.isDirectory && !dir.mkdirs()) return null
        File(dir, name).also { it.writeText(content) }
    }.getOrNull()

    /** Tenta cada pasta de [usbTargets] na ordem; sem sucesso grava em [appDir]. */
    fun save(usbTargets: List<File>, appDir: File, name: String, content: String): Saved {
        usbTargets.firstNotNullOfOrNull { tryWrite(it, name, content) }?.let { return Saved.Usb(it) }
        tryWrite(appDir, name, content)?.let { return Saved.App(it) }
        return Saved.Failed("pasta do app sem acesso de escrita")
    }

    fun message(s: Saved, hadUsb: Boolean): String = when (s) {
        is Saved.Usb -> "Salvo no pendrive:\n${s.file.absolutePath}"
        is Saved.App ->
            (if (hadUsb) "Não consegui gravar no pendrive; salvo na memória do app:\n" else "Nenhum pendrive encontrado. Salvo na memória do app (conecte o pendrive e tente de novo):\n") + s.file.absolutePath
        is Saved.Failed -> "Não foi possível salvar: ${s.reason}"
    }
}
