package com.silva.nexvue.playback

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.util.LruCache
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.TeeAudioProcessor
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaLibraryService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import com.silva.nexvue.MainActivity
import com.silva.nexvue.NexvueApplication
import com.silva.nexvue.data.MusicCatalog
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.StreamInfo
import java.io.IOException

@OptIn(UnstableApi::class)
class PlaybackService : MediaLibraryService() {
    private lateinit var player: ExoPlayer
    private var session: MediaLibrarySession? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val sleepTimer get() = (application as NexvueApplication).sleepTimer
    private val streams = LruCache<String, Pair<Long, StreamInfo>>(16)
    private val memory by lazy { PlaybackMemory(this) }
    private var autosave: Job? = null
    /** Segundos escuchados de la canción actual; a los 30 s cuenta como reproducción en tus estadísticas. */
    private var heard = 0
    private var filling: Job? = null
    private var lastSeed: String? = null
    private var lastFailure = 0L
    /** Recuperación tras errores: reintentos de la canción actual y canciones saltadas seguidas. */
    private var retries = 0
    private var skippedInRow = 0
    private var recovery: Job? = null
    private var stallWatch: Job? = null
    private var waitingForNetwork = false
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    override fun onCreate() {
        super.onCreate()
        val http = DefaultHttpDataSource.Factory()
        val source = ResolvingDataSource.Factory(DefaultDataSource.Factory(this, ChunkedDataSource.Factory(http))) { spec ->
            if (spec.uri.scheme == "nexvue") resolveRequest(spec) else spec
        }
        // El audio pasa por una copia que alimenta el visualizador (no se modifica lo que suena).
        val renderers = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean,
            ): AudioSink = DefaultAudioSink.Builder(context)
                .setAudioProcessors(arrayOf<AudioProcessor>(TeeAudioProcessor(AudioSpectrum)))
                .setEnableFloatOutput(enableFloatOutput)
                .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                .build()
        }
        player = ExoPlayer.Builder(this, renderers)
            .setMediaSourceFactory(NexvueMediaSourceFactory(
                ProgressiveMediaSource.Factory(source).setLoadErrorHandlingPolicy(StreamErrorPolicy()),
            ))
            .setAudioAttributes(AudioAttributes.DEFAULT, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
        sleepTimer.attach { player.pause() }
        NexvueEqualizer.init(this)
        NexvueEqualizer.attach(player.audioSessionId)
        player.addListener(object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                // Cola nueva elegida por la persona: puede volver a continuarse aunque empiece por la misma canción.
                if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED) lastSeed = null
                heard = 0
                retries = 0
                player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, mediaItem?.isVideo() != true).build()
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) {
                    recordCurrentTrack()
                    // Suena de verdad: los fallos anteriores quedan atrás.
                    retries = 0
                    skippedInRow = 0
                    waitingForNetwork = false
                }
                // Mientras suena, guarda el segundo cada 10 s; al pausar, en el acto.
                autosave?.cancel()
                autosave = if (isPlaying) scope.launch {
                    while (isActive) {
                        delay(10_000)
                        memory.save(player)
                        countListening(10)
                        prefetchNext()
                    }
                } else null
            }

            override fun onEvents(player: Player, events: Player.Events) {
                sleepTimer.check()
                if (events.containsAny(Player.EVENT_TIMELINE_CHANGED, Player.EVENT_MEDIA_ITEM_TRANSITION,
                        Player.EVENT_IS_PLAYING_CHANGED, Player.EVENT_POSITION_DISCONTINUITY,
                        Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED, Player.EVENT_REPEAT_MODE_CHANGED)) {
                    memory.save(player)
                }
                if (player.isPlaying && events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)) {
                    recordCurrentTrack()
                }
                if (events.containsAny(Player.EVENT_TIMELINE_CHANGED, Player.EVENT_MEDIA_ITEM_TRANSITION,
                        Player.EVENT_PLAYBACK_STATE_CHANGED, Player.EVENT_REPEAT_MODE_CHANGED,
                        Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED)) {
                    extendQueueIfNeeded()
                }
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                NexvueEqualizer.attach(audioSessionId)
            }

            override fun onPlaybackStateChanged(playbackState: Int) = watchStall()

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                stallWatch?.cancel()
                // La dirección pudo caducar: el próximo intento la vuelve a pedir a YouTube.
                player.currentMediaItem?.track()?.let { streams.remove(it.url) }
                recover()
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                watchStall()
                // Si la persona pausa, no se insiste.
                if (!playWhenReady) {
                    recovery?.cancel()
                    waitingForNetwork = false
                }
            }
        })
        val openApp = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        // MediaLibrarySession expone el catálogo a Android Auto, al asistente y a otros navegadores de medios.
        // Si Android cerró el servicio (p. ej. en pausa con la pantalla bloqueada), recupera la cola.
        memory.load()?.let { saved ->
            player.setMediaItems(saved.mediaItems(), saved.index, saved.positionMs)
            player.shuffleModeEnabled = saved.shuffle
            player.repeatMode = saved.repeat
        }
        watchNetwork()
        session = MediaLibrarySession.Builder(this, player, CarLibrary(application as NexvueApplication, scope, memory::load))
            .setSessionActivity(openApp)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? = session

    override fun onDestroy() {
        networkCallback?.let { callback ->
            runCatching { getSystemService(ConnectivityManager::class.java)?.unregisterNetworkCallback(callback) }
        }
        networkCallback = null
        memory.save(player)
        scope.cancel()
        sleepTimer.detach()
        NexvueEqualizer.release()
        session?.release()
        session = null
        player.release()
        super.onDestroy()
    }

    /**
     * Cola infinita: cuando quedan pocas canciones por delante, añade canciones parecidas a la que suena,
     * priorizando los artistas que escuchas y sin repetir lo reciente. Si la cola ya terminó, sigue sola.
     * No actúa con repetición activa ni con colas solo sin conexión.
     */
    private fun extendQueueIfNeeded() {
        if (filling?.isActive == true || player.repeatMode != Player.REPEAT_MODE_OFF) return
        val current = player.currentMediaItem ?: return
        if (current.isOffline()) return
        val seed = current.track() ?: return
        if (player.upcomingIndices().size > ENDLESS_THRESHOLD || seed.url == lastSeed) return
        if (SystemClock.elapsedRealtime() - lastFailure < 30_000) return
        lastSeed = seed.url
        val video = current.isVideo()
        filling = scope.launch {
            val library = (application as NexvueApplication).library.state.value
            // Si la canción actual es la que falla, YouTube tampoco dará sus parecidas: se usa otra reciente.
            val related = runCatching { MusicCatalog.radio(seed) }.getOrNull()?.takeIf { it.isNotEmpty() }
                ?: library.recent.firstOrNull { it.url != seed.url }
                    ?.let { other -> runCatching { MusicCatalog.radio(other) }.getOrNull() }
            val queued = (0 until player.mediaItemCount).mapNotNull { player.getMediaItemAt(it).track() }
            val next = pickContinuation(related.orEmpty(), queued, library.recent, library.favorites)
            if (next.isEmpty()) {
                // Sin conexión o sin resultados: se reintenta más tarde con la misma canción. Si la cola ya
                // terminó no llegarán más eventos que lo pidan, así que se programa aquí.
                lastSeed = null
                lastFailure = SystemClock.elapsedRealtime()
                // En el ámbito del servicio, no dentro de esta búsqueda: si no, la seguiría dando por activa.
                scope.launch {
                    delay(31_000)
                    extendQueueIfNeeded()
                }
                return@launch
            }
            // Terminó la cola, o la última canción falló: se sigue con lo añadido.
            val ended = player.playbackState == Player.STATE_ENDED ||
                (player.playerError != null && player.playWhenReady && !player.hasNextMediaItem())
            val first = player.mediaItemCount
            player.addMediaItems(next.map { it.mediaItem(video = video) })
            if (ended) {
                player.seekTo(first, 0L)
                player.prepare()
                player.play()
            }
        }
    }

    private fun online(): Boolean {
        val connectivity = getSystemService(ConnectivityManager::class.java) ?: return true
        val network = connectivity.activeNetwork ?: return false
        return connectivity.getNetworkCapabilities(network)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    }

    /** Cuando vuelve la conexión, reanuda la canción que se quedó esperando. */
    private fun watchNetwork() {
        val connectivity = getSystemService(ConnectivityManager::class.java) ?: return
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                scope.launch {
                    if (!waitingForNetwork || !player.playWhenReady) return@launch
                    waitingForNetwork = false
                    retries = 0
                    delay(1_000)
                    if (player.playerError != null || player.playbackState == Player.STATE_IDLE) player.prepare()
                    player.play()
                }
            }
        }
        networkCallback = runCatching { connectivity.registerDefaultNetworkCallback(callback); callback }.getOrNull()
    }

    /**
     * Tras un error, la música sigue sola (ver [recoveryFor]): reintenta la canción, cambia un video a audio,
     * salta a la siguiente o pide más canciones. Así una canción que YouTube no entrega no deja todo detenido.
     */
    private var prefetched: String? = null

    /**
     * Deja resuelta la dirección de la siguiente canción poco antes de que termine la actual:
     * así empieza al instante, también cuando se salta una que falla.
     */
    private fun prefetchNext() {
        val duration = player.duration
        if (duration == C.TIME_UNSET || duration - player.currentPosition > PREFETCH_BEFORE_END_MS) return
        val next = player.nextMediaItemIndex.takeIf { it != C.INDEX_UNSET }?.let(player::getMediaItemAt) ?: return
        val url = next.track()?.url ?: return
        if (url == prefetched || !online()) return
        if (!next.isVideo() && (application as NexvueApplication).offline.localAudio(url) != null) return
        prefetched = url
        scope.launch(Dispatchers.IO) { runCatching { streamInfo(url) } }
    }

    /**
     * Una canción que se queda cargando sin sonar (sin dar error) también cuenta como intento fallido:
     * a los pocos segundos sin avanzar se detiene y se sigue como tras un error.
     */
    private fun watchStall() {
        stallWatch?.cancel()
        if (player.playbackState != Player.STATE_BUFFERING || !player.playWhenReady) return
        val item = player.currentMediaItem ?: return
        val position = player.currentPosition
        stallWatch = scope.launch {
            delay(stallTimeout(position))
            val stuck = player.playbackState == Player.STATE_BUFFERING && player.playWhenReady &&
                player.currentMediaItem == item && player.currentPosition <= position + 500
            if (!stuck || !online()) return@launch
            item.track()?.let { streams.remove(it.url) }
            player.stop()
            recover()
        }
    }

    private fun recover() {
        recovery?.cancel()
        if (!player.playWhenReady) return
        val item = player.currentMediaItem ?: return
        val step = recoveryFor(online(), item.isOffline(), retries, skippedInRow, item.isVideo(), player.hasNextMediaItem())
        recovery = scope.launch {
            when (step) {
                Recovery.WAIT_FOR_NETWORK -> waitingForNetwork = true
                Recovery.RETRY -> {
                    retries++
                    delay(retryDelay(retries))
                    player.prepare()
                    player.play()
                }
                Recovery.AUDIO_ONLY -> {
                    val track = item.track() ?: return@launch
                    val index = player.currentMediaItemIndex
                    val position = player.currentPosition.coerceAtLeast(0L)
                    player.replaceMediaItem(index, track.mediaItem(video = false))
                    // Cuenta como el segundo intento (después del cambio, que reinicia el contador):
                    // si el audio tampoco carga, se pasa a la siguiente.
                    retries = RETRIES_PER_TRACK
                    player.seekTo(index, position)
                    player.prepare()
                    player.play()
                }
                Recovery.SKIP -> {
                    retries = 0
                    skippedInRow++
                    player.seekToNextMediaItem()
                    player.prepare()
                    player.play()
                }
                Recovery.EXTEND -> {
                    retries = 0
                    skippedInRow++
                    lastSeed = null
                    lastFailure = 0L
                    extendQueueIfNeeded()
                }
                Recovery.GIVE_UP -> Unit
            }
        }
    }

    /**
     * Más paciencia con la red (cortes breves al bloquear la pantalla o cambiar de Wi-Fi a datos) y, si
     * googlevideo rechaza la dirección (caducada), se pide una nueva a YouTube antes de reintentar.
     */
    // Pocos reintentos internos por intento: la canción falla rápido y la app decide (otro intento o la siguiente).
    private inner class StreamErrorPolicy : DefaultLoadErrorHandlingPolicy(1) {
        override fun getRetryDelayMsFor(info: LoadErrorHandlingPolicy.LoadErrorInfo): Long {
            val code = (info.exception as? HttpDataSource.InvalidResponseCodeException)?.responseCode
            if (code == 403 || code == 410) {
                val url = playbackUrl(info.loadEventInfo.dataSpec.uri)
                if (url != null) streams.remove(url)
            }
            return super.getRetryDelayMsFor(info)
        }
    }

    private fun countListening(seconds: Int) {
        val stats = (application as NexvueApplication).stats
        stats.listened(seconds.toLong())
        val before = heard
        heard += seconds
        if (before < 30 && heard >= 30) player.currentMediaItem?.track()?.let { stats.play(it) }
    }

    private fun recordCurrentTrack() {
        player.currentMediaItem?.track()?.let { (application as NexvueApplication).library.record(it) }
    }

    private val lookups = java.util.concurrent.ConcurrentHashMap<String, Any>()

    // En modo Video, las mitades de audio y video piden la misma pista a la vez: una sola consulta basta.
    private fun streamInfo(url: String): StreamInfo = synchronized(lookups.getOrPut(url) { Any() }) {
        try {
            cachedStreamInfo(url)
        } finally {
            if (lookups.size > 32) lookups.clear()
        }
    }

    private fun cachedStreamInfo(url: String): StreamInfo {
        val now = SystemClock.elapsedRealtime()
        streams.get(url)?.let { (resolved, info) ->
            if (now - resolved < 5 * 60_000L) return info
        }
        return try {
            StreamInfo.getInfo(ServiceList.YouTube, url).also { streams.put(url, now to it) }
        } catch (error: Exception) {
            throw IOException("YouTube no entregó esta canción.", error)
        }
    }

    private fun resolveRequest(spec: DataSpec): DataSpec {
        val url = playbackUrl(spec.uri) ?: throw IOException("Falta la dirección de la canción.")
        val part = streamPart(spec.uri)
        val videoMode = videoRequested(spec.uri) && part != PART_AUDIO
        if (!videoMode) {
            val local = (application as NexvueApplication).offline.localAudio(url)
            if (local != null) return spec.withUri(Uri.fromFile(local))
            if (offlineRequested(spec.uri)) throw IOException("La descarga ya no está disponible.")
        }
        val info = streamInfo(url)
        val muxed = info.videoStreams.filter { it.isUrl && it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP }
            .maxByOrNull { it.height }
        val audio = MusicStreams.audio(info).firstOrNull()
        val stream = when {
            // YouTube entrega el video sin audio; el audio llega por la otra mitad de MergingMediaSource.
            part == PART_VIDEO -> MusicStreams.videoOnly(info) ?: muxed
            videoMode -> muxed ?: MusicStreams.videoOnly(info)
            else -> audio ?: muxed
        }
        val address = stream?.content ?: throw IOException(
            if (videoMode) "Este video no tiene un formato reproducible." else "No hay un formato reproducible disponible.")
        return spec.buildUpon()
            .setUri(Uri.parse(address))
            .setHttpRequestHeaders(spec.httpRequestHeaders + MusicStreams.headers(address))
            .setHttpMethod(DataSpec.HTTP_METHOD_POST)
            .setHttpBody(MusicStreams.postBody)
            .build()
    }
}
