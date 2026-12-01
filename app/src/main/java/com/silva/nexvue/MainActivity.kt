package com.silva.nexvue

import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.OptIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.DownloadDone
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.RepeatOne
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Lyrics
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.silva.nexvue.data.HomeCatalog
import com.silva.nexvue.data.stationTracks
import com.silva.nexvue.data.LibraryState
import com.silva.nexvue.data.LocalPlaylist
import com.silva.nexvue.data.MusicFilter
import com.silva.nexvue.data.MusicLibrary
import com.silva.nexvue.data.MusicResult
import com.silva.nexvue.data.OfflineDownloads
import com.silva.nexvue.data.Track
import com.silva.nexvue.data.sessionMix
import com.silva.nexvue.playback.PlaybackService
import com.silva.nexvue.playback.SleepTimer
import com.silva.nexvue.playback.upcomingIndices
import com.silva.nexvue.playback.enqueue
import com.silva.nexvue.playback.isVideo
import com.silva.nexvue.playback.isOffline
import com.silva.nexvue.playback.playTracks
import com.silva.nexvue.playback.switchMode
import com.silva.nexvue.playback.track
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : ComponentActivity() {
    private var controller by mutableStateOf<MediaController?>(null)
    private var connectionFailed by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            MaterialTheme(colorScheme = NexvueColors) {
                Nexvue(
                    controller,
                    (application as NexvueApplication).library,
                    connectionFailed,
                    (application as NexvueApplication).offline,
                    (application as NexvueApplication).sleepTimer,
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
    HOME("Inicio"), SEARCH("Explorar"), LIBRARY("Biblioteca"), DOWNLOADS("Descargas"), SETTINGS("Ajustes");
}

private data class PlaybackState(
    val track: Track? = null,
    val video: Boolean = false,
    val offlineOnly: Boolean = false,
    val playing: Boolean = false,
    val loading: Boolean = false,
    val failed: Boolean = false,
    val queue: List<Track?> = emptyList(),
    val upcoming: List<Int> = emptyList(),
    val shuffle: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val queueIndex: Int = -1,
    val details: PlaybackDetails = PlaybackDetails(null, null),
    val speed: Float = 1f,
)

private fun Player.snapshot() = PlaybackState(
    track = currentMediaItem?.track(),
    video = currentMediaItem?.isVideo() == true,
    offlineOnly = currentMediaItem?.isOffline() == true,
    playing = isPlaying,
    loading = playbackState == Player.STATE_BUFFERING,
    failed = playerError != null,
    queue = (0 until mediaItemCount).map { getMediaItemAt(it).track() },
    upcoming = upcomingIndices(),
    shuffle = shuffleModeEnabled,
    repeatMode = repeatMode,
    queueIndex = currentMediaItemIndex,
    details = playbackDetails(),
    speed = playbackParameters.speed,
)

@Composable
private fun Nexvue(
    player: MediaController?,
    library: MusicLibrary,
    connectionFailed: Boolean,
    downloads: OfflineDownloads,
    timer: SleepTimer,
    model: MusicViewModel = viewModel(),
) {
    var section by rememberSaveable { mutableStateOf(Section.HOME) }
    var nowPlaying by rememberSaveable { mutableStateOf(false) }
    var listEditor by rememberSaveable { mutableStateOf(false) }
    val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()
    val context = LocalContext.current
    var optionsTrack by remember { mutableStateOf<Track?>(null) }
    var radioTrack by remember { mutableStateOf<Track?>(null) }
    val offline by downloads.state.collectAsStateWithLifecycle()
    val snackbars = remember { SnackbarHostState() }
    LaunchedEffect(offline.message) {
        offline.message?.let {
            snackbars.showSnackbar(it)
            downloads.clearMessage()
        }
    }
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
    fun start(
        tracks: List<Track>,
        index: Int = 0,
        offlineOnly: Boolean = false,
        shuffle: Boolean? = null,
        video: Boolean = false,
    ) {
        val connected = player ?: return
        if (tracks.isEmpty()) return
        if (shuffle != null) connected.shuffleModeEnabled = shuffle
        connected.playTracks(tracks, index, offlineOnly, video)
        nowPlaying = true
    }
    var downloadsBack by rememberSaveable { mutableStateOf(Section.LIBRARY) }
    fun openDownloads() {
        if (section != Section.DOWNLOADS) {
            downloadsBack = if (section == Section.SETTINGS) Section.SETTINGS else Section.LIBRARY
        }
        section = Section.DOWNLOADS
        userListName = null
    }
    val play: (List<Track>, Int) -> Unit = { tracks, index -> start(tracks, index) }
    var collectionFromHome by rememberSaveable { mutableStateOf(false) }
    fun closeCollection() {
        model.closeCollection()
        if (collectionFromHome) section = Section.HOME
        collectionFromHome = false
    }
    fun discover(query: String, filter: MusicFilter = MusicFilter.SONGS) {
        collectionFromHome = false
        model.query = query
        library.recordSearch(query)
        model.search(filter)
        section = Section.SEARCH
    }
    BackHandler(nowPlaying || section == Section.DOWNLOADS || section == Section.SETTINGS || userList != null || (section == Section.SEARCH && model.collection != null)) {
        when {
            nowPlaying -> nowPlaying = false
            section == Section.DOWNLOADS -> section = downloadsBack
            section == Section.SETTINGS -> section = Section.LIBRARY
            userList != null -> userListName = null
            else -> closeCollection()
        }
    }
    if (listEditor) PlaylistNameDialog(userListName, close = { listEditor = false }) { title ->
        val edited = userListName
        val ok = if (edited == null) library.createPlaylist(title) else library.renamePlaylist(edited, title)
        if (ok) { userListName = title; section = Section.LIBRARY }
        ok
    }
    fun addQueue(track: Track, next: Boolean = false) {
        optionsTrack = null
        val connected = player ?: return
        val local = offline.ready.firstOrNull { it.track.url == track.url }
        if (playback.offlineOnly && local == null) {
            coroutineScope.launch { snackbars.showSnackbar("Descarga la canción antes de añadirla a la cola sin conexión.") }
            return
        }
        val wasShuffled = connected.shuffleModeEnabled
        val hadQueue = connected.mediaItemCount > 0
        connected.enqueue(if (playback.offlineOnly) local?.track ?: track else track, next)
        if (hadQueue) coroutineScope.launch {
            snackbars.showSnackbar(when {
                next && wasShuffled -> "Pista a continuación. Modo aleatorio desactivado."
                next -> "Pista añadida a continuación."
                else -> "Pista añadida a la cola."
            })
        }
    }
    optionsTrack?.let { track ->
        val local = offline.ready.any { it.track.url == track.url }
        val downloading = offline.active.any { it.track.url == track.url }
        SongOptions(track, { optionsTrack = null },
            play = { optionsTrack = null; start(listOf(track)) },
            enqueue = { addQueue(track) },
            next = { addQueue(track, next = true) },
            add = { optionsTrack = null; addTrack = track },
            saveFavorite = { library.toggleFavorite(track); optionsTrack = null },
            isFavorite = saved.favorites.any { it.url == track.url },
            radio = { optionsTrack = null; radioTrack = track },
            share = {
                optionsTrack = null
                context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, track.url)
                }, null))
            },
            downloadTitle = when {
                local -> "Ver descarga"
                downloading -> "Ver progreso"
                else -> "Descargar audio"
            },
            download = {
                optionsTrack = null
                if (!local && !downloading) downloads.download(track)
                openDownloads()
            },
        )
    }
    radioTrack?.let { seed ->
        RadioSheet(seed, { radioTrack = null }) { related, index ->
            radioTrack = null
            start(related, index, shuffle = false)
        }
    }
    addTrack?.let { track ->
        PlaylistDialog(saved.playlists, onDismiss = { addTrack = null }) { name ->
            library.addToPlaylist(name, track)
            addTrack = null
        }
    }

    val playerVisible = nowPlaying && player != null && playback.track != null
    val artworkTheme = rememberArtworkTheme(playback.track?.artwork)
    var pendingStation by remember { mutableStateOf<HomeStation?>(null) }
    LaunchedEffect(section) { if (section == Section.HOME) model.refreshHome() }
    LaunchedEffect(section, nowPlaying, pendingStation) {
        val station = pendingStation ?: return@LaunchedEffect
        if (section != Section.HOME || nowPlaying) {
            pendingStation = null
            return@LaunchedEffect
        }
        val tracks = stationTracks(station.query)
        pendingStation = null
        if (tracks.isEmpty()) coroutineScope.launch { snackbars.showSnackbar("No se pudo abrir la estación. Intenta de nuevo.") }
        else start(tracks, shuffle = false)
    }
    Scaffold(
        containerColor = Ink,
        snackbarHost = { SnackbarHost(snackbars) },
        bottomBar = {
            if (!playerVisible) NexvueDock(section, playback, player, artworkTheme,
                openPlayer = { nowPlaying = true },
                select = {
                    if (collectionFromHome && it != Section.SEARCH) closeCollection()
                    section = it
                    userListName = null
                },
            )
        },
    ) { padding ->
        val modifier = Modifier.fillMaxSize().padding(padding)
        val current = playback.track
        if (nowPlaying && player != null && current != null) {
            NowPlaying(player, playback, artworkTheme, saved, { nowPlaying = false },
                { library.toggleFavorite(current) }, { addTrack = current },
                downloaded = offline.ready.any { it.track.url == current.url },
                download = {
                    downloads.download(current)
                    nowPlaying = false
                    openDownloads()
                },
                radio = { radioTrack = current },
                timer = timer, modifier = modifier)
        } else {
            Column(modifier = modifier.padding(horizontal = 20.dp)) {
                if (connectionFailed) Text("No se pudo conectar al reproductor. Vuelve a abrir Nexvue.",
                    color = MaterialTheme.colorScheme.error)
                when (section) {
                    Section.HOME -> Home(
                        saved = saved,
                        catalog = model.home,
                        loadingCatalog = model.homeBusy,
                        reload = { model.refreshHome(force = true) },
                        station = { if (pendingStation == null) pendingStation = it },
                        pendingStation = pendingStation,
                        openCollection = { entry, kind ->
                            collectionFromHome = true
                            model.open(entry, kind)
                            section = Section.SEARCH
                        },
                        discover = ::discover,
                        search = { section = Section.SEARCH },
                        downloads = ::openDownloads,
                        startMix = { tracks -> start(tracks, shuffle = false) },
                        play = play,
                        options = { optionsTrack = it },
                    )
                    Section.SEARCH -> Search(model, saved,
                        { tracks, index -> start(tracks, index, video = model.collection == null && model.filter == MusicFilter.VIDEOS) },
                        { optionsTrack = it }, ::openDownloads, library::recordSearch, library::clearSearches, ::closeCollection)
                    Section.SETTINGS -> EditorialSettings(
                        downloads = downloads,
                        state = offline,
                        back = { section = Section.LIBRARY },
                        openDownloads = ::openDownloads,
                    )
                    Section.DOWNLOADS -> DownloadsScreen(offline, { section = downloadsBack },
                        { section = Section.SEARCH }, { tracks, index -> start(tracks, index, offlineOnly = true) },
                        downloads::cancel, downloads::remove)
                    Section.LIBRARY -> if (userList == null) {
                        Library(saved, ::openDownloads, { section = Section.SETTINGS },
                            { userListName = it }, { listEditor = true }, play,
                            { tracks -> start(tracks, tracks.indices.random(), shuffle = true) }, { optionsTrack = it })
                    } else {
                        PlaylistDetail(userList, back = { userListName = null }, rename = { listEditor = true },
                            delete = { library.deletePlaylist(userList.name); userListName = null },
                            removeTrack = { library.removeFromPlaylist(userList.name, it) },
                            togglePinned = { library.togglePlaylistPinned(userList.name) },
                            downloadList = {
                                userList.tracks.forEach(downloads::download)
                                openDownloads()
                            },
                            play = play, options = { optionsTrack = it })
                    }
                }
            }
        }
    }
}

