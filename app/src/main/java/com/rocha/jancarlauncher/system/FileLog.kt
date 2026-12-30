package com.rocha.jancarlauncher.system

import java.io.File

/**
 * Registro em arquivo com rotação: `log-0.txt` é o atual, `log-1.txt`… os mais velhos (no máximo [files] arquivos de
 * [maxFileBytes] cada). Sobrevive ao reinício do app. Nunca lança: o log não pode derrubar o app.
 */
class FileLog(private val dir: File, private val maxFileBytes: Long = 256 * 1024, private val files: Int = 3, private val prefix: String = "log") {
    private fun file(i: Int) = File(dir, "$prefix-$i.txt")

    @Synchronized
    fun append(line: String) {
        runCatching {
            dir.mkdirs()
            val bytes = line.length + 1
            val cur = file(0)
            if (cur.exists() && cur.length() + bytes > maxFileBytes) rotate()
            file(0).appendText(line + "\n")
        }
    }

    @Synchronized
    fun readAll(): List<String> = runCatching {
        (files - 1 downTo 0).flatMap { i -> file(i).takeIf { it.isFile }?.readLines().orEmpty() }
    }.getOrDefault(emptyList())

    private fun rotate() {
        file(files - 1).delete()
        for (i in files - 2 downTo 0) file(i).takeIf { it.exists() }?.renameTo(file(i + 1))
    }
}
