package com.silva.nexvue.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.sin

class AudioSpectrumTest {
    @Test
    fun fftFindsTheToneBin() {
        val n = 64
        val re = FloatArray(n) { sin(2 * PI * 5 * it / n).toFloat() }
        val im = FloatArray(n)
        fft(re, im)
        val magnitudes = (0 until n / 2).map { hypot(re[it], im[it]) }
        assertEquals(5, magnitudes.indices.maxBy { magnitudes[it] })
        assertEquals(n / 2f, magnitudes[5], 0.01f)
    }

    @Test
    fun silenceIsFlat() {
        val bands = spectrumBands(FloatArray(1024), 44_100)
        assertEquals(SPECTRUM_BANDS, bands.size)
        assertTrue(bands.all { it == 0f })
    }

    @Test
    fun aToneLightsItsOwnBand() {
        val rate = 44_100
        val tone = 1_000.0
        val samples = FloatArray(1024) { (0.8 * sin(2 * PI * tone * it / rate)).toFloat() }
        val bands = spectrumBands(samples, rate)
        val expected = (SPECTRUM_BANDS * log10(tone / 45.0) / log10(16_000.0 / 45.0)).toInt()
        val loudest = bands.indices.maxBy { bands[it] }
        assertTrue("banda $loudest, esperada cerca de $expected", kotlin.math.abs(loudest - expected) <= 1)
        assertTrue(bands[loudest] > .8f)
        // Lejos del tono casi no hay energía.
        assertTrue(bands[0] < .3f && bands[SPECTRUM_BANDS - 1] < .3f)
    }
}
