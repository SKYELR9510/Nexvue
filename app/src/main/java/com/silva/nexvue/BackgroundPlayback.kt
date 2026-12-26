package com.silva.nexvue

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * Con el ahorro de batería activo, muchos teléfonos (Xiaomi, Samsung, Huawei…) cortan la red o cierran la
 * música al rato de bloquear la pantalla. Quitar a NEXVUE de esa optimización evita que se detenga.
 */
internal object BackgroundPlayback {
    fun unrestricted(context: Context): Boolean =
        context.getSystemService(PowerManager::class.java)?.isIgnoringBatteryOptimizations(context.packageName) ?: true

    /** Se pregunta una sola vez de forma automática; después queda en Ajustes. */
    fun shouldAsk(context: Context): Boolean {
        if (unrestricted(context)) return false
        return !context.getSharedPreferences("background_playback", Context.MODE_PRIVATE).getBoolean("asked", false)
    }

    fun markAsked(context: Context) {
        context.getSharedPreferences("background_playback", Context.MODE_PRIVATE).edit().putBoolean("asked", true).apply()
    }

    /** Abre el permiso del sistema; si el teléfono no lo ofrece, la lista de optimización de batería. */
    @SuppressLint("BatteryLife")
    fun request(context: Context) {
        markAsked(context)
        val direct = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${context.packageName}"))
        val list = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        val details = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
        for (intent in listOf(direct, list, details)) {
            try {
                context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (_: ActivityNotFoundException) {
            } catch (_: SecurityException) {
            }
        }
    }
}

/** Tarjeta de Ajustes: estado de la reproducción con pantalla bloqueada y cómo arreglarla. */
@Composable
internal fun BackgroundPlaybackCard() {
    val context = LocalContext.current
    var unrestricted by remember { mutableStateOf(BackgroundPlayback.unrestricted(context)) }
    // Al volver del permiso del sistema, se actualiza el estado.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) unrestricted = BackgroundPlayback.unrestricted(context)
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    Column(
        Modifier.fillMaxWidth().glass(RoundedCornerShape(14.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(if (unrestricted) "Sin restricciones de batería" else "Con restricciones de batería",
            fontWeight = FontWeight.SemiBold, color = if (unrestricted) Accent else Paper)
        Text(
            if (unrestricted) "La música puede seguir sonando con la pantalla bloqueada."
            else "El teléfono puede detener la música al rato de bloquear la pantalla. Permite que NEXVUE funcione sin restricciones.",
            color = Muted, fontSize = 12.sp,
        )
        if (!unrestricted) TextButton(onClick = { BackgroundPlayback.request(context) }, modifier = Modifier.padding(top = 2.dp)) {
            Text("Permitir", color = Accent)
        }
        Text("En Xiaomi, activa también «Inicio automático» y elige «Sin restricciones» en Ahorro de batería de la app.",
            color = Faint, fontSize = 11.sp)
    }
}
