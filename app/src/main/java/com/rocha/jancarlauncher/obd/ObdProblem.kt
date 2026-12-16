package com.rocha.jancarlauncher.obd

/** Por que o OBD não conecta (mostrado na tela OBD Cliente e no Painel). */
enum class ObdProblem {
    BluetoothOff, NoPermission, NoAdapterChosen, NotPaired, Unreachable, Busy, NoAnswer;

    fun text(): String = when (this) {
        BluetoothOff -> "Bluetooth desligado"
        NoPermission -> "Sem permissão de Bluetooth"
        NoAdapterChosen -> "Nenhum adaptador OBD escolhido"
        NotPaired -> "Adaptador escolhido não está pareado"
        Unreachable -> "Adaptador fora de alcance (carro desligado?)"
        Busy -> "Adaptador ocupado por outro app"
        NoAnswer -> "O carro não respondeu (ignição desligada?)"
    }

    /** O que o dono pode fazer a respeito (mostrado sob o estado da conexão). */
    fun help(): String = when (this) {
        BluetoothOff -> "Ligue o Bluetooth da central em Configurações de Bluetooth e toque em Reconectar."
        NoPermission -> "Conceda a permissão de Bluetooth/localização por ADB (docs/INSTALL.md §5.1) e toque em Reconectar."
        NoAdapterChosen -> "Escolha o adaptador na lista de aparelhos pareados ou procure um novo."
        NotPaired -> "Pareie o adaptador de novo: use Procurar adaptadores e toque em parear."
        Unreachable -> "Ligue a ignição e confira se o adaptador está bem encaixado na tomada OBD do carro."
        Busy -> "Feche o outro app de OBD que esteja usando o adaptador e toque em Reconectar."
        NoAnswer -> "Ligue a ignição (o motor pode ficar desligado) e toque em Reconectar."
    }

    companion object {
        /** Falha da sessão: some (`null`) se foi o próprio "reconectar" que derrubou o socket. */
        fun afterFailure(e: Throwable, userRequested: Boolean): ObdProblem? = if (userRequested) null else fromError(e)

        fun fromError(e: Throwable): ObdProblem = when {
            e is SecurityException -> NoPermission
            e is IllegalStateException && e.message?.contains("sem resposta") == true -> NoAnswer
            e.message?.contains("busy", ignoreCase = true) == true -> Busy
            else -> Unreachable
        }
    }
}
