package com.alwaysmod.mutelio.core

import org.junit.Assert.assertEquals
import org.junit.Test

class DownloadTest {
    @Test fun `says how far a download has got`() {
        assertEquals(0, Download.of(0, 200).percent)
        assertEquals(42, Download.of(85, 200).percent)
        assertEquals(100, Download.of(200, 200).percent)
        assertEquals(100, Download.of(250, 200).percent)
    }

    @Test fun `has no percentage when the server gives no size`() {
        assertEquals(null, Download.of(85, -1).percent)
        assertEquals(null, Download.of(0, 0).percent)
    }
}
