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

    @Test fun `extending moves the end of back to back timers`() {
        val m = TimeRules.MINUTE
        val all = listOf(s("a", 0, 60 * m), s("b", 60 * m, 120 * m))
        assertEquals(listOf(60 * m, 135 * m), Sessions.extend(all, 10 * m, 15).map { it.end })
        assertEquals(all, Sessions.extend(all, 200 * m, 15))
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

    private val never = TimeRules.FOREVER

    @Test fun `a timer with no end is not capped`() {
        assertEquals(never, Sessions.capped(s("a", 1000, never)).end)
    }

    @Test fun `a timer with no end is silent until ended and needs no alarm for its end`() {
        val all = listOf(s("a", 0, never), s("b", 50, 80, Mode.VIBRATE))
        assertEquals(Mode.SILENT, Sessions.desiredMode(all, 1000))
        assertEquals(never, Sessions.blockEnd(all, 10))
        assertEquals(50L, Sessions.nextBoundary(all, 10))
        assertEquals(null, Sessions.nextBoundary(all, 100))
        assertEquals(emptyList<Session>(), Sessions.endNow(listOf(s("a", 0, never)), 10))
    }

    @Test fun `extending leaves a timer with no end alone`() {
        val all = listOf(s("a", 0, never))
        assertEquals(all, Sessions.extend(all, 10, 15))
    }

    @Test fun `setting an end turns it into a normal timer from now`() {
        val h = 60 * TimeRules.MINUTE
        val all = listOf(s("a", 0, never), s("c", 40 * h, 41 * h))
        val out = Sessions.endAt(all, 20 * h, 21 * h)
        assertEquals(listOf(s("a", 20 * h, 21 * h), s("c", 40 * h, 41 * h)), out)
        // Extending works again and counts its eight hours from when the end was set.
        assertEquals(21 * h + 15 * TimeRules.MINUTE, Sessions.extend(out, 20 * h, 15).first().end)
    }

    @Test fun `a set end is at most eight hours away`() {
        val h = 60 * TimeRules.MINUTE
        assertEquals(28 * h, Sessions.endAt(listOf(s("a", 0, never)), 20 * h, 31 * h).single().end)
    }

    @Test fun `going indefinite removes the end of the running timer that sets the mode`() {
        val all = listOf(s("a", 0, 100), s("b", 0, 200, Mode.VIBRATE), s("c", 500, 600))
        assertEquals(listOf(never, 200L, 600L), Sessions.makeEndless(all, 10).map { it.end })
        assertEquals(all, Sessions.makeEndless(all, 300))
    }

    private val min = TimeRules.MINUTE

    private fun ends(all: List<Session>, now: Long, minutes: Int) = Sessions.moveEnd(all, now, minutes).map { it.end / min }

    @Test fun `turning the dial moves the end along the five minute marks`() {
        val all = listOf(s("a", 0, 62 * min))
        assertEquals(listOf(65L), ends(all, 10 * min, 5))
        assertEquals(listOf(60L), ends(all, 10 * min, -5))
    }

    @Test fun `turning back stops at the next mark and never ends or lengthens the timer`() {
        assertEquals(listOf(15L), ends(listOf(s("a", 0, 60 * min)), 12 * min, -55))
        assertEquals(listOf(13L), ends(listOf(s("a", 0, 13 * min)), 12 * min, -5))
    }

    @Test fun `turning on stops eight hours after the timer started`() {
        assertEquals(listOf(480L), ends(listOf(s("a", 0, 475 * min)), 10 * min, 30))
        // A start between marks is capped between them too, and turning on must not shorten it.
        assertEquals(listOf(482L), ends(listOf(s("a", 2 * min, 482 * min)), 10 * min, 5))
    }

    @Test fun `turning back shortens every overlapping timer that would outlast the new end`() {
        val all = listOf(s("a", 0, 100 * min), s("b", 0, 90 * min), s("c", 0, 30 * min), s("d", 500 * min, 600 * min))
        assertEquals(listOf(70L, 70L, 30L, 600L), ends(all, 10 * min, -30))
    }

    @Test fun `turning back keeps a planned timer that carries the quiet on`() {
        val all = listOf(s("a", 0, 60 * min), s("b", 60 * min, 120 * min))
        assertEquals(listOf(60L, 65L), ends(all, 10 * min, -90))
        assertEquals(listOf(60L, 125L), ends(all, 10 * min, 5))
    }

    @Test fun `turning the dial leaves a timer with no end alone`() {
        val all = listOf(s("a", 0, never))
        assertEquals(all, Sessions.moveEnd(all, 10, -5))
    }
}
