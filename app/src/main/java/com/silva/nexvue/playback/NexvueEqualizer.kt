package com.silva.nexvue.playback

import android.content.Context
import android.content.SharedPreferences
import android.media.audiofx.Equalizer
import androidx.media3.common.C
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Ecualizador del sistema (android.media.audiofx) aplicado a la sesión de audio del reproductor.
 * Los niveles y el preajuste se guardan y se vuelven a aplicar en cada sesión.
 */
internal object NexvueEqualizer {
    data class Band(val index: Int, val centerHz: Int, val level: Int)

    data class State(
        val available: Boolean = false,
        val enabled: Boolean = false,
        val bands: List<Band> = emptyList(),
        val minLevel: Int = -1500,
        val maxLevel: Int = 1500,
        val presets: List<String> = emptyList(),
        /** Preajuste elegido, o -1 si los niveles son personalizados. */
        val preset: Int = -1,
    )

    private var equalizer: Equalizer? = null
    private var preferences: SharedPreferences? = null
    private val current = MutableStateFlow(State())
    val state = current.asStateFlow()

    fun init(context: Context) {
        if (preferences == null) preferences = context.getSharedPreferences("equalizer", Context.MODE_PRIVATE)
    }

    fun attach(audioSessionId: Int) {
        release()
        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId == 0) return
        val effect = try {
            Equalizer(0, audioSessionId)
        } catch (_: Exception) {
            null // Algunos teléfonos no ofrecen ecualizador para apps.
        } ?: return
        equalizer = effect
        val saved = preferences
        runCatching {
            val preset = saved?.getInt(PRESET, -1) ?: -1
            val levels = saved?.getString(LEVELS, null)?.split(',')?.mapNotNull { it.toIntOrNull() }
            if (preset in 0 until effect.numberOfPresets) effect.usePreset(preset.toShort())
            else levels?.forEachIndexed { band, level ->
                if (band < effect.numberOfBands) effect.setBandLevel(band.toShort(), level.toShort())
            }
            effect.enabled = saved?.getBoolean(ENABLED, false) == true
        }
        publish()
    }

    fun release() {
        equalizer?.let { runCatching { it.release() } }
        equalizer = null
        current.value = State()
    }

    fun setEnabled(enabled: Boolean) = edit {
        it.enabled = enabled
        preferences?.edit()?.putBoolean(ENABLED, enabled)?.apply()
    }

    fun setLevel(band: Int, level: Int) = edit { effect ->
        val (min, max) = effect.bandLevelRange.let { it[0].toInt() to it[1].toInt() }
        effect.setBandLevel(band.toShort(), level.coerceIn(min, max).toShort())
        if (!effect.enabled) {
            effect.enabled = true
            preferences?.edit()?.putBoolean(ENABLED, true)?.apply()
        }
        saveLevels(effect, preset = -1)
    }

    fun usePreset(preset: Int) = edit { effect ->
        effect.usePreset(preset.toShort())
        if (!effect.enabled) {
            effect.enabled = true
            preferences?.edit()?.putBoolean(ENABLED, true)?.apply()
        }
        saveLevels(effect, preset)
    }

    fun reset() = edit { effect ->
        for (band in 0 until effect.numberOfBands) effect.setBandLevel(band.toShort(), 0)
        saveLevels(effect, preset = -1)
    }

    private fun saveLevels(effect: Equalizer, preset: Int) {
        val levels = (0 until effect.numberOfBands).joinToString(",") { effect.getBandLevel(it.toShort()).toString() }
        preferences?.edit()?.putString(LEVELS, levels)?.putInt(PRESET, preset)?.apply()
    }

    private inline fun edit(change: (Equalizer) -> Unit) {
        val effect = equalizer ?: return
        runCatching { change(effect) }
        publish()
    }

    private fun publish() {
        val effect = equalizer ?: return
        current.value = runCatching {
            val range = effect.bandLevelRange
            State(
                available = true,
                enabled = effect.enabled,
                bands = (0 until effect.numberOfBands).map { band ->
                    Band(band, effect.getCenterFreq(band.toShort()) / 1000, effect.getBandLevel(band.toShort()).toInt())
                },
                minLevel = range[0].toInt(),
                maxLevel = range[1].toInt(),
                presets = (0 until effect.numberOfPresets).map { effect.getPresetName(it.toShort()) },
                preset = preferences?.getInt(PRESET, -1) ?: -1,
            )
        }.getOrDefault(State())
    }

    private const val ENABLED = "enabled"
    private const val LEVELS = "levels"
    private const val PRESET = "preset"
}
