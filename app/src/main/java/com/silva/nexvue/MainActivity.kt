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
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.snap
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlin.math.roundToInt
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import com.silva.nexvue.data.OfflineState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.TextStyle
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.DownloadDone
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
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import coil.compose.AsyncImagePainter
import coil.request.ImageRequest
import com.silva.nexvue.data.HomeCatalog
import com.silva.nexvue.data.AutoAlbum
import com.silva.nexvue.data.ChartArtist
import com.silva.nexvue.data.DailyCharts
import com.silva.nexvue.data.MusicCharts
import com.silva.nexvue.data.chartCountries
import com.silva.nexvue.data.buildAutoAlbums
import com.silva.nexvue.data.weekSeconds
import com.silva.nexvue.data.stationTracks
import com.silva.nexvue.data.LibraryState
import com.silva.nexvue.data.LocalPlaylist
import com.silva.nexvue.data.MusicFilter
import com.silva.nexvue.data.MusicLibrary
import com.silva.nexvue.data.MusicResult
import com.silva.nexvue.data.OfflineDownloads
import com.silva.nexvue.data.Track
import com.silva.nexvue.data.UpdateState
import com.silva.nexvue.data.artworkCandidates
import com.silva.nexvue.data.MusicArtwork
import com.silva.nexvue.data.shownArtist
import com.silva.nexvue.data.shownTitle
import com.silva.nexvue.data.sessionMix
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.draw.rotate
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import com.silva.nexvue.playback.AudioSpectrum
import com.silva.nexvue.playback.NexvueEqualizer
import com.silva.nexvue.playback.SPECTRUM_BANDS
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
    private var voiceQuery by mutableStateOf<String?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readVoiceQuery(intent)
    }

    private fun readVoiceQuery(intent: Intent?) {
        if (intent?.action == android.provider.MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH) {
            voiceQuery = intent.getStringExtra(android.app.SearchManager.QUERY).orEmpty()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) readVoiceQuery(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            // Modo del sistema para «Automático»; la actividad se recrea al cambiarlo.
            val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
            SideEffect { NexvueTheme.systemDark = systemDark }
            val dark = NexvueTheme.dark
            // Iconos de la barra de estado: claros sobre fondo oscuro (y sobre el reproductor), oscuros en modo claro.
            val lightIcons = dark || NexvueTheme.playerOpen
            LaunchedEffect(lightIcons) {
                val transparent = android.graphics.Color.TRANSPARENT
                enableEdgeToEdge(
                    statusBarStyle = if (lightIcons) SystemBarStyle.dark(transparent) else SystemBarStyle.light(transparent, transparent),
                    navigationBarStyle = if (lightIcons) SystemBarStyle.dark(transparent) else SystemBarStyle.light(transparent, transparent),
                )
            }
            MaterialTheme(colorScheme = nexvueColors(dark), typography = NexvueTypography) {
                Nexvue(
                    controller,
                    (application as NexvueApplication).library,
                    connectionFailed,
                    (application as NexvueApplication).offline,
                    (application as NexvueApplication).sleepTimer,
                    voiceQuery = voiceQuery,
                    consumeVoiceQuery = { voiceQuery = null },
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
    voiceQuery: String? = null,
    consumeVoiceQuery: () -> Unit = {},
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
    val appContext = LocalContext.current.applicationContext
    val stats = remember(appContext) { (appContext as NexvueApplication).stats }
    // Al abrir: si hay una versión nueva, ofrécela sin obligar a salir de la app.
    LaunchedEffect(Unit) {
        val updater = (context.applicationContext as NexvueApplication).updater
        val update = updater.check() as? UpdateState.Available ?: return@LaunchedEffect
        val choice = snackbars.showSnackbar("Nexvue ${update.version} está disponible", actionLabel = "Actualizar",
            duration = SnackbarDuration.Long)
        if (choice == SnackbarResult.ActionPerformed) {
            section = Section.SETTINGS
            updater.download(update)
            (updater.state.value as? UpdateState.Ready)?.let { updater.install(context, it) }
        }
    }
    LaunchedEffect(offline.message) {
        offline.message?.let {
            snackbars.showSnackbar(it)
            downloads.clearMessage()
        }
    }
    var userListName by rememberSaveable { mutableStateOf<String?>(null) }
    var addTrack by remember { mutableStateOf<Track?>(null) }
    var playback by remember { mutableStateOf(PlaybackState()) }
    // La primera vez que suena música, se ofrece quitar la restricción de batería que la detiene al bloquear.
    LaunchedEffect(playback.playing) {
        if (!playback.playing || !BackgroundPlayback.shouldAsk(appContext)) return@LaunchedEffect
        BackgroundPlayback.markAsked(appContext)
        val choice = snackbars.showSnackbar("Para que la música no se detenga con la pantalla bloqueada, permite que NEXVUE funcione sin restricciones de batería.",
            actionLabel = "Permitir", duration = SnackbarDuration.Long)
        if (choice == SnackbarResult.ActionPerformed) BackgroundPlayback.request(appContext)
    }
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
    fun downloadAll(tracks: List<Track>) {
        val taken = (offline.ready.map { it.track.url } + offline.active.map { it.track.url }).toHashSet()
        val pending = tracks.distinctBy(Track::url).filterNot { it.url in taken }
        if (pending.isEmpty()) {
            coroutineScope.launch { snackbars.showSnackbar("Estas canciones ya están descargadas.") }
            return
        }
        pending.forEach(downloads::download)
        coroutineScope.launch {
            val result = snackbars.showSnackbar(
                "Descargando ${songsLabel(pending.size)} · dos a la vez", actionLabel = "Ver",
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) openDownloads()
        }
    }
    val play: (List<Track>, Int) -> Unit = { tracks, index -> start(tracks, index) }
    // Búsqueda por voz: una consulta vacía («reproduce música en Nexvue») retoma la sesión personal.
    LaunchedEffect(voiceQuery, player) {
        val query = voiceQuery ?: return@LaunchedEffect
        if (player == null) return@LaunchedEffect
        consumeVoiceQuery()
        val tracks = if (query.isBlank()) saved.sessionMix() else try {
            com.silva.nexvue.data.MusicCatalog.search(query, MusicFilter.SONGS).items
                .filterIsInstance<MusicResult.Song>().map { it.track }.distinctBy(Track::url).take(25)
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            emptyList()
        }
        if (tracks.isEmpty()) snackbars.showSnackbar("No se encontró «$query».")
        else start(tracks, shuffle = false)
    }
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
    val searchOpen = section == Section.SEARCH && (model.collection != null || model.searched)
    BackHandler(nowPlaying || section == Section.DOWNLOADS || section == Section.SETTINGS || userList != null || searchOpen) {
        when {
            nowPlaying -> nowPlaying = false
            section == Section.DOWNLOADS -> section = downloadsBack
            section == Section.SETTINGS -> section = Section.LIBRARY
            userList != null -> userListName = null
            model.collection != null -> closeCollection()
            // Antes, «Atrás» con resultados en pantalla cerraba la app en vez de volver a Explorar.
            else -> model.clearSearch()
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
    SideEffect { NexvueTheme.playerOpen = playerVisible }
    val artworkTheme = rememberArtworkTheme(rememberTrackArt(playback.track))
    var pendingStation by remember { mutableStateOf<HomeStation?>(null) }
    LaunchedEffect(section) { if (section == Section.HOME) model.refreshHome() }
    // Tendencias del día: se revisan al abrir Inicio y cada hora mientras está abierto.
    LaunchedEffect(section) {
        while (section == Section.HOME) {
            MusicCharts.refresh()
            delay(60 * 60 * 1000L)
        }
    }
    val dailyCharts by MusicCharts.state.collectAsStateWithLifecycle()
    val chartsCountry by MusicCharts.countryState.collectAsStateWithLifecycle()
    val chartsLoading by MusicCharts.loading.collectAsStateWithLifecycle()
    var pickingCountry by rememberSaveable { mutableStateOf(false) }
    if (pickingCountry) CountrySheet(chartsCountry, close = { pickingCountry = false }) { code ->
        pickingCountry = false
        MusicCharts.choose(code)
        coroutineScope.launch { MusicCharts.refresh(force = true) }
    }
    val listening by stats.state.collectAsStateWithLifecycle()
    val autoAlbums = remember(listening) {
        buildAutoAlbums(listening, System.currentTimeMillis(), java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY))
    }
    val weekSeconds = remember(listening) { listening.weekSeconds(System.currentTimeMillis()) }
    var openedAlbum by remember { mutableStateOf<AutoAlbum?>(null) }
    openedAlbum?.let { album ->
        AutoAlbumSheet(
            album,
            close = { openedAlbum = null },
            play = { index, shuffle -> openedAlbum = null; start(album.tracks, index, shuffle = shuffle) },
            save = {
                val name = library.saveAsPlaylist(album.title, album.tracks)
                openedAlbum = null
                coroutineScope.launch { snackbars.showSnackbar("Guardado en Biblioteca como «$name»") }
            },
            options = { optionsTrack = it },
        )
    }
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
    Box(Modifier.fillMaxSize().background(Ink)) {
    Scaffold(
        containerColor = Ink,
        snackbarHost = { SnackbarHost(snackbars) },
        bottomBar = {
            NexvueDock(section, playback, player, artworkTheme,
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
                        playVideo = { tracks, index -> start(tracks, index, video = true) },
                        radio = { radioTrack = it },
                        options = { optionsTrack = it },
                        charts = dailyCharts,
                        albums = autoAlbums,
                        weekSeconds = weekSeconds,
                        openAlbum = { openedAlbum = it },
                        chartsCountry = chartsCountry,
                        chartsLoading = chartsLoading,
                        pickCountry = { pickingCountry = true },
                        retryCharts = { coroutineScope.launch { MusicCharts.refresh(force = true) } },
                    )
                    Section.SEARCH -> Search(model, saved,
                        { tracks, index -> start(tracks, index, video = model.collection == null && model.filter == MusicFilter.VIDEOS) },
                        { optionsTrack = it }, ::openDownloads, library::recordSearch, library::clearSearches, ::closeCollection,
                        offline = offline, downloadAll = ::downloadAll)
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
                            { tracks -> start(tracks, tracks.indices.random(), shuffle = true) }, { optionsTrack = it },
                            downloadAll = ::downloadAll)
                    } else {
                        PlaylistDetail(userList, back = { userListName = null }, rename = { listEditor = true },
                            delete = { library.deletePlaylist(userList.name); userListName = null },
                            removeTrack = { library.removeFromPlaylist(userList.name, it) },
                            togglePinned = { library.togglePlaylistPinned(userList.name) },
                            offline = offline,
                            downloadList = { downloadAll(userList.tracks) },
                            play = play, options = { optionsTrack = it })
                    }
                }
            }
    }
    // El reproductor sube desde el minirreproductor y vuelve a bajar al cerrarse.
    AnimatedVisibility(
        visible = playerVisible,
        enter = slideInVertically(tween(420, easing = EaseDrawer)) { it },
        exit = slideOutVertically(tween(280, easing = EaseDrawer)) { it },
    ) {
        val connected = player ?: return@AnimatedVisibility
        val current = playback.track ?: return@AnimatedVisibility
        // El reproductor es siempre oscuro: su texto e iconos son claros en ambos modos.
        CompositionLocalProvider(LocalContentColor provides ArtPaper) {
        NowPlaying(connected, playback, artworkTheme, saved, { nowPlaying = false },
            { library.toggleFavorite(current) }, { addTrack = current },
            downloaded = offline.ready.any { it.track.url == current.url },
            download = {
                downloads.download(current)
                nowPlaying = false
                openDownloads()
            },
            radio = { radioTrack = current },
            // El reproductor ocupa toda la pantalla, también detrás de la barra de estado.
            timer = timer, modifier = Modifier.fillMaxSize())
        }
    }
    }
}

/** Hojas del reproductor: con el tinte de la portada en modo oscuro; claras en modo claro. */
private fun playerSheet(theme: ArtworkTheme): Color = if (NexvueTheme.dark) theme.panelColor else Panel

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
    // Progreso continuo: avanza en línea recta entre lecturas en lugar de saltar cada medio segundo.
    val smooth by animateFloatAsState(fraction, if (fraction == 0f) snap() else tween(500, easing = LinearEasing),
        label = "Progreso del minirreproductor")
    Column(
        Modifier.fillMaxWidth()
            .background(Brush.verticalGradient(0f to Color.Transparent, .35f to Ink.copy(alpha = .94f), 1f to Ink))
            .navigationBarsPadding(),
    ) {
        // Aparece una vez, cuando empieza la primera canción: se despliega desde la barra de pestañas.
        var lastTrack by remember { mutableStateOf(playback.track) }
        if (playback.track != null) lastTrack = playback.track
        AnimatedVisibility(
            visible = playback.track != null,
            enter = expandVertically(tween(260, easing = EaseOutStrong), expandFrom = Alignment.Bottom) +
                fadeIn(tween(200, delayMillis = 60)),
            exit = shrinkVertically(tween(200, easing = EaseOutStrong), shrinkTowards = Alignment.Bottom) + fadeOut(tween(120)),
        ) {
          lastTrack?.let { track ->
            val shape = RoundedCornerShape(16.dp)
            Box(
                Modifier.padding(horizontal = 12.dp, vertical = 6.dp).fillMaxWidth()
                    .darkGlass(shape, lerp(Panel, theme.ambient, if (NexvueTheme.dark) .16f else .06f))
                    .pressable(shape, pressedScale = .985f, onClick = openPlayer),
            ) {
                Row(Modifier.height(62.dp).padding(start = 8.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TrackArtwork(track, Modifier.size(46.dp), radius = 8)
                    TrackText(track, Modifier.weight(1f))
                    if (playback.loading) CircularProgressIndicator(Modifier.size(20.dp), color = Paper, strokeWidth = 2.dp)
                    IconPress(if (playback.playing) "Pausar" else "Reproducir", { player?.togglePlay() }) {
                        PlayPauseGlyph(playback.playing, 24.dp)
                    }
                    IconPress("Siguiente", { player?.seekToNext() }) {
                        FigmaIcon(R.raw.nexvue_next, null, 22.dp)
                    }
                }
                Box(Modifier.align(Alignment.BottomStart).padding(horizontal = 14.dp).fillMaxWidth().height(2.dp)
                    .background(GlassLight.copy(alpha = .12f), CircleShape)) {
                    Box(Modifier.fillMaxWidth(smooth).height(2.dp).background(theme.accent, CircleShape))
                }
            }
        }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp)) {
            listOf(Section.HOME, Section.SEARCH, Section.LIBRARY).forEach { tab ->
                val selected = tab == section || (tab == Section.LIBRARY && section in listOf(Section.DOWNLOADS, Section.SETTINGS))
                val asset = when (tab) {
                    Section.HOME -> R.raw.nexvue_home
                    Section.SEARCH -> R.raw.nexvue_search
                    Section.LIBRARY, Section.DOWNLOADS, Section.SETTINGS -> R.raw.nexvue_library
                }
                val tint by animateColorAsState(if (selected) Accent else Faint, tween(180), label = "Pestaña")
                Column(
                    Modifier.weight(1f)
                        .pressable(RoundedCornerShape(14.dp), pressedScale = .92f, role = Role.Tab) { select(tab) }
                        .semantics { this.selected = selected }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    FigmaIcon(asset, null, 24.dp, tint = tint)
                    Text(tab.title, fontSize = 11.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = tint, letterSpacing = 0.1.sp)
                }
            }
        }
    }
}

