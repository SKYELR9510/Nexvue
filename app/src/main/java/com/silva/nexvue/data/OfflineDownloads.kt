package com.silva.nexvue.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.silva.nexvue.playback.MusicStreams
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Request
import okhttp3.Response
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.stream.StreamInfo
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

data class OfflineTrack(val track: Track, val bytes: Long)
data class OfflineProgress(val track: Track, val percent: Int?)
data class OfflineState(
    val ready: List<OfflineTrack> = emptyList(),
    val active: List<OfflineProgress> = emptyList(),
    val message: String? = null,
    /** Falso mientras se lee el almacenamiento al iniciar; evita mostrar «sin descargas» por un instante. */
    val loaded: Boolean = false,
)

/** Completed files are published by renaming their directory on the same filesystem. */
class OfflineDownloads(context: Context) {
    private val policies = context.getSharedPreferences("download_settings", Context.MODE_PRIVATE)
    private val networks = context.getSystemService(ConnectivityManager::class.java)
    private val wifiSetting = MutableStateFlow(policies.getBoolean("wifi_only", false))
    val wifiOnly = wifiSetting.asStateFlow()

    fun setWifiOnly(value: Boolean) {
        policies.edit().putBoolean("wifi_only", value).apply()
        wifiSetting.value = value
    }

    private val root = File(context.filesDir, "offline")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val downloadSlots = Semaphore(2)
    private val jobs = mutableMapOf<String, Job>()
    private val requests = ConcurrentHashMap<String, Call>()
    private val current = MutableStateFlow(OfflineState())
    val state = current.asStateFlow()

    private val loadSaved = scope.launch {
        val existing = withContext(Dispatchers.IO) {
            val folders = root.listFiles().orEmpty()
            folders.filter { it.name.endsWith(".part") || it.name.endsWith(".deleted") }
                .forEach { it.deleteRecursively() }
            folders.mapNotNull(::readTrack).sortedByDescending { directory(it.track.url).lastModified() }
        }
        current.update { it.copy(ready = existing, loaded = true) }
    }

    fun localAudio(url: String): File? =
        File(directory(url), "audio").takeIf { it.isFile && it.length() > 0 }

