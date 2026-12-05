package com.silva.nexvue

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Motor cromático de NEXVUE: tres colores extraídos de la portada (dominante, secundario, de acento)
 * de los que se derivan todos los tonos del reproductor. Ninguna pantalla debería usar un color fijo
 * de marca para el reproductor: todo sale de aquí.
 */
internal data class ArtworkTheme(val first: Color, val second: Color, val third: Color = second) {
    /**
     * Versión viva de cada color: mismo tono, saturación y brillo altos. Es la luz del cristal
     * (bordes, reflejos, brillo de botones): mezclar el color medio con negro lo volvía marrón.
     */
    val glow: Color get() = vivid(first)
    val glowSecond: Color get() = vivid(second)
    val glowThird: Color get() = vivid(third)

    /** Tono claro y legible sobre fondo oscuro (iconos activos, corazón, textos destacados). */
    val accent: Color get() = lerp(glow, Color.White, .28f)

    /** Fondo de las hojas (Cola, Letra, Ecualizador): casi negro con el tinte de la portada. */
    val panelColor: Color get() = lerp(Color(0xFF101116), glow, .13f)

    /** Variante clara de cada color, para relleno de progreso, visualizador y reflejos. */
    val lightFirst: Color get() = lerp(glow, Color.White, .12f)
    val lightSecond: Color get() = lerp(glowSecond, Color.White, .12f)
    val lightThird: Color get() = lerp(glowThird, Color.White, .12f)

    /** Color base del cristal: muy oscuro, teñido por la portada. */
    val glassBase: Color get() = lerp(Ink, glow, .14f)

    /** Fondo profundo para el reproductor: casi negro con un leve tinte de la portada. */
    val deep: Color get() = lerp(Color(0xFF040508), glow, .07f)

    fun backdrop() = Brush.verticalGradient(
        0f to lerp(Ink, first, .26f),
        .48f to lerp(Ink, second, .18f),
        1f to lerp(Ink, first, .50f),
    )

    fun glass() = Brush.verticalGradient(
        0f to lerp(Ink, first, .16f),
        .53f to lerp(Ink, second, .24f),
        .86f to lerp(Ink, second, .47f),
        1f to lerp(Ink, first, .76f),
    )

    /** Degradado del progreso y del visualizador, en el orden de la portada. */
    fun spectrum(alpha: Float = 1f) = listOf(lightFirst, lightSecond, lightThird).map { it.copy(alpha = alpha) }

    /**
     * Aro de luz de la portada: los tres colores y dos vecinos del dominante en el círculo cromático,
     * para un borde iridiscente que sigue siendo de esta portada. Cierra en el mismo color.
     */
    fun halo(alpha: Float = 1f) = listOf(glow, glowSecond, vivid(first, 48f), glowThird, vivid(first, -56f), glow)
        .map { it.copy(alpha = alpha) }

    private companion object {
        /** Aclara hacia blanco lo justo para que el tono quede legible sobre negro. */
        /** Mismo tono (girado [shift] grados), con saturación y brillo de luz. */
        fun vivid(color: Color, shift: Float = 0f): Color {
            val max = maxOf(color.red, color.green, color.blue)
            val min = minOf(color.red, color.green, color.blue)
            val delta = max - min
            if (delta < .02f) return lerp(color, Color.White, .35f)
            val hue = when (max) {
                color.red -> (color.green - color.blue) / delta
                color.green -> (color.blue - color.red) / delta + 2f
                else -> (color.red - color.green) / delta + 4f
            } * 60f
            val source = delta / max
            // Un gris azulado (portada neutra) sigue siendo plateado; un color real se enciende.
            val saturation = if (source < .3f) source * .9f else source.coerceIn(.62f, .9f)
            return Color.hsv(((hue + shift) % 360f + 360f) % 360f, saturation, if (source < .3f) .9f else 1f)
        }
    }
}

/** Sin portada: un plateado frío y neutro, no un color de marca. */
internal val NeutralTheme = ArtworkTheme(Color(0xFF8D96A8), Color(0xFF5E6676), Color(0xFFB4BAC6))