/** Botón de icono sin fondo, con resaltado circular al pulsar o pasar el puntero. */
@Composable
private fun IconPress(description: String, onClick: () -> Unit, size: androidx.compose.ui.unit.Dp = 44.dp,
                      enabled: Boolean = true, content: @Composable () -> Unit) {
    Box(
        Modifier.size(size).pressable(CircleShape, enabled = enabled, pressedScale = .86f, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) { content() }
}

private val genres = listOf("Indie", "Electrónica", "Soul", "Latino", "Salsa", "Rock", "Pop", "Cumbia", "Urbano", "Música criolla")

private data class Mood(val title: String, val query: String)

private val moods = listOf(
    Mood("Relajación", "música relajante chill"),
    Mood("Energía", "música con energía éxitos"),
    Mood("Fiesta", "fiesta latina éxitos"),
    Mood("Entrenamiento", "música para entrenar gym"),
    Mood("Concentración", "música para concentrarse estudiar"),
    Mood("Romance", "baladas románticas"),
    Mood("Para dormir", "música para dormir"),
    Mood("Tristeza", "canciones tristes"),
    Mood("Viaje", "música para viajar en carretera"),
)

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
    playVideo: (List<Track>, Int) -> Unit,
    radio: (Track) -> Unit,
    options: (Track) -> Unit,
    charts: DailyCharts?,
    albums: List<AutoAlbum>,
    weekSeconds: Long,
    openAlbum: (AutoAlbum) -> Unit,
    chartsCountry: String,
    chartsLoading: Boolean,
    pickCountry: () -> Unit,
    retryCharts: () -> Unit,
) {
    val waiting = loadingCatalog && (catalog == null || catalog.isEmpty)
    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                NexvueBrand(Modifier.weight(1f))
                RoundControl(R.raw.nexvue_search, "Buscar", search, 42.dp)
            }
        }
        item { Greeting(weekSeconds) }
        // Estados de ánimo: cada chip abre listas para ese momento.
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 6.dp)) {
                items(moods, key = Mood::title) { mood -> NexvueChip(mood.title) { discover(mood.query, MusicFilter.PLAYLISTS) } }
            }
        }
        item {
            val mix = remember(saved) { saved.sessionMix() }
            Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HomeAction("Tu sesión", R.raw.nexvue_play_accent, Modifier.weight(1f), mix.isNotEmpty()) { startMix(mix) }
                HomeAction("Descargas", R.raw.nexvue_library, Modifier.weight(1f), onClick = downloads)
            }
        }

        // Tendencias del día en el país del teléfono: se renuevan solas cada día (y cada pocas horas).
        val trending = charts?.trending.orEmpty()
        val place = MusicCharts.countryName(chartsCountry)
        item {
            ShelfHeader("Tendencias de hoy", todayLabel(),
                action = trending.takeIf { it.isNotEmpty() }?.let { { "Reproducir todo" to { play(trending, 0) } } })
        }
        item { CountryPill(chartsCountry, pickCountry) }
        item {
            val phase = when {
                trending.isNotEmpty() -> ShelfPhase.READY
                chartsLoading || charts == null && waiting -> ShelfPhase.LOADING
                else -> ShelfPhase.FAILED
            }
            ShelfCrossfade(phase) { current ->
                when (current) {
                    ShelfPhase.READY -> SongGrid(trending, ranked = true, play = { play(trending, it) }, options = options)
                    ShelfPhase.LOADING -> TrackListSkeleton(4)
                    ShelfPhase.FAILED -> CatalogFallback(false, "Cambiar país", retryCharts, pickCountry)
                }
            }
        }

        // Escucha rápida: cuadrícula de canciones que se desplaza en columnas de cuatro.
        val songs = catalog?.songs.orEmpty()
        item {
            ShelfHeader("Escucha rápida", "Empieza con una canción",
                action = songs.takeIf { it.isNotEmpty() }?.let { { "Reproducir todo" to { play(songs, 0) } } })
        }
        item {
            val phase = when {
                songs.isNotEmpty() -> ShelfPhase.READY
                waiting -> ShelfPhase.LOADING
                else -> ShelfPhase.FAILED
            }
            ShelfCrossfade(phase) { current ->
                when (current) {
                    ShelfPhase.READY -> SongGrid(songs, ranked = false, play = { play(songs, it) }, options = options)
                    ShelfPhase.LOADING -> TrackListSkeleton(4)
                    ShelfPhase.FAILED -> CatalogFallback(false, "Buscar canciones", reload) {
                        discover("éxitos del momento", MusicFilter.PLAYLISTS)
                    }
                }
            }
        }

        if (saved.recent.isNotEmpty()) {
            item { ShelfHeader("Vuelve a escuchar", "Tu historial") }
            item {
                val recent = saved.recent.take(20)
                LazyHorizontalGrid(
                    rows = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxWidth().height(372.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    gridItemsIndexed(recent, key = { _, track -> "again:" + track.url }) { index, track ->
                        ShelfTile(track, Modifier.width(136.dp),
                            options = { options(track) }) { play(recent, index) }
                    }
                }
            }
        }

        // Álbumes que NEXVUE arma solo con lo que escuchas.
        if (albums.isNotEmpty()) {
            item { ShelfHeader("Hecho para ti", "Álbumes con lo que escuchas") }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(albums, key = { "auto:" + it.id }) { album -> AutoAlbumTile(album) { openAlbum(album) } }
                }
            }
        }

        // Mixes: una radio por cada artista que escuchas, sembrada con su canción más reciente.
        val seeds = saved.recent.filter { it.artist.isNotBlank() }.distinctBy { it.artist.lowercase() }.take(8)
        if (seeds.isNotEmpty()) {
            item { ShelfHeader("Mixes para ti", "Hecho con tu música") }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    itemsIndexed(seeds, key = { _, track -> "mix:" + track.url }) { index, seed ->
                        MixTile(seed, index) { radio(seed) }
                    }
                }
            }
        }

        val videos = catalog?.videos.orEmpty()
        if (videos.isNotEmpty() || waiting) {
            item { ShelfHeader("Videos musicales", "Mira y escucha") }
            item {
                ShelfCrossfade(if (videos.isEmpty()) ShelfPhase.LOADING else ShelfPhase.READY) { current ->
                    if (current == ShelfPhase.LOADING) TileRailSkeleton(count = 2)
                    else LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        itemsIndexed(videos, key = { _, track -> "video:" + track.url }) { index, track ->
                            VideoTile(track) { playVideo(videos, index) }
                        }
                    }
                }
            }
        }

        val daily = charts?.daily.orEmpty()
        val top = daily.ifEmpty { catalog?.charts.orEmpty() }
        if (top.isNotEmpty() || waiting) {
            item {
                ShelfHeader(if (daily.isNotEmpty()) "Top del día" else "Éxitos del momento",
                    if (daily.isNotEmpty()) "Lo más visto hoy en $place" else "Lo más escuchado",
                    action = top.takeIf { it.isNotEmpty() }?.let { { "Reproducir todo" to { play(top, 0) } } })
            }
            item {
                ShelfCrossfade(if (top.isEmpty()) ShelfPhase.LOADING else ShelfPhase.READY) { current ->
                    if (current == ShelfPhase.LOADING) TrackListSkeleton(4)
                    else SongGrid(top, ranked = true, play = { play(top, it) }, options = options)
                }
            }
        }

        // Sin repetidos: una clave duplicada en la lista cerraría la app.
        val risingArtists = charts?.artists.orEmpty().distinctBy { it.url }
        if (risingArtists.isNotEmpty()) {
            item { ShelfHeader("Artistas en tendencia", "Los más escuchados hoy en $place") }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(risingArtists, key = { "rising:" + it.url }) { artist ->
                        ChartArtistTile(artist) {
                            openCollection(MusicResult.Collection(artist.name, artist.url, true, artist.artwork), MusicFilter.ARTISTS)
                        }
                    }
                }
            }
        } else {
            item { ShelfHeader("Artistas populares", "Descubre") }
            item {
                CollectionRail(catalog?.artists.orEmpty(), loadingCatalog, true, "Buscar artistas", reload,
                    { discover("pop latino", MusicFilter.ARTISTS) }, { openCollection(it, MusicFilter.ARTISTS) })
            }
        }

        val releases = catalog?.releases.orEmpty()
        if (releases.isNotEmpty() || waiting) {
            item { ShelfHeader("Nuevos lanzamientos", "Recién salidos") }
            item {
                CollectionRail(releases, loadingCatalog, false, "Buscar álbumes", reload,
                    { discover("nuevos lanzamientos", MusicFilter.ALBUMS) }, { openCollection(it, MusicFilter.ALBUMS) })
            }
        }

        item { ShelfHeader("Estaciones", "Música sin parar") }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(homeStations, key = HomeStation::title) { item ->
                    val shape = RoundedCornerShape(14.dp)
                    Column(
                        Modifier.width(156.dp).height(100.dp)
                            .background(Brush.linearGradient(listOf(lerp(item.tone, Color.White, .08f), item.tone, lerp(item.tone, ArtInk, .45f))), shape)
                            .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = .16f), Color.Transparent)), shape)
                            .pressable(shape, enabled = pendingStation == null) { station(item) }.padding(13.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        // Tarjeta de color: texto claro en ambos modos.
                        Box(Modifier.size(30.dp).clip(CircleShape).background(Color.White.copy(alpha = .16f)), contentAlignment = Alignment.Center) {
                            if (pendingStation == item) CircularProgressIndicator(Modifier.size(16.dp), color = ArtPaper, strokeWidth = 2.dp)
                            else Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(18.dp), tint = ArtPaper)
                        }
                        Column {
                            Eyebrow("Estación", ArtPaper.copy(alpha = .72f))
                            Text(item.title, color = ArtPaper, fontWeight = FontWeight.Bold, fontSize = 16.sp, letterSpacing = (-0.3).sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        item { ShelfHeader("Álbumes y sencillos", "De tus artistas del momento") }
        item {
            CollectionRail(catalog?.albums.orEmpty(), loadingCatalog, false, "Buscar álbumes", reload,
                { discover("pop latino", MusicFilter.ALBUMS) }, { openCollection(it, MusicFilter.ALBUMS) })
        }

        item { ShelfHeader("Listas destacadas", "Seleccionadas para ti") }
        item {
            CollectionRail(catalog?.playlists.orEmpty(), loadingCatalog, false, "Explorar listas", reload,
                { discover("éxitos del momento", MusicFilter.PLAYLISTS) }, { openCollection(it, MusicFilter.PLAYLISTS) })
        }

        item { ShelfHeader("Selección Nexvue", "Para cada momento") }
        item { EditorialMixes(discover) }
    }
}

