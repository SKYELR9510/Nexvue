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
        // Dos intentos en total: el primero falla, se intenta una vez más y luego se pasa a la siguiente.
        assertEquals(Recovery.RETRY, step(retries = 0))
        assertEquals(Recovery.SKIP, step(retries = 1))
        assertEquals(Recovery.EXTEND, step(retries = 1, hasNext = false))
        assertEquals(Recovery.GIVE_UP, step(retries = 1, hasNext = false, offline = true))
    }

    @Test
    fun brokenVideoFallsBackToAudio() {
        // En video, el segundo intento es solo el audio; si también falla, la siguiente.
        assertEquals(Recovery.AUDIO_ONLY, step(retries = 0, video = true))
        assertEquals(Recovery.SKIP, step(retries = 1, video = true))
    }

    @Test
    fun stopsAfterManyFailuresInARow() {
        assertEquals(Recovery.SKIP, step(retries = 1, skipped = MAX_SKIPS_IN_ROW - 1))
        assertEquals(Recovery.GIVE_UP, step(retries = 1, skipped = MAX_SKIPS_IN_ROW))
    }

    @Test
    fun delaysGrow() {
        assertEquals(500L, retryDelay(1))
        assertEquals(2_000L, retryDelay(2))
    }

    @Test
    fun stuckSongIsDetectedQuickly() {
        assertEquals(8_000L, stallTimeout(0))
        assertEquals(12_000L, stallTimeout(60_000))
    }
}
