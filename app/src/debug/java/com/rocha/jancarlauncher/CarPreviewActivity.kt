package com.rocha.jancarlauncher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import com.rocha.jancarlauncher.obd.ObdClient
import com.rocha.jancarlauncher.obd.Trip
import com.rocha.jancarlauncher.ui.car3d.CarPhoto
import com.rocha.jancarlauncher.ui.car3d.CarScreen
import com.rocha.jancarlauncher.ui.dash.DashModel
import com.rocha.jancarlauncher.ui.theme.JancarTheme

/**
 * Prévia da tela do Carro com estados falsos (só debug), para testar luzes, setas e portas sem o carro.
 * `adb shell am start -n com.rocha.jancarlauncher/.CarPreviewActivity --es open fl,rr,trunk --ez lights true --es turn left`
 * - open: portas abertas, separadas por vírgula (fl, fr, rl, rr, trunk, hood); sem o extra, tudo fechado.
 * - lights: farol aceso. turn: left | right | hazard. light: tema claro.
 * - rpm, speed, fuel (--ei): valores dos mostradores (padrão 873 rpm, 0 km/h, 49 L).
 * - obd (--ez): OBD falso conectado (consumo no relógio pequeno e no visor); sem o extra, sem OBD.
 * - mode (--es): Daily | Sport (modo do shift light; o botão do topo também troca).
 * - demo (--ez): roteiro animado de ~32 s em loop (FoxDemo) com tudo funcionando; etiqueta DEMO na tela
 *   (aceita `--es mode Sport` para começar no BRAVO).
 * - fog (--ez): farol de milha aceso. low / high (--ez): farol baixo / alto (o alto fica azul no relógio e no carro).
 * - headSize, headPower, fogSize, fogPower (--ef): tamanho e intensidade das luzes da foto (1 = o desenho
 *   original; sem o extra vale o padrão de [CarPhoto.TUNING]). Ex.: `--ez lights true --ez fog true --ef fogPower 2.5`.
 *   Achou os números bons? Copie para `CarPhoto.TUNING`.
 * - profile (--es): `generic` abre a tela genérica (a de qualquer carro que não seja o Fox) com um perfil falso, sem gravar nada.
 *   photo (--es): png (recortada) | jpg (foto comum) | portrait (foto em pé) | none. marks (--ez): marcas de exemplo na foto.
 *   scale (--es): diesel (giro até 5 mil, velocímetro 240) | sport (giro até 9 mil). size (--es Normal|Grande|Extra): tamanho da interface.
 * Reabrir com outros extras (`-f 0x10008000` limpa a tarefa) para ver a porta abrindo/fechando.
 */
class CarPreviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val open = intent.getStringExtra("open").orEmpty().split(',').map { it.trim() }.toSet()
        val turn = intent.getStringExtra("turn")
        val reading = DashModel.Reading(
            speed = intent.getIntExtra("speed", 0).toFloat(),
            rpm = intent.getIntExtra("rpm", 873).toFloat(),
            fuelLiters = intent.getIntExtra("fuel", 49).toFloat(),
            outsideTempC = 34.5f,
            odoKm = 68039,
            doors = DashModel.Doors(
                frontLeft = "fl" in open, frontRight = "fr" in open,
                rearLeft = "rl" in open, rearRight = "rr" in open,
                trunk = "trunk" in open, hood = if ("hood" in open) true else null,
            ),
            headlightOn = intent.getBooleanExtra("lights", false),
            turnLeft = turn == "left" || turn == "hazard",
            turnRight = turn == "right" || turn == "hazard",
            fogOn = intent.getBooleanExtra("fog", false),
            lowBeamOn = intent.getBooleanExtra("low", false),
            highBeamOn = intent.getBooleanExtra("high", false),
        )
        val base = CarPhoto.TUNING
        val tuning = CarPhoto.Tuning(
            head = CarPhoto.Intensity(
                intent.getFloatExtra("headSize", base.head.size), intent.getFloatExtra("headPower", base.head.power),
            ),
            fog = CarPhoto.Intensity(
                intent.getFloatExtra("fogSize", base.fog.size), intent.getFloatExtra("fogPower", base.fog.power),
            ),
        )
        val light = intent.getBooleanExtra("light", false)
        val obd = intent.getBooleanExtra("obd", false)
        val demo = intent.getBooleanExtra("demo", false)
        val generic = intent.getStringExtra("profile") == "generic"
        val fakeProfile = if (generic) previewProfile(intent.getStringExtra("photo"), intent.getBooleanExtra("marks", false), intent.getStringExtra("scale")) else null
        setContent {
            com.rocha.jancarlauncher.ui.theme.UiScaleProvider(com.rocha.jancarlauncher.ui.theme.UiScale.Size.fromName(intent.getStringExtra("size"))) {
            JancarTheme(dark = !light) {
                if (demo) {
                    DemoCar(tuning, DashModel.DriveMode.fromName(intent.getStringExtra("mode"))) { finish() }
                    return@JancarTheme
                }
                var mode by remember { mutableStateOf(DashModel.DriveMode.fromName(intent.getStringExtra("mode"))) }
                // Cor do Fox: --es paint Vermelho|Preto|Branco|... (toque na foto troca na prévia).
                var paint by remember { mutableStateOf(com.rocha.jancarlauncher.ui.car3d.CarPaint.fromName(intent.getStringExtra("paint"))) }
                CarScreen(
                    reading, canConnected = true, onBack = { finish() },
                    obdLive = if (obd) ObdClient.Live(
                        ObdClient.Status.Connected, speedKmh = reading.speed,
                        litersPerHour = 4.4f, kmPerLiter = if ((reading.speed ?: 0f) > 3f) 14.1f else null, coolantC = intent.getFloatExtra("water", 90f), oilC = intent.getFloatExtra("oil", 104f), batteryV = 14.1f,
                        supported = setOf(0x5C),
                    ) else ObdClient.Live(),
                    trip = if (obd) Trip(liters = 10.3, km = 133.2) else Trip(),
                    mode = mode, onModeChange = { mode = it },
                    lightTuning = tuning,
                    paint = paint, onPaintChange = { paint = it },
                    profile = fakeProfile,
                    screenMode = if (generic) com.rocha.jancarlauncher.ui.car3d.CarScreenMode.Generic else com.rocha.jancarlauncher.ui.car3d.CarScreenMode.Fox,
                )
            }
            }
        }
    }

    /** Perfil falso para a prévia genérica; as fotos de teste saem da foto do Fox e da foto de fundo da Home, gravadas em `filesDir/profile`. */
    private fun previewProfile(photo: String?, marks: Boolean, scale: String?): com.rocha.jancarlauncher.profile.CarProfile {
        val dir = java.io.File(filesDir, "profile").apply { mkdirs() }
        fun save(name: String, bmp: android.graphics.Bitmap, fmt: android.graphics.Bitmap.CompressFormat) {
            java.io.File(dir, name).outputStream().use { bmp.compress(fmt, 90, it) }
        }
        val fox = assets.open("car/photo.png").use { android.graphics.BitmapFactory.decodeStream(it) }
        val wall = android.graphics.BitmapFactory.decodeResource(resources, R.drawable.home_wallpaper)
        val ref = when (photo) {
            "png" -> { save("preview-cutout.png", fox, android.graphics.Bitmap.CompressFormat.PNG); "file:preview-cutout.png" }
            "jpg" -> { save("preview-card.jpg", wall, android.graphics.Bitmap.CompressFormat.JPEG); "file:preview-card.jpg" }
            "portrait" -> {
                val m = android.graphics.Matrix().apply { postRotate(90f) }
                save("preview-portrait.jpg", android.graphics.Bitmap.createBitmap(wall, 0, 0, wall.width, wall.height, m, true), android.graphics.Bitmap.CompressFormat.JPEG)
                "file:preview-portrait.jpg"
            }
            else -> null
        }
        val sc = when (scale) {
            "diesel" -> com.rocha.jancarlauncher.ui.car3d.ClusterScale.sanitized(5, 4.2f, 240)
            "sport" -> com.rocha.jancarlauncher.ui.car3d.ClusterScale.sanitized(9, 7.5f, 280)
            else -> com.rocha.jancarlauncher.ui.car3d.ClusterScale.FOX
        }
        val m = if (marks) com.rocha.jancarlauncher.ui.car3d.CarMarkers(
            head = androidx.compose.ui.geometry.Offset(0.28f, 0.52f), fog = androidx.compose.ui.geometry.Offset(0.30f, 0.70f),
            turnLeft = androidx.compose.ui.geometry.Offset(0.22f, 0.58f), turnRight = androidx.compose.ui.geometry.Offset(0.12f, 0.57f),
            doors = mapOf(
                CarPhoto.Door.FrontLeft to androidx.compose.ui.geometry.Offset(0.60f, 0.52f), CarPhoto.Door.RearLeft to androidx.compose.ui.geometry.Offset(0.78f, 0.45f),
                CarPhoto.Door.Trunk to androidx.compose.ui.geometry.Offset(0.90f, 0.30f), CarPhoto.Door.FrontRight to androidx.compose.ui.geometry.Offset(0.40f, 0.20f),
                CarPhoto.Door.RearRight to androidx.compose.ui.geometry.Offset(0.70f, 0.15f),
            ),
        ) else null
        return com.rocha.jancarlauncher.profile.CarProfile(
            id = "preview", name = "Meu carro", brand = null, model = null, year = null, photo = ref, palette = null,
            tankLiters = 50f, displacementL = 1.0f, flex = true, source = com.rocha.jancarlauncher.profile.DataSource.Obd,
            hasPaintMask = false, cluster = sc, markers = m,
        )
    }
}

/** Modo DEMO: roda o roteiro do [FoxDemo] a ~20 quadros/s, somando o trip, com a etiqueta DEMO por cima. */
@Composable
private fun DemoCar(tuning: CarPhoto.Tuning, startMode: DashModel.DriveMode, onBack: () -> Unit) {
    var seconds by remember { mutableStateOf(0.0) }
    var trip by remember { mutableStateOf(Trip(liters = 10.3, km = 133.2)) }
    var mode by remember { mutableStateOf(startMode) }
    LaunchedEffect(Unit) {
        val start = System.nanoTime()
        var last = start
        while (true) {
            delay(50)
            val now = System.nanoTime()
            val dt = (now - last) / 1e9
            last = now
            seconds = (now - start) / 1e9
            val f = FoxDemo.at(seconds, mode)
            trip = trip.add(f.obd.litersPerHour ?: 0f, f.reading.speed ?: 0f, dt)
        }
    }
    val frame = FoxDemo.at(seconds, mode)
    Box(Modifier.fillMaxSize()) {
        CarScreen(
            frame.reading, canConnected = true, onBack = onBack, obdLive = frame.obd, trip = trip,
            mode = mode, onModeChange = { mode = it }, lightTuning = tuning,
        )
        BasicText(
            "DEMO",
            style = TextStyle(color = Color(0xFF0A0B0F), fontSize = 13.sp, fontWeight = FontWeight.W600, letterSpacing = 2.sp),
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 26.dp)
                .background(Color(0xFFFFB43A), RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}
