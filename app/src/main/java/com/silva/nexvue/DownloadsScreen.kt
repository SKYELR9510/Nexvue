package com.silva.nexvue

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.silva.nexvue.data.OfflineState
import com.silva.nexvue.data.Track
import java.util.Locale

@Composable
internal fun DownloadsScreen(
    state: OfflineState,
    back: () -> Unit,
    browse: () -> Unit,
    play: (List<Track>, Int) -> Unit,
    cancel: (String) -> Unit,
    remove: (String) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var alphabetical by rememberSaveable { mutableStateOf(false) }
    val saved = state.ready.filter { it.track.title.contains(query.trim(), ignoreCase = true) ||
        it.track.artist.contains(query.trim(), ignoreCase = true) }
        .let { if (alphabetical) it.sortedBy { entry -> entry.track.title.lowercase() } else it }
    val tracks = saved.map { it.track }
    var pendingRemoval by remember { mutableStateOf<Track?>(null) }
    pendingRemoval?.let { track ->
        AlertDialog(
            onDismissRequest = { pendingRemoval = null },
            title = { Text("¿Quitar la descarga?") },
            text = { Text("Se eliminará el audio guardado de «${track.title}» del teléfono.") },
            confirmButton = {
                TextButton({ remove(track.url); pendingRemoval = null }) { Text("Quitar") }
            },
            dismissButton = { TextButton({ pendingRemoval = null }) { Text("Cancelar") } },
        )
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RoundControl(R.raw.nexvue_down, "Volver a biblioteca", back)
                SectionTitle("Descargas")
            }
            Text("${songsLabel(state.ready.size)} sin conexión · ${fileSize(state.ready.sumOf { it.bytes })}", color = Muted)
        }
        if (state.ready.isNotEmpty()) item {
            OutlinedTextField(query, { query = it }, modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Buscar en descargas") }, singleLine = true,
                trailingIcon = { IconButton(onClick = { alphabetical = !alphabetical }) {
                    Icon(Icons.AutoMirrored.Outlined.Sort, if (alphabetical) "Orden original" else "Ordenar por título",
                        tint = if (alphabetical) Lime else Paper)
                } })
        }
        if (tracks.isNotEmpty()) item {
            Button(onClick = { play(tracks, 0) }) { Text("Reproducir todo") }
        }
        if (state.active.isNotEmpty()) item { Subheading("En curso") }
        items(state.active, key = { "active:" + it.track.url }) { download ->
            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(download.track.title, fontWeight = FontWeight.Medium)
                        Text(download.percent?.let { "$it %" } ?: "Preparando descarga", color = Muted)
                    }
                    TextButton(onClick = { cancel(download.track.url) }) { Text("Cancelar") }
                }
                val percent = download.percent
                if (percent == null) LinearProgressIndicator(Modifier.fillMaxWidth())
                else LinearProgressIndicator(progress = { percent / 100f }, modifier = Modifier.fillMaxWidth())
            }
        }
        if (state.ready.isEmpty() && state.active.isEmpty()) item {
            Column(
                Modifier.fillMaxWidth().padding(top = 86.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(Icons.Outlined.Download, null, tint = Lime)
                Subheading("Aún no hay descargas")
                Text("Abre el menú de una canción y toca Descargar audio.", color = Muted)
                Button(onClick = browse) { Text("Buscar música") }
            }
        }
        if (state.ready.isNotEmpty() && tracks.isEmpty()) item { Text("Sin resultados en Descargas.", color = Muted) }
        items(saved, key = { it.track.url }) { entry ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    TrackRow(entry.track, { play(tracks, tracks.indexOf(entry.track)) })
                }
                IconButton(onClick = { pendingRemoval = entry.track }) {
                    Icon(Icons.Outlined.DeleteOutline, "Quitar descarga")
                }
            }
        }
    }
}

private fun fileSize(bytes: Long): String =
    if (bytes == 0L) "0 MB" else String.format(Locale.getDefault(), "%.1f MB", bytes / 1_000_000.0)
