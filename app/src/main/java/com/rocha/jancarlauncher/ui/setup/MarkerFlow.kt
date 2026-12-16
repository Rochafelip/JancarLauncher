package com.rocha.jancarlauncher.ui.setup

import androidx.compose.ui.geometry.Offset
import com.rocha.jancarlauncher.ui.car3d.CarMarkers
import com.rocha.jancarlauncher.ui.car3d.CarPhoto

/** O que o cliente marca na foto, na ordem dos pedidos. */
enum class MarkerKind(val prompt: String, val short: String) {
    Head("Toque no farol", "Farol"),
    Fog("Toque no farol de milha", "Milha"),
    TurnLeft("Toque na seta do lado do motorista", "Seta E"),
    TurnRight("Toque na seta do outro lado", "Seta D"),
    FrontLeft("Toque na porta do motorista", "Motorista"),
    FrontRight("Toque na porta do passageiro", "Passageiro"),
    RearLeft("Toque na porta de trás do motorista", "Traseira E"),
    RearRight("Toque na porta de trás do passageiro", "Traseira D"),
    Trunk("Toque no porta-malas", "Porta-malas"),
    Hood("Toque no capô", "Capô"),
}

/** Um pedido por vez: marcar, "Não aparece" (pular) ou desfazer o último. O resultado aceita fluxo incompleto. */
class MarkerFlow {
    private val kinds = MarkerKind.values()
    private val marks = arrayOfNulls<Offset>(kinds.size)
    private var i = 0

    val current: MarkerKind? get() = kinds.getOrNull(i)
    val done: Boolean get() = i >= kinds.size

    fun place(p: Offset) { if (!done) { marks[i] = p; i++ } }
    fun skip() { if (!done) { marks[i] = null; i++ } }

    fun undo(): Boolean {
        if (i == 0) return false
        i--; marks[i] = null
        return true
    }

    /** Pontos já marcados (para desenhar na foto), com o pedido de cada um. */
    fun placed(): List<Pair<MarkerKind, Offset>> = kinds.mapIndexedNotNull { k, kind -> marks[k]?.let { kind to it } }

    fun result(): CarMarkers {
        fun at(k: MarkerKind) = marks[k.ordinal]
        val doorKinds = mapOf(
            MarkerKind.FrontLeft to CarPhoto.Door.FrontLeft, MarkerKind.FrontRight to CarPhoto.Door.FrontRight,
            MarkerKind.RearLeft to CarPhoto.Door.RearLeft, MarkerKind.RearRight to CarPhoto.Door.RearRight,
            MarkerKind.Trunk to CarPhoto.Door.Trunk, MarkerKind.Hood to CarPhoto.Door.Hood,
        )
        return CarMarkers(
            head = at(MarkerKind.Head), fog = at(MarkerKind.Fog),
            turnLeft = at(MarkerKind.TurnLeft), turnRight = at(MarkerKind.TurnRight),
            doors = doorKinds.mapNotNull { (k, d) -> at(k)?.let { d to it } }.toMap(),
        )
    }
}
