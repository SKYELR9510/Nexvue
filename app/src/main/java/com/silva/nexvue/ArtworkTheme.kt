package com.silva.nexvue

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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

/*
 * Motor cromático de NEXVUE.
 *
 * De cada portada salen tres colores limpios y, de ellos, dos familias de tonos:
 *  - glow*: la luz (filos del cristal, progreso, visualizador, corazón). Siempre viva y brillante.
 *  - ambient*: el tinte de lo oscuro (fondo, hojas, cuerpo del cristal, halos). Nunca un tono cálido:
 *    un naranja, dorado o amarillo oscurecido o atenuado sobre negro se ve marrón, así que esos tonos
 *    solo aparecen como luz y lo oscuro se tiñe con otro color de la portada o con grafito.
 * Los marrones, cafés, beige, sepia, terracota, ocres apagados y amarillos sucios se descartan antes de
 * elegir la paleta, y todos los degradados y transiciones se interpolan por tono (HSV) para que ninguna
 * mezcla intermedia pase por un marrón.
 */

internal data class Hsv(val h: Float, val s: Float, val v: Float)

internal fun Color.toHsv(): Hsv {
    val max = maxOf(red, green, blue)
    val min = minOf(red, green, blue)
    val delta = max - min
    val hue = if (delta <= 0f) 0f else when (max) {
        red -> (green - blue) / delta
        green -> (blue - red) / delta + 2f
        else -> (red - green) / delta + 4f
    } * 60f
    return Hsv((hue % 360f + 360f) % 360f, if (max <= 0f) 0f else delta / max, max)
}

private const val WARM_FROM = 12f
private const val WARM_TO = 75f
private fun warmHue(h: Float) = h in WARM_FROM..WARM_TO

/** Familia del marrón: café, beige, sepia, terracota, ocre apagado o amarillo sucio. */
internal fun isBrownish(color: Color): Boolean {
    val (h, s, v) = color.toHsv()
    if (s < .12f || v < .06f) return false // grises, grafito y negro son neutros, no marrones
    // Oscuro (café, sepia, terracota, ocre) o desvaído (beige, arena, amarillo sucio).
    return warmHue(h) && (v < .80f || s < .45f || (v < .88f && s < .55f))
}

/** Tono cálido (naranja, dorado, amarillo) que al oscurecerse o atenuarse sobre negro se vuelve marrón. */
internal fun darkensToBrown(color: Color): Boolean {
    val (h, s, _) = color.toHsv()
    return s >= .12f && warmHue(h)
}

/** Grafito frío: el tinte neutro cuando la portada solo ofrece tonos cálidos. */
internal val Graphite = Color(0xFF8E97AA)
private val GraphiteDeep = Color(0xFF5E6A86)

/** Mismo tono (girado [shift] grados), con la saturación y el brillo de una luz. */
internal fun vivid(color: Color, shift: Float = 0f): Color {
    val (h, s, _) = color.toHsv()
    // Un gris azulado (portada neutra) sigue siendo plateado; un color real se enciende.
    if (s < .3f) return Color.hsv(((h + shift) % 360f + 360f) % 360f, s * .9f, .9f)
    return Color.hsv(((h + shift) % 360f + 360f) % 360f, s.coerceIn(.62f, .88f), 1f)
}

/** Limpia un color que caería en la familia del marrón: lo deja saturado y luminoso. */
internal fun clean(color: Color): Color {
    if (!isBrownish(color)) return color
    val (h, s, v) = color.toHsv()
    return Color.hsv(h, s.coerceAtLeast(.72f), v.coerceAtLeast(.92f), color.alpha)
}

/**
 * Interpolación por tono, no por RGB: entre rojo y verde pasa por amarillo luminoso en vez de oliva.
 * Con [avoidWarm] recorre el círculo por el lado que no cruza naranjas ni amarillos (para tintes oscuros).
 */
internal fun hsvLerp(a: Color, b: Color, t: Float, avoidWarm: Boolean = false): Color {
    val x = a.toHsv()
    val y = b.toHsv()
    val from = if (x.s < .04f) y.h else x.h
    val to = if (y.s < .04f) x.h else y.h
    var delta = ((to - from) % 360f + 540f) % 360f - 180f
    if (avoidWarm && crossesWarm(from, delta)) delta = if (delta > 0f) delta - 360f else delta + 360f
    val hue = ((from + delta * t) % 360f + 360f) % 360f
    // Un paso intermedio cálido y poco saturado sería beige o amarillo sucio: se limpia.
    return clean(Color.hsv(
        hue,
        (x.s + (y.s - x.s) * t).coerceIn(0f, 1f),
        (x.v + (y.v - x.v) * t).coerceIn(0f, 1f),
        (a.alpha + (b.alpha - a.alpha) * t).coerceIn(0f, 1f),
    ))
}

