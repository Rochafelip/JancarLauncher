package com.rocha.jancarlauncher.ui.drawer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocha.jancarlauncher.launch.Kind
import com.rocha.jancarlauncher.launch.PackageGateway
import com.rocha.jancarlauncher.ui.UiActions
import com.rocha.jancarlauncher.ui.components.AppTile
import com.rocha.jancarlauncher.ui.components.JIcon
import com.rocha.jancarlauncher.ui.components.JIconButton
import com.rocha.jancarlauncher.ui.components.OnPhotoSurfaces
import com.rocha.jancarlauncher.ui.components.PhotoBackdrop
import com.rocha.jancarlauncher.ui.components.Pressable
import com.rocha.jancarlauncher.ui.icons.JIcons
import com.rocha.jancarlauncher.ui.theme.JTheme
import com.rocha.jancarlauncher.ui.theme.LocalJancarColors
import com.rocha.jancarlauncher.ui.theme.isLight
import androidx.compose.ui.graphics.Color
import com.rocha.jancarlauncher.ui.theme.JancarType
import com.rocha.jancarlauncher.ui.theme.screenStyles
import com.rocha.jancarlauncher.ui.theme.ScreenStyles

private fun DrawerIcon.vector(): ImageVector = when (this) {
    DrawerIcon.Vlc -> JIcons.Vlc
    DrawerIcon.NewPipe -> JIcons.NewPipe
    DrawerIcon.FDroid -> JIcons.FDroid
    DrawerIcon.Lightning -> JIcons.Lightning
    DrawerIcon.Gallery -> JIcons.Gallery
    DrawerIcon.Video -> JIcons.Video
    DrawerIcon.Folder -> JIcons.Folder
    DrawerIcon.BtMusic -> JIcons.BtMusic
    DrawerIcon.Eq -> JIcons.Eq
    DrawerIcon.Vehicle -> JIcons.Vehicle
    DrawerIcon.Scrcpy -> JIcons.Scrcpy
    DrawerIcon.Obd -> JIcons.Obd
    DrawerIcon.Games -> JIcons.Games
    DrawerIcon.Web -> JIcons.Lightning
    DrawerIcon.Factory -> JIcons.Home
    DrawerIcon.Phone -> JIcons.Phone
}

/** Um app da gaveta pronto para desenhar: ícone, nome, etiqueta e se está instalado. */
private class DrawerItem(val entry: DrawerEntry, val enabled: Boolean, val onClick: () -> Unit) {
    val icon get() = entry.icon.vector()
    val tag get() = DrawerTag.of(enabled, entry.tag)
}

@Composable
fun DrawerScreen(
    isDark: Boolean,
    gateway: PackageGateway,
    actions: UiActions,
    onBack: () -> Unit,
) {
    val c = JTheme.colors
    // Recalculado cada vez que a gaveta abre (apps podem ter sido instalados/desativados).
    val availability = remember(gateway) { DrawerCatalog.entries.associate { it.id to DrawerCatalog.isAvailable(it, gateway) } }
    val installed = DrawerCatalog.installedCount(gateway)
    val items = DrawerCatalog.entries.map { e -> DrawerItem(e, availability.getValue(e.id)) { actions.openDrawerEntry(DrawerCatalog.resolved(e, gateway)) } }
    // Versão escolhida na galeria (aba Gaveta).
    val style = screenStyles().drawer
    val factory = { actions.openDrawerEntry(DrawerCatalog.factory) }

    Box(Modifier.fillMaxSize().background(c.bg)) {
        PhotoBackdrop(dim = 0.84f)
        OnPhotoSurfaces {
            // Tema claro: o véu da foto (84%) e os blocos (84%) são quase da mesma cor; borda mais forte e legenda mais escura
            // para os blocos e o "APP/SISTEMA" não sumirem (2026-12-06).
            val base = JTheme.colors
            val colors = if (base.isLight) base.copy(surfaceBorder = Color(16 / 255f, 18 / 255f, 22 / 255f, 0.22f), faint = base.muted) else base
            androidx.compose.runtime.CompositionLocalProvider(LocalJancarColors provides colors) {
                when (style) {
                    ScreenStyles.Drawer.Atual -> DrawerAtual(items, installed, onBack, factory)
                    ScreenStyles.Drawer.Grade -> DrawerGrade(items, installed, onBack, factory)
                }
            }
        }
    }
}

