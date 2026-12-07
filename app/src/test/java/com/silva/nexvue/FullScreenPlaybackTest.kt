package com.silva.nexvue

import com.silva.nexvue.data.LyricLine
import org.junit.Assert.assertEquals
import org.junit.Test

class FullScreenPlaybackTest {
    private val lines = listOf(LyricLine(1_000, "uno"), LyricLine(4_000, "dos"), LyricLine(9_000, "tres"))

    @Test
    fun activeLyricFollowsTheSong() {
        assertEquals(-1, activeLyric(lines, 0))
        assertEquals(0, activeLyric(lines, 1_000))
        assertEquals(0, activeLyric(lines, 3_600))
        // Se adelanta un poco para no llegar tarde a la voz.
        assertEquals(1, activeLyric(lines, 3_800))
        assertEquals(2, activeLyric(lines, 60_000))
    }

    @Test
    fun clockLabels() {
        assertEquals("0:00", clockLabel(-5))
        assertEquals("3:07", clockLabel(187_400))
        assertEquals("1:02:05", clockLabel(3_725_000))
    }
}
