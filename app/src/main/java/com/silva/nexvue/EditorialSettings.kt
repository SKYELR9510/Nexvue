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
                RoundControl(R.raw.nexvue_down, "Volver a biblioteca", back)
                NexvueBrand(Modifier.padding(start = 9.dp), compact = true)
            }
            SectionTitle("Ajustes")
        }
        item {
            Subheading("Descargas")
            Row(
                Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(13.dp)).padding(13.dp),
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
            Subheading("Apariencia")
            Text("Grafito y lima · Portadas con degradado dinámico", color = Muted, fontSize = 13.sp)
        }
    }
}

@Composable
internal fun DownloadStorageCard(state: OfflineState) {
    val context = LocalContext.current
    val total = remember(context) { runCatching { StatFs(context.filesDir.path).totalBytes }.getOrDefault(0L) }
    val bytes = state.ready.sumOf { it.bytes }
    Column(
        Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(13.dp)).padding(13.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Almacenamiento", fontWeight = FontWeight.SemiBold)
            Text(fileSize(bytes), color = Lime, fontSize = 13.sp)
        }
        if (total > 0L) LinearProgressIndicator(
            progress = { (bytes.toDouble() / total).toFloat().coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth(),
        )
        Text("${songsLabel(state.ready.size)} disponibles sin conexión", color = Muted, fontSize = 12.sp)
    }
}
