package com.alwaysmod.mutelio.core

import org.junit.Assert.assertEquals
import org.junit.Test

class QuickMuteTest {
    @Test fun `offers four lengths and no end, with short and long names`() {
        assertEquals(listOf("5m", "15m", "30m", "1h", "\u221e"), QuickMute.MINUTES.map(QuickMute::short))
    }

    @Test fun `the app icon offers four, as that is all One UI shows`() {
        assertEquals(
            listOf("Silence 15 min", "Silence 30 min", "Silence 1 hour", "Indefinite"),
            QuickMute.SHORTCUTS.map(QuickMute::shortcut),
        )
    }

    @Test fun `with no end never runs out`() {
        val session = QuickMute.session(1000, QuickMute.ENDLESS, Mode.VIBRATE)
        assertEquals(1000L, session.start)
        assertEquals(TimeRules.FOREVER, session.end)
        assertEquals(Mode.VIBRATE, session.mode)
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
