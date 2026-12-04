package com.silva.nexvue.playback

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import com.silva.nexvue.data.Track
import org.json.JSONArray
import org.json.JSONObject

/** Una canción de la cola tal como se guarda: su identificador (con modo video/descarga) y sus datos. */
internal data class SavedItem(val mediaId: String, val track: Track)

internal data class SavedQueue(
    val items: List<SavedItem>,
    val index: Int,
    val positionMs: Long,
    val shuffle: Boolean = false,
    val repeat: Int = Player.REPEAT_MODE_OFF,
)

internal fun encodeQueue(queue: SavedQueue): String {
    val items = JSONArray()
    queue.items.forEach { item ->
        items.put(JSONObject().put("id", item.mediaId).put("url", item.track.url).put("title", item.track.title)
            .put("artist", item.track.artist).put("artwork", item.track.artwork))
    }
    return JSONObject().put("items", items).put("index", queue.index).put("position", queue.positionMs)
        .put("shuffle", queue.shuffle).put("repeat", queue.repeat).toString()
}

/** null si no hay nada guardado o el texto no es válido. */
internal fun decodeQueue(text: String?): SavedQueue? {
    val json = runCatching { JSONObject(text ?: return null) }.getOrNull() ?: return null
    val array = json.optJSONArray("items") ?: return null
    val items = (0 until array.length()).mapNotNull { index ->
        val item = array.optJSONObject(index) ?: return@mapNotNull null
        val id = item.optString("id")
        val url = item.optString("url")
        if (id.isBlank() || url.isBlank()) null else SavedItem(id, Track(url, item.optString("title"),
            item.optString("artist"), item.optString("artwork").takeIf { it.isNotBlank() && !item.isNull("artwork") }))
    }
    if (items.isEmpty()) return null
    return SavedQueue(
        items = items,
        index = json.optInt("index").coerceIn(0, items.lastIndex),
        positionMs = json.optLong("position").coerceAtLeast(0L),
        shuffle = json.optBoolean("shuffle"),
        repeat = json.optInt("repeat", Player.REPEAT_MODE_OFF),
    )
}

/**
 * Recuerda la cola, la canción y el segundo exacto. Android puede cerrar el servicio de música mientras
 * está en pausa con la pantalla bloqueada; al volver, la reproducción continúa donde quedó.
 */
internal class PlaybackMemory(context: Context) {
    private val preferences = context.getSharedPreferences("playback_memory", Context.MODE_PRIVATE)

    fun save(player: Player) {
        val items = (0 until player.mediaItemCount).mapNotNull { index ->
            val item = player.getMediaItemAt(index)
            item.track()?.let { SavedItem(item.mediaId, it) }
        }
        if (items.isEmpty()) {
            preferences.edit().remove(KEY).apply()
            return
        }
        val queue = SavedQueue(items, player.currentMediaItemIndex.coerceIn(0, items.lastIndex),
            player.currentPosition.coerceAtLeast(0L), player.shuffleModeEnabled, player.repeatMode)
        preferences.edit().putString(KEY, encodeQueue(queue)).apply()
    }

    fun load(): SavedQueue? = decodeQueue(preferences.getString(KEY, null))

    private companion object {
        const val KEY = "queue"
    }
}

/** Vuelve a construir cada canción con su modo (audio/video, descarga) y carpeta de origen. */
internal fun SavedQueue.mediaItems(): List<MediaItem> = items.map { saved ->
    val bare = MediaItem.Builder().setMediaId(saved.mediaId).build()
    saved.track.mediaItem(bare.isVideo(), bare.isOffline(), bare.sourceFolder())
}
