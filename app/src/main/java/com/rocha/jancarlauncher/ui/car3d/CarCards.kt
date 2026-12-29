package com.rocha.jancarlauncher.ui.car3d

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocha.jancarlauncher.ui.car3d.CarSensors.Level
import com.rocha.jancarlauncher.ui.theme.JancarType

private val CardBg = Color(0xFF111317)
private val CardBorder = Color(0xFF1D1F23)
private val OkGreen = Color(0xFF4CAF7A)
private val WarnAmber = Color(0xFFE0A030)
private val BadRed = Color(0xFFE05050)
private val Label = Color(0xFF8C9199)
private val Value = Color(0xFFEEF0F2)

internal fun levelColor(level: Level): Color = when (level) {
    Level.Bad -> BadRed
    Level.Warn -> WarnAmber
    Level.Ok -> OkGreen
    Level.None -> Label
}

/** Cartão de um sensor: nome, valor grande na cor da faixa e, fora do normal, a palavra ("atenção"/"crítico"/"reserva"). */
@Composable
fun SensorCard(label: String, value: String, level: Level, modifier: Modifier = Modifier, word: String? = null, note: String? = null) {
    val shape = RoundedCornerShape(14.dp)
    val color = if (level == Level.Ok || level == Level.None) Value else levelColor(level)
    Column(
        modifier
            .fillMaxHeight()
            .background(CardBg, shape)
            .border(if (level == Level.Warn || level == Level.Bad) 2.dp else 1.dp, if (level == Level.Warn || level == Level.Bad) levelColor(level) else CardBorder, shape)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (level != Level.None) androidx.compose.foundation.layout.Box(Modifier.padding(top = 1.dp).background(levelColor(level), androidx.compose.foundation.shape.CircleShape).padding(5.dp))
            BasicText(label.uppercase(), style = JancarType.caption.copy(color = Label, fontSize = 14.sp, letterSpacing = 1.sp), maxLines = 1, softWrap = false)
        }
        BasicText(value, style = JancarType.panelTitle.copy(color = color, fontSize = 28.sp, fontWeight = FontWeight.W600), maxLines = 1, softWrap = false)
        BasicText(word ?: note ?: " ", style = JancarType.body.copy(color = if (word != null) color else Label, fontSize = 14.sp, fontWeight = if (word != null) FontWeight.W700 else FontWeight.W400), maxLines = 1, softWrap = false)
    }
}
