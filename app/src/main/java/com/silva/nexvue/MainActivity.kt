package com.silva.nexvue

import android.content.ComponentName
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.OptIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.silva.nexvue.data.LibraryState
import com.silva.nexvue.data.LocalPlaylist
import com.silva.nexvue.data.MusicFilter
import com.silva.nexvue.data.MusicLibrary
import com.silva.nexvue.data.MusicResult
import com.silva.nexvue.data.Track
import com.silva.nexvue.playback.PlaybackService
import com.silva.nexvue.playback.enqueue
import com.silva.nexvue.playback.isVideo
import com.silva.nexvue.playback.playTracks
import com.silva.nexvue.playback.switchMode
import com.silva.nexvue.playback.track
import kotlinx.coroutines.delay
import java.util.Locale

private val Ink = Color(0xFF10131B)
private val Panel = Color(0xFF1B2130)
private val Lime = Color(0xFFCBF67A)
private val Muted = Color(0xFFA6AFC5)
private val NexvueColors = darkColorScheme(
    primary = Lime,
    onPrimary = Ink,
    background = Ink,
    surface = Panel,
    onBackground = Color(0xFFF3F5FC),
    onSurface = Color(0xFFF3F5FC),
    onSurfaceVariant = Muted,
)

class MainActivity : ComponentActivity() {
    private var controller by mutableStateOf<MediaController?>(null)
    private var connectionFailed by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = NexvueColors) {
                Nexvue(
                    controller,
                    (application as NexvueApplication).library,
                    connectionFailed,
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val future = try {
            val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
            MediaController.Builder(this, token).buildAsync()
        } catch (error: IllegalArgumentException) {
            Log.e("Nexvue", "No se pudo iniciar la conexión con el reproductor", error)
            connectionFailed = true
            return
        }
        connectionFailed = false
        controllerFuture = future
        future.addListener({
            if (controllerFuture === future) {
                controller = runCatching { future.get() }.getOrNull()
                connectionFailed = controller == null
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private var controllerFuture: com.google.common.util.concurrent.ListenableFuture<MediaController>? = null

    override fun onStop() {
        val future = controllerFuture
        controllerFuture = null
        controller = null
        if (future != null) MediaController.releaseFuture(future)
        super.onStop()
    }
}

private enum class Section(val title: String) {
    HOME("Inicio"), SEARCH("Buscar"), LIBRARY("Biblioteca");
}

private data class PlaybackState(
    val track: Track? = null,
    val video: Boolean = false,
    val playing: Boolean = false,
    val loading: Boolean = false,
    val failed: Boolean = false,
    val queue: List<Track> = emptyList(),
    val queueIndex: Int = -1,
)

private fun Player.snapshot() = PlaybackState(
    track = currentMediaItem?.track(),
    video = currentMediaItem?.isVideo() == true,
    playing = isPlaying,
    loading = playbackState == Player.STATE_BUFFERING,
    failed = playerError != null,
    queue = (0 until mediaItemCount).mapNotNull { getMediaItemAt(it).track() },
    queueIndex = currentMediaItemIndex,
)

@Composable
private fun Nexvue(
    player: MediaController?,
    library: MusicLibrary,
    connectionFailed: Boolean,
    model: MusicViewModel = viewModel(),
) {
    var section by rememberSaveable { mutableStateOf(Section.HOME) }
    var nowPlaying by rememberSaveable { mutableStateOf(false) }
    var userListName by rememberSaveable { mutableStateOf<String?>(null) }
    var addTrack by remember { mutableStateOf<Track?>(null) }
    var playback by remember { mutableStateOf(PlaybackState()) }
    val saved by library.state.collectAsStateWithLifecycle()
    val userList = saved.playlists.firstOrNull { it.name == userListName }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                playback = player.snapshot()
            }
            override fun onPlayerError(error: PlaybackException) {
                if (player != null) playback = player.snapshot().copy(failed = true)
            }
        }
        playback = player?.snapshot() ?: PlaybackState()
        player?.addListener(listener)
        onDispose { player?.removeListener(listener) }
    }
    fun start(tracks: List<Track>, index: Int = 0) {
        val connected = player ?: return
        connected.playTracks(tracks, index)
        nowPlaying = true
    }
    fun discover(query: String) {
        model.query = query
        model.search(MusicFilter.SONGS)
        section = Section.SEARCH
    }
    BackHandler(nowPlaying || userList != null || (section == Section.SEARCH && model.collection != null)) {
        when {
            nowPlaying -> nowPlaying = false
            userList != null -> userListName = null
            else -> model.closeCollection()
        }
    }
    addTrack?.let { track ->
        PlaylistDialog(saved.playlists, onDismiss = { addTrack = null }) { name ->
            library.addToPlaylist(name, track)
            addTrack = null
        }
    }

    Scaffold(
        containerColor = Ink,
        bottomBar = {
            if (!nowPlaying) {
                Column {
                    playback.track?.let {
                        Surface(color = Panel, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { nowPlaying = true }.padding(10.dp),
                            ) {
                                Artwork(it.artwork, Modifier.size(44.dp))
                                TrackText(it, Modifier.weight(1f))
                                PlayPause(playback.playing) { player?.togglePlay() }
                            }
                        }
                    }
                    NavigationBar(containerColor = Ink) {
                        Section.entries.forEach { tab ->
                            val icon = when (tab) {
                                Section.HOME -> Icons.Default.Home
                                Section.SEARCH -> Icons.Default.Search
                                Section.LIBRARY -> Icons.Default.LibraryMusic
                            }
                            NavigationBarItem(
                                selected = section == tab,
                                onClick = { section = tab; userListName = null },
                                icon = { Icon(icon, null) },
                                label = { Text(tab.title) },
                            )
                        }
                    }
                }
            }
        },
    ) { padding ->
        val modifier = Modifier.fillMaxSize().padding(padding)
        val current = playback.track
        if (nowPlaying && player != null && current != null) {
            NowPlaying(player, playback, saved, { nowPlaying = false },
                { library.toggleFavorite(current) }, { addTrack = current }, modifier)
        } else {
            Column(modifier = modifier.padding(horizontal = 20.dp)) {
                if (connectionFailed) Text("No se pudo conectar al reproductor. Vuelve a abrir Nexvue.",
                    color = MaterialTheme.colorScheme.error)
                when (section) {
                    Section.HOME -> Home(saved, ::discover, ::start)
                    Section.SEARCH -> Search(model, ::start, { player?.enqueue(it) }, { addTrack = it })
                    Section.LIBRARY -> if (userList == null) {
                        Library(saved, { userListName = it }, ::start)
                    } else {
                        var confirm by remember(userList.name) { mutableStateOf(false) }
                        if (confirm) {
                            AlertDialog(
                                onDismissRequest = { confirm = false },
                                title = { Text("Eliminar «${userList.name}»") },
                                confirmButton = {
                                    TextButton(onClick = {
                                        library.deletePlaylist(userList.name)
                                        userListName = null
                                    }) { Text("Eliminar") }
                                },
                                dismissButton = {
                                    TextButton(onClick = { confirm = false }) { Text("Cancelar") }
                                },
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Back { userListName = null }
                            Text(userList.name, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                            TextButton(onClick = { confirm = true }) { Text("Eliminar") }
                        }
                        TrackList(userList.tracks, ::start, { player?.enqueue(it) }, { addTrack = it })
                    }
                }
            }
        }
    }
}

@Composable
private fun Home(saved: LibraryState, discover: (String) -> Unit, play: (List<Track>, Int) -> Unit) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(15.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Image(painterResource(R.drawable.nexvue_icon), null, Modifier.size(40.dp))
                Text("Nexvue", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
            }
        }
        item {
            Surface(color = Panel, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Descubre música", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Button(onClick = { discover("éxitos latinos") }) { Text("Explorar canciones") }
                }
            }
        }
        val related = saved.recent.map(Track::artist).filter { it.isNotBlank() }.distinct().take(5)
        if (related.isNotEmpty()) {
            item { Heading("Según lo que escuchas") }
            item { ExploreChips(related, discover) }
        }
        if (saved.recent.isNotEmpty()) {
            item { Heading("Escuchado recientemente") }
            items(saved.recent.take(8)) { track ->
                TrackRow(track, { play(saved.recent, saved.recent.indexOf(track)) })
            }
        }
        item { Heading("Explorar por género") }
        item { ExploreChips(listOf("Salsa", "Rock", "Pop", "Cumbia", "Urbano", "Música criolla"), discover) }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun ExploreChips(labels: List<String>, discover: (String) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(labels) { name ->
            FilterChip(selected = false, onClick = { discover(name) }, label = { Text(name) })
        }
    }
}

