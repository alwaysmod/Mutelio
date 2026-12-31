package com.alwaysmod.mutelio.core

import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class TimeRulesTest {
    private val zone = ZoneId.of("Europe/London")
    private fun at(h: Int, m: Int, s: Int = 0, day: Int = 10, month: Int = 3) =
        LocalDateTime.of(2026, month, day, h, m, s).atZone(zone).toInstant().toEpochMilli()

    @Test fun `first end is the next five minute mark`() {
        assertEquals(at(10, 10), TimeRules.firstEnd(at(10, 7, 30)))
        assertEquals(at(10, 15), TimeRules.firstEnd(at(10, 10)))
        assertEquals(at(0, 0, day = 11), TimeRules.firstEnd(at(23, 58)))
    }

    @Test fun `the track starts on the last five minute mark`() {
        assertEquals(at(11, 0), TimeRules.floor(at(11, 1)))
        assertEquals(at(11, 0), TimeRules.floor(at(11, 4, 59)))
        assertEquals(at(11, 5), TimeRules.floor(at(11, 5)))
    }

    @Test fun `default end is thirty minutes from the last five minute mark`() {
        assertEquals(at(10, 35), TimeRules.defaultEnd(at(10, 7)))
        assertEquals(at(10, 40), TimeRules.defaultEnd(at(10, 10)))
        assertEquals(at(11, 30), TimeRules.defaultEnd(at(11, 4, 59)))
    }

    @Test fun `stepping is clamped between the first mark and eight hours`() {
        val start = at(10, 7)
        assertEquals(at(10, 45), TimeRules.step(at(10, 30), 15, start))
        assertEquals(at(10, 10), TimeRules.step(at(10, 15), -15, start))
        assertEquals(at(18, 5), TimeRules.step(at(18, 0), 15, start))
    }

    @Test fun `stepping from an off mark event end lands on marks`() {
        assertEquals(at(10, 50), TimeRules.step(at(10, 47), 5, at(10, 7)))
        assertEquals(at(10, 45), TimeRules.step(at(10, 47), -5, at(10, 7)))
    }

    @Test fun `eight hours is real time across a clock change`() {
        // UK clocks jump 1am -> 2am on 29 March 2026.
        val start = at(20, 0, day = 28)
        assertEquals(at(5, 0, day = 29), TimeRules.latestEnd(start))
    }

    @Test fun `times read as twelve hour`() {
        assertEquals("12:05 am", TimeRules.format(at(0, 5), zone))
        assertEquals("12:00 pm", TimeRules.format(at(12, 0), zone))
        assertEquals("2:45 pm", TimeRules.format(at(14, 45), zone))
    }

    @Test fun `later start is the next time the clock shows it, within twelve hours`() {
        val now = at(10, 7)
        assertEquals(at(14, 0), TimeRules.laterStart(14, 0, now, zone))
        assertEquals(null, TimeRules.laterStart(9, 0, now, zone))
        assertEquals(at(1, 0, day = 11), TimeRules.laterStart(1, 0, at(22, 0), zone))
    }

    @Test fun `a later start is moved up to a five minute mark`() {
        assertEquals(at(14, 15), TimeRules.laterStart(14, 11, at(10, 7), zone))
        assertEquals(at(0, 0, day = 11), TimeRules.laterStart(23, 58, at(22, 0), zone))
    }

    @Test fun `durations read in hours and minutes`() {
        assertEquals("23 min", TimeRules.duration(23 * 60_000L))
        assertEquals("1 h", TimeRules.duration(60 * 60_000L))
        assertEquals("2 h 5 min", TimeRules.duration(125 * 60_000L))
        assertEquals("1 min", TimeRules.duration(20_000L))
    }

    @Test fun `writes time left as hours and minutes, rounding up`() {
        val m = TimeRules.MINUTE
        assertEquals("10h 20m", TimeRules.left(620 * m))
        assertEquals("2h", TimeRules.left(120 * m))
        assertEquals("25m", TimeRules.left(24 * m + 1))
        assertEquals("1h", TimeRules.left(59 * m + 30_000))
        assertEquals("1h 1m", TimeRules.left(61 * m))
    }

    @Test fun `measures progress through a timer out of a thousand`() {
        assertEquals(0, TimeRules.progress(1_000, 2_000, 1_000))
        assertEquals(250, TimeRules.progress(1_000, 2_000, 1_250))
        assertEquals(1000, TimeRules.progress(1_000, 2_000, 5_000))
        assertEquals(0, TimeRules.progress(1_000, 2_000, 0))
        assertEquals(1000, TimeRules.progress(2_000, 2_000, 2_000))
    }

    @Test fun `updates again when the minutes left change`() {
        val m = TimeRules.MINUTE
        val end = 100 * m
        assertEquals(end - 24 * m, TimeRules.nextTick(end, end - 25 * m))
        assertEquals(end - 24 * m, TimeRules.nextTick(end, end - 24 * m - 1))
        assertEquals(end, TimeRules.nextTick(end, end - 30_000))
    }

    @Test fun `turns the short way round the clock without losing part minutes`() {
        assertEquals(-2.6f, TimeRules.shortTurn(27.6f, 25f), 0.001f)
        assertEquals(5.5f, TimeRules.shortTurn(57f, 2.5f), 0.001f)
        assertEquals(-5.5f, TimeRules.shortTurn(2.5f, 57f), 0.001f)
    }

    @Test fun `the end shown does not creep while the start of the track is held`() {
        val from = at(10, 20)
        assertEquals(at(10, 50), TimeRules.shownEnd(null, from, at(10, 21)))
        assertEquals(at(10, 50), TimeRules.shownEnd(null, from, at(10, 41)))
    }

    @Test fun `the end shown stays ahead of now`() {
        assertEquals(at(11, 0), TimeRules.shownEnd(null, at(10, 20), at(10, 56)))
    }

    @Test fun `the dial holds at most eight hours from the start of its track`() {
        assertEquals(at(18, 20), TimeRules.shownEnd(at(19, 0), at(10, 20), at(10, 41)))
    }

    @Test fun `counts the full turns under the one being drawn`() {
        assertEquals(0, TimeRules.turnsUnder(5f))
        assertEquals(0, TimeRules.turnsUnder(60f))
        assertEquals(1, TimeRules.turnsUnder(60.5f))
        assertEquals(1, TimeRules.turnsUnder(120f))
        assertEquals(7, TimeRules.turnsUnder(480f))
        assertEquals(0, TimeRules.turnsUnder(0f))
    }
}
