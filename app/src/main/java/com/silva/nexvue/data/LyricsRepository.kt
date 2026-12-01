package com.silva.nexvue.data

import android.util.LruCache
import java.io.IOException
import java.text.Normalizer
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray

internal data class LyricLine(val timeMillis: Long, val text: String)
internal data class Lyrics(val plain: String?, val timed: List<LyricLine>)

internal object LyricsRepository {
    private val client = OkHttpClient.Builder().callTimeout(12, java.util.concurrent.TimeUnit.SECONDS).build()
    private val cache = LruCache<String, Lyrics>(24)
    private val searchableSuffix = Regex("""\s*[-–]\s*Topic$""", RegexOption.IGNORE_CASE)
    private val videoLabel = Regex("""\s*[\[(](?:official\s+(?:music\s+)?video|official audio|video oficial|audio oficial|lyric video)[\])]\s*$""", RegexOption.IGNORE_CASE)

    suspend fun lookup(track: Track, durationMs: Long): Lyrics? = withContext(Dispatchers.IO) {
        val key = "${track.url}:${durationMs / 1000}"
        cache.get(key)?.let { return@withContext it }
        val title = track.title.replace(videoLabel, "").trim()
        val artist = track.artist.replace(searchableSuffix, "").trim()
        if (title.isEmpty() || artist.isEmpty()) return@withContext null
        val titleKey = normalized(title)
        val artistKey = normalized(artist)
        val url = "https://lrclib.net/api/search".toHttpUrl().newBuilder()
            .addQueryParameter("track_name", title)
            .addQueryParameter("artist_name", artist)
            .build()
        val request = Request.Builder().url(url)
            .header("User-Agent", "Nexvue v0.7.0 (https://github.com/SKYELR9510/Nexvue)")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("LRCLIB HTTP ${response.code}")
            val body = response.body ?: throw IOException("Respuesta vacía")
            val results = JSONArray(body.string())
            val matches = (0 until results.length()).mapNotNull(results::optJSONObject).filter {
                !it.optBoolean("instrumental") &&
                    normalized(it.optString("trackName")) == titleKey &&
                    artistMatches(it.optString("artistName"), artistKey) &&
                    (durationMs <= 0 || kotlin.math.abs(it.optDouble("duration", 0.0) - durationMs / 1000.0) <= 8)
            }
            val match = matches.firstOrNull { !it.isNull("syncedLyrics") } ?: matches.firstOrNull()
                ?: return@withContext null
            val timed = parseTimed(match.optString("syncedLyrics", ""))
            val plain = match.optString("plainLyrics", "").takeIf { !match.isNull("plainLyrics") && it.isNotBlank() }
            if (timed.isEmpty() && plain == null) return@withContext null
            Lyrics(plain, timed).also { cache.put(key, it) }
        }
    }

    private fun artistMatches(candidate: String, artist: String): Boolean =
        normalized(candidate) == artist ||
            candidate.split(',', '/').map(::normalized).all { it == artist }

    private fun normalized(value: String): String =
        Normalizer.normalize(value, Normalizer.Form.NFD)
            .lowercase(Locale.ROOT).replace(Regex("\\p{M}"), "")
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()
}

private val timestamp = Regex("""\[(\d+):(\d{2})(?:[.:](\d{1,3}))?\]""")

internal fun parseTimed(lrc: String): List<LyricLine> =
    lrc.lineSequence().flatMap { line ->
        val text = timestamp.replace(line, "").trim()
        if (text.isBlank()) emptySequence() else timestamp.findAll(line).mapNotNull {
            val minutes = it.groupValues[1].toLongOrNull() ?: return@mapNotNull null
            val seconds = it.groupValues[2].toLong()
            val millis = it.groupValues[3].padEnd(3, '0').toLong()
            if (minutes > 1440 || seconds >= 60) null
            else LyricLine(minutes * 60_000 + seconds * 1000 + millis, text)
        }
    }.distinct().sortedBy { it.timeMillis }.toList()

