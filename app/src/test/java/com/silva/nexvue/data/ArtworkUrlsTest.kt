package com.silva.nexvue.data

import org.junit.Assert.assertEquals
import org.junit.Test

class ArtworkUrlsTest {
    @Test fun youtubeThumbnailPrefersHighResolution() {
        val small = "https://i.ytimg.com/vi/abcDEF12345/hqdefault.jpg?sqp=-oaymwE&rs=AOn4"
        assertEquals(listOf(
            "https://i.ytimg.com/vi/abcDEF12345/maxresdefault.jpg",
            "https://i.ytimg.com/vi/abcDEF12345/hq720.jpg",
            small,
        ), artworkCandidates(small))
    }

    @Test fun googleArtworkIsResized() = assertEquals(
        listOf("https://lh3.googleusercontent.com/abc=w720-h720-l90-rj", "https://lh3.googleusercontent.com/abc=w60-h60-l90-rj"),
        artworkCandidates("https://lh3.googleusercontent.com/abc=w60-h60-l90-rj"),
    )

    @Test fun localFilesAreUntouched() = assertEquals(listOf("file:///data/a.jpg"), artworkCandidates("file:///data/a.jpg"))

    @Test fun blankHasNoCandidates() = assertEquals(emptyList<String>(), artworkCandidates(" "))
}
