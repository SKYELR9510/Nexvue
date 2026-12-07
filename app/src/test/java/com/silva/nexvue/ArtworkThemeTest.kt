package com.silva.nexvue

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtworkThemeTest {
    /** Mezcla RGB directa, como la hace el lienzo de Android entre dos paradas de un degradado. */
    private fun rgbMix(a: Color, b: Color, t: Float) =
        Color(a.red + (b.red - a.red) * t, a.green + (b.green - a.green) * t, a.blue + (b.blue - a.blue) * t)

    private fun cover(vararg colors: Long) = IntArray(48 * 48) { colors[it % colors.size].toInt() }

    /** Portadas de prueba: cálidas, marrones, mixtas, frías y neutras. */
    private val covers = mapOf(
        "café" to cover(0xFF6B4423),
        "beige" to cover(0xFFD8C3A5),
        "sepia" to cover(0xFF704214),
        "terracota" to cover(0xFFB5543A),
        "ocre apagado" to cover(0xFFB08D57),
        "amarillo sucio" to cover(0xFFBDB76B),
        "rosas rojas y dorado" to cover(0xFF8E1622, 0xFFA3141F, 0xFFE8C547, 0xFF3A0A0E),
        "rojo y verde" to cover(0xFFD32F2F, 0xFF2E7D32),
        "naranja" to cover(0xFFF8851D),
        "azul" to cover(0xFF197EDC),
        "rosa y violeta" to cover(0xFFE040A0, 0xFF6A1B9A, 0xFF1E3A8A),
        "verde y café" to cover(0xFF43A047, 0xFF6B4423, 0xFF6B4423),
    )

    private fun themes() = covers.mapValues { (name, pixels) -> assertNotNull(name, sampleArtwork(pixels)); sampleArtwork(pixels)!! } +
        ("sin portada" to NeutralTheme)

    /** Todo lo que el reproductor pinta con el tema, incluidas las mezclas RGB entre paradas de degradado. */
    private fun painted(theme: ArtworkTheme): List<Pair<String, Color>> {
        val solid = listOf(
            "glow" to theme.glow, "glowSecond" to theme.glowSecond, "glowThird" to theme.glowThird,
            "accent" to theme.accent, "lightFirst" to theme.lightFirst, "lightSecond" to theme.lightSecond,
            "lightThird" to theme.lightThird, "ambient" to theme.ambient, "ambientSecond" to theme.ambientSecond,
            "panel" to theme.panelColor, "deep" to theme.deep,
        )
        val gradients = listOf("spectrum" to theme.spectrum(), "halo" to theme.halo(), "haze" to theme.haze())
            .flatMap { (name, stops) ->
                stops.mapIndexed { i, c -> "$name[$i]" to c } +
                    stops.zipWithNext().flatMapIndexed { i, (a, b) ->
                        listOf(.25f, .5f, .75f).map { t -> "$name[$i→${i + 1} @$t]" to rgbMix(a, b, t) }
                    }
            }
        return solid + gradients
    }

    private fun assertNoBrown(label: String, theme: ArtworkTheme) {
        painted(theme).forEach { (part, color) ->
            assertFalse("$label: $part es marrón ($color)", isBrownish(color))
        }
        // Lo que se atenúa sobre negro (fondo, bruma, halos, hojas) nunca puede ser un tono cálido.
        (listOf(theme.ambient, theme.ambientSecond) + theme.haze()).forEach {
            assertFalse("$label: tinte oscuro cálido ($it)", darkensToBrown(it))
        }
    }

    @Test
    fun paletteFollowsColoredArtwork() {
        val warm = sampleArtwork(cover(0xFFF8851D))!!
        val cool = sampleArtwork(cover(0xFF197EDC))!!
        assertTrue(warm.first.red > warm.first.blue)
        assertTrue(cool.first.blue > cool.first.red)
    }

    @Test
    fun darkAndGrayArtworkUseFallback() {
        assertNull(sampleArtwork(intArrayOf(0xFF101010.toInt(), 0xFF999999.toInt(), 0x0000FF00)))
    }

    @Test
    fun brownFamilyIsRecognized() {
        listOf(0xFF6B4423, 0xFFD8C3A5, 0xFF704214, 0xFFB5543A, 0xFFB08D57, 0xFFBDB76B, 0xFF8B5A2B).forEach {
            assertTrue("%08X".format(it), isBrownish(Color(it)))
        }
        // Colores vivos, rojos profundos, rosas y neutros no son marrones.
        listOf(0xFFF8851D, 0xFFFFC107, 0xFF8E1622, 0xFFE040A0, 0xFF197EDC, 0xFF2B2D31, 0xFF8E97AA).forEach {
            assertFalse("%08X".format(it), isBrownish(Color(it)))
        }
    }

    @Test
    fun brownCoverBecomesGraphiteWithCleanAccent() {
        val theme = sampleArtwork(cover(0xFF6B4423))!!
        val ambient = theme.ambient.toHsv()
        assertTrue("grafito frío: $ambient", ambient.s < .3f && ambient.h in 200f..240f)
        assertFalse(isBrownish(theme.glow))
    }

    @Test
    fun brownPixelsDoNotVote() {
        // Mucho café y algo de verde: manda el verde.
        val theme = sampleArtwork(cover(0xFF43A047, 0xFF6B4423, 0xFF6B4423))!!
        val hue = theme.first.toHsv().h
        assertTrue("tono $hue", hue in 90f..150f)
    }

    @Test
    fun noBrownInAnyTheme() {
        themes().forEach { (name, theme) -> assertNoBrown(name, theme) }
    }

    @Test
    fun noBrownWhileChangingSongs() {
        val all = themes().entries.toList()
        for (a in all) for (b in all) {
            if (a.key == b.key) continue
            for (step in 0..20) {
                val t = step / 20f
                assertNoBrown("${a.key} → ${b.key} @$t", mixThemes(a.value, b.value, t))
            }
        }
    }

    @Test
    fun hueInterpolationAvoidsOlive() {
        val middle = hsvLerp(Color(0xFFD32F2F), Color(0xFF2E7D32), .5f)
        assertFalse(isBrownish(middle))
        val dark = hsvLerp(Color(0xFF3355FF), Color(0xFFFF3355), .5f, avoidWarm = true)
        assertFalse(darkensToBrown(dark))
    }
}
