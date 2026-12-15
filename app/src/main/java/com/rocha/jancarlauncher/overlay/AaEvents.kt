package com.rocha.jancarlauncher.overlay

/** Texto das linhas do registro com a tag `aa` (quem chama faz `app.log.add("aa", texto)`). */
object AaEvents {
    fun foregroundChange(prev: String?, now: String?): String? =
        if (prev == now) null else "na frente: ${now ?: "?"} (era ${prev ?: "?"})"

    fun overlay(shown: Boolean): String = if (shown) "faixa mostrada" else "faixa escondida"
    fun screen(on: Boolean): String = if (on) "tela ligou" else "tela apagou"
    fun homeOpened(source: String): String = "Home aberta: $source"
}
