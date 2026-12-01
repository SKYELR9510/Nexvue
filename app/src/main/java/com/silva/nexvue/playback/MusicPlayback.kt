package com.silva.nexvue.playback

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import com.silva.nexvue.data.Track

private const val SCHEME = "nexvue"
private const val TRACK_URL = "url"
private const val VIDEO = "video"
private const val OFFLINE = "offline"

fun Track.mediaItem(video: Boolean = false, offlineOnly: Boolean = false): MediaItem {
    val uri = Uri.Builder().scheme(SCHEME).authority("track")
        .appendQueryParameter(TRACK_URL, url).appendQueryParameter(VIDEO, video.toString())
        .appendQueryParameter(OFFLINE, offlineOnly.toString()).build()
    val metadata = MediaMetadata.Builder().setTitle(title).setArtist(artist)
        .setArtworkUri(artwork?.let(Uri::parse)).build()
    return MediaItem.Builder().setMediaId(uri.toString()).setUri(uri).setMediaMetadata(metadata).build()
}

fun MediaItem.track(): Track? {
    val uri = Uri.parse(mediaId)
    if (!uri.isHierarchical || uri.scheme != SCHEME || uri.authority != "track") return null
    val url = playbackUrl(uri) ?: return null
    val link = Uri.parse(url)
    if (link.scheme != "https" || link.host !in setOf("www.youtube.com", "music.youtube.com", "youtube.com", "youtu.be")) {
        return null
    }
    return Track(url, mediaMetadata.title.toString(), mediaMetadata.artist?.toString().orEmpty(),
        mediaMetadata.artworkUri?.toString())
}

fun MediaItem.isOffline(): Boolean = offlineRequested(Uri.parse(mediaId))

fun MediaItem.isVideo(): Boolean = videoRequested(Uri.parse(mediaId))

internal const val PART_VIDEO = "video"
internal const val PART_AUDIO = "audio"
private const val PART = "part"

/** Mitad de un video separado en dos flujos: "video" o "audio"; null para un flujo único. */
fun streamPart(uri: Uri): String? = if (uri.isHierarchical) uri.getQueryParameter(PART) else null

fun Uri.withPart(part: String): Uri = buildUpon().appendQueryParameter(PART, part).build()

fun playbackUrl(uri: Uri) = uri.getQueryParameter(TRACK_URL)
fun videoRequested(uri: Uri) = uri.isHierarchical && uri.getQueryParameter(VIDEO) == "true"

fun offlineRequested(uri: Uri) = uri.isHierarchical && uri.getQueryParameter(OFFLINE) == "true"

fun Player.playTracks(tracks: List<Track>, start: Int = 0, offlineOnly: Boolean = false, video: Boolean = false) {
    if (start !in tracks.indices) return
    setMediaItems(tracks.map { it.mediaItem(video = video && !offlineOnly, offlineOnly = offlineOnly) }, start, 0L)
    prepare()
    play()
}

fun Player.enqueue(track: Track, next: Boolean = false) {
    if (mediaItemCount == 0) {
        playTracks(listOf(track))
        return
    }
    val item = track.mediaItem(offlineOnly = currentMediaItem?.isOffline() == true)
    if (next) {
        if (shuffleModeEnabled) shuffleModeEnabled = false
        addMediaItem((currentMediaItemIndex + 1).coerceIn(0, mediaItemCount), item)
    } else addMediaItem(item)
}

fun Player.upcomingIndices(): List<Int> = buildList {
    val timeline = currentTimeline
    if (timeline.isEmpty || currentMediaItemIndex !in 0 until timeline.windowCount) return@buildList
    var index = currentMediaItemIndex
    repeat(timeline.windowCount - 1) {
        index = timeline.getNextWindowIndex(index, Player.REPEAT_MODE_OFF, shuffleModeEnabled)
        if (index < 0) return@buildList
        add(index)
    }
}

fun Player.switchMode(video: Boolean) {
    val current = currentMediaItem ?: return
    if (current.isVideo() == video || current.isOffline()) return
    val track = current.track() ?: return
    val itemIndex = currentMediaItemIndex
    val position = currentPosition.coerceAtLeast(0L)
    val playing = playWhenReady
    val items = MutableList(mediaItemCount) { getMediaItemAt(it) }
    items[itemIndex] = track.mediaItem(video)
    setMediaItems(items, itemIndex, position)
    prepare()
    playWhenReady = playing
}
