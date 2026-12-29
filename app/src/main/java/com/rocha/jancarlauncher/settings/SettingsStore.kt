package com.rocha.jancarlauncher.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Preferências do launcher (tema, brilho, contador de boot). Recebe o DataStore para ser testável. */
class SettingsStore(private val ds: DataStore<Preferences>) {
    private val darkKey = booleanPreferencesKey("dark_theme")
    private val userBrightnessKey = intPreferencesKey("user_brightness")
    private val bootCountKey = intPreferencesKey("last_boot_count")
    private val nightAppliedKey = booleanPreferencesKey("night_mode_applied")
    private val preNightDarkKey = booleanPreferencesKey("pre_night_dark")
    private val preNightBrightnessKey = intPreferencesKey("pre_night_brightness")

    private val driveModeKey = stringPreferencesKey("drive_mode")
    private val shiftDailyKey = androidx.datastore.preferences.core.intPreferencesKey("shift_daily")
    private val shiftSportKey = androidx.datastore.preferences.core.intPreferencesKey("shift_sport")
    private val fuelBlendKey = stringPreferencesKey("fuel_blend")
    private val homeLayoutKey = stringPreferencesKey("home_layout")
    private val uiSizeKey = stringPreferencesKey("ui_size")
    private val wallpaperKey = stringPreferencesKey("wallpaper")
    private val clickSoundKey = booleanPreferencesKey("click_sound")
    /** Clique sonoro nos botões (desligado por padrão; segue o "sons de toque" do Android). */
    val clickSound: Flow<Boolean> = ds.data.map { it[clickSoundKey] ?: false }
    suspend fun setClickSound(on: Boolean) { ds.edit { it[clickSoundKey] = on } }

    /** Papel de parede escolhido (ver `WallpaperChoice`); null = a foto do carro. */
    val wallpaper: Flow<String?> = ds.data.map { it[wallpaperKey] }
    suspend fun setWallpaper(choice: String?) { ds.edit { if (choice == null) it.remove(wallpaperKey) else it[wallpaperKey] = choice } }

    /** Tamanho da interface (nome do `UiScale.Size`); null = nunca escolheu (o padrão). */
    val uiSize: Flow<String?> = ds.data.map { it[uiSizeKey] }
    suspend fun setUiSize(name: String) { ds.edit { it[uiSizeKey] = name } }

    /**
     * Versões das outras telas (aba da galeria): uma chave por tela, valor = nome da opção em `ScreenStyles`.
     * Ausente = a versão atual de cada tela.
     */
    val screenStyles: Flow<Map<String, String>> = ds.data.map { p ->
        STYLE_KEYS.mapNotNull { k -> p[stringPreferencesKey("style_$k")]?.let { k to it } }.toMap()
    }
    suspend fun setScreenStyle(key: String, value: String) { ds.edit { it[stringPreferencesKey("style_$key")] = value } }

    /** Tema (arranjo) da Home (nome do `HomeLayout`); null = nunca escolheu (A, o de sempre). */
    val homeLayout: Flow<String?> = ds.data.map { it[homeLayoutKey] }
    suspend fun setHomeLayout(name: String) { ds.edit { it[homeLayoutKey] = name } }

    private val presetsAppliedKey = booleanPreferencesKey("presets_applied")

    /** Se o pacote de tema já foi gravado ao menos uma vez (migração das escolhas soltas antigas). */
    val presetsApplied: Flow<Boolean> = ds.data.map { it[presetsAppliedKey] ?: false }

    /** Grava o pacote inteiro numa edição só: Home + as variações das outras telas (chave da tela → nome da opção). */
    suspend fun applyPreset(layoutName: String, styles: Map<String, String>) {
        ds.edit { p ->
            p[homeLayoutKey] = layoutName
            STYLE_KEYS.forEach { k ->
                val key = stringPreferencesKey("style_$k")
                styles[k]?.let { p[key] = it } ?: p.remove(key)
            }
            p[presetsAppliedKey] = true
        }
    }
    private val tripLitersKey = doublePreferencesKey("trip_liters")
    private val tripKmKey = doublePreferencesKey("trip_km")

    /** Mistura no tanque escolhida no Painel (nome do `FuelModel.Blend`); null = nunca escolheu (gasolina). */
    val fuelBlend: Flow<String?> = ds.data.map { it[fuelBlendKey] }
    suspend fun setFuelBlend(name: String) { ds.edit { it[fuelBlendKey] = name } }

