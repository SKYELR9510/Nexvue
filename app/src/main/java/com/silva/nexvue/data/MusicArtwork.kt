package com.silva.nexvue.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap

/** Carátula cuadrada de YouTube Music (álbum) o archivo local; no una miniatura de video de YouTube. */
internal fun isMusicArtwork(url: String?): Boolean = url != null &&
    ("googleusercontent.com" in url || "ggpht.com" in url || url.startsWith("file:"))

internal fun videoId(url: String): String? =
    Regex("""(?:[?&]v=|youtu\.be/|/shorts/)([A-Za-z0-9_-]{11})""").find(url)?.groupValues?.get(1)

/**
 * Elige, entre los resultados de canciones de YouTube Music, la que es la misma canción que [track]:
 * el mismo video, o el mismo título con al menos un artista en común. Devuelve su carátula o null.
 */
internal fun pickMusicArtwork(track: Track, results: List<Track>): String? {
    val songs = results.filter { isMusicArtwork(it.artwork) }
    val id = videoId(track.url)
    songs.firstOrNull { id != null && videoId(it.url) == id }?.let { return it.artwork }
    val title = fold(track.shownTitle)
    val artists = artistNames(track.artist)
    return songs.firstOrNull { song ->
        val other = fold(song.shownTitle)
        val sameTitle = other == title || (other.length >= 3 && title.length >= 3 && (other in title || title in other))
        val names = artistNames(song.artist)
        sameTitle && (artists.isEmpty() || names.any { name -> artists.any { it in name || name in it } })
    }?.artwork
}

/** Busca en YouTube Music la carátula de cada canción y la recuerda entre sesiones. */
internal object MusicArtwork {
    private const val NONE = ""
    private val memory = ConcurrentHashMap<String, String>()
    private val pending = ConcurrentHashMap<String, Deferred<String?>>()
    private val gate = Semaphore(4)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile private var store: SharedPreferences? = null

    fun init(context: Context) {
        store = context.getSharedPreferences("music_artwork", Context.MODE_PRIVATE)
    }

    /** La carátula ya conocida, sin red; null si todavía no se ha buscado. */
    fun known(track: Track): String? {
        if (isMusicArtwork(track.artwork)) return artworkCandidates(track.artwork).first()
        val saved = memory[track.url] ?: store?.getString(track.url, null)?.also { memory[track.url] = it }
        return when (saved) {
            null -> null
            NONE -> track.artwork
            else -> saved
        }
    }

    suspend fun resolve(track: Track): String? {
        known(track)?.let { return it }
        val job = pending.getOrPut(track.url) {
            scope.async { gate.withPermit { lookup(track) } }.also { it.invokeOnCompletion { pending.remove(track.url) } }
        }
        return job.await() ?: track.artwork
    }

    private suspend fun lookup(track: Track): String? {
        val found = try {
            withTimeoutOrNull(8_000) {
                val results = MusicCatalog.search("${track.shownTitle} ${track.shownArtist}", MusicFilter.SONGS).items
                    .filterIsInstance<MusicResult.Song>().map { it.track }.take(10)
                pickMusicArtwork(track, results)?.let { artworkCandidates(it).first() } ?: NONE
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        } ?: return null // Error de red: se reintentará más tarde.
        memory[track.url] = found
        store?.edit()?.putString(track.url, found)?.apply()
        return found.ifEmpty { null }
    }
}
