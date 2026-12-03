package com.silva.nexvue.data

import org.junit.Assert.assertEquals
import org.junit.Test

class TitleFormatTest {
    @Test fun removesArtistPrefixAndVideoLabel() =
        assertEquals("Ordinary", displayTitle("Alex Warren - Ordinary (Official Video)", "Alex Warren"))

    @Test fun matchesOneOfSeveralArtists() =
        assertEquals("APT.", displayTitle("ROSÉ & Bruno Mars - APT. (Official Music Video)", "ROSÉ and Bruno Mars"))

    @Test fun ignoresAccentsAndCase() =
        assertEquals("El Último Día de Nuestras Vidas",
            displayTitle("Dani Martín - El Último Día de Nuestras Vidas (Videoclip Oficial)", "Dani Martin"))

    @Test fun keepsDashWhenItIsNotTheArtist() =
        assertEquals("Vivir - Versión acústica", displayTitle("Vivir - Versión acústica", "Ana Torres"))

    @Test fun keepsDescriptiveParentheses() =
        assertEquals("capaz (merenguetón)", displayTitle("Alleh & Yorghaki - capaz (merenguetón)", "Alleh"))

    @Test fun dropsTopicSuffix() = assertEquals("Soda Stereo", cleanArtist("Soda Stereo - Topic"))

    @Test fun neverReturnsBlank() = assertEquals("(Official Video)", displayTitle("(Official Video)", "X"))
}
