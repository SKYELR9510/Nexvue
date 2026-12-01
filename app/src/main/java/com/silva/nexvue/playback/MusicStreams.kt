package com.silva.nexvue.playback

import com.silva.nexvue.data.DownloaderImpl
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.services.youtube.YoutubeParsingHelper
import org.schabi.newpipe.extractor.stream.AudioTrackType
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.VideoStream

internal object MusicStreams {
    val postBody = byteArrayOf(0x78, 0)

    fun audio(info: StreamInfo) = info.audioStreams
        .filter { it.isUrl && it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP }
        .sortedWith(compareByDescending<org.schabi.newpipe.extractor.stream.AudioStream> {
            it.audioTrackType == null || it.audioTrackType == AudioTrackType.ORIGINAL
        }.thenByDescending { it.format == MediaFormat.M4A }.thenByDescending { it.averageBitrate })

    /** Mejor video sin audio hasta 1080p, priorizando H.264 por compatibilidad con los decodificadores. */
    fun videoOnly(info: StreamInfo): VideoStream? = info.videoOnlyStreams
        .filter { it.isUrl && it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP && it.height in 1..1080 }
        .sortedWith(compareByDescending<VideoStream> { it.codec.orEmpty().startsWith("avc") }
            .thenByDescending { it.format == MediaFormat.MPEG_4 }
            .thenByDescending { it.height }
            .thenByDescending { it.fps })
        .firstOrNull()

    fun headers(url: String): Map<String, String> = buildMap {
        put("User-Agent", if (YoutubeParsingHelper.isVisionOsStreamingUrl(url)) {
            YoutubeParsingHelper.getVisionOsUserAgent(null)
        } else {
            DownloaderImpl.USER_AGENT
        })
        if (YoutubeParsingHelper.isWebStreamingUrl(url)) {
            put("Origin", "https://www.youtube.com")
            put("Referer", "https://www.youtube.com/")
        }
    }
}