@Composable
private fun NexvueDock(
    section: Section,
    playback: PlaybackState,
    player: MediaController?,
    theme: ArtworkTheme,
    openPlayer: () -> Unit,
    select: (Section) -> Unit,
) {
    var fraction by remember(player, playback.track) { mutableStateOf(0f) }
    LaunchedEffect(player, playback.track) {
        if (player != null && playback.track != null) while (true) {
            val duration = player.duration
            fraction = if (duration > 0) (player.currentPosition.toFloat() / duration).coerceIn(0f, 1f) else 0f
            delay(500)
        }
    }
    Column(Modifier.fillMaxWidth().background(Ink).navigationBarsPadding()) {
        playback.track?.let { track ->
            Column(
                Modifier.padding(horizontal = 16.dp, vertical = 5.dp).fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp)).background(theme.glass())
                    .clickable(onClick = openPlayer).padding(horizontal = 9.dp),
            ) {
                Row(Modifier.height(57.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Artwork(track.artwork, Modifier.size(43.dp), radius = 10)
                    TrackText(track, Modifier.weight(1f))
                    IconButton(onClick = { player?.togglePlay() }) {
                        if (playback.playing) FigmaIcon(R.raw.nexvue_pause, "Pausar", 20.dp)
                        else Icon(Icons.Default.PlayArrow, "Reproducir")
                    }
                    IconButton(onClick = { player?.seekToNext() }) {
                        FigmaIcon(R.raw.nexvue_next, "Siguiente", 20.dp)
                    }
                }
                Box(Modifier.padding(start = 55.dp, end = 14.dp, bottom = 3.dp)) {
                    Box(Modifier.fillMaxWidth(fraction).height(2.dp).background(theme.accent, CircleShape))
                }
            }
        }
        Box(Modifier.padding(horizontal = 22.dp).fillMaxWidth().height(1.dp).background(Border))
        Row(Modifier.fillMaxWidth().padding(horizontal = 17.dp, vertical = 4.dp)) {
            listOf(Section.HOME, Section.SEARCH, Section.LIBRARY).forEach { tab ->
                val selected = tab == section || (tab == Section.LIBRARY && section in listOf(Section.DOWNLOADS, Section.SETTINGS))
                val asset = when (tab) {
                    Section.HOME -> R.raw.nexvue_home
                    Section.SEARCH -> R.raw.nexvue_search
                    Section.LIBRARY, Section.DOWNLOADS, Section.SETTINGS -> R.raw.nexvue_library
                }
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).clickable { select(tab) }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Box(
                        Modifier.size(width = 56.dp, height = 28.dp),
                        contentAlignment = Alignment.Center,
                    ) { FigmaIcon(asset, null, tint = if (selected) Lime else Paper) }
                    Text(tab.title, fontSize = 12.sp, fontWeight = FontWeight.Medium,
                        color = if (selected) Lime else Paper)
                }
            }
        }
    }
}