    /** Média da viagem (OBD): litros, km e litros de etanol equivalentes somados desde o último "zerar". */
    val trip: Flow<Triple<Double, Double, Double>> = ds.data.map {
        Triple(it[tripLitersKey] ?: 0.0, it[tripKmKey] ?: 0.0, it[tripEthanolKey] ?: 0.0)
    }
    suspend fun setTrip(liters: Double, km: Double, ethanolLiters: Double = 0.0) {
        ds.edit { it[tripLitersKey] = liters; it[tripKmKey] = km; it[tripEthanolKey] = ethanolLiters }
    }
    private val tripEthanolKey = doublePreferencesKey("trip_ethanol_liters")

    private val obdAdapterAddressKey = stringPreferencesKey("obd_adapter_address")
    private val obdAdapterNameKey = stringPreferencesKey("obd_adapter_name")

    /** Adaptador OBD escolhido na tela OBD Cliente: (endereço, nome); `null` = sem escolha (vale o nome do aparelho). */
    val obdAdapter: Flow<Pair<String, String?>?> = ds.data.map { p ->
        p[obdAdapterAddressKey]?.let { it to p[obdAdapterNameKey] }
    }
    suspend fun setObdAdapter(address: String, name: String?) {
        ds.edit {
            it[obdAdapterAddressKey] = address
            if (name != null) it[obdAdapterNameKey] = name else it.remove(obdAdapterNameKey)
        }
    }
    suspend fun clearObdAdapter() { ds.edit { it.remove(obdAdapterAddressKey); it.remove(obdAdapterNameKey) } }

    /** Preço do litro (centavos) para o custo da viagem; null = nunca definido (o custo não aparece). */
    val gasPriceCents: Flow<Int?> = ds.data.map { it[gasPriceKey] }
    val ethanolPriceCents: Flow<Int?> = ds.data.map { it[ethanolPriceKey] }
    suspend fun setGasPriceCents(cents: Int) { ds.edit { it[gasPriceKey] = cents } }
    suspend fun setEthanolPriceCents(cents: Int) { ds.edit { it[ethanolPriceKey] = cents } }
    /** Cor do Fox na tela do Carro (nome do `CarPaint`), só por diversão; null = original (prata). */
    val carPaint: Flow<String?> = ds.data.map { it[carPaintKey] }
    suspend fun setCarPaint(name: String) { ds.edit { it[carPaintKey] = name } }
    private val carPaintKey = stringPreferencesKey("car_paint")

    /** Retomar a música ao ligar a central (Ajustes); desligado por padrão até o teste no carro. */
    val resumeMusic: Flow<Boolean> = ds.data.map { it[resumeMusicKey] ?: false }
    suspend fun setResumeMusic(on: Boolean) { ds.edit { it[resumeMusicKey] = on } }
    private val resumeMusicKey = booleanPreferencesKey("resume_music")
    private val aaSafeModeKey = booleanPreferencesKey("aa_safe_mode")
    private val activeProfileKey = stringPreferencesKey("active_profile")
    private val profileMigratedKey = booleanPreferencesKey("profile_migrated")
    private val setupSkippedKey = booleanPreferencesKey("setup_skipped")
    private val sensorLimitsKey = stringPreferencesKey("sensor_limits")
    private val monthlyGoalKey = intPreferencesKey("monthly_goal_cents")

    /** Limites de alerta por sensor, texto de [com.rocha.jancarlauncher.obd.SensorLimits]. */
    /** Meta de gasto do mês em centavos; null = sem meta. */
    val monthlyGoalCents: Flow<Int?> = ds.data.map { it[monthlyGoalKey] }
    suspend fun setMonthlyGoalCents(cents: Int) { ds.edit { if (cents > 0) it[monthlyGoalKey] = cents else it.remove(monthlyGoalKey) } }
    val sensorLimits: Flow<String> = ds.data.map { it[sensorLimitsKey] ?: "" }
    suspend fun setSensorLimits(s: String) { ds.edit { it[sensorLimitsKey] = s } }

    /** O dono tocou em "Configurar depois" no assistente: não abrir de novo sozinho. */
    val setupSkipped: Flow<Boolean> = ds.data.map { it[setupSkippedKey] ?: false }
    suspend fun setSetupSkipped(v: Boolean) { ds.edit { it[setupSkippedKey] = v } }

    val profileMigrated: Flow<Boolean> = ds.data.map { it[profileMigratedKey] ?: false }
    suspend fun setProfileMigrated() { ds.edit { it[profileMigratedKey] = true } }

