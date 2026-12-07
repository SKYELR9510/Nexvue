package com.silva.nexvue.playback

import com.silva.nexvue.data.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EndlessQueueTest {
    private fun t(id: String, title: String, artist: String) = Track("https://www.youtube.com/watch?v=$id", title, artist, null)

    @Test
    fun skipsQueuedRecentAndDuplicateSongs() {
        val queued = listOf(t("a", "Te Eché al Olvido", "Tony Rosado"))
        val recent = listOf(t("b", "Ven Tú", "Grupo América"))
        val related = listOf(
            t("a", "Te Eché al Olvido", "Tony Rosado"),
            t("a2", "Tony Rosado - Te Eché al Olvido (Video Oficial)", "Tony Rosado"),
            t("b", "Ven Tú", "Grupo América"),
            t("c", "Puras Mentiras", "Agua Marina"),
            t("d", "Qué Pasó", "Papillon"),
            t("d2", "Qué Pasó", "Papillon"),
        )
        val picked = pickContinuation(related, queued, recent, emptyList())
        assertEquals(listOf("c", "d"), picked.map { it.url.substringAfter("v=") })
    }

    @Test
    fun favoredArtistsComeFirst() {
        val favorites = listOf(t("f", "Mi Vida Sin Ti", "Agua Marina"))
        val related = listOf(t("x", "Otra", "Desconocido"), t("y", "Algo", "Nadie"), t("c", "Puras Mentiras", "Agua Marina"))
        val picked = pickContinuation(related, emptyList(), emptyList(), favorites)
        assertEquals("c", picked.first().url.substringAfter("v="))
        assertEquals(3, picked.size)
    }

    @Test
    fun avoidsLongStreaksOfOneArtist() {
        val related = (1..5).map { t("m$it", "Canción $it", "Armonía 10") } + t("o", "Otra", "Corazón Serrano")
        val picked = pickContinuation(related, emptyList(), emptyList(), emptyList(), limit = 4)
        val artists = picked.map { it.artist }
        assertEquals(listOf("Armonía 10", "Armonía 10", "Corazón Serrano", "Armonía 10"), artists)
        assertFalse(artists.windowed(3).any { w -> w.all { it == "Armonía 10" } })
    }

    @Test
    fun respectsLimit() {
        val related = (1..30).map { t("s$it", "Canción $it", "Artista $it") }
        assertTrue(pickContinuation(related, emptyList(), emptyList(), emptyList()).size == ENDLESS_BATCH)
    }
}
