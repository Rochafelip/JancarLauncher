package com.rocha.jancarlauncher.ui.setup

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocha.jancarlauncher.ui.car3d.CarPhoto
import com.rocha.jancarlauncher.ui.settings.SettingsButton
import com.rocha.jancarlauncher.ui.theme.JTheme
import com.rocha.jancarlauncher.ui.theme.JancarType
import java.io.File

/**
 * Passo "Marcar na foto": a foto do carro e um pedido por vez (farol, setas, portas). O toque vira fração da imagem
 * ([PhotoTap]); "Não aparece" pula; "Desfazer" volta um. Sem foto, só avisa.
 */
@Composable
fun MarkerStep(photoFile: File?, flow: MarkerFlow) {
    val c = JTheme.colors
    val bmp = remember(photoFile) { photoFile?.let { BitmapFactory.decodeFile(it.path) } }
    if (bmp == null) {
        BasicText("Escolha uma foto no passo anterior para marcar farol e portas. Pode pular.", style = JancarType.body.copy(color = c.muted))
        return
    }
    var tick by remember { mutableStateOf(0) } // o fluxo é uma classe simples: o contador refaz a tela
    var box by remember { mutableStateOf(Size.Zero) }
    val current = flow.current.also { tick }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        BasicText(
            current?.prompt ?: "Pronto. Toque em Próximo.",
            style = JancarType.chip.copy(color = c.fg, fontSize = 20.sp),
            modifier = Modifier.weight(1f),
        )
        SettingsButton("Não aparece", onClick = { flow.skip(); tick++ })
        SettingsButton("Desfazer", onClick = { flow.undo(); tick++ })
    }
    Box(
        Modifier.fillMaxWidth().height(PHOTO_H).clip(RoundedCornerShape(12.dp)).background(Color.Black)
            .onSizeChanged { box = Size(it.width.toFloat(), it.height.toFloat()) }
            .pointerInput(bmp, flow) {
                detectTapGestures { tap ->
                    if (flow.done) return@detectTapGestures
                    PhotoTap.toFraction(tap, bmp.width, bmp.height, box)?.let { flow.place(it); tick++ }
                }
            },
    ) {
        Image(bmp.asImageBitmap(), null, Modifier.fillMaxWidth().height(PHOTO_H), contentScale = ContentScale.Fit)
        Canvas(Modifier.fillMaxWidth().height(PHOTO_H)) {
            tick.let {}
            val (origin, size) = CarPhoto.fit(bmp.width, bmp.height, this.size)
            flow.placed().forEach { (_, p) ->
                val at = Offset(origin.x + p.x * size.width, origin.y + p.y * size.height)
                drawCircle(Color(0xFFFFB020), 9.dp.toPx(), at)
                drawCircle(Color.White, 9.dp.toPx(), at, style = Stroke(2.dp.toPx()))
            }
        }
    }
}

/** Altura da foto no passo: baixa o bastante para os botões e a foto caberem sem rolar (área útil ~534 dp). */
private val PHOTO_H = 160.dp