/** Duración de la transición cromática entre canciones. */
internal const val CHROMA_MILLIS = 900
private val ChromaEasing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)

@Composable
internal fun rememberArtworkTheme(artwork: String?): ArtworkTheme {
    val context = LocalContext.current
    val theme by produceState(NeutralTheme, artwork, context) {
        if (artwork.isNullOrBlank()) {
            value = NeutralTheme
            return@produceState
        }
        val request = ImageRequest.Builder(context).data(artwork).size(48).allowHardware(false).build()
        val bitmap = ((context.imageLoader.execute(request) as? SuccessResult)?.drawable as? BitmapDrawable)?.bitmap
        value = if (bitmap == null) NeutralTheme else withContext(Dispatchers.Default) {
            val compact = Bitmap.createScaledBitmap(bitmap, 48, 48, true)
            val pixels = IntArray(48 * 48)
            try {
                compact.getPixels(pixels, 0, 48, 0, 0, 48, 48)
            } finally {
                if (compact !== bitmap) compact.recycle()
            }
            sampleArtwork(pixels) ?: NeutralTheme
        }
    }
    val spec = remember { tween<Color>(CHROMA_MILLIS, easing = ChromaEasing) }
    val first by animateColorAsState(theme.first, spec, label = "Color dominante")
    val second by animateColorAsState(theme.second, spec, label = "Color secundario")
    val third by animateColorAsState(theme.third, spec, label = "Color de acento")
    return ArtworkTheme(first, second, third)
}

/**
 * Extrae hasta tres tonos dominantes, conservando la saturación y el brillo medios de la portada
 * (acotados para que el cristal se vea premium y el texto siga legible). null si la portada es gris.
 */
internal fun sampleArtwork(pixels: IntArray): ArtworkTheme? {
    val bins = 24
    val weight = FloatArray(bins)
    val saturation = FloatArray(bins)
    val value = FloatArray(bins)
    for (pixel in pixels) {
        if ((pixel ushr 24) < 180) continue
        val r = ((pixel ushr 16) and 255) / 255f
        val g = ((pixel ushr 8) and 255) / 255f
        val b = (pixel and 255) / 255f
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val delta = max - min
        if (max < .18f || delta < .09f) continue
        val hue = when (max) {
            r -> (g - b) / delta
            g -> (b - r) / delta + 2f
            else -> (r - g) / delta + 4f
        } * 60f
        val bin = (((hue + 360f) % 360f / 15f).roundToInt()) % bins
        val w = delta * (delta / max) * max
        weight[bin] += w
        saturation[bin] += (delta / max) * w
        value[bin] += max * w
    }
    fun distance(a: Int, b: Int) = minOf(abs(a - b), bins - abs(a - b))
    val primary = weight.indices.maxBy { weight[it] }
    if (weight[primary] == 0f) return null
    fun color(bin: Int, fallbackHue: Float? = null): Color {
        if (fallbackHue != null || weight[bin] == 0f) {
            val s = (saturation[primary] / weight[primary]).coerceIn(.45f, .85f)
            val v = (value[primary] / weight[primary]).coerceIn(.62f, .90f)
            return Color.hsv(fallbackHue ?: (bin * 15f), s, v)
        }
        val s = (saturation[bin] / weight[bin]).coerceIn(.45f, .85f)
        val v = (value[bin] / weight[bin]).coerceIn(.62f, .95f)
        return Color.hsv(bin * 15f, s, v)
    }
    val secondaryBin = weight.indices.filter { distance(it, primary) >= 2 }.maxBy { weight[it] }
    val second = if (weight[secondaryBin] >= weight[primary] * .18f) color(secondaryBin)
        else color(primary, (primary * 15f + 337f) % 360f)
    val thirdBin = weight.indices
        .filter { distance(it, primary) >= 2 && distance(it, secondaryBin) >= 2 }
        .maxBy { weight[it] }
    val third = if (weight[thirdBin] >= weight[primary] * .12f) color(thirdBin)
        else color(primary, (primary * 15f + 28f) % 360f)
    return ArtworkTheme(color(primary), second, third)
}
