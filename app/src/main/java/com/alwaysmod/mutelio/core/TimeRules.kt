package com.alwaysmod.mutelio.core

import java.time.Instant
import java.time.ZoneId
import kotlin.math.ceil

/** All instants are epoch milliseconds. Every real time zone offset is a multiple of 5 minutes,
 *  so rounding the epoch value lands on the clock's 5-minute marks in any zone. */
object TimeRules {
    const val MINUTE = 60_000L
    const val STEP = 5 * MINUTE
    /** How far ahead a start time or calendar event can be. */
    const val WINDOW = 12 * 60 * MINUTE

    /** The longest the phone stays quiet on one timer. */
    const val MAX_LENGTH = 8 * 60 * MINUTE

    /** The end of a timer that runs until it is turned off. */
    const val FOREVER = Long.MAX_VALUE

    /** The last five-minute mark at or before [t]: where the dial's track starts. */
    fun floor(t: Long) = Math.floorDiv(t, STEP) * STEP
    private fun ceil(t: Long) = floor(t + STEP - 1)

    fun firstEnd(start: Long) = floor(start) + STEP

    fun latestEnd(start: Long) = floor(start + MAX_LENGTH)

    fun defaultEnd(start: Long) = floor(start) + 30 * MINUTE

    fun clamp(end: Long, start: Long) = end.coerceIn(firstEnd(start), latestEnd(start))

    /** The end the set-timer dial shows. [from] is where its track starts, held while the screen is
     *  up, so the default end stays put too; the end is still kept ahead of [start]. */
    fun shownEnd(picked: Long?, from: Long, start: Long): Long =
        clamp(picked?.takeIf { it > start } ?: defaultEnd(from), start).coerceAtMost(latestEnd(from))

    /** How many whole turns of the dial lie under the one being drawn for [minutes]. */
    fun turnsUnder(minutes: Float): Int = (ceil(minutes / 60f).toInt() - 1).coerceAtLeast(0)

    /** Moves by [minutes]; an end that is off the marks (from a calendar event) lands back on them. */
    fun step(end: Long, minutes: Int, start: Long): Long = clamp(moved(end, minutes), start)

    /** [step] without the limits. */
    fun moved(end: Long, minutes: Int): Long {
        val from = if (minutes > 0) floor(end) else ceil(end)
        return from + minutes * MINUTE
    }

    fun format(t: Long, zone: ZoneId = ZoneId.systemDefault()): String = "${clock(t, zone)} ${amPm(t, zone)}"

    fun clock(t: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        val time = Instant.ofEpochMilli(t).atZone(zone)
        val hour = time.hour % 12
        return "${if (hour == 0) 12 else hour}:${time.minute.toString().padStart(2, '0')}"
    }

    fun amPm(t: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        if (Instant.ofEpochMilli(t).atZone(zone).hour < 12) "am" else "pm"

    /** The next time the clock reads [hour]:[minute], or null if that is more than 12 hours away. */
    fun laterStart(hour: Int, minute: Int, now: Long, zone: ZoneId = ZoneId.systemDefault()): Long? {
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val next = listOf(today, today.plusDays(1))
            .map { it.atTime(hour, minute).atZone(zone).toInstant().toEpochMilli() }
            .first { it > now }
        return ceil(next).takeIf { next - now <= WINDOW }
    }

    /** Time left as the notification writes it: "10h 20m", "2h" on the hour, "20m" under one. */
    fun left(millis: Long): String {
        val total = (millis + MINUTE - 1) / MINUTE
        val hours = total / 60
        val minutes = total % 60
        return when {
            hours == 0L -> "${minutes}m"
            minutes == 0L -> "${hours}h"
            else -> "${hours}h ${minutes}m"
        }
    }

    /** How far [now] is from [start] to [end], out of 1000. */
    fun progress(start: Long, end: Long, now: Long): Int =
        if (end <= start) 1000 else ((now - start) * 1000 / (end - start)).coerceIn(0L, 1000L).toInt()

    /** When [left] next reads differently. */
    fun nextTick(end: Long, now: Long): Long = end - (end - now - 1) / MINUTE * MINUTE

    /** Minutes from one minute hand position to another, the short way round the clock. */
    fun shortTurn(from: Float, to: Float): Float = (to - from + 30f).mod(60f) - 30f

    fun duration(millis: Long): String {
        val total = (millis + MINUTE - 1) / MINUTE
        val hours = total / 60
        val minutes = total % 60
        return when {
            hours == 0L -> "$minutes min"
            minutes == 0L -> "$hours h"
            else -> "$hours h $minutes min"
        }
    }
}
