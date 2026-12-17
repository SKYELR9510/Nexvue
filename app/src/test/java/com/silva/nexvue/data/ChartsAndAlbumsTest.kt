package com.silva.nexvue.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class ChartsAndAlbumsTest {
    private val chartsPage = JSONObject("""
    {"contents":{"sectionListRenderer":{"contents":[
      {"musicCarouselShelfRenderer":{"contents":[
        {"musicTwoRowItemRenderer":{"title":{"runs":[{"text":"Las 20 tendencias en Perú",
          "navigationEndpoint":{"browseEndpoint":{"browseId":"VLOLAKtrending"}}}]}}},
        {"musicTwoRowItemRenderer":{"title":{"runs":[{"text":"Top diario de vídeos musicales en Perú",
          "navigationEndpoint":{"browseEndpoint":{"browseId":"VLPLdaily"}}}]}}},
        {"musicTwoRowItemRenderer":{"title":{"runs":[{"text":"Un álbum",
          "navigationEndpoint":{"browseEndpoint":{"browseId":"MPREb_x"}}}]}}}
      ]}},
      {"musicCarouselShelfRenderer":{"contents":[
        {"musicResponsiveListItemRenderer":{
          "navigationEndpoint":{"browseEndpoint":{"browseId":"UCsegundo"}},
          "customIndexColumn":{"musicCustomIndexColumnRenderer":{"text":{"runs":[{"text":"2"}]},"icon":{"iconType":"ARROW_CHART_DOWN"}}},
          "flexColumns":[{"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"Artista B"}]}}}]}},
        {"musicResponsiveListItemRenderer":{
          "navigationEndpoint":{"browseEndpoint":{"browseId":"UCprimero"}},
          "customIndexColumn":{"musicCustomIndexColumnRenderer":{"text":{"runs":[{"text":"1"}]},"icon":{"iconType":"ARROW_CHART_UP"}}},
          "flexColumns":[{"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"Artista A"}]}}}]}}
      ]}}
    ]}}}
    """)

    private val playlist = JSONObject("""
    {"contents":[
      {"musicResponsiveListItemRenderer":{"playlistItemData":{"videoId":"abc"},"flexColumns":[
        {"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"Canción uno"}]}}},
        {"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"Artista A"},{"text":" & "},{"text":"Artista C"}]}}}]}},
      {"musicResponsiveListItemRenderer":{"playlistItemData":{"videoId":"abc"},"flexColumns":[
        {"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"Repetida"}]}}}]}},
      {"musicResponsiveListItemRenderer":{"flexColumns":[
        {"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"Sin video"}]}}}]}}
    ]}
    """)

    @Test
    fun chartPlaylistsAreFound() {
        val lists = parseChartPlaylists(chartsPage)
        assertEquals(listOf("VLOLAKtrending", "VLPLdaily"), lists.map { it.browseId })
    }

    @Test
    fun chartArtistsKeepRankAndMovement() {
        val artists = parseChartArtists(chartsPage)
        assertEquals(listOf("Artista A", "Artista B"), artists.map { it.name })
        assertEquals(1, artists[0].movement)
        assertEquals(-1, artists[1].movement)
        assertEquals("https://www.youtube.com/channel/UCprimero", artists[0].url)
    }

    @Test
    fun chartTracksAreParsed() {
        val tracks = parseChartTracks(playlist)
        assertEquals(1, tracks.size)
        assertEquals("https://www.youtube.com/watch?v=abc", tracks[0].url)
        assertEquals("Canción uno", tracks[0].title)
        assertEquals("Artista A & Artista C", tracks[0].artist)
    }

    @Test
    fun chartsRoundTripAndStaleness() {
        val now = 1_000_000_000_000L
        val charts = DailyCharts("2026-12-07", "PE", now, parseChartTracks(playlist), emptyList(), parseChartArtists(chartsPage))
        val back = decodeCharts(encodeCharts(charts))
        assertEquals(charts, back)
        assertFalse(chartsStale(charts, "2026-12-07", "PE", now + TimeUnit.HOURS.toMillis(1)))
        assertTrue(chartsStale(charts, "2026-12-08", "PE", now + TimeUnit.HOURS.toMillis(1)))
        assertTrue(chartsStale(charts, "2026-12-07", "MX", now))
        assertTrue(chartsStale(charts, "2026-12-07", "PE", now + TimeUnit.HOURS.toMillis(7)))
        assertTrue(chartsStale(null, "2026-12-07", "PE", now))
    }

    private fun song(i: Int, artist: String = "Artista $i") = Track("https://www.youtube.com/watch?v=s$i", "Canción $i", artist, null)

    @Test
    fun albumsGrowWithListening() {
        val day = TimeUnit.DAYS.toMillis(1)
        val now = 100 * day
        assertTrue(buildAutoAlbums(ListeningState(), now, 21).isEmpty())

        var state = ListeningState()
        // Seis canciones de Luna escuchadas dos veces por la noche; cinco de otros artistas hace un mes.
        repeat(6) { i -> repeat(2) { state = state.withPlay(song(i, "Luna"), now - day, 22) } }
        repeat(5) { i -> repeat(3) { state = state.withPlay(song(10 + i), now - 40 * day, 9) } }
        val albums = buildAutoAlbums(state, now, 21).associateBy { it.id }

        assertNotNull(albums["repeat"])
        assertNotNull(albums["daypart-3"])
        assertEquals("Para tus noches", albums["daypart-3"]!!.title)
        assertTrue(albums.keys.any { it.startsWith("artist-") })
        assertEquals("Lo mejor de Luna", albums.values.first { it.id.startsWith("artist-") }.title)
        assertNotNull(albums["new"])
        assertNotNull(albums["forgotten"])
        assertTrue(albums["forgotten"]!!.tracks.all { it.url.removePrefix("https://www.youtube.com/watch?v=s").toInt() >= 10 })
        // Lo reciente manda en «En repetición».
        assertEquals("Luna", albums["repeat"]!!.tracks.first().artist)
    }

    @Test
    fun listeningRoundTripAndWeek() {
        val day = TimeUnit.DAYS.toMillis(1)
        val now = System.currentTimeMillis()
        val state = ListeningState()
            .withPlay(song(1), now, 8)
            .withListening(600, now)
            .withListening(300, now - 2 * day)
            .withListening(900, now - 10 * day)
        assertEquals(900L, state.weekSeconds(now))
        val back = decodeListening(encodeListening(state))
        assertEquals(state, back)
        assertEquals(1, back.songs.single().dayparts[1])
    }

    @Test
    fun countryChoice() {
        // Lo elegido manda; luego la SIM, la red y el idioma del teléfono.
        assertEquals("MX", pickChartCountry("mx", "pe", "pe", "US"))
        assertEquals("PE", pickChartCountry(null, "pe", "us", "US"))
        assertEquals("PE", pickChartCountry(null, "", "pe", "US"))
        assertEquals("US", pickChartCountry(null, null, null, "US"))
        // Sin clasificación propia (o sin datos): la mundial.
        assertEquals("ZZ", pickChartCountry(null, "ve", null, "ES"))
        assertEquals("ZZ", pickChartCountry(null, null, null, ""))
        assertEquals("PE", pickChartCountry("XX", "pe", null, null))
    }
}
