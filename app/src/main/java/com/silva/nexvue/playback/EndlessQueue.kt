package com.silva.nexvue.playback

import com.silva.nexvue.data.Track
import com.silva.nexvue.data.artistNames
import com.silva.nexvue.data.displayTitle

/** Cuántas canciones por delante hacen falta antes de pedir más. */
internal const val ENDLESS_THRESHOLD = 2

/** Cuántas canciones se añaden cada vez. */
internal const val ENDLESS_BATCH = 8

/**
 * Elige cómo continuar la cola a partir de las canciones relacionadas con la que suena:
 * - nada que ya esté en la cola ni que se haya escuchado hace poco (ni la misma canción con otro video);
 * - primero las de artistas que la persona escucha o guarda en favoritos, sin perder el orden de afinidad;
 * - como mucho dos seguidas del mismo artista, para que la mezcla no se vuelva monótona.
 */
internal fun pickContinuation(
    related: List<Track>,
    queued: Collection<Track>,
    recent: List<Track>,
    favorites: List<Track>,
    limit: Int = ENDLESS_BATCH,
): List<Track> {
    fun key(track: Track) = displayTitle(track.title, track.artist).lowercase().filter(Char::isLetterOrDigit)
    val seenUrls = (queued + recent.take(40)).mapTo(HashSet()) { it.url }
    val seenSongs = (queued + recent.take(40)).mapTo(HashSet(), ::key)
    val liked = (favorites + recent).flatMap { artistNames(it.artist) }.groupingBy { it }.eachCount()
    val fresh = related
        .filter { it.url !in seenUrls && key(it) !in seenSongs && key(it).isNotEmpty() }
        .distinctBy(::key)
    // Afinidad: artistas escuchados suben, sin reordenar el resto (sortedBy es estable).
    val ranked = fresh.withIndex()
        .sortedBy { (index, track) -> index - 6 * (artistNames(track.artist).maxOfOrNull { liked[it] ?: 0 } ?: 0).coerceAtMost(3) }
        .map { it.value }
    val chosen = mutableListOf<Track>()
    val skipped = mutableListOf<Track>()
    for (track in ranked) {
        if (chosen.size == limit) break
        val names = artistNames(track.artist).toSet()
        val streak = chosen.takeLast(2)
        if (streak.size == 2 && streak.all { artistNames(it.artist).any(names::contains) }) skipped += track
        else chosen += track
    }
    // Si faltan, se completan con las apartadas antes que quedarse cortos.
    return chosen + skipped.take(limit - chosen.size)
}
