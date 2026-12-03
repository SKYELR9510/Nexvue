package com.silva.nexvue.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val version: String, val apkUrl: String, val notes: String) : UpdateState
    data class Downloading(val version: String, val progress: Float) : UpdateState
    data class Ready(val version: String, val file: File) : UpdateState
    data class Failed(val message: String) : UpdateState
}

/** true si [remote] («v0.9.0» o «0.9.0») es más nueva que [current]. */
internal fun isNewerVersion(remote: String, current: String): Boolean {
    fun parts(value: String) = value.trim().removePrefix("v").removePrefix("V")
        .split('.', '-', '+').map { it.toIntOrNull() ?: 0 }
    val a = parts(remote)
    val b = parts(current)
    for (i in 0 until maxOf(a.size, b.size)) {
        val x = a.getOrElse(i) { 0 }
        val y = b.getOrElse(i) { 0 }
        if (x != y) return x > y
    }
    return false
}

/** Busca la última versión publicada en GitHub, la descarga y abre el instalador de Android. */
class AppUpdater(context: Context) {
    private val app = context.applicationContext
    private val http = OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS).build()
    private val current = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state = current.asStateFlow()

    val installedVersion: String = runCatching {
        app.packageManager.getPackageInfo(app.packageName, 0).versionName
    }.getOrNull().orEmpty()

    suspend fun check(): UpdateState = withContext(Dispatchers.IO) {
        val busy = current.value
        if (busy is UpdateState.Downloading || busy is UpdateState.Ready) return@withContext busy
        current.value = UpdateState.Checking
        val result = try {
            val request = Request.Builder().url(LATEST)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "Nexvue-Android")
                .build()
            http.newCall(request).execute().use { response ->
                if (!response.isSuccessful) UpdateState.Failed("No se pudo consultar las versiones (${response.code}).")
                else {
                    val json = JSONObject(response.body?.string().orEmpty())
                    val version = json.optString("tag_name").removePrefix("v")
                    val assets = json.optJSONArray("assets")
                    val apk = List(assets?.length() ?: 0) { assets!!.getJSONObject(it) }
                        .firstOrNull { it.optString("name").endsWith(".apk") }?.optString("browser_download_url")
                    when {
                        version.isBlank() || apk.isNullOrBlank() -> UpdateState.Failed("La última versión no tiene APK.")
                        isNewerVersion(version, installedVersion) ->
                            UpdateState.Available(version, apk, json.optString("body").take(1500))
                        else -> UpdateState.UpToDate
                    }
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            UpdateState.Failed("Sin conexión con el servidor de versiones.")
        }
        current.value = result
        result
    }

    suspend fun download(update: UpdateState.Available) = withContext(Dispatchers.IO) {
        current.value = UpdateState.Downloading(update.version, 0f)
        val folder = File(app.cacheDir, "updates").apply { mkdirs() }
        folder.listFiles()?.forEach(File::delete)
        val target = File(folder, "Nexvue-${update.version}.apk")
        try {
            val request = Request.Builder().url(update.apkUrl).header("User-Agent", "Nexvue-Android").build()
            http.newCall(request).execute().use { response ->
                val body = response.body
                if (!response.isSuccessful || body == null) error("HTTP ${response.code}")
                val total = body.contentLength().takeIf { it > 0 }
                body.byteStream().use { input ->
                    target.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var copied = 0L
                        var lastShown = 0f
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            copied += read
                            if (total != null) {
                                val progress = copied.toFloat() / total
                                if (progress - lastShown >= .01f) {
                                    lastShown = progress
                                    current.value = UpdateState.Downloading(update.version, progress)
                                }
                            }
                        }
                    }
                }
            }
            current.value = UpdateState.Ready(update.version, target)
        } catch (cancelled: CancellationException) {
            target.delete()
            current.value = update
            throw cancelled
        } catch (_: Exception) {
            target.delete()
            current.value = UpdateState.Failed("La descarga se interrumpió. Inténtalo de nuevo.")
        }
    }

    /**
     * Abre el instalador de Android. Si Nexvue todavía no tiene permiso para instalar apps, abre esa
     * pantalla de ajustes; al volver hay que tocar «Instalar» otra vez.
     */
    fun install(context: Context, ready: UpdateState.Ready): Boolean {
        if (!app.packageManager.canRequestPackageInstalls()) {
            val settings = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${app.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(settings) }
            return false
        }
        val uri = FileProvider.getUriForFile(app, "${app.packageName}.updates", ready.file)
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            current.value = UpdateState.Failed("No se encontró el instalador de Android.")
            false
        }
    }

    companion object {
        const val LATEST = "https://api.github.com/repos/SKYELR9510/Nexvue/releases/latest"
    }
}
