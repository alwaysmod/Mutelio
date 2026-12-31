package com.alwaysmod.mutelio.core

enum class Mode { SILENT, VIBRATE }

/** One timer: the phone is in [mode] from [start] (inclusive) to [end] (exclusive). */
data class Session(val id: String, val start: Long, val end: Long, val mode: Mode, val label: String) {
    fun activeAt(t: Long) = t >= start && t < end
}

object Sessions {
    fun active(all: List<Session>, now: Long) = all.filter { it.activeAt(now) }

    fun upcoming(all: List<Session>, now: Long) = all.filter { it.start > now }.sortedBy { it.start }

    fun desiredMode(all: List<Session>, now: Long): Mode? {
        val active = active(all, now)
        return when {
            active.isEmpty() -> null
            active.any { it.mode == Mode.SILENT } -> Mode.SILENT
            else -> Mode.VIBRATE
        }
    }

    fun nextBoundary(all: List<Session>, now: Long): Long? =
        all.flatMap { listOf(it.start, it.end) }.filter { it > now && it != TimeRules.FOREVER }.minOrNull()

    /** When the ringer finally comes back, following overlapping and back-to-back timers. */
    fun blockEnd(all: List<Session>, now: Long): Long? {
        var end = active(all, now).maxOfOrNull { it.end } ?: return null
        while (true) {
            end = all.filter { it.start <= end && it.end > end }.maxOfOrNull { it.end } ?: return end
        }
    }

    /** At most eight hours, unless it was asked to run until turned off. */
    fun capped(session: Session) =
        if (session.end == TimeRules.FOREVER) session
        else session.copy(end = minOf(session.end, session.start + TimeRules.MAX_LENGTH))

    /** Takes the end off the running timer that lasts longest in the mode the phone is in. */
    fun makeEndless(all: List<Session>, now: Long): List<Session> {
        val mode = desiredMode(all, now)
        val last = active(all, now).filter { it.mode == mode }.maxByOrNull { it.end } ?: return all
        return all.map { if (it.id == last.id) it.copy(end = TimeRules.FOREVER) else it }
    }

    /** Gives the running timers that have no end one; from here they are ordinary timers. */
    fun endAt(all: List<Session>, now: Long, end: Long) = all.map {
        if (it.activeAt(now) && it.end == TimeRules.FOREVER) capped(it.copy(start = now, end = end)) else it
    }

    /** Moves the time the ringer comes back, which a planned timer may carry past the running one. */
    fun extend(all: List<Session>, now: Long, minutes: Int): List<Session> {
        val end = blockEnd(all, now) ?: return all
        if (end == TimeRules.FOREVER) return all
        val last = all.first { it.end == end }
        val longer = capped(last.copy(end = last.end + minutes * TimeRules.MINUTE))
        return all.map { if (it.id == last.id) longer else it }
    }

    /**
     * Turning the running timer's dial: moves the time the ringer comes back by [minutes]. It stays
     * ahead of now and of any planned timer that carries the quiet on, so a turn never drops one.
     */
    fun moveEnd(all: List<Session>, now: Long, minutes: Int): List<Session> {
        val end = blockEnd(all, now) ?: return all
        if (end == TimeRules.FOREVER) return all
        val block = all.filter { it.end > now && it.start <= end }
        val last = block.first { it.end == end }
        val target = TimeRules.moved(end, minutes)
        val moved = if (minutes > 0) {
            maxOf(end, minOf(target, TimeRules.latestEnd(last.start)))
        } else {
            minOf(end, maxOf(target, TimeRules.firstEnd(maxOf(now, block.maxOf { it.start }))))
        }
        return all.map {
            when {
                it.id == last.id -> it.copy(end = moved)
                it in block && it.end > moved -> it.copy(end = moved)
                else -> it
            }
        }
    }

    /** One turn of the dial, made of several [steps]. */
    fun moveEnd(all: List<Session>, now: Long, steps: List<Int>) = steps.fold(all) { moved, step -> moveEnd(moved, now, step) }

    fun endNow(all: List<Session>, now: Long) = all.filterNot { it.activeAt(now) }
}
