package com.silva.nexvue.playback

import android.content.Intent
import android.os.Build
import android.view.KeyEvent
import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.Util
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService.LibraryParams
import androidx.media3.session.MediaLibraryService.MediaLibrarySession
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionError
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import com.google.common.util.concurrent.SettableFuture
import com.silva.nexvue.NexvueApplication
import com.silva.nexvue.data.MusicCatalog
import com.silva.nexvue.data.MusicFilter
import com.silva.nexvue.data.MusicResult
import com.silva.nexvue.data.Track
import com.silva.nexvue.data.loadHomeCatalog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/**
 * Catálogo que ven Android Auto y otros navegadores de medios: carpetas con la biblioteca local,
 * descargas y éxitos del catálogo, más búsqueda por voz. Las canciones elegidas en una carpeta
 * se reproducen con el resto de esa carpeta en cola.
 */
@OptIn(UnstableApi::class)
internal class CarLibrary(
    private val app: NexvueApplication,
    private val scope: CoroutineScope,
    private val saved: () -> SavedQueue?,
) : MediaLibrarySession.Callback {
    private val searches = ConcurrentHashMap<String, List<Track>>()
    @Volatile private var hits: List<Track> = emptyList()

    /**
     * Reanudación de Android: los controles del sistema o el Bluetooth del auto piden continuar aunque
     * la app no esté abierta. Se entrega la última cola en el punto donde quedó.
     */
    /**
     * Botones de auriculares Bluetooth, del reloj o del auto: se aplican directamente al reproductor,
     * aunque esté cargando o recuperándose de un error (Media3 los ignoraba en esos estados).
     * Sin cola cargada se deja a Media3, que pide reanudar la última cola.
     */
    override fun onMediaButtonEvent(
        session: MediaSession,
        controllerInfo: MediaSession.ControllerInfo,
        intent: Intent,
    ): Boolean {
        val event = if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
        } else {
            @Suppress("DEPRECATION") intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT)
        } ?: return false
        val key = mediaKeyFor(event.keyCode) ?: return false
        val player = session.player
        if (player.mediaItemCount == 0) return false
        // Se actúa una vez por pulsación, al bajar el botón; la subida también se da por atendida.
        if (event.action != KeyEvent.ACTION_DOWN) return true
        if (event.repeatCount > 0 && key != MediaKey.FORWARD && key != MediaKey.REWIND) return true
        when (key) {
            MediaKey.PLAY -> resume(player)
            MediaKey.PAUSE -> player.pause()
            MediaKey.TOGGLE -> if (player.playWhenReady && player.playbackState != Player.STATE_IDLE &&
                player.playbackState != Player.STATE_ENDED) player.pause() else resume(player)
            MediaKey.NEXT -> { player.seekToNext(); player.play() }
            MediaKey.PREVIOUS -> { player.seekToPrevious(); player.play() }
            MediaKey.STOP -> player.pause()
            MediaKey.FORWARD -> player.seekForward()
            MediaKey.REWIND -> player.seekBack()
        }
        return true
    }

    /** Reproduce; si la canción quedó en error o detenida, la vuelve a preparar. */
    private fun resume(player: Player) {
        if (player.playbackState == Player.STATE_IDLE || player.playbackState == Player.STATE_ENDED) {
            Util.handlePlayButtonAction(player)
        } else player.play()
    }

    override fun onPlaybackResumption(
        mediaSession: MediaSession,
        controller: MediaSession.ControllerInfo,
    ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
        val queue = saved() ?: return Futures.immediateFailedFuture(UnsupportedOperationException("Nada que reanudar"))
        return Futures.immediateFuture(
            MediaSession.MediaItemsWithStartPosition(queue.mediaItems(), queue.index, queue.positionMs))
    }

    override fun onGetLibraryRoot(
        session: MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        params: LibraryParams?,
    ): ListenableFuture<LibraryResult<MediaItem>> =
        Futures.immediateFuture(LibraryResult.ofItem(folder(ROOT, "Nexvue"), params))

    override fun onGetItem(
        session: MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        mediaId: String,
    ): ListenableFuture<LibraryResult<MediaItem>> {
        val item = when (mediaId) {
            ROOT -> folder(ROOT, "Nexvue")
            else -> folders().firstOrNull { it.mediaId == mediaId }
                ?: restore(MediaItem.Builder().setMediaId(mediaId).build())
        }
        return Futures.immediateFuture(
            if (item != null) LibraryResult.ofItem(item, null) else LibraryResult.ofError(SessionError.ERROR_BAD_VALUE))
    }

    override fun onGetChildren(
        session: MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        parentId: String,
        page: Int,
        pageSize: Int,
        params: LibraryParams?,
    ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
        if (parentId == HITS && hits.isEmpty()) {
            // Los éxitos llegan de la red: la carpeta responde cuando termina la consulta.
            val result = SettableFuture.create<LibraryResult<ImmutableList<MediaItem>>>()
            scope.launch {
                hits = try {
                    loadHomeCatalog().songs
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    emptyList()
                }
                result.set(LibraryResult.ofItemList(paged(children(parentId), page, pageSize), params))
            }
            return result
        }
        val items = children(parentId) ?: return Futures.immediateFuture(LibraryResult.ofError(SessionError.ERROR_BAD_VALUE))
        return Futures.immediateFuture(LibraryResult.ofItemList(paged(items, page, pageSize), params))
    }

    override fun onSearch(
        session: MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        query: String,
        params: LibraryParams?,
    ): ListenableFuture<LibraryResult<Void>> {
        scope.launch {
            val found = searchSongs(query)
            searches[query] = found
            session.notifySearchResultChanged(browser, query, found.size, params)
        }
        return Futures.immediateFuture(LibraryResult.ofVoid())
    }

    override fun onGetSearchResult(
        session: MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        query: String,
        page: Int,
        pageSize: Int,
        params: LibraryParams?,
    ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
        val items = searches[query].orEmpty().map { it.mediaItem(from = SEARCH_PREFIX + query) }
        return Futures.immediateFuture(LibraryResult.ofItemList(paged(items, page, pageSize), params))
    }

    override fun onAddMediaItems(
        mediaSession: MediaSession,
        controller: MediaSession.ControllerInfo,
        mediaItems: MutableList<MediaItem>,
    ): ListenableFuture<MutableList<MediaItem>> {
        // «Reproduce … en Nexvue»: el asistente envía solo la consulta de voz.
        val voice = mediaItems.singleOrNull()?.takeIf { it.mediaId.isEmpty() }?.requestMetadata?.searchQuery
        if (!voice.isNullOrBlank()) {
            val result = SettableFuture.create<MutableList<MediaItem>>()
            scope.launch { result.set(searchSongs(voice).map { it.mediaItem() }.toMutableList()) }
            return result
        }
        return Futures.immediateFuture(mediaItems.mapNotNull(::restore).toMutableList())
    }

    override fun onSetMediaItems(
        mediaSession: MediaSession,
        controller: MediaSession.ControllerInfo,
        mediaItems: MutableList<MediaItem>,
        startIndex: Int,
        startPositionMs: Long,
    ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
        val chosen = mediaItems.singleOrNull()
        val source = chosen?.sourceFolder()
        val siblings = source?.let(::folderTracks)
        val picked = chosen?.track()
        if (siblings != null && picked != null) {
            val index = siblings.indexOfFirst { it.url == picked.url }
            if (index >= 0) {
                val offline = source == DOWNLOADS
                return Futures.immediateFuture(MediaSession.MediaItemsWithStartPosition(
                    siblings.map { it.mediaItem(offlineOnly = offline) }, index, startPositionMs))
            }
        }
        return Futures.transform(onAddMediaItems(mediaSession, controller, mediaItems), { items ->
            val index = if (items.isEmpty() || startIndex == C.INDEX_UNSET) C.INDEX_UNSET
                else startIndex.coerceIn(0, items.lastIndex)
            MediaSession.MediaItemsWithStartPosition(items, index, startPositionMs)
        }, MoreExecutors.directExecutor())
    }

    private fun folders() = listOf(
        folder(FAVORITES, "Favoritos"),
        folder(RECENT, "Escuchado recientemente"),
        folder(DOWNLOADS, "Descargas"),
        folder(PLAYLISTS, "Tus listas"),
        folder(HITS, "Éxitos del momento"),
    )

    private fun children(parentId: String): List<MediaItem>? {
        if (parentId == ROOT) return folders()
        if (parentId == PLAYLISTS) {
            return app.library.state.value.playlists.filter { it.tracks.isNotEmpty() }
                .sortedByDescending { it.pinned }
                .map { folder(PLAYLIST_PREFIX + it.name, it.name, "${it.tracks.size} canciones") }
        }
        val tracks = folderTracks(parentId) ?: return null
        val offline = parentId == DOWNLOADS
        return tracks.map { it.mediaItem(offlineOnly = offline, from = parentId) }
    }

    private fun folderTracks(id: String): List<Track>? {
        val library = app.library.state.value
        return when {
            id == FAVORITES -> library.favorites
            id == RECENT -> library.recent
            id == DOWNLOADS -> app.offline.state.value.ready.map { it.track }
            id == HITS -> hits
            id.startsWith(PLAYLIST_PREFIX) -> library.playlists.firstOrNull { it.name == id.removePrefix(PLAYLIST_PREFIX) }?.tracks
            id.startsWith(SEARCH_PREFIX) -> searches[id.removePrefix(SEARCH_PREFIX)]
            else -> null
        }
    }

    /** Auto envía a veces solo el identificador: se recuperan título, artista y portada. */
    private fun restore(item: MediaItem): MediaItem? {
        val track = item.track() ?: return null
        val known = if (item.mediaMetadata.title != null) track else knownTrack(track.url) ?: track
        return known.mediaItem(item.isVideo(), item.isOffline())
    }

    private fun knownTrack(url: String): Track? {
        val library = app.library.state.value
        return (library.favorites + library.recent + library.playlists.flatMap { it.tracks } + hits +
            searches.values.flatten() + app.offline.state.value.ready.map { it.track })
            .firstOrNull { it.url == url }
    }

    private suspend fun searchSongs(query: String): List<Track> = try {
        MusicCatalog.search(query, MusicFilter.SONGS).items
            .filterIsInstance<MusicResult.Song>().map { it.track }.distinctBy(Track::url).take(25)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        emptyList()
    }

    private fun folder(id: String, title: String, subtitle: String? = null): MediaItem =
        MediaItem.Builder().setMediaId(id).setMediaMetadata(
            MediaMetadata.Builder().setTitle(title).setSubtitle(subtitle)
                .setIsBrowsable(true).setIsPlayable(false)
                .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED)
                .build(),
        ).build()

    private fun paged(items: List<MediaItem>?, page: Int, pageSize: Int): ImmutableList<MediaItem> {
        val all = items.orEmpty()
        if (pageSize <= 0 || pageSize == Int.MAX_VALUE) return ImmutableList.copyOf(all)
        val from = page.toLong() * pageSize
        if (from >= all.size) return ImmutableList.of()
        return ImmutableList.copyOf(all.subList(from.toInt(), minOf(all.size, from.toInt() + pageSize)))
    }

    private companion object {
        const val ROOT = "root"
        const val FAVORITES = "favorites"
        const val RECENT = "recent"
        const val DOWNLOADS = "downloads"
        const val PLAYLISTS = "playlists"
        const val HITS = "hits"
        const val PLAYLIST_PREFIX = "playlist:"
        const val SEARCH_PREFIX = "search:"
    }
}