/** Píldora con el país de las tendencias; al tocarla se elige otro. */
@Composable
private fun CountryPill(code: String, onClick: () -> Unit) {
    val shape = CircleShape
    Row(
        Modifier.padding(bottom = 6.dp).glass(shape).pressable(shape, pressedScale = .95f, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(countryFlag(code), fontSize = 15.sp)
        Text(MusicCharts.countryName(code).replaceFirstChar { it.uppercase() }, color = Paper, fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold)
        Text("Cambiar", color = Accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Bandera a partir del código del país; la clasificación mundial lleva un globo. */
private fun countryFlag(code: String): String =
    if (code.length != 2 || code == "ZZ") "🌎"
    else code.uppercase().map { String(Character.toChars(0x1F1E6 + (it - 'A'))) }.joinToString("")

/** Lista de países con tendencias propias; arriba, la detección automática. */
@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CountrySheet(current: String, close: () -> Unit, choose: (String?) -> Unit) {
    val automatic = !MusicCharts.chosenByUser
    val countries = remember {
        listOf("ZZ") + chartCountries.filter { it != "ZZ" }
            .sortedBy { java.text.Normalizer.normalize(MusicCharts.countryName(it), java.text.Normalizer.Form.NFD) }
    }
    ModalBottomSheet(onDismissRequest = close, containerColor = Panel, contentColor = Paper) {
        LazyColumn(Modifier.fillMaxWidth().padding(horizontal = 18.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                Text("País de las tendencias", style = Headline, modifier = Modifier.padding(bottom = 4.dp))
                Text("Elige de dónde quieres ver lo más popular de cada día.", color = Muted, fontSize = 13.sp,
                    modifier = Modifier.padding(bottom = 10.dp))
            }
            item { CountryRow("📍", "Automático", "Según tu SIM o red móvil", automatic) { choose(null) } }
            items(countries, key = { "country:$it" }) { code ->
                CountryRow(countryFlag(code), MusicCharts.countryName(code).replaceFirstChar { it.uppercase() },
                    null, !automatic && code == current) { choose(code) }
            }
        }
    }
}

@Composable
private fun CountryRow(flag: String, name: String, detail: String?, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).pressable(RoundedCornerShape(12.dp), pressedScale = .985f, onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(flag, fontSize = 20.sp)
        Column(Modifier.weight(1f)) {
            Text(name, color = Paper, fontSize = 16.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
            if (detail != null) Text(detail, color = Muted, fontSize = 12.sp)
        }
        if (selected) Icon(Icons.Default.Check, null, Modifier.size(20.dp), tint = Accent)
    }
}

private fun todayLabel(): String =
    java.text.SimpleDateFormat("EEEE d 'de' MMMM", java.util.Locale("es")).format(java.util.Date())

/** Saludo según la hora y cuánto escuchaste esta semana. */
@Composable
private fun Greeting(weekSeconds: Long) {
    val hour = remember { java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) }
    val hello = when (hour) {
        in 5..11 -> "Buenos días"
        in 12..18 -> "Buenas tardes"
        else -> "Buenas noches"
    }
    val minutes = weekSeconds / 60
    val detail = when {
        minutes < 1 -> "Lo más popular de hoy, renovado cada día"
        minutes < 60 -> "Esta semana escuchaste $minutes min de música"
        else -> "Esta semana escuchaste ${minutes / 60} h ${minutes % 60} min de música"
    }
    Column(Modifier.fillMaxWidth().padding(bottom = 2.dp)) {
        Text(hello, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.6).sp, color = Paper)
        Text(detail, color = Muted, fontSize = 13.sp)
    }
}

/** Artista de la clasificación del día con su puesto y si sube o baja. */
@Composable
private fun ChartArtistTile(artist: ChartArtist, open: () -> Unit) {
    Column(
        Modifier.width(118.dp).pressable(RoundedCornerShape(12.dp), pressedScale = .96f, onClick = open),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Artwork(artist.artwork, Modifier.fillMaxWidth().aspectRatio(1f), radius = 80)
        Row(Modifier.padding(top = 7.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("${artist.rank}", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = Paper)
            val (mark, tone) = when (artist.movement) {
                1 -> "▲" to Color(0xFF3DDC97)
                -1 -> "▼" to Color(0xFFFF5C7A)
                else -> "•" to Muted
            }
            Text(mark, color = tone, fontSize = 11.sp)
        }
        Text(artist.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

/** Portada de álbum automático: collage 2×2 con sus primeras canciones. */
@Composable
private fun AutoAlbumCover(album: AutoAlbum, modifier: Modifier) {
    val covers = remember(album) { album.tracks.distinctBy { it.artwork }.take(4) }
    Box(modifier.clip(RoundedCornerShape(10.dp)).background(Panel)) {
        if (covers.size < 4) {
            covers.firstOrNull()?.let { TrackArtwork(it, Modifier.fillMaxSize(), radius = 0) }
        } else Column(Modifier.fillMaxSize()) {
            covers.chunked(2).forEach { pair ->
                Row(Modifier.weight(1f)) {
                    pair.forEach { TrackArtwork(it, Modifier.weight(1f).fillMaxHeight(), radius = 0) }
                }
            }
        }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to Ink.copy(alpha = .88f))))
        Text(album.title, Modifier.align(Alignment.BottomStart).padding(10.dp), color = Paper, fontSize = 16.sp,
            lineHeight = 19.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.3).sp, maxLines = 2,
            overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun AutoAlbumTile(album: AutoAlbum, open: () -> Unit) {
    Column(Modifier.width(156.dp).pressable(RoundedCornerShape(12.dp), pressedScale = .96f, onClick = open)) {
        AutoAlbumCover(album, Modifier.fillMaxWidth().aspectRatio(1f))
        Text(album.subtitle, Modifier.padding(top = 6.dp), color = Muted, fontSize = 13.sp, maxLines = 1,
            overflow = TextOverflow.Ellipsis)
        Text("${album.tracks.size} canciones", color = Faint, fontSize = 12.sp)
    }
}

/** Hoja de un álbum automático: escuchar, mezclar o guardarlo en tu biblioteca. */
@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AutoAlbumSheet(
    album: AutoAlbum,
    close: () -> Unit,
    play: (Int, Boolean) -> Unit,
    save: () -> Unit,
    options: (Track) -> Unit,
) {
    ModalBottomSheet(onDismissRequest = close, containerColor = Panel, contentColor = Paper) {
        LazyColumn(Modifier.fillMaxWidth().padding(horizontal = 18.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    AutoAlbumCover(album, Modifier.size(112.dp))
                    Column(Modifier.weight(1f)) {
                        Eyebrow("Álbum automático")
                        Text(album.title, style = Headline, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text("${album.subtitle} · ${album.tracks.size} canciones", color = Muted, fontSize = 13.sp)
                    }
                }
            }
            item {
                Row(Modifier.padding(vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HomeAction("Reproducir", R.raw.nexvue_play_accent, Modifier.weight(1f)) { play(0, false) }
                    HomeAction("Aleatorio", R.raw.nexvue_wave, Modifier.weight(1f)) { play(0, true) }
                }
                TextButton(onClick = save) { Text("Guardar en Biblioteca", color = Accent) }
            }
            itemsIndexed(album.tracks, key = { _, track -> "album:" + track.url }) { index, track ->
                Row(
                    Modifier.fillMaxWidth().height(60.dp)
                        .pressable(RoundedCornerShape(10.dp), pressedScale = .985f) { play(index, false) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TrackArtwork(track, Modifier.size(48.dp), radius = 6)
                    TrackText(track, Modifier.weight(1f))
                    IconPress("Opciones de la canción", { options(track) }, 38.dp) {
                        FigmaIcon(R.raw.nexvue_more, null, 19.dp, tint = Muted)
                    }
                }
            }
        }
    }
}

private enum class ShelfPhase { LOADING, READY, FAILED }

/** El skeleton se funde con el contenido real en lugar de saltar de golpe. */
@Composable
private fun ShelfCrossfade(phase: ShelfPhase, content: @Composable (ShelfPhase) -> Unit) {
    Crossfade(phase, animationSpec = tween(220, easing = EaseOutStrong), label = "Carga del estante") { content(it) }
}

/** Cabecera de estante: contexto pequeño arriba, título grande y una acción opcional en píldora. */
@Composable
private fun ShelfHeader(title: String, context: String, action: (() -> Pair<String, () -> Unit>)? = null) {
    Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 6.dp), verticalAlignment = Alignment.Bottom) {
        Column(Modifier.weight(1f)) {
            Eyebrow(context)
            Text(title, style = Headline, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        action?.invoke()?.let { (label, onClick) ->
            val shape = CircleShape
            Text(label, color = Paper, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.glass(shape).pressable(shape, pressedScale = .94f, onClick = onClick)
                    .padding(horizontal = 14.dp, vertical = 8.dp))
        }
    }
}

/** Cuadrícula horizontal de cuatro filas; cada columna ocupa casi todo el ancho para insinuar la siguiente. */
@Composable
private fun SongGrid(tracks: List<Track>, ranked: Boolean, play: (Int) -> Unit, options: (Track) -> Unit) {
    val column = (LocalConfiguration.current.screenWidthDp.dp - 76.dp).coerceIn(240.dp, 420.dp)
    LazyHorizontalGrid(
        rows = GridCells.Fixed(4),
        modifier = Modifier.fillMaxWidth().height(244.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        gridItemsIndexed(tracks, key = { _, track -> (if (ranked) "chart:" else "quick:") + track.url }) { index, track ->
            Row(
                Modifier.width(column).height(58.dp)
                    .pressable(RoundedCornerShape(10.dp), pressedScale = .985f) { play(index) }.padding(end = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TrackArtwork(track, Modifier.size(50.dp), radius = 6)
                if (ranked) Text("${index + 1}", Modifier.width(22.dp), color = Paper, fontSize = 17.sp,
                    fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                TrackText(track, Modifier.weight(1f))
                IconPress("Opciones de la canción", { options(track) }, 38.dp) {
                    FigmaIcon(R.raw.nexvue_more, null, 19.dp, tint = Muted)
                }
            }
        }
    }
}

@Composable
private fun ShelfTile(
    track: Track,
    modifier: Modifier,
    options: (() -> Unit)? = null,
    open: () -> Unit,
) {
    Column(modifier.pressable(RoundedCornerShape(10.dp), pressedScale = .96f, onClick = open)) {
        Box {
            TrackArtwork(track, Modifier.fillMaxWidth().aspectRatio(1f), radius = 8)
            if (options != null) Box(
                Modifier.align(Alignment.TopEnd).padding(6.dp).size(30.dp).darkGlass(CircleShape, Ink)
                    .pressable(CircleShape, pressedScale = .88f, onClick = options),
                contentAlignment = Alignment.Center,
            ) { FigmaIcon(R.raw.nexvue_more, "Opciones de la canción", 16.dp) }
        }
        Text(track.shownTitle, Modifier.padding(top = 6.dp), fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.2).sp, minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (track.shownArtist.isNotBlank()) Text(track.shownArtist, color = Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private val mixTones = listOf(
    Color(0xFF7A2E55), Color(0xFF3E4F7A), Color(0xFF2F6A55), Color(0xFF6B3F72),
    Color(0xFF2E6A7A), Color(0xFF2E5F73), Color(0xFF73304A), Color(0xFF4A6A2E),
)

@Composable
private fun MixTile(seed: Track, index: Int, open: () -> Unit) {
    val tone = mixTones[index % mixTones.size]
    val artist = seed.shownArtist
    Column(Modifier.width(156.dp).pressable(RoundedCornerShape(12.dp), pressedScale = .96f, onClick = open)) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(10.dp)).background(tone)) {
            TrackArtwork(seed, Modifier.fillMaxSize().graphicsLayer { alpha = .55f }, radius = 10)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                0f to tone.copy(alpha = .15f), 1f to lerp(tone, ArtInk, .55f).copy(alpha = .95f))))
            Column(Modifier.align(Alignment.BottomStart).padding(11.dp)) {
                Eyebrow("Mix", ArtPaper.copy(alpha = .85f))
                Text(artist, color = ArtPaper, fontSize = 18.sp, lineHeight = 21.sp, fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.4).sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        Text("Mix de $artist", Modifier.padding(top = 6.dp), fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("A partir de ${seed.shownTitle}", color = Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun VideoTile(track: Track, open: () -> Unit) {
    Column(Modifier.width(264.dp).pressable(RoundedCornerShape(12.dp), pressedScale = .97f, onClick = open)) {
        Box {
            Artwork(track.artwork, Modifier.fillMaxWidth().aspectRatio(16f / 9f), radius = 10)
            Box(Modifier.align(Alignment.Center).size(42.dp).darkGlass(CircleShape, Ink), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.PlayArrow, null, Modifier.size(24.dp), tint = Paper)
            }
        }
        Text(track.shownTitle, Modifier.padding(top = 7.dp), fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.2).sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(track.shownArtist, color = Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private data class HomeStation(val title: String, val query: String, val tone: Color)

private val homeStations = listOf(
    HomeStation("Latino actual", "pop latino éxitos playlist", Color(0xFF6A2050)),
    HomeStation("Salsa", "salsa éxitos playlist", Color(0xFF544565)),
    HomeStation("Cumbia peruana", "cumbia peruana éxitos playlist", Color(0xFF305740)),
    HomeStation("Rock en español", "rock en español éxitos playlist", Color(0xFF4A2F5E)),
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
        Row(Modifier.fillMaxWidth().glass(RoundedCornerShape(14.dp), .7f).padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text("No se pudo cargar esta sección.", color = Muted, fontSize = 13.sp,
                modifier = Modifier.weight(1f).padding(start = 8.dp))
            TextButton(onClick = retry) { Text("Reintentar", color = Muted) }
            TextButton(onClick = open) { Text(action) }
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
    val phase = when {
        entries.isNotEmpty() -> ShelfPhase.READY
        loading -> ShelfPhase.LOADING
        else -> ShelfPhase.FAILED
    }
    ShelfCrossfade(phase) { current ->
        when (current) {
            ShelfPhase.LOADING -> TileRailSkeleton(round)
            ShelfPhase.FAILED -> CatalogFallback(false, action, retry, search)
            ShelfPhase.READY -> LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                items(entries.distinctBy { it.url }, key = { it.url }) { item ->
                    DiscoveryTile(item.title, if (round) "Artista" else "", item.artwork, round) { open(item) }
                }
            }
        }
    }
}

@Composable
private fun DiscoveryTile(title: String, subtitle: String, artwork: String?, round: Boolean = false, onClick: () -> Unit) {
    Column(
        Modifier.width(140.dp).pressable(RoundedCornerShape(12.dp), pressedScale = .96f, onClick = onClick),
        horizontalAlignment = if (round) Alignment.CenterHorizontally else Alignment.Start,
    ) {
        Artwork(artwork, Modifier.fillMaxWidth().aspectRatio(1f), radius = if (round) 80 else 10)
        Text(title, Modifier.padding(top = 7.dp), fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.2).sp, lineHeight = 18.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (subtitle.isNotBlank()) Text(subtitle, color = Muted, fontSize = 13.sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun HomeAction(title: String, icon: Int, modifier: Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier.heightIn(min = 54.dp)
            .glass(shape, if (enabled) 1f else .5f, tint = if (enabled) Accent else GlassLight)
            .pressable(shape, enabled = enabled, onClick = onClick).padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FigmaIcon(icon, null, 18.dp, tint = if (enabled) Accent else Faint)
        Text(title, fontWeight = FontWeight.SemiBold, color = if (enabled) Paper else Muted, fontSize = 15.sp,
            letterSpacing = (-0.2).sp)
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
    offline: OfflineState,
    downloadAll: (List<Track>) -> Unit,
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
                model.busy -> item { Column(Modifier.padding(top = 16.dp)) { TrackListSkeleton(6) } }
                model.error != null -> item {
                    Text(model.error.orEmpty(), color = Muted, modifier = Modifier.padding(top = 14.dp))
                    TextButton(onClick = { model.open(collection, kind) }) { Text("Reintentar") }
                    TextButton(onClick = openDownloads) { Text("Abrir descargas") }
                }
                tracks.isEmpty() -> item { Text("No hay pistas disponibles.", color = Muted) }
                else -> {
                    item {
                        DownloadAllButton(tracks, offline, Modifier.padding(top = 10.dp)) { downloadAll(tracks) }
                    }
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
        modifier = Modifier.fillMaxWidth().glass(RoundedCornerShape(14.dp)), singleLine = true,
        placeholder = { Text("Canciones, artistas, álbumes", color = Faint) },
        shape = RoundedCornerShape(14.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
            focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
            cursorColor = Accent,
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
                            "Soul" -> Color(0xFF46263F)
                            else -> Color(0xFF34402D)
                        }
                        val shape = RoundedCornerShape(12.dp)
                        Box(Modifier.weight(1f).height(84.dp)
                            .background(Brush.linearGradient(listOf(lerp(tone, Color.White, .10f), tone)), shape)
                            .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = .14f), Color.Transparent)), shape)
                            .pressable(shape) { model.query = genre; submit(MusicFilter.SONGS) }.padding(13.dp)) {
                            Text(genre, color = ArtPaper, fontSize = 17.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp)
                            Box(Modifier.align(Alignment.BottomEnd)) { FigmaIcon(R.raw.nexvue_wave, null, 26.dp, tint = ArtPaper) }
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
                    Row(Modifier.fillMaxWidth().pressable(RoundedCornerShape(12.dp), pressedScale = .985f) { model.open(artist) }
                        .padding(vertical = 8.dp, horizontal = 2.dp),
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
                    if (model.results.isEmpty()) {
                        if (model.filter == MusicFilter.SONGS || model.filter == MusicFilter.VIDEOS) TrackListSkeleton(7)
                        else Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            TileRailSkeleton(model.filter == MusicFilter.ARTISTS, 2)
                            TileRailSkeleton(model.filter == MusicFilter.ARTISTS, 2)
                        }
                    } else Box(Modifier.fillMaxWidth().padding(14.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(26.dp), color = Muted, strokeWidth = 2.5.dp)
                    }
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
    val shape = RoundedCornerShape(14.dp)
    Box(modifier.aspectRatio(1f).pressable(shape, pressedScale = .965f, onClick = open)) {
        Artwork(image, Modifier.fillMaxSize(), radius = 14)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
            0.40f to Color.Transparent, .75f to Ink.copy(alpha = .55f), 1f to Ink.copy(alpha = .92f)
        )))
        if (options != null) {
            Box(Modifier.align(Alignment.TopEnd).padding(7.dp).size(32.dp)
                .darkGlass(CircleShape, Ink).pressable(CircleShape, pressedScale = .88f, onClick = options),
                contentAlignment = Alignment.Center) { FigmaIcon(R.raw.nexvue_more, "Opciones de la canción", 17.dp) }
        }
        Column(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, letterSpacing = (-0.2).sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = Paper.copy(alpha = .78f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
    downloadAll: (List<Track>) -> Unit,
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
                        if (saved.favorites.isNotEmpty()) DropdownMenuItem(
                            text = { Text("Descargar todos los favoritos") },
                            leadingIcon = { Icon(Icons.Outlined.Download, null) },
                            onClick = { showActions = false; downloadAll(saved.favorites) },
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
                                tint = if (alphabetical) Accent else Paper)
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
                Box(Modifier.animateItem(fadeInSpec = tween(200), placementSpec = tween(260, easing = EaseInOutStrong),
                    fadeOutSpec = tween(150))) {
                    TrackRow(track, { play(favorites, favorites.indexOf(track)) }, { options(track) })
                }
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
        modifier = Modifier.fillMaxWidth().pressable(RoundedCornerShape(10.dp), pressedScale = .985f, onClick = play)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TrackArtwork(track, Modifier.size(46.dp), radius = 8)
        TrackText(track, Modifier.weight(1f))
        if (options != null) IconPress("Opciones de la canción", options, 40.dp) {
            FigmaIcon(R.raw.nexvue_more, null, 20.dp, tint = Muted)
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
            Row(Modifier.padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TrackArtwork(track, Modifier.size(56.dp), radius = 8)
                Column(Modifier.weight(1f)) {
                    Text(track.shownTitle, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.3).sp,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(track.shownArtist, fontSize = 14.sp, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconPress("Cerrar", close, 40.dp) { FigmaIcon(R.raw.nexvue_close, null, 20.dp, tint = Muted) }
            }
            DetailRow(R.raw.nexvue_play_accent, "Reproducir", onClick = play)
            DetailRow(R.raw.nexvue_next, "Reproducir a continuación", onClick = next)
            DetailRow(R.raw.nexvue_queue, "Añadir a la cola", onClick = enqueue)
            DetailRow(R.raw.nexvue_play_accent, "Radio de canción", onClick = radio)
            DetailRow(R.raw.nexvue_heart, if (isFavorite) "Quitar de favoritos" else "Guardar en favoritos",
                onClick = saveFavorite)
            DetailRow(R.raw.nexvue_plus, "Añadir a una lista", onClick = add)
            SheetAction("Compartir enlace", Icons.Outlined.Share, share)
            SheetAction(downloadTitle, Icons.Outlined.Download, download)
        }
    }
}

@Composable
private fun SheetAction(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().pressable(RoundedCornerShape(14.dp), pressedScale = .985f, onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(42.dp).glass(RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(20.dp), tint = Paper)
        }
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun TrackText(track: Track, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(track.shownTitle, fontWeight = FontWeight.Medium, fontSize = 15.sp, letterSpacing = (-0.2).sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (track.artist.isNotBlank()) Text(track.shownArtist, color = Muted,
            style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Carátula de YouTube Music para la canción; null mientras todavía se busca. */
@Composable
internal fun rememberTrackArt(track: Track?): String? {
    // produceState conserva el valor anterior al cambiar de canción: hay que reemplazarlo siempre.
    val art by produceState(track?.let(MusicArtwork::known), track?.url) {
        value = track?.let(MusicArtwork::known)
        if (value == null && track != null) value = MusicArtwork.resolve(track)
    }
    return art
}

/** Carátula cuadrada de YouTube Music (no la miniatura del video), con shimmer mientras se busca. */
@Composable
internal fun TrackArtwork(track: Track, modifier: Modifier, radius: Int = 12) {
    val art = rememberTrackArt(track)
    Artwork(art, modifier, radius, loading = art == null && track.artwork != null)
}

@Composable
internal fun Artwork(url: String?, modifier: Modifier, radius: Int = 12, loading: Boolean = false) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(radius.dp)
    var status by remember(url, loading) {
        mutableStateOf(if (!url.isNullOrBlank() || loading) ArtStatus.LOADING else ArtStatus.EMPTY)
    }
    // Prueba primero la versión en alta resolución; si no existe para ese video, pasa a la siguiente.
    val candidates = remember(url) { artworkCandidates(url) }
    var attempt by remember(url) { mutableIntStateOf(0) }
    val source = candidates.getOrNull(attempt)
    val request = remember(context, source) {
        if (source == null) null else ImageRequest.Builder(context).data(source).crossfade(260).build()
    }
    Box(modifier.clip(shape).background(Panel), contentAlignment = Alignment.Center) {
        when (status) {
            ArtStatus.LOADING -> Box(Modifier.fillMaxSize().shimmer(shape))
            ArtStatus.EMPTY, ArtStatus.FAILED -> Box(
                Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Raised, Panel))),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Default.MusicNote, null, tint = Faint) }
            ArtStatus.READY -> Unit
        }
        if (request != null) AsyncImage(
            request, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop,
            onState = { state ->
                status = when (state) {
                    is AsyncImagePainter.State.Success -> ArtStatus.READY
                    is AsyncImagePainter.State.Error ->
                        if (attempt < candidates.lastIndex) { attempt++; ArtStatus.LOADING } else ArtStatus.FAILED
                    else -> ArtStatus.LOADING
                }
            },
        )
    }
}

private enum class ArtStatus { EMPTY, LOADING, READY, FAILED }

@Composable
private fun Back(action: () -> Unit) {
    IconButton(onClick = action) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver") }
}

internal fun Player.togglePlay() {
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
    var showEqualizer by rememberSaveable { mutableStateOf(false) }
    val equalizer by NexvueEqualizer.state.collectAsStateWithLifecycle()
    var position by remember(player) { mutableStateOf(0L) }
    var duration by remember(player) { mutableStateOf(0L) }
    LaunchedEffect(player, track) {
        while (true) {
            position = player.currentPosition.coerceAtLeast(0L)
            duration = player.duration.coerceAtLeast(0L)
            delay(250)
        }
    }
    if (showControls) {
        ModalBottomSheet(onDismissRequest = { showControls = false }, containerColor = playerSheet(theme), contentColor = Paper) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp).padding(bottom = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TrackArtwork(track, Modifier.size(52.dp), radius = 8)
                    Column(Modifier.weight(1f)) {
                        Text(track.shownTitle, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(track.shownArtist, color = Muted, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Spacer(Modifier.height(10.dp))
                MenuRow(Icons.Outlined.Timer, "Temporizador", if (deadline != null) "Activo · la música se detendrá sola"
                    else "Detener la música más tarde", theme, highlighted = deadline != null) {
                    showControls = false; showTimer = true
                }
                MenuRow(Icons.Outlined.Tune, "Ecualizador", if (equalizer.enabled) "Activado" else "Ajusta graves y agudos",
                    theme, highlighted = equalizer.enabled, rotateIcon = true) {
                    showControls = false; showEqualizer = true
                }
                DetailRow(R.raw.nexvue_plus, "Guardar en una lista") { showControls = false; add() }
                DetailRow(R.raw.nexvue_library, if (downloaded) "Ver descarga" else "Descargar audio",
                    if (downloaded) "Disponible sin conexión" else null) { showControls = false; download() }
                if (!state.offlineOnly) DetailRow(R.raw.nexvue_wave, "Radio de canción", "Pistas relacionadas") {
                    showControls = false; radio()
                }
                PlaybackDetailsCard(state.details, state.offlineOnly, state.speed, player::setPlaybackSpeed)
            }
        }
    }
    if (showTimer) SleepSheet(timer) { showTimer = false }
    if (showEqualizer) EqualizerSheet(theme) { showEqualizer = false }
    var fullVideo by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.video) { if (!state.video) fullVideo = false }
    // Pantalla completa dentro de la propia ventana de la app: gira con ella y ocupa todo el ancho.
    if (fullVideo && state.video && !state.failed) {
        FullScreenVideo(player, track, theme, state.playing, modifier) { fullVideo = false }
        return
    }
    if (showLyrics) {
        FullScreenLyrics(player, track, theme, state.playing, modifier) { showLyrics = false }
        return
    }
    if (showQueue) {
        ModalBottomSheet(onDismissRequest = { showQueue = false }, containerColor = playerSheet(theme), contentColor = Paper) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Cola", Modifier.weight(1f), style = LargeTitle.copy(fontSize = 28.sp, lineHeight = 33.sp))
                    IconPress("Cerrar cola", { showQueue = false }) { FigmaIcon(R.raw.nexvue_close, null, 20.dp) }
                }
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QueueToggle(
                        title = "Aleatorio", active = state.shuffle, theme = theme,
                        description = if (state.shuffle) "Desactivar aleatorio" else "Activar aleatorio",
                        modifier = Modifier.weight(1f),
                        icon = { tint -> Icon(Icons.Outlined.Shuffle, null, Modifier.size(18.dp), tint = tint) },
                    ) { player.shuffleModeEnabled = !state.shuffle }
                    QueueToggle(
                        title = when (state.repeatMode) {
                            Player.REPEAT_MODE_ALL -> "Repetir cola"
                            Player.REPEAT_MODE_ONE -> "Repetir canción"
                            else -> "Repetir"
                        },
                        active = state.repeatMode != Player.REPEAT_MODE_OFF,
                        theme = theme,
                        description = when (state.repeatMode) {
                            Player.REPEAT_MODE_OFF -> "Activar repetición de la cola"
                            Player.REPEAT_MODE_ALL -> "Repetir solo esta canción"
                            else -> "Desactivar repetición"
                        },
                        modifier = Modifier.weight(1f),
                        icon = { tint ->
                            Icon(if (state.repeatMode == Player.REPEAT_MODE_ONE) Icons.Outlined.RepeatOne else Icons.Outlined.Repeat,
                                null, Modifier.size(18.dp), tint = tint)
                        },
                    ) {
                        player.repeatMode = when (state.repeatMode) {
                            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                            else -> Player.REPEAT_MODE_OFF
                        }
                    }
                }
                Eyebrow("En reproducción", modifier = Modifier.padding(top = 16.dp, bottom = 4.dp))
                TrackRow(track, {})
                Eyebrow("A continuación", modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
                val upcoming = state.upcoming
                if (upcoming.isEmpty()) Text(if (state.repeatMode == Player.REPEAT_MODE_OFF && !state.offlineOnly)
                    "Buscando canciones parecidas para seguir sonando…" else "No hay más canciones en la cola.", color = Muted)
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
                            IconPress("Subir en la cola", { player.moveMediaItem(index, index - 1) }, 38.dp,
                                enabled = !state.shuffle && index > state.queueIndex + 1) {
                                FigmaIcon(R.raw.nexvue_up, null, 18.dp, tint = Muted)
                            }
                            IconPress("Bajar en la cola", { player.moveMediaItem(index, index + 1) }, 38.dp,
                                enabled = !state.shuffle && index < state.queue.lastIndex) {
                                FigmaIcon(R.raw.nexvue_down, null, 18.dp, tint = Muted)
                            }
                            IconPress("Quitar de la cola", { player.removeMediaItem(index) }, 38.dp) {
                                FigmaIcon(R.raw.nexvue_close, null, 18.dp, tint = Muted)
                            }
                        }
                    }
                }
            }
        }
    }
    // Arrastrar hacia abajo cierra el reproductor; si no llega al umbral, vuelve con un muelle
    // que conserva la velocidad del dedo.
    var drag by remember { mutableFloatStateOf(0f) }
    val dismissAt = with(LocalDensity.current) { 140.dp.toPx() }
    Box(
        modifier
            .offset { IntOffset(0, drag.roundToInt()) }
            .draggable(
                rememberDraggableState { delta -> drag = (drag + delta).coerceAtLeast(0f) },
                Orientation.Vertical,
                onDragStopped = { velocity ->
                    if (drag > dismissAt || velocity > 2200f) back()
                    else animate(drag, 0f, velocity, spring(dampingRatio = .86f, stiffness = Spring.StiffnessMediumLow)) { value, _ ->
                        drag = value
                    }
                },
            )
            .graphicsLayer { clip = true; shape = RoundedCornerShape(if (drag > 0f) 28.dp else 0.dp) }
            .background(theme.deep),
    ) {
        val art = rememberTrackArt(track)
        PlayerBackdrop(art, theme)
        BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 22.dp)) {
            // Tamaños adaptables: los botones crecen con el ancho, sin pasar de lo cómodo para el pulgar.
            val side = (maxWidth * .15f).coerceIn(52.dp, 66.dp)
            val play = side * 1.45f
            val compact = maxHeight < 700.dp
            val segmentWidth = if (maxWidth < 360.dp) 74.dp else 86.dp
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconPress("Minimizar reproductor", back, 48.dp) { FigmaIcon(R.raw.nexvue_down, null, 26.dp) }
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        if (state.offlineOnly) {
                            Text("Sin conexión · Solo audio", color = ArtPaper, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.liquidGlass(CircleShape, theme.ambient, .2f, theme.glow).padding(horizontal = 14.dp, vertical = 9.dp))
                        } else {
                            LiquidSegmented(
                                options = listOf("Audio", "Video"),
                                selected = if (state.video) 1 else 0,
                                tint = theme.ambient,
                                onSelect = { index -> if ((index == 1) != state.video) player.switchMode(index == 1) },
                                itemWidth = segmentWidth,
                                edge = theme.glow,
                            )
                        }
                    }
                    Box {
                        IconPress("Más controles: temporizador, ecualizador y más", { showControls = true }, 48.dp) {
                            FigmaIcon(R.raw.nexvue_more, null, 24.dp)
                        }
                        // Punto discreto cuando el temporizador o el ecualizador están activos.
                        if (deadline != null || equalizer.enabled) Box(
                            Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 10.dp).size(7.dp)
                                .background(theme.accent, CircleShape),
                        )
                    }
                }
                Box(Modifier.weight(1f).fillMaxWidth().padding(top = 18.dp, bottom = 10.dp), contentAlignment = Alignment.Center) {
                    val frame = RoundedCornerShape(28.dp)
                    if (state.video && !state.failed) {
                        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                            .glowRim(frame, theme.halo(), theme.haze(), intensity = .8f)
                            .clip(frame).background(Color.Black)) {
                            // Una sola superficie de video a la vez: en pantalla completa el video se muestra allí.
                            if (!fullVideo) AndroidView(
                                factory = { context -> PlayerView(context).apply { useController = false } },
                                update = { it.player = player },
                                onReset = null,
                                onRelease = { it.player = null },
                                modifier = Modifier.fillMaxSize(),
                            )
                            FullScreenButton(theme, Modifier.align(Alignment.BottomEnd).padding(10.dp)) { fullVideo = true }
                        }
                    } else {
                        val scale by animateFloatAsState(
                            if (state.playing || state.loading) 1f else .88f,
                            spring(dampingRatio = .74f, stiffness = Spring.StiffnessLow),
                            label = "Portada en pausa",
                        )
                        val lift by animateDpAsState(if (state.playing) 30.dp else 12.dp, tween(420), label = "Sombra de portada")
                    val glowLevel by animateFloatAsState(if (state.playing) 1f else .55f, tween(600), label = "Brillo del borde")
                        // Deslizar la portada: a la izquierda avanza, a la derecha retrocede. Sigue al dedo 1:1.
                        val swipe = remember { Animatable(0f) }
                        val swipeScope = rememberCoroutineScope()
                        val haptics = LocalHapticFeedback.current
                        val density = LocalDensity.current
                        val commitAt = with(density) { 96.dp.toPx() }
                        val travel = with(density) { 380.dp.toPx() }
                        Box(
                            Modifier.widthIn(max = 420.dp).fillMaxWidth().aspectRatio(1f, matchHeightConstraintsFirst = true)
                                .draggable(
                                    rememberDraggableState { delta -> swipeScope.launch { swipe.snapTo(swipe.value + delta) } },
                                    Orientation.Horizontal,
                                    onDragStopped = { velocity ->
                                        val offset = swipe.value
                                        val forward = offset < 0
                                        val canMove = if (forward) player.hasNextMediaItem() else true
                                        if (canMove && (kotlin.math.abs(offset) > commitAt || kotlin.math.abs(velocity) > 1600f && velocity * offset > 0)) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            val side = if (forward) -1f else 1f
                                            swipe.animateTo(side * travel, tween(170, easing = EaseOutStrong), initialVelocity = velocity)
                                            if (forward) player.seekToNextMediaItem()
                                            else if (player.hasPreviousMediaItem()) player.seekToPreviousMediaItem() else player.seekTo(0)
                                            swipe.snapTo(-side * travel * .45f)
                                            swipe.animateTo(0f, spring(dampingRatio = .82f, stiffness = Spring.StiffnessMediumLow))
                                        } else {
                                            swipe.animateTo(0f, spring(dampingRatio = .7f, stiffness = Spring.StiffnessMedium), initialVelocity = velocity)
                                        }
                                    },
                                )
                                .graphicsLayer {
                                    val progress = (kotlin.math.abs(swipe.value) / travel).coerceIn(0f, 1f)
                                    translationX = swipe.value
                                    rotationZ = swipe.value / travel * 4f
                                    alpha = 1f - progress * .55f
                                }
                                .graphicsLayer { scaleX = scale; scaleY = scale }
                                // Aro de luz iridiscente con los colores de la portada; se enciende más al sonar.
                                .glowRim(frame, theme.halo(), theme.haze(), spread = 16.dp, intensity = glowLevel)
                                .shadow(lift, frame, ambientColor = theme.ambient, spotColor = theme.ambient),
                        ) {
                            Artwork(art, Modifier.fillMaxSize(), radius = 28, loading = art == null)
                            // Reflejo de cristal arriba y filo blanco fino sobre la imagen.
                            Box(
                                Modifier.fillMaxSize()
                                    .background(Brush.verticalGradient(
                                        0f to Color.White.copy(alpha = .12f), .2f to Color.Transparent,
                                    ), frame)
                                    .border(.8.dp, Brush.verticalGradient(
                                        0f to Color.White.copy(alpha = .45f), .5f to Color.White.copy(alpha = .06f), 1f to Color.White.copy(alpha = .22f),
                                    ), frame),
                            )
                            if (state.loading) Box(
                                Modifier.align(Alignment.BottomEnd).padding(12.dp).size(36.dp)
                                    .liquidGlass(CircleShape, theme.ambient, .5f, theme.glow),
                                contentAlignment = Alignment.Center,
                            ) { CircularProgressIndicator(Modifier.size(18.dp), color = ArtPaper, strokeWidth = 2.dp) }
                        }
                    }
                }
                // Visualizador discreto: más angosto que la portada, centrado bajo ella.
                if (!state.video) PlayerSpectrum(state.playing, theme,
                    Modifier.align(Alignment.CenterHorizontally).fillMaxWidth(.76f).height(if (compact) 24.dp else 32.dp))
                Row(Modifier.fillMaxWidth().padding(top = if (compact) 8.dp else 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(track.shownTitle, Modifier.basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 1800),
                            fontFamily = DisplayFont, fontSize = 24.sp, lineHeight = 29.sp, letterSpacing = (-0.5).sp,
                            fontWeight = FontWeight.Bold, color = ArtPaper, maxLines = 1)
                        Text(track.shownArtist, color = ArtPaper.copy(alpha = .68f), fontSize = 17.sp, lineHeight = 22.sp,
                            letterSpacing = (-0.2).sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    val marked = saved.favorites.any { it.url == track.url }
                    val pop = remember { Animatable(1f) }
                    var wasMarked by remember(track.url) { mutableStateOf(marked) }
                    LaunchedEffect(marked) {
                        // Solo al marcar: confirma el gesto sin animar cada vez que se abre el reproductor.
                        if (marked && !wasMarked) {
                            pop.snapTo(.7f)
                            pop.animateTo(1f, spring(dampingRatio = .45f, stiffness = Spring.StiffnessMedium))
                        }
                        wasMarked = marked
                    }
                    GlassButton(
                        if (marked) "Quitar de favoritos" else "Guardar en favoritos", favorite, 50.dp,
                        theme.ambient,
                        Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value },
                        shape = RoundedCornerShape(16.dp), active = marked, selected = marked, edge = theme.glow,
                    ) {
                        if (marked) Icon(Icons.Default.Favorite, null, Modifier.size(22.dp), tint = theme.accent)
                        else FigmaIcon(R.raw.nexvue_heart, null, 22.dp)
                    }
                }
                GlassProgressBar(position, duration, track.url, theme, Modifier.padding(top = if (compact) 8.dp else 14.dp)) {
                    player.seekTo(it)
                }
                Row(Modifier.fillMaxWidth().padding(vertical = if (compact) 8.dp else 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    val off = ArtPaper.copy(alpha = .72f)
                    GlassButton(
                        if (state.shuffle) "Desactivar aleatorio" else "Activar aleatorio",
                        { player.shuffleModeEnabled = !state.shuffle }, side,
                        theme.ambient, active = state.shuffle, selected = state.shuffle, edge = theme.glow,
                    ) { Icon(Icons.Outlined.Shuffle, null, Modifier.size(side * .4f), tint = if (state.shuffle) ArtPaper else off) }
                    GlassButton("Anterior", player::seekToPrevious, side, theme.ambient, edge = theme.glow) {
                        FigmaIcon(R.raw.nexvue_prev, null, side * .46f)
                    }
                    GlassButton(if (state.playing) "Pausar" else "Reproducir", player::togglePlay, play, theme.ambient,
                        prominent = true, edge = theme.glow) {
                        PlayPauseGlyph(state.playing, play * .42f)
                    }
                    GlassButton("Siguiente", player::seekToNext, side, theme.ambient, edge = theme.glow) {
                        FigmaIcon(R.raw.nexvue_next, null, side * .46f)
                    }
                    val repeating = state.repeatMode != Player.REPEAT_MODE_OFF
                    GlassButton(
                        when (state.repeatMode) {
                            Player.REPEAT_MODE_OFF -> "Activar repetición de la cola"
                            Player.REPEAT_MODE_ALL -> "Repetir solo esta canción"
                            else -> "Desactivar repetición"
                        },
                        {
                            player.repeatMode = when (state.repeatMode) {
                                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                                else -> Player.REPEAT_MODE_OFF
                            }
                        },
                        side, theme.ambient, active = repeating, selected = repeating, edge = theme.glow,
                    ) {
                        Icon(if (state.repeatMode == Player.REPEAT_MODE_ONE) Icons.Outlined.RepeatOne else Icons.Outlined.Repeat,
                            null, Modifier.size(side * .4f), tint = if (repeating) ArtPaper else off)
                    }
                }
                if (state.failed) {
                    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).liquidGlass(RoundedCornerShape(16.dp), theme.ambient, .3f, theme.glow)
                        .padding(start = 14.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Text(if (state.video) "No se pudo reproducir el video. Prueba Audio."
                            else "No se pudo reproducir esta canción.", color = ArtPaper, fontSize = 13.sp,
                            modifier = Modifier.weight(1f))
                        TextButton(onClick = { player.prepare(); player.play() }) { Text("Reintentar", color = theme.accent) }
                    }
                }
                // Letra y Cola: iconos mínimos, sin etiquetas, en los extremos (lo demás vive en ⋮).
                Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    IconPress("Letra", { showLyrics = true }, 52.dp) {
                        Icon(Icons.Outlined.Lyrics, null, Modifier.size(28.dp), tint = ArtPaper.copy(alpha = .9f))
                    }
                    IconPress("Cola", { showQueue = true }, 52.dp) {
                        FigmaIcon(R.raw.nexvue_queue, null, 28.dp, tint = ArtPaper.copy(alpha = .9f))
                    }
                }
            }
        }
    }
}

/**
 * Visualizador alimentado por el audio real que suena. Solo pide cuadros mientras está en pantalla;
 * en pausa las barras bajan con suavidad y el bucle se detiene para no gastar batería.
 */
@Composable
private fun PlayerSpectrum(playing: Boolean, theme: ArtworkTheme, modifier: Modifier) {
    val levels = remember { FloatArray(SPECTRUM_BANDS) }
    var tick by remember { mutableIntStateOf(0) }
    // Solo analiza el audio con la app a la vista: con la pantalla bloqueada no gasta batería.
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        var watching = false
        fun update() {
            val visible = lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)
            if (visible && !watching) AudioSpectrum.watch() else if (!visible && watching) AudioSpectrum.unwatch()
            watching = visible
        }
        val observer = androidx.lifecycle.LifecycleEventObserver { _, _ -> update() }
        lifecycle.addObserver(observer)
        update()
        onDispose {
            lifecycle.removeObserver(observer)
            if (watching) AudioSpectrum.unwatch()
        }
    }
    LaunchedEffect(playing) {
        while (true) {
            val settled = withFrameNanos {
                val frame = if (playing) AudioSpectrum.frame() else null
                if (frame != null) frame.copyInto(levels)
                else if (!playing) for (i in levels.indices) levels[i] *= .86f
                tick++
                !playing && levels.all { it < .01f }
            }
            if (settled) break
        }
    }
    SpectrumBars({ tick; levels }, theme, modifier)
}

