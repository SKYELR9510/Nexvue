package com.silva.nexvue.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class YouTubeMusicLyricsTest {
    @Test fun findsLyricsTab() = assertEquals("MPLYt_abc", lyricsBrowseId(JSONObject("""
        {"tabs":[{"tabRenderer":{"title":"A continuación"}},
                 {"tabRenderer":{"title":"Letra","endpoint":{"browseEndpoint":{"browseId":"MPLYt_abc"}}}},
                 {"tabRenderer":{"title":"Relacionado","endpoint":{"browseEndpoint":{"browseId":"MPTRt_abc"}}}}]}""")))

    @Test fun readsTimedLyricsFromAndroidResponse() {
        val lyrics = parseTimedLyrics(JSONObject("""
            {"contents":{"elementRenderer":{"newElement":{"type":{"componentType":{"model":{"timedLyricsModel":{
              "lyricsData":{"timedLyricsData":[
                {"lyricLine":"Me mata el orgullo","cueRange":{"startTimeMilliseconds":"54860","endTimeMilliseconds":"57500"}},
                {"lyricLine":"Ya yo me cansé","cueRange":{"startTimeMilliseconds":"12000","endTimeMilliseconds":"15000"}},
                {"lyricLine":"♪","cueRange":{"startTimeMilliseconds":"1000"}}],
              "sourceMessage":"Fuente: Musixmatch"}}}}}}}}}"""))!!
        assertEquals(listOf(LyricLine(12000, "Ya yo me cansé"), LyricLine(54860, "Me mata el orgullo")), lyrics.timed)
        assertEquals("Fuente: Musixmatch", lyrics.source)
    }

    @Test fun readsPlainLyricsFromWebResponse() {
        val lyrics = parsePlainLyrics(JSONObject("""
            {"contents":{"sectionListRenderer":{"contents":[{"musicDescriptionShelfRenderer":{
              "description":{"runs":[{"text":"Línea uno\nLínea dos"}]},
              "footer":{"runs":[{"text":"Fuente: LyricFind"}]}}}]}}}"""))!!
        assertEquals("Línea uno\nLínea dos", lyrics.plain)
        assertEquals("Fuente: LyricFind", lyrics.source)
    }

    @Test fun unavailableMessageIsNoLyrics() {
        val response = JSONObject("""{"contents":{"messageRenderer":{"text":{"runs":[{"text":"La letra no está disponible"}]}}}}""")
        assertNull(parseTimedLyrics(response))
        assertNull(parsePlainLyrics(response))
    }
}
