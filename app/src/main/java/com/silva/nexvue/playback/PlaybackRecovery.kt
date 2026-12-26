package com.silva.nexvue.playback

/** Qué hacer cuando una canción no se puede reproducir. */
internal enum class Recovery {
    /** No hay conexión: esperar a que vuelva y reintentar la misma canción. */
    WAIT_FOR_NETWORK,
    /** Volver a intentar la misma canción, desde el mismo segundo. */
    RETRY,
    /** El video no carga: seguir con la misma canción en audio. */
    AUDIO_ONLY,
    /** Pasar a la siguiente canción de la cola. */
    SKIP,
    /** Ya no quedan canciones: pedir más a la cola infinita. */
    EXTEND,
    /** Demasiados fallos seguidos: detenerse (probablemente YouTube no responde). */
    GIVE_UP,
}

/** Reintentos de una misma canción antes de pasar a otra. */
internal const val RETRIES_PER_TRACK = 2

/** Canciones seguidas que pueden fallar antes de detenerse. */
internal const val MAX_SKIPS_IN_ROW = 8

/** Espera antes de cada reintento: 1,5 s y luego 5 s. */
internal fun retryDelay(attempt: Int): Long = if (attempt <= 1) 1_500L else 5_000L

/**
 * Decide cómo seguir tras un error, para que la música no se quede detenida con la pantalla bloqueada:
 * sin conexión se espera a que vuelva; si no, se reintenta la canción, luego se prueba solo el audio
 * (si era un video) y al final se salta a la siguiente.
 */
internal fun recoveryFor(
    online: Boolean,
    offlineItem: Boolean,
    retries: Int,
    skippedInRow: Int,
    video: Boolean,
    hasNext: Boolean,
): Recovery = when {
    !online && !offlineItem -> Recovery.WAIT_FOR_NETWORK
    retries < RETRIES_PER_TRACK -> Recovery.RETRY
    video -> Recovery.AUDIO_ONLY
    skippedInRow >= MAX_SKIPS_IN_ROW -> Recovery.GIVE_UP
    hasNext -> Recovery.SKIP
    offlineItem -> Recovery.GIVE_UP
    else -> Recovery.EXTEND
}
