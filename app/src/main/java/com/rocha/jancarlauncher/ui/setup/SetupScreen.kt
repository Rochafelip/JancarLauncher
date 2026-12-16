package com.rocha.jancarlauncher.ui.setup

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocha.jancarlauncher.JancarApp
import com.rocha.jancarlauncher.profile.BuiltInProfiles
import com.rocha.jancarlauncher.profile.CarProfile
import com.rocha.jancarlauncher.profile.DataSource
import com.rocha.jancarlauncher.profile.Palette
import com.rocha.jancarlauncher.profile.PaletteExtractor
import com.rocha.jancarlauncher.ui.car3d.ClusterScale
import com.rocha.jancarlauncher.ui.components.OnPhotoSurfaces
import com.rocha.jancarlauncher.ui.components.PhotoBackdrop
import com.rocha.jancarlauncher.ui.components.focusRing
import com.rocha.jancarlauncher.ui.settings.SettingsButton
import com.rocha.jancarlauncher.ui.settings.SettingsCard
import com.rocha.jancarlauncher.ui.theme.JTheme
import com.rocha.jancarlauncher.ui.theme.JancarType
import kotlinx.coroutines.launch
import java.io.File

private val ACCENTS = listOf(0xFF5E9FE0, 0xFFE05E5E, 0xFFE0A15E, 0xFFD6C84A, 0xFF5EE08C, 0xFF5EDDE0, 0xFFA05EE0, 0xFFE05EB8).map { it.toInt() }

/**
 * Assistente de primeira abertura (e "Refazer assistente"): um passo por tela. [onDone] depois de salvar o perfil
 * e ativá-lo; [onSkip] = "Configurar depois" (vale o visual de sempre).
 */
