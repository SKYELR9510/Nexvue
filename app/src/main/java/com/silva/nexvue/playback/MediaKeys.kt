package com.silva.nexvue.playback

import android.view.KeyEvent

/** Lo que hace un botón de auriculares, del reloj o del auto. */
internal enum class MediaKey { PLAY, PAUSE, TOGGLE, NEXT, PREVIOUS, STOP, FORWARD, REWIND }

/**
 * Botones que la app atiende por su cuenta. El botón único de los auriculares con cable
 * (KEYCODE_HEADSETHOOK) queda para Media3, que distingue un toque, dos (siguiente) y tres (anterior).
 */
internal fun mediaKeyFor(keyCode: Int): MediaKey? = when (keyCode) {
    KeyEvent.KEYCODE_MEDIA_PLAY -> MediaKey.PLAY
    KeyEvent.KEYCODE_MEDIA_PAUSE -> MediaKey.PAUSE
    KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> MediaKey.TOGGLE
    KeyEvent.KEYCODE_MEDIA_NEXT -> MediaKey.NEXT
    KeyEvent.KEYCODE_MEDIA_PREVIOUS -> MediaKey.PREVIOUS
    KeyEvent.KEYCODE_MEDIA_STOP -> MediaKey.STOP
    KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> MediaKey.FORWARD
    KeyEvent.KEYCODE_MEDIA_REWIND -> MediaKey.REWIND
    else -> null
}
