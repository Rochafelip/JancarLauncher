package com.rocha.jancarlauncher.profile

/** Perfis que vêm no APK (os `.json` de `assets/profiles`, mesmo formato do [CarProfile]); arquivo inválido é ignorado. */
object BuiltInProfiles {
    fun list(assets: (String) -> List<String>, read: (String) -> String?): List<CarProfile> = runCatching {
        assets("profiles").filter { it.endsWith(".json") }.sorted().mapNotNull { name ->
            runCatching { read("profiles/$name")?.let(ProfileStore(java.io.File("."))::parse) }.getOrNull()
        }
    }.getOrDefault(emptyList())
}