@Composable
fun SetupScreen(onDone: () -> Unit, onSkip: () -> Unit) {
    val ctx = LocalContext.current
    val app = ctx.applicationContext as JancarApp
    val c = JTheme.colors
    val scope = rememberCoroutineScope()
    val flow = remember { SetupFlow() }
    var step by remember { mutableStateOf(flow.step) }
    val id = remember { "car-" + System.currentTimeMillis() }

    var name by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf<String?>(null) }
    var photoFile by remember { mutableStateOf<File?>(null) }
    var palette by remember { mutableStateOf<Palette?>(null) }
    var tank by remember { mutableStateOf(50f) }
    var disp by remember { mutableStateOf(1.0f) }
    var flex by remember { mutableStateOf(true) }
    var source by remember { mutableStateOf(DataSource.CanRaisePq) }
    var mask by remember { mutableStateOf(false) }
    var rpmMaxK by remember { mutableStateOf(ClusterScale.FOX.rpmMaxK) }
    var redFromK by remember { mutableStateOf(ClusterScale.FOX.redFromK) }
    var speedMax by remember { mutableStateOf(ClusterScale.FOX.speedMax) }
    val markerFlow = remember(photoFile) { MarkerFlow() }
    var builtInPhoto by remember { mutableStateOf<String?>(null) }
    val builtIns = remember {
        BuiltInProfiles.list({ d -> ctx.assets.list(d)?.toList().orEmpty() }, { p -> runCatching { ctx.assets.open(p).bufferedReader().readText() }.getOrNull() })
    }

    fun go(ok: Boolean) { if (ok) step = flow.step }

    Box(Modifier.fillMaxSize().background(c.bg)) {
        PhotoBackdrop(dim = 0.86f)
        OnPhotoSurfaces {
            Column(Modifier.fillMaxSize().padding(horizontal = 64.dp, vertical = 28.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                BasicText("Configurar o seu carro · ${step.ordinal + 1} de ${SetupStep.values().size}", style = JancarType.h1.copy(color = c.fg, fontSize = 24.sp))
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    when (step) {
                        SetupStep.Nome -> SettingsCard("Como se chama o seu carro?") {
                            BasicText("Se a central não tiver teclado, toque em Próximo: o nome fica \"Meu carro\" e dá para mudar depois.", style = JancarType.body.copy(color = c.muted))
                            BasicTextField(
                                value = name, onValueChange = { name = it.take(30) }, singleLine = true,
                                textStyle = JancarType.body.copy(color = c.fg, fontSize = 22.sp), cursorBrush = SolidColor(c.accent),
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.surfaceHover).padding(16.dp),
                            )
                            if (builtIns.isNotEmpty()) {
                                BasicText("Ou comece por um modelo pronto:", style = JancarType.body.copy(color = c.muted))
                                builtIns.forEach { b ->
                                    SettingsButton(b.name, onClick = {
                                        name = b.name; brand = b.brand; tank = b.tankLiters ?: tank; disp = b.displacementL ?: disp
                                        flex = b.flex; source = b.source; mask = b.hasPaintMask; palette = b.palette; builtInPhoto = b.photo
                                    })
                                }
                            }
                        }
                        SetupStep.Foto -> SettingsCard("Foto do seu carro") {
                            BasicText("Ela vira o fundo da tela inicial. Uma foto de lado ou de 3/4, com o carro no meio, fica melhor.", style = JancarType.body.copy(color = c.muted))
                            val preview = remember(photoFile) { photoFile?.let { f -> BitmapFactory.decodeFile(f.path)?.asImageBitmap() } }
                            preview?.let { b ->
                                Image(b, null, Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
                            }
                            PhotoPickerSheet(id, onPicked = { f -> photoFile = f; palette = null; builtInPhoto = null })
                        }
                        SetupStep.Marcas -> SettingsCard("Marcar na foto") {
                            BasicText("Para mostrar faróis, setas e portas abertas no lugar certo da foto, na tela do carro.", style = JancarType.body.copy(color = c.muted))
                            MarkerStep(photoFile, markerFlow)
                        }
                        SetupStep.Paleta -> SettingsCard("Cor de destaque") {
                            val p = palette ?: remember(photoFile) {
                                photoFile?.let { f -> BitmapFactory.decodeFile(f.path)?.let { b ->
                                    val px = IntArray(b.width * b.height); b.getPixels(px, 0, b.width, 0, 0, b.width, b.height)
                                    PaletteExtractor.extract(px, b.width, b.height)
                                } } ?: PaletteExtractor.DEFAULT
                            }.also { palette = it }
                            BasicText(if (photoFile != null) "Tirada da sua foto. Toque em outra para trocar." else "Escolha a cor dos botões e destaques.", style = JancarType.body.copy(color = c.muted))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                (listOf(p.accent) + ACCENTS).distinct().forEach { a ->
                                    Box(
                                        Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)).background(Color(a))
                                            .border(if (a == p.accent) 3.dp else 0.dp, c.fg, RoundedCornerShape(12.dp))
                                            .focusRing(RoundedCornerShape(12.dp)).clickable { palette = p.copy(accent = a) },
                                    )
                                }
                            }
                        }
                        SetupStep.Combustivel -> SettingsCard("Tanque, motor e dados") {
                            Stepper("Tanque", "${tank.toInt()} L", { tank = (tank - 5f).coerceAtLeast(20f) }, { tank = (tank + 5f).coerceAtMost(120f) })
                            Stepper("Motor", "${"%.1f".format(java.util.Locale.US, disp)} L", { disp = (disp - 0.1f).coerceAtLeast(0.6f) }, { disp = (disp + 0.1f).coerceAtMost(6f) })
                            Stepper("Giro máx.", "${rpmMaxK * 1000}", { val n = ClusterScale.sanitized(rpmMaxK - 1, redFromK, speedMax); rpmMaxK = n.rpmMaxK; redFromK = n.redFromK }, { val n = ClusterScale.sanitized(rpmMaxK + 1, redFromK, speedMax); rpmMaxK = n.rpmMaxK; redFromK = n.redFromK })
                            Stepper("Faixa vermelha", "${"%.1f".format(java.util.Locale.US, redFromK)} mil", { redFromK = ClusterScale.sanitized(rpmMaxK, redFromK - 0.5f, speedMax).redFromK }, { redFromK = ClusterScale.sanitized(rpmMaxK, redFromK + 0.5f, speedMax).redFromK })
                            Stepper("Velocímetro", "$speedMax km/h", { speedMax = ClusterScale.sanitized(rpmMaxK, redFromK, speedMax - 20).speedMax }, { speedMax = ClusterScale.sanitized(rpmMaxK, redFromK, speedMax + 20).speedMax })
                            SettingsButton(if (flex) "Flex (gasolina e etanol) · toque para mudar" else "Só gasolina · toque para mudar", onClick = { flex = !flex })
                            SettingsButton(
                                if (source == DataSource.CanRaisePq) "Dados do carro: CAN Raise (velocidade, portas, setas) · toque para mudar" else "Dados do carro: só pelo OBD · toque para mudar",
                                onClick = { source = if (source == DataSource.CanRaisePq) DataSource.Obd else DataSource.CanRaisePq },
                            )
                        }
                        SetupStep.Adaptador -> SettingsCard("Adaptador OBD") {
                            BasicText("O adaptador ELM327 é pareado e escolhido em Ajustes › Carro › OBD › Conexão (a busca de adaptadores só roda com o carro parado). Pode fazer isso depois.", style = JancarType.body.copy(color = c.muted))
                        }
                        SetupStep.Permissoes -> SettingsCard("Permissões") {
                            BasicText("Para a faixa sobre o Android Auto e a música na Home. Cada botão abre a tela do Android.", style = JancarType.body.copy(color = c.muted))
                            fun open(i: Intent) {
                                // Sem essa tela no firmware: cai nos Ajustes gerais (mesmo caminho dos chips da Home).
                                runCatching { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.onFailure {
                                    com.rocha.jancarlauncher.launch.SystemSettingsOpener(com.rocha.jancarlauncher.launch.ContextSettingsStarter(ctx)).open(com.rocha.jancarlauncher.launch.SettingsActions.MAIN)
                                }
                            }
                            SettingsButton("Uso de apps (saber o app da frente)", onClick = { open(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) })
                            SettingsButton("Aparecer sobre outros apps", onClick = { open(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}"))) })
                            SettingsButton("Acesso às notificações (música do celular)", onClick = { open(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")) })
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (step == SetupStep.Nome) SettingsButton("Configurar depois", onClick = onSkip)
                    else SettingsButton("Voltar", onClick = { go(flow.back()) })
                    if (step != SetupStep.Nome && !flow.canFinish) SettingsButton("Pular", onClick = { go(flow.skip()) })
                    if (flow.canFinish) {
                        SettingsButton("Concluir", accent = true, onClick = {
                            val photo = photoFile?.let { "file:${it.name}" } ?: builtInPhoto
                            val p = CarProfile(
                                id = id, name = name.trim().ifEmpty { "Meu carro" }, brand = brand, model = null, year = null,
                                photo = photo, palette = palette, tankLiters = tank, displacementL = disp, flex = flex,
                                source = source, hasPaintMask = mask,
                                cluster = ClusterScale.sanitized(rpmMaxK, redFromK, speedMax),
                                markers = if (photoFile != null) markerFlow.result().takeUnless { it.isEmpty() } else null,
                            )
                            scope.launch { app.activateProfile(p); onDone() }
                        })
                    } else {
                        SettingsButton("Próximo", accent = true, onClick = { go(flow.next()) })
                    }
                }
            }
        }
    }
}

@Composable
private fun Stepper(label: String, value: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    val c = JTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        BasicText(label, style = JancarType.body.copy(color = c.muted), modifier = Modifier.size(width = 130.dp, height = 24.dp))
        SettingsButton("−", onClick = onMinus)
        BasicText(value, style = JancarType.chip.copy(color = c.fg), modifier = Modifier.size(width = 90.dp, height = 24.dp))
        SettingsButton("+", onClick = onPlus)
    }
}
