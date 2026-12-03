package com.silva.nexvue.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.channel.ChannelInfoItem
import org.schabi.newpipe.extractor.Page
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.channel.ChannelInfo
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabInfo
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabs
import org.schabi.newpipe.extractor.linkhandler.SearchQueryHandler
import org.schabi.newpipe.extractor.playlist.PlaylistInfo
import org.schabi.newpipe.extractor.playlist.PlaylistInfoItem
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeSearchQueryHandlerFactory as Filters
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem

data class Track(val url: String, val title: String, val artist: String, val artwork: String?)

enum class MusicFilter(val label: String, val queryFilter: String) {
    SONGS("Canciones", Filters.MUSIC_SONGS),
    VIDEOS("Videos", Filters.MUSIC_VIDEOS),
    ALBUMS("Álbumes", Filters.MUSIC_ALBUMS),
    ARTISTS("Artistas", Filters.MUSIC_ARTISTS),
    PLAYLISTS("Listas", Filters.MUSIC_PLAYLISTS),
}

sealed interface MusicResult {
    data class Song(val track: Track) : MusicResult
    data class Collection(val title: String, val url: String, val artist: Boolean, val artwork: String? = null) : MusicResult
}

data class SearchPage(val items: List<MusicResult>, val next: (suspend () -> SearchPage)?)

object MusicCatalog {
    private val youtube get() = ServiceList.YouTube

    suspend fun search(query: String, filter: MusicFilter): SearchPage = withContext(Dispatchers.IO) {
        val handler = youtube.searchQHFactory.fromQuery(query, listOf(filter.queryFilter), "")
        val info = SearchInfo.getInfo(youtube, handler)
        SearchPage(info.relatedItems.mapNotNull(::result), next(handler, info.nextPage))
    }

    private fun next(handler: SearchQueryHandler, page: Page?): (suspend () -> SearchPage)? {
        if (page == null || !Page.isValid(page)) return null
        return {
            withContext(Dispatchers.IO) {
                val info = SearchInfo.getMoreItems(youtube, handler, page)
                SearchPage(info.items.mapNotNull(::result), next(handler, info.nextPage))
            }
        }
    }

    suspend fun tracks(collection: MusicResult.Collection, limit: Int = Int.MAX_VALUE): List<Track> =
        withContext(Dispatchers.IO) {
            val items = if (collection.artist) {
                val channel = ChannelInfo.getInfo(youtube, collection.url)
                val videos = channel.tabs.firstOrNull { ChannelTabs.VIDEOS in it.contentFilters }
                    ?: channel.tabs.firstOrNull()
                videos?.let { ChannelTabInfo.getInfo(youtube, it).relatedItems }.orEmpty()
            } else {
                val info = PlaylistInfo.getInfo(youtube, collection.url)
                val tracks = info.relatedItems.toMutableList()
                var nextPage: Page? = info.nextPage
                var pages = 0
                while (nextPage != null && Page.isValid(nextPage) && pages < 4 && tracks.size < limit) {
                    val page = PlaylistInfo.getMoreItems(youtube, info.url, nextPage)
                    tracks.addAll(page.items)
                    nextPage = page.nextPage
                    pages++
                }
                tracks
            }
            items.filterIsInstance<StreamInfoItem>().map(::track).distinctBy(Track::url).take(limit)
        }

    suspend fun radio(seed: Track): List<Track> = withContext(Dispatchers.IO) {
        StreamInfo.getInfo(youtube, seed.url).relatedItems
            .filterIsInstance<StreamInfoItem>()
            .map(::track)
            .distinctBy(Track::url)
            .filterNot { it.url == seed.url }
            .take(30)
    }

    private fun result(item: org.schabi.newpipe.extractor.InfoItem): MusicResult? = when (item) {
        is StreamInfoItem -> MusicResult.Song(track(item))
        is PlaylistInfoItem -> MusicResult.Collection(item.name, item.url, artist = false, artwork = item.thumbnails.sortedBy { it.width.coerceAtLeast(0).toLong() * it.height.coerceAtLeast(0) }.lastOrNull()?.url)
        is ChannelInfoItem -> MusicResult.Collection(item.name, item.url, artist = true, artwork = item.thumbnails.sortedBy { it.width.coerceAtLeast(0).toLong() * it.height.coerceAtLeast(0) }.lastOrNull()?.url)
        else -> null
    }

    private fun track(item: StreamInfoItem) = Track(
        url = item.url,
        title = item.name,
        artist = item.uploaderName.orEmpty(),
        artwork = item.thumbnails.sortedBy { it.width.coerceAtLeast(0).toLong() * it.height.coerceAtLeast(0) }.lastOrNull()?.url,
    )
}
