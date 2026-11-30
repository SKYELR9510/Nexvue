package com.silva.nexvue.data

import org.junit.Assert.assertEquals
import org.junit.Test

class SessionMixTest {
    @Test
    fun interleavesSourcesWithoutRepeatingTheSameUrl() {
        val favorites = listOf(track(1), track(2))
        val recent = listOf(track(1).copy(title = "Same song"), track(3))
        val playlists = listOf(LocalPlaylist("Lista", listOf(track(4), track(3), track(5))))
        assertEquals(listOf(track(1), track(4), track(2), track(3), track(5)),
            LibraryState(favorites, recent, playlists).sessionMix())
    }

    @Test
    fun handlesAnEmptyLibraryAndCapsTheMixAtThirtyTracks() {
        assertEquals(emptyList<Track>(), LibraryState().sessionMix())
        assertEquals(30, LibraryState(favorites = (1..45).map(::track)).sessionMix().size)
    }

    private fun track(id: Int) = Track("https://www.youtube.com/watch?v=$id", "Canción $id", "Artista", null)
}
