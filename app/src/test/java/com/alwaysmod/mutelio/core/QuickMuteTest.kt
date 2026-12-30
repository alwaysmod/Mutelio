package com.alwaysmod.mutelio.core

import org.junit.Assert.assertEquals
import org.junit.Test

class QuickMuteTest {
    @Test fun `offers four lengths with short and long names`() {
        assertEquals(listOf("5m", "15m", "30m", "1h"), QuickMute.MINUTES.map(QuickMute::short))
        assertEquals(listOf("5 min", "15 min", "30 min", "1 hour"), QuickMute.MINUTES.map(QuickMute::long))
    }

    @Test fun `lasts exactly that long from the tap`() {
        val now = 123_456_789L
        val session = QuickMute.session(now, 5, Mode.SILENT)
        assertEquals(now, session.start)
        assertEquals(now + 5 * TimeRules.MINUTE, session.end)
        assertEquals(Mode.SILENT, session.mode)
        assertEquals("timer:$now", session.id)
    }
}
