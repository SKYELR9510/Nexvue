package com.silva.nexvue.playback

import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.drm.DrmSessionManagerProvider
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy

/**
 * YouTube publica el video y el audio por separado. En modo Video se reproducen ambos flujos
 * a la vez con [MergingMediaSource]; el resto de elementos usa una sola fuente progresiva.
 */
@OptIn(UnstableApi::class)
internal class NexvueMediaSourceFactory(
    private val progressive: ProgressiveMediaSource.Factory,
) : MediaSource.Factory {
    override fun setDrmSessionManagerProvider(provider: DrmSessionManagerProvider): MediaSource.Factory =
        apply { progressive.setDrmSessionManagerProvider(provider) }

    override fun setLoadErrorHandlingPolicy(policy: LoadErrorHandlingPolicy): MediaSource.Factory =
        apply { progressive.setLoadErrorHandlingPolicy(policy) }

    override fun getSupportedTypes(): IntArray = progressive.supportedTypes

    override fun createMediaSource(mediaItem: MediaItem): MediaSource {
        val uri = mediaItem.localConfiguration?.uri
        if (uri == null || uri.scheme != "nexvue" || !videoRequested(uri) || offlineRequested(uri)) {
            return progressive.createMediaSource(mediaItem)
        }
        val video = mediaItem.buildUpon().setUri(uri.withPart(PART_VIDEO)).build()
        val audio = mediaItem.buildUpon().setUri(uri.withPart(PART_AUDIO)).build()
        return MergingMediaSource(
            /* adjustPeriodTimeOffsets = */ true,
            progressive.createMediaSource(video),
            progressive.createMediaSource(audio),
        )
    }
}
