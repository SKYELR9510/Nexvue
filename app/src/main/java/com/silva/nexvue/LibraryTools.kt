package com.silva.nexvue

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PlaylistRemove
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.silva.nexvue.data.LocalPlaylist
import com.silva.nexvue.data.MusicFilter
import com.silva.nexvue.data.Track

internal fun songsLabel(count: Int): String = if (count == 1) "1 canción" else "$count canciones"

@Composable
internal fun PlaylistNameDialog(original: String?, close: () -> Unit, save: (String) -> Boolean) {
    var name by rememberSaveable(original) { mutableStateOf(original.orEmpty()) }
    var conflict by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(if (original == null) "Crear lista" else "Renombrar lista") },
        text = {
            OutlinedTextField(name, { name = it.take(80); conflict = false }, label = { Text("Nombre de la lista") },
                singleLine = true, isError = conflict, supportingText = {
                    if (conflict) Text("Elige un nombre disponible.")
                })
        },
        confirmButton = {
            Button(onClick = { if (save(name.trim())) close() else conflict = true },
                enabled = name.isNotBlank()) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = close) { Text("Cancelar") } },
    )
}

@Composable
internal fun PlaylistDetail(
    list: LocalPlaylist,
    back: () -> Unit,
    rename: () -> Unit,
    delete: () -> Unit,
    removeTrack: (String) -> Unit,
    togglePinned: () -> Unit,
    offline: com.silva.nexvue.data.OfflineState,
    downloadList: () -> Unit,
    play: (List<Track>, Int) -> Unit,
    options: (Track) -> Unit,
) {
    var query by rememberSaveable(list.name) { mutableStateOf("") }
    var alphabetical by rememberSaveable(list.name) { mutableStateOf(false) }
    var showActions by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var removal by remember { mutableStateOf<Track?>(null) }
    val filtered = list.tracks.filter { it.title.contains(query.trim(), true) || it.artist.contains(query.trim(), true) }
    val tracks = if (alphabetical) filtered.sortedBy { it.title.lowercase() } else filtered
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false }, title = { Text("¿Eliminar «${list.name}»?") },
        text = { Text("Las canciones de otras listas y sus descargas se conservan.") },
        confirmButton = { TextButton(onClick = { confirmDelete = false; delete() }) { Text("Eliminar") } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } },
    )
    removal?.let { track ->
        AlertDialog(
            onDismissRequest = { removal = null }, title = { Text("¿Quitar «${track.title}»?") },
            confirmButton = { TextButton(onClick = { removeTrack(track.url); removal = null }) { Text("Quitar de la lista") } },
            dismissButton = { TextButton(onClick = { removal = null }) { Text("Cancelar") } },
        )
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                IconButton(onClick = { alphabetical = !alphabetical }) {
                    Icon(Icons.AutoMirrored.Outlined.Sort,
                        if (alphabetical) "Volver al orden original" else "Ordenar por título",
                        tint = if (alphabetical) Accent else Paper)
                }
                androidx.compose.foundation.layout.Box {
                    IconButton(onClick = { showActions = true }) { FigmaIcon(R.raw.nexvue_more, "Opciones de lista") }
                    DropdownMenu(expanded = showActions, onDismissRequest = { showActions = false }) {
                        DropdownMenuItem(
                            text = { Text(if (list.pinned) "Desfijar lista" else "Fijar en biblioteca") },
                            onClick = { showActions = false; togglePinned() },
                        )
                        DropdownMenuItem(text = { Text("Renombrar") }, onClick = { showActions = false; rename() },
                            leadingIcon = { Icon(Icons.Outlined.Edit, null) })
                        DropdownMenuItem(text = { Text("Eliminar lista") }, onClick = { showActions = false; confirmDelete = true })
                    }
                }
            }
            EditorialCollectionHero(
                list.name, list.tracks.firstOrNull()?.artwork, MusicFilter.PLAYLISTS,
                songsLabel(list.tracks.size), back,
                play = tracks.takeIf { it.isNotEmpty() }?.let { { play(tracks, 0) } },
            )
        }
        item {
            OutlinedTextField(query, { query = it }, modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Buscar en esta lista") }, singleLine = true)
        }
        if (tracks.isNotEmpty()) item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(onClick = { play(tracks, 0) }) { Text("Reproducir todo") }
            }
        }
        if (list.tracks.isNotEmpty()) item {
            DownloadAllButton(list.tracks, offline, Modifier.padding(top = 4.dp), download = downloadList)
        }
        if (tracks.isEmpty()) item {
            Text(if (query.isBlank()) "Añade canciones desde el menú de una pista." else "Sin resultados.", color = Muted)
        }
        items(tracks, key = Track::url) { track ->
            Row(Modifier.animateItem(fadeInSpec = tween(200), placementSpec = tween(260, easing = EaseInOutStrong),
                fadeOutSpec = tween(150)), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    TrackRow(track, { play(tracks, tracks.indexOf(track)) }, { options(track) })
                }
                IconButton(onClick = { removal = track }) { Icon(Icons.Outlined.PlaylistRemove, "Quitar de esta lista") }
            }
        }
    }
}
