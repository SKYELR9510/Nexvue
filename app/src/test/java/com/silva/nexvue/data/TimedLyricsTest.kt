package com.silva.nexvue.data

import org.junit.Assert.assertEquals
import org.junit.Test

class TimedLyricsTest {
    @Test
    fun sortsMultipleTimestampsAndRetainsMillisecondPrecision() {
        val parsed = parseTimed("[00:34.256]Otra línea\n[00:01.2][01:00.04]Primer verso\n[00:05]Solo segundos")
        assertEquals(listOf(1200L, 5000L, 34256L, 60040L), parsed.map { it.timeMillis })
        assertEquals(listOf("Primer verso", "Solo segundos", "Otra línea", "Primer verso"), parsed.map { it.text })
    }

    @Test
    fun ignoresMetadataEmptyTextAndMalformedTimes() {
        val parsed = parseTimed("[ar:Autor]\n[00:75]Inválido\n[00:01.00]\nLínea sin tiempo")
        assertEquals(emptyList<LyricLine>(), parsed)
    }
}