@Composable
private fun Search(
    model: MusicViewModel,
    play: (List<Track>, Int) -> Unit,
    enqueue: (Track) -> Unit,
    add: (Track) -> Unit,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val collection = model.collection
    if (collection != null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Back(model::closeCollection)
            Text(collection.title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        }
        when {
            model.busy -> CircularProgressIndicator(Modifier.padding(12.dp))
            model.error != null -> {
                Text(model.error.orEmpty())
                TextButton(onClick = { model.open(collection) }) { Text("Reintentar") }
            }
            model.collectionTracks.isEmpty() -> Text("No hay pistas disponibles.")
            else -> TrackList(model.collectionTracks, play, enqueue, add)
        }
        return
    }
    fun submit() {
        keyboard?.hide()
        model.search()
    }
    Heading("Buscar música")
    OutlinedTextField(
        value = model.query,
        onValueChange = { model.query = it },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        placeholder = { Text("Canción, artista o álbum") },
        trailingIcon = {
            IconButton(onClick = ::submit) { Icon(Icons.Default.Search, "Buscar") }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { submit() }),
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(MusicFilter.entries) { filter ->
            FilterChip(model.filter == filter, { keyboard?.hide(); model.search(filter) }, { Text(filter.label) })
        }
    }
    val tracks = model.results.filterIsInstance<MusicResult.Song>().map { it.track }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(model.results) { result ->
            when (result) {
                is MusicResult.Song -> TrackRow(result.track,
                    { play(tracks, tracks.indexOf(result.track)) },
                    { enqueue(result.track) }, { add(result.track) })
                is MusicResult.Collection -> TextButton(onClick = { model.open(result) }) {
                    Icon(if (result.artist) Icons.Default.MusicNote else Icons.Default.LibraryMusic, null)
                    Text(result.title, Modifier.padding(start = 10.dp), maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        item {
            when {
                model.busy -> CircularProgressIndicator(Modifier.padding(12.dp))
                model.error != null -> {
                    Text(model.error.orEmpty())
                    TextButton(onClick = { if (model.results.isEmpty()) model.search() else model.more() }) {
                        Text("Reintentar")
                    }
                }
                model.hasNext -> TextButton(onClick = model::more) { Text("Cargar más") }
                model.searched && model.results.isEmpty() -> Text("No se encontraron resultados.")
            }
        }
    }
}

@Composable
private fun Library(saved: LibraryState, open: (String) -> Unit, play: (List<Track>, Int) -> Unit) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Heading("Tu biblioteca") }
        item { Text("Listas", style = MaterialTheme.typography.titleMedium, color = Lime) }
        items(saved.playlists, key = { it.name }) {
            TextButton(onClick = { open(it.name) }) { Text("${it.name} · ${it.tracks.size} canciones") }
        }
        if (saved.playlists.isEmpty()) item { Text("Agrega una canción a una lista para verla aquí.", color = Muted) }
        item { Text("Favoritos", style = MaterialTheme.typography.titleMedium, color = Lime) }
        items(saved.favorites, key = { it.url }) {
            TrackRow(it, { play(saved.favorites, saved.favorites.indexOf(it)) })
        }
        if (saved.favorites.isEmpty()) item { Text("Marca una canción con el corazón para guardarla.", color = Muted) }
        item { Text("Historial", style = MaterialTheme.typography.titleMedium, color = Lime) }
        items(saved.recent) { TrackRow(it, { play(saved.recent, saved.recent.indexOf(it)) }) }
        if (saved.recent.isEmpty()) item { Text("Las canciones que escuches aparecerán aquí.", color = Muted) }
    }
}

