package com.rocha.jancarlauncher.ui.car3d

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import com.rocha.jancarlauncher.JancarApp
import com.rocha.jancarlauncher.obd.ObdClient
import com.rocha.jancarlauncher.obd.Trip
import com.rocha.jancarlauncher.ui.components.JIconButton
import com.rocha.jancarlauncher.ui.dash.DashModel
import com.rocha.jancarlauncher.ui.dash.GearModel
import com.rocha.jancarlauncher.ui.dash.ModeButton
import com.rocha.jancarlauncher.ui.dash.shiftBlink
import com.rocha.jancarlauncher.ui.dash.rememberGear
import com.rocha.jancarlauncher.ui.dash.TURN_BLINK_HALF_MS
import com.rocha.jancarlauncher.ui.dash.dash
import com.rocha.jancarlauncher.ui.dash.latched
import com.rocha.jancarlauncher.ui.icons.JIcons
import com.rocha.jancarlauncher.ui.theme.JTheme
import com.rocha.jancarlauncher.ui.theme.JancarTheme
import com.rocha.jancarlauncher.ui.theme.JancarType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Tela do Fox (aberta pelo Painel). Arranjo "A" escolhido no Claude Design (2026-11-14): o **painel de instrumentos
 * original** do carro redesenhado da foto do dono ([FoxCluster]) — conta-giros à esquerda, velocímetro à direita — e,
 * no meio, a **foto real** do Fox ([CarPhoto]) com faróis/setas/portas por cima, setas do painel e o visor âmbar.
 * Antes repetia o Painel (faixa de RPM e números); agora cada tela tem seu papel. Mesmos dados do Painel
 * ([DashModel.reading]) + consumo/viagem do OBD; nada aqui é simulado.
 */
@Composable
fun CarRoute(onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as JancarApp
    val car by app.carService.state.collectAsState()
    // CAN: a conexão é contada (Painel e Carro podem estar na tela ao mesmo tempo durante a troca).
    val can = app.canBus
    DisposableEffect(can) {
        can.connect()
        onDispose { can.disconnect() }
    }
    val canConnected by can.connected.collectAsState()
    val canDash by can.dashboard.collectAsState()
    val canCabin by can.cabin.collectAsState()
    val canLights by can.lights.collectAsState()
    val obdLive by app.obd.live.collectAsState()
    val obdTrip by app.obd.trip.collectAsState()
    val savedMode by app.settings.driveMode.collectAsState(initial = null)
    val health by app.health.health.collectAsState()
    val savedPaint by app.settings.carPaint.collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    val profile by app.activeProfile.collectAsState()
    CarScreen(
        DashModel.reading(car, canDash, canCabin, canLights), canConnected, onBack, obdLive, obdTrip,
        DashModel.DriveMode.fromName(savedMode),
        onModeChange = { scope.launch { app.settings.setDriveMode(it.name) } },
        health = health,
        paint = CarPaint.fromName(savedPaint),
        onPaintChange = { scope.launch { app.settings.setCarPaint(it.name) } },
        profile = profile,
        screenMode = CarScreenMode.of(profile),
    )
}

@Composable
fun CarScreen(
    reading: DashModel.Reading,
    canConnected: Boolean,
    onBack: () -> Unit,
    obdLive: ObdClient.Live = ObdClient.Live(),
    trip: Trip = Trip(),
    mode: DashModel.DriveMode = DashModel.DriveMode.Daily,
    onModeChange: (DashModel.DriveMode) -> Unit = {},
    /** Tamanho/intensidade das luzes da foto (a prévia de debug troca para testar; o app usa [CarPhoto.TUNING]). */
    lightTuning: CarPhoto.Tuning = CarPhoto.TUNING,
    /** Avisos de bateria/água pelo OBD: acende a luz da bateria no conta-giros. */
    health: DashModel.Health = DashModel.Health(),
    /** Cor do Fox (só por diversão; toque na foto abre a fileira de cores). */
    paint: CarPaint = CarPaint.Original,
    onPaintChange: (CarPaint) -> Unit = {},
    /** Perfil ativo e qual tela abrir; as prévias de debug ficam no Fox. */
    profile: com.rocha.jancarlauncher.profile.CarProfile? = null,
    screenMode: CarScreenMode = CarScreenMode.Fox,
) {
    // Painel de carro é escuro de verdade: esta tela fica sempre no tema escuro.
    JancarTheme(dark = true) {
        CarScreenContent(reading, canConnected, onBack, obdLive, trip, mode, onModeChange, lightTuning, health, paint, onPaintChange, profile, screenMode)
    }
}

