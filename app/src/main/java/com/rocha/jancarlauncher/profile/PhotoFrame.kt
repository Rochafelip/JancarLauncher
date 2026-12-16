package com.rocha.jancarlauncher.profile

/** Como mostrar a foto do carro na tela do carro: solta (já recortada, com fundo transparente) ou num cartão arredondado. */
object PhotoFrame {
    enum class Frame { Cutout, Card }

    fun of(hasTransparency: Boolean): Frame = if (hasTransparency) Frame.Cutout else Frame.Card

    /** O importador só grava PNG quando a foto tem transparência de verdade; JPEG nunca tem. */
    fun ofFileName(name: String): Frame = of(name.endsWith(".png", ignoreCase = true))
}
