package com.alwaysmod.mutelio.core

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionsTest {
    @Test fun `compares version numbers, not text`() {
        assertTrue(Versions.isNewer("v0.10.0", "0.9.9"))
        assertTrue(Versions.isNewer("1.0.1", "1.0.0"))
        assertFalse(Versions.isNewer("v1.0.0", "1.0.0"))
        assertFalse(Versions.isNewer("v0.9.0", "1.0.0"))
        assertFalse(Versions.isNewer("nightly", "1.0.0"))
    }
}