    fun download(track: Track) {
        if (jobs.containsKey(track.url) || localAudio(track.url) != null) return
        val destination = directory(track.url)
        val staging = File(root, destination.name + ".part")
        val job = scope.launch(start = CoroutineStart.LAZY) {
            try {
                loadSaved.join()
                val entry = downloadSlots.withPermit {
                    if (wifiSetting.value &&
                        networks?.getNetworkCapabilities(networks.activeNetwork)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) != true
                    ) return@withPermit null
                    withContext(Dispatchers.IO) {
                        staging.deleteRecursively()
                        if (!staging.mkdirs()) throw IOException("No se pudo preparar el almacenamiento.")
                        fetchAudio(track, File(staging, "audio"))
                        cacheArtwork(track, File(staging, "artwork"))
                        writeTrack(track, staging)
                        OfflineTrack(track, File(staging, "audio").length())
                    }
                }
                if (entry == null) {
                    current.update { it.copy(message = "Conéctate a Wi-Fi para iniciar la descarga.") }
                    return@launch
                }
                if (!staging.renameTo(destination)) throw IOException("No se pudo guardar la canción.")
                current.update { it.copy(ready = listOf(withLocalArtwork(entry)) + it.ready, message = "Descarga completada") }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                current.update { it.copy(message = "No se pudo descargar «${track.title}». Revisa la conexión y el espacio disponible.") }
            } finally {
                withContext(NonCancellable + Dispatchers.IO) { staging.deleteRecursively() }
                jobs.remove(track.url)
                current.update { it.copy(active = it.active.filterNot { item -> item.track.url == track.url }) }
            }
        }
        jobs[track.url] = job
        current.update { it.copy(active = it.active + OfflineProgress(track, null)) }
        job.start()
    }

    fun cancel(url: String) {
        jobs[url]?.cancel()
        requests[url]?.cancel()
    }

    fun remove(url: String) {
        val target = directory(url)
        val deleted = File(root, "${target.name}-${UUID.randomUUID()}.deleted")
        if (target.exists() && !target.renameTo(deleted)) {
            current.update { it.copy(message = "No se pudo eliminar la descarga.") }
            return
        }
        current.update { it.copy(ready = it.ready.filterNot { entry -> entry.track.url == url }) }
        scope.launch(Dispatchers.IO) { deleted.deleteRecursively() }
    }

    fun clearMessage() {
        current.update { it.copy(message = null) }
    }

    private suspend fun fetchAudio(track: Track, file: File) {
        val info = StreamInfo.getInfo(ServiceList.YouTube, track.url)
        val streams = MusicStreams.audio(info)
        if (streams.isEmpty()) throw IOException("Esta pista no ofrece un formato de audio descargable.")
        var error: IOException? = null
        for (stream in streams) {
            coroutineContext.ensureActive()
            try {
                val url = stream.content
                val builder = Request.Builder().url(url).header("Accept-Encoding", "identity")
                MusicStreams.headers(url).forEach { (key, value) -> builder.header(key, value) }
                val request = builder.post(MusicStreams.postBody.toRequestBody()).build()
                useRequest(track.url, request) { response ->
                    val body = response.body ?: throw IOException("El servidor no entregó el audio.")
                    val type = body.contentType()?.type
                    if (!response.isSuccessful || type !in listOf(null, "audio", "video", "application")) {
                        throw IOException("El servidor rechazó el audio (${response.code}).")
                    }
                    val expected = body.contentLength()
                    val range = response.header("Content-Range")
                    if (response.code == 206 && (expected <= 0 || range != "bytes 0-${expected - 1}/$expected")) {
                        throw IOException("El servidor entregó una pista incompleta.")
                    }
                    var total = 0L
                    var last = -1
                    body.byteStream().use { source ->
                        file.outputStream().buffered().use { output ->
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                coroutineContext.ensureActive()
                                val read = source.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                total += read
                                if (expected > 0) {
                                    val progress = (100.0 * total / expected).toInt().coerceIn(0, 99)
                                    if (progress != last) {
                                        last = progress
                                        current.update { state -> state.copy(active = state.active.map { item ->
                                            if (item.track.url == track.url) item.copy(percent = progress) else item
                                        }) }
                                    }
                                }
                            }
                        }
                    }
                    if (total == 0L || (expected > 0 && total != expected)) {
                        throw IOException("La descarga quedó incompleta.")
                    }
                }
                return
            } catch (failure: IOException) {
                file.delete()
                error = failure
            }
        }
        throw error ?: IOException("No se pudo obtener el audio.")
    }

    private suspend inline fun useRequest(url: String, request: Request, block: (Response) -> Unit) {
        val call = DownloaderImpl.getInstance().client.newCall(request)
        requests[url] = call
        try {
            coroutineContext.ensureActive()
            call.execute().use(block)
        } finally {
            requests.remove(url, call)
        }
    }

    private suspend fun cacheArtwork(track: Track, destination: File) {
        for (url in artworkCandidates(track.artwork)) {
            if (url.startsWith("https://") && cacheArtwork(track, url, destination)) return
        }
    }

    private suspend fun cacheArtwork(track: Track, url: String, destination: File): Boolean {
        try {
            useRequest(track.url, Request.Builder().url(url).build()) { response ->
                val body = response.body ?: return false
                if (!response.isSuccessful || body.contentType()?.type != "image") return false
                body.byteStream().use { input ->
                    val bytes = ByteArray(2 * 1024 * 1024 + 1)
                    var total = 0
                    while (total < bytes.size) {
                        coroutineContext.ensureActive()
                        val read = input.read(bytes, total, bytes.size - total)
                        if (read < 0) break
                        total += read
                    }
                    if (total in 1 until bytes.size) {
                        destination.outputStream().use { it.write(bytes, 0, total) }
                    }
                }
            }
        } catch (_: IOException) {
            destination.delete()
        } catch (_: IllegalArgumentException) {
            destination.delete()
        }
        return destination.isFile && destination.length() > 0
    }

    private fun directory(url: String): File {
        val digest = MessageDigest.getInstance("SHA-256").digest(url.toByteArray(Charsets.UTF_8))
        return File(root, digest.joinToString("") { "%02x".format(it) })
    }

    private fun writeTrack(track: Track, folder: File) {
        val json = JSONObject()
            .put("url", track.url)
            .put("title", track.title)
            .put("artist", track.artist)
            .put("artwork", track.artwork)
        File(folder, "track.json").writeText(json.toString())
    }

    private fun readTrack(folder: File): OfflineTrack? = runCatching {
        if (!folder.isDirectory || folder.name.length != 64) return null
        val audio = File(folder, "audio")
        if (audio.length() <= 0) return null
        val data = JSONObject(File(folder, "track.json").readText())
        val track = Track(data.getString("url"), data.getString("title"), data.getString("artist"),
            data.optString("artwork").takeIf { it.isNotBlank() })
        if (directory(track.url) != folder) return null
        withLocalArtwork(OfflineTrack(track, audio.length()))
    }.getOrNull()

    private fun withLocalArtwork(entry: OfflineTrack): OfflineTrack {
        val art = File(directory(entry.track.url), "artwork")
        // Si la portada no se pudo guardar, se conserva la de internet en lugar de quedarse sin portada.
        return entry.copy(track = entry.track.copy(artwork = art.takeIf(File::isFile)?.toURI()?.toString() ?: entry.track.artwork))
    }
}
