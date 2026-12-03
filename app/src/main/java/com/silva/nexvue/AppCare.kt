package com.silva.nexvue

import android.text.format.DateUtils
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.silva.nexvue.data.AppUpdater
import com.silva.nexvue.data.AutoBackup
import com.silva.nexvue.data.MusicLibrary
import com.silva.nexvue.data.UpdateState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Ajustes › Actualizaciones: versión instalada, buscar, descargar e instalar sin salir de la app. */
@Composable
internal fun UpdatesCard(updater: AppUpdater) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by updater.state.collectAsStateWithLifecycle()
    Column(
        Modifier.fillMaxWidth().glass(RoundedCornerShape(14.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Versión instalada", fontWeight = FontWeight.SemiBold)
            Text(updater.installedVersion, color = Accent, fontSize = 13.sp)
        }
        val detail = when (val update = state) {
            UpdateState.Idle -> "Nexvue busca versiones nuevas cada vez que se abre."
            UpdateState.Checking -> "Buscando…"
            UpdateState.UpToDate -> "Tienes la última versión."
            is UpdateState.Available -> "Nexvue ${update.version} está disponible. Tus datos se conservan al actualizar."
            is UpdateState.Downloading -> "Descargando ${update.version}… ${(update.progress * 100).toInt()} %"
            is UpdateState.Ready -> "Lista para instalar. Si Android lo pide, permite instalar apps desde Nexvue."
            is UpdateState.Failed -> update.message
        }
        Text(detail, color = Muted, fontSize = 13.sp)
        (state as? UpdateState.Downloading)?.let {
            LinearProgressIndicator(progress = { it.progress }, Modifier.fillMaxWidth(), trackColor = Color.White.copy(alpha = .12f))
        }
        when (val update = state) {
            is UpdateState.Available -> HeroButton("Descargar e instalar", Icons.Default.Download, Modifier.fillMaxWidth()) {
                scope.launch {
                    updater.download(update)
                    (updater.state.value as? UpdateState.Ready)?.let { updater.install(context, it) }
                }
            }
            is UpdateState.Ready -> HeroButton("Instalar", Icons.Default.InstallMobile, Modifier.fillMaxWidth()) {
                updater.install(context, update)
            }
            UpdateState.Checking, is UpdateState.Downloading -> Unit
            else -> HeroButton("Buscar actualización", Icons.Default.Refresh, Modifier.fillMaxWidth()) {
                scope.launch { updater.check() }
            }
        }
    }
}

/** Ajustes › Tus datos: copia automática fuera de la app, exportar y restaurar. */
@Composable
internal fun YourDataCard(library: MusicLibrary, backup: AutoBackup) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val savedAt by backup.savedAt.collectAsStateWithLifecycle()
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(library.export().toByteArray()) } != null
                }.getOrDefault(false)
            }
            Toast.makeText(context, if (ok) "Copia guardada" else "No se pudo guardar la copia", Toast.LENGTH_SHORT).show()
        }
    }
    val restore = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val text = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() }
                }.getOrNull()
            }
            val ok = text != null && library.import(text)
            Toast.makeText(context, if (ok) "Biblioteca restaurada" else "Ese archivo no es una copia de Nexvue",
                Toast.LENGTH_LONG).show()
        }
    }
    Column(
        Modifier.fillMaxWidth().glass(RoundedCornerShape(14.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Favoritos, historial, listas y búsquedas", fontWeight = FontWeight.SemiBold)
        Text(
            if (backup.supported) {
                val time = if (savedAt == 0L) "todavía no se ha guardado" else "guardada " +
                    DateUtils.getRelativeTimeSpanString(savedAt, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS)
                "Copia automática en ${AutoBackup.LOCATION} ($time). Ese archivo no se borra al desinstalar: " +
                    "después de reinstalar, toca «Restaurar copia» y elígelo."
            } else "Exporta una copia antes de desinstalar y restáurala después.",
            color = Muted, fontSize = 13.sp,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HeroButton("Exportar", Icons.Default.Save, Modifier.weight(1f)) {
                export.launch("nexvue-copia.json")
            }
            HeroButton("Restaurar copia", Icons.Default.Restore, Modifier.weight(1f)) {
                restore.launch(arrayOf("application/json", "application/octet-stream", "text/plain"))
            }
        }
    }
}
