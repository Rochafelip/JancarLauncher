package com.rocha.jancarlauncher.ui.setup

enum class SetupStep { Nome, Foto, Marcas, Paleta, Combustivel, Adaptador, Permissoes }

/** Ordem dos passos do assistente. Só o nome é obrigatório; terminar só no último passo. */
class SetupFlow(start: SetupStep = SetupStep.Nome) {
    private val steps = SetupStep.values()
    private var i = steps.indexOf(start)

    val step: SetupStep get() = steps[i]
    val canFinish: Boolean get() = i == steps.lastIndex

    fun next(): Boolean = if (i < steps.lastIndex) { i++; true } else false

    /** Pula o passo atual (todos menos o `Nome` e o último). */
    fun skip(): Boolean = if (step == SetupStep.Nome || canFinish) false else next()

    fun back(): Boolean = if (i > 0) { i--; true } else false
}
