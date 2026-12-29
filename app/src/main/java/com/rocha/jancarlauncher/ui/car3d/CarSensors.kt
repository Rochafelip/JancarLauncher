package com.rocha.jancarlauncher.ui.car3d

/**
 * Faixas dos cartões da tela do Fox (o que o condutor precisa vigiar). Só a regra; as cores e o texto ficam em [CarCards].
 * Limites de carro a gasolina/etanol comum: água normal 85–105 °C (o painel da VW fica parado no 90 até ~107),
 * óleo normal 90–120 °C, bateria 13,0–14,8 V com o motor ligado e ~12,6 V desligado, reserva do Fox ~7 L.
 */
object CarSensors {
    enum class Level { None, Ok, Warn, Bad }

    fun water(c: Float?, overheat: Boolean = false): Level = when {
        overheat -> Level.Bad
        c == null -> Level.None
        c >= 110f -> Level.Bad
        c >= 105f -> Level.Warn
        else -> Level.Ok
    }

    fun oil(c: Float?): Level = when {
        c == null -> Level.None
        c >= 140f -> Level.Bad
        c >= 125f -> Level.Warn
        else -> Level.Ok
    }

    /** [engineOn] = giro acima de 400 rpm: com o motor ligado o alternador deve passar de 13 V. */
    fun battery(v: Float?, engineOn: Boolean): Level = when {
        v == null -> Level.None
        engineOn && v < 12.0f -> Level.Bad
        engineOn && v < 13.0f -> Level.Warn
        !engineOn && v < 11.8f -> Level.Bad
        !engineOn && v < 12.2f -> Level.Warn
        else -> Level.Ok
    }

    fun fuel(liters: Float?): Level = when {
        liters == null -> Level.None
        liters <= 3f -> Level.Bad
        liters <= 7f -> Level.Warn
        else -> Level.Ok
    }

    /** Palavra que acompanha a cor (a cor sozinha não basta); `null` quando está tudo certo. */
    fun word(level: Level, reserve: Boolean = false): String? = when (level) {
        Level.Bad -> "crítico"
        Level.Warn -> if (reserve) "reserva" else "atenção"
        else -> null
    }
}