    /** Já gravou alguma escolha de aparência (instalação que não é nova). */
    val everConfigured: Flow<Boolean> = ds.data.map { p ->
        homeLayoutKey in p || darkKey in p || presetsAppliedKey in p || uiSizeKey in p
    }
    val activeProfileId: Flow<String?> = ds.data.map { it[activeProfileKey] }
    suspend fun setActiveProfileId(id: String?) { ds.edit { if (id == null) it.remove(activeProfileKey) else it[activeProfileKey] = id } }
    /** Modo seguro do Android Auto: sem faixa por cima e consulta lenta enquanto ele está na frente. Padrão ligado. */
    val aaSafeMode: Flow<Boolean> = ds.data.map { it[aaSafeModeKey] ?: true }
    suspend fun setAaSafeMode(on: Boolean) { ds.edit { it[aaSafeModeKey] = on } }
    /** Grava o desligado só se o dono nunca escolheu (migração de quem já usava a faixa). */
    suspend fun setAaSafeModeIfUnset(on: Boolean) { ds.edit { if (aaSafeModeKey !in it) it[aaSafeModeKey] = on } }

    /** Última fonte que estava tocando (`media/LastSource.encode`), para retomar ao ligar. */
    val lastSource: Flow<String?> = ds.data.map { it[lastSourceKey] }
    suspend fun setLastSource(encoded: String) { ds.edit { it[lastSourceKey] = encoded } }
    private val lastSourceKey = stringPreferencesKey("last_music_source")

    /** Limite do aviso sonoro de velocidade (km/h); null = desligado (o padrão). */
    val speedLimit: Flow<Int?> = ds.data.map { it[speedLimitKey] }
    suspend fun setSpeedLimit(kmh: Int?) { ds.edit { if (kmh == null) it.remove(speedLimitKey) else it[speedLimitKey] = kmh } }
    private val speedLimitKey = intPreferencesKey("speed_limit_kmh")

    private val gasPriceKey = intPreferencesKey("gas_price_cents")
    private val ethanolPriceKey = intPreferencesKey("ethanol_price_cents")

    val dark: Flow<Boolean> = ds.data.map { it[darkKey] ?: true }
    /** Modo do aviso de troca do Painel (nome do `DashModel.DriveMode`); null = nunca escolheu. */
    val driveMode: Flow<String?> = ds.data.map { it[driveModeKey] }
    suspend fun setDriveMode(name: String) { ds.edit { it[driveModeKey] = name } }
    /** Ponto de troca ajustado no Painel (null = padrão do modo). */
    val shiftDaily: Flow<Int?> = ds.data.map { it[shiftDailyKey] }
    val shiftSport: Flow<Int?> = ds.data.map { it[shiftSportKey] }
    suspend fun setShiftPoint(modeName: String, rpm: Int) { ds.edit { it[if (modeName == "Sport") shiftSportKey else shiftDailyKey] = rpm } }
    /** Brilho (%) escolhido pelo usuário no launcher; null = nunca escolheu (não mexer no brilho da central). */
    val userBrightness: Flow<Int?> = ds.data.map { it[userBrightnessKey] }
    val lastBootCount: Flow<Int?> = ds.data.map { it[bootCountKey] }
    /** Se a automação de modo noturno está com o estado noturno aplicado agora. */
    val nightModeApplied: Flow<Boolean> = ds.data.map { it[nightAppliedKey] ?: false }
    /** Tema/brilho salvos de antes da última entrada na janela noturna, para restaurar na saída. */
    val preNightDark: Flow<Boolean> = ds.data.map { it[preNightDarkKey] ?: true }
    val preNightBrightness: Flow<Int?> = ds.data.map { it[preNightBrightnessKey] }

    suspend fun setDark(value: Boolean) { ds.edit { it[darkKey] = value } }

    companion object {
        /** Telas com versões escolhíveis (aba da galeria). */
        val STYLE_KEYS = listOf("welcome", "drawer", "alert", "shift", "empty", "light_dash")
    }
    suspend fun setUserBrightness(value: Int) { ds.edit { it[userBrightnessKey] = value } }
    suspend fun setLastBootCount(value: Int) { ds.edit { it[bootCountKey] = value } }

    suspend fun applyNightMode(previousDark: Boolean, previousBrightness: Int?) {
        ds.edit {
            it[nightAppliedKey] = true
            it[preNightDarkKey] = previousDark
            it[darkKey] = true
            // Só mexe no brilho se o usuário já tinha escolhido um — nunca aplica brilho não pedido.
            if (previousBrightness != null) {
                it[preNightBrightnessKey] = previousBrightness
                it[userBrightnessKey] = NightModePolicy.NIGHT_BRIGHTNESS
            }
        }
    }

    suspend fun restoreDayMode(dark: Boolean, brightness: Int?) {
        ds.edit {
            it[nightAppliedKey] = false
            it[darkKey] = dark
            if (brightness != null) it[userBrightnessKey] = brightness
        }
    }
}
