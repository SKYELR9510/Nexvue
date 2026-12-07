package com.silva.nexvue

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.os.Build
import android.view.WindowManager
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.silva.nexvue.data.LyricLine
import com.silva.nexvue.data.LyricsRepository
import com.silva.nexvue.data.Track
import com.silva.nexvue.data.shownArtist
import com.silva.nexvue.data.shownTitle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/** Verso que suena en [position]; se adelanta un poco para que el texto llegue junto con la voz. */
internal fun activeLyric(lines: List<LyricLine>, position: Long, lead: Long = 250L): Int =
    lines.indexOfLast { it.timeMillis <= position + lead }

/** 3:07 o 1:02:15. */
internal fun clockLabel(millis: Long): String {
    val total = (millis.coerceAtLeast(0L) / 1000)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = (total % 60).toString().padStart(2, '0')
    return if (h > 0) "$h:${m.toString().padStart(2, '0')}:$s" else "$m:$s"
}

private fun Context.activity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.activity()
    else -> null
}

/** Posición del reproductor leída a menudo, para que letra y barra vayan finas. */
@Composable
private fun rememberPosition(player: Player, key: Any?, every: Long = 100L): Pair<Long, Long> {
    var position by remember(player, key) { mutableLongStateOf(player.currentPosition.coerceAtLeast(0L)) }
    var duration by remember(player, key) { mutableLongStateOf(player.duration.coerceAtLeast(0L)) }
    LaunchedEffect(player, key) {
        while (true) {
            position = player.currentPosition.coerceAtLeast(0L)
            duration = player.duration.coerceAtLeast(0L)
            delay(every)
        }
    }
    return position to duration
}

/** La ventana del diálogo ocupa toda la pantalla, de borde a borde. */
@Composable
private fun EdgeToEdgeWindow(hideBars: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, hideBars) {
        val window = (view.parent as? DialogWindowProvider)?.window
        if (window != null) {
            WindowCompat.setDecorFitsSystemWindows(window, false)
            window.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)
            window.setDimAmount(0f)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                window.attributes = window.attributes.apply {
                    layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
            val bars = WindowCompat.getInsetsController(window, window.decorView)
            bars.isAppearanceLightStatusBars = false
            bars.isAppearanceLightNavigationBars = false
            if (hideBars) {
                bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                bars.hide(WindowInsetsCompat.Type.systemBars())
            } else bars.show(WindowInsetsCompat.Type.systemBars())
        }
        // La pantalla no se apaga mientras se lee la letra o se mira un video.
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
}

private val fullScreen = DialogProperties(
    usePlatformDefaultWidth = false,
    decorFitsSystemWindows = false,
    dismissOnClickOutside = false,
)

/**
 * Letra sincronizada a pantalla completa: el verso que suena se ilumina con la luz de la portada y se
 * mantiene a la vista; tocar un verso salta a ese momento. Si arrastras la letra, deja de seguir la canción
 * unos segundos para que puedas leer con calma.
 */
