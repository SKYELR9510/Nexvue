package com.silva.nexvue

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.silva.nexvue.playback.NexvueEqualizer
import java.util.Locale
import kotlin.math.roundToInt

/** Ecualizador real del sistema sobre la sesión de audio de NEXVUE, con los colores de la portada. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EqualizerSheet(theme: ArtworkTheme, close: () -> Unit) {
    val state by NexvueEqualizer.state.collectAsStateWithLifecycle()
    ModalBottomSheet(onDismissRequest = close, containerColor = if (NexvueTheme.dark) theme.panelColor else Panel, contentColor = Paper) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Ecualizador", Modifier.weight(1f), style = LargeTitle.copy(fontSize = 28.sp, lineHeight = 33.sp))
                if (state.available) Switch(
                    checked = state.enabled,
                    onCheckedChange = NexvueEqualizer::setEnabled,
                    colors = SwitchDefaults.colors(checkedTrackColor = theme.glow, checkedThumbColor = Paper),
                    modifier = Modifier.semantics { contentDescription = "Activar ecualizador" },
                )
            }
            if (!state.available) {
                Text("Este teléfono no permite ecualizar el audio de las apps, o todavía no suena nada. " +
                    "Reproduce una canción y vuelve a abrirlo.", color = Muted, fontSize = 14.sp,
                    modifier = Modifier.padding(top = 10.dp))
                return@Column
            }
            if (state.presets.isNotEmpty()) Row(
                Modifier.fillMaxWidth().padding(top = 14.dp).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.presets.forEachIndexed { index, name ->
                    val chosen = state.enabled && state.preset == index
                    GlassButton(
                        description = "Preajuste $name",
                        onClick = { NexvueEqualizer.usePreset(index) },
                        size = 38.dp,
                        tint = theme.ambient,
                        edge = theme.glow,
                        modifier = Modifier.width((name.length * 9 + 34).dp),
                        shape = RoundedCornerShape(50),
                        active = chosen,
                        selected = chosen,
                    ) {
                        Text(name, color = if (chosen) Paper else Paper.copy(alpha = .78f), fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 18.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                state.bands.forEach { band ->
                    BandSlider(band, state.minLevel, state.maxLevel, state.enabled, theme)
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = NexvueEqualizer::reset) { Text("Restablecer", color = theme.accent) }
            }
        }
    }
}

/** Deslizador vertical de cristal para una banda; arrastre o toque, y accesible con lectores de pantalla. */
@Composable
private fun BandSlider(band: NexvueEqualizer.Band, min: Int, max: Int, enabled: Boolean, theme: ArtworkTheme) {
    var dragging by remember { mutableStateOf<Int?>(null) }
    val level = dragging ?: band.level
    val fraction = ((level - min).toFloat() / (max - min).coerceAtLeast(1)).coerceIn(0f, 1f)
    val knob by animateDpAsState(if (dragging != null) 26.dp else 22.dp, spring(dampingRatio = .55f), label = "Tirador de banda")
    fun levelAt(y: Float, height: Float) = (min + (1f - (y / height).coerceIn(0f, 1f)) * (max - min)).roundToInt()
    val label = if (band.centerHz >= 1000) String.format(Locale.ROOT, "%.1f kHz", band.centerHz / 1000f).replace(".0", "")
        else "${band.centerHz} Hz"
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val db = level / 100f
        Text((if (db > 0) "+" else "") + String.format(Locale.ROOT, "%.0f", db) + " dB",
            color = Paper.copy(alpha = if (enabled) .9f else .5f), fontSize = 11.sp, fontWeight = FontWeight.Medium)
        BoxWithConstraints(
            Modifier.width(44.dp).height(190.dp)
                .pointerInput(band.index, min, max) {
                    detectVerticalDragGestures(
                        onDragStart = { dragging = levelAt(it.y, size.height.toFloat()) },
                        onDragEnd = {
                            dragging?.let { NexvueEqualizer.setLevel(band.index, it) }
                            dragging = null
                        },
                        onDragCancel = { dragging = null },
                    ) { change, _ ->
                        change.consume()
                        dragging = levelAt(change.position.y, size.height.toFloat())
                    }
                }
                .pointerInput(band.index, min, max) {
                    detectTapGestures { NexvueEqualizer.setLevel(band.index, levelAt(it.y, size.height.toFloat())) }
                }
                .semantics {
                    contentDescription = "Banda de $label"
                    progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
                    setProgress { target ->
                        NexvueEqualizer.setLevel(band.index, (min + target.coerceIn(0f, 1f) * (max - min)).roundToInt()); true
                    }
                },
            contentAlignment = Alignment.TopCenter,
        ) {
            val height = maxHeight
            val colors = if (enabled) theme.spectrum() else listOf(Graphite, Graphite)
            Canvas(Modifier.width(8.dp).height(height)) {
                val radius = CornerRadius(size.width / 2)
                drawRoundRect(GlassLight.copy(alpha = .10f), cornerRadius = radius)
                drawRoundRect(GlassLight.copy(alpha = .16f), cornerRadius = radius, style = Stroke(1.dp.toPx()))
                val middle = size.height / 2
                val y = size.height * (1f - fraction)
                drawRoundRect(
                    Brush.verticalGradient(colors.reversed()),
                    topLeft = Offset(0f, minOf(y, middle)),
                    size = Size(size.width, kotlin.math.abs(middle - y).coerceAtLeast(2f)),
                    cornerRadius = radius,
                )
            }
            Box(
                Modifier.offset(y = (height - knob) * (1f - fraction)).size(knob)
                    .shadow(6.dp, CircleShape, ambientColor = theme.ambient, spotColor = theme.ambient)
                    .background(lerp(theme.lightFirst, Color.White, .62f).copy(alpha = if (enabled) 1f else .5f), CircleShape)
                    .liquidGlass(CircleShape, Color.White, if (enabled) .6f else .2f, edge = theme.glow),
            )
        }
        Text(label, color = Paper.copy(alpha = .74f), fontSize = 11.sp)
    }
}
