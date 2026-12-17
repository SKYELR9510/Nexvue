package com.silva.nexvue.data

import android.content.Context
import android.content.SharedPreferences
import android.telephony.TelephonyManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/** Artista de la clasificación: puesto y si sube (1), baja (-1) o se mantiene (0). */
internal data class ChartArtist(val name: String, val url: String, val artwork: String?, val rank: Int, val movement: Int)

/** Clasificaciones del día de YouTube Music para un país. */
internal data class DailyCharts(
    val day: String,
    val country: String,
    val fetchedAt: Long,
    val trending: List<Track> = emptyList(),
    val daily: List<Track> = emptyList(),
    val artists: List<ChartArtist> = emptyList(),
) {
    val isEmpty get() = trending.isEmpty() && daily.isEmpty() && artists.isEmpty()
}

/** Lista de la página de clasificaciones: título y browseId (VL…). */
internal data class ChartPlaylist(val title: String, val browseId: String)

private fun texts(column: JSONObject?): String =
    column?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")?.optJSONObject("text")?.optJSONArray("runs")
        ?.let { runs -> (0 until runs.length()).joinToString("") { runs.optJSONObject(it)?.optString("text").orEmpty() } }
        .orEmpty()

private fun bestThumbnail(renderer: JSONObject?): String? {
    val list = renderer?.optJSONObject("musicThumbnailRenderer")?.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
        ?: return null
    return list.optJSONObject(list.length() - 1)?.optString("url")?.takeIf(String::isNotBlank)
}

private fun forEachKey(node: Any?, key: String, action: (JSONObject) -> Unit) {
    when (node) {
        is JSONObject -> node.keys().forEach { k ->
            val value = node.opt(k)
            if (k == key && value is JSONObject) action(value)
            forEachKey(value, key, action)
        }
        is JSONArray -> for (i in 0 until node.length()) forEachKey(node.opt(i), key, action)
    }
}

/** Listas destacadas de la página de clasificaciones (tendencias, top diario, top 100…). */
internal fun parseChartPlaylists(charts: JSONObject): List<ChartPlaylist> {
    val out = mutableListOf<ChartPlaylist>()
    forEachKey(charts, "musicTwoRowItemRenderer") { item ->
        val run = item.optJSONObject("title")?.optJSONArray("runs")?.optJSONObject(0) ?: return@forEachKey
        val id = run.optJSONObject("navigationEndpoint")?.optJSONObject("browseEndpoint")?.optString("browseId").orEmpty()
        if (id.startsWith("VL")) out += ChartPlaylist(run.optString("text").replace(' ', ' '), id)
    }
    return out.distinctBy(ChartPlaylist::browseId)
}

/** Artistas en tendencia, en orden de puesto. */
internal fun parseChartArtists(charts: JSONObject): List<ChartArtist> {
    val out = mutableListOf<ChartArtist>()
    forEachKey(charts, "musicResponsiveListItemRenderer") { item ->
        val id = item.optJSONObject("navigationEndpoint")?.optJSONObject("browseEndpoint")?.optString("browseId").orEmpty()
        if (!id.startsWith("UC")) return@forEachKey
        val index = item.optJSONObject("customIndexColumn")?.optJSONObject("musicCustomIndexColumnRenderer")
        val rank = index?.optJSONObject("text")?.optJSONArray("runs")?.optJSONObject(0)?.optString("text")?.toIntOrNull()
            ?: (out.size + 1)
        val movement = when (index?.optJSONObject("icon")?.optString("iconType")) {
            "ARROW_CHART_UP" -> 1
            "ARROW_CHART_DOWN" -> -1
            else -> 0
        }
        val name = texts(item.optJSONArray("flexColumns")?.optJSONObject(0))
        if (name.isNotBlank()) out += ChartArtist(name, "https://www.youtube.com/channel/$id",
            bestThumbnail(item.optJSONObject("thumbnail"))?.let(::sharpArtwork), rank, movement)
    }
    return out.distinctBy(ChartArtist::url).sortedBy(ChartArtist::rank)
}