private fun crossesWarm(from: Float, delta: Float): Boolean = (1..23).any { step ->
    warmHue(((from + delta * step / 24f) % 360f + 360f) % 360f)
}

/** Inserta tonos intermedios (por HSV) para que el degradado RGB entre paradas no se ensucie. */
internal fun smoothStops(colors: List<Color>, between: Int = 3, avoidWarm: Boolean = false): List<Color> {
    if (colors.size < 2) return colors
    return colors.zipWithNext().flatMap { (a, b) ->
        (0..between).map { hsvLerp(a, b, it / (between + 1f), avoidWarm) }
    } + colors.last()
}

/** Tinte oscuro seguro: un rojo anaranjado muy oscurecido tira a sangre de toro, así que va a carmesí. */
private fun darkTint(color: Color): Color {
    val h = color.toHsv().h
    return vivid(color, if (h < WARM_FROM) -(h + WARM_FROM) else 0f)
}

private fun ambientFor(palette: List<Color>): Color =
    palette.firstOrNull { !darkensToBrown(it) }?.let(::darkTint) ?: Graphite

private fun secondAmbientFor(palette: List<Color>): Color {
    val index = palette.indexOfFirst { !darkensToBrown(it) }
    if (index < 0) return GraphiteDeep
    val first = palette[index]
    val firstHue = first.toHsv().h
    palette.drop(index + 1).firstOrNull { !darkensToBrown(it) && hueDistance(it.toHsv().h, firstHue) > 24f }
        ?.let { return darkTint(it) }
    // Un vecino del mismo tono, girando hacia el lado contrario a los cálidos.
    val shift = if (firstHue in WARM_TO..210f) 32f else -32f
    return darkTint(vivid(first, shift))
}

private fun hueDistance(a: Float, b: Float) = abs(a - b).let { minOf(it, 360f - it) }

internal data class ArtworkTheme(
    val first: Color,
    val second: Color,
    val third: Color = second,
    val glow: Color = vivid(first),
    val glowSecond: Color = vivid(second),
    val glowThird: Color = vivid(third),
    val ambient: Color = ambientFor(listOf(first, second, third)),
    val ambientSecond: Color = secondAmbientFor(listOf(first, second, third)),
) {
    /** Tono claro y legible sobre fondo oscuro (corazón, textos destacados). */
    val accent: Color get() = lerp(glow, Color.White, if (darkensToBrown(glow)) .06f else .28f) // un cálido aclarado se vuelve beige

    /** Fondo de las hojas (Cola, Letra, Ecualizador): casi negro con el tinte de la portada. */
    val panelColor: Color get() = lerp(Color(0xFF101116), ambient, .14f)

    /** Variante clara de cada luz, para el progreso, el visualizador y los reflejos. */
    val lightFirst: Color get() = lerp(glow, Color.White, .12f)
    val lightSecond: Color get() = lerp(glowSecond, Color.White, .12f)
    val lightThird: Color get() = lerp(glowThird, Color.White, .12f)

    /** Fondo profundo del reproductor: casi negro con un leve tinte de la portada. */
    val deep: Color get() = lerp(Color(0xFF040508), ambient, .08f)

    /**
     * Las luces que entran en los degradados: solo las de color pleno. Un gris junto a un naranja o un
     * dorado se mezcla en beige, así que si la portada da pocas luces de color se completan con vecinos
     * del tono principal (por ejemplo, cobre → ámbar y coral en una portada café).
     */
    private fun lights(): List<Color> {
        val chromatic = listOf(glow, glowSecond, glowThird).filter { it.toHsv().s >= .5f }.map { vivid(it) }
        return when {
            chromatic.isEmpty() -> listOf(glow, glowSecond, glowThird)
            chromatic.size == 1 -> listOf(chromatic[0], vivid(chromatic[0], 22f), vivid(chromatic[0], -22f))
            else -> chromatic
        }
    }

    /** Degradado del progreso y del visualizador, en el orden de la portada. */
    fun spectrum(alpha: Float = 1f) = smoothStops(lights().map { if (darkensToBrown(it)) it else lerp(it, Color.White, .12f) }).map { it.copy(alpha = alpha) }

    /** Aro de luz de la portada: las luces en barrido, cerrando en la primera. */
    fun halo(alpha: Float = 1f) = lights().let { smoothStops(it + it.first()) }.map { it.copy(alpha = alpha) }

    /** Bruma del aro y de los halos: los tintes oscuros seguros (nunca marrones al atenuarse). */
    fun haze(alpha: Float = 1f) = smoothStops(listOf(ambient, ambientSecond, ambient), avoidWarm = true).map { it.copy(alpha = alpha) }
}