@Composable
private fun TrackList(tracks: List<Track>, play: (List<Track>, Int) -> Unit, enqueue: (Track) -> Unit, add: (Track) -> Unit) {
    Button(onClick = { play(tracks, 0) }, enabled = tracks.isNotEmpty()) { Text("Reproducir todo") }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(tracks) { track -> TrackRow(track, { play(tracks, tracks.indexOf(track)) },
            { enqueue(track) }, { add(track) }) }
    }
}

@Composable
private fun TrackRow(track: Track, play: () -> Unit, enqueue: (() -> Unit)? = null, add: (() -> Unit)? = null) {
    var menu by remember(track) { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = play).padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Artwork(track.artwork, Modifier.size(48.dp))
        TrackText(track, Modifier.weight(1f))
        if (enqueue != null && add != null) {
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "Opciones de la canción") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Añadir a la cola") }, onClick = { menu = false; enqueue() })
                    DropdownMenuItem(text = { Text("Añadir a una lista") }, onClick = { menu = false; add() })
                }
            }
        }
    }
}

@Composable
private fun TrackText(track: Track, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(track.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (track.artist.isNotBlank()) Text(track.artist, color = Muted,
            style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun Artwork(url: String?, modifier: Modifier) {
    Box(modifier.clip(RoundedCornerShape(12.dp)).background(Panel), contentAlignment = Alignment.Center) {
        Icon(Icons.Default.MusicNote, null, tint = Muted)
        if (!url.isNullOrBlank()) AsyncImage(url, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    }
}

@Composable
private fun Heading(text: String) {
    Text(text, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(vertical = 9.dp))
}

@Composable
private fun Back(action: () -> Unit) {
    IconButton(onClick = action) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver") }
}

@Composable
private fun PlayPause(playing: Boolean, toggle: () -> Unit) {
    IconButton(onClick = toggle) {
        Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
            if (playing) "Pausar" else "Reproducir")
    }
}

private fun Player.togglePlay() {
    if (isPlaying) pause() else {
        if (playbackState == Player.STATE_IDLE) prepare()
        if (playbackState == Player.STATE_ENDED) seekToDefaultPosition(currentMediaItemIndex)
        play()
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun NowPlaying(
    player: MediaController,
    state: PlaybackState,
    saved: LibraryState,
    back: () -> Unit,
    favorite: () -> Unit,
    add: () -> Unit,
    modifier: Modifier,
) {
    val track = state.track ?: return
    var showQueue by rememberSaveable { mutableStateOf(false) }
    var position by remember(player) { mutableStateOf(0L) }
    var duration by remember(player) { mutableStateOf(0L) }
    var scrub by remember(track, state.video) { mutableStateOf<Float?>(null) }
    LaunchedEffect(player, track) {
        while (true) {
            position = player.currentPosition.coerceAtLeast(0L)
            duration = player.duration.coerceAtLeast(0L)
            delay(400)
        }
    }
    LazyColumn(modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Back(back)
                Text("En reproducción", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = { showQueue = !showQueue }) {
                    Icon(Icons.AutoMirrored.Filled.QueueMusic, if (showQueue) "Ocultar cola" else "Ver cola")
                }
            }
        }
        item {
            if (state.video && !state.failed) {
                AndroidView(
                    factory = { context -> PlayerView(context).apply { useController = false } },
                    update = { it.player = player },
                    onReset = null,
                    onRelease = { it.player = null },
                    modifier = Modifier.fillMaxWidth().height(210.dp),
                )
            } else {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Artwork(track.artwork, Modifier.fillMaxWidth(0.75f).aspectRatio(1f))
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(!state.video, { player.switchMode(false) }, { Text("Solo audio") })
                FilterChip(state.video, { player.switchMode(true) }, { Text("Video") })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TrackText(track, Modifier.weight(1f))
                IconButton(onClick = favorite) {
                    val marked = saved.favorites.any { it.url == track.url }
                    Icon(if (marked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        if (marked) "Quitar de favoritos" else "Guardar en favoritos", tint = Lime)
                }
            }
            val fraction = if (duration == 0L) 0f else (position.toFloat() / duration).coerceIn(0f, 1f)
            Slider(
                value = scrub ?: fraction,
                onValueChange = { scrub = it },
                onValueChangeFinished = {
                    scrub?.let { player.seekTo((duration * it).toLong()) }
                    scrub = null
                },
                enabled = duration > 0,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(time(position), color = Muted)
                Text(time(duration), color = Muted)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                IconButton(onClick = player::seekToPrevious) { Icon(Icons.Default.SkipPrevious, "Anterior") }
                PlayPause(state.playing, player::togglePlay)
                IconButton(onClick = player::seekToNext) { Icon(Icons.Default.SkipNext, "Siguiente") }
            }
            TextButton(onClick = add) { Text("Guardar en una lista") }
            if (state.loading) CircularProgressIndicator(Modifier.size(22.dp))
            if (state.failed) {
                Text(if (state.video) "No se pudo reproducir el video. Prueba Solo audio."
                    else "No se pudo reproducir esta canción.", color = MaterialTheme.colorScheme.error)
                TextButton(onClick = { player.prepare(); player.play() }) { Text("Reintentar") }
            }
        }
        if (showQueue) {
            item { Heading("Cola") }
            items(state.queue.size) { index ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        TrackRow(state.queue[index], {
                            player.seekToDefaultPosition(index)
                            if (player.playbackState == Player.STATE_IDLE) player.prepare()
                            player.play()
                        })
                    }
                    if (index > 0) TextButton(onClick = { player.moveMediaItem(index, index - 1) }) { Text("Subir") }
                    if (index != state.queueIndex) TextButton(onClick = { player.removeMediaItem(index) }) { Text("Quitar") }
                }
            }
        }
    }
}

@Composable
private fun PlaylistDialog(playlists: List<LocalPlaylist>, onDismiss: () -> Unit, add: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Guardar en una lista") },
        text = {
            Column {
                if (playlists.isNotEmpty()) {
                    LazyColumn(Modifier.height(108.dp)) {
                        items(playlists) {
                            TextButton(onClick = { add(it.name) }) { Text(it.name) }
                        }
                    }
                }
                OutlinedTextField(name, { name = it }, label = { Text("Nueva lista") }, singleLine = true)
            }
        },
        confirmButton = { TextButton(onClick = { add(name) }, enabled = name.isNotBlank()) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

private fun time(millis: Long): String {
    val seconds = millis / 1000
    val hours = seconds / 3600
    val minutes = (seconds / 60) % 60
    val remainder = seconds % 60
    return if (hours > 0) String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, remainder)
    else String.format(Locale.ROOT, "%d:%02d", minutes, remainder)
}
