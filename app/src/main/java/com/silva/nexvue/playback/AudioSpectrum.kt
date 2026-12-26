package com.silva.nexvue.playback

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.audio.TeeAudioProcessor
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin

/** Número de barras del visualizador. */
internal const val SPECTRUM_BANDS = 40
private const val FFT_SIZE = 1024

/**
 * FFT radix-2 en el sitio. [re] e [im] deben medir una potencia de dos.
 */
internal fun fft(re: FloatArray, im: FloatArray) {
    val n = re.size
    var j = 0
    for (i in 1 until n) {
        var bit = n shr 1
        while (j and bit != 0) {
            j = j xor bit
            bit = bit shr 1
        }
        j = j xor bit
        if (i < j) {
            re[i] = re[j].also { re[j] = re[i] }
            im[i] = im[j].also { im[j] = im[i] }
        }
    }
    var length = 2
    while (length <= n) {
        val angle = -2 * PI / length
        val wr = cos(angle).toFloat()
        val wi = sin(angle).toFloat()
        for (start in 0 until n step length) {
            var cr = 1f
            var ci = 0f
            for (k in 0 until length / 2) {
                val a = start + k
                val b = a + length / 2
                val tr = re[b] * cr - im[b] * ci
                val ti = re[b] * ci + im[b] * cr
                re[b] = re[a] - tr
                im[b] = im[a] - ti
                re[a] += tr
                im[a] += ti
                val next = cr * wr - ci * wi
                ci = cr * wi + ci * wr
                cr = next
            }
        }
        length = length shl 1
    }
}

/**
 * Energía por banda (0..1) de un bloque mono, en bandas logarítmicas de 45 Hz a 16 kHz: así los graves
 * y los agudos ocupan un espacio parecido, como en un ecualizador de verdad.
 */
internal fun spectrumBands(samples: FloatArray, sampleRate: Int, bands: Int = SPECTRUM_BANDS): FloatArray {
    val n = samples.size
    val re = FloatArray(n) { samples[it] * (0.5f - 0.5f * cos(2 * PI * it / (n - 1)).toFloat()) }
    val im = FloatArray(n)
    fft(re, im)
    val out = FloatArray(bands)
    val low = 45.0
    val high = minOf(16_000.0, sampleRate / 2.0)
    val binHz = sampleRate.toDouble() / n
    for (band in 0 until bands) {
        val from = low * (high / low).pow(band.toDouble() / bands)
        val to = low * (high / low).pow((band + 1.0) / bands)
        val first = (from / binHz).toInt().coerceIn(1, n / 2 - 1)
        val last = (to / binHz).toInt().coerceIn(first, n / 2 - 1)
        var peak = 0f
        for (bin in first..last) peak = maxOf(peak, hypot(re[bin], im[bin]))
        // A dB respecto a la amplitud máxima de la ventana; -60 dB queda en 0.
        val db = 20 * log10((peak / (n / 4f)).coerceAtLeast(1e-6f))
        out[band] = ((db + 60f) / 60f).coerceIn(0f, 1f)
    }
    return out
}

/**
 * Lee el audio que realmente suena (una copia, sin tocarlo) y publica el espectro para el visualizador.
 * Solo trabaja mientras alguien lo mira ([watch]); cada cuadro se entrega con el retardo del búfer
 * de audio, para que las barras coincidan con lo que se oye.
 */
@OptIn(UnstableApi::class)
internal object AudioSpectrum : TeeAudioProcessor.AudioBufferSink {
    private const val LATENCY_NANOS = 220_000_000L
    private val watchers = AtomicInteger(0)
    private val block = FloatArray(FFT_SIZE)
    private var filled = 0
    private var sampleRate = 0
    private var channels = 0
    private var encoding = C.ENCODING_INVALID
    private val smooth = FloatArray(SPECTRUM_BANDS)
    private val frames = ArrayDeque<Pair<Long, FloatArray>>()

    fun watch() = watchers.incrementAndGet()
    fun unwatch() = watchers.decrementAndGet()

    /** El cuadro que corresponde a lo que se oye ahora, o null si no hay uno nuevo. */
    fun frame(nowNanos: Long = System.nanoTime()): FloatArray? = synchronized(frames) {
        var latest: FloatArray? = null
        while (frames.isNotEmpty() && frames.first().first <= nowNanos) latest = frames.removeFirst().second
        latest
    }

    override fun flush(sampleRateHz: Int, channelCount: Int, encoding: Int) {
        sampleRate = sampleRateHz
        channels = channelCount
        this.encoding = encoding
        filled = 0
        smooth.fill(0f)
        synchronized(frames) { frames.clear() }
    }

    override fun handleBuffer(buffer: ByteBuffer) {
        if (watchers.get() <= 0 || channels <= 0 || sampleRate <= 0) return
        // Corre en el hilo del audio: un fallo aquí nunca debe cortar la música.
        try {
            analyze(buffer)
        } catch (_: RuntimeException) {
            filled = 0
        }
    }

    private fun analyze(buffer: ByteBuffer) {
        val data = buffer.duplicate().order(ByteOrder.nativeOrder())
        when (encoding) {
            C.ENCODING_PCM_16BIT -> while (data.remaining() >= channels * 2) {
                var sum = 0f
                repeat(channels) { sum += data.short / 32768f }
                push(sum / channels)
            }
            C.ENCODING_PCM_FLOAT -> while (data.remaining() >= channels * 4) {
                var sum = 0f
                repeat(channels) { sum += data.float }
                push(sum / channels)
            }
            else -> return
        }
    }

    private fun push(sample: Float) {
        block[filled++] = sample
        if (filled < FFT_SIZE) return
        filled = 0
        val bands = spectrumBands(block, sampleRate)
        for (i in bands.indices) {
            // Sube rápido y cae despacio: las barras respiran en lugar de parpadear.
            smooth[i] = if (bands[i] > smooth[i]) smooth[i] + (bands[i] - smooth[i]) * .65f else smooth[i] * .82f + bands[i] * .18f
        }
        synchronized(frames) {
            frames.addLast(System.nanoTime() + LATENCY_NANOS to smooth.copyOf())
            while (frames.size > 48) frames.removeFirst()
        }
    }
}
