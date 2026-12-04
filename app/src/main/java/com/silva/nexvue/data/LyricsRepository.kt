package com.silva.nexvue.data

import android.util.LruCache
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray

internal data class LyricLine(val timeMillis: Long, val text: String)
/** [source]: de dónde viene la letra (p. ej. «Fuente: Musixmatch»), si se conoce. */
internal data class Lyrics(val plain: String?, val timed: List<LyricLine>, val source: String? = null)

/** Un resultado de LRCLIB, ya leído del JSON. */
internal data class LyricsCandidate(
    val trackName: String,
    val artistName: String,
    val durationSec: Double,
    val instrumental: Boolean,
    val synced: String?,
    val plain: String?,
)

private val featuring = Regex("""\s*[\[(](?:feat|ft|with|con)\.?\s[^\])]*[\])]|\s+(?:feat|ft)\.?\s.*$""", RegexOption.IGNORE_CASE)

/** Clave de comparación de títulos: sin colaboraciones, acentos ni signos. */
internal fun lyricsTitleKey(title: String): String =
    title.replace(featuring, "").let(::fold).replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()

/**
 * Elige la letra de la misma canción: mismo título y algún artista en común. Prefiere la duración
 * parecida (±8 s) con letra sincronizada; si la versión dura distinto (video con intro, remasterización),
 * usa la más cercana, pero solo como texto, porque los tiempos no coincidirían.
 */
internal const val LRCLIB_SOURCE = "Fuente: LRCLIB"

internal fun pickLyrics(candidates: List<LyricsCandidate>, title: String, artist: String, durationMs: Long): Lyrics? {
    val titleKey = lyricsTitleKey(title)
    val artists = artistNames(artist).map { it.replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim() }
    if (titleKey.isEmpty()) return null
    val same = candidates.filter { candidate ->
        !candidate.instrumental && lyricsTitleKey(candidate.trackName) == titleKey &&
            (artists.isEmpty() || artistNames(candidate.artistName).map { it.replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim() }
                .any { name -> artists.any { it == name || (it.length >= 3 && (it in name || name in it)) } })
    }
    if (same.isEmpty()) return null
    val seconds = durationMs / 1000.0
    fun gap(candidate: LyricsCandidate) = if (durationMs <= 0) 0.0 else kotlin.math.abs(candidate.durationSec - seconds)
    val close = same.filter { gap(it) <= 8 }
    val chosen = close.firstOrNull { !it.synced.isNullOrBlank() } ?: close.firstOrNull()
    if (chosen != null) {
        val timed = parseTimed(chosen.synced.orEmpty())
        val plain = chosen.plain?.takeIf(String::isNotBlank)
        return if (timed.isEmpty() && plain == null) null else Lyrics(plain, timed, LRCLIB_SOURCE)
    }
    val nearest = same.minBy(::gap)
    val plain = nearest.plain?.takeIf(String::isNotBlank)
        ?: parseTimed(nearest.synced.orEmpty()).joinToString("\n") { it.text }.takeIf(String::isNotBlank)
    return plain?.let { Lyrics(it, emptyList(), LRCLIB_SOURCE) }
}

/** La primera letra sincronizada; si ninguna tiene tiempos, la primera que exista. */
internal fun preferSynced(vararg options: Lyrics?): Lyrics? =
    options.firstOrNull { it?.timed?.isNotEmpty() == true } ?: options.firstOrNull { it != null }

internal object LyricsRepository {
    private val client = OkHttpClient.Builder().callTimeout(12, java.util.concurrent.TimeUnit.SECONDS).build()
    private val cache = LruCache<String, Lyrics>(24)
    private val youtubeMusic = YouTubeMusicLyrics(client)

    suspend fun lookup(track: Track, durationMs: Long): Lyrics? = withContext(Dispatchers.IO) {
        val key = "${track.url}:${durationMs / 1000}"
        cache.get(key)?.let { return@withContext it }
        // Título legible: sin «Artista - » delante ni etiquetas como (Video Oficial).
        val title = track.shownTitle.trim()
        val artist = track.shownArtist.trim()
        // Siempre gana una letra sincronizada: 1. YouTube Music (la de este video), 2. LRCLIB.
        // El texto sin tiempos solo se usa si ninguna fuente tiene la versión sincronizada.
        val official = videoId(track.url)?.let { id ->
            try {
                youtubeMusic.lookup(id)
            } catch (_: IOException) {
                null
            } catch (_: org.json.JSONException) {
                null
            }
        }
        if (official?.timed?.isNotEmpty() == true) return@withContext official.also { cache.put(key, it) }
        val community = if (title.isEmpty()) null else try {
            val strict = if (artist.isEmpty()) null else pickLyrics(search {
                addQueryParameter("track_name", title.replace(featuring, ""))
                addQueryParameter("artist_name", artist)
            }, title, artist, durationMs)
            if (strict?.timed?.isNotEmpty() == true) strict
            else preferSynced(strict, pickLyrics(
                search { addQueryParameter("q", "${title.replace(featuring, "")} $artist".trim()) }, title, artist, durationMs))
        } catch (error: IOException) {
            if (official == null) throw error else null
        }
        preferSynced(official, community)?.also { cache.put(key, it) }
    }

    private fun search(query: HttpUrl.Builder.() -> Unit): List<LyricsCandidate> {
        val url = "https://lrclib.net/api/search".toHttpUrl().newBuilder().apply(query).build()
        val request = Request.Builder().url(url)
            .header("User-Agent", "Nexvue (https://github.com/SKYELR9510/Nexvue)")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("LRCLIB HTTP ${response.code}")
            val results = JSONArray(response.body?.string() ?: throw IOException("Respuesta vacía"))
            return (0 until results.length()).mapNotNull(results::optJSONObject).map {
                LyricsCandidate(
                    trackName = it.optString("trackName"),
                    artistName = it.optString("artistName"),
                    durationSec = it.optDouble("duration", 0.0),
                    instrumental = it.optBoolean("instrumental"),
                    synced = if (it.isNull("syncedLyrics")) null else it.optString("syncedLyrics"),
                    plain = if (it.isNull("plainLyrics")) null else it.optString("plainLyrics"),
                )
            }
        }
    }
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

