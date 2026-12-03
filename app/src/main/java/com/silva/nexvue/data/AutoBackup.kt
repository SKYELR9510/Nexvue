package com.silva.nexvue.data

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.FileNotFoundException

/**
 * Guarda una copia de la biblioteca en Descargas/Nexvue. Los archivos de Descargas no se borran al
 * desinstalar la app, así que tras reinstalar se puede restaurar desde Ajustes.
 */
class AutoBackup(context: Context, private val library: MusicLibrary) {
    private val app = context.applicationContext
    private val preferences = app.getSharedPreferences("auto_backup", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val saved = MutableStateFlow(preferences.getLong(SAVED_AT, 0L))
    private var pending: Job? = null

    /** Momento de la última copia automática (0 si nunca). */
    val savedAt = saved.asStateFlow()
    val supported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

    fun start() {
        if (!supported) return
        library.onChange = ::schedule
        if (saved.value == 0L) schedule(library.export())
    }

    @Synchronized
    private fun schedule(json: String) {
        pending?.cancel()
        // Agrupa cambios seguidos (p. ej. varias canciones en el historial) en una sola escritura.
        pending = scope.launch {
            delay(4_000)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) write(json)
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun write(json: String) {
        val bytes = json.toByteArray(Charsets.UTF_8)
        val stored = preferences.getString(URI, null)?.let(Uri::parse)
        val ok = stored != null && writeTo(stored, bytes) || create()?.let { writeTo(it, bytes) } == true
        if (ok) {
            val now = System.currentTimeMillis()
            preferences.edit().putLong(SAVED_AT, now).apply()
            saved.value = now
        }
    }

    private fun writeTo(uri: Uri, bytes: ByteArray): Boolean = try {
        app.contentResolver.openOutputStream(uri, "wt")?.use { it.write(bytes) } != null
    } catch (_: FileNotFoundException) {
        false // El usuario borró el archivo: se crea otro.
    } catch (_: SecurityException) {
        false
    } catch (_: IllegalArgumentException) {
        false
    } catch (_: java.io.IOException) {
        false
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun create(): Uri? = try {
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, FILE_NAME)
            put(MediaStore.Downloads.MIME_TYPE, "application/json")
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Nexvue")
        }
        app.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)?.also {
            preferences.edit().putString(URI, it.toString()).apply()
        }
    } catch (_: Exception) {
        null
    }

    companion object {
        const val FILE_NAME = "nexvue-copia.json"
        const val LOCATION = "Descargas/Nexvue/nexvue-copia.json"
        private const val URI = "uri"
        private const val SAVED_AT = "saved_at"
    }
}