@Composable
private fun CarScreenContent(
    reading: DashModel.Reading,
    canConnected: Boolean,
    onBack: () -> Unit,
    obdLive: ObdClient.Live,
    trip: Trip,
    mode: DashModel.DriveMode,
    onModeChange: (DashModel.DriveMode) -> Unit,
    lightTuning: CarPhoto.Tuning,
    health: DashModel.Health,
    paint: CarPaint,
    onPaintChange: (CarPaint) -> Unit,
    profile: com.rocha.jancarlauncher.profile.CarProfile?,
    screenMode: CarScreenMode,
) {
    val c = JTheme.colors
    val generic = screenMode == CarScreenMode.Generic
    val photoState by rememberCarPhoto(profile, generic)
    val photo: PhotoLoad = photoState
    val spec = remember(profile, generic) {
        if (generic) (profile?.markers ?: CarMarkers(null, null, null, null, emptyMap())).toSpec() else CarPhoto.SPEC
    }
    // Fileira de cores: abre tocando na foto e some 6 s depois do último toque.
    var picking by remember { mutableStateOf(false) }
    var touchedAt by remember { mutableLongStateOf(0L) }
    LaunchedEffect(picking, touchedAt) { if (picking) { delay(12_000); picking = false } }
    val r = reading

    // Setas: mesmo pisca do Painel (o CAN manda a alavanca fixa em 1); seta do painel e da foto piscam juntas.
    val left = latched(r.turnLeft == true)
    val right = latched(r.turnRight == true)
    val blinking = left || right
    var lit by remember { mutableStateOf(true) }
    LaunchedEffect(blinking) {
        lit = true
        while (blinking) {
            delay(TURN_BLINK_HALF_MS)
            lit = !lit
        }
    }
    var graceOver by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(4_000); graceOver = true }
    val noCarData = graceOver && !canConnected
    // Marcha e sugestão de troca (mesmo modo DIA A DIA / BRAVO do Painel), no visor como nos VW mais novos.
    val gear = rememberGear(r.rpm, r.speed)
    val gearHint = GearModel.hintText(GearModel.suggest(gear, r.rpm, r.speed, mode))

    // O painel é uma composição fixa (desenhada para 1024×534 dp). Com "Tamanho da interface" Grande/Extra a área útil
    // encolhe em dp; aqui a tela se ajusta sozinha à área (nunca cresce além do desenho).
    val engineOn = (r.rpm ?: 0f) > 400f
    val oilKnown = obdLive.oilC != null || com.rocha.jancarlauncher.obd.ElmProtocol.OIL in obdLive.supported
    val openDoors = CarPhoto.openDoors(r.doors)
    BoxWithConstraints(Modifier.fillMaxSize().background(ClusterBg)) {
        val fit = minOf(1f, maxWidth.value / DESIGN_W, maxHeight.value / DESIGN_H)
        val base = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(base.density * fit, base.fontScale)) {
        Box(Modifier.fillMaxSize()) {
        // Área útil da central ~534dp de altura (a barra da Jancar ocupa o topo).
        Column(Modifier.fillMaxSize().padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth().padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                JIconButton(JIcons.Back, "Voltar", onBack)
                Spacer(Modifier.width(16.dp))
                BasicText(if (generic) CarScreenMode.title(profile) else "FOX", style = JancarType.caption.copy(color = c.faint))
                Spacer(Modifier.weight(1f))
                if (noCarData) BasicText("Sem dados do carro", style = JancarType.appTag.copy(color = dash.warn))
                Spacer(Modifier.width(20.dp))
                // Modo do shift light (o mesmo do Painel: trocado aqui, vale lá).
                ModeButton(mode) { onModeChange(mode.next()) }
            }

            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                // Esquerda: a foto do carro (portas abertas em balões, farol e setas acendem nela) e as setas dos lados.
                Column(Modifier.width(PHOTO_W), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(width = PHOTO_W, height = PHOTO_H), contentAlignment = Alignment.Center) {
                        when (val ph = photo) {
                            is PhotoLoad.Ready -> {
                            val portrait = ph.frame == com.rocha.jancarlauncher.profile.PhotoFrame.Frame.Card &&
                                com.rocha.jancarlauncher.profile.PhotoFrame.isPortrait(ph.image.width, ph.image.height)
                            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(if (portrait) Modifier.fillMaxHeight().aspectRatio(ph.image.width.toFloat() / ph.image.height, matchHeightConstraintsFirst = true) else Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CarPhotoView(
                                ph.image, spec,
                                headlights = r.anyHeadlight,
                                highBeam = r.highBeamOn == true,
                                turnLeftLit = left && lit,
                                turnRightLit = right && lit,
                                doors = r.doors,
                                modifier = photoModifier(ph).clickable(
                                    enabled = !generic && paintAvailable(ph.body) && (com.rocha.jancarlauncher.profile.LocalActiveProfile.current?.hasPaintMask ?: true),
                                    onClickLabel = "Trocar a cor do carro",
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) { picking = !picking; touchedAt = System.currentTimeMillis() },
                                fogLights = r.fogOn == true,
                                tuning = lightTuning,
                                body = ph.body,
                                paint = paint,
                                showTags = !portrait,
                            )
                            }
                            if (portrait) OpenDoorsList(r.doors, Modifier.weight(1f))
                            }
                            }
                            PhotoLoad.Missing -> BasicText(if (generic) "Sem foto do carro. Escolha uma em Ajustes › Carro › Refazer o assistente" else "Foto do carro não encontrada",
                                style = JancarType.body.copy(color = c.muted, textAlign = androidx.compose.ui.text.style.TextAlign.Center),
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp))
                            PhotoLoad.Loading -> {}
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ClusterArrow(left = true, on = left && lit)
                        LightChips(r)
                        ClusterArrow(left = false, on = right && lit)
                    }
                }
                // Direita: aviso de porta, velocidade grande e o conta-giros pequeno (com a água e o shift light).
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DoorBanner(openDoors, r.speed)
                    Row(Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(verticalArrangement = Arrangement.Center) {
                            BasicText(
                                r.speed?.let { it.toInt().toString() } ?: "—",
                                style = androidx.compose.ui.text.TextStyle(fontFamily = com.rocha.jancarlauncher.ui.theme.Inter, fontWeight = FontWeight.W600, fontSize = 128.sp, lineHeight = 128.sp, color = if (r.speed == null) c.faint else Color(0xFFEEF0F2)),
                                maxLines = 1, softWrap = false,
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                BasicText("km/h", style = JancarType.panelTitle.copy(color = c.muted, fontSize = 22.sp))
                                if (gear != null || !gearHint.isNullOrEmpty()) BasicText(
                                    "${gear ?: ""} ${gearHint ?: ""}".trim(),
                                    style = JancarType.panelTitle.copy(color = DoorAmber, fontSize = 26.sp, fontWeight = FontWeight.W700),
                                )
                            }
                        }
                        val atShift = DashModel.shiftStage(r.rpm, mode) == DashModel.ShiftStage.Shift
                        AnalogGauge(
                            GaugeKind.Tach, r.rpm, FoxCluster.coolantFraction(obdLive), lamp = r.anyHeadlight, lampHigh = r.highBeamOn == true,
                            size = GAUGE, modifier = Modifier,
                            shiftMode = mode,
                            shiftBlink = if (atShift) shiftBlink() else null,
                            battery = health.batteryV?.let { health.battery != null },
                            scale = if (generic) (profile?.cluster ?: ClusterScale.FOX) else ClusterScale.FOX,
                        )
                    }
                }
            }

            // Fileira de sensores: o que o condutor vigia numa viagem. Cada um muda de cor e escreve a palavra.
            Row(Modifier.fillMaxWidth().height(CARDS_H), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val waterLevel = CarSensors.water(obdLive.coolantC, health.overheat)
                SensorCard("Água", obdLive.coolantC?.let { "%.0f °C".format(it) } ?: "—", waterLevel, Modifier.weight(1f), word = CarSensors.word(waterLevel))
                if (oilKnown) {
                    val oilLevel = CarSensors.oil(obdLive.oilC)
                    SensorCard("Óleo", obdLive.oilC?.let { "%.0f °C".format(it) } ?: "—", oilLevel, Modifier.weight(1f), word = CarSensors.word(oilLevel))
                }
                val batV = health.batteryV ?: obdLive.batteryV
                val batLevel = CarSensors.battery(batV, engineOn)
                SensorCard("Bateria", batV?.let { "%.1f V".format(it).replace('.', ',') } ?: "—", batLevel, Modifier.weight(1f), word = CarSensors.word(batLevel), note = if (batV != null && engineOn) "carregando" else null)
                val fuelLevel = CarSensors.fuel(r.fuelLiters)
                SensorCard("Combustível", r.fuelLiters?.let { "%.0f L".format(it) } ?: "—", fuelLevel, Modifier.weight(1f), word = CarSensors.word(fuelLevel, reserve = true))
                SensorCard(
                    "Consumo",
                    obdLive.kmPerLiter?.let { "%.1f km/L".format(it).replace('.', ',') } ?: obdLive.litersPerHour?.let { "%.1f L/h".format(it).replace('.', ',') } ?: "—",
                    CarSensors.Level.None, Modifier.weight(1f),
                    note = "viagem ${FoxCluster.lcdConsumption(trip)} km/L",
                )
                SensorCard("Externa", FoxCluster.lcdTemp(r.outsideTempC), CarSensors.Level.None, Modifier.weight(1f))
            }
        }
        if (picking) {
            PaintPicker(
                current = paint,
                onPick = { onPaintChange(it); touchedAt = System.currentTimeMillis() },
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp),
            )
        }
        }
        }
    }
}

