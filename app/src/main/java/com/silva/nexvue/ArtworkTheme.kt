package com.silva.nexvue

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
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

internal data class ArtworkTheme(val first: Color, val second: Color) {
    val accent: Color get() = lerp(first, Color.White, .54f)
    val panelColor: Color get() = lerp(Panel, first, .14f)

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
}

private val defaultTheme = ArtworkTheme(Color(0xFF79A348), Color(0xFF2F7160))

@Composable
internal fun rememberArtworkTheme(artwork: String?): ArtworkTheme {
    val context = LocalContext.current
    val theme by produceState(defaultTheme, artwork, context) {
        if (artwork.isNullOrBlank()) {
            value = defaultTheme
            return@produceState
        }
        val request = ImageRequest.Builder(context).data(artwork).size(48).allowHardware(false).build()
        val bitmap = ((context.imageLoader.execute(request) as? SuccessResult)?.drawable as? BitmapDrawable)?.bitmap
        value = if (bitmap == null) defaultTheme else withContext(Dispatchers.Default) {
            val compact = Bitmap.createScaledBitmap(bitmap, 48, 48, true)
            val pixels = IntArray(48 * 48)
            try {
                compact.getPixels(pixels, 0, 48, 0, 0, 48, 48)
            } finally {
                if (compact !== bitmap) compact.recycle()
            }
            sampleArtwork(pixels) ?: defaultTheme
        }
    }
    val first by animateColorAsState(theme.first, tween(420), label = "Color principal de portada")
    val second by animateColorAsState(theme.second, tween(420), label = "Color secundario de portada")
    return ArtworkTheme(first, second)
}

internal fun sampleArtwork(pixels: IntArray): ArtworkTheme? {
    val buckets = FloatArray(24)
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
        val bin = (((hue + 360f) % 360f / 15f).roundToInt()) % buckets.size
        buckets[bin] += delta * (delta / max) * max
    }
    val primary = buckets.indices.maxBy { buckets[it] }
    if (buckets[primary] == 0f) return null
    val other = buckets.indices
        .filter { minOf(abs(it - primary), buckets.size - abs(it - primary)) >= 2 }
        .maxBy { buckets[it] }
    val secondary = if (buckets[other] >= buckets[primary] * .24f) other * 15f else (primary * 15f + 337f) % 360f
    return ArtworkTheme(
        Color.hsv(primary * 15f, .80f, .92f),
        Color.hsv(secondary, .79f, .76f),
    )
}
