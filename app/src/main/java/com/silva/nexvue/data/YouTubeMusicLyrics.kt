package com.silva.nexvue.data

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.Locale

/**
 * Letra de YouTube Music para un video concreto (la pestaña «Letra» de la app oficial, con licencia de
 * Musixmatch o LyricFind). Es exacta porque va por el identificador del video, sin adivinar título.
 */
internal class YouTubeMusicLyrics(private val client: OkHttpClient) {

    fun lookup(videoId: String): Lyrics? {
        val next = call("next", JSONObject().put("videoId", videoId), WEB)
        val browseId = lyricsBrowseId(next) ?: return null
        // El cliente de Android devuelve la versión sincronizada; la web, solo el texto.
        parseTimedLyrics(call("browse", JSONObject().put("browseId", browseId), ANDROID))?.let { return it }
        return parsePlainLyrics(call("browse", JSONObject().put("browseId", browseId), WEB))
    }

    private fun call(endpoint: String, body: JSONObject, client: Pair<String, String>): JSONObject {
        body.put("context", JSONObject().put("client", JSONObject()
            .put("clientName", client.first).put("clientVersion", client.second)
            .put("hl", Locale.getDefault().language.ifBlank { "es" })
            .put("gl", Locale.getDefault().country.ifBlank { "US" })))
        val request = Request.Builder()
            .url("https://music.youtube.com/youtubei/v1/$endpoint?prettyPrint=false")
            .header("Origin", "https://music.youtube.com")
            .header("User-Agent", "Mozilla/5.0")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()
        this.client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("YouTube Music HTTP ${response.code}")
            return JSONObject(response.body?.string() ?: throw IOException("Respuesta vacía"))
        }
    }

    private companion object {
        val WEB = "WEB_REMIX" to "1.20241127.01.00"
        val ANDROID = "ANDROID_MUSIC" to "7.27.52"
    }
}

/** Todos los valores de [key] en cualquier nivel del JSON. */
private fun findAll(node: Any?, key: String, out: MutableList<Any> = mutableListOf()): List<Any> {
    when (node) {
        is JSONObject -> node.keys().forEach { k ->
            val value = node.opt(k)
            if (k == key && value != null) out += value
            findAll(value, key, out)
        }
        is JSONArray -> for (i in 0 until node.length()) findAll(node.opt(i), key, out)
    }
    return out
}

/** browseId de la pestaña «Letra» (empieza por MPLY) en la respuesta de «next». */
internal fun lyricsBrowseId(next: JSONObject): String? =
    findAll(next, "browseId").filterIsInstance<String>().firstOrNull { it.startsWith("MPLY") }

private fun sourceOf(response: JSONObject): String? =
    (findAll(response, "sourceMessage").firstOrNull() as? String)
        ?: findAll(response, "footer").filterIsInstance<JSONObject>()
            .firstNotNullOfOrNull { it.optJSONArray("runs")?.optJSONObject(0)?.optString("text") }
        ?.takeIf(String::isNotBlank)

internal fun parseTimedLyrics(response: JSONObject): Lyrics? {
    val lines = findAll(response, "timedLyricsData").filterIsInstance<JSONArray>().firstOrNull() ?: return null
    val timed = (0 until lines.length()).mapNotNull { index ->
        val line = lines.optJSONObject(index) ?: return@mapNotNull null
        val start = line.optJSONObject("cueRange")?.optString("startTimeMilliseconds")?.toLongOrNull()
            ?: return@mapNotNull null
        val text = line.optString("lyricLine").trim()
        if (text.isEmpty() || text == "♪") null else LyricLine(start, text)
    }.sortedBy(LyricLine::timeMillis)
    if (timed.isEmpty()) return null
    return Lyrics(timed.joinToString("\n") { it.text }, timed, sourceOf(response))
}

internal fun parsePlainLyrics(response: JSONObject): Lyrics? {
    val shelf = findAll(response, "musicDescriptionShelfRenderer").filterIsInstance<JSONObject>().firstOrNull() ?: return null
    val text = shelf.optJSONObject("description")?.optJSONArray("runs")
        ?.let { runs -> (0 until runs.length()).joinToString("") { runs.optJSONObject(it)?.optString("text").orEmpty() } }
        ?.trim().orEmpty()
    if (text.isEmpty()) return null
    val source = shelf.optJSONObject("footer")?.optJSONArray("runs")?.optJSONObject(0)?.optString("text")
    return Lyrics(text, emptyList(), source?.takeIf(String::isNotBlank))
}
