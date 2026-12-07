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

internal sealed interface LyricsState {
    data object Pending : LyricsState
    data object Missing : LyricsState
    data object Failure : LyricsState
    data class Ready(val value: Lyrics) : LyricsState
}
