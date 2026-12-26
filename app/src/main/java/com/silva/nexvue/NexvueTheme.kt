package com.silva.nexvue

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/** Apariencia elegida en Ajustes. */
internal enum class Appearance(val label: String) { SYSTEM("Automático"), LIGHT("Claro"), DARK("Oscuro") }

/** Colores de la interfaz para un modo. */
internal data class NexvuePalette(
    val ink: Color,
    val panel: Color,
    val raised: Color,
    val border: Color,
    val accent: Color,
    val paper: Color,
    val muted: Color,
    val faint: Color,
    val onAccent: Color,
    val active: Color,
    /** Color del vidrio: luz sobre fondo oscuro, sombra sobre fondo claro. */
    val glass: Color,
    val dark: Boolean,
)

// Negro profundo con capas grafito, al estilo de las apps de música de Apple.
internal val DarkPalette = NexvuePalette(
    ink = Color(0xFF0B0C0C), panel = Color(0xFF1A1C1C), raised = Color(0xFF262929), border = Color(0xFF353939),
    accent = Color(0xFFD3FA42), paper = Color(0xFFF7F7F4),
    muted = Color(0xFFB4B8B4), // ~8.9:1 sobre el fondo
    faint = Color(0xFF8A8F8B), // ~5.3:1 (AA)
    onAccent = Color(0xFF0E130B), active = Color(0xFF26301C), glass = Color.White, dark = true,
)

// Blanco frío (sin tonos beige) con grises neutros; el lima se oscurece para leerse sobre blanco.
internal val LightPalette = NexvuePalette(
    ink = Color(0xFFF4F5F7), panel = Color(0xFFFFFFFF), raised = Color(0xFFE9EBEE), border = Color(0xFFD3D7DC),
    accent = Color(0xFF4C7F00), paper = Color(0xFF0E1012),
    muted = Color(0xFF4D5358), // ~7.6:1 sobre blanco
    faint = Color(0xFF686E74), // ~5.2:1 (AA)
    onAccent = Color(0xFFFFFFFF), active = Color(0xFFE2F1C6), glass = Color.Black, dark = false,
)

/**
 * Modo claro u oscuro de toda la app. Es estado observable: al cambiarlo, todo lo que lee los colores
 * (textos, superficies, vidrio, dibujos) se vuelve a pintar. El reproductor queda siempre oscuro.
 */
internal object NexvueTheme {
    var appearance by mutableStateOf(Appearance.SYSTEM)
        private set
    /** Lo actualiza la actividad con el modo del sistema. */
    var systemDark by mutableStateOf(true)
    /** El reproductor (siempre oscuro) cubre la pantalla: la barra de estado usa iconos claros. */
    var playerOpen by mutableStateOf(false)

    val dark: Boolean get() = when (appearance) {
        Appearance.SYSTEM -> systemDark
        Appearance.LIGHT -> false
        Appearance.DARK -> true
    }

    val palette: NexvuePalette get() = if (dark) DarkPalette else LightPalette

    fun init(context: Context) {
        val saved = context.getSharedPreferences("appearance", Context.MODE_PRIVATE).getString("mode", null)
        appearance = Appearance.entries.firstOrNull { it.name == saved } ?: Appearance.SYSTEM
    }

    fun choose(context: Context, mode: Appearance) {
        appearance = mode
        context.getSharedPreferences("appearance", Context.MODE_PRIVATE).edit().putString("mode", mode.name).apply()
    }
}