/** Aviso de porta aberta (andando fica vermelho e piscante no Painel; aqui sempre visível quando há alguma aberta). */
@Composable
private fun DoorBanner(open: Set<CarPhoto.Door>, speed: Float?) {
    val moving = (speed ?: 0f) >= DashModel.DOOR_ALERT_KMH
    Box(Modifier.fillMaxWidth().height(44.dp), contentAlignment = Alignment.CenterStart) {
        if (open.isNotEmpty()) {
            val bg = if (moving) Color(0xFFE05050) else DoorAmber
            Row(
                Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp)).background(bg).padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText("PORTA ABERTA", style = JancarType.chip.copy(color = Color(0xFF17130B), fontWeight = FontWeight.W800, letterSpacing = 1.sp))
                BasicText(CarPhoto.Door.entries.filter { it in open }.joinToString(", ") { it.label.lowercase().replaceFirstChar { c -> c.uppercase() } }, style = JancarType.body.copy(color = Color(0xFF17130B), fontSize = 16.sp))
            }
        }
    }
}

/** Luzes acesas: farol, farol alto e milha (o fio do chicote não separa baixo de lanterna; ver CLAUDE.md). */
@Composable
private fun LightChips(r: DashModel.Reading) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (r.anyHeadlight) Chip(if (r.highBeamOn == true) "FAROL ALTO" else "FAROL", if (r.highBeamOn == true) Color(0xFF6FA3D8) else Color(0xFF4CAF7A))
        if (r.fogOn == true) Chip("MILHA", Color(0xFF4CAF7A))
    }
}

