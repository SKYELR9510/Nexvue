package com.silva.nexvue.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

internal data class HomeCatalog(
    val songs: List<Track> = emptyList(),
    val artists: List<MusicResult.Collection> = emptyList(),
    val albums: List<MusicResult.Collection> = emptyList(),
    val playlists: List<MusicResult.Collection> = emptyList(),
    val videos: List<Track> = emptyList(),
    val charts: List<Track> = emptyList(),
    val releases: List<MusicResult.Collection> = emptyList(),
) {
    val isEmpty: Boolean get() = songs.isEmpty() && artists.isEmpty() && albums.isEmpty() &&
        playlists.isEmpty() && videos.isEmpty() && charts.isEmpty() && releases.isEmpty()
}

internal suspend fun loadHomeCatalog(): HomeCatalog = coroutineScope {
    val videos = async {
        acceptCatalog {
            MusicCatalog.search("videos musicales éxitos", MusicFilter.VIDEOS).items
                .filterIsInstance<MusicResult.Song>().map { it.track }.distinctBy(Track::url).take(12)
        }.orEmpty()
    }
    val releases = async { homeCollections("nuevos lanzamientos 2026", MusicFilter.ALBUMS).take(10) }
    val highlights = homeCollections("éxitos del momento", MusicFilter.PLAYLISTS)
    val songs = highlights.take(2).firstNotNullOfOrNull { list ->
        acceptCatalog { MusicCatalog.tracks(list, limit = 20) }.orEmpty().takeIf { it.isNotEmpty() }
    } ?: acceptCatalog {
        MusicCatalog.search("éxitos del momento", MusicFilter.SONGS).items
            .filterIsInstance<MusicResult.Song>().map { it.track }.distinctBy(Track::url).take(20)
    }.orEmpty()
    val quickUrls = songs.mapTo(HashSet(), Track::url)
    val charts = async {
        val top = homeCollections("top 50 canciones más escuchadas", MusicFilter.PLAYLISTS)
        (top.take(2) + highlights.drop(2).take(2)).firstNotNullOfOrNull { list ->
            acceptCatalog { MusicCatalog.tracks(list, limit = 30) }.orEmpty()
                .filterNot { it.url in quickUrls }.take(20).takeIf { it.size >= 5 }
        }.orEmpty()
    }
    val names = songs.map { it.artist.removeSuffix(" - Topic").trim() }
        .filter(String::isNotBlank).distinct().take(6)
    val artists = async { names.map { name ->
        async { homeCollections(name, MusicFilter.ARTISTS).firstOrNull() }
    }.awaitAll().filterNotNull().distinctBy { it.url } }
    val albums = async { names.take(3).map { name ->
        async { homeCollections(name, MusicFilter.ALBUMS).take(2) }
    }.awaitAll().flatten().distinctBy { it.url } }
    HomeCatalog(songs, artists.await(), albums.await(), highlights.take(8), videos.await(), charts.await(),
        releases.await())
}

internal suspend fun stationTracks(query: String): List<Track> =
    homeCollections(query, MusicFilter.PLAYLISTS).take(2).firstNotNullOfOrNull { station ->
        acceptCatalog { MusicCatalog.tracks(station, limit = 30) }.orEmpty().takeIf { it.isNotEmpty() }
    }.orEmpty()

private suspend fun homeCollections(query: String, filter: MusicFilter): List<MusicResult.Collection> =
    acceptCatalog { MusicCatalog.search(query, filter).items.filterIsInstance<MusicResult.Collection>() }.orEmpty()

private suspend fun <T> acceptCatalog(load: suspend () -> T): T? = try {
    load()
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (_: Exception) {
    null
}
