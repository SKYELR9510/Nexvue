package com.silva.nexvue

import android.os.SystemClock
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.height
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.silva.nexvue.data.Lyrics
import com.silva.nexvue.data.LyricsRepository
import com.silva.nexvue.data.Track
import com.silva.nexvue.data.shownTitle
import com.silva.nexvue.playback.SleepTimer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SleepSheet(timer: SleepTimer, close: () -> Unit) {
    val deadline by timer.deadline.collectAsStateWithLifecycle()
    var seconds by remember(deadline) { mutableStateOf(0L) }
    LaunchedEffect(deadline) {
        val end = deadline ?: return@LaunchedEffect
        while (true) {
            seconds = ((end - SystemClock.elapsedRealtime() + 999) / 1000).coerceAtLeast(0L)
            if (seconds == 0L) break
            delay(250)
        }
    }
    ModalBottomSheet(onDismissRequest = close, containerColor = Panel) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 26.dp)) {
            Subheading("Temporizador")
            val current = deadline
            Text(if (current == null) "Pausa la música después de un tiempo." else
                "La música se pausa en ${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}.",
                color = Muted, modifier = Modifier.padding(bottom = 9.dp))
            listOf(5, 15, 30, 45, 60).forEach { minutes ->
                DetailRow(R.raw.nexvue_time, "$minutes minutos") { timer.start(minutes); close() }
            }
            if (current != null) TextButton(onClick = { timer.cancel(); close() }) { Text("Desactivar temporizador") }
        }
    }
}

private sealed interface LyricsState {
    data object Pending : LyricsState
    data object Missing : LyricsState
    data object Failure : LyricsState
    data class Ready(val value: Lyrics) : LyricsState
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LyricsSheet(
    track: Track,
    duration: Long,
    position: Long,
    theme: ArtworkTheme,
    playing: Boolean,
    toggle: () -> Unit,
    seek: (Long) -> Unit,
    close: () -> Unit,
) {
    var attempt by remember(track.url) { mutableStateOf(0) }
    var state by remember(track.url) { mutableStateOf<LyricsState>(LyricsState.Pending) }
    LaunchedEffect(track.url, attempt, duration > 0) {
        state = LyricsState.Pending
        state = try {
            LyricsRepository.lookup(track, duration)?.let(LyricsState::Ready) ?: LyricsState.Missing
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            LyricsState.Failure
        }
    }
    ModalBottomSheet(onDismissRequest = close, containerColor = theme.panelColor, contentColor = Paper) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 20.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TrackArtwork(track, Modifier.size(48.dp), radius = 9)
                Column(Modifier.weight(1f).padding(start = 11.dp)) {
                    Subheading("Letra")
                    Text(track.shownTitle, color = Paper, fontWeight = FontWeight.SemiBold)
                    if (track.artist.isNotBlank()) Text(track.artist, color = Muted)
                }
                IconButton(onClick = close) { FigmaIcon(R.raw.nexvue_close, "Cerrar letra") }
            }
            when (val result = state) {
                LyricsState.Pending -> Column(
                    Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    listOf(.86f, .64f, .78f, .52f, .70f).forEach { width ->
                        SkeletonBlock(Modifier.fillMaxWidth(width).height(22.dp), RoundedCornerShape(7.dp))
                    }
                }
                LyricsState.Missing -> Text("No encontramos una letra para esta versión.", color = Muted,
                    modifier = Modifier.padding(bottom = 24.dp))
                LyricsState.Failure -> {
                    Text("No se pudo consultar la letra. Comprueba tu conexión.", color = Muted)
                    TextButton(onClick = { attempt++ }) { Text("Reintentar") }
                }
                is LyricsState.Ready -> {
                    val timed = result.value.timed
                    val active = timed.indexOfLast { it.timeMillis <= position }
                    val list = rememberLazyListState()
                    LaunchedEffect(active) {
                        if (active >= 0) list.animateScrollToItem(maxOf(0, active - 1))
                    }
                    LazyColumn(
                        Modifier.heightIn(max = 420.dp).padding(top = 12.dp), state = list,
                        contentPadding = PaddingValues(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        if (timed.isEmpty()) item {
                            Text(result.value.plain.orEmpty(), fontFamily = DisplayFont, fontSize = 20.sp, lineHeight = 29.sp,
                                fontWeight = FontWeight.SemiBold, color = Paper.copy(alpha = .9f))
                        }
                        else itemsIndexed(timed) { index, line ->
                            val current = index == active
                            val tone by animateColorAsState(
                                when {
                                    current -> Paper
                                    index < active -> Paper.copy(alpha = .38f)
                                    else -> Paper.copy(alpha = .52f)
                                },
                                tween(320), label = "Verso",
                            )
                            val scale by animateFloatAsState(if (current) 1f else .96f, tween(320), label = "Escala del verso")
                            Text(line.text, fontFamily = DisplayFont,
                                fontSize = 26.sp, lineHeight = 33.sp, letterSpacing = (-0.6).sp, fontWeight = FontWeight.Bold,
                                color = tone,
                                modifier = Modifier.fillMaxWidth()
                                    .graphicsLayer {
                                        scaleX = scale; scaleY = scale
                                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, .5f)
                                    }
                                    .pressable(RoundedCornerShape(10.dp), pressedScale = .98f) { seek(line.timeMillis) }
                                    .padding(horizontal = 8.dp, vertical = 8.dp))
                        }
                    }
                    result.value.source?.let {
                        Text(it, color = Faint, fontSize = 12.sp, modifier = Modifier.padding(top = 9.dp))
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.Center) {
                RoundControl(if (playing) R.raw.nexvue_pause_accent else R.raw.nexvue_play_accent,
                    if (playing) "Pausar" else "Reproducir", toggle, 52.dp, Accent)
            }
        }
    }
}