private val genres = listOf("Indie", "Electrónica", "Soul", "Latino", "Salsa", "Rock", "Pop", "Cumbia", "Urbano", "Música criolla")

@Composable
private fun Home(
    saved: LibraryState,
    catalog: HomeCatalog?,
    loadingCatalog: Boolean,
    reload: () -> Unit,
    station: (HomeStation) -> Unit,
    pendingStation: HomeStation?,
    openCollection: (MusicResult.Collection, MusicFilter) -> Unit,
    discover: (String, MusicFilter) -> Unit,
    search: () -> Unit,
    downloads: () -> Unit,
    startMix: (List<Track>) -> Unit,
    play: (List<Track>, Int) -> Unit,
    options: (Track) -> Unit,
) {
    var mood by rememberSaveable { mutableStateOf(0) }
    val pick = editorialPicks[mood]
    val openPick = { discover(pick.query, MusicFilter.PLAYLISTS) }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                NexvueBrand(Modifier.weight(1f))
                IconButton(onClick = search) { FigmaIcon(R.raw.nexvue_search, "Explorar") }
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("Para ti", "Fiesta", "Relajación").withIndex().toList()) { (index, title) ->
                    NexvueChip(title, selected = mood == index) { mood = index }
                }
            }
        }
        item {
            Box(Modifier.fillMaxWidth().height(176.dp).clip(RoundedCornerShape(18.dp))
                .background(Panel).clickable(onClick = openPick)) {
                Image(painterResource(pick.image), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                    .21f to Color.Transparent, 1f to Ink.copy(alpha = .93f),
                )))
                Column(Modifier.align(Alignment.BottomStart).padding(start = 15.dp, bottom = 13.dp, end = 73.dp)) {
                    Text(pick.title, fontFamily = FontFamily.Serif, fontSize = 29.sp, lineHeight = 32.sp,
                        fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(pick.subtitle, fontSize = 12.sp, color = Paper, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Box(Modifier.align(Alignment.BottomEnd).padding(12.dp)) {
                    RoundControl(R.raw.nexvue_play_accent, "Explorar ${pick.title}", openPick, 46.dp, Lime)
                }
            }
        }
        item {
            val mix = remember(saved) { saved.sessionMix() }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HomeAction("Tu sesión", R.raw.nexvue_play_accent, Modifier.weight(1f), mix.isNotEmpty()) {
                    startMix(mix)
                }
                HomeAction("Descargas", R.raw.nexvue_library, Modifier.weight(1f), onClick = downloads)
            }
            if (mix.isEmpty()) Text("Tu sesión se crea cuando empieces a escuchar o guardar música.",
                color = Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
        }
        item { Subheading("Canciones del momento") }
        val songs = catalog?.songs.orEmpty()
        if (songs.isEmpty()) item {
            CatalogFallback(loadingCatalog, "Buscar canciones", reload) { discover("éxitos del momento", MusicFilter.PLAYLISTS) }
        }
        itemsIndexed(songs.take(3), key = { _, track -> "popular:" + track.url }) { index, track ->
            TrackRow(track, { play(songs, index) }, { options(track) })
        }
        item { Subheading("Listas para explorar") }
        item { EditorialMixes(discover) }
        item { Subheading("Artistas populares") }
        item {
            CollectionRail(catalog?.artists.orEmpty(), loadingCatalog, true, "Buscar artistas", reload,
                { discover("pop latino", MusicFilter.ARTISTS) }, { openCollection(it, MusicFilter.ARTISTS) })
        }
        item { Subheading("Álbumes y sencillos populares") }
        item {
            CollectionRail(catalog?.albums.orEmpty(), loadingCatalog, false, "Buscar álbumes", reload,
                { discover("pop latino", MusicFilter.ALBUMS) }, { openCollection(it, MusicFilter.ALBUMS) })
        }
        item { Subheading("Estaciones populares") }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(homeStations, key = HomeStation::title) { item ->
                    Column(
                        Modifier.width(148.dp).height(94.dp).clip(RoundedCornerShape(14.dp))
                            .background(Brush.linearGradient(listOf(item.tone, Panel)))
                            .clickable(enabled = pendingStation == null) { station(item) }.padding(12.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        if (pendingStation == item) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(21.dp))
                        Text(item.title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    }
                }
            }
        }
        item { Subheading("Listas destacadas") }
        item {
            CollectionRail(catalog?.playlists.orEmpty(), loadingCatalog, false, "Explorar listas", reload,
                { discover("éxitos del momento", MusicFilter.PLAYLISTS) }, { openCollection(it, MusicFilter.PLAYLISTS) })
        }
        if (saved.recent.isNotEmpty()) {
            item { Subheading("Vuelve a escuchar") }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(saved.recent.take(10), key = Track::url) { track ->
                        CollectionCard(track.title, track.artist, track.artwork, Modifier.width(136.dp),
                            options = { options(track) }) {
                            play(saved.recent, saved.recent.indexOf(track))
                        }
                    }
                }
            }
        }
        item { Subheading("Explorar géneros") }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(genres) { genre -> NexvueChip(genre) { discover(genre, MusicFilter.SONGS) } }
            }
        }
        val artists = saved.recent.map(Track::artist).filter { it.isNotBlank() }.distinct().take(5)
        if (artists.isNotEmpty()) {
            item { Subheading("Según lo que escuchas") }
            item { LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(artists) { artist -> NexvueChip(artist) { discover(artist, MusicFilter.SONGS) } }
            } }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