/** Canciones de una lista de YouTube Music (respuesta de browse VL…). */
internal fun parseChartTracks(playlist: JSONObject): List<Track> {
    val out = mutableListOf<Track>()
    forEachKey(playlist, "musicResponsiveListItemRenderer") { item ->
        val videoId = item.optJSONObject("playlistItemData")?.optString("videoId")?.takeIf(String::isNotBlank)
            ?: return@forEachKey
        val columns = item.optJSONArray("flexColumns")
        val title = texts(columns?.optJSONObject(0))
        if (title.isBlank()) return@forEachKey
        out += Track("https://www.youtube.com/watch?v=$videoId", title, texts(columns?.optJSONObject(1)),
            "https://i.ytimg.com/vi/$videoId/hqdefault.jpg")
    }
    return out.distinctBy(Track::url)
}

internal fun encodeCharts(charts: DailyCharts): String = JSONObject()
    .put("day", charts.day).put("country", charts.country).put("fetchedAt", charts.fetchedAt)
    .put("trending", tracksJson(charts.trending)).put("daily", tracksJson(charts.daily))
    .put("artists", JSONArray().apply {
        charts.artists.forEach {
            put(JSONObject().put("name", it.name).put("url", it.url).put("artwork", it.artwork ?: "")
                .put("rank", it.rank).put("movement", it.movement))
        }
    })
    .toString()

internal fun decodeCharts(text: String): DailyCharts? = runCatching {
    val json = JSONObject(text)
    val artists = json.optJSONArray("artists") ?: JSONArray()
    DailyCharts(
        json.getString("day"), json.getString("country"), json.optLong("fetchedAt"),
        tracksFrom(json.optJSONArray("trending")), tracksFrom(json.optJSONArray("daily")),
        (0 until artists.length()).mapNotNull { i ->
            val a = artists.optJSONObject(i) ?: return@mapNotNull null
            ChartArtist(a.optString("name"), a.optString("url"), a.optString("artwork").ifBlank { null },
                a.optInt("rank"), a.optInt("movement"))
        },
    )
}.getOrNull()

private fun tracksJson(tracks: List<Track>) = JSONArray().apply {
    tracks.forEach { put(JSONObject().put("url", it.url).put("title", it.title).put("artist", it.artist).put("artwork", it.artwork ?: "")) }
}

private fun tracksFrom(array: JSONArray?): List<Track> = (0 until (array?.length() ?: 0)).mapNotNull { i ->
    val t = array?.optJSONObject(i) ?: return@mapNotNull null
    Track(t.optString("url"), t.optString("title"), t.optString("artist"), t.optString("artwork").ifBlank { null })
        .takeIf { it.url.isNotBlank() && it.title.isNotBlank() }
}

/** Países con clasificaciones propias en YouTube Music («ZZ» es la clasificación mundial). */
internal val chartCountries = listOf(
    "ZZ", "AR", "BO", "BR", "CL", "CO", "CR", "EC", "SV", "ES", "US", "GT", "HN", "MX", "NI", "PA", "PY", "PE",
    "DO", "UY", "DE", "CA", "FR", "IT", "PT", "GB",
)

/**
 * País de las tendencias: el que eligió la persona; si no eligió, el de su SIM o red móvil (más fiable que
 * el idioma del teléfono, que suele ser «español (Estados Unidos)»); después el del idioma; si ese país no
 * tiene clasificación propia, la mundial.
 */
internal fun pickChartCountry(chosen: String?, sim: String?, network: String?, locale: String?): String {
    chosen?.uppercase()?.takeIf { it in chartCountries }?.let { return it }
    return listOf(sim, network, locale).map { it.orEmpty().uppercase() }.firstOrNull { it.length == 2 }
        ?.takeIf { it in chartCountries } ?: "ZZ"
}

/** ¿Toca actualizar? Un día nuevo siempre; dentro del mismo día, cada 6 horas. */
internal fun chartsStale(charts: DailyCharts?, today: String, country: String, now: Long): Boolean =
    charts == null || charts.isEmpty || charts.day != today || charts.country != country ||
        now - charts.fetchedAt > TimeUnit.HOURS.toMillis(6)

/**
 * Tendencias del día (YouTube Music, sección «Listas»): las 20 tendencias, el top diario y los artistas
 * principales del país del teléfono. Se guardan para abrir Inicio al instante y se renuevan cada día.
 */
