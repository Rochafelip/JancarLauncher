package com.rocha.jancarlauncher.profile

/** De onde vêm os dados do carro: só pelo OBD, ou também pelo CAN (protocolo Raise PQ). */
enum class DataSource { Obd, CanRaisePq }

/** Cores em ARGB. */
data class Palette(val primary: Int, val background: Int, val accent: Int)

/**
 * Perfil de um carro. [photo] = `"file:<nome>"` (em `filesDir/profile/`) ou `"asset:<nome>"`.
 */
data class CarProfile(
    val id: String,
    val name: String,
    val brand: String?,
    val model: String?,
    val year: Int?,
    val photo: String?,
    val palette: Palette?,
    val tankLiters: Float?,
    val displacementL: Float?,
    val flex: Boolean,
    val source: DataSource,
    val hasPaintMask: Boolean,
    val version: Int = 1,
    /** Escala dos relógios da tela do carro; o padrão é a do Fox. */
    val cluster: com.rocha.jancarlauncher.ui.car3d.ClusterScale = com.rocha.jancarlauncher.ui.car3d.ClusterScale.FOX,
    /** Pontos marcados na foto (farol, setas, portas); null = o cliente não marcou. */
    val markers: com.rocha.jancarlauncher.ui.car3d.CarMarkers? = null,
)
