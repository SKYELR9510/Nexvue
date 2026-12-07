package com.silva.nexvue.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.exp

/** Franjas del día: 0 madrugada (0–6 h), 1 mañana (6–12 h), 2 tarde (12–19 h), 3 noche (19–24 h). */
internal fun daypart(hour: Int) = when (hour) {
    in 0..5 -> 0
    in 6..11 -> 1
    in 12..18 -> 2
    else -> 3
}

internal data class PlayStat(
    val track: Track,
    val plays: Int,
    val first: Long,
    val last: Long,
    /** Reproducciones por franja del día (ver [daypart]). */
    val dayparts: List<Int> = listOf(0, 0, 0, 0),
)

internal data class ListeningState(
    val songs: List<PlayStat> = emptyList(),
    /** Segundos escuchados por día (yyyy-MM-dd). */
    val days: Map<String, Long> = emptyMap(),
)

/** Álbum creado automáticamente con lo que escuchas. */
internal data class AutoAlbum(val id: String, val title: String, val subtitle: String, val tracks: List<Track>)

private val dayFormat get() = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT)

/** Registra una reproducción (cuenta cuando se escucharon al menos 30 s de la canción). */
internal fun ListeningState.withPlay(track: Track, now: Long, hour: Int): ListeningState {
    val old = songs.firstOrNull { it.track.url == track.url }
    val parts = (old?.dayparts ?: listOf(0, 0, 0, 0)).toMutableList().also { it[daypart(hour)]++ }
    val updated = PlayStat(track, (old?.plays ?: 0) + 1, old?.first ?: now, now, parts)
    return copy(songs = (listOf(updated) + songs.filterNot { it.track.url == track.url }).take(500))
}

/** Suma tiempo escuchado al día de [now]; conserva 60 días. */
internal fun ListeningState.withListening(seconds: Long, now: Long): ListeningState {
    val day = dayFormat.format(Date(now))
    val merged = days + (day to (days[day] ?: 0L) + seconds)
    return copy(days = merged.entries.sortedByDescending { it.key }.take(60).associate { it.key to it.value })
}

/** Segundos escuchados en los últimos 7 días. */
internal fun ListeningState.weekSeconds(now: Long): Long {
    val calendar = Calendar.getInstance().apply { timeInMillis = now }
    val keys = (0 until 7).map {
        dayFormat.format(calendar.time).also { calendar.add(Calendar.DAY_OF_YEAR, -1) }
    }
    return keys.sumOf { days[it] ?: 0L }
}

/** Afinidad actual con una canción: muchas escuchas y recientes pesan más (vida media ≈ 3 semanas). */
private fun PlayStat.score(now: Long): Double {
    val ageDays = (now - last).coerceAtLeast(0L) / TimeUnit.DAYS.toMillis(1).toDouble()
    return plays * exp(-ageDays / 30.0)
}

private fun artistKey(track: Track) = artistNames(track.artist).firstOrNull()

/**
 * Álbumes automáticos a partir de tu historial de escucha. Cada uno necesita suficientes canciones para
 * tener sentido; con poco historial aparecen menos.
 */
internal fun buildAutoAlbums(state: ListeningState, now: Long, hour: Int): List<AutoAlbum> {
    val day = TimeUnit.DAYS.toMillis(1)
    val songs = state.songs
    val albums = mutableListOf<AutoAlbum>()
    val byScore = songs.sortedByDescending { it.score(now) }

    val repeat = byScore.filter { it.plays >= 2 }.take(30).map { it.track }
    if (repeat.size >= 5) albums += AutoAlbum("repeat", "En repetición", "Lo que más suena en tu NEXVUE", repeat)

    val part = daypart(hour)
    val partName = listOf("madrugadas", "mañanas", "tardes", "noches")[part]
    val moment = songs.filter { it.dayparts.getOrElse(part) { 0 } > 0 }
        .sortedByDescending { it.dayparts[part] * 2 + it.score(now) }.take(30).map { it.track }
    if (moment.size >= 5) albums += AutoAlbum("daypart-$part", "Para tus $partName", "Lo que escuchas a esta hora", moment)

    // Un álbum por cada artista que más escuchas, con al menos 4 canciones distintas suyas.
    byScore.groupBy { artistKey(it.track) }
        .filterKeys { it != null }
        .entries.sortedByDescending { (_, list) -> list.sumOf { it.score(now) } }
        .filter { it.value.size >= 4 }
        .take(4)
        .forEach { (key, list) ->
            val name = list.first().track.shownArtist
            albums += AutoAlbum("artist-$key", "Lo mejor de $name", "${list.size} canciones que escuchas",
                list.map { it.track }.take(40))
        }

    val discoveries = songs.filter { now - it.first <= 14 * day }.sortedByDescending { it.first }.take(30).map { it.track }
    if (discoveries.size >= 5) albums += AutoAlbum("new", "Descubrimientos recientes", "Lo nuevo de las últimas dos semanas", discoveries)

    val forgotten = songs.filter { it.plays >= 3 && now - it.last > 21 * day }
        .sortedByDescending { it.plays }.take(30).map { it.track }
    if (forgotten.size >= 5) albums += AutoAlbum("forgotten", "Joyas olvidadas", "Te gustaban y hace tiempo no suenan", forgotten)

    return albums
}

internal fun encodeListening(state: ListeningState): String = JSONObject()
    .put("songs", JSONArray().apply {
        state.songs.forEach { s ->
            put(JSONObject().put("url", s.track.url).put("title", s.track.title).put("artist", s.track.artist)
                .put("artwork", s.track.artwork ?: "").put("plays", s.plays).put("first", s.first).put("last", s.last)
                .put("parts", JSONArray(s.dayparts)))
        }
    })
    .put("days", JSONObject().apply { state.days.forEach { (k, v) -> put(k, v) } })
    .toString()

internal fun decodeListening(text: String): ListeningState = runCatching {
    val json = JSONObject(text)
    val songs = json.optJSONArray("songs") ?: JSONArray()
    val days = json.optJSONObject("days") ?: JSONObject()
    ListeningState(
        (0 until songs.length()).mapNotNull { i ->
            val s = songs.optJSONObject(i) ?: return@mapNotNull null
            val parts = s.optJSONArray("parts")
            PlayStat(
                Track(s.optString("url"), s.optString("title"), s.optString("artist"), s.optString("artwork").ifBlank { null }),
                s.optInt("plays"), s.optLong("first"), s.optLong("last"),
                (0 until 4).map { parts?.optInt(it) ?: 0 },
            ).takeIf { it.track.url.isNotBlank() }
        },
        days.keys().asSequence().associateWith { days.optLong(it) },
    )
}.getOrDefault(ListeningState())

/** Historial de escucha (cuántas veces, cuándo y a qué hora), guardado en el teléfono. */
internal class ListeningStats(context: Context) {
    private val preferences = context.getSharedPreferences("listening_stats", Context.MODE_PRIVATE)
    private val current = MutableStateFlow(preferences.getString("state", null)?.let(::decodeListening) ?: ListeningState())
    val state = current.asStateFlow()

    fun play(track: Track, now: Long = System.currentTimeMillis()) =
        change { it.withPlay(track, now, Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.HOUR_OF_DAY)) }

    fun listened(seconds: Long, now: Long = System.currentTimeMillis()) = change { it.withListening(seconds, now) }

    @Synchronized
    private fun change(update: (ListeningState) -> ListeningState) {
        current.value = update(current.value)
        preferences.edit().putString("state", encodeListening(current.value)).apply()
    }
}
