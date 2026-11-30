package com.silva.nexvue

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.Player
import com.silva.nexvue.data.MusicCatalog
import com.silva.nexvue.data.Track
import kotlinx.coroutines.CancellationException
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RadioSheet(seed: Track, close: () -> Unit, play: (List<Track>, Int) -> Unit) {
    var retry by rememberSaveable(seed.url) { mutableIntStateOf(0) }
    val result by produceState<Result<List<Track>>?>(null, seed.url, retry) {
        value = null
        value = try {
            Result.success(MusicCatalog.radio(seed))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Result.failure(error)
        }
    }
    ModalBottomSheet(onDismissRequest = close, containerColor = Panel) {
        LazyColumn(
            Modifier.fillMaxWidth().heightIn(max = 520.dp).padding(horizontal = 22.dp).padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            item {
                Subheading("Radio de canción")
                Text(seed.title, color = Muted)
            }
            val response = result
            val related = response?.getOrNull().orEmpty()
            when {
                response == null -> item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator()
                        Text("Buscando canciones relacionadas", color = Muted)
                    }
                }
                response.isFailure -> item {
                    Text("No se pudo cargar esta radio.", color = Muted)
                    TextButton(onClick = { retry++ }) { Text("Reintentar") }
                }
                related.isEmpty() -> item { Text("El catálogo no devolvió canciones relacionadas.", color = Muted) }
                else -> {
                    item { Button(onClick = { play(related, 0) }) { Text("Escuchar radio") } }
                    itemsIndexed(related, key = { _, track -> track.url }) { index, track ->
                        TrackRow(track, { play(related, index) })
                    }
                }
            }
        }
    }
}

internal data class PlaybackDetails(val audio: Format?, val video: Format?)

internal fun Player.playbackDetails(): PlaybackDetails {
    fun selected(type: Int): Format? {
        val group = currentTracks.groups.firstOrNull { it.type == type && it.isSelected } ?: return null
        val index = (0 until group.length).firstOrNull(group::isTrackSelected) ?: return null
        return group.getTrackFormat(index)
    }
    return PlaybackDetails(selected(C.TRACK_TYPE_AUDIO), selected(C.TRACK_TYPE_VIDEO))
}

@Composable
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
internal fun PlaybackDetailsCard(details: PlaybackDetails, local: Boolean, speed: Float, onSpeed: (Float) -> Unit) {
    val audio = details.audio
    val video = details.video
    Column(
        Modifier.fillMaxWidth().padding(vertical = 12.dp)
            .background(Raised, RoundedCornerShape(14.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("Ficha de reproducción", color = Paper)
        val audioStats = buildList {
            audio?.sampleMimeType?.let { add(codecName(it)) }
            audio?.bitrate?.takeIf { it > 0 }?.let { add("${it / 1000} kb/s") }
            audio?.sampleRate?.takeIf { it > 0 }?.let { add("${it / 1000f} kHz") }
        }
        Text(if (local) "Modo sin conexión" else "Reproducción estándar", color = Lime, fontSize = 12.sp)
        Text(audioStats.ifEmpty { listOf("Datos de audio aún no disponibles") }.joinToString(" · "), color = Muted, fontSize = 13.sp)
        if (video != null && video.height > 0) {
            Text("${video.height}p · ${video.sampleMimeType?.let(::codecName) ?: "Video"}", color = Muted, fontSize = 13.sp)
        }
        Text("Velocidad", color = Paper, modifier = Modifier.padding(top = 7.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf(0.75f, 1f, 1.25f, 1.5f).forEach { value ->
                val label = String.format(Locale.ROOT, "%s×", value.toString().removeSuffix(".0"))
                NexvueChip(label, value == speed) { onSpeed(value) }
            }
        }
    }
}

private fun codecName(mime: String): String = when (mime) {
    "audio/mp4a-latm" -> "AAC"
    "audio/opus" -> "Opus"
    "audio/flac" -> "FLAC"
    "audio/vorbis" -> "Vorbis"
    "video/avc" -> "H.264"
    "video/hevc" -> "H.265"
    "video/av01" -> "AV1"
    "video/x-vnd.on2.vp9" -> "VP9"
    else -> mime.substringAfter('/')
}
