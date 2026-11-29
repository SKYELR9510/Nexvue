package com.silva.nexvue.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class LocalPlaylist(val name: String, val tracks: List<Track>)

data class LibraryState(
    val favorites: List<Track> = emptyList(),
    val recent: List<Track> = emptyList(),
    val playlists: List<LocalPlaylist> = emptyList(),
)

class MusicLibrary(context: Context) {
    private val preferences = context.getSharedPreferences("music_library", Context.MODE_PRIVATE)
    private val current = MutableStateFlow(restore())
    val state = current.asStateFlow()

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

    fun deletePlaylist(name: String) = change { library ->
        library.copy(playlists = library.playlists.filterNot { it.name == name })
    }

    private inline fun change(transform: (LibraryState) -> LibraryState) {
        val next = transform(current.value)
        current.value = next
        val playlists = JSONArray()
        next.playlists.forEach {
            playlists.put(JSONObject().put("name", it.name).put("tracks", encode(it.tracks)))
        }
        val json = JSONObject()
            .put("favorites", encode(next.favorites))
            .put("recent", encode(next.recent))
            .put("playlists", playlists)
        preferences.edit().putString("state", json.toString()).apply()
    }

    private fun restore(): LibraryState {
        val json = runCatching { JSONObject(preferences.getString("state", "{}") ?: "{}") }
            .getOrDefault(JSONObject())
        val playlists = json.optJSONArray("playlists")
        return LibraryState(
            favorites = decode(json.optJSONArray("favorites")),
            recent = decode(json.optJSONArray("recent")),
            playlists = List(playlists?.length() ?: 0) { index -> playlists?.optJSONObject(index) }
                .mapNotNull { list ->
                    val name = list?.optString("name").orEmpty()
                    if (name.isBlank()) null else LocalPlaylist(name, decode(list?.optJSONArray("tracks")))
                },
        )
    }

    private fun encode(tracks: List<Track>) = JSONArray().apply {
        tracks.forEach {
            put(JSONObject().put("url", it.url).put("title", it.title)
                .put("artist", it.artist).put("artwork", it.artwork))
        }
    }

    private fun decode(array: JSONArray?): List<Track> =
        List(array?.length() ?: 0) { index -> array?.optJSONObject(index) }.mapNotNull {
            val url = it?.optString("url").orEmpty()
            if (url.isBlank() || it == null) null else Track(
                url, it.optString("title"), it.optString("artist"),
                it.optString("artwork").takeIf(String::isNotBlank),
            )
        }
}