@Composable
private fun Chip(text: String, color: Color) {
    Box(Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(50)).background(color.copy(alpha = 0.18f)).padding(horizontal = 12.dp, vertical = 6.dp)) {
        BasicText(text, style = JancarType.chip.copy(color = color, fontSize = 15.sp, fontWeight = FontWeight.W700, letterSpacing = 0.5.sp))
    }
}

/** Área para a qual o painel foi desenhado (a central 1024×600 menos a barra da Jancar). */
private const val DESIGN_W = 1024f
private const val DESIGN_H = 534f
private val GAUGE = 230.dp
private val CARDS_H = 96.dp
/** Caixa da foto do carro (a foto tem proporção ~1,78:1). Antes 290×156; maior que isso encosta nos relógios. */
private val PHOTO_W = 372.dp
private val PHOTO_H = 210.dp
private val PHOTO_TOP = 4.dp
private val ClusterBg = Color(0xFF060709)

/** Foto em pé: sem balões sobre ela, as portas abertas aparecem numa lista ao lado (cápsulas âmbar com o nome). */
@Composable
private fun OpenDoorsList(doors: DashModel.Doors, modifier: Modifier = Modifier) {
    val open = CarPhoto.openDoors(doors)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.Start) {
        CarPhoto.Door.entries.filter { it in open }.forEach { d ->
            Box(Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(50)).background(DoorAmber).padding(horizontal = 10.dp, vertical = 4.dp)) {
                BasicText(d.label, style = JancarType.caption.copy(color = Color(0xFF17130B), fontWeight = androidx.compose.ui.text.font.FontWeight.W700))
            }
        }
    }
}

/** Foto solta ocupa a caixa; foto comum vira um cartão arredondado na proporção dela. */
private fun photoModifier(ph: PhotoLoad.Ready): Modifier = when (ph.frame) {
    com.rocha.jancarlauncher.profile.PhotoFrame.Frame.Cutout -> Modifier.fillMaxSize()
    com.rocha.jancarlauncher.profile.PhotoFrame.Frame.Card -> Modifier
        .aspectRatio(ph.image.width.toFloat() / ph.image.height.coerceAtLeast(1))
        .clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
}
