package com.silva.nexvue.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LibraryBackupTest {
    private val a = Track("https://youtube.com/watch?v=a", "A", "X", null)
    private val b = Track("https://youtube.com/watch?v=b", "B", "Y", "https://lh3.googleusercontent.com/b")

    @Test fun roundTrip() {
        val state = LibraryState(listOf(a), listOf(b, a), listOf(LocalPlaylist("Auto", listOf(b), pinned = true)), listOf("rosalía"))
        assertEquals(state, decodeLibrary(encodeLibrary(state)))
    }

    @Test fun rejectsOtherFiles() = assertNull(decodeLibrary("""{"hello": 1}"""))

    @Test fun rejectsGarbage() = assertNull(decodeLibrary("no es json"))

    @Test fun mergeKeepsEverything() {
        val merged = mergeLibraries(
            LibraryState(favorites = listOf(a), playlists = listOf(LocalPlaylist("Auto", listOf(a)))),
            LibraryState(favorites = listOf(b, a), playlists = listOf(LocalPlaylist("auto", listOf(b)), LocalPlaylist("Gym", listOf(a)))),
        )
        assertEquals(listOf(a, b), merged.favorites)
        assertEquals(listOf(LocalPlaylist("Auto", listOf(a, b)), LocalPlaylist("Gym", listOf(a))), merged.playlists)
    }

    @Test fun dropsRepeatedSongs() {
        val text = """{"favorites":[{"url":"${a.url}","title":"A","artist":"X"},{"url":"${a.url}","title":"A","artist":"X"}],
            "playlists":[{"name":"Gym","tracks":[{"url":"${b.url}","title":"B","artist":"Y"},{"url":"${b.url}","title":"B","artist":"Y"}]}]}"""
        val state = decodeLibrary(text)!!
        assertEquals(1, state.favorites.size)
        assertEquals(1, state.playlists.single().tracks.size)
    }
}
