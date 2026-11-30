package com.silva.nexvue

import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtworkThemeTest {
    @Test
    fun paletteFollowsColoredArtwork() {
        val warm = sampleArtwork(IntArray(48) { 0xFFF8851D.toInt() })!!
        val cool = sampleArtwork(IntArray(48) { 0xFF197EDC.toInt() })!!
        assertTrue(warm.first.red > warm.first.blue)
        assertTrue(cool.first.blue > cool.first.red)
    }

    @Test
    fun darkAndGrayArtworkUseFallback() {
        assertNull(sampleArtwork(intArrayOf(0xFF101010.toInt(), 0xFF999999.toInt(), 0x0000FF00)))
    }
}
