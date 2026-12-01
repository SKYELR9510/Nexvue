package com.silva.nexvue

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.DownloadDone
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
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver") }
                SectionTitle("Descargas")
            }
            DownloadStorageCard(state)
        }
        if (state.ready.isNotEmpty()) item {
            OutlinedTextField(query, { query = it }, modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Buscar en descargas") }, singleLine = true,
                trailingIcon = { IconButton(onClick = { alphabetical = !alphabetical }) {
                    Icon(Icons.AutoMirrored.Outlined.Sort, if (alphabetical) "Orden original" else "Ordenar por título",
                        tint = if (alphabetical) Accent else Paper)
                } })
        }
        if (tracks.isNotEmpty()) item {
            Button(onClick = { play(tracks, 0) }, modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Default.PlayArrow, null, Modifier.size(20.dp))
                Text("Reproducir todo", Modifier.padding(start = 6.dp), fontWeight = FontWeight.SemiBold)
            }
        }
        if (!state.loaded) item { TrackListSkeleton(4) }
        if (state.active.isNotEmpty()) item { Subheading("En curso") }
        items(state.active, key = { "active:" + it.track.url }) { download ->
            Column(Modifier.animateItem(fadeInSpec = tween(200), placementSpec = tween(260, easing = EaseInOutStrong),
                fadeOutSpec = tween(150)).fillMaxWidth().glass(RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(download.track.title, fontWeight = FontWeight.Medium, maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        Text(download.percent?.let { "$it %" } ?: "Preparando descarga", color = Muted, fontSize = 13.sp)
                    }
                    TextButton(onClick = { cancel(download.track.url) }) { Text("Cancelar") }
                }
                val percent = download.percent
                // Avanza a ritmo constante entre actualizaciones en vez de saltar de un porcentaje a otro.
                val smoothPercent by animateFloatAsState((percent ?: 0) / 100f, tween(250, easing = LinearEasing),
                    label = "Progreso de descarga")
                if (percent == null) LinearProgressIndicator(Modifier.fillMaxWidth().padding(bottom = 4.dp),
                    trackColor = Color.White.copy(alpha = .12f))
                else LinearProgressIndicator(progress = { smoothPercent }, modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                    trackColor = Color.White.copy(alpha = .12f))
            }
        }
        if (state.loaded && state.ready.isEmpty() && state.active.isEmpty()) item {
            Column(
                Modifier.fillMaxWidth().padding(top = 86.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(Icons.Outlined.Download, null, tint = Accent)
                Subheading("Aún no hay descargas")
                Text("Abre el menú de una canción y toca Descargar audio.", color = Muted)
                Button(onClick = browse) { Text("Buscar música") }
            }
        }
        if (state.ready.isNotEmpty() && tracks.isEmpty()) item { Text("Sin resultados en Descargas.", color = Muted) }
        if (saved.isNotEmpty()) item { Subheading("Guardado en este dispositivo") }
        items(saved, key = { it.track.url }) { entry ->
            Row(Modifier.animateItem(fadeInSpec = tween(200), placementSpec = tween(260, easing = EaseInOutStrong),
                fadeOutSpec = tween(150)), verticalAlignment = Alignment.CenterVertically) {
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

internal fun fileSize(bytes: Long): String =
    if (bytes == 0L) "0 MB" else String.format(Locale.getDefault(), "%.1f MB", bytes / 1_000_000.0)

/**
 * Descarga en bloque de una lista, álbum o artista. Indica cuántas pistas faltan, cuántas están
 * en curso y se desactiva cuando todo está guardado.
 */
@Composable
internal fun DownloadAllButton(tracks: List<Track>, state: OfflineState, modifier: Modifier = Modifier, download: () -> Unit) {
    val saved = remember(tracks, state.ready) {
        val ready = state.ready.mapTo(HashSet()) { it.track.url }
        tracks.count { it.url in ready }
    }
    val running = remember(tracks, state.active) {
        val active = state.active.mapTo(HashSet()) { it.track.url }
        tracks.count { it.url in active }
    }
    val missing = tracks.size - saved - running
    val done = tracks.isNotEmpty() && saved == tracks.size
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier.fillMaxWidth().height(48.dp).glass(shape)
            .pressable(shape, enabled = missing > 0, pressedScale = .97f, onClick = download)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        when {
            done -> Icon(Icons.Outlined.DownloadDone, null, Modifier.size(20.dp), tint = Accent)
            running > 0 -> androidx.compose.material3.CircularProgressIndicator(
                Modifier.size(18.dp), color = Accent, strokeWidth = 2.dp)
            else -> Icon(Icons.Outlined.Download, null, Modifier.size(20.dp), tint = Accent)
        }
        Text(
            when {
                done -> "Todo descargado"
                missing == 0 -> "Descargando ${songsLabel(running)}…"
                saved + running > 0 -> "Descargar las ${songsLabel(missing)} que faltan"
                else -> "Descargar todo · ${songsLabel(missing)}"
            },
            Modifier.weight(1f), color = if (missing > 0) Paper else Muted,
            fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
        if (saved > 0 && !done) Text("$saved/${tracks.size}", color = Muted, fontSize = 13.sp)
    }
}
