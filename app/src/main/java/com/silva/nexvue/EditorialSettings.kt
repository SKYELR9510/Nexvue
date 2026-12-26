package com.silva.nexvue

import android.os.StatFs
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.silva.nexvue.data.OfflineDownloads
import com.silva.nexvue.data.OfflineState

@Composable
internal fun EditorialSettings(
    downloads: OfflineDownloads,
    state: OfflineState,
    back: () -> Unit,
    openDownloads: () -> Unit,
) {
    val wifiOnly by downloads.wifiOnly.collectAsStateWithLifecycle()
    LazyColumn(verticalArrangement = Arrangement.spacedBy(11.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver") }
                NexvueBrand(Modifier.padding(start = 4.dp), compact = true)
            }
            SectionTitle("Ajustes")
        }
        item {
            Subheading("Descargas")
            Row(
                Modifier.fillMaxWidth().glass(RoundedCornerShape(14.dp)).padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Iniciar descargas solo por Wi-Fi", fontWeight = FontWeight.Medium)
                    Text("Se aplica al comenzar cada descarga.", fontSize = 12.sp, color = Muted)
                }
                Switch(checked = wifiOnly, onCheckedChange = downloads::setWifiOnly,
                    modifier = Modifier.semantics { contentDescription = "Iniciar descargas solo por Wi-Fi" })
            }
            DetailRow(R.raw.nexvue_library, "Administrar descargas", songsLabel(state.ready.size), openDownloads)
            DownloadStorageCard(state)
        }
        item {
            Subheading("Reproducción en segundo plano")
            BackgroundPlaybackCard()
        }
        item {
            val app = LocalContext.current.applicationContext as NexvueApplication
            Subheading("Actualizaciones")
            UpdatesCard(app.updater)
        }
        item {
            val app = LocalContext.current.applicationContext as NexvueApplication
            Subheading("Tus datos")
            YourDataCard(app.library, app.backup)
        }
        item {
            Subheading("Apariencia")
            AppearancePicker()
        }
    }
}

@Composable
internal fun DownloadStorageCard(state: OfflineState) {
    val context = LocalContext.current
    val total = remember(context) { runCatching { StatFs(context.filesDir.path).totalBytes }.getOrDefault(0L) }
    val bytes = state.ready.sumOf { it.bytes }
    Column(
        Modifier.fillMaxWidth().glass(RoundedCornerShape(14.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Almacenamiento", fontWeight = FontWeight.SemiBold)
            Text(fileSize(bytes), color = Accent, fontSize = 13.sp)
        }
        if (total > 0L) LinearProgressIndicator(
            progress = { (bytes.toDouble() / total).toFloat().coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth(),
            trackColor = GlassLight.copy(alpha = .12f),
        )
        Text("${songsLabel(state.ready.size)} disponibles sin conexión", color = Muted, fontSize = 12.sp)
    }
}

/** Modo claro, oscuro o según el sistema. El reproductor siempre es oscuro, con los colores de la portada. */
@Composable
private fun AppearancePicker() {
    val context = LocalContext.current
    Column(
        Modifier.fillMaxWidth().glass(RoundedCornerShape(14.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Appearance.entries.forEach { mode ->
                val selected = NexvueTheme.appearance == mode
                val shape = RoundedCornerShape(12.dp)
                Text(
                    mode.label,
                    color = if (selected) OnAccent else Paper,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 14.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.weight(1f)
                        .then(if (selected) Modifier.background(Accent, shape) else Modifier.glass(shape))
                        .pressable(shape, pressedScale = .96f) { NexvueTheme.choose(context, mode) }
                        .padding(vertical = 11.dp)
                        .semantics { contentDescription = "Apariencia: ${mode.label}" },
                )
            }
        }
        Text(
            when (NexvueTheme.appearance) {
                Appearance.SYSTEM -> "Sigue el modo claro u oscuro del teléfono."
                Appearance.LIGHT -> "Fondo claro en toda la app."
                Appearance.DARK -> "Negro profundo en toda la app."
            } + " El reproductor siempre es oscuro, con los colores de la portada.",
            color = Muted, fontSize = 12.sp,
        )
    }
}