/** Reproducir ⇄ pausa: fundido cruzado breve con un leve cambio de escala, sin girar ni rebotar. */
@Composable
internal fun PlayPauseGlyph(playing: Boolean, size: androidx.compose.ui.unit.Dp) {
    AnimatedContent(
        targetState = playing,
        transitionSpec = {
            (fadeIn(tween(160, easing = EaseOutStrong)) + scaleIn(tween(160, easing = EaseOutStrong), initialScale = .8f))
                .togetherWith(fadeOut(tween(100)) + scaleOut(tween(100), targetScale = .8f))
        },
        contentAlignment = Alignment.Center,
        label = "Reproducir o pausar",
    ) { isPlaying ->
        // Color del texto alrededor: claro en el reproductor, el del modo en el minirreproductor.
        val tint = LocalContentColor.current
        if (isPlaying) FigmaIcon(R.raw.nexvue_pause, null, size * .96f, tint = tint)
        else FigmaIcon(R.raw.nexvue_play_accent, null, size, tint = tint)
    }
}

/**
 * Fondo dinámico del reproductor: base profunda teñida, la portada muy difuminada y tres manchas de
 * luz con los colores extraídos, bajo un velo que asegura el contraste del texto.
 */
@Composable
internal fun PlayerBackdrop(artwork: String?, theme: ArtworkTheme) {
    val context = LocalContext.current
    Box(Modifier.fillMaxSize().background(theme.deep)) {
        if (!artwork.isNullOrBlank()) {
            // Una imagen diminuta ampliada ya se ve suave; en Android 12+ además se difumina de verdad.
            val request = remember(context, artwork) {
                ImageRequest.Builder(context).data(artwork).size(72).crossfade(CHROMA_MILLIS).build()
            }
            AsyncImage(
                request, null,
                Modifier.fillMaxSize().graphicsLayer { scaleX = 1.3f; scaleY = 1.3f; alpha = .30f }
                    .blur(80.dp, BlurredEdgeTreatment.Unbounded),
                contentScale = ContentScale.Crop,
            )
        }
        Canvas(Modifier.fillMaxSize()) {
            fun blob(color: Color, x: Float, y: Float, radius: Float, alpha: Float) = drawCircle(
                Brush.radialGradient(listOf(color.copy(alpha = alpha), Color.Transparent),
                    center = androidx.compose.ui.geometry.Offset(size.width * x, size.height * y), radius = size.maxDimension * radius),
                radius = size.maxDimension * radius,
                center = androidx.compose.ui.geometry.Offset(size.width * x, size.height * y),
            )
            // Solo tintes seguros: un naranja o dorado atenuado sobre negro se vería marrón.
            blob(theme.ambient, -.05f, .30f, .45f, .36f)
            blob(theme.ambientSecond, 1.05f, .20f, .40f, .30f)
            blob(theme.ambientSecond, 1.0f, .74f, .42f, .26f)
            blob(theme.ambient, .02f, .94f, .42f, .26f)
        }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
            0f to Color.Black.copy(alpha = .30f),
            .5f to Color.Black.copy(alpha = .40f),
            1f to Color.Black.copy(alpha = .62f),
        )))
    }
}