private data class HomeStation(val title: String, val query: String, val tone: Color)

private val homeStations = listOf(
    HomeStation("Latino actual", "pop latino éxitos playlist", Color(0xFF693420)),
    HomeStation("Salsa", "salsa éxitos playlist", Color(0xFF544565)),
    HomeStation("Cumbia peruana", "cumbia peruana éxitos playlist", Color(0xFF305740)),
    HomeStation("Rock en español", "rock en español éxitos playlist", Color(0xFF51363A)),
    HomeStation("Electrónica", "electrónica dance éxitos playlist", Color(0xFF294A6A)),
)

@Composable
private fun CatalogFallback(loading: Boolean, action: String, retry: () -> Unit, open: () -> Unit) {
    if (loading) {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            Text("Cargando catálogo…", color = Muted, fontSize = 12.sp)
        }
    } else {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = open) { Text(action) }
            TextButton(onClick = retry) { Text("Actualizar", color = Muted) }
        }
    }
}

@Composable
private fun CollectionRail(
    entries: List<MusicResult.Collection>,
    loading: Boolean,
    round: Boolean,
    action: String,
    retry: () -> Unit,
    search: () -> Unit,
    open: (MusicResult.Collection) -> Unit,
) {
    if (entries.isEmpty()) CatalogFallback(loading, action, retry, search)
    else LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(entries.distinctBy { it.url }, key = { it.url }) { item ->
            DiscoveryTile(item.title, if (round) "Artista" else "", item.artwork, round) { open(item) }
        }
    }
}

