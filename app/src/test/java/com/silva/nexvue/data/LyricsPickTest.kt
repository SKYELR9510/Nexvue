package com.silva.nexvue.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsPickTest {
    private val synced = "[00:01.00] Baby wow\n[00:03.50] Otra línea"
    private fun lrc(title: String, artist: String, duration: Double, synced: String? = this.synced, plain: String? = "Baby wow\nOtra línea") =
        LyricsCandidate(title, artist, duration, instrumental = false, synced = synced, plain = plain)

    @Test fun matchesWhenArtistListHasCollaborators() {
        val lyrics = pickLyrics(listOf(lrc("BbY WOW", "KAROL G, Judeline, rusowsky", 226.0)), "BbY WOW", "KAROL G", 226_000)
        assertEquals(2, lyrics?.timed?.size)
    }

    @Test fun ignoresInvisibleMarksAndTopicSuffix() =
        assertNotNull(pickLyrics(listOf(lrc("BbY WOW", "KAROL G‏", 226.0)), "BbY WOW", "KAROL G - Topic", 225_000))

    @Test fun videoVersionGetsPlainTextInsteadOfNothing() {
        val lyrics = pickLyrics(listOf(lrc("BbY WOW", "KAROL G", 226.0)), "BbY WOW", "KAROL G", 251_000)
        assertNotNull(lyrics)
        assertTrue(lyrics!!.timed.isEmpty())
        assertEquals("Baby wow\nOtra línea", lyrics.plain)
    }

    @Test fun prefersSyncedWithCloseDuration() {
        val lyrics = pickLyrics(listOf(lrc("BbY WOW", "KAROL G", 226.0, synced = null), lrc("BbY WOW", "KAROL G", 225.0)),
            "BbY WOW", "KAROL G", 226_000)
        assertEquals(2, lyrics?.timed?.size)
    }

    @Test fun remixIsNotTheOriginal() =
        assertNull(pickLyrics(listOf(lrc("BbY WOW (John Summit Remix)", "KAROL G", 218.0)), "BbY WOW", "KAROL G", 226_000))

    @Test fun featuringInTitleIsIgnored() =
        assertNotNull(pickLyrics(listOf(lrc("Provenza", "KAROL G", 210.0)), "Provenza (feat. Alguien)", "KAROL G", 210_000))

    @Test fun otherArtistIsRejected() =
        assertNull(pickLyrics(listOf(lrc("BbY WOW", "Otra Persona", 226.0)), "BbY WOW", "KAROL G", 226_000))

    @Test fun syncedFromAnotherSourceBeatsPlainText() {
        val plain = Lyrics("Good boy\nYeah", emptyList(), "Fuente: Musixmatch")
        val synced = Lyrics(null, listOf(LyricLine(1000, "Good boy")), LRCLIB_SOURCE)
        assertEquals(synced, preferSynced(plain, synced))
    }

    @Test fun plainTextIsKeptWhenNothingIsSynced() {
        val plain = Lyrics("Good boy", emptyList(), "Fuente: Musixmatch")
        assertEquals(plain, preferSynced(plain, null))
        assertNull(preferSynced(null, null))
    }
}