internal object MusicCharts {
    private var store: SharedPreferences? = null
    private val current = MutableStateFlow<DailyCharts?>(null)
    val state = current.asStateFlow()
    private val busy = MutableStateFlow(false)
    /** Hay una actualización en curso (para mostrar el esqueleto mientras llegan las de otro país). */
    val loading = busy.asStateFlow()
    private var detected = "ZZ"
    private val selected = MutableStateFlow("ZZ")
    /** País elegido para las tendencias. */
    val countryState = selected.asStateFlow()
    /** ¿La persona eligió el país, o se detectó solo? */
    val chosenByUser: Boolean get() = store?.getString("country", null) != null
    private val lock = Mutex()
    private val client = OkHttpClient.Builder().callTimeout(20, TimeUnit.SECONDS).build()

    fun init(context: Context) {
        if (store != null) return
        store = context.getSharedPreferences("music_charts", Context.MODE_PRIVATE)
        val phone = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        detected = pickChartCountry(null, runCatching { phone?.simCountryIso }.getOrNull(),
            runCatching { phone?.networkCountryIso }.getOrNull(), Locale.getDefault().country)
        selected.value = pickChartCountry(store?.getString("country", null), null, null, detected)
        // Lo guardado de otro país no se muestra ni un instante.
        current.value = store?.getString("charts", null)?.let(::decodeCharts)?.takeIf { it.country == selected.value }
    }

    val country: String get() = selected.value

    /** Cambia el país de las tendencias; [code] null vuelve a la detección automática. */
    fun choose(code: String?) {
        store?.edit()?.apply { if (code == null) remove("country") else putString("country", code) }?.apply()
        selected.value = pickChartCountry(code, null, null, detected)
        if (current.value?.country != selected.value) current.value = null
    }

    fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())

    /** Nombre del país para mostrar («Perú»), o «el mundo» para la clasificación global. */
    fun countryName(code: String): String =
        if (code == "ZZ") "el mundo" else Locale("", code).getDisplayCountry(Locale("es")).ifBlank { code }

    suspend fun refresh(force: Boolean = false) = lock.withLock {
        val country = country
        if (!force && !chartsStale(current.value, today(), country, System.currentTimeMillis())) return@withLock
        busy.value = true
        val fresh = try {
            runCatching { withContext(Dispatchers.IO) { load(country) } }.getOrNull()
        } finally {
            busy.value = false
        }
        // Si mientras tanto se eligió otro país, esta respuesta ya no sirve.
        if (fresh != null && !fresh.isEmpty && fresh.country == selected.value) {
            current.value = fresh
            store?.edit()?.putString("charts", encodeCharts(fresh))?.apply()
        }
    }

    private fun load(country: String): DailyCharts {
        val page = call(JSONObject().put("browseId", "FEmusic_charts")
            .put("formData", JSONObject().put("selectedValues", JSONArray().put(country))), country)
        val lists = parseChartPlaylists(page)
        fun tracksOf(match: (String) -> Boolean): List<Track> = lists.firstOrNull { match(it.title.lowercase()) }
            ?.let { list -> runCatching { parseChartTracks(call(JSONObject().put("browseId", list.browseId), country)) }.getOrNull() }
            .orEmpty()
        val trending = tracksOf { "tendencia" in it || "trending" in it }
        val daily = tracksOf { "diario" in it || "daily" in it }.ifEmpty { tracksOf { "100" in it } }
        // La clasificación mundial no tiene «20 tendencias»: se usan los primeros del top diario.
        return DailyCharts(today(), country, System.currentTimeMillis(), trending.ifEmpty { daily.take(20) },
            daily.take(50), parseChartArtists(page).take(20))
    }

    private fun call(body: JSONObject, country: String): JSONObject {
        body.put("context", JSONObject().put("client", JSONObject()
            .put("clientName", "WEB_REMIX").put("clientVersion", "1.20241127.01.00")
            .put("hl", Locale.getDefault().language.ifBlank { "es" }).put("gl", if (country == "ZZ") "US" else country)))
        val request = Request.Builder()
            .url("https://music.youtube.com/youtubei/v1/browse?prettyPrint=false")
            .header("Origin", "https://music.youtube.com")
            .header("User-Agent", "Mozilla/5.0")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("YouTube Music HTTP ${response.code}")
            return JSONObject(response.body?.string() ?: throw IOException("Respuesta vacía"))
        }
    }
}
