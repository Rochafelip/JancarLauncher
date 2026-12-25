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

/** Uma aba dos Ajustes: o cabeçalho de grupo (null = cartões antes do primeiro grupo) e os índices dos seus cartões. */
data class SettingsPage(val headerIndex: Int?, val cardIndices: List<Int>)

/**
 * Divide a lista em abas, uma por grupo (pedido do dono, 2026-12-25: melhorar o UX dos Ajustes — a lista única ficou longa
 * demais para rolar na central). Grupo sem cartão não vira aba; cartões antes do 1º grupo formam uma aba sem título.
 */
fun SettingsLayout.pages(isGroup: List<Boolean>): List<SettingsPage> {
    val out = mutableListOf<SettingsPage>()
    var header: Int? = null
    var cards = mutableListOf<Int>()
    fun flush() { if (cards.isNotEmpty()) out.add(SettingsPage(header, cards)); cards = mutableListOf() }
    isGroup.forEachIndexed { i, g -> if (g) { flush(); header = i } else cards.add(i) }
    flush()
    return out
}

/** Duas colunas só quando há o que pôr nelas: uma aba com um cartão só (ex.: o Monitor) usa a largura toda. */
fun SettingsLayout.columnsFor(widthDp: Float, cardCount: Int): Int = if (cardCount <= 1) 1 else columns(widthDp)