/** Mezcla dos temas por tono, como se ve a mitad de la transición entre canciones. */
internal fun mixThemes(a: ArtworkTheme, b: ArtworkTheme, t: Float): ArtworkTheme = when {
    t <= 0f -> a
    t >= 1f -> b
    else -> ArtworkTheme(
        first = hsvLerp(a.first, b.first, t),
        second = hsvLerp(a.second, b.second, t),
        third = hsvLerp(a.third, b.third, t),
        glow = hsvLerp(a.glow, b.glow, t),
        glowSecond = hsvLerp(a.glowSecond, b.glowSecond, t),
        glowThird = hsvLerp(a.glowThird, b.glowThird, t),
        ambient = hsvLerp(a.ambient, b.ambient, t, avoidWarm = true),
        ambientSecond = hsvLerp(a.ambientSecond, b.ambientSecond, t, avoidWarm = true),
    )
}

/** Sin portada: un plateado frío y neutro, no un color de marca. */
internal val NeutralTheme = ArtworkTheme(Color(0xFF8D96A8), Color(0xFF5E6676), Color(0xFFB4BAC6))

/** Duración de la transición cromática entre canciones. */
internal const val CHROMA_MILLIS = 900
private val ChromaEasing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)

@Composable
internal fun rememberArtworkTheme(artwork: String?): ArtworkTheme {
    val context = LocalContext.current
    val target by produceState(NeutralTheme, artwork, context) {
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
    // Transición de 900 ms interpolada por tono: todos los colores cambian a la vez y sin pasar por marrones.
    var start by remember { mutableStateOf(NeutralTheme) }
    var end by remember { mutableStateOf(NeutralTheme) }
    val progress = remember { Animatable(1f) }
    LaunchedEffect(target) {
        if (target == end) return@LaunchedEffect
        start = mixThemes(start, end, progress.value)
        end = target
        progress.snapTo(0f)
        progress.animateTo(1f, tween(CHROMA_MILLIS, easing = ChromaEasing))
    }
    return mixThemes(start, end, progress.value)
}

/**
 * Extrae hasta tres tonos dominantes y limpios. Los píxeles de la familia del marrón no votan; si la
 * portada es casi toda marrón, devuelve grafito con un acento limpio de su mismo tono. null si es gris.
 */
internal fun sampleArtwork(pixels: IntArray): ArtworkTheme? {
    val bins = 24
    val weight = FloatArray(bins)
    val saturation = FloatArray(bins)
    val value = FloatArray(bins)
    val brown = FloatArray(bins)
    for (pixel in pixels) {
        if ((pixel ushr 24) < 180) continue
        val r = ((pixel ushr 16) and 255) / 255f
        val g = ((pixel ushr 8) and 255) / 255f
        val b = (pixel and 255) / 255f
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val delta = max - min
        if (max < .18f || delta < .09f) continue
        val hsv = Color(r, g, b).toHsv()
        val bin = ((hsv.h / 15f).roundToInt()) % bins
        val w = delta * (delta / max) * max
        if (isBrownish(Color(r, g, b))) {
            brown[bin] += w
            continue
        }
        weight[bin] += w
        saturation[bin] += hsv.s * w
        value[bin] += hsv.v * w
    }
    fun distance(a: Int, b: Int) = minOf(abs(a - b), bins - abs(a - b))
    val primary = weight.indices.maxBy { weight[it] }
    val brownTotal = brown.sum()
    if (weight[primary] == 0f || weight[primary] < brownTotal * .08f) {
        if (brownTotal == 0f) return null
        // Portada marrón: grafito y negro con un acento limpio del mismo tono (cobre o ámbar vivo).
        val hue = brown.indices.maxBy { brown[it] } * 15f
        return ArtworkTheme(clean(Color.hsv(hue, .74f, .95f)), Graphite, Color(0xFFB4BAC6))
    }
    fun color(bin: Int, fallbackHue: Float? = null): Color {
        val source = if (fallbackHue != null || weight[bin] == 0f) primary else bin
        val hue = fallbackHue ?: (bin * 15f)
        var s = (saturation[source] / weight[source]).coerceIn(.45f, .85f)
        var v = (value[source] / weight[source]).coerceIn(.62f, .95f)
        if (warmHue(hue)) {
            // Un cálido solo vale limpio: naranja, dorado o amarillo luminoso, nunca ocre ni café.
            s = s.coerceAtLeast(.72f)
            v = v.coerceAtLeast(.92f)
        }
        return clean(Color.hsv(hue % 360f, s, v))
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
