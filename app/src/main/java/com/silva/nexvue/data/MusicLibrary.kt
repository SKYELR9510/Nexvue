package com.silva.nexvue.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class LocalPlaylist(val name: String, val tracks: List<Track>, val pinned: Boolean = false)

data class LibraryState(
    val favorites: List<Track> = emptyList(),
    val recent: List<Track> = emptyList(),
    val playlists: List<LocalPlaylist> = emptyList(),
    val searches: List<String> = emptyList(),
)

class MusicLibrary(context: Context) {
    private val preferences = context.getSharedPreferences("music_library", Context.MODE_PRIVATE)
    private val current = MutableStateFlow(restore())
    val state = current.asStateFlow()

    /** Se llama tras cada cambio con el JSON completo: alimenta la copia automática fuera de la app. */
    @Volatile var onChange: ((String) -> Unit)? = null

    /** Copia completa de la biblioteca en JSON. */
    fun export(): String = encodeLibrary(current.value)

    /** Mezcla una copia con lo que ya hay, sin borrar nada. Devuelve false si el archivo no es válido. */
    fun import(text: String): Boolean {
        val incoming = decodeLibrary(text) ?: return false
        change { mergeLibraries(it, incoming) }
        return true
    }

    fun record(track: Track) = change { library ->
        library.copy(recent = (listOf(track) + library.recent.filterNot { it.url == track.url }).take(60))
    }

    fun toggleFavorite(track: Track) = change { library ->
        val favorites = library.favorites
        library.copy(favorites = if (favorites.any { it.url == track.url }) {
            favorites.filterNot { it.url == track.url }
        } else {
            listOf(track) + favorites
        })
    }

    fun addToPlaylist(name: String, track: Track) {
        val title = name.trim()
        if (title.isBlank()) return
        change { library ->
            val existing = library.playlists.firstOrNull { it.name.equals(title, ignoreCase = true) }
            val updated = existing?.copy(tracks = (existing.tracks + track).distinctBy(Track::url))
            library.copy(playlists = if (updated == null) {
                library.playlists + LocalPlaylist(title, listOf(track))
            } else {
                library.playlists.map { if (it == existing) updated else it }
            })
        }
    }

    fun createPlaylist(name: String): Boolean = renamePlaylist(null, name)

    /** Guarda [tracks] como una lista nueva; si el nombre ya existe, usa «Nombre (2)», «Nombre (3)»… */
    fun saveAsPlaylist(name: String, tracks: List<Track>): String {
        val base = name.trim().take(70).ifBlank { "Mi lista" }
        var title = base
        change { library ->
            val taken = library.playlists.map { it.name.lowercase() }.toSet()
            var n = 2
            while (title.lowercase() in taken) title = "$base (${n++})"
            library.copy(playlists = library.playlists + LocalPlaylist(title, tracks.distinctBy(Track::url)))
        }
        return title
    }

    fun renamePlaylist(original: String?, name: String): Boolean {
        val title = name.trim()
        if (title.isEmpty() || title.length > 80) return false
        val playlists = current.value.playlists
        if (original != null && playlists.none { it.name == original }) return false
        if (playlists.any { it.name != original && it.name.equals(title, ignoreCase = true) }) return false
        change { library ->
            library.copy(playlists = if (original == null) {
                library.playlists + LocalPlaylist(title, emptyList())
            } else library.playlists.map { if (it.name == original) it.copy(name = title) else it })
        }
        return true
    }

    fun togglePlaylistPinned(name: String) = change { library ->
        library.copy(playlists = library.playlists.map { list ->
            if (list.name == name) list.copy(pinned = !list.pinned) else list
        })
    }

    fun removeFromPlaylist(name: String, url: String) = change { library ->
        library.copy(playlists = library.playlists.map { list ->
            if (list.name == name) list.copy(tracks = list.tracks.filterNot { it.url == url }) else list
        })
    }

    fun recordSearch(value: String) {
        val query = value.trim()
        if (query.isBlank()) return
        change { it.copy(searches = (listOf(query) + it.searches.filterNot { old ->
            old.equals(query, ignoreCase = true)
        }).take(12)) }
    }

    fun clearSearches() = change { it.copy(searches = emptyList()) }

    fun deletePlaylist(name: String) = change { library ->
        library.copy(playlists = library.playlists.filterNot { it.name == name })
    }

