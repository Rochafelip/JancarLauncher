package com.rocha.jancarlauncher.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Box
import com.rocha.jancarlauncher.ui.theme.JTheme
import com.rocha.jancarlauncher.ui.theme.JancarType

/** Glossário recolhível (A6 da auditoria): "O que são estes termos?" abre uma linha por termo. */
@Composable
fun HelpNote(terms: List<Pair<String, String>>, modifier: Modifier = Modifier, title: String = "O que são estes termos?") {
    val c = JTheme.colors
    var open by rememberSaveable(title) { mutableStateOf(false) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.heightIn(min = 48.dp).clickable(role = Role.Button, onClickLabel = if (open) "Fechar a ajuda" else "Abrir a ajuda") { open = !open }, contentAlignment = Alignment.CenterStart) {
            BasicText((if (open) "▾ " else "▸ ") + title, style = JancarType.body.copy(color = c.accent, fontSize = 16.sp))
        }
        if (open) terms.forEach { (term, text) ->
            BasicText("$term — $text", style = JancarType.body.copy(color = c.muted, fontSize = 15.sp), modifier = Modifier.padding(start = 12.dp))
        }
    }
}

/** Termos usados nas telas de OBD e do Monitor, em português claro. */
object Glossary {
    val Obd = listOf(
        "OBD" to "a tomada de diagnóstico do carro; o adaptador Bluetooth lê dela.",
        "PID" to "o código de um sensor (cada leitura, como giro ou temperatura, tem o seu).",
        "Carga" to "quanto do motor está sendo exigido, de 0 a 100%.",
        "Borboleta" to "a válvula que abre quando você acelera; mostra o quanto o pedal está pressionado.",
        "Tensão do módulo" to "a voltagem que chega à central do motor (bateria/alternador).",
        "Falha / DTC" to "código que a central do motor guarda quando algo sai do normal.",
    )
    val Monitor = listOf(
        "RAM" to "memória de trabalho da central; cheia demais, tudo fica lento.",
        "Swap" to "memória emprestada do armazenamento; usada, indica falta de RAM.",
        "CPU" to "o quanto o processador está ocupado.",
        "Carga (CPU)" to "quantas tarefas esperam o processador; acima de 4 a central está sobrecarregada.",
        "Atraso" to "o quanto o relógio interno atrasou; atraso alto é a tela travando.",
    )
}
