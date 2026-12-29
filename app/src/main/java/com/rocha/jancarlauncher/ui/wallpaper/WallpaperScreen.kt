package com.rocha.jancarlauncher.ui.wallpaper

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocha.jancarlauncher.profile.WallpaperChoice
import com.rocha.jancarlauncher.profile.wallpaperPainterFor
import com.rocha.jancarlauncher.ui.components.JIconButton
import com.rocha.jancarlauncher.ui.components.OnPhotoSurfaces
import com.rocha.jancarlauncher.ui.components.PhotoBackdrop
import com.rocha.jancarlauncher.ui.components.Pressable
import com.rocha.jancarlauncher.ui.icons.JIcons
import com.rocha.jancarlauncher.ui.setup.PhotoPickerSheet
import com.rocha.jancarlauncher.ui.theme.JTheme
import com.rocha.jancarlauncher.ui.theme.JancarType
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private class Option(val choice: String?, val label: String)

/**
 * Papel de parede (pedido do dono, 2026-12-25: "uma tela para o usuário trocar o papel de parede já usado"): prévia à esquerda
 * (com o véu e um relógio de exemplo, para ver se o texto fica legível) e as opções à direita: a foto do carro (padrão),
 * a foto do próprio usuário, degradês prontos e um fundo liso. Tocar numa opção aplica na hora em todas as telas.
 */
@Composable
fun WallpaperScreen(current: String?, onChoose: (String?) -> Unit, onBack: () -> Unit) {
    val c = JTheme.colors
    val ctx = LocalContext.current
    var version by remember { mutableIntStateOf(0) }
    val dir = remember { File(ctx.filesDir, "profile") }
    val userFile = remember(version, current) { dir.listFiles { f -> f.name.startsWith("wallpaper-") }?.maxByOrNull { it.name }?.name }
    val options = buildList {
        add(Option(null, "Foto do carro"))
        if (userFile != null) add(Option(WallpaperChoice.fileChoice(userFile), "Minha foto"))
        WallpaperChoice.presets.forEach { add(Option(WallpaperChoice.gradient(it.id), it.label)) }
        add(Option(WallpaperChoice.SOLID, "Liso"))
    }
    val shown = current?.takeIf { cur -> options.any { it.choice == cur } }
    val label = options.firstOrNull { it.choice == shown }?.label ?: "Foto do carro"

    Box(Modifier.fillMaxSize().background(c.bg)) {
        PhotoBackdrop(dim = 0.86f)
        OnPhotoSurfaces {
            Column(Modifier.fillMaxSize().padding(start = 64.dp, end = 64.dp, top = 28.dp, bottom = 24.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    JIconButton(JIcons.Back, "Voltar", onBack, size = 52.dp, iconSize = 22.dp)
                    Column {
                        BasicText("Papel de parede", style = JancarType.h1.copy(color = c.fg, fontSize = 26.sp))
                        BasicText("Atual: $label", style = JancarType.body.copy(color = c.faint, fontSize = 14.sp))
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    Column(Modifier.width(340.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Preview(shown)
                        if (com.rocha.jancarlauncher.profile.rememberWallpaperWeak(shown)) BasicText(
                            "Fundo muito claro: o relógio e os textos podem ficar difíceis de ler.",
                            style = JancarType.body.copy(color = androidx.compose.ui.graphics.Color(0xFFE0A030), fontSize = 14.sp),
                        )
                        PhotoPickerSheet(
                            profileId = "wallpaper",
                            label = "Escolher uma foto",
                            onPicked = { picked ->
                                val name = WallpaperChoice.newFileName(picked.extension.ifEmpty { "jpg" }, System.currentTimeMillis())
                                runCatching {
                                    dir.listFiles { f -> f.name.startsWith("wallpaper-") }?.forEach { it.delete() }
                                    picked.copyTo(File(dir, name), overwrite = true)
                                    picked.delete()
                                }.onSuccess { onChoose(WallpaperChoice.fileChoice(name)); version++ }
                            },
                        )
                    }
                    Column(
                        Modifier.weight(1f).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        options.chunked(3).forEach { row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                row.forEach { o -> Tile(o, selected = o.choice == shown, modifier = Modifier.weight(1f)) { onChoose(o.choice) } }
                                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Como a Home ficaria: o fundo, o véu do tema e um relógio de exemplo. */
@Composable
private fun Preview(choice: String?) {
    val c = JTheme.colors
    val shape = RoundedCornerShape(16.dp)
    val time = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }
    Box(Modifier.fillMaxWidth().height(200.dp).clip(shape).border(1.dp, c.surfaceBorder, shape)) {
        Image(wallpaperPainterFor(choice), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(c.bg.copy(alpha = 0.45f)))
        BasicText(time, style = JancarType.clockLarge.copy(color = c.fg, fontSize = 48.sp, lineHeight = 48.sp), modifier = Modifier.padding(16.dp))
    }
}

@Composable
private fun Tile(option: Option, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = JTheme.colors
    val shape = RoundedCornerShape(14.dp)
    Pressable(onClick = onClick, shape = shape, modifier = modifier.height(104.dp), description = option.label) { _, _ ->
        Box(
            Modifier.fillMaxSize().clip(shape)
                .border(if (selected) 3.dp else 1.dp, if (selected) c.accent else c.surfaceBorder, shape),
        ) {
            Image(wallpaperPainterFor(option.choice), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Row(
                Modifier.align(Alignment.BottomStart).fillMaxWidth().background(c.bg.copy(alpha = 0.72f)).padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                BasicText(option.label, style = JancarType.chip.copy(color = c.fg, fontSize = 15.sp))
                if (selected) BasicText("✓", style = JancarType.chip.copy(color = c.accent, fontSize = 15.sp))
            }
        }
    }
}
