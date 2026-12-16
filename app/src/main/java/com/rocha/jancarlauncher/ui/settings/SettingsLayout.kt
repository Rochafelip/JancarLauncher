package com.rocha.jancarlauncher.ui.settings

/** Quantas colunas de cartões cabem nos Ajustes e como as linhas se agrupam. Regra pura (testada na JVM). */
object SettingsLayout {
    /** 2 colunas a partir de 720 dp de largura útil (Normal ~896 e Grande ~786 dp na central de 1024 dp); abaixo disso (tamanho Extra, ~660 dp) 1. */
    fun columns(widthDp: Float): Int = if (widthDp >= 720f) 2 else 1

    /** Agrupa os índices em linhas: cabeçalho de grupo ocupa a linha sozinho; cartões vizinhos entram de [columns] em [columns]. */
    fun rows(isGroup: List<Boolean>, columns: Int): List<List<Int>> {
        val out = mutableListOf<List<Int>>()
        var run = mutableListOf<Int>()
        fun flush() { run.chunked(columns).forEach { out.add(it) }; run = mutableListOf() }
        isGroup.forEachIndexed { i, g -> if (g) { flush(); out.add(listOf(i)) } else run.add(i) }
        flush()
        return out
    }
}
