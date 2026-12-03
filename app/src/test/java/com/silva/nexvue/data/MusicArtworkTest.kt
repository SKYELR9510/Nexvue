package com.silva.nexvue.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MusicArtworkTest {
    private val video = Track("https://www.youtube.com/watch?v=AAAAAAAAAAA", "Nicky Jam - El Amante (Video Oficial)",
        "Nicky Jam", "https://i.ytimg.com/vi/AAAAAAAAAAA/hqdefault.jpg")
    private fun song(id: String, title: String, artist: String, art: String? = "https://lh3.googleusercontent.com/$id=w60-h60") =
        Track("https://www.youtube.com/watch?v=$id", title, artist, art)

    @Test fun picksSameSongFromYoutubeMusic() = assertEquals(
        "https://lh3.googleusercontent.com/BBBBBBBBBBB=w60-h60",
        pickMusicArtwork(video, listOf(song("CCCCCCCCCCC", "Otra canción", "Nicky Jam"), song("BBBBBBBBBBB", "El Amante", "Nicky Jam"))),
    )

    @Test fun sameVideoWins() = assertEquals(
        "https://lh3.googleusercontent.com/AAAAAAAAAAA=w60-h60",
        pickMusicArtwork(video, listOf(song("BBBBBBBBBBB", "El Amante", "Nicky Jam"), song("AAAAAAAAAAA", "x", "y"))),
    )

    @Test fun rejectsSameTitleByAnotherArtist() =
        assertNull(pickMusicArtwork(video, listOf(song("BBBBBBBBBBB", "El Amante", "Otro Artista"))))

    @Test fun ignoresYoutubeThumbnails() = assertNull(
        pickMusicArtwork(video, listOf(song("BBBBBBBBBBB", "El Amante", "Nicky Jam", "https://i.ytimg.com/vi/BBBBBBBBBBB/hqdefault.jpg"))),
    )

    @Test fun readsVideoId() = assertEquals("AAAAAAAAAAA", videoId(video.url))
}
