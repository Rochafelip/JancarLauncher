package com.rocha.jancarlauncher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.rocha.jancarlauncher.launch.PackageGateway
import com.rocha.jancarlauncher.launch.SettingsActions
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.rocha.jancarlauncher.media.JancarNowPlaying
import com.rocha.jancarlauncher.media.NowPlayingSource
import com.rocha.jancarlauncher.media.rememberNowPlaying
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import com.rocha.jancarlauncher.power.ScreenOffPolicy
import com.rocha.jancarlauncher.ui.car3d.CarRoute
import com.rocha.jancarlauncher.ui.dash.DashRoute
import com.rocha.jancarlauncher.ui.screenoff.ScreenOffScreen
import com.rocha.jancarlauncher.settings.NightModeController
import com.rocha.jancarlauncher.settings.SettingsStore
import com.rocha.jancarlauncher.settings.WelcomePolicy
import com.rocha.jancarlauncher.system.rememberAdbStatus
import com.rocha.jancarlauncher.system.rememberWifiStatus
import com.rocha.jancarlauncher.ui.drawer.DrawerScreen
import com.rocha.jancarlauncher.ui.home.BrightnessController
import com.rocha.jancarlauncher.ui.home.HomeScreen
import com.rocha.jancarlauncher.ui.home.rememberClock
import com.rocha.jancarlauncher.ui.nav.Screen
import com.rocha.jancarlauncher.ui.nav.ScreenRestore
import com.rocha.jancarlauncher.ui.theme.JancarTheme
import com.rocha.jancarlauncher.ui.welcome.WelcomeScreen
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Composable
fun AppRoot(
    settings: SettingsStore,
    actions: UiActions,
    gateway: PackageGateway,
    brightness: BrightnessController,
    events: Flow<Screen>,
    bootCount: Int,
    forceWelcome: Boolean,
) {
    val dark by settings.dark.collectAsState(initial = null)
    val uiSizeName by settings.uiSize.collectAsState(initial = null)
    val wallpaperChoice by settings.wallpaper.collectAsState(initial = null)
    val clickSound by settings.clickSound.collectAsState(initial = false)
    // Tema (arranjo) da Home, escolhido na galeria.
    val homeLayoutName by settings.homeLayout.collectAsState(initial = null)
    // Versões das outras telas (abas da galeria), para todas as telas lerem via LocalScreenStyles.
    val stylePrefs by settings.screenStyles.collectAsState(initial = emptyMap())
    val screenStyles = com.rocha.jancarlauncher.ui.theme.ScreenStyles.fromPrefs(stylePrefs)
    // Ao recriar a activity, nunca volta direto no Painel/Gaveta/tela apagada (ver ScreenRestore).
    var screen by rememberSaveable(stateSaver = ScreenSaver) { mutableStateOf<Screen?>(null) }
    var brightnessOpen by rememberSaveable { mutableStateOf(false) }
    // Para onde voltam as telas do OBD: Ajustes (de onde abrem) ou a Home (atalho do topo).
    var obdReturn by remember { mutableStateOf<Screen>(Screen.Settings) }
    // Aba aberta nos Ajustes: fica aqui (não dentro da tela) para voltar do OBD/assistente/papel de parede cair na mesma aba.
    var settingsTab by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(0) }
    // Ajustes › Escolher tema: volta à Home e abre a galeria (consumido pela Home).
    var themesRequest by remember { mutableStateOf(false) }
    /** A galeria foi aberta pelos Ajustes: ao fechar, volta para eles (F6 da auditoria). */
    var themesFromSettings by remember { mutableStateOf(false) }
    var setupRequest by remember { mutableStateOf(false) }
    // Modo "Dirigindo" (A8): andando, Ajustes/OBD/Papel de parede travam; "Sou passageiro" libera até o carro parar.
    var driving by remember { mutableStateOf(false) }
    var passenger by remember { mutableStateOf(false) }
    val drivingApp = androidx.compose.ui.platform.LocalContext.current.applicationContext as com.rocha.jancarlauncher.JancarApp
    LaunchedEffect(Unit) {
        val rule = com.rocha.jancarlauncher.system.DrivingMode()
        drivingApp.obd.live.map { it.speedKmh }.distinctUntilChanged().collect { driving = rule.update(it) }
    }
    LaunchedEffect(driving) { if (!driving) passenger = false }
    var brightnessPercent by remember { mutableIntStateOf(brightness.currentSystemPercent()) }
    val scope = rememberCoroutineScope()
    val clock by rememberClock()
    val nowPlaying = rememberNowPlaying()
    // Música da Jancar (IMedia): conexão única enquanto o launcher está aberto.
    val jancarMedia = (androidx.compose.ui.platform.LocalContext.current.applicationContext as com.rocha.jancarlauncher.JancarApp).media
    // Fase 14: só enquanto o launcher está visível (START..STOP). Com o Android Auto na frente o launcher fica parado
    // mas registrado, e os avisos síncronos da central (estado a cada segundo) podem prender a thread que processa
    // as teclas do volante; solto, ela não espera por nós. O cartão sobre o AA manda comandos avulsos (playAny...).
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val appForLog = androidx.compose.ui.platform.LocalContext.current.applicationContext as com.rocha.jancarlauncher.JancarApp
    androidx.compose.runtime.DisposableEffect(jancarMedia, lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> jancarMedia.connect()
                Lifecycle.Event.ON_STOP -> {
                    jancarMedia.disconnect()
                    appForLog.log.add("ciclo", "launcher parou: IMedia/ICar soltos")
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            jancarMedia.disconnect()
        }
    }
    // Serviço do carro (ICar): conexão única enquanto o launcher está aberto; o farol comanda o modo noturno.
    val carService = (androidx.compose.ui.platform.LocalContext.current.applicationContext as com.rocha.jancarlauncher.JancarApp).carService
    androidx.compose.runtime.DisposableEffect(carService, lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> carService.connect()
                Lifecycle.Event.ON_STOP -> carService.disconnect() // Fase 14, como a mídia acima
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            carService.disconnect()
        }
    }
    // OBD-II sempre conectado enquanto o launcher roda: a média da viagem conta tudo até zerar (escolha do dono).
    val obd = (androidx.compose.ui.platform.LocalContext.current.applicationContext as com.rocha.jancarlauncher.JancarApp).obd
    androidx.compose.runtime.DisposableEffect(obd) {
        obd.start()
        onDispose { obd.stop() }
    }
    // Faixa do Painel sobre o Android Auto: vigia quem está na frente enquanto o launcher roda.
    val autoOverlay = (androidx.compose.ui.platform.LocalContext.current.applicationContext as com.rocha.jancarlauncher.JancarApp).autoOverlay
    androidx.compose.runtime.DisposableEffect(autoOverlay) {
        autoOverlay.start()
        onDispose { autoOverlay.stop() }
    }
    val headlightOn by remember(carService) { carService.state.map { it.headlightOn }.distinctUntilChanged() }
        .collectAsState(initial = null)
    val jancarInfo by jancarMedia.info.collectAsState()
    val jancarArt by jancarMedia.artPng.collectAsState()
    // O serviço manda o estado a cada segundo (posição avançando): só tocando/parado interessa ao card,
    // então zera posição/duração para não recompor a tela inteira a cada segundo na central.
    val jancarPlayFlow = remember(jancarMedia) {
        jancarMedia.playState.map { it?.copy(c = 0, d = 0) }.distinctUntilChanged()
    }
    val jancarPlay by jancarPlayFlow.collectAsState(initial = null)
    val jancarNow = JancarNowPlaying.map(jancarInfo, jancarPlay, jancarArt)
    val sessionNow = nowPlaying.state.value
    val nowSource = JancarNowPlaying.pick(sessionNow, jancarNow)
    val shownNow = if (nowSource == NowPlayingSource.Jancar) jancarNow else sessionNow
    // Publica para o cartão sobre o Android Auto (player ⏮ ⏯ ⏭ embaixo da velocidade).
    val bridge = (androidx.compose.ui.platform.LocalContext.current.applicationContext as com.rocha.jancarlauncher.JancarApp).mediaBridge
    androidx.compose.runtime.SideEffect {
        bridge.state = shownNow
        bridge.source = nowSource
        bridge.jancar = com.rocha.jancarlauncher.media.Transport(jancarMedia::playAny, jancarMedia::pauseAny, jancarMedia::nextAny, jancarMedia::previousAny)
        bridge.session = com.rocha.jancarlauncher.media.Transport(nowPlaying::play, nowPlaying::pause, nowPlaying::next, nowPlaying::previous)
    }
    val adbStatus by rememberAdbStatus(tickKey = clock)
    val wifiStatus by rememberWifiStatus(tickKey = clock)

    // Retomar a música: conta só as Boas-vindas de ligar a central (abrir o app ou acordar da suspensão), nunca a de
    // acordar do "Apagar tela". Contador para não cancelar se o dono tocar logo na Boas-vindas.
    var welcomes by remember { mutableIntStateOf(0) }
    fun powerOnWelcome(origin: com.rocha.jancarlauncher.media.WelcomeOrigin) {
        if (com.rocha.jancarlauncher.media.MusicResume.countsAsPowerOn(origin)) welcomes++
    }

    // Tela inicial: Boas-vindas na 1ª abertura após reinício (ou quando a ativação por "acordar" pediu).
    LaunchedEffect(Unit) {
        if (screen == null) {
            val saved = settings.lastBootCount.first()
            screen = if (forceWelcome || WelcomePolicy.shouldShowOnLaunch(bootCount, saved)) Screen.Welcome else Screen.Home
            if (screen == Screen.Welcome) powerOnWelcome(com.rocha.jancarlauncher.media.WelcomeOrigin.Launch)
        }
    }
    // Migração (1 vez): escolhas soltas de versões anteriores viram o pacote do Home salvo (Trilho/Oito e ausente = A).
    LaunchedEffect(Unit) {
        if (!settings.presetsApplied.first()) {
            val preset = com.rocha.jancarlauncher.ui.home.ThemePreset.of(
                com.rocha.jancarlauncher.ui.home.HomeLayout.fromName(settings.homeLayout.first()),
            )
            settings.applyPreset(preset.layout.name, preset.styleMap())
        }
    }
    // Tema removido (2026-12-06, "diminuir pra 6 temas"): quem o tinha salvo recebe o pacote inteiro do parecido
    // (Home + 6 estilos), senão a Home cairia num arranjo com a Gaveta/Boas-vindas de outro pacote. Roda de novo sem
    // efeito: depois de regravar o nome é válido.
    LaunchedEffect(Unit) {
        com.rocha.jancarlauncher.ui.home.HomeLayout.removedTarget(settings.homeLayout.first())?.let {
            val preset = com.rocha.jancarlauncher.ui.home.ThemePreset.of(it)
            settings.applyPreset(preset.layout.name, preset.styleMap())
        }
    }
    // Brilho: só reaplica o que o usuário escolheu; sem escolha, não mexe no brilho da central.
    LaunchedEffect(Unit) {
        settings.userBrightness.first()?.let {
            brightnessPercent = it
            brightness.apply(it)
        }
    }
    LaunchedEffect(events) {
        events.collect {
            screen = it
            // Boas-vindas pela MainActivity = a central acordou da suspensão (ScreenStateTracker).
            if (it == Screen.Welcome) powerOnWelcome(com.rocha.jancarlauncher.media.WelcomeOrigin.WakeFromSuspend)
        }
    }

    // Última fonte tocando (para retomar ao ligar): grava sempre que algo está tocando.
    LaunchedEffect(nowSource, shownNow.isPlaying) {
        if (!shownNow.isPlaying) return@LaunchedEffect
        val src = if (nowSource == NowPlayingSource.Jancar) com.rocha.jancarlauncher.media.LastSource.Jancar
        else nowPlaying.packageName?.let { com.rocha.jancarlauncher.media.LastSource.Session(it) }
        src?.let { settings.setLastSource(it.encode()) }
    }
    // Retomar a música ao ligar (Ajustes; desligado por padrão): a cada Boas-vindas de ligar a central, depois de
    // alguns segundos.
    LaunchedEffect(welcomes) {
        if (welcomes == 0) return@LaunchedEffect
        kotlinx.coroutines.delay(com.rocha.jancarlauncher.media.MusicResume.DELAY_MS)
        val last = com.rocha.jancarlauncher.media.LastSource.decode(settings.lastSource.first())
        val playing = jancarMedia.playState.value?.b == 3 || nowPlaying.state.value.isPlaying
        if (com.rocha.jancarlauncher.media.MusicResume.shouldResume(settings.resumeMusic.first(), last, autoOverlay.foregroundPackage, playing)) {
            android.util.Log.i("JancarResume", "retomando a música: $last")
            when (last) {
                com.rocha.jancarlauncher.media.LastSource.Jancar -> jancarMedia.play()
                is com.rocha.jancarlauncher.media.LastSource.Session -> if (nowPlaying.packageName == last.pkg) nowPlaying.play()
                null -> {}
            }
        }
    }

    // "Apagar tela": ao entrar em Off a janela vai ao brilho mínimo; ao sair, volta o brilho do usuário
    // (inclusive uma mudança do modo noturno que ficou adiada enquanto a tela estava apagada).
    var wasOff by remember { mutableStateOf(false) }
    LaunchedEffect(screen) {
        val now = screen ?: return@LaunchedEffect
        val isOff = now == Screen.Off
        if (isOff || wasOff) {
            val user = settings.userBrightness.first()
            if (!isOff && user != null) {
                brightnessPercent = user
                brightness.apply(user)
            } else {
                brightness.applyWindow(ScreenOffPolicy.windowBrightness(now, user))
            }
        }
        wasOff = isOff
    }
    // Outro app passou à frente (ex.: câmera de ré) com a tela apagada: ao voltar, Boas-vindas, não a tela preta.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        screen = screen?.let(ScreenOffPolicy::afterLeavingForeground)
    }

    // Modo noturno: farol aceso = noite (sem leitura do farol, vale a janela de horário). Reavaliado a cada
    // tick de minuto e quando o farol muda. A espera de 3 s evita trocar o tema num liga-desliga rápido e dá
    // tempo do ICar conectar na abertura. Toggle manual do usuário não é revertido até a próxima transição.
    LaunchedEffect(clock, headlightOn) {
        kotlinx.coroutines.delay(3_000)
        val now = java.time.LocalTime.now()
        val wasApplied = settings.nightModeApplied.first()
        val currentDark = settings.dark.first()
        val currentBrightness = settings.userBrightness.first()
        val previousDark = settings.preNightDark.first()
        val previousBrightness = settings.preNightBrightness.first()
        when (
            val action = NightModeController.evaluate(
                now = now,
                wasApplied = wasApplied,
                currentDark = currentDark,
                currentBrightness = currentBrightness,
                previousDark = previousDark,
                previousBrightness = previousBrightness,
                headlightOn = headlightOn,
            )
        ) {
            is NightModeController.Action.ApplyNight -> {
                settings.applyNightMode(action.previousDark, action.previousBrightness)
                if (action.previousBrightness != null) {
                    brightnessPercent = com.rocha.jancarlauncher.settings.NightModePolicy.NIGHT_BRIGHTNESS
                    // Com a tela apagada só grava; o brilho novo é aplicado ao acordar.
                    if (ScreenOffPolicy.shouldApplyBrightness(screen ?: Screen.Home)) brightness.apply(brightnessPercent)
                }
            }
            is NightModeController.Action.RestoreDay -> {
                settings.restoreDayMode(action.dark, action.brightness)
                if (action.brightness != null) {
                    brightnessPercent = action.brightness
                    if (ScreenOffPolicy.shouldApplyBrightness(screen ?: Screen.Home)) brightness.apply(brightnessPercent)
                }
            }
            NightModeController.Action.NoOp -> {}
        }
    }

    BackHandler(enabled = true) {
        when {
            brightnessOpen -> brightnessOpen = false
            screen == Screen.Off -> screen = ScreenOffPolicy.afterWake(Screen.Off)
            screen == Screen.Drawer || screen == Screen.Dash || screen == Screen.Settings -> screen = Screen.Home
            screen == Screen.Wallpaper -> screen = Screen.Settings
            screen == Screen.Car -> screen = Screen.Dash
            screen == Screen.Obd -> screen = obdReturn
            // Home/Boas-vindas: a tela inicial não "sai" com o botão voltar.
        }
    }

    val setupSkipped by settings.setupSkipped.collectAsState(initial = true)
    val activeProfile by (androidx.compose.ui.platform.LocalContext.current.applicationContext as com.rocha.jancarlauncher.JancarApp).activeProfile.collectAsState()
    val isDark = dark
    val current = screen
    if (isDark == null || current == null) {
        // Até carregar tema e tela inicial, só o fundo escuro (igual ao windowBackground).
        Box(Modifier.fillMaxSize().background(Color(0xFF0A0B0F)))
        return
    }

    com.rocha.jancarlauncher.ui.theme.UiScaleProvider(com.rocha.jancarlauncher.ui.theme.UiScale.Size.fromName(uiSizeName)) {
    androidx.compose.runtime.CompositionLocalProvider(com.rocha.jancarlauncher.profile.LocalActiveProfile provides activeProfile, com.rocha.jancarlauncher.profile.LocalWallpaperChoice provides wallpaperChoice, com.rocha.jancarlauncher.ui.components.LocalClickSound provides clickSound) {
    JancarTheme(isDark) {
    androidx.compose.runtime.CompositionLocalProvider(com.rocha.jancarlauncher.ui.theme.LocalScreenStyles provides screenStyles) {
        val toggleTheme: () -> Unit = { scope.launch { settings.setDark(!isDark) } }
        // Primeira abertura (sem perfil e sem ter pulado) ou "Refazer o assistente" nos Ajustes.
        val showSetup = setupRequest || (activeProfile == null && !setupSkipped)
        if (showSetup) com.rocha.jancarlauncher.ui.setup.SetupScreen(
            onDone = { setupRequest = false },
            onSkip = { setupRequest = false; scope.launch { settings.setSetupSkipped(true) } },
        ) else AnimatedContent(
            targetState = current,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(180)) },
            label = "screen",
        ) { targetScreen ->
            if (driving && !passenger && com.rocha.jancarlauncher.system.DrivingMode.locks(targetScreen)) com.rocha.jancarlauncher.ui.nav.DrivingLockScreen(
                onHome = { screen = Screen.Home },
                onPassenger = { passenger = true },
            ) else when (targetScreen) {
            Screen.Welcome -> WelcomeScreen(clock) {
                screen = Screen.Home
                scope.launch { settings.setLastBootCount(bootCount) }
            }
            Screen.Home -> HomeScreen(
                clock = clock,
                isDark = isDark,
                brightnessPercent = brightnessPercent,
                brightnessOpen = brightnessOpen,
                actions = actions,
                onToggleTheme = toggleTheme,
                onToggleBrightness = { brightnessOpen = !brightnessOpen },
                onCloseBrightness = { brightnessOpen = false },
                onBrightnessChange = { brightnessPercent = it; brightness.apply(it) },
                onBrightnessChangeFinished = { scope.launch { settings.setUserBrightness(brightnessPercent) } },
                onOpenDrawer = { brightnessOpen = false; screen = Screen.Drawer },
                nowPlaying = shownNow,
                // Botões vão para a fonte que o card está mostrando.
                onPlay = { if (nowSource == NowPlayingSource.Jancar) jancarMedia.play() else nowPlaying.play() },
                onPause = {
                    if (nowSource == NowPlayingSource.Jancar) jancarMedia.pause() else nowPlaying.pause()
                    // Pausou de propósito: não retomar ao ligar a central.
                    scope.launch { settings.setLastSource(com.rocha.jancarlauncher.media.LastSource.CLEARED) }
                },
                onNext = { if (nowSource == NowPlayingSource.Jancar) jancarMedia.next() else nowPlaying.next() },
                onPrevious = { if (nowSource == NowPlayingSource.Jancar) jancarMedia.previous() else nowPlaying.previous() },
                onOpenSource = com.rocha.jancarlauncher.media.PlayerSource.target(nowSource, jancarInfo?.mediaType, nowPlaying.packageName)?.let { t -> { actions.open(t) } },
                adbStatus = adbStatus,
                onOpenAdbSettings = { actions.openSettings(SettingsActions.DEVELOPER_OPTIONS) },
                wifi = wifiStatus,
                onScreenOff = { brightnessOpen = false; screen = Screen.Off },
                onOpenDash = { brightnessOpen = false; screen = Screen.Dash },
                onOpenSettings = { brightnessOpen = false; screen = Screen.Settings },
                openThemesRequest = themesRequest,
                onThemesRequestHandled = { themesRequest = false },
                onPickerClosed = { if (themesFromSettings) { themesFromSettings = false; screen = Screen.Settings } },
                onOpenObd = { brightnessOpen = false; obdReturn = Screen.Home; screen = Screen.Obd },
                layout = com.rocha.jancarlauncher.ui.home.HomeLayout.fromName(homeLayoutName),
                onPresetChange = { scope.launch { settings.applyPreset(it.layout.name, it.styleMap()) } },
            )
            Screen.Dash -> DashRoute(onBack = { screen = Screen.Home }, onOpenCar = { screen = Screen.Car })
            Screen.Obd -> com.rocha.jancarlauncher.ui.obd.ObdRoute(onBack = { screen = obdReturn })
            Screen.Car -> CarRoute(onBack = { screen = Screen.Dash })
            Screen.Wallpaper -> com.rocha.jancarlauncher.ui.wallpaper.WallpaperScreen(
                current = wallpaperChoice,
                onChoose = { scope.launch { settings.setWallpaper(it) } },
                onBack = { screen = Screen.Settings },
            )
            Screen.Settings -> com.rocha.jancarlauncher.ui.settings.SettingsScreen(
                onBack = { screen = Screen.Home },
                tab = settingsTab,
                onTabChange = { settingsTab = it },
                sections = listOf(
                    com.rocha.jancarlauncher.ui.settings.SettingsEntry.Group("Aparência"),
                    com.rocha.jancarlauncher.ui.settings.SettingsEntry.Card { com.rocha.jancarlauncher.ui.settings.ThemeSection(
                        themeLabel = com.rocha.jancarlauncher.ui.home.HomeLayout.fromName(homeLayoutName).let { "${it.letter} · ${it.label}" },
                        onOpenThemes = { themesRequest = true; themesFromSettings = true; screen = Screen.Home },
                    ) },
                    com.rocha.jancarlauncher.ui.settings.SettingsEntry.Card { com.rocha.jancarlauncher.ui.settings.UiSizeSection() },
                    com.rocha.jancarlauncher.ui.settings.SettingsEntry.Card { com.rocha.jancarlauncher.ui.settings.WallpaperSection(onOpen = { screen = Screen.Wallpaper }) },
                    com.rocha.jancarlauncher.ui.settings.SettingsEntry.Card { com.rocha.jancarlauncher.ui.settings.ClickSoundSection() },
                    com.rocha.jancarlauncher.ui.settings.SettingsEntry.Group("Carro"),
                    com.rocha.jancarlauncher.ui.settings.SettingsEntry.Card { com.rocha.jancarlauncher.ui.settings.ObdSection(onOpen = { obdReturn = Screen.Settings; screen = Screen.Obd }) },
                    com.rocha.jancarlauncher.ui.settings.SettingsEntry.Card { com.rocha.jancarlauncher.ui.settings.SetupSection(onOpen = { setupRequest = true }) },
                    com.rocha.jancarlauncher.ui.settings.SettingsEntry.Card { com.rocha.jancarlauncher.ui.settings.MusicResumeSection() },
                    com.rocha.jancarlauncher.ui.settings.SettingsEntry.Card { com.rocha.jancarlauncher.ui.settings.AaSafeModeSection() },
                    com.rocha.jancarlauncher.ui.settings.SettingsEntry.Card { com.rocha.jancarlauncher.ui.settings.WheelKeysSection() },
                    com.rocha.jancarlauncher.ui.settings.SettingsEntry.Card { com.rocha.jancarlauncher.ui.settings.DiagLogSection() },
                    com.rocha.jancarlauncher.ui.settings.SettingsEntry.Group("Sistema"),
                    com.rocha.jancarlauncher.ui.settings.SettingsEntry.Card { com.rocha.jancarlauncher.ui.settings.AndroidSettingsSection(onOpen = { actions.openSettings(SettingsActions.MAIN) }) },
                    com.rocha.jancarlauncher.ui.settings.SettingsEntry.Card { com.rocha.jancarlauncher.ui.settings.UpdateSection() },
                    com.rocha.jancarlauncher.ui.settings.SettingsEntry.Card { com.rocha.jancarlauncher.ui.settings.CrashReportSection() },
                    com.rocha.jancarlauncher.ui.settings.SettingsEntry.Group("Monitor"),
                    com.rocha.jancarlauncher.ui.settings.SettingsEntry.Card { com.rocha.jancarlauncher.ui.settings.MonitorSection() },
                ),
            )
            Screen.Off -> ScreenOffScreen(onWake = { screen = ScreenOffPolicy.afterWake(Screen.Off) })
            Screen.Drawer -> DrawerScreen(
                isDark = isDark,
                gateway = gateway,
                actions = actions,
                onBack = { screen = Screen.Home },
            )
            }
        }
    }
    }
    }
    }
}

private val ScreenSaver = Saver<Screen?, String>(
    save = { ScreenRestore.save(it) },
    restore = { ScreenRestore.restore(it) },
)