@Composable
internal fun FullScreenLyrics(player: Player, track: Track, theme: ArtworkTheme, playing: Boolean, close: () -> Unit) {
    val (position, duration) = rememberPosition(player, track.url)
    var attempt by remember(track.url) { mutableIntStateOf(0) }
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
    Dialog(onDismissRequest = close, properties = fullScreen) {
        EdgeToEdgeWindow(hideBars = false)
        Box(Modifier.fillMaxSize()) {
            PlayerBackdrop(track.artwork, theme)
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 10.dp, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    TrackArtwork(track, Modifier.size(46.dp), radius = 9)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(track.shownTitle, color = Paper, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(track.shownArtist, color = Paper.copy(alpha = .66f), fontSize = 14.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    GlassButton("Cerrar letra", close, 44.dp, theme.ambient, edge = theme.glow) {
                        Icon(Icons.Filled.KeyboardArrowDown, null, Modifier.size(26.dp), tint = Paper)
                    }
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (val result = state) {
                        LyricsState.Pending -> Column(Modifier.padding(26.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                            listOf(.86f, .64f, .78f, .52f, .70f, .6f).forEach { width ->
                                SkeletonBlock(Modifier.fillMaxWidth(width).height(28.dp), RoundedCornerShape(8.dp))
                            }
                        }
                        LyricsState.Missing -> LyricsMessage("No encontramos una letra para esta versión.")
                        LyricsState.Failure -> LyricsMessage("No se pudo consultar la letra. Comprueba tu conexión.") {
                            TextButton(onClick = { attempt++ }) { Text("Reintentar", color = theme.accent) }
                        }
                        is LyricsState.Ready -> {
                            val timed = result.value.timed
                            if (timed.isEmpty()) PlainLyrics(result.value.plain.orEmpty(), result.value.source)
                            else TimedLyrics(timed, position, theme, result.value.source) { player.seekTo(it) }
                        }
                    }
                }
                Column(Modifier.padding(horizontal = 22.dp).padding(bottom = 10.dp)) {
                    GlassProgressBar(position, duration, track.url, theme) { player.seekTo(it) }
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                        Text(clockLabel(position), color = Paper.copy(alpha = .6f), fontSize = 12.sp, modifier = Modifier.weight(1f))
                        Text(clockLabel(duration), color = Paper.copy(alpha = .6f), fontSize = 12.sp)
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(22.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically) {
                        GlassButton("Anterior", player::seekToPrevious, 54.dp, theme.ambient, edge = theme.glow) {
                            FigmaIcon(R.raw.nexvue_prev, null, 24.dp)
                        }
                        GlassButton(if (playing) "Pausar" else "Reproducir", player::togglePlay, 70.dp, theme.ambient,
                            prominent = true, edge = theme.glow) { PlayPauseGlyph(playing, 29.dp) }
                        GlassButton("Siguiente", player::seekToNext, 54.dp, theme.ambient, edge = theme.glow) {
                            FigmaIcon(R.raw.nexvue_next, null, 24.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LyricsMessage(text: String, action: (@Composable () -> Unit)? = null) {
    Column(Modifier.fillMaxSize().padding(32.dp), verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text, color = Paper.copy(alpha = .75f), fontSize = 18.sp, textAlign = TextAlign.Center)
        action?.invoke()
    }
}

@Composable
private fun PlainLyrics(text: String, source: String?) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 26.dp, vertical = 18.dp)) {
        Text("Esta letra no está sincronizada", color = Paper.copy(alpha = .5f), fontSize = 13.sp,
            modifier = Modifier.padding(bottom = 12.dp))
        Text(text, fontFamily = DisplayFont, fontSize = 24.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, color = Paper)
        source?.let { Text(it, color = Paper.copy(alpha = .45f), fontSize = 12.sp, modifier = Modifier.padding(top = 18.dp)) }
    }
}

@Composable
private fun TimedLyrics(lines: List<LyricLine>, position: Long, theme: ArtworkTheme, source: String?, seek: (Long) -> Unit) {
    val active = activeLyric(lines, position)
    val list = rememberLazyListState()
    // Si la persona arrastra la letra, se deja de seguir la canción durante 4 s.
    var lastDrag by remember { mutableLongStateOf(0L) }
    LaunchedEffect(list) {
        list.interactionSource.interactions.collect { if (it is DragInteraction.Start || it is DragInteraction.Stop) lastDrag = System.currentTimeMillis() }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val viewport = maxHeight
        val offset = with(LocalDensity.current) { -(viewport * .32f).roundToPx() }
        LaunchedEffect(active) {
            if (active >= 0 && System.currentTimeMillis() - lastDrag > 4000) list.animateScrollToItem(active, offset)
        }
        LazyColumn(
            Modifier.fillMaxSize(), state = list,
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = viewport * .32f, bottom = viewport * .55f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            itemsIndexed(lines, key = { index, line -> "$index:${line.timeMillis}" }) { index, line ->
                val current = index == active
                val tone by animateColorAsState(
                    when {
                        current -> Color.White
                        index < active -> Paper.copy(alpha = .34f)
                        else -> Paper.copy(alpha = .5f)
                    }, tween(360), label = "Verso",
                )
                val scale by animateFloatAsState(if (current) 1f else .92f, tween(360), label = "Escala del verso")
                val glow by animateFloatAsState(if (current) 1f else 0f, tween(420), label = "Brillo del verso")
                Text(
                    line.text.ifBlank { "♪" },
                    style = TextStyle(
                        fontFamily = DisplayFont, fontSize = 31.sp, lineHeight = 39.sp, letterSpacing = (-0.7).sp,
                        fontWeight = FontWeight.ExtraBold, color = tone,
                        shadow = Shadow(theme.glow.copy(alpha = .75f * glow), blurRadius = 28f),
                    ),
                    modifier = Modifier.fillMaxWidth()
                        .graphicsLayer {
                            scaleX = scale; scaleY = scale
                            transformOrigin = TransformOrigin(0f, .5f)
                        }
                        .pressable(RoundedCornerShape(12.dp), pressedScale = .98f) {
                            lastDrag = 0L
                            seek(line.timeMillis)
                        }
                        .padding(horizontal = 6.dp, vertical = 9.dp),
                )
            }
            source?.let { item { Text(it, color = Paper.copy(alpha = .4f), fontSize = 12.sp, modifier = Modifier.padding(top = 24.dp)) } }
        }
    }
}

/**
 * Video a pantalla completa: gira a horizontal (salvo videos verticales), oculta las barras del sistema y
 * muestra controles al tocar, que se esconden solos. Doble toque a un lado retrocede o avanza 10 s.
 */
@OptIn(UnstableApi::class)
@Composable
internal fun FullScreenVideo(player: Player, track: Track, theme: ArtworkTheme, playing: Boolean, close: () -> Unit) {
    val context = LocalContext.current
    val activity = remember(context) { context.activity() }
    DisposableEffect(activity) {
        val previous = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        val size = player.videoSize
        val portrait = size.width > 0 && size.height > size.width
        if (!portrait) activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose { activity?.requestedOrientation = previous }
    }
    val (position, duration) = rememberPosition(player, track.url, every = 250L)
    var controls by remember { mutableStateOf(true) }
    var touched by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var hint by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(controls, touched, playing) {
        if (controls && playing) {
            delay(3500)
            controls = false
        }
    }
    LaunchedEffect(hint) { if (hint != null) { delay(700); hint = null } }
    Dialog(onDismissRequest = close, properties = fullScreen) {
        EdgeToEdgeWindow(hideBars = true)
        Box(
            Modifier.fillMaxSize().background(Color.Black).pointerInput(player) {
                detectTapGestures(
                    onTap = { controls = !controls; touched = System.currentTimeMillis() },
                    onDoubleTap = { spot ->
                        val forward = spot.x > size.width / 2
                        val target = (player.currentPosition + if (forward) 10_000 else -10_000)
                            .coerceIn(0L, player.duration.takeIf { it > 0 } ?: Long.MAX_VALUE)
                        player.seekTo(target)
                        hint = if (forward) "+10 s" else "−10 s"
                        touched = System.currentTimeMillis()
                    },
                )
            },
        ) {
            AndroidView(
                factory = { PlayerView(it).apply {
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    setShutterBackgroundColor(android.graphics.Color.BLACK)
                } },
                update = { it.player = player },
                onRelease = { it.player = null },
                modifier = Modifier.fillMaxSize(),
            )
            hint?.let {
                Text(it, color = Paper, fontSize = 18.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.Center).background(Color.Black.copy(alpha = .45f), CircleShape)
                        .padding(horizontal = 18.dp, vertical = 10.dp))
            }
            AnimatedVisibility(controls, Modifier.fillMaxSize(), enter = fadeIn(tween(180)), exit = fadeOut(tween(260))) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .38f))) {
                    Row(Modifier.fillMaxWidth().align(Alignment.TopStart).padding(horizontal = 24.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(track.shownTitle, color = Paper, fontWeight = FontWeight.Bold, fontSize = 17.sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(track.shownArtist, color = Paper.copy(alpha = .7f), fontSize = 14.sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Row(Modifier.align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(34.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        GlassButton("Anterior", { player.seekToPrevious(); touched = System.currentTimeMillis() }, 54.dp,
                            theme.ambient, edge = theme.glow) { FigmaIcon(R.raw.nexvue_prev, null, 24.dp) }
                        GlassButton(if (playing) "Pausar" else "Reproducir", { player.togglePlay(); touched = System.currentTimeMillis() },
                            72.dp, theme.ambient, prominent = true, edge = theme.glow) { PlayPauseGlyph(playing, 30.dp) }
                        GlassButton("Siguiente", { player.seekToNext(); touched = System.currentTimeMillis() }, 54.dp,
                            theme.ambient, edge = theme.glow) { FigmaIcon(R.raw.nexvue_next, null, 24.dp) }
                    }
                    Row(Modifier.fillMaxWidth().align(Alignment.BottomStart).padding(horizontal = 24.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Text(clockLabel(position), color = Paper, fontSize = 12.sp)
                        GlassProgressBar(position, duration, track.url, theme, Modifier.weight(1f).padding(horizontal = 14.dp)) {
                            player.seekTo(it); touched = System.currentTimeMillis()
                        }
                        Text(clockLabel(duration), color = Paper, fontSize = 12.sp)
                        Spacer(Modifier.width(10.dp))
                        GlassButton("Salir de pantalla completa", close, 44.dp, theme.ambient, edge = theme.glow) {
                            Icon(Icons.Filled.FullscreenExit, null, Modifier.size(24.dp), tint = Paper)
                        }
                    }
                }
            }
        }
    }
}

/** Botón pequeño sobre el video del reproductor para pasar a pantalla completa. */
@Composable
internal fun FullScreenButton(theme: ArtworkTheme, modifier: Modifier = Modifier, onClick: () -> Unit) {
    GlassButton("Ver en pantalla completa", onClick, 40.dp, theme.ambient, modifier, edge = theme.glow) {
        Icon(Icons.Filled.Fullscreen, null, Modifier.size(22.dp), tint = Paper)
    }
}
