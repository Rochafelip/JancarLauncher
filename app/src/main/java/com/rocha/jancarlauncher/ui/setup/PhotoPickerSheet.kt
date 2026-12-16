package com.rocha.jancarlauncher.ui.setup

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.rocha.jancarlauncher.profile.PhotoImporter
import com.rocha.jancarlauncher.ui.settings.SettingsButton
import com.rocha.jancarlauncher.ui.theme.JTheme
import com.rocha.jancarlauncher.ui.theme.JancarType
import java.io.File

/**
 * Escolha da foto do carro: tenta o seletor do Android; sem app para abrir (central sem Galeria), mostra as
 * imagens copiadas para `Android/data/<app>/files/fotos`. [onPicked] recebe o JPEG já reduzido ([PhotoImporter.import]).
 */
@Composable
fun PhotoPickerSheet(profileId: String, onPicked: (File) -> Unit, modifier: Modifier = Modifier, label: String = "Escolher a foto do carro") {
    val ctx = LocalContext.current
    val c = JTheme.colors
    var local by remember { mutableStateOf<List<File>>(emptyList()) }
    var msg by remember { mutableStateOf<String?>(null) }

    fun take(uri: Uri) {
        PhotoImporter.import(ctx, uri, profileId)?.let(onPicked) ?: run { msg = "Não consegui abrir essa foto." }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> if (uri != null) take(uri) }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsButton(label, accent = true, onClick = {
            msg = null
            try { picker.launch("image/*") } catch (_: ActivityNotFoundException) {
                local = PhotoImporter.listLocal(ctx)
                msg = if (local.isEmpty()) "Sem Galeria nesta central. Copie a foto por pendrive para a pasta fotos do app e toque de novo." else null
            }
        })
        local.forEach { f -> SettingsButton(f.name, onClick = { take(Uri.fromFile(f)) }) }
        msg?.let { BasicText(it, style = JancarType.body.copy(color = c.muted)) }
    }
}