    private inline fun change(transform: (LibraryState) -> LibraryState) {
        val next = transform(current.value)
        current.value = next
        val json = encodeLibrary(next)
        preferences.edit().putString("state", json).apply()
        onChange?.invoke(json)
    }

    private fun restore(): LibraryState = decodeLibrary(preferences.getString("state", "{}") ?: "{}") ?: LibraryState()
}

internal fun encodeLibrary(state: LibraryState): String {
    val playlists = JSONArray()
    state.playlists.forEach {
        playlists.put(JSONObject().put("name", it.name).put("tracks", encode(it.tracks)).put("pinned", it.pinned))
    }
    return JSONObject()
        .put("app", "Nexvue")
        .put("format", 1)
        .put("favorites", encode(state.favorites))
        .put("recent", encode(state.recent))
        .put("playlists", playlists)
        .put("searches", JSONArray(state.searches))
        .toString()
}

/** null si el texto no es una copia de Nexvue. */
internal fun decodeLibrary(text: String): LibraryState? {
    val json = runCatching { JSONObject(text) }.getOrNull() ?: return null
    if (listOf("favorites", "recent", "playlists", "searches").none(json::has)) return if (json.length() == 0) LibraryState() else null
    val playlists = json.optJSONArray("playlists")
    val searches = json.optJSONArray("searches")
    return LibraryState(
        searches = List(searches?.length() ?: 0) { searches?.optString(it).orEmpty() }.filter { it.isNotBlank() },
        favorites = decode(json.optJSONArray("favorites")),
        recent = decode(json.optJSONArray("recent")),
        playlists = List(playlists?.length() ?: 0) { index -> playlists?.optJSONObject(index) }
            .mapNotNull { list ->
                val name = list?.optString("name").orEmpty()
                if (name.isBlank()) null else LocalPlaylist(name, decode(list?.optJSONArray("tracks")), list?.optBoolean("pinned") == true)
            },
    )
}

/** Une dos bibliotecas sin perder nada: lo actual va primero y se agregan los elementos que falten. */
internal fun mergeLibraries(current: LibraryState, incoming: LibraryState): LibraryState {
    fun tracks(a: List<Track>, b: List<Track>) = (a + b).distinctBy(Track::url)
    val playlists = current.playlists.map { list ->
        val other = incoming.playlists.firstOrNull { it.name.equals(list.name, ignoreCase = true) }
        if (other == null) list else list.copy(tracks = tracks(list.tracks, other.tracks), pinned = list.pinned || other.pinned)
    } + incoming.playlists.filter { list -> current.playlists.none { it.name.equals(list.name, ignoreCase = true) } }
    return LibraryState(
        favorites = tracks(current.favorites, incoming.favorites),
        recent = tracks(current.recent, incoming.recent).take(60),
        playlists = playlists,
        searches = (current.searches + incoming.searches).distinctBy { it.lowercase() }.take(12),
    )
}

private fun encode(tracks: List<Track>) = JSONArray().apply {
    tracks.forEach {
        put(JSONObject().put("url", it.url).put("title", it.title)
            .put("artist", it.artist).put("artwork", it.artwork))
    }
}

// Sin repetidos: las pantallas usan la dirección de la canción como clave, y una copia editada a mano
// o de una versión antigua podría traer la misma canción dos veces y cerrar la app al abrirla.
private fun decode(array: JSONArray?): List<Track> =
    List(array?.length() ?: 0) { index -> array?.optJSONObject(index) }.mapNotNull {
        val url = it?.optString("url").orEmpty()
        if (url.isBlank() || it == null) null else Track(
            url, it.optString("title"), it.optString("artist"),
            it.optString("artwork").takeIf(String::isNotBlank),
        )
    }.distinctBy(Track::url)

private const val MIX_LIMIT = 30

internal fun LibraryState.sessionMix(): List<Track> {
    val sources = listOf(favorites, recent, playlists.flatMap { it.tracks })
    return buildList {
        val seen = HashSet<String>()
        repeat(sources.maxOf { it.size }) { index ->
            sources.forEach { source ->
                source.getOrNull(index)?.let { if (seen.add(it.url)) add(it) }
            }
            if (size >= MIX_LIMIT) return@buildList
        }
    }.take(MIX_LIMIT)
}