/** Fila del menú ⋮ con icono vectorial; [highlighted] marca una función encendida con la luz de la portada. */
@Composable
private fun MenuRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    detail: String,
    theme: ArtworkTheme,
    highlighted: Boolean = false,
    rotateIcon: Boolean = false,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier.fillMaxWidth().pressable(RoundedCornerShape(14.dp), pressedScale = .985f, onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(42.dp).liquidGlass(shape, theme.ambient, if (highlighted) .8f else .2f, theme.glow),
            contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(21.dp).then(if (rotateIcon) Modifier.rotate(90f) else Modifier),
                tint = if (highlighted) theme.accent else Paper)
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = Paper, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(detail, color = if (highlighted) theme.accent else Muted, fontSize = 13.sp, maxLines = 1,
                overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun QueueToggle(
    title: String,
    active: Boolean,
    theme: ArtworkTheme,
    description: String,
    modifier: Modifier,
    icon: @Composable (Color) -> Unit,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    val tint = if (active) Paper else Paper.copy(alpha = .8f)
    Row(
        modifier.height(42.dp)
            .liquidGlass(shape, theme.ambient, if (active) .85f else .2f, theme.glow)
            .pressable(shape, pressedScale = .95f, onClick = onClick)
            .semantics { contentDescription = description; selected = active },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon(tint)
        Text(title, color = tint, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 7.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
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
            OutlinedTextField(name, { name = it.take(80) }, modifier = Modifier.fillMaxWidth(),
                label = { Text("Nueva lista") }, singleLine = true, shape = RoundedCornerShape(14.dp))
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Cancelar") }
                Button(onClick = { add(name) }, enabled = name.isNotBlank()) { Text("Guardar") }
            }
        }
    }
}
