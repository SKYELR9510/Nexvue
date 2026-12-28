package com.silva.nexvue.playback

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MediaKeysTest {
    @Test fun headphoneButtons() {
        assertEquals(MediaKey.TOGGLE, mediaKeyFor(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE))
        assertEquals(MediaKey.NEXT, mediaKeyFor(KeyEvent.KEYCODE_MEDIA_NEXT))
        assertEquals(MediaKey.PREVIOUS, mediaKeyFor(KeyEvent.KEYCODE_MEDIA_PREVIOUS))
        assertEquals(MediaKey.PAUSE, mediaKeyFor(KeyEvent.KEYCODE_MEDIA_PAUSE))
        assertEquals(MediaKey.PLAY, mediaKeyFor(KeyEvent.KEYCODE_MEDIA_PLAY))
    }

    /** El botón único de los auriculares con cable lo maneja Media3 (uno, dos o tres toques). */
    @Test fun wiredButtonGoesToMedia3() = assertNull(mediaKeyFor(KeyEvent.KEYCODE_HEADSETHOOK))

    @Test fun otherKeysIgnored() = assertNull(mediaKeyFor(KeyEvent.KEYCODE_VOLUME_UP))
}
