package com.silva.nexvue.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdaterTest {
    @Test fun newerPatch() = assertTrue(isNewerVersion("v0.8.5", "0.8.4"))
    @Test fun numericNotAlphabetic() = assertTrue(isNewerVersion("0.10.0", "0.9.9"))
    @Test fun sameIsNotNewer() = assertFalse(isNewerVersion("v0.8.4", "0.8.4"))
    @Test fun olderIsNotNewer() = assertFalse(isNewerVersion("0.8.3", "0.8.4"))
    @Test fun missingPartsCountAsZero() = assertFalse(isNewerVersion("1.0", "1.0.0"))
}
