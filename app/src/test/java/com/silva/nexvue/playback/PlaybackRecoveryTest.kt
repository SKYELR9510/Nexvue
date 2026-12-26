package com.silva.nexvue.playback

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackRecoveryTest {
    private fun step(
        online: Boolean = true, offline: Boolean = false, retries: Int = 0, skipped: Int = 0,
        video: Boolean = false, hasNext: Boolean = true,
    ) = recoveryFor(online, offline, retries, skipped, video, hasNext)

    @Test
    fun withoutConnectionWaitsInsteadOfSkippingEverything() {
        assertEquals(Recovery.WAIT_FOR_NETWORK, step(online = false))
        // Una descarga suena sin conexión: no hace falta esperar.
        assertEquals(Recovery.RETRY, step(online = false, offline = true))
    }

    @Test
    fun retriesThenSkips() {
        assertEquals(Recovery.RETRY, step(retries = 0))
        assertEquals(Recovery.RETRY, step(retries = 1))
        assertEquals(Recovery.SKIP, step(retries = 2))
        assertEquals(Recovery.EXTEND, step(retries = 2, hasNext = false))
        assertEquals(Recovery.GIVE_UP, step(retries = 2, hasNext = false, offline = true))
    }

    @Test
    fun brokenVideoFallsBackToAudio() {
        assertEquals(Recovery.AUDIO_ONLY, step(retries = 2, video = true))
    }

    @Test
    fun stopsAfterManyFailuresInARow() {
        assertEquals(Recovery.SKIP, step(retries = 2, skipped = MAX_SKIPS_IN_ROW - 1))
        assertEquals(Recovery.GIVE_UP, step(retries = 2, skipped = MAX_SKIPS_IN_ROW))
    }

    @Test
    fun delaysGrow() {
        assertEquals(1_500L, retryDelay(1))
        assertEquals(5_000L, retryDelay(2))
    }
}