@Composable
private fun DiscoveryTile(title: String, subtitle: String, artwork: String?, round: Boolean = false, onClick: () -> Unit) {
    Column(
        Modifier.width(132.dp).clip(RoundedCornerShape(13.dp)).clickable(onClick = onClick),
        horizontalAlignment = if (round) Alignment.CenterHorizontally else Alignment.Start,
    ) {
        Artwork(artwork, Modifier.fillMaxWidth().aspectRatio(1f), radius = if (round) 80 else 13)
        Text(title, Modifier.padding(top = 6.dp), fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (subtitle.isNotBlank()) Text(subtitle, color = Muted, fontSize = 12.sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun HomeAction(title: String, icon: Int, modifier: Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Row(
        modifier.heightIn(min = 50.dp).clip(RoundedCornerShape(12.dp))
            .background(if (enabled) Active else Panel)
            .clickable(enabled = enabled, onClick = onClick).padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FigmaIcon(icon, null, 18.dp)
        Text(title, fontWeight = FontWeight.SemiBold, color = if (enabled) Paper else Muted, fontSize = 13.sp)
    }
}

@Composable
private fun Search(
    model: MusicViewModel,
    saved: LibraryState,
    play: (List<Track>, Int) -> Unit,
    options: (Track) -> Unit,
    openDownloads: () -> Unit,
    recordSearch: (String) -> Unit,
    clearHistory: () -> Unit,
    closeCollection: () -> Unit,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val collection = model.collection
    if (collection != null) {
        val tracks = model.collectionTracks
        val art = collection.artwork ?: tracks.firstOrNull()?.artwork
        val kind = if (collection.artist) MusicFilter.ARTISTS else model.collectionFilter
        LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            item {
                EditorialCollectionHero(
                    title = collection.title,
                    artwork = art,
                    kind = kind,
                    caption = if (collection.artist) "Artista" else songsLabel(tracks.size),
                    back = closeCollection,
                    play = tracks.takeIf { it.isNotEmpty() }?.let { { play(tracks, 0) } },
                    shuffle = tracks.takeIf { it.size > 1 }?.let { { play(tracks.shuffled(), 0) } },
                )
            }
            when {
                model.busy -> item { CircularProgressIndicator(Modifier.padding(14.dp)) }
                model.error != null -> item {
                    Text(model.error.orEmpty(), color = Muted)
                    TextButton(onClick = { model.open(collection, kind) }) { Text("Reintentar") }
                    TextButton(onClick = openDownloads) { Text("Abrir descargas") }
                }
                tracks.isEmpty() -> item { Text("No hay pistas disponibles.", color = Muted) }
                else -> {
                    item { Subheading(if (collection.artist) "Canciones populares" else "Canciones") }
                    itemsIndexed(tracks) { index, track -> TrackRow(track, { play(tracks, index) }, { options(track) }) }
                }
            }
        }
        return
    }
    fun submit(filter: MusicFilter = model.filter) {
        keyboard?.hide()
        recordSearch(model.query)
        model.search(filter)
    }
    if (model.searched) Row(verticalAlignment = Alignment.CenterVertically) {
        Back(model::clearSearch)
        SectionTitle("Resultados")
    } else SectionTitle("Explorar")
    TextField(
        value = model.query, onValueChange = { model.query = it },
        modifier = Modifier.fillMaxWidth(), singleLine = true,
        placeholder = { Text("Canción, artista o álbum", color = Muted) },
        shape = RoundedCornerShape(16.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Panel, unfocusedContainerColor = Panel,
            focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
        ),
        leadingIcon = {
            IconButton(onClick = { submit() }) {
                Icon(Icons.Default.Search, "Buscar", Modifier.size(20.dp), tint = Paper)
            }
        },
        trailingIcon = {
            if (model.query.isNotEmpty()) IconButton(onClick = model::clearSearch) {
                FigmaIcon(R.raw.nexvue_close, "Limpiar búsqueda", 20.dp)
            }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { submit() }),
    )
    if (model.searched || model.query.isNotBlank()) {
        LazyRow(Modifier.padding(vertical = 13.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            items(MusicFilter.entries) { filter ->
                NexvueChip(filter.label, model.filter == filter) { submit(filter) }
            }
        }
    }
    val tracks = model.results.filterIsInstance<MusicResult.Song>().map { it.track }
    val collections = model.results.filterIsInstance<MusicResult.Collection>()
    LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        if (!model.searched) {
            val recent = saved.searches
            if (recent.isNotEmpty()) item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    Subheading("Búsquedas recientes")
                    TextButton(onClick = clearHistory) { Text("Borrar") }
                }
            }
            items(recent) { query ->
                DetailRow(R.raw.nexvue_time, query) { model.query = query; submit(MusicFilter.SONGS) }
            }
            items(listOf(
                listOf(
                    EditorialPick("Cumbia", "", R.drawable.nexvue_cumbia, "cumbia peruana"),
                    EditorialPick("Pop latino", "", R.drawable.nexvue_pop, "pop latino"),
                ),
                listOf(
                    EditorialPick("Indie", "", R.drawable.nexvue_indie, "indie"),
                    EditorialPick("En vivo", "", R.drawable.nexvue_live, "sesiones música en vivo"),
                ),
            )) { pair ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { pick ->
                        EditorialTile(pick, Modifier.weight(1f).height(103.dp)) {
                            model.query = pick.query
                            submit(MusicFilter.SONGS)
                        }
                    }
                }
            }
            item { Subheading("Mixes de canciones") }
            item { EditorialMixes { query, kind -> model.query = query; submit(kind) } }
            item { Subheading("Más géneros") }
            items(genres.chunked(2)) { pair ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                    pair.forEach { genre ->
                        val tone = when (genre) {
                            "Indie" -> Color(0xFF283B38)
                            "Electrónica" -> Color(0xFF392D46)
                            "Soul" -> Color(0xFF483326)
                            else -> Color(0xFF34402D)
                        }
                        Box(Modifier.weight(1f).height(78.dp).clip(RoundedCornerShape(15.dp))
                            .background(tone).clickable { model.query = genre; submit(MusicFilter.SONGS) }.padding(13.dp)) {
                            Text(genre, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Box(Modifier.align(Alignment.BottomEnd)) { FigmaIcon(R.raw.nexvue_wave, null, 26.dp) }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        } else if (model.results.isNotEmpty()) {
            item { Subheading(model.filter.label) }
            items(tracks) { track ->
                TrackRow(track, { play(tracks, tracks.indexOf(track)) }, { options(track) })
            }
            if (model.filter == MusicFilter.ARTISTS) {
                items(collections) { artist ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp))
                        .clickable { model.open(artist) }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Artwork(artist.artwork, Modifier.size(62.dp), radius = 40)
                        Column(Modifier.weight(1f)) {
                            Text(artist.title, fontWeight = FontWeight.Bold)
                            Text("Artista", fontSize = 13.sp, color = Muted)
                        }
                        FigmaIcon(R.raw.nexvue_chevron, null, 18.dp)
                    }
                }
            } else {
                items(collections.chunked(2)) { pair ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { collection ->
                            CollectionCard(collection.title,
                                if (model.filter == MusicFilter.ALBUMS) "Álbum" else "Lista",
                                collection.artwork, Modifier.weight(1f)) { model.open(collection) }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
        item {
            when {
                model.busy -> {
                    if (model.results.isEmpty()) Subheading("Buscando canciones…")
                    CircularProgressIndicator(Modifier.padding(14.dp))
                }
                model.error != null -> {
                    Subheading("No se pudo buscar")
                    Text("Comprueba tu conexión y vuelve a intentarlo.", color = Muted)
                    TextButton(onClick = { if (model.results.isEmpty()) model.search() else model.more() }) {
                        Text("Reintentar")
                    }
                    TextButton(onClick = openDownloads) { Text("Abrir descargas") }
                }
                model.hasNext -> TextButton(onClick = model::more) { Text("Cargar más") }
                model.searched && model.results.isEmpty() -> {
                    Subheading("Sin resultados")
                    Text("Prueba otra búsqueda o revisa cómo se escribe el nombre.", color = Muted)
                    TextButton(onClick = model::clearSearch) { Text("Cambiar búsqueda") }
                }
            }
        }
    }
}

@Composable
private fun CollectionCard(
    title: String,
    subtitle: String,
    image: String?,
    modifier: Modifier,
    options: (() -> Unit)? = null,
    open: () -> Unit,
) {
    Box(modifier.aspectRatio(1f).clip(RoundedCornerShape(18.dp)).clickable(onClick = open)) {
        Artwork(image, Modifier.fillMaxSize(), radius = 18)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
            0.35f to Color.Transparent, 1f to Ink.copy(alpha = .96f)
        )))
        if (options != null) {
            IconButton(onClick = options, modifier = Modifier.align(Alignment.TopEnd).padding(3.dp)) {
                Box(Modifier.size(32.dp).background(Ink.copy(alpha = .82f), CircleShape),
                    contentAlignment = Alignment.Center) { FigmaIcon(R.raw.nexvue_more, "Opciones de la canción", 17.dp) }
            }
        }
        Column(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
            Text(title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun Library(
    saved: LibraryState,
    downloads: () -> Unit,
    settings: () -> Unit,
    open: (String) -> Unit,
    create: () -> Unit,
    play: (List<Track>, Int) -> Unit,
    shuffle: (List<Track>) -> Unit,
    options: (Track) -> Unit,
) {
    var filter by rememberSaveable { mutableStateOf("Todo") }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var showActions by remember { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var alphabetical by rememberSaveable { mutableStateOf(false) }
    val term = query.trim()
    fun filtered(source: List<Track>): List<Track> {
        val list = source.filter { it.title.contains(term, true) || it.artist.contains(term, true) }
        return if (alphabetical) list.sortedBy { it.title.lowercase() } else list
    }
    val selectedLists = saved.playlists.filter { it.name.contains(term, true) }
        .let { if (alphabetical) it.sortedBy { list -> list.name.lowercase() } else it }
        .sortedByDescending { it.pinned }
    val favorites = filtered(saved.favorites)
    val recent = filtered(saved.recent)
    LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Box(Modifier.weight(1f)) { SectionTitle("Biblioteca") }
                Box {
                    IconButton(onClick = { showActions = true }) {
                        FigmaIcon(R.raw.nexvue_more, "Opciones de biblioteca")
                    }
                    DropdownMenu(expanded = showActions, onDismissRequest = { showActions = false }) {
                        DropdownMenuItem(
                            text = { Text("Crear lista") },
                            onClick = { showActions = false; create() },
                        )
                        DropdownMenuItem(
                            text = { Text(if (showFilters) "Ocultar búsqueda y filtros" else "Buscar y filtrar") },
                            onClick = {
                                showActions = false
                                showFilters = !showFilters
                                if (!showFilters) {
                                    query = ""
                                    filter = "Todo"
                                    alphabetical = false
                                }
                            },
                        )
                        if (favorites.isNotEmpty()) DropdownMenuItem(
                            text = { Text("Reproducir favoritos en aleatorio") },
                            onClick = { showActions = false; shuffle(favorites) },
                        )
                    }
                }
                IconButton(onClick = create) { FigmaIcon(R.raw.nexvue_plus, "Crear lista") }
                IconButton(onClick = settings) { Icon(Icons.Outlined.Settings, "Ajustes") }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HomeAction("Favoritos", R.raw.nexvue_heart, Modifier.weight(1f)) { filter = "Favoritos" }
                HomeAction("Descargas", R.raw.nexvue_library, Modifier.weight(1f), onClick = downloads)
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("Todo", "Listas", "Favoritos", "Historial")) { name ->
                    NexvueChip(name, filter == name) { filter = name }
                }
            }
        }
        if (showFilters) {
            item {
                OutlinedTextField(query, { query = it }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                    placeholder = { Text("Buscar en tu biblioteca") },
                    leadingIcon = { FigmaIcon(R.raw.nexvue_search, null) },
                    trailingIcon = {
                        IconButton(onClick = { alphabetical = !alphabetical }) {
                            Icon(Icons.AutoMirrored.Outlined.Sort,
                                if (alphabetical) "Volver al orden original" else "Ordenar alfabéticamente",
                                tint = if (alphabetical) Lime else Paper)
                        }
                    })
            }
        }
        if (filter == "Todo" || filter == "Listas") {
            item { Subheading("Listas") }
            items(selectedLists.chunked(2)) { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { list ->
                        CollectionCard(list.name, "${if (list.pinned) "Fijada" else "Lista propia"} · ${songsLabel(list.tracks.size)}",
                            list.tracks.firstOrNull()?.artwork, Modifier.weight(1f)) { open(list.name) }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            if (selectedLists.isEmpty()) item { Text(if (term.isEmpty()) "Crea una lista desde las opciones de biblioteca." else "Sin listas coincidentes.", color = Muted) }
        }
        if (filter == "Todo" || filter == "Favoritos") {
            item { Subheading("Favoritos") }
            items(favorites, key = { "favorite:" + it.url }) { track ->
                TrackRow(track, { play(favorites, favorites.indexOf(track)) }, { options(track) })
            }
            if (favorites.isEmpty()) item { Text(if (term.isEmpty()) "Guarda canciones con el corazón." else "Sin favoritos coincidentes.", color = Muted) }
        }
        if (filter == "Todo" || filter == "Historial") {
            item { Subheading("Historial") }
            items(recent, key = { "recent:" + it.url }) { track ->
                TrackRow(track, { play(recent, recent.indexOf(track)) }, { options(track) })
            }
            if (recent.isEmpty()) item { Text(if (term.isEmpty()) "Aquí aparecerán las canciones que escuches." else "Sin canciones coincidentes.", color = Muted) }
        }
    }
}

@Composable
internal fun TrackRow(track: Track, play: () -> Unit, options: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = play)
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        Artwork(track.artwork, Modifier.size(43.dp), radius = 10)
        TrackText(track, Modifier.weight(1f))
        if (options != null) IconButton(onClick = options) {
            FigmaIcon(R.raw.nexvue_more, "Opciones de la canción", 20.dp)
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SongOptions(
    track: Track,
    close: () -> Unit,
    play: () -> Unit,
    enqueue: () -> Unit,
    next: () -> Unit,
    saveFavorite: () -> Unit,
    isFavorite: Boolean,
    radio: () -> Unit,
    share: () -> Unit,
    add: () -> Unit,
    downloadTitle: String,
    download: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = close, containerColor = Panel) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp).padding(bottom = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(track.title, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text(track.artist, fontSize = 13.sp, color = Muted)
                }
                IconButton(onClick = close) { FigmaIcon(R.raw.nexvue_close, "Cerrar") }
            }
            DetailRow(R.raw.nexvue_play_accent, "Reproducir", onClick = play)
            DetailRow(R.raw.nexvue_next, "Reproducir a continuación", onClick = next)
            DetailRow(R.raw.nexvue_queue, "Añadir a la cola", onClick = enqueue)
            DetailRow(R.raw.nexvue_play_accent, "Radio de canción", onClick = radio)
            DetailRow(R.raw.nexvue_heart, if (isFavorite) "Quitar de favoritos" else "Guardar en favoritos",
                onClick = saveFavorite)
            DetailRow(R.raw.nexvue_plus, "Añadir a una lista", onClick = add)
            TextButton(onClick = share) {
                Icon(Icons.Outlined.Share, null)
                Text("Compartir enlace", Modifier.padding(start = 10.dp))
            }
            TextButton(onClick = download) {
                Icon(Icons.Outlined.Download, null)
                Text(downloadTitle, Modifier.padding(start = 10.dp))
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
internal fun Artwork(url: String?, modifier: Modifier, radius: Int = 12) {
    Box(modifier.clip(RoundedCornerShape(radius.dp)).background(Panel), contentAlignment = Alignment.Center) {
        Icon(Icons.Default.MusicNote, null, tint = Muted)
        if (!url.isNullOrBlank()) AsyncImage(url, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    }
}

@Composable
private fun Back(action: () -> Unit) {
    IconButton(onClick = action) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver") }
}

private fun Player.togglePlay() {
    if (isPlaying) pause() else {
        if (playbackState == Player.STATE_IDLE) prepare()
        if (playbackState == Player.STATE_ENDED) seekToDefaultPosition(currentMediaItemIndex)
        play()
    }
}

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NowPlaying(
    player: MediaController,
    state: PlaybackState,
    theme: ArtworkTheme,
    saved: LibraryState,
    back: () -> Unit,
    favorite: () -> Unit,
    add: () -> Unit,
    downloaded: Boolean,
    download: () -> Unit,
    radio: () -> Unit,
    timer: SleepTimer,
    modifier: Modifier,
) {
    val track = state.track ?: return
    var showControls by rememberSaveable { mutableStateOf(false) }
    var showLyrics by rememberSaveable { mutableStateOf(false) }
    var showTimer by rememberSaveable { mutableStateOf(false) }
    val deadline by timer.deadline.collectAsStateWithLifecycle()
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
    if (showControls) {
        ModalBottomSheet(onDismissRequest = { showControls = false }, containerColor = Panel) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp).padding(bottom = 16.dp)) {
                Subheading("Más controles")
                if (!state.offlineOnly) TextButton(onClick = { showControls = false; radio() }) {
                    Text("Radio de canción", color = Paper)
                }
                PlaybackDetailsCard(state.details, state.offlineOnly, state.speed, player::setPlaybackSpeed)
            }
        }
    }
    if (showTimer) SleepSheet(timer) { showTimer = false }
    if (showLyrics) LyricsSheet(track, duration, position, theme, state.playing, player::togglePlay, seek = { player.seekTo(it) }) { showLyrics = false }
    if (showQueue) {
        ModalBottomSheet(onDismissRequest = { showQueue = false }, containerColor = theme.panelColor) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Cola", Modifier.weight(1f), fontFamily = FontFamily.Serif, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    IconButton(onClick = { showQueue = false }) { FigmaIcon(R.raw.nexvue_close, "Cerrar cola") }
                }
                Subheading("En reproducción")
                TrackRow(track, {})
                Subheading("A continuación")
                val upcoming = state.upcoming
                if (upcoming.isEmpty()) Text("No hay más canciones en la cola.", color = Muted)
                LazyColumn(Modifier.heightIn(max = 370.dp)) {
                    items(upcoming) { index ->
                        val item = state.queue.getOrNull(index) ?: return@items
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.weight(1f)) {
                                TrackRow(item, {
                                    player.seekToDefaultPosition(index)
                                    if (player.playbackState == Player.STATE_IDLE) player.prepare()
                                    player.play()
                                })
                            }
                            IconButton(onClick = { player.moveMediaItem(index, index - 1) },
                                enabled = !state.shuffle && index > state.queueIndex + 1) {
                                FigmaIcon(R.raw.nexvue_up, "Subir en la cola", 18.dp)
                            }
                            IconButton(onClick = { player.moveMediaItem(index, index + 1) },
                                enabled = !state.shuffle && index < state.queue.lastIndex) {
                                FigmaIcon(R.raw.nexvue_down, "Bajar en la cola", 18.dp)
                            }
                            IconButton(onClick = { player.removeMediaItem(index) }) {
                                FigmaIcon(R.raw.nexvue_close, "Quitar de la cola", 18.dp)
                            }
                        }
                    }
                }
            }
        }
    }
    Column(modifier.background(theme.backdrop()).navigationBarsPadding()) {
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 12.dp),
        ) {
            item {
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = back) { FigmaIcon(R.raw.nexvue_down, "Minimizar reproductor") }
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        NexvueBrand(compact = true)
                    }
                    IconButton(onClick = { showControls = true }) { FigmaIcon(R.raw.nexvue_more, "Más controles") }
                }
            }
            item {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    if (state.offlineOnly) {
                        Text("Solo audio · Sin conexión", color = Lime, fontSize = 13.sp,
                            modifier = Modifier.clip(CircleShape).background(Active).padding(horizontal = 16.dp, vertical = 8.dp))
                    } else {
                        Row(Modifier.clip(CircleShape).background(Panel).padding(4.dp)) {
                            listOf(false to "Solo audio", true to "Video").forEach { (video, title) ->
                                val selected = state.video == video
                                Box(
                                    Modifier.size(width = 88.dp, height = 31.dp).clip(CircleShape)
                                        .background(if (selected) Active else Panel)
                                        .clickable { player.switchMode(video) },
                                    contentAlignment = Alignment.Center,
                                ) { Text(title, color = if (selected) Lime else Muted, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                            }
                        }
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
                        modifier = Modifier.fillMaxWidth().height(224.dp).clip(RoundedCornerShape(20.dp)),
                    )
                } else {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Artwork(
                            track.artwork,
                            Modifier.widthIn(max = 310.dp).fillMaxWidth().aspectRatio(1f)
                                .border(1.dp, Border, RoundedCornerShape(24.dp)),
                            radius = 24,
                        )
                    }
                }
            }
            item {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(25.dp)).background(theme.glass())
                        .padding(horizontal = 13.dp, vertical = 10.dp),
                ) {
                    Row(Modifier.fillMaxWidth().padding(top = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(track.title, fontFamily = FontFamily.Serif, fontSize = 31.sp, lineHeight = 35.sp, letterSpacing = (-0.8).sp,
                                fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(track.artist, color = Muted, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        val marked = saved.favorites.any { it.url == track.url }
                        if (marked) {
                            IconButton(onClick = favorite, modifier = Modifier.background(Raised, CircleShape)) {
                                Icon(Icons.Default.Favorite, "Quitar de favoritos", tint = Lime)
                            }
                        } else {
                            RoundControl(R.raw.nexvue_heart, "Guardar en favoritos", favorite)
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
                        colors = SliderDefaults.colors(activeTrackColor = theme.accent, thumbColor = theme.accent, inactiveTrackColor = Paper.copy(alpha = .24f)),
                        enabled = duration > 0,
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(time(position), color = Muted, fontSize = 12.sp)
                        Text(time(duration), color = Muted, fontSize = 12.sp)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { player.shuffleModeEnabled = !state.shuffle }) {
                            Icon(Icons.Outlined.Shuffle, if (state.shuffle) "Desactivar aleatorio" else "Activar aleatorio",
                                tint = if (state.shuffle) theme.accent else Paper)
                        }
                        IconButton(onClick = player::seekToPrevious) { FigmaIcon(R.raw.nexvue_prev, "Anterior", 25.dp) }
                        RoundControl(if (state.playing) R.raw.nexvue_pause_accent else R.raw.nexvue_play_accent,
                            if (state.playing) "Pausar" else "Reproducir", player::togglePlay, 62.dp, Lime)
                        IconButton(onClick = player::seekToNext) { FigmaIcon(R.raw.nexvue_next, "Siguiente", 25.dp) }
                        IconButton(onClick = {
                            player.repeatMode = when (state.repeatMode) {
                                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                                else -> Player.REPEAT_MODE_OFF
                            }
                        }) {
                            Icon(if (state.repeatMode == Player.REPEAT_MODE_ONE) Icons.Outlined.RepeatOne else Icons.Outlined.Repeat,
                                when (state.repeatMode) {
                                    Player.REPEAT_MODE_ALL -> "Repetir cola"
                                    Player.REPEAT_MODE_ONE -> "Repetir canción"
                                    else -> "Repetición desactivada"
                                }, tint = if (state.repeatMode == Player.REPEAT_MODE_OFF) Paper else theme.accent)
                        }
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = add) {
                        FigmaIcon(R.raw.nexvue_plus, null, 18.dp)
                        Text("Guardar en una lista", Modifier.padding(start = 7.dp), color = Paper)
                    }
                    TextButton(onClick = download) {
                        Icon(if (downloaded) Icons.Outlined.DownloadDone else Icons.Outlined.Download, null)
                        Text(if (downloaded) "Ver descarga" else "Descargar", Modifier.padding(start = 6.dp))
                    }
                }
                if (state.loading) CircularProgressIndicator(Modifier.size(22.dp))
                if (state.failed) {
                    Text(if (state.video) "No se pudo reproducir el video. Prueba Solo audio."
                        else "No se pudo reproducir esta canción.", color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { player.prepare(); player.play() }) { Text("Reintentar") }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 5.dp, bottom = 10.dp)
                .clip(RoundedCornerShape(17.dp)).background(Raised).padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            TextButton(onClick = { showLyrics = true }) {
                Icon(Icons.Outlined.Lyrics, null, tint = theme.accent, modifier = Modifier.size(18.dp))
                Text("Letra", color = theme.accent, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 6.dp))
            }
            TextButton(onClick = { showQueue = true }) {
                FigmaIcon(R.raw.nexvue_queue, null, 18.dp)
                Text("Cola", color = Paper, modifier = Modifier.padding(start = 6.dp))
            }
            TextButton(onClick = { showTimer = true }) {
                Icon(Icons.Outlined.NightsStay, null, modifier = Modifier.size(18.dp), tint = if (deadline != null) Lime else Paper)
                Text("Temporizador", color = Paper, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 6.dp))
            }
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaylistDialog(playlists: List<LocalPlaylist>, onDismiss: () -> Unit, add: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Panel) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Guardar en una lista", Modifier.weight(1f), fontSize = 24.sp, fontWeight = FontWeight.Bold)
                IconButton(onClick = onDismiss) { FigmaIcon(R.raw.nexvue_close, "Cerrar") }
            }
            if (playlists.isNotEmpty()) {
                LazyColumn(Modifier.heightIn(max = 150.dp)) {
                    items(playlists) { list ->
                        DetailRow(R.raw.nexvue_library, list.name, "${list.tracks.size} canciones") { add(list.name) }
                    }
                }
            }
            OutlinedTextField(name, { name = it }, modifier = Modifier.fillMaxWidth(),
                label = { Text("Nueva lista") }, singleLine = true, shape = RoundedCornerShape(14.dp))
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Cancelar") }
                Button(onClick = { add(name) }, enabled = name.isNotBlank()) { Text("Guardar") }
            }
        }
    }
}

private fun time(millis: Long): String {
    val seconds = millis / 1000
    val hours = seconds / 3600
    val minutes = (seconds / 60) % 60
    val remainder = seconds % 60
    return if (hours > 0) String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, remainder)
    else String.format(Locale.ROOT, "%d:%02d", minutes, remainder)
}