@Composable
private fun Header(title: String, subtitle: String?, onBack: () -> Unit, onFactory: () -> Unit) {
    val c = JTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        JIconButton(JIcons.Back, "Voltar para a tela inicial", onBack, size = 52.dp, iconSize = 22.dp, shape = RoundedCornerShape(14.dp))
        BasicText(title, style = JancarType.h1.copy(color = c.fg, fontSize = 26.sp))
        if (subtitle != null) BasicText(subtitle, style = JancarType.body.copy(color = c.muted, fontSize = 15.sp))
        Spacer(Modifier.weight(1f))
        FactoryButton(onFactory)
    }
}

/** Atual: 7 colunas em cima (eram 6; com o Vídeo são 13 apps e 3 fileiras não cabem na altura da central). */
@Composable
private fun DrawerAtual(items: List<DrawerItem>, installed: Int, onBack: () -> Unit, onFactory: () -> Unit) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val c = JTheme.colors
    // Tamanho Extra (altura útil < 450dp): margens e blocos menores; antes a 2ª fileira perdia os nomes (2026-12-06).
    val tight = maxHeight < 450.dp
    Column(Modifier.fillMaxSize().padding(start = if (tight) 24.dp else 64.dp, end = if (tight) 24.dp else 64.dp, top = if (tight) 14.dp else 44.dp, bottom = if (tight) 14.dp else 40.dp)) {
        Row(Modifier.fillMaxWidth().padding(bottom = if (tight) 10.dp else 34.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                JIconButton(JIcons.Back, "Voltar para a tela inicial", onBack)
                Column {
                    BasicText("Todos os apps", style = JancarType.h1.copy(color = c.fg))
                    BasicText(DrawerCatalog.installedLabel(installed), style = JancarType.body.copy(color = c.muted), modifier = Modifier.padding(top = 2.dp))
                }
            }
            FactoryButton(onFactory)
        }
        Column(verticalArrangement = Arrangement.spacedBy(if (tight) 10.dp else 16.dp)) {
            items.chunked(7).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(if (tight) 10.dp else 16.dp)) {
                    row.forEach { item ->
                        AppTile(
                            icon = item.icon, name = item.entry.name,
                            tag = if (item.entry.tag == Kind.App) "App" else "Sistema",
                            enabled = item.enabled, onClick = item.onClick, modifier = Modifier.weight(1f), compact = tight,
                        )
                    }
                    // Última fileira incompleta: mantém a largura dos blocos.
                    repeat(7 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** Grade grande: 4×3 blocos na tela toda; app não instalado diz "Não instalado". */
@Composable
private fun DrawerGrade(items: List<DrawerItem>, installed: Int, onBack: () -> Unit, onFactory: () -> Unit) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val c = JTheme.colors
    // Largura útil < 900dp (Tamanho Extra): menos margem e ícone menor, para o nome do app caber (antes virava "Ne...").
    val tightW = maxWidth < 900.dp
    Column(Modifier.fillMaxSize().padding(start = 40.dp, end = 40.dp, top = 22.dp, bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Header("Todos os apps", "$installed de ${DrawerCatalog.appCount} instalados", onBack, onFactory)
        items.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                row.forEach { item ->
                    Pressable(onClick = item.onClick, shape = RoundedCornerShape(18.dp), modifier = Modifier.weight(1f).fillMaxHeight().alpha(if (item.enabled) 1f else 0.7f), description = item.entry.name) { _, _ ->
                        Row(Modifier.fillMaxSize().padding(horizontal = if (tightW) 10.dp else 20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (tightW) 10.dp else 16.dp)) {
                            Box(Modifier.size(if (tightW) 40.dp else 56.dp).background(c.surfaceHover, RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
                                JIcon(item.icon, c.icon, if (tightW) 22.dp else 28.dp)
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                BasicText(item.entry.name, style = JancarType.tileLabel.copy(color = c.fg, fontSize = 19.sp), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                BasicText(item.tag, style = JancarType.appTag.copy(color = c.muted, letterSpacing = 0.2.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** Volta ao launcher de fábrica da central; o botão HOME continua levando a este app. */
@Composable
private fun FactoryButton(onClick: () -> Unit) {
    val c = JTheme.colors
    Pressable(onClick = onClick, shape = RoundedCornerShape(16.dp), modifier = Modifier.height(52.dp), description = "Abrir o launcher original da central") { _, _ ->
        Row(Modifier.fillMaxHeight().padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            JIcon(JIcons.Home, c.icon, 24.dp)
            BasicText("Launcher original", style = JancarType.chip.copy(color = c.fg))
        }
    }
}
