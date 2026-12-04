package com.silva.nexvue.playback

import androidx.media3.common.Player
import com.silva.nexvue.data.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaybackMemoryTest {
    private val queue = SavedQueue(
        items = listOf(
            SavedItem("nexvue://track?url=a&video=false", Track("https://www.youtube.com/watch?v=a", "POR TI", "Yapi and SOUNDPLUG", null)),
            SavedItem("nexvue://track?url=b&video=true", Track("https://www.youtube.com/watch?v=b", "BbY WOW", "KAROL G", "https://lh3.googleusercontent.com/x")),
        ),
        index = 1, positionMs = 83_500, shuffle = true, repeat = Player.REPEAT_MODE_ALL,
    )

    @Test fun roundTrip() = assertEquals(queue, decodeQueue(encodeQueue(queue)))

    @Test fun emptyOrBrokenIsNothing() {
        assertNull(decodeQueue(null))
        assertNull(decodeQueue("no es json"))
        assertNull(decodeQueue("""{"items":[],"index":0}"""))
    }

    @Test fun indexOutOfRangeIsClamped() =
        assertEquals(1, decodeQueue(encodeQueue(queue.copy(index = 9)))?.index)
}
