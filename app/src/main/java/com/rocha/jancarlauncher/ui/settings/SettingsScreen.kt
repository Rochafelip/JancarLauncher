package com.rocha.jancarlauncher.ui.settings

import com.rocha.jancarlauncher.ui.components.focusRing
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocha.jancarlauncher.BuildConfig
import com.rocha.jancarlauncher.ui.components.JIconButton
import com.rocha.jancarlauncher.ui.components.OnPhotoSurfaces
import com.rocha.jancarlauncher.ui.components.PhotoBackdrop
import com.rocha.jancarlauncher.ui.icons.JIcons
import com.rocha.jancarlauncher.ui.theme.Dimens
import com.rocha.jancarlauncher.ui.theme.JTheme
import com.rocha.jancarlauncher.ui.theme.JancarType

/**
 * Ajustes do launcher (aberta pelo chip "Ajustes" da Home): uma coluna de seções em grupos (Aparência, Carro, Sistema). Cada recurso
 * novo entra como uma seção (Relatório de erros, Atualizar, Retomar a música); a versão instalada fica no fim.
 */
@Composable
fun SettingsScreen(onBack: () -> Unit, sections: List<SettingsEntry>) {
    val c = JTheme.colors
    Box(Modifier.fillMaxSize().background(c.bg)) {
        PhotoBackdrop(dim = 0.86f)
        OnPhotoSurfaces {
            Column(Modifier.fillMaxSize().padding(start = 64.dp, end = 64.dp, top = 36.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    JIconButton(JIcons.Back, "Voltar para a tela inicial", onBack, size = 52.dp, iconSize = 22.dp)
                    BasicText("Ajustes", style = JancarType.h1.copy(color = c.fg, fontSize = 26.sp))
                }
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = 20.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    val all = sections + SettingsEntry.Card { SettingsCard("Versão instalada") { BasicText(BuildConfig.VERSION_NAME, style = JancarType.body.copy(color = c.muted)) } }
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        val cols = SettingsLayout.columns(maxWidth.value)
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            SettingsLayout.rows(all.map { it is SettingsEntry.Group }, cols).forEach { row ->
                                if (row.size == 1 && all[row[0]] is SettingsEntry.Group) {
                                    SettingsGroup((all[row[0]] as SettingsEntry.Group).title)
                                } else if (cols == 1) {
                                    (all[row[0]] as SettingsEntry.Card).content()
                                } else {
                                    CompositionLocalProvider(LocalEqualHeight provides true) {
                                        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                            for (i in 0 until cols) {
                                                Box(Modifier.weight(1f).fillMaxHeight()) { row.getOrNull(i)?.let { (all[it] as SettingsEntry.Card).content() } }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Cartão de uma seção dos Ajustes: título e conteúdo. */
@Composable
fun SettingsCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    val c = JTheme.colors
    val shape = RoundedCornerShape(Dimens.RadiusCard)
    Column(
        Modifier.fillMaxWidth().then(if (LocalEqualHeight.current) Modifier.fillMaxHeight() else Modifier).clip(shape).background(c.surface).border(1.dp, c.surfaceBorder, shape).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BasicText(title, style = JancarType.panelTitle.copy(color = c.fg))
        content()
    }
}

/** Botão de texto dos Ajustes (altura de toque 56 dp). [accent] = ação principal. */
@Composable
fun SettingsButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, accent: Boolean = false, enabled: Boolean = true) {
    val c = JTheme.colors
    val shape = RoundedCornerShape(Dimens.RadiusButton)
    Box(
        modifier
            .heightIn(min = 56.dp)
            .clip(shape)
            .background(if (accent && enabled) c.accent.copy(alpha = 0.22f) else c.surfaceHover)
            .focusRing().clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(label, style = JancarType.chip.copy(color = if (enabled) c.fg else c.faint))
    }
}

/** Cabeçalho de um grupo de seções dos Ajustes (Aparência, Carro, Sistema). */
@Composable
fun SettingsGroup(title: String) {
    val c = JTheme.colors
    BasicText(title.uppercase(), style = JancarType.caption.copy(color = c.faint, letterSpacing = 1.sp), modifier = Modifier.padding(top = 6.dp))
}

/** Verdadeiro dentro de uma fileira de duas colunas: os cartões vizinhos ficam com a mesma altura. */
private val LocalEqualHeight = compositionLocalOf { false }

/** Uma linha da lista dos Ajustes: cabeçalho de grupo ou cartão de seção. */
sealed interface SettingsEntry {
    data class Group(val title: String) : SettingsEntry
    class Card(val content: @Composable () -> Unit) : SettingsEntry
}

/** Interruptor dos Ajustes: trilho com bolinha (azul ligado) e o texto Ligado/Desligado; o toque em qualquer parte alterna. */
@Composable
fun SettingsToggle(on: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val c = JTheme.colors
    val shape = RoundedCornerShape(Dimens.RadiusButton)
    Row(
        modifier
            .heightIn(min = 56.dp)
            .clip(shape)
            .background(c.surfaceHover)
            .focusRing().clickable(role = Role.Switch) { onChange(!on) }
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.width(52.dp).height(30.dp).clip(RoundedCornerShape(15.dp)).background(if (on) c.accent else c.faint)) {
            Box(
                Modifier.offset(x = if (on) 25.dp else 3.dp, y = 3.dp).size(24.dp).clip(CircleShape).background(c.bg),
            )
        }
        BasicText(if (on) "Ligado" else "Desligado", style = JancarType.chip.copy(color = c.fg))
    }
}
