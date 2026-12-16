package com.rocha.jancarlauncher.profile

import com.rocha.jancarlauncher.settings.SettingsStore
import kotlinx.coroutines.flow.first

/** Cria o perfil nº 1 (o Fox do dono) para quem já usava o app, uma única vez. */
object ProfileMigration {

    fun foxProfile() = CarProfile(
        id = "fox", name = "VW Fox", brand = "VW", model = "Fox", year = null,
        photo = "asset:home_wallpaper", palette = null, tankLiters = 50f, displacementL = 0.999f,
        flex = true, source = DataSource.CanRaisePq, hasPaintMask = true,
    )

    /**
     * Instalação **existente** = já gravou tema, claro/escuro, pacote de tema ou tamanho
     * ([SettingsStore.everConfigured]): ganha o perfil `fox` ativo. Instalação **limpa** não migra
     * (o assistente de primeira abertura cuida). Nos dois casos [SettingsStore.profileMigrated] fica
     * verdadeiro, então rodar de novo não faz nada e não sobrescreve edições.
     */
    suspend fun runOnce(store: ProfileStore, settings: SettingsStore) {
        if (settings.profileMigrated.first()) return
        if (settings.everConfigured.first()) {
            // Quem já usava o app via a faixa sobre o Android Auto: o modo seguro (padrão ligado
            // para instalações novas) não pode escondê-la sem aviso depois da atualização.
            settings.setAaSafeModeIfUnset(false)
            if (store.load("fox") == null) {
                store.save(foxProfile())
                settings.setActiveProfileId("fox")
            }
        }
        settings.setProfileMigrated()
    }
}
