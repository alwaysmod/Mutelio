package com.alwaysmod.mutelio.core

import org.junit.Assert.assertEquals
import org.junit.Test

class SessionsTest {
    private fun s(id: String, start: Long, end: Long, mode: Mode = Mode.SILENT) = Session(id, start, end, mode, "")

    @Test fun `silent wins over vibrate while both are active`() {
        val all = listOf(s("a", 0, 100, Mode.VIBRATE), s("b", 20, 50))
        assertEquals(Mode.VIBRATE, Sessions.desiredMode(all, 10))
        assertEquals(Mode.SILENT, Sessions.desiredMode(all, 30))
        assertEquals(Mode.VIBRATE, Sessions.desiredMode(all, 50))
        assertEquals(null, Sessions.desiredMode(all, 100))
    }

    @Test fun `next boundary is the soonest start or end ahead`() {
        val all = listOf(s("a", 0, 100), s("b", 40, 60))
        assertEquals(40L, Sessions.nextBoundary(all, 10))
        assertEquals(60L, Sessions.nextBoundary(all, 40))
        assertEquals(null, Sessions.nextBoundary(all, 100))
    }

    @Test fun `block end follows overlapping and back to back timers`() {
        val all = listOf(s("a", 0, 100), s("b", 100, 150), s("c", 140, 200), s("d", 300, 400))
        assertEquals(200L, Sessions.blockEnd(all, 10))
        assertEquals(null, Sessions.blockEnd(all, 250))
    }

    @Test fun `extending moves only the latest ending active timer`() {
        val m = TimeRules.MINUTE
        val all = listOf(s("a", 0, 100 * m), s("b", 0, 60 * m), s("c", 500 * m, 600 * m))
        assertEquals(listOf(115 * m, 60 * m, 600 * m), Sessions.extend(all, 10 * m, 15).map { it.end })
    }

    @Test fun `ending now drops active timers and keeps upcoming ones`() {
        val out = Sessions.endNow(listOf(s("a", 0, 100), s("c", 500, 600)), 10)
        assertEquals(listOf("c"), out.map { it.id })
    }

    @Test fun `no timer lasts more than eight hours`() {
        val h = 60 * TimeRules.MINUTE
        assertEquals(9 * h, Sessions.capped(s("event", h, 14 * h)).end)
        assertEquals(3 * h, Sessions.capped(s("short", h, 3 * h)).end)
    }

    @Test fun `extending stops eight hours after the timer started`() {
        val h = 60 * TimeRules.MINUTE
        val out = Sessions.extend(listOf(s("a", 0, 8 * h)), 2 * h, 15)
        assertEquals(8 * h, out.single().end)
    }
}
