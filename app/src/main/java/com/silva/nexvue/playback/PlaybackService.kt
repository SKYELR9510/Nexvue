package com.silva.nexvue.playback

import android.app.PendingIntent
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
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.silva.nexvue.MainActivity
import com.silva.nexvue.NexvueApplication
import com.silva.nexvue.data.DownloaderImpl
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.services.youtube.YoutubeParsingHelper
import org.schabi.newpipe.extractor.stream.AudioTrackType
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.StreamInfo
import java.io.IOException

@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {
    private lateinit var player: ExoPlayer
    private var session: MediaSession? = null
    private val streams = LruCache<String, Pair<Long, StreamInfo>>(16)

    override fun onCreate() {
        super.onCreate()
        val http = DefaultHttpDataSource.Factory()
        val source = ResolvingDataSource.Factory(http) { spec ->
            if (spec.uri.scheme != "nexvue") spec else requestFor(spec, resolve(spec.uri))
        }
        player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(ProgressiveMediaSource.Factory(source))
            .setAudioAttributes(AudioAttributes.DEFAULT, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
        player.addListener(object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, mediaItem?.isVideo() != true).build()
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) recordCurrentTrack()
            }

            override fun onEvents(player: Player, events: Player.Events) {
                if (player.isPlaying && events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)) {
                    recordCurrentTrack()
                }
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                player.currentMediaItem?.track()?.let { streams.remove(it.url) }
            }
        })
        val openApp = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        session = MediaSession.Builder(this, player)
            .setSessionActivity(openApp)
            .setCallback(object : MediaSession.Callback {
                override fun onAddMediaItems(
                    mediaSession: MediaSession,
                    controller: MediaSession.ControllerInfo,
                    mediaItems: MutableList<MediaItem>,
                ): ListenableFuture<MutableList<MediaItem>> = Futures.immediateFuture(
                    mediaItems.mapNotNull { item -> item.track()?.mediaItem(item.isVideo()) }.toMutableList(),
                )
            })
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onDestroy() {
        session?.release()
        session = null
        player.release()
        super.onDestroy()
    }

    private fun recordCurrentTrack() {
        player.currentMediaItem?.track()?.let { (application as NexvueApplication).library.record(it) }
    }

    private fun streamInfo(url: String): StreamInfo {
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

    private fun resolve(uri: Uri): Uri {
        val url = playbackUrl(uri) ?: throw IOException("Falta la dirección de la canción.")
        val info = streamInfo(url)
        val video = info.videoStreams.filter { it.isUrl && it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP }
            .maxByOrNull { it.height }
        val audio = info.audioStreams.filter { it.isUrl && it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP }
            .maxWithOrNull(compareBy(
                { it.audioTrackType == null || it.audioTrackType == AudioTrackType.ORIGINAL },
                { it.format == MediaFormat.M4A },
                { it.averageBitrate },
            ))
        val stream = if (videoRequested(uri)) video else audio ?: video
        return Uri.parse(stream?.content ?: throw IOException("No hay un formato reproducible disponible."))
    }

    private fun requestFor(spec: DataSpec, audioOrVideo: Uri): DataSpec {
        val url = audioOrVideo.toString()
        val agent = if (YoutubeParsingHelper.isVisionOsStreamingUrl(url)) {
            YoutubeParsingHelper.getVisionOsUserAgent(null)
        } else {
            DownloaderImpl.USER_AGENT
        }
        val headers = spec.httpRequestHeaders.toMutableMap()
        headers["User-Agent"] = agent
        if (YoutubeParsingHelper.isWebStreamingUrl(url)) {
            headers["Origin"] = "https://www.youtube.com"
            headers["Referer"] = "https://www.youtube.com/"
        }
        // Conserva el transporte de Vidtube para las URLs de reproducción de YouTube.
        return spec.buildUpon()
            .setUri(audioOrVideo)
            .setHttpRequestHeaders(headers)
            .setHttpMethod(DataSpec.HTTP_METHOD_POST)
            .setHttpBody(byteArrayOf(0x78, 0))
            .build()
    }
}
