package com.silva.nexvue

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.silva.nexvue.data.HomeCatalog
import com.silva.nexvue.data.loadHomeCatalog
import com.silva.nexvue.data.MusicCatalog
import com.silva.nexvue.data.MusicFilter
import com.silva.nexvue.data.MusicResult
import com.silva.nexvue.data.SearchPage
import com.silva.nexvue.data.Track
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MusicViewModel : ViewModel() {
    var query by mutableStateOf("")
    var filter by mutableStateOf(MusicFilter.SONGS)
        private set
    var results by mutableStateOf<List<MusicResult>>(emptyList())
        private set
    var collection by mutableStateOf<MusicResult.Collection?>(null)
        private set
    var collectionFilter by mutableStateOf(MusicFilter.PLAYLISTS)
        private set
    var collectionTracks by mutableStateOf<List<Track>>(emptyList())
        private set
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var searched by mutableStateOf(false)
        private set
    var hasNext by mutableStateOf(false)
        private set
    private var next: (suspend () -> SearchPage)? = null
    private var request: Job? = null

    internal var home by mutableStateOf<HomeCatalog?>(null)
        private set
    internal var homeBusy by mutableStateOf(false)
        private set
    private var homeLoadedAt: Long? = null

    internal fun refreshHome(force: Boolean = false) {
        if (homeBusy) return
        if (!force && homeLoadedAt?.let { SystemClock.elapsedRealtime() - it < 15 * 60_000 } == true) return
        homeBusy = true
        viewModelScope.launch {
            try {
                val catalog = loadHomeCatalog()
                val previous = home
                home = HomeCatalog(
                    catalog.songs.ifEmpty { previous?.songs.orEmpty() },
                    catalog.artists.ifEmpty { previous?.artists.orEmpty() },
                    catalog.albums.ifEmpty { previous?.albums.orEmpty() },
                    catalog.playlists.ifEmpty { previous?.playlists.orEmpty() },
                    catalog.videos.ifEmpty { previous?.videos.orEmpty() },
                    catalog.charts.ifEmpty { previous?.charts.orEmpty() },
                    catalog.releases.ifEmpty { previous?.releases.orEmpty() },
                )
                // Si no llegó nada (sin conexión), se vuelve a intentar al regresar a Inicio
                // en lugar de esperar 15 minutos con las estanterías vacías.
                homeLoadedAt = if (home?.isEmpty == false) SystemClock.elapsedRealtime() else null
            } finally {
                homeBusy = false
            }
        }
    }


    fun clearSearch() {
        request?.cancel()
        query = ""
        collection = null
        results = emptyList()
        next = null
        hasNext = false
        searched = false
        busy = false
        error = null
    }

    fun search(selected: MusicFilter = filter) {
        filter = selected
        val term = query.trim()
        if (term.isEmpty()) return
        collection = null
        results = emptyList()
        next = null
        hasNext = false
        searched = true
        load("No se pudo completar la búsqueda.") {
            applyPage(MusicCatalog.search(term, selected))
        }
    }

    fun more() {
        val loader = next ?: return
        load("No se pudo cargar la siguiente página.") { applyPage(loader()) }
    }

    fun open(result: MusicResult.Collection, kind: MusicFilter = filter) {
        collection = result
        collectionFilter = kind
        collectionTracks = emptyList()
        load("No se pudo abrir «${result.title}».") {
            collectionTracks = MusicCatalog.tracks(result)
        }
    }

    fun closeCollection() {
        request?.cancel()
        collection = null
        busy = false
        error = null
    }

    private fun applyPage(page: SearchPage) {
        results = (results + page.items).distinct()
        next = page.next
        hasNext = next != null
    }

    private fun load(message: String, action: suspend () -> Unit) {
        request?.cancel()
        request = viewModelScope.launch {
            busy = true
            error = null
            try {
                action()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                error = message
            } finally {
                if (isActive) busy = false
            }
        }
    }
}
